package com.itmecasey.hollowcrust;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** An ore block in the inventory, named after the ore it holds. */
public final class OreItem extends BlockItem {
    public OreItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        net.minecraft.nbt.CompoundTag state = stack.getTagElement("BlockStateTag");
        if (state == null || !state.contains("slot")) {
            return super.getName(stack);
        }
        try {
            return OreBlock.name(Integer.parseInt(state.getString("slot")),
                    state.contains("density") ? Integer.parseInt(state.getString("density")) : 0);
        } catch (NumberFormatException e) {
            return super.getName(stack);
        }
    }
}
