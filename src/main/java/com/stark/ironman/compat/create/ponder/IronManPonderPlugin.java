package com.stark.ironman.compat.create.ponder;

import com.stark.ironman.IronManMod;
import com.stark.ironman.compat.create.CreateCompat;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModItems;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

/**
 * Ponder plugin registering interactive 3D storyboards across Iron Man workstations
 * and each Create-integrated Stark machine type.
 */
public class IronManPonderPlugin implements PonderPlugin {
    @Override
    public String getModId() {
        return IronManMod.MODID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        PonderSceneRegistrationHelper<ItemLike> itemHelper =
                helper.withKeyFunction(itemLike -> BuiltInRegistries.ITEM.getKey(itemLike.asItem()));

        itemHelper.forComponents(
                        CreateCompat.KINETIC_DYNAMO_ITEM.get(),
                        ModBlocks.GOLD_TITANIUM_CASING.get()
                )
                .addStoryBoard("kinetic_dynamo", IronManPonderScenes::kineticDynamo, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(
                        ModBlocks.CHARGING_STATION.get(),
                        ModBlocks.ENERGY_STORAGE_BLOCK.get()
                )
                .addStoryBoard("charging_station", IronManPonderScenes::chargingStation, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(ModItems.SUIT_REMOTE.get())
                .addStoryBoard("suit_remote", IronManPonderScenes::suitRemote, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(ModBlocks.SUIT_GANTRY_PLATFORM.get())
                .addStoryBoard("suit_gantry_platform", IronManPonderScenes::suitGantryPlatform, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(ModBlocks.ARC_REACTOR_STATION.get(), ModItems.ARC_REACTOR.get(),
                        ModItems.ADVANCED_ARC_REACTOR.get())
                .addStoryBoard("arc_reactor_station", IronManPonderScenes::arcReactorStation, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(
                        ModBlocks.CHARGING_STATION.get(),
                        ModBlocks.ARC_REACTOR_STATION.get(),
                        CreateCompat.STARK_PUMP_ITEM.get(),
                        ModBlocks.GOLD_TITANIUM_CASING.get()
                )
                .addStoryBoard("fluid_cooling", IronManPonderScenes::fluidCooling, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(ModBlocks.SUIT_ASSEMBLY_STATION.get())
                .addStoryBoard("suit_assembly_station", IronManPonderScenes::suitAssemblyStation, IronManPonderTags.STARK_ENGINEERING)
                .addStoryBoard("robotic_gantry", IronManPonderScenes::roboticGantry, IronManPonderTags.STARK_ENGINEERING)
                .addStoryBoard("sequenced_assembly", IronManPonderScenes::sequencedAssembly, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(
                        CreateCompat.STARK_ARM_ITEM.get(),
                        CreateCompat.STARK_DEPLOYER_ITEM.get()
                )
                .addStoryBoard("robotic_gantry", IronManPonderScenes::roboticGantry, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(
                        ModItems.ARC_REACTOR.get(),
                        ModItems.REPULSOR_COMPONENT.get(),
                        ModItems.POWERED_CHESTPLATE.get(),
                        CreateCompat.STARK_DEPLOYER_ITEM.get()
                )
                .addStoryBoard("sequenced_assembly", IronManPonderScenes::sequencedAssembly, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(ModItems.PROGRAMMABLE_NANOMATERIAL.get())
                .addStoryBoard("programmable_nanomaterial", IronManPonderScenes::programmableNanomaterial, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(ModBlocks.ARMOR_STATION.get())
                .addStoryBoard("armor_station", IronManPonderScenes::armorStation, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(
                        CreateCompat.STARK_CRUSHING_WHEEL_ITEM.get(),
                        CreateCompat.STARK_MILLSTONE_ITEM.get(),
                        CreateCompat.STARK_MIXER_ITEM.get(),
                        CreateCompat.STARK_PRESS_ITEM.get(),
                        ModItems.ARMOR_PLATING.get()
                )
                .addStoryBoard("stark_processing", IronManPonderScenes::starkProcessing, IronManPonderTags.STARK_ENGINEERING);

        itemHelper.forComponents(
                        CreateCompat.STARK_DRILL_ITEM.get(),
                        CreateCompat.STARK_SAW_ITEM.get(),
                        ModBlocks.GOLD_TITANIUM_CASING.get()
                )
                .addStoryBoard("stark_automation_tools", IronManPonderScenes::starkAutomationTools, IronManPonderTags.STARK_ENGINEERING);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        IronManPonderTags.register(helper);
    }
}
