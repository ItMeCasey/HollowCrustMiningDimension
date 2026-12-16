package com.itmecasey.hollowcrust.mixin;

import com.itmecasey.hollowcrust.DepthLight;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Light sources burn weaker the deeper they are in the Hollow Crust. Both places the block light engine asks a block how
 * bright it is are redirected, so client and server agree.
 */
@Mixin(BlockLightEngine.class)
public abstract class BlockLightEngineMixin {
    @Redirect(method = {"getEmission", "lambda$propagateLightSources$0", "m_284436_", "m_284140_"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getLightEmission(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)I"))
    private int hollowcrust$dimWithDepth(BlockState state, BlockGetter level, BlockPos pos) {
        return DepthLight.emission(state, level, pos, state.getLightEmission(level, pos));
    }
}
