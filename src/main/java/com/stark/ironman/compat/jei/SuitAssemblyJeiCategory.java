package com.stark.ironman.compat.jei;

import com.stark.ironman.IronManMod;
import com.stark.ironman.compat.jei.IronManJeiRecipes.SuitAssemblyEntry;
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
 * JEI category displaying multi-part Suit Assembly Station builds, blueprint benefits, FE costs,
 * and recoverable defect outcomes on Stage 3+ suits.
 */
public class SuitAssemblyJeiCategory implements IRecipeCategory<SuitAssemblyEntry> {
    public static final RecipeType<SuitAssemblyEntry> TYPE =
            RecipeType.create(IronManMod.MODID, "suit_assembly", SuitAssemblyEntry.class);

    private static final int WIDTH = 166;
    private static final int HEIGHT = 84;

    private final IDrawable icon;
    private final IDrawableAnimated arrow;

    public SuitAssemblyJeiCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.SUIT_ASSEMBLY_STATION.get()));
        this.arrow = guiHelper.createAnimatedRecipeArrow(40);
    }

    @Override
    public RecipeType<SuitAssemblyEntry> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.ironman.category.suit_assembly");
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
    public void setRecipe(IRecipeLayoutBuilder builder, SuitAssemblyEntry recipe, IFocusGroup focuses) {
        var baseSlot = builder.addInputSlot(10, 16)
                .setStandardSlotBackground()
                .addItemStacks(recipe.bases());
        IronManJeiCategoryHelper.addSlotHint(baseSlot,
                Component.translatable("jei.ironman.slot.base_armor").withStyle(ChatFormatting.AQUA));

        var coreSlot = builder.addInputSlot(30, 16)
                .setStandardSlotBackground()
                .addItemStacks(recipe.cores());
        IronManJeiCategoryHelper.addSlotHint(coreSlot,
                Component.translatable("jei.ironman.slot.energy_core").withStyle(ChatFormatting.AQUA));

        var plateSlot = builder.addInputSlot(10, 36)
                .setStandardSlotBackground()
                .addItemStacks(recipe.platings());
        IronManJeiCategoryHelper.addSlotHint(plateSlot,
                Component.translatable("jei.ironman.slot.armor_plating").withStyle(ChatFormatting.AQUA));

        var techSlot = builder.addInputSlot(30, 36)
                .setStandardSlotBackground()
                .addItemStacks(recipe.techs());
        IronManJeiCategoryHelper.addSlotHint(techSlot,
                Component.translatable("jei.ironman.slot.tech_module").withStyle(ChatFormatting.AQUA));

        if (!recipe.blueprint().isEmpty()) {
            var bpSlot = builder.addInputSlot(56, 26)
                    .setStandardSlotBackground()
                    .addItemStack(recipe.blueprint());
            IronManJeiCategoryHelper.addSlotHint(bpSlot,
                    Component.translatable("jei.ironman.slot.blueprint_optional").withStyle(ChatFormatting.GREEN));
        }

        var outputSlot = builder.addOutputSlot(114, 26)
                .setOutputSlotBackground()
                .addItemStack(recipe.output());
        IronManJeiCategoryHelper.addSlotHint(outputSlot,
                Component.translatable("jei.ironman.slot.preserves_modules").withStyle(ChatFormatting.GRAY));

        if (recipe.defectOutput() != null && recipe.failureChance() > 0.0F) {
            int pct = Math.round(recipe.failureChance() * 100.0F);
            var defectSlot = builder.addOutputSlot(140, 26)
                    .setStandardSlotBackground()
                    .addItemStack(recipe.defectOutput());
            IronManJeiCategoryHelper.addSlotHint(defectSlot,
                    Component.translatable("jei.ironman.slot.defect_output", pct).withStyle(ChatFormatting.YELLOW));
        }
    }

    @Override
    public void draw(SuitAssemblyEntry recipe, IRecipeSlotsView slotsView, GuiGraphics g, double mouseX, double mouseY) {
        IronManJeiCategoryHelper.drawCard(g, WIDTH, HEIGHT, arrow, 82, 26);

        IronManJeiCategoryHelper.drawText(
                g,
                Component.translatable(recipe.tierNameKey()),
                8,
                5,
                IronManJeiCategoryHelper.COLOR_GOLD
        );

        IronManJeiCategoryHelper.drawText(
                g,
                Component.translatable(
                        "jei.ironman.assembly.energy",
                        formatKfe(recipe.baseEnergyCost()),
                        formatKfe(recipe.blueprintEnergyCost())
                ),
                8,
                59,
                IronManJeiCategoryHelper.COLOR_CYAN
        );

        Component riskLine = recipe.failureChance() > 0.0F
                ? Component.translatable("jei.ironman.assembly.risk", Math.round(recipe.failureChance() * 100.0F))
                : Component.translatable("jei.ironman.assembly.safe");
        int riskColor = recipe.failureChance() > 0.0F ? 0xFFFBBF24 : 0xFF4ADE80;
        IronManJeiCategoryHelper.drawText(g, riskLine, 8, 70, riskColor);
    }

    private static String formatKfe(int fe) {
        if (fe % 1000 == 0) {
            return Integer.toString(fe / 1000);
        }
        return String.format(java.util.Locale.ROOT, "%.1f", fe / 1000.0F);
    }
}
