package com.stark.ironman.compat.create.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import com.stark.ironman.IronManMod;
import com.stark.ironman.compat.create.CreateCompat;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModItems;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

/**
 * Registers the Stark Industries Ponder category tag and binds Iron Man blocks/items to Create Ponder tags.
 */
public final class IronManPonderTags {
    public static final ResourceLocation STARK_ENGINEERING = IronManMod.id("stark_engineering");

    private IronManPonderTags() {
    }

    public static void register(PonderTagRegistrationHelper<ResourceLocation> helper) {
        PonderTagRegistrationHelper<ItemLike> itemHelper =
                helper.withKeyFunction(itemLike -> BuiltInRegistries.ITEM.getKey(itemLike.asItem()));

        itemHelper.registerTag(STARK_ENGINEERING)
                .addToIndex()
                .item(CreateCompat.KINETIC_DYNAMO_ITEM.get(), true, false)
                .title("Stark Industries Tech")
                .description("Powered armor stations, Arc Reactors, and Create-driven FE machines")
                .register();

        itemHelper.addToTag(STARK_ENGINEERING)
                .add(CreateCompat.KINETIC_DYNAMO_ITEM.get())
                .add(ModBlocks.CHARGING_STATION.get())
                .add(ModBlocks.ENERGY_STORAGE_BLOCK.get())
                .add(ModBlocks.ARC_REACTOR_STATION.get())
                .add(ModBlocks.SUIT_ASSEMBLY_STATION.get())
                .add(ModBlocks.ARMOR_STATION.get())
                .add(ModBlocks.GOLD_TITANIUM_CASING.get())
                .add(CreateCompat.STARK_PRESS_ITEM.get())
                .add(CreateCompat.STARK_MIXER_ITEM.get())
                .add(CreateCompat.STARK_DEPLOYER_ITEM.get())
                .add(CreateCompat.STARK_ARM_ITEM.get())
                .add(CreateCompat.STARK_SAW_ITEM.get())
                .add(CreateCompat.STARK_DRILL_ITEM.get())
                .add(CreateCompat.STARK_MILLSTONE_ITEM.get())
                .add(CreateCompat.STARK_PUMP_ITEM.get())
                .add(CreateCompat.STARK_CRUSHING_WHEEL_ITEM.get())
                .add(ModItems.ARC_REACTOR.get())
                .add(ModItems.SUIT_REMOTE.get())
                .add(ModBlocks.SUIT_GANTRY_PLATFORM.get())
                .add(ModItems.ADVANCED_ARC_REACTOR.get())
                .add(ModItems.REPULSOR_COMPONENT.get())
                .add(ModItems.PROGRAMMABLE_NANOMATERIAL.get())
                .add(ModItems.ARMOR_PLATING.get())
                .add(ModItems.POWERED_CHESTPLATE.get());

        itemHelper.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES)
                .add(CreateCompat.KINETIC_DYNAMO_ITEM.get());
    }
}
