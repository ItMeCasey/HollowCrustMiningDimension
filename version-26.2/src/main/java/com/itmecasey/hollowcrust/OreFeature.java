package com.itmecasey.hollowcrust;

import com.itmecasey.hollowcrust.rules.Density;
import com.itmecasey.hollowcrust.rules.OreDef;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Grows every datapack ore's veins in a chunk, each only inside the rock of its stratum. */
public final class OreFeature extends Feature<NoneFeatureConfiguration> {
    public static final OreFeature INSTANCE = new OreFeature();

    private OreFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        int baseX = origin.getX() & ~15;
        int baseZ = origin.getZ() & ~15;
        boolean any = false;
        // Slot order, so a world seed always grows the same ores.
        for (OreTable.Entry entry : new TreeMap<>(OreTable.entries()).values()) {
            for (OreDef.Spawn spawn : entry.def().spawns()) {
                Block rock = ModContent.blocks().get(spawn.stratum());
                OreBlock ore = (OreBlock) ModContent.blocks().get(spawn.stratum() + "_ore");
                BlockState state = ore.ore(entry.row().slot(), entry.def().mask());
                for (int vein = 0; vein < spawn.weight(); vein++) {
                    int x = random.nextInt(16);
                    int y = spawn.minY() + random.nextInt(spawn.maxY() - spawn.minY());
                    int z = random.nextInt(16);
                    BlockState veined = state.setValue(OreBlock.DENSITY, Density.roll(y, random.nextDouble()));
                    any |= grow(level, random, rock, veined, baseX, baseZ, x, y, z, spawn.veinSize());
                }
            }
        }
        return any;
    }

    /** A random walk that turns rock into ore, kept inside its own chunk. */
    private static boolean grow(WorldGenLevel level, RandomSource random, Block rock, BlockState ore, int baseX, int baseZ,
            int x, int y, int z, int size) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int placed = 0;
        for (int step = 0; step < size * 3 && placed < size; step++) {
            pos.set(baseX + x, y, baseZ + z);
            if (level.getBlockState(pos).is(rock)) {
                level.setBlock(pos, ore, Block.UPDATE_CLIENTS);
                placed++;
            } else if (placed == 0) {
                return false;
            }
            switch (random.nextInt(3)) {
                case 0 -> x = Math.max(0, Math.min(15, x + (random.nextBoolean() ? 1 : -1)));
                case 1 -> y += random.nextBoolean() ? 1 : -1;
                default -> z = Math.max(0, Math.min(15, z + (random.nextBoolean() ? 1 : -1)));
            }
        }
        return placed > 0;
    }
}
