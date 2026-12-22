package com.stark.ironman.client;

import com.stark.ironman.IronManMod;
import com.stark.ironman.config.IronManClientConfig;
import com.stark.ironman.client.audio.JarvisClientPlayer;
import com.stark.ironman.client.hud.HeavyHudOverlay;
import com.stark.ironman.client.hud.IronManHudOverlay;
import com.stark.ironman.client.hud.NanoHudOverlay;
import com.stark.ironman.client.model.HeavyArmorAttachmentModel;
import com.stark.ironman.client.model.IronManArmorModel;
import com.stark.ironman.client.model.NanoArmorAttachmentModel;
import com.stark.ironman.client.render.ArcReactorStationRenderer;
import com.stark.ironman.client.render.ArmorStationRenderer;
import com.stark.ironman.client.render.ChargingStationRenderer;
import com.stark.ironman.client.render.HeavyAttachmentsRenderLayer;
import com.stark.ironman.client.render.HeavyMicroMissileRenderer;
import com.stark.ironman.client.render.HeavyWorldVfxRenderer;
import com.stark.ironman.client.render.HoloTableRenderer;
import com.stark.ironman.client.render.HousePartySentryRenderer;
import com.stark.ironman.client.render.IronManArmorClientExtensions;
import com.stark.ironman.client.render.IronManEmissiveLayer;
import com.stark.ironman.client.render.NanoAttachmentsRenderLayer;
import com.stark.ironman.client.render.NanoCannonShellRenderer;
import com.stark.ironman.client.render.NanoHookRenderer;
import com.stark.ironman.client.render.NanoWorldVfxRenderer;
import com.stark.ironman.client.render.RepulsorBlastRenderer;
import com.stark.ironman.client.render.SuitAssemblyStationRenderer;
import com.stark.ironman.client.render.SuitGantryPlatformRenderer;
import com.stark.ironman.client.render.SuitWorldVfxRenderer;
import com.stark.ironman.client.render.TonysWrenchBakedModel;
import com.stark.ironman.client.render.TonysWrenchClientExtensions;
import com.stark.ironman.client.render.TonysWrenchRenderer;
import com.stark.ironman.client.render.VeronicaPodRenderer;
import com.stark.ironman.client.screen.CreativeTabBannerRenderer;
import com.stark.ironman.client.screen.ArcReactorStationScreen;
import com.stark.ironman.client.screen.ArmorStationScreen;
import com.stark.ironman.client.screen.ChargingStationScreen;
import com.stark.ironman.client.screen.HangarRemoteScreen;
import com.stark.ironman.client.screen.SuitAssemblyStationScreen;
import com.stark.ironman.compat.create.CreateCompatClient;
import com.stark.ironman.network.ClientPayloadHooks;
import com.stark.ironman.registry.ModBlockEntities;
import com.stark.ironman.registry.ModEntities;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.registry.ModMenus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only entrypoint registering 3D armor model layers, emissive glow layers, keybinds, screens, and config GUI.
 */
