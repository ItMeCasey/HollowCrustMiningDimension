package com.itmecasey.hollowcrust.mixin;

import com.itmecasey.hollowcrust.Survival;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Food does not heal a player who is out of air: its regeneration asks this first. */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "isHurt", at = @At("HEAD"), cancellable = true)
    private void hollowcrust$noRegenWithoutAir(CallbackInfoReturnable<Boolean> result) {
        if ((Object) this instanceof ServerPlayer player && Survival.suffocating(player)) {
            result.setReturnValue(false);
        }
    }
}
