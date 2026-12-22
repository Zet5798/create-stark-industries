package com.stark.ironman.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Shared inventory-drop, fluid coolant tank, and client-sync utilities for station {@link BlockEntity} implementations.
 */
public final class StationBlockEntityHelper {
    public static final int DEFAULT_COOLANT_CAPACITY = 4_000;
    private static final ThreadLocal<Boolean> DROPPING_INVENTORY = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private StationBlockEntityHelper() {
    }

    public static boolean isDroppingInventory() {
        return DROPPING_INVENTORY.get();
    }

    /**
     * Creates a 4,000 mB coolant tank accepting water/cryo-tagged fluids.
     * Stations rely on {@link #syncFluidIfNeeded} for throttled client updates instead of per-tick sync spam.
     */
    public static FluidTank createCoolantTank(BlockEntity owner) {
        return new FluidTank(DEFAULT_COOLANT_CAPACITY, fs -> fs.is(FluidTags.WATER)) {
            @Override
            protected void onContentsChanged() {
                owner.setChanged();
            }
        };
    }

    /**
     * Periodically syncs coolant telemetry to tracking clients without per-tick packet spam.
     */
    public static int syncFluidIfNeeded(
            BlockEntity blockEntity,
            int currentAmount,
            int maxCapacity,
            int lastSyncedAmount,
            long gameTime
    ) {
        if (currentAmount == lastSyncedAmount) {
            return lastSyncedAmount;
        }
        boolean boundary = currentAmount == 0 || currentAmount == maxCapacity;
        boolean periodicDelta = (gameTime % 10L == 0L)
                && (Math.abs(currentAmount - lastSyncedAmount) >= 100 || gameTime % 20L == 0L);
        if (boundary || periodicDelta) {
            syncToClient(blockEntity);
            return currentAmount;
        }
        return lastSyncedAmount;
    }

    public static void dropInventory(ItemStackHandler inventory, Level level, BlockPos pos) {
        SimpleContainer container = new SimpleContainer(inventory.getSlots());
        DROPPING_INVENTORY.set(Boolean.TRUE);
        try {
            for (int i = 0; i < inventory.getSlots(); i++) {
                ItemStack stack = inventory.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    container.setItem(i, stack.copy());
                    inventory.setStackInSlot(i, ItemStack.EMPTY);
                }
            }
        } finally {
            DROPPING_INVENTORY.remove();
        }
        Containers.dropContents(level, pos, container);
    }

    public static void syncToClient(BlockEntity blockEntity) {
        Level level = blockEntity.getLevel();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(blockEntity.getBlockPos(), blockEntity.getBlockState(), blockEntity.getBlockState(), 3);
        }
    }

    /**
     * Periodically syncs FE telemetry to tracking clients (for Create Goggles) without per-tick packet spam.
     */
    public static int syncEnergyIfNeeded(
            BlockEntity blockEntity,
            int currentEnergy,
            int maxEnergy,
            int lastSyncedEnergy,
            long gameTime
    ) {
        if (currentEnergy == lastSyncedEnergy) {
            return lastSyncedEnergy;
        }
        boolean boundary = currentEnergy == 0 || currentEnergy == maxEnergy;
        boolean periodicDelta = (gameTime % 10L == 0L) && (Math.abs(currentEnergy - lastSyncedEnergy) >= 500 || gameTime % 20L == 0L);
        if (boundary || periodicDelta) {
            syncToClient(blockEntity);
            return currentEnergy;
        }
        return lastSyncedEnergy;
    }

    /**
     * Handles fluid container items (e.g., Water Buckets) against a station block's fluid handler without opening the GUI.
     */
    public static ItemInteractionResult tryInteractFluidContainer(
            ItemStack stack,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {
        if (!stack.isEmpty() && FluidUtil.getFluidHandler(stack).isPresent()
                && FluidUtil.interactWithFluidHandler(player, hand, level, pos, hitResult.getDirection())) {
            if (!level.isClientSide) {
                var be = level.getBlockEntity(pos);
                if (be != null) {
                    syncToClient(be);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
