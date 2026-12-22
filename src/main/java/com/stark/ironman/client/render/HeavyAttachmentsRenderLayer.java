package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stark.ironman.IronManMod;
import com.stark.ironman.client.model.HeavyArmorAttachmentModel;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.heavy.HeavyCombatController;
import com.stark.ironman.suit.heavy.HeavyStateAttachment;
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
 * Permanently renders all workstation-mounted hardware installed on War Machine and Hulkbuster
 * chestplates across solid armor and fullbright emissive passes.
 */
public class HeavyAttachmentsRenderLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    public static final ResourceLocation TEXTURE =
            IronManMod.id("textures/models/armor/heavy_attachments.png");
    public static final ResourceLocation GLOW_TEXTURE =
            IronManMod.id("textures/models/armor/heavy_attachments_glow.png");

    private HeavyArmorAttachmentModel model;

    public HeavyAttachmentsRenderLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    public static HeavyArmorAttachmentModel getOrBakeModel() {
        return new HeavyArmorAttachmentModel(
                Minecraft.getInstance().getEntityModels().bakeLayer(HeavyArmorAttachmentModel.LAYER_LOCATION));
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
        if (entity.isInvisible() || !HeavyCombatController.hasHeavyChestplate(entity)) {
            return;
        }
        if (this.model == null) {
            this.model = getOrBakeModel();
        }
        if (!model.configureForEntity(entity, this.getParentModel(), ageInTicks)) {
            return;
        }

        VertexConsumer solidVc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        model.renderToBuffer(poseStack, solidVc, packedLight, OverlayTexture.NO_OVERLAY, -1);

        HeavyStateAttachment heavyState = entity.getData(ModAttachments.HEAVY_STATE);
        int glowTint = -1;
        if (heavyState.getMinigunSpinTicks() > 0) {
            // Cherry-hot minigun barrel heat tint visible to nearby bystanders while firing
            glowTint = heavyState.getMinigunSpinTicks() > 6 ? 0xFFFF9840 : 0xFFFF5E20;
        } else if (heavyState.getJackhammerAnimTicks() > 0 || heavyState.getStompAnimTicks() > 0) {
            glowTint = 0xFFFFB84C;
        }
        VertexConsumer glowVc = bufferSource.getBuffer(RenderType.eyes(GLOW_TEXTURE));
        model.renderToBuffer(poseStack, glowVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glowTint);
    }
}
