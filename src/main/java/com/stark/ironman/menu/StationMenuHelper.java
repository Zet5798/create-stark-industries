package com.stark.ironman.menu;

import com.stark.ironman.block.entity.StationBlockEntityHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

import java.util.List;

/**
 * Shared container helpers so station menus propagate slot changes back to their owning
 * {@link BlockEntity} and handle Shift+Click transfers uniformly.
 */
public final class StationMenuHelper {
    private StationMenuHelper() {
    }

    @FunctionalInterface
    public interface MoveItemFunction {
        boolean move(ItemStack stack, int startIndex, int endIndex, boolean reverseDirection);
    }

    /**
     * {@link SlotItemHandler} backed by a {@link BlockEntity} that marks the owning block entity
     * dirty and syncs block updates when stack counts change in place (e.g. Shift+Click merges).
     */
    public static class StationSlot extends SlotItemHandler {
        private final Runnable onSlotMutated;

        public StationSlot(
                IItemHandler itemHandler,
                int index,
                int xPosition,
                int yPosition,
                BlockEntity owner
        ) {
            this(itemHandler, index, xPosition, yPosition, () -> notifyOwner(owner));
        }

        public StationSlot(
                IItemHandler itemHandler,
                int index,
                int xPosition,
                int yPosition,
                Runnable onSlotMutated
        ) {
            super(itemHandler, index, xPosition, yPosition);
            this.onSlotMutated = onSlotMutated;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            onSlotMutated.run();
        }
    }

    public static void notifyOwner(BlockEntity owner) {
        if (!owner.isRemoved()) {
            owner.setChanged();
            StationBlockEntityHelper.syncToClient(owner);
        }
    }

    public static ItemStack quickMove(
            List<Slot> slots,
            Player player,
            int index,
            int containerSlotCount,
            int playerInsertEndExclusive,
            MoveItemFunction mover
    ) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack result = stack.copy();
        if (index < containerSlotCount) {
            if (!mover.move(stack, containerSlotCount, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!mover.move(stack, 0, playerInsertEndExclusive, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.getCount() == result.getCount()) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        ItemStack moved = result.copy();
        moved.setCount(result.getCount() - stack.getCount());
        slot.onTake(player, moved);
        return result;
    }
}
