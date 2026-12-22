package com.stark.ironman.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.stark.ironman.client.audio.JarvisClientPlayer;
import com.stark.ironman.client.audio.ThrusterSoundInstance;
import com.stark.ironman.client.hud.HeavyHudOverlay;
import com.stark.ironman.client.hud.IronManHudOverlay;
import com.stark.ironman.config.IronManClientConfig;
import com.stark.ironman.client.model.IronManArmorModel;
import com.stark.ironman.client.particle.SuitParticleEffects;
import com.stark.ironman.client.render.ChargingStationRenderer;
import com.stark.ironman.client.render.HeavyWorldVfxRenderer;
import com.stark.ironman.client.render.HoloTableRenderer;
import com.stark.ironman.client.render.IronManArmorClientExtensions;
import com.stark.ironman.client.render.IronManEmissiveLayer;
import com.stark.ironman.client.render.NanoWorldVfxRenderer;
import com.stark.ironman.client.render.SuitWorldVfxRenderer;
import com.stark.ironman.client.screen.SuitRadialWheelScreen;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.network.FlightInputPayload;
import com.stark.ironman.network.SuitActionPayload;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.SuitAssemblyRecipes;
import com.stark.ironman.suit.SuitFlightController;
import com.stark.ironman.suit.SuitStateAttachment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Handles client keybinds, flight input packet transmission, thruster sound playback,
 * particle exhaust trails, and third-person flight animations.
 */
public final class IronManClientEvents {
    private static final Map<UUID, ThrusterSoundInstance> ACTIVE_THRUSTER_SOUNDS = new HashMap<>();
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private record SavedRenderState(
            int entityId,
            boolean pushedPose,
            WeakReference<PoseStack> poseStackRef,
            WeakReference<PlayerModel<AbstractClientPlayer>> modelRef,
            boolean hat,
            boolean body,
            boolean jacket,
            boolean rightArm,
            boolean rightSleeve,
            boolean leftArm,
            boolean leftSleeve,
            boolean rightLeg,
            boolean rightPants,
            boolean leftLeg,
            boolean leftPants
    ) {
    }

    private static final Deque<SavedRenderState> RENDER_STATE_STACK = new ArrayDeque<>();

    private static float lastForward = Float.NaN;
    private static float lastStrafe = Float.NaN;
    private static boolean lastAscend;
    private static boolean lastDescend;
    private static boolean lastBoost;
    private static boolean wasFlyingLastTick;
    private static boolean wasSuitWheelDownLastTick;
    private static boolean clientStateClean = true;

    private IronManClientEvents() {
    }

    private static void resetClientState(Minecraft mc, boolean fullLogout) {
        if (mc != null && !ACTIVE_THRUSTER_SOUNDS.isEmpty()) {
            var soundManager = mc.getSoundManager();
            for (ThrusterSoundInstance sound : ACTIVE_THRUSTER_SOUNDS.values()) {
                soundManager.stop(sound);
            }
        }
        ACTIVE_THRUSTER_SOUNDS.clear();
        RENDER_STATE_STACK.clear();
        SuitWorldVfxRenderer.clear();
        NanoWorldVfxRenderer.clear();
        HeavyWorldVfxRenderer.clear();
        ChargingStationRenderer.clearClampProgress();
        HoloTableRenderer.clearCaches();
        IronManHudOverlay.resetState();
        HeavyHudOverlay.resetState();
        NanoClientEvents.resetClientState();
        HeavyClientEvents.resetClientState();
        lastForward = Float.NaN;
        lastStrafe = Float.NaN;
        lastAscend = false;
        lastDescend = false;
        lastBoost = false;
        wasFlyingLastTick = false;
        wasSuitWheelDownLastTick = false;
        clientStateClean = true;
        if (fullLogout) {
            JarvisClientPlayer.reset();
        }
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        resetClientState(Minecraft.getInstance(), true);
    }

