package com.itmecasey.hollowcrust;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * The thin, dusty air below the Upper Shaft. Without a respirator mask and a filter a player's air runs out, they breathe
 * harder as it goes and then suffocate. The mask takes clean filters from the inventory by itself and hands back clogged
 * ones; a pressure tank gives a full breath at once.
 */
public final class Air {
    /** The air is thin below this height in the Hollow Crust: the Basalt Cut and everything under it. */
    public static final int THIN_BELOW = 256;
    public static final double FULL = 100.0;
    /** Seconds from a full breath to none, unprotected. */
    public static final int BREATH_SECONDS = 90;
    public static final int FILTER_SECONDS = 300;
    private static final double RECOVER_FILTERED = 2.0;
    private static final double RECOVER_OPEN = 10.0;
    private static final String TAG = "hollowcrust.air|";
    private static final ResourceKey<DamageType> SUFFOCATION = ResourceKey.create(Registries.DAMAGE_TYPE, ModContent.id("suffocation"));
    private static final String[] BREATHS = {"breathing.light", "breathing.heavy", "breathing.ragged", "breathing.choking"};
    /** The length of each breathing sound in ticks, so it is started again as it ends. */
    private static final int[] BREATH_TICKS = {284, 172, 182, 140};

    /** A player's air and the seconds left in the filter in their mask. */
    public static final class Supply {
        public double air = FULL;
        public int filter;

        /** One second of breathing. */
        public void second(boolean thin, boolean masked) {
            if (!thin) {
                air = Math.min(FULL, air + RECOVER_OPEN);
            } else if (masked && filter > 0) {
                filter--;
                air = Math.min(FULL, air + RECOVER_FILTERED);
            } else {
                air = Math.max(0, air - FULL / BREATH_SECONDS);
                if (air < 0.001) {
                    air = 0;
                }
            }
        }

        /** 0 for calm, silent breathing, up to 4 for choking. */
        public int stage() {
            return air <= 0 ? 4 : air < 15 ? 3 : air < 35 ? 2 : air < 60 ? 1 : 0;
        }
    }

    private static final class State {
        final ServerPlayer player;
        final Supply supply = new Supply();
        final ServerBossEvent bar;
        int stage;
        int ticks;
        int nextBreath;

        State(ServerPlayer player) {
            this.player = player;
            this.bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossEvent.BossBarColor.WHITE,
                    BossEvent.BossBarOverlay.PROGRESS);
        }
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private Air() {
    }

    /** Called by the loader at the end of every server player tick. */
    public static void tick(ServerPlayer player) {
        State state = state(player);
        if (player.isCreative() || player.isSpectator() || !player.isAlive()) {
            state.bar.removePlayer(player);
            breathe(state, 0);
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        boolean thin = level.dimension().equals(Cage.DIMENSION) && player.getY() < THIN_BELOW;
        boolean masked = player.getItemBySlot(EquipmentSlot.HEAD).getItem() == ModContent.items().get("respirator_mask");
        Supply supply = state.supply;
        if (++state.ticks % 20 == 0) {
            if (thin && masked && supply.filter == 0) {
                loadFilter(player, supply);
            }
            supply.second(thin, masked);
            save(player, supply);
        }
        if (supply.air <= 0 && state.ticks % 40 == 0) {
            player.hurtServer(level, level.damageSources().source(SUFFOCATION), 2.0F);
            if (!player.isAlive()) {
                forget(player, state);
                return;
            }
        }
        breathe(state, supply.stage());
        gauge(state, thin, masked);
    }

    /** A pressure tank: a full breath at once. False when the lungs are already full. */
    public static boolean refill(ServerPlayer player) {
        State state = state(player);
        if (state.supply.air >= FULL) {
            return false;
        }
        state.supply.air = FULL;
        save(player, state.supply);
        send(player, "breathing.refill");
        return true;
    }

    public static Supply supply(ServerPlayer player) {
        return state(player).supply;
    }

    private static State state(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        // A new player object means a relog, a respawn or a new world.
        if (state == null || state.player != player) {
            state = new State(player);
            for (String tag : player.entityTags()) {
                if (tag.startsWith(TAG)) {
                    String[] parts = tag.substring(TAG.length()).split("\\|");
                    state.supply.air = Double.parseDouble(parts[0]);
                    state.supply.filter = Integer.parseInt(parts[1]);
                }
            }
            STATES.put(player.getUUID(), state);
        }
        return state;
    }

    private static void save(ServerPlayer player, Supply supply) {
        player.entityTags().stream().filter(t -> t.startsWith(TAG)).toList().forEach(player::removeTag);
        if (supply.air < FULL || supply.filter > 0) {
            player.addTag(TAG + supply.air + "|" + supply.filter);
        }
    }

    private static void forget(ServerPlayer player, State state) {
        breathe(state, 0);
        state.bar.removePlayer(player);
        state.supply.air = FULL;
        state.supply.filter = 0;
        save(player, state.supply);
        STATES.remove(player.getUUID());
    }

    private static void loadFilter(ServerPlayer player, Supply supply) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() == ModContent.items().get("clean_filter")) {
                stack.shrink(1);
                supply.filter = FILTER_SECONDS;
                ItemStack clogged = new ItemStack(ModContent.items().get("clogged_filter"));
                if (!inventory.add(clogged)) {
                    player.drop(clogged, false, net.minecraft.util.Prediction.SERVER_ONLY);
                }
                send(player, "breathing.refill");
                return;
            }
        }
    }

    private static void breathe(State state, int stage) {
        if (stage != state.stage) {
            if (state.stage > 0) {
                state.player.connection.send(new ClientboundStopSoundPacket(ModContent.id(BREATHS[state.stage - 1]), SoundSource.PLAYERS));
            }
            state.stage = stage;
            state.nextBreath = state.ticks;
        }
        if (stage > 0 && state.ticks >= state.nextBreath) {
            send(state.player, BREATHS[stage - 1]);
            state.nextBreath = state.ticks + BREATH_TICKS[stage - 1];
        }
    }

    /** A sound only this player hears, following them. */
    private static void send(ServerPlayer player, String name) {
        player.connection.send(new ClientboundSoundEntityPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ModContent.sound(name)),
                SoundSource.PLAYERS, player, 1.0F, 1.0F, player.getRandom().nextLong()));
    }

    private static void gauge(State state, boolean thin, boolean masked) {
        Supply supply = state.supply;
        if (!thin && supply.air >= FULL) {
            state.bar.removePlayer(state.player);
            return;
        }
        String text = "Air " + (int) Math.ceil(supply.air) + "%";
        if (masked) {
            text += String.format("   Filter %d:%02d", supply.filter / 60, supply.filter % 60);
        }
        state.bar.setName(Component.literal(text));
        state.bar.setProgress((float) (supply.air / FULL));
        state.bar.setColor(supply.stage() == 0 ? BossEvent.BossBarColor.WHITE
                : supply.stage() == 1 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.RED);
        state.bar.addPlayer(state.player);
    }
}
