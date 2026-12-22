package com.stark.ironman.block.entity;

import com.stark.ironman.block.EnergyStorageBlock;
import com.stark.ironman.energy.AdjacentEnergyCaches;
import com.stark.ironman.energy.NotifyingEnergyStorage;
import com.stark.ironman.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/**
 * Stores up to 1,500,000 FE and pushes power to adjacent energy-accepting blocks.
 */
public class EnergyStorageBlockEntity extends BlockEntity {
    public static final int MAX_ENERGY = 1_500_000;
    private final NotifyingEnergyStorage energyStorage = new NotifyingEnergyStorage(
            MAX_ENERGY, 15_000, 15_000, this::setChanged
    );
    private final AdjacentEnergyCaches neighborCaches = new AdjacentEnergyCaches();
    private int lastSyncedEnergy = -1;

    public EnergyStorageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_STORAGE_BLOCK.get(), pos, state);
    }

    public IEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EnergyStorageBlockEntity bank) {
        int prevEnergy = bank.energyStorage.getEnergyStored();
        if (prevEnergy > 0 && level instanceof ServerLevel serverLevel) {
            bank.neighborCaches.pushToNeighbors(
                    serverLevel,
                    pos,
                    bank,
                    bank.energyStorage,
                    8_000,
                    (lvl, neighborPos) -> lvl.isLoaded(neighborPos)
                            && !(lvl.getBlockEntity(neighborPos) instanceof EnergyStorageBlockEntity)
            );
        }

        int current = bank.energyStorage.getEnergyStored();
        int levelStep = current == 0 ? 0 : Math.min(4, 1 + (int) ((long) current * 3 / MAX_ENERGY));
        if (state.getValue(EnergyStorageBlock.CHARGE_LEVEL) != levelStep) {
            level.setBlock(pos, state.setValue(EnergyStorageBlock.CHARGE_LEVEL, levelStep), 3);
        }
        if (current != prevEnergy) {
            bank.setChanged();
        }
        bank.lastSyncedEnergy = StationBlockEntityHelper.syncEnergyIfNeeded(
                bank, current, MAX_ENERGY, bank.lastSyncedEnergy, level.getGameTime());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energyStorage.getEnergyStored());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energyStorage.setEnergy(tag.getInt("Energy"));
        lastSyncedEnergy = energyStorage.getEnergyStored();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
