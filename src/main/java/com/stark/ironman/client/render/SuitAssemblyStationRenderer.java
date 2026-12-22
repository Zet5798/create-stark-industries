package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.suit.SuitAssemblyRecipes.AssemblyRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * Displays completed armor outputs or translucent 3D holographic recipe previews
 * hovering and rotating above the Suit Assembly Station pedestal.
 */
public class SuitAssemblyStationRenderer implements BlockEntityRenderer<SuitAssemblyStationBlockEntity> {
    private static final java.util.Map<net.minecraft.world.item.Item, ItemStack> PREVIEW_CACHE =
            new java.util.IdentityHashMap<>();

    public SuitAssemblyStationRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(
            SuitAssemblyStationBlockEntity be,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float time = gameTime + partialTick;

        ItemStack output = be.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT);
        if (!output.isEmpty()) {
            if (output.getItem() instanceof IronManArmorItem armor) {
                renderPieceOnPedestal(poseStack, bufferSource, packedLight, output, armor.getEquipmentSlot(), false, 0, time);
                poseStack.pushPose();
                poseStack.translate(0.5D, 0.0D, 0.5D);
                SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.36F, 0.96F, 0xCC4ADE80, time);
                poseStack.popPose();
            } else {
                renderFlatItem(poseStack, bufferSource, packedLight, be, output, time);
            }
            return;
        }

        Optional<AssemblyRecipe> matchOpt = be.findMatchingRecipe();
        if (matchOpt.isPresent()) {
            AssemblyRecipe recipe = matchOpt.get();
            ItemStack bp = be.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT);
            int cost = recipe.effectiveEnergyCost(bp);
            float risk = recipe.effectiveFailureChance(bp);
            int holoColor = be.getEnergyStorage().getEnergyStored() < cost
                    ? 0xAAFF4C4C
                    : (risk > 0.0F ? 0xAAFBBF24 : 0xAA38E8FF);

            net.minecraft.world.item.Item outItem = recipe.output().get();
            ItemStack preview = PREVIEW_CACHE.computeIfAbsent(outItem, net.minecraft.world.item.Item::getDefaultInstance);
            if (preview.getItem() instanceof IronManArmorItem armor) {
                renderPieceOnPedestal(poseStack, bufferSource, packedLight, preview, armor.getEquipmentSlot(), true, holoColor, time);
                poseStack.pushPose();
                poseStack.translate(0.5D, 0.0D, 0.5D);
                SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.36F, 0.96F, holoColor, time);
                poseStack.popPose();
            }
            return;
        }

        ItemStack base = be.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE);
        if (base.getItem() instanceof IronManArmorItem armor) {
            renderPieceOnPedestal(poseStack, bufferSource, packedLight, base, armor.getEquipmentSlot(), true, 0x774CE8FF, time);
            poseStack.pushPose();
            poseStack.translate(0.5D, 0.0D, 0.5D);
            SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.32F, 0.96F, 0x664CE8FF, time);
            poseStack.popPose();
        }
    }

    private static void renderPieceOnPedestal(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            ItemStack stack,
            EquipmentSlot slot,
            boolean hologram,
            int holoTint,
            float time
    ) {
        float scale = 0.52F;
        double slotCenterY = SuitShowcaseRendererHelper.getSlotCenterY(slot);

        poseStack.pushPose();
        poseStack.translate(0.5D, 1.18D + Math.sin(time * 0.06D) * 0.025D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 1.6F));
        poseStack.scale(-scale, -scale, scale);
        poseStack.translate(0.0D, -slotCenterY, 0.0D);

        if (hologram) {
            SuitShowcaseRendererHelper.renderHologramArmorPiece(poseStack, bufferSource, stack, holoTint, time);
        } else {
            SuitShowcaseRendererHelper.renderStandaloneArmorPiece(poseStack, bufferSource, packedLight, stack, time);
        }
        poseStack.popPose();
    }

    private static void renderFlatItem(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            SuitAssemblyStationBlockEntity be,
            ItemStack display,
            float time
    ) {
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.78D + Math.sin(time * 0.06D) * 0.025D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 1.6F));
        poseStack.scale(0.55F, 0.55F, 0.55F);

        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        itemRenderer.renderStatic(
                display,
                ItemDisplayContext.FIXED,
                packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                bufferSource,
                be.getLevel(),
                0
        );
        poseStack.popPose();
    }
}
