package com.itmecasey.hollowcrust;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The pulley winch. Cable spools give it length, 16 blocks each up to 64. A click with an empty hand, on the winch or on its
 * platform, sends the platform down or brings it up, and whatever stands on it goes along.
 */
public final class WinchBlock extends Block {
    public static final IntegerProperty SPOOLS = IntegerProperty.create("spools", 0, 4);
    public static final IntegerProperty MOTION = IntegerProperty.create("motion", 0, 2);
    public static final int PER_SPOOL = 16;
    /** How far under the winch the raised platform hangs, so a rider fits between them. */
    public static final int HANG = 3;
    private static final int STILL = 0;
    private static final int DOWN = 1;
    private static final int UP = 2;
    private static final int STEP_TICKS = 4;

    public WinchBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SPOOLS, 0).setValue(MOTION, STILL));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SPOOLS, MOTION);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box(1, 0, 3, 15, 16, 13);
    }

    private static Block cable() {
        return ModContent.blocks().get("winch_cable");
    }

    private static Block platform() {
        return ModContent.blocks().get("elevator_platform");
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() == ModContent.items().get("cable_spool") && state.getValue(SPOOLS) < 4) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(SPOOLS, state.getValue(SPOOLS) + 1), Block.UPDATE_ALL);
                stack.consume(1, player);
                level.playSound(null, pos, ModContent.sound("cage.creak"), SoundSource.BLOCKS, 0.7F, 1.3F);
            }
            return net.minecraft.world.ItemInteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            toggle(server, pos);
        }
        return InteractionResult.SUCCESS;
    }

    /** Stops a moving lift, raises a lowered one, lowers a raised one. */
    public void toggle(ServerLevel level, BlockPos winch) {
        BlockState state = level.getBlockState(winch);
        if (state.getValue(MOTION) != STILL) {
            level.setBlock(winch, state.setValue(MOTION, STILL), Block.UPDATE_ALL);
            return;
        }
        if (state.getValue(SPOOLS) == 0) {
            return;
        }
        BlockPos at = platformBelow(level, winch);
        if (at == null) {
            for (int i = 1; i <= HANG; i++) {
                if (!level.getBlockState(winch.below(i)).isAir()) {
                    return;
                }
            }
            for (int i = 1; i < HANG; i++) {
                level.setBlock(winch.below(i), cable().defaultBlockState(), Block.UPDATE_ALL);
            }
            at = winch.below(HANG);
            level.setBlock(at, platform().defaultBlockState(), Block.UPDATE_ALL);
        }
        int motion = at.getY() >= winch.getY() - HANG ? DOWN : UP;
        level.setBlock(winch, state.setValue(MOTION, motion), Block.UPDATE_ALL);
        level.playSound(null, winch, ModContent.sound("cage.winch"), SoundSource.BLOCKS, 0.8F, 1.0F);
        level.scheduleTick(winch, this, STEP_TICKS);
    }

    /** The platform hanging from this winch, at the end of its cable. */
    public static BlockPos platformBelow(Level level, BlockPos winch) {
        for (int i = 1; i <= 4 * PER_SPOOL + HANG; i++) {
            BlockState state = level.getBlockState(winch.below(i));
            if (state.is(platform())) {
                return winch.below(i);
            }
            if (!state.is(cable())) {
                break;
            }
        }
        return null;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int motion = state.getValue(MOTION);
        if (motion == STILL) {
            return;
        }
        BlockPos at = platformBelow(level, pos);
        if (at == null || !step(level, pos, at, motion, state.getValue(SPOOLS) * PER_SPOOL)) {
            level.setBlock(pos, state.setValue(MOTION, STILL), Block.UPDATE_ALL);
            level.playSound(null, pos, ModContent.sound("cage.gate"), SoundSource.BLOCKS, 0.5F, 1.4F);
            return;
        }
        level.scheduleTick(pos, this, STEP_TICKS);
    }

    private static boolean step(ServerLevel level, BlockPos winch, BlockPos at, int motion, int length) {
        BlockPos to = motion == DOWN ? at.below() : at.above();
        if (motion == DOWN && (winch.getY() - to.getY() > length || !level.getBlockState(to).isAir() || level.isOutsideBuildHeight(to))) {
            return false;
        }
        if (motion == UP && (to.getY() > winch.getY() - HANG || !level.getBlockState(to).is(cable()))) {
            return false;
        }
        List<Entity> riders = level.getEntities((Entity) null, new AABB(at.getX(), at.getY(), at.getZ(), at.getX() + 1,
                at.getY() + 2, at.getZ() + 1), e -> !e.isSpectator());
        int move = motion == DOWN ? -1 : 1;
        for (Entity rider : riders) {
            rider.teleportTo(rider.getX(), rider.getY() + move, rider.getZ());
            rider.fallDistance = 0;
        }
        level.setBlock(to, platform().defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(at, motion == DOWN ? cable().defaultBlockState() : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        return true;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>();
        drops.add(new ItemStack(this));
        if (state.getValue(SPOOLS) > 0) {
            drops.add(new ItemStack(ModContent.items().get("cable_spool"), state.getValue(SPOOLS)));
        }
        return drops;
    }
}
