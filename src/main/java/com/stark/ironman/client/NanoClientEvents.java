package com.stark.ironman.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stark.ironman.client.model.NanoArmorAttachmentModel;
import com.stark.ironman.client.render.NanoAttachmentsRenderLayer;
import com.stark.ironman.client.render.NanoWorldVfxRenderer;
import com.stark.ironman.network.NanoActionPayload;
import com.stark.ironman.network.SelectNanoAttachmentPayload;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import com.stark.ironman.suit.nano.NanoAttachmentsComponent;
import com.stark.ironman.suit.nano.NanoCombatController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Handles Left Alt + Scroll Wheel quick-swap cycling, Z attachment activation, empty-hand
 * integrated Nano Blade / Shield inputs, 3D first-person arm morphs, and Nano VFX ticks.
 */
public final class NanoClientEvents {
    private static int selectorPopupTicks = 0;
    private static int morphWaveTicks = 0;
    private static boolean wasBlockingLastTick = false;
    private static NanoArmorAttachmentModel firstPersonModel;

    private NanoClientEvents() {
    }

    public static void resetClientState() {
        selectorPopupTicks = 0;
        morphWaveTicks = 0;
        wasBlockingLastTick = false;
    }

    public static void invalidateCachedModel() {
        firstPersonModel = null;
    }

    public static float getMorphWaveProgress() {
        return morphWaveTicks > 0 ? morphWaveTicks / 10.0F : 0.0F;
    }

