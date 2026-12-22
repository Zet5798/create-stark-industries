package com.stark.ironman.item;

import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.event.IronManArmorEvents;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.BriefcaseSuitComponent;
import com.stark.ironman.suit.JarvisVoiceController;
import com.stark.ironman.suit.SuitDispatchHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Mark V Portable Armor Briefcase.
 * Stores up to a full 4-piece {@link IronManSuitTier#MARK_V} suit cleanly inside its chassis so
 * players can carry an armored suit anywhere for instant deployment and rapid fold-back.
 */
public class SuitBriefcaseItem extends Item {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public SuitBriefcaseItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }

        boolean ok = player.isShiftKeyDown()
                ? packMarkVIntoBriefcase(player, stack)
                : deployOrToggleBriefcase(player, stack);
        return ok
                ? InteractionResultHolder.sidedSuccess(stack, false)
                : InteractionResultHolder.fail(stack);
    }

    public static boolean deployOrToggleBriefcase(Player player, ItemStack briefcase) {
        if (!(player.level() instanceof ServerLevel sl) || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        BriefcaseSuitComponent stored = briefcase.getOrDefault(
                ModDataComponents.BRIEFCASE_SUIT.get(), BriefcaseSuitComponent.EMPTY);
        if (stored.isEmpty()) {
            // Convenience: if empty while player is wearing Mark V, fold straight in!
            if (isWearingAnyMarkV(player)) {
                return packMarkVIntoBriefcase(player, briefcase);
            }
            player.displayClientMessage(Component.translatable("message.ironman.briefcase_empty"), true);
            return false;
        }

        BriefcaseSuitComponent remaining = stored;
        int deployed = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack piece = stored.getSlot(slot);
            if (piece.isEmpty()) {
                continue;
            }
            ItemStack displaced = player.getItemBySlot(slot);
            if (!SuitDispatchHelper.canSwapArmorSlot(player, displaced)) {
                continue;
            }
            if (!displaced.isEmpty()) {
                if (!player.getInventory().add(displaced.copy())) {
                    player.drop(displaced.copy(), false);
                }
            }
            player.setItemSlot(slot, piece.copy());
            remaining = remaining.withSlot(slot, ItemStack.EMPTY);
            deployed++;
        }

        briefcase.set(ModDataComponents.BRIEFCASE_SUIT.get(), remaining);
        IronManArmorEvents.syncHulkbusterScaleModifiers(player);
        player.inventoryMenu.broadcastChanges();

        if (deployed > 0) {
            player.getData(com.stark.ironman.registry.ModAttachments.SUIT_STATE)
                    .triggerSuitDeploy(com.stark.ironman.suit.SuitStateAttachment.SUIT_DEPLOY_DURATION);
            sl.playSound(null, player.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.85F, 1.35F);
            sl.playSound(null, player.blockPosition(), ModSounds.SUIT_POWER_UP.get(), SoundSource.PLAYERS, 0.85F, 1.15F);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.0D, player.getZ(),
                    28, 0.45D, 0.65D, 0.45D, 0.08D);
            if (!stored.chestplate().isEmpty()
                    && remaining.chestplate().isEmpty()
                    && SuitEnergyHelper.getReactorTier(stored.chestplate()) > 0
                    && SuitEnergyHelper.getEnergy(stored.chestplate()) > 0
                    && player instanceof ServerPlayer sp) {
                JarvisVoiceController.triggerImmediateTierBoot(sp, IronManSuitTier.MARK_V);
            }
            player.displayClientMessage(Component.translatable("message.ironman.briefcase_deployed", deployed), true);
            return true;
        }
        return false;
    }

    public static boolean packMarkVIntoBriefcase(Player player, ItemStack briefcase) {
        if (!(player.level() instanceof ServerLevel sl) || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        BriefcaseSuitComponent stored = briefcase.getOrDefault(
                ModDataComponents.BRIEFCASE_SUIT.get(), BriefcaseSuitComponent.EMPTY);
        int packed = 0;

        // 1. Fold equipped Mark V pieces first
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (!stored.getSlot(slot).isEmpty()) {
                continue;
            }
            ItemStack worn = player.getItemBySlot(slot);
            if (isMarkVSlotPiece(worn, slot) && SuitDispatchHelper.canSwapArmorSlot(player, worn)) {
                stored = stored.withSlot(slot, worn.copy());
                player.setItemSlot(slot, ItemStack.EMPTY);
                packed++;
            }
        }

        // 2. Top off remaining empty suitcase slots from main inventory / offhand (skip armor slots so Binding is respected)
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack candidate = inv.items.get(i);
            if (candidate.getItem() instanceof IronManArmorItem armor && armor.getSuitTier() == IronManSuitTier.MARK_V) {
                EquipmentSlot slot = armor.getEquipmentSlot();
                if (stored.getSlot(slot).isEmpty()) {
                    stored = stored.withSlot(slot, candidate.copy());
                    inv.items.set(i, ItemStack.EMPTY);
                    packed++;
                }
            }
        }
        ItemStack offhand = inv.getItem(Inventory.SLOT_OFFHAND);
        if (offhand.getItem() instanceof IronManArmorItem offArmor && offArmor.getSuitTier() == IronManSuitTier.MARK_V) {
            EquipmentSlot slot = offArmor.getEquipmentSlot();
            if (stored.getSlot(slot).isEmpty()) {
                stored = stored.withSlot(slot, offhand.copy());
                inv.setItem(Inventory.SLOT_OFFHAND, ItemStack.EMPTY);
                packed++;
            }
        }

        briefcase.set(ModDataComponents.BRIEFCASE_SUIT.get(), stored);
        IronManArmorEvents.syncHulkbusterScaleModifiers(player);
        player.inventoryMenu.broadcastChanges();

        if (packed > 0) {
            sl.playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.75F, 1.65F);
            sl.playSound(null, player.blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, 0.8F, 1.4F);
            player.displayClientMessage(Component.translatable("message.ironman.briefcase_packed", stored.countPieces()), true);
            return true;
        }

        player.displayClientMessage(Component.translatable("message.ironman.briefcase_nothing_to_pack"), true);
        return false;
    }

    private static boolean isWearingAnyMarkV(Player player) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (isMarkVSlotPiece(player.getItemBySlot(slot), slot)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isMarkVSlotPiece(ItemStack stack, EquipmentSlot slot) {
        return stack.getItem() instanceof IronManArmorItem armor
                && armor.getSuitTier() == IronManSuitTier.MARK_V
                && armor.getEquipmentSlot() == slot;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !stack.getOrDefault(ModDataComponents.BRIEFCASE_SUIT.get(), BriefcaseSuitComponent.EMPTY).isEmpty();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        BriefcaseSuitComponent comp = stack.getOrDefault(
                ModDataComponents.BRIEFCASE_SUIT.get(), BriefcaseSuitComponent.EMPTY);
        if (comp.chestplate().isEmpty()) {
            return Math.round(13.0F * comp.countPieces() / 4.0F);
        }
        int max = Math.max(1, SuitEnergyHelper.getMaxEnergy(comp.chestplate()));
        return Math.round(13.0F * SuitEnergyHelper.getEnergy(comp.chestplate()) / max);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xEF4444;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        BriefcaseSuitComponent comp = stack.getOrDefault(
                ModDataComponents.BRIEFCASE_SUIT.get(), BriefcaseSuitComponent.EMPTY);
        if (comp.isEmpty()) {
            tooltipComponents.add(Component.translatable("tooltip.ironman.briefcase_empty")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            int count = comp.countPieces();
            String energyStr = comp.chestplate().isEmpty()
                    ? "0%"
                    : Math.round(100.0F * SuitEnergyHelper.getEnergy(comp.chestplate()) / Math.max(1, SuitEnergyHelper.getMaxEnergy(comp.chestplate()))) + "%";
            tooltipComponents.add(Component.translatable("tooltip.ironman.briefcase_loaded", count, energyStr)
                    .withStyle(ChatFormatting.RED));
        }
        tooltipComponents.add(Component.translatable("tooltip.ironman.briefcase_use")
                .withStyle(ChatFormatting.AQUA));
    }
}
