package com.stark.ironman.suit;

import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.entity.VeronicaPodEntity;
import com.stark.ironman.event.IronManArmorEvents;
import com.stark.ironman.item.SuitBriefcaseItem;
import com.stark.ironman.item.SuitRemoteItem;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ChunkPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Coordinates remote suit deployment from linked home {@link ChargingStationBlockEntity} docks,
 * cross-chunk atomic armor swapping, Stage 3+ homing arrival, and Hulkbuster Veronica orbital drops.
 */
public final class SuitDispatchHelper {
    public static final int DISPATCH_ENERGY_COST = 10_000;
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final int[] DOCK_SLOTS = {
            ChargingStationBlockEntity.SLOT_HEAD,
            ChargingStationBlockEntity.SLOT_CHEST,
            ChargingStationBlockEntity.SLOT_LEGS,
            ChargingStationBlockEntity.SLOT_FEET
    };

    private SuitDispatchHelper() {
    }

    /**
     * Handles the dedicated Suit Call keybind ({@code K}): triggers the player's first linked
     * {@link SuitRemoteItem}, or falls back to any carried {@link SuitBriefcaseItem}.
     */
    public static boolean handleCallKeybind(Player player) {
        if (!player.isAlive() || player.isSpectator()) {
            return false;
        }
        ItemStack briefcaseFallback = ItemStack.EMPTY;

        List<ItemStack> scan = new ArrayList<>();
        scan.add(player.getMainHandItem());
        scan.add(player.getOffhandItem());
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            scan.add(inv.getItem(i));
        }

        for (ItemStack stack : scan) {
            if (stack.getItem() instanceof SuitRemoteItem) {
                if (!SuitRemoteItem.getHangar(stack).isEmpty()) {
                    return dispatchFromRemote(player, stack);
                }
            } else if (stack.getItem() instanceof SuitBriefcaseItem && briefcaseFallback.isEmpty()) {
                briefcaseFallback = stack;
            }
        }

        if (com.stark.ironman.IronManMod.isCuriosLoaded()) {
            ItemStack curiosRemote = com.stark.ironman.compat.curios.CuriosCompat.findLinkedRemote(player);
            if (!curiosRemote.isEmpty()) {
                return dispatchFromRemote(player, curiosRemote);
            }
        }

        if (!briefcaseFallback.isEmpty()) {
            return SuitBriefcaseItem.deployOrToggleBriefcase(player, briefcaseFallback);
        }

        if (com.stark.ironman.IronManMod.isCuriosLoaded()
                && com.stark.ironman.compat.curios.CuriosCompat.hasBriefcase(player)) {
            return com.stark.ironman.compat.curios.CuriosCompat.tryUseBriefcase(player);
        }

