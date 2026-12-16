package com.itmecasey.hollowcrust;

import com.itmecasey.hollowcrust.rules.Depth;
import com.itmecasey.hollowcrust.script.ScriptEvents;
import com.itmecasey.hollowcrust.rules.Vitals;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;

/**
 * The hazards on the server: thin air, heat and crushing pressure, the consumables gear takes from the inventory, breathing,
 * and the Surveyor's headlamp. The loader calls {@link #tick} after every player tick and {@link #leave} at logout.
 */
public final class Survival {
    private static final String TAG = "hollowcrust.vitals|";
    private static final String LAMP_TAG = "hollowcrust.lamp|";
    private static final String[] BREATHS = {"breathing.light", "breathing.heavy", "breathing.ragged", "breathing.choking"};
    /** The length of each breathing sound in ticks, so it is started again as it ends. */
    private static final int[] BREATH_TICKS = {284, 172, 182, 140};
    private static final ResourceKey<DamageType> SUFFOCATION = damage("suffocation");
    private static final ResourceKey<DamageType> HEATSTROKE = damage("heatstroke");
    private static final ResourceKey<DamageType> CRUSHED = damage("crushed");

    private static final class State {
        final ServerPlayer player;
        final Vitals vitals = new Vitals();
        HudPayload sent;
        int stage;
        int ticks;
        int nextBreath;
        ServerLevel lampLevel;
        BlockPos lamp;

        State(ServerPlayer player) {
            this.player = player;
        }
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private Survival() {
    }

    private static ResourceKey<DamageType> damage(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Ids.id(name));
    }

    public static void tick(ServerPlayer player) {
        State state = state(player);
        state.ticks++;
        boolean safe = player.isCreative() || player.isSpectator() || !player.isAlive();
        if (state.ticks % 4 == 0) {
            headlamp(state, player.isAlive() && !player.isSpectator() && wears(player, EquipmentSlot.HEAD, "surveyor_helmet"));
        }
        ServerLevel level = (ServerLevel) player.level();
        boolean below = level.dimension().equals(Cage.DIMENSION);
        Vitals v = state.vitals;
        if (safe) {
            breathe(state, 0);
        } else {
            if (state.ticks % 20 == 0) {
                second(state, below);
            }
            // As often as drowning, so regeneration does not simply heal it away.
            if (state.ticks % 20 == 0) {
                hurt(state, level);
                if (!player.isAlive()) {
                    forget(state);
                    return;
                }
            }
            breathe(state, v.breathStage());
        }
        if (state.ticks % 10 == 0) {
            sync(state, safe);
        }
    }

    /** At logout: the headlamp's light does not stay behind. */
    public static void leave(ServerPlayer player) {
        State state = STATES.remove(player.getUUID());
        if (state != null) {
            headlamp(state, false);
        }
    }

    public static Vitals vitals(ServerPlayer player) {
        return state(player).vitals;
    }

    /** A pressure tank: a full breath at once. False when the lungs are already full. */
    public static boolean breatheFromTank(ServerPlayer player) {
        State state = state(player);
        if (state.vitals.air >= Vitals.FULL) {
            return false;
        }
        state.vitals.air = Vitals.FULL;
        save(state);
        send(player, "breathing.refill");
        return true;
    }

    /** True while the player has no air left: natural regeneration waits until they can breathe. */
    public static boolean suffocating(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        return state != null && state.vitals.air <= 0 && !player.isCreative() && !player.isSpectator();
    }

    private static State state(ServerPlayer player) {
        State state = STATES.get(player.getUUID());
        // A new player object means a relog, a respawn or a new world.
        if (state == null || state.player != player) {
            state = new State(player);
            for (String tag : List.copyOf(player.entityTags())) {
                if (tag.startsWith(TAG)) {
                    state.vitals.load(tag.substring(TAG.length()));
                } else if (tag.startsWith(LAMP_TAG)) {
                    clearStrayLamp(player, tag);
                }
            }
            STATES.put(player.getUUID(), state);
        }
        return state;
    }

    private static boolean wears(ServerPlayer player, EquipmentSlot slot, String item) {
        return player.getItemBySlot(slot).getItem() == ModContent.items().get(item);
    }

