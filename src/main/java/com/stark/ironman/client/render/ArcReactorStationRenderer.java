package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stark.ironman.block.ArcReactorStationBlock;
import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
import com.stark.ironman.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the rotating Arc Reactor assembly core and containment ring inside the
 * {@link ArcReactorStationBlockEntity} central chamber.
 */
public class ArcReactorStationRenderer implements BlockEntityRenderer<ArcReactorStationBlockEntity> {
    private static ItemStack cachedStabilizerRing = ItemStack.EMPTY;

    public ArcReactorStationRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static ItemStack stabilizerRing() {
        if (cachedStabilizerRing.isEmpty()) {
            cachedStabilizerRing = new ItemStack(ModItems.PRECISION_GEAR.get());
        }
        return cachedStabilizerRing;
    }

    @Override
    public void render(
            ArcReactorStationBlockEntity be,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        ItemStack core = be.getInventory().getStackInSlot(ArcReactorStationBlockEntity.SLOT_CORE);
        ItemStack output = be.getInventory().getStackInSlot(ArcReactorStationBlockEntity.SLOT_OUTPUT);
        ItemStack display = !output.isEmpty() ? output : core;
        if (display.isEmpty()) {
            return;
        }

        boolean active = be.getBlockState().getValue(ArcReactorStationBlock.ACTIVE);
        long gameTime = be.getLevel() != null ? be.getLevel().getGameTime() : 0L;
        float time = gameTime + partialTick;
        float speed = active ? 8.0F : 1.5F;

        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();

        // Central floating reactor core
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.62D + Math.sin(time * 0.08D) * 0.03D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * speed));
        poseStack.scale(0.45F, 0.45F, 0.45F);
        itemRenderer.renderStatic(
                display,
                ItemDisplayContext.FIXED,
                active ? LightTexture.FULL_BRIGHT : packedLight,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                bufferSource,
                be.getLevel(),
                0
        );
        poseStack.popPose();

        // Orbiting brass/energy stabilizer ring while assembling
        if (active) {
            poseStack.pushPose();
            poseStack.translate(0.5D, 0.62D, 0.5D);
            poseStack.mulPose(Axis.XP.rotationDegrees(65.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(-time * 10.0F));
            poseStack.scale(0.55F, 0.55F, 0.55F);
            itemRenderer.renderStatic(
                    stabilizerRing(),
                    ItemDisplayContext.FIXED,
                    LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY,
                    poseStack,
                    bufferSource,
                    be.getLevel(),
                    0
            );
            poseStack.popPose();
        }
    }
}
