package com.stark.ironman.entity;

import com.stark.ironman.network.NanoBeamPayload;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModEntities;
import com.stark.ironman.registry.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * Shared parameterized Mark L Nanotech ordnance projectile supporting three distinct modes:
 * <ul>
 *   <li>{@link #KIND_MICRO}: rapid explosive micro-missile barrage ({@code cannon_arm})</li>
 *   <li>{@link #KIND_MEGA}: heavy arm-mounted focusing plasma charge ({@code mega_cannon})</li>
 *   <li>{@link #KIND_ZERO}: Zero-Point Stasis / Gravity suspension orb ({@code zero_cannon})</li>
 * </ul>
 */
public class NanoCannonShellEntity extends Projectile {
    public static final int KIND_MICRO = 0;
    public static final int KIND_MEGA = 1;
    public static final int KIND_ZERO = 2;

    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(NanoCannonShellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DAMAGE =
            SynchedEntityData.defineId(NanoCannonShellEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BLAST_RADIUS =
            SynchedEntityData.defineId(NanoCannonShellEntity.class, EntityDataSerializers.FLOAT);

    private static final DustParticleOptions TRAIL_MICRO =
            new DustParticleOptions(new Vector3f(1.0F, 0.62F, 0.16F), 0.9F);
    private static final DustParticleOptions TRAIL_MEGA =
            new DustParticleOptions(new Vector3f(0.32F, 0.94F, 1.0F), 1.35F);
    private static final DustParticleOptions TRAIL_ZERO =
            new DustParticleOptions(new Vector3f(0.72F, 0.34F, 1.0F), 1.25F);

    public NanoCannonShellEntity(EntityType<? extends NanoCannonShellEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public NanoCannonShellEntity(Level level, LivingEntity owner, int kind, float damage, float blastRadius) {
        this(ModEntities.NANO_CANNON_SHELL.get(), level);
        this.setOwner(owner);
        this.entityData.set(KIND, kind);
        this.entityData.set(DAMAGE, damage);
        this.entityData.set(BLAST_RADIUS, blastRadius);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, KIND_MICRO);
        builder.define(DAMAGE, 11.0F);
        builder.define(BLAST_RADIUS, 2.6F);
    }

    public int getKind() {
        return entityData.get(KIND);
    }

    public float getDamage() {
        return entityData.get(DAMAGE);
    }

    public float getBlastRadius() {
        return entityData.get(BLAST_RADIUS);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && ProjectileCombatHelper.canProjectileHit(this.getOwner(), target);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > 60) {
            this.discard();
            return;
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
            DustParticleOptions trail = switch (getKind()) {
                case KIND_MEGA -> TRAIL_MEGA;
                case KIND_ZERO -> TRAIL_ZERO;
                default -> TRAIL_MICRO;
            };
            this.level().addParticle(trail, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        onImpact(result.getLocation(), result.getEntity());
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        onImpact(result.getLocation(), null);
    }

    private void onImpact(Vec3 hitPos, Entity directTarget) {
        if (this.level().isClientSide) {
            return;
        }
        int kind = getKind();
        Entity owner = this.getOwner();
        DamageSource source = owner instanceof LivingEntity livingOwner
                ? this.damageSources().mobProjectile(this, livingOwner)
                : this.damageSources().magic();

        float dmg = getDamage();
        float radius = getBlastRadius();

        if (ProjectileCombatHelper.canProjectileHit(owner, directTarget)) {
            directTarget.hurt(source, dmg);
            if (kind == KIND_MEGA && directTarget instanceof LivingEntity living) {
                Vec3 knock = this.getDeltaMovement().normalize().scale(1.45D);
                living.push(knock.x, 0.42D, knock.z);
                living.hurtMarked = true;
            }
        }

        if (kind == KIND_ZERO) {
            applyZeroPointStasis(hitPos, directTarget, owner, source, radius, dmg);
        } else {
            applyExplosivePulse(hitPos, directTarget, owner, source, radius, dmg, kind == KIND_MEGA);
        }

        this.discard();
    }

    private void applyExplosivePulse(
            Vec3 hitPos,
            Entity directTarget,
            Entity owner,
            DamageSource source,
            float radius,
            float dmg,
            boolean mega
    ) {
        AABB box = new AABB(hitPos, hitPos).inflate(radius);
        for (LivingEntity nearby : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (ProjectileCombatHelper.isValidLivingTarget(owner, nearby)) {
                if (nearby != directTarget) {
                    nearby.hurt(source, dmg * (mega ? 0.65F : 0.55F));
                }
                Vec3 push = nearby.position().subtract(hitPos).normalize().scale(mega ? 1.15D : 0.55D);
                nearby.push(push.x, mega ? 0.35D : 0.18D, push.z);
                nearby.hurtMarked = true;
            }
        }
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(mega ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION,
                    hitPos.x, hitPos.y, hitPos.z, mega ? 1 : 2, 0.2D, 0.2D, 0.2D, 0.02D);
            sl.sendParticles(mega ? TRAIL_MEGA : ParticleTypes.FLAME,
                    hitPos.x, hitPos.y, hitPos.z, mega ? 26 : 16, radius * 0.35D, 0.3D, radius * 0.35D, 0.12D);
        }
        this.level().playSound(null, hitPos.x, hitPos.y, hitPos.z,
                mega ? ModSounds.UNIBEAM_FIRE.get() : ModSounds.GROUND_POUND_IMPACT.get(),
                this.getSoundSource(), mega ? 1.1F : 0.75F, mega ? 0.8F : 1.3F);
    }

    private void applyZeroPointStasis(
            Vec3 hitPos,
            Entity directTarget,
            Entity owner,
            DamageSource source,
            float radius,
            float dmg
    ) {
        LivingEntity primaryTarget = directTarget instanceof LivingEntity living
                && ProjectileCombatHelper.isValidLivingTarget(owner, living) ? living : null;
        AABB box = new AABB(hitPos, hitPos).inflate(radius);
        for (LivingEntity nearby : this.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (!ProjectileCombatHelper.isValidLivingTarget(owner, nearby)) {
                continue;
            }
            if (primaryTarget == null) {
                primaryTarget = nearby;
            }
            if (nearby != directTarget) {
                nearby.hurt(source, dmg * 0.45F);
            }
            nearby.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 52, 4));
            nearby.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 16, 1));
            nearby.setDeltaMovement(0.0D, 0.22D, 0.0D);
            nearby.hurtMarked = true;
        }

        if (primaryTarget != null && owner instanceof LivingEntity livingOwner) {
            var nanoState = livingOwner.getData(ModAttachments.NANO_STATE);
            nanoState.setZeroStasis(primaryTarget.getId(), 50);
            if (livingOwner instanceof ServerPlayer sp) {
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(sp, new NanoBeamPayload(
                        NanoBeamPayload.VFX_ZERO_STASIS,
                        sp.getX(), sp.getY() + 1.2D, sp.getZ(),
                        primaryTarget.getX(), primaryTarget.getY() + primaryTarget.getBbHeight() * 0.5D, primaryTarget.getZ(),
                        primaryTarget.getId()
                ));
            }
        }

        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.WITCH, hitPos.x, hitPos.y, hitPos.z,
                    22, 0.45D, 0.45D, 0.45D, 0.08D);
            sl.sendParticles(TRAIL_ZERO, hitPos.x, hitPos.y, hitPos.z,
                    20, 0.4D, 0.4D, 0.4D, 0.06D);
        }
        this.level().playSound(null, hitPos.x, hitPos.y, hitPos.z,
                ModSounds.SUIT_POWER_UP.get(), this.getSoundSource(), 0.9F, 0.65F);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("Kind", getKind());
        compound.putFloat("Damage", getDamage());
        compound.putFloat("BlastRadius", getBlastRadius());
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
        if (compound.contains("BlastRadius")) {
            entityData.set(BLAST_RADIUS, compound.getFloat("BlastRadius"));
        }
    }
}
