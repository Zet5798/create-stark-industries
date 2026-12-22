package com.stark.ironman.compat.jei;

import com.stark.ironman.IronManMod;
import com.stark.ironman.client.screen.ArcReactorStationScreen;
import com.stark.ironman.client.screen.ArmorStationScreen;
import com.stark.ironman.client.screen.ChargingStationScreen;
import com.stark.ironman.client.screen.SuitAssemblyStationScreen;
import com.stark.ironman.compat.create.CreateCompat;
import com.stark.ironman.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/**
 * Optional Just Enough Items (JEI) plugin registering custom categories for Iron Man workstations,
 * attachable Suit Modules, Reactor Upgrades, Blueprints, and detailed item Usage (U) / Recipe (R) info.
 */
@JeiPlugin
public class IronManJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = IronManMod.id("jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new SuitAssemblyJeiCategory(guiHelper),
                new ArmorUpgradeJeiCategory(guiHelper),
                new ReactorUpgradeJeiCategory(guiHelper),
                new ArcReactorStationJeiCategory(guiHelper)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        registration.addRecipes(
                SuitAssemblyJeiCategory.TYPE,
                IronManJeiRecipes.getSuitAssemblies(mc != null ? mc.level : null)
        );
        registration.addRecipes(ArmorUpgradeJeiCategory.TYPE, IronManJeiRecipes.getArmorUpgrades());
        registration.addRecipes(ReactorUpgradeJeiCategory.TYPE, IronManJeiRecipes.getReactorUpgrades());
        registration.addRecipes(ArcReactorStationJeiCategory.TYPE, IronManJeiRecipes.getArcReactorSyntheses());

        registerItemInfoPages(registration);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(ModItems.SUIT_ASSEMBLY_STATION.get(), SuitAssemblyJeiCategory.TYPE);
        registration.addRecipeCatalyst(ModItems.ARMOR_STATION.get(), ArmorUpgradeJeiCategory.TYPE);
        registration.addRecipeCatalyst(ModItems.CHARGING_STATION.get(), ReactorUpgradeJeiCategory.TYPE);
        registration.addRecipeCatalyst(ModItems.ENERGY_STORAGE_BLOCK.get(), ReactorUpgradeJeiCategory.TYPE);
        registration.addRecipeCatalyst(ModItems.ARC_REACTOR_STATION.get(), ArcReactorStationJeiCategory.TYPE);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(SuitAssemblyStationScreen.class, 102, 22, 34, 20, SuitAssemblyJeiCategory.TYPE);
        registration.addRecipeClickArea(ArmorStationScreen.class, 45, 22, 10, 48, ArmorUpgradeJeiCategory.TYPE);
        registration.addRecipeClickArea(ChargingStationScreen.class, 48, 32, 28, 18, ReactorUpgradeJeiCategory.TYPE);
        registration.addRecipeClickArea(ArcReactorStationScreen.class, 84, 37, 30, 14, ArcReactorStationJeiCategory.TYPE);
    }

    private static void registerItemInfoPages(IRecipeRegistration reg) {
        addInfo(reg, ModItems.UPGRADE_ENERGY_CAPACITY.get(), "jei.ironman.info.upgrade_energy_capacity");
        addInfo(reg, ModItems.UPGRADE_FLIGHT_EFFICIENCY.get(), "jei.ironman.info.upgrade_flight_efficiency");
        addInfo(reg, ModItems.UPGRADE_WEAPON_DAMAGE.get(), "jei.ironman.info.upgrade_weapon_damage");
        addInfo(reg, ModItems.UPGRADE_MOVEMENT_SERVO.get(), "jei.ironman.info.upgrade_movement_servo");

        addInfo(reg, ModItems.REACTOR_CAPACITY_UPGRADE.get(), "jei.ironman.info.reactor_capacity_upgrade");
        addInfo(reg, ModItems.REACTOR_OUTPUT_UPGRADE.get(), "jei.ironman.info.reactor_output_upgrade");
        addInfo(reg, ModItems.ARC_REACTOR.get(), "jei.ironman.info.arc_reactor");
        addInfo(reg, ModItems.ADVANCED_ARC_REACTOR.get(), "jei.ironman.info.advanced_arc_reactor");

        addInfo(reg, ModItems.BLUEPRINT_MARK_II.get(), "jei.ironman.info.blueprint_mark_ii");
        addInfo(reg, ModItems.BLUEPRINT_MARK_III.get(), "jei.ironman.info.blueprint_mark_iii");
        addInfo(reg, ModItems.BLUEPRINT_MARK_V.get(), "jei.ironman.info.blueprint_mark_v");
        addInfo(reg, ModItems.BLUEPRINT_ADVANCED.get(), "jei.ironman.info.blueprint_advanced");
        addInfo(reg, ModItems.BLUEPRINT_WAR_MACHINE.get(), "jei.ironman.info.blueprint_war_machine");
        addInfo(reg, ModItems.BLUEPRINT_HULKBUSTER.get(), "jei.ironman.info.blueprint_hulkbuster");
        addInfo(reg, ModItems.BLUEPRINT_NANOTECH.get(), "jei.ironman.info.blueprint_nanotech");

        addInfo(reg, ModItems.SCORCHED_SLAG.get(), "jei.ironman.info.scorched_slag");
        addInfo(reg, ModItems.DAMAGED_PROCESSOR.get(), "jei.ironman.info.damaged_processor");
        addInfo(reg, ModItems.DEFECTIVE_NANOMATERIAL.get(), "jei.ironman.info.defective_nanomaterial");

        addInfo(reg, ModItems.CHARGING_STATION.get(), "jei.ironman.info.charging_station");
        addInfo(reg, ModItems.ARC_REACTOR_STATION.get(), "jei.ironman.info.arc_reactor_station");
        addInfo(reg, ModItems.SUIT_ASSEMBLY_STATION.get(), "jei.ironman.info.suit_assembly_station");
        addInfo(reg, ModItems.ARMOR_STATION.get(), "jei.ironman.info.armor_station");
        addInfo(reg, ModItems.ENERGY_STORAGE_BLOCK.get(), "jei.ironman.info.energy_storage_block");
        addInfo(reg, ModItems.MARK_V_BRIEFCASE.get(), "jei.ironman.info.mark_v_briefcase");
        addInfo(reg, ModItems.SUIT_REMOTE.get(), "jei.ironman.info.suit_remote");
        addInfo(reg, ModItems.GOLD_TITANIUM_CASING.get(), "jei.ironman.info.gold_titanium_casing");

        for (var type : com.stark.ironman.suit.nano.NanoAttachmentType.values()) {
            addInfo(reg, ModItems.getNanoAttachmentItem(type).get(), "jei.ironman.info.nano_attachment_" + type.getId());
        }
        for (var type : com.stark.ironman.suit.heavy.HeavyAttachmentType.values()) {
            addInfo(reg, ModItems.getHeavyAttachmentItem(type).get(), "jei.ironman.info.heavy_attachment_" + type.getId());
        }

        if (IronManMod.isCreateLoaded()) {
            addInfo(reg, CreateCompat.KINETIC_DYNAMO_ITEM.get(), "jei.ironman.info.kinetic_dynamo");
            addInfo(reg, CreateCompat.STARK_PRESS_ITEM.get(), "jei.ironman.info.stark_create_machine");
            addInfo(reg, CreateCompat.STARK_MIXER_ITEM.get(), "jei.ironman.info.stark_create_machine");
            addInfo(reg, CreateCompat.STARK_DEPLOYER_ITEM.get(), "jei.ironman.info.stark_create_machine");
            addInfo(reg, CreateCompat.STARK_ARM_ITEM.get(), "jei.ironman.info.stark_create_machine");
            addInfo(reg, CreateCompat.STARK_SAW_ITEM.get(), "jei.ironman.info.stark_create_machine");
            addInfo(reg, CreateCompat.STARK_DRILL_ITEM.get(), "jei.ironman.info.stark_create_machine");
            addInfo(reg, CreateCompat.STARK_MILLSTONE_ITEM.get(), "jei.ironman.info.stark_create_machine");
            addInfo(reg, CreateCompat.STARK_PUMP_ITEM.get(), "jei.ironman.info.stark_create_machine");
            addInfo(reg, CreateCompat.STARK_CRUSHING_WHEEL_ITEM.get(), "jei.ironman.info.stark_create_machine");
        }
    }

    private static void addInfo(IRecipeRegistration registration, ItemLike item, String translationKey) {
        registration.addIngredientInfo(item, Component.translatable(translationKey));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(
                VanillaTypes.ITEM_STACK,
                List.of(ModItems.TAB_SPACER.get().getDefaultInstance())
        );
    }
}
