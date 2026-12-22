package com.stark.ironman;

import com.stark.ironman.suit.combatmode.CombatModeAttachment;
import com.stark.ironman.suit.combatmode.ManifestedForm;
import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying Suit Combat Mode form mappings (keeping back/shoulder systems
 * un-stashed while converting all hand/offhand armaments into locked held forms).
 */
class CombatModeTest {
    @Test
    void separatesHandCombatFormsFromBackSystems() {
        assertEquals(ManifestedForm.NANO_BLADE, ManifestedForm.fromNano(NanoAttachmentType.BLADE_BUCKLER));
        assertEquals(ManifestedForm.NANO_BUCKLER, ManifestedForm.offhandForNano(NanoAttachmentType.BLADE_BUCKLER));
        assertEquals(ManifestedForm.AEGIS_SHIELD, ManifestedForm.offhandForNano(NanoAttachmentType.AEGIS_SHIELD));
        assertEquals(ManifestedForm.NANO_MEGA_CANNON, ManifestedForm.fromNano(NanoAttachmentType.MEGA_CANNON));
        assertEquals(ManifestedForm.NANO_ZERO_CANNON, ManifestedForm.fromNano(NanoAttachmentType.ZERO_CANNON));
        assertEquals(ManifestedForm.NANO_CANNON_ARM, ManifestedForm.fromNano(NanoAttachmentType.CANNON_ARM));
        assertEquals(ManifestedForm.NANO_HOOK_CANNON, ManifestedForm.fromNano(NanoAttachmentType.HOOK_CANNON));

        // Back / wing / thruster attachments do not lock Mainhand tools
        assertNull(ManifestedForm.fromNano(NanoAttachmentType.NANO_WINGS));
        assertNull(ManifestedForm.fromNano(NanoAttachmentType.DISPLACER_SENTRIES));
        assertNull(ManifestedForm.fromNano(NanoAttachmentType.HEAT_PULSE_THRUSTERS));

        assertEquals(ManifestedForm.HB_JACKHAMMER_FIST, ManifestedForm.fromHeavy(HeavyAttachmentType.HB_JACKHAMMER_ARM));
        assertNull(ManifestedForm.fromHeavy(HeavyAttachmentType.HB_SEISMIC_STOMP));
        assertEquals(ManifestedForm.WM_ARC_TASER, ManifestedForm.fromHeavy(HeavyAttachmentType.WM_NONLETHAL_TASER));

        assertNull(ManifestedForm.fromHeavy(HeavyAttachmentType.WM_SHOULDER_MINIGUN));
        assertNull(ManifestedForm.fromHeavy(HeavyAttachmentType.WM_MISSILE_PODS));
        assertNull(ManifestedForm.fromHeavy(HeavyAttachmentType.WM_SONIC_CANNON));
        assertNull(ManifestedForm.fromHeavy(HeavyAttachmentType.HB_MISSILE_PODS));
    }

    @Test
    void distinguishesHeldSwordShieldFrom3DArmMorphs() {
        assertFalse(ManifestedForm.NANO_BLADE.isArmMorph());
        assertFalse(ManifestedForm.NANO_BUCKLER.isArmMorph());
        assertFalse(ManifestedForm.AEGIS_SHIELD.isArmMorph());

        assertTrue(ManifestedForm.NANO_CANNON_ARM.isArmMorph());
        assertTrue(ManifestedForm.NANO_MEGA_CANNON.isArmMorph());
        assertTrue(ManifestedForm.NANO_ZERO_CANNON.isArmMorph());
        assertTrue(ManifestedForm.NANO_HOOK_CANNON.isArmMorph());
        assertTrue(ManifestedForm.WM_ARC_TASER.isArmMorph());
        assertTrue(ManifestedForm.HB_JACKHAMMER_FIST.isArmMorph());
    }

    @Test
    void combatModeAttachmentStartsClearAndResetsProperly() {
        CombatModeAttachment attachment = new CombatModeAttachment();
        assertFalse(attachment.isActive());
        assertEquals(-1, attachment.getBoundSlot());
        assertTrue(attachment.getStashedMain().isEmpty());
        assertTrue(attachment.getStashedOffhand().isEmpty());
    }
}
