package com.stark.ironman;

import com.stark.ironman.energy.NotifyingEnergyStorage;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class NotifyingEnergyStorageTest {
    @Test
    void notifiesOnlyOnCommittedNonZeroExternalTransfers() {
        AtomicInteger notifications = new AtomicInteger();
        NotifyingEnergyStorage storage = new NotifyingEnergyStorage(1_000, 100, 100, notifications::incrementAndGet);

        assertEquals(0, storage.receiveEnergy(0, false));
        assertEquals(50, storage.receiveEnergy(50, true));
        assertEquals(0, storage.getEnergyStored());
        assertEquals(0, notifications.get());

        assertEquals(50, storage.receiveEnergy(50, false));
        assertEquals(50, storage.getEnergyStored());
        assertEquals(1, notifications.get());

        assertEquals(0, storage.extractEnergy(0, false));
        assertEquals(20, storage.extractEnergy(20, true));
        assertEquals(50, storage.getEnergyStored());
        assertEquals(1, notifications.get());

        assertEquals(20, storage.extractEnergy(20, false));
        assertEquals(30, storage.getEnergyStored());
        assertEquals(2, notifications.get());
    }

    @Test
    void internalMutationsClampWithoutNotifyingExternalCallback() {
        AtomicInteger notifications = new AtomicInteger();
        NotifyingEnergyStorage storage = new NotifyingEnergyStorage(500, 100, 100, notifications::incrementAndGet);

        assertEquals(0, storage.addInternal(-50));
        assertEquals(400, storage.addInternal(400));
        assertEquals(100, storage.addInternal(400));
        assertEquals(500, storage.getEnergyStored());

        storage.consumeInternal(-10);
        storage.consumeInternal(200);
        assertEquals(300, storage.getEnergyStored());

        storage.setEnergy(9_999);
        assertEquals(500, storage.getEnergyStored());
        storage.setEnergy(-5);
        assertEquals(0, storage.getEnergyStored());
        assertEquals(0, notifications.get());
    }
}
