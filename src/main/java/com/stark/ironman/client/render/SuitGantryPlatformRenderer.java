package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.stark.ironman.IronManMod;
import com.stark.ironman.block.SuitGantryPlatformBlock;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Renders the adaptive Stark Suit Gantry Platform with:
 * <ul>
 *   <li>Neighbor-aware footprint: sleek wide bay in open 3×3 space, automatically tucking flush inside
 *       1×1 on any side bordering a wall, Charging Station, or adjacent gantry (zero overlap).</li>
 *   <li>World-scale tiled textures on all uprights, crossbars, gussets, and booms (zero UV stretching).</li>
 *   <li>Real 3D two-bone analytical IK for all 4 robotic arms so every armor piece stays physically
 *       gripped inside its jaws along non-overlapping staggered curved arcs.</li>
 *   <li>Clean linked-bay visuals: avoids duplicating adjacent ChargingStation mannequins in IDLE.</li>
 * </ul>
 */
public class SuitGantryPlatformRenderer implements BlockEntityRenderer<SuitGantryPlatformBlockEntity> {
    private static final ResourceLocation STEEL_TEX = IronManMod.id("textures/block/machine_steel.png");
    private static final ResourceLocation BRASS_TEX = IronManMod.id("textures/block/machine_brass.png");
    private static final ResourceLocation PIPE_TEX = IronManMod.id("textures/block/machine_copper_pipe.png");
    private static final ResourceLocation EMITTER_TEX = IronManMod.id("textures/block/machine_energy_pad_on.png");

    private static final float TILE_FRAME = 0.50F;
    private static final float TILE_PIPE = 0.35F;

    // Reusable scratch vectors (BlockEntityRenderer runs strictly on the single render thread)
    private static final float[] ELBOW_OUT = new float[3];
    private static final float[] WRIST_LEFT = new float[3];
    private static final float[] WRIST_RIGHT = new float[3];
    private static final float[] POS_OUT = new float[3];

    public SuitGantryPlatformRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public AABB getRenderBoundingBox(SuitGantryPlatformBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(1.15D).expandTowards(0.0D, 2.75D, 0.0D);
    }

