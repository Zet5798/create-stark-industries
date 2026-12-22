package com.stark.ironman.suit;

import com.stark.ironman.item.armor.IronManSuitTier;

/**
 * Resolves thruster exhaust colors, plasma type, and plume scale dynamically
 * from the active {@link IronManSuitTier} and customized {@link SuitColorPreset}.
 */
public final class ThrusterColors {
    public record Profile(int primaryRgb, int secondaryRgb, boolean plasmaSoulFlame, float particleScale) {
    }

    private ThrusterColors() {
    }

    public static Profile resolve(IronManSuitTier tier, SuitColorPreset preset) {
        if (tier.supportsColorPresets() && preset != null && preset != SuitColorPreset.CLASSIC) {
            return switch (preset) {
                case STEALTH -> new Profile(0x2F80FF, 0x74ECFF, true, 0.90F);
                case SILVER_CENTURION -> new Profile(0xE2E8F0, 0xFF3848, false, 0.95F);
                case WAR_MACHINE -> new Profile(0xFF6E24, 0xFF2E2E, false, 1.05F);
                case GOLD_TITANIUM -> new Profile(0xFFD038, 0x54E6FF, false, 0.95F);
                case HULKBUSTER -> new Profile(0xFF8C1A, 0x5CE8FF, false, 1.15F);
                case HEARTBREAKER -> new Profile(0x5CE8FF, 0xFFCF48, true, 1.02F);
                case MARK_II -> new Profile(0x9CD4FF, 0xFFC15A, false, 0.90F);
                case MARK_V -> new Profile(0xFF5C3A, 0xDCE6F2, false, 0.92F);
                case CLASSIC -> new Profile(0xFFB238, 0x54E6FF, false, 0.95F);
            };
        }
        return switch (tier) {
            case PROTOTYPE -> new Profile(0xFF7A1E, 0xCC4414, false, 0.85F);
            case MARK_II -> new Profile(0x9CD4FF, 0xFFC15A, false, 0.90F);
            case POWERED -> new Profile(0xFFB238, 0x54E6FF, false, 0.95F);
            case MARK_V -> new Profile(0xFF5C3A, 0xDCE6F2, false, 0.92F);
            case ADVANCED -> new Profile(0x4CE8FF, 0xDDFBFF, true, 1.00F);
            case WAR_MACHINE -> new Profile(0xFF6E24, 0xFF2E2E, false, 1.08F);
            case HULKBUSTER -> new Profile(0xFF8C1A, 0x5CE8FF, false, 1.28F);
            case NANOTECH -> new Profile(0x4CF4FF, 0xC084FC, true, 1.05F);
        };
    }

    public static float red(int rgb) {
        return ((rgb >>> 16) & 0xFF) / 255.0F;
    }

    public static float green(int rgb) {
        return ((rgb >>> 8) & 0xFF) / 255.0F;
    }

    public static float blue(int rgb) {
        return (rgb & 0xFF) / 255.0F;
    }
}
