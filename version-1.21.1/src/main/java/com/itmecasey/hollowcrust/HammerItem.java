package com.itmecasey.hollowcrust;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** The mining hammer: breaks the three by three face of rock around the block it mines. Sneaking mines one. */
public final class HammerItem extends net.minecraft.world.item.PickaxeItem {
    /** Set while the hammer breaks its neighbors, so they do not each swing again. */
    private static boolean swinging;

    public HammerItem(Properties properties) {
        super(net.minecraft.world.item.Tiers.DIAMOND, properties.attributes(
                net.minecraft.world.item.PickaxeItem.createAttributes(net.minecraft.world.item.Tiers.DIAMOND, 2.0F, -3.0F)));
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        boolean result = super.mineBlock(stack, level, state, pos, miner);
        if (swinging || !(miner instanceof ServerPlayer player) || player.isShiftKeyDown() || !stack.isCorrectToolForDrops(state)) {
            return result;
        }
        // The face is the one the player looks at most squarely.
        Direction.Axis axis = Direction.getNearest(player.getLookAngle().x, player.getLookAngle().y, player.getLookAngle().z).getAxis();
        swinging = true;
        try {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    BlockPos at = axis == Direction.Axis.Y ? pos.offset(a, 0, b)
                            : axis == Direction.Axis.X ? pos.offset(0, a, b) : pos.offset(a, b, 0);
                    BlockState other = level.getBlockState(at);
                    if ((a != 0 || b != 0) && !stack.isEmpty() && stack.isCorrectToolForDrops(other)
                            && other.getDestroySpeed(level, at) >= 0) {
                        player.gameMode.destroyBlock(at);
                    }
                }
            }
        } finally {
            swinging = false;
        }
        return result;
    }
}
