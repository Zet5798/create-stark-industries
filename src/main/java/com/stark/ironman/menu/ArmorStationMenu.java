package com.stark.ironman.menu;

import com.stark.ironman.block.entity.ArmorStationBlockEntity;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Container menu for customizing Iron Man armor colors, helmet style, HUD mode, and modular upgrades.
 */
public class ArmorStationMenu extends AbstractContainerMenu {
    public static final int BUTTON_CYCLE_COLOR = 0;
    public static final int BUTTON_CYCLE_HELMET = 1;
    public static final int BUTTON_TOGGLE_HUD_COMPACT = 2;
    public static final int BUTTON_INSTALL_MODULE = 3;

    private final ArmorStationBlockEntity blockEntity;
    private final ContainerLevelAccess access;

    public ArmorStationMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory, getBlockEntity(playerInventory, extraData.readBlockPos()));
    }

    public ArmorStationMenu(int containerId, Inventory playerInventory, ArmorStationBlockEntity blockEntity) {
        super(ModMenus.ARMOR_STATION.get(), containerId);
        this.blockEntity = blockEntity;
        this.access = ContainerLevelAccess.create(blockEntity.getLevel(), blockEntity.getBlockPos());

        var handler = blockEntity.getInventory();
        this.addSlot(new StationMenuHelper.StationSlot(handler, ArmorStationBlockEntity.SLOT_ARMOR, 26, 26, blockEntity));
        this.addSlot(new StationMenuHelper.StationSlot(handler, ArmorStationBlockEntity.SLOT_MODULE, 26, 54, blockEntity));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 92 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 150));
        }
    }

    public ArmorStationBlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!stillValid(player) || blockEntity.isRemoved()) {
            return false;
        }
        boolean validId = id >= BUTTON_CYCLE_COLOR && id <= BUTTON_INSTALL_MODULE;
        if (!validId) {
            return false;
        }
        if (!player.level().isClientSide) {
            switch (id) {
                case BUTTON_CYCLE_COLOR -> blockEntity.cycleColorPreset();
                case BUTTON_CYCLE_HELMET -> blockEntity.cycleHelmetStyle();
                case BUTTON_TOGGLE_HUD_COMPACT -> blockEntity.toggleCompactHud();
                case BUTTON_INSTALL_MODULE -> blockEntity.installSlottedModule();
            }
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
                ArmorStationBlockEntity.SLOT_COUNT,
                ArmorStationBlockEntity.SLOT_COUNT,
                this::moveItemStackTo
        );
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.ARMOR_STATION.get());
    }

    private static ArmorStationBlockEntity getBlockEntity(Inventory playerInventory, BlockPos pos) {
        if (playerInventory.player.level().getBlockEntity(pos) instanceof ArmorStationBlockEntity station) {
            return station;
        }
        throw new IllegalStateException("Expected ArmorStationBlockEntity at " + pos);
    }
}
