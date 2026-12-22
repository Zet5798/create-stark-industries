package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stark.ironman.client.model.IronManArmorModel;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManArmorItem;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Shared 3D armor showcase & holographic projection utilities used by workstation
 * BlockEntityRenderers and GUI screens.
 */
public final class SuitShowcaseRendererHelper {
    private SuitShowcaseRendererHelper() {
    }

    public static void renderStandaloneArmorSet(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            ItemStack head,
            ItemStack chest,
            ItemStack legs,
            ItemStack feet,
            float time
    ) {
        IronManArmorModel model = IronManArmorClientExtensions.INSTANCE.getOrCreateModel();
        model.resetNeutralPose();

        renderSlotIfPresent(poseStack, bufferSource, packedLight, model, EquipmentSlot.HEAD, head, chest, time);
        renderSlotIfPresent(poseStack, bufferSource, packedLight, model, EquipmentSlot.CHEST, chest, chest, time);
        renderSlotIfPresent(poseStack, bufferSource, packedLight, model, EquipmentSlot.LEGS, legs, chest, time);
        renderSlotIfPresent(poseStack, bufferSource, packedLight, model, EquipmentSlot.FEET, feet, chest, time);
    }

    public static void renderStandaloneArmorPiece(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            ItemStack stack,
            float time
    ) {
        if (!(stack.getItem() instanceof IronManArmorItem armor)) {
            return;
        }
        IronManArmorModel model = IronManArmorClientExtensions.INSTANCE.getOrCreateModel();
        model.resetNeutralPose();
        EquipmentSlot slot = armor.getEquipmentSlot();
        renderSlotIfPresent(poseStack, bufferSource, packedLight, model, slot, stack,
                slot == EquipmentSlot.CHEST ? stack : ItemStack.EMPTY, time);
    }

