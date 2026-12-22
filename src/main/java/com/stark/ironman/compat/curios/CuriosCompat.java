package com.stark.ironman.compat.curios;

import com.stark.ironman.item.SuitBriefcaseItem;
import com.stark.ironman.item.SuitRemoteItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Isolated optional compatibility bridge for Curios API (NeoForge 1.21.1).
 * Always guard calls with {@code IronManMod.isCuriosLoaded()} so standalone launches never load Curios classes.
 */
public final class CuriosCompat {
    private CuriosCompat() {
    }

    /**
     * Returns the first {@link SuitRemoteItem} equipped in a Curios slot that has at least one linked dock.
     */
    public static ItemStack findLinkedRemote(Player player) {
        return findFirst(player, stack ->
                stack.getItem() instanceof SuitRemoteItem && !SuitRemoteItem.getHangar(stack).isEmpty());
    }

    /**
     * Returns the first {@link SuitRemoteItem} equipped in any Curios slot (linked or unlinked).
     */
    public static ItemStack findAnyRemote(Player player) {
        return findFirst(player, stack -> stack.getItem() instanceof SuitRemoteItem);
    }

    /**
     * Returns {@code true} if the player currently has a {@link SuitBriefcaseItem} equipped in any Curios slot.
     */
    public static boolean hasBriefcase(Player player) {
        return !findFirst(player, stack -> stack.getItem() instanceof SuitBriefcaseItem).isEmpty();
    }

    /**
     * Triggers {@link SuitBriefcaseItem#deployOrToggleBriefcase} on the first Curios-equipped briefcase
     * and writes the updated stack back through the Curios handler so contents sync cleanly.
     */
    public static boolean tryUseBriefcase(Player player) {
        Optional<ICuriosItemHandler> opt = CuriosApi.getCuriosInventory(player);
        if (opt.isEmpty()) {
            return false;
        }
        ICuriosItemHandler handler = opt.get();
        Optional<SlotResult> found = handler.findFirstCurio(stack -> stack.getItem() instanceof SuitBriefcaseItem);
        if (found.isEmpty()) {
            return false;
        }
        SlotResult result = found.get();
        SlotContext ctx = result.slotContext();
        ItemStack updated = result.stack().copy();
        boolean ok = SuitBriefcaseItem.deployOrToggleBriefcase(player, updated);
        if (ok) {
            handler.getStacksHandler(ctx.identifier()).ifPresent(stacksHandler ->
                    stacksHandler.getStacks().setStackInSlot(ctx.index(), updated));
        }
        return ok;
    }

    /**
     * Applies {@code mutator} to the player's first Curios-equipped {@link SuitRemoteItem} and writes it
     * back through the Curios stack handler so data-component edits persist and sync cleanly.
     */
    public static boolean mutateAnyRemote(Player player, Consumer<ItemStack> mutator) {
        Optional<ICuriosItemHandler> opt = CuriosApi.getCuriosInventory(player);
        if (opt.isEmpty()) {
            return false;
        }
        ICuriosItemHandler handler = opt.get();
        Optional<SlotResult> found = handler.findFirstCurio(stack -> stack.getItem() instanceof SuitRemoteItem);
        if (found.isEmpty()) {
            return false;
        }
        SlotResult result = found.get();
        SlotContext ctx = result.slotContext();
        ItemStack updated = result.stack().copy();
        mutator.accept(updated);
        handler.getStacksHandler(ctx.identifier()).ifPresent(stacksHandler ->
                stacksHandler.getStacks().setStackInSlot(ctx.index(), updated));
        return true;
    }

    private static ItemStack findFirst(Player player, Predicate<ItemStack> predicate) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(predicate))
                .map(SlotResult::stack)
                .orElse(ItemStack.EMPTY);
    }
}
