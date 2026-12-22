package com.stark.ironman.registry;

import com.stark.ironman.IronManMod;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

/**
 * Registers custom {@link ArmorMaterial} tiers for Prototype, Powered, and Advanced Iron Man suits.
 */
public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, IronManMod.MODID);

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> PROTOTYPE = register(
            "prototype",
            makeDefenseMap(2, 5, 6, 2),
            10,
            SoundEvents.ARMOR_EQUIP_IRON,
            1.0F,
            0.05F,
            () -> Ingredient.of(ModItems.TITANIUM_INGOT.get())
    );

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MARK_II = register(
            "mark_ii",
            makeDefenseMap(3, 6, 8, 3),
            12,
            SoundEvents.ARMOR_EQUIP_IRON,
            2.0F,
            0.10F,
            () -> Ingredient.of(ModItems.TITANIUM_INGOT.get())
    );

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> POWERED = register(
            "powered",
            makeDefenseMap(4, 7, 9, 4),
            15,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            3.0F,
            0.15F,
            () -> Ingredient.of(ModItems.TITANIUM_ALLOY_INGOT.get())
    );

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> MARK_V = register(
            "mark_v",
            makeDefenseMap(3, 7, 8, 3),
            16,
            SoundEvents.ARMOR_EQUIP_IRON,
            2.5F,
            0.10F,
            () -> Ingredient.of(ModItems.TITANIUM_ALLOY_INGOT.get())
    );

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ADVANCED = register(
            "advanced",
            makeDefenseMap(5, 8, 10, 5),
            20,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            4.0F,
            0.25F,
            () -> Ingredient.of(ModItems.ADVANCED_ARMOR_PLATING.get())
    );

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> WAR_MACHINE = register(
            "war_machine",
            makeDefenseMap(5, 9, 11, 5),
            18,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            4.5F,
            0.35F,
            () -> Ingredient.of(ModItems.HEAVY_ALLOY_INGOT.get())
    );

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> HULKBUSTER = register(
            "hulkbuster",
            makeDefenseMap(6, 10, 12, 6),
            18,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            5.5F,
            0.60F,
            () -> Ingredient.of(ModItems.HEAVY_ARMOR_PLATING.get())
    );

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> NANOTECH = register(
            "nanotech",
            makeDefenseMap(6, 9, 11, 6),
            24,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            5.0F,
            0.40F,
            () -> Ingredient.of(ModItems.PROGRAMMABLE_NANOMATERIAL.get())
    );

    private ModArmorMaterials() {
    }

    private static DeferredHolder<ArmorMaterial, ArmorMaterial> register(
            String name,
            EnumMap<ArmorItem.Type, Integer> defenseMap,
            int enchantmentValue,
            Holder<SoundEvent> equipSound,
            float toughness,
            float knockbackResistance,
            Supplier<Ingredient> repairIngredient
    ) {
        List<ArmorMaterial.Layer> layers = List.of(new ArmorMaterial.Layer(IronManMod.id(name)));
        return ARMOR_MATERIALS.register(name, () -> new ArmorMaterial(
                defenseMap,
                enchantmentValue,
                equipSound,
                repairIngredient,
                layers,
                toughness,
                knockbackResistance
        ));
    }

    private static EnumMap<ArmorItem.Type, Integer> makeDefenseMap(int boots, int leggings, int chestplate, int helmet) {
        return Util.make(new EnumMap<>(ArmorItem.Type.class), map -> {
            map.put(ArmorItem.Type.BOOTS, boots);
            map.put(ArmorItem.Type.LEGGINGS, leggings);
            map.put(ArmorItem.Type.CHESTPLATE, chestplate);
            map.put(ArmorItem.Type.HELMET, helmet);
            map.put(ArmorItem.Type.BODY, chestplate);
        });
    }
}
