package com.stark.ironman.registry;

import com.stark.ironman.IronManMod;
import com.stark.ironman.item.armor.IronManSuitTier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Registers the dedicated Creative Mode tab for Iron Man suit generations, blueprints, blocks, and components,
 * grouped under 9-slot wide category banners for easy discovery.
 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, IronManMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> IRONMAN_TAB = CREATIVE_TABS.register(
            "ironman_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.ironman"))
                    .withTabsBefore(CreativeModeTabs.COMBAT)
                    .icon(() -> ModItems.NANOTECH_CHESTPLATE.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        AtomicInteger count = new AtomicInteger();

                        // 1. SUIT GENERATIONS (Mark I .. Nanotech)
                        addBanner(output, count, "suits");
                        ArmorItem.Type[] armorOrder = {
                                ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS
                        };
                        for (IronManSuitTier tier : IronManSuitTier.values()) {
                            var slotMap = ModItems.SUIT_SETS.get(tier);
                            for (ArmorItem.Type type : armorOrder) {
                                add(output, count, slotMap.get(type).get().getDefaultInstance());
                            }
                        }

                        // 2. STATIONS & GADGETS
                        addBanner(output, count, "stations");
                        add(output, count, ModItems.SUIT_ASSEMBLY_STATION.get());
                        add(output, count, ModItems.ARMOR_STATION.get());
                        add(output, count, ModItems.ARC_REACTOR_STATION.get());
                        add(output, count, ModItems.CHARGING_STATION.get());
                        add(output, count, ModItems.ENERGY_STORAGE_BLOCK.get());
                        add(output, count, ModItems.SUIT_GANTRY_PLATFORM.get());
                        add(output, count, ModItems.HOLO_TABLE.get());
                        add(output, count, ModItems.TONYS_WRENCH.get());
                        add(output, count, ModItems.MARK_V_BRIEFCASE.get());
                        add(output, count, ModItems.SUIT_REMOTE.get());

                        // 3. UPGRADES & ATTACHMENTS
                        addBanner(output, count, "attachments");
                        add(output, count, ModItems.ARC_REACTOR.get().getDefaultInstance());
                        add(output, count, ModItems.ADVANCED_ARC_REACTOR.get().getDefaultInstance());
                        add(output, count, ModItems.REACTOR_CAPACITY_UPGRADE.get());
                        add(output, count, ModItems.REACTOR_OUTPUT_UPGRADE.get());
                        add(output, count, ModItems.UPGRADE_ENERGY_CAPACITY.get());
                        add(output, count, ModItems.UPGRADE_FLIGHT_EFFICIENCY.get());
                        add(output, count, ModItems.UPGRADE_WEAPON_DAMAGE.get());
                        add(output, count, ModItems.UPGRADE_MOVEMENT_SERVO.get());
                        ModItems.NANO_ATTACHMENTS.values().forEach(h -> add(output, count, h.get()));
                        ModItems.HEAVY_ATTACHMENTS.values().forEach(h -> add(output, count, h.get()));

                        // 4. SUIT BLUEPRINTS
                        addBanner(output, count, "blueprints");
                        add(output, count, ModItems.BLUEPRINT_MARK_II.get());
                        add(output, count, ModItems.BLUEPRINT_MARK_III.get());
                        add(output, count, ModItems.BLUEPRINT_MARK_V.get());
                        add(output, count, ModItems.BLUEPRINT_ADVANCED.get());
                        add(output, count, ModItems.BLUEPRINT_WAR_MACHINE.get());
                        add(output, count, ModItems.BLUEPRINT_HULKBUSTER.get());
                        add(output, count, ModItems.BLUEPRINT_NANOTECH.get());

                        // 5. ORES & BLOCKS
                        addBanner(output, count, "blocks");
                        add(output, count, ModItems.TITANIUM_ORE.get());
                        add(output, count, ModItems.DEEPSLATE_TITANIUM_ORE.get());
                        add(output, count, ModItems.COBALT_ORE.get());
                        add(output, count, ModItems.DEEPSLATE_COBALT_ORE.get());
                        add(output, count, ModItems.LITHIUM_ORE.get());
                        add(output, count, ModItems.DEEPSLATE_LITHIUM_ORE.get());
                        add(output, count, ModItems.TUNGSTEN_ORE.get());
                        add(output, count, ModItems.DEEPSLATE_TUNGSTEN_ORE.get());
                        add(output, count, ModItems.ENERGY_CRYSTAL_ORE.get());
                        add(output, count, ModItems.DEEPSLATE_ENERGY_CRYSTAL_ORE.get());
                        add(output, count, ModItems.RAW_TITANIUM_BLOCK.get());
                        add(output, count, ModItems.TITANIUM_BLOCK.get());
                        add(output, count, ModItems.TITANIUM_ALLOY_BLOCK.get());
                        add(output, count, ModItems.GOLD_TITANIUM_CASING.get());
                        add(output, count, ModItems.TUNGSTEN_BLOCK.get());
                        add(output, count, ModItems.ENERGY_CRYSTAL_BLOCK.get());

                        // 6. MATERIALS & PARTS
                        addBanner(output, count, "materials");
                        add(output, count, ModItems.RAW_TITANIUM.get());
                        add(output, count, ModItems.TITANIUM_INGOT.get());
                        add(output, count, ModItems.TITANIUM_NUGGET.get());
                        add(output, count, ModItems.TITANIUM_ALLOY_INGOT.get());
                        add(output, count, ModItems.TITANIUM_ROD.get());
                        add(output, count, ModItems.RAW_COBALT.get());
                        add(output, count, ModItems.COBALT_INGOT.get());
                        add(output, count, ModItems.LITHIUM_DUST.get());
                        add(output, count, ModItems.RAW_TUNGSTEN.get());
                        add(output, count, ModItems.TUNGSTEN_INGOT.get());
                        add(output, count, ModItems.HEAVY_ALLOY_INGOT.get());
                        add(output, count, ModItems.SILICON_WAFER.get());
                        add(output, count, ModItems.ENERGY_CRYSTAL.get());
                        add(output, count, ModItems.PROGRAMMABLE_NANOMATERIAL.get());
                        add(output, count, ModItems.ARMOR_PLATING.get());
                        add(output, count, ModItems.ADVANCED_ARMOR_PLATING.get());
                        add(output, count, ModItems.HEAVY_ARMOR_PLATING.get());
                        add(output, count, ModItems.PRECISION_GEAR.get());
                        add(output, count, ModItems.ADVANCED_CIRCUITRY.get());
                        add(output, count, ModItems.MICROPROCESSOR.get());
                        add(output, count, ModItems.TARGETING_PROCESSOR.get());
                        add(output, count, ModItems.MOLECULAR_PROCESSOR.get());
                        add(output, count, ModItems.NANOBOT_CONTROLLER.get());
                        add(output, count, ModItems.ENERGY_CELL.get());
                        add(output, count, ModItems.HIGH_CAPACITY_ENERGY_CELL.get());
                        add(output, count, ModItems.COMPACT_ENERGY_CELL.get());
                        add(output, count, ModItems.FOLDING_MECHANISM.get());
                        add(output, count, ModItems.BALLISTIC_MODULE.get());
                        add(output, count, ModItems.AMMUNITION_SYSTEM.get());
                        add(output, count, ModItems.HYDRAULIC_ACTUATOR.get());
                        add(output, count, ModItems.REINFORCED_JOINT.get());
                        add(output, count, ModItems.REPULSOR_COMPONENT.get());
                        add(output, count, ModItems.FOCUSING_LENS.get());
                        add(output, count, ModItems.UNIBEAM_CORE.get());
                        add(output, count, ModItems.MAGNETIC_STABILIZER.get());
                        add(output, count, ModItems.ARC_REACTOR_COMPONENT.get());
                        add(output, count, ModItems.INCOMPLETE_ARC_REACTOR.get());
                        add(output, count, ModItems.SCORCHED_SLAG.get());
                        add(output, count, ModItems.DAMAGED_PROCESSOR.get());
                        add(output, count, ModItems.DEFECTIVE_NANOMATERIAL.get());

                        // 7. STARK CREATE (Create Compat Items appended via BuildCreativeModeTabContentsEvent)
                        if (IronManMod.isCreateLoaded()) {
                            addBanner(output, count, "create");
                        }
                    })
                    .build()
    );

    private static void add(CreativeModeTab.Output output, AtomicInteger count, ItemLike item) {
        add(output, count, item.asItem().getDefaultInstance());
    }

    private static void add(CreativeModeTab.Output output, AtomicInteger count, ItemStack stack) {
        output.accept(stack);
        count.incrementAndGet();
    }

    private static void addBanner(CreativeModeTab.Output output, AtomicInteger count, String bannerId) {
        int rem = count.get() % 9;
        if (rem != 0) {
            for (int i = rem; i < 9; i++) {
                ItemStack pad = ModItems.TAB_SPACER.get().getDefaultInstance();
                CompoundTag tag = new CompoundTag();
                tag.putInt("stark_pad", count.get());
                pad.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                output.accept(pad);
                count.incrementAndGet();
            }
        }
        for (int col = 0; col < 9; col++) {
            ItemStack hdr = ModItems.TAB_SPACER.get().getDefaultInstance();
            CompoundTag tag = new CompoundTag();
            tag.putString("stark_banner", bannerId);
            tag.putInt("stark_col", col);
            hdr.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            output.accept(hdr);
            count.incrementAndGet();
        }
    }

    private ModCreativeTabs() {
    }
}
