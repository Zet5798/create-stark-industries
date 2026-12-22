package com.stark.ironman.registry;

import com.stark.ironman.IronManMod;
import com.stark.ironman.data.SuitTierOverride;
import com.stark.ironman.item.armor.IronManSuitTier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorMaterial;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Registers NeoForge DataMaps for datapack-driven suit tier balancing overrides.
 */
public final class ModDataMaps {
    public static final DataMapType<ArmorMaterial, SuitTierOverride> SUIT_TIER_OVERRIDES =
            DataMapType.builder(IronManMod.id("suit_tier_overrides"), Registries.ARMOR_MATERIAL, SuitTierOverride.CODEC)
                    .synced(SuitTierOverride.CODEC, true)
                    .build();

    private ModDataMaps() {
    }

    public static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(SUIT_TIER_OVERRIDES);
    }

    public static @Nullable SuitTierOverride getTierOverride(@Nullable IronManSuitTier tier) {
        if (tier == null) {
            return null;
        }
        try {
            return tier.getArmorMaterial().getData(SUIT_TIER_OVERRIDES);
        } catch (IllegalStateException | NullPointerException | ExceptionInInitializerError ignored) {
            // Registries or DataMaps are not bootstrapped during pure JUnit tests.
            return null;
        }
    }
}
