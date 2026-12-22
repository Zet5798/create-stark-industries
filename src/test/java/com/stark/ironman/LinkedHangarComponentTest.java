package com.stark.ironman;

import com.stark.ironman.suit.LinkedDockComponent;
import com.stark.ironman.suit.LinkedHangarComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LinkedHangarComponentTest {
    private static final ResourceLocation OVERWORLD = ResourceLocation.withDefaultNamespace("overworld");
    private static final ResourceLocation NETHER = ResourceLocation.withDefaultNamespace("the_nether");

    @Test
    void enforcesMaxEightDocksAndDedupesSameLocation() {
        LinkedHangarComponent hangar = LinkedHangarComponent.EMPTY;
        for (int i = 0; i < LinkedHangarComponent.MAX_DOCKS; i++) {
            hangar = hangar.withAddedOrUpdated(OVERWORLD, new BlockPos(i * 10, 64, 0), "Bay " + (i + 1));
            assertNotNull(hangar);
        }
        assertEquals(LinkedHangarComponent.MAX_DOCKS, hangar.docks().size());
        assertEquals(7, hangar.activeIndex());

        // Adding a 9th distinct location returns null
        assertNull(hangar.withAddedOrUpdated(NETHER, new BlockPos(0, 80, 0), "Overflow"));

        // Re-linking an existing coordinate updates activeIndex without duplicating
        LinkedHangarComponent updated = hangar.withAddedOrUpdated(OVERWORLD, new BlockPos(20, 64, 0), "Ignored Name");
        assertNotNull(updated);
        assertEquals(LinkedHangarComponent.MAX_DOCKS, updated.docks().size());
        assertEquals(2, updated.activeIndex());
        assertEquals("Bay 3", updated.getActiveEntry().label());
    }

    @Test
    void sanitizesLabelsAndHandlesRenameRemoveAndLegacyMigration() {
        assertEquals("Mark V Bay", LinkedHangarComponent.sanitizeLabel("  \u00A7aMark V\nBay  "));
        String longRaw = "123456789012345678901234567890";
        assertEquals(LinkedHangarComponent.MAX_LABEL_LENGTH, LinkedHangarComponent.sanitizeLabel(longRaw).length());

        LinkedHangarComponent legacy = LinkedHangarComponent.fromLegacy(
                new LinkedDockComponent(OVERWORLD, new BlockPos(5, 70, -3)));
        assertEquals(1, legacy.docks().size());
        assertEquals("Dock #1", legacy.getActiveEntry().label());

        LinkedHangarComponent two = legacy
                .withAddedOrUpdated(OVERWORLD, new BlockPos(9, 70, -3), "Raid Suit");
        assertNotNull(two);
        LinkedHangarComponent renamed = two.withRenamed(1, "War Machine");
        assertEquals("War Machine", renamed.getEntry(1).label());

        LinkedHangarComponent removedFirst = renamed.withRemoved(0);
        assertEquals(1, removedFirst.docks().size());
        assertEquals(0, removedFirst.activeIndex());
        assertEquals("War Machine", removedFirst.getActiveEntry().label());

        LinkedHangarComponent emptied = removedFirst.withRemoved(0);
        assertTrue(emptied.isEmpty());
        assertEquals(0, emptied.activeIndex());
        assertNull(emptied.getActiveEntry());
    }
}
