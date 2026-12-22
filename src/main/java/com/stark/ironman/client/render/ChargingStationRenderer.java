package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stark.ironman.IronManMod;
import com.stark.ironman.block.ChargingStationBlock;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;

/**
 * Renders docked suits as a full 3D Hall of Armor mannequin standing on the
 * {@link ChargingStationBlockEntity} pad with animated mechanical gantry clamps,
 * optional glass containment showcase pod mode, and holographic scan rings.
 */
public class ChargingStationRenderer implements BlockEntityRenderer<ChargingStationBlockEntity> {
    private static final ResourceLocation STEEL_TEX = IronManMod.id("textures/block/machine_steel.png");
    private static final ResourceLocation BRASS_TEX = IronManMod.id("textures/block/machine_brass.png");
    private static final ResourceLocation PIPE_TEX = IronManMod.id("textures/block/machine_copper_pipe.png");
    private static final ResourceLocation EMITTER_TEX = IronManMod.id("textures/block/machine_energy_pad_on.png");
    private static final ResourceLocation POD_GLASS_TEX = IronManMod.id("textures/block/showcase_pod_glass.png");

    private static final Map<Long, Float> CLAMP_PROGRESS = new HashMap<>();
    private static final int[] GANTRY_SIDES = {-1, 1};
    private static ItemStack cachedArcEmblem = ItemStack.EMPTY;

    public ChargingStationRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static void clearClampProgress() {
        CLAMP_PROGRESS.clear();
    }

    private static ItemStack arcEmblem() {
        if (cachedArcEmblem.isEmpty()) {
            cachedArcEmblem = new ItemStack(ModItems.ARC_REACTOR.get());
        }
        return cachedArcEmblem;
    }

    @Override
    public AABB getRenderBoundingBox(ChargingStationBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(0.65D).expandTowards(0.0D, 2.75D, 0.0D);
    }

