package com.stark.ironman.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stark.ironman.item.ManifestedWeaponItem;
import com.stark.ironman.network.CombatModeActionPayload;
import com.stark.ironman.network.HeavyActionPayload;
import com.stark.ironman.network.NanoActionPayload;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.combatmode.CombatModeController;
import com.stark.ironman.suit.heavy.HeavyCombatController;
import com.stark.ironman.suit.nano.NanoCombatController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Unified client dispatcher for the shared Z attachment activation key across Nanotech,
 * War Machine, and Hulkbuster, plus Suit Combat Mode locking & automatic GUI holstering.
 */
public final class CombatModeClientEvents {
    private CombatModeClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.screen == null && mc.player.isAlive() && !mc.player.isSpectator()) {
            if (NanoCombatController.hasNanotechChestplate(mc.player)) {
                while (NanoKeybinds.USE_NANO_ATTACHMENT.consumeClick()) {
                    PacketDistributor.sendToServer(new NanoActionPayload(
                            NanoActionPayload.ACTION_USE_OR_TOGGLE, mc.player.isShiftKeyDown()));
                }
                return;
            }
            if (HeavyCombatController.hasHeavyChestplate(mc.player)) {
                while (NanoKeybinds.USE_NANO_ATTACHMENT.consumeClick()) {
                    PacketDistributor.sendToServer(new HeavyActionPayload(
                            HeavyActionPayload.ACTION_USE_ACTIVE, mc.player.isShiftKeyDown()));
                }
                return;
            }
        }
        while (NanoKeybinds.USE_NANO_ATTACHMENT.consumeClick()) {
            // Drain stray presses only when neither Nanotech nor Heavy Chestplate is worn or screen is open
        }
    }

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null
                && event.getScreen() instanceof AbstractContainerScreen<?>
                && CombatModeController.isCombatModeActive(mc.player)) {
            PacketDistributor.sendToServer(new CombatModeActionPayload(CombatModeActionPayload.ACTION_HOLSTER));
        }
    }

    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (CombatModeController.isCombatModeActive(mc.player)) {
            boolean holdingMainManifested = CombatModeController.isManifestedStack(mc.player.getMainHandItem());
            boolean holdingOffManifested = CombatModeController.isManifestedStack(mc.player.getOffhandItem());
            if (event.getKeyMapping() == mc.options.keySwapOffhand
                    && (holdingMainManifested || holdingOffManifested)) {
                event.setCanceled(true);
            } else if (event.getKeyMapping() == mc.options.keyDrop && holdingMainManifested) {
                event.setCanceled(true);
                PacketDistributor.sendToServer(new CombatModeActionPayload(CombatModeActionPayload.ACTION_HOLSTER));
            }
        }
    }

    /**
     * Replaces vanilla held-item stick rendering on arm-morph Combat Mode forms (Cannons,
     * Jackhammer Piston Fist, Taser, Restraint Claws) with the transformed 3D suit arm model
     * positioned cleanly in First Person with live firing recoil.
     */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!(event.getItemStack().getItem() instanceof ManifestedWeaponItem weapon)
                || !weapon.getForm().isArmMorph()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        event.setCanceled(true);

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        try {
            float swing = event.getSwingProgress();
            float equip = event.getEquipProgress();
            float sqrtSwing = Mth.sqrt(swing);
            boolean isRight = mc.player.getMainArm() == HumanoidArm.RIGHT;
            float side = isRight ? 1.0F : -1.0F;
            float tx = -0.3F * side * Mth.sin(sqrtSwing * Mth.PI);
            float ty = 0.4F * Mth.sin(sqrtSwing * (Mth.PI * 2.0F));
            float tz = -0.4F * Mth.sin(swing * Mth.PI);

            // Live firing recoil pushback along the arm barrel
            var nanoState = mc.player.getData(ModAttachments.NANO_STATE);
            var heavyState = mc.player.getData(ModAttachments.HEAVY_STATE);
            float recoil = Math.max(
                    Math.max(nanoState.getCannonFlashTicks(), nanoState.getMegaCannonTicks()) / 14.0F,
                    heavyState.getJackhammerAnimTicks() / 12.0F
            );
            recoil = Mth.clamp(recoil, 0.0F, 1.0F);

            poseStack.translate(tx + 0.50F * side, ty - 0.44F - equip * 0.55F + recoil * 0.04F, tz - 0.76F + recoil * 0.14F);
            poseStack.mulPose(Axis.YP.rotationDegrees(38.0F * side));
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.sin(sqrtSwing * Mth.PI) * 65.0F * side));
            poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(swing * swing * Mth.PI) * -20.0F * side));
            poseStack.mulPose(Axis.XP.rotationDegrees(-6.0F - recoil * 9.0F));

            poseStack.translate(-1.0F * side, 3.6F, 3.5F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(120.0F * side));
            poseStack.mulPose(Axis.XP.rotationDegrees(200.0F));
            poseStack.mulPose(Axis.YP.rotationDegrees(-135.0F * side));
            poseStack.translate(5.6F * side, 0.0F, 0.0F);

            if (mc.getEntityRenderDispatcher().getRenderer(mc.player) instanceof PlayerRenderer playerRenderer) {
                if (isRight) {
                    playerRenderer.renderRightHand(poseStack, event.getMultiBufferSource(), event.getPackedLight(), mc.player);
                } else {
                    playerRenderer.renderLeftHand(poseStack, event.getMultiBufferSource(), event.getPackedLight(), mc.player);
                }
            }
        } finally {
            poseStack.popPose();
        }
    }
}
