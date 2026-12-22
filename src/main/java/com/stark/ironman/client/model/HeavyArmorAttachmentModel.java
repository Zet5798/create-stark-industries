package com.stark.ironman.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stark.ironman.IronManMod;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.heavy.HeavyAttachmentsComponent;
import com.stark.ironman.suit.heavy.HeavyCombatController;
import com.stark.ironman.suit.heavy.HeavyStateAttachment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

import java.util.Optional;

/**
 * Permanently mounted 3D attachments for War Machine (articulated back/shoulder Rotary Minigun,
 * Twin Shoulder Missile Pods, Sonic Cannon, Forearm Tasers) and Hulkbuster (Hydraulic Jackhammer
 * Piston Arm, Dorsal Carapace Rocket Racks, Seismic Foot Smash Boot Pistons).
 */
public class HeavyArmorAttachmentModel extends Model {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(IronManMod.id("heavy_attachments"), "main");

    private final ModelPart backRoot;
    private final ModelPart rightArmRoot;
    private final ModelPart leftArmRoot;
    private final ModelPart rightLegRoot;
    private final ModelPart leftLegRoot;

    // War Machine permanent hardware
    private final ModelPart wmMinigunMount;
    private final ModelPart wmMinigunHead;
    private final ModelPart wmMinigunBarrels;
    private final ModelPart wmMissilePods;
    private final ModelPart wmPodRight;
    private final ModelPart wmPodLeft;
    private final ModelPart wmSonicCannon;
    private final ModelPart wmTaserRight;
    private final ModelPart wmTaserLeft;

    // Hulkbuster permanent hardware
    private final ModelPart hbJackhammerArm;
    private final ModelPart hbPistonHead;
    private final ModelPart hbMissilePods;
    private final ModelPart hbPodRight;
    private final ModelPart hbPodLeft;
    private final ModelPart hbStompRight;
    private final ModelPart hbStompRightPiston;
    private final ModelPart hbStompLeft;
    private final ModelPart hbStompLeftPiston;

    public HeavyArmorAttachmentModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.backRoot = root.getChild("back_root");
        this.rightArmRoot = root.getChild("right_arm_root");
        this.leftArmRoot = root.getChild("left_arm_root");
        this.rightLegRoot = root.getChild("right_leg_root");
        this.leftLegRoot = root.getChild("left_leg_root");

        this.wmMinigunMount = backRoot.getChild("wm_minigun_mount");
        this.wmMinigunHead = wmMinigunMount.getChild("wm_minigun_head");
        this.wmMinigunBarrels = wmMinigunHead.getChild("wm_minigun_barrels");
        this.wmMissilePods = backRoot.getChild("wm_missile_pods");
        this.wmPodRight = wmMissilePods.getChild("wm_pod_right");
        this.wmPodLeft = wmMissilePods.getChild("wm_pod_left");
        this.wmSonicCannon = backRoot.getChild("wm_sonic_cannon");
        this.wmTaserRight = rightArmRoot.getChild("wm_taser_right");
        this.wmTaserLeft = leftArmRoot.getChild("wm_taser_left");

