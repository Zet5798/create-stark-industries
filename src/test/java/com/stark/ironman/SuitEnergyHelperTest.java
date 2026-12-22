package com.stark.ironman;

import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManSuitTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SuitEnergyHelperTest {
    @Test
    void constantsAndTierCapacitiesAreOrdered() {
        assertTrue(SuitEnergyHelper.MAX_REACTOR_CAPACITY_UPGRADES >= 4);
        assertTrue(SuitEnergyHelper.MAX_REACTOR_OUTPUT_UPGRADES >= 4);
        assertTrue(IronManSuitTier.PROTOTYPE.getBaseMaxEnergy() < IronManSuitTier.POWERED.getBaseMaxEnergy());
        assertTrue(IronManSuitTier.POWERED.getBaseMaxEnergy() < IronManSuitTier.ADVANCED.getBaseMaxEnergy());
    }
}
