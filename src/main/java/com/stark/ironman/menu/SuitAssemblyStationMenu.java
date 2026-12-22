package com.stark.ironman.menu;

import com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity;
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
 * Container menu for the dedicated Suit Assembly Station with synchronized FE and calibration telemetry.
 */
public class SuitAssemblyStationMenu extends AbstractContainerMenu {
    public static final int BUTTON_ASSEMBLE = 0;

    private final SuitAssemblyStationBlockEntity blockEntity;
    private final ContainerLevelAccess access;

    private int syncedEnergy;
    private int syncedStatus;

    public SuitAssemblyStationMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, getBlockEntity(playerInventory, extraData.readBlockPos()));
    }

    public SuitAssemblyStationMenu(int containerId, Inventory playerInventory, SuitAssemblyStationBlockEntity blockEntity) {
        super(ModMenus.SUIT_ASSEMBLY_STATION.get(), containerId);
        this.blockEntity = blockEntity;
        this.access = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());

        var handler = blockEntity.getInventory();
        this.addSlot(new StationMenuHelper.StationSlot(handler, SuitAssemblyStationBlockEntity.SLOT_BASE, 26, 24, () -> blockEntity.onMenuSlotMutated(SuitAssemblyStationBlockEntity.SLOT_BASE)));
        this.addSlot(new StationMenuHelper.StationSlot(handler, SuitAssemblyStationBlockEntity.SLOT_CORE, 48, 24, () -> blockEntity.onMenuSlotMutated(SuitAssemblyStationBlockEntity.SLOT_CORE)));
        this.addSlot(new StationMenuHelper.StationSlot(handler, SuitAssemblyStationBlockEntity.SLOT_PLATING, 26, 48, () -> blockEntity.onMenuSlotMutated(SuitAssemblyStationBlockEntity.SLOT_PLATING)));
        this.addSlot(new StationMenuHelper.StationSlot(handler, SuitAssemblyStationBlockEntity.SLOT_TECH, 48, 48, () -> blockEntity.onMenuSlotMutated(SuitAssemblyStationBlockEntity.SLOT_TECH)));
        this.addSlot(new StationMenuHelper.StationSlot(handler, SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT, 80, 24, () -> blockEntity.onMenuSlotMutated(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT)));
        this.addSlot(new StationMenuHelper.StationSlot(handler, SuitAssemblyStationBlockEntity.SLOT_OUTPUT, 140, 24, () -> blockEntity.onMenuSlotMutated(SuitAssemblyStationBlockEntity.SLOT_OUTPUT)) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 92 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 150));
        }

        addIntDataSlot(() -> blockEntity.getEnergyStorage().getEnergyStored(), () -> syncedEnergy, v -> syncedEnergy = v);
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return blockEntity.getLastStatus();
            }

            @Override
            public void set(int value) {
                syncedStatus = value;
            }
        });
    }

    private void addIntDataSlot(
            java.util.function.IntSupplier serverGetter,
            java.util.function.IntSupplier clientGetter,
            java.util.function.IntConsumer clientSetter
    ) {
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return serverGetter.getAsInt() & 0xFFFF;
            }

            @Override
            public void set(int value) {
                clientSetter.accept((clientGetter.getAsInt() & 0xFFFF0000) | (value & 0xFFFF));
            }
        });
        addDataSlot(new DataSlot() {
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

    public int getSyncedEnergy() {
        return syncedEnergy;
    }

    public int getSyncedStatus() {
        return syncedStatus;
    }

    public SuitAssemblyStationBlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!stillValid(player) || blockEntity.isRemoved()) {
            return false;
        }
        if (id != BUTTON_ASSEMBLE) {
            return false;
        }
        if (!player.level().isClientSide) {
            blockEntity.triggerAssembly();
            this.broadcastChanges();
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return StationMenuHelper.quickMove(
                this.slots,
                player,
                index,
                SuitAssemblyStationBlockEntity.SLOT_COUNT,
                SuitAssemblyStationBlockEntity.SLOT_COUNT - 1,
                this::moveItemStackTo
        );
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.SUIT_ASSEMBLY_STATION.get());
    }

    private static SuitAssemblyStationBlockEntity getBlockEntity(Inventory playerInventory, BlockPos pos) {
        if (playerInventory.player.level().getBlockEntity(pos) instanceof SuitAssemblyStationBlockEntity station) {
            return station;
        }
        throw new IllegalStateException("Expected SuitAssemblyStationBlockEntity at " + pos);
    }
}
