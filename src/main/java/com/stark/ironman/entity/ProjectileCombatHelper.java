package com.stark.ironman.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.entity.projectile.ThrownTrident;
import org.jetbrains.annotations.Nullable;

/**
 * Shared friendly-fire, self-hit, and projectile-deflection guards for Iron Man ordnance.
 */
public final class ProjectileCombatHelper {
    private ProjectileCombatHelper() {
    }

    public static boolean canProjectileHit(@Nullable Entity owner, @Nullable Entity candidate) {
        if (candidate == null) {
            return false;
        }
        return owner == null || (candidate != owner && !owner.isAlliedTo(candidate));
    }

    /**
     * Returns {@code true} when {@code target} is a living, non-owner, non-allied entity that may be damaged.
     */
    public static boolean isValidLivingTarget(@Nullable Entity owner, @Nullable LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return false;
        }
        return owner == null || (target != owner && !owner.isAlliedTo(target));
    }

    public static boolean isDeflectableProjectile(@Nullable Entity direct) {
        if (!(direct instanceof Projectile projectile)) {
            return false;
        }
        return !(projectile instanceof ThrownTrident)
                && !(projectile instanceof ThrownEnderpearl)
                && !(projectile instanceof NanoHookEntity);
    }
}
