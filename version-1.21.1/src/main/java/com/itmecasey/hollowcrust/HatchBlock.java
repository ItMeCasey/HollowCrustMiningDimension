package com.itmecasey.hollowcrust;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A shaft hatch. A player-built one opens with the bulkhead key under a finished headframe; the one in Top Camp works with
 * an empty hand. The ride itself runs on the hatch's scheduled ticks, so no loader events are needed.
 */
public final class HatchBlock extends Block {
    public HatchBlock(Properties properties) {
        super(properties);
    }

    private boolean isCampHatch() {
        return this == ModContent.blocks().get("camp_hatch");
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!isCampHatch() && stack.getItem() == ModContent.items().get("bulkhead_key")) {
            if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
                Cage.start(serverLevel, pos, serverPlayer);
            }
            return net.minecraft.world.ItemInteractionResult.SUCCESS;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!isCampHatch()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            Cage.start(serverLevel, pos, serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Cage.tick(level, pos);
    }
}
