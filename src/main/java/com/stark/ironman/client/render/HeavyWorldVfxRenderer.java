package com.stark.ironman.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stark.ironman.network.HeavyVfxPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Renders world-space VFX for War Machine tracers, Sonic Cannon rings, Non-Lethal Taser arcs,
 * Hulkbuster Jackhammer shockwaves, and Tungsten Restraint lock cages.
 */
public final class HeavyWorldVfxRenderer {
    private static final class ActiveVfx {
        final HeavyVfxPayload payload;
        int ticksRemaining;
        final int maxTicks;

        ActiveVfx(HeavyVfxPayload payload, int maxTicks) {
            this.payload = payload;
            this.ticksRemaining = maxTicks;
            this.maxTicks = maxTicks;
        }
    }

    private static final int MAX_ACTIVE_EFFECTS = 128;
    private static final List<ActiveVfx> EFFECTS = new ArrayList<>();

    private HeavyWorldVfxRenderer() {
    }

    public static void clear() {
        EFFECTS.clear();
    }

    public static void addEffect(HeavyVfxPayload payload) {
        if (EFFECTS.size() >= MAX_ACTIVE_EFFECTS) {
            EFFECTS.removeFirst();
        }
        int duration = switch (payload.effectType()) {
            case HeavyVfxPayload.VFX_MINIGUN_TRACER, HeavyVfxPayload.VFX_MINIGUN_PIERCING -> 4;
            case HeavyVfxPayload.VFX_TASER_ARC -> 10;
            case HeavyVfxPayload.VFX_SEISMIC_STOMP -> 18;
            default -> 14;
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
            float alpha = Math.max(0.18F, 1.0F - progress);
            HeavyVfxPayload p = e.payload;
            switch (p.effectType()) {
                case HeavyVfxPayload.VFX_MINIGUN_TRACER ->
                        drawLineCoords(vc, mat, p.x1(), p.y1(), p.z1(), p.x2(), p.y2(), p.z2(),
                                1.0F, 0.72F, 0.18F, alpha);
                case HeavyVfxPayload.VFX_MINIGUN_PIERCING ->
                        drawLineCoords(vc, mat, p.x1(), p.y1(), p.z1(), p.x2(), p.y2(), p.z2(),
                                0.35F, 0.96F, 1.0F, alpha);
                case HeavyVfxPayload.VFX_SONIC_WAVE -> renderSonicCones(vc, mat, p, progress, alpha);
                case HeavyVfxPayload.VFX_TASER_ARC -> renderTaserLightning(vc, mat, p, alpha);
                case HeavyVfxPayload.VFX_JACKHAMMER_SHOCK -> renderGroundRing(vc, mat, p.x1(), p.y1(), p.z1(),
                        0.6D + progress * 3.4D, 1.0F, 0.68F, 0.18F, alpha);
                case HeavyVfxPayload.VFX_SEISMIC_STOMP -> {
                        renderGroundRing(vc, mat, p.x1(), p.y1(), p.z1(),
                                0.8D + progress * 8.2D, 1.0F, 0.56F, 0.14F, alpha);
                        renderGroundRing(vc, mat, p.x1(), p.y1() + 0.18D, p.z1(),
                                0.4D + progress * 5.6D, 0.42F, 0.94F, 1.0F, alpha * 0.90F);
                }
                default -> {
                }
            }
        }

        poseStack.popPose();
        buffers.endBatch(RenderType.lines());
    }

    private static void renderSonicCones(VertexConsumer vc, Matrix4f mat, HeavyVfxPayload p, float progress, float alpha) {
        double sx = p.x1(), sy = p.y1(), sz = p.z1();
        double dx = p.x2() - sx, dy = p.y2() - sy, dz = p.z2() - sz;
        double dLen = Math.max(0.0001D, Math.sqrt(dx * dx + dy * dy + dz * dz));
        dx /= dLen; dy /= dLen; dz /= dLen;

        double ux = Math.abs(dy) > 0.9D ? 1.0D : 0.0D;
        double uy = Math.abs(dy) > 0.9D ? 0.0D : 1.0D;
        double rx = -dz * uy;
        double ry = dz * ux;
        double rz = dx * uy - dy * ux;
        double rLen = Math.max(0.0001D, Math.sqrt(rx * rx + ry * ry + rz * rz));
        rx /= rLen; ry /= rLen; rz /= rLen;

        double ox = ry * dz - rz * dy;
        double oy = rz * dx - rx * dz;
        double oz = rx * dy - ry * dx;
        double oLen = Math.max(0.0001D, Math.sqrt(ox * ox + oy * oy + oz * oz));
        ox /= oLen; oy /= oLen; oz /= oLen;

        int segs = 22;
        for (int ring = 0; ring < 4; ring++) {
            double d = (2.0D + ring * 2.8D) * (0.45D + 0.75D * progress);
            double rad = 0.55D + d * 0.28D;
            double cx = sx + dx * d;
            double cy = sy + dy * d;
            double cz = sz + dz * d;
            double prevX = cx + rx * rad;
            double prevY = cy + ry * rad;
            double prevZ = cz + rz * rad;
            for (int i = 1; i <= segs; i++) {
                double a = (Math.PI * 2.0D * i) / segs;
                double ca = Math.cos(a) * rad;
                double sa = Math.sin(a) * rad;
                double nextX = cx + rx * ca + ox * sa;
                double nextY = cy + ry * ca + oy * sa;
                double nextZ = cz + rz * ca + oz * sa;
                drawLineCoords(vc, mat, prevX, prevY, prevZ, nextX, nextY, nextZ, 0.42F, 0.94F, 1.0F, alpha);
                prevX = nextX; prevY = nextY; prevZ = nextZ;
            }
        }
    }

    private static void renderTaserLightning(VertexConsumer vc, Matrix4f mat, HeavyVfxPayload p, float alpha) {
        double ax = p.x1(), ay = p.y1(), az = p.z1();
        double bx = p.x2(), by = p.y2(), bz = p.z2();
        int segs = 9;
        double prevX = ax, prevY = ay, prevZ = az;
        for (int i = 1; i <= segs; i++) {
            double t = (double) i / segs;
            double nextX = ax + (bx - ax) * t;
            double nextY = ay + (by - ay) * t;
            double nextZ = az + (bz - az) * t;
            if (i < segs) {
                nextX += Math.sin(i * 4.3D) * 0.22D;
                nextY += Math.cos(i * 3.1D) * 0.22D;
                nextZ += Math.sin(i * 5.7D) * 0.22D;
            }
            drawLineCoords(vc, mat, prevX, prevY, prevZ, nextX, nextY, nextZ, 1.0F, 0.92F, 0.24F, alpha);
            prevX = nextX; prevY = nextY; prevZ = nextZ;
        }
    }

    private static void renderGroundRing(VertexConsumer vc, Matrix4f mat, double cx, double cy, double cz,
                                         double radius, float r, float g, float bl, float alpha) {
        int segs = 24;
        double prevX = cx + radius;
        double prevZ = cz;
        for (int i = 1; i <= segs; i++) {
            double a = (Math.PI * 2.0D * i) / segs;
            double nextX = cx + Math.cos(a) * radius;
            double nextZ = cz + Math.sin(a) * radius;
            drawLineCoords(vc, mat, prevX, cy, prevZ, nextX, cy, nextZ, r, g, bl, alpha);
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