        this.hbJackhammerArm = rightArmRoot.getChild("hb_jackhammer_arm");
        this.hbPistonHead = hbJackhammerArm.getChild("hb_piston_head");
        this.hbMissilePods = backRoot.getChild("hb_missile_pods");
        this.hbPodRight = hbMissilePods.getChild("hb_pod_right");
        this.hbPodLeft = hbMissilePods.getChild("hb_pod_left");
        this.hbStompRight = rightLegRoot.getChild("hb_stomp_right");
        this.hbStompRightPiston = hbStompRight.getChild("hb_stomp_r_piston");
        this.hbStompLeft = leftLegRoot.getChild("hb_stomp_left");
        this.hbStompLeftPiston = hbStompLeft.getChild("hb_stomp_l_piston");
    }

    public static LayerDefinition createLayerDefinition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition backRoot = root.addOrReplaceChild("back_root", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition rightArmRoot = root.addOrReplaceChild("right_arm_root", CubeListBuilder.create(),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition leftArmRoot = root.addOrReplaceChild("left_arm_root", CubeListBuilder.create(),
                PartPose.offset(5.0F, 2.0F, 0.0F));
        PartDefinition rightLegRoot = root.addOrReplaceChild("right_leg_root", CubeListBuilder.create(),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        PartDefinition leftLegRoot = root.addOrReplaceChild("left_leg_root", CubeListBuilder.create(),
                PartPose.offset(1.9F, 12.0F, 0.0F));

        // 1. WAR MACHINE: Articulated Back-Mounted Rotary Shoulder Minigun (cleared above & behind right shoulder pauldron)
        PartDefinition minigunMount = backRoot.addOrReplaceChild("wm_minigun_mount",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.2F, 0.2F, 3.6F, 4.0F, 8.0F, 3.0F)
                        .texOffs(16, 0).addBox(-6.0F, -4.8F, 2.0F, 2.0F, 5.0F, 4.0F),
                PartPose.ZERO);
        PartDefinition minigunHead = minigunMount.addOrReplaceChild("wm_minigun_head",
                CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-2.0F, -2.0F, -3.5F, 4.0F, 4.0F, 6.0F),
                PartPose.offset(-5.6F, -5.6F, 0.6F));
        minigunHead.addOrReplaceChild("wm_minigun_barrels",
                CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-1.0F, -1.0F, -12.0F, 2.0F, 2.0F, 9.0F)
                        .texOffs(80, 0).addBox(-1.4F, -1.6F, -12.5F, 1.0F, 1.0F, 9.0F)
                        .texOffs(80, 0).addBox(0.4F, -1.6F, -12.5F, 1.0F, 1.0F, 9.0F)
                        .texOffs(80, 0).addBox(-1.4F, 0.6F, -12.5F, 1.0F, 1.0F, 9.0F)
                        .texOffs(80, 0).addBox(0.4F, 0.6F, -12.5F, 1.0F, 1.0F, 9.0F)
                        .texOffs(102, 0).addBox(-1.5F, -1.5F, -13.2F, 3.0F, 3.0F, 2.0F),
                PartPose.ZERO);

        // 2. WAR MACHINE: Twin Dorsal Micro-Missile Pods (tilted steeply upward so ports fire cleanly overhead)
        PartDefinition wmPods = backRoot.addOrReplaceChild("wm_missile_pods", CubeListBuilder.create(), PartPose.ZERO);
        wmPods.addOrReplaceChild("wm_pod_right",
                CubeListBuilder.create().texOffs(128, 0).addBox(-2.5F, -2.5F, -3.0F, 5.0F, 5.0F, 6.0F),
                PartPose.offsetAndRotation(-5.2F, 0.2F, 5.6F, -1.35F, 0.0F, 0.0F));
        wmPods.addOrReplaceChild("wm_pod_left",
                CubeListBuilder.create().texOffs(128, 0).addBox(-2.5F, -2.5F, -3.0F, 5.0F, 5.0F, 6.0F),
                PartPose.offsetAndRotation(5.2F, 0.2F, 5.6F, -1.35F, 0.0F, 0.0F));

        // 3. WAR MACHINE: Left Shoulder Dorsal Sonic Resonance Cannon (elevated above left shoulder/collar)
        backRoot.addOrReplaceChild("wm_sonic_cannon",
                CubeListBuilder.create()
                        .texOffs(152, 0).addBox(3.8F, -6.8F, 0.2F, 6.0F, 5.6F, 4.8F)
                        .texOffs(176, 0).addBox(4.8F, -5.8F, -1.6F, 4.0F, 3.8F, 2.0F),
                PartPose.ZERO);

        // 4. WAR MACHINE: Wrist-Mounted Non-Lethal Arc Tasers (sized outside 4-unit armored forearm)
        rightArmRoot.addOrReplaceChild("wm_taser_right",
                CubeListBuilder.create()
                        .texOffs(192, 0).addBox(-3.6F, 4.8F, -2.6F, 5.2F, 5.0F, 5.2F)
                        .texOffs(214, 0).addBox(-3.2F, 9.8F, -1.8F, 1.0F, 3.0F, 2.0F)
                        .texOffs(214, 0).addBox(-0.4F, 9.8F, -1.8F, 1.0F, 3.0F, 2.0F),
                PartPose.ZERO);
        leftArmRoot.addOrReplaceChild("wm_taser_left",
                CubeListBuilder.create()
                        .texOffs(192, 0).addBox(-1.6F, 4.8F, -2.6F, 5.2F, 5.0F, 5.2F)
                        .texOffs(214, 0).addBox(-0.6F, 9.8F, -1.8F, 1.0F, 3.0F, 2.0F)
                        .texOffs(214, 0).addBox(2.2F, 9.8F, -1.8F, 1.0F, 3.0F, 2.0F),
                PartPose.ZERO);

        // 5. HULKBUSTER: Jackhammer Arm (Flush-Mounted Piston Gauntlet wrapping enlarged 1.24x Siege Arm)
        PartDefinition jackhammer = rightArmRoot.addOrReplaceChild("hb_jackhammer_arm",
                CubeListBuilder.create()
                        .texOffs(0, 64).addBox(-4.8F, 2.6F, -3.8F, 7.6F, 7.4F, 7.6F)
                        .texOffs(30, 64).addBox(-3.4F, -1.2F, 2.7F, 4.8F, 6.4F, 3.6F),
                PartPose.ZERO);
        jackhammer.addOrReplaceChild("hb_piston_head",
                CubeListBuilder.create()
                        .texOffs(48, 64).addBox(-3.8F, 8.8F, -1.0F, 2.0F, 5.0F, 2.0F)
                        .texOffs(48, 64).addBox(-0.2F, 8.8F, -1.0F, 2.0F, 5.0F, 2.0F)
                        .texOffs(58, 64).addBox(-4.3F, 11.0F, -3.2F, 6.6F, 4.0F, 6.4F),
                PartPose.ZERO);

        // 6. HULKBUSTER: Integrated Dorsal Carapace Saddle & Upward-Angled Salvo Rocket Pods
        PartDefinition hbPodsRoot = backRoot.addOrReplaceChild("hb_missile_pods",
                CubeListBuilder.create()
                        // Central armored dorsal bridge bolting flush onto Hulkbuster's dorsal siege dome
                        .texOffs(84, 64).addBox(-6.0F, -4.6F, 2.2F, 12.0F, 4.6F, 4.2F),
                PartPose.ZERO);
        hbPodsRoot.addOrReplaceChild("hb_pod_right",
                CubeListBuilder.create()
                        .texOffs(84, 64).addBox(-3.2F, -3.6F, -3.2F, 6.4F, 6.6F, 6.4F),
                PartPose.offsetAndRotation(-6.6F, -5.6F, 3.0F, -1.15F, 0.10F, -0.14F));
        hbPodsRoot.addOrReplaceChild("hb_pod_left",
                CubeListBuilder.create().mirror()
                        .texOffs(84, 64).addBox(-3.2F, -3.6F, -3.2F, 6.4F, 6.6F, 6.4F),
                PartPose.offsetAndRotation(6.6F, -5.6F, 3.0F, -1.15F, -0.10F, 0.14F));

        // 7. HULKBUSTER: Seismic Foot Smash Hydraulic Boot Pistons (sized around 1.26x wide / 1.30x deep siege boots)
        PartDefinition stompRight = rightLegRoot.addOrReplaceChild("hb_stomp_right",
                CubeListBuilder.create()
                        .texOffs(128, 64).addBox(-3.4F, 5.8F, 2.8F, 2.0F, 4.8F, 2.6F)
                        .texOffs(128, 64).addBox(1.2F, 5.8F, 2.8F, 2.0F, 4.8F, 2.6F),
                PartPose.ZERO);
        stompRight.addOrReplaceChild("hb_stomp_r_piston",
                CubeListBuilder.create()
                        .texOffs(154, 64).addBox(-3.6F, 9.2F, -4.8F, 7.0F, 3.0F, 9.4F),
                PartPose.ZERO);

        PartDefinition stompLeft = leftLegRoot.addOrReplaceChild("hb_stomp_left",
                CubeListBuilder.create()
                        .texOffs(128, 64).addBox(-3.2F, 5.8F, 2.8F, 2.0F, 4.8F, 2.6F)
                        .texOffs(128, 64).addBox(1.4F, 5.8F, 2.8F, 2.0F, 4.8F, 2.6F),
                PartPose.ZERO);
        stompLeft.addOrReplaceChild("hb_stomp_l_piston",
                CubeListBuilder.create()
                        .texOffs(154, 64).addBox(-3.4F, 9.2F, -4.8F, 7.0F, 3.0F, 9.4F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 256, 256);
    }

    public boolean configureForEntity(LivingEntity entity, HumanoidModel<?> parentModel, float ageInTicks) {
        hideAll();
        Optional<IronManSuitTier> tierOpt = HeavyCombatController.getHeavyChestTier(entity);
        if (tierOpt.isEmpty()) {
            return false;
        }
        IronManSuitTier tier = tierOpt.get();
        HeavyAttachmentsComponent comp = HeavyCombatController.getChestComponent(entity);
        if (comp.installedIds().isEmpty()) {
            return false;
        }
        HeavyStateAttachment state = entity.getData(ModAttachments.HEAVY_STATE);

        backRoot.copyFrom(parentModel.body);
        rightArmRoot.copyFrom(parentModel.rightArm);
        leftArmRoot.copyFrom(parentModel.leftArm);
        rightLegRoot.copyFrom(parentModel.rightLeg);
        leftLegRoot.copyFrom(parentModel.leftLeg);
        IronManArmorModel.applyFlightLimbPose(entity, backRoot, rightArmRoot, leftArmRoot, rightLegRoot, leftLegRoot);
        IronManArmorModel.applyWeaponArmPose(entity, rightArmRoot, leftArmRoot);

        if (tier == IronManSuitTier.WAR_MACHINE) {
            if (comp.hasInstalled(HeavyAttachmentType.WM_SHOULDER_MINIGUN)) {
                wmMinigunMount.visible = true;
                wmMinigunHead.yRot = state.getMinigunYawOffset();
                wmMinigunHead.xRot = state.getMinigunPitch();
                float spinRate = state.getMinigunSpinTicks() > 0 ? 1.45F : (state.isAutoTurretEnabled() ? 0.14F : 0.0F);
                wmMinigunBarrels.zRot = ageInTicks * spinRate;
            }
            wmMissilePods.visible = comp.hasInstalled(HeavyAttachmentType.WM_MISSILE_PODS);
            float wmSalvoOpen = (state.getMaxAttachmentCooldown() > 0 && state.getAttachmentCooldown() > state.getMaxAttachmentCooldown() - 12)
                    ? 0.34F
                    : 0.0F;
            wmPodRight.xRot = -1.35F + wmSalvoOpen;
            wmPodLeft.xRot = -1.35F + wmSalvoOpen;
            wmSonicCannon.visible = comp.hasInstalled(HeavyAttachmentType.WM_SONIC_CANNON);
            boolean hasTasers = comp.hasInstalled(HeavyAttachmentType.WM_NONLETHAL_TASER);
            wmTaserRight.visible = hasTasers;
            wmTaserLeft.visible = hasTasers;
        } else if (tier == IronManSuitTier.HULKBUSTER) {
            // Align with Hulkbuster's widened arm/leg armor offsets in IronManArmorModel
            rightArmRoot.x -= 0.85F;
            rightLegRoot.x -= 0.25F;
            leftLegRoot.x += 0.25F;
            if (comp.hasInstalled(HeavyAttachmentType.HB_JACKHAMMER_ARM)) {
                hbJackhammerArm.visible = true;
                float stroke = state.getJackhammerAnimTicks() > 0
                        ? Mth.sin((state.getJackhammerAnimTicks() / 12.0F) * Mth.PI) * 3.2F
                        : 0.0F;
                hbPistonHead.y = stroke;
            }
            hbMissilePods.visible = comp.hasInstalled(HeavyAttachmentType.HB_MISSILE_PODS);
            float hbSalvoOpen = (state.getMaxAttachmentCooldown() > 0 && state.getAttachmentCooldown() > state.getMaxAttachmentCooldown() - 12)
                    ? 0.36F
                    : 0.0F;
            hbPodRight.xRot = -1.15F + hbSalvoOpen;
            hbPodLeft.xRot = -1.15F + hbSalvoOpen;
            if (comp.hasInstalled(HeavyAttachmentType.HB_SEISMIC_STOMP)) {
                hbStompRight.visible = true;
                hbStompLeft.visible = true;
                float stompLift = state.getStompAnimTicks() > 0
                        ? Mth.sin((state.getStompAnimTicks() / 14.0F) * Mth.PI) * 1.4F
                        : 0.0F;
                hbStompRightPiston.y = -stompLift;
                hbStompLeftPiston.y = -stompLift;
            }
        }

        return true;
    }

    public boolean configureFirstPersonArm(LivingEntity entity, boolean rightArm) {
        hideAll();
        Optional<IronManSuitTier> tierOpt = HeavyCombatController.getHeavyChestTier(entity);
        if (tierOpt.isEmpty()) {
            return false;
        }
        IronManSuitTier tier = tierOpt.get();
        HeavyAttachmentsComponent comp = HeavyCombatController.getChestComponent(entity);
        HeavyStateAttachment state = entity.getData(ModAttachments.HEAVY_STATE);

        rightArmRoot.setPos(0, 0, 0);
        rightArmRoot.setRotation(0, 0, 0);
        leftArmRoot.setPos(0, 0, 0);
        leftArmRoot.setRotation(0, 0, 0);

        if (tier == IronManSuitTier.HULKBUSTER) {
            if (rightArm && comp.hasInstalled(HeavyAttachmentType.HB_JACKHAMMER_ARM)) {
                hbJackhammerArm.visible = true;
                float stroke = state.getJackhammerAnimTicks() > 0
                        ? Mth.sin((state.getJackhammerAnimTicks() / 12.0F) * Mth.PI) * 3.0F
                        : 0.0F;
                hbPistonHead.y = stroke;
                return true;
            }
        } else if (tier == IronManSuitTier.WAR_MACHINE && comp.hasInstalled(HeavyAttachmentType.WM_NONLETHAL_TASER)) {
            if (rightArm) {
                wmTaserRight.visible = true;
            } else {
                wmTaserLeft.visible = true;
            }
            return true;
        }
        return false;
    }

    private void hideAll() {
        wmMinigunMount.visible = false;
        wmMissilePods.visible = false;
        wmSonicCannon.visible = false;
        wmTaserRight.visible = false;
        wmTaserLeft.visible = false;
        hbJackhammerArm.visible = false;
        hbMissilePods.visible = false;
        hbStompRight.visible = false;
        hbStompLeft.visible = false;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        backRoot.render(poseStack, buffer, packedLight, packedOverlay, color);
        rightArmRoot.render(poseStack, buffer, packedLight, packedOverlay, color);
        leftArmRoot.render(poseStack, buffer, packedLight, packedOverlay, color);
        rightLegRoot.render(poseStack, buffer, packedLight, packedOverlay, color);
        leftLegRoot.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
