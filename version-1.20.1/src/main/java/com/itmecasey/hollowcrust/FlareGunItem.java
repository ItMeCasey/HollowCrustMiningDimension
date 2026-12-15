package com.itmecasey.hollowcrust;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Fires a flare shell where the holder looks, up to 48 blocks; it falls from there and burns where it lands. */
public final class FlareGunItem extends Item {
    private static final double RANGE = 48;

    public FlareGunItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResultHolder.success(held);
        }
        int shell = -1;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && shell < 0; i++) {
            if (inventory.getItem(i).getItem() == ModContent.items().get("flare_shell")) {
                shell = i;
            }
        }
        if (shell < 0 && !player.getAbilities().instabuild) {
            return InteractionResultHolder.fail(held);
        }
        HitResult hit = player.pick(RANGE, 1.0F, false);
        BlockPos at = hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                ? block.getBlockPos().relative(block.getDirection())
                : BlockPos.containing(hit.getLocation());
        if (!level.getBlockState(at).isAir()) {
            return InteractionResultHolder.fail(held);
        }
        level.setBlock(at, ModContent.blocks().get("flare").defaultBlockState(), Block.UPDATE_ALL);
        if (!player.getAbilities().instabuild) {
            inventory.getItem(shell).shrink(1);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0F, 0.8F);
        player.getCooldowns().addCooldown(this, 20);
        return InteractionResultHolder.success(held);
    }
}
