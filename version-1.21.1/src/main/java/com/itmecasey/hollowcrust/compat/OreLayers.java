package com.itmecasey.hollowcrust.compat;

import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.OreBlock;
import com.itmecasey.hollowcrust.OreTable;
import com.itmecasey.hollowcrust.rules.OreDef;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The "Ore Layers" pages of the recipe viewers: each ore, what it drops, where it grows and which pickaxe it needs. */
public final class OreLayers {
    public static final int WIDTH = 194;
    public static final int HEIGHT = 66;

    /** One page. */
    public record Page(String id, ItemStack ore, ItemStack drop, List<Component> lines) {
    }

    private OreLayers() {
    }

    public static Component title() {
        return Component.translatable("viewer.hollowcrust.ore_layers");
    }

    public static ItemStack icon() {
        return new ItemStack(ModContent.items().get("mining_hammer"));
    }

    public static List<Page> pages() {
        List<Page> out = new ArrayList<>();
        List<OreTable.Row> rows = new ArrayList<>(OreTable.rows());
        rows.sort(Comparator.comparing(OreTable.Row::name));
        for (OreTable.Row row : rows) {
            ResourceLocation drop = ResourceLocation.tryParse(row.drop());
            if (drop == null || !BuiltInRegistries.ITEM.containsKey(drop)) {
                continue;
            }
            OreDef.Spawn first = row.spawns().isEmpty() ? null : row.spawns().get(0);
            String stratum = first == null ? "fractured_limestone" : first.stratum();
            int mask = 0;
            List<Component> lines = new ArrayList<>();
            lines.add(tool(row.tier()));
            for (OreDef.Spawn s : row.spawns()) {
                lines.add(Component.translatable("viewer.hollowcrust.depth",
                        Component.translatable("layer.hollowcrust." + s.stratum()), s.minY(), s.maxY()));
            }
            out.add(new Page(row.id().replace(':', '_'), OreBlock.stack(ModContent.blocks().get(stratum + "_ore"), row.slot(), mask),
                    new ItemStack(BuiltInRegistries.ITEM.get(drop)), List.copyOf(lines.subList(0, Math.min(4, lines.size())))));
        }
        return out;
    }

    public static Component tool(int tier) {
        return Component.translatable("viewer.hollowcrust.tool." + Math.max(0, Math.min(3, tier)));
    }
}