    @SubscribeEvent
    public static void onRecipesUpdated(RecipesUpdatedEvent event) {
        SuitAssemblyRecipes.clearCache();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            resetClientState(Minecraft.getInstance(), false);
        }
    }

    @SubscribeEvent
    public static void onMovementInputUpdate(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = event.getEntity();
        if (player != mc.player || player.isPassenger()) {
            return;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (!state.isFlightActive()) {
            return;
        }

        // Suppress vanilla crouch slowdown/pose & jump impulse while thrusters consume Space and Left Shift
        Input input = event.getInput();
        var resolved = SuitFlightController.resolveMovementControls(
                true,
                false,
                input.up,
                input.down,
                input.left,
                input.right,
                mc.options.keyJump.isDown(),
                mc.options.keyShift.isDown(),
                mc.options.keySprint.isDown()
        );
        input.forwardImpulse = resolved.forward();
        input.leftImpulse = resolved.strafe();
        input.jumping = false;
        input.shiftKeyDown = false;
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            if (!clientStateClean) {
                resetClientState(mc, true);
            }
            return;
        }
        clientStateClean = false;

        // Discrete keybind actions (guarded on screen closed, alive, non-spectator)
        boolean canDispatchActions = mc.screen == null && player.isAlive() && !player.isSpectator();
        if (canDispatchActions) {
            while (ModKeybinds.TOGGLE_FLIGHT.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_TOGGLE_FLIGHT));
            }
            while (ModKeybinds.TOGGLE_HOVER.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_TOGGLE_HOVER));
            }
            while (ModKeybinds.CYCLE_SPEED.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_CYCLE_SPEED));
            }
            while (ModKeybinds.TOGGLE_HUD.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_TOGGLE_HUD));
            }
            while (ModKeybinds.TOGGLE_VISOR.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_TOGGLE_VISOR));
            }
            while (ModKeybinds.FIRE_REPULSOR.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_FIRE_REPULSOR));
            }
            while (ModKeybinds.ACTIVATE_UNIBEAM.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_START_UNIBEAM_CHARGE));
            }
            while (ModKeybinds.GROUND_POUND.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_GROUND_POUND));
            }
            while (ModKeybinds.LOCK_TARGET.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_LOCK_TARGET));
            }
            while (ModKeybinds.CYCLE_WEAPON.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_CYCLE_WEAPON));
            }
            while (ModKeybinds.CALL_SUIT.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_CALL_SUIT));
            }
            while (ModKeybinds.TOGGLE_JARVIS.consumeClick()) {
                PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_TOGGLE_JARVIS));
            }
        } else {
            drainSuitKeybinds();
        }
        boolean suitWheelDown = ModKeybinds.SUIT_WHEEL.isDown();
        boolean physicalWheelDown = SuitRadialWheelScreen.isWheelKeyPhysicallyDown(mc);
        if (suitWheelDown && !wasSuitWheelDownLastTick && canDispatchActions && hasAnySuitOrCallGear(player)) {
            mc.setScreen(new SuitRadialWheelScreen());
        }
        wasSuitWheelDownLastTick = suitWheelDown || (mc.screen != null && physicalWheelDown);

        if (mc.isPaused()) {
            return;
        }
        SuitWorldVfxRenderer.tick();

        // Continuous movement controls for local player using Space (Ascend) and Left Shift (Descend) while flying
        SuitStateAttachment localState = player.getData(ModAttachments.SUIT_STATE);
        boolean activelyFlying = localState.isFlightActive() && !player.isPassenger();
        if (activelyFlying) {
            Input in = player.input;
            var resolved = SuitFlightController.resolveMovementControls(
                    true,
                    false,
                    in != null && in.up,
                    in != null && in.down,
                    in != null && in.left,
                    in != null && in.right,
                    mc.options.keyJump.isDown(),
                    mc.options.keyShift.isDown(),
                    mc.options.keySprint.isDown()
            );
            localState.setFlightInputs(resolved.forward(), resolved.strafe(), resolved.ascend(), resolved.descend(), resolved.boost());
            wasFlyingLastTick = true;

            if (resolved.forward() != lastForward || resolved.strafe() != lastStrafe
                    || resolved.ascend() != lastAscend || resolved.descend() != lastDescend
                    || resolved.boost() != lastBoost || player.tickCount % 5 == 0) {
                lastForward = resolved.forward();
                lastStrafe = resolved.strafe();
                lastAscend = resolved.ascend();
                lastDescend = resolved.descend();
                lastBoost = resolved.boost();
                PacketDistributor.sendToServer(new FlightInputPayload(
                        resolved.forward(), resolved.strafe(), resolved.ascend(), resolved.descend(), resolved.boost()
                ));
            }
        } else if (wasFlyingLastTick) {
            wasFlyingLastTick = false;
            lastForward = Float.NaN;
            lastStrafe = Float.NaN;
            lastAscend = false;
            lastDescend = false;
            lastBoost = false;
            localState.setFlightInputs(0.0F, 0.0F, false, false, false);
            PacketDistributor.sendToServer(new FlightInputPayload(0.0F, 0.0F, false, false, false));
        }

        // Spawn thruster particles, environmental tier signatures & thruster audio for visible nearby players
        boolean spawnParticles = IronManClientConfig.isThrusterParticlesEnabled();
        boolean playThrusters = IronManClientConfig.isThrusterSoundEnabled();
        for (Player worldPlayer : mc.level.players()) {
            if (worldPlayer != player && worldPlayer.distanceToSqr(player) > 48.0D * 48.0D) {
                continue;
            }
            SuitStateAttachment state = worldPlayer.getData(ModAttachments.SUIT_STATE);
            if (spawnParticles) {
                SuitParticleEffects.spawnFlightParticles(worldPlayer);
            }
            if (playThrusters && state.isFlightActive()) {
                ensureThrusterSound(mc, worldPlayer);
            }
        }
        if (!playThrusters && !ACTIVE_THRUSTER_SOUNDS.isEmpty()) {
            var soundManager = mc.getSoundManager();
            for (ThrusterSoundInstance sound : ACTIVE_THRUSTER_SOUNDS.values()) {
                soundManager.stop(sound);
            }
            ACTIVE_THRUSTER_SOUNDS.clear();
        }
        ACTIVE_THRUSTER_SOUNDS.entrySet().removeIf(entry -> entry.getValue().isStopped());
    }

    private static void drainSuitKeybinds() {
        while (ModKeybinds.TOGGLE_FLIGHT.consumeClick()) {
        }
        while (ModKeybinds.TOGGLE_HOVER.consumeClick()) {
        }
        while (ModKeybinds.CYCLE_SPEED.consumeClick()) {
        }
        while (ModKeybinds.TOGGLE_HUD.consumeClick()) {
        }
        while (ModKeybinds.TOGGLE_VISOR.consumeClick()) {
        }
        while (ModKeybinds.FIRE_REPULSOR.consumeClick()) {
        }
        while (ModKeybinds.ACTIVATE_UNIBEAM.consumeClick()) {
        }
        while (ModKeybinds.GROUND_POUND.consumeClick()) {
        }
        while (ModKeybinds.LOCK_TARGET.consumeClick()) {
        }
        while (ModKeybinds.CYCLE_WEAPON.consumeClick()) {
        }
        while (ModKeybinds.CALL_SUIT.consumeClick()) {
        }
        while (ModKeybinds.TOGGLE_JARVIS.consumeClick()) {
        }
    }

    private static boolean hasAnySuitOrCallGear(Player player) {
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            if (player.getItemBySlot(slot).getItem() instanceof IronManArmorItem) {
                return true;
            }
        }
        return player.getMainHandItem().getItem() instanceof com.stark.ironman.item.SuitBriefcaseItem
                || player.getMainHandItem().getItem() instanceof com.stark.ironman.item.SuitRemoteItem;
    }

    private static void ensureThrusterSound(Minecraft mc, Player player) {
        ThrusterSoundInstance existing = ACTIVE_THRUSTER_SOUNDS.get(player.getUUID());
        if (existing == null || existing.isStopped()) {
            ThrusterSoundInstance sound = new ThrusterSoundInstance(player);
            ACTIVE_THRUSTER_SOUNDS.put(player.getUUID(), sound);
            mc.getSoundManager().play(sound);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        var model = event.getRenderer().getModel();
        PoseStack poseStack = event.getPoseStack();
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        float pitch = state.getFlightPitch();
        float roll = state.getFlightRoll();
        boolean pushPose = state.isFlightActive() || Math.abs(pitch) >= 0.5F || Math.abs(roll) >= 0.5F;

        while (RENDER_STATE_STACK.size() >= 16) {
            SavedRenderState evicted = RENDER_STATE_STACK.removeLast();
            restoreModelVisibility(evicted, null);
        }
        RENDER_STATE_STACK.push(new SavedRenderState(
                player.getId(),
                pushPose,
                new WeakReference<>(poseStack),
                new WeakReference<>(model),
                model.hat.visible,
                model.body.visible,
                model.jacket.visible,
                model.rightArm.visible,
                model.rightSleeve.visible,
                model.leftArm.visible,
                model.leftSleeve.visible,
                model.rightLeg.visible,
                model.rightPants.visible,
                model.leftLeg.visible,
                model.leftPants.visible
        ));

        if (player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof IronManArmorItem) {
            model.hat.visible = false;
        }
        if (player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof IronManArmorItem) {
            model.body.visible = false;
            model.jacket.visible = false;
            model.rightArm.visible = false;
            model.rightSleeve.visible = false;
            model.leftArm.visible = false;
            model.leftSleeve.visible = false;
        }
        if (player.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof IronManArmorItem
                && player.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof IronManArmorItem) {
            model.rightLeg.visible = false;
            model.rightPants.visible = false;
            model.leftLeg.visible = false;
            model.leftPants.visible = false;
        }

        if (!pushPose) {
            return;
        }

        poseStack.pushPose();

        float partialTick = event.getPartialTick();
        float yaw = Mth.lerp(partialTick, player.yBodyRotO, player.yBodyRot);

        // Rotate body smoothly into aerodynamic flight orientation around center of mass
        poseStack.translate(0.0D, 0.9D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.translate(0.0D, -0.9D, 0.0D);
    }

    @SubscribeEvent
    public static void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        int entityId = event.getEntity().getId();
        boolean found = false;
        for (SavedRenderState entry : RENDER_STATE_STACK) {
            if (entry.entityId() == entityId) {
                found = true;
                break;
            }
        }
        if (!found) {
            return;
        }

        PoseStack currentPose = event.getPoseStack();
        PlayerModel<AbstractClientPlayer> currentModel = event.getRenderer().getModel();
        while (!RENDER_STATE_STACK.isEmpty()) {
            SavedRenderState popped = RENDER_STATE_STACK.pop();
            boolean isMatch = popped.entityId() == entityId;
            if (popped.pushedPose() && (isMatch || popped.poseStackRef().get() == currentPose)) {
                currentPose.popPose();
            }
            restoreModelVisibility(popped, isMatch ? currentModel : null);
            if (isMatch) {
                return;
            }
        }
    }

    private static void restoreModelVisibility(
            SavedRenderState saved,
            PlayerModel<AbstractClientPlayer> fallbackModel
    ) {
        PlayerModel<AbstractClientPlayer> model = saved.modelRef().get();
        if (model == null) {
            model = fallbackModel;
        }
        if (model == null) {
            return;
        }
        model.hat.visible = saved.hat();
        model.body.visible = saved.body();
        model.jacket.visible = saved.jacket();
        model.rightArm.visible = saved.rightArm();
        model.rightSleeve.visible = saved.rightSleeve();
        model.leftArm.visible = saved.leftArm();
        model.leftSleeve.visible = saved.leftSleeve();
        model.rightLeg.visible = saved.rightLeg();
        model.rightPants.visible = saved.rightPants();
        model.leftLeg.visible = saved.leftLeg();
        model.leftPants.visible = saved.leftPants();
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        SuitWorldVfxRenderer.onRenderLevelStage(event);
    }

    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        Player player = event.getPlayer();
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof IronManArmorItem armorItem)) {
            return;
        }

        event.setCanceled(true);
        boolean isRight = event.getArm() == HumanoidArm.RIGHT;
        IronManArmorModel model = IronManArmorClientExtensions.INSTANCE.getOrCreateModel();
        model.attackTime = 0.0F;
        model.crouching = false;
        model.swimAmount = 0.0F;

        var armPart = isRight ? model.rightArm : model.leftArm;
        armPart.resetPose();
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        float recoilX = (state.getRepulsorFlashTicks() > 0 && state.isRepulsorRightHand() == isRight)
                ? -0.22F * (state.getRepulsorFlashTicks() / 8.0F)
                : 0.0F;
        float unibeamCharge = state.getUnibeamChargeTicks() / (float) SuitStateAttachment.UNIBEAM_CHARGE_DURATION;
        armPart.xRot = recoilX + (unibeamCharge > 0.0F ? -0.35F * unibeamCharge : 0.0F);
        armPart.yRot = unibeamCharge > 0.0F ? (isRight ? 0.34F : -0.34F) * unibeamCharge : 0.0F;
        armPart.zRot = state.getUnibeamFlashTicks() > 0
                ? (isRight ? 0.16F : -0.16F) * (state.getUnibeamFlashTicks() / 12.0F)
                : 0.0F;

        model.configureFirstPersonArm(isRight, chest, player, false);
        ResourceLocation tex = armorItem.getArmorTexture(
                chest,
                player,
                EquipmentSlot.CHEST,
                armorItem.getSuitTier().getArmorMaterial().value().layers().getFirst(),
                false
        );
        if (tex != null) {
            VertexConsumer vc = event.getMultiBufferSource().getBuffer(RenderType.entityTranslucent(tex));
            armPart.render(event.getPoseStack(), vc, event.getPackedLight(), OverlayTexture.NO_OVERLAY);
        }

        if (SuitEnergyHelper.getEnergy(chest) > 0
                && (armorItem.getSuitTier().getStage() < 2 || SuitEnergyHelper.getReactorTier(chest) > 0)) {
            model.configureFirstPersonArm(isRight, chest, player, true);
            VertexConsumer glowVc = event.getMultiBufferSource().getBuffer(
                    RenderType.eyes(IronManEmissiveLayer.getGlowTexture(chest, armorItem))
            );
            armPart.render(event.getPoseStack(), glowVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }
}
