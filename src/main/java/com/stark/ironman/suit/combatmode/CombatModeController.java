package com.stark.ironman.suit.combatmode;

import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.ManifestedShieldItem;
import com.stark.ironman.item.ManifestedWeaponItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.network.CombatModeSyncPayload;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.heavy.HeavyCombatController;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import com.stark.ironman.suit.nano.NanoCombatController;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Unified, zero-lag Suit Combat Mode controller for Mark L Nanotech, War Machine, and Hulkbuster.
 * Materializes locked weapons and shields directly into Mainhand/Offhand, safely parking
 * displaced gear so switching or holstering never loses or duplicates player items.
 */
public final class CombatModeController {
    private CombatModeController() {
    }

    public static boolean isManifestedStack(ItemStack stack) {
        return !stack.isEmpty() && stack.has(ModDataComponents.MANIFESTED_ATTACHMENT.get());
    }

    public static boolean isManifestedFor(LivingEntity owner, ItemStack stack) {
        if (!isManifestedStack(stack) || owner == null) {
            return false;
        }
        ManifestedWeaponComponent marker = stack.get(ModDataComponents.MANIFESTED_ATTACHMENT.get());
        return marker != null && owner.getUUID().equals(marker.ownerId());
    }

    public static boolean isHoldingForm(LivingEntity entity, ManifestedForm form) {
        if (entity == null || form == null) {
            return false;
        }
        ItemStack stack = form.isOffHandShield()
                ? entity.getItemBySlot(EquipmentSlot.OFFHAND)
                : entity.getItemBySlot(EquipmentSlot.MAINHAND);
        if (!isManifestedFor(entity, stack)) {
            return false;
        }
        if (stack.getItem() instanceof ManifestedWeaponItem w) {
            return w.getForm() == form;
        }
        if (stack.getItem() instanceof ManifestedShieldItem s) {
            return s.getForm() == form;
        }
        return false;
    }

    public static boolean isCombatModeActive(Player player) {
        return player != null && player.getData(ModAttachments.COMBAT_MODE).isActive();
    }

    public static boolean isModeDeployed(Player player, String modeKey) {
        if (player == null) {
            return false;
        }
        CombatModeAttachment state = player.getData(ModAttachments.COMBAT_MODE);
        return state.isActive() && modeKey.equals(state.getModeKey());
    }

    public static ItemStack createManifestedStack(Player owner, ManifestedForm form) {
        ItemStack stack = new ItemStack(ModItems.getManifestedWeaponItem(form).get());
        stack.set(ModDataComponents.MANIFESTED_ATTACHMENT.get(),
                new ManifestedWeaponComponent(owner.getUUID(), form.getId()));
        return stack;
    }

    public static void engageNanoMode(Player player, NanoAttachmentType type) {
        ManifestedForm mainForm = ManifestedForm.fromNano(type);
        ManifestedForm offForm = ManifestedForm.offhandForNano(type);
        if (mainForm == offForm) {
            // Aegis has no Mainhand sword; only Offhand shield
            if (offForm != null) {
                mainForm = null;
            }
        }
        if (mainForm == null && offForm == null) {
            retractCombatMode(player);
            return;
        }
        String key = "nano:" + type.getId();
        boolean wasDeployed = isModeDeployed(player, key);
        deployOrMorph(player, key, mainForm, offForm);
        if (!wasDeployed && !player.level().isClientSide) {
            com.stark.ironman.suit.JarvisVoiceController.onNanoModeEngaged(player, type);
        }
    }

    public static void engageHeavyMode(Player player, HeavyAttachmentType type) {
        ManifestedForm mainForm = ManifestedForm.fromHeavy(type);
        if (mainForm == null) {
            retractCombatMode(player);
            return;
        }
        String key = "heavy:" + type.getId();
        boolean wasDeployed = isModeDeployed(player, key);
        deployOrMorph(player, key, mainForm, null);
        if (!wasDeployed && !player.level().isClientSide && type == HeavyAttachmentType.HB_JACKHAMMER_ARM) {
            com.stark.ironman.suit.JarvisVoiceController.onHulkbusterJackhammerEngaged(player);
        }
    }

