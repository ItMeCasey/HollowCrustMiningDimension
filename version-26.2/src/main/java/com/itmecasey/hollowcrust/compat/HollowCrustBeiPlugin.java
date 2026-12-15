package com.itmecasey.hollowcrust.compat;

import com.itmecasey.hollowcrust.Ids;
import com.itmecasey.bei.api.BeiPlugin;
import com.itmecasey.bei.api.CardPainter;
import com.itmecasey.bei.api.CustomRecipe;
import com.itmecasey.bei.api.IBeiPlugin;
import com.itmecasey.bei.api.ICategoryRegistration;
import com.itmecasey.bei.api.IRecipeRegistration;
import com.itmecasey.bei.api.RecipeCategory;
import com.itmecasey.hollowcrust.ModContent;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** BEI: the Ore Layers category. Crafting recipes show in BEI's own category. Loaded only when BEI is installed. */
@BeiPlugin
public class HollowCrustBeiPlugin implements IBeiPlugin {
    private static RecipeCategory category;

    private static RecipeCategory category() {
        if (category == null) {
            category = RecipeCategory.builder(Ids.id("ore_layers"))
                    .title(OreLayers.title())
                    .station(OreLayers.icon())
                    .size(OreLayers.WIDTH, OreLayers.HEIGHT)
                    .input(8, 4)
                    .output(64, 4)
                    .painter(new Painter())
                    .build();
        }
        return category;
    }

    private static final class Painter implements CardPainter {
        @Override
        public void paint(GuiGraphicsExtractor graphics, CustomRecipe recipe, int mouseX, int mouseY) {
            if (recipe.data() instanceof OreLayers.Page page) {
                int row = 26;
                for (Component line : page.lines()) {
                    graphics.text(Minecraft.getInstance().font, line, 4, row, 0xFF404040, false);
                    row += 10;
                }
            }
        }
    }

    @Override
    public void registerCategories(ICategoryRegistration registration) {
        registration.register(category());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (OreLayers.Page page : OreLayers.pages()) {
            registration.add(category(), CustomRecipe.builder().id(page.id()).input(List.of(page.ore())).output(page.drop())
                    .data(page).build());
        }
    }
}
