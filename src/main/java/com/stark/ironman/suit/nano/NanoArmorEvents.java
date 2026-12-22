package com.stark.ironman.suit.nano;

import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.entity.ProjectileCombatHelper;
import com.stark.ironman.entity.RepulsorBlastEntity;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * Server-side event handler wiring Displacer Sentry amplification on Repulsor shots,
 * empty-hand Nano Blade sweeps on left-click target hits, and Buckler / Aegis Hard-Light
 * frontal shield blocking & projectile reflection.
 */
public final class NanoArmorEvents {
    private static final String TAG_SENTRY_AMPED = "ironman_sentry_amped";

    private NanoArmorEvents() {
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof RepulsorBlastEntity blast)) {
            return;
        }
        if (blast.getPersistentData().getBoolean(TAG_SENTRY_AMPED)) {
            return;
        }
        if (blast.getOwner() instanceof LivingEntity owner && NanoCombatController.areDisplacerSentriesDeployed(owner)) {
            blast.getPersistentData().putBoolean(TAG_SENTRY_AMPED, true);
            blast.setDamage(blast.getDamage() * 1.45F);
            Vec3 vel = blast.getDeltaMovement();
            blast.setDeltaMovement(vel.scale(1.22D));
            Vec3 focusPoint = blast.position().add(vel.normalize().scale(2.5D));
            NanoCombatController.broadcastSentryConvergence(owner, focusPoint);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()
                && NanoCombatController.hasNanotechChestplate(player)
                && NanoCombatController.getActiveAttachment(player) == NanoAttachmentType.BLADE_BUCKLER
                && !com.stark.ironman.suit.combatmode.CombatModeController.isCombatModeActive(player)) {
            NanoCombatController.performBladeSlash(player);
        }
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide() || !NanoCombatController.isIntegratedShieldBlocking(defender)) {
            return;
        }
        var damageSource = event.getSource();
        if (damageSource.is(DamageTypeTags.BYPASSES_SHIELD)
                || damageSource.is(DamageTypeTags.BYPASSES_ARMOR)
                || damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }

        Vec3 sourcePos = damageSource.getSourcePosition();
        if (sourcePos == null && damageSource.getEntity() != null) {
            sourcePos = damageSource.getEntity().position();
        }
        if (sourcePos == null) {
            // Non-directional environmental/status damage (drowning, poison, void, fire tick, etc.) cannot be shield-blocked
            return;
        }

        Vec3 toSource = sourcePos.subtract(defender.position());
        Vec3 horizDir = new Vec3(toSource.x, 0.0D, toSource.z);
        Vec3 look = defender.getLookAngle();
        Vec3 horizLook = new Vec3(look.x, 0.0D, look.z);
        if (horizDir.lengthSqr() > 0.001D && horizLook.lengthSqr() > 0.001D) {
            double dot = horizDir.normalize().dot(horizLook.normalize());
            if (dot < -0.15D) {
                // Attack arrived from directly behind defender
                return;
            }
        }

        NanoAttachmentType active = NanoCombatController.getActiveAttachment(defender);
        boolean isAegis = active == NanoAttachmentType.AEGIS_SHIELD;
        Entity direct = damageSource.getDirectEntity();

        // Aegis hard-light shield reflects incoming deflectable projectiles when powered
        if (direct instanceof Projectile projectile) {
            if (!ProjectileCombatHelper.isDeflectableProjectile(projectile)) {
                return;
            }
            if (SuitEnergyHelper.consumePieceOrSuitEnergy(defender, EquipmentSlot.CHEST,
                    IronManConfig.scaleNanoEnergy(250))) {
                if (isAegis) {
                    Vec3 reflectDir = defender.getLookAngle().normalize();
                    projectile.setOwner(defender);
                    projectile.setDeltaMovement(reflectDir.scale(Math.max(1.35D, projectile.getDeltaMovement().length() * 1.15D)));
                    projectile.hurtMarked = true;
                }
                event.setCanceled(true);
                spawnShieldParryEffects(defender, isAegis);
            }
            return;
        }

        // Physical Buckler / Hard-Light shield absorbs most frontal melee damage
        if (SuitEnergyHelper.consumePieceOrSuitEnergy(defender, EquipmentSlot.CHEST,
                IronManConfig.scaleNanoEnergy(180))) {
            float reduced = event.getAmount() * (isAegis ? 0.12F : 0.25F);
            event.setAmount(reduced);
            if (damageSource.getEntity() instanceof LivingEntity attacker
                    && direct == attacker
                    && attacker != defender) {
                Vec3 away = attacker.position().subtract(defender.position());
                if (away.lengthSqr() > 0.001D) {
                    Vec3 push = away.normalize().scale(isAegis ? 0.65D : 0.45D);
                    attacker.push(push.x, 0.22D, push.z);
                    attacker.hurtMarked = true;
                }
            }
            spawnShieldParryEffects(defender, isAegis);
        }
    }

    private static void spawnShieldParryEffects(LivingEntity defender, boolean isAegis) {
        if (defender.level() instanceof ServerLevel sl) {
            Vec3 front = defender.getEyePosition().add(defender.getLookAngle().scale(0.85D));
            sl.sendParticles(
                    isAegis ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CRIT,
                    front.x, front.y - 0.15D, front.z,
                    12, 0.25D, 0.25D, 0.25D, 0.06D
            );
        }
        defender.level().playSound(
                null,
                defender.blockPosition(),
                isAegis ? ModSounds.SUIT_POWER_UP.get() : ModSounds.HELMET_TOGGLE.get(),
                defender.getSoundSource(),
                0.75F,
                isAegis ? 1.5F : 0.9F
        );
    }
}
