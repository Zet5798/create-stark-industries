package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.stark.ironman.IronManMod;
import com.stark.ironman.entity.NanoCannonShellEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Shared emissive plasma billboard renderer for Nanotech ordnance shells (Micro-Cannon,
 * Omega Heavy Cannon, and Zero-Point Stasis singularity bolts).
 */
public class NanoCannonShellRenderer extends EntityRenderer<NanoCannonShellEntity> {
    private static final ResourceLocation TEXTURE = IronManMod.id("textures/entity/nano_cannon_shell.png");

    public NanoCannonShellRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(
            NanoCannonShellEntity entity,
            float entityYaw,
            float partialTicks,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        poseStack.pushPose();
        int kind = entity.getKind();
        float scale = switch (kind) {
            case NanoCannonShellEntity.KIND_MEGA -> 0.55F;
            case NanoCannonShellEntity.KIND_ZERO -> 0.42F;
            default -> 0.24F;
        };
        float u0 = switch (kind) {
            case NanoCannonShellEntity.KIND_MEGA -> 0.25F;
            case NanoCannonShellEntity.KIND_ZERO -> 0.625F;
            default -> 0.0F;
        };
        float u1 = switch (kind) {
            case NanoCannonShellEntity.KIND_MEGA -> 0.625F;
            case NanoCannonShellEntity.KIND_ZERO -> 0.94F;
            default -> 0.25F;
        };

        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(scale, scale, scale);

        VertexConsumer vc = bufferSource.getBuffer(RenderType.eyes(TEXTURE));
        Matrix4f pose = poseStack.last().pose();
        vc.addVertex(pose, -0.5F, -0.5F, 0.0F).setColor(255, 255, 255, 255)
                .setUv(u0, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(pose, 0.5F, -0.5F, 0.0F).setColor(255, 255, 255, 255)
                .setUv(u1, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(pose, 0.5F, 0.5F, 0.0F).setColor(255, 255, 255, 255)
                .setUv(u1, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(pose, -0.5F, 0.5F, 0.0F).setColor(255, 255, 255, 255)
                .setUv(u0, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(NanoCannonShellEntity entity) {
        return TEXTURE;
    }
}
