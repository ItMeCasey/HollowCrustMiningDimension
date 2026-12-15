package com.itmecasey.hollowcrust;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** The pressure tank: a few full breaths, used by hand when the filters are gone. */
public final class AirTankItem extends Item {
    public static final int BREATHS = 3;

    public AirTankItem(Properties properties) {
        super(properties.durability(BREATHS));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer) {
            if (!Survival.breatheFromTank(serverPlayer)) {
                return InteractionResultHolder.fail(held);
            }
            player.getCooldowns().addCooldown(this, 40);
            player.getItemInHand(hand).hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND);
        }
        return InteractionResultHolder.success(held);
    }
}
