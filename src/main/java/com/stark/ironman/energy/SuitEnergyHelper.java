package com.stark.ironman.energy;

import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.item.ArcReactorItem;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.suit.SuitCustomizationHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * Central energy calculation, storage, Arc Reactor generation, and suit power distribution logic.
 */
public final class SuitEnergyHelper {
    public static final int MAX_REACTOR_CAPACITY_UPGRADES = 4;
    public static final int MAX_REACTOR_OUTPUT_UPGRADES = 4;
    public static final int CAPACITY_BONUS_PER_UPGRADE = 150_000;
    public static final int MK2_REACTOR_CAPACITY_BONUS = 250_000;

    private static final EquipmentSlot[] DISTRIBUTABLE_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private SuitEnergyHelper() {
    }

    /**
     * Reads current stored FE on an energy-capable stack, clamped to {@link #getMaxEnergy(ItemStack)}.
     */
    public static int getEnergy(ItemStack stack) {
        Integer stored = stack.get(ModDataComponents.ENERGY.get());
        if (stored == null || stored <= 0) {
            return 0;
        }
        return Math.min(stored, getMaxEnergy(stack));
    }

    /**
     * Writes stored FE clamped between 0 and {@link #getMaxEnergy(ItemStack)}.
     */
    public static void setEnergy(ItemStack stack, int energy) {
        int max = getMaxEnergy(stack);
        stack.set(ModDataComponents.ENERGY.get(), Mth.clamp(energy, 0, max));
    }

    /**
     * Returns maximum FE capacity of an armor piece or Arc Reactor item.
     */
    public static int getMaxEnergy(ItemStack stack) {
        if (stack.getItem() instanceof ArcReactorItem reactorItem) {
            int base = reactorItem.getReactorTier() >= 2 ? 400_000 : 120_000;
            return base + getCapacityUpgrades(stack) * 100_000;
        }
        if (!(stack.getItem() instanceof IronManArmorItem armorItem)) {
            return 0;
        }
        IronManSuitTier tier = armorItem.getSuitTier();
        if (armorItem.getType() != ArmorItem.Type.CHESTPLATE) {
            return switch (tier) {
                case PROTOTYPE -> 15_000;
                case MARK_II -> 30_000;
                case POWERED, MARK_V -> 40_000;
                case ADVANCED, WAR_MACHINE, HULKBUSTER -> 100_000;
                case NANOTECH -> 200_000;
            };
        }
        int base = IronManConfig.getTierMaxEnergy(tier);
        int upgrades = getCapacityUpgrades(stack);
        int reactorBonus = getReactorTier(stack) >= 2 ? MK2_REACTOR_CAPACITY_BONUS : 0;
        int moduleBonus = SuitCustomizationHelper.getEnergyCapacityBonus(stack);
        return base + upgrades * CAPACITY_BONUS_PER_UPGRADE + reactorBonus + moduleBonus;
    }

    /**
     * Returns installed Arc Reactor tier (0 = none, 1 = Mk I, 2 = Mk II).
     */
    public static int getReactorTier(ItemStack stack) {
        if (stack.getItem() instanceof ArcReactorItem reactorItem) {
            return reactorItem.getReactorTier();
        }
        Integer stored = stack.get(ModDataComponents.ARC_REACTOR_TIER.get());
        if (stored != null) {
            return Mth.clamp(stored, 0, 2);
        }
        if (stack.getItem() instanceof IronManArmorItem armorItem && armorItem.getType() == ArmorItem.Type.CHESTPLATE) {
            return armorItem.getSuitTier().getStage() >= 2 ? (armorItem.getSuitTier().getStage() >= 3 ? 2 : 1) : 0;
        }
        return 0;
    }

    public static void setReactorTier(ItemStack stack, int tier) {
        stack.set(ModDataComponents.ARC_REACTOR_TIER.get(), Mth.clamp(tier, 0, 2));
        setEnergy(stack, getEnergy(stack));
    }

    public static int getCapacityUpgrades(ItemStack stack) {
        Integer val = stack.get(ModDataComponents.CAPACITY_UPGRADES.get());
        return val == null ? 0 : Mth.clamp(val, 0, MAX_REACTOR_CAPACITY_UPGRADES);
    }

    public static int getOutputUpgrades(ItemStack stack) {
        Integer val = stack.get(ModDataComponents.OUTPUT_UPGRADES.get());
        return val == null ? 0 : Mth.clamp(val, 0, MAX_REACTOR_OUTPUT_UPGRADES);
    }

