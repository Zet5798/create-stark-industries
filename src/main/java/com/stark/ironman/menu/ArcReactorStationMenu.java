package com.stark.ironman.menu;

import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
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
 * Container menu for the Arc Reactor Assembly Station.
 */
public class ArcReactorStationMenu extends AbstractContainerMenu {
    private final ArcReactorStationBlockEntity blockEntity;
    private final ContainerLevelAccess access;

    private int syncedEnergy;
    private int syncedProgress;

    public ArcReactorStationMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, getBlockEntity(playerInventory, extraData.readBlockPos()));
    }

    public ArcReactorStationMenu(int containerId, Inventory playerInventory, ArcReactorStationBlockEntity blockEntity) {
        super(ModMenus.ARC_REACTOR_STATION.get(), containerId);
        this.blockEntity = blockEntity;
        this.access = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());

        var handler = blockEntity.getInventory();
        this.addSlot(new StationMenuHelper.StationSlot(handler, ArcReactorStationBlockEntity.SLOT_CORE, 44, 22, blockEntity));
        this.addSlot(new StationMenuHelper.StationSlot(handler, ArcReactorStationBlockEntity.SLOT_CATALYST, 26, 52, blockEntity));
        this.addSlot(new StationMenuHelper.StationSlot(handler, ArcReactorStationBlockEntity.SLOT_CRYSTAL, 62, 52, blockEntity));
        this.addSlot(new StationMenuHelper.StationSlot(handler, ArcReactorStationBlockEntity.SLOT_OUTPUT, 122, 37, blockEntity) {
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
                return blockEntity.getProgress();
            }

            @Override
            public void set(int value) {
                syncedProgress = value;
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

    public int getSyncedProgress() {
        return syncedProgress;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return StationMenuHelper.quickMove(
                this.slots,
                player,
                index,
                ArcReactorStationBlockEntity.SLOT_COUNT,
                ArcReactorStationBlockEntity.SLOT_OUTPUT,
                this::moveItemStackTo
        );
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.ARC_REACTOR_STATION.get());
    }

    private static ArcReactorStationBlockEntity getBlockEntity(Inventory playerInventory, BlockPos pos) {
        if (playerInventory.player.level().getBlockEntity(pos) instanceof ArcReactorStationBlockEntity station) {
            return station;
        }
        throw new IllegalStateException("Expected ArcReactorStationBlockEntity at " + pos);
    }
}
