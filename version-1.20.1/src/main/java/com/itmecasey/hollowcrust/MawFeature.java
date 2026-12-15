package com.itmecasey.hollowcrust;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Maw: an eight sided shaft through every layer under Top Camp. Newer versions cut it with a density function; this
 * version cuts it chunk by chunk with a feature, from just above the floor to just under the roof.
 */
public final class MawFeature extends Feature<NoneFeatureConfiguration> {
    public static final MawFeature INSTANCE = new MawFeature();
    private static final int LOW = -487;
    private static final int HIGH = 487;

    private MawFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /** Whether this column belongs to the shaft; the same shape the camp is built around. */
    public static boolean inside(int x, int z) {
        return Math.abs(x) <= Content.MAW && Math.abs(z) <= Content.MAW && Math.abs(x) + Math.abs(z) <= 17;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        int baseX = context.origin().getX() & ~15;
        int baseZ = context.origin().getZ() & ~15;
        boolean any = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                if (!inside(baseX + x, baseZ + z)) {
                    continue;
                }
                for (int y = LOW; y <= HIGH; y++) {
                    pos.set(baseX + x, y, baseZ + z);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                        any = true;
                    }
                }
            }
        }
        return any;
    }
}
