package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

/**
 * Wraps the static red-and-gold wrench body model while flagging {@link #isCustomRenderer()} so
 * Minecraft routes rendering through {@link TonysWrenchRenderer} for the spinning Arc Reactor core.
 */
public class TonysWrenchBakedModel extends BakedModelWrapper<BakedModel> {
    public TonysWrenchBakedModel(BakedModel originalModel) {
        super(originalModel);
    }

    @Override
    public boolean isCustomRenderer() {
        return true;
    }

    @Override
    public BakedModel applyTransform(ItemDisplayContext cameraTransformType, PoseStack poseStack, boolean applyLeftHandTransform) {
        super.applyTransform(cameraTransformType, poseStack, applyLeftHandTransform);
        return this;
    }

    public BakedModel getOriginalModel() {
        return this.originalModel;
    }
}
