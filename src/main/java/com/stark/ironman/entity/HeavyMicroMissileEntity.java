package com.stark.ironman.entity;

import com.stark.ironman.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Shared destructive micro-missile projectile fired from War Machine Shoulder Pods
 * and Hulkbuster Carapace Rocket Racks. Detonates with terrain-breaking explosive power.
 */
public class HeavyMicroMissileEntity extends Projectile {
    public static final int KIND_WAR_MACHINE = 0;
    public static final int KIND_HULKBUSTER = 1;

    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(HeavyMicroMissileEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DAMAGE =
            SynchedEntityData.defineId(HeavyMicroMissileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BLAST_POWER =
            SynchedEntityData.defineId(HeavyMicroMissileEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> TARGET_ID =
            SynchedEntityData.defineId(HeavyMicroMissileEntity.class, EntityDataSerializers.INT);

    public HeavyMicroMissileEntity(EntityType<? extends HeavyMicroMissileEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public HeavyMicroMissileEntity(
            Level level,
            LivingEntity owner,
            int kind,
            float directDamage,
            float blastPower,
            int targetId
    ) {
        this(ModEntities.HEAVY_MICRO_MISSILE.get(), level);
        this.setOwner(owner);
        this.entityData.set(KIND, kind);
        this.entityData.set(DAMAGE, directDamage);
        this.entityData.set(BLAST_POWER, blastPower);
        this.entityData.set(TARGET_ID, targetId);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, KIND_WAR_MACHINE);
        builder.define(DAMAGE, 12.0F);
        builder.define(BLAST_POWER, 2.2F);
        builder.define(TARGET_ID, -1);
    }

    public int getKind() {
        return entityData.get(KIND);
    }

    public float getDamage() {
        return entityData.get(DAMAGE);
    }

    public float getBlastPower() {
        return entityData.get(BLAST_POWER);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && ProjectileCombatHelper.canProjectileHit(this.getOwner(), target);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > 70) {
            if (this.level().isClientSide) {
                this.discard();
            } else {
                detonate(this.position(), null);
            }
            return;
        }

        // Gentle guidance after initial launch spread clears owner silhouette
        int targetId = entityData.get(TARGET_ID);
        if (!this.level().isClientSide && targetId >= 0 && this.tickCount >= 4) {
            Entity target = this.level().getEntity(targetId);
            if (target instanceof LivingEntity living && ProjectileCombatHelper.isValidLivingTarget(this.getOwner(), living)) {
                Vec3 toTarget = living.getBoundingBox().getCenter().subtract(this.position());
                if (toTarget.lengthSqr() > 0.04D && toTarget.lengthSqr() < 48.0D * 48.0D) {
                    Vec3 vel = this.getDeltaMovement();
                    double speed = Math.max(0.8D, vel.length());
                    Vec3 guided = vel.normalize().lerp(toTarget.normalize(), 0.22D).normalize().scale(speed);
                    this.setDeltaMovement(guided);
                }
            }
        }

        if (!this.level().isClientSide) {
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (hit.getType() != HitResult.Type.MISS) {
                this.onHit(hit);
                return;
            }
        }

        Vec3 vel = this.getDeltaMovement();
        this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);

        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY(), this.getZ(), 0, 0.01D, 0);
            this.level().addParticle(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        detonate(result.getLocation(), result.getEntity());
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        detonate(result.getLocation(), null);
    }

    private void detonate(Vec3 pos, Entity directTarget) {
        if (this.level().isClientSide) {
            return;
        }
        Entity owner = this.getOwner();
        if (directTarget != null && ProjectileCombatHelper.canProjectileHit(owner, directTarget)) {
            directTarget.hurt(
                    owner instanceof LivingEntity living
                            ? this.damageSources().mobProjectile(this, living)
                            : this.damageSources().thrown(this, owner),
                    getDamage()
            );
        }
        boolean mobGriefing = this.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        ExplosionDamageCalculator damageCalc = new ExplosionDamageCalculator() {
            @Override
            public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
                return ProjectileCombatHelper.canProjectileHit(owner, entity);
            }
        };
        this.level().explode(
                this,
                this.damageSources().explosion(this, owner),
                damageCalc,
                pos.x,
                pos.y,
                pos.z,
                getBlastPower(),
                mobGriefing && getKind() == KIND_HULKBUSTER,
                mobGriefing ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE
        );
        this.discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("Kind", getKind());
        compound.putFloat("Damage", getDamage());
        compound.putFloat("BlastPower", getBlastPower());
        compound.putInt("TargetId", entityData.get(TARGET_ID));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("Kind")) {
            entityData.set(KIND, compound.getInt("Kind"));
        }
        if (compound.contains("Damage")) {
            entityData.set(DAMAGE, compound.getFloat("Damage"));
        }
        if (compound.contains("BlastPower")) {
            entityData.set(BLAST_POWER, compound.getFloat("BlastPower"));
        }
        if (compound.contains("TargetId")) {
            entityData.set(TARGET_ID, compound.getInt("TargetId"));
        }
    }
}
