package com.stark.ironman;

import com.stark.ironman.suit.nano.NanoAttachmentType;
import com.stark.ironman.suit.nano.NanoAttachmentsComponent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests verifying Mark L Nanotech exclusive attachment metadata, initial lock discipline,
 * deduplication, and active quick-swap component state transitions.
 */
class NanoAttachmentsTest {
    @Test
    void startsEmptyWithAllNineTypesLocked() {
        NanoAttachmentsComponent comp = NanoAttachmentsComponent.EMPTY;
        assertTrue(comp.unlockedIds().isEmpty());
        assertNull(comp.getActiveType());
        for (NanoAttachmentType type : NanoAttachmentType.values()) {
            assertFalse(comp.hasUnlocked(type));
        }
        assertEquals(9, NanoAttachmentType.values().length);
    }

    @Test
    void unlocksDeduplicatesAndSwapsOnlyUnlockedTypes() {
        NanoAttachmentsComponent comp = NanoAttachmentsComponent.EMPTY;
        // Cannot select a locked attachment
        assertEquals("", comp.withActive(NanoAttachmentType.MEGA_CANNON).activeAttachmentId());

        comp = comp.withUnlocked(NanoAttachmentType.DISPLACER_SENTRIES);
        assertTrue(comp.hasUnlocked(NanoAttachmentType.DISPLACER_SENTRIES));
        assertEquals(NanoAttachmentType.DISPLACER_SENTRIES, comp.getActiveType());

        // Duplicate unlock is idempotent
        assertEquals(comp, comp.withUnlocked(NanoAttachmentType.DISPLACER_SENTRIES));

        // Unlock second module and switch active selection
        comp = comp.withUnlocked(NanoAttachmentType.ZERO_CANNON);
        assertEquals(2, comp.unlockedIds().size());
        comp = comp.withActive(NanoAttachmentType.ZERO_CANNON);
        assertEquals(NanoAttachmentType.ZERO_CANNON, comp.getActiveType());
    }

    @Test
    void resolvesEveryAttachmentByIdCleanly() {
        for (NanoAttachmentType type : NanoAttachmentType.values()) {
            assertSame(type, NanoAttachmentType.byId(type.getId()));
        }
        assertNull(NanoAttachmentType.byId("nonexistent_module"));
        assertNull(NanoAttachmentType.byId(""));
        assertNull(NanoAttachmentType.byId(null));
    }
}
