package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stark.ironman.block.entity.ArmorStationBlockEntity;
import com.stark.ironman.item.armor.IronManArmorItem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;

/**
 * Displays the 3D armor piece currently placed inside the {@link ArmorStationBlockEntity}
 * suspended and rotating between the workbench gantry arms.
 */
public class ArmorStationRenderer implements BlockEntityRenderer<ArmorStationBlockEntity> {
    public ArmorStationRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(
            ArmorStationBlockEntity be,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        ItemStack armorStack = be.getInventory().getStackInSlot(ArmorStationBlockEntity.SLOT_ARMOR);
        if (!(armorStack.getItem() instanceof IronManArmorItem armor)) {
            return;
        }

        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float time = gameTime + partialTick;
        float scale = 0.50F;
        double slotCenterY = SuitShowcaseRendererHelper.getSlotCenterY(armor.getEquipmentSlot());

        poseStack.pushPose();
        poseStack.translate(0.5D, 1.16D + Math.sin(time * 0.06D) * 0.025D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 1.8F));
        poseStack.scale(-scale, -scale, scale);
        poseStack.translate(0.0D, -slotCenterY, 0.0D);

        SuitShowcaseRendererHelper.renderStandaloneArmorPiece(
                poseStack, bufferSource, packedLight, armorStack, time
        );
        poseStack.popPose();

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);
        SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.34F, 0.94F, 0x8838E8FF, time);
        poseStack.popPose();
    }
}
