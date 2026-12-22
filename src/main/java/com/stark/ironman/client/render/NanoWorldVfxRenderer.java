package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stark.ironman.network.NanoBeamPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Renders world-space VFX for Nanotech Mark L attachments:
 * 4 converging blue beams from Displacer Sentries, Omega Focusing Cannon blast cone,
 * Zero-Point Stasis gravity suspension rings, Nano Blade slash arcs, and Heat Pulse shockwaves.
 */
public final class NanoWorldVfxRenderer {
    private static final class ActiveVfx {
        final NanoBeamPayload payload;
        int ticksRemaining;
        final int maxTicks;

        ActiveVfx(NanoBeamPayload payload, int maxTicks) {
            this.payload = payload;
            this.ticksRemaining = maxTicks;
            this.maxTicks = maxTicks;
        }
    }

    private static final int MAX_ACTIVE_EFFECTS = 128;
    private static final List<ActiveVfx> EFFECTS = new ArrayList<>();

    private NanoWorldVfxRenderer() {
    }

    public static void clear() {
        EFFECTS.clear();
    }

    public static void addEffect(NanoBeamPayload payload) {
        if (EFFECTS.size() >= MAX_ACTIVE_EFFECTS) {
            EFFECTS.removeFirst();
        }
        int duration = switch (payload.effectType()) {
            case NanoBeamPayload.VFX_MEGA_CANNON -> 16;
            case NanoBeamPayload.VFX_ZERO_STASIS -> 10;
            case NanoBeamPayload.VFX_HEAT_PULSE -> 14;
            default -> 9;
        };
        EFFECTS.add(new ActiveVfx(payload, duration));
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            EFFECTS.clear();
            return;
        }
        Iterator<ActiveVfx> it = EFFECTS.iterator();
        while (it.hasNext()) {
            ActiveVfx e = it.next();
            e.ticksRemaining--;
            if (e.ticksRemaining <= 0) {
                it.remove();
            }
        }
    }

    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || EFFECTS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        Vec3 cam = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        poseStack.pushPose();
        poseStack.translate(-cam.x, -cam.y, -cam.z);

        VertexConsumer vc = buffers.getBuffer(RenderType.lines());
        Matrix4f mat = poseStack.last().pose();

        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        for (ActiveVfx e : EFFECTS) {
            float progress = Math.max(0.0F, Math.min(1.0F, 1.0F - (e.ticksRemaining - partialTick) / e.maxTicks));
            float alpha = Math.max(0.15F, 1.0F - progress);
            NanoBeamPayload p = e.payload;
            switch (p.effectType()) {
                case NanoBeamPayload.VFX_SENTRY_CONVERGE -> renderSentryConvergence(mc, vc, mat, p, alpha);
                case NanoBeamPayload.VFX_MEGA_CANNON -> renderMegaCannonBeam(vc, mat, p, alpha);
                case NanoBeamPayload.VFX_ZERO_STASIS -> renderZeroStasisCage(mc, vc, mat, p, progress, alpha);
                case NanoBeamPayload.VFX_NANO_SLASH -> renderNanoSlashArc(vc, mat, p, progress, alpha);
                case NanoBeamPayload.VFX_HEAT_PULSE -> renderHeatPulseRing(vc, mat, p, progress, alpha);
                default -> {
                }
            }
        }

        poseStack.popPose();
        buffers.endBatch(RenderType.lines());
    }

    private static void renderSentryConvergence(Minecraft mc, VertexConsumer vc, Matrix4f mat, NanoBeamPayload p, float alpha) {
        Entity owner = mc.level.getEntity(p.entityId());
        double bx = owner != null ? owner.getX() : p.x1();
        double by = owner != null ? owner.getY() : p.y1() - 1.2D;
        double bz = owner != null ? owner.getZ() : p.z1();
        double yawRad = owner != null ? owner.getYRot() * Mth.DEG_TO_RAD : 0.0D;
        double rx = -Math.cos(yawRad);
        double rz = -Math.sin(yawRad);
        double backX = Math.sin(yawRad) * 0.18D;
        double backZ = -Math.cos(yawRad) * 0.18D;
        double tx = p.x2();
        double ty = p.y2();
        double tz = p.z2();

        drawLineCoords(vc, mat, bx + rx * 0.65D + backX, by + 1.65D, bz + rz * 0.65D + backZ, tx, ty, tz, 0.25F, 0.92F, 1.0F, alpha);
        drawLineCoords(vc, mat, bx - rx * 0.65D + backX, by + 1.65D, bz - rz * 0.65D + backZ, tx, ty, tz, 0.25F, 0.92F, 1.0F, alpha);
        drawLineCoords(vc, mat, bx + rx * 0.60D + backX, by + 0.95D, bz + rz * 0.60D + backZ, tx, ty, tz, 0.25F, 0.92F, 1.0F, alpha);
        drawLineCoords(vc, mat, bx - rx * 0.60D + backX, by + 0.95D, bz - rz * 0.60D + backZ, tx, ty, tz, 0.25F, 0.92F, 1.0F, alpha);
    }

    private static void renderMegaCannonBeam(VertexConsumer vc, Matrix4f mat, NanoBeamPayload p, float alpha) {
        double sx = p.x1(), sy = p.y1(), sz = p.z1();
        double ex = p.x2(), ey = p.y2(), ez = p.z2();
        double dx = ex - sx, dy = ey - sy, dz = ez - sz;
        double dLen = Math.max(0.0001D, Math.sqrt(dx * dx + dy * dy + dz * dz));
        dx /= dLen; dy /= dLen; dz /= dLen;

        double ux = Math.abs(dy) > 0.9D ? 1.0D : 0.0D;
        double uy = Math.abs(dy) > 0.9D ? 0.0D : 1.0D;
        double rx = dy * 0.0D - dz * uy;
        double ry = dz * ux - dx * 0.0D;
        double rz = dx * uy - dy * ux;
        double rLen = Math.max(0.0001D, Math.sqrt(rx * rx + ry * ry + rz * rz));
        rx /= rLen; ry /= rLen; rz /= rLen;

        double ox = ry * dz - rz * dy;
        double oy = rz * dx - rx * dz;
        double oz = rx * dy - ry * dx;
        double oLen = Math.max(0.0001D, Math.sqrt(ox * ox + oy * oy + oz * oz));
        ox /= oLen; oy /= oLen; oz /= oLen;

        drawLineCoords(vc, mat, sx, sy, sz, ex, ey, ez, 1.0F, 1.0F, 1.0F, alpha);
        double rad = 0.26D * alpha;
        for (int i = 0; i < 8; i++) {
            double a = (Math.PI * 2.0D * i) / 8.0D;
            double ca = Math.cos(a) * rad;
            double sa = Math.sin(a) * rad;
            double offX = rx * ca + ox * sa;
            double offY = ry * ca + oy * sa;
            double offZ = rz * ca + oz * sa;
            drawLineCoords(vc, mat,
                    sx + offX * 0.5D, sy + offY * 0.5D, sz + offZ * 0.5D,
                    ex + offX, ey + offY, ez + offZ,
                    0.22F, 0.90F, 1.0F, alpha);
        }
    }

    private static void renderZeroStasisCage(Minecraft mc, VertexConsumer vc, Matrix4f mat, NanoBeamPayload p, float progress, float alpha) {
        Entity target = mc.level.getEntity(p.entityId());
        double cx = target != null ? target.getX() : p.x2();
        double cy = target != null ? target.getY() + target.getBbHeight() * 0.55D : p.y2();
        double cz = target != null ? target.getZ() : p.z2();
        drawLineCoords(vc, mat, p.x1(), p.y1(), p.z1(), cx, cy, cz, 0.65F, 0.25F, 1.0F, alpha * 0.8F);

        double radius = 0.85D;
        int segs = 20;
        double phase = progress * 2.0D;
        for (int ring = -1; ring <= 1; ring += 2) {
            double y = cy + ring * 0.45D;
            double prevX = cx + Math.cos(phase) * radius;
            double prevZ = cz + Math.sin(phase) * radius;
            for (int i = 1; i <= segs; i++) {
                double a = (Math.PI * 2.0D * i) / segs + phase;
                double nextX = cx + Math.cos(a) * radius;
                double nextZ = cz + Math.sin(a) * radius;
                drawLineCoords(vc, mat, prevX, y, prevZ, nextX, y, nextZ, 0.72F, 0.34F, 1.0F, alpha);
                prevX = nextX;
                prevZ = nextZ;
            }
        }
    }

    private static void renderNanoSlashArc(VertexConsumer vc, Matrix4f mat, NanoBeamPayload p, float progress, float alpha) {
        double ox = p.x1(), oy = p.y1(), oz = p.z1();
        double fx = p.x2() - ox, fy = p.y2() - oy, fz = p.z2() - oz;
        double fLen = Math.max(0.0001D, Math.sqrt(fx * fx + fy * fy + fz * fz));
        fx /= fLen; fy /= fLen; fz /= fLen;
        // fwd x (0, 1, 0) = (-fz, 0, fx)
        double rx = -fz, rz = fx;
        double rLen = Math.max(0.0001D, Math.sqrt(rx * rx + rz * rz));
        rx /= rLen; rz /= rLen;

        int segs = 14;
        double prevX = 0.0D, prevY = 0.0D, prevZ = 0.0D;
        for (int i = 0; i <= segs; i++) {
            double angle = Mth.lerp((float) i / segs, -1.15F, 1.15F);
            double ca = Math.cos(angle) * 2.4D;
            double sa = Math.sin(angle) * 2.4D;
            double ptX = ox + fx * ca + rx * sa;
            double ptY = oy + fy * ca + (i - segs * 0.5D) * 0.04D;
            double ptZ = oz + fz * ca + rz * sa;
            if (i > 0) {
                drawLineCoords(vc, mat, prevX, prevY, prevZ, ptX, ptY, ptZ, 1.0F, 0.32F, 0.38F, alpha);
                drawLineCoords(vc, mat, prevX, prevY + 0.08D, prevZ, ptX, ptY + 0.08D, ptZ, 1.0F, 0.92F, 0.92F, alpha);
            }
            prevX = ptX; prevY = ptY; prevZ = ptZ;
        }
    }

    private static void renderHeatPulseRing(VertexConsumer vc, Matrix4f mat, NanoBeamPayload p, float progress, float alpha) {
        double cx = p.x1(), cy = p.y1(), cz = p.z1();
        double radius = 0.6D + progress * 3.8D;
        int segs = 28;
        double prevX = cx + radius;
        double prevZ = cz;
        for (int i = 1; i <= segs; i++) {
            double a = (Math.PI * 2.0D * i) / segs;
            double nextX = cx + Math.cos(a) * radius;
            double nextZ = cz + Math.sin(a) * radius;
            drawLineCoords(vc, mat, prevX, cy, prevZ, nextX, cy, nextZ, 1.0F, 0.56F, 0.16F, alpha);
            prevX = nextX;
            prevZ = nextZ;
        }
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
}
