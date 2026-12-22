package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stark.ironman.IronManMod;
import com.stark.ironman.client.model.NanoArmorAttachmentModel;
import com.stark.ironman.suit.nano.NanoCombatController;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Renders Mark L Nanotech exclusive 3D attachments across three clean passes:
 * metallic armor shell, fullbright emissives, and translucent clear support rods / hex hard-light shields.
 */
public class NanoAttachmentsRenderLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public static final ResourceLocation TEXTURE =
            IronManMod.id("textures/models/armor/nano_attachments.png");
    public static final ResourceLocation GLOW_TEXTURE =
            IronManMod.id("textures/models/armor/nano_attachments_glow.png");
    public static final ResourceLocation TRANSLUCENT_TEXTURE =
            IronManMod.id("textures/models/armor/nano_attachments_translucent.png");

    private NanoArmorAttachmentModel model;

    public NanoAttachmentsRenderLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    public static NanoArmorAttachmentModel getOrBakeModel() {
        return new NanoArmorAttachmentModel(
                Minecraft.getInstance().getEntityModels().bakeLayer(NanoArmorAttachmentModel.LAYER_LOCATION));
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (entity.isInvisible() || !NanoCombatController.hasNanotechChestplate(entity)) {
            return;
        }
        if (this.model == null) {
            this.model = getOrBakeModel();
        }

        // 1. Opaque armor & frame pass
        model.configureForEntity(entity, this.getParentModel(), ageInTicks, NanoArmorAttachmentModel.Pass.OPAQUE);
        VertexConsumer solidVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        model.renderToBuffer(poseStack, solidVc, packedLight, OverlayTexture.NO_OVERLAY, -1);

        // 2. Fullbright emissive slit & panel core pass
        model.configureForEntity(entity, this.getParentModel(), ageInTicks, NanoArmorAttachmentModel.Pass.GLOW);
        VertexConsumer glowVc = bufferSource.getBuffer(RenderType.eyes(GLOW_TEXTURE));
        model.renderToBuffer(poseStack, glowVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);

        // 3. Translucent pass: clear back support rods, blue sentry energy aura & Aegis Hex Shield
        model.configureForEntity(entity, this.getParentModel(), ageInTicks, NanoArmorAttachmentModel.Pass.TRANSLUCENT);
        VertexConsumer transVc = bufferSource.getBuffer(RenderType.entityTranslucent(TRANSLUCENT_TEXTURE));
        model.renderToBuffer(poseStack, transVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
    }
}