    @Override
    public void render(
            ChargingStationBlockEntity be,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float time = gameTime + partialTick;
        boolean charging = be.getBlockState().getValue(ChargingStationBlock.CHARGING);
        boolean showcase = be.isShowcaseMode();
        Direction facing = be.getBlockState().getValue(ChargingStationBlock.FACING);

        ItemStack head = be.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_HEAD);
        ItemStack chest = be.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST);
        ItemStack legs = be.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_LEGS);
        ItemStack feet = be.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_FEET);

        boolean hasArmor = !head.isEmpty() || !chest.isEmpty() || !legs.isEmpty() || !feet.isEmpty();
        boolean hulkbuster = chest.getItem() instanceof IronManArmorItem a
                && a.getSuitTier() == IronManSuitTier.HULKBUSTER;

        // Avoid duplicating armor pieces actively in transit inside an adjacent linked Suit Gantry arm
        SuitGantryPlatformBlockEntity.Phase hiddenPhase = findTransferringGantryPhase(be);
        ItemStack renderHead = hiddenPhase == SuitGantryPlatformBlockEntity.Phase.HEAD ? ItemStack.EMPTY : head;
        ItemStack renderChest = hiddenPhase == SuitGantryPlatformBlockEntity.Phase.CHEST ? ItemStack.EMPTY : chest;
        ItemStack renderLegs = hiddenPhase == SuitGantryPlatformBlockEntity.Phase.LEGS ? ItemStack.EMPTY : legs;
        ItemStack renderFeet = hiddenPhase == SuitGantryPlatformBlockEntity.Phase.FEET ? ItemStack.EMPTY : feet;

        float clampProgress = updateClampAnimation(be, hasArmor, charging);

        poseStack.pushPose();
        // Align into the charging pad's horizontal frame (+Y up, local -Z pointing out the open front)
        poseStack.translate(0.5D, 0.0D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        poseStack.translate(0.0D, 0.0D, -0.0625D);

        if (hasArmor) {
            float scale = hulkbuster ? 0.92F : 0.78F;

            poseStack.pushPose();
            poseStack.translate(0.0D, 0.44D, 0.0D);
            poseStack.scale(-scale, -scale, scale);
            poseStack.translate(0.0D, -1.52D, 0.0D);

            SuitShowcaseRendererHelper.renderStandaloneArmorSet(
                    poseStack, bufferSource, packedLight, renderHead, renderChest, renderLegs, renderFeet, time
            );
            poseStack.popPose();

            if (charging) {
                SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.42F, 0.45F, 0xCC38E8FF, time);
                float scanY = 0.52F + (float) (0.5D + 0.5D * Math.sin(time * 0.09D)) * (hulkbuster ? 1.65F : 1.40F);
                SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.38F, scanY, 0x8874ECFF, -time * 1.4F);
            }
        } else if (charging) {
            ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
            poseStack.pushPose();
            poseStack.translate(0.0D, 0.68D + Math.sin(time * 0.08D) * 0.025D, 0.0D);
            poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.5F));
            poseStack.scale(0.32F, 0.32F, 0.32F);
            itemRenderer.renderStatic(
                    arcEmblem(),
                    ItemDisplayContext.FIXED,
                    LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,
                    poseStack,
                    bufferSource,
                    be.getLevel(),
                    0
            );
            poseStack.popPose();

            SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.34F, 0.45F, 0x9938E8FF, time);
        }

        renderSideGantryClamps(poseStack, bufferSource, packedLight, clampProgress, charging, hulkbuster, time);

        if (showcase) {
            renderGlassShowcasePod(poseStack, bufferSource, packedLight, hulkbuster, charging, time);
        }

        poseStack.popPose();

        // Render flush docking seam light on any horizontal side connected to a Suit Gantry Platform
        renderGantryDockingTrim(be, poseStack, bufferSource);
    }

    private static @org.jetbrains.annotations.Nullable SuitGantryPlatformBlockEntity.Phase findTransferringGantryPhase(
            ChargingStationBlockEntity station
    ) {
        var level = station.getLevel();
        if (level == null) {
            return null;
        }
        var stationPos = station.getBlockPos();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            var neighbor = level.getBlockEntity(stationPos.relative(dir));
            if (neighbor instanceof SuitGantryPlatformBlockEntity gantry
                    && gantry.getPhase() != SuitGantryPlatformBlockEntity.Phase.IDLE
                    && gantry.getActiveSourceDir() == dir.getOpposite()) {
                return gantry.getPhase();
            }
        }
        return null;
    }

    private static void renderGantryDockingTrim(
            ChargingStationBlockEntity station,
            PoseStack poseStack,
            MultiBufferSource bufferSource
    ) {
        var level = station.getLevel();
        if (level == null) {
            return;
        }
        var stationPos = station.getBlockPos();
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (!(level.getBlockEntity(stationPos.relative(dir)) instanceof SuitGantryPlatformBlockEntity gantry)) {
                continue;
            }
            boolean active = gantry.getPhase() != SuitGantryPlatformBlockEntity.Phase.IDLE
                    && gantry.getActiveSourceDir() == dir.getOpposite();
            boolean selected = !gantry.hasStoredPieces()
                    && gantry.resolveClientPreviewDir() == dir.getOpposite();
            int tint = active ? 0xFF74ECFF : (selected ? 0xFFFFBB44 : 0xFF425464);

            poseStack.pushPose();
            poseStack.translate(0.5D, 0.0D, 0.5D);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - dir.toYRot()));
            SuitShowcaseRendererHelper.renderTiledTexturedBox(
                    poseStack, bufferSource, BRASS_TEX,
                    -0.13F, 0.0F, -0.52F,
                    0.13F, 0.09F, -0.44F,
                    0.25F, 0xFFFFFFFF, LightTexture.FULL_BRIGHT, false
            );
            SuitShowcaseRendererHelper.renderTiledTexturedBox(
                    poseStack, bufferSource, EMITTER_TEX,
                    -0.08F, 0.08F, -0.515F,
                    0.08F, 0.115F, -0.45F,
                    0.16F, tint, LightTexture.FULL_BRIGHT, false
            );
            poseStack.popPose();
        }
    }

    private static final float[] GANTRY_ARMS = new float[2];
    private static final float[] MULLION_X = new float[2];
    private static final float[] MULLION_Z = new float[2];
    private static long lastClampAnimNanos = -1L;

    private static float updateClampAnimation(ChargingStationBlockEntity be, boolean hasArmor, boolean charging) {
        if (CLAMP_PROGRESS.size() > 512) {
            CLAMP_PROGRESS.clear();
        }
        long nowNanos = System.nanoTime();
        float dtSec = lastClampAnimNanos < 0L ? (1.0F / 60.0F) : Math.min(0.1F, (nowNanos - lastClampAnimNanos) * 1.0e-9F);
        lastClampAnimNanos = nowNanos;
        float alpha = 1.0F - (float) Math.exp(-9.0F * dtSec);

        long key = be.getBlockPos().asLong();
        float target = charging ? 1.0F : (hasArmor ? 0.68F : 0.0F);
        float current = CLAMP_PROGRESS.getOrDefault(key, target);
        float next = Mth.lerp(alpha, current, target);
        if (Math.abs(next - target) < 0.005F) {
            next = target;
        }
        CLAMP_PROGRESS.put(key, next);
        return next;
    }

    private static void renderSideGantryClamps(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float clampProgress,
            boolean charging,
            boolean hulkbuster,
            float time
    ) {
        float railTop = hulkbuster ? 2.02F : 1.78F;
        float halfSpan = 0.43F;
        float scanOsc = charging ? (float) Math.sin(time * 0.14D) * 0.04F : 0.0F;
        float reach = 0.03F + clampProgress * (hulkbuster ? 0.11F : 0.14F);
        float lowerY = 0.96F + scanOsc;
        float upperY = (hulkbuster ? 1.62F : 1.44F) - scanOsc;

        for (int side : GANTRY_SIDES) {
            float outerX = side * halfSpan;
            float rx0 = Math.min(outerX - 0.028F, outerX + 0.028F);
            float rx1 = Math.max(outerX - 0.028F, outerX + 0.028F);
            // Vertical structural gantry track anchored onto the collar pad
            SuitShowcaseRendererHelper.renderTexturedBox(
                    poseStack, bufferSource, STEEL_TEX,
                    rx0, 0.38F, -0.02F, rx1, railTop, 0.08F,
                    0xFFFFFFFF, packedLight, false
            );

            // Lower & upper articulated hydraulic caliper clamps reaching toward the suit frame
            GANTRY_ARMS[0] = lowerY;
            GANTRY_ARMS[1] = upperY;
            for (float armY : GANTRY_ARMS) {
                float tipX = outerX - side * reach;
                float armX0 = Math.min(outerX, tipX);
                float armX1 = Math.max(outerX, tipX);
                SuitShowcaseRendererHelper.renderTexturedBox(
                        poseStack, bufferSource, BRASS_TEX,
                        armX0, armY - 0.032F, 0.005F, armX1, armY + 0.032F, 0.055F,
                        0xFFFFFFFF, packedLight, false
                );
                float cuffInner = tipX - side * 0.025F;
                float cx0 = Math.min(tipX, cuffInner);
                float cx1 = Math.max(tipX, cuffInner);
                SuitShowcaseRendererHelper.renderTexturedBox(
                        poseStack, bufferSource, PIPE_TEX,
                        cx0, armY - 0.048F, -0.02F, cx1, armY + 0.048F, 0.075F,
                        0xFFFFFFFF, packedLight, false
                );
                if (charging || clampProgress > 0.25F) {
                    float emitX0 = Math.min(cuffInner, cuffInner - side * 0.014F);
                    float emitX1 = Math.max(cuffInner, cuffInner - side * 0.014F);
                    SuitShowcaseRendererHelper.renderTexturedBox(
                            poseStack, bufferSource, EMITTER_TEX,
                            emitX0, armY - 0.026F, 0.005F, emitX1, armY + 0.026F, 0.05F,
                            0xFFFFFFFF, LightTexture.FULL_BRIGHT, false
                    );
                }
            }
        }
    }

    private static void renderGlassShowcasePod(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            boolean hulkbuster,
            boolean charging,
            float time
    ) {
        float podBottom = 0.43F;
        float podTop = hulkbuster ? 2.40F : 2.12F;
        float xOuter = 0.46F;
        float zFront = -0.39F;
        float zBack = 0.33F;

        // Four corner brushed-steel vertical showcase mullions
        float mHalf = 0.022F;
        MULLION_X[0] = -xOuter + mHalf;
        MULLION_X[1] = xOuter - mHalf;
        MULLION_Z[0] = zFront + mHalf;
        MULLION_Z[1] = zBack - mHalf;
        for (float mx : MULLION_X) {
            for (float mz : MULLION_Z) {
                SuitShowcaseRendererHelper.renderTexturedBox(
                        poseStack, bufferSource, STEEL_TEX,
                        mx - mHalf, podBottom, mz - mHalf, mx + mHalf, podTop, mz + mHalf,
                        0xFFFFFFFF, packedLight, false
                );
            }
        }

        // Overhead canopy steel + brass rim + downlight diffuser
        SuitShowcaseRendererHelper.renderTexturedBox(
                poseStack, bufferSource, STEEL_TEX,
                -xOuter, podTop, zFront, xOuter, podTop + 0.09F, zBack,
                0xFFFFFFFF, packedLight, false
        );
        SuitShowcaseRendererHelper.renderTexturedBox(
                poseStack, bufferSource, BRASS_TEX,
                -xOuter + 0.04F, podTop + 0.09F, zFront + 0.04F, xOuter - 0.04F, podTop + 0.13F, zBack - 0.04F,
                0xFFFFFFFF, packedLight, false
        );
        SuitShowcaseRendererHelper.renderTexturedBox(
                poseStack, bufferSource, EMITTER_TEX,
                -0.22F, podTop - 0.015F, -0.18F, 0.22F, podTop + 0.005F, 0.16F,
                0xFFFFFFFF, LightTexture.FULL_BRIGHT, false
        );

        // Translucent cylindrical-aspect glass panes (front, left, right, back)
        int glassTint = charging ? 0x8CE0FAFF : 0x72BEEBFF;
        SuitShowcaseRendererHelper.renderTexturedBox(
                poseStack, bufferSource, POD_GLASS_TEX,
                -xOuter + 0.03F, podBottom + 0.01F, zFront + 0.006F,
                xOuter - 0.03F, podTop - 0.01F, zFront + 0.026F,
                glassTint, LightTexture.FULL_BRIGHT, true
        );
        SuitShowcaseRendererHelper.renderTexturedBox(
                poseStack, bufferSource, POD_GLASS_TEX,
                -xOuter + 0.03F, podBottom + 0.01F, zBack - 0.026F,
                xOuter - 0.03F, podTop - 0.01F, zBack - 0.006F,
                glassTint, LightTexture.FULL_BRIGHT, true
        );
        SuitShowcaseRendererHelper.renderTexturedBox(
                poseStack, bufferSource, POD_GLASS_TEX,
                -xOuter + 0.006F, podBottom + 0.01F, zFront + 0.03F,
                -xOuter + 0.026F, podTop - 0.01F, zBack - 0.03F,
                glassTint, LightTexture.FULL_BRIGHT, true
        );
        SuitShowcaseRendererHelper.renderTexturedBox(
                poseStack, bufferSource, POD_GLASS_TEX,
                xOuter - 0.026F, podBottom + 0.01F, zFront + 0.03F,
                xOuter - 0.006F, podTop - 0.01F, zBack - 0.03F,
                glassTint, LightTexture.FULL_BRIGHT, true
        );

        SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.36F, podTop - 0.03F, 0x8838E8FF, -time * 0.7F);
        if (!charging) {
            SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.39F, podBottom + 0.03F, 0x7738E8FF, time * 0.6F);
        }
    }
}
