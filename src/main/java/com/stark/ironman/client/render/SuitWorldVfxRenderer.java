package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stark.ironman.entity.VeronicaPodEntity;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitHelper;
import com.stark.ironman.network.BeamEffectPayload;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.SuitStateAttachment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Renders world-space Unibeam volumetric laser beams, Ground Pound shockwave rings,
 * and optional Advanced Helmet hostile target lock-on brackets.
 */
public final class SuitWorldVfxRenderer {
    private static final class ActiveEffect {
        final BeamEffectPayload payload;
        int ticksRemaining;
        final int maxTicks;

        ActiveEffect(BeamEffectPayload payload, int maxTicks) {
            this.payload = payload;
            this.ticksRemaining = maxTicks;
            this.maxTicks = maxTicks;
        }
    }

    private static final int MAX_ACTIVE_EFFECTS = 128;
    private static final List<ActiveEffect> EFFECTS = new ArrayList<>();
    private static final List<Integer> CACHED_HOSTILE_IDS = new ArrayList<>();
    private static long lastHostileScanGameTime = -1L;

    private SuitWorldVfxRenderer() {
    }

    public static void clear() {
        EFFECTS.clear();
        CACHED_HOSTILE_IDS.clear();
        lastHostileScanGameTime = -1L;
    }