    /**
     * Returns the vertical model-space center (in HumanoidModel blocks, +Y down) for a given armor slot.
     */
    public static double getSlotCenterY(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> -0.25D;
            case CHEST -> 0.38D;
            case LEGS -> 0.94D;
            case FEET -> 1.28D;
            default -> 0.38D;
        };
    }

    public static void renderHologramArmorPiece(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ItemStack stack,
            int argbTint,
            float time
    ) {
        if (!(stack.getItem() instanceof IronManArmorItem armor)) {
            return;
        }
        IronManArmorModel model = IronManArmorClientExtensions.INSTANCE.getOrCreateModel();
        model.resetNeutralPose();
        EquipmentSlot slot = armor.getEquipmentSlot();
        ItemStack chestRef = slot == EquipmentSlot.CHEST ? stack : ItemStack.EMPTY;

        model.configureForSlot(slot, stack, null, false, chestRef);
        model.applyLiveAnimations(null, stack, slot, time, 0.0F, chestRef);
        ResourceLocation tex = resolveTexture(stack, armor, slot);
        if (tex != null) {
            VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucent(tex));
            model.renderToBuffer(poseStack, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, argbTint);
        }
    }

    /**
     * Renders a full 4-piece suit set as a uniform translucent 3D holographic wireframe/projection.
     */
    public static void renderStandaloneArmorHologram(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ItemStack head,
            ItemStack chest,
            ItemStack legs,
            ItemStack feet,
            int argbTint,
            float time
    ) {
        IronManArmorModel model = IronManArmorClientExtensions.INSTANCE.getOrCreateModel();
        model.resetNeutralPose();
        renderHoloSlotIfPresent(poseStack, bufferSource, model, EquipmentSlot.HEAD, head, chest, argbTint, time);
        renderHoloSlotIfPresent(poseStack, bufferSource, model, EquipmentSlot.CHEST, chest, chest, argbTint, time);
        renderHoloSlotIfPresent(poseStack, bufferSource, model, EquipmentSlot.LEGS, legs, chest, argbTint, time);
        renderHoloSlotIfPresent(poseStack, bufferSource, model, EquipmentSlot.FEET, feet, chest, argbTint, time);
    }

    private static void renderHoloSlotIfPresent(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            IronManArmorModel model,
            EquipmentSlot slot,
            ItemStack stack,
            ItemStack chestRef,
            int argbTint,
            float time
    ) {
        if (!(stack.getItem() instanceof IronManArmorItem armor)) {
            return;
        }
        model.configureForSlot(slot, stack, null, false, chestRef);
        model.applyLiveAnimations(null, stack, slot, time, 0.0F, chestRef);
        ResourceLocation tex = resolveTexture(stack, armor, slot);
        if (tex != null) {
            VertexConsumer vc = bufferSource.getBuffer(RenderType.entityTranslucent(tex));
            model.renderToBuffer(poseStack, vc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, argbTint);
        }
    }

    /**
     * Renders a textured axis-aligned cuboid (used by gantry clamps, glass showcase pods, and entity hulls).
     */
    public static void renderTexturedBox(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ResourceLocation texture,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int argbTint,
            int packedLight,
            boolean translucent
    ) {
        VertexConsumer vc = bufferSource.getBuffer(
                translucent ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture)
        );
        Matrix4f mat = poseStack.last().pose();
        PoseStack.Pose pose = poseStack.last();
        int a = (argbTint >>> 24) & 0xFF;
        int r = (argbTint >>> 16) & 0xFF;
        int g = (argbTint >>> 8) & 0xFF;
        int b = argbTint & 0xFF;

        quad(vc, mat, pose, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0, 0, 1, r, g, b, a, packedLight);
        quad(vc, mat, pose, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0, 0, -1, r, g, b, a, packedLight);
        quad(vc, mat, pose, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1, 0, 0, r, g, b, a, packedLight);
        quad(vc, mat, pose, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1, 0, 0, r, g, b, a, packedLight);
        quad(vc, mat, pose, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0, 1, 0, r, g, b, a, packedLight);
        quad(vc, mat, pose, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0, r, g, b, a, packedLight);
    }

    private static final Matrix3f BEAM_MAT3 = new Matrix3f();
    private static final Quaternionf BEAM_QUAT = new Quaternionf();

    /**
     * Renders an axis-aligned box with world-proportional tiled UVs so tall pillars and long booms
     * never stretch 16×16 metal, brass, or copper pipe textures.
     */
    public static void renderTiledTexturedBox(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ResourceLocation texture,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float uvTileSize,
            int argbTint,
            int packedLight,
            boolean translucent
    ) {
        float ax0 = Math.min(x0, x1);
        float ax1 = Math.max(x0, x1);
        float ay0 = Math.min(y0, y1);
        float ay1 = Math.max(y0, y1);
        float az0 = Math.min(z0, z1);
        float az1 = Math.max(z0, z1);

        float dx = Math.max(0.001F, ax1 - ax0);
        float dy = Math.max(0.001F, ay1 - ay0);
        float dz = Math.max(0.001F, az1 - az0);
        float invTile = 1.0F / Math.max(0.01F, uvTileSize);

        float uX = Math.max(0.125F, dx * invTile);
        float uY = Math.max(0.125F, dy * invTile);
        float uZ = Math.max(0.125F, dz * invTile);

        VertexConsumer vc = bufferSource.getBuffer(
                translucent ? RenderType.entityTranslucent(texture) : RenderType.entityCutoutNoCull(texture)
        );
        Matrix4f mat = poseStack.last().pose();
        PoseStack.Pose pose = poseStack.last();
        int a = (argbTint >>> 24) & 0xFF;
        int r = (argbTint >>> 16) & 0xFF;
        int g = (argbTint >>> 8) & 0xFF;
        int b = argbTint & 0xFF;

        quadUv(vc, mat, pose, ax0, ay0, az1, ax1, ay0, az1, ax1, ay1, az1, ax0, ay1, az1, 0, 0, 1, uX, uY, r, g, b, a, packedLight);
        quadUv(vc, mat, pose, ax1, ay0, az0, ax0, ay0, az0, ax0, ay1, az0, ax1, ay1, az0, 0, 0, -1, uX, uY, r, g, b, a, packedLight);
        quadUv(vc, mat, pose, ax1, ay0, az1, ax1, ay0, az0, ax1, ay1, az0, ax1, ay1, az1, 1, 0, 0, uZ, uY, r, g, b, a, packedLight);
        quadUv(vc, mat, pose, ax0, ay0, az0, ax0, ay0, az1, ax0, ay1, az1, ax0, ay1, az0, -1, 0, 0, uZ, uY, r, g, b, a, packedLight);
        quadUv(vc, mat, pose, ax0, ay1, az1, ax1, ay1, az1, ax1, ay1, az0, ax0, ay1, az0, 0, 1, 0, uX, uZ, r, g, b, a, packedLight);
        quadUv(vc, mat, pose, ax0, ay0, az0, ax1, ay0, az0, ax1, ay0, az1, ax0, ay0, az1, 0, -1, 0, uX, uZ, r, g, b, a, packedLight);
    }

    /**
     * Renders a tiled rectangular structural boom or hydraulic piston directly from 3D point A to point B.
     * Roll is stabilized against world +Y (or +Z for near-vertical beams).
     */
    public static void renderBeamBetween(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            ResourceLocation texture,
            float ax, float ay, float az,
            float bx, float by, float bz,
            float halfThickness,
            float uvTileSize,
            int argbTint,
            int packedLight
    ) {
        float dx = bx - ax;
        float dy = by - ay;
        float dz = bz - az;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.004F) {
            return;
        }
        float invLen = 1.0F / len;
        float fx = dx * invLen;
        float fy = dy * invLen;
        float fz = dz * invLen;

        // Reference up vector avoiding collinearity on vertical masts
        float rx0 = 0.0F;
        float ry0 = 1.0F;
        float rz0 = 0.0F;
        if (Math.abs(fy) > 0.96F) {
            ry0 = 0.0F;
            rz0 = 1.0F;
        }
        // right = normalize(cross(ref, fwd))
        float rx = ry0 * fz - rz0 * fy;
        float ry = rz0 * fx - rx0 * fz;
        float rz = rx0 * fy - ry0 * fx;
        float rLen = (float) Math.sqrt(rx * rx + ry * ry + rz * rz);
        if (rLen < 0.0001F) {
            return;
        }
        rx /= rLen;
        ry /= rLen;
        rz /= rLen;

        // up = cross(fwd, right)
        float ux = fy * rz - fz * ry;
        float uy = fz * rx - fx * rz;
        float uz = fx * ry - fy * rx;

        BEAM_MAT3.set(rx, ry, rz, ux, uy, uz, fx, fy, fz);
        BEAM_QUAT.setFromNormalized(BEAM_MAT3);

        poseStack.pushPose();
        poseStack.translate(ax, ay, az);
        poseStack.mulPose(BEAM_QUAT);
        renderTiledTexturedBox(
                poseStack, bufferSource, texture,
                -halfThickness, -halfThickness, 0.0F,
                halfThickness, halfThickness, len,
                uvTileSize, argbTint, packedLight, false
        );
        poseStack.popPose();
    }

    private static void quad(
            VertexConsumer vc,
            Matrix4f mat,
            PoseStack.Pose pose,
            float ax, float ay, float az,
            float bx, float by, float bz,
            float cx, float cy, float cz,
            float dx, float dy, float dz,
            float nx, float ny, float nz,
            int r, int g, int b, int a,
            int light
    ) {
        quadUv(vc, mat, pose, ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, nx, ny, nz, 1.0F, 1.0F, r, g, b, a, light);
    }

    private static void quadUv(
            VertexConsumer vc,
            Matrix4f mat,
            PoseStack.Pose pose,
            float ax, float ay, float az,
            float bx, float by, float bz,
            float cx, float cy, float cz,
            float dx, float dy, float dz,
            float nx, float ny, float nz,
            float uMax, float vMax,
            int r, int g, int b, int a,
            int light
    ) {
        vc.addVertex(mat, ax, ay, az).setColor(r, g, b, a).setUv(0.0F, vMax)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, bx, by, bz).setColor(r, g, b, a).setUv(uMax, vMax)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, cx, cy, cz).setColor(r, g, b, a).setUv(uMax, 0.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
        vc.addVertex(mat, dx, dy, dz).setColor(r, g, b, a).setUv(0.0F, 0.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    public static void renderHoloRing(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            float radius,
            float y,
            int argbColor,
            float time
    ) {
        VertexConsumer vc = bufferSource.getBuffer(RenderType.lines());
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        int a = (argbColor >>> 24) & 0xFF;
        int r = (argbColor >>> 16) & 0xFF;
        int g = (argbColor >>> 8) & 0xFF;
        int b = argbColor & 0xFF;

        int segments = 16;
        float rot = time * 0.03F;
        for (int i = 0; i < segments; i++) {
            float a0 = rot + (float) (Math.PI * 2.0D * i / segments);
            float a1 = rot + (float) (Math.PI * 2.0D * (i + 1) / segments);
            float x0 = (float) Math.cos(a0) * radius;
            float z0 = (float) Math.sin(a0) * radius;
            float x1 = (float) Math.cos(a1) * radius;
            float z1 = (float) Math.sin(a1) * radius;
            float dx = x1 - x0;
            float dz = z1 - z0;
            float invLen = 1.0F / (float) Math.max(0.0001D, Math.sqrt(dx * dx + dz * dz));
            float nx = dx * invLen;
            float nz = dz * invLen;
            vc.addVertex(mat, x0, y, z0).setColor(r, g, b, a).setNormal(pose, nx, 0.0F, nz);
            vc.addVertex(mat, x1, y, z1).setColor(r, g, b, a).setNormal(pose, nx, 0.0F, nz);
        }
    }

    private static void renderSlotIfPresent(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            IronManArmorModel model,
            EquipmentSlot slot,
            ItemStack stack,
            ItemStack chestRef,
            float time
    ) {
        if (!(stack.getItem() instanceof IronManArmorItem armor)) {
            return;
        }
        model.configureForSlot(slot, stack, null, false, chestRef);
        model.applyLiveAnimations(null, stack, slot, time, 0.0F, chestRef);
        ResourceLocation tex = resolveTexture(stack, armor, slot);
        if (tex != null) {
            VertexConsumer vc = bufferSource.getBuffer(RenderType.armorCutoutNoCull(tex));
            model.renderToBuffer(poseStack, vc, packedLight, OverlayTexture.NO_OVERLAY);
        }

        boolean energized = SuitEnergyHelper.getEnergy(stack) > 0
                && (slot != EquipmentSlot.CHEST || armor.getSuitTier().getStage() < 2 || SuitEnergyHelper.getReactorTier(stack) > 0);
        if (energized) {
            model.configureForSlot(slot, stack, null, true, chestRef);
            model.applyLiveAnimations(null, stack, slot, time, 0.0F, chestRef);
            VertexConsumer glowVc = bufferSource.getBuffer(
                    RenderType.eyes(IronManEmissiveLayer.getGlowTexture(stack, armor))
            );
            model.renderToBuffer(poseStack, glowVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        }
    }

    private static ResourceLocation resolveTexture(ItemStack stack, IronManArmorItem armor, EquipmentSlot slot) {
        ArmorMaterial.Layer layer = armor.getSuitTier().getArmorMaterial().value().layers().getFirst();
        return armor.getArmorTexture(stack, null, slot, layer, false);
    }
}
