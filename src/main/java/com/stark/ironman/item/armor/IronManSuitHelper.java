package com.stark.ironman.item.armor;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * Utility queries for inspecting equipped Iron Man suit pieces and active suit tiers.
 */
public final class IronManSuitHelper {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private IronManSuitHelper() {
    }

    /**
     * Returns the {@link IronManSuitTier} of the item equipped in the given slot, if it is an Iron Man piece.
     */
    public static Optional<IronManSuitTier> getPieceTier(LivingEntity entity, EquipmentSlot slot) {
        ItemStack stack = entity.getItemBySlot(slot);
        if (stack.getItem() instanceof IronManArmorItem armorItem) {
            return Optional.of(armorItem.getSuitTier());
        }
        return Optional.empty();
    }

    /**
     * Returns the lowest tier across all four slots when a complete Iron Man suit is worn, or empty if incomplete.
     */
    public static Optional<IronManSuitTier> getFullSuitTier(LivingEntity entity) {
        IronManSuitTier lowest = null;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            Optional<IronManSuitTier> tier = getPieceTier(entity, slot);
            if (tier.isEmpty()) {
                return Optional.empty();
            }
            if (lowest == null || tier.get().getStage() < lowest.getStage()) {
                lowest = tier.get();
            }
        }
        return Optional.ofNullable(lowest);
    }

    /**
     * Checks whether all four equipped armor slots match the exact given {@link IronManSuitTier}.
     */
    public static boolean hasFullSuit(LivingEntity entity, IronManSuitTier exactTier) {
        if (entity == null || exactTier == null) {
            return false;
        }
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            Optional<IronManSuitTier> tier = getPieceTier(entity, slot);
            if (tier.isEmpty() || tier.get() != exactTier) {
                return false;
            }
        }
        return true;
    }

    /**
     * Checks whether the entity wears at least one Iron Man armor piece.
     */
    public static boolean hasAnySuitPiece(LivingEntity entity) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (getPieceTier(entity, slot).isPresent()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Counts how many Iron Man armor pieces are currently equipped.
     */
    public static int countEquippedPieces(LivingEntity entity) {
        int count = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (getPieceTier(entity, slot).isPresent()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Computes fall damage reduction when a complete 4-piece Iron Man suit is equipped.
     */
    public static float getFallDamageReduction(LivingEntity entity) {
        if (getFullSuitTier(entity).isEmpty()) {
            return 0.0F;
        }
        Optional<IronManSuitTier> bootsTier = getPieceTier(entity, EquipmentSlot.FEET);
        if (bootsTier.isPresent()) {
            return bootsTier.get().getFallDamageReduction();
        }
        Optional<IronManSuitTier> legsTier = getPieceTier(entity, EquipmentSlot.LEGS);
        return legsTier.map(tier -> tier.getFallDamageReduction() * 0.5F).orElse(0.0F);
    }
}
