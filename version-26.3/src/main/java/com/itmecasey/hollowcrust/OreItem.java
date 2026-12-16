package com.itmecasey.hollowcrust;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;

/** An ore block in the inventory, named after the ore it holds. */
public final class OreItem extends BlockItem {
    public OreItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        BlockItemStateProperties state = stack.get(DataComponents.BLOCK_STATE);
        Integer slot = state == null ? null : state.get(OreBlock.SLOT);
        Integer density = state == null ? null : state.get(OreBlock.DENSITY);
        return slot == null ? super.getName(stack) : OreBlock.name(slot, density == null ? 0 : density);
    }
}
