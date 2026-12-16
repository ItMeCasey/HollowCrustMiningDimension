package com.itmecasey.hollowcrust.compat;

import com.itmecasey.hollowcrust.OreBlock;
import com.itmecasey.hollowcrust.OreTable;
import com.itmecasey.hollowcrust.WinchBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade: which ore a block holds and the pickaxe it needs, and a winch's cable. Jade finds this class by its annotation. */
@WailaPlugin
public class HollowCrustJadePlugin implements IWailaPlugin {
    private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath("hollowcrust", "block");

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        IBlockComponentProvider provider = new IBlockComponentProvider() {
            @Override
            public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
                var state = accessor.getBlockState();
                if (state.getBlock() instanceof OreBlock) {
                    OreTable.Row row = OreTable.row(state.getValue(OreBlock.SLOT));
                    if (row != null) {
                        tooltip.add(OreBlock.name(state.getValue(OreBlock.SLOT), state.getValue(OreBlock.DENSITY)));
                        tooltip.add(OreLayers.tool(row.tier()));
                    }
                } else if (state.getBlock() instanceof WinchBlock) {
                    tooltip.add(Component.translatable("info.hollowcrust.cable", state.getValue(WinchBlock.SPOOLS) * WinchBlock.PER_SPOOL));
                }
            }

            @Override
            public ResourceLocation getUid() {
                return UID;
            }
        };
        registration.registerBlockComponent(provider, Block.class);
    }
}
