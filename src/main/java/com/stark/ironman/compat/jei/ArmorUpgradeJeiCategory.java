package com.stark.ironman.compat.jei;

import com.stark.ironman.IronManMod;
import com.stark.ironman.compat.jei.IronManJeiRecipes.ArmorUpgradeEntry;
import com.stark.ironman.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * JEI category showing modular Suit Module installation and Armor Customization presets at
 * the Suit Customization Station so pressing Uses (U) on any module or armor piece explains its effects.
 */
public class ArmorUpgradeJeiCategory implements IRecipeCategory<ArmorUpgradeEntry> {
    public static final RecipeType<ArmorUpgradeEntry> TYPE =
            RecipeType.create(IronManMod.MODID, "armor_upgrades", ArmorUpgradeEntry.class);

    private static final int WIDTH = 162;
    private static final int HEIGHT = 68;

    private final IGuiHelper guiHelper;
    private final IDrawable icon;
    private final IDrawableAnimated arrow;

    public ArmorUpgradeJeiCategory(IGuiHelper guiHelper) {
        this.guiHelper = guiHelper;
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.ARMOR_STATION.get()));
        this.arrow = guiHelper.createAnimatedRecipeArrow(40);
    }

    @Override
    public RecipeType<ArmorUpgradeEntry> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.ironman.category.armor_upgrades");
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
    public void setRecipe(IRecipeLayoutBuilder builder, ArmorUpgradeEntry recipe, IFocusGroup focuses) {
        var armorIn = builder.addInputSlot(14, 21)
                .setStandardSlotBackground()
                .addItemStacks(recipe.armorInputs());

        var modSlot = builder.addInputSlot(50, 21)
                .setStandardSlotBackground()
                .addItemStack(recipe.moduleOrCatalyst());
        IronManJeiCategoryHelper.addSlotHint(modSlot,
                Component.translatable(recipe.moduleInstall()
                        ? "jei.ironman.slot.module_install_hint"
                        : "jei.ironman.slot.customize_hint").withStyle(ChatFormatting.AQUA));

        var armorOut = builder.addOutputSlot(124, 21)
                .setOutputSlotBackground()
                .addItemStacks(recipe.armorOutputs());

        builder.createFocusLink(armorIn, armorOut);
    }

    @Override
    public void draw(ArmorUpgradeEntry recipe, IRecipeSlotsView slotsView, GuiGraphics g, double mouseX, double mouseY) {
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
                Component.translatable("jei.ironman.slot.limits"),
                8,
                55,
                IronManJeiCategoryHelper.COLOR_MUTED
        );
    }
}