    public static void deployOrMorph(
            Player player,
            String modeKey,
            @Nullable ManifestedForm mainForm,
            @Nullable ManifestedForm offForm
    ) {
        if (player.level().isClientSide) {
            return;
        }
        if (mainForm == null && offForm == null) {
            retractCombatMode(player);
            return;
        }

        CombatModeAttachment state = player.getData(ModAttachments.COMBAT_MODE);
        if (!state.isActive() && (!state.getStashedMain().isEmpty() || !state.getStashedOffhand().isEmpty())) {
            // Flush any pending stashed stacks from a prior logout/canceled death before overwriting state
            restorePendingOnLogin(player);
        }
        Inventory inv = player.getInventory();
        int boundSlot = state.isActive() && state.getBoundSlot() >= 0 && state.getBoundSlot() < 9
                ? state.getBoundSlot()
                : inv.selected;
        if (boundSlot < 0 || boundSlot >= 9) {
            boundSlot = 0;
        }

        // Preserve any previously displaced items safely across morphs
        ItemStack stashedMain = state.isActive() ? state.getStashedMain() : ItemStack.EMPTY;
        ItemStack stashedOff = state.isActive() ? state.getStashedOffhand() : ItemStack.EMPTY;

        // Clear existing manifested items from current bound/offhand slots before capturing or restoring
        ItemStack currentMain = inv.getItem(boundSlot);
        if (isManifestedStack(currentMain)) {
            inv.setItem(boundSlot, ItemStack.EMPTY);
            currentMain = ItemStack.EMPTY;
        }
        ItemStack currentOff = inv.offhand.get(0);
        if (isManifestedStack(currentOff)) {
            inv.offhand.set(0, ItemStack.EMPTY);
            currentOff = ItemStack.EMPTY;
        }

        // Handle Mainhand transition
        if (mainForm != null) {
            if (!state.isActive() && !currentMain.isEmpty()) {
                stashedMain = currentMain.copy();
            } else if (state.isActive() && !currentMain.isEmpty()) {
                if (stashedMain.isEmpty()) {
                    stashedMain = currentMain.copy();
                } else {
                    // Do not silently overwrite an item placed in boundSlot while stashedMain is occupied
                    restoreToSlotOrInventory(player, -1, false, currentMain.copy(), true);
                }
            }
            inv.setItem(boundSlot, createManifestedStack(player, mainForm));
        } else if (!stashedMain.isEmpty()) {
            // Switching from dual/mainhand to offhand-only (e.g. Aegis): restore mainhand tool!
            restoreToSlotOrInventory(player, boundSlot, false, stashedMain, true);
            stashedMain = ItemStack.EMPTY;
        }

        // Handle Offhand transition
        if (offForm != null) {
            if (!state.isActive() && !currentOff.isEmpty()) {
                stashedOff = currentOff.copy();
            } else if (state.isActive() && !currentOff.isEmpty()) {
                if (stashedOff.isEmpty()) {
                    stashedOff = currentOff.copy();
                } else {
                    restoreToSlotOrInventory(player, -1, false, currentOff.copy(), true);
                }
            }
            inv.offhand.set(0, createManifestedStack(player, offForm));
        } else if (!stashedOff.isEmpty()) {
            // Switching from dual/offhand to mainhand-only: restore player's offhand item!
            restoreToSlotOrInventory(player, 0, true, stashedOff, true);
            stashedOff = ItemStack.EMPTY;
        }

        inv.selected = boundSlot;
        state.setDeployed(modeKey, boundSlot, stashedMain, stashedOff);
        player.inventoryMenu.broadcastChanges();

        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    player.getX(), player.getY() + 1.1D, player.getZ(),
                    10, 0.25D, 0.3D, 0.25D, 0.05D);
        }
        player.level().playSound(null, player.blockPosition(), ModSounds.HELMET_TOGGLE.get(),
                player.getSoundSource(), 0.7F, 1.35F);

        syncState(player, state);
    }

    public static void retractCombatMode(Player player) {
        retractInternal(player, true);
    }

    public static void retractForDeath(Player player) {
        boolean keepInv = player.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY);
        retractInternal(player, keepInv);
    }

    public static void retractOnLogout(Player player) {
        retractInternal(player, false);
    }

    public static void restorePendingOnLogin(Player player) {
        if (player == null || player.level().isClientSide) {
            return;
        }
        CombatModeAttachment state = player.getData(ModAttachments.COMBAT_MODE);
        if (state.isActive() || (state.getStashedMain().isEmpty() && state.getStashedOffhand().isEmpty())) {
            return;
        }
        ItemStack pendingMain = state.getStashedMain().copy();
        ItemStack pendingOff = state.getStashedOffhand().copy();
        state.clearState();
        if (!pendingMain.isEmpty()) {
            restoreToSlotOrInventory(player, -1, false, pendingMain, true);
        }
        if (!pendingOff.isEmpty()) {
            restoreToSlotOrInventory(player, 0, true, pendingOff, true);
        }
        player.inventoryMenu.broadcastChanges();
        syncState(player, state);
    }

    private static void retractInternal(Player player, boolean allowDrop) {
        if (player == null || player.level().isClientSide) {
            return;
        }
        CombatModeAttachment state = player.getData(ModAttachments.COMBAT_MODE);
        if (!state.isActive() && state.getStashedMain().isEmpty() && state.getStashedOffhand().isEmpty()) {
            return;
        }

        int boundSlot = state.getBoundSlot() >= 0 && state.getBoundSlot() < 9
                ? state.getBoundSlot()
                : player.getInventory().selected;
        ItemStack stashedMain = state.getStashedMain().copy();
        ItemStack stashedOff = state.getStashedOffhand().copy();

        String retractingKey = state.getModeKey();
        // Wipe any manifested items anywhere in player inventory (only runs on explicit retract!)
        clearAllManifestedStacks(player);
        state.clearState();
        if ("nano:aegis_shield".equals(retractingKey)) {
            var nano = player.getData(ModAttachments.NANO_STATE);
            if (nano.isAegisActive() || nano.getAegisRegenTimer() > 0) {
                nano.setAegisActive(false);
                nano.setAegisRegenTimer(0);
            }
        }

        ItemStack leftoverMain = stashedMain.isEmpty()
                ? ItemStack.EMPTY
                : restoreToSlotOrInventory(player, boundSlot, false, stashedMain, allowDrop);
        ItemStack leftoverOff = stashedOff.isEmpty()
                ? ItemStack.EMPTY
                : restoreToSlotOrInventory(player, 0, true, stashedOff, allowDrop);

        if (!allowDrop && (!leftoverMain.isEmpty() || !leftoverOff.isEmpty())) {
            state.setPendingRestore(leftoverMain, leftoverOff);
        }

        player.inventoryMenu.broadcastChanges();
        player.level().playSound(null, player.blockPosition(), ModSounds.HELMET_TOGGLE.get(),
                player.getSoundSource(), 0.65F, 0.85F);
        syncState(player, state);
    }

    public static void tickCombatMode(Player player) {
        if (player.level().isClientSide) {
            return;
        }
        CombatModeAttachment state = player.getData(ModAttachments.COMBAT_MODE);
        if (!state.isActive()) {
            return;
        }

        // 1. Validate chestplate and specific mode authorization remain valid (O(1))
        String key = state.getModeKey();
        ManifestedForm expectedMain = null;
        ManifestedForm expectedOff = null;
        if (key.startsWith("nano:")) {
            NanoAttachmentType type = NanoAttachmentType.byId(key.substring(5));
            if (type == null || !NanoCombatController.hasNanotechChestplate(player)
                    || !NanoCombatController.getChestComponent(player).hasUnlocked(type)) {
                retractCombatMode(player);
                return;
            }
            expectedOff = ManifestedForm.offhandForNano(type);
            expectedMain = (type == NanoAttachmentType.AEGIS_SHIELD) ? null : ManifestedForm.fromNano(type);
        } else if (key.startsWith("heavy:")) {
            HeavyAttachmentType type = HeavyAttachmentType.byId(key.substring(6));
            var tierOpt = HeavyCombatController.getHeavyChestTier(player);
            if (type == null || tierOpt.isEmpty() || tierOpt.get() != type.getRequiredTier()
                    || !HeavyCombatController.getChestComponent(player).hasInstalled(type)) {
                retractCombatMode(player);
                return;
            }
            expectedMain = ManifestedForm.fromHeavy(type);
        } else {
            retractCombatMode(player);
            return;
        }

        // 2. Anti-dupe cursor guard if survival inventory was opened and weapon dragged
        if (!player.containerMenu.getCarried().isEmpty() && isManifestedStack(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
            retractCombatMode(player);
            return;
        }

        // 3. Validate expected bound slots match without scanning whole inventory (O(1))
        Inventory inv = player.getInventory();
        int boundSlot = state.getBoundSlot();
        if (boundSlot < 0 || boundSlot >= 9) {
            retractCombatMode(player);
            return;
        }
        if (expectedMain != null) {
            ItemStack mainStack = inv.getItem(boundSlot);
            if (!isManifestedFor(player, mainStack)) {
                retractCombatMode(player);
                return;
            }
        }
        if (expectedOff != null) {
            ItemStack offStack = inv.offhand.get(0);
            if (!isManifestedFor(player, offStack)) {
                retractCombatMode(player);
                return;
            }
        }

        // Auto-retract if player is inside an external container UI
        if (!(player.containerMenu instanceof InventoryMenu)) {
            retractCombatMode(player);
        }
    }

    public static boolean isFormAuthorized(Player player, ManifestedForm form) {
        if (player == null || form == null) {
            return false;
        }
        CombatModeAttachment state = player.getData(ModAttachments.COMBAT_MODE);
        if (!state.isActive()) {
            return false;
        }
        String key = state.getModeKey();
        if (key.startsWith("nano:")) {
            NanoAttachmentType type = NanoAttachmentType.byId(key.substring(5));
            if (type == null || !NanoCombatController.hasNanotechChestplate(player)
                    || !NanoCombatController.getChestComponent(player).hasUnlocked(type)) {
                return false;
            }
            return form == ManifestedForm.fromNano(type) || form == ManifestedForm.offhandForNano(type);
        }
        if (key.startsWith("heavy:")) {
            HeavyAttachmentType type = HeavyAttachmentType.byId(key.substring(6));
            var tierOpt = HeavyCombatController.getHeavyChestTier(player);
            if (type == null || tierOpt.isEmpty() || tierOpt.get() != type.getRequiredTier()
                    || !HeavyCombatController.getChestComponent(player).hasInstalled(type)) {
                return false;
            }
            return form == ManifestedForm.fromHeavy(type);
        }
        return false;
    }

    public static boolean fireManifestedMainhand(ServerPlayer player, ManifestedForm form) {
        if (!isCombatModeActive(player) || !isHoldingForm(player, form) || !isFormAuthorized(player, form)) {
            return false;
        }
        return switch (form) {
            case NANO_CANNON_ARM -> NanoCombatController.triggerCannonFromHand(player, false);
            case NANO_MEGA_CANNON -> NanoCombatController.triggerCannonFromHand(player, true);
            case NANO_ZERO_CANNON -> NanoCombatController.triggerZeroCannonFromHand(player);
            case NANO_HOOK_CANNON -> NanoCombatController.triggerHookCannonFromHand(player);
            case WM_ARC_TASER -> HeavyCombatController.triggerTaserFromHand(player);
            case HB_JACKHAMMER_FIST -> HeavyCombatController.performJackhammerPunch(player, true);
            default -> false;
        };
    }

    public static void onManifestedBladeSwing(ServerPlayer player) {
        NanoCombatController.performBladeSlash(player);
    }

    public static void onManifestedJackhammerHit(ServerPlayer player) {
        HeavyCombatController.performJackhammerPunch(player, false);
    }

    public static void clearAllManifestedStacks(Player player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (isManifestedStack(inv.getItem(i))) {
                inv.setItem(i, ItemStack.EMPTY);
            }
        }
        if (player.containerMenu != null) {
            for (var slot : player.containerMenu.slots) {
                if (isManifestedStack(slot.getItem())) {
                    slot.set(ItemStack.EMPTY);
                }
            }
            if (isManifestedStack(player.containerMenu.getCarried())) {
                player.containerMenu.setCarried(ItemStack.EMPTY);
            }
        }
    }

    /**
     * Zero-cost per-item guard invoked only while a manifested Stack sits in an inventory.
     * Immediately evaporates any copied, displaced, unarmored, or crafting-grid item.
     */
    public static void enforceInventoryTick(Player player, ItemStack stack, ManifestedForm form) {
        if (player.level().isClientSide || stack.isEmpty()) {
            return;
        }
        CombatModeAttachment state = player.getData(ModAttachments.COMBAT_MODE);
        if (!state.isActive() || !isManifestedFor(player, stack)) {
            stack.setCount(0);
            return;
        }
        boolean validSlot;
        if (form.isOffHandShield()) {
            validSlot = (player.getOffhandItem() == stack);
        } else {
            int bound = state.getBoundSlot();
            validSlot = bound >= 0 && bound < 9 && (player.getInventory().getItem(bound) == stack);
        }
        if (!validSlot) {
            stack.setCount(0);
            retractCombatMode(player);
        }
    }

    private static ItemStack restoreToSlotOrInventory(
            Player player, int slot, boolean offhand, ItemStack item, boolean allowDrop) {
        if (item.isEmpty() || isManifestedStack(item)) {
            return ItemStack.EMPTY;
        }
        Inventory inv = player.getInventory();
        if (offhand) {
            if (inv.offhand.get(0).isEmpty()) {
                inv.offhand.set(0, item);
                return ItemStack.EMPTY;
            }
        } else if (slot >= 0 && slot < 9 && inv.getItem(slot).isEmpty()) {
            inv.setItem(slot, item);
            return ItemStack.EMPTY;
        }
        if (inv.add(item)) {
            return ItemStack.EMPTY;
        }
        if (allowDrop) {
            player.drop(item, false);
            return ItemStack.EMPTY;
        }
        return item;
    }

    public static void syncState(Player player, CombatModeAttachment state) {
        state.consumeDirty();
        if (player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                    sp,
                    new CombatModeSyncPayload(sp.getId(), state.isActive(), state.getModeKey(), state.getBoundSlot())
            );
        }
    }
}
