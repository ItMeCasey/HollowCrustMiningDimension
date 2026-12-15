package com.itmecasey.hollowcrust;

import com.itmecasey.hollowcrust.script.ScriptEvents;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** The cage ride between a surface headframe and Top Camp: darkness, rattling chain, a depth count, then arrival. */
public final class Cage {
    public static final ResourceKey<Level> DIMENSION = ResourceKey.create(Registries.DIMENSION, ModContent.id("hollow_crust"));
    /** How long the ride lasts, in ticks. */
    public static final int RIDE = 100;
    private static final String RETURN = "hollowcrust.return|";

    private static final class Ride {
        final BlockPos hatch;
        final boolean down;
        int ticks;

        Ride(BlockPos hatch, boolean down) {
            this.hatch = hatch;
            this.down = down;
        }
    }

    private static final Map<UUID, Ride> RIDES = new HashMap<>();

    private Cage() {
    }

    /**
     * A headframe is a hatch in the ground with a steel beam post four high on each corner around it, a beam between each
     * pair of posts at the top and a pulley winch in the middle above the hatch.
     */
    public static boolean headframe(Level level, BlockPos hatch) {
        Block beam = ModContent.blocks().get("steel_beam");
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0) {
                    continue;
                }
                for (int y = x != 0 && z != 0 ? 1 : 4; y <= 4; y++) {
                    if (!level.getBlockState(hatch.offset(x, y, z)).is(beam)) {
                        return false;
                    }
                }
            }
        }
        return level.getBlockState(hatch.above(4)).is(ModContent.blocks().get("pulley_winch"));
    }

    public static void start(ServerLevel level, BlockPos hatch, ServerPlayer player) {
        Ride current = RIDES.get(player.getUUID());
        if (current != null && current.hatch.equals(hatch) && player.hasEffect(MobEffects.BLINDNESS)) {
            return;
        }
        boolean down = !level.dimension().equals(DIMENSION);
        boolean camp = level.getBlockState(hatch).is(ModContent.blocks().get("camp_hatch"));
        ServerLevel below = level.getServer().getLevel(DIMENSION);
        boolean built = camp || headframe(level, hatch);
        if (below == null || !built) {
            sound(level, hatch, SoundEvents.CHAIN_STEP, 0.6F);
            return;
        }
        RIDES.put(player.getUUID(), new Ride(hatch.immutable(), down));
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, RIDE + 40, 0, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, RIDE + 40, 0, false, false, false));
        sound(level, hatch, ModContent.sound("cage.gate"), 1.0F);
        level.scheduleTick(hatch, level.getBlockState(hatch).getBlock(), 2);
    }

    static void tick(ServerLevel level, BlockPos hatch) {
        boolean again = false;
        for (Iterator<Map.Entry<UUID, Ride>> it = RIDES.entrySet().iterator(); it.hasNext(); ) {
            var entry = it.next();
            Ride ride = entry.getValue();
            if (!ride.hatch.equals(hatch)) {
                continue;
            }
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.level() != level || player.blockPosition().distSqr(hatch) > 9) {
                // Stepped off: the cage stays where it is.
                if (player != null) {
                    player.removeEffect(MobEffects.BLINDNESS);
                    player.removeEffect(MobEffects.DARKNESS);
                }
                it.remove();
                continue;
            }
            ride.ticks += 2;
            if (ride.down && ride.ticks == 20) {
                // The first trip builds the camp; by now the screen is dark, so the pause is not seen.
                TopCamp.ensure(level.getServer().getLevel(DIMENSION));
            }
            // Once the gate has shut the winch takes the load, and the cable complains half way.
            if (ride.ticks == 10) {
                sound(level, hatch, ModContent.sound("cage.winch"), 1.0F);
                sound(level, hatch, ModContent.sound("cage.rattle"), 1.0F);
            }
            if (ride.ticks == 40) {
                sound(level, hatch, ModContent.sound("cage.creak"), 1.0F);
            }
            int depth = (ride.down ? ride.ticks : RIDE - ride.ticks) * 4;
            player.sendOverlayMessage(Component.literal((ride.down ? "▼ " : "▲ ") + depth + " m"));
            if (ride.ticks >= RIDE) {
                it.remove();
                arrive(player, level, hatch, ride.down);
            } else {
                again = true;
            }
        }
        if (again) {
            level.scheduleTick(hatch, level.getBlockState(hatch).getBlock(), 2);
        }
    }

    private static void arrive(ServerPlayer player, ServerLevel from, BlockPos hatch, boolean down) {
        ServerLevel to;
        BlockPos feet;
        if (down) {
            player.entityTags().stream().filter(t -> t.startsWith(RETURN)).toList().forEach(player::removeTag);
            player.addTag(RETURN + from.dimension().identifier() + "|" + hatch.getX() + "|" + hatch.getY() + "|" + hatch.getZ());
            to = from.getServer().getLevel(DIMENSION);
            feet = new BlockPos(0, Content.CAMP_Y, Content.CAGE_Z);
        } else {
            to = from.getServer().overworld();
            feet = to.getRespawnData().pos();
            for (String tag : player.entityTags()) {
                if (tag.startsWith(RETURN)) {
                    String[] parts = tag.substring(RETURN.length()).split("\\|");
                    ServerLevel stored = from.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(parts[0])));
                    if (stored != null) {
                        to = stored;
                        feet = new BlockPos(Integer.parseInt(parts[1]), Integer.parseInt(parts[2]) + 1, Integer.parseInt(parts[3]));
                    }
                }
            }
        }
        player.teleportTo(to, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, Set.of(), 180.0F, 0.0F, true);
        player.fallDistance = 0;
        player.removeEffect(MobEffects.BLINDNESS);
        sound(to, feet, ModContent.sound("cage.arrive"), 1.0F);
        ScriptEvents.post(down ? "arrive" : "return", Map.of("player", player));
    }

    private static void sound(ServerLevel level, BlockPos pos, SoundEvent sound, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, pitch);
    }
}
