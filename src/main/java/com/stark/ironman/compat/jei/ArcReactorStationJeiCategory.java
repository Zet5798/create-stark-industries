package com.stark.ironman.compat.jei;

import com.stark.ironman.IronManMod;
import com.stark.ironman.compat.jei.IronManJeiRecipes.ArcReactorSynthesisEntry;
import com.stark.ironman.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * JEI category documenting Mk I and Mk II Arc Reactor synthesis inside the Arc Reactor Assembly Station.
 */
public class ArcReactorStationJeiCategory implements IRecipeCategory<ArcReactorSynthesisEntry> {
    public static final RecipeType<ArcReactorSynthesisEntry> TYPE =
            RecipeType.create(IronManMod.MODID, "arc_reactor_synthesis", ArcReactorSynthesisEntry.class);

    private static final int WIDTH = 156;
    private static final int HEIGHT = 68;

    private final IDrawable icon;
    private final IDrawableAnimated arrow;

    public ArcReactorStationJeiCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.ARC_REACTOR_STATION.get()));
        this.arrow = guiHelper.createAnimatedRecipeArrow(40);
    }

    @Override
    public RecipeType<ArcReactorSynthesisEntry> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.ironman.category.arc_reactor_station");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ArcReactorSynthesisEntry recipe, IFocusGroup focuses) {
        builder.addInputSlot(30, 14)
                .setStandardSlotBackground()
                .addItemStacks(recipe.cores());

        builder.addInputSlot(12, 36)
                .setStandardSlotBackground()
                .addItemStacks(recipe.catalysts());

        builder.addInputSlot(48, 36)
                .setStandardSlotBackground()
                .addItemStacks(recipe.crystals());

        builder.addOutputSlot(118, 25)
                .setOutputSlotBackground()
                .addItemStack(recipe.output());
    }

    @Override
    public void draw(ArcReactorSynthesisEntry recipe, IRecipeSlotsView slotsView, GuiGraphics g, double mouseX, double mouseY) {
        IronManJeiCategoryHelper.drawCard(g, WIDTH, HEIGHT, arrow, 78, 25);

        IronManJeiCategoryHelper.drawText(
                g,
                Component.translatable(recipe.detailKey()),
                8,
                4,
                IronManJeiCategoryHelper.COLOR_GOLD
        );
        IronManJeiCategoryHelper.drawText(
                g,
                Component.translatable("jei.ironman.arc_station.fe_cost", recipe.totalEnergyCost()),
                74,
                55,
                IronManJeiCategoryHelper.COLOR_CYAN
        );
    }
}
