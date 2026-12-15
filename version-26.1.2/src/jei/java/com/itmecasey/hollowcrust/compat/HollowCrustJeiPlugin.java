package com.itmecasey.hollowcrust.compat;

import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** JEI: the Ore Layers category. Loaded only when JEI is installed. */
@JeiPlugin
public class HollowCrustJeiPlugin implements IModPlugin {
    private static final IRecipeType<OreLayers.Page> TYPE = IRecipeType.create(
            Identifier.fromNamespaceAndPath("hollowcrust", "ore_layers"), OreLayers.Page.class);

    @Override
    public Identifier getPluginUid() {
        // JEI asks for this while mods are still loading; touching ModContent here would build the blocks too early.
        return Identifier.fromNamespaceAndPath("hollowcrust", "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new Category(gui.createDrawableItemStack(OreLayers.icon())));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TYPE, OreLayers.pages());
    }

    private record Category(IDrawable icon) implements IRecipeCategory<OreLayers.Page> {
        @Override
        public IRecipeType<OreLayers.Page> getRecipeType() {
            return TYPE;
        }

        @Override
        public Component getTitle() {
            return OreLayers.title();
        }

        @Override
        public int getWidth() {
            return OreLayers.WIDTH;
        }

        @Override
        public int getHeight() {
            return OreLayers.HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, OreLayers.Page page, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 8, 4).add(page.ore());
            builder.addSlot(RecipeIngredientRole.OUTPUT, 64, 4).add(page.drop());
        }

        @Override
        public void draw(OreLayers.Page page, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
            int row = 26;
            for (Component line : page.lines()) {
                graphics.text(Minecraft.getInstance().font, line, 4, row, 0xFF404040, false);
                row += 10;
            }
        }
    }
}
