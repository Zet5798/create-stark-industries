package com.stark.ironman.client.hud;

import com.stark.ironman.client.NanoClientEvents;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.SuitStateAttachment;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import com.stark.ironman.suit.nano.NanoAttachmentsComponent;
import com.stark.ironman.suit.nano.NanoCombatController;
import com.stark.ironman.suit.nano.NanoStateAttachment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.Map;

/**
 * Renders the Mark L Nanotech active arsenal strip and Apotheosis-style Left Alt + Scroll
 * quick-swap bar showing unlocked vs locked attachments, cooldowns, and active subsystems.
 */
public final class NanoHudOverlay {
    private static final int SLOT_SIZE = 22;
    private static final int SLOT_GAP = 4;
    private static final Map<NanoAttachmentType, ItemStack> ICON_CACHE = new EnumMap<>(NanoAttachmentType.class);
    private static final NanoAttachmentType[] ALL_TYPES = NanoAttachmentType.values();
    private static final Component TEXT_ARSENAL = Component.translatable("hud.ironman.nano.arsenal");
    private static final Component TEXT_NONE_UNLOCKED = Component.translatable("hud.ironman.nano.none_unlocked");
    private static final Component TEXT_ALT_HINT = Component.translatable("hud.ironman.nano.alt_hint");
    private static final Component TEXT_BLADE_COMBAT_PROMPT = Component.translatable("hud.ironman.nano.blade_combat_prompt");
    private static final Component TEXT_COMBAT_FIRE_PROMPT = Component.translatable("hud.ironman.nano.combat_fire_prompt");
    private static final Component TEXT_COMBAT_DEPLOY_PROMPT = Component.translatable("hud.ironman.combat_deploy_prompt");
    private static final Component TEXT_FIRE_PROMPT = Component.translatable("hud.ironman.nano.fire_prompt");
    private static final Component TEXT_TOGGLE_PROMPT = Component.translatable("hud.ironman.nano.toggle_prompt");
    private static final Component TEXT_COMBAT_MODE_LOCKED = Component.translatable("hud.ironman.combat_mode_locked");
    private static final Component TEXT_SELECTOR_CONTROLS = Component.translatable("hud.ironman.nano.selector_controls");

    private NanoHudOverlay() {
    }

    private static ItemStack cachedIcon(NanoAttachmentType type) {
        return ICON_CACHE.computeIfAbsent(type, t -> new ItemStack(ModItems.getNanoAttachmentItem(t).get()));
    }

    public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        SuitStateAttachment suitState = mc.player.getData(ModAttachments.SUIT_STATE);
        if (!suitState.isHudEnabled() || !NanoCombatController.hasNanotechChestplate(mc.player)) {
            return;
        }

        NanoAttachmentsComponent comp = NanoCombatController.getChestComponent(mc.player);
        NanoStateAttachment nanoState = mc.player.getData(ModAttachments.NANO_STATE);
        NanoAttachmentType active = NanoCombatController.getActiveAttachment(mc.player);
        Font font = mc.font;

        renderActiveArsenalCard(g, font, mc.getWindow().getGuiScaledWidth(), comp, nanoState, active);

