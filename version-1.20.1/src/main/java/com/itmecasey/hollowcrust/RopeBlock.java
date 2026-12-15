package com.itmecasey.hollowcrust;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The anchor rope. Placing one drops a climbable rope up to 64 blocks; a click with an empty hand reels the whole rope back.
 * Only the anchored top gives the item back, so a rope is never worth more than it cost.
 */
public final class RopeBlock extends Block {
    public static final BooleanProperty ANCHOR = BooleanProperty.create("anchor");
    public static final int LENGTH = 64;

    public RopeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ANCHOR, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ANCHOR);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box(6, 0, 6, 10, 16, 10);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide()) {
            drop(level, pos);
        }
    }

    /** Anchors the rope at {@code top} and lets it fall. Returns how many blocks long it is. */
    public int drop(Level level, BlockPos top) {
        level.setBlock(top, defaultBlockState().setValue(ANCHOR, true), Block.UPDATE_ALL);
        int length = 1;
        while (length < LENGTH && level.getBlockState(top.below(length)).isAir() && !level.isOutsideBuildHeight(top.below(length))) {
            level.setBlock(top.below(length), defaultBlockState(), Block.UPDATE_ALL);
            length++;
        }
        return length;
    }

    /** Takes down the rope that {@code pos} is part of. Returns false if it has no anchor above. */
    public boolean reel(Level level, BlockPos pos) {
        BlockPos top = pos;
        while (level.getBlockState(top).is(this) && !level.getBlockState(top).getValue(ANCHOR)) {
            top = top.above();
        }
        if (!level.getBlockState(top).is(this)) {
            return false;
        }
        for (int i = LENGTH; i >= 0; i--) {
            if (level.getBlockState(top.below(i)).is(this)) {
                level.removeBlock(top.below(i), false);
            }
        }
        return true;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide() && reel(level, pos) && !player.getAbilities().instabuild) {
            player.getInventory().add(new ItemStack(this));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // Cut anywhere, the rope below the cut falls away.
        for (int i = 1; i <= LENGTH && level.getBlockState(pos.below(i)).is(this); i++) {
            level.removeBlock(pos.below(i), false);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return state.getValue(ANCHOR) ? List.of(new ItemStack(this)) : List.of();
    }
}
