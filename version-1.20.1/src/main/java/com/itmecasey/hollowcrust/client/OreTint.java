package com.itmecasey.hollowcrust.client;

import com.itmecasey.hollowcrust.OreBlock;
import com.itmecasey.hollowcrust.OreTable;
import net.minecraft.client.color.block.BlockColor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Colors an ore's greyscale vein with the ore's own color. */
public final class OreTint implements BlockColor {
    @Override
    public int getColor(BlockState state, BlockAndTintGetter level, BlockPos pos, int tintIndex) {
        OreTable.Row row = OreTable.row(state.getValue(OreBlock.SLOT));
        return 0xFF000000 | (row == null ? 0xC0C0C0 : row.tint());
    }
}
