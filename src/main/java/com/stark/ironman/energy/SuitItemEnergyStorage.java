package com.stark.ironman.energy;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * NeoForge {@link IEnergyStorage} adapter backed by an {@link ItemStack}'s data components.
 */
public class SuitItemEnergyStorage implements IEnergyStorage {
    private final ItemStack stack;
    private final boolean canReceive;
    private final boolean canExtract;

    public SuitItemEnergyStorage(ItemStack stack, boolean canReceive, boolean canExtract) {
        this.stack = stack;
        this.canReceive = canReceive;
        this.canExtract = canExtract;
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        if (!canReceive) {
            return 0;
        }
        return SuitEnergyHelper.receiveEnergy(stack, toReceive, simulate);
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        if (!canExtract) {
            return 0;
        }
        return SuitEnergyHelper.extractEnergy(stack, toExtract, simulate);
    }

    @Override
    public int getEnergyStored() {
        return SuitEnergyHelper.getEnergy(stack);
    }

    @Override
    public int getMaxEnergyStored() {
        return SuitEnergyHelper.getMaxEnergy(stack);
    }

    @Override
    public boolean canExtract() {
        return canExtract;
    }

    @Override
    public boolean canReceive() {
        return canReceive;
    }
}
