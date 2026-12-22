package com.stark.ironman.entity;

import com.stark.ironman.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * High-velocity plasma bolt fired from Iron Man gauntlet repulsor emitters.
 */
public class RepulsorBlastEntity extends Projectile {
    private static final EntityDataAccessor<Float> DAMAGE =
            SynchedEntityData.defineId(RepulsorBlastEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> TARGET_ID =
            SynchedEntityData.defineId(RepulsorBlastEntity.class, EntityDataSerializers.INT);

    private static final DustParticleOptions REPULSOR_TRAIL =
            new DustParticleOptions(new Vector3f(0.38F, 0.92F, 1.0F), 0.85F);

    private int maxLifetime = 45;
    private float knockbackStrength = 0.85F;
    private float splashRadius = 0.0F;

    public RepulsorBlastEntity(EntityType<? extends RepulsorBlastEntity> entityType, Level level) {
        super(entityType, level);
        this.setNoGravity(true);
    }

    public RepulsorBlastEntity(Level level, LivingEntity owner, float damage, float knockbackStrength, int lockedTargetId) {
        this(level, owner, damage, knockbackStrength, lockedTargetId, 0.0F);
    }

    public RepulsorBlastEntity(Level level, LivingEntity owner, float damage, float knockbackStrength, int lockedTargetId, float splashRadius) {
        this(ModEntities.REPULSOR_BLAST.get(), level);
        this.setOwner(owner);
        this.entityData.set(DAMAGE, damage);
        this.entityData.set(TARGET_ID, lockedTargetId);
        this.knockbackStrength = knockbackStrength;
        this.splashRadius = splashRadius;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DAMAGE, 9.0F);
        builder.define(TARGET_ID, -1);
    }

    public float getDamage() {
        return this.entityData.get(DAMAGE);
    }

    public void setDamage(float damage) {
        this.entityData.set(DAMAGE, damage);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && ProjectileCombatHelper.canProjectileHit(this.getOwner(), target);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount >= maxLifetime) {
            this.discard();
            return;
        }

        // Subtle homing guidance toward locked target if target is valid
        int targetId = this.entityData.get(TARGET_ID);
        if (!this.level().isClientSide && targetId >= 0) {
            Entity target = this.level().getEntity(targetId);
            if (target instanceof LivingEntity living && ProjectileCombatHelper.isValidLivingTarget(this.getOwner(), living)) {
                Vec3 toTarget = living.getBoundingBox().getCenter().subtract(this.position());
                if (toTarget.lengthSqr() > 0.01D && toTarget.lengthSqr() < 48.0D * 48.0D) {
                    Vec3 currentVel = this.getDeltaMovement();
                    double speed = Math.max(0.5D, currentVel.length());
                    Vec3 steered = currentVel.normalize().lerp(toTarget.normalize(), 0.14D).normalize().scale(speed);
                    this.setDeltaMovement(steered);
                }
            }
        }

        if (!this.level().isClientSide) {
            HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hitResult.getType() != HitResult.Type.MISS) {
                this.onHit(hitResult);
                return;
            }
        }

        Vec3 vel = this.getDeltaMovement();
        this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);

        if (this.level().isClientSide) {
            this.level().addParticle(REPULSOR_TRAIL, this.getX(), this.getY(), this.getZ(), 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide) {
            return;
        }
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (!ProjectileCombatHelper.canProjectileHit(owner, target)) {
            return;
        }
        this.setPos(result.getLocation());
        var source = owner instanceof LivingEntity livingOwner
                ? this.damageSources().mobProjectile(this, livingOwner)
                : this.damageSources().magic();

        if (target.hurt(source, getDamage())) {
            Vec3 knock = this.getDeltaMovement().normalize().scale(knockbackStrength);
            target.push(knock.x, Math.max(0.18D, knock.y + 0.15D), knock.z);
            target.hurtMarked = true;
        }
        applySplashDamage(source, target);
        spawnImpactBurst();
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide) {
            this.setPos(result.getLocation());
            Entity owner = this.getOwner();
            var source = owner instanceof LivingEntity livingOwner
                    ? this.damageSources().mobProjectile(this, livingOwner)
                    : this.damageSources().magic();
            applySplashDamage(source, null);
            spawnImpactBurst();
            this.discard();
        }
    }

    private void applySplashDamage(net.minecraft.world.damagesource.DamageSource source, Entity directTarget) {
        if (splashRadius <= 0.1F) {
            return;
        }
        Entity owner = this.getOwner();
        var box = this.getBoundingBox().inflate(splashRadius);
        for (LivingEntity nearby : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (nearby != directTarget && ProjectileCombatHelper.isValidLivingTarget(owner, nearby)) {
                nearby.hurt(source, getDamage() * 0.55F);
            }
        }
    }

    private void spawnImpactBurst() {
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.ELECTRIC_SPARK,
                    this.getX(), this.getY(), this.getZ(),
                    14, 0.15D, 0.15D, 0.15D, 0.08D
            );
            serverLevel.sendParticles(
                    REPULSOR_TRAIL,
                    this.getX(), this.getY(), this.getZ(),
                    8, 0.1D, 0.1D, 0.1D, 0.04D
            );
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putFloat("Damage", getDamage());
        compound.putFloat("Knockback", knockbackStrength);
        compound.putFloat("SplashRadius", splashRadius);
        compound.putInt("MaxLifetime", maxLifetime);
        compound.putInt("TargetId", this.entityData.get(TARGET_ID));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("Damage")) {
            setDamage(compound.getFloat("Damage"));
        }
        if (compound.contains("Knockback")) {
            knockbackStrength = compound.getFloat("Knockback");
        }
        if (compound.contains("SplashRadius")) {
            splashRadius = Math.max(0.0F, compound.getFloat("SplashRadius"));
        }
        if (compound.contains("MaxLifetime")) {
            maxLifetime = Math.max(1, compound.getInt("MaxLifetime"));
        }
        if (compound.contains("TargetId")) {
            this.entityData.set(TARGET_ID, compound.getInt("TargetId"));
        }
    }
}
