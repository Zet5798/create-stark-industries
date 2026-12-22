package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stark.ironman.IronManMod;
import com.stark.ironman.entity.HousePartySentryEntity;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Renders autonomous House Party Protocol hovering Iron Man suits using the shared
 * {@link SuitShowcaseRendererHelper} 3D armor pipeline.
 */
public class HousePartySentryRenderer extends EntityRenderer<HousePartySentryEntity> {
    private static final ResourceLocation FALLBACK_TEX =
            IronManMod.id("textures/entity/veronica_pod.png");

    public HousePartySentryRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(
            HousePartySentryEntity entity,
            float entityYaw,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight
    ) {
        ItemStack head = entity.getDisplayPiece(EquipmentSlot.HEAD);
        ItemStack chest = entity.getDisplayPiece(EquipmentSlot.CHEST);
        ItemStack legs = entity.getDisplayPiece(EquipmentSlot.LEGS);
        ItemStack feet = entity.getDisplayPiece(EquipmentSlot.FEET);
        if (chest.isEmpty()) {
            return;
        }

        boolean hulkbuster = chest.getItem() instanceof IronManArmorItem armor
                && armor.getSuitTier() == IronManSuitTier.HULKBUSTER;
        float time = entity.tickCount + partialTick;
        float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        float bob = Mth.sin(time * 0.14F) * 0.08F;

        poseStack.pushPose();
        poseStack.translate(0.0D, 1.501D + bob, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(10.0F));
        float scale = hulkbuster ? 1.25F : 0.94F;
        poseStack.scale(-scale, -scale, scale);

        SuitShowcaseRendererHelper.renderStandaloneArmorSet(
                poseStack, bufferSource, packedLight, head, chest, legs, feet, time
        );
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(HousePartySentryEntity entity) {
        return FALLBACK_TEX;
    }
}
