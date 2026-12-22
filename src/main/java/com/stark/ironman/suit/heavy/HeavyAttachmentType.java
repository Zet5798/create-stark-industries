package com.stark.ironman.suit.heavy;

import com.stark.ironman.item.armor.IronManSuitTier;
import net.minecraft.network.chat.Component;

import java.util.Arrays;

/**
 * Permanent workstation-bolted attachments exclusive to {@link IronManSuitTier#WAR_MACHINE}
 * and {@link IronManSuitTier#HULKBUSTER}. Once installed at the Suit Customization Station,
 * every mounted hardware piece renders permanently on the chestplate and is triggered via
 * Left Alt + Scroll / Z / empty-hand Jackhammer punch.
 */
public enum HeavyAttachmentType {
    // War Machine (Stage 3 Heavy Ballistic)
    WM_SHOULDER_MINIGUN("wm_shoulder_minigun", IronManSuitTier.WAR_MACHINE, 8, 450, 0xFFFFB020),
    WM_MISSILE_PODS("wm_missile_pods", IronManSuitTier.WAR_MACHINE, 36, 3_500, 0xFFFF5533),
    WM_SONIC_CANNON("wm_sonic_cannon", IronManSuitTier.WAR_MACHINE, 50, 4_200, 0xFF38E8FF),
    WM_NONLETHAL_TASER("wm_nonlethal_taser", IronManSuitTier.WAR_MACHINE, 30, 1_800, 0xFFFACC15),

    // Hulkbuster (Stage 3 Heavy Siege)
    HB_JACKHAMMER_ARM("hb_jackhammer_arm", IronManSuitTier.HULKBUSTER, 24, 4_500, 0xFFF59E0B),
    HB_MISSILE_PODS("hb_missile_pods", IronManSuitTier.HULKBUSTER, 44, 4_800, 0xFFEF4444),
    HB_SEISMIC_STOMP("hb_seismic_stomp", IronManSuitTier.HULKBUSTER, 42, 4_200, 0xFFFB923C);

    private final String id;
    private final IronManSuitTier requiredTier;
    private final int cooldownTicks;
    private final int energyCost;
    private final int accentColor;

    HeavyAttachmentType(
            String id,
            IronManSuitTier requiredTier,
            int cooldownTicks,
            int energyCost,
            int accentColor
    ) {
        this.id = id;
        this.requiredTier = requiredTier;
        this.cooldownTicks = cooldownTicks;
        this.energyCost = energyCost;
        this.accentColor = accentColor;
    }

    public String getId() {
        return id;
    }

    public IronManSuitTier getRequiredTier() {
        return requiredTier;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public int getEnergyCost() {
        return energyCost;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public Component getDisplayName() {
        return Component.translatable("heavy_attachment.ironman." + id);
    }

    public Component getShortName() {
        return Component.translatable("heavy_attachment.ironman." + id + ".short");
    }

    public static HeavyAttachmentType byId(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return Arrays.stream(values())
                .filter(type -> type.id.equals(id))
                .findFirst()
                .orElse(null);
    }
}
