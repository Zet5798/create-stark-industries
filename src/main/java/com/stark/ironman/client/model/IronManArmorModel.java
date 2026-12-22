package com.stark.ironman.client.model;

import com.stark.ironman.IronManMod;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.HelmetStyle;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import com.stark.ironman.suit.SuitStateAttachment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Faceted, articulated 3D Iron Man exoskeleton armor model using 0.5x high-detail child rigs
 * mapped 1:1 onto 512x512 metallic pixel-art atlases.
 * Supports distinct 3D silhouettes for Mark I Prototype, Mark II, Mark III, Mark V,
 * War Machine, Hulkbuster, and Advanced Nanotech generations.
 */
public class IronManArmorModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(IronManMod.id("ironman_armor"), "main");

    private record VisorAnimState(float progress, float lastAge) {
    }

    private static final Map<LivingEntity, VisorAnimState> VISOR_ANIM = new WeakHashMap<>();

    // Helmet parts (0.5x detail rig)
    private final ModelPart helmDetail;
    private final ModelPart helmSleek;
    private final ModelPart helmProto;
    private final ModelPart sleekFaceplate;
    private final ModelPart sleekEyeGlow;
    private final ModelPart protoFaceplate;
    private final ModelPart protoEyeGlow;
    private final ModelPart advHelmCrest;
    private final ModelPart tacticalMonocle;

    // Chest & Back parts (0.5x detail rig)
    private final ModelPart torsoDetail;
    private final ModelPart torsoSleek;
    private final ModelPart torsoProto;
    private final ModelPart markVChestRibs;
    private final ModelPart hbChestCollar;
    private final ModelPart reactorRound;
    private final ModelPart reactorTri;
    private final ModelPart reactorTriFrame;
    private final ModelPart backFlapRight;
    private final ModelPart backFlapLeft;
    private final ModelPart advBackWings;
    private final ModelPart wmTurret;
    private final ModelPart mk2BackVanes;
    private final ModelPart nanoCollarFins;
    private final ModelPart nanoSpineCrest;
    private final ModelPart backFlames;

    // Right & Left Arm parts (0.5x detail rigs)
    private final ModelPart rightArmDetail;
    private final ModelPart rightShoulderSleek;
    private final ModelPart rightShoulderProto;
    private final ModelPart rightHbShoulder;
    private final ModelPart rightMarkVShoulder;
    private final ModelPart rightWmShoulder;
    private final ModelPart rightAdvFin;
    private final ModelPart rightNanoFin;
    private final ModelPart rightMk3Pod;
    private final ModelPart rightWmGun;
    private final ModelPart rightPalmEmitter;
    private final ModelPart rightPalmFlare;

    private final ModelPart leftArmDetail;
    private final ModelPart leftShoulderSleek;
    private final ModelPart leftShoulderProto;
    private final ModelPart leftHbShoulder;
    private final ModelPart leftMarkVShoulder;
    private final ModelPart leftWmShoulder;
    private final ModelPart leftAdvFin;
    private final ModelPart leftNanoFin;
    private final ModelPart leftMk3Pod;
    private final ModelPart leftPalmEmitter;
    private final ModelPart leftPalmFlare;

    // Legs & Boots parts (0.5x detail rigs)
    private final ModelPart rightLegWrapper;
    private final ModelPart rightLegDetail;
    private final ModelPart leftLegWrapper;
    private final ModelPart leftLegDetail;
    private final ModelPart rightBootWrapper;
    private final ModelPart rightBootDetail;
    private final ModelPart rightBootProto;
    private final ModelPart rightAdvBootFin;
    private final ModelPart rightBootFlame;
    private final ModelPart leftBootWrapper;
    private final ModelPart leftBootDetail;
    private final ModelPart leftBootProto;
    private final ModelPart leftAdvBootFin;
    private final ModelPart leftBootFlame;

    public IronManArmorModel(ModelPart root) {
        super(root);

        this.helmDetail = this.head.getChild("helm_detail");
        this.helmSleek = this.helmDetail.getChild("helm_sleek");
        this.helmProto = this.helmDetail.getChild("helm_proto");
        this.sleekFaceplate = this.helmSleek.getChild("sleek_faceplate");
        this.sleekEyeGlow = this.sleekFaceplate.getChild("sleek_eye_glow");
        this.protoFaceplate = this.helmProto.getChild("proto_faceplate");
        this.protoEyeGlow = this.protoFaceplate.getChild("proto_eye_glow");
        this.advHelmCrest = this.helmSleek.getChild("adv_helm_crest");
        this.tacticalMonocle = this.sleekFaceplate.getChild("tactical_monocle");

        this.torsoDetail = this.body.getChild("torso_detail");
        this.torsoSleek = this.torsoDetail.getChild("torso_sleek");
        this.torsoProto = this.torsoDetail.getChild("torso_proto");
        this.markVChestRibs = this.torsoSleek.getChild("mark_v_chest_ribs");
        this.hbChestCollar = this.torsoSleek.getChild("hb_chest_collar");
        this.reactorRound = this.torsoSleek.getChild("reactor_round");
        this.reactorTri = this.torsoSleek.getChild("reactor_tri");
        this.reactorTriFrame = this.torsoSleek.getChild("reactor_tri_frame");
        this.backFlapRight = this.torsoSleek.getChild("back_flap_right");
        this.backFlapLeft = this.torsoSleek.getChild("back_flap_left");
        this.advBackWings = this.torsoSleek.getChild("adv_back_wings");
        this.wmTurret = this.torsoSleek.getChild("wm_turret");
        this.mk2BackVanes = this.torsoSleek.getChild("mk2_back_vanes");
        this.nanoCollarFins = this.torsoSleek.getChild("nano_collar_fins");
        this.nanoSpineCrest = this.torsoSleek.getChild("nano_spine_crest");
        this.backFlames = this.torsoSleek.getChild("back_flames");

        this.rightArmDetail = this.rightArm.getChild("right_arm_detail");
        this.rightShoulderSleek = this.rightArmDetail.getChild("right_shoulder_sleek");
        this.rightShoulderProto = this.rightArmDetail.getChild("right_shoulder_proto");
        this.rightHbShoulder = this.rightShoulderSleek.getChild("right_hb_shoulder");
        this.rightMarkVShoulder = this.rightShoulderSleek.getChild("right_mark_v_shoulder");
        this.rightWmShoulder = this.rightShoulderSleek.getChild("right_wm_shoulder");
        this.rightAdvFin = this.rightArmDetail.getChild("right_adv_fin");
        this.rightNanoFin = this.rightArmDetail.getChild("right_nano_fin");
        this.rightMk3Pod = this.rightArmDetail.getChild("right_mk3_pod");
        this.rightWmGun = this.rightArmDetail.getChild("right_wm_gun");
        this.rightPalmEmitter = this.rightArmDetail.getChild("right_palm_emitter");
        this.rightPalmFlare = this.rightArmDetail.getChild("right_palm_flare");

        this.leftArmDetail = this.leftArm.getChild("left_arm_detail");
        this.leftShoulderSleek = this.leftArmDetail.getChild("left_shoulder_sleek");
        this.leftShoulderProto = this.leftArmDetail.getChild("left_shoulder_proto");
        this.leftHbShoulder = this.leftShoulderSleek.getChild("left_hb_shoulder");
        this.leftMarkVShoulder = this.leftShoulderSleek.getChild("left_mark_v_shoulder");
        this.leftWmShoulder = this.leftShoulderSleek.getChild("left_wm_shoulder");
        this.leftAdvFin = this.leftArmDetail.getChild("left_adv_fin");
        this.leftNanoFin = this.leftArmDetail.getChild("left_nano_fin");
        this.leftMk3Pod = this.leftArmDetail.getChild("left_mk3_pod");
        this.leftPalmEmitter = this.leftArmDetail.getChild("left_palm_emitter");
        this.leftPalmFlare = this.leftArmDetail.getChild("left_palm_flare");

        this.rightLegWrapper = this.rightLeg.getChild("right_leg_wrapper");
        this.rightLegDetail = this.rightLegWrapper.getChild("right_leg_detail");
        this.leftLegWrapper = this.leftLeg.getChild("left_leg_wrapper");
        this.leftLegDetail = this.leftLegWrapper.getChild("left_leg_detail");

        this.rightBootWrapper = this.rightLeg.getChild("right_boot_wrapper");
        this.rightBootDetail = this.rightBootWrapper.getChild("right_boot_detail");
        this.rightBootProto = this.rightBootDetail.getChild("right_boot_proto");
        this.rightAdvBootFin = this.rightBootDetail.getChild("right_adv_boot_fin");
        this.rightBootFlame = this.rightBootDetail.getChild("right_boot_flame");

        this.leftBootWrapper = this.leftLeg.getChild("left_boot_wrapper");
        this.leftBootDetail = this.leftBootWrapper.getChild("left_boot_detail");
        this.leftBootProto = this.leftBootDetail.getChild("left_boot_proto");
        this.leftAdvBootFin = this.leftBootDetail.getChild("left_adv_boot_fin");
        this.leftBootFlame = this.leftBootDetail.getChild("left_boot_flame");

        applyDetailScales();
    }

    private void applyDetailScales() {
        applyDetailScales(false, false, false, false, false);
    }

    private void applyDetailScales(boolean hbHead, boolean hbChest, boolean hbLegs, boolean hbFeet, boolean sinkHelmet) {
        if (hbHead) {
            // Compact dense Hulkbuster dome tucked cleanly between the tall siege shoulders
            this.helmDetail.xScale = 0.44F;
            this.helmDetail.yScale = 0.42F;
            this.helmDetail.zScale = 0.45F;
            this.helmDetail.y = sinkHelmet ? 1.15F : 0.0F;
        } else {
            setScale(this.helmDetail, 0.5F);
            this.helmDetail.y = 0.0F;
        }

        if (hbChest) {
            this.torsoDetail.xScale = 0.60F;
            this.torsoDetail.yScale = 0.52F;
            this.torsoDetail.zScale = 0.63F;
            this.rightArmDetail.xScale = 0.62F;
            this.rightArmDetail.yScale = 0.52F;
            this.rightArmDetail.zScale = 0.62F;
            this.rightArmDetail.x = -0.85F;
            this.leftArmDetail.xScale = 0.62F;
            this.leftArmDetail.yScale = 0.52F;
            this.leftArmDetail.zScale = 0.62F;
            this.leftArmDetail.x = 0.85F;
        } else {
            setScale(this.torsoDetail, 0.5F);
            setScale(this.rightArmDetail, 0.5F);
            setScale(this.leftArmDetail, 0.5F);
            this.rightArmDetail.x = 0.0F;
            this.leftArmDetail.x = 0.0F;
        }

        if (hbLegs) {
            this.rightLegDetail.xScale = 0.59F;
            this.rightLegDetail.yScale = 0.51F;
            this.rightLegDetail.zScale = 0.61F;
            this.rightLegDetail.x = -0.25F;
            this.leftLegDetail.xScale = 0.59F;
            this.leftLegDetail.yScale = 0.51F;
            this.leftLegDetail.zScale = 0.61F;
            this.leftLegDetail.x = 0.25F;
        } else {
            setScale(this.rightLegDetail, 0.5F);
            setScale(this.leftLegDetail, 0.5F);
            this.rightLegDetail.x = 0.0F;
            this.leftLegDetail.x = 0.0F;
        }

        if (hbFeet) {
            this.rightBootDetail.xScale = 0.63F;
            this.rightBootDetail.yScale = 0.51F;
            this.rightBootDetail.zScale = 0.65F;
            this.rightBootDetail.x = -0.25F;
            this.leftBootDetail.xScale = 0.63F;
            this.leftBootDetail.yScale = 0.51F;
            this.leftBootDetail.zScale = 0.65F;
            this.leftBootDetail.x = 0.25F;
        } else {
            setScale(this.rightBootDetail, 0.5F);
            setScale(this.leftBootDetail, 0.5F);
            this.rightBootDetail.x = 0.0F;
            this.leftBootDetail.x = 0.0F;
        }
    }

    private static boolean allowsPresetSilhouetteMorph(IronManSuitTier tier) {
        return tier == IronManSuitTier.POWERED || tier == IronManSuitTier.ADVANCED;
    }

    private record TierSilhouette(
            boolean isProto,
            boolean isMarkII,
            boolean isMarkIII,
            boolean isNano,
            boolean isAdv,
            boolean isMarkV,
            boolean isWarMachine,
            boolean isHulkbuster
    ) {
        private static TierSilhouette resolve(IronManSuitTier tier, ItemStack stack) {
            SuitColorPreset preset = tier.supportsColorPresets()
                    ? SuitCustomizationHelper.getColorPreset(stack)
                    : SuitColorPreset.CLASSIC;
            boolean canMorph = allowsPresetSilhouetteMorph(tier);
            boolean proto = tier == IronManSuitTier.PROTOTYPE;
            boolean nano = tier == IronManSuitTier.NANOTECH;
            boolean adv = tier == IronManSuitTier.ADVANCED || nano;
            boolean markII = tier == IronManSuitTier.MARK_II || (canMorph && preset == SuitColorPreset.MARK_II);
            boolean markV = tier == IronManSuitTier.MARK_V || (canMorph && preset == SuitColorPreset.MARK_V);
            boolean warMachine = tier == IronManSuitTier.WAR_MACHINE || (canMorph && preset == SuitColorPreset.WAR_MACHINE);
            boolean hulkbuster = tier == IronManSuitTier.HULKBUSTER || (canMorph && preset == SuitColorPreset.HULKBUSTER);
            boolean markIII = tier == IronManSuitTier.POWERED && !markII && !markV && !warMachine && !hulkbuster;
            return new TierSilhouette(proto, markII, markIII, nano, adv, markV, warMachine, hulkbuster);
        }
    }

    private static boolean isHulkbusterPiece(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof IronManArmorItem armor)) {
            return false;
        }
        return armor.getSuitTier() == IronManSuitTier.HULKBUSTER
                || (allowsPresetSilhouetteMorph(armor.getSuitTier())
                && SuitCustomizationHelper.getColorPreset(stack) == SuitColorPreset.HULKBUSTER);
    }

    public static LayerDefinition createLayerDefinition() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);

        buildHelmet(root);
        buildTorsoAndBack(root);
        buildArm(root, true);
        buildArm(root, false);
        buildLegsAndBoots(root);

        return LayerDefinition.create(mesh, 512, 512);
    }

    private static void buildHelmet(PartDefinition root) {
        // Pure head transform anchor; all helmet shells sit cleanly outside the player's 8x8x8 head and hat layer
        PartDefinition head = root.addOrReplaceChild(
                "head",
                CubeListBuilder.create(),
                PartPose.ZERO
        );

        PartDefinition detail = head.addOrReplaceChild("helm_detail", CubeListBuilder.create(), PartPose.ZERO);

        // --- CLASSIC BEVELED IRON MAN HELMET (Mark II, Mark III, Mark V, War Machine, Hulkbuster, Advanced, Nanotech) ---
        PartDefinition sleek = detail.addOrReplaceChild(
                "helm_sleek",
                CubeListBuilder.create()
                        // Stepped beveled cranium dome cleanly clearing player head & Create Goggles
                        .texOffs(0, 200)
                        .addBox(-8.0F, -18.8F, -8.0F, 16.0F, 2.0F, 16.0F)
                        .texOffs(66, 200)
                        .addBox(-9.5F, -17.8F, -9.5F, 19.0F, 4.0F, 19.0F)
                        // Full-height side temples framing faceplate down to chin line (-17.2..+0.8)
                        .texOffs(144, 200)
                        .addBox(-9.8F, -17.2F, -9.2F, 2.0F, 18.0F, 19.0F)
                        .texOffs(144, 200).mirror()
                        .addBox(7.8F, -17.2F, -9.2F, 2.0F, 18.0F, 19.0F)
                        // Signature center crimson widow's-peak notch dipping between gold M-brow lobes
                        .texOffs(190, 200)
                        .addBox(-3.0F, -17.6F, -10.5F, 6.0F, 4.0F, 2.0F)
                        // Flush circular rotary ear comms hubs
                        .texOffs(208, 200)
                        .addBox(-10.2F, -11.5F, -2.5F, 1.0F, 5.0F, 6.0F)
                        .texOffs(208, 200).mirror()
                        .addBox(9.2F, -11.5F, -2.5F, 1.0F, 5.0F, 6.0F)
                        .texOffs(224, 200)
                        .addBox(-10.5F, -10.5F, -1.5F, 1.0F, 3.0F, 4.0F)
                        .texOffs(224, 200).mirror()
                        .addBox(9.5F, -10.5F, -1.5F, 1.0F, 3.0F, 4.0F)
                        // Solid rear skull armor & glowing neck nape collar
                        .texOffs(234, 200)
                        .addBox(-9.5F, -14.8F, 7.0F, 19.0F, 15.0F, 3.0F)
                        .texOffs(280, 200)
                        .addBox(-8.0F, -3.4F, 7.2F, 16.0F, 4.0F, 3.0F)
                        // Lower gunmetal jaw corner trim & protective crimson chinstrap rim
                        .texOffs(320, 200)
                        .addBox(-9.6F, -5.8F, -9.6F, 2.0F, 6.0F, 7.0F)
                        .texOffs(320, 200).mirror()
                        .addBox(7.6F, -5.8F, -9.6F, 2.0F, 6.0F, 7.0F)
                        .texOffs(340, 200)
                        .addBox(-7.0F, -2.4F, -9.8F, 14.0F, 3.0F, 5.0F),
                PartPose.ZERO
        );

        // Sleek low-profile crown accent ribs (Mark XLVI Advanced / Mark L Nanotech)
        sleek.addOrReplaceChild(
                "adv_helm_crest",
                CubeListBuilder.create()
                        .texOffs(380, 200)
                        .addBox(-8.6F, -19.0F, -4.0F, 1.0F, 2.0F, 10.0F)
                        .texOffs(380, 200).mirror()
                        .addBox(7.6F, -19.0F, -4.0F, 1.0F, 2.0F, 10.0F),
                PartPose.ZERO
        );

        // --- UNIFIED ICONIC IRON MAN GOLD FACEPLATE (M-brow lobes + solid faceplate + flush glowing eyes) ---
        PartDefinition sleekFp = sleek.addOrReplaceChild(
                "sleek_faceplate",
                CubeListBuilder.create()
                        // Cohesive flush main mask plate (-8..+8, -14.6..-2.6, Z=-10.4..-8.4)
                        .texOffs(0, 240)
                        .addBox(-8.0F, 0.0F, -1.0F, 16.0F, 12.0F, 2.0F)
                        // Upper forehead M-crown lobes flanking the crimson widow's-peak center dip
                        .texOffs(38, 240)
                        .addBox(-8.0F, -2.8F, -1.0F, 5.0F, 3.0F, 2.0F)
                        .texOffs(38, 240).mirror()
                        .addBox(3.0F, -2.8F, -1.0F, 5.0F, 3.0F, 2.0F)
                        // Tapered lower jawline/chin bridge meeting crimson chinstrap
                        .texOffs(54, 240)
                        .addBox(-5.0F, 11.4F, -0.8F, 10.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, -14.6F, -9.4F)
        );
        sleekFp.addOrReplaceChild(
                "sleek_eye_glow",
                CubeListBuilder.create().texOffs(80, 240).addBox(-6.0F, 3.0F, -1.05F, 12.0F, 2.0F, 1.0F),
                PartPose.ZERO
        );
        sleekFp.addOrReplaceChild(
                "tactical_monocle",
                CubeListBuilder.create().texOffs(404, 200).addBox(-6.5F, 2.5F, -2.1F, 5.0F, 3.0F, 2.0F),
                PartPose.ZERO
        );

        // --- MARK I IMPROVISED BUCKET HELMET (Visibly heavier, riveted iron & bolted collar) ---
        PartDefinition proto = detail.addOrReplaceChild(
                "helm_proto",
                CubeListBuilder.create()
                        // Heavy hammered upper bucket dome clearing player skull cleanly
                        .texOffs(0, 270)
                        .addBox(-10.0F, -18.8F, -9.6F, 20.0F, 7.0F, 19.0F)
                        // Raised center welded copper band across skull
                        .texOffs(82, 270)
                        .addBox(-2.0F, -19.4F, -10.0F, 4.0F, 8.0F, 20.0F)
                        // Heavy rear bucket plate
                        .texOffs(134, 270)
                        .addBox(-10.0F, -12.4F, 5.8F, 20.0F, 13.0F, 4.0F)
                        // Bolted side shields + chunky ear bolts
                        .texOffs(186, 270)
                        .addBox(-10.2F, -12.6F, -9.4F, 2.0F, 13.0F, 17.0F)
                        .texOffs(186, 270).mirror()
                        .addBox(8.2F, -12.6F, -9.4F, 2.0F, 13.0F, 17.0F)
                        .texOffs(228, 270)
                        .addBox(-11.4F, -10.2F, -2.0F, 2.0F, 5.0F, 5.0F)
                        .texOffs(228, 270).mirror()
                        .addBox(9.4F, -10.2F, -2.0F, 2.0F, 5.0F, 5.0F)
                        // Heavy riveted lower chin guard collar
                        .texOffs(246, 270)
                        .addBox(-9.0F, -2.4F, -9.8F, 18.0F, 3.0F, 4.0F),
                PartPose.ZERO
        );
        PartDefinition protoFp = proto.addOrReplaceChild(
                "proto_faceplate",
                CubeListBuilder.create()
                        .texOffs(294, 270)
                        .addBox(-8.5F, 0.0F, -1.6F, 17.0F, 14.0F, 3.0F)
                        .texOffs(338, 270)
                        .addBox(-9.0F, 0.8F, -2.2F, 18.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, -15.6F, -9.0F)
        );
        protoFp.addOrReplaceChild(
                "proto_eye_glow",
                CubeListBuilder.create().texOffs(382, 270).addBox(-6.0F, 4.5F, -1.65F, 12.0F, 2.0F, 1.0F),
                PartPose.ZERO
        );
    }

    private static void buildTorsoAndBack(PartDefinition root) {
        // Slim inner chassis (waists down cleanly so sculpted plates define silhouette)
        PartDefinition body = root.addOrReplaceChild(
                "body",
                CubeListBuilder.create()
                        .texOffs(36, 0)
                        .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(-0.10F)),
                PartPose.ZERO
        );

        PartDefinition detail = body.addOrReplaceChild("torso_detail", CubeListBuilder.create(), PartPose.ZERO);

        // --- SLEEK SCULPTED CHESTPLATE (Mark II / III / V / War Machine / Hulkbuster / Advanced) ---
        PartDefinition sleek = detail.addOrReplaceChild(
                "torso_sleek",
                CubeListBuilder.create()
                        // Recessed dark octagonal Arc Reactor backing well (-5.1.. -3.1, safely behind glowing core & framed by -6.1 pecs)
                        .texOffs(104, 80)
                        .addBox(-3.0F, 3.5F, -5.1F, 6.0F, 6.0F, 2.0F)
                        // Tapered articulated abdominal plates (12 -> 10 -> 11 V-taper!)
                        .texOffs(164, 80)
                        .addBox(-6.0F, 10.6F, -4.9F, 12.0F, 4.0F, 2.0F)
                        .texOffs(196, 80)
                        .addBox(-5.0F, 14.8F, -4.6F, 10.0F, 4.0F, 2.0F)
                        .texOffs(224, 80)
                        .addBox(-5.5F, 19.0F, -4.7F, 11.0F, 4.0F, 2.0F)
                        // Sculpted pelvic belt + front clasp
                        .texOffs(254, 80)
                        .addBox(-7.5F, 19.8F, -4.5F, 15.0F, 4.0F, 9.0F)
                        // Side waist oblique hydraulic pistons tying chest to pelvis
                        .texOffs(306, 80)
                        .addBox(-8.1F, 10.2F, -2.0F, 2.0F, 9.0F, 4.0F)
                        .texOffs(306, 80).mirror()
                        .addBox(6.1F, 10.2F, -2.0F, 2.0F, 9.0F, 4.0F)
                        // Lower lumbar armor + articulated spinal column
                        .texOffs(22, 108)
                        .addBox(-6.0F, 12.2F, 3.2F, 12.0F, 7.0F, 2.0F)
                        .texOffs(54, 108)
                        .addBox(-1.5F, 1.5F, 4.0F, 3.0F, 17.0F, 2.0F),
                PartPose.ZERO
        );

        // Angled clavicle collar yoke framing neck ring
        sleek.addOrReplaceChild(
                "collar_r",
                CubeListBuilder.create().texOffs(0, 80).addBox(-3.5F, -1.5F, -4.0F, 7.0F, 3.0F, 8.0F),
                PartPose.offsetAndRotation(-4.6F, 0.2F, -0.3F, 0.08F, 0.0F, -0.20F)
        );
        sleek.addOrReplaceChild(
                "collar_l",
                CubeListBuilder.create().texOffs(0, 80).mirror().addBox(-3.5F, -1.5F, -4.0F, 7.0F, 3.0F, 8.0F),
                PartPose.offsetAndRotation(4.6F, 0.2F, -0.3F, 0.08F, 0.0F, 0.20F)
        );

        // Multi-plane angled pectoral plates sculpting real chest volume around the recessed reactor pocket!
        buildPectoralHalf(sleek, true);
        buildPectoralHalf(sleek, false);

        // Contoured upper-back shoulder blade plates (scapula) flanking spine
        sleek.addOrReplaceChild(
                "scapula_r",
                CubeListBuilder.create().texOffs(0, 108).addBox(-3.5F, -4.5F, -1.0F, 7.0F, 9.0F, 2.0F),
                PartPose.offsetAndRotation(-4.8F, 6.2F, 4.2F, 0.0F, 0.14F, 0.06F)
        );
        sleek.addOrReplaceChild(
                "scapula_l",
                CubeListBuilder.create().texOffs(0, 108).mirror().addBox(-3.5F, -4.5F, -1.0F, 7.0F, 9.0F, 2.0F),
                PartPose.offsetAndRotation(4.8F, 6.2F, 4.2F, 0.0F, -0.14F, -0.06F)
        );

        // Mark V slim lamellar chest armor overlay & Hulkbuster broad collar
        sleek.addOrReplaceChild(
                "mark_v_chest_ribs",
                CubeListBuilder.create().texOffs(322, 80).addBox(-7.0F, 2.2F, -5.4F, 14.0F, 8.0F, 2.0F),
                PartPose.ZERO
        );
        PartDefinition hbCollar = sleek.addOrReplaceChild(
                "hb_chest_collar",
                CubeListBuilder.create()
                        // Heavy sternum collar shelf framing below chin & glowing upper vents
                        .texOffs(254, 80).addBox(-8.2F, 0.6F, -5.6F, 16.4F, 3.2F, 3.2F)
                        // Contoured dorsal siege dome rising cleanly behind the sunken helmet
                        .texOffs(360, 80).addBox(-7.2F, -6.8F, 2.2F, 14.4F, 8.2F, 6.2F),
                PartPose.ZERO
        );
        hbCollar.addOrReplaceChild(
                "hb_trap_r",
                CubeListBuilder.create().texOffs(360, 80).addBox(-2.8F, -3.2F, -4.2F, 5.6F, 5.8F, 8.4F),
                PartPose.offsetAndRotation(-6.6F, -1.8F, 0.4F, 0.14F, 0.0F, -0.22F)
        );
        hbCollar.addOrReplaceChild(
                "hb_trap_l",
                CubeListBuilder.create().texOffs(360, 80).mirror().addBox(-2.8F, -3.2F, -4.2F, 5.6F, 5.8F, 8.4F),
                PartPose.offsetAndRotation(6.6F, -1.8F, 0.4F, 0.14F, 0.0F, 0.22F)
        );

        // Physical recessed Arc Reactor cores (-5.65 proud of -5.1 backing well, framed inside -6.1 pec surrounds!)
        sleek.addOrReplaceChild(
                "reactor_round",
                CubeListBuilder.create().texOffs(124, 80).addBox(-2.0F, 4.5F, -5.65F, 4.0F, 4.0F, 1.0F),
                PartPose.ZERO
        );
        sleek.addOrReplaceChild(
                "reactor_tri",
                CubeListBuilder.create().texOffs(138, 80).addBox(-2.0F, 4.4F, -5.70F, 4.0F, 4.0F, 1.0F),
                PartPose.ZERO
        );
        sleek.addOrReplaceChild(
                "reactor_tri_frame",
                CubeListBuilder.create()
                        .texOffs(152, 80)
                        .addBox(-3.8F, 3.8F, -5.55F, 2.0F, 5.0F, 2.0F)
                        .texOffs(152, 80).mirror()
                        .addBox(1.8F, 3.8F, -5.55F, 2.0F, 5.0F, 2.0F),
                PartPose.ZERO
        );

        // Dual canted dorsal thruster pods & pivoting airbrake flight flaps
        sleek.addOrReplaceChild(
                "thruster_pod_r",
                CubeListBuilder.create().texOffs(68, 108).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 11.0F, 4.0F),
                PartPose.offsetAndRotation(-4.6F, 2.2F, 5.4F, 0.08F, 0.0F, -0.06F)
        );
        sleek.addOrReplaceChild(
                "thruster_pod_l",
                CubeListBuilder.create().texOffs(68, 108).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 11.0F, 4.0F),
                PartPose.offsetAndRotation(4.6F, 2.2F, 5.4F, 0.08F, 0.0F, 0.06F)
        );
        sleek.addOrReplaceChild(
                "back_flap_right",
                CubeListBuilder.create().texOffs(88, 108).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 9.0F, 1.0F),
                PartPose.offsetAndRotation(-4.4F, 2.5F, 7.6F, 0.06F, 0.0F, -0.06F)
        );
        sleek.addOrReplaceChild(
                "back_flap_left",
                CubeListBuilder.create().texOffs(88, 108).mirror().addBox(-2.0F, 0.0F, -0.5F, 4.0F, 9.0F, 1.0F),
                PartPose.offsetAndRotation(4.4F, 2.5F, 7.6F, 0.06F, 0.0F, 0.06F)
        );

        // Stage 3 swept diagonal wing-stabilizers
        PartDefinition advWings = sleek.addOrReplaceChild("adv_back_wings", CubeListBuilder.create(), PartPose.ZERO);
        advWings.addOrReplaceChild(
                "adv_wing_r",
                CubeListBuilder.create().texOffs(102, 108).addBox(-1.5F, -10.0F, -1.0F, 3.0F, 12.0F, 2.0F),
                PartPose.offsetAndRotation(-6.2F, 6.8F, 5.6F, 0.25F, -0.18F, -0.44F)
        );
        advWings.addOrReplaceChild(
                "adv_wing_l",
                CubeListBuilder.create().texOffs(102, 108).mirror().addBox(-1.5F, -10.0F, -1.0F, 3.0F, 12.0F, 2.0F),
                PartPose.offsetAndRotation(6.2F, 6.8F, 5.6F, 0.25F, 0.18F, 0.44F)
        );

        // War Machine prominent over-shoulder motorized rotary minigun turret
        sleek.addOrReplaceChild(
                "wm_turret",
                CubeListBuilder.create()
                        .texOffs(302, 108)
                        .addBox(6.2F, -7.8F, 1.5F, 4.0F, 6.0F, 6.0F)
                        .texOffs(326, 108)
                        .addBox(7.2F, -6.8F, -8.5F, 2.0F, 2.0F, 10.0F),
                PartPose.ZERO
        );

        // Mark II swept dorsal test-flight air-intake vanes
        PartDefinition mk2Vanes = sleek.addOrReplaceChild("mk2_back_vanes", CubeListBuilder.create(), PartPose.ZERO);
        mk2Vanes.addOrReplaceChild(
                "mk2_vane_r",
                CubeListBuilder.create().texOffs(68, 108).addBox(-1.2F, -5.0F, -1.0F, 2.4F, 6.0F, 2.4F),
                PartPose.offsetAndRotation(-5.2F, 2.0F, 5.8F, -0.32F, 0.0F, -0.22F)
        );
        mk2Vanes.addOrReplaceChild(
                "mk2_vane_l",
                CubeListBuilder.create().texOffs(68, 108).mirror().addBox(-1.2F, -5.0F, -1.0F, 2.4F, 6.0F, 2.4F),
                PartPose.offsetAndRotation(5.2F, 2.0F, 5.8F, -0.32F, 0.0F, 0.22F)
        );

        // Mark L Nanotech swept collar chevrons & twin-fin dorsal spine crest
        PartDefinition nanoCollar = sleek.addOrReplaceChild("nano_collar_fins", CubeListBuilder.create(), PartPose.ZERO);
        nanoCollar.addOrReplaceChild(
                "nano_collar_r",
                CubeListBuilder.create().texOffs(38, 140).addBox(-2.0F, -2.5F, -1.5F, 3.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(-6.2F, -0.4F, -1.2F, 0.22F, -0.20F, -0.36F)
        );
        nanoCollar.addOrReplaceChild(
                "nano_collar_l",
                CubeListBuilder.create().texOffs(38, 140).mirror().addBox(-1.0F, -2.5F, -1.5F, 3.0F, 4.0F, 4.0F),
                PartPose.offsetAndRotation(6.2F, -0.4F, -1.2F, 0.22F, 0.20F, 0.36F)
        );
        PartDefinition nanoSpine = sleek.addOrReplaceChild("nano_spine_crest", CubeListBuilder.create(), PartPose.ZERO);
        nanoSpine.addOrReplaceChild(
                "nano_spine_r",
                CubeListBuilder.create().texOffs(102, 108).addBox(-1.0F, -6.5F, -1.0F, 2.0F, 8.0F, 2.0F),
                PartPose.offsetAndRotation(-2.2F, 1.0F, 5.2F, 0.28F, -0.10F, -0.18F)
        );
        nanoSpine.addOrReplaceChild(
                "nano_spine_l",
                CubeListBuilder.create().texOffs(102, 108).mirror().addBox(-1.0F, -6.5F, -1.0F, 2.0F, 8.0F, 2.0F),
                PartPose.offsetAndRotation(2.2F, 1.0F, 5.2F, 0.28F, 0.10F, 0.18F)
        );

        // Dual angled dorsal plasma thruster plumes
        sleek.addOrReplaceChild(
                "back_flames",
                CubeListBuilder.create()
                        .texOffs(116, 108)
                        .addBox(-6.0F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F)
                        .texOffs(116, 108)
                        .addBox(3.0F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 13.0F, 5.8F, 0.34F, 0.0F, 0.0F)
        );

        // --- MARK I IMPROVISED INDUSTRIAL BARREL CHEST & DUAL BOILER TANKS ---
        detail.addOrReplaceChild(
                "torso_proto",
                CubeListBuilder.create()
                        // Heavy broad barrel upper iron chestplate
                        .texOffs(132, 108)
                        .addBox(-8.5F, 0.8F, -5.2F, 17.0F, 11.0F, 9.0F)
                        // Original Mk I bolted collar reactor
                        .texOffs(188, 108)
                        .addBox(-3.0F, 3.2F, -6.2F, 6.0F, 6.0F, 2.0F)
                        // Heavy belted industrial iron midsection
                        .texOffs(208, 108)
                        .addBox(-7.5F, 12.0F, -4.6F, 15.0F, 10.0F, 8.0F)
                        // Pressurized copper center tank + twin iron exhaust chimney stacks on back
                        .texOffs(258, 108)
                        .addBox(-3.0F, 2.6F, 4.0F, 6.0F, 14.0F, 4.0F)
                        .texOffs(282, 108)
                        .addBox(-7.4F, 0.5F, 4.2F, 4.0F, 15.0F, 4.0F)
                        .texOffs(282, 108).mirror()
                        .addBox(3.4F, 0.5F, 4.2F, 4.0F, 15.0F, 4.0F),
                PartPose.ZERO
        );
    }

    private static void buildPectoralHalf(PartDefinition parent, boolean right) {
        String p = right ? "pec_r_" : "pec_l_";
        float cx = right ? -5.1F : 5.1F;
        float yaw = right ? -0.18F : 0.18F;
        float roll = right ? 0.08F : -0.08F;

        PartDefinition half = parent.addOrReplaceChild(p + "group", CubeListBuilder.create(), PartPose.offsetAndRotation(cx, 5.2F, -4.6F, 0.0F, yaw, 0.0F));
        half.addOrReplaceChild(
                p + "upper",
                CubeListBuilder.create().texOffs(34, 80).mirror(!right).addBox(-3.5F, -1.5F, -1.5F, 7.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -3.2F, 0.4F, -0.22F, 0.0F, 0.0F)
        );
        half.addOrReplaceChild(
                p + "main",
                CubeListBuilder.create().texOffs(58, 80).mirror(!right).addBox(-3.5F, -3.0F, -1.5F, 7.0F, 6.0F, 3.0F),
                PartPose.ZERO
        );
        half.addOrReplaceChild(
                p + "lower",
                CubeListBuilder.create().texOffs(82, 80).mirror(!right).addBox(-3.5F, -1.5F, -1.0F, 7.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 3.2F, 0.3F, 0.26F, 0.0F, roll)
        );
    }

    private static void buildArm(PartDefinition root, boolean right) {
        String prefix = right ? "right_" : "left_";
        String rootName = right ? "right_arm" : "left_arm";
        float anchorX = right ? -5.0F : 5.0F;
        float boxX = right ? -3.0F : -1.0F;
        // Double-res arm centerline in 0.5x space: right arm = -2.0, left arm = +2.0
        float cx = right ? -2.0F : 2.0F;
        float tiltOut = right ? -0.24F : 0.24F;
        float palmPosX = cx;

        PartDefinition arm = root.addOrReplaceChild(
                rootName,
                CubeListBuilder.create()
                        .texOffs(64, 0).mirror(!right)
                        .addBox(boxX, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(-0.12F)),
                PartPose.offset(anchorX, 2.0F, 0.0F)
        );

        PartDefinition detail = arm.addOrReplaceChild(
                prefix + "arm_detail",
                CubeListBuilder.create()
                        // Contoured bicep cuff (stops cleanly above rotary elbow)
                        .texOffs(156, 140).mirror(!right)
                        .addBox(cx - 4.0F, 0.5F, -4.0F, 8.0F, 6.0F, 8.0F)
                        // Slim dark mechanical rotary elbow hinge drum
                        .texOffs(192, 140).mirror(!right)
                        .addBox(cx - 3.5F, 6.2F, -3.5F, 7.0F, 4.0F, 7.0F)
                        // Tapered forearm gauntlet shell
                        .texOffs(242, 140).mirror(!right)
                        .addBox(cx - 4.0F, 9.2F, -4.0F, 8.0F, 8.0F, 8.0F)
                        // dorsal armored forearm ridge plate
                        .texOffs(278, 140).mirror(!right)
                        .addBox(cx + (right ? -4.8F : 1.8F), 9.4F, -1.0F, 3.0F, 7.0F, 2.0F)
                        // Recessed mechanical rotary wrist actuator cuff (inset so it never Z-fights with hand shield)
                        .texOffs(292, 140).mirror(!right)
                        .addBox(cx - 3.3F, 16.5F, -3.3F, 6.6F, 1.5F, 6.6F)
                        // Sculpted back-of-hand & knuckle shield
                        .texOffs(352, 140).mirror(!right)
                        .addBox(cx - 3.6F, 17.8F, -3.6F, 7.2F, 2.8F, 7.2F),
                PartPose.ZERO
        );

        // Rear olecranon elbow blade guard
        detail.addOrReplaceChild(
                prefix + "elbow_guard",
                CubeListBuilder.create().texOffs(224, 140).mirror(!right).addBox(-2.5F, -2.0F, -1.0F, 5.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(cx, 7.8F, 3.8F, 0.22F, 0.0F, 0.0F)
        );

        // 4 individual articulated curled finger plates!
        float fingerCurl = right ? -0.14F : 0.14F;
        float fingerOffsetX = right ? -3.4F : 3.4F;
        for (int i = 0; i < 4; i++) {
            float fz = -3.0F + i * 2.0F;
            detail.addOrReplaceChild(
                    prefix + "finger_" + i,
                    CubeListBuilder.create().texOffs(384, 140).mirror(!right).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                    PartPose.offsetAndRotation(cx + fingerOffsetX * 0.72F, 19.6F, fz, 0.0F, 0.0F, fingerCurl)
            );
        }

        // Articulated 2-axis angled thumb guard on -Z inner front
        detail.addOrReplaceChild(
                prefix + "thumb",
                CubeListBuilder.create().texOffs(396, 140).mirror(!right).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(cx + (right ? 1.8F : -1.8F), 18.4F, -3.8F, -0.26F, 0.0F, right ? 0.22F : -0.22F)
        );

        // Sleek contoured layered shoulder pauldron (rotated organically over deltoid)
        PartDefinition shoulderSleek = detail.addOrReplaceChild(
                prefix + "shoulder_sleek",
                CubeListBuilder.create()
                        .texOffs(0, 140).mirror(!right)
                        .addBox(-4.0F, -2.5F, -4.5F, 8.0F, 5.0F, 9.0F)
                        .texOffs(38, 140).mirror(!right)
                        .addBox(-3.5F, -3.6F, -4.0F, 7.0F, 2.0F, 8.0F)
                        .texOffs(72, 140).mirror(!right)
                        .addBox(-4.0F, 1.5F, -4.5F, 8.0F, 3.0F, 9.0F),
                PartPose.offsetAndRotation(cx + (right ? -1.4F : 1.4F), -3.0F, 0.0F, 0.0F, 0.0F, tiltOut)
        );
        shoulderSleek.addOrReplaceChild(
                prefix + "hb_shoulder",
                CubeListBuilder.create()
                        // Non-coplanar tiered Hulkbuster dome sitting flush with zero gap
                        .texOffs(110, 140).mirror(!right).addBox(-5.6F, -4.8F, -6.0F, 11.2F, 6.1F, 12.0F)
                        .texOffs(38, 140).mirror(!right).addBox(-4.4F, -6.55F, -4.6F, 8.8F, 1.75F, 9.2F),
                PartPose.ZERO
        );
        shoulderSleek.addOrReplaceChild(
                prefix + "mark_v_shoulder",
                CubeListBuilder.create()
                        .texOffs(322, 80).mirror(!right).addBox(-4.4F, -3.2F, -4.8F, 8.8F, 2.2F, 9.6F)
                        .texOffs(322, 80).mirror(!right).addBox(-4.2F, 0.2F, -4.8F, 8.4F, 2.0F, 9.6F),
                PartPose.ZERO
        );
        shoulderSleek.addOrReplaceChild(
                prefix + "wm_shoulder",
                CubeListBuilder.create()
                        .texOffs(302, 108).mirror(!right).addBox(-4.8F, -4.4F, -5.2F, 9.6F, 4.2F, 10.4F),
                PartPose.ZERO
        );

        // Mark I heavy bolted iron industrial shoulder bell
        detail.addOrReplaceChild(
                prefix + "shoulder_proto",
                CubeListBuilder.create().texOffs(448, 140).mirror(!right).addBox(cx - 4.8F, -5.2F, -5.0F, 9.0F, 6.0F, 10.0F),
                PartPose.ZERO
        );

        // Stage 3 swept forearm blade, Mark L elongated blade fin, Mark III forearm pod, & War Machine gun
        detail.addOrReplaceChild(
                prefix + "adv_fin",
                CubeListBuilder.create().texOffs(324, 140).mirror(!right).addBox(cx + (right ? -5.4F : 3.4F), 8.5F, 0.8F, 2.0F, 8.0F, 3.0F),
                PartPose.ZERO
        );
        detail.addOrReplaceChild(
                prefix + "nano_fin",
                CubeListBuilder.create()
                        .texOffs(324, 140).mirror(!right).addBox(cx + (right ? -5.8F : 3.8F), 6.5F, 0.4F, 2.0F, 10.5F, 3.6F)
                        .texOffs(324, 140).mirror(!right).addBox(cx + (right ? -6.4F : 4.4F), 4.0F, 1.8F, 1.6F, 6.0F, 2.4F),
                PartPose.ZERO
        );
        detail.addOrReplaceChild(
                prefix + "mk3_pod",
                CubeListBuilder.create()
                        .texOffs(278, 140).mirror(!right).addBox(cx + (right ? -5.2F : 2.2F), 9.6F, -2.2F, 3.0F, 6.0F, 4.4F),
                PartPose.ZERO
        );
        if (right) {
            detail.addOrReplaceChild(
                    "right_wm_gun",
                    CubeListBuilder.create().texOffs(338, 140).addBox(cx - 5.2F, 9.6F, -4.6F, 2.0F, 7.0F, 3.0F),
                    PartPose.ZERO
            );
        }

        // Flush integrated palm repulsor lens & dynamic firing plasma halo
        detail.addOrReplaceChild(
                prefix + "palm_emitter",
                CubeListBuilder.create().texOffs(408, 140).mirror(!right).addBox(palmPosX - 2.0F, 19.6F, -2.0F, 4.0F, 1.0F, 4.0F),
                PartPose.ZERO
        );
        detail.addOrReplaceChild(
                prefix + "palm_flare",
                CubeListBuilder.create().texOffs(428, 140).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 2.0F, 4.0F),
                PartPose.offset(palmPosX, 20.6F, 0.0F)
        );
    }

    private static void buildLegsAndBoots(PartDefinition root) {
        buildLegSide(root, true);
        buildLegSide(root, false);
    }

    private static void buildLegSide(PartDefinition root, boolean right) {
        String prefix = right ? "right_" : "left_";
        String rootName = right ? "right_leg" : "left_leg";
        float pivotX = right ? -1.9F : 1.9F;
        float hipX = right ? -4.8F : 2.8F;
        float wingX = right ? -4.4F : 2.4F;
        float pipeX = right ? -5.0F : 3.0F;

        PartDefinition leg = root.addOrReplaceChild(rootName, CubeListBuilder.create(), PartPose.offset(pivotX, 12.0F, 0.0F));

        // --- LEGGINGS WRAPPER & 0.5x DOUBLE-RES THIGH + KNEE ---
        PartDefinition legWrap = leg.addOrReplaceChild(
                prefix + "leg_wrapper",
                CubeListBuilder.create()
                        .texOffs(84, 0).mirror(!right)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.10F)),
                PartPose.ZERO
        );
        PartDefinition legDetail = legWrap.addOrReplaceChild(
                prefix + "leg_detail",
                CubeListBuilder.create()
                        // Contoured thigh armor stopping above mechanical knee drum
                        .texOffs(0, 166).mirror(!right)
                        .addBox(-4.0F, 0.4F, -4.0F, 8.0F, 9.0F, 8.0F)
                        // Front femoral center bevel
                        .texOffs(36, 166).mirror(!right)
                        .addBox(-2.5F, 1.0F, -4.9F, 5.0F, 8.0F, 2.0F)
                        // Streamlined outer hip gyro pod
                        .texOffs(54, 166).mirror(!right)
                        .addBox(hipX, 0.8F, -2.5F, 2.0F, 6.0F, 5.0F)
                        // Exposed dark mechanical rotary knee hinge drum
                        .texOffs(72, 166).mirror(!right)
                        .addBox(-3.5F, 9.4F, -3.5F, 7.0F, 4.0F, 7.0F),
                PartPose.ZERO
        );
        // Tilted projecting patella knee armor shield
        legDetail.addOrReplaceChild(
                prefix + "knee_pad",
                CubeListBuilder.create().texOffs(104, 166).mirror(!right).addBox(-3.0F, -2.0F, -1.0F, 6.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 11.2F, -4.4F, -0.22F, 0.0F, 0.0F)
        );

        // --- BOOTS WRAPPER & 0.5x DOUBLE-RES SHIN, CALF SHROUD, BOOT & THRUSTER NOZZLE ---
        PartDefinition bootWrap = leg.addOrReplaceChild(
                prefix + "boot_wrapper",
                CubeListBuilder.create()
                        .texOffs(104, 0).mirror(!right)
                        .addBox(-2.0F, 7.6F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.08F, 0.15F, -0.08F)),
                PartPose.ZERO
        );
        PartDefinition bootDetail = bootWrap.addOrReplaceChild(
                prefix + "boot_detail",
                CubeListBuilder.create()
                        // Sculpted shin greave
                        .texOffs(124, 166).mirror(!right)
                        .addBox(-4.0F, 12.2F, -3.8F, 8.0F, 8.0F, 7.0F)
                        // Front angled shin ridge crest
                        .texOffs(158, 166).mirror(!right)
                        .addBox(-2.0F, 12.8F, -4.8F, 4.0F, 7.0F, 2.0F)
                        // Slim ankle rotary actuator collar
                        .texOffs(198, 166).mirror(!right)
                        .addBox(-3.5F, 19.2F, -3.0F, 7.0F, 2.0F, 6.0F)
                        // Armored boot foot + extended toe cap + sole tread
                        .texOffs(256, 166).mirror(!right)
                        .addBox(-4.0F, 20.6F, -5.8F, 8.0F, 4.0F, 9.0F)
                        // Heel stabilizer spur
                        .texOffs(294, 166).mirror(!right)
                        .addBox(-2.5F, 19.6F, 2.4F, 5.0F, 4.0F, 3.0F)
                        // Flared sole propulsion thruster nozzle bell
                        .texOffs(314, 166)
                        .addBox(-3.0F, 23.0F, -3.0F, 6.0F, 2.0F, 6.0F),
                PartPose.ZERO
        );
        // Sculpted curved rear calf thruster shroud (gives clean anatomical curve from side & rear views!)
        bootDetail.addOrReplaceChild(
                prefix + "calf_shroud",
                CubeListBuilder.create().texOffs(174, 166).mirror(!right).addBox(-3.5F, -4.0F, -1.5F, 7.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 15.8F, 3.4F, -0.14F, 0.0F, 0.0F)
        );
        // Sloped front boot instep armor bridge from ankle down to toe tip
        bootDetail.addOrReplaceChild(
                prefix + "boot_instep",
                CubeListBuilder.create().texOffs(228, 166).mirror(!right).addBox(-3.5F, -2.0F, -2.5F, 7.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 20.8F, -3.6F, 0.34F, 0.0F, 0.0F)
        );

        // Mark I heavy riveted iron boot & external copper leg canisters
        bootDetail.addOrReplaceChild(
                prefix + "boot_proto",
                CubeListBuilder.create()
                        .texOffs(342, 166).mirror(!right)
                        .addBox(pipeX, 13.0F, -1.5F, 2.0F, 8.0F, 4.0F)
                        .texOffs(410, 166).mirror(!right)
                        .addBox(-4.5F, 19.8F, -6.2F, 9.0F, 5.0F, 10.0F),
                PartPose.ZERO
        );
        // Stage 3 swept ankle winglet fin
        bootDetail.addOrReplaceChild(
                prefix + "adv_boot_fin",
                CubeListBuilder.create().texOffs(358, 166).mirror(!right).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 6.0F, 4.0F),
                PartPose.offsetAndRotation(wingX + 1.0F, 18.0F, 2.6F, 0.25F, right ? 0.22F : -0.22F, right ? 0.20F : -0.20F)
        );
        // Dual-layer plasma jet flame plume originating inside boot thruster nozzle bell
        bootDetail.addOrReplaceChild(
                prefix + "boot_flame",
                CubeListBuilder.create()
                        .texOffs(374, 166)
                        .addBox(-1.5F, 24.4F, -1.5F, 3.0F, 7.0F, 3.0F)
                        .texOffs(390, 166)
                        .addBox(-2.0F, 24.2F, -2.0F, 4.0F, 9.0F, 4.0F),
                PartPose.ZERO
        );
    }

    @Override
    public void setupAnim(
            LivingEntity entity,
            float limbSwing,
            float limbSwingAmount,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        applyLiveAnimations(entity, entity.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST, ageInTicks, 0.0F);
    }

    /**
     * Animates hinged helmet faceplate, dorsal flight flaps, thruster exhaust cones,
     * and palm repulsor charging flares without clobbering 0.5x detail scaling or ArmorStand poses.
     */
    public void applyLiveAnimations(
            LivingEntity entity,
            ItemStack renderedStack,
            EquipmentSlot slot,
            float ageInTicks,
            float partialTick
    ) {
        ItemStack chest = entity != null ? entity.getItemBySlot(EquipmentSlot.CHEST) : ItemStack.EMPTY;
        applyLiveAnimations(entity, renderedStack, slot, ageInTicks, partialTick, chest);
    }

    public void applyLiveAnimations(
            LivingEntity entity,
            ItemStack renderedStack,
            EquipmentSlot slot,
            float ageInTicks,
            float partialTick,
            ItemStack chestStackOverride
    ) {
        boolean hbPiece = isHulkbusterPiece(renderedStack);
        boolean hbChest = isHulkbusterPiece(chestStackOverride);
        applyDetailScales(
                slot == EquipmentSlot.HEAD && hbPiece,
                slot == EquipmentSlot.CHEST && hbPiece,
                slot == EquipmentSlot.LEGS && hbPiece,
                slot == EquipmentSlot.FEET && hbPiece,
                hbChest
        );

        // Hinged visor opening/closing on both Sleek & Mark I helmets (FPS & multi-slot independent)
        ItemStack helmet = slot == EquipmentSlot.HEAD
                ? renderedStack
                : (entity != null ? entity.getItemBySlot(EquipmentSlot.HEAD) : ItemStack.EMPTY);
        float targetOpen = (helmet.getItem() instanceof IronManArmorItem && IronManArmorItem.isHelmetOpen(helmet)) ? 1.0F : 0.0F;
        float openProg;
        if (entity instanceof Player) {
            VisorAnimState prev = VISOR_ANIM.get(entity);
            if (prev == null || ageInTicks < prev.lastAge()) {
                openProg = targetOpen;
                VISOR_ANIM.put(entity, new VisorAnimState(openProg, ageInTicks));
            } else {
                float dt = Math.min(2.0F, ageInTicks - prev.lastAge());
                if (dt > 0.0001F) {
                    float alpha = 1.0F - (float) Math.pow(0.02D, dt);
                    openProg = Mth.lerp(alpha, prev.progress(), targetOpen);
                    VISOR_ANIM.put(entity, new VisorAnimState(openProg, ageInTicks));
                } else {
                    openProg = prev.progress();
                }
            }
        } else {
            openProg = targetOpen;
        }
        this.sleekFaceplate.y = -14.6F - 5.3F * openProg;
        this.sleekFaceplate.z = -9.4F + 11.2F * openProg;
        this.sleekFaceplate.xRot = -1.42F * openProg;
        this.protoFaceplate.y = -15.6F - 4.4F * openProg;
        this.protoFaceplate.z = -9.0F + 14.8F * openProg;
        this.protoFaceplate.xRot = -1.54F * openProg;

        // Default sub-part poses
        this.backFlapRight.xRot = 0.06F;
        this.backFlapLeft.xRot = 0.06F;
        this.backFlames.yScale = 1.0F;
        this.rightBootFlame.yScale = 1.0F;
        this.leftBootFlame.yScale = 1.0F;
        setScale(this.reactorRound, 1.0F);
        setScale(this.reactorTri, 1.0F);
        setScale(this.rightPalmFlare, 1.0F);
        setScale(this.leftPalmFlare, 1.0F);

        if (!(entity instanceof Player player)) {
            return;
        }

        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);

        if (state.isFlightActive()) {
            float speedFactor = Math.min(1.0F, Math.abs(state.getFlightPitch()) / 55.0F);
            applyFlightLimbPose(player, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg);
            this.head.xRot -= (float) Math.toRadians(state.getFlightPitch() * 0.48F);

            float flapOpen = 0.42F + 0.38F * speedFactor + (state.isAccelerating() ? 0.18F : 0.0F);
            this.backFlapRight.xRot = flapOpen;
            this.backFlapLeft.xRot = flapOpen;

            float speedBoost = switch (state.getSpeedTier()) {
                case SuitStateAttachment.SPEED_SUPERSONIC -> 0.45F;
                case SuitStateAttachment.SPEED_CRUISE -> 0.15F;
                default -> 0.0F;
            };
            float pulse = 0.85F + speedBoost + 0.30F * Mth.sin(ageInTicks * 1.65F) + (state.isAccelerating() ? 0.45F : 0.0F);
            this.backFlames.yScale = pulse;
            this.rightBootFlame.yScale = pulse;
            this.leftBootFlame.yScale = pulse;
            float bootRadius = 1.0F + speedBoost * 0.35F;
            this.rightBootFlame.xScale = bootRadius;
            this.rightBootFlame.zScale = bootRadius;
            this.leftBootFlame.xScale = bootRadius;
            this.leftBootFlame.zScale = bootRadius;
        } else {
            this.rightBootFlame.xScale = 1.0F;
            this.rightBootFlame.zScale = 1.0F;
            this.leftBootFlame.xScale = 1.0F;
            this.leftBootFlame.zScale = 1.0F;
        }

        applyWeaponArmPose(player, this.rightArm, this.leftArm);

        int repFlash = state.getRepulsorFlashTicks();
        if (repFlash > 0) {
            float flashNorm = repFlash / 8.0F;
            if (state.isRepulsorRightHand()) {
                setScale(this.rightPalmFlare, 1.0F + 0.90F * flashNorm);
            } else {
                setScale(this.leftPalmFlare, 1.0F + 0.90F * flashNorm);
            }
        }

        int unibeamCharge = state.getUnibeamChargeTicks();
        if (unibeamCharge > 0) {
            float chargeNorm = unibeamCharge / (float) SuitStateAttachment.UNIBEAM_CHARGE_DURATION;
            setScale(this.rightPalmFlare, 1.0F + 1.15F * chargeNorm);
            setScale(this.leftPalmFlare, 1.0F + 1.15F * chargeNorm);
            setScale(this.reactorRound, 1.0F + 0.35F * chargeNorm);
            setScale(this.reactorTri, 1.0F + 0.35F * chargeNorm);
        } else if (state.getUnibeamFlashTicks() > 0) {
            float flareNorm = state.getUnibeamFlashTicks() / 12.0F;
            setScale(this.reactorRound, 1.0F + 0.60F * flareNorm);
            setScale(this.reactorTri, 1.0F + 0.60F * flareNorm);
        }
    }

    /**
     * Locks torso, arms, and legs across all three rotation axes during thruster flight so vanilla
     * walk-cycle limb swing never wobbles suit armor or mounted Nano/Heavy attachment layers.
     */
    public static void applyFlightLimbPose(
            LivingEntity entity,
            @Nullable ModelPart body,
            @Nullable ModelPart rightArm,
            @Nullable ModelPart leftArm,
            @Nullable ModelPart rightLeg,
            @Nullable ModelPart leftLeg
    ) {
        if (!(entity instanceof Player player)) {
            return;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (!state.isFlightActive()) {
            return;
        }
        float speedFactor = Math.min(1.0F, Math.abs(state.getFlightPitch()) / 55.0F);
        if (body != null) {
            body.xRot = 0.0F;
            body.yRot = 0.0F;
            body.zRot = 0.0F;
        }
        if (rightArm != null) {
            rightArm.xRot = 0.30F * speedFactor + 0.12F;
            rightArm.yRot = 0.0F;
            rightArm.zRot = 0.18F + 0.10F * speedFactor;
        }
        if (leftArm != null) {
            leftArm.xRot = 0.30F * speedFactor + 0.12F;
            leftArm.yRot = 0.0F;
            leftArm.zRot = -0.18F - 0.10F * speedFactor;
        }
        if (rightLeg != null) {
            rightLeg.xRot = 0.10F * speedFactor;
            rightLeg.yRot = 0.0F;
            rightLeg.zRot = 0.02F;
        }
        if (leftLeg != null) {
            leftLeg.xRot = 0.10F * speedFactor;
            leftLeg.yRot = 0.0F;
            leftLeg.zRot = -0.02F;
        }
    }

    /**
     * Applies repulsor/Unibeam arm-aim rotations consistently across armor and attachment layers.
     */
    public static void applyWeaponArmPose(
            LivingEntity entity,
            @Nullable ModelPart rightArm,
            @Nullable ModelPart leftArm
    ) {
        if (!(entity instanceof Player player)) {
            return;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        int repFlash = state.getRepulsorFlashTicks();
        if (repFlash > 0) {
            float aimX = -1.48F + (float) Math.toRadians(player.getXRot()) * 0.65F;
            if (state.isRepulsorRightHand() && rightArm != null) {
                rightArm.xRot = aimX;
                rightArm.yRot = -0.06F;
                rightArm.zRot = 0.0F;
            } else if (!state.isRepulsorRightHand() && leftArm != null) {
                leftArm.xRot = aimX;
                leftArm.yRot = 0.06F;
                leftArm.zRot = 0.0F;
            }
        }
        int unibeamCharge = state.getUnibeamChargeTicks();
        if (unibeamCharge > 0) {
            float chargeNorm = unibeamCharge / (float) SuitStateAttachment.UNIBEAM_CHARGE_DURATION;
            if (rightArm != null) {
                rightArm.xRot = -0.95F * chargeNorm;
                rightArm.yRot = 0.42F * chargeNorm;
                rightArm.zRot = 0.0F;
            }
            if (leftArm != null) {
                leftArm.xRot = -0.95F * chargeNorm;
                leftArm.yRot = -0.42F * chargeNorm;
                leftArm.zRot = 0.0F;
            }
        } else if (state.getUnibeamFlashTicks() > 0) {
            float flareNorm = state.getUnibeamFlashTicks() / 12.0F;
            if (rightArm != null) {
                rightArm.xRot = 0.28F * flareNorm;
                rightArm.yRot = 0.0F;
                rightArm.zRot = 0.42F * flareNorm;
            }
            if (leftArm != null) {
                leftArm.xRot = 0.28F * flareNorm;
                leftArm.yRot = 0.0F;
                leftArm.zRot = -0.42F * flareNorm;
            }
        }
    }

    /**
     * Resets humanoid limb/head/body rotations to a crisp neutral museum stance while preserving HumanoidModel joint pivots.
     */
    public void resetNeutralPose() {
        this.attackTime = 0.0F;
        this.riding = false;
        this.young = false;
        this.crouching = false;
        this.swimAmount = 0.0F;
        this.head.resetPose();
        this.body.resetPose();
        this.rightArm.resetPose();
        this.leftArm.resetPose();
        this.rightLeg.resetPose();
        this.leftLeg.resetPose();
        this.rightArm.zRot = 0.05F;
        this.leftArm.zRot = -0.05F;
    }

    /**
     * Configures slot visibility and swaps dedicated 3D geometry per generation (Mark I / II / III / V / War Machine / Hulkbuster / Advanced).
     */
    public void configureForSlot(EquipmentSlot slot, ItemStack stack, LivingEntity entity, boolean emissivePass) {
        ItemStack chestStack = slot == EquipmentSlot.CHEST
                ? stack
                : (entity != null ? entity.getItemBySlot(EquipmentSlot.CHEST) : ItemStack.EMPTY);
        configureForSlot(slot, stack, entity, emissivePass, chestStack);
    }

    public void configureForSlot(
            EquipmentSlot slot,
            ItemStack stack,
            LivingEntity entity,
            boolean emissivePass,
            ItemStack chestStackOverride
    ) {
        this.setAllVisible(false);
        this.hat.visible = false;

        IronManSuitTier tier = stack.getItem() instanceof IronManArmorItem armor ? armor.getSuitTier() : IronManSuitTier.POWERED;
        TierSilhouette shape = TierSilhouette.resolve(tier, stack);
        boolean isProto = shape.isProto();
        boolean isMarkII = shape.isMarkII();
        boolean isMarkIII = shape.isMarkIII();
        boolean isNano = shape.isNano();
        boolean isAdv = shape.isAdv();
        boolean isMarkV = shape.isMarkV();
        boolean isWarMachine = shape.isWarMachine();
        boolean isHulkbuster = shape.isHulkbuster();

        ItemStack chestStack = (chestStackOverride != null && !chestStackOverride.isEmpty())
                ? chestStackOverride
                : (slot == EquipmentSlot.CHEST ? stack : ItemStack.EMPTY);
        boolean sinkHelmet = isHulkbusterPiece(chestStack);
        applyDetailScales(
                slot == EquipmentSlot.HEAD && isHulkbuster,
                slot == EquipmentSlot.CHEST && isHulkbuster,
                slot == EquipmentSlot.LEGS && isHulkbuster,
                slot == EquipmentSlot.FEET && isHulkbuster,
                sinkHelmet
        );

        boolean flying = entity instanceof Player p && p.getData(ModAttachments.SUIT_STATE).isFlightActive();
        boolean energized = !chestStack.isEmpty() && SuitEnergyHelper.getEnergy(chestStack) > 0
                && (tier.getStage() < 2 || SuitEnergyHelper.getReactorTier(chestStack) > 0);
        int repFlash = entity instanceof Player p ? p.getData(ModAttachments.SUIT_STATE).getRepulsorFlashTicks() : 0;
        boolean repRight = entity instanceof Player p && p.getData(ModAttachments.SUIT_STATE).isRepulsorRightHand();
        boolean chargingUnibeam = entity instanceof Player p && p.getData(ModAttachments.SUIT_STATE).isChargingUnibeam();

        switch (slot) {
            case HEAD -> {
                this.head.visible = true;
                this.helmDetail.visible = true;
                this.helmProto.visible = isProto;
                this.helmSleek.visible = !isProto;
                this.advHelmCrest.visible = isAdv && !isProto;
                HelmetStyle style = SuitCustomizationHelper.getHelmetStyle(stack);
                boolean isOpen = IronManArmorItem.isHelmetOpen(stack);
                this.tacticalMonocle.visible = style == HelmetStyle.TACTICAL && !isProto;
                this.sleekEyeGlow.visible = !isOpen;
                this.protoEyeGlow.visible = !isOpen;
                applyHelmetStyleScale(style);
            }
            case CHEST -> {
                this.body.visible = true;
                this.torsoDetail.visible = true;
                this.torsoProto.visible = isProto;
                this.torsoSleek.visible = !isProto;
                this.markVChestRibs.visible = !isProto && isMarkV;
                this.hbChestCollar.visible = !isProto && isHulkbuster;

                this.reactorRound.visible = !isProto && !isAdv;
                this.reactorTri.visible = !isProto && isAdv;
                this.reactorTriFrame.visible = !isProto && isAdv;
                this.backFlapRight.visible = !isProto;
                this.backFlapLeft.visible = !isProto;
                this.advBackWings.visible = isAdv && !isProto;
                this.wmTurret.visible = isWarMachine && !isProto;
                this.mk2BackVanes.visible = isMarkII && !isProto;
                this.nanoCollarFins.visible = isNano && !isProto;
                this.nanoSpineCrest.visible = isNano && !isProto;
                this.backFlames.visible = emissivePass && flying && !isProto;

                this.rightArm.visible = true;
                this.leftArm.visible = true;
                this.rightArmDetail.visible = true;
                this.leftArmDetail.visible = true;

                this.rightShoulderProto.visible = isProto;
                this.leftShoulderProto.visible = isProto;
                this.rightShoulderSleek.visible = !isProto;
                this.leftShoulderSleek.visible = !isProto;
                this.rightHbShoulder.visible = !isProto && isHulkbuster;
                this.leftHbShoulder.visible = !isProto && isHulkbuster;
                this.rightMarkVShoulder.visible = !isProto && isMarkV;
                this.leftMarkVShoulder.visible = !isProto && isMarkV;
                this.rightWmShoulder.visible = !isProto && isWarMachine;
                this.leftWmShoulder.visible = !isProto && isWarMachine;
                this.rightAdvFin.visible = isAdv && !isNano && !isProto;
                this.leftAdvFin.visible = isAdv && !isNano && !isProto;
                this.rightNanoFin.visible = isNano && !isProto;
                this.leftNanoFin.visible = isNano && !isProto;
                this.rightMk3Pod.visible = isMarkIII && !isProto;
                this.leftMk3Pod.visible = isMarkIII && !isProto;
                this.rightWmGun.visible = isWarMachine && !isProto;

                this.rightPalmEmitter.visible = !isProto;
                this.leftPalmEmitter.visible = !isProto;
                this.rightPalmFlare.visible = emissivePass && !isProto && energized && ((repFlash > 0 && repRight) || chargingUnibeam);
                this.leftPalmFlare.visible = emissivePass && !isProto && energized && ((repFlash > 0 && !repRight) || chargingUnibeam);
            }
            case LEGS -> {
                this.rightLeg.visible = true;
                this.leftLeg.visible = true;
                this.rightLegWrapper.visible = true;
                this.leftLegWrapper.visible = true;
                this.rightBootWrapper.visible = false;
                this.leftBootWrapper.visible = false;
            }
            case FEET -> {
                this.rightLeg.visible = true;
                this.leftLeg.visible = true;
                this.rightLegWrapper.visible = false;
                this.leftLegWrapper.visible = false;
                this.rightBootWrapper.visible = true;
                this.leftBootWrapper.visible = true;
                this.rightBootProto.visible = isProto;
                this.leftBootProto.visible = isProto;
                this.rightAdvBootFin.visible = isAdv && !isProto;
                this.leftAdvBootFin.visible = isAdv && !isProto;
                this.rightBootFlame.visible = emissivePass && flying;
                this.leftBootFlame.visible = emissivePass && flying;
            }
            default -> {
            }
        }
    }

    /**
     * Configures a single sculpted armored gauntlet for first-person hand rendering.
     */
    public void configureFirstPersonArm(boolean isRightArm, ItemStack chestStack, Player player, boolean emissivePass) {
        this.setAllVisible(false);
        this.hat.visible = false;
        applyDetailScales();

        IronManSuitTier tier = chestStack.getItem() instanceof IronManArmorItem a ? a.getSuitTier() : IronManSuitTier.POWERED;
        TierSilhouette shape = TierSilhouette.resolve(tier, chestStack);
        boolean isProto = shape.isProto();
        boolean isMarkIII = shape.isMarkIII();
        boolean isNano = shape.isNano();
        boolean isAdv = shape.isAdv();
        boolean isMarkV = shape.isMarkV();
        boolean isWarMachine = shape.isWarMachine();
        boolean isHulkbuster = shape.isHulkbuster();

        SuitStateAttachment state = player != null ? player.getData(ModAttachments.SUIT_STATE) : null;
        int repFlash = state != null ? state.getRepulsorFlashTicks() : 0;
        boolean handMatchesFlash = state != null && state.isRepulsorRightHand() == isRightArm;
        int uniCharge = state != null ? state.getUnibeamChargeTicks() : 0;
        float uniScale = uniCharge > 0 ? (1.0F + 1.15F * (uniCharge / (float) SuitStateAttachment.UNIBEAM_CHARGE_DURATION)) : 1.0F;

        if (isRightArm) {
            this.rightArm.visible = true;
            this.rightArmDetail.visible = true;
            this.rightShoulderProto.visible = isProto;
            this.rightShoulderSleek.visible = !isProto;
            this.rightHbShoulder.visible = !isProto && isHulkbuster;
            this.rightMarkVShoulder.visible = !isProto && isMarkV;
            this.rightWmShoulder.visible = !isProto && isWarMachine;
            this.rightAdvFin.visible = isAdv && !isNano && !isProto;
            this.rightNanoFin.visible = isNano && !isProto;
            this.rightMk3Pod.visible = isMarkIII && !isProto;
            this.rightWmGun.visible = isWarMachine && !isProto;
            this.rightPalmEmitter.visible = !isProto;
            this.rightPalmFlare.visible = emissivePass && !isProto && ((repFlash > 0 && handMatchesFlash) || uniCharge > 0);
            float scale = Math.max(uniScale, (repFlash > 0 && handMatchesFlash) ? (1.0F + 0.90F * (repFlash / 8.0F)) : 1.0F);
            setScale(this.rightPalmFlare, scale);
        } else {
            this.leftArm.visible = true;
            this.leftArmDetail.visible = true;
            this.leftShoulderProto.visible = isProto;
            this.leftShoulderSleek.visible = !isProto;
            this.leftHbShoulder.visible = !isProto && isHulkbuster;
            this.leftMarkVShoulder.visible = !isProto && isMarkV;
            this.leftWmShoulder.visible = !isProto && isWarMachine;
            this.leftAdvFin.visible = isAdv && !isNano && !isProto;
            this.leftNanoFin.visible = isNano && !isProto;
            this.leftMk3Pod.visible = isMarkIII && !isProto;
            this.leftPalmEmitter.visible = !isProto;
            this.leftPalmFlare.visible = emissivePass && !isProto && ((repFlash > 0 && handMatchesFlash) || uniCharge > 0);
            float scale = Math.max(uniScale, (repFlash > 0 && handMatchesFlash) ? (1.0F + 0.90F * (repFlash / 8.0F)) : 1.0F);
            setScale(this.leftPalmFlare, scale);
        }
    }

    private void applyHelmetStyleScale(HelmetStyle style) {
        switch (style) {
            case ANGULAR -> setFaceplateScale(1.00F, 1.03F, 1.12F);
            case TACTICAL -> setFaceplateScale(1.03F, 0.99F, 1.08F);
            case RETRO -> setFaceplateScale(1.04F, 1.01F, 0.98F);
            default -> setFaceplateScale(1.0F, 1.0F, 1.0F);
        }
    }

    private void setFaceplateScale(float sx, float sy, float sz) {
        this.sleekFaceplate.xScale = sx;
        this.sleekFaceplate.yScale = sy;
        this.sleekFaceplate.zScale = sz;
    }

    private static void setScale(ModelPart part, float scale) {
        part.xScale = scale;
        part.yScale = scale;
        part.zScale = scale;
    }
}