    public static boolean addCapacityUpgrade(ItemStack stack) {
        int current = getCapacityUpgrades(stack);
        if (current >= MAX_REACTOR_CAPACITY_UPGRADES) {
            return false;
        }
        stack.set(ModDataComponents.CAPACITY_UPGRADES.get(), current + 1);
        return true;
    }

    public static boolean addOutputUpgrade(ItemStack stack) {
        int current = getOutputUpgrades(stack);
        if (current >= MAX_REACTOR_OUTPUT_UPGRADES) {
            return false;
        }
        stack.set(ModDataComponents.OUTPUT_UPGRADES.get(), current + 1);
        return true;
    }

    /**
     * Copies/merges installed Arc Reactor capacity and output upgrades from {@code source} onto {@code target},
     * clamping to the per-reactor upgrade caps. Callers are responsible for reclamping stored FE if needed.
     */
    public static void mergeReactorUpgrades(ItemStack source, ItemStack target) {
        int capUp = Math.min(MAX_REACTOR_CAPACITY_UPGRADES, getCapacityUpgrades(source) + getCapacityUpgrades(target));
        int outUp = Math.min(MAX_REACTOR_OUTPUT_UPGRADES, getOutputUpgrades(source) + getOutputUpgrades(target));
        if (capUp > 0) {
            target.set(ModDataComponents.CAPACITY_UPGRADES.get(), capUp);
        }
        if (outUp > 0) {
            target.set(ModDataComponents.OUTPUT_UPGRADES.get(), outUp);
        }
    }

    /**
     * Computes passive FE generated per tick by the chestplate's or item's Arc Reactor.
     */
    public static int getReactorGenerationPerTick(ItemStack stack) {
        int reactorTier = getReactorTier(stack);
        if (reactorTier <= 0) {
            return 0;
        }
        int baseGen = reactorTier >= 2
                ? safelyReadConfig(IronManConfig.ARC_REACTOR_GEN_MK2, 350)
                : safelyReadConfig(IronManConfig.ARC_REACTOR_GEN_MK1, 120);
        if (stack.getItem() instanceof IronManArmorItem armor) {
            var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(armor.getSuitTier());
            if (override != null && override.generationPerTick().isPresent()) {
                baseGen = override.generationPerTick().get();
            }
        }
        int outputUpgrades = getOutputUpgrades(stack);
        return Math.round(baseGen * (1.0F + 0.35F * outputUpgrades));
    }

    /**
     * Returns maximum FE/t transfer throughput for charging and energy distribution.
     */
    public static int getTransferRate(ItemStack stack) {
        int base = 2_500;
        if (stack.getItem() instanceof IronManArmorItem armor) {
            base = switch (armor.getSuitTier()) {
                case PROTOTYPE -> 1_000;
                case MARK_II -> 3_000;
                case POWERED, MARK_V -> 4_000;
                case ADVANCED, WAR_MACHINE, HULKBUSTER -> 12_000;
                case NANOTECH -> 25_000;
            };
        }
        return base + getOutputUpgrades(stack) * 2_000;
    }

    /**
     * Inserts up to {@code maxReceive} FE into {@code stack} and returns the amount actually accepted.
     */
    public static int receiveEnergy(ItemStack stack, int maxReceive, boolean simulate) {
        if (maxReceive <= 0) {
            return 0;
        }
        int maxEnergy = getMaxEnergy(stack);
        if (maxEnergy <= 0) {
            return 0;
        }
        int current = getEnergy(stack);
        int accepted = Math.min(maxEnergy - current, Math.min(maxReceive, getTransferRate(stack)));
        if (!simulate && accepted > 0) {
            setEnergy(stack, current + accepted);
        }
        return accepted;
    }

    /**
     * Extracts up to {@code maxExtract} FE from {@code stack} and returns the amount extracted.
     */
    public static int extractEnergy(ItemStack stack, int maxExtract, boolean simulate) {
        if (maxExtract <= 0) {
            return 0;
        }
        int current = getEnergy(stack);
        int extracted = Math.min(current, Math.min(maxExtract, getTransferRate(stack)));
        if (!simulate && extracted > 0) {
            setEnergy(stack, current - extracted);
        }
        return extracted;
    }

    /**
     * Consumes exact {@code amount} FE directly from a stack without transfer-rate cap (internal suit systems).
     */
    public static boolean consumeDirect(ItemStack stack, int amount) {
        if (amount <= 0) {
            return true;
        }
        int current = getEnergy(stack);
        if (current < amount) {
            return false;
        }
        setEnergy(stack, current - amount);
        return true;
    }

