package com.itmecasey.hollowcrust;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (!Survival.breatheFromTank(serverPlayer)) {
                return InteractionResult.FAIL;
            }
            player.getCooldowns().addCooldown(player.getItemInHand(hand), 40);
            player.getItemInHand(hand).hurtAndBreak(1, player, hand);
        }
        return InteractionResult.SUCCESS;
    }
}
