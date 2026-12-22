package com.stark.ironman.suit.heavy;

import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.entity.HeavyMicroMissileEntity;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.network.HeavyStateSyncPayload;
import com.stark.ironman.network.HeavyVfxPayload;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.SuitCustomizationHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Server-authoritative gameplay & combat controller for War Machine (Shoulder Minigun + Auto-Turret,
 * Micro-Missile & Rocket Pods, Sonic Cannon, Non-Lethal Tasers) and Hulkbuster (Jackhammer Piston Arm,
 * Carapace Micro-Missile Pods, Reinforced Grappling Claws & Restraints).
 */
public final class HeavyCombatController {
    private HeavyCombatController() {
    }

    public static Optional<IronManSuitTier> getHeavyChestTier(LivingEntity entity) {
        if (entity == null) {
            return Optional.empty();
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getItem() instanceof IronManArmorItem armor && armor.getType() == ArmorItem.Type.CHESTPLATE) {
            IronManSuitTier tier = armor.getSuitTier();
            if (tier == IronManSuitTier.WAR_MACHINE || tier == IronManSuitTier.HULKBUSTER) {
                return Optional.of(tier);
            }
        }
        return Optional.empty();
    }

    public static boolean hasHeavyChestplate(LivingEntity entity) {
        return getHeavyChestTier(entity).isPresent();
    }

    public static HeavyAttachmentsComponent getChestComponent(LivingEntity entity) {
        if (!hasHeavyChestplate(entity)) {
            return HeavyAttachmentsComponent.EMPTY;
        }
        return entity.getItemBySlot(EquipmentSlot.CHEST)
                .getOrDefault(ModDataComponents.HEAVY_ATTACHMENTS.get(), HeavyAttachmentsComponent.EMPTY);
    }

    public static List<HeavyAttachmentType> getInstalledForSuit(LivingEntity entity) {
        Optional<IronManSuitTier> tierOpt = getHeavyChestTier(entity);
        if (tierOpt.isEmpty()) {
            return List.of();
        }
        IronManSuitTier tier = tierOpt.get();
        HeavyAttachmentsComponent comp = getChestComponent(entity);
        List<HeavyAttachmentType> out = new ArrayList<>();
        for (HeavyAttachmentType type : HeavyAttachmentType.values()) {
            if (type.getRequiredTier() == tier && comp.hasInstalled(type)) {
                out.add(type);
            }
        }
        return out;
    }

    public static HeavyAttachmentType getActiveAttachment(LivingEntity entity) {
        Optional<IronManSuitTier> tierOpt = getHeavyChestTier(entity);
        if (tierOpt.isEmpty()) {
            return null;
        }
        HeavyAttachmentsComponent comp = getChestComponent(entity);
        HeavyAttachmentType active = comp.getActiveType();
        if (active != null && active.getRequiredTier() == tierOpt.get() && comp.hasInstalled(active)) {
            return active;
        }
        List<HeavyAttachmentType> installed = getInstalledForSuit(entity);
        return installed.isEmpty() ? null : installed.get(0);
    }

