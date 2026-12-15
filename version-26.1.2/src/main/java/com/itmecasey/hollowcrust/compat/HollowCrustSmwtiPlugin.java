package com.itmecasey.hollowcrust.compat;

import com.itmecasey.hollowcrust.OreBlock;
import com.itmecasey.hollowcrust.OreTable;
import com.itmecasey.hollowcrust.WinchBlock;
import com.itmecasey.smwti.api.CommonRegistration;
import com.itmecasey.smwti.api.ISmwtiPlugin;
import com.itmecasey.smwti.api.SmwtiPlugin;
import net.minecraft.network.chat.Component;

/** Show Me What This Is: which ore a block holds and the pickaxe it needs, and a winch's cable. Loaded only with SMWTI. */
@SmwtiPlugin
public class HollowCrustSmwtiPlugin implements ISmwtiPlugin {
    @Override
    public void register(CommonRegistration registration) {
        registration.serverBlock((tooltip, level, pos, entity, detailed) -> {
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof OreBlock) {
                OreTable.Row row = OreTable.row(state.getValue(OreBlock.SLOT));
                if (row != null) {
                    tooltip.add(Component.literal(row.name()));
                    tooltip.add(OreLayers.tool(row.tier()));
                }
            } else if (state.getBlock() instanceof WinchBlock) {
                tooltip.add(Component.translatable("info.hollowcrust.cable", state.getValue(WinchBlock.SPOOLS) * WinchBlock.PER_SPOOL));
            }
        });
    }
}
