package com.stark.ironman.client.hud;

import com.stark.ironman.client.ModKeybinds;
import com.stark.ironman.client.audio.JarvisClientPlayer;
import com.stark.ironman.config.IronManClientConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitHelper;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCombatController;
import com.stark.ironman.suit.SuitCombatController.SuitCapabilitiesView;
import com.stark.ironman.suit.SuitCustomizationHelper;
import com.stark.ironman.suit.SuitStateAttachment;
import com.stark.ironman.suit.SuitTargetingHelper;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Capability-true Iron Man HUD overlay tailored dynamically to each generation
 * (Mark I mechanical gauges vs Stage 2 flight/repulsors vs Stage 3 Unibeam/Targeting
 * vs War Machine ordnance vs Hulkbuster siege vs Nanotech matrix).
 */
public final class IronManHudOverlay {
    private record HudLine(String text, int color) {
    }

    private record HudTheme(String shortHeader, int accentColor, int cornerTrimColor, int bgTint, boolean doubleFrame) {
    }

    private static int lastTrackedHurtTime = 0;
    private static int impactFlashTicks = 0;
    private static boolean wasVisorClosedLastFrame = false;
    private static int visorBootGlintTicks = 0;
    private static long lastVisorAnimGameTime = -1L;
    private static int cachedCrosshairTargetId = -1;
    private static double cachedCrosshairDistance = 0.0D;
    private static long lastCrosshairScanGameTime = -1L;
    private static int lastCrosshairScanPlayerId = -1;

    private IronManHudOverlay() {
    }

    public static void resetState() {
        lastTrackedHurtTime = 0;
        impactFlashTicks = 0;
        wasVisorClosedLastFrame = false;
        visorBootGlintTicks = 0;
        lastVisorAnimGameTime = -1L;
        clearCrosshairCache();
    }

    private static void clearCrosshairCache() {
        cachedCrosshairTargetId = -1;
        cachedCrosshairDistance = 0.0D;
        lastCrosshairScanGameTime = -1L;
        lastCrosshairScanPlayerId = -1;
    }

    public static void render(GuiGraphics g, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) {
            return;
        }

        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (!(helmet.getItem() instanceof IronManArmorItem helmetItem) || IronManArmorItem.isHelmetOpen(helmet)) {
            wasVisorClosedLastFrame = false;
            clearCrosshairCache();
            return;
        }

        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (!state.isHudEnabled()) {
            wasVisorClosedLastFrame = false;
            clearCrosshairCache();
            return;
        }

        SuitCapabilitiesView caps = SuitCombatController.resolveCapabilities(player);
        SuitColorPreset preset = SuitCustomizationHelper.getColorPreset(helmet);
        HudTheme theme = resolveHudTheme(caps.primaryTier(), preset);

        int screenW = g.guiWidth();
        int screenH = g.guiHeight();
        Font font = mc.font;
        boolean compact = SuitCustomizationHelper.isCompactHud(helmet);

        int marginX = IronManClientConfig.getHudHorizontalMargin();
        int marginY = IronManClientConfig.getHudVerticalMargin();
        float hudOpacity = IronManClientConfig.getHudOpacity();

        renderVisorTelemetryEffects(g, font, player, screenW, screenH, theme, hudOpacity);

        int cornerCol = scaleAlpha((0x55 << 24) | (theme.accentColor() & 0x00FFFFFF), hudOpacity);
        drawVisorCorners(g, screenW, screenH, cornerCol, scaleAlpha(theme.cornerTrimColor(), hudOpacity));