@Mod(value = IronManMod.MODID, dist = Dist.CLIENT)
public class IronManModClient {
    public IronManModClient(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, IronManClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        ClientPayloadHooks.register(
                slot -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player != null) {
                        mc.setScreen(new HangarRemoteScreen(slot));
                    }
                },
                JarvisClientPlayer::stopActive,
                SuitWorldVfxRenderer::addEffect,
                HeavyWorldVfxRenderer::addEffect,
                NanoWorldVfxRenderer::addEffect,
                JarvisClientPlayer::play
        );

        modEventBus.addListener(this::onRegisterLayerDefinitions);
        modEventBus.addListener(this::onRegisterClientExtensions);
        modEventBus.addListener(this::onRegisterAdditionalModels);
        modEventBus.addListener(this::onModifyBakingResult);
        modEventBus.addListener(this::onAddLayers);
        modEventBus.addListener(this::onRegisterScreens);
        modEventBus.addListener(this::onRegisterRenderers);
        modEventBus.addListener(this::onRegisterGuiLayers);
        modEventBus.addListener(this::onRegisterClientReloadListeners);
        modEventBus.addListener(ModKeybinds::register);
        modEventBus.addListener(NanoKeybinds::register);
        modEventBus.addListener(HeavyKeybinds::register);

        if (IronManMod.isCreateLoaded()) {
            CreateCompatClient.register(modEventBus);
        }

        NeoForge.EVENT_BUS.register(IronManClientEvents.class);
        NeoForge.EVENT_BUS.register(NanoClientEvents.class);
        NeoForge.EVENT_BUS.register(HeavyClientEvents.class);
        NeoForge.EVENT_BUS.register(CombatModeClientEvents.class);
        NeoForge.EVENT_BUS.register(CreativeTabBannerRenderer.class);
    }

    private void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, IronManMod.id("suit_hud"), IronManHudOverlay::render);
        event.registerAbove(IronManMod.id("suit_hud"), IronManMod.id("nano_attachments_hud"), NanoHudOverlay::render);
        event.registerAbove(IronManMod.id("nano_attachments_hud"), IronManMod.id("heavy_attachments_hud"), HeavyHudOverlay::render);
    }

    private void onRegisterClientReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) resourceManager -> {
            IronManArmorClientExtensions.INSTANCE.invalidateCachedModel();
            NanoClientEvents.invalidateCachedModel();
            HeavyClientEvents.invalidateCachedModel();
        });
    }

    private void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.REPULSOR_BLAST.get(), RepulsorBlastRenderer::new);
        event.registerEntityRenderer(ModEntities.NANO_HOOK.get(), NanoHookRenderer::new);
        event.registerEntityRenderer(ModEntities.NANO_CANNON_SHELL.get(), NanoCannonShellRenderer::new);
        event.registerEntityRenderer(ModEntities.HEAVY_MICRO_MISSILE.get(), HeavyMicroMissileRenderer::new);
        event.registerEntityRenderer(ModEntities.VERONICA_POD.get(), VeronicaPodRenderer::new);
        event.registerEntityRenderer(ModEntities.HOUSE_PARTY_SENTRY.get(), HousePartySentryRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.CHARGING_STATION.get(), ChargingStationRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ARMOR_STATION.get(), ArmorStationRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.ARC_REACTOR_STATION.get(), ArcReactorStationRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SUIT_ASSEMBLY_STATION.get(), SuitAssemblyStationRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HOLO_TABLE.get(), HoloTableRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SUIT_GANTRY_PLATFORM.get(), SuitGantryPlatformRenderer::new);
    }

    private void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.CHARGING_STATION.get(), ChargingStationScreen::new);
        event.register(ModMenus.ARMOR_STATION.get(), ArmorStationScreen::new);
        event.register(ModMenus.ARC_REACTOR_STATION.get(), ArcReactorStationScreen::new);
        event.register(ModMenus.SUIT_ASSEMBLY_STATION.get(), SuitAssemblyStationScreen::new);
    }

    private void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(IronManArmorModel.LAYER_LOCATION, IronManArmorModel::createLayerDefinition);
        event.registerLayerDefinition(NanoArmorAttachmentModel.LAYER_LOCATION, NanoArmorAttachmentModel::createLayerDefinition);
        event.registerLayerDefinition(HeavyArmorAttachmentModel.LAYER_LOCATION, HeavyArmorAttachmentModel::createLayerDefinition);
    }

    private void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        ModItems.SUIT_SETS.values().forEach(slotMap ->
                slotMap.values().forEach(itemHolder ->
                        event.registerItem(IronManArmorClientExtensions.INSTANCE, itemHolder.get())
                )
        );
        ModItems.MANIFESTED_WEAPONS.forEach((form, holder) -> {
            if (form.isArmMorph()) {
                event.registerItem(ManifestedArmMorphClientExtensions.INSTANCE, holder.get());
            }
        });
        event.registerItem(TonysWrenchClientExtensions.INSTANCE, ModItems.TONYS_WRENCH.get());
    }

    private void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(TonysWrenchRenderer.CORE_MODEL_LOCATION);
        event.register(TonysWrenchRenderer.BODY_FALLBACK_LOCATION);
    }

    private void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        ModelResourceLocation loc = ModelResourceLocation.inventory(IronManMod.id("tonys_wrench"));
        event.getModels().computeIfPresent(loc, (k, existing) -> new TonysWrenchBakedModel(existing));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            PlayerRenderer playerRenderer = event.getSkin(skin);
            if (playerRenderer != null) {
                playerRenderer.addLayer(new IronManEmissiveLayer<>(playerRenderer));
                playerRenderer.addLayer(new NanoAttachmentsRenderLayer<>(playerRenderer));
                playerRenderer.addLayer(new HeavyAttachmentsRenderLayer<>(playerRenderer));
            }
        }

        // Also support humanoid mobs and armor stands wearing Iron Man armor
        for (EntityType<? extends LivingEntity> type : new EntityType[]{
                EntityType.ARMOR_STAND, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.HUSK, EntityType.STRAY
        }) {
            var renderer = event.getRenderer(type);
            if (renderer instanceof LivingEntityRenderer livingRenderer
                    && livingRenderer.getModel() instanceof HumanoidModel<?>) {
                livingRenderer.addLayer(new IronManEmissiveLayer(livingRenderer));
                livingRenderer.addLayer(new NanoAttachmentsRenderLayer(livingRenderer));
                livingRenderer.addLayer(new HeavyAttachmentsRenderLayer(livingRenderer));
            }
        }
    }
}
