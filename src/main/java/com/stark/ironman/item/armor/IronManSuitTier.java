package com.stark.ironman.item.armor;

import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModArmorMaterials;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorMaterial;

import java.util.function.Supplier;

/**
 * Defines progression stages and capabilities for all eight Iron Man armor generations:
 * Mark I (Prototype), Mark II, Mark III (Powered), Mark V, Stage 3 Advanced, War Machine, Hulkbuster, and Nanotech.
 */
public enum IronManSuitTier {
    PROTOTYPE(
            1,
            "prototype",
            () -> ModArmorMaterials.PROTOTYPE,
            50_000,
            0,
            0.08D,
            0.04D,
            0.0F,
            0.50F,
            false,
            false,
            false,
            false,
            0,
            false,
            1.0F,
            1.0F,
            0.0F,
            8,
            "textures/models/armor/ironman_prototype.png",
            "textures/models/armor/ironman_prototype_glow.png"
    ),
    MARK_II(
            2,
            "mark_ii",
            () -> ModArmorMaterials.MARK_II,
            160_000,
            90,
            0.15D,
            0.06D,
            0.30F,
            1.00F,
            true,
            true,
            false,
            false,
            1,
            true,
            1.05F,
            1.40F,
            0.90F,
            8,
            "textures/models/armor/ironman_powered_mark_ii.png",
            "textures/models/armor/ironman_powered_glow.png"
    ),
    POWERED(
            2,
            "powered",
            () -> ModArmorMaterials.POWERED,
            250_000,
            120,
            0.18D,
            0.08D,
            0.40F,
            1.00F,
            true,
            true,
            false,
            false,
            2,
            true,
            1.0F,
            1.0F,
            1.00F,
            8,
            "textures/models/armor/ironman_powered.png",
            "textures/models/armor/ironman_powered_glow.png"
    ),
    MARK_V(
            2,
            "mark_v",
            () -> ModArmorMaterials.MARK_V,
            220_000,
            110,
            0.26D,
            0.10D,
            0.40F,
            1.00F,
            true,
            true,
            false,
            false,
            2,
            true,
            0.75F,
            1.12F,
            1.00F,
            7,
            "textures/models/armor/ironman_powered_mark_v.png",
            "textures/models/armor/ironman_powered_glow.png"
    ),
    ADVANCED(
            3,
            "advanced",
            () -> ModArmorMaterials.ADVANCED,
            1_000_000,
            350,
            0.28D,
            0.12D,
            0.50F,
            1.00F,
            true,
            true,
            true,
            true,
            4,
            true,
            0.75F,
            1.25F,
            1.25F,
            5,
            "textures/models/armor/ironman_advanced.png",
            "textures/models/armor/ironman_advanced_glow.png"
    ),
    WAR_MACHINE(
            3,
            "war_machine",
            () -> ModArmorMaterials.WAR_MACHINE,
            1_200_000,
            380,
            0.20D,
            0.08D,
            0.40F,
            1.00F,
            true,
            true,
            true,
            true,
            4,
            true,
            1.10F,
            1.12F,
            1.35F,
            4,
            "textures/models/armor/ironman_powered_war_machine.png",
            "textures/models/armor/ironman_war_machine_glow.png"
    ),
    HULKBUSTER(
            3,
            "hulkbuster",
            () -> ModArmorMaterials.HULKBUSTER,
            1_500_000,
            420,
            0.12D,
            0.08D,
            0.60F,
            1.00F,
            true,
            true,
            true,
            true,
            4,
            true,
            1.20F,
            0.95F,
            1.20F,
            6,
            "textures/models/armor/ironman_powered_hulkbuster.png",
            "textures/models/armor/ironman_hulkbuster_glow.png"
    ),
    NANOTECH(
            4,
            "nanotech",
            () -> ModArmorMaterials.NANOTECH,
            2_500_000,
            600,
            0.34D,
            0.14D,
            0.60F,
            1.00F,
            true,
            true,
            true,
            true,
            6,
            true,
            0.65F,
            1.35F,
            1.40F,
            4,
            "textures/models/armor/ironman_nanotech.png",
            "textures/models/armor/ironman_nanotech_glow.png"
    );

    private final int stage;
    private final String serializedName;
    private final Supplier<Holder<ArmorMaterial>> armorMaterialSupplier;
    private final int baseMaxEnergy;
    private final int baseGenerationPerTick;
    private final double movementSpeedBonus;
    private final double jumpStrengthBonus;
    private final float stepHeightBonus;
    private final float fallDamageReduction;
    private final boolean flightCapable;
    private final boolean repulsorCapable;
    private final boolean unibeamCapable;
    private final boolean enhancedTargeting;
    private final int upgradeSlots;
    private final boolean supportsColorPresets;
    private final float flightEnergyMultiplier;
    private final float flightSpeedMultiplier;
    private final float weaponDamageScale;
    private final int repulsorCooldownTicks;
    private final String modelTexturePath;
    private final String glowTexturePath;

