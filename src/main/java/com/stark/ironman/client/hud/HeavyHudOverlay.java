package com.stark.ironman.client.hud;

import com.stark.ironman.client.HeavyClientEvents;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.SuitStateAttachment;
import com.stark.ironman.suit.heavy.CgsAmmoHelper;
import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.heavy.HeavyAttachmentsComponent;
import com.stark.ironman.suit.heavy.HeavyCombatController;
import com.stark.ironman.suit.heavy.HeavyStateAttachment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Renders the War Machine & Hulkbuster tactical hardware HUD card (showing installed pods,
 * Auto-Turret state, live CGS ammo counts) and the Left Alt + Scroll weapon selector strip.
 */
public final class HeavyHudOverlay {
    private static final int SLOT_SIZE = 22;
    private static final int SLOT_GAP = 4;
    private static final Map<HeavyAttachmentType, ItemStack> ICON_CACHE = new EnumMap<>(HeavyAttachmentType.class);
    private static final Map<IronManSuitTier, List<HeavyAttachmentType>> TIER_TYPES_CACHE = new EnumMap<>(IronManSuitTier.class);
    private static final Component FE_AMMO_MODE_TEXT = Component.translatable("hud.ironman.heavy.fe_ammo_mode");
    private static final Component WM_TITLE_TEXT = Component.translatable("hud.ironman.heavy.wm_title");
    private static final Component HB_TITLE_TEXT = Component.translatable("hud.ironman.heavy.hb_title");
    private static final Component NONE_INSTALLED_TEXT = Component.translatable("hud.ironman.heavy.none_installed");
    private static final Component STATION_HINT_TEXT = Component.translatable("hud.ironman.heavy.station_hint");
    private static final Component JACKHAMMER_COMBAT_PROMPT_TEXT = Component.translatable("hud.ironman.heavy.jackhammer_combat_prompt");
    private static final Component COMBAT_FIRE_PROMPT_TEXT = Component.translatable("hud.ironman.nano.combat_fire_prompt");
    private static final Component COMBAT_DEPLOY_PROMPT_TEXT = Component.translatable("hud.ironman.combat_deploy_prompt");
    private static final Component MINIGUN_PROMPT_TEXT = Component.translatable("hud.ironman.heavy.minigun_prompt");
    private static final Component FIRE_PROMPT_TEXT = Component.translatable("hud.ironman.heavy.fire_prompt");
    private static final Component COMBAT_MODE_LOCKED_TEXT = Component.translatable("hud.ironman.combat_mode_locked");
    private static final Component SELECTOR_CONTROLS_TEXT = Component.translatable("hud.ironman.heavy.selector_controls");
    private static int cachedGatlingCount = 0;
    private static int cachedRocketCount = 0;
    private static long lastAmmoScanTime = -1L;
    private static int lastAmmoPlayerId = -1;

    private HeavyHudOverlay() {
    }

    public static void resetState() {
        cachedGatlingCount = 0;
        cachedRocketCount = 0;
        lastAmmoScanTime = -1L;
        lastAmmoPlayerId = -1;
    }

    private static ItemStack cachedIcon(HeavyAttachmentType type) {
        return ICON_CACHE.computeIfAbsent(type, t -> new ItemStack(ModItems.getHeavyAttachmentItem(t).get()));
    }

    public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        SuitStateAttachment suitState = mc.player.getData(ModAttachments.SUIT_STATE);
        Optional<IronManSuitTier> tierOpt = HeavyCombatController.getHeavyChestTier(mc.player);
        if (!suitState.isHudEnabled() || tierOpt.isEmpty()) {
            return;
        }

        IronManSuitTier tier = tierOpt.get();
        HeavyAttachmentsComponent comp = HeavyCombatController.getChestComponent(mc.player);
        HeavyStateAttachment heavyState = mc.player.getData(ModAttachments.HEAVY_STATE);
        HeavyAttachmentType active = HeavyCombatController.getActiveAttachment(mc.player);
        Font font = mc.font;

        renderStatusCard(g, font, mc, tier, comp, heavyState, active);

