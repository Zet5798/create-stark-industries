package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.stark.ironman.IronManMod;
import com.stark.ironman.entity.RepulsorBlastEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Fullbright multi-layer spinning plasma bolt renderer for {@link RepulsorBlastEntity}.
 */
public class RepulsorBlastRenderer extends EntityRenderer<RepulsorBlastEntity> {
    private static final ResourceLocation PLASMA_TEXTURE = IronManMod.id("textures/entity/repulsor_blast.png");

    public RepulsorBlastRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(
            RepulsorBlastEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        poseStack.pushPose();
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        float spin = (entity.tickCount + partialTick) * 28.0F;
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin));

        VertexConsumer vc = bufferSource.getBuffer(RenderType.eyes(PLASMA_TEXTURE));
        Matrix4f mat = poseStack.last().pose();

        // Outer cyan aura quad
        drawQuad(vc, mat, 0.30F, 56, 215, 255, 200);
        // Counter-spinning inner white-hot flare quad
        poseStack.mulPose(Axis.ZP.rotationDegrees(-spin * 2.0F));
        poseStack.translate(0.0F, 0.0F, 0.015F);
        drawQuad(vc, poseStack.last().pose(), 0.16F, 240, 254, 255, 255);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    private static void drawQuad(VertexConsumer vc, Matrix4f mat, float r, int red, int green, int blue, int alpha) {
        vc.addVertex(mat, -r, -r, 0).setColor(red, green, blue, alpha).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(mat, r, -r, 0).setColor(red, green, blue, alpha).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(mat, r, r, 0).setColor(red, green, blue, alpha).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
        vc.addVertex(mat, -r, r, 0).setColor(red, green, blue, alpha).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(RepulsorBlastEntity entity) {
        return PLASMA_TEXTURE;
    }
}