    @Override
    public void render(
            SuitGantryPlatformBlockEntity be,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        Level level = be.getLevel();
        long gameTime = level != null ? level.getGameTime() : 0L;
        float time = gameTime + partialTick;
        BlockState state = be.getBlockState();
        Direction facing = state.hasProperty(SuitGantryPlatformBlock.FACING)
                ? state.getValue(SuitGantryPlatformBlock.FACING)
                : Direction.NORTH;

        // Detect neighboring walls / Charging Stations / gantries so each side adapts flush to avoid overlap
        BlockPos pos = be.getBlockPos();
        // Local -Z points along facing; local +Z points along facing.getOpposite() (rear)
        // Local +X is facing.getClockWise() and local -X is facing.getCounterClockWise()
        Direction rearDir = facing.getOpposite();
        Direction localPosXDir = facing.getClockWise();
        Direction localNegXDir = facing.getCounterClockWise();
        boolean tightBack = isSideOccupied(level, pos, rearDir);
        boolean tightPosX = isSideOccupied(level, pos, localPosXDir);
        boolean tightNegX = isSideOccupied(level, pos, localNegXDir);

        Phase phase = be.getPhase();
        boolean strip = be.isStripMode();
        float rawT = phase == Phase.IDLE
                ? 0.0F
                : Mth.clamp((be.getPhaseTicks() + partialTick) / Math.max(1.0F, be.getCurrentStageDuration()), 0.0F, 1.0F);
        float ease = smoothstep(rawT);
        // Equip travels 0 -> 1 (dock -> player); strip travels 1 -> 0 (player -> dock)
        float stageT = strip ? (1.0F - ease) : ease;

        boolean usingOwnBuffer = be.hasStoredPieces();
        Direction linkedDir = usingOwnBuffer ? null
                : (phase != Phase.IDLE ? be.getActiveSourceDir() : be.resolveClientPreviewDir());

        // Only read display stacks when either own buffer holds pieces OR actively transferring from a linked bay
        ItemStack head = usingOwnBuffer ? be.getInventory().getStackInSlot(SuitGantryPlatformBlockEntity.SLOT_HEAD)
                : (phase == Phase.HEAD ? be.getDisplayStackForSlot(SuitGantryPlatformBlockEntity.SLOT_HEAD) : ItemStack.EMPTY);
        ItemStack chest = usingOwnBuffer ? be.getInventory().getStackInSlot(SuitGantryPlatformBlockEntity.SLOT_CHEST)
                : (phase == Phase.CHEST ? be.getDisplayStackForSlot(SuitGantryPlatformBlockEntity.SLOT_CHEST) : ItemStack.EMPTY);
        ItemStack legs = usingOwnBuffer ? be.getInventory().getStackInSlot(SuitGantryPlatformBlockEntity.SLOT_LEGS)
                : (phase == Phase.LEGS ? be.getDisplayStackForSlot(SuitGantryPlatformBlockEntity.SLOT_LEGS) : ItemStack.EMPTY);
        ItemStack feet = usingOwnBuffer ? be.getInventory().getStackInSlot(SuitGantryPlatformBlockEntity.SLOT_FEET)
                : (phase == Phase.FEET ? be.getDisplayStackForSlot(SuitGantryPlatformBlockEntity.SLOT_FEET) : ItemStack.EMPTY);

        // Also detect Hulkbuster from a linked bay so crane/frame scale up before CHEST starts
        ItemStack refChest = chest.isEmpty() ? be.getDisplayStackForSlot(SuitGantryPlatformBlockEntity.SLOT_CHEST) : chest;
        boolean hulkbuster = refChest.getItem() instanceof IronManArmorItem a
                && a.getSuitTier() == IronManSuitTier.HULKBUSTER;
        boolean hasAnySuit = !be.getDisplayStackForSlot(SuitGantryPlatformBlockEntity.SLOT_HEAD).isEmpty()
                || !refChest.isEmpty()
                || !be.getDisplayStackForSlot(SuitGantryPlatformBlockEntity.SLOT_LEGS).isEmpty()
                || !be.getDisplayStackForSlot(SuitGantryPlatformBlockEntity.SLOT_FEET).isEmpty();

        // Adaptive envelope (tucks strictly inside [-0.46, +0.46] wherever a neighbor sits!)
        float negXEdge = tightNegX ? -0.43F : (hulkbuster ? -0.82F : -0.74F);
        float posXEdge = tightPosX ? 0.43F : (hulkbuster ? 0.82F : 0.74F);
        float archZ = tightBack ? 0.41F : (hulkbuster ? 0.68F : 0.62F);
        float topY = hulkbuster ? 2.86F : 2.48F;
        float railZ = Math.min(archZ - 0.06F, 0.36F);
        float padScale = hulkbuster ? 0.82F : 0.74F;

        float unfold = switch (phase) {
            case IDLE -> 0.0F;
            case LOCKING -> ease;
            case RETRACTING -> 1.0F - ease;
            default -> 1.0F;
        };

        boolean activeGlow = phase != Phase.IDLE;
        int glowLight = activeGlow ? LightTexture.FULL_BRIGHT : packedLight;
        int glowTint = phase == Phase.RETRACTING ? 0xFF44EE88
                : (be.isBackupSlowMode() ? 0xFFFFCC33 : (activeGlow ? 0xFF74ECFF : (hasAnySuit ? 0xFFFFBB44 : 0xFF38AACC)));

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);

        // Flush floor docking conduit pointing straight to any linked adjacent ChargingStation
        if (linkedDir != null && linkedDir.getAxis().isHorizontal()) {
            renderLinkConduit(poseStack, bufferSource, linkedDir, activeGlow, glowTint);
        }

