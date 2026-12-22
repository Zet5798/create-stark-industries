package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.stark.ironman.IronManMod;
import com.stark.ironman.entity.NanoHookEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Renders the Mark L grappling hook head and live cyan tether cable back to its owner's wrist.
 */
public class NanoHookRenderer extends EntityRenderer<NanoHookEntity> {
    private static final ResourceLocation TEXTURE = IronManMod.id("textures/entity/nano_hook.png");

    public NanoHookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(
            NanoHookEntity entity,
            float entityYaw,
            float partialTicks,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        poseStack.pushPose();
        Vec3 vel = entity.getDeltaMovement();
        float yaw = (float) (Mth.atan2(vel.x, vel.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (Mth.atan2(vel.y, vel.horizontalDistance()) * Mth.RAD_TO_DEG);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
        poseStack.scale(0.18F, 0.18F, 0.24F);

        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose entry = poseStack.last();
        Matrix4f pose = entry.pose();
        // Crossed axial blades along Z so the grapple head remains visible edge-on
        addHorizontalAxialQuad(vc, entry, pose, -1, 1, -1, 1);
        addVerticalAxialQuad(vc, entry, pose, -1, 1, -1, 1);
        poseStack.popPose();

        // Draw glowing cyan energy cable from owner gauntlet to grapple head
        Entity owner = entity.getOwner();
        if (owner instanceof LivingEntity living) {
            Vec3 ownerHand = living.getPosition(partialTicks).add(0.0D, living.getBbHeight() * 0.62D, 0.0D);
            Vec3 hookPos = entity.getPosition(partialTicks);
            Vec3 delta = ownerHand.subtract(hookPos);

            VertexConsumer lineVc = bufferSource.getBuffer(RenderType.lines());
            PoseStack.Pose linePose = poseStack.last();
            Matrix4f mat = linePose.pose();
            float len = (float) Math.max(0.01D, delta.length());
            float nx = (float) (delta.x / len);
            float ny = (float) (delta.y / len);
            float nz = (float) (delta.z / len);
            lineVc.addVertex(mat, 0.0F, 0.0F, 0.0F).setColor(0.32F, 0.94F, 1.0F, 1.0F).setNormal(linePose, nx, ny, nz);
            lineVc.addVertex(mat, (float) delta.x, (float) delta.y, (float) delta.z)
                    .setColor(0.92F, 0.28F, 0.35F, 1.0F).setNormal(linePose, nx, ny, nz);
        }

        super.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
    }

    private static void addHorizontalAxialQuad(VertexConsumer vc, PoseStack.Pose entry, Matrix4f pose, float x1, float x2, float z1, float z2) {
        vc.addVertex(pose, x1, 0.0F, z1).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 0, 1, 0);
        vc.addVertex(pose, x2, 0.0F, z1).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 0, 1, 0);
        vc.addVertex(pose, x2, 0.0F, z2).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 0, 1, 0);
        vc.addVertex(pose, x1, 0.0F, z2).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 0, 1, 0);
    }

    private static void addVerticalAxialQuad(VertexConsumer vc, PoseStack.Pose entry, Matrix4f pose, float y1, float y2, float z1, float z2) {
        vc.addVertex(pose, 0.0F, y1, z1).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 1, 0, 0);
        vc.addVertex(pose, 0.0F, y2, z1).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 1, 0, 0);
        vc.addVertex(pose, 0.0F, y2, z2).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 1, 0, 0);
        vc.addVertex(pose, 0.0F, y1, z2).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 1, 0, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(NanoHookEntity entity) {
        return TEXTURE;
    }
}
