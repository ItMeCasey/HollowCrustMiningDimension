package com.itmecasey.hollowcrust;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The lift's deck. A click with an empty hand runs the winch it hangs from. */
public final class PlatformBlock extends Block {
    public PlatformBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box(0, 0, 0, 16, 4, 16);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        BlockPos up = pos.above();
        while (level.getBlockState(up).is(ModContent.blocks().get("winch_cable"))) {
            up = up.above();
        }
        if (level.getBlockState(up).getBlock() instanceof WinchBlock winch) {
            if (level instanceof ServerLevel server) {
                winch.toggle(server, up);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}
