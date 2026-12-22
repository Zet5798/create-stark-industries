package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stark.ironman.IronManMod;
import com.stark.ironman.client.model.IronManArmorModel;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import com.stark.ironman.suit.SuitStateAttachment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the fullbright emissive layer (Arc Reactor core, helmet eyes, palm repulsors,
 * and animated thruster flame plumes) over any living entity wearing powered Iron Man armor.
 */
public class IronManEmissiveLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };
    private static final ResourceLocation WAR_MACHINE_GLOW =
            IronManMod.id("textures/models/armor/ironman_war_machine_glow.png");
    private static final ResourceLocation STEALTH_GLOW =
            IronManMod.id("textures/models/armor/ironman_stealth_glow.png");
    private static final ResourceLocation HEARTBREAKER_GLOW =
            IronManMod.id("textures/models/armor/ironman_heartbreaker_glow.png");
    private static final ResourceLocation HULKBUSTER_GLOW =
            IronManMod.id("textures/models/armor/ironman_hulkbuster_glow.png");

    public IronManEmissiveLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    public static ResourceLocation getGlowTexture(ItemStack stack, IronManArmorItem armorItem) {
        if (armorItem.getSuitTier().supportsColorPresets()) {
            SuitColorPreset preset = SuitCustomizationHelper.getColorPreset(stack);
            if (preset == SuitColorPreset.WAR_MACHINE) {
                return WAR_MACHINE_GLOW;
            }
            if (preset == SuitColorPreset.STEALTH) {
                return STEALTH_GLOW;
            }
            if (preset == SuitColorPreset.HEARTBREAKER) {
                return HEARTBREAKER_GLOW;
            }
            if (preset == SuitColorPreset.HULKBUSTER) {
                return HULKBUSTER_GLOW;
            }
        }
        return armorItem.getSuitTier().getArmorGlowTexture();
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
        IronManArmorModel armorModel = IronManArmorClientExtensions.INSTANCE.getOrCreateModel();
        M parentModel = this.getParentModel();
        SuitStateAttachment playerState = entity instanceof Player player
                ? player.getData(ModAttachments.SUIT_STATE)
                : null;
        int deployTicks = playerState != null ? playerState.getSuitDeployTicks() : 0;
        float deployProgress = deployTicks > 0
                ? Mth.clamp(1.0F - (deployTicks - partialTick) / (float) SuitStateAttachment.SUIT_DEPLOY_DURATION, 0.0F, 1.0F)
                : -1.0F;
        boolean frostedMarkII = entity.getTicksFrozen() > 20;

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!(stack.getItem() instanceof IronManArmorItem armorItem)) {
                continue;
            }
            boolean hasPower = SuitEnergyHelper.getEnergy(stack) > 0
                    && (slot != EquipmentSlot.CHEST || armorItem.getSuitTier().getStage() < 2 || SuitEnergyHelper.getReactorTier(stack) > 0);
            float slotSweep = deployProgress >= 0.0F ? computeDeploySlotWave(slot, deployProgress) : 0.0F;
            boolean needsFrostOverlay = frostedMarkII && armorItem.getSuitTier() == IronManSuitTier.MARK_II;

            if (!hasPower && slotSweep <= 0.05F && !needsFrostOverlay) {
                continue;
            }

            copyPose(parentModel, armorModel);
            armorModel.configureForSlot(slot, stack, entity, true);
            armorModel.applyLiveAnimations(entity, stack, slot, ageInTicks, partialTick);

            if (hasPower) {
                VertexConsumer vertexConsumer = bufferSource.getBuffer(RenderType.eyes(getGlowTexture(stack, armorItem)));
                armorModel.renderToBuffer(
                        poseStack,
                        vertexConsumer,
                        LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY
                );
            }

            if (needsFrostOverlay) {
                float frostAlpha = Mth.clamp((entity.getTicksFrozen() - 20) / 80.0F, 0.15F, 0.55F);
                int frostTint = (Math.round(frostAlpha * 255.0F) << 24) | 0x00CDEEFF;
                ResourceLocation armorTex = armorItem.getArmorTexture(
                        stack, entity, slot, armorItem.getSuitTier().getArmorMaterial().value().layers().getFirst(), false);
                if (armorTex == null) {
                    armorTex = armorItem.getSuitTier().getArmorModelTexture();
                }
                VertexConsumer frostVc = bufferSource.getBuffer(RenderType.entityTranslucent(armorTex));
                poseStack.pushPose();
                poseStack.scale(1.008F, 1.008F, 1.008F);
                armorModel.renderToBuffer(poseStack, frostVc, packedLight, OverlayTexture.NO_OVERLAY, frostTint);
                poseStack.popPose();
            }

            if (slotSweep > 0.05F) {
                int sweepAlpha = Mth.clamp(Math.round(slotSweep * 210.0F), 16, 220);
                int sweepRgb = switch (armorItem.getSuitTier()) {
                    case HULKBUSTER -> 0x00FFAA33;
                    case MARK_V -> 0x00FF7A7A;
                    case WAR_MACHINE -> 0x00FF5555;
                    default -> 0x0060F8FF;
                };
                int sweepColor = (sweepAlpha << 24) | sweepRgb;
                VertexConsumer sweepVc = bufferSource.getBuffer(RenderType.entityTranslucent(getGlowTexture(stack, armorItem)));
                poseStack.pushPose();
                float expand = 1.028F + 0.015F * slotSweep;
                poseStack.translate(0.0D, 0.75D * (1.0F - expand), 0.0D);
                poseStack.scale(expand, expand, expand);
                armorModel.renderToBuffer(poseStack, sweepVc, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, sweepColor);
                poseStack.popPose();
            }
        }
    }

    private static float computeDeploySlotWave(EquipmentSlot slot, float progress) {
        float center = switch (slot) {
            case HEAD -> 0.18F;
            case CHEST -> 0.42F;
            case LEGS -> 0.66F;
            case FEET -> 0.88F;
            default -> 0.50F;
        };
        float dist = Math.abs(progress - center);
        return Mth.clamp(1.0F - dist / 0.28F, 0.0F, 1.0F);
    }

    private static <T extends LivingEntity> void copyPose(HumanoidModel<T> source, IronManArmorModel target) {
        target.attackTime = source.attackTime;
        target.riding = source.riding;
        target.young = source.young;
        target.crouching = source.crouching;
        target.swimAmount = source.swimAmount;
        target.leftArmPose = source.leftArmPose;
        target.rightArmPose = source.rightArmPose;
        target.head.copyFrom(source.head);
        target.hat.copyFrom(source.hat);
        target.body.copyFrom(source.body);
        target.rightArm.copyFrom(source.rightArm);
        target.leftArm.copyFrom(source.leftArm);
        target.rightLeg.copyFrom(source.rightLeg);
        target.leftLeg.copyFrom(source.leftLeg);
    }
}
