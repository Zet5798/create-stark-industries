package com.stark.ironman;

import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.ThrusterColors;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ThrusterColorsTest {
    @Test
    void allTiersHaveValidThrusterProfiles() {
        for (IronManSuitTier tier : IronManSuitTier.values()) {
            ThrusterColors.Profile profile = ThrusterColors.resolve(tier, SuitColorPreset.CLASSIC);
            assertTrue(profile.particleScale() > 0.5F, "Scale must be positive for " + tier);
            assertNotEquals(0, profile.primaryRgb(), "Primary color must be non-zero for " + tier);
            assertNotEquals(0, profile.secondaryRgb(), "Secondary color must be non-zero for " + tier);
        }
        assertTrue(ThrusterColors.resolve(IronManSuitTier.ADVANCED, SuitColorPreset.CLASSIC).plasmaSoulFlame());
        assertTrue(ThrusterColors.resolve(IronManSuitTier.NANOTECH, SuitColorPreset.CLASSIC).plasmaSoulFlame());
        assertTrue(ThrusterColors.resolve(IronManSuitTier.HULKBUSTER, SuitColorPreset.CLASSIC).particleScale() > 1.1F);
    }

    @Test
    void supportedPresetsCustomizeThrusterColorsDistinctly() {
        Set<Integer> primaryColors = new HashSet<>();
        for (SuitColorPreset preset : EnumSet.allOf(SuitColorPreset.class)) {
            ThrusterColors.Profile p = ThrusterColors.resolve(IronManSuitTier.POWERED, preset);
            primaryColors.add(p.primaryRgb());
        }
        assertTrue(primaryColors.size() >= 7, "Color presets should produce distinct thruster exhaust colors");
        // Non-preset tier (Mark I raw prototype) ignores custom presets cleanly
        assertEquals(
                ThrusterColors.resolve(IronManSuitTier.PROTOTYPE, SuitColorPreset.CLASSIC),
                ThrusterColors.resolve(IronManSuitTier.PROTOTYPE, SuitColorPreset.STEALTH)
        );
    }
}