        // Align into pad horizontal frame (+Y up, local -Z pointing out the open walk-in front)
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));

        // Grounded modular frame: connected floor rails, corner nodes, rear spine arch, diagonal gussets
        renderCornerAnchors(poseStack, bufferSource, packedLight, glowLight, glowTint);
        renderConnectedFrame(poseStack, bufferSource, packedLight, negXEdge, posXEdge, archZ, topY, railZ);

        // Dynamic dock positions tucked cleanly along rear frame (leaving open walk-in front!)
        float pieceZ = archZ - 0.14F;
        float chestDockY = hulkbuster ? 1.56F : 1.32F;
        float chestBodyY = hulkbuster ? 1.48F : 1.20F;
        float chestGripHalfX = hulkbuster ? 0.25F : 0.21F;
        float legsDockX = Math.min(posXEdge - 0.14F, 0.24F);
        float legsDockY = hulkbuster ? 0.86F : 0.78F;
        float bootsDockX = Math.max(negXEdge + 0.14F, -0.24F);
        float bootsDockY = hulkbuster ? 0.40F : 0.36F;
        float helmetDockY = topY - 0.42F;
        float helmetBodyY = hulkbuster ? 2.26F : 1.72F;
        float helmetDockZ = Math.min(archZ - 0.20F, 0.24F);

        // Compute linked-bay handoff offset in local frame when pulling from an adjacent ChargingStation
        float linkX = 0.0F;
        float linkZ = 0.0F;
        if (!usingOwnBuffer && linkedDir != null && linkedDir.getAxis().isHorizontal()) {
            int rel = relativeLocalDir(linkedDir, facing);
            if (rel == 1) {
                linkX = posXEdge - 0.06F;
            } else if (rel == -1) {
                linkX = negXEdge + 0.06F;
            } else if (rel == 2) {
                linkZ = archZ - 0.06F;
            } else {
                linkZ = -0.34F;
            }
        }

        // Shoulder anchor points mounted directly on the side rail uprights
        float lowerShoulderY = 0.56F;
        float upperShoulderY = hulkbuster ? 1.54F : 1.30F;
        float lowerL1 = tightNegX ? 0.36F : 0.48F;
        float lowerL2 = tightNegX ? 0.36F : 0.48F;
        float lowerR1 = tightPosX ? 0.36F : 0.48F;
        float lowerR2 = tightPosX ? 0.36F : 0.48F;
        float upperL1 = tightNegX ? 0.34F : 0.46F;
        float upperL2 = tightNegX ? 0.34F : 0.46F;
        float upperR1 = tightPosX ? 0.34F : 0.46F;
        float upperR2 = tightPosX ? 0.34F : 0.46F;

        // ─── 1. LOWER-LEFT ARM (BOOTS) ───
        float feetStartX = usingOwnBuffer ? bootsDockX : (linkX != 0.0F ? linkX : -0.22F);
        float feetStartZ = usingOwnBuffer ? pieceZ : (linkZ != 0.0F ? linkZ : pieceZ);
        float feetEndX = -0.17F;
        float feetEndY = 0.30F;
        float feetEndZ = 0.0F;
        float feetTargetX;
        float feetTargetY;
        float feetTargetZ;
        if (phase == Phase.FEET) {
            // 3-point curved outward arc so arm sweeps around the player's leg instead of clipping through!
            float ctrlX = (!usingOwnBuffer && linkX > 0.0F) ? 0.0F : Math.min(negXEdge + 0.08F, -0.36F);
            float ctrlZ = (!usingOwnBuffer && linkX > 0.0F) ? 0.30F : 0.06F;
            evalQuadBezier(feetStartX, bootsDockY, feetStartZ, ctrlX, 0.34F, ctrlZ, feetEndX, feetEndY, feetEndZ, stageT, POS_OUT);
            feetTargetX = POS_OUT[0];
            feetTargetY = POS_OUT[1];
            feetTargetZ = POS_OUT[2];
        } else if (usingOwnBuffer && !feet.isEmpty() && shouldShowOwnPiece(phase, strip, Phase.FEET)) {
            feetTargetX = bootsDockX - 0.14F;
            feetTargetY = bootsDockY;
            feetTargetZ = pieceZ;
        } else {
            // Parked neatly tucked back on the left rail
            feetTargetX = Math.max(negXEdge + 0.06F, negXEdge * 0.78F);
            feetTargetY = 0.42F + unfold * 0.06F;
            feetTargetZ = Math.max(0.06F, railZ - 0.10F);
        }
        solveAndRenderTwoBoneArm(poseStack, bufferSource, packedLight, glowLight, glowTint,
                negXEdge, lowerShoulderY, railZ,
                feetTargetX, feetTargetY, feetTargetZ,
                lowerL1, lowerL2,
                -0.85F, 0.15F, 0.65F,
                false, phase == Phase.FEET);
        if (phase == Phase.FEET && !feet.isEmpty()) {
            renderArmorPiece(poseStack, bufferSource, packedLight, feet, EquipmentSlot.FEET,
                    feetTargetX + 0.14F, feetTargetY, feetTargetZ, padScale, time);
        } else if (usingOwnBuffer && !feet.isEmpty() && shouldShowOwnPiece(phase, strip, Phase.FEET)) {
            renderArmorPiece(poseStack, bufferSource, packedLight, feet, EquipmentSlot.FEET,
                    bootsDockX, bootsDockY, pieceZ, padScale * 0.88F, time);
        }

        // ─── 2. LOWER-RIGHT ARM (LEGGINGS) ───
        float legsStartX = usingOwnBuffer ? legsDockX : (linkX != 0.0F ? linkX : 0.22F);
        float legsStartZ = usingOwnBuffer ? pieceZ : (linkZ != 0.0F ? linkZ : pieceZ);
        float legsEndX = 0.18F;
        float legsEndY = hulkbuster ? 0.82F : 0.72F;
        float legsEndZ = 0.0F;
        float legsTargetX;
        float legsTargetY;
        float legsTargetZ;
        if (phase == Phase.LEGS) {
            float ctrlX = (!usingOwnBuffer && linkX < 0.0F) ? 0.0F : Math.max(posXEdge - 0.08F, 0.36F);
            float ctrlZ = (!usingOwnBuffer && linkX < 0.0F) ? 0.30F : 0.06F;
            evalQuadBezier(legsStartX, legsDockY, legsStartZ, ctrlX, legsEndY + 0.06F, ctrlZ, legsEndX, legsEndY, legsEndZ, stageT, POS_OUT);
            legsTargetX = POS_OUT[0];
            legsTargetY = POS_OUT[1];
            legsTargetZ = POS_OUT[2];
        } else if (usingOwnBuffer && !legs.isEmpty() && shouldShowOwnPiece(phase, strip, Phase.LEGS)) {
            legsTargetX = legsDockX + 0.14F;
            legsTargetY = legsDockY;
            legsTargetZ = pieceZ;
        } else {
            legsTargetX = Math.min(posXEdge - 0.06F, posXEdge * 0.78F);
            legsTargetY = 0.68F + unfold * 0.06F;
            legsTargetZ = Math.max(0.06F, railZ - 0.10F);
        }
        solveAndRenderTwoBoneArm(poseStack, bufferSource, packedLight, glowLight, glowTint,
                posXEdge, lowerShoulderY, railZ,
                legsTargetX, legsTargetY, legsTargetZ,
                lowerR1, lowerR2,
                0.85F, 0.15F, 0.65F,
                false, phase == Phase.LEGS);
        if (phase == Phase.LEGS && !legs.isEmpty()) {
            renderArmorPiece(poseStack, bufferSource, packedLight, legs, EquipmentSlot.LEGS,
                    legsTargetX - 0.15F, legsTargetY, legsTargetZ, padScale, time);
        } else if (usingOwnBuffer && !legs.isEmpty() && shouldShowOwnPiece(phase, strip, Phase.LEGS)) {
            renderArmorPiece(poseStack, bufferSource, packedLight, legs, EquipmentSlot.LEGS,
                    legsDockX, legsDockY, pieceZ, padScale * 0.88F, time);
        }

        // ─── 3. UPPER HEAVY ARMS (CHESTPLATE — DUAL SYMMETRIC GRIP) ───
        float chestStartX = usingOwnBuffer ? 0.0F : linkX * 0.65F;
        float chestStartZ = usingOwnBuffer ? pieceZ : (linkZ != 0.0F ? linkZ : pieceZ);
        float chestCenterX;
        float chestCenterY;
        float chestCenterZ;
        if (phase == Phase.CHEST) {
            float ctrlZ = usingOwnBuffer ? 0.24F : Math.max(0.18F, chestStartZ * 0.5F);
            evalQuadBezier(chestStartX, chestDockY, chestStartZ, chestStartX * 0.5F, chestDockY + 0.06F, ctrlZ,
                    0.0F, chestBodyY, 0.0F, stageT, POS_OUT);
            chestCenterX = POS_OUT[0];
            chestCenterY = POS_OUT[1];
            chestCenterZ = POS_OUT[2];
            WRIST_LEFT[0] = chestCenterX - chestGripHalfX;
            WRIST_LEFT[1] = chestCenterY + 0.04F;
            WRIST_LEFT[2] = chestCenterZ;
            WRIST_RIGHT[0] = chestCenterX + chestGripHalfX;
            WRIST_RIGHT[1] = chestCenterY + 0.04F;
            WRIST_RIGHT[2] = chestCenterZ;
        } else if (usingOwnBuffer && !chest.isEmpty() && shouldShowOwnPiece(phase, strip, Phase.CHEST)) {
            chestCenterX = 0.0F;
            chestCenterY = chestDockY;
            chestCenterZ = pieceZ;
            WRIST_LEFT[0] = -chestGripHalfX;
            WRIST_LEFT[1] = chestDockY + 0.04F;
            WRIST_LEFT[2] = pieceZ;
            WRIST_RIGHT[0] = chestGripHalfX;
            WRIST_RIGHT[1] = chestDockY + 0.04F;
            WRIST_RIGHT[2] = pieceZ;
        } else {
            chestCenterX = 0.0F;
            chestCenterY = chestDockY;
            chestCenterZ = pieceZ;
            // Park wide & tucked cleanly along the rear rails so the player has an unobstructed bay
            WRIST_LEFT[0] = Math.max(negXEdge + 0.07F, -0.35F);
            WRIST_LEFT[1] = upperShoulderY - 0.06F + unfold * 0.08F;
            WRIST_LEFT[2] = Math.max(0.06F, railZ - 0.12F);
            WRIST_RIGHT[0] = Math.min(posXEdge - 0.07F, 0.35F);
            WRIST_RIGHT[1] = upperShoulderY - 0.06F + unfold * 0.08F;
            WRIST_RIGHT[2] = Math.max(0.06F, railZ - 0.12F);
        }

        solveAndRenderTwoBoneArm(poseStack, bufferSource, packedLight, glowLight, glowTint,
                negXEdge, upperShoulderY, railZ,
                WRIST_LEFT[0], WRIST_LEFT[1], WRIST_LEFT[2],
                upperL1, upperL2,
                -0.80F, 0.25F, 0.70F,
                true, phase == Phase.CHEST);
        solveAndRenderTwoBoneArm(poseStack, bufferSource, packedLight, glowLight, glowTint,
                posXEdge, upperShoulderY, railZ,
                WRIST_RIGHT[0], WRIST_RIGHT[1], WRIST_RIGHT[2],
                upperR1, upperR2,
                0.80F, 0.25F, 0.70F,
                true, phase == Phase.CHEST);

        if (!chest.isEmpty() && (phase == Phase.CHEST || (usingOwnBuffer && shouldShowOwnPiece(phase, strip, Phase.CHEST)))) {
            renderArmorPiece(poseStack, bufferSource, packedLight, chest, EquipmentSlot.CHEST,
                    chestCenterX, chestCenterY, chestCenterZ,
                    phase == Phase.CHEST ? padScale : padScale * 0.90F, time);
        }

        // ─── 4. OVERHEAD TELESCOPIC HELMET CRANE (2-stage L-path: slide forward, then lower vertically) ───
        float craneZ;
        float helmetY;
        if (phase == Phase.HEAD) {
            float slideT = smoothstep(Mth.clamp(stageT / 0.42F, 0.0F, 1.0F));
            float dropT = smoothstep(Mth.clamp((stageT - 0.42F) / 0.58F, 0.0F, 1.0F));
            craneZ = Mth.lerp(slideT, helmetDockZ, 0.0F);
            helmetY = Mth.lerp(dropT, helmetDockY, helmetBodyY);
        } else {
            craneZ = helmetDockZ;
            helmetY = helmetDockY;
        }
        float mastGripY = helmetY + (hulkbuster ? 0.24F : 0.20F);
        renderOverheadCrane(poseStack, bufferSource, packedLight, glowLight, glowTint,
                topY, craneZ, mastGripY, phase == Phase.HEAD);
        if (!head.isEmpty() && (phase == Phase.HEAD || (usingOwnBuffer && shouldShowOwnPiece(phase, strip, Phase.HEAD)))) {
            renderArmorPiece(poseStack, bufferSource, packedLight, head, EquipmentSlot.HEAD,
                    0.0F, helmetY, craneZ,
                    phase == Phase.HEAD ? padScale : padScale * 0.92F, time);
        }

        // ─── 5. Floor Hologram Rings ───
        int primaryColor;
        int secondaryColor;
        if (phase == Phase.RETRACTING) {
            primaryColor = 0xCC33EE88;
            secondaryColor = 0x8866FFAA;
        } else if (phase != Phase.IDLE) {
            primaryColor = be.isBackupSlowMode() ? 0xCCFFCC33 : 0xDD38E8FF;
            secondaryColor = be.isBackupSlowMode() ? 0x88FFE066 : 0x8874ECFF;
        } else if (hasAnySuit) {
            primaryColor = 0xBBFFAA22;
            secondaryColor = 0x77FFD055;
        } else {
            primaryColor = 0x4438AACC;
            secondaryColor = 0x2838AACC;
        }

        float ringRadius = 0.41F;
        SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, ringRadius, 0.205F, primaryColor, time);
        SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, ringRadius * 0.72F, 0.215F, secondaryColor, -time * 1.4F);
        if (phase != Phase.IDLE) {
            float maxScanH = hulkbuster ? 2.35F : 1.85F;
            float scanY = 0.26F + (float) (0.5D + 0.5D * Math.sin(time * 0.14D)) * maxScanH;
            SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, ringRadius * 0.96F, scanY, secondaryColor, time * 1.8F);
        }

        poseStack.popPose();
    }

    private static boolean shouldShowOwnPiece(Phase phase, boolean strip, Phase slotPhase) {
        if (phase == Phase.IDLE || phase == Phase.LOCKING) {
            return true;
        }
        if (phase == Phase.RETRACTING) {
            return strip;
        }
        // During equip: hide pieces already equipped; during strip: show pieces already stripped
        return strip ? (phase.getId() < slotPhase.getId()) : (phase.getId() > slotPhase.getId() ? false : phase.getId() < slotPhase.getId());
    }

    private static boolean isSideOccupied(@Nullable Level level, BlockPos pos, Direction dir) {
        if (level == null) {
            return false;
        }
        BlockPos neighbor = pos.relative(dir);
        BlockState s0 = level.getBlockState(neighbor);
        if (!s0.isAir() && !s0.canBeReplaced()) {
            return true;
        }
        BlockState s1 = level.getBlockState(neighbor.above());
        return !s1.isAir() && !s1.canBeReplaced();
    }

    private static int relativeLocalDir(Direction target, Direction facing) {
        if (target == facing.getClockWise()) {
            return 1; // +X
        }
        if (target == facing.getCounterClockWise()) {
            return -1; // -X
        }
        if (target == facing.getOpposite()) {
            return 2; // +Z (rear)
        }
        return 0; // -Z (front)
    }

    private static void renderArmorPiece(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            ItemStack stack,
            EquipmentSlot slot,
            float x, float y, float z,
            float scale,
            float time
    ) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        if (stack.getItem() instanceof IronManArmorItem) {
            poseStack.scale(-scale, -scale, scale);
            poseStack.translate(0.0D, -SuitShowcaseRendererHelper.getSlotCenterY(slot), 0.0D);
            SuitShowcaseRendererHelper.renderStandaloneArmorPiece(poseStack, bufferSource, packedLight, stack, time);
        } else {
            poseStack.scale(0.42F, 0.42F, 0.42F);
            Minecraft.getInstance().getItemRenderer().renderStatic(
                    stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY,
                    poseStack, bufferSource, null, 0
            );
        }
        poseStack.popPose();
    }

    private static void renderCornerAnchors(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int glowLight,
            int glowTint
    ) {
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                float cx = sx * 0.41F;
                float cz = sz * 0.41F;
                SuitShowcaseRendererHelper.renderTiledTexturedBox(
                        poseStack, bufferSource, STEEL_TEX,
                        cx - 0.045F, 0.16F, cz - 0.045F,
                        cx + 0.045F, 0.22F, cz + 0.045F,
                        TILE_FRAME, 0xFFFFFFFF, packedLight, false
                );
                SuitShowcaseRendererHelper.renderTiledTexturedBox(
                        poseStack, bufferSource, EMITTER_TEX,
                        cx - 0.024F, 0.22F, cz - 0.024F,
                        cx + 0.024F, 0.242F, cz + 0.024F,
                        0.12F, glowTint, glowLight, false
                );
            }
        }
    }

    private static void renderConnectedFrame(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            float negX, float posX,
            float archZ,
            float topY,
            float railZ
    ) {
        // Low grounded steel floor runners connecting the pad center flush out to both rear arch bases
        SuitShowcaseRendererHelper.renderBeamBetween(
                poseStack, bufferSource, STEEL_TEX,
                -0.42F, 0.06F, 0.40F, negX, 0.06F, archZ,
                0.055F, TILE_FRAME, 0xFFFFFFFF, packedLight
        );
        SuitShowcaseRendererHelper.renderBeamBetween(
                poseStack, bufferSource, STEEL_TEX,
                0.42F, 0.06F, 0.40F, posX, 0.06F, archZ,
                0.055F, TILE_FRAME, 0xFFFFFFFF, packedLight
        );

        // Two main vertical rear spine uprights (tiled steel + brass footplate + copper coolant line)
        float[] xs = {negX, posX};
        for (int i = 0; i < 2; i++) {
            float x = xs[i];
            float sign = i == 0 ? -1.0F : 1.0F;
            SuitShowcaseRendererHelper.renderTiledTexturedBox(
                    poseStack, bufferSource, BRASS_TEX,
                    x - 0.07F, 0.0F, archZ - 0.07F,
                    x + 0.07F, 0.16F, archZ + 0.07F,
                    TILE_FRAME, 0xFFFFFFFF, packedLight, false
            );
            SuitShowcaseRendererHelper.renderTiledTexturedBox(
                    poseStack, bufferSource, STEEL_TEX,
                    x - 0.048F, 0.16F, archZ - 0.048F,
                    x + 0.048F, topY, archZ + 0.048F,
                    TILE_FRAME, 0xFFFFFFFF, packedLight, false
            );
            // Vertical copper hydraulic pipe mounted on the back face
            SuitShowcaseRendererHelper.renderTiledTexturedBox(
                    poseStack, bufferSource, PIPE_TEX,
                    x - 0.025F, 0.18F, archZ + 0.042F,
                    x + 0.025F, topY - 0.14F, archZ + 0.072F,
                    TILE_PIPE, 0xFFFFFFFF, packedLight, false
            );
            // Side bracket rail linking upright forward to arm shoulder column
            if (Math.abs(archZ - railZ) > 0.02F) {
                SuitShowcaseRendererHelper.renderBeamBetween(
                        poseStack, bufferSource, BRASS_TEX,
                        x, 0.56F, archZ, x, 0.56F, railZ,
                        0.032F, TILE_FRAME, 0xFFFFFFFF, packedLight
                );
                SuitShowcaseRendererHelper.renderBeamBetween(
                        poseStack, bufferSource, BRASS_TEX,
                        x, 1.30F, archZ, x, 1.30F, railZ,
                        0.032F, TILE_FRAME, 0xFFFFFFFF, packedLight
                );
            }
            // Diagonal brass corner gusset supporting top crossbar
            float gx = x - sign * Math.min(0.24F, (posX - negX) * 0.25F);
            SuitShowcaseRendererHelper.renderBeamBetween(
                    poseStack, bufferSource, BRASS_TEX,
                    x, topY - 0.26F, archZ, gx, topY - 0.04F, archZ,
                    0.024F, TILE_FRAME, 0xFFFFFFFF, packedLight
            );
        }

        // Top arch crossbar (tiled horizontally!)
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, STEEL_TEX,
                negX - 0.06F, topY - 0.09F, archZ - 0.06F,
                posX + 0.06F, topY + 0.04F, archZ + 0.06F,
                TILE_FRAME, 0xFFFFFFFF, packedLight, false
        );
        // Brass power bus strip beneath top crossbar
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, BRASS_TEX,
                negX + 0.05F, topY - 0.12F, archZ - 0.03F,
                posX - 0.05F, topY - 0.085F, archZ + 0.03F,
                TILE_FRAME, 0xFFFFFFFF, packedLight, false
        );
        // Forward overhead cantilever crane rail (tiled along Z)
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, STEEL_TEX,
                -0.065F, topY - 0.08F, -0.06F,
                0.065F, topY + 0.03F, archZ + 0.04F,
                TILE_FRAME, 0xFFFFFFFF, packedLight, false
        );
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, BRASS_TEX,
                -0.045F, topY - 0.115F, -0.04F,
                0.045F, topY - 0.075F, archZ,
                TILE_FRAME, 0xFFFFFFFF, packedLight, false
        );
    }

    private static void renderOverheadCrane(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int glowLight,
            int glowTint,
            float topY,
            float craneZ,
            float mastGripY,
            boolean active
    ) {
        // Sliding carriage riding beneath the cantilever rail
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, BRASS_TEX,
                -0.095F, topY - 0.17F, craneZ - 0.095F,
                0.095F, topY - 0.07F, craneZ + 0.095F,
                TILE_FRAME, 0xFFFFFFFF, packedLight, false
        );
        // Outer upper hydraulic sleeve
        float midY = Math.max(mastGripY + 0.08F, (topY - 0.16F + mastGripY) * 0.52F);
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, STEEL_TEX,
                -0.045F, midY, craneZ - 0.045F,
                0.045F, topY - 0.15F, craneZ + 0.045F,
                TILE_FRAME, 0xFFFFFFFF, packedLight, false
        );
        // Inner lower telescopic copper piston rod
        if (midY > mastGripY + 0.01F) {
            SuitShowcaseRendererHelper.renderTiledTexturedBox(
                    poseStack, bufferSource, PIPE_TEX,
                    -0.028F, mastGripY, craneZ - 0.028F,
                    0.028F, midY + 0.02F, craneZ + 0.028F,
                    TILE_PIPE, 0xFFFFFFFF, packedLight, false
            );
        }
        // Symmetric helmet grip yoke + side pincer jaws
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, BRASS_TEX,
                -0.14F, mastGripY - 0.035F, craneZ - 0.055F,
                0.14F, mastGripY + 0.035F, craneZ + 0.055F,
                TILE_FRAME, 0xFFFFFFFF, packedLight, false
        );
        int jawLight = active ? LightTexture.FULL_BRIGHT : glowLight;
        for (int s = -1; s <= 1; s += 2) {
            float px = s * 0.13F;
            SuitShowcaseRendererHelper.renderTiledTexturedBox(
                    poseStack, bufferSource, EMITTER_TEX,
                    px - 0.018F, mastGripY - 0.10F, craneZ - 0.026F,
                    px + 0.018F, mastGripY - 0.02F, craneZ + 0.026F,
                    0.12F, glowTint, jawLight, false
            );
        }
    }

    /**
     * Analytically solves a 2-bone 3D arm using the Law of Cosines so the wrist ALWAYS lands directly
     * on the armor grip point while bending elbows outward along {@code poleDir}.
     */
    private static void solveAndRenderTwoBoneArm(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int glowLight,
            int glowTint,
            float sx, float sy, float sz,
            float tx, float ty, float tz,
            float l1, float l2,
            float poleX, float poleY, float poleZ,
            boolean heavy,
            boolean active
    ) {
        solveTwoBoneIK(sx, sy, sz, tx, ty, tz, l1, l2, poleX, poleY, poleZ, ELBOW_OUT);
        float ex = ELBOW_OUT[0];
        float ey = ELBOW_OUT[1];
        float ez = ELBOW_OUT[2];

        float upperHalf = heavy ? 0.038F : 0.028F;
        float foreHalf = heavy ? 0.030F : 0.022F;

        // Brass shoulder gimbal block
        float shR = upperHalf * 1.65F;
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, BRASS_TEX,
                sx - shR, sy - shR, sz - shR,
                sx + shR, sy + shR, sz + shR,
                TILE_FRAME, 0xFFFFFFFF, packedLight, false
        );

        // Upper steel boom + parallel copper hydraulic piston rod
        SuitShowcaseRendererHelper.renderBeamBetween(
                poseStack, bufferSource, STEEL_TEX,
                sx, sy, sz, ex, ey, ez,
                upperHalf, TILE_FRAME, 0xFFFFFFFF, packedLight
        );
        SuitShowcaseRendererHelper.renderBeamBetween(
                poseStack, bufferSource, PIPE_TEX,
                sx, sy + upperHalf * 1.35F, sz, ex, ey + upperHalf * 1.15F, ez,
                upperHalf * 0.42F, TILE_PIPE, 0xFFFFFFFF, packedLight
        );

        // Brass elbow knuckle
        float elR = upperHalf * 1.45F;
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, BRASS_TEX,
                ex - elR, ey - elR, ez - elR,
                ex + elR, ey + elR, ez + elR,
                TILE_FRAME, 0xFFFFFFFF, packedLight, false
        );

        // Forearm steel boom
        SuitShowcaseRendererHelper.renderBeamBetween(
                poseStack, bufferSource, STEEL_TEX,
                ex, ey, ez, tx, ty, tz,
                foreHalf, TILE_FRAME, 0xFFFFFFFF, packedLight
        );

        // Wrist clamp cuff + glowing emitter tip gripping the armor piece
        float wrR = foreHalf * 1.65F;
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, BRASS_TEX,
                tx - wrR, ty - wrR, tz - wrR,
                tx + wrR, ty + wrR, tz + wrR,
                TILE_FRAME, 0xFFFFFFFF, packedLight, false
        );
        float tipR = foreHalf * 0.95F;
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, EMITTER_TEX,
                tx - tipR, ty - tipR, tz - tipR,
                tx + tipR, ty + tipR, tz + tipR,
                0.12F, glowTint, active ? LightTexture.FULL_BRIGHT : glowLight, false
        );
    }

    private static void solveTwoBoneIK(
            float sx, float sy, float sz,
            float tx, float ty, float tz,
            float l1, float l2,
            float px, float py, float pz,
            float[] outElbow
    ) {
        float vx = tx - sx;
        float vy = ty - sy;
        float vz = tz - sz;
        float distRaw = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        float minD = Math.abs(l1 - l2) + 0.02F;
        float maxD = l1 + l2 - 0.02F;
        float d = Mth.clamp(distRaw < 0.001F ? minD : distRaw, minD, maxD);

        float dirX = distRaw < 0.001F ? 1.0F : vx / distRaw;
        float dirY = distRaw < 0.001F ? 0.0F : vy / distRaw;
        float dirZ = distRaw < 0.001F ? 0.0F : vz / distRaw;

        // Law of cosines: projection along shoulder->target axis (a) and perpendicular bend height (h)
        float a = (l1 * l1 - l2 * l2 + d * d) / (2.0F * d);
        float hSq = Math.max(0.0F, l1 * l1 - a * a);
        float h = (float) Math.sqrt(hSq);

        // Project pole vector orthogonal to target axis
        float dot = px * dirX + py * dirY + pz * dirZ;
        float bx = px - dot * dirX;
        float by = py - dot * dirY;
        float bz = pz - dot * dirZ;
        float bLen = (float) Math.sqrt(bx * bx + by * by + bz * bz);
        if (bLen < 0.0001F) {
            bx = 0.0F;
            by = 1.0F;
            bz = 0.0F;
        } else {
            bx /= bLen;
            by /= bLen;
            bz /= bLen;
        }

        outElbow[0] = sx + dirX * a + bx * h;
        outElbow[1] = sy + dirY * a + by * h;
        outElbow[2] = sz + dirZ * a + bz * h;
    }

    private static void evalQuadBezier(
            float x0, float y0, float z0,
            float cx, float cy, float cz,
            float x1, float y1, float z1,
            float t,
            float[] out
    ) {
        float u = 1.0F - t;
        out[0] = u * u * x0 + 2.0F * u * t * cx + t * t * x1;
        out[1] = u * u * y0 + 2.0F * u * t * cy + t * t * y1;
        out[2] = u * u * z0 + 2.0F * u * t * cz + t * t * z1;
    }

    private static void renderLinkConduit(
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            Direction linkedDir,
            boolean active,
            int tint
    ) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - linkedDir.toYRot()));
        // Flush low brass power bus bridging directly from gantry edge to the adjacent ChargingStation collar
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, BRASS_TEX,
                -0.11F, 0.0F, -0.52F,
                0.11F, 0.08F, -0.36F,
                0.25F, 0xFFFFFFFF, LightTexture.FULL_BRIGHT, false
        );
        SuitShowcaseRendererHelper.renderTiledTexturedBox(
                poseStack, bufferSource, EMITTER_TEX,
                -0.06F, 0.075F, -0.51F,
                0.06F, 0.105F, -0.38F,
                0.16F, tint, LightTexture.FULL_BRIGHT, false
        );
        poseStack.popPose();
    }

    private static float smoothstep(float t) {
        return t * t * (3.0F - 2.0F * t);
    }
}
