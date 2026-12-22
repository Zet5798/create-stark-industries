package com.stark.ironman.compat.jei;

import com.stark.ironman.IronManMod;
import com.stark.ironman.compat.jei.IronManJeiRecipes.ReactorUpgradeEntry;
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
 * JEI category for Suit Charging Station operations: Arc Reactor socket installation,
 * Capacity/Output overclock modules (4/4 max), energy cells, and fuel charging.
 */
public class ReactorUpgradeJeiCategory implements IRecipeCategory<ReactorUpgradeEntry> {
    public static final RecipeType<ReactorUpgradeEntry> TYPE =
            RecipeType.create(IronManMod.MODID, "reactor_upgrades", ReactorUpgradeEntry.class);

    private static final int WIDTH = 162;
    private static final int HEIGHT = 68;

    private final IGuiHelper guiHelper;
    private final IDrawable icon;
    private final IDrawableAnimated arrow;

    public ReactorUpgradeJeiCategory(IGuiHelper guiHelper) {
        this.guiHelper = guiHelper;
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.CHARGING_STATION.get()));
        this.arrow = guiHelper.createAnimatedRecipeArrow(40);
    }

    @Override
    public RecipeType<ReactorUpgradeEntry> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.ironman.category.reactor_upgrades");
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
    public void setRecipe(IRecipeLayoutBuilder builder, ReactorUpgradeEntry recipe, IFocusGroup focuses) {
        var targetIn = builder.addInputSlot(14, 21)
                .setStandardSlotBackground()
                .addItemStacks(recipe.targetInputs());

        builder.addInputSlot(50, 21)
                .setStandardSlotBackground()
                .addItemStacks(recipe.installItems());

        var outputSlot = builder.addOutputSlot(124, 21)
                .setOutputSlotBackground()
                .addItemStacks(recipe.upgradedOutputs());

        if (recipe.linkTargetToOutput() && recipe.targetInputs().size() == recipe.upgradedOutputs().size()) {
            builder.createFocusLink(targetIn, outputSlot);
        }
    }

    @Override
    public void draw(ReactorUpgradeEntry recipe, IRecipeSlotsView slotsView, GuiGraphics g, double mouseX, double mouseY) {
        IronManJeiCategoryHelper.drawCard(g, WIDTH, HEIGHT, arrow, 82, 21);
        IronManJeiCategoryHelper.drawPlus(g, guiHelper, 34, 22);

        IronManJeiCategoryHelper.drawText(
                g,
                Component.translatable(recipe.headlineKey()),
                8,
                5,
                IronManJeiCategoryHelper.COLOR_GOLD
        );
        IronManJeiCategoryHelper.drawText(
                g,
                Component.translatable(recipe.detailKey()),
                8,
                44,
                IronManJeiCategoryHelper.COLOR_CYAN
        );
        IronManJeiCategoryHelper.drawText(
                g,
                Component.translatable("jei.ironman.reactor.station_hint"),
                8,
                55,
                IronManJeiCategoryHelper.COLOR_MUTED
        );
    }
}
