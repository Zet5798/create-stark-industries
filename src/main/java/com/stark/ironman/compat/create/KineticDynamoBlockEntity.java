package com.stark.ironman.compat.create;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.AdjacentEnergyCaches;
import com.stark.ironman.energy.NotifyingEnergyStorage;
import com.stark.ironman.energy.SuitEnergyHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.List;

/**
 * Kinetic BlockEntity generating Forge Energy from Create rotational speed, pushing power
 * to adjacent blocks (such as the Suit Charging Station) and displaying Engineer's Goggle stats.
 */
public class KineticDynamoBlockEntity extends KineticBlockEntity {
    public static final int MAX_BUFFER = 100_000;
    private final NotifyingEnergyStorage energyStorage = new NotifyingEnergyStorage(
            MAX_BUFFER, 0, 8_000, this::setChanged
    );
    private final AdjacentEnergyCaches neighborCaches = new AdjacentEnergyCaches();

    public KineticDynamoBlockEntity(BlockPos pos, BlockState state) {
        super(CreateCompat.KINETIC_DYNAMO_BE.get(), pos, state);
    }

    public IEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    @Override
    public float calculateStressApplied() {
        float impact = (float) IronManConfig.getKineticDynamoStressImpact();
        this.lastStressApplied = impact;
        return impact;
    }

    public int getGenerationPerTick() {
        if (isOverStressed()) {
            return 0;
        }
        float rpm = Math.abs(getSpeed());
        return Math.round(rpm * IronManConfig.getKineticDynamoFePerRpm());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level == null || this.level.isClientSide) {
            return;
        }

        int previousEnergy = energyStorage.getEnergyStored();
        int gen = getGenerationPerTick();
        if (gen > 0) {
            energyStorage.addInternal(gen);
        }

        // Push FE to adjacent energy receivers (e.g. Charging Station)
        if (energyStorage.getEnergyStored() > 0 && this.level instanceof ServerLevel serverLevel) {
            neighborCaches.pushToNeighbors(
                    serverLevel,
                    this.worldPosition,
                    this,
                    energyStorage,
                    4_000,
                    (lvl, pos) -> true
            );
        }

        // Also trickle-charge nearby Iron Man players standing right next to a spinning dynamo
        if (gen > 0 && energyStorage.getEnergyStored() > 0 && this.level.getGameTime() % 5 == 0) {
            AABB range = new AABB(this.worldPosition).inflate(2.0D);
            for (Player player : this.level.getEntitiesOfClass(Player.class, range)) {
                for (ItemStack armor : player.getArmorSlots()) {
                    if (armor.isEmpty() || energyStorage.getEnergyStored() <= 0) {
                        continue;
                    }
                    int accepted = SuitEnergyHelper.receiveEnergy(armor, Math.min(2_000, energyStorage.getEnergyStored()), false);
                    if (accepted > 0) {
                        energyStorage.consumeInternal(accepted);
                    }
                }
            }
        }

        int currentEnergy = energyStorage.getEnergyStored();
        if (previousEnergy != currentEnergy) {
            setChanged();
        }
        if (currentEnergy != lastSyncedEnergy) {
            boolean hitBoundary = (currentEnergy == 0 || currentEnergy == MAX_BUFFER);
            boolean largeDelta = lastSyncedEnergy < 0 || Math.abs(currentEnergy - lastSyncedEnergy) >= MAX_BUFFER / 25;
            if (hitBoundary || largeDelta || this.level.getGameTime() % 20 == 0) {
                lastSyncedEnergy = currentEnergy;
                sendData();
            }
        }
    }

    private int lastSyncedEnergy = -1;

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("tooltip.ironman.kinetic_dynamo_gen", getGenerationPerTick()))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("    ")
                .append(Component.translatable("tooltip.ironman.energy", energyStorage.getEnergyStored(), MAX_BUFFER))
                .withStyle(ChatFormatting.GRAY));
        return true;
    }

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        compound.putInt("DynamoEnergy", energyStorage.getEnergyStored());
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        energyStorage.setEnergy(compound.getInt("DynamoEnergy"));
        lastSyncedEnergy = energyStorage.getEnergyStored();
    }
}
