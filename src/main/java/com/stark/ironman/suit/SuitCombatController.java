package com.stark.ironman.suit;

import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.entity.RepulsorBlastEntity;
import com.stark.ironman.item.armor.IronManSuitHelper;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.network.BeamEffectPayload;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;
import java.util.Optional;

/**
 * Server-authoritative weapon and combat ability controller for Repulsors, Unibeam,
 * Ground Pound, and target locking.
 */
public final class SuitCombatController {
    private static final double UNIBEAM_RANGE = 36.0D;
    private static final double UNIBEAM_BEAM_RADIUS = 1.65D;

    private SuitCombatController() {
    }

    /**
     * Fires a gauntlet Repulsor plasma projectile if the suit is Stage 2+ and energized.
     */
    public static boolean fireRepulsor(Player player) {
        if (player.level().isClientSide || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        Optional<IronManSuitTier> chestTierOpt = IronManSuitHelper.getPieceTier(player, EquipmentSlot.CHEST);
        if (chestTierOpt.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.ironman.repulsor_unavailable"), true);
            return false;
        }
        if (chestTierOpt.get() == IronManSuitTier.PROTOTYPE) {
            return firePrototypeFlamethrower(player);
        }
        if (!chestTierOpt.get().isRepulsorCapable()) {
            player.displayClientMessage(Component.translatable("message.ironman.repulsor_unavailable"), true);
            return false;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (state.getRepulsorCooldown() > 0) {
            return false;
        }

        IronManSuitTier tier = chestTierOpt.get();
        boolean fullNano = IronManSuitHelper.hasFullSuit(player, IronManSuitTier.NANOTECH);
        boolean fullStage3Plus = IronManSuitHelper.getFullSuitTier(player).map(t -> t.getStage() >= 3).orElse(false);
        boolean fullAdvanced = IronManSuitHelper.hasFullSuit(player, IronManSuitTier.ADVANCED);
        boolean fullWarMachine = IronManSuitHelper.hasFullSuit(player, IronManSuitTier.WAR_MACHINE);

        int baseCost = getConfigInt(IronManConfig.REPULSOR_ENERGY_COST, 1_500);
        int cost = fullNano ? Math.round(baseCost * 0.70F)
                : (fullStage3Plus ? Math.round(baseCost * 0.80F) : baseCost);
        if (!SuitEnergyHelper.hasSuitPower(player, cost)
                || !SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST, cost)) {
            player.displayClientMessage(Component.translatable("message.ironman.flight_no_power"), true);
            return false;
        }

        float baseDamage = (float) getConfigDouble(IronManConfig.REPULSOR_DAMAGE, 9.0D);
        float damage = baseDamage * IronManConfig.getTierWeaponDamageScale(tier)
                * SuitCustomizationHelper.getWeaponDamageMultiplier(player);

        Vec3 look = player.getLookAngle().normalize();
        Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
        if (right.lengthSqr() < 0.001D) {
            right = new Vec3(1.0D, 0.0D, 0.0D);
        } else {
            right = right.normalize();
        }
        // Alternate hand side visually each shot (+right is player's right palm)
        boolean rightHand = (player.tickCount % 2 == 0);
        double handSide = rightHand ? 0.35D : -0.35D;
        Vec3 spawnPos = player.getEyePosition()
                .add(look.scale(0.6D))
                .add(right.scale(handSide))
                .add(0.0D, -0.22D, 0.0D);

        int lockedId = tier.hasEnhancedTargeting() ? state.getLockedTargetEntityId() : -1;
        float splashRadius = fullWarMachine ? 2.5F : 0.0F;
        float kb = fullWarMachine ? 1.25F : 0.90F;
        RepulsorBlastEntity bolt = new RepulsorBlastEntity(player.level(), player, damage, kb, lockedId, splashRadius);
        bolt.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        bolt.setDeltaMovement(look.scale(2.45D));
        player.level().addFreshEntity(bolt);

        // Mark XLVI (Advanced) full-set precision specialization: twin micro-bolt on active target lock
        if (fullAdvanced && lockedId >= 0) {
            Vec3 offSpawn = player.getEyePosition()
                    .add(look.scale(0.6D))
                    .add(right.scale(-handSide))
                    .add(0.0D, -0.22D, 0.0D);
            RepulsorBlastEntity micro = new RepulsorBlastEntity(
                    player.level(), player, damage * 0.45F, kb * 0.5F, lockedId, 0.0F);
            micro.setPos(offSpawn.x, offSpawn.y, offSpawn.z);
            micro.setDeltaMovement(look.scale(2.65D));
            player.level().addFreshEntity(micro);
        }

        int cooldownTicks = (tier == IronManSuitTier.WAR_MACHINE && !fullWarMachine)
                ? IronManSuitTier.ADVANCED.getRepulsorCooldownTicks()
                : tier.getRepulsorCooldownTicks();
        state.setRepulsorCooldown(cooldownTicks);
        state.triggerRepulsorFlash(rightHand);
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.END_ROD,
                    spawnPos.x, spawnPos.y, spawnPos.z,
                    4, 0.05D, 0.05D, 0.05D, 0.02D
            );
            serverLevel.sendParticles(
                    ParticleTypes.ELECTRIC_SPARK,
                    spawnPos.x, spawnPos.y, spawnPos.z,
                    10, 0.10D, 0.10D, 0.10D, 0.06D
            );
        }
        player.level().playSound(null, player.blockPosition(), ModSounds.REPULSOR_FIRE.get(),
                player.getSoundSource(), 0.75F, 0.95F + player.level().random.nextFloat() * 0.15F);
        return true;
    }

    /**
     * Launches the Mark I Prototype wrist-mounted solid-fuel flamethrower burst.
     * Consumes 1 coal/charcoal ({@link ItemTags#COALS}) or falls back to 1,200 FE; places no fire blocks.
     */
    public static boolean firePrototypeFlamethrower(Player player) {
        if (player.level().isClientSide || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (state.getRepulsorCooldown() > 0) {
            return false;
        }
        boolean creative = player.getAbilities().instabuild;
        if (!creative && !consumeCoalFuel(player)) {
            int feCost = IronManConfig.getPrototypeFlamerFeCost();
            if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST, feCost)) {
                player.displayClientMessage(Component.translatable("message.ironman.flamer_no_fuel"), true);
                return false;
            }
        }

        double range = IronManConfig.getPrototypeFlamerRange();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        Vec3 rawEnd = eye.add(look.scale(range));
        var blockHit = player.level().clip(
                new ClipContext(eye, rawEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)
        );
        double maxDist = blockHit.getType() != HitResult.Type.MISS
                ? blockHit.getLocation().distanceTo(eye)
                : range;
        Vec3 nozzle = eye.add(look.scale(0.65D)).add(0.0D, -0.22D, 0.0D);

        float damage = IronManConfig.getPrototypeFlamerDamage()
                * SuitCustomizationHelper.getWeaponDamageMultiplier(player);
        AABB box = player.getBoundingBox().expandTowards(look.scale(maxDist)).inflate(1.8D);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (target == player || !target.isAlive() || target.isSpectator() || player.isAlliedTo(target)) {
                continue;
            }
            Vec3 toTarget = target.getBoundingBox().getCenter().subtract(eye);
            double dist = toTarget.length();
            if (dist < 0.05D || dist > maxDist + 0.6D) {
                continue;
            }
            Vec3 dirToTarget = toTarget.scale(1.0D / dist);
            if (dirToTarget.dot(look) < 0.78D) {
                continue;
            }
            // Confirm no solid block occludes the flame jet to this target
            var occ = player.level().clip(new ClipContext(
                    eye, target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (occ.getType() != HitResult.Type.MISS && occ.getLocation().distanceTo(eye) + 0.35D < dist) {
                continue;
            }
            target.hurt(player.damageSources().playerAttack(player), damage);
            target.igniteForSeconds(5.0F);
            Vec3 push = dirToTarget.scale(0.55D);
            target.push(push.x, 0.14D, push.z);
            target.hurtMarked = true;
        }

        if (player.level() instanceof ServerLevel sl) {
            int steps = Math.max(4, (int) Math.ceil(maxDist * 1.6D));
            for (int i = 1; i <= steps; i++) {
                double frac = (double) i / steps;
                double d = frac * maxDist;
                double spread = 0.08D + frac * 0.52D;
                Vec3 p = nozzle.add(look.scale(d));
                sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 3, spread, spread * 0.75D, spread, 0.05D);
                if (i % 2 == 0) {
                    sl.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, p.y, p.z, 1, spread, spread * 0.6D, spread, 0.02D);
                }
            }
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                player.getSoundSource(), 0.9F, 0.72F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                player.getSoundSource(), 0.6F, 0.85F);

        state.setRepulsorCooldown(IronManConfig.getPrototypeFlamerCooldownTicks());
        state.triggerRepulsorFlash(player.tickCount % 2 == 0);
        return true;
    }

    private static boolean consumeCoalFuel(Player player) {
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty() && st.is(ItemTags.COALS)) {
                st.shrink(1);
                inv.setChanged();
                return true;
            }
        }
        return false;
    }

    /**
     * Begins the brief capacitor wind-up sequence before firing the chest Unibeam.
     */
    public static boolean startUnibeamCharge(Player player) {
        if (player.level().isClientSide || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        Optional<IronManSuitTier> chestTierOpt = IronManSuitHelper.getPieceTier(player, EquipmentSlot.CHEST);
        if (chestTierOpt.isEmpty() || !chestTierOpt.get().isUnibeamCapable()) {
            player.displayClientMessage(Component.translatable("message.ironman.unibeam_unavailable"), true);
            return false;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (state.getUnibeamCooldown() > 0) {
            int seconds = (int) Math.ceil(state.getUnibeamCooldown() / 20.0D);
            player.displayClientMessage(Component.translatable("message.ironman.unibeam_cooldown", seconds), true);
            return false;
        }
        if (state.isChargingUnibeam()) {
            return false;
        }
        boolean fullAdvanced = IronManSuitHelper.hasFullSuit(player, IronManSuitTier.ADVANCED);
        int baseCost = getConfigInt(IronManConfig.UNIBEAM_ENERGY_COST, 35_000);
        int cost = fullAdvanced ? Math.round(baseCost * 0.75F) : baseCost;
        if (!SuitEnergyHelper.hasSuitPower(player, cost)) {
            player.displayClientMessage(Component.translatable("message.ironman.flight_no_power"), true);
            return false;
        }
        state.beginUnibeamCharge();
        player.level().playSound(null, player.blockPosition(), ModSounds.SUIT_POWER_UP.get(),
                player.getSoundSource(), 0.75F, 1.35F);
        return true;
    }

    /**
     * Advances the Unibeam capacitor wind-up and discharges cleanly on server tick completion.
     */
    public static void tickUnibeamCharge(Player player) {
        if (player.level().isClientSide) {
            return;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (!state.isChargingUnibeam()) {
            return;
        }
        if (!player.isAlive() || player.isSpectator()
                || IronManSuitHelper.getPieceTier(player, EquipmentSlot.CHEST).map(t -> !t.isUnibeamCapable()).orElse(true)) {
            state.cancelUnibeamCharge();
            return;
        }
        if (state.advanceUnibeamCharge()) {
            activateUnibeam(player);
        }
    }

    /**
     * Fires the chest-mounted Unibeam laser (Stage 3 Advanced armor, high energy cost, long cooldown).
     */
    public static boolean activateUnibeam(Player player) {
        if (player.level().isClientSide || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        Optional<IronManSuitTier> chestTierOpt = IronManSuitHelper.getPieceTier(player, EquipmentSlot.CHEST);
        if (chestTierOpt.isEmpty() || !chestTierOpt.get().isUnibeamCapable()) {
            player.displayClientMessage(Component.translatable("message.ironman.unibeam_unavailable"), true);
            return false;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (state.getUnibeamCooldown() > 0) {
            int seconds = (int) Math.ceil(state.getUnibeamCooldown() / 20.0D);
            player.displayClientMessage(Component.translatable("message.ironman.unibeam_cooldown", seconds), true);
            return false;
        }

        boolean fullAdvanced = IronManSuitHelper.hasFullSuit(player, IronManSuitTier.ADVANCED);
        int baseCost = getConfigInt(IronManConfig.UNIBEAM_ENERGY_COST, 35_000);
        int cost = fullAdvanced ? Math.round(baseCost * 0.75F) : baseCost;
        if (!SuitEnergyHelper.hasSuitPower(player, cost)
                || !SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST, cost)) {
            player.displayClientMessage(Component.translatable("message.ironman.flight_no_power"), true);
            return false;
        }

        Vec3 chestOrigin = player.position().add(0.0D, 1.25D, 0.0D);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 maxEnd = chestOrigin.add(look.scale(UNIBEAM_RANGE));

        HitResult blockHit = player.level().clip(new ClipContext(
                chestOrigin, maxEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player
        ));
        Vec3 endPos = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : maxEnd;

        float damage = (float) getConfigDouble(IronManConfig.UNIBEAM_DAMAGE, 28.0D)
                * SuitCustomizationHelper.getWeaponDamageMultiplier(player);
        AABB beamBounds = new AABB(chestOrigin, endPos).inflate(UNIBEAM_BEAM_RADIUS);
        List<LivingEntity> candidates = player.level().getEntitiesOfClass(
                LivingEntity.class, beamBounds, e -> e != player && e.isAlive() && !player.isAlliedTo(e)
        );

        double beamLen = chestOrigin.distanceTo(endPos);
        for (LivingEntity target : candidates) {
            Vec3 toTarget = target.getBoundingBox().getCenter().subtract(chestOrigin);
            double proj = toTarget.dot(look);
            if (proj < -0.5D || proj > beamLen + 1.0D) {
                continue;
            }
            Vec3 closestPoint = chestOrigin.add(look.scale(Math.max(0.0D, Math.min(beamLen, proj))));
            double perpDist = target.getBoundingBox().getCenter().distanceTo(closestPoint);
            if (perpDist <= UNIBEAM_BEAM_RADIUS + target.getBbWidth() * 0.5D) {
                if (target.hurt(player.damageSources().indirectMagic(player, player), damage)) {
                    target.igniteForSeconds(4);
                    target.push(look.x * 1.4D, 0.45D, look.z * 1.4D);
                    target.hurtMarked = true;
                }
            }
        }

        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    ParticleTypes.EXPLOSION,
                    endPos.x, endPos.y, endPos.z,
                    2, 0.25D, 0.25D, 0.25D, 0.05D
            );
            PacketDistributor.sendToPlayersNear(
                    serverLevel,
                    null,
                    chestOrigin.x, chestOrigin.y, chestOrigin.z,
                    64.0D,
                    new BeamEffectPayload(
                            BeamEffectPayload.EFFECT_UNIBEAM,
                            chestOrigin.x, chestOrigin.y, chestOrigin.z,
                            endPos.x, endPos.y, endPos.z,
                            (float) UNIBEAM_BEAM_RADIUS
                    )
            );
            JarvisVoiceController.onUnibeamFired(player);
        }

        int baseCooldown = getConfigInt(IronManConfig.UNIBEAM_COOLDOWN_TICKS, 200);
        int cooldown = fullAdvanced ? Math.max(20, Math.round(baseCooldown * 0.65F)) : baseCooldown;
        state.setUnibeamCooldown(cooldown);
        state.triggerUnibeamFlash();
        player.level().playSound(null, player.blockPosition(), ModSounds.UNIBEAM_FIRE.get(),
                player.getSoundSource(), 1.0F, 1.0F);
        return true;
    }

    /**
     * Initiates an airborne Ground Pound rapid slam.
     */
    public static boolean activateGroundPound(Player player) {
        if (player.level().isClientSide || !player.isAlive() || player.isSpectator() || player.isPassenger() || player.onGround()
                || player.isInWaterOrBubble() || player.isInLava() || player.getAbilities().flying) {
            if (!player.level().isClientSide && player.onGround()) {
                player.displayClientMessage(Component.translatable("message.ironman.ground_pound_airborne"), true);
            }
            return false;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (state.isGroundPounding()) {
            return false;
        }
        Optional<IronManSuitTier> bootsTierOpt = IronManSuitHelper.getPieceTier(player, EquipmentSlot.FEET);
        if (bootsTierOpt.isEmpty() || bootsTierOpt.get().getStage() < 2) {
            player.displayClientMessage(Component.translatable("message.ironman.ground_pound_unavailable"), true);
            return false;
        }
        int cost = getConfigInt(IronManConfig.GROUND_POUND_ENERGY_COST, 5_000);
        if (!SuitEnergyHelper.hasSuitPower(player, cost)
                || !SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.FEET, cost)) {
            player.displayClientMessage(Component.translatable("message.ironman.flight_no_power"), true);
            return false;
        }

        state.setGroundPounding(true);
        state.setFlightActive(false);
        player.setDeltaMovement(player.getDeltaMovement().x * 0.2D, -1.85D, player.getDeltaMovement().z * 0.2D);
        player.hurtMarked = true;
        return true;
    }

    /**
     * Resolves Ground Pound landing shockwave when an actively pounding player touches the ground.
     */
    public static void tickGroundPound(Player player) {
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (!state.isGroundPounding()) {
            return;
        }
        Optional<IronManSuitTier> bootsTier = IronManSuitHelper.getPieceTier(player, EquipmentSlot.FEET);
        if (!player.isAlive()
                || player.isSpectator()
                || player.isPassenger()
                || player.isInWaterOrBubble()
                || player.isInLava()
                || player.getAbilities().flying
                || state.isFlightActive()
                || bootsTier.isEmpty()
                || bootsTier.get().getStage() < 2) {
            state.setGroundPounding(false);
            return;
        }
        player.resetFallDistance();

        if (!player.onGround()) {
            Vec3 vel = player.getDeltaMovement();
            if (vel.y > -1.35D) {
                player.setDeltaMovement(vel.x * 0.85D, -1.75D, vel.z * 0.85D);
            }
            return;
        }

        state.setGroundPounding(false);
        if (player.level().isClientSide) {
            return;
        }

        double radius = getConfigDouble(IronManConfig.GROUND_POUND_RADIUS, 6.0D);
        float maxDamage = (float) getConfigDouble(IronManConfig.GROUND_POUND_DAMAGE, 16.0D)
                * SuitCustomizationHelper.getWeaponDamageMultiplier(player);
        if (IronManSuitHelper.hasFullSuit(player, IronManSuitTier.HULKBUSTER)) {
            radius += 3.5D;
            maxDamage *= 1.50F;
            if (com.stark.ironman.suit.heavy.HeavyCombatController.getChestComponent(player)
                    .hasInstalled(com.stark.ironman.suit.heavy.HeavyAttachmentType.HB_SEISMIC_STOMP)) {
                radius += 2.5D;
                maxDamage *= 1.20F;
            }
        } else if (IronManSuitHelper.hasFullSuit(player, IronManSuitTier.NANOTECH)) {
            radius += 1.5D;
            maxDamage *= 1.25F;
        }

        AABB area = player.getBoundingBox().inflate(radius, 3.0D, radius);
        List<LivingEntity> victims = player.level().getEntitiesOfClass(
                LivingEntity.class, area, e -> e != player && e.isAlive() && !player.isAlliedTo(e)
        );
        Vec3 center = player.position();
        for (LivingEntity target : victims) {
            double dist = target.position().distanceTo(center);
            if (dist <= radius) {
                float falloff = (float) Math.max(0.25D, 1.0D - (dist / (radius + 1.0D)));
                if (target.hurt(player.damageSources().playerAttack(player), maxDamage * falloff)) {
                    Vec3 pushDir = target.position().subtract(center);
                    if (pushDir.lengthSqr() < 0.01D) {
                        pushDir = new Vec3(0.0D, 0.0D, 1.0D);
                    } else {
                        pushDir = new Vec3(pushDir.x, 0.0D, pushDir.z).normalize();
                    }
                    double impulse = 1.25D * falloff;
                    target.push(pushDir.x * impulse, 0.55D * falloff, pushDir.z * impulse);
                    target.hurtMarked = true;
                }
            }
        }

        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 0.2D, center.z, 1, 0, 0, 0, 0);
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 0.3D, center.z, 40, radius * 0.45D, 0.4D, radius * 0.45D, 0.15D);
            PacketDistributor.sendToPlayersNear(
                    serverLevel,
                    null,
                    center.x, center.y, center.z,
                    64.0D,
                    new BeamEffectPayload(
                            BeamEffectPayload.EFFECT_GROUND_POUND_RING,
                            center.x, center.y + 0.15D, center.z,
                            center.x, center.y + 0.15D, center.z,
                            (float) radius
                    )
            );
        }

        player.level().playSound(null, player.blockPosition(), ModSounds.GROUND_POUND_IMPACT.get(),
                player.getSoundSource(), 1.1F, 0.9F);
    }

    /**
     * Toggles target lock on the entity under the player's crosshair (requires Stage 3 Advanced Helmet).
     */
    public static void toggleTargetLock(Player player) {
        Optional<IronManSuitTier> headTier = IronManSuitHelper.getPieceTier(player, EquipmentSlot.HEAD);
        if (headTier.isEmpty() || !headTier.get().hasEnhancedTargeting()) {
            return;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (state.getLockedTargetEntityId() >= 0) {
            state.setLockedTargetEntityId(-1);
            player.displayClientMessage(Component.translatable("message.ironman.target_unlocked"), true);
            return;
        }
        SuitTargetingHelper.TargetScanResult hit = SuitTargetingHelper.scanCrosshairTarget(player, SuitTargetingHelper.DEFAULT_SCAN_RANGE);
        if (hit != null && hit.target() != null) {
            state.setLockedTargetEntityId(hit.target().getId());
            player.displayClientMessage(
                    Component.translatable("message.ironman.target_locked", hit.target().getDisplayName()),
                    true
            );
        }
    }

    /**
     * Snapshot of real combat/mobility capabilities unlocked by currently worn suit pieces.
     */
    public record SuitCapabilitiesView(
            IronManSuitTier primaryTier,
            boolean canFly,
            boolean canRepulsor,
            boolean canUnibeam,
            boolean canGroundPound,
            boolean canBasicScan,
            boolean canEnhancedTargeting
    ) {
    }

    /**
     * Resolves exact active suit capabilities for HUD rendering and weapon validation.
     */
    public static SuitCapabilitiesView resolveCapabilities(LivingEntity entity) {
        Optional<IronManSuitTier> headTier = IronManSuitHelper.getPieceTier(entity, EquipmentSlot.HEAD);
        Optional<IronManSuitTier> chestTier = IronManSuitHelper.getPieceTier(entity, EquipmentSlot.CHEST);
        Optional<IronManSuitTier> bootsTier = IronManSuitHelper.getPieceTier(entity, EquipmentSlot.FEET);

        IronManSuitTier primary = chestTier.orElseGet(() -> headTier.orElse(IronManSuitTier.PROTOTYPE));
        boolean canFly = chestTier.isPresent() && bootsTier.isPresent()
                && chestTier.get().isFlightCapable() && bootsTier.get().isFlightCapable()
                && Math.min(chestTier.get().getStage(), bootsTier.get().getStage()) >= 2;
        boolean canRepulsor = chestTier.isPresent() && chestTier.get().isRepulsorCapable();
        boolean canUnibeam = chestTier.isPresent() && chestTier.get().isUnibeamCapable();
        boolean canGroundPound = bootsTier.isPresent() && bootsTier.get().getStage() >= 2;
        boolean canBasicScan = headTier.isPresent() && headTier.get().getStage() >= 2;
        boolean canEnhancedTargeting = headTier.isPresent() && headTier.get().hasEnhancedTargeting();
        return new SuitCapabilitiesView(primary, canFly, canRepulsor, canUnibeam, canGroundPound, canBasicScan, canEnhancedTargeting);
    }

    /**
     * Cycles weapon mode strictly among weapon systems unlocked on the equipped armor pieces.
     */
    public static void cycleWeaponMode(Player player) {
        SuitCapabilitiesView caps = resolveCapabilities(player);
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        int current = state.getSelectedWeapon();
        for (int step = 1; step <= 3; step++) {
            int candidate = (current + step) % 3;
            boolean unlocked = switch (candidate) {
                case 0 -> caps.canRepulsor();
                case 1 -> caps.canUnibeam();
                case 2 -> caps.canGroundPound();
                default -> false;
            };
            if (unlocked) {
                state.setSelectedWeapon(candidate);
                return;
            }
        }
        state.setSelectedWeapon(0);
        if (!player.level().isClientSide) {
            player.displayClientMessage(Component.translatable("message.ironman.repulsor_unavailable"), true);
        }
    }

    private static int getConfigInt(net.neoforged.neoforge.common.ModConfigSpec.IntValue value, int fallback) {
        try {
            return value.get();
        } catch (IllegalStateException ignored) {
            return fallback;
        }
    }

    private static double getConfigDouble(net.neoforged.neoforge.common.ModConfigSpec.DoubleValue value, double fallback) {
        try {
            return value.get();
        } catch (IllegalStateException ignored) {
            return fallback;
        }
    }
}