        if (HeavyClientEvents.isSelectorVisible()) {
            renderSelectorStrip(
                    g, font,
                    mc.getWindow().getGuiScaledWidth(),
                    mc.getWindow().getGuiScaledHeight(),
                    tier, comp, heavyState, active
            );
        }
    }

    private static void renderStatusCard(
            GuiGraphics g,
            Font font,
            Minecraft mc,
            IronManSuitTier tier,
            HeavyAttachmentsComponent comp,
            HeavyStateAttachment state,
            HeavyAttachmentType active
    ) {
        int sw = mc.getWindow().getGuiScaledWidth();
        boolean warMachine = tier == IronManSuitTier.WAR_MACHINE;
        int border = warMachine ? 0xFFF59E0B : 0xFFEF4444;

        Component titleText = warMachine ? WM_TITLE_TEXT : HB_TITLE_TEXT;
        String turretBadge = (warMachine && comp.hasInstalled(HeavyAttachmentType.WM_SHOULDER_MINIGUN))
                ? (state.isAutoTurretEnabled() ? "[TURRET: ON]" : "[TURRET: OFF]")
                : "";
        int headerW = font.width(titleText) + (turretBadge.isEmpty() ? 0 : font.width(turretBadge) + 12);

        if (active == null) {
            Component c1 = NONE_INSTALLED_TEXT;
            Component c2 = STATION_HINT_TEXT;
            int cardW = Math.max(176, Math.max(headerW, Math.max(font.width(c1), font.width(c2))) + 14);
            int cardH = 44;
            int x = sw - cardW - 10;
            int y = 94;

            g.fill(x, y, x + cardW, y + cardH, 0xB810131A);
            g.renderOutline(x, y, cardW, cardH, border);
            g.fill(x, y, x + cardW, y + 1, border);
            g.drawString(font, titleText, x + 6, y + 4, border, true);
            g.drawString(font, c1, x + 6, y + 18, 0xFF94A3B8, false);
            g.drawString(font, c2, x + 6, y + 30, 0xFF64748B, false);
            return;
        }

        boolean hasCombatForm = com.stark.ironman.suit.combatmode.ManifestedForm.fromHeavy(active) != null;
        boolean combatActive = com.stark.ironman.suit.combatmode.CombatModeController.isCombatModeActive(mc.player);
        Component promptText;
        if (combatActive) {
            promptText = active == HeavyAttachmentType.HB_JACKHAMMER_ARM
                    ? JACKHAMMER_COMBAT_PROMPT_TEXT
                    : COMBAT_FIRE_PROMPT_TEXT;
        } else if (hasCombatForm) {
            promptText = COMBAT_DEPLOY_PROMPT_TEXT;
        } else {
            promptText = active == HeavyAttachmentType.WM_SHOULDER_MINIGUN
                    ? MINIGUN_PROMPT_TEXT
                    : FIRE_PROMPT_TEXT;
        }

        Component shortName = active.getShortName();
        Component ammoLine;
        if (CgsAmmoHelper.isCgsLoaded()) {
            long gameTime = mc.player.level().getGameTime();
            if (mc.player.getId() != lastAmmoPlayerId
                    || lastAmmoScanTime < 0L
                    || gameTime < lastAmmoScanTime
                    || gameTime - lastAmmoScanTime >= 4L) {
                cachedGatlingCount = CgsAmmoHelper.countGatlingRounds(mc.player);
                cachedRocketCount = CgsAmmoHelper.countRockets(mc.player);
                lastAmmoScanTime = gameTime;
                lastAmmoPlayerId = mc.player.getId();
            }
            ammoLine = warMachine
                    ? Component.translatable("hud.ironman.heavy.cgs_ammo", cachedGatlingCount, cachedRocketCount)
                    : Component.translatable("hud.ironman.heavy.cgs_rockets_only", cachedRocketCount);
        } else {
            ammoLine = FE_AMMO_MODE_TEXT;
        }

        int contentW = Math.max(
                headerW,
                Math.max(24 + Math.max(font.width(shortName), font.width(promptText)), font.width(ammoLine))
        );
        int cardW = Math.max(176, contentW + 14);
        int cardH = 54;
        int x = sw - cardW - 10;
        int y = 94;

        g.fill(x, y, x + cardW, y + cardH, 0xB810131A);
        g.renderOutline(x, y, cardW, cardH, border);
        g.fill(x, y, x + cardW, y + 1, border);

        g.drawString(font, titleText, x + 6, y + 4, border, true);
        if (!turretBadge.isEmpty()) {
            int badgeCol = state.isAutoTurretEnabled() ? 0xFF4ADE80 : 0xFF94A3B8;
            int bw = font.width(turretBadge);
            g.drawString(font, turretBadge, x + cardW - bw - 6, y + 4, badgeCol, false);
        }

        ItemStack icon = cachedIcon(active);
        g.renderItem(icon, x + 6, y + 16);
        g.drawString(font, shortName, x + 26, y + 17, active.getAccentColor(), true);
        g.drawString(font, promptText, x + 26, y + 28, 0xFFE2E8F0, false);
        g.drawString(font, ammoLine, x + 6, y + 41, 0xFFCBD5E1, false);

        if (state.getAttachmentCooldown() > 0) {
            float ratio = (float) state.getAttachmentCooldown() / Math.max(1, state.getMaxAttachmentCooldown());
            int barW = Math.round((cardW - 4) * ratio);
            g.fill(x + 2, y + cardH - 3, x + 2 + barW, y + cardH - 1, active.getAccentColor());
        }

        if (combatActive) {
            Component lockBadge = COMBAT_MODE_LOCKED_TEXT;
            int pillW = font.width(lockBadge) + 10;
            int px = x + cardW - pillW;
            int py = y + cardH + 2;
            g.fill(px, py, px + pillW, py + 12, 0xD0091814);
            g.renderOutline(px, py, pillW, 12, 0xFF38FFB8);
            g.drawString(font, lockBadge, px + 5, py + 2, 0xFF38FFB8, true);
        }
    }

    private static void renderSelectorStrip(
            GuiGraphics g,
            Font font,
            int sw,
            int sh,
            IronManSuitTier tier,
            HeavyAttachmentsComponent comp,
            HeavyStateAttachment state,
            HeavyAttachmentType active
    ) {
        List<HeavyAttachmentType> suitTypes = TIER_TYPES_CACHE.computeIfAbsent(
                tier,
                t -> Arrays.stream(HeavyAttachmentType.values()).filter(type -> type.getRequiredTier() == t).toList()
        );

        Component header = active != null
                ? active.getDisplayName()
                : NONE_INSTALLED_TEXT;
        Component hint = SELECTOR_CONTROLS_TEXT;

        int slotsRowW = suitTypes.size() * SLOT_SIZE + (suitTypes.size() - 1) * SLOT_GAP;
        int totalW = Math.max(slotsRowW + 24, Math.max(font.width(header), font.width(hint)) + 24);
        int totalH = 54;
        int x0 = (sw - totalW) / 2;
        int y0 = sh - 108;

        int accent = active != null ? active.getAccentColor() : 0xFFF59E0B;
        g.fill(x0, y0, x0 + totalW, y0 + totalH, 0xCC0D1017);
        g.renderOutline(x0, y0, totalW, totalH, accent);
        g.fill(x0, y0, x0 + totalW, y0 + 2, accent);

        int hw = font.width(header);
        g.drawString(font, header, x0 + (totalW - hw) / 2, y0 + 5, accent, true);

        int sx = x0 + (totalW - slotsRowW) / 2;
        int slotY = y0 + 18;

        for (HeavyAttachmentType type : suitTypes) {
            boolean installed = comp.hasInstalled(type);
            boolean selected = type == active;
            int drawY = selected ? slotY - 2 : slotY;
            int bg = selected ? 0xE62E2212 : (installed ? 0xB8181C24 : 0xA8111318);
            int border = selected ? type.getAccentColor() : (installed ? 0xFF64748B : 0xFF2D333B);

            g.fill(sx, drawY, sx + SLOT_SIZE, drawY + SLOT_SIZE, bg);
            g.renderOutline(sx, drawY, SLOT_SIZE, SLOT_SIZE, border);

            ItemStack stack = cachedIcon(type);
            g.renderItem(stack, sx + 3, drawY + 3);

            if (!installed) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 220);
                g.fill(sx + 1, drawY + 1, sx + SLOT_SIZE - 1, drawY + SLOT_SIZE - 1, 0xB0090B0E);
                g.drawString(font, "x", sx + SLOT_SIZE - 7, drawY + SLOT_SIZE - 9, 0xFF64748B, false);
                g.pose().popPose();
            } else if (type == HeavyAttachmentType.WM_SHOULDER_MINIGUN && state.isAutoTurretEnabled()) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 220);
                g.fill(sx + SLOT_SIZE - 6, drawY + 2, sx + SLOT_SIZE - 2, drawY + 6, 0xFF4ADE80);
                g.pose().popPose();
            }

            sx += SLOT_SIZE + SLOT_GAP;
        }

        int tw = font.width(hint);
        g.drawString(font, hint, x0 + (totalW - tw) / 2, y0 + 44, 0xFFFDE68A, false);
    }
}