        renderPowerAndVitalsPanel(g, font, player, caps, theme, compact, marginX, marginY, hudOpacity);
        renderCapabilitySystemsPanel(g, font, player, caps, state, screenW, theme, compact, marginX, marginY, hudOpacity);
        renderTargetingReticle(g, font, player, caps, state, screenW, screenH, theme);
        renderJarvisSubtitle(g, font, screenW, screenH, theme, hudOpacity);
    }

    private static HudTheme resolveHudTheme(IronManSuitTier primary, SuitColorPreset preset) {
        if (primary.supportsColorPresets() && preset != SuitColorPreset.CLASSIC) {
            return new HudTheme(
                    preset.getId().replace('_', ' ').toUpperCase(Locale.ROOT),
                    preset.getHudAccentColor(),
                    preset.getSecondaryColor(),
                    0xAA0A0F17,
                    primary.getStage() >= 3
            );
        }
        return switch (primary) {
            case PROTOTYPE -> new HudTheme("MK I // PROTOTYPE", 0xFFE69F45, 0xFF9E5A38, 0xB814100D, false);
            case MARK_II -> new HudTheme("MK II // FLIGHT PROTO", 0xFF9CD4FF, 0xFF8CA0B6, 0xAA0E1520, false);
            case POWERED -> new HudTheme("MK III // POWERED", 0xFF74ECFF, 0xFFD8A22C, 0xAA0A0F17, false);
            case MARK_V -> new HudTheme("MK V // AGILE FRAME", 0xFFFF7A7A, 0xFFD4DCE4, 0xAA160D10, false);
            case ADVANCED -> new HudTheme("MK VI+ // ADVANCED", 0xFF38E8FF, 0xFFD8A22C, 0xAA09131C, true);
            case WAR_MACHINE -> new HudTheme("WAR MACHINE // ORDNANCE", 0xFFFF5555, 0xFF9CA3AF, 0xB0141012, true);
            case HULKBUSTER -> new HudTheme("HULKBUSTER // SIEGE", 0xFFFFAA33, 0xFFB62024, 0xB018120B, true);
            case NANOTECH -> new HudTheme("MK L // NANOTECH MATRIX", 0xFF60F8FF, 0xFFE4B956, 0xAA08141E, true);
        };
    }

    private static void drawVisorCorners(GuiGraphics g, int w, int h, int color, int trimColor) {
        int pad = 8;
        int len = 20;
        g.fill(pad, pad, pad + len, pad + 2, color);
        g.fill(pad, pad, pad + 2, pad + len, color);
        g.fill(pad + 3, pad + 3, pad + 5, pad + 5, trimColor);

        g.fill(w - pad - len, pad, w - pad, pad + 2, color);
        g.fill(w - pad - 2, pad, w - pad, pad + len, color);
        g.fill(w - pad - 5, pad + 3, w - pad - 3, pad + 5, trimColor);

        g.fill(pad, h - pad - 2, pad + len, h - pad, color);
        g.fill(pad, h - pad - len, pad + 2, h - pad, color);
        g.fill(pad + 3, h - pad - 5, pad + 5, h - pad - 3, trimColor);

        g.fill(w - pad - len, h - pad - 2, w - pad, h - pad, color);
        g.fill(w - pad - 2, h - pad - len, w - pad, h - pad, color);
        g.fill(w - pad - 5, h - pad - 5, w - pad - 3, h - pad - 3, trimColor);
    }

    private static void drawIndustrialFrame(GuiGraphics g, int x, int y, int w, int h, HudTheme theme, float opacity) {
        int frameColor = scaleAlpha((0xCC << 24) | (theme.accentColor() & 0x00FFFFFF), opacity);
        g.fill(x, y, x + w, y + h, scaleAlpha(theme.bgTint(), opacity));
        g.fill(x + 1, y + 1, x + w - 1, y + 14, scaleAlpha(0x4416202C, opacity));
        g.renderOutline(x, y, w, h, frameColor);
        if (theme.doubleFrame()) {
            g.renderOutline(x - 2, y - 2, w + 4, h + 4, scaleAlpha((0x55 << 24) | (theme.cornerTrimColor() & 0x00FFFFFF), opacity));
        }
        int c = scaleAlpha(theme.cornerTrimColor(), opacity);
        g.fill(x + 1, y + 1, x + 3, y + 3, c);
        g.fill(x + w - 3, y + 1, x + w - 1, y + 3, c);
        g.fill(x + 1, y + h - 3, x + 3, y + h - 1, c);
        g.fill(x + w - 3, y + h - 3, x + w - 1, y + h - 1, c);
    }

    private static int scaleAlpha(int argb, float opacity) {
        int a = (argb >>> 24) & 0xFF;
        int scaledA = Math.max(0, Math.min(255, Math.round(a * opacity)));
        return (scaledA << 24) | (argb & 0x00FFFFFF);
    }

    private static void renderPowerAndVitalsPanel(
            GuiGraphics g,
            Font font,
            LocalPlayer player,
            SuitCapabilitiesView caps,
            HudTheme theme,
            boolean compact,
            int x,
            int y,
            float opacity
    ) {
        int w = compact ? 142 : 168;
        int h = compact ? 38 : 66;

        drawIndustrialFrame(g, x, y, w, h, theme, opacity);
        g.drawString(font, theme.shortHeader(), x + 6, y + 5, theme.accentColor(), false);

        int energy = SuitEnergyHelper.getTotalEquippedEnergy(player);
        int maxEnergy = Math.max(1, SuitEnergyHelper.getTotalEquippedMaxEnergy(player));
        float pct = Math.min(1.0F, (float) energy / maxEnergy);

        int barX = x + 6;
        int barY = y + 17;
        int barW = w - 12;
        g.fill(barX, barY, barX + barW, barY + 6, 0xFF0A0D12);
        int barColor = pct < 0.15F ? 0xFFFF4444 : (pct < 0.35F ? 0xFFFFB020 : theme.accentColor());
        int filledW = Math.round(barW * pct);
        if (filledW > 0) {
            g.fill(barX, barY, barX + filledW, barY + 6, barColor);
            g.fill(barX, barY, barX + filledW, barY + 1, 0x55FFFFFF);
        }
        for (int i = 1; i < 10; i++) {
            int sx = barX + (barW * i) / 10;
            g.fill(sx, barY, sx + 1, barY + 6, 0xCC06090F);
        }

        g.drawString(font, String.format(Locale.ROOT, "PWR %d%% (%s)", Math.round(pct * 100.0F), compactFe(energy)),
                x + 6, y + 26, 0xFFE2E8F0, false);

        if (!compact) {
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            Optional<IronManSuitTier> chestTier = IronManSuitHelper.getPieceTier(player, EquipmentSlot.CHEST);
            if (!chest.isEmpty() && chestTier.isPresent() && chestTier.get().getStage() >= 2 && SuitEnergyHelper.getReactorTier(chest) == 0) {
                g.drawString(font, "ALERT: NO ARC REACTOR", x + 6, y + 38, 0xFFFF4D4D, false);
            } else {
                g.drawString(font, String.format(Locale.ROOT, "HP %.1f/%.0f  ARM %d", player.getHealth(), player.getMaxHealth(), player.getArmorValue()),
                        x + 6, y + 38, 0xFF94A3B8, false);
            }
            int pieces = IronManSuitHelper.countEquippedPieces(player);
            String extra = caps.primaryTier().isNanotech() ? " | NANO: REPAIR"
                    : (caps.primaryTier().isHeavyOrdnance() ? " | SPLASH" : "");
            g.drawString(font, "PIECES: " + pieces + "/4" + extra, x + 6, y + 51, theme.cornerTrimColor(), false);
        }
    }

    private static void renderCapabilitySystemsPanel(
            GuiGraphics g,
            Font font,
            LocalPlayer player,
            SuitCapabilitiesView caps,
            SuitStateAttachment state,
            int screenW,
            HudTheme theme,
            boolean compact,
            int marginX,
            int marginY,
            float opacity
    ) {
        List<HudLine> lines = buildCapabilityLines(player, caps, state, theme, compact);
        int w = compact ? 138 : 168;
        int h = Math.max(30, 12 + lines.size() * 12);
        int x = screenW - w - marginX;
        int y = marginY;

        drawIndustrialFrame(g, x, y, w, h, theme, opacity);
        for (int i = 0; i < lines.size(); i++) {
            HudLine line = lines.get(i);
            g.drawString(font, line.text(), x + 6, y + 6 + i * 12, line.color(), false);
        }
    }

    private static List<HudLine> buildCapabilityLines(
            LocalPlayer player,
            SuitCapabilitiesView caps,
            SuitStateAttachment state,
            HudTheme theme,
            boolean compact
    ) {
        List<HudLine> lines = new ArrayList<>();

        if (!caps.canFly() && !caps.canRepulsor() && !caps.canGroundPound() && !caps.canUnibeam()) {
            lines.add(new HudLine("MECH EXOSKELETON", theme.accentColor()));
            lines.add(new HudLine("OPTICS: NIGHT VISION", 0xFF4ADE80));
            if (!compact) {
                Optional<IronManSuitTier> chest = IronManSuitHelper.getPieceTier(player, EquipmentSlot.CHEST);
                if (chest.isPresent() && chest.get().getStage() == 1) {
                    lines.add(new HudLine("SERVOS: GROUND ASSIST", 0xFFCBD5E1));
                    String flamerKey = ModKeybinds.FIRE_REPULSOR.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
                    String flamerStr = state.getRepulsorCooldown() > 0
                            ? String.format(Locale.ROOT, "FLAMER: %.1fs", state.getRepulsorCooldown() / 20.0F)
                            : "FLAMER: READY [" + flamerKey + "]";
                    lines.add(new HudLine(flamerStr, state.getRepulsorCooldown() > 0 ? 0xFFFBBF24 : 0xFFFF8A3D));
                } else {
                    lines.add(new HudLine("THRUST/ARMS: MISSING SUIT", 0xFF94A3B8));
                }
            }
            return lines;
        }

        if (caps.canFly()) {
            String flightStatus = state.isAutoDescending()
                    ? "FLT: AUTO-DESCENT"
                    : (state.isFlightActive() ? "FLT: ACTIVE" : "FLT: STANDBY");
            int flightCol = state.isAutoDescending() ? 0xFFFF5555 : (state.isFlightActive() ? 0xFF4ADE80 : 0xFF94A3B8);
            lines.add(new HudLine(flightStatus, flightCol));

            String speedName = switch (state.getSpeedTier()) {
                case SuitStateAttachment.SPEED_PRECISION -> "PREC";
                case SuitStateAttachment.SPEED_SUPERSONIC -> "MACH";
                default -> "CRUISE";
            };
            double speedMps = player.getDeltaMovement().length() * 20.0D;
            lines.add(new HudLine(
                    String.format(Locale.ROOT, "%s | %.1fm/s | %s", speedName, speedMps, state.isHoverMode() ? "HVR" : "GLD"),
                    0xFFE2E8F0
            ));
        } else {
            lines.add(new HudLine("FLT: BOOTS REQ (STAGE 2)", 0xFF94A3B8));
        }

        if (caps.canRepulsor()) {
            String activeWpn = switch (state.getSelectedWeapon()) {
                case 1 -> caps.canUnibeam() ? "UNIBEAM" : "REPULSOR";
                case 2 -> caps.canGroundPound() ? "GROUND POUND" : "REPULSOR";
                default -> caps.primaryTier().isHeavyOrdnance() ? "ORDNANCE REP." : "REPULSOR";
            };
            lines.add(new HudLine("WPN: " + activeWpn, theme.accentColor()));
        }

        if (!compact) {
            if (caps.canUnibeam()) {
                String uniKey = ModKeybinds.ACTIVATE_UNIBEAM.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
                String uniStr = state.getUnibeamCooldown() > 0
                        ? String.format(Locale.ROOT, "UNIBEAM: %.1fs", state.getUnibeamCooldown() / 20.0F)
                        : "UNIBEAM: READY [" + uniKey + "]";
                int uniCol = state.getUnibeamCooldown() > 0 ? 0xFFFBBF24 : 0xFF38E8FF;
                lines.add(new HudLine(uniStr, uniCol));
            }

            if (caps.canGroundPound()) {
                String gpKey = ModKeybinds.GROUND_POUND.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
                String label = caps.primaryTier().isSiegeHeavy() ? "SEISMIC" : "GND POUND";
                String gpStr = player.onGround() ? label + ": AIRBORNE" : label + ": READY [" + gpKey + "]";
                lines.add(new HudLine(gpStr, player.onGround() ? 0xFF94A3B8 : 0xFF4ADE80));
            }
        }
        return lines;
    }

    private static void renderTargetingReticle(
            GuiGraphics g,
            Font font,
            LocalPlayer player,
            SuitCapabilitiesView caps,
            SuitStateAttachment state,
            int screenW,
            int screenH,
            HudTheme theme
    ) {
        int cx = screenW / 2;
        int cy = screenH / 2;

        int br = theme.doubleFrame() ? 14 : 12;
        int col = (0xBB << 24) | (theme.accentColor() & 0x00FFFFFF);
        int trim = (0xCC << 24) | (theme.cornerTrimColor() & 0x00FFFFFF);

        g.fill(cx - br, cy - br, cx - br + 4, cy - br + 1, col);
        g.fill(cx - br, cy - br, cx - br + 1, cy - br + 4, col);
        g.fill(cx + br - 4, cy - br, cx + br, cy - br + 1, col);
        g.fill(cx + br - 1, cy - br, cx + br, cy - br + 4, col);
        g.fill(cx - br, cy + br - 1, cx - br + 4, cy + br, col);
        g.fill(cx - br, cy + br - 4, cx + 1 - br, cy + br, col);
        g.fill(cx + br - 4, cy + br - 1, cx + br, cy + br, col);
        g.fill(cx + br - 1, cy + br - 4, cx + br, cy + br, col);
        g.fill(cx - br - 4, cy, cx - br - 1, cy + 1, trim);
        g.fill(cx + br + 1, cy, cx + br + 4, cy + 1, trim);

        if (!caps.canBasicScan()) {
            return;
        }

        LivingEntity target = null;
        double distance = 0.0D;
        boolean locked = false;

        if (caps.canEnhancedTargeting()) {
            LivingEntity lockedEntity = SuitTargetingHelper.resolveLockedTarget(player, state.getLockedTargetEntityId(), 48.0D);
            if (lockedEntity != null) {
                target = lockedEntity;
                distance = player.distanceTo(lockedEntity);
                locked = true;
            }
        }

        if (target == null) {
            long gameTime = player.level().getGameTime();
            if (player.getId() != lastCrosshairScanPlayerId
                    || lastCrosshairScanGameTime < 0L
                    || gameTime < lastCrosshairScanGameTime
                    || gameTime - lastCrosshairScanGameTime >= 2L) {
                SuitTargetingHelper.TargetScanResult scan =
                        SuitTargetingHelper.scanCrosshairTarget(player, SuitTargetingHelper.DEFAULT_SCAN_RANGE);
                if (scan != null && scan.target() != null && scan.target().isAlive()) {
                    cachedCrosshairTargetId = scan.target().getId();
                    cachedCrosshairDistance = scan.distance();
                } else {
                    cachedCrosshairTargetId = -1;
                    cachedCrosshairDistance = 0.0D;
                }
                lastCrosshairScanGameTime = gameTime;
                lastCrosshairScanPlayerId = player.getId();
            }
            if (cachedCrosshairTargetId >= 0) {
                Entity cachedEntity = player.level().getEntity(cachedCrosshairTargetId);
                if (cachedEntity instanceof LivingEntity living && living.isAlive()) {
                    target = living;
                    distance = cachedCrosshairDistance;
                } else {
                    cachedCrosshairTargetId = -1;
                    cachedCrosshairDistance = 0.0D;
                }
            }
        }

        if (target != null) {
            String tag = (locked ? "[LOCKED] " : "") + target.getName().getString();
            String stats = String.format(Locale.ROOT, "%.1fm | HP %.1f/%.0f", distance, target.getHealth(), target.getMaxHealth());
            int textCol = locked ? 0xFFFF5555 : theme.accentColor();
            g.drawString(font, tag, cx + 18, cy - 8, textCol, true);
            g.drawString(font, stats, cx + 18, cy + 3, 0xFFE2E8F0, true);
        }
    }

    private static void renderJarvisSubtitle(
            GuiGraphics g,
            Font font,
            int screenW,
            int screenH,
            HudTheme theme,
            float hudOpacity
    ) {
        if (!IronManClientConfig.isJarvisSubtitlesEnabled()) {
            return;
        }
        JarvisClientPlayer.SubtitleEntry sub = JarvisClientPlayer.getActiveSubtitle();
        if (sub == null) {
            return;
        }
        long remaining = sub.expiresAtMs() - System.currentTimeMillis();
        float fade = remaining < 650L ? Math.max(0.0F, remaining / 650.0F) : 1.0F;
        float alpha = fade * hudOpacity;
        if (alpha <= 0.04F) {
            return;
        }

        String text = sub.text().getString();
        int tw = font.width(text);
        int padX = 8;
        int boxW = tw + padX * 2;
        int boxH = 16;
        int bx = (screenW - boxW) / 2;
        int by = Math.max(30, screenH - 78);

        g.fill(bx, by, bx + boxW, by + boxH, scaleAlpha(theme.bgTint(), alpha));
        g.renderOutline(bx, by, boxW, boxH, scaleAlpha((0xCC << 24) | (theme.accentColor() & 0x00FFFFFF), alpha));
        g.drawString(font, text, bx + padX, by + 4, scaleAlpha(0xFFE2E8F0, alpha), false);
    }

    private static void renderVisorTelemetryEffects(
            GuiGraphics g,
            Font font,
            LocalPlayer player,
            int screenW,
            int screenH,
            HudTheme theme,
            float hudOpacity
    ) {
        if (!IronManClientConfig.isVisorImpactEffectsEnabled()) {
            impactFlashTicks = 0;
            visorBootGlintTicks = 0;
            lastTrackedHurtTime = player.hurtTime;
            wasVisorClosedLastFrame = true;
            return;
        }

        long gameTime = player.level().getGameTime();
        if (lastVisorAnimGameTime != gameTime) {
            lastVisorAnimGameTime = gameTime;
            if (!wasVisorClosedLastFrame) {
                visorBootGlintTicks = 14;
            } else if (visorBootGlintTicks > 0) {
                visorBootGlintTicks--;
            }
            if (player.hurtTime > lastTrackedHurtTime && player.hurtTime >= 4) {
                impactFlashTicks = 12;
            } else if (impactFlashTicks > 0) {
                impactFlashTicks--;
            }
            lastTrackedHurtTime = player.hurtTime;
            wasVisorClosedLastFrame = true;
        }

        if (visorBootGlintTicks > 0) {
            float progress = 1.0F - visorBootGlintTicks / 14.0F;
            int scanY = Math.round(progress * screenH);
            int scanCol = scaleAlpha((0x44 << 24) | (theme.accentColor() & 0x00FFFFFF), hudOpacity);
            g.fill(16, Math.max(0, scanY - 2), screenW - 16, Math.min(screenH, scanY + 2), scanCol);
        }

        if (impactFlashTicks > 0) {
            float intensity = (impactFlashTicks / 12.0F) * hudOpacity;
            int edgeAlpha = Math.max(12, Math.min(110, Math.round(92 * intensity)));
            int edgeCol = (edgeAlpha << 24) | 0x00FF3B30;
            g.fill(0, 0, screenW, 5, edgeCol);
            g.fill(0, screenH - 5, screenW, screenH, edgeCol);
            g.fill(0, 5, 5, screenH - 5, edgeCol);
            g.fill(screenW - 5, 5, screenW, screenH - 5, edgeCol);

            int scanA = Math.max(10, Math.min(80, Math.round(64 * intensity)));
            int bandCol = (scanA << 24) | 0x00FF8A3D;
            int offset = (impactFlashTicks * 19) % Math.max(40, screenH / 3);
            g.fill(24, offset, screenW / 3, offset + 2, bandCol);
            g.fill((screenW * 2) / 3, screenH - offset - 2, screenW - 24, screenH - offset, bandCol);

            if (impactFlashTicks >= 4) {
                int txtCol = (Math.min(255, Math.round(235 * intensity)) << 24) | 0x00FF6B6B;
                g.drawCenteredString(font, "// IMPACT ABSORBED", screenW / 2, Math.max(18, screenH / 6), txtCol);
            }
        }
    }

    private static String compactFe(int fe) {
        if (fe >= 1_000_000) {
            return String.format(Locale.ROOT, "%.2fM", fe / 1_000_000.0D);
        }
        if (fe >= 1_000) {
            return String.format(Locale.ROOT, "%.1fk", fe / 1_000.0D);
        }
        return fe + " FE";
    }
}
