package com.itmecasey.hollowcrust;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A burning flare: it falls until it lands, lights the dark for a minute and goes out. */
public final class FlareBlock extends Block {
    /** Seconds of burning left. */
    public static final IntegerProperty FUEL = IntegerProperty.create("fuel", 0, 60);
    private static final int FALL_TICKS = 3;

    public FlareBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FUEL, 60));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FUEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box(5, 0, 5, 11, 4, 11);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!old.is(this)) {
            level.scheduleTick(pos, this, FALL_TICKS);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockPos below = pos.below();
        if (level.getBlockState(below).isAir() && !level.isOutsideBuildHeight(below)) {
            level.removeBlock(pos, false);
            level.setBlock(below, state, Block.UPDATE_ALL);
            level.scheduleTick(below, this, FALL_TICKS);
            return;
        }
        // Resting: one unit of fuel a second.
        if (state.getValue(FUEL) <= 0) {
            level.removeBlock(pos, false);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.2F);
            return;
        }
        level.setBlock(pos, state.setValue(FUEL, state.getValue(FUEL) - 1), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, 20);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5;
        double z = pos.getZ() + 0.5;
        for (int i = 0; i < 3; i++) {
            level.addParticle(ParticleTypes.FLAME, x, pos.getY() + 0.3, z, (random.nextDouble() - 0.5) * 0.04,
                    0.03 + random.nextDouble() * 0.03, (random.nextDouble() - 0.5) * 0.04);
        }
        level.addParticle(ParticleTypes.LARGE_SMOKE, x, pos.getY() + 0.6, z, 0, 0.04, 0);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return List.of();
    }
}
