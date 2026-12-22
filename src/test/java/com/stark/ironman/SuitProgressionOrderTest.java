package com.stark.ironman;

import com.stark.ironman.item.armor.IronManSuitTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SuitProgressionOrderTest {
    @Test
    void allEightGenerationsOrderedAndDistinct() {
        assertEquals(8, IronManSuitTier.values().length);
        assertTrue(IronManSuitTier.PROTOTYPE.getStage() < IronManSuitTier.MARK_II.getStage());
        assertEquals(2, IronManSuitTier.MARK_II.getStage());
        assertEquals(2, IronManSuitTier.POWERED.getStage());
        assertEquals(2, IronManSuitTier.MARK_V.getStage());
        assertEquals(3, IronManSuitTier.ADVANCED.getStage());
        assertEquals(3, IronManSuitTier.WAR_MACHINE.getStage());
        assertEquals(3, IronManSuitTier.HULKBUSTER.getStage());
        assertEquals(4, IronManSuitTier.NANOTECH.getStage());

        assertTrue(IronManSuitTier.MARK_V.getFlightEnergyMultiplier() < IronManSuitTier.POWERED.getFlightEnergyMultiplier());
        assertTrue(IronManSuitTier.NANOTECH.getFlightEnergyMultiplier() < IronManSuitTier.ADVANCED.getFlightEnergyMultiplier());
        assertTrue(IronManSuitTier.WAR_MACHINE.getRepulsorCooldownTicks() < IronManSuitTier.POWERED.getRepulsorCooldownTicks());
        assertTrue(IronManSuitTier.NANOTECH.getUpgradeSlots() > IronManSuitTier.ADVANCED.getUpgradeSlots());
        assertTrue(IronManSuitTier.MARK_II.getFlightSpeedMultiplier() > IronManSuitTier.NANOTECH.getFlightSpeedMultiplier());
    }
}
