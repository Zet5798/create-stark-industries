package com.stark.ironman;

import com.stark.ironman.item.armor.IronManSuitTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IronManSuitTierTest {
    @Test
    void suitTierProgressionIncreasesCapabilities() {
        assertTrue(IronManSuitTier.PROTOTYPE.getBaseMaxEnergy() < IronManSuitTier.POWERED.getBaseMaxEnergy());
        assertTrue(IronManSuitTier.POWERED.getBaseMaxEnergy() < IronManSuitTier.ADVANCED.getBaseMaxEnergy());

        assertFalse(IronManSuitTier.PROTOTYPE.isFlightCapable());
        assertTrue(IronManSuitTier.POWERED.isFlightCapable());
        assertTrue(IronManSuitTier.ADVANCED.isFlightCapable());

        assertFalse(IronManSuitTier.POWERED.isUnibeamCapable());
        assertTrue(IronManSuitTier.ADVANCED.isUnibeamCapable());
        assertTrue(IronManSuitTier.ADVANCED.hasEnhancedTargeting());
    }
}
