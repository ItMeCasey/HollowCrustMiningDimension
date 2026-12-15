package com.itmecasey.hollowcrust.client;

import com.itmecasey.hollowcrust.OreBlock;
import com.itmecasey.hollowcrust.OreTable;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import java.util.Set;

/** Colors an ore's greyscale vein with the ore's own color. */
public final class OreTint implements BlockTintSource {
    @Override
    public int color(BlockState state) {
        OreTable.Row row = OreTable.row(state.getValue(OreBlock.SLOT));
        return 0xFF000000 | (row == null ? 0xC0C0C0 : row.tint());
    }

    @Override
    public Set<Property<?>> relevantProperties() {
        return Set.of(OreBlock.SLOT);
    }
}