        if (NanoClientEvents.isSelectorVisible()) {
            renderQuickSwapBar(
                    g, font,
                    mc.getWindow().getGuiScaledWidth(),
                    mc.getWindow().getGuiScaledHeight(),
                    comp, nanoState, active
            );
        }
    }

    private static void renderActiveArsenalCard(
            GuiGraphics g,
            Font font,
            int sw,
            NanoAttachmentsComponent comp,
            NanoStateAttachment state,
            NanoAttachmentType active
    ) {
        int badgesW = font.width("A") + font.width("S") + font.width("W") + 22;
        int headerW = font.width(TEXT_ARSENAL) + badgesW + 10;

        if (active == null) {
            int cardW = Math.max(168, Math.max(headerW, Math.max(font.width(TEXT_NONE_UNLOCKED), font.width(TEXT_ALT_HINT))) + 14);
            int cardH = 44;
            int x = sw - cardW - 10;
            int y = 94;

            g.fill(x, y, x + cardW, y + cardH, 0xB8091420);
            g.renderOutline(x, y, cardW, cardH, 0xFF2896B8);
            g.fill(x, y, x + cardW, y + 1, 0xFF56EEFF);
            g.drawString(font, TEXT_ARSENAL, x + 6, y + 4, 0xFF56EEFF, true);

            int bx = x + cardW - 6;
            bx = drawBadge(g, font, "A", bx, y + 4, state.isAegisActive(), 0xFF06B6D4);
            bx = drawBadge(g, font, "S", bx - 2, y + 4, state.isSentriesDeployed(), 0xFF38E8FF);
            drawBadge(g, font, "W", bx - 2, y + 4, state.isWingsDeployed(), 0xFFE4B956);

            g.drawString(font, TEXT_NONE_UNLOCKED, x + 6, y + 18, 0xFF94A3B8, false);
            g.drawString(font, TEXT_ALT_HINT, x + 6, y + 30, 0xFF64748B, false);
            return;
        }

        boolean combatActive = com.stark.ironman.suit.combatmode.CombatModeController
                .isCombatModeActive(Minecraft.getInstance().player);
        Component promptText;
        if (combatActive) {
            promptText = (active == NanoAttachmentType.BLADE_BUCKLER || active == NanoAttachmentType.AEGIS_SHIELD)
                    ? TEXT_BLADE_COMBAT_PROMPT
                    : TEXT_COMBAT_FIRE_PROMPT;
        } else if (com.stark.ironman.suit.combatmode.ManifestedForm.fromNano(active) != null
                || active == NanoAttachmentType.AEGIS_SHIELD) {
            promptText = TEXT_COMBAT_DEPLOY_PROMPT;
        } else {
            promptText = active.isInstantTrigger() ? TEXT_FIRE_PROMPT : TEXT_TOGGLE_PROMPT;
        }

        Component shortName = active.getShortName();
        int contentW = Math.max(headerW, 24 + Math.max(font.width(shortName), font.width(promptText)));
        int cardW = Math.max(168, contentW + 14);
        int cardH = 44;
        int x = sw - cardW - 10;
        int y = 94;

        g.fill(x, y, x + cardW, y + cardH, 0xB8091420);
        g.renderOutline(x, y, cardW, cardH, 0xFF2896B8);
        g.fill(x, y, x + cardW, y + 1, 0xFF56EEFF);

        g.drawString(font, TEXT_ARSENAL, x + 6, y + 4, 0xFF56EEFF, true);
        int bx = x + cardW - 6;
        bx = drawBadge(g, font, "A", bx, y + 4, state.isAegisActive(), 0xFF06B6D4);
        bx = drawBadge(g, font, "S", bx - 2, y + 4, state.isSentriesDeployed(), 0xFF38E8FF);
        drawBadge(g, font, "W", bx - 2, y + 4, state.isWingsDeployed(), 0xFFE4B956);

        ItemStack icon = cachedIcon(active);
        g.renderItem(icon, x + 6, y + 16);

        int accent = active.getAccentColor();
        g.drawString(font, shortName, x + 26, y + 17, accent, true);
        g.drawString(font, promptText, x + 26, y + 28, 0xFFBDEFFF, false);

        if (state.getAttachmentCooldown() > 0) {
            float ratio = (float) state.getAttachmentCooldown() / Math.max(1, state.getMaxAttachmentCooldown());
            int barW = Math.round((cardW - 4) * ratio);
            g.fill(x + 2, y + cardH - 3, x + 2 + barW, y + cardH - 1, accent);
        }

        if (combatActive) {
            int pillW = font.width(TEXT_COMBAT_MODE_LOCKED) + 10;
            int px = x + cardW - pillW;
            int py = y + cardH + 2;
            g.fill(px, py, px + pillW, py + 12, 0xD0091814);
            g.renderOutline(px, py, pillW, 12, 0xFF38FFB8);
            g.drawString(font, TEXT_COMBAT_MODE_LOCKED, px + 5, py + 2, 0xFF38FFB8, true);
        }
    }

    private static void renderQuickSwapBar(
            GuiGraphics g,
            Font font,
            int sw,
            int sh,
            NanoAttachmentsComponent comp,
            NanoStateAttachment state,
            NanoAttachmentType active
    ) {
        Component header = active != null ? active.getDisplayName() : TEXT_NONE_UNLOCKED;
        int slotsRowW = ALL_TYPES.length * SLOT_SIZE + (ALL_TYPES.length - 1) * SLOT_GAP;
        int totalW = Math.max(slotsRowW + 20, Math.max(font.width(header), font.width(TEXT_SELECTOR_CONTROLS)) + 24);
        int totalH = 54;
        int x0 = (sw - totalW) / 2;
        int y0 = sh - 108;

        g.fill(x0, y0, x0 + totalW, y0 + totalH, 0xCC060D16);
        g.renderOutline(x0, y0, totalW, totalH, 0xFF34C4E8);
        g.fill(x0, y0, x0 + totalW, y0 + 2, 0xFF56EEFF);

        // Top header bar
        int headerColor = active != null ? active.getAccentColor() : 0xFF94A3B8;
        int hw = font.width(header);
        g.drawString(font, header, x0 + (totalW - hw) / 2, y0 + 5, headerColor, true);

        int slotY = y0 + 18;
        int sx = x0 + (totalW - slotsRowW) / 2;
        for (NanoAttachmentType type : ALL_TYPES) {
            boolean unlocked = comp.hasUnlocked(type);
            boolean selected = type == active;
            boolean deployed = (type == NanoAttachmentType.NANO_WINGS && state.isWingsDeployed())
                    || (type == NanoAttachmentType.DISPLACER_SENTRIES && state.isSentriesDeployed())
                    || (type == NanoAttachmentType.AEGIS_SHIELD && state.isAegisActive());

            int drawY = selected ? slotY - 2 : slotY;
            int bg = selected ? 0xE6153348 : (unlocked ? 0xB80E1B2A : 0xA8111318);
            int border = selected ? type.getAccentColor() : (unlocked ? 0xFF3B6A88 : 0xFF2D333B);

            g.fill(sx, drawY, sx + SLOT_SIZE, drawY + SLOT_SIZE, bg);
            g.renderOutline(sx, drawY, SLOT_SIZE, SLOT_SIZE, border);

            ItemStack stack = cachedIcon(type);
            g.renderItem(stack, sx + 3, drawY + 3);

            if (!unlocked) {
                // Dark lock shroud + subtle 'x' lock indicator
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 220.0F);
                g.fill(sx + 1, drawY + 1, sx + SLOT_SIZE - 1, drawY + SLOT_SIZE - 1, 0xB0090B0E);
                g.drawString(font, "x", sx + SLOT_SIZE - 7, drawY + SLOT_SIZE - 9, 0xFF64748B, false);
                g.pose().popPose();
            } else if (deployed) {
                g.pose().pushPose();
                g.pose().translate(0.0F, 0.0F, 220.0F);
                g.fill(sx + SLOT_SIZE - 6, drawY + 2, sx + SLOT_SIZE - 2, drawY + 6, 0xFF38FFB8);
                g.pose().popPose();
            }

            sx += SLOT_SIZE + SLOT_GAP;
        }

        int tw = font.width(TEXT_SELECTOR_CONTROLS);
        g.drawString(font, TEXT_SELECTOR_CONTROLS, x0 + (totalW - tw) / 2, y0 + 44, 0xFF9CD8F2, false);
    }

    private static int drawBadge(GuiGraphics g, Font font, String label, int rightX, int y, boolean on, int onColor) {
        int w = font.width(label) + 4;
        int x = rightX - w;
        g.fill(x, y, x + w, y + 9, on ? (onColor & 0x00FFFFFF) | 0x44000000 : 0x60101620);
        g.drawString(font, label, x + 2, y + 1, on ? onColor : 0xFF475569, false);
        return x;
    }
}
