package com.stark.ironman;

import com.mojang.logging.LogUtils;
import com.stark.ironman.compat.create.CreateCompat;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.event.IronManArmorEvents;
import com.stark.ironman.event.IronManFlightEvents;
import com.stark.ironman.gametest.IronManMilestone1Tests;
import com.stark.ironman.gametest.IronManMilestone2Tests;
import com.stark.ironman.gametest.IronManMilestone3Tests;
import com.stark.ironman.gametest.IronManMilestone4Tests;
import com.stark.ironman.gametest.IronManMilestone5Tests;
import com.stark.ironman.gametest.IronManMilestone6Tests;
import com.stark.ironman.gametest.IronManMilestone7Tests;
import com.stark.ironman.gametest.IronManMilestone8Tests;
import com.stark.ironman.network.ModNetworking;
import com.stark.ironman.registry.ModArmorMaterials;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModBlockEntities;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModCapabilities;
import com.stark.ironman.registry.ModCreativeTabs;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.registry.ModDataMaps;
import com.stark.ironman.registry.ModEntities;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.registry.ModMenus;
import com.stark.ironman.registry.ModRecipes;
import com.stark.ironman.registry.ModSounds;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import org.slf4j.Logger;

/**
 * Main entrypoint for the Create: Stark Industries mod.
 */
@Mod(IronManMod.MODID)
public class IronManMod {
    public static final String MODID = "ironman";
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final TicketController SUIT_CALL_TICKETS = new TicketController(id("suit_call"));

    public IronManMod(IEventBus modEventBus, ModContainer modContainer) {
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModAttachments.ATTACHMENTS.register(modEventBus);
        ModArmorMaterials.ARMOR_MATERIALS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModRecipes.RECIPE_TYPES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);

        if (isCreateLoaded()) {
            CreateCompat.register(modEventBus);
        }

        modEventBus.addListener(this::onCommonSetup);
        modEventBus.addListener(this::onRegisterGameTests);
        modEventBus.addListener(ModCapabilities::registerCapabilities);
        modEventBus.addListener(ModDataMaps::registerDataMaps);
        modEventBus.addListener(ModNetworking::registerPayloads);
        modEventBus.addListener(this::onRegisterTicketControllers);
        modEventBus.addListener(this::onBuildCreativeTab);

        NeoForge.EVENT_BUS.register(IronManArmorEvents.class);
        NeoForge.EVENT_BUS.register(IronManFlightEvents.class);
        NeoForge.EVENT_BUS.register(com.stark.ironman.suit.nano.NanoArmorEvents.class);
        NeoForge.EVENT_BUS.register(com.stark.ironman.suit.heavy.HeavyArmorEvents.class);
        NeoForge.EVENT_BUS.register(com.stark.ironman.suit.combatmode.CombatModeEvents.class);
        NeoForge.EVENT_BUS.addListener(com.stark.ironman.item.TonysWrenchHelper::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(com.stark.ironman.suit.IronManCommands::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) ->
                com.stark.ironman.suit.HousePartyController.clearTracking());

        modContainer.registerConfig(ModConfig.Type.COMMON, IronManConfig.SPEC);
    }

    /**
     * Builds a ResourceLocation under the {@code ironman} namespace.
     */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    /**
     * Checks whether the optional Create mod is currently loaded.
     */
    public static boolean isCreateLoaded() {
        return ModList.get().isLoaded("create");
    }

    /**
     * Checks whether the optional Curios API mod is currently loaded.
     */
    public static boolean isCuriosLoaded() {
        return ModList.get().isLoaded("curios");
    }

    private void onRegisterTicketControllers(RegisterTicketControllersEvent event) {
        event.register(SUIT_CALL_TICKETS);
    }

    private void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new SimplePreparableReloadListener<Void>() {
            @Override
            protected Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
                return null;
            }

            @Override
            protected void apply(Void unused, ResourceManager resourceManager, ProfilerFiller profiler) {
                com.stark.ironman.suit.SuitAssemblyRecipes.clearCache();
            }
        });
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Create: Stark Industries initialized (Create integration active: {})", isCreateLoaded());
    }

    private void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            ModItems.SUIT_SETS.values().forEach(slotMap ->
                    slotMap.values().forEach(holder -> event.accept(holder.get().getDefaultInstance()))
            );
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(ModItems.TONYS_WRENCH.get());
            event.accept(ModItems.MARK_V_BRIEFCASE.get());
            event.accept(ModItems.SUIT_REMOTE.get());
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ModItems.CHARGING_STATION.get());
            event.accept(ModItems.ARMOR_STATION.get());
            event.accept(ModItems.ARC_REACTOR_STATION.get());
            event.accept(ModItems.SUIT_ASSEMBLY_STATION.get());
            event.accept(ModItems.ENERGY_STORAGE_BLOCK.get());
        } else if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(ModItems.TITANIUM_ORE.get());
            event.accept(ModItems.DEEPSLATE_TITANIUM_ORE.get());
            event.accept(ModItems.COBALT_ORE.get());
            event.accept(ModItems.DEEPSLATE_COBALT_ORE.get());
            event.accept(ModItems.LITHIUM_ORE.get());
            event.accept(ModItems.DEEPSLATE_LITHIUM_ORE.get());
            event.accept(ModItems.TUNGSTEN_ORE.get());
            event.accept(ModItems.DEEPSLATE_TUNGSTEN_ORE.get());
            event.accept(ModItems.ENERGY_CRYSTAL_ORE.get());
            event.accept(ModItems.DEEPSLATE_ENERGY_CRYSTAL_ORE.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.RAW_TITANIUM.get());
            event.accept(ModItems.TITANIUM_INGOT.get());
            event.accept(ModItems.TITANIUM_ALLOY_INGOT.get());
            event.accept(ModItems.RAW_COBALT.get());
            event.accept(ModItems.COBALT_INGOT.get());
            event.accept(ModItems.LITHIUM_DUST.get());
            event.accept(ModItems.RAW_TUNGSTEN.get());
            event.accept(ModItems.TUNGSTEN_INGOT.get());
            event.accept(ModItems.HEAVY_ALLOY_INGOT.get());
            event.accept(ModItems.SILICON_WAFER.get());
            event.accept(ModItems.PROGRAMMABLE_NANOMATERIAL.get());
            event.accept(ModItems.ENERGY_CRYSTAL.get());
            event.accept(ModItems.ARC_REACTOR.get().getDefaultInstance());
            event.accept(ModItems.ADVANCED_ARC_REACTOR.get().getDefaultInstance());
        }
    }

    private void onRegisterGameTests(RegisterGameTestsEvent event) {
        event.register(IronManMilestone1Tests.class);
        event.register(IronManMilestone2Tests.class);
        event.register(IronManMilestone3Tests.class);
        event.register(IronManMilestone4Tests.class);
        event.register(IronManMilestone5Tests.class);
        event.register(IronManMilestone6Tests.class);
        event.register(IronManMilestone7Tests.class);
        event.register(IronManMilestone8Tests.class);
    }
}
