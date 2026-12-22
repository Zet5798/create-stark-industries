package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.stark.ironman.IronManMod;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Custom item renderer for Tony's Wrench that draws the red-and-gold Stark chassis alongside a
 * fullbright, smoothly rotating miniature Arc Reactor core embedded inside the wrench head.
 */
public class TonysWrenchRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ModelResourceLocation CORE_MODEL_LOCATION =
            ModelResourceLocation.standalone(IronManMod.id("item/tonys_wrench/core"));
    public static final ModelResourceLocation BODY_FALLBACK_LOCATION =
            ModelResourceLocation.standalone(IronManMod.id("item/tonys_wrench/body"));

    private static final float CORE_PIVOT_X = 9.0F / 16.0F;
    private static final float CORE_PIVOT_Y = 7.5F / 16.0F;
    private static final float CORE_PIVOT_Z = 8.0F / 16.0F;

    public TonysWrenchRenderer() {
        super(null, null);
    }

    @Override
    public void renderByItem(
            ItemStack stack,
            ItemDisplayContext displayContext,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        Minecraft mc = Minecraft.getInstance();
        ItemRenderer itemRenderer = mc.getItemRenderer();

        BakedModel itemModel = itemRenderer.getModel(stack, null, null, 0);
        BakedModel bodyModel = itemModel instanceof TonysWrenchBakedModel custom
                ? custom.getOriginalModel()
                : mc.getModelManager().getModel(BODY_FALLBACK_LOCATION);
        BakedModel coreModel = mc.getModelManager().getModel(CORE_MODEL_LOCATION);

        // 1. Static Red & Gold wrench frame (shaded naturally by environment light)
        renderBakedModel(itemRenderer, bodyModel, stack, poseStack, bufferSource, packedLight, packedOverlay);

        // 2. Spinning glowing Cyan Arc Reactor core inside the housing ("Proof Tony Stark has a heart")
        poseStack.pushPose();
        poseStack.translate(CORE_PIVOT_X, CORE_PIVOT_Y, CORE_PIVOT_Z);
        float angleDeg = ((Util.getMillis() % 6000L) / 6000.0F) * 360.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(angleDeg));
        poseStack.translate(-CORE_PIVOT_X, -CORE_PIVOT_Y, -CORE_PIVOT_Z);
        renderBakedModel(itemRenderer, coreModel, stack, poseStack, bufferSource, LightTexture.FULL_BRIGHT, packedOverlay);
        poseStack.popPose();
    }

    private static final RandomSource RENDER_RANDOM = RandomSource.create();

    private static void renderBakedModel(
            ItemRenderer itemRenderer,
            BakedModel model,
            ItemStack stack,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int light,
            int overlay
    ) {
        RandomSource random = RENDER_RANDOM;
        for (BakedModel passModel : model.getRenderPasses(stack, true)) {
            for (RenderType renderType : passModel.getRenderTypes(stack, true)) {
                VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(
                        bufferSource, renderType, true, stack.hasFoil()
                );
                for (Direction dir : Direction.values()) {
                    random.setSeed(42L);
                    itemRenderer.renderQuadList(
                            poseStack,
                            consumer,
                            passModel.getQuads(null, dir, random, ModelData.EMPTY, renderType),
                            stack,
                            light,
                            overlay
                    );
                }
                random.setSeed(42L);
                itemRenderer.renderQuadList(
                        poseStack,
                        consumer,
                        passModel.getQuads(null, null, random, ModelData.EMPTY, renderType),
                        stack,
                        light,
                        overlay
                );
            }
        }
    }
}
