package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.stark.ironman.block.HoloTableBlock;
import com.stark.ironman.block.entity.HoloTableBlockEntity;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Renders animated Stark volumetric projections above the {@link HoloTableBlockEntity}:
 * 4/4 translucent Suit CAD wireframes, live 24-block Tactical Threat Radar, or Arc Reactor diagnostics.
 */
public class HoloTableRenderer implements BlockEntityRenderer<HoloTableBlockEntity> {
    private static final double RADAR_SCAN_RADIUS = 24.0D;
    private static final int RADAR_REFRESH_TICKS = 5;
    private static final float[][] ARC_RING_TILTS = {{22.0F, 0.0F, 1.4F}, {-28.0F, 35.0F, -1.9F}, {0.0F, -32.0F, 2.3F}};
    private static final int[] ARC_RING_COLORS = {0xCC38E8FF, 0xAAFBBF24, 0xBB74ECFF};
    private static final float[] ARC_RING_RADII = {0.42F, 0.48F, 0.54F};

    private record RadarBlip(float bx, float by, float bz, float r, float g, float b, float size) {
    }

    private record CachedRadar(long lastScanGameTime, List<RadarBlip> blips) {
    }

    private static final Map<BlockPos, CachedRadar> RADAR_CACHE = new HashMap<>();
    private static ItemStack cachedArcMk1 = ItemStack.EMPTY;
    private static ItemStack cachedArcMk2 = ItemStack.EMPTY;

    public static void clearCaches() {
        RADAR_CACHE.clear();
    }

    public HoloTableRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public AABB getRenderBoundingBox(HoloTableBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(0.75D).expandTowards(0.0D, 2.2D, 0.0D);
    }