    IronManSuitTier(
            int stage,
            String serializedName,
            Supplier<Holder<ArmorMaterial>> armorMaterialSupplier,
            int baseMaxEnergy,
            int baseGenerationPerTick,
            double movementSpeedBonus,
            double jumpStrengthBonus,
            float stepHeightBonus,
            float fallDamageReduction,
            boolean flightCapable,
            boolean repulsorCapable,
            boolean unibeamCapable,
            boolean enhancedTargeting,
            int upgradeSlots,
            boolean supportsColorPresets,
            float flightEnergyMultiplier,
            float flightSpeedMultiplier,
            float weaponDamageScale,
            int repulsorCooldownTicks,
            String modelTexturePath,
            String glowTexturePath
    ) {
        this.stage = stage;
        this.serializedName = serializedName;
        this.armorMaterialSupplier = armorMaterialSupplier;
        this.baseMaxEnergy = baseMaxEnergy;
        this.baseGenerationPerTick = baseGenerationPerTick;
        this.movementSpeedBonus = movementSpeedBonus;
        this.jumpStrengthBonus = jumpStrengthBonus;
        this.stepHeightBonus = stepHeightBonus;
        this.fallDamageReduction = fallDamageReduction;
        this.flightCapable = flightCapable;
        this.repulsorCapable = repulsorCapable;
        this.unibeamCapable = unibeamCapable;
        this.enhancedTargeting = enhancedTargeting;
        this.upgradeSlots = upgradeSlots;
        this.supportsColorPresets = supportsColorPresets;
        this.flightEnergyMultiplier = flightEnergyMultiplier;
        this.flightSpeedMultiplier = flightSpeedMultiplier;
        this.weaponDamageScale = weaponDamageScale;
        this.repulsorCooldownTicks = repulsorCooldownTicks;
        this.modelTexturePath = modelTexturePath;
        this.glowTexturePath = glowTexturePath;
    }

    public int getStage() {
        return stage;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public Holder<ArmorMaterial> getArmorMaterial() {
        return armorMaterialSupplier.get();
    }

    public int getBaseMaxEnergy() {
        return baseMaxEnergy;
    }

    public int getBaseGenerationPerTick() {
        return baseGenerationPerTick;
    }

    public double getMovementSpeedBonus() {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(this);
        return override != null && override.movementSpeedBonus().isPresent()
                ? override.movementSpeedBonus().get() : movementSpeedBonus;
    }

    public double getJumpStrengthBonus() {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(this);
        return override != null && override.jumpStrengthBonus().isPresent()
                ? override.jumpStrengthBonus().get() : jumpStrengthBonus;
    }

    public float getStepHeightBonus() {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(this);
        return override != null && override.stepHeightBonus().isPresent()
                ? override.stepHeightBonus().get() : stepHeightBonus;
    }

    public float getFallDamageReduction() {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(this);
        return override != null && override.fallDamageReduction().isPresent()
                ? override.fallDamageReduction().get() : fallDamageReduction;
    }

    public boolean isFlightCapable() {
        return flightCapable;
    }

    public boolean isRepulsorCapable() {
        return repulsorCapable;
    }

    public boolean isUnibeamCapable() {
        return unibeamCapable;
    }

    public boolean hasEnhancedTargeting() {
        return enhancedTargeting;
    }

    public int getUpgradeSlots() {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(this);
        return override != null && override.upgradeSlots().isPresent()
                ? override.upgradeSlots().get() : upgradeSlots;
    }

    public boolean supportsColorPresets() {
        return supportsColorPresets;
    }

    public float getFlightEnergyMultiplier() {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(this);
        return override != null && override.flightEnergyMultiplier().isPresent()
                ? override.flightEnergyMultiplier().get() : flightEnergyMultiplier;
    }

    public float getFlightSpeedMultiplier() {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(this);
        return override != null && override.flightSpeedMultiplier().isPresent()
                ? override.flightSpeedMultiplier().get() : flightSpeedMultiplier;
    }

    public float getWeaponDamageScale() {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(this);
        return override != null && override.weaponDamageScale().isPresent()
                ? override.weaponDamageScale().get() : weaponDamageScale;
    }

    public int getRepulsorCooldownTicks() {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(this);
        return override != null && override.repulsorCooldownTicks().isPresent()
                ? override.repulsorCooldownTicks().get() : repulsorCooldownTicks;
    }

    public boolean isHeavyOrdnance() {
        return this == WAR_MACHINE;
    }

    public boolean isSiegeHeavy() {
        return this == HULKBUSTER;
    }

    public boolean isNanotech() {
        return this == NANOTECH;
    }

    public Component getDisplayName() {
        return Component.translatable("tier.ironman." + serializedName);
    }

    public ResourceLocation getArmorModelTexture() {
        return IronManMod.id(modelTexturePath);
    }

    public ResourceLocation getArmorGlowTexture() {
        return IronManMod.id(glowTexturePath);
    }
}
