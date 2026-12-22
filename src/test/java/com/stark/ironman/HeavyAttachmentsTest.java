package com.stark.ironman;

import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.suit.heavy.CgsAmmoHelper;
import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.heavy.HeavyAttachmentsComponent;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying War Machine & Hulkbuster permanent hardware attachment registries,
 * tier exclusivity rules, deduplication, quick-swap state, and standalone CGS helper behavior.
 */
class HeavyAttachmentsTest {
    @Test
    void countsWarMachineAndHulkbusterTypesProperly() {
        long wmCount = Arrays.stream(HeavyAttachmentType.values())
                .filter(t -> t.getRequiredTier() == IronManSuitTier.WAR_MACHINE)
                .count();
        long hbCount = Arrays.stream(HeavyAttachmentType.values())
                .filter(t -> t.getRequiredTier() == IronManSuitTier.HULKBUSTER)
                .count();
        assertEquals(4, wmCount);
        assertEquals(3, hbCount);
        assertEquals(7, HeavyAttachmentType.values().length);
    }

    @Test
    void installsDeduplicatesAndSelectsOnlyInstalledMounts() {
        HeavyAttachmentsComponent comp = HeavyAttachmentsComponent.EMPTY;
        assertTrue(comp.installedIds().isEmpty());
        assertNull(comp.getActiveType());

        // Cannot activate uninstalled attachment
        assertEquals("", comp.withActive(HeavyAttachmentType.WM_SONIC_CANNON).activeAttachmentId());

        comp = comp.withInstalled(HeavyAttachmentType.WM_SHOULDER_MINIGUN);
        assertTrue(comp.hasInstalled(HeavyAttachmentType.WM_SHOULDER_MINIGUN));
        assertEquals(HeavyAttachmentType.WM_SHOULDER_MINIGUN, comp.getActiveType());

        // Idempotent reinstall
        assertEquals(comp, comp.withInstalled(HeavyAttachmentType.WM_SHOULDER_MINIGUN));

        comp = comp.withInstalled(HeavyAttachmentType.WM_MISSILE_PODS)
                .withActive(HeavyAttachmentType.WM_MISSILE_PODS);
        assertEquals(2, comp.installedIds().size());
        assertEquals(HeavyAttachmentType.WM_MISSILE_PODS, comp.getActiveType());
    }

    @Test
    void resolvesEveryHeavyTypeAndCgsIdsCleanly() {
        for (HeavyAttachmentType type : HeavyAttachmentType.values()) {
            assertSame(type, HeavyAttachmentType.byId(type.getId()));
        }
        assertNull(HeavyAttachmentType.byId("invalid_heavy"));
        assertNull(HeavyAttachmentType.byId(null));
        assertEquals("cgs", CgsAmmoHelper.CGS_MOD_ID);
        assertEquals("cgs:round_gatling_piercing", CgsAmmoHelper.ROUND_GATLING_PIERCING.toString());
        assertEquals("cgs:rocket_small", CgsAmmoHelper.ROCKET_SMALL.toString());
    }
}