    @Override
    public void render(
            HoloTableBlockEntity be,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        if (be.getLevel() == null) {
            return;
        }
        float time = be.getLevel().getGameTime() + partialTick;
        Direction facing = be.getBlockState().getValue(HoloTableBlock.FACING);

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));

        renderEmitterCone(poseStack, bufferSource, time);

        switch (be.getProjectionMode()) {
            case HoloTableBlockEntity.MODE_TACTICAL_RADAR -> renderTacticalRadar(be, poseStack, bufferSource, time);
            case HoloTableBlockEntity.MODE_ARC_DIAGNOSTIC -> renderArcDiagnostic(be, poseStack, bufferSource, time);
            default -> renderSuitBlueprint(be, poseStack, bufferSource, time);
        }

        poseStack.popPose();
    }

    private static void renderEmitterCone(PoseStack poseStack, MultiBufferSource bufferSource, float time) {
        VertexConsumer vc = bufferSource.getBuffer(RenderType.lines());
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();
        float lensY = 0.89F;
        float topY = 1.44F;
        float b = 0.30F;
        float t = 0.44F;
        float[][] corners = {{-b, -b}, {b, -b}, {b, b}, {-b, b}};
        float[][] topCorners = {{-t, -t}, {t, -t}, {t, t}, {-t, t}};
        for (int i = 0; i < 4; i++) {
            line(vc, pose, mat, corners[i][0], lensY, corners[i][1], topCorners[i][0], topY, topCorners[i][1],
                    0.22F, 0.88F, 1.0F, 0.45F);
        }
        SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.44F, 0.90F, 0xCC38E8FF, time);
    }

    private static void renderSuitBlueprint(
            HoloTableBlockEntity be,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            float time
    ) {
        IronManSuitTier tier = be.getProjectedTier();
        ItemStack[] suit = be.getProjectedArmorSet();
        boolean hulkbuster = tier == IronManSuitTier.HULKBUSTER;
        float scale = hulkbuster ? 0.68F : 0.60F;

        poseStack.pushPose();
        poseStack.translate(0.0D, 1.00D + Math.sin(time * 0.06D) * 0.025D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 1.4F));
        poseStack.scale(-scale, -scale, scale);
        poseStack.translate(0.0D, -1.52D, 0.0D);

        int tint = tier.getStage() >= 4 ? 0xC064F6FF : (hulkbuster ? 0xB8FFAA44 : 0xBA38E8FF);
        SuitShowcaseRendererHelper.renderStandaloneArmorHologram(
                poseStack, bufferSource, suit[0], suit[1], suit[2], suit[3], tint, time
        );
        poseStack.popPose();

        // Orbiting CAD scan & height metric rings
        float scanY = 1.02F + (float) (0.5D + 0.5D * Math.sin(time * 0.08D)) * (hulkbuster ? 1.25F : 1.05F);
        SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.46F, scanY, 0x9974ECFF, -time * 1.6F);
        SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.52F, 1.55F, 0x5538E8FF, time * 0.8F);
    }

    private static void renderTacticalRadar(
            HoloTableBlockEntity be,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            float time
    ) {
        // Horizontal radar grid rings
        SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.22F, 1.18F, 0x7738E8FF, time * 0.4F);
        SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.42F, 1.18F, 0x9938E8FF, -time * 0.4F);
        SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, 0.62F, 1.18F, 0xBB38E8FF, time * 0.4F);

        VertexConsumer vc = bufferSource.getBuffer(RenderType.lines());
        PoseStack.Pose pose = poseStack.last();
        Matrix4f mat = pose.pose();

        // Rotating radar sweep spoke
        float sweepAngle = time * 0.10F;
        line(vc, pose, mat, 0.0F, 1.18F, 0.0F,
                (float) Math.cos(sweepAngle) * 0.62F, 1.18F, (float) Math.sin(sweepAngle) * 0.62F,
                0.35F, 0.96F, 1.0F, 0.92F);

        // Plot live entities within 24 blocks normalized onto the tabletop hologram sphere (cached 5 ticks)
        long gameTime = be.getLevel().getGameTime();
        BlockPos pos = be.getBlockPos();
        CachedRadar cached = RADAR_CACHE.get(pos);
        if (cached == null || gameTime < cached.lastScanGameTime() || gameTime - cached.lastScanGameTime() >= RADAR_REFRESH_TICKS) {
            if (RADAR_CACHE.size() > 64) {
                RADAR_CACHE.clear();
            }
            double originX = pos.getX() + 0.5D;
            double originY = pos.getY() + 0.5D;
            double originZ = pos.getZ() + 0.5D;
            List<LivingEntity> targets = be.getLevel().getEntitiesOfClass(
                    LivingEntity.class,
                    new AABB(pos).inflate(RADAR_SCAN_RADIUS),
                    LivingEntity::isAlive
            );
            int limit = Math.min(36, targets.size());
            List<RadarBlip> blips = new ArrayList<>(limit);
            for (int i = 0; i < limit; i++) {
                LivingEntity entity = targets.get(i);
                double dx = (entity.getX() - originX) / RADAR_SCAN_RADIUS * 0.58D;
                double dz = (entity.getZ() - originZ) / RADAR_SCAN_RADIUS * 0.58D;
                double dy = Math.max(-0.22D, Math.min(0.45D, (entity.getY() - originY) / RADAR_SCAN_RADIUS * 0.55D));
                boolean hostile = entity instanceof Enemy;
                boolean isPlayer = entity instanceof Player;
                blips.add(new RadarBlip(
                        (float) dx,
                        1.24F + (float) dy,
                        (float) dz,
                        hostile ? 1.0F : (isPlayer ? 0.25F : 1.0F),
                        hostile ? 0.22F : (isPlayer ? 0.94F : 0.78F),
                        hostile ? 0.22F : (isPlayer ? 1.0F : 0.25F),
                        hostile ? 0.045F : 0.032F
                ));
            }
            cached = new CachedRadar(gameTime, blips);
            RADAR_CACHE.put(pos.immutable(), cached);
        }

        for (RadarBlip blip : cached.blips()) {
            float bx = blip.bx();
            float by = blip.by();
            float bz = blip.bz();
            float r = blip.r();
            float g = blip.g();
            float b = blip.b();
            float sz = blip.size();
            // Vertical telemetry stem down to radar disk + diamond marker
            line(vc, pose, mat, bx, 1.18F, bz, bx, by, bz, r, g, b, 0.55F);
            line(vc, pose, mat, bx - sz, by, bz, bx, by + sz, bz, r, g, b, 0.95F);
            line(vc, pose, mat, bx, by + sz, bz, bx + sz, by, bz, r, g, b, 0.95F);
            line(vc, pose, mat, bx + sz, by, bz, bx, by - sz, bz, r, g, b, 0.95F);
            line(vc, pose, mat, bx, by - sz, bz, bx - sz, by, bz, r, g, b, 0.95F);
        }
    }

    private static void renderArcDiagnostic(
            HoloTableBlockEntity be,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            float time
    ) {
        ItemStack stack = be.getPreviewStack();
        if (stack.isEmpty() || !(stack.getItem() instanceof com.stark.ironman.item.ArcReactorItem)) {
            if (be.getProjectedTier().getStage() >= 3) {
                if (cachedArcMk2.isEmpty()) {
                    cachedArcMk2 = new ItemStack(ModItems.ADVANCED_ARC_REACTOR.get());
                }
                stack = cachedArcMk2;
            } else {
                if (cachedArcMk1.isEmpty()) {
                    cachedArcMk1 = new ItemStack(ModItems.ARC_REACTOR.get());
                }
                stack = cachedArcMk1;
            }
        }

        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        poseStack.pushPose();
        poseStack.translate(0.0D, 1.38D + Math.sin(time * 0.08D) * 0.04D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.4F));
        poseStack.scale(0.56F, 0.56F, 0.56F);
        itemRenderer.renderStatic(
                stack,
                ItemDisplayContext.FIXED,
                LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                bufferSource,
                be.getLevel(),
                0
        );
        poseStack.popPose();

        // Three multi-axis rotating atomic containment rings around the reactor
        for (int i = 0; i < 3; i++) {
            poseStack.pushPose();
            poseStack.translate(0.0D, 1.38D, 0.0D);
            poseStack.mulPose(Axis.XP.rotationDegrees(ARC_RING_TILTS[i][0] + time * ARC_RING_TILTS[i][2]));
            poseStack.mulPose(Axis.ZP.rotationDegrees(ARC_RING_TILTS[i][1] + time * ARC_RING_TILTS[i][2] * 0.7F));
            SuitShowcaseRendererHelper.renderHoloRing(poseStack, bufferSource, ARC_RING_RADII[i], 0.0F, ARC_RING_COLORS[i], time);
            poseStack.popPose();
        }
    }

    private static void line(
            VertexConsumer vc,
            PoseStack.Pose pose,
            Matrix4f mat,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float r, float g, float b, float a
    ) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        float len = (float) Math.max(0.0001D, Math.sqrt(dx * dx + dy * dy + dz * dz));
        vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a).setNormal(pose, dx / len, dy / len, dz / len);
        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setNormal(pose, dx / len, dy / len, dz / len);
    }
}