    public static boolean isLeftAltHeld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getWindow() != null
                && InputConstants.isKeyDown(mc.getWindow().getWindow(), GLFW.GLFW_KEY_LEFT_ALT);
    }

    public static boolean isSelectorVisible() {
        Minecraft mc = Minecraft.getInstance();
        return mc.screen == null
                && mc.player != null
                && NanoCombatController.hasNanotechChestplate(mc.player)
                && (isLeftAltHeld() || selectorPopupTicks > 0);
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || !mc.player.isAlive() || mc.player.isSpectator()
                || !NanoCombatController.hasNanotechChestplate(mc.player)) {
            return;
        }
        if (!isLeftAltHeld()) {
            return;
        }

        // Prevent hotbar from shifting while cycling attachments via Left Alt + Scroll
        event.setCanceled(true);

        List<NanoAttachmentType> unlocked = NanoCombatController.getUnlockedOrdered(mc.player);
        if (unlocked.isEmpty()) {
            selectorPopupTicks = 40;
            return;
        }

        double delta = event.getScrollDeltaY();
        if (Math.abs(delta) < 0.01D) {
            return;
        }

        NanoAttachmentType current = NanoCombatController.getActiveAttachment(mc.player);
        int idx = unlocked.indexOf(current);
        if (idx < 0) {
            idx = 0;
        }
        int step = delta < 0 ? 1 : -1;
        NanoAttachmentType next = unlocked.get((idx + step + unlocked.size()) % unlocked.size());

        // Optimistic client update for zero-latency HUD response + authoritative server packet
        ItemStack chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
        NanoAttachmentsComponent comp = chest.getOrDefault(
                ModDataComponents.NANO_ATTACHMENTS.get(), NanoAttachmentsComponent.EMPTY);
        chest.set(ModDataComponents.NANO_ATTACHMENTS.get(), comp.withActive(next));
        PacketDistributor.sendToServer(new SelectNanoAttachmentPayload(next.getId()));

        mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.35F, 1.45F);
        selectorPopupTicks = 45;
        morphWaveTicks = 10;
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        NanoWorldVfxRenderer.tick();
        if (selectorPopupTicks > 0) {
            selectorPopupTicks--;
        }
        if (morphWaveTicks > 0) {
            morphWaveTicks--;
        }

        if (mc.player == null) {
            wasBlockingLastTick = false;
            return;
        }

        boolean canUse = mc.screen == null && mc.player.isAlive() && !mc.player.isSpectator()
                && NanoCombatController.hasNanotechChestplate(mc.player);
        boolean usingManifestedShield = mc.player.getOffhandItem().getItem() instanceof com.stark.ironman.item.ManifestedShieldItem;
        boolean shouldBlock = canUse
                && !usingManifestedShield
                && mc.player.getMainHandItem().isEmpty()
                && mc.options.keyUse.isDown()
                && (NanoCombatController.getActiveAttachment(mc.player) == NanoAttachmentType.BLADE_BUCKLER
                || NanoCombatController.getActiveAttachment(mc.player) == NanoAttachmentType.AEGIS_SHIELD);

        if (shouldBlock != wasBlockingLastTick) {
            wasBlockingLastTick = shouldBlock;
            PacketDistributor.sendToServer(new NanoActionPayload(NanoActionPayload.ACTION_SET_SHIELD_BLOCK, shouldBlock));
        }
    }

    @SubscribeEvent
    public static void onLeftClickEmpty(PlayerInteractEvent.LeftClickEmpty event) {
        var player = event.getEntity();
        if (!player.isAlive() || player.isSpectator() || Minecraft.getInstance().screen != null) {
            return;
        }
        if ((player.getMainHandItem().isEmpty()
                || com.stark.ironman.suit.combatmode.CombatModeController.isHoldingForm(
                        player, com.stark.ironman.suit.combatmode.ManifestedForm.NANO_BLADE))
                && NanoCombatController.hasNanotechChestplate(player)
                && NanoCombatController.getActiveAttachment(player) == NanoAttachmentType.BLADE_BUCKLER) {
            PacketDistributor.sendToServer(new NanoActionPayload(NanoActionPayload.ACTION_BLADE_STRIKE, true));
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        NanoWorldVfxRenderer.onRenderLevelStage(event);
    }

    @SubscribeEvent(receiveCanceled = true)
    public static void onRenderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        if (!NanoCombatController.hasNanotechChestplate(player)) {
            return;
        }
        if (firstPersonModel == null) {
            firstPersonModel = NanoAttachmentsRenderLayer.getOrBakeModel();
        }

        PoseStack poseStack = event.getPoseStack();
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        float ageInTicks = player.tickCount + partialTick;
        float morphWave = morphWaveTicks > 0 ? (morphWaveTicks - partialTick) / 10.0F : 0.0F;
        morphWave = Math.max(0.0F, Math.min(1.0F, morphWave));
        var nanoState = player.getData(com.stark.ironman.registry.ModAttachments.NANO_STATE);

        if (event.getArm() == HumanoidArm.RIGHT) {
            if (firstPersonModel.configureFirstPersonRightArm(player, ageInTicks)) {
                poseStack.pushPose();
                float recoilZ = 0.0F;
                boolean weaponFlare = nanoState.getCannonFlashTicks() > 0
                        || nanoState.getMegaCannonTicks() > 0
                        || nanoState.getZeroStasisTicks() > 0;
                if (nanoState.getCannonFlashTicks() > 0) {
                    recoilZ += 0.08F * (nanoState.getCannonFlashTicks() / 6.0F);
                }
                if (nanoState.getMegaCannonTicks() > 0) {
                    recoilZ += 0.14F * Math.min(1.0F, nanoState.getMegaCannonTicks() / 12.0F);
                }
                if (nanoState.getBladeSwingTicks() > 0) {
                    float swing = nanoState.getBladeSwingTicks() / 10.0F;
                    poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-24.0F * swing));
                    poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(14.0F * swing));
                }
                poseStack.translate(0.06F, 0.08F - morphWave * 0.03F, -0.02F + recoilZ - morphWave * 0.05F);
                VertexConsumer solid = event.getMultiBufferSource()
                        .getBuffer(RenderType.entityCutoutNoCull(NanoAttachmentsRenderLayer.TEXTURE));
                firstPersonModel.renderToBuffer(poseStack, solid, event.getPackedLight(), OverlayTexture.NO_OVERLAY, -1);

                int glowTint = weaponFlare ? 0xFFE6FFFF : -1;
                VertexConsumer glow = event.getMultiBufferSource()
                        .getBuffer(RenderType.eyes(NanoAttachmentsRenderLayer.GLOW_TEXTURE));
                firstPersonModel.renderToBuffer(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glowTint);

                if (morphWave > 0.05F) {
                    int morphAlpha = Math.max(24, Math.min(200, Math.round(180 * morphWave)));
                    int morphTint = (morphAlpha << 24) | 0x004CEEFF;
                    poseStack.scale(1.03F, 1.03F, 1.03F);
                    VertexConsumer morphVc = event.getMultiBufferSource()
                            .getBuffer(RenderType.entityTranslucent(NanoAttachmentsRenderLayer.TRANSLUCENT_TEXTURE));
                    firstPersonModel.renderToBuffer(poseStack, morphVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, morphTint);
                }
                poseStack.popPose();
            }
        } else {
            boolean blocking = NanoCombatController.isIntegratedShieldBlocking(player);
            boolean hitImpact = player.hurtTime > 0 && blocking;
            boolean hasOpaque = firstPersonModel.configureFirstPersonLeftArm(player, NanoArmorAttachmentModel.Pass.OPAQUE);
            if (hasOpaque) {
                poseStack.pushPose();
                if (blocking) {
                    poseStack.translate(0.28F, 0.04F, -0.18F);
                    poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-35.0F));
                } else {
                    poseStack.translate(-0.04F, 0.06F, -morphWave * 0.04F);
                }
                VertexConsumer solid = event.getMultiBufferSource()
                        .getBuffer(RenderType.entityCutoutNoCull(NanoAttachmentsRenderLayer.TEXTURE));
                firstPersonModel.renderToBuffer(poseStack, solid, event.getPackedLight(), OverlayTexture.NO_OVERLAY, -1);

                VertexConsumer glow = event.getMultiBufferSource()
                        .getBuffer(RenderType.eyes(NanoAttachmentsRenderLayer.GLOW_TEXTURE));
                firstPersonModel.renderToBuffer(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, hitImpact ? 0xFFFFFFFF : -1);

                if (blocking || morphWave > 0.05F) {
                    float pulse = blocking ? (0.55F + 0.35F * (float) Math.sin(ageInTicks * 0.55F)) : morphWave;
                    int rippleA = Math.max(20, Math.min(210, Math.round((hitImpact ? 205 : 135) * Math.max(pulse, morphWave))));
                    int rippleCol = (rippleA << 24) | (hitImpact ? 0x00D8FFFF : 0x005CE8FF);
                    poseStack.scale(1.035F, 1.035F, 1.035F);
                    VertexConsumer rippleVc = event.getMultiBufferSource()
                            .getBuffer(RenderType.entityTranslucent(NanoAttachmentsRenderLayer.TRANSLUCENT_TEXTURE));
                    firstPersonModel.renderToBuffer(poseStack, rippleVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, rippleCol);
                }
                poseStack.popPose();
            }

            if (firstPersonModel.configureFirstPersonLeftArm(player, NanoArmorAttachmentModel.Pass.TRANSLUCENT)) {
                poseStack.pushPose();
                if (blocking) {
                    float rippleScale = 1.0F + 0.04F * (float) Math.sin(ageInTicks * 0.48F) + (hitImpact ? 0.07F : 0.0F);
                    poseStack.translate(0.32F, 0.02F, -0.22F);
                    poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-42.0F));
                    poseStack.scale(rippleScale, rippleScale, rippleScale);
                } else {
                    poseStack.translate(-0.08F, 0.06F, 0.02F);
                }
                int barrierTint = hitImpact ? 0xFFE8FFFF : (blocking ? 0xDD84F2FF : 0xBB68E4FF);
                VertexConsumer trans = event.getMultiBufferSource()
                        .getBuffer(RenderType.entityTranslucent(NanoAttachmentsRenderLayer.TRANSLUCENT_TEXTURE));
                firstPersonModel.renderToBuffer(poseStack, trans, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, barrierTint);
                poseStack.popPose();
            }
        }
    }
}
