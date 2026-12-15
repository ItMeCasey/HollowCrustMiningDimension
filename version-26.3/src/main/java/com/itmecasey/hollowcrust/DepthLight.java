package com.itmecasey.hollowcrust;

import com.itmecasey.hollowcrust.rules.Depth;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Which lights dim with depth, and by how much. Datapacks change the list through the block tag. */
public final class DepthLight {
    public static final TagKey<Block> DIMS = TagKey.create(Registries.BLOCK, ModContent.id("dims_with_depth"));

    private DepthLight() {
    }

    public static int emission(BlockState state, BlockGetter getter, BlockPos pos, int emission) {
        if (emission > 0 && getter instanceof Level level && level.dimension().equals(Cage.DIMENSION) && state.is(DIMS)) {
            return Depth.dim(emission, pos.getY());
        }
        return emission;
    }
}
