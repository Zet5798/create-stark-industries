package com.stark.ironman.client;

import com.stark.ironman.registry.ModAttachments;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * Configures third-person arm pose for arm-morphing Combat Mode attachments (Mega Cannon,
 * Zero-Point Stasis Emitter, Cannon Arm, Hook Launcher, Arc Taser, Restraint Claws) so
 * the transformed forearm aims straight forward when firing and rests cleanly otherwise.
 */
public final class ManifestedArmMorphClientExtensions implements IClientItemExtensions {
    public static final ManifestedArmMorphClientExtensions INSTANCE = new ManifestedArmMorphClientExtensions();

    private ManifestedArmMorphClientExtensions() {
    }

    @Override
    public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack itemStack) {
        if (hand == InteractionHand.MAIN_HAND && entity != null) {
            var nano = entity.getData(ModAttachments.NANO_STATE);
            var heavy = entity.getData(ModAttachments.HEAVY_STATE);
            boolean recentlyFired = nano.getCannonFlashTicks() > 0
                    || nano.getMegaCannonTicks() > 0
                    || heavy.getJackhammerAnimTicks() > 0
                    || entity.isUsingItem();
            if (recentlyFired) {
                return HumanoidModel.ArmPose.BOW_AND_ARROW;
            }
        }
        return HumanoidModel.ArmPose.EMPTY;
    }
}
