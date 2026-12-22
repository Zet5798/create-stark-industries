package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.stark.ironman.IronManMod;
import com.stark.ironman.entity.HeavyMicroMissileEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Oriented warhead renderer for War Machine & Hulkbuster micro-missiles.
 */
public class HeavyMicroMissileRenderer extends EntityRenderer<HeavyMicroMissileEntity> {
    private static final ResourceLocation TEXTURE = IronManMod.id("textures/entity/heavy_micro_missile.png");

    public HeavyMicroMissileRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(
            HeavyMicroMissileEntity entity,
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
        float s = entity.getKind() == HeavyMicroMissileEntity.KIND_HULKBUSTER ? 0.24F : 0.16F;
        poseStack.scale(s, s, s * 1.6F);

        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose entry = poseStack.last();
        Matrix4f pose = entry.pose();
        // Crossed axial fins extending along Z so the warhead stays visible from any viewing angle
        emitAxialQuadX(vc, entry, pose, -1.0F, 1.0F, -1.0F, 1.0F);
        emitAxialQuadY(vc, entry, pose, -1.0F, 1.0F, -1.0F, 1.0F);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
    }

    private static void emitAxialQuadX(VertexConsumer vc, PoseStack.Pose entry, Matrix4f pose, float x0, float x1, float z0, float z1) {
        vc.addVertex(pose, x0, 0.0F, z0).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 0, 1, 0);
        vc.addVertex(pose, x1, 0.0F, z0).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 0, 1, 0);
        vc.addVertex(pose, x1, 0.0F, z1).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 0, 1, 0);
        vc.addVertex(pose, x0, 0.0F, z1).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 0, 1, 0);
    }

    private static void emitAxialQuadY(VertexConsumer vc, PoseStack.Pose entry, Matrix4f pose, float y0, float y1, float z0, float z1) {
        vc.addVertex(pose, 0.0F, y0, z0).setColor(255, 255, 255, 255).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 1, 0, 0);
        vc.addVertex(pose, 0.0F, y1, z0).setColor(255, 255, 255, 255).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 1, 0, 0);
        vc.addVertex(pose, 0.0F, y1, z1).setColor(255, 255, 255, 255).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 1, 0, 0);
        vc.addVertex(pose, 0.0F, y0, z1).setColor(255, 255, 255, 255).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(entry, 1, 0, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(HeavyMicroMissileEntity entity) {
        return TEXTURE;
    }
}
