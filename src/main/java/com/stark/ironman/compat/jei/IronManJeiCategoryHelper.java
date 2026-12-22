package com.stark.ironman.compat.jei;

import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Shared drawing and tooltip helpers for Iron Man JEI recipe categories.
 */
public final class IronManJeiCategoryHelper {
    public static final int COLOR_BG = 0xFF141820;
    public static final int COLOR_BORDER = 0xFF475569;
    public static final int COLOR_GOLD = 0xFFF2CC66;
    public static final int COLOR_CYAN = 0xFF4CE8FF;
    public static final int COLOR_TEXT = 0xFFE2E8F0;
    public static final int COLOR_MUTED = 0xFF94A3B8;

    private IronManJeiCategoryHelper() {
    }

    public static void drawCard(GuiGraphics g, int width, int height, IDrawableAnimated arrow, int arrowX, int arrowY) {
        g.fill(0, 0, width, height, COLOR_BG);
        g.renderOutline(0, 0, width, height, COLOR_BORDER);
        g.fill(1, 1, width - 1, 2, COLOR_GOLD);
        g.fill(1, height - 2, width - 1, height - 1, COLOR_CYAN);
        arrow.draw(g, arrowX, arrowY);
    }

    public static void drawPlus(GuiGraphics g, IGuiHelper guiHelper, int x, int y) {
        guiHelper.getRecipePlusSign().draw(g, x, y);
    }

    public static void drawText(GuiGraphics g, Component text, int x, int y, int color) {
        Font font = Minecraft.getInstance().font;
        g.drawString(font, text, x, y, color, false);
    }

    public static void drawCenteredText(GuiGraphics g, Component text, int centerX, int y, int color) {
        Font font = Minecraft.getInstance().font;
        int w = font.width(text);
        g.drawString(font, text, centerX - w / 2, y, color, false);
    }

    public static void addSlotHint(IRecipeSlotBuilder slot, Component hint) {
        slot.addRichTooltipCallback((slotView, tooltip) -> tooltip.add(hint));
    }
}