    public static void addEffect(BeamEffectPayload payload) {
        if (EFFECTS.size() >= MAX_ACTIVE_EFFECTS) {
            EFFECTS.removeFirst();
        }
        int duration = payload.effectType() == BeamEffectPayload.EFFECT_UNIBEAM ? 16 : 12;
        EFFECTS.add(new ActiveEffect(payload, duration));
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            EFFECTS.clear();
            return;
        }
        Iterator<ActiveEffect> it = EFFECTS.iterator();
        while (it.hasNext()) {
            ActiveEffect effect = it.next();
            effect.ticksRemaining--;
            if (effect.ticksRemaining <= 0) {
                it.remove();
            }
        }
    }

    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        Vec3 cam = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);

        // 1. Render transient Unibeams & Ground Pound shockwave rings
        if (!EFFECTS.isEmpty()) {
            VertexConsumer lineVc = buffers.getBuffer(RenderType.lines());
            Matrix4f mat = poseStack.last().pose();
            for (ActiveEffect effect : EFFECTS) {
                float progress = Math.max(0.0F, Math.min(1.0F, 1.0F - (effect.ticksRemaining - partialTick) / effect.maxTicks));
                float alpha = Math.max(0.15F, 1.0F - progress);
                BeamEffectPayload p = effect.payload;
                if (p.effectType() == BeamEffectPayload.EFFECT_UNIBEAM) {
                    renderUnibeamLines(lineVc, mat, p, alpha);
                } else if (p.effectType() == BeamEffectPayload.EFFECT_GROUND_POUND_RING) {
                    renderShockwaveRing(lineVc, mat, p.startX(), p.startY(), p.startZ(), p.radius() * progress, alpha);
                }
            }
        }

        // 2. Render Veronica orbital drop ground target holograms, Mach shock cones, & Unibeam charge arcs
        VertexConsumer lineVc = buffers.getBuffer(RenderType.lines());
        Matrix4f mat = poseStack.last().pose();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof VeronicaPodEntity pod && pod.isAlive()) {
                renderVeronicaDropHologram(lineVc, mat, pod, partialTick);
            }
        }
        for (Player worldPlayer : mc.level.players()) {
            if (!worldPlayer.isAlive() || worldPlayer.isSpectator()) {
                continue;
            }
            SuitStateAttachment pState = worldPlayer.getData(ModAttachments.SUIT_STATE);
            if (pState.isFlightActive()
                    && pState.getSpeedTier() == SuitStateAttachment.SPEED_SUPERSONIC
                    && (pState.isAccelerating() || worldPlayer.getDeltaMovement().lengthSqr() > 0.36D)) {
                renderMachShockCone(lineVc, mat, mc, worldPlayer, pState, partialTick);
            }
            if (pState.isChargingUnibeam()) {
                renderUnibeamChargeFilaments(lineVc, mat, worldPlayer, pState, partialTick);
            }
        }

        // 3. Render enhanced helmet hostile target highlighting brackets (Stage 3+ helmets)
        var helmetTier = IronManSuitHelper.getPieceTier(mc.player, EquipmentSlot.HEAD);
        SuitStateAttachment state = mc.player.getData(ModAttachments.SUIT_STATE);
        if (helmetTier.isPresent()
                && helmetTier.get().hasEnhancedTargeting()
                && state.isHudEnabled()
                && state.isHostileHighlightEnabled()
                && !IronManArmorItem.isHelmetOpen(mc.player.getItemBySlot(EquipmentSlot.HEAD))) {
            renderHostileBrackets(poseStack, buffers, mc, state.getLockedTargetEntityId(), partialTick);
        }

        poseStack.popPose();
        buffers.endBatch(RenderType.lines());
    }

    private static void renderVeronicaDropHologram(
            VertexConsumer vc,
            Matrix4f mat,
            VeronicaPodEntity pod,
            float partialTick
    ) {
        Vec3 target = pod.getSyncedTargetPos();
        double gy = target.y + 0.04D;
        double podY = Mth.lerp(partialTick, pod.yo, pod.getY());
        float dropFrac = Mth.clamp((float) ((podY - gy) / 30.0D), 0.0F, 1.0F);
        float time = pod.tickCount + partialTick;

        // Contracting Crimson hazard circle
        float outerRad = 1.25F + dropFrac * 2.15F;
        renderCircle(vc, mat, target.x, gy, target.z, outerRad, 32, 0.0F, 1.0F, 0.22F, 0.20F, 0.92F);

        // Counter-rotating segmented Gold orbital lock arcs & cardinal brackets
        float midRad = 1.55F;
        int segs = 24;
        float rot = time * 0.08F;
        for (int i = 0; i < segs; i += 2) {
            double a0 = rot + (Math.PI * 2.0D * i) / segs;
            double a1 = rot + (Math.PI * 2.0D * (i + 1)) / segs;
            drawLineCoords(vc, mat,
                    target.x + Math.cos(a0) * midRad, gy + 0.02D, target.z + Math.sin(a0) * midRad,
                    target.x + Math.cos(a1) * midRad, gy + 0.02D, target.z + Math.sin(a1) * midRad,
                    1.0F, 0.78F, 0.22F, 0.90F);
        }
        for (int i = 0; i < 4; i++) {
            double ang = -rot * 1.4F + i * (Math.PI * 0.5D);
            double rIn = 0.72D + dropFrac * 0.35D;
            double rOut = rIn + 0.55D;
            drawLineCoords(vc, mat,
                    target.x + Math.cos(ang) * rIn, gy + 0.03D, target.z + Math.sin(ang) * rIn,
                    target.x + Math.cos(ang) * rOut, gy + 0.03D, target.z + Math.sin(ang) * rOut,
                    0.28F, 0.94F, 1.0F, 0.92F);
        }

        // Inner cyan bullseye + 4 vertical drop guide rails
        renderCircle(vc, mat, target.x, gy + 0.03D, target.z, 0.62F, 18, 0.0F, 0.28F, 0.94F, 1.0F, 0.92F);
        double topRailY = Math.max(gy + 1.5D, podY);
        for (int i = 0; i < 4; i++) {
            double ang = Math.PI * 0.25D + i * Math.PI * 0.5D;
            double rx = target.x + Math.cos(ang) * 0.82D;
            double rz = target.z + Math.sin(ang) * 0.82D;
            drawLineCoords(vc, mat, rx, gy, rz, rx, topRailY, rz, 1.0F, 0.32F, 0.24F, 0.38F);
        }
        float pulseH = (float) ((time * 0.45D) % Math.max(2.0D, Math.min(18.0D, topRailY - gy)));
        renderCircle(vc, mat, target.x, gy + pulseH, target.z, 0.86F, 20, 0.0F, 1.0F, 0.76F, 0.24F, 0.68F);
    }

    private static void renderMachShockCone(
            VertexConsumer vc,
            Matrix4f mat,
            Minecraft mc,
            Player player,
            SuitStateAttachment state,
            float partialTick
    ) {
        boolean firstPersonSelf = player == mc.player && mc.options.getCameraType().isFirstPerson();
        double px = Mth.lerp(partialTick, player.xo, player.getX());
        double py = Mth.lerp(partialTick, player.yo, player.getY()) + 0.95D * player.getScale();
        double pz = Mth.lerp(partialTick, player.zo, player.getZ());

        Vec3 vel = player.getDeltaMovement();
        float bodyYaw = Mth.lerp(partialTick, player.yBodyRotO, player.yBodyRot);
        Vec3 forward = vel.lengthSqr() > 0.04D
                ? vel.normalize()
                : Vec3.directionFromRotation(state.getFlightPitch(), bodyYaw).normalize();
        Vec3 up = Math.abs(forward.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = forward.cross(up).normalize();
        Vec3 ortho = right.cross(forward).normalize();

        // Keep vertex nose slightly behind eyes in 1st person so the Mach vapor cone trails visibly on edges without blurring crosshair
        double apexBack = firstPersonSelf ? 0.35D : -0.65D;
        Vec3 apex = new Vec3(px, py, pz).subtract(forward.scale(apexBack));
        float time = player.tickCount + partialTick;
        float pulse = 0.88F + 0.12F * Mth.sin(time * 0.75F);
        double coneLen = 2.05D * player.getScale();
        double rimRad = 1.18D * player.getScale() * pulse;
        Vec3 rimCenter = apex.subtract(forward.scale(coneLen));
        Vec3 midCenter = apex.subtract(forward.scale(coneLen * 0.52D));

        int ribs = 14;
        float alpha = firstPersonSelf ? 0.22F : 0.34F;
        Vec3 prevRim = null;
        Vec3 prevMid = null;
        Vec3 firstRim = null;
        Vec3 firstMid = null;
        for (int i = 0; i < ribs; i++) {
            double ang = (Math.PI * 2.0D * i) / ribs + time * 0.06D;
            Vec3 radial = right.scale(Math.cos(ang)).add(ortho.scale(Math.sin(ang)));
            Vec3 rimPt = rimCenter.add(radial.scale(rimRad));
            Vec3 midPt = midCenter.add(radial.scale(rimRad * 0.55D));
            drawLine(vc, mat, apex, rimPt, 0.86F, 0.97F, 1.0F, alpha);
            if (prevRim != null) {
                drawLine(vc, mat, prevRim, rimPt, 0.78F, 0.95F, 1.0F, alpha * 1.1F);
                drawLine(vc, mat, prevMid, midPt, 0.92F, 0.99F, 1.0F, alpha * 0.95F);
            } else {
                firstRim = rimPt;
                firstMid = midPt;
            }
            prevRim = rimPt;
            prevMid = midPt;
        }
        if (prevRim != null) {
            drawLine(vc, mat, prevRim, firstRim, 0.78F, 0.95F, 1.0F, alpha * 1.1F);
            drawLine(vc, mat, prevMid, firstMid, 0.92F, 0.99F, 1.0F, alpha * 0.95F);
        }
    }

    private static void renderUnibeamChargeFilaments(
            VertexConsumer vc,
            Matrix4f mat,
            Player player,
            SuitStateAttachment state,
            float partialTick
    ) {
        float chargeFrac = Mth.clamp(
                (state.getUnibeamChargeTicks() + partialTick) / SuitStateAttachment.UNIBEAM_CHARGE_DURATION,
                0.05F,
                1.0F
        );
        double px = Mth.lerp(partialTick, player.xo, player.getX());
        double py = Mth.lerp(partialTick, player.yo, player.getY()) + 1.25D * player.getScale();
        double pz = Mth.lerp(partialTick, player.zo, player.getZ());
        Vec3 forward = player.getViewVector(partialTick).normalize();
        Vec3 up = Math.abs(forward.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 right = forward.cross(up).normalize();
        Vec3 ortho = right.cross(forward).normalize();
        Vec3 core = new Vec3(px, py, pz).add(forward.scale(0.28D * player.getScale()));

        float time = player.tickCount + partialTick;
        int arcs = 8;
        for (int i = 0; i < arcs; i++) {
            double ang = (Math.PI * 2.0D * i) / arcs + time * 0.45D;
            double spread = (0.72D - 0.52D * chargeFrac) * player.getScale();
            Vec3 outer = core.add(right.scale(Math.cos(ang) * spread))
                    .add(ortho.scale(Math.sin(ang) * spread))
                    .add(forward.scale(0.18D));
            Vec3 mid = core.lerp(outer, 0.5D)
                    .add(right.scale(Math.sin(ang * 2.0D + time) * 0.09D))
                    .add(ortho.scale(Math.cos(ang * 2.0D - time) * 0.09D));
            drawLine(vc, mat, outer, mid, 0.35F, 0.95F, 1.0F, 0.85F);
            drawLine(vc, mat, mid, core, 1.0F, 0.98F, 1.0F, 0.95F);
        }
    }

    private static void renderCircle(
            VertexConsumer vc,
            Matrix4f mat,
            double cx,
            double cy,
            double cz,
            float radius,
            int segs,
            float rotOffset,
            float r,
            float g,
            float b,
            float alpha
    ) {
        for (int i = 0; i < segs; i++) {
            double a0 = rotOffset + (Math.PI * 2.0D * i) / segs;
            double a1 = rotOffset + (Math.PI * 2.0D * (i + 1)) / segs;
            drawLineCoords(vc, mat,
                    cx + Math.cos(a0) * radius, cy, cz + Math.sin(a0) * radius,
                    cx + Math.cos(a1) * radius, cy, cz + Math.sin(a1) * radius,
                    r, g, b, alpha);
        }
    }

    private static void renderUnibeamLines(VertexConsumer vc, Matrix4f mat, BeamEffectPayload p, float alpha) {
        Vec3 start = new Vec3(p.startX(), p.startY(), p.startZ());
        Vec3 end = new Vec3(p.endX(), p.endY(), p.endZ());
        double length = Math.max(0.1D, start.distanceTo(end));
        Vec3 dir = end.subtract(start).normalize();
        Vec3 up = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = dir.cross(up).normalize();
        Vec3 ortho = right.cross(dir).normalize();

        // Multi-strand blinding white-hot central core
        drawLine(vc, mat, start, end, 1.0F, 1.0F, 1.0F, alpha);
        int coreStrands = 6;
        double coreRad = 0.08D * alpha;
        for (int i = 0; i < coreStrands; i++) {
            double a = (Math.PI * 2.0D * i) / coreStrands;
            Vec3 off = right.scale(Math.cos(a) * coreRad).add(ortho.scale(Math.sin(a) * coreRad));
            drawLine(vc, mat, start.add(off), end.add(off), 0.85F, 0.98F, 1.0F, alpha);
        }

        // Outer cyan halo strands + spiral energy helices
        int strands = 10;
        double rad = p.radius() * 0.42D * alpha;
        for (int i = 0; i < strands; i++) {
            double angle = (Math.PI * 2.0D * i) / strands;
            Vec3 offset = right.scale(Math.cos(angle) * rad).add(ortho.scale(Math.sin(angle) * rad));
            drawLine(vc, mat, start.add(offset), end.add(offset), 0.25F, 0.88F, 1.0F, alpha * 0.85F);
        }

        // Dual helical plasma spirals wrapping down the beam
        int steps = Math.min(48, Math.max(12, (int) (length * 2.0D)));
        double phase = (1.0F - alpha) * 10.0D;
        for (int h = 0; h < 2; h++) {
            double hOff = h * Math.PI;
            double prevX = 0.0D, prevY = 0.0D, prevZ = 0.0D;
            for (int s = 0; s <= steps; s++) {
                double t = (double) s / steps;
                double ang = t * Math.PI * 6.0D + phase + hOff;
                double r = p.radius() * (0.30D + 0.20D * Math.sin(t * Math.PI)) * alpha;
                double ca = Math.cos(ang) * r;
                double sa = Math.sin(ang) * r;
                double px = start.x + dir.x * (t * length) + right.x * ca + ortho.x * sa;
                double py = start.y + dir.y * (t * length) + right.y * ca + ortho.y * sa;
                double pz = start.z + dir.z * (t * length) + right.z * ca + ortho.z * sa;
                if (s > 0) {
                    drawLineCoords(vc, mat, prevX, prevY, prevZ, px, py, pz, 0.45F, 0.95F, 1.0F, alpha * 0.9F);
                }
                prevX = px;
                prevY = py;
                prevZ = pz;
            }
        }
    }

    private static void renderShockwaveRing(VertexConsumer vc, Matrix4f mat, double cx, double cy, double cz, float radius, float alpha) {
        renderCircle(vc, mat, cx, cy, cz, radius, 28, 0.0F, 0.35F, 0.92F, 1.0F, alpha);
    }

    private static void renderHostileBrackets(
            PoseStack poseStack,
            MultiBufferSource buffers,
            Minecraft mc,
            int lockedId,
            float partialTick
    ) {
        long gameTime = mc.level.getGameTime();
        if (lastHostileScanGameTime < 0L || gameTime < lastHostileScanGameTime || gameTime - lastHostileScanGameTime >= 3L) {
            CACHED_HOSTILE_IDS.clear();
            AABB scan = mc.player.getBoundingBox().inflate(32.0D);
            List<LivingEntity> entities = mc.level.getEntitiesOfClass(
                    LivingEntity.class, scan, e -> e != mc.player && e.isAlive() && (e instanceof Enemy || e.getId() == lockedId)
            );
            for (LivingEntity entity : entities) {
                CACHED_HOSTILE_IDS.add(entity.getId());
            }
            lastHostileScanGameTime = gameTime;
        }
        if (CACHED_HOSTILE_IDS.isEmpty() && lockedId < 0) {
            return;
        }
        VertexConsumer vc = buffers.getBuffer(RenderType.lines());
        Matrix4f mat = poseStack.last().pose();
        boolean drewLocked = false;
        for (int i = 0; i < CACHED_HOSTILE_IDS.size(); i++) {
            int id = CACHED_HOSTILE_IDS.get(i);
            Entity e = mc.level.getEntity(id);
            if (!(e instanceof LivingEntity entity) || !entity.isAlive()) {
                continue;
            }
            boolean locked = (id == lockedId);
            if (locked) {
                drewLocked = true;
            }
            double ix = Mth.lerp(partialTick, entity.xo, entity.getX()) - entity.getX();
            double iy = Mth.lerp(partialTick, entity.yo, entity.getY()) - entity.getY();
            double iz = Mth.lerp(partialTick, entity.zo, entity.getZ()) - entity.getZ();
            AABB box = entity.getBoundingBox().move(ix, iy, iz).inflate(0.12D);
            drawBoxOutline(vc, mat, box, 1.0F, locked ? 0.22F : 0.72F, locked ? 0.22F : 0.20F, locked ? 0.95F : 0.55F);
        }
        if (!drewLocked && lockedId >= 0 && mc.level.getEntity(lockedId) instanceof LivingEntity lockedEntity && lockedEntity.isAlive()) {
            double ix = Mth.lerp(partialTick, lockedEntity.xo, lockedEntity.getX()) - lockedEntity.getX();
            double iy = Mth.lerp(partialTick, lockedEntity.yo, lockedEntity.getY()) - lockedEntity.getY();
            double iz = Mth.lerp(partialTick, lockedEntity.zo, lockedEntity.getZ()) - lockedEntity.getZ();
            drawBoxOutline(vc, mat, lockedEntity.getBoundingBox().move(ix, iy, iz).inflate(0.12D), 1.0F, 0.22F, 0.22F, 0.95F);
        }
    }

    private static void drawBoxOutline(VertexConsumer vc, Matrix4f mat, AABB b, float r, float g, float bl, float a) {
        double x0 = b.minX, y0 = b.minY, z0 = b.minZ;
        double x1 = b.maxX, y1 = b.maxY, z1 = b.maxZ;
        drawLineCoords(vc, mat, x0, y0, z0, x1, y0, z0, r, g, bl, a);
        drawLineCoords(vc, mat, x1, y0, z0, x1, y0, z1, r, g, bl, a);
        drawLineCoords(vc, mat, x1, y0, z1, x0, y0, z1, r, g, bl, a);
        drawLineCoords(vc, mat, x0, y0, z1, x0, y0, z0, r, g, bl, a);

        drawLineCoords(vc, mat, x0, y1, z0, x1, y1, z0, r, g, bl, a);
        drawLineCoords(vc, mat, x1, y1, z0, x1, y1, z1, r, g, bl, a);
        drawLineCoords(vc, mat, x1, y1, z1, x0, y1, z1, r, g, bl, a);
        drawLineCoords(vc, mat, x0, y1, z1, x0, y1, z0, r, g, bl, a);

        drawLineCoords(vc, mat, x0, y0, z0, x0, y1, z0, r, g, bl, a);
        drawLineCoords(vc, mat, x1, y0, z0, x1, y1, z0, r, g, bl, a);
        drawLineCoords(vc, mat, x1, y0, z1, x1, y1, z1, r, g, bl, a);
        drawLineCoords(vc, mat, x0, y0, z1, x0, y1, z1, r, g, bl, a);
    }

    private static void drawLineCoords(
            VertexConsumer vc, Matrix4f mat,
            double x0, double y0, double z0,
            double x1, double y1, double z1,
            float r, float g, float bl, float alpha
    ) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        double dz = z1 - z0;
        float len = (float) Math.max(0.0001D, Math.sqrt(dx * dx + dy * dy + dz * dz));
        float nx = (float) (dx / len);
        float ny = (float) (dy / len);
        float nz = (float) (dz / len);
        vc.addVertex(mat, (float) x0, (float) y0, (float) z0).setColor(r, g, bl, alpha).setNormal(nx, ny, nz);
        vc.addVertex(mat, (float) x1, (float) y1, (float) z1).setColor(r, g, bl, alpha).setNormal(nx, ny, nz);
    }

    private static void drawLine(VertexConsumer vc, Matrix4f mat, Vec3 a, Vec3 b, float r, float g, float bl, float alpha) {
        drawLineCoords(vc, mat, a.x, a.y, a.z, b.x, b.y, b.z, r, g, bl, alpha);
    }
}
