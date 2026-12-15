package com.itmecasey.hollowcrust;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** The explosive charge: planted against the face that was clicked. */
public final class ChargeItem extends Item {
    public ChargeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        if (!level.getBlockState(at).isAir() || context.getPlayer() == null || !context.getPlayer().mayBuild()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(at, ModContent.blocks().get("planted_charge").defaultBlockState(), Block.UPDATE_ALL);
            if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