    /**
     * Checks whether the entity's chestplate has an active Arc Reactor (or prototype cell) and stored energy.
     */
    public static boolean hasSuitPower(LivingEntity entity, int requiredEnergy) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof IronManArmorItem chestItem)) {
            return false;
        }
        if (chestItem.getSuitTier().getStage() >= 2 && getReactorTier(chest) <= 0) {
            return false;
        }
        return getEnergy(chest) >= requiredEnergy;
    }

    /**
     * Consumes energy from a specific piece first, falling back to the chestplate's main power reserve.
     */
    public static boolean consumePieceOrSuitEnergy(LivingEntity entity, EquipmentSlot preferredSlot, int amount) {
        if (amount <= 0) {
            return true;
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof IronManArmorItem chestItem
                && chestItem.getSuitTier().getStage() >= 2
                && getReactorTier(chest) <= 0) {
            return false;
        }
        ItemStack piece = entity.getItemBySlot(preferredSlot);
        if (piece.getItem() instanceof IronManArmorItem && consumeDirect(piece, amount)) {
            return true;
        }
        if (preferredSlot != EquipmentSlot.CHEST && chest.getItem() instanceof IronManArmorItem) {
            return consumeDirect(chest, amount);
        }
        return false;
    }

    /**
     * Performs per-tick Arc Reactor generation and distributes energy from chestplate to other suit slots.
     */
    public static void tickChestplatePower(LivingEntity entity, ItemStack chestStack) {
        if (!(chestStack.getItem() instanceof IronManArmorItem)) {
            return;
        }
        // Batch reactor generation & cross-piece distribution every 5 ticks to avoid per-tick DataComponent churn
        if (entity.tickCount % 5 != 0) {
            return;
        }

        // 1. Arc Reactor continuous generation (5-tick batch)
        int gen = getReactorGenerationPerTick(chestStack) * 5;
        if (gen > 0) {
            int current = getEnergy(chestStack);
            int max = getMaxEnergy(chestStack);
            if (current < max) {
                setEnergy(chestStack, Math.min(max, current + gen));
            }
        }

        // 2. Distribute energy evenly from Chestplate to Helmet, Leggings, and Boots needing power
        int chestEnergy = getEnergy(chestStack);
        if (chestEnergy <= 0) {
            return;
        }
        int needingCount = 0;
        for (EquipmentSlot slot : DISTRIBUTABLE_SLOTS) {
            ItemStack target = entity.getItemBySlot(slot);
            if (target.getItem() instanceof IronManArmorItem && getEnergy(target) < getMaxEnergy(target)) {
                needingCount++;
            }
        }
        if (needingCount == 0) {
            return;
        }
        int budget = Math.min(chestEnergy, getTransferRate(chestStack) * 5);
        int perSlotCap = Math.max(1, budget / needingCount);
        for (EquipmentSlot slot : DISTRIBUTABLE_SLOTS) {
            ItemStack target = entity.getItemBySlot(slot);
            if (!(target.getItem() instanceof IronManArmorItem)) {
                continue;
            }
            int deficit = getMaxEnergy(target) - getEnergy(target);
            if (deficit <= 0) {
                continue;
            }
            int send = Math.min(deficit, Math.min(perSlotCap, chestEnergy));
            if (send > 0 && consumeDirect(chestStack, send)) {
                setEnergy(target, getEnergy(target) + send);
                chestEnergy -= send;
                if (chestEnergy <= 0) {
                    break;
                }
            }
        }
    }

    private static final EquipmentSlot[] ALL_ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    /**
     * Sums total energy across all equipped Iron Man armor pieces.
     */
    public static int getTotalEquippedEnergy(LivingEntity entity) {
        int total = 0;
        for (EquipmentSlot slot : ALL_ARMOR_SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.getItem() instanceof IronManArmorItem) {
                total += getEnergy(stack);
            }
        }
        return total;
    }

    /**
     * Sums maximum energy capacity across all equipped Iron Man armor pieces.
     */
    public static int getTotalEquippedMaxEnergy(LivingEntity entity) {
        int total = 0;
        for (EquipmentSlot slot : ALL_ARMOR_SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.getItem() instanceof IronManArmorItem) {
                total += getMaxEnergy(stack);
            }
        }
        return total;
    }

    private static int safelyReadConfig(net.neoforged.neoforge.common.ModConfigSpec.IntValue value, int fallback) {
        try {
            return value.get();
        } catch (IllegalStateException ignored) {
            // Config may not be loaded during early unit tests or bootstrap
            return fallback;
        }
    }
}
