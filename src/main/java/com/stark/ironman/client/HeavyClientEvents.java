package com.stark.ironman.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stark.ironman.client.model.HeavyArmorAttachmentModel;
import com.stark.ironman.client.render.HeavyAttachmentsRenderLayer;
import com.stark.ironman.client.render.HeavyWorldVfxRenderer;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.network.HeavyActionPayload;
import com.stark.ironman.network.SelectHeavyAttachmentPayload;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.heavy.HeavyAttachmentsComponent;
import com.stark.ironman.suit.heavy.HeavyCombatController;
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

import java.util.List;

/**
 * Handles Left Alt + Scroll quick-swap among installed War Machine / Hulkbuster armaments,
 * shared Z firing (Sneak+Z or J Auto-Turret toggle), Hulkbuster empty-hand Jackhammer punch,
 * first-person heavy arm overlays, and world VFX ticks.
 */
public final class HeavyClientEvents {
    private static int selectorPopupTicks = 0;
    private static int morphWaveTicks = 0;
    private static HeavyArmorAttachmentModel firstPersonModel;

    private HeavyClientEvents() {
    }

    public static void resetClientState() {
        selectorPopupTicks = 0;
        morphWaveTicks = 0;
    }

    public static void invalidateCachedModel() {
        firstPersonModel = null;
    }

    public static boolean isSelectorVisible() {
        Minecraft mc = Minecraft.getInstance();
        return mc.screen == null
                && mc.player != null
                && HeavyCombatController.hasHeavyChestplate(mc.player)
                && (NanoClientEvents.isLeftAltHeld() || selectorPopupTicks > 0);
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null || !mc.player.isAlive() || mc.player.isSpectator()
                || !HeavyCombatController.hasHeavyChestplate(mc.player)) {
            return;
        }
        if (!NanoClientEvents.isLeftAltHeld()) {
            return;
        }

        event.setCanceled(true);

        List<HeavyAttachmentType> installed = HeavyCombatController.getInstalledForSuit(mc.player);
        if (installed.isEmpty()) {
            selectorPopupTicks = 40;
            return;
        }

        double delta = event.getScrollDeltaY();
        if (Math.abs(delta) < 0.01D) {
            return;
        }

        HeavyAttachmentType current = HeavyCombatController.getActiveAttachment(mc.player);
        int idx = installed.indexOf(current);
        if (idx < 0) {
            idx = 0;
        }
        int step = delta < 0 ? 1 : -1;
        HeavyAttachmentType next = installed.get((idx + step + installed.size()) % installed.size());

        ItemStack chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
        HeavyAttachmentsComponent comp = chest.getOrDefault(
                ModDataComponents.HEAVY_ATTACHMENTS.get(), HeavyAttachmentsComponent.EMPTY);
        chest.set(ModDataComponents.HEAVY_ATTACHMENTS.get(), comp.withActive(next));
        PacketDistributor.sendToServer(new SelectHeavyAttachmentPayload(next.getId()));

        mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.4F, 1.2F);
        selectorPopupTicks = 45;
        morphWaveTicks = 8;
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.isPaused()) {
            return;
        }
        HeavyWorldVfxRenderer.tick();
        if (selectorPopupTicks > 0) {
            selectorPopupTicks--;
        }
        if (morphWaveTicks > 0) {
            morphWaveTicks--;
        }

        if (mc.player == null) {
            return;
        }

        boolean canUse = mc.screen == null && mc.player.isAlive() && !mc.player.isSpectator()
                && HeavyCombatController.hasHeavyChestplate(mc.player);
        if (canUse) {
            while (HeavyKeybinds.TOGGLE_AUTO_TURRET.consumeClick()) {
                PacketDistributor.sendToServer(new HeavyActionPayload(
                        HeavyActionPayload.ACTION_TOGGLE_AUTO_TURRET, true));
            }
        } else {
            while (HeavyKeybinds.TOGGLE_AUTO_TURRET.consumeClick()) {
            }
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
                        player, com.stark.ironman.suit.combatmode.ManifestedForm.HB_JACKHAMMER_FIST))
                && HeavyCombatController.getHeavyChestTier(player).orElse(null) == IronManSuitTier.HULKBUSTER
                && HeavyCombatController.getChestComponent(player).hasInstalled(HeavyAttachmentType.HB_JACKHAMMER_ARM)) {
            PacketDistributor.sendToServer(new HeavyActionPayload(HeavyActionPayload.ACTION_JACKHAMMER_PUNCH, false));
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        HeavyWorldVfxRenderer.onRenderLevelStage(event);
    }

    @SubscribeEvent(receiveCanceled = true)
    public static void onRenderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        if (!HeavyCombatController.hasHeavyChestplate(player)) {
            return;
        }
        if (firstPersonModel == null) {
            firstPersonModel = HeavyAttachmentsRenderLayer.getOrBakeModel();
        }
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        if (!firstPersonModel.configureFirstPersonArm(player, right)) {
            return;
        }

        var heavyState = player.getData(com.stark.ironman.registry.ModAttachments.HEAVY_STATE);
        float morph = morphWaveTicks > 0 ? morphWaveTicks / 8.0F : 0.0F;
        float jackRecoil = (right && heavyState.getJackhammerAnimTicks() > 0)
                ? 0.11F * (heavyState.getJackhammerAnimTicks() / 12.0F)
                : 0.0F;
        boolean taserCrackling = HeavyCombatController.getHeavyChestTier(player).orElse(null) == IronManSuitTier.WAR_MACHINE
                && (heavyState.getAttachmentCooldown() > 0 || player.attackAnim > 0.0F);
        float jitterX = taserCrackling ? (((player.tickCount & 1) == 0 ? 1 : -1) * 0.008F) : 0.0F;

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate((right ? 0.06F : -0.06F) + jitterX, 0.06F - morph * 0.025F, -0.02F + jackRecoil - morph * 0.04F);
        VertexConsumer solid = event.getMultiBufferSource()
                .getBuffer(RenderType.entityCutoutNoCull(HeavyAttachmentsRenderLayer.TEXTURE));
        firstPersonModel.renderToBuffer(poseStack, solid, event.getPackedLight(), OverlayTexture.NO_OVERLAY, -1);

        int glowTint = jackRecoil > 0.0F
                ? 0xFFFFB84C
                : (taserCrackling ? ((player.tickCount & 1) == 0 ? 0xFFFFFFFF : 0xFF88EAFF) : -1);
        VertexConsumer glow = event.getMultiBufferSource()
                .getBuffer(RenderType.eyes(HeavyAttachmentsRenderLayer.GLOW_TEXTURE));
        firstPersonModel.renderToBuffer(poseStack, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glowTint);
        poseStack.popPose();
    }
}
