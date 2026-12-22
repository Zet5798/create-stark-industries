package com.stark.ironman;

import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.suit.SuitFlightController;
import com.stark.ironman.suit.SuitStateAttachment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SuitFlightControllerTest {
    @Test
    void flightEnergyCostScalesWithSpeedAndEfficiency() {
        SuitStateAttachment cruise = new SuitStateAttachment();
        cruise.setSpeedTier(SuitStateAttachment.SPEED_CRUISE);

        SuitStateAttachment supersonic = new SuitStateAttachment();
        supersonic.setSpeedTier(SuitStateAttachment.SPEED_SUPERSONIC);

        int poweredCruise = SuitFlightController.computeFlightEnergyCost(IronManSuitTier.POWERED, cruise);
        int poweredSupersonic = SuitFlightController.computeFlightEnergyCost(IronManSuitTier.POWERED, supersonic);
        int advancedCruise = SuitFlightController.computeFlightEnergyCost(IronManSuitTier.ADVANCED, cruise);

        assertTrue(poweredSupersonic > poweredCruise);
        assertTrue(advancedCruise < poweredCruise);
    }

    @Test
    void spaceAndShiftControlFlightOnlyWhenActive() {
        var grounded = SuitFlightController.resolveMovementControls(false, false, true, false, false, true, true, true, true);
        assertFalse(grounded.ascend());
        assertFalse(grounded.descend());
        assertFalse(grounded.boost());
        assertEquals(0.0F, grounded.forward());
        assertEquals(0.0F, grounded.strafe());

        var riding = SuitFlightController.resolveMovementControls(true, true, true, false, false, false, true, true, false);
        assertFalse(riding.ascend());
        assertFalse(riding.descend());

        var flyingClimb = SuitFlightController.resolveMovementControls(true, false, true, false, true, false, true, false, true);
        assertEquals(1.0F, flyingClimb.forward());
        assertEquals(1.0F, flyingClimb.strafe());
        assertTrue(flyingClimb.ascend());
        assertFalse(flyingClimb.descend());
        assertTrue(flyingClimb.boost());

        var flyingDive = SuitFlightController.resolveMovementControls(true, false, false, true, false, true, false, true, false);
        assertEquals(-1.0F, flyingDive.forward());
        assertEquals(-1.0F, flyingDive.strafe());
        assertFalse(flyingDive.ascend());
        assertTrue(flyingDive.descend());
    }

    @Test
    void weaponTimersAndActionCooldownsTickWithoutExcessiveSync() {
        SuitStateAttachment state = new SuitStateAttachment();
        state.setUnibeamCooldown(2);
        state.setRepulsorCooldown(2);
        assertTrue(state.consumeDirty());

        state.tickWeaponTimers();
        assertEquals(1, state.getUnibeamCooldown());
        assertEquals(1, state.getRepulsorCooldown());
        assertFalse(state.consumeDirty(), "Decrementing non-zero cooldown should not spam sync packets");

        state.tickWeaponTimers();
        assertEquals(0, state.getUnibeamCooldown());
        assertEquals(0, state.getRepulsorCooldown());
        assertTrue(state.consumeDirty(), "Zero-transition cooldown must sync once");

        assertTrue(state.tryAcquireVisorToggleCooldown(10, 4));
        assertFalse(state.tryAcquireVisorToggleCooldown(12, 4));
        assertTrue(state.tryAcquireVisorToggleCooldown(14, 4));

        assertTrue(state.tryAcquireCallSuitCooldown(100, 10));
        assertFalse(state.tryAcquireCallSuitCooldown(105, 10));
        assertTrue(state.tryAcquireCallSuitCooldown(110, 10));
    }
}