    private static boolean suit(ServerPlayer player, int set) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int part = 0; part < slots.length; part++) {
            if (!wears(player, slots[part], Content.ARMOR_SETS.get(set) + "_" + Content.ARMOR_PARTS.get(set).get(part))) {
                return false;
            }
        }
        return true;
    }

    public static Vitals.Gear gear(ServerPlayer player) {
        boolean helmet = wears(player, EquipmentSlot.HEAD, "respirator_mask") || wears(player, EquipmentSlot.HEAD, "thermal_hood")
                || wears(player, EquipmentSlot.HEAD, "abyssal_helm");
        return new Vitals.Gear(helmet, suit(player, 2), suit(player, 3));
    }

    private static void second(State state, boolean below) {
        ServerPlayer player = state.player;
        Vitals v = state.vitals;
        double y = player.getY();
        boolean thin = below && Depth.thinAir(y);
        boolean hot = below && Depth.hot(y);
        boolean crushing = below && Depth.crushing(y);
        Vitals.Gear gear = gear(player);
        if (v.wantsFilter(thin, gear) && take(player, "clean_filter")) {
            ScriptEvents.post("filter", Map.of("player", player));
            v.filter = Vitals.FILTER_SECONDS;
            give(player, "clogged_filter");
            send(player, "breathing.refill");
        }
        if (v.wantsCoolant(hot, gear) && take(player, "coolant_pack")) {
            ScriptEvents.post("coolant", Map.of("player", player));
            v.coolant = Vitals.COOLANT_SECONDS;
        }
        if (v.wantsCell(crushing, gear) && take(player, "pressure_cell")) {
            ScriptEvents.post("cell", Map.of("player", player));
            v.cell = Vitals.CELL_SECONDS;
        }
        v.second(thin, hot, crushing, gear);
        effect(player, MobEffects.MINING_FATIGUE, Vitals.strain(v.heat) - 1);
        effect(player, MobEffects.SLOWNESS, Vitals.strain(v.pressure) - 1);
        save(state);
    }

    private static void effect(ServerPlayer player, Holder<MobEffect> effect, int amplifier) {
        if (amplifier >= 0) {
            player.addEffect(new MobEffectInstance(effect, 50, Math.min(amplifier, 1), false, false, true));
        }
    }

    private static void hurt(State state, ServerLevel level) {
        Vitals v = state.vitals;
        ResourceKey<DamageType> cause = v.air <= 0 ? SUFFOCATION : Vitals.strain(v.pressure) == 3 ? CRUSHED
                : Vitals.strain(v.heat) == 3 ? HEATSTROKE : null;
        if (cause != null) {
            ScriptEvents.post("hazard", Map.of("player", state.player, "cause", cause.identifier().getPath()));
            state.player.hurtServer(level, new net.minecraft.world.damagesource.DamageSource(
                    level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(cause)), 2.0F);
        }
    }

    private static boolean take(ServerPlayer player, String item) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() == ModContent.items().get(item)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static void give(ServerPlayer player, String item) {
        ItemStack stack = new ItemStack(ModContent.items().get(item));
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, Prediction.SERVER_ONLY);
        }
    }

    private static void save(State state) {
        ServerPlayer player = state.player;
        player.entityTags().stream().filter(t -> t.startsWith(TAG)).toList().forEach(player::removeTag);
        if (!state.vitals.resting()) {
            player.addTag(TAG + state.vitals.save());
        }
    }

    /** After death: everything at rest again for the respawn. */
    private static void forget(State state) {
        breathe(state, 0);
        headlamp(state, false);
        state.vitals.load("100|0|0|0|0|0");
        save(state);
        sync(state, true);
        STATES.remove(state.player.getUUID());
    }

    private static void sync(State state, boolean safe) {
        Vitals v = state.vitals;
        // A supply is only listed while the gear that uses it is worn.
        Vitals.Gear gear = gear(state.player);
        HudPayload now = safe ? new HudPayload(100, 0, 0, 0, 0, 0)
                : new HudPayload((int) Math.ceil(v.air), (int) v.heat, (int) v.pressure, gear.filterHelmet() ? v.filter : 0,
                        gear.thermalSuit() ? v.coolant : 0, gear.abyssalSuit() ? v.cell : 0);
        if (!now.equals(state.sent)) {
            state.sent = now;
            Net.toClient(state.player, now);
        }
    }

    // ---- breathing ----

    private static void breathe(State state, int stage) {
        if (stage != state.stage) {
            if (state.stage > 0) {
                state.player.connection.send(new ClientboundStopSoundPacket(Ids.id(BREATHS[state.stage - 1]), SoundSource.PLAYERS));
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

    // ---- headlamp: an invisible light block that travels with the wearer ----

    private static void headlamp(State state, boolean on) {
        ServerPlayer player = state.player;
        ServerLevel level = (ServerLevel) player.level();
        BlockPos at = on ? player.blockPosition().above() : null;
        if (state.lamp != null && (!state.lamp.equals(at) || state.lampLevel != level)) {
            remove(state.lampLevel, state.lamp);
            state.lamp = null;
            player.entityTags().stream().filter(t -> t.startsWith(LAMP_TAG)).toList().forEach(player::removeTag);
        }
        if (at != null && state.lamp == null && level.getBlockState(at).isAir()) {
            level.setBlock(at, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13), Block.UPDATE_CLIENTS);
            state.lamp = at;
            state.lampLevel = level;
            player.addTag(LAMP_TAG + level.dimension().identifier() + "|" + at.asLong());
        }
    }

    private static void remove(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos).is(Blocks.LIGHT)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** A light left behind by a crash, remembered on the player. */
    private static void clearStrayLamp(ServerPlayer player, String tag) {
        String[] parts = tag.substring(LAMP_TAG.length()).split("\\|");
        for (ServerLevel level : player.level().getServer().getAllLevels()) {
            if (level.dimension().identifier().toString().equals(parts[0])) {
                remove(level, BlockPos.of(Long.parseLong(parts[1])));
            }
        }
        player.removeTag(tag);
    }
}