        player.displayClientMessage(Component.translatable("message.ironman.no_call_device"), true);
        return false;
    }

    public static boolean dispatchFromRemote(Player player, ItemStack remoteStack) {
        return dispatchFromRemote(player, remoteStack, SuitRemoteItem.getHangar(remoteStack).activeIndex());
    }

    public static boolean dispatchFromRemote(Player player, ItemStack remoteStack, int dockIndex) {
        if (!(player.level() instanceof ServerLevel pl) || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        if (player.getCooldowns().isOnCooldown(remoteStack.getItem())) {
            return false;
        }
        LinkedHangarComponent hangar = SuitRemoteItem.getHangar(remoteStack);
        LinkedHangarComponent.DockEntry entry = hangar.getEntry(dockIndex);
        LinkedDockComponent dock = entry != null ? entry.toLinkedDock() : remoteStack.get(ModDataComponents.LINKED_DOCK.get());
        if (dock == null) {
            player.displayClientMessage(Component.translatable("message.ironman.remote_not_linked"), true);
            return false;
        }

        MinecraftServer server = pl.getServer();
        ServerLevel dockLevel = server.getLevel(ResourceKey.create(Registries.DIMENSION, dock.dimensionId()));
        if (dockLevel == null) {
            player.getCooldowns().addCooldown(remoteStack.getItem(), 20);
            player.displayClientMessage(Component.translatable("message.ironman.remote_dock_missing"), true);
            return false;
        }

        BlockPos dockPos = dock.pos();
        if (!dockLevel.mayInteract(player, dockPos)) {
            player.getCooldowns().addCooldown(remoteStack.getItem(), 20);
            player.displayClientMessage(Component.translatable("message.ironman.remote_dock_unauthorized"), true);
            return false;
        }
        ChunkPos cp = new ChunkPos(dockPos);
        boolean wasLoaded = dockLevel.hasChunk(cp.x, cp.z);
        if (!wasLoaded && !player.getAbilities().instabuild
                && !player.getData(ModAttachments.SUIT_STATE).tryAcquireRemoteChunkLoadCooldown(pl.getGameTime(), 20)) {
            return false;
        }
        boolean chunkForced = false;
        boolean dispatchedOk = false;

        try {
            if (!wasLoaded) {
                IronManMod.SUIT_CALL_TICKETS.forceChunk(dockLevel, dockPos, cp.x, cp.z, true, false);
                chunkForced = true;
                dockLevel.getChunk(cp.x, cp.z);
            }
            if (!(dockLevel.getBlockEntity(dockPos) instanceof ChargingStationBlockEntity station)) {
                player.displayClientMessage(Component.translatable("message.ironman.remote_dock_missing"), true);
                return false;
            }
            if (!station.isAccessibleBy(player)) {
                player.displayClientMessage(Component.translatable("message.ironman.remote_dock_unauthorized"), true);
                return false;
            }

            IronManSuitTier highestTier = null;
            int dockedCount = 0;
            for (int slotIdx : DOCK_SLOTS) {
                ItemStack st = station.getInventory().getStackInSlot(slotIdx);
                if (!st.isEmpty() && st.getItem() instanceof IronManArmorItem armor) {
                    dockedCount++;
                    if (highestTier == null || armor.getSuitTier().getStage() > highestTier.getStage()) {
                        highestTier = armor.getSuitTier();
                    }
                }
            }

            if (dockedCount == 0 || highestTier == null) {
                player.displayClientMessage(Component.translatable("message.ironman.remote_dock_empty"), true);
                return false;
            }

            if (highestTier.getStage() < 3) {
                player.displayClientMessage(Component.translatable("message.ironman.remote_stage3_only"), true);
                return false;
            }

            int dispatchCost = com.stark.ironman.config.IronManConfig.getSuitDispatchEnergyCost();
            if (!player.getAbilities().instabuild) {
                int avail = station.getEnergyStorage().getEnergyStored();
                if (avail < dispatchCost) {
                    player.displayClientMessage(
                            Component.translatable("message.ironman.remote_dock_low_power", dispatchCost),
                            true
                    );
                    return false;
                }
                int remaining = dispatchCost;
                while (remaining > 0) {
                    int drained = station.getEnergyStorage().extractEnergy(remaining, false);
                    if (drained <= 0) {
                        break;
                    }
                    remaining -= drained;
                }
            }

            // Atomically extract docked pieces from station
            ItemStack[] dispatched = new ItemStack[4];
            for (int i = 0; i < 4; i++) {
                ItemStack inSlot = station.getInventory().getStackInSlot(DOCK_SLOTS[i]);
                if (!inSlot.isEmpty() && inSlot.getItem() instanceof IronManArmorItem) {
                    dispatched[i] = inSlot.copy();
                    station.getInventory().setStackInSlot(DOCK_SLOTS[i], ItemStack.EMPTY);
                } else {
                    dispatched[i] = ItemStack.EMPTY;
                }
            }
            station.setChanged();

            dispatchedOk = true;
            player.getCooldowns().addCooldown(remoteStack.getItem(), 40);

            if (highestTier == IronManSuitTier.HULKBUSTER) {
                VeronicaPodEntity pod = new VeronicaPodEntity(pl, player, dock, dispatched);
                if (!pl.addFreshEntity(pod)) {
                    ItemStack[] leftovers = returnItemsToDock(server, dock, dispatched, player.getUUID());
                    for (ItemStack rem : leftovers) {
                        if (!rem.isEmpty() && !player.getInventory().add(rem.copy())) {
                            player.drop(rem.copy(), false);
                        }
                    }
                    if (!player.getAbilities().instabuild && dispatchCost > 0) {
                        int remaining = dispatchCost;
                        while (remaining > 0) {
                            int refunded = station.getEnergyStorage().receiveEnergy(remaining, false);
                            if (refunded <= 0) {
                                break;
                            }
                            remaining -= refunded;
                        }
                        station.setChanged();
                    }
                    dispatchedOk = false;
                    return false;
                }
                pl.playSound(null, player.blockPosition(), ModSounds.SUIT_POWER_UP.get(),
                        SoundSource.PLAYERS, 1.0F, 0.72F);
                player.displayClientMessage(Component.translatable("message.ironman.veronica_inbound"), true);
                return true;
            }

            // Direct homing suit arrival for Mark XLVI Advanced, War Machine, Nanotech
            equipDispatchedSuit(player, dispatched, dock);
            pl.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0D, player.getZ(),
                    36, 0.55D, 0.75D, 0.55D, 0.12D);
            pl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.5D, player.getZ(),
                    18, 0.35D, 0.45D, 0.35D, 0.06D);
            pl.playSound(null, player.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.85F, 1.25F);
            pl.playSound(null, player.blockPosition(), ModSounds.SUIT_POWER_UP.get(), SoundSource.PLAYERS, 0.95F, 1.25F);
            if (player instanceof ServerPlayer sp) {
                JarvisVoiceController.triggerImmediateTierBoot(sp, highestTier);
            }
            player.displayClientMessage(Component.translatable("message.ironman.remote_suit_equipped"), true);
            return true;
        } finally {
            if (!dispatchedOk) {
                player.getCooldowns().addCooldown(remoteStack.getItem(), 20);
            }
            if (chunkForced) {
                IronManMod.SUIT_CALL_TICKETS.forceChunk(dockLevel, dockPos, cp.x, cp.z, false, false);
            }
        }
    }

    public static boolean canSwapArmorSlot(Player player, ItemStack worn) {
        return worn.isEmpty()
                || player.getAbilities().instabuild
                || !EnchantmentHelper.has(worn, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE);
    }

    /**
     * Equips dispatched armor onto the player and sends displaced armor pieces back into the
     * linked dock station cleanly (falling back to player inventory / drop if unavailable).
     */
    public static void equipDispatchedSuit(
            Player player,
            ItemStack[] dispatched,
            @Nullable LinkedDockComponent dock
    ) {
        if (!(player.level() instanceof ServerLevel sl)) {
            return;
        }
        ItemStack[] displacedForDock = {
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
        };
        for (int i = 0; i < 4; i++) {
            ItemStack incoming = i < dispatched.length ? dispatched[i] : ItemStack.EMPTY;
            if (incoming.isEmpty()) {
                continue;
            }
            ItemStack worn = player.getItemBySlot(ARMOR_SLOTS[i]);
            if (!canSwapArmorSlot(player, worn)) {
                displacedForDock[i] = incoming.copy();
                continue;
            }
            if (!worn.isEmpty()) {
                if (worn.getItem() instanceof IronManArmorItem) {
                    displacedForDock[i] = worn.copy();
                } else if (!player.getInventory().add(worn.copy())) {
                    player.drop(worn.copy(), false);
                }
            }
            player.setItemSlot(ARMOR_SLOTS[i], incoming.copy());
        }

        IronManArmorEvents.syncHulkbusterScaleModifiers(player);
        player.getData(com.stark.ironman.registry.ModAttachments.SUIT_STATE)
                .triggerSuitDeploy(SuitStateAttachment.SUIT_DEPLOY_DURATION);
        player.inventoryMenu.broadcastChanges();

        // Attempt to park any displaced Iron Man pieces cleanly back inside the linked dock
        ItemStack[] leftovers = returnItemsToDock(sl.getServer(), dock, displacedForDock, player.getUUID());
        for (ItemStack rem : leftovers) {
            if (!rem.isEmpty() && !player.getInventory().add(rem.copy())) {
                player.drop(rem.copy(), false);
            }
        }
    }

    public static ItemStack[] returnItemsToDock(
            MinecraftServer server,
            @Nullable LinkedDockComponent dock,
            ItemStack[] items
    ) {
        return returnItemsToDock(server, dock, items, null);
    }

    public static ItemStack[] returnItemsToDock(
            MinecraftServer server,
            @Nullable LinkedDockComponent dock,
            ItemStack[] items,
            @Nullable UUID expectedOwnerUuid
    ) {
        ItemStack[] remaining = new ItemStack[items.length];
        for (int i = 0; i < items.length; i++) {
            remaining[i] = items[i] == null ? ItemStack.EMPTY : items[i].copy();
        }
        if (dock == null) {
            return remaining;
        }

        boolean any = false;
        for (ItemStack st : remaining) {
            if (!st.isEmpty()) {
                any = true;
                break;
            }
        }
        if (!any) {
            return remaining;
        }

        ServerLevel dockLevel = server.getLevel(ResourceKey.create(Registries.DIMENSION, dock.dimensionId()));
        if (dockLevel == null) {
            return remaining;
        }
        BlockPos pos = dock.pos();
        ChunkPos cp = new ChunkPos(pos);
        boolean wasLoaded = dockLevel.hasChunk(cp.x, cp.z);
        boolean chunkForced = false;
        try {
            if (!wasLoaded) {
                IronManMod.SUIT_CALL_TICKETS.forceChunk(dockLevel, pos, cp.x, cp.z, true, false);
                chunkForced = true;
                dockLevel.getChunk(cp.x, cp.z);
            }
            if (dockLevel.getBlockEntity(pos) instanceof ChargingStationBlockEntity station
                    && station.isAccessibleBy(expectedOwnerUuid)) {
                for (int i = 0; i < 4 && i < remaining.length; i++) {
                    if (!remaining[i].isEmpty()
                            && station.getInventory().getStackInSlot(DOCK_SLOTS[i]).isEmpty()
                            && station.getInventory().isItemValid(DOCK_SLOTS[i], remaining[i])) {
                        station.getInventory().setStackInSlot(DOCK_SLOTS[i], remaining[i]);
                        remaining[i] = ItemStack.EMPTY;
                    }
                }
                station.setChanged();
            }
        } finally {
            if (chunkForced) {
                IronManMod.SUIT_CALL_TICKETS.forceChunk(dockLevel, pos, cp.x, cp.z, false, false);
            }
        }
        return remaining;
    }
}
