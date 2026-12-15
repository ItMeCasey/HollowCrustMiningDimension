package com.itmecasey.hollowcrust;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * The scaffolding tool: lays a deck of grates three wide and three out from the clicked face, or from the holder's feet when
 * used on thin air, taking the grates from the inventory.
 */
public final class ScaffoldingItem extends Item {
    public ScaffoldingItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        Direction face = context.getClickedFace();
        Direction out = face.getAxis().isHorizontal() ? face : player.getDirection();
        BlockPos start = context.getClickedPos().relative(face.getAxis().isHorizontal() ? face : Direction.UP);
        return deploy(context.getLevel(), player, start, out);
    }

    @Override
    public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level, Player player, InteractionHand hand) {
        Direction out = player.getDirection();
        return new net.minecraft.world.InteractionResultHolder<>(
                deploy(level, player, player.blockPosition().below().relative(out), out), player.getItemInHand(hand));
    }

    private InteractionResult deploy(Level level, Player player, BlockPos start, Direction out) {
        if (!player.mayBuild()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        Item grate = ModContent.items().get("scaffold_grate");
        var inventory = player.getInventory();
        int placed = 0;
        for (int far = 0; far < 3; far++) {
            for (int side = -1; side <= 1; side++) {
                BlockPos at = start.relative(out, far).relative(out.getClockWise(), side);
                if (!level.getBlockState(at).isAir() || !level.mayInteract(player, at)) {
                    continue;
                }
                if (!player.getAbilities().instabuild) {
                    int slot = -1;
                    for (int i = 0; i < inventory.getContainerSize() && slot < 0; i++) {
                        if (inventory.getItem(i).getItem() == grate) {
                            slot = i;
                        }
                    }
                    if (slot < 0) {
                        return placed > 0 ? InteractionResult.SUCCESS : InteractionResult.FAIL;
                    }
                    inventory.getItem(slot).shrink(1);
                }
                level.setBlock(at, ModContent.blocks().get("scaffold_grate").defaultBlockState(), Block.UPDATE_ALL);
                placed++;
            }
        }
        if (placed > 0) {
            level.playSound(null, start, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.0F, 1.2F);
        }
        return placed > 0 ? InteractionResult.SUCCESS : InteractionResult.FAIL;
    }
}
