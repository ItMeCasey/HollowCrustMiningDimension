package com.itmecasey.hollowcrust.compat;

import java.util.ArrayList;
import java.util.List;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import net.minecraft.network.chat.Component;

/** REI: the Ore Layers category. Loaded only when REI is installed. */
@REIPluginClient
public class HollowCrustReiPlugin implements REIClientPlugin {
    private static final CategoryIdentifier<PageDisplay> ORES = CategoryIdentifier.of("hollowcrust", "ore_layers");

    /** What REI shows for one ore. */
    public static final class PageDisplay extends BasicDisplay {
        private final List<Component> lines;

        PageDisplay(OreLayers.Page page) {
            super(List.of(EntryIngredient.of(EntryStacks.of(page.ore()))), List.of(EntryIngredient.of(EntryStacks.of(page.drop()))));
            this.lines = page.lines();
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return ORES;
        }

        /** These displays are only built on the client and never saved or sent. */
        @Override
        public me.shedaniel.rei.api.common.display.DisplaySerializer<? extends me.shedaniel.rei.api.common.display.Display> getSerializer() {
            return null;
        }
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new Category());
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        OreLayers.pages().forEach(page -> registry.add(new PageDisplay(page)));
    }

    private static final class Category implements DisplayCategory<PageDisplay> {
        @Override
        public CategoryIdentifier<? extends PageDisplay> getCategoryIdentifier() {
            return ORES;
        }

        @Override
        public Component getTitle() {
            return OreLayers.title();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(OreLayers.icon());
        }

        @Override
        public int getDisplayWidth(PageDisplay display) {
            return OreLayers.WIDTH + 8;
        }

        @Override
        public int getDisplayHeight() {
            return OreLayers.HEIGHT + 8;
        }

        @Override
        public List<Widget> setupDisplay(PageDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int x = bounds.x + 4;
            int y = bounds.y + 4;
            widgets.add(Widgets.createSlot(new Point(x + 4, y + 2)).entries(display.getInputEntries().get(0)).markInput());
            widgets.add(Widgets.createArrow(new Point(x + 28, y + 2)));
            widgets.add(Widgets.createSlot(new Point(x + 60, y + 2)).entries(display.getOutputEntries().get(0)).markOutput());
            int row = y + 24;
            for (Component line : display.lines) {
                widgets.add(Widgets.createLabel(new Point(x, row), line).leftAligned().noShadow().color(0xFF404040, 0xFFBBBBBB));
                row += 10;
            }
            return widgets;
        }
    }
}