    public static void handleSelectAttachment(Player player, String attachmentId) {
        if (player == null || player.level().isClientSide || !player.isAlive() || player.isSpectator()) {
            return;
        }
        Optional<IronManSuitTier> tierOpt = getHeavyChestTier(player);
        HeavyAttachmentType target = HeavyAttachmentType.byId(attachmentId);
        if (tierOpt.isEmpty() || target == null || target.getRequiredTier() != tierOpt.get()) {
            return;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        HeavyAttachmentsComponent comp = chest.getOrDefault(
                ModDataComponents.HEAVY_ATTACHMENTS.get(), HeavyAttachmentsComponent.EMPTY);
        if (!comp.hasInstalled(target) || comp.getActiveType() == target) {
            return;
        }
        chest.set(ModDataComponents.HEAVY_ATTACHMENTS.get(), comp.withActive(target));
        if (player instanceof ServerPlayer sp && com.stark.ironman.suit.combatmode.CombatModeController.isCombatModeActive(sp)) {
            if (com.stark.ironman.suit.combatmode.ManifestedForm.fromHeavy(target) != null) {
                com.stark.ironman.suit.combatmode.CombatModeController.engageHeavyMode(sp, target);
            } else {
                com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(sp);
            }
        }
        if (player instanceof ServerPlayer sp) {
            syncNow(sp, sp.getData(ModAttachments.HEAVY_STATE));
        }
    }

    public static void toggleAutoTurret(ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (getHeavyChestTier(player).orElse(null) != IronManSuitTier.WAR_MACHINE
                || !getChestComponent(player).hasInstalled(HeavyAttachmentType.WM_SHOULDER_MINIGUN)) {
            player.displayClientMessage(Component.translatable("message.ironman.wm_minigun_not_installed"), true);
            return;
        }
        HeavyStateAttachment state = player.getData(ModAttachments.HEAVY_STATE);
        boolean next = !state.isAutoTurretEnabled();
        state.setAutoTurretEnabled(next);
        player.level().playSound(null, player.blockPosition(), ModSounds.SUIT_POWER_UP.get(),
                player.getSoundSource(), 0.75F, next ? 1.4F : 0.7F);
        player.displayClientMessage(Component.translatable(
                next ? "message.ironman.wm_turret_on" : "message.ironman.wm_turret_off"), true);
        if (next) {
            com.stark.ironman.suit.JarvisVoiceController.onWarMachineTurretOnline(player);
        }
        syncNow(player, state);
    }

    public static void handleUseActive(Player player, boolean sneaking) {
        if (player == null || !(player.level() instanceof ServerLevel) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        Optional<IronManSuitTier> tierOpt = getHeavyChestTier(player);
        if (tierOpt.isEmpty()) {
            return;
        }
        HeavyAttachmentType active = getActiveAttachment(player);
        if (active == null) {
            player.displayClientMessage(Component.translatable("message.ironman.heavy_no_attachments"), true);
            return;
        }

        // Convenience: Sneak + Z on Shoulder Minigun toggles Auto-Turret
        if (sneaking && active == HeavyAttachmentType.WM_SHOULDER_MINIGUN && player instanceof ServerPlayer sp) {
            toggleAutoTurret(sp);
            return;
        }

        // Combat Mode for heavy hand-held armaments (Tasers, Jackhammer Arm)
        if (com.stark.ironman.suit.combatmode.ManifestedForm.fromHeavy(active) != null
                && player instanceof ServerPlayer sp) {
            String key = "heavy:" + active.getId();
            if (sneaking && com.stark.ironman.suit.combatmode.CombatModeController.isCombatModeActive(sp)) {
                com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(sp);
                return;
            }
            if (!com.stark.ironman.suit.combatmode.CombatModeController.isModeDeployed(sp, key)) {
                com.stark.ironman.suit.combatmode.CombatModeController.engageHeavyMode(sp, active);
                return;
            }
        }

        HeavyStateAttachment state = player.getData(ModAttachments.HEAVY_STATE);
        if (state.getAttachmentCooldown() > 0) {
            return;
        }

        if (active == HeavyAttachmentType.HB_SEISMIC_STOMP) {
            performSeismicFootSmash(player, state);
            return;
        }
        if (!(player instanceof ServerPlayer sp)) {
            return;
        }
        switch (active) {
            case WM_SHOULDER_MINIGUN -> fireManualMinigunBurst(sp, state);
            case WM_MISSILE_PODS -> fireMissilePods(sp, state, false);
            case WM_SONIC_CANNON -> fireSonicCannon(sp, state);
            case WM_NONLETHAL_TASER -> fireNonLethalTaser(sp, state);
            case HB_JACKHAMMER_ARM -> performJackhammerPunch(sp, true);
            case HB_MISSILE_PODS -> fireMissilePods(sp, state, true);
            default -> {
            }
        }
    }

    public static boolean triggerTaserFromHand(ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator()
                || getHeavyChestTier(player).orElse(null) != IronManSuitTier.WAR_MACHINE
                || !getChestComponent(player).hasInstalled(HeavyAttachmentType.WM_NONLETHAL_TASER)) {
            return false;
        }
        HeavyStateAttachment state = player.getData(ModAttachments.HEAVY_STATE);
        if (state.getAttachmentCooldown() > 0) {
            return false;
        }
        return fireNonLethalTaser(player, state);
    }

    private static void fireManualMinigunBurst(ServerPlayer player, HeavyStateAttachment state) {
        int fired = 0;
        Vec3 muzzle = getShoulderMinigunMuzzle(player);
        Vec3 look = player.getLookAngle().normalize();

        for (int round = 0; round < 3; round++) {
            CgsAmmoHelper.BulletResult bullet = CgsAmmoHelper.peekGatlingRound(player);
            if (bullet == CgsAmmoHelper.BulletResult.NONE) {
                if (fired == 0) {
                    warnNoCgsAmmo(player, state, "message.ironman.cgs_need_gatling");
                    return;
                }
                break;
            }
            int feCost = IronManConfig.scaleHeavyEnergy(bullet == CgsAmmoHelper.BulletResult.STANDALONE_FE ? 700 : 250);
            if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST, feCost)) {
                if (fired == 0) {
                    player.displayClientMessage(Component.translatable("message.ironman.insufficient_energy"), true);
                    return;
                }
                break;
            }
            bullet = CgsAmmoHelper.consumeGatlingRound(player);
            if (bullet == CgsAmmoHelper.BulletResult.NONE) {
                break;
            }
            Vec3 spread = look.add(
                    (player.getRandom().nextDouble() - 0.5D) * 0.045D,
                    (player.getRandom().nextDouble() - 0.5D) * 0.045D,
                    (player.getRandom().nextDouble() - 0.5D) * 0.045D
            ).normalize();
            fireMinigunShotRay(player, muzzle, spread, bullet == CgsAmmoHelper.BulletResult.CGS_PIERCING);
            fired++;
        }

