package com.stark.ironman.entity;

import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModEntities;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.nano.NanoCombatController;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Mark L Nanotech grappling hook projectile. Anchors onto terrain to zip the wearer toward
 * the grapple point, or latches onto enemies to yank them toward the player.
 */
public class NanoHookEntity extends Projectile {
    private static final EntityDataAccessor<Boolean> ANCHORED =
            SynchedEntityData.defineId(NanoHookEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> HOOKED_ENTITY_ID =
            SynchedEntityData.defineId(NanoHookEntity.class, EntityDataSerializers.INT);
    private static final double MAX_RANGE_SQR = 42.0D * 42.0D;

    private int reelTicks;
    @Nullable
    private UUID hookedEntityUuid;

    public NanoHookEntity(EntityType<? extends NanoHookEntity> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    public NanoHookEntity(Level level, LivingEntity owner) {
        this(ModEntities.NANO_HOOK.get(), level);
        this.setOwner(owner);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(ANCHORED, false);
        builder.define(HOOKED_ENTITY_ID, -1);
    }

    public boolean isAnchored() {
        return entityData.get(ANCHORED);
    }

    public int getHookedEntityId() {
        return entityData.get(HOOKED_ENTITY_ID);
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target)
                && target instanceof LivingEntity
                && ProjectileCombatHelper.canProjectileHit(this.getOwner(), target);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (!isAnchored() && getHookedEntityId() < 0) {
                Vec3 vel = this.getDeltaMovement();
                this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
                this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(), this.getZ(), 0, 0, 0);
            }
            return;
        }

        Entity owner = this.getOwner();
        if (!(owner instanceof LivingEntity livingOwner)
                || !livingOwner.isAlive()
                || (livingOwner instanceof Player p && p.isSpectator())
                || !NanoCombatController.hasNanotechChestplate(livingOwner)) {
            releaseAndDiscard();
            return;
        }
        if (this.tickCount > 90
                || livingOwner.level() != this.level()
                || this.distanceToSqr(livingOwner) > MAX_RANGE_SQR) {
            releaseAndDiscard();
            return;
        }

        int hookedId = getHookedEntityId();
        if (hookedId < 0 && hookedEntityUuid != null && this.level() instanceof ServerLevel sl) {
            Entity restored = sl.getEntity(hookedEntityUuid);
            if (restored instanceof LivingEntity && restored.isAlive()
                    && ProjectileCombatHelper.canProjectileHit(livingOwner, restored)) {
                hookedId = restored.getId();
                this.entityData.set(HOOKED_ENTITY_ID, hookedId);
            } else {
                releaseAndDiscard();
                return;
            }
        }
        if (hookedId >= 0) {
            tickEntityYank(livingOwner, hookedId);
            return;
        }

        if (isAnchored()) {
            tickBlockReel(livingOwner);
            return;
        }

        HitResult hitResult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (hitResult.getType() != HitResult.Type.MISS) {
            this.onHit(hitResult);
            if (this.isRemoved()) {
                return;
            }
        }

        if (!isAnchored() && getHookedEntityId() < 0) {
            Vec3 vel = this.getDeltaMovement();
            this.setPos(this.getX() + vel.x, this.getY() + vel.y, this.getZ() + vel.z);
        }
    }

    private void tickBlockReel(LivingEntity owner) {
        reelTicks++;
        if (owner.isShiftKeyDown() || reelTicks > 48) {
            releaseAndDiscard();
            return;
        }
        Vec3 ownerPos = owner.getEyePosition();
        Vec3 delta = this.position().subtract(ownerPos);
        double dist = delta.length();
        if (dist < 2.25D) {
            if (owner instanceof Player player) {
                player.setDeltaMovement(player.getDeltaMovement().scale(0.65D).add(0.0D, 0.16D, 0.0D));
                player.hurtMarked = true;
            }
            if (owner instanceof ServerPlayer sp) {
                sp.connection.aboveGroundTickCount = 0;
            }
            releaseAndDiscard();
            return;
        }

        Vec3 pull = delta.normalize().scale(Math.min(1.45D, 0.72D + dist * 0.045D));
        owner.setDeltaMovement(pull);
        owner.resetFallDistance();
        owner.hurtMarked = true;
        if (owner instanceof ServerPlayer sp) {
            sp.connection.aboveGroundTickCount = 0;
        }
    }

    private void tickEntityYank(LivingEntity owner, int targetId) {
        reelTicks++;
        Entity target = this.level().getEntity(targetId);
        if (target == null || !target.isAlive() || !ProjectileCombatHelper.canProjectileHit(owner, target) || reelTicks > 18) {
            releaseAndDiscard();
            return;
        }
        this.setPos(target.getX(), target.getY() + target.getBbHeight() * 0.55D, target.getZ());
        Vec3 pull = owner.position().add(0.0D, 0.65D, 0.0D).subtract(target.position());
        double dist = pull.length();
        if (dist < 2.1D) {
            releaseAndDiscard();
            return;
        }
        Vec3 vel = pull.normalize().scale(Math.min(1.35D, 0.55D + dist * 0.05D));
        target.setDeltaMovement(vel.x, Math.max(0.20D, vel.y), vel.z);
        target.hurtMarked = true;
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!this.level().isClientSide) {
            this.entityData.set(ANCHORED, true);
            this.setDeltaMovement(Vec3.ZERO);
            this.setPos(result.getLocation());
            this.level().playSound(null, this.blockPosition(), ModSounds.HELMET_TOGGLE.get(),
                    this.getSoundSource(), 0.7F, 1.6F);
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (!ProjectileCombatHelper.canProjectileHit(owner, target) || !(target instanceof LivingEntity)) {
            return;
        }
        if (!this.level().isClientSide) {
            if (owner instanceof LivingEntity livingOwner) {
                target.hurt(this.damageSources().mobProjectile(this, livingOwner), 5.0F);
            }
            this.hookedEntityUuid = target.getUUID();
            this.entityData.set(HOOKED_ENTITY_ID, target.getId());
            this.setDeltaMovement(Vec3.ZERO);
            this.level().playSound(null, this.blockPosition(), ModSounds.HELMET_TOGGLE.get(),
                    this.getSoundSource(), 0.8F, 1.4F);
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 0.8D, target.getZ(),
                        12, 0.2D, 0.2D, 0.2D, 0.06D);
            }
        }
    }

    private void releaseAndDiscard() {
        Entity owner = this.getOwner();
        if (owner instanceof LivingEntity living) {
            var state = living.getData(ModAttachments.NANO_STATE);
            if (state.getHookEntityId() == this.getId()) {
                state.setHookEntityId(-1);
            }
        }
        this.discard();
    }

    @Override
    public void onRemovedFromLevel() {
        Entity owner = this.getOwner();
        if (owner instanceof LivingEntity living) {
            var state = living.getData(ModAttachments.NANO_STATE);
            if (state.getHookEntityId() == this.getId()) {
                state.setHookEntityId(-1);
            }
        }
        super.onRemovedFromLevel();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("Anchored", isAnchored());
        if (hookedEntityUuid != null) {
            compound.putUUID("HookedEntityUuid", hookedEntityUuid);
        }
        compound.putInt("ReelTicks", reelTicks);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("Anchored")) {
            entityData.set(ANCHORED, compound.getBoolean("Anchored"));
        }
        hookedEntityUuid = compound.hasUUID("HookedEntityUuid") ? compound.getUUID("HookedEntityUuid") : null;
        entityData.set(HOOKED_ENTITY_ID, -1);
        reelTicks = compound.getInt("ReelTicks");
    }
}
