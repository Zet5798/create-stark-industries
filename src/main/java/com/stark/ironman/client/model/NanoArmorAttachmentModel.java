package com.stark.ironman.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stark.ironman.IronManMod;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import com.stark.ironman.suit.nano.NanoAttachmentsComponent;
import com.stark.ironman.suit.nano.NanoCombatController;
import com.stark.ironman.suit.nano.NanoStateAttachment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

/**
 * Articulated Mark L Nanotech exclusive 3D attachments inspired by Protection Pixel &
 * Avengers: Infinity War. Supports split opaque, emissive, and translucent passes plus
 * first-person right/left arm morphs.
 */
public class NanoArmorAttachmentModel extends Model {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(IronManMod.id("nano_attachments"), "main");

    private final ModelPart root;
    private final ModelPart backRoot;
    private final ModelPart rightArmRoot;
    private final ModelPart leftArmRoot;

    // Back systems
    private final ModelPart wingsRoot;
    private final ModelPart leftWingPrimary;
    private final ModelPart rightWingPrimary;
    private final ModelPart leftWingMid;
    private final ModelPart rightWingMid;
    private final ModelPart leftWingLower;
    private final ModelPart rightWingLower;

    private final ModelPart heatPulseRoot;

    // Displacer Sentries (4 floating panels + clear support rods + hub)
    private final ModelPart sentriesHub;
    private final ModelPart sentriesClearRods;
    private final ModelPart sentryCoreUL;
    private final ModelPart sentryCoreUR;
    private final ModelPart sentryCoreLL;
    private final ModelPart sentryCoreLR;
    private final ModelPart sentryAuraUL;
    private final ModelPart sentryAuraUR;
    private final ModelPart sentryAuraLL;
    private final ModelPart sentryAuraLR;

    // Right arm weapon morphs
    private final ModelPart cannonArm;
    private final ModelPart megaCannon;
    private final ModelPart megaPetalTop;
    private final ModelPart megaPetalBot;
    private final ModelPart zeroCannon;
    private final ModelPart zeroOrb;
    private final ModelPart hookCannon;
    private final ModelPart nanoBlade;

    // Left arm defense morphs
    private final ModelPart physicalBuckler;
    private final ModelPart aegisProjector;
    private final ModelPart aegisHexBarrier;

    public NanoArmorAttachmentModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.backRoot = root.getChild("back_root");
        this.rightArmRoot = root.getChild("right_arm_root");
        this.leftArmRoot = root.getChild("left_arm_root");

        this.wingsRoot = backRoot.getChild("wings_root");
        this.leftWingPrimary = wingsRoot.getChild("left_wing_primary");
        this.rightWingPrimary = wingsRoot.getChild("right_wing_primary");
        this.leftWingMid = wingsRoot.getChild("left_wing_mid");
        this.rightWingMid = wingsRoot.getChild("right_wing_mid");
        this.leftWingLower = wingsRoot.getChild("left_wing_lower");
        this.rightWingLower = wingsRoot.getChild("right_wing_lower");

        this.heatPulseRoot = backRoot.getChild("heat_pulse_root");

        this.sentriesHub = backRoot.getChild("sentries_hub");
        this.sentriesClearRods = backRoot.getChild("sentries_clear_rods");
        this.sentryCoreUL = backRoot.getChild("sentry_core_ul");
        this.sentryCoreUR = backRoot.getChild("sentry_core_ur");
        this.sentryCoreLL = backRoot.getChild("sentry_core_ll");
        this.sentryCoreLR = backRoot.getChild("sentry_core_lr");
        this.sentryAuraUL = backRoot.getChild("sentry_aura_ul");
        this.sentryAuraUR = backRoot.getChild("sentry_aura_ur");
        this.sentryAuraLL = backRoot.getChild("sentry_aura_ll");
        this.sentryAuraLR = backRoot.getChild("sentry_aura_lr");

