package com.stark.ironman.suit;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Raycasting and target identification helpers for helmet HUD targeting and target-lock mechanics.
 */
public final class SuitTargetingHelper {
    public static final double DEFAULT_SCAN_RANGE = 48.0D;

    public record TargetScanResult(
            @Nullable LivingEntity target,
            double distance,
            boolean isHostile
    ) {
    }

    private SuitTargetingHelper() {
    }

    /**
     * Scans along the player's eye look vector up to {@code range} blocks for a living entity
     * not occluded by solid terrain.
     */
    public static @Nullable TargetScanResult scanCrosshairTarget(Player player, double range) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 maxEnd = eyePos.add(look.scale(range));

        HitResult blockHit = player.level().clip(new ClipContext(
                eyePos, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player
        ));
        double effectiveRange = range;
        if (blockHit.getType() != HitResult.Type.MISS) {
            effectiveRange = blockHit.getLocation().distanceTo(eyePos);
        }

        Vec3 searchEnd = eyePos.add(look.scale(effectiveRange));
        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(effectiveRange)).inflate(1.25D);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player,
                eyePos,
                searchEnd,
                searchBox,
                e -> e instanceof LivingEntity living && living.isAlive() && !e.isSpectator(),
                effectiveRange * effectiveRange
        );

        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity living) {
            double dist = eyePos.distanceTo(entityHit.getLocation());
            boolean hostile = living instanceof net.minecraft.world.entity.monster.Enemy;
            return new TargetScanResult(living, dist, hostile);
        }
        return null;
    }

    /**
     * Resolves an entity by network ID if still alive and within scan range.
     */
    public static @Nullable LivingEntity resolveLockedTarget(Player player, int entityId, double maxRange) {
        if (entityId < 0) {
            return null;
        }
        Entity entity = player.level().getEntity(entityId);
        if (entity instanceof LivingEntity living && living.isAlive() && living.distanceToSqr(player) <= maxRange * maxRange) {
            return living;
        }
        return null;
    }
}
