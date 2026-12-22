package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stark.ironman.IronManMod;
import com.stark.ironman.entity.VeronicaPodEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders the descending Crimson & Gold Veronica orbital drop cage with glowing cyan
 * telemetry strips and reentry thrusters.
 */
public class VeronicaPodRenderer extends EntityRenderer<VeronicaPodEntity> {
    private static final ResourceLocation TEXTURE =
            IronManMod.id("textures/entity/veronica_pod.png");

    public VeronicaPodRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(
            VeronicaPodEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees((entity.tickCount + partialTick) * 10.0F));
        SuitShowcaseRendererHelper.renderTexturedBox(
                poseStack,
                bufferSource,
                TEXTURE,
                -0.58F, 0.0F, -0.58F,
                0.58F, 1.85F, 0.58F,
                0xFFFFFFFF,
                LightTexture.FULL_BRIGHT,
                false
        );
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(VeronicaPodEntity entity) {
        return TEXTURE;
    }
}
