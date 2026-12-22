package com.stark.ironman.suit;

import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitHelper;
import com.stark.ironman.registry.ModDataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Queries and mutates suit customization components (colorways, helmet styles, HUD compactness,
 * and modular upgrade slot bonuses).
 */
public final class SuitCustomizationHelper {
    private SuitCustomizationHelper() {
    }

    public static SuitColorPreset getColorPreset(ItemStack stack) {
        return SuitColorPreset.byId(stack.get(ModDataComponents.SUIT_COLOR.get()));
    }

    public static void setColorPreset(ItemStack stack, SuitColorPreset preset) {
        stack.set(ModDataComponents.SUIT_COLOR.get(), preset.getId());
    }

    public static HelmetStyle getHelmetStyle(ItemStack stack) {
        return HelmetStyle.byId(stack.get(ModDataComponents.HELMET_STYLE.get()));
    }

    public static void setHelmetStyle(ItemStack stack, HelmetStyle style) {
        stack.set(ModDataComponents.HELMET_STYLE.get(), style.getId());
    }

    public static boolean isCompactHud(ItemStack helmet) {
        return Boolean.TRUE.equals(helmet.get(ModDataComponents.HUD_COMPACT.get()));
    }

    public static void setCompactHud(ItemStack helmet, boolean compact) {
        helmet.set(ModDataComponents.HUD_COMPACT.get(), compact);
    }

    public static SuitUpgradesComponent getUpgrades(ItemStack stack) {
        SuitUpgradesComponent comp = stack.get(ModDataComponents.SUIT_UPGRADES.get());
        return comp == null ? SuitUpgradesComponent.EMPTY : comp;
    }

    public static int getMaxUpgradeSlots(ItemStack stack) {
        if (stack.getItem() instanceof IronManArmorItem armor) {
            return armor.getSuitTier().getUpgradeSlots();
        }
        return 0;
    }

    public static boolean installUpgrade(ItemStack armorStack, SuitUpgradeType type) {
        if (!(armorStack.getItem() instanceof IronManArmorItem armor) || !type.isCompatibleWith(armor.getType())) {
            return false;
        }
        int max = getMaxUpgradeSlots(armorStack);
        if (max <= 0) {
            return false;
        }
        SuitUpgradesComponent current = getUpgrades(armorStack);
        if (current.upgrades().size() >= max) {
            return false;
        }
        armorStack.set(ModDataComponents.SUIT_UPGRADES.get(), current.withAdded(type, max));
        return true;
    }

    private static final EquipmentSlot[] ALL_ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public static int countSuitUpgradeAcrossArmor(LivingEntity entity, SuitUpgradeType type) {
        int total = 0;
        for (EquipmentSlot slot : ALL_ARMOR_SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.getItem() instanceof IronManArmorItem) {
                total += getUpgrades(stack).countOf(type);
            }
        }
        return total;
    }

    public static float getFlightEfficiencyMultiplier(LivingEntity entity) {
        if (IronManSuitHelper.getFullSuitTier(entity).isEmpty()) {
            return 1.0F;
        }
        int modules = countSuitUpgradeAcrossArmor(entity, SuitUpgradeType.FLIGHT_EFFICIENCY);
        return Math.max(0.35F, 1.0F - modules * 0.14F);
    }

    public static float getFlightSpeedBonusMultiplier(LivingEntity entity) {
        if (IronManSuitHelper.getFullSuitTier(entity).isEmpty()) {
            return 1.0F;
        }
        int modules = countSuitUpgradeAcrossArmor(entity, SuitUpgradeType.FLIGHT_EFFICIENCY);
        return 1.0F + modules * 0.10F;
    }

    public static float getWeaponDamageMultiplier(LivingEntity entity) {
        if (IronManSuitHelper.getFullSuitTier(entity).isEmpty()) {
            return 1.0F;
        }
        int modules = countSuitUpgradeAcrossArmor(entity, SuitUpgradeType.WEAPON_DAMAGE);
        return 1.0F + modules * 0.20F;
    }

    public static double getMovementUpgradeBonus(ItemStack stack) {
        return getUpgrades(stack).countOf(SuitUpgradeType.MOVEMENT_SERVO) * 0.10D;
    }

    public static int getEnergyCapacityBonus(ItemStack stack) {
        return getUpgrades(stack).countOf(SuitUpgradeType.ENERGY_CAPACITY) * 150_000;
    }
}