        if (fired > 0) {
            state.triggerMinigunSpin(14, 0.0F, player.getXRot() * Mth.DEG_TO_RAD);
            state.startCooldown(IronManConfig.scaleHeavyCooldown(HeavyAttachmentType.WM_SHOULDER_MINIGUN.getCooldownTicks()));
            player.level().playSound(null, player.blockPosition(), ModSounds.REPULSOR_FIRE.get(),
                    player.getSoundSource(), 0.75F, 1.8F);
            syncNow(player, state);
        }
    }

    private static void fireMinigunShotRay(ServerPlayer player, Vec3 muzzle, Vec3 dir, boolean piercing) {
        double range = 40.0D;
        Vec3 end = muzzle.add(dir.scale(range));
        ClipContext ctx = new ClipContext(muzzle, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
        BlockHitResult blockHit = player.level().clip(ctx);
        double maxDist = blockHit.getType() != HitResult.Type.MISS
                ? blockHit.getLocation().distanceTo(muzzle)
                : range;
        Vec3 blockEnd = muzzle.add(dir.scale(maxDist));

        AABB rayBox = player.getBoundingBox().expandTowards(dir.scale(maxDist)).inflate(1.2D);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
                player.level(), player, muzzle, blockEnd, rayBox,
                e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e)
        );

        Vec3 hitPos = blockEnd;
        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity victim) {
            hitPos = entityHit.getLocation();
            float mult = SuitCustomizationHelper.getWeaponDamageMultiplier(player) * IronManConfig.getHeavyDamageScale();
            float baseDmg = (piercing ? 9.5F : 6.8F) * mult;
            victim.invulnerableTime = 0;
            victim.hurt(player.damageSources().playerAttack(player), baseDmg);
            if (piercing) {
                victim.invulnerableTime = 0;
                victim.hurt(player.damageSources().indirectMagic(player, player), 3.2F * mult);
            }
            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.CRIT, hitPos.x, hitPos.y, hitPos.z, 6, 0.1D, 0.1D, 0.1D, 0.08D);
            }
        } else if (blockHit.getType() != HitResult.Type.MISS && player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SMOKE, hitPos.x, hitPos.y, hitPos.z, 4, 0.05D, 0.05D, 0.05D, 0.03D);
        }

        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HeavyVfxPayload(
                piercing ? HeavyVfxPayload.VFX_MINIGUN_PIERCING : HeavyVfxPayload.VFX_MINIGUN_TRACER,
                muzzle.x, muzzle.y, muzzle.z, hitPos.x, hitPos.y, hitPos.z, player.getId()
        ));
    }

    private static void fireMissilePods(ServerPlayer player, HeavyStateAttachment state, boolean hulkbuster) {
        CgsAmmoHelper.RocketResult rocket = CgsAmmoHelper.peekRocket(player);
        if (rocket == CgsAmmoHelper.RocketResult.NONE) {
            warnNoCgsAmmo(player, state, "message.ironman.cgs_need_rockets");
            return;
        }
        HeavyAttachmentType type = hulkbuster
                ? HeavyAttachmentType.HB_MISSILE_PODS
                : HeavyAttachmentType.WM_MISSILE_PODS;
        int feCost = IronManConfig.scaleHeavyEnergy(rocket == CgsAmmoHelper.RocketResult.STANDALONE_FE
                ? (hulkbuster ? 11_000 : 8_500)
                : type.getEnergyCost());
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST, feCost)) {
            player.displayClientMessage(Component.translatable("message.ironman.insufficient_energy"), true);
            return;
        }
        rocket = CgsAmmoHelper.consumeRocket(player);
        if (rocket == CgsAmmoHelper.RocketResult.NONE) {
            warnNoCgsAmmo(player, state, "message.ironman.cgs_need_rockets");
            return;
        }

        int count = (hulkbuster ? 6 : 4) + (rocket == CgsAmmoHelper.RocketResult.CGS_HEAVY ? 2 : 0);
        float mult = SuitCustomizationHelper.getWeaponDamageMultiplier(player) * IronManConfig.getHeavyDamageScale();
        float dmg = (hulkbuster ? 16.0F : 11.5F) * mult;
        float blastPower = hulkbuster ? 2.8F : 2.1F;
        if (rocket == CgsAmmoHelper.RocketResult.CGS_HEAVY) {
            blastPower += 0.45F;
        }

        Vec3 look = player.getLookAngle().normalize();
        Vec3 rawRight = look.cross(new Vec3(0, 1, 0));
        Vec3 right = rawRight.lengthSqr() < 0.001D ? new Vec3(1, 0, 0) : rawRight.normalize();
        Vec3 up = right.cross(look).normalize();
        int lockedTarget = player.getData(ModAttachments.SUIT_STATE).getLockedTargetEntityId();

        for (int i = 0; i < count; i++) {
            double side = (i % 2 == 0 ? -1.0D : 1.0D) * (0.45D + (i / 2) * 0.16D);
            double vertical = 0.25D + (i / 2) * 0.12D;
            Vec3 spawnPos = player.getEyePosition()
                    .add(right.scale(side))
                    .add(up.scale(vertical))
                    .add(look.scale(0.65D));
            Vec3 launchDir = look
                    .add(right.scale(side * 0.14D))
                    .add(up.scale(0.06D + (i % 3) * 0.04D))
                    .normalize();

            HeavyMicroMissileEntity missile = new HeavyMicroMissileEntity(
                    player.level(),
                    player,
                    hulkbuster ? HeavyMicroMissileEntity.KIND_HULKBUSTER : HeavyMicroMissileEntity.KIND_WAR_MACHINE,
                    dmg,
                    blastPower,
                    lockedTarget
            );
            missile.setPos(spawnPos);
            missile.setDeltaMovement(launchDir.scale(hulkbuster ? 1.55D : 1.78D));
            player.level().addFreshEntity(missile);
        }

        player.level().playSound(null, player.blockPosition(), ModSounds.GROUND_POUND_IMPACT.get(),
                player.getSoundSource(), 1.0F, hulkbuster ? 0.78F : 1.25F);
        state.startCooldown(IronManConfig.scaleHeavyCooldown(type.getCooldownTicks()));
        syncNow(player, state);
    }

    private static void fireSonicCannon(ServerPlayer player, HeavyStateAttachment state) {
        HeavyAttachmentType type = HeavyAttachmentType.WM_SONIC_CANNON;
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                IronManConfig.scaleHeavyEnergy(type.getEnergyCost()))) {
            player.displayClientMessage(Component.translatable("message.ironman.insufficient_energy"), true);
            return;
        }

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        float dmg = 13.5F * SuitCustomizationHelper.getWeaponDamageMultiplier(player) * IronManConfig.getHeavyDamageScale();
        AABB coneBox = player.getBoundingBox().expandTowards(look.scale(14.0D)).inflate(3.5D);

        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, coneBox)) {
            if (target == player || !target.isAlive() || target.isSpectator() || player.isAlliedTo(target)) {
                continue;
            }
            Vec3 toTarget = target.getBoundingBox().getCenter().subtract(eye);
            double dist = toTarget.length();
            if (dist < 0.1D || dist > 14.5D || toTarget.normalize().dot(look) < 0.45D) {
                continue;
            }
            if (target.hurt(player.damageSources().sonicBoom(player), dmg)) {
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 110, 0));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 110, 2));
                Vec3 knock = toTarget.normalize().scale(1.65D);
                target.push(knock.x, 0.36D, knock.z);
                target.hurtMarked = true;
            }
        }

        // Shatter brittle glass / ice blocks inside acoustic cone (respecting config, permissions & claim protection)
        if (IronManConfig.allowSonicCannonBlockBreaking()
                && player.mayBuild()
                && player.level() instanceof ServerLevel sl) {
            for (int step = 2; step <= 11; step++) {
                Vec3 sample = eye.add(look.scale(step));
                BlockPos center = BlockPos.containing(sample);
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
                    if (!sl.isLoaded(pos)) {
                        continue;
                    }
                    BlockState bs = sl.getBlockState(pos);
                    if (bs.isAir()) {
                        continue;
                    }
                    String name = bs.getBlock().getDescriptionId();
                    if (bs.is(BlockTags.ICE) || name.contains("glass")) {
                        BlockPos immutablePos = pos.immutable();
                        if (sl.mayInteract(player, immutablePos)
                                && !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(sl, immutablePos, bs, player)).isCanceled()) {
                            sl.destroyBlock(immutablePos, true, player);
                        }
                    }
                }
            }
        }

        Vec3 end = eye.add(look.scale(13.0D));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HeavyVfxPayload(
                HeavyVfxPayload.VFX_SONIC_WAVE, eye.x, eye.y - 0.1D, eye.z,
                end.x, end.y, end.z, player.getId()));
        player.level().playSound(null, player.blockPosition(), ModSounds.UNIBEAM_FIRE.get(),
                player.getSoundSource(), 1.1F, 0.52F);

        state.triggerSonicPulse(16);
        state.startCooldown(IronManConfig.scaleHeavyCooldown(type.getCooldownTicks()));
        syncNow(player, state);
    }

    private static boolean fireNonLethalTaser(ServerPlayer player, HeavyStateAttachment state) {
        HeavyAttachmentType type = HeavyAttachmentType.WM_NONLETHAL_TASER;
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                IronManConfig.scaleHeavyEnergy(type.getEnergyCost()))) {
            player.displayClientMessage(Component.translatable("message.ironman.insufficient_energy"), true);
            return false;
        }

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 rawEnd = eye.add(look.scale(19.0D));
        BlockHitResult blockHit = player.level().clip(
                new ClipContext(eye, rawEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)
        );
        Vec3 end = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : rawEnd;
        double maxDist = end.distanceTo(eye);
        AABB box = player.getBoundingBox().expandTowards(look.scale(maxDist)).inflate(1.5D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player.level(), player, eye, end, box,
                e -> e != player && e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e)
        );

        Vec3 targetPos = end;
        if (hit != null && hit.getEntity() instanceof LivingEntity victim) {
            targetPos = victim.getBoundingBox().getCenter();
            // Strictly non-lethal shock: leaves target alive with at least 1.0F HP
            float safeDmg = Math.min(7.5F, Math.max(0.0F, victim.getHealth() - 1.0F));
            boolean stunned = safeDmg <= 0.1F && !victim.isInvulnerable();
            if (safeDmg > 0.1F) {
                stunned = victim.hurt(player.damageSources().indirectMagic(player, player), safeDmg);
                if (victim.isAlive() && victim.getHealth() < 1.0F) {
                    victim.setHealth(1.0F);
                }
            }
            if (stunned) {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 110, 4));
                victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 110, 2));
                victim.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 110, 2));
                victim.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
            }

            if (player.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        targetPos.x, targetPos.y, targetPos.z, 24, 0.35D, 0.45D, 0.35D, 0.12D);
            }
        }

        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HeavyVfxPayload(
                HeavyVfxPayload.VFX_TASER_ARC, eye.x, eye.y - 0.15D, eye.z,
                targetPos.x, targetPos.y, targetPos.z, player.getId()));
        player.level().playSound(null, player.blockPosition(), ModSounds.REPULSOR_FIRE.get(),
                player.getSoundSource(), 0.75F, 1.9F);
        state.startCooldown(IronManConfig.scaleHeavyCooldown(type.getCooldownTicks()));
        syncNow(player, state);
        return true;
    }

    public static boolean performJackhammerPunch(ServerPlayer player, boolean chargedSlam) {
        if (player == null || !player.isAlive() || player.isSpectator()
                || getHeavyChestTier(player).orElse(null) != IronManSuitTier.HULKBUSTER
                || !getChestComponent(player).hasInstalled(HeavyAttachmentType.HB_JACKHAMMER_ARM)) {
            return false;
        }
        HeavyStateAttachment state = player.getData(ModAttachments.HEAVY_STATE);
        if (state.getJackhammerAnimTicks() > 4 || (chargedSlam && state.getAttachmentCooldown() > 0)) {
            return false;
        }
        if (!chargedSlam && !state.tryAcquireJackhammerPunchCooldown(player.tickCount, 12)) {
            return false;
        }
        int cost = IronManConfig.scaleHeavyEnergy(
                chargedSlam ? HeavyAttachmentType.HB_JACKHAMMER_ARM.getEnergyCost() : 1_100);
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST, cost)) {
            player.displayClientMessage(Component.translatable("message.ironman.insufficient_energy"), true);
            return false;
        }

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        float mult = SuitCustomizationHelper.getWeaponDamageMultiplier(player) * IronManConfig.getHeavyDamageScale();
        float baseDmg = (chargedSlam ? 28.0F : 20.0F) * mult;

        Vec3 impactCenter = eye.add(look.scale(3.4D));
        ClipContext ctx = new ClipContext(eye, eye.add(look.scale(5.2D)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
        BlockHitResult blockHit = player.level().clip(ctx);
        if (blockHit.getType() != HitResult.Type.MISS) {
            impactCenter = blockHit.getLocation();
        }

        // Heavy hydraulic entity impact + armor-crushing bonus against high-HP tanks
        AABB smashBox = new AABB(impactCenter, impactCenter).inflate(chargedSlam ? 3.8D : 2.8D);
        boolean hitLiving = false;
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, smashBox)) {
            if (target == player || !target.isAlive() || target.isSpectator() || player.isAlliedTo(target)) {
                continue;
            }
            float bonus = target.getMaxHealth() >= 40.0F ? 10.0F : 0.0F;
            if (target.hurt(player.damageSources().playerAttack(player), baseDmg + bonus)) {
                Vec3 away = target.position().subtract(player.position());
                Vec3 knock = away.lengthSqr() > 0.01D ? away.normalize().scale(chargedSlam ? 1.85D : 1.35D) : look;
                target.push(knock.x, chargedSlam ? 0.58D : 0.38D, knock.z);
                target.hurtMarked = true;
                hitLiving = true;
            }
        }
        if (hitLiving) {
            com.stark.ironman.suit.JarvisVoiceController.onHulkbusterJackhammerHit(player);
        }

        // Destructive Jackhammer block breaking (safely skips bedrock/obsidian & floor directly under feet)
        if (IronManConfig.allowJackhammerBlockBreaking()
                && player.mayBuild()
                && player.level() instanceof ServerLevel sl) {
            BlockPos hitOrigin = blockHit.getType() != HitResult.Type.MISS
                    ? blockHit.getBlockPos()
                    : BlockPos.containing(impactCenter);
            int r = 1;
            int minSafeY = player.getBlockY();
            boolean lookingDown = look.y < -0.65D;
            for (BlockPos pos : BlockPos.betweenClosed(
                    hitOrigin.offset(-r, -r, -r), hitOrigin.offset(r, r, r))) {
                if (!lookingDown && pos.getY() < minSafeY) {
                    continue;
                }
                if (!sl.isLoaded(pos)) {
                    continue;
                }
                BlockState bs = sl.getBlockState(pos);
                float speed = bs.getDestroySpeed(sl, pos);
                if (!bs.isAir() && speed >= 0.0F && speed < 40.0F) {
                    BlockPos immutablePos = pos.immutable();
                    if (sl.mayInteract(player, immutablePos)
                            && !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(sl, immutablePos, bs, player)).isCanceled()) {
                        sl.destroyBlock(immutablePos, true, player);
                    }
                }
            }
        }

        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new HeavyVfxPayload(
                HeavyVfxPayload.VFX_JACKHAMMER_SHOCK,
                impactCenter.x, impactCenter.y, impactCenter.z,
                impactCenter.x, impactCenter.y, impactCenter.z,
                player.getId()
        ));
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.EXPLOSION,
                    impactCenter.x, impactCenter.y, impactCenter.z,
                    chargedSlam ? 2 : 1, 0.25D, 0.25D, 0.25D, 0.04D);
        }
        player.level().playSound(null, BlockPos.containing(impactCenter), ModSounds.GROUND_POUND_IMPACT.get(),
                player.getSoundSource(), 1.15F, chargedSlam ? 0.65F : 0.85F);

        state.triggerJackhammerAnim(12);
        if (chargedSlam) {
            state.startCooldown(IronManConfig.scaleHeavyCooldown(HeavyAttachmentType.HB_JACKHAMMER_ARM.getCooldownTicks()));
        }
        syncNow(player, state);
        return true;
    }

    /**
     * Triggers Hulkbuster's Seismic Foot Smash: a standing hydraulic boot slam unleashing
     * a heavy AOE shockwave, vertical launch, and safe cosmetic surface ground-cracks.
     */
    private static void performSeismicFootSmash(Player player, HeavyStateAttachment state) {
        if (!(player.level() instanceof ServerLevel serverLevel)
                || getHeavyChestTier(player).orElse(null) != IronManSuitTier.HULKBUSTER
                || !getChestComponent(player).hasInstalled(HeavyAttachmentType.HB_SEISMIC_STOMP)) {
            return;
        }

        HeavyAttachmentType type = HeavyAttachmentType.HB_SEISMIC_STOMP;
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                IronManConfig.scaleHeavyEnergy(type.getEnergyCost()))) {
            player.displayClientMessage(Component.translatable("message.ironman.insufficient_energy"), true);
            return;
        }
        Vec3 center = player.position();
        double radius = 8.5D;
        float maxDamage = 20.0F * SuitCustomizationHelper.getWeaponDamageMultiplier(player)
                * IronManConfig.getHeavyDamageScale();

        // Snap slightly downward for a crisp kinetic stomp slam feel
        Vec3 vel = player.getDeltaMovement();
        player.setDeltaMovement(vel.x * 0.25D, Math.min(-0.65D, vel.y), vel.z * 0.25D);
        player.hurtMarked = true;

        AABB area = player.getBoundingBox().inflate(radius, 3.2D, radius);
        List<LivingEntity> victims = serverLevel.getEntitiesOfClass(
                LivingEntity.class, area, e -> e != player && e.isAlive() && !e.isSpectator() && !player.isAlliedTo(e)
        );
        for (LivingEntity target : victims) {
            double dist = target.position().distanceTo(center);
            if (dist <= radius) {
                float falloff = (float) Math.max(0.32D, 1.0D - (dist / (radius + 1.5D)));
                if (target.hurt(player.damageSources().playerAttack(player), maxDamage * falloff)) {
                    Vec3 away = target.position().subtract(center);
                    Vec3 horiz = away.horizontalDistanceSqr() < 0.01D
                            ? new Vec3(0.0D, 0.0D, 1.0D)
                            : new Vec3(away.x, 0.0D, away.z).normalize();
                    double push = 1.65D * falloff;
                    target.push(horiz.x * push, 0.72D * falloff, horiz.z * push);
                    target.hurtMarked = true;
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 3));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 70, 1));
                }
            }
        }

        // Cosmetic surface ground crack + flying non-dropping cobble/turf shards when enabled and mobGriefing is active
        if (IronManConfig.allowSeismicSurfaceCracking()
                && player.mayBuild()
                && serverLevel.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            spawnCosmeticSeismicCracks(serverLevel, player, player.blockPosition(), player.getRandom());
        }

        BlockState under = serverLevel.getBlockState(player.blockPosition().below());
        if (!under.isAir()) {
            serverLevel.sendParticles(
                    new BlockParticleOption(ParticleTypes.BLOCK, under),
                    center.x, center.y + 0.15D, center.z,
                    48, 2.8D, 0.25D, 2.8D, 0.25D
            );
        }
        serverLevel.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.25D, center.z, 3, 1.4D, 0.1D, 1.4D, 0.02D);
        serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 0.2D, center.z, 44, 3.2D, 0.35D, 3.2D, 0.16D);

        PacketDistributor.sendToPlayersNear(serverLevel, null, center.x, center.y, center.z, 64.0D, new HeavyVfxPayload(
                HeavyVfxPayload.VFX_SEISMIC_STOMP,
                center.x, center.y + 0.12D, center.z,
                center.x, center.y + 0.12D, center.z,
                player.getId()
        ));

        state.triggerStompAnim(14);
        state.startCooldown(IronManConfig.scaleHeavyCooldown(type.getCooldownTicks()));
        serverLevel.playSound(null, player.blockPosition(), ModSounds.GROUND_POUND_IMPACT.get(),
                player.getSoundSource(), 1.25F, 0.72F);
        serverLevel.playSound(null, player.blockPosition(), ModSounds.HELMET_TOGGLE.get(),
                player.getSoundSource(), 0.9F, 0.55F);
        if (player instanceof ServerPlayer sp) {
            syncNow(sp, state);
        }
    }

    private static void spawnCosmeticSeismicCracks(
            ServerLevel level,
            Player player,
            BlockPos origin,
            net.minecraft.util.RandomSource rand
    ) {
        int cracked = 0;
        int shards = 0;
        for (int attempt = 0; attempt < 26 && (cracked < 8 || shards < 6); attempt++) {
            double angle = (Math.PI * 2.0D * attempt) / 26.0D + rand.nextDouble() * 0.25D;
            double dist = 2.0D + rand.nextDouble() * 4.5D;
            int bx = Mth.floor(origin.getX() + 0.5D + Math.cos(angle) * dist);
            int bz = Mth.floor(origin.getZ() + 0.5D + Math.sin(angle) * dist);
            BlockPos ground = new BlockPos(bx, origin.getY() - 1, bz);
            if (!level.isLoaded(ground) || !level.isEmptyBlock(ground.above()) || level.getBlockEntity(ground) != null) {
                continue;
            }
            BlockState st = level.getBlockState(ground);
            if (st.isAir() || !st.isCollisionShapeFullBlock(level, ground)) {
                continue;
            }
            if (!level.mayInteract(player, ground)
                    || NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, ground, st, player)).isCanceled()) {
                continue;
            }
            if (shards < 6 && level.isEmptyBlock(ground.above())) {
                FallingBlockEntity shard = FallingBlockEntity.fall(level, ground.above(), st);
                shard.disableDrop();
                shard.dropItem = false;
                shard.setDeltaMovement(
                        Math.cos(angle) * 0.18D,
                        0.32D + rand.nextDouble() * 0.18D,
                        Math.sin(angle) * 0.18D
                );
                shards++;
            }
            if (cracked < 8) {
                BlockState crackedState = crackSurfaceVariant(st);
                if (crackedState != null) {
                    level.setBlock(ground, crackedState, 3);
                    cracked++;
                }
            }
        }
    }

    private static BlockState crackSurfaceVariant(BlockState state) {
        if (state.is(Blocks.STONE)) {
            return Blocks.COBBLESTONE.defaultBlockState();
        }
        if (state.is(Blocks.DEEPSLATE)) {
            return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        }
        if (state.is(Blocks.STONE_BRICKS)) {
            return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        }
        if (state.is(Blocks.DEEPSLATE_BRICKS)) {
            return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
        }
        if (state.is(Blocks.GRASS_BLOCK)) {
            return Blocks.COARSE_DIRT.defaultBlockState();
        }
        return null;
    }

    public static void tickPlayerHeavySystems(Player player) {
        HeavyStateAttachment state = player.getData(ModAttachments.HEAVY_STATE);
        if (player.level().isClientSide) {
            state.tickTimers();
            return;
        }

        Optional<IronManSuitTier> tierOpt = getHeavyChestTier(player);
        if (tierOpt.isEmpty()) {
            state.resetOnUnequip();
            state.tickTimers();
            return;
        }

        IronManSuitTier tier = tierOpt.get();
        HeavyAttachmentsComponent comp = getChestComponent(player);
        state.tickTimers();

        // War Machine Autonomous Shoulder Turret
        if (tier == IronManSuitTier.WAR_MACHINE
                && state.isAutoTurretEnabled()
                && comp.hasInstalled(HeavyAttachmentType.WM_SHOULDER_MINIGUN)) {
            tickShoulderAutoTurret(player, state);
        }
    }

    private static void tickShoulderAutoTurret(Player player, HeavyStateAttachment state) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        int t = state.getAutoTurretTimer() + 1;
        if (t < 9) {
            state.setAutoTurretTimer(t);
            return;
        }
        state.setAutoTurretTimer(0);

        AABB scan = player.getBoundingBox().inflate(22.0D);
        LivingEntity bestTarget = player.level().getEntitiesOfClass(LivingEntity.class, scan).stream()
                .filter(e -> e != player && e.isAlive() && e instanceof Enemy && !player.isAlliedTo(e) && player.hasLineOfSight(e))
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .orElse(null);

        if (bestTarget == null) {
            return;
        }

        CgsAmmoHelper.BulletResult bullet = CgsAmmoHelper.peekGatlingRound(player);
        if (bullet == CgsAmmoHelper.BulletResult.NONE) {
            warnNoCgsAmmo(player, state, "message.ironman.cgs_need_gatling");
            state.setAutoTurretEnabled(false);
            return;
        }
        int cost = IronManConfig.scaleHeavyEnergy(bullet == CgsAmmoHelper.BulletResult.STANDALONE_FE ? 700 : 220);
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST, cost)) {
            player.displayClientMessage(Component.translatable("message.ironman.insufficient_energy"), true);
            state.setAutoTurretEnabled(false);
            return;
        }
        bullet = CgsAmmoHelper.consumeGatlingRound(player);
        if (bullet == CgsAmmoHelper.BulletResult.NONE) {
            state.setAutoTurretEnabled(false);
            return;
        }

        Vec3 muzzle = getShoulderMinigunMuzzle(player);
        Vec3 targetCenter = bestTarget.getBoundingBox().getCenter();
        Vec3 toTarget = targetCenter.subtract(muzzle).normalize();

        double horiz = Math.sqrt(toTarget.x * toTarget.x + toTarget.z * toTarget.z);
        float absYaw = (float) (Math.atan2(-toTarget.x, toTarget.z));
        float playerYaw = player.getYRot() * Mth.DEG_TO_RAD;
        float relYaw = Mth.wrapDegrees((absYaw - playerYaw) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        float pitch = (float) (-Math.atan2(toTarget.y, Math.max(0.001D, horiz)));

        boolean piercing = bullet == CgsAmmoHelper.BulletResult.CGS_PIERCING;
        float mult = SuitCustomizationHelper.getWeaponDamageMultiplier(player) * IronManConfig.getHeavyDamageScale();
        float dmg = (piercing ? 8.5F : 5.5F) * mult;
        bestTarget.invulnerableTime = 0;
        bestTarget.hurt(player.damageSources().playerAttack(player), dmg);
        if (piercing) {
            bestTarget.invulnerableTime = 0;
            bestTarget.hurt(player.damageSources().indirectMagic(player, player), 2.5F * mult);
        }

        state.triggerMinigunSpin(12, relYaw, pitch);
        if (player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(sp, new HeavyVfxPayload(
                    piercing ? HeavyVfxPayload.VFX_MINIGUN_PIERCING : HeavyVfxPayload.VFX_MINIGUN_TRACER,
                    muzzle.x, muzzle.y, muzzle.z, targetCenter.x, targetCenter.y, targetCenter.z, sp.getId()
            ));
        }
        player.level().playSound(null, player.blockPosition(), ModSounds.REPULSOR_FIRE.get(),
                player.getSoundSource(), 0.55F, 1.95F);
    }

    private static Vec3 getShoulderMinigunMuzzle(LivingEntity player) {
        float yawRad = player.getYRot() * Mth.DEG_TO_RAD;
        Vec3 right = new Vec3(-Math.cos(yawRad), 0.0D, -Math.sin(yawRad));
        Vec3 fwd = player.getLookAngle().normalize();
        return player.position()
                .add(0.0D, 1.72D, 0.0D)
                .add(right.scale(0.42D))
                .add(fwd.scale(0.35D));
    }

    private static void warnNoCgsAmmo(Player player, HeavyStateAttachment state, String key) {
        if (state.getNoAmmoWarnCooldown() <= 0) {
            player.displayClientMessage(Component.translatable(key), true);
            state.setNoAmmoWarnCooldown(30);
        }
    }

    public static void syncNow(ServerPlayer player, HeavyStateAttachment state) {
        state.consumeDirty();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player, HeavyStateSyncPayload.fromEntity(player, state));
    }
}
