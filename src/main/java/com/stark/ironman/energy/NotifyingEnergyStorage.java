package com.stark.ironman.energy;

import net.neoforged.neoforge.energy.EnergyStorage;

import java.util.Objects;

/**
 * {@link EnergyStorage} variant that notifies its owner whenever external non-simulated
 * receive or extract operations modify stored energy.
 */
public class NotifyingEnergyStorage extends EnergyStorage {
    private final Runnable onExternalEnergyChange;

    public NotifyingEnergyStorage(int capacity, int maxReceive, int maxExtract, Runnable onExternalEnergyChange) {
        super(capacity, maxReceive, maxExtract);
        this.onExternalEnergyChange = Objects.requireNonNull(onExternalEnergyChange, "onExternalEnergyChange");
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        int received = super.receiveEnergy(maxReceive, simulate);
        if (!simulate && received > 0) {
            onExternalEnergyChange.run();
        }
        return received;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        int extracted = super.extractEnergy(maxExtract, simulate);
        if (!simulate && extracted > 0) {
            onExternalEnergyChange.run();
        }
        return extracted;
    }

    public int addInternal(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int accepted = Math.min(this.capacity - this.energy, amount);
        this.energy += accepted;
        return accepted;
    }

    public void consumeInternal(int amount) {
        if (amount <= 0) {
            return;
        }
        this.energy = Math.max(0, this.energy - amount);
    }

    public void setEnergy(int amount) {
        this.energy = Math.max(0, Math.min(this.capacity, amount));
    }
}
