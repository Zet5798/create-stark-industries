package com.stark.ironman.menu;

import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Container menu for the Stark Suit Charging Station, supporting full 32-bit FE sync over vanilla DataSlots.
 */
public class ChargingStationMenu extends AbstractContainerMenu {
    public static final int BUTTON_TOGGLE_DOCK = 0;
    public static final int BUTTON_TOGGLE_SHOWCASE = 1;

    private final ChargingStationBlockEntity blockEntity;
    private final ContainerLevelAccess access;

    private int syncedEnergy;
    private int syncedMaxEnergy = ChargingStationBlockEntity.MAX_STATION_ENERGY;
    private int syncedGeneration;
    private int syncedChargingFlag;
    private int syncedShowcaseFlag;

    public ChargingStationMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, getBlockEntity(playerInventory, extraData.readBlockPos()));
    }

    public ChargingStationMenu(int containerId, Inventory playerInventory, ChargingStationBlockEntity blockEntity) {
        super(ModMenus.CHARGING_STATION.get(), containerId);
        this.blockEntity = blockEntity;
        this.access = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());

        var handler = blockEntity.getInventory();
        // Armor docking slots (vertical suit column on the left)
        this.addSlot(new StationMenuHelper.StationSlot(handler, ChargingStationBlockEntity.SLOT_HEAD, 26, 17, blockEntity));
        this.addSlot(new StationMenuHelper.StationSlot(handler, ChargingStationBlockEntity.SLOT_CHEST, 26, 35, blockEntity));
        this.addSlot(new StationMenuHelper.StationSlot(handler, ChargingStationBlockEntity.SLOT_LEGS, 26, 53, blockEntity));
        this.addSlot(new StationMenuHelper.StationSlot(handler, ChargingStationBlockEntity.SLOT_FEET, 26, 71, blockEntity));

        // Reactor & upgrade/fuel slots
        this.addSlot(new StationMenuHelper.StationSlot(handler, ChargingStationBlockEntity.SLOT_REACTOR, 80, 26, blockEntity));
        this.addSlot(new StationMenuHelper.StationSlot(handler, ChargingStationBlockEntity.SLOT_UPGRADE_FUEL, 80, 56, blockEntity));

        // Player Inventory (3x9)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 98 + row * 18));
            }
        }

        // Player Hotbar (1x9)
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 156));
        }

        // Sync 32-bit ints across 16-bit DataSlot pairs
        addIntDataSlot(() -> blockEntity.getEnergyStorage().getEnergyStored(), () -> syncedEnergy, v -> syncedEnergy = v);
        addIntDataSlot(() -> blockEntity.getEnergyStorage().getMaxEnergyStored(), () -> syncedMaxEnergy, v -> syncedMaxEnergy = v);
        addIntDataSlot(blockEntity::getLastGenerationPerTick, () -> syncedGeneration, v -> syncedGeneration = v);
        addIntDataSlot(() -> blockEntity.isActivelyCharging() ? 1 : 0, () -> syncedChargingFlag, v -> syncedChargingFlag = v);
        addIntDataSlot(() -> blockEntity.isShowcaseMode() ? 1 : 0, () -> syncedShowcaseFlag, v -> syncedShowcaseFlag = v);
    }

    private void addIntDataSlot(
            java.util.function.IntSupplier serverGetter,
            java.util.function.IntSupplier clientGetter,
            java.util.function.IntConsumer clientSetter
    ) {
        // Low 16 bits
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return serverGetter.getAsInt() & 0xFFFF;
            }

            @Override
            public void set(int value) {
                clientSetter.accept((clientGetter.getAsInt() & 0xFFFF0000) | (value & 0xFFFF));
            }
        });
        // High 16 bits
        this.addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return (serverGetter.getAsInt() >>> 16) & 0xFFFF;
            }

            @Override
            public void set(int value) {
                clientSetter.accept((clientGetter.getAsInt() & 0x0000FFFF) | ((value & 0xFFFF) << 16));
            }
        });
    }

    public ChargingStationBlockEntity getBlockEntity() {
        return blockEntity;
    }

    public int getSyncedEnergy() {
        return syncedEnergy;
    }

    public int getSyncedMaxEnergy() {
        return Math.max(1, syncedMaxEnergy);
    }

    public int getSyncedGeneration() {
        return syncedGeneration;
    }

    public boolean isSyncedCharging() {
        return syncedChargingFlag != 0;
    }

    public boolean isSyncedShowcaseMode() {
        return syncedShowcaseFlag != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!stillValid(player) || blockEntity.isRemoved()) {
            return false;
        }
        if (id == BUTTON_TOGGLE_DOCK) {
            if (!player.level().isClientSide) {
                blockEntity.toggleDockEquippedSuit(player);
                this.broadcastChanges();
            }
            return true;
        }
        if (id == BUTTON_TOGGLE_SHOWCASE) {
            if (!player.level().isClientSide) {
                blockEntity.toggleShowcaseMode();
                this.broadcastChanges();
            }
            return true;
        }
        return super.clickMenuButton(player, id);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return StationMenuHelper.quickMove(
                this.slots,
                player,
                index,
                ChargingStationBlockEntity.SLOT_COUNT,
                ChargingStationBlockEntity.SLOT_COUNT,
                this::moveItemStackTo
        );
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.CHARGING_STATION.get());
    }

    private static ChargingStationBlockEntity getBlockEntity(Inventory playerInventory, BlockPos pos) {
        if (playerInventory.player.level().getBlockEntity(pos) instanceof ChargingStationBlockEntity station) {
            return station;
        }
        throw new IllegalStateException("Expected ChargingStationBlockEntity at " + pos);
    }
}