        this.cannonArm = rightArmRoot.getChild("cannon_arm");
        this.megaCannon = rightArmRoot.getChild("mega_cannon");
        this.megaPetalTop = megaCannon.getChild("mega_petal_top");
        this.megaPetalBot = megaCannon.getChild("mega_petal_bot");
        this.zeroCannon = rightArmRoot.getChild("zero_cannon");
        this.zeroOrb = zeroCannon.getChild("zero_orb");
        this.hookCannon = rightArmRoot.getChild("hook_cannon");
        this.nanoBlade = rightArmRoot.getChild("nano_blade");

        this.physicalBuckler = leftArmRoot.getChild("physical_buckler");
        this.aegisProjector = leftArmRoot.getChild("aegis_projector");
        this.aegisHexBarrier = leftArmRoot.getChild("aegis_hex_barrier");
    }

    public static LayerDefinition createLayerDefinition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition backRoot = root.addOrReplaceChild("back_root", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition rightArmRoot = root.addOrReplaceChild("right_arm_root", CubeListBuilder.create(),
                PartPose.offset(-5.0F, 2.0F, 0.0F));
        PartDefinition leftArmRoot = root.addOrReplaceChild("left_arm_root", CubeListBuilder.create(),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        // 1. NANO WINGS (Layer 3 Rear-Upper: Stepped 6-blade nanotech wing array clear of Heat Pulse & Sentries)
        PartDefinition wingsRoot = backRoot.addOrReplaceChild("wings_root",
                CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.8F, -0.2F, 5.8F, 5.6F, 7.8F, 2.2F)
                        .texOffs(0, 14).addBox(-1.8F, 1.0F, 7.8F, 3.6F, 4.8F, 1.0F),
                PartPose.ZERO);

        CubeListBuilder wingPrimaryL = CubeListBuilder.create()
                .texOffs(20, 0).addBox(0.0F, -2.5F, 0.0F, 13.0F, 5.0F, 1.0F)
                .texOffs(20, 8).addBox(9.0F, -3.5F, -0.3F, 6.0F, 3.0F, 1.2F)
                .texOffs(0, 22).addBox(12.5F, -1.8F, -0.8F, 3.0F, 3.0F, 2.2F);
        CubeListBuilder wingPrimaryR = CubeListBuilder.create().mirror()
                .texOffs(20, 0).addBox(-13.0F, -2.5F, 0.0F, 13.0F, 5.0F, 1.0F)
                .texOffs(20, 8).addBox(-15.0F, -3.5F, -0.3F, 6.0F, 3.0F, 1.2F)
                .texOffs(0, 22).addBox(-15.5F, -1.8F, -0.8F, 3.0F, 3.0F, 2.2F);

        wingsRoot.addOrReplaceChild("left_wing_primary", wingPrimaryL,
                PartPose.offsetAndRotation(2.6F, 1.2F, 7.4F, 0.10F, -0.22F, -0.38F));
        wingsRoot.addOrReplaceChild("right_wing_primary", wingPrimaryR,
                PartPose.offsetAndRotation(-2.6F, 1.2F, 7.4F, 0.10F, 0.22F, 0.38F));

        wingsRoot.addOrReplaceChild("left_wing_mid",
                CubeListBuilder.create()
                        .texOffs(52, 0).addBox(0.0F, -2.0F, 0.0F, 11.0F, 4.0F, 1.0F)
                        .texOffs(52, 8).addBox(7.5F, -2.6F, -0.2F, 4.5F, 2.5F, 1.0F),
                PartPose.offsetAndRotation(2.4F, 4.0F, 7.1F, 0.08F, -0.18F, -0.02F));
        wingsRoot.addOrReplaceChild("right_wing_mid",
                CubeListBuilder.create().mirror()
                        .texOffs(52, 0).addBox(-11.0F, -2.0F, 0.0F, 11.0F, 4.0F, 1.0F)
                        .texOffs(52, 8).addBox(-12.0F, -2.6F, -0.2F, 4.5F, 2.5F, 1.0F),
                PartPose.offsetAndRotation(-2.4F, 4.0F, 7.1F, 0.08F, 0.18F, 0.02F));

        wingsRoot.addOrReplaceChild("left_wing_lower",
                CubeListBuilder.create()
                        .texOffs(78, 0).addBox(0.0F, -1.5F, 0.0F, 9.0F, 3.0F, 1.0F)
                        .texOffs(78, 8).addBox(5.5F, -2.0F, -0.2F, 4.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(2.0F, 6.8F, 6.8F, 0.05F, -0.14F, 0.32F));
        wingsRoot.addOrReplaceChild("right_wing_lower",
                CubeListBuilder.create().mirror()
                        .texOffs(78, 0).addBox(-9.0F, -1.5F, 0.0F, 9.0F, 3.0F, 1.0F)
                        .texOffs(78, 8).addBox(-9.5F, -2.0F, -0.2F, 4.0F, 2.0F, 1.0F),
                PartPose.offsetAndRotation(-2.0F, 6.8F, 6.8F, 0.05F, 0.14F, -0.32F));

        // 2. HEAT PULSE THRUSTERS (Layer 2 Lower-Mid: Twin compact pods tucked below wing roots, clear of Sentries & Wings)
        PartDefinition heatPulseRoot = backRoot.addOrReplaceChild("heat_pulse_root", CubeListBuilder.create(), PartPose.ZERO);
        heatPulseRoot.addOrReplaceChild("heat_left_pod",
                CubeListBuilder.create()
                        .texOffs(0, 64).addBox(1.8F, 4.8F, 3.2F, 3.8F, 5.4F, 2.6F)
                        .texOffs(20, 64).addBox(2.2F, 5.6F, 5.4F, 3.0F, 3.2F, 1.8F)
                        .texOffs(36, 64).addBox(2.2F, 9.6F, 3.8F, 3.0F, 3.8F, 2.8F)
                        .texOffs(54, 64).addBox(2.4F, 3.8F, 3.6F, 4.0F, 1.4F, 1.0F),
                PartPose.rotation(0.22F, -0.10F, 0.0F));
        heatPulseRoot.addOrReplaceChild("heat_right_pod",
                CubeListBuilder.create().mirror()
                        .texOffs(0, 64).addBox(-5.6F, 4.8F, 3.2F, 3.8F, 5.4F, 2.6F)
                        .texOffs(20, 64).addBox(-5.2F, 5.6F, 5.4F, 3.0F, 3.2F, 1.8F)
                        .texOffs(36, 64).addBox(-5.2F, 9.6F, 3.8F, 3.0F, 3.8F, 2.8F)
                        .texOffs(54, 64).addBox(-6.4F, 3.8F, 3.6F, 4.0F, 1.4F, 1.0F),
                PartPose.rotation(0.22F, 0.10F, 0.0F));

        // 3. ENERGY DISPLACER SENTRIES (Layer 1 Forward-Wide: Spine collar + forward-swept rods & 4 outer wing-panels)
        backRoot.addOrReplaceChild("sentries_hub",
                CubeListBuilder.create()
                        .texOffs(128, 0).addBox(-2.2F, 0.6F, 3.2F, 4.4F, 7.0F, 1.8F)
                        .texOffs(168, 0).addBox(1.8F, 1.0F, 3.4F, 1.8F, 2.4F, 1.6F)
                        .texOffs(168, 0).addBox(-3.6F, 1.0F, 3.4F, 1.8F, 2.4F, 1.6F)
                        .texOffs(168, 0).addBox(1.8F, 5.2F, 3.4F, 1.8F, 2.4F, 1.6F)
                        .texOffs(168, 0).addBox(-3.6F, 5.2F, 3.4F, 1.8F, 2.4F, 1.6F),
                PartPose.ZERO);

        PartDefinition clearRods = backRoot.addOrReplaceChild("sentries_clear_rods", CubeListBuilder.create(), PartPose.ZERO);
        clearRods.addOrReplaceChild("rod_ul",
                CubeListBuilder.create().texOffs(148, 16).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 10.5F, 1.0F),
                PartPose.offsetAndRotation(2.8F, 1.8F, 3.8F, -0.14F, -0.16F, 1.08F));
        clearRods.addOrReplaceChild("rod_ur",
                CubeListBuilder.create().texOffs(148, 16).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 10.5F, 1.0F),
                PartPose.offsetAndRotation(-2.8F, 1.8F, 3.8F, -0.14F, 0.16F, -1.08F));
        clearRods.addOrReplaceChild("rod_ll",
                CubeListBuilder.create().texOffs(148, 16).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 10.5F, 1.0F),
                PartPose.offsetAndRotation(2.6F, 6.4F, 3.8F, -0.12F, -0.18F, -1.06F));
        clearRods.addOrReplaceChild("rod_lr",
                CubeListBuilder.create().texOffs(148, 16).addBox(-0.5F, -0.5F, -0.5F, 1.0F, 10.5F, 1.0F),
                PartPose.offsetAndRotation(-2.6F, 6.4F, 3.8F, -0.12F, 0.18F, 1.06F));

        CubeListBuilder panelCore = CubeListBuilder.create().texOffs(128, 32)
                .addBox(-0.5F, -5.0F, -2.5F, 1.0F, 10.0F, 5.0F);
        CubeListBuilder panelAura = CubeListBuilder.create().texOffs(144, 32)
                .addBox(-1.0F, -5.5F, -3.0F, 2.0F, 11.0F, 6.0F);

        backRoot.addOrReplaceChild("sentry_core_ul", panelCore, PartPose.offsetAndRotation(12.8F, -2.8F, 1.8F, 0.06F, -0.32F, -0.20F));
        backRoot.addOrReplaceChild("sentry_core_ur", panelCore, PartPose.offsetAndRotation(-12.8F, -2.8F, 1.8F, 0.06F, 0.32F, 0.20F));
        backRoot.addOrReplaceChild("sentry_core_ll", panelCore, PartPose.offsetAndRotation(12.0F, 10.2F, 1.6F, -0.05F, -0.28F, 0.16F));
        backRoot.addOrReplaceChild("sentry_core_lr", panelCore, PartPose.offsetAndRotation(-12.0F, 10.2F, 1.6F, -0.05F, 0.28F, -0.16F));

        backRoot.addOrReplaceChild("sentry_aura_ul", panelAura, PartPose.offsetAndRotation(12.8F, -2.8F, 1.8F, 0.06F, -0.32F, -0.20F));
        backRoot.addOrReplaceChild("sentry_aura_ur", panelAura, PartPose.offsetAndRotation(-12.8F, -2.8F, 1.8F, 0.06F, 0.32F, 0.20F));
        backRoot.addOrReplaceChild("sentry_aura_ll", panelAura, PartPose.offsetAndRotation(12.0F, 10.2F, 1.6F, -0.05F, -0.28F, 0.16F));
        backRoot.addOrReplaceChild("sentry_aura_lr", panelAura, PartPose.offsetAndRotation(-12.0F, 10.2F, 1.6F, -0.05F, 0.28F, -0.16F));

        // 4. RIGHT-ARM WEAPON MORPHS (sized to wrap cleanly outside 4-unit armored forearm & adv_fin)
        rightArmRoot.addOrReplaceChild("cannon_arm",
                CubeListBuilder.create()
                        .texOffs(0, 112).addBox(-4.2F, 3.0F, -3.1F, 6.4F, 7.2F, 6.2F)
                        .texOffs(26, 112).addBox(-3.6F, 9.0F, -2.5F, 2.0F, 5.2F, 2.0F)
                        .texOffs(26, 112).addBox(-0.6F, 9.0F, 0.2F, 2.0F, 5.2F, 2.0F),
                PartPose.ZERO);

        PartDefinition megaCannon = rightArmRoot.addOrReplaceChild("mega_cannon",
                CubeListBuilder.create()
                        .texOffs(40, 112).addBox(-4.6F, 2.2F, -3.6F, 7.2F, 9.0F, 7.2F)
                        .texOffs(80, 112).addBox(-3.5F, 11.0F, -2.5F, 5.0F, 2.0F, 5.0F),
                PartPose.ZERO);
        megaCannon.addOrReplaceChild("mega_petal_top",
                CubeListBuilder.create().texOffs(70, 112).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.2F, 2.0F),
                PartPose.offsetAndRotation(-1.0F, 10.2F, -3.4F, -0.25F, 0.0F, 0.0F));
        megaCannon.addOrReplaceChild("mega_petal_bot",
                CubeListBuilder.create().texOffs(70, 112).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.2F, 2.0F),
                PartPose.offsetAndRotation(-1.0F, 10.2F, 3.4F, 0.25F, 0.0F, 0.0F));

        PartDefinition zeroCannon = rightArmRoot.addOrReplaceChild("zero_cannon",
                CubeListBuilder.create()
                        .texOffs(0, 132).addBox(-4.2F, 3.5F, -3.1F, 6.4F, 6.2F, 6.2F)
                        .texOffs(70, 112).addBox(-4.4F, 8.6F, -1.0F, 2.0F, 4.2F, 2.0F)
                        .texOffs(70, 112).addBox(0.4F, 8.6F, -1.0F, 2.0F, 4.2F, 2.0F),
                PartPose.ZERO);
        zeroCannon.addOrReplaceChild("zero_orb",
                CubeListBuilder.create().texOffs(28, 132).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offset(-1.0F, 12.0F, 0.0F));

        rightArmRoot.addOrReplaceChild("hook_cannon",
                CubeListBuilder.create()
                        .texOffs(46, 132).addBox(-3.9F, 4.2F, -2.7F, 5.8F, 5.4F, 5.4F)
                        .texOffs(68, 132).addBox(-2.6F, 9.4F, -2.0F, 3.2F, 3.0F, 4.0F),
                PartPose.ZERO);

        rightArmRoot.addOrReplaceChild("nano_blade",
                CubeListBuilder.create()
                        .texOffs(84, 132).addBox(-3.9F, 4.2F, -2.6F, 5.8F, 5.4F, 5.2F)
                        .texOffs(104, 132).addBox(-4.4F, 9.2F, -1.5F, 1.0F, 11.2F, 3.0F)
                        .texOffs(114, 132).addBox(-4.4F, 20.4F, -1.0F, 1.0F, 4.0F, 2.0F),
                PartPose.ZERO);

        // 5. LEFT-ARM DEFENSE MORPHS (Buckler & Translucent Hex Aegis Energy Shield, cleared outside armored forearm)
        leftArmRoot.addOrReplaceChild("physical_buckler",
                CubeListBuilder.create()
                        .texOffs(128, 80).addBox(2.2F, 2.0F, -3.2F, 5.2F, 9.0F, 6.4F)
                        .texOffs(152, 80).addBox(5.6F, 4.5F, -2.0F, 2.0F, 4.0F, 4.0F),
                PartPose.ZERO);

        leftArmRoot.addOrReplaceChild("aegis_projector",
                CubeListBuilder.create().texOffs(128, 100).addBox(-1.9F, 4.2F, -2.7F, 5.8F, 5.4F, 5.4F),
                PartPose.ZERO);

        PartDefinition aegisHex = leftArmRoot.addOrReplaceChild("aegis_hex_barrier",
                CubeListBuilder.create().texOffs(168, 80).addBox(4.5F, -1.5F, -6.5F, 1.0F, 15.0F, 13.0F),
                PartPose.ZERO);
        aegisHex.addOrReplaceChild("aegis_hex_wings",
                CubeListBuilder.create().texOffs(200, 80).addBox(4.8F, 0.5F, -8.0F, 1.0F, 11.0F, 16.0F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 256, 256);
    }

    public void configureForEntity(LivingEntity entity, HumanoidModel<?> parentModel, float ageInTicks, Pass pass) {
        hideAll();
        if (!NanoCombatController.hasNanotechChestplate(entity)) {
            return;
        }

        NanoAttachmentsComponent comp = NanoCombatController.getChestComponent(entity);
        NanoStateAttachment state = entity.getData(com.stark.ironman.registry.ModAttachments.NANO_STATE);
        NanoAttachmentType active = NanoCombatController.getActiveAttachment(entity);
        boolean mainEmpty = entity.getItemInHand(InteractionHand.MAIN_HAND).isEmpty();
        boolean holdingManifestedMain = com.stark.ironman.suit.combatmode.CombatModeController
                .isManifestedStack(entity.getItemInHand(InteractionHand.MAIN_HAND));
        boolean holdingManifestedOff = com.stark.ironman.suit.combatmode.CombatModeController
                .isManifestedStack(entity.getItemInHand(InteractionHand.OFF_HAND));

        // Sync transforms with parent humanoid pose, then lock limbs to suit flight/weapon poses
        backRoot.copyFrom(parentModel.body);
        rightArmRoot.copyFrom(parentModel.rightArm);
        leftArmRoot.copyFrom(parentModel.leftArm);
        IronManArmorModel.applyFlightLimbPose(entity, backRoot, rightArmRoot, leftArmRoot, null, null);
        IronManArmorModel.applyWeaponArmPose(entity, rightArmRoot, leftArmRoot);

        // Animate arm blade swing or heavy cannon recoil
        if (state.getBladeSwingTicks() > 0) {
            float t = state.getBladeSwingTicks() / 10.0F;
            rightArmRoot.xRot -= t * 1.15F;
            rightArmRoot.yRot += t * 0.45F;
        }
        if (state.getMegaCannonTicks() > 10) {
            rightArmRoot.xRot -= 0.45F;
        }

        boolean translucentPass = pass == Pass.TRANSLUCENT;

        // Back: Velocity-Flexing Feathered Nano Wings
        if (!translucentPass && state.isWingsDeployed() && comp.hasUnlocked(NanoAttachmentType.NANO_WINGS)) {
            wingsRoot.visible = true;
            float speedSq = (float) entity.getDeltaMovement().horizontalDistanceSqr();
            boolean boosting = entity instanceof net.minecraft.world.entity.player.Player p
                    && p.getData(com.stark.ironman.registry.ModAttachments.SUIT_STATE).isAccelerating();
            float speedFlex = Mth.clamp((float) Math.sqrt(speedSq) * 1.4F + (boosting ? 0.45F : 0.0F), 0.0F, 1.0F);
            float flap = Mth.sin(ageInTicks * (0.22F + 0.32F * speedFlex)) * (0.08F + 0.04F * speedFlex);
            float sweep = 0.34F * speedFlex;
            leftWingPrimary.yRot = -0.32F - sweep + flap;
            rightWingPrimary.yRot = 0.32F + sweep - flap;
            leftWingMid.yRot = -0.26F - sweep * 0.85F + flap * 0.8F;
            rightWingMid.yRot = 0.26F + sweep * 0.85F - flap * 0.8F;
            leftWingLower.yRot = -0.20F - sweep * 0.70F + flap * 0.6F;
            rightWingLower.yRot = 0.20F + sweep * 0.70F - flap * 0.6F;
        }

        // Back: Heat Pulse Thrusters (visible when selected or when wings active alongside heat unlocked? Only when selected!)
        if (!translucentPass && active == NanoAttachmentType.HEAT_PULSE_THRUSTERS
                && comp.hasUnlocked(NanoAttachmentType.HEAT_PULSE_THRUSTERS)) {
            heatPulseRoot.visible = true;
        }

        // Back: Energy Displacer Sentries (4 glowing vertical blue panels + clear back support rods)
        if (state.isSentriesDeployed() && comp.hasUnlocked(NanoAttachmentType.DISPLACER_SENTRIES)) {
            float hoverY = Mth.sin(ageInTicks * 0.14F) * 0.45F;
            float hoverYAlt = Mth.cos(ageInTicks * 0.14F) * 0.45F;
            applySentryBob(sentryCoreUL, sentryAuraUL, -2.8F + hoverY);
            applySentryBob(sentryCoreUR, sentryAuraUR, -2.8F + hoverYAlt);
            applySentryBob(sentryCoreLL, sentryAuraLL, 10.2F - hoverYAlt);
            applySentryBob(sentryCoreLR, sentryAuraLR, 10.2F - hoverY);

            if (translucentPass) {
                sentriesClearRods.visible = true;
                sentryAuraUL.visible = true;
                sentryAuraUR.visible = true;
                sentryAuraLL.visible = true;
                sentryAuraLR.visible = true;
            } else {
                sentriesHub.visible = true;
                sentryCoreUL.visible = true;
                sentryCoreUR.visible = true;
                sentryCoreLL.visible = true;
                sentryCoreLR.visible = true;
            }
        }

        // Right arm active weapon morph
        if (!translucentPass && active != null && comp.hasUnlocked(active)) {
            switch (active) {
                case CANNON_ARM -> cannonArm.visible = true;
                case MEGA_CANNON -> {
                    megaCannon.visible = true;
                    int megaT = state.getMegaCannonTicks();
                    float open = megaT > 0
                            ? (-0.22F - 0.38F * Mth.sin(Math.min(1.0F, megaT / 12.0F) * Mth.HALF_PI))
                            : (-0.20F - 0.05F * Mth.sin(ageInTicks * 0.16F));
                    megaPetalTop.xRot = open;
                    megaPetalBot.xRot = -open;
                }
                case ZERO_CANNON -> {
                    zeroCannon.visible = true;
                    float gyroRate = state.getZeroStasisTicks() > 0 ? 0.58F : 0.25F;
                    zeroOrb.yRot = ageInTicks * gyroRate;
                    zeroOrb.xRot = ageInTicks * (gyroRate * 0.74F);
                    zeroOrb.zRot = ageInTicks * (gyroRate * 1.15F);
                }
                case HOOK_CANNON -> hookCannon.visible = true;
                case BLADE_BUCKLER -> {
                    if (mainEmpty && !holdingManifestedMain) {
                        nanoBlade.visible = true;
                    }
                }
                default -> {
                }
            }
        }

        // Left arm shield morph (skip sleeve duplicates if physical Buckler / Aegis Shield item is held in Offhand!)
        boolean blocking = NanoCombatController.isIntegratedShieldBlocking(entity);
        if (active == NanoAttachmentType.BLADE_BUCKLER && mainEmpty && !holdingManifestedOff && comp.hasUnlocked(NanoAttachmentType.BLADE_BUCKLER)) {
            if (!translucentPass) {
                physicalBuckler.visible = true;
                if (blocking) {
                    leftArmRoot.xRot = -0.88F;
                    leftArmRoot.yRot = 0.55F;
                }
            }
        } else if ((active == NanoAttachmentType.AEGIS_SHIELD || state.isAegisActive())
                && comp.hasUnlocked(NanoAttachmentType.AEGIS_SHIELD)) {
            if (!translucentPass) {
                aegisProjector.visible = true;
            } else if (!holdingManifestedOff && ((active == NanoAttachmentType.AEGIS_SHIELD && mainEmpty) || blocking)) {
                aegisHexBarrier.visible = true;
                if (blocking) {
                    leftArmRoot.xRot = -0.95F;
                    leftArmRoot.yRot = 0.62F;
                    aegisHexBarrier.xScale = 1.2F;
                    aegisHexBarrier.yScale = 1.25F;
                    aegisHexBarrier.zScale = 1.25F;
                } else {
                    aegisHexBarrier.xScale = 0.75F;
                    aegisHexBarrier.yScale = 0.72F;
                    aegisHexBarrier.zScale = 0.72F;
                }
            }
        }
    }

    public boolean configureFirstPersonRightArm(LivingEntity entity, float ageInTicks) {
        hideAll();
        if (!NanoCombatController.hasNanotechChestplate(entity)) {
            return false;
        }
        NanoAttachmentsComponent comp = NanoCombatController.getChestComponent(entity);
        NanoAttachmentType active = NanoCombatController.getActiveAttachment(entity);
        if (active == null || !comp.hasUnlocked(active)) {
            return false;
        }
        NanoStateAttachment state = entity.getData(com.stark.ironman.registry.ModAttachments.NANO_STATE);
        rightArmRoot.setPos(0.0F, 0.0F, 0.0F);
        rightArmRoot.setRotation(0.0F, 0.0F, 0.0F);
        rightArmRoot.x += 1.0F;
        boolean mainEmpty = entity.getItemInHand(InteractionHand.MAIN_HAND).isEmpty();

        return switch (active) {
            case CANNON_ARM -> {
                cannonArm.visible = true;
                yield true;
            }
            case MEGA_CANNON -> {
                megaCannon.visible = true;
                megaPetalTop.xRot = state.getMegaCannonTicks() > 0 ? -0.45F : -0.22F;
                megaPetalBot.xRot = -megaPetalTop.xRot;
                yield true;
            }
            case ZERO_CANNON -> {
                zeroCannon.visible = true;
                zeroOrb.yRot = ageInTicks * 0.25F;
                yield true;
            }
            case HOOK_CANNON -> {
                hookCannon.visible = true;
                yield true;
            }
            case BLADE_BUCKLER -> {
                if (mainEmpty) {
                    nanoBlade.visible = true;
                    yield true;
                }
                yield false;
            }
            default -> false;
        };
    }

    public boolean configureFirstPersonLeftArm(LivingEntity entity, Pass pass) {
        hideAll();
        if (!NanoCombatController.hasNanotechChestplate(entity)
                || !entity.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
            return false;
        }
        NanoAttachmentsComponent comp = NanoCombatController.getChestComponent(entity);
        NanoAttachmentType active = NanoCombatController.getActiveAttachment(entity);
        if (active == null || !comp.hasUnlocked(active)) {
            return false;
        }
        leftArmRoot.setPos(0.0F, 0.0F, 0.0F);
        leftArmRoot.setRotation(0.0F, 0.0F, 0.0F);

        if (active == NanoAttachmentType.BLADE_BUCKLER && pass != Pass.TRANSLUCENT) {
            physicalBuckler.visible = true;
            return true;
        }
        if (active == NanoAttachmentType.AEGIS_SHIELD) {
            if (pass == Pass.TRANSLUCENT) {
                aegisHexBarrier.visible = true;
                aegisHexBarrier.xScale = 1.0F;
                aegisHexBarrier.yScale = 1.0F;
                aegisHexBarrier.zScale = 1.0F;
                return true;
            } else {
                aegisProjector.visible = true;
                return true;
            }
        }
        return false;
    }

    private static void applySentryBob(ModelPart core, ModelPart aura, float baseY) {
        core.y = baseY;
        aura.y = baseY;
    }

    private void hideAll() {
        wingsRoot.visible = false;
        heatPulseRoot.visible = false;
        sentriesHub.visible = false;
        sentriesClearRods.visible = false;
        sentryCoreUL.visible = false;
        sentryCoreUR.visible = false;
        sentryCoreLL.visible = false;
        sentryCoreLR.visible = false;
        sentryAuraUL.visible = false;
        sentryAuraUR.visible = false;
        sentryAuraLL.visible = false;
        sentryAuraLR.visible = false;

        cannonArm.visible = false;
        megaCannon.visible = false;
        zeroCannon.visible = false;
        hookCannon.visible = false;
        nanoBlade.visible = false;

        physicalBuckler.visible = false;
        aegisProjector.visible = false;
        aegisHexBarrier.visible = false;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        backRoot.render(poseStack, buffer, packedLight, packedOverlay, color);
        rightArmRoot.render(poseStack, buffer, packedLight, packedOverlay, color);
        leftArmRoot.render(poseStack, buffer, packedLight, packedOverlay, color);
    }

    public enum Pass {
        OPAQUE,
        GLOW,
        TRANSLUCENT
    }
}
