package com.stark.ironman.suit;

import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManSuitHelper;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Physics-driven thruster flight controller handling takeoff, directional propulsion,
 * variable speeds, hover stabilization, energy drain, and low-energy auto-descent.
 */
public final class SuitFlightController {
    private SuitFlightController() {
    }

    /**
     * Checks whether the player wears flight-capable Chestplate and Boots (Stage 2 or higher).
     * Specialist suit speed/efficiency tiers (Mark II overdrive, Nanotech) require a full 4/4 set.
     */
    public static Optional<IronManSuitTier> getFlightSuitTier(Player player) {
        Optional<IronManSuitTier> chest = IronManSuitHelper.getPieceTier(player, EquipmentSlot.CHEST);
        Optional<IronManSuitTier> boots = IronManSuitHelper.getPieceTier(player, EquipmentSlot.FEET);
        if (chest.isEmpty() || boots.isEmpty()) {
            return Optional.empty();
        }
        if (chest.get() == boots.get() && chest.get().isFlightCapable()) {
            IronManSuitTier matched = chest.get();
            if ((matched == IronManSuitTier.MARK_II || matched == IronManSuitTier.NANOTECH)
                    && !IronManSuitHelper.hasFullSuit(player, matched)) {
                return Optional.of(matched == IronManSuitTier.MARK_II ? IronManSuitTier.POWERED : IronManSuitTier.ADVANCED);
            }
            return Optional.of(matched);
        }
        int minStage = Math.min(chest.get().getStage(), boots.get().getStage());
        IronManSuitTier effective = minStage >= 4 && IronManSuitHelper.hasFullSuit(player, IronManSuitTier.NANOTECH)
                ? IronManSuitTier.NANOTECH
                : (minStage >= 3 ? IronManSuitTier.ADVANCED
                : (minStage == 2 ? IronManSuitTier.POWERED : IronManSuitTier.PROTOTYPE));
        return effective.isFlightCapable() ? Optional.of(effective) : Optional.empty();
    }

    /**
     * Attempts to toggle powered flight on or off (server-authoritative).
     */
    public static boolean toggleFlight(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()) {
            return false;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (state.isFlightActive()) {
            state.setFlightActive(false);
            state.setAutoDescending(false);
            state.setAccelerating(false);
            player.displayClientMessage(Component.translatable("message.ironman.flight_disabled"), true);
            return false;
        }

        Optional<IronManSuitTier> flightTier = getFlightSuitTier(player);
        if (flightTier.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.ironman.flight_unavailable"), true);
            return false;
        }
        if (!SuitEnergyHelper.hasSuitPower(player, 100)) {
            player.displayClientMessage(Component.translatable("message.ironman.flight_no_power"), true);
            return false;
        }

        state.setFlightActive(true);
        state.setGroundPounding(false);
        state.setAutoDescending(false);
        // Smooth vertical takeoff impulse if standing on ground
        if (player.onGround()) {
            Vec3 vel = player.getDeltaMovement();
            player.setDeltaMovement(vel.x, Math.max(vel.y, 0.48D), vel.z);
            player.hurtMarked = true;
            player.setOnGround(false);
        }
        player.level().playSound(null, player.blockPosition(), ModSounds.SUIT_POWER_UP.get(), player.getSoundSource(), 0.7F, 1.15F);
        player.displayClientMessage(Component.translatable("message.ironman.flight_enabled"), true);
        return true;
    }

    /**
     * Updates flight physics for the player on both server (authoritative) and owning client (smooth prediction).
     */
    public static void tickPlayerFlight(Player player) {
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);

        // Decrement weapon cooldowns and muzzle flash timers smoothly without per-tick network spam
        state.tickWeaponTimers();

        if (!state.isFlightActive()) {
            // Relax animation angles back to 0 when not flying
            state.setFlightPitch(Mth.lerp(0.25F, state.getFlightPitch(), 0.0F));
            state.setFlightRoll(Mth.lerp(0.25F, state.getFlightRoll(), 0.0F));
            state.setAccelerating(false);
            return;
        }

        Optional<IronManSuitTier> flightTierOpt = getFlightSuitTier(player);
        if (flightTierOpt.isEmpty() || !player.isAlive() || player.isSpectator() || player.isPassenger()) {
            state.setFlightActive(false);
            state.setAutoDescending(false);
            state.setAccelerating(false);
            return;
        }

        IronManSuitTier tier = flightTierOpt.get();

        // Check & consume flight energy on server
        int baseCost = computeFlightEnergyCost(tier, state);
        int energyCost = Math.max(1, Math.round(baseCost * SuitCustomizationHelper.getFlightEfficiencyMultiplier(player)));
        boolean hasEnergy = SuitEnergyHelper.hasSuitPower(player, energyCost);
        if (!player.level().isClientSide) {
            if (hasEnergy) {
                SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST, energyCost);
                if (state.isAutoDescending()) {
                    state.setAutoDescending(false);
                }
            } else {
                if (!state.isAutoDescending()) {
                    state.setAutoDescending(true);
                    player.displayClientMessage(Component.translatable("message.ironman.energy_depleted_descent"), true);
                }
            }
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.connection.aboveGroundTickCount = 0;
            }
        }

        player.resetFallDistance();

        // Controlled auto-descent if energy is depleted
        if (state.isAutoDescending() || !hasEnergy) {
            Vec3 vel = player.getDeltaMovement();
            double safeVy = Math.max(vel.y - 0.04D, -0.18D);
            player.setDeltaMovement(vel.x * 0.92D, safeVy, vel.z * 0.92D);
            state.setAccelerating(false);
            if ((player.onGround() || player.isInWaterOrBubble() || player.isInLava()) && !player.level().isClientSide) {
                state.setFlightActive(false);
                state.setAutoDescending(false);
            }
            updateFlightPoseAngles(player, state);
            return;
        }

        // Skip custom thrust if ground-pounding (handled by M4 ground pound controller)
        if (state.isGroundPounding()) {
            return;
        }

        // Apply thruster physics using player look direction + movement inputs
        applyThrusterPhysics(player, tier, state);
        updateFlightPoseAngles(player, state);

        // Mark II bare-chrome high-altitude icing trade-off (Mark III+ Gold-Titanium is insulated)
        if (!player.level().isClientSide
                && tier == IronManSuitTier.MARK_II
                && player.getY() >= 185.0D
                && player.tickCount % 40 == 0) {
            player.setTicksFrozen(Math.min(160, player.getTicksFrozen() + 35));
            Vec3 icedVel = player.getDeltaMovement();
            player.setDeltaMovement(icedVel.x * 0.90D, Math.min(icedVel.y, -0.06D), icedVel.z * 0.90D);
            player.hurtMarked = true;
        }

        // Gentle auto-landing when descending right onto solid ground
        if (player.onGround() && state.isInputDescend() && !state.isInputAscend() && !player.level().isClientSide) {
            state.setFlightActive(false);
            state.setAccelerating(false);
            state.setFlightInputs(0.0F, 0.0F, false, false, false);
        }
    }

    public record ResolvedFlightInput(float forward, float strafe, boolean ascend, boolean descend, boolean boost) {
    }

    public static float resolveAxisImpulse(boolean positive, boolean negative) {
        if (positive == negative) {
            return 0.0F;
        }
        return positive ? 1.0F : -1.0F;
    }

    /**
     * Converts raw movement/jump/sneak keys into flight thruster inputs only while actively flying.
     * When flight is inactive or the player is riding, returns zeroed flight inputs so vanilla movement runs unmodified.
     */
    public static ResolvedFlightInput resolveMovementControls(
            boolean flightActive,
            boolean passenger,
            boolean up,
            boolean down,
            boolean left,
            boolean right,
            boolean jumpHeld,
            boolean shiftHeld,
            boolean sprintHeld
    ) {
        if (!flightActive || passenger) {
            return new ResolvedFlightInput(0.0F, 0.0F, false, false, false);
        }
        return new ResolvedFlightInput(
                resolveAxisImpulse(up, down),
                resolveAxisImpulse(left, right),
                jumpHeld,
                shiftHeld,
                sprintHeld
        );
    }

    private static void applyThrusterPhysics(Player player, IronManSuitTier tier, SuitStateAttachment state) {
        float forwardIn = state.getInputForward();
        float strafeIn = state.getInputStrafe();
        boolean ascend = state.isInputAscend();
        boolean descend = state.isInputDescend();
        boolean boost = state.isInputBoost();

        double baseAccel = getConfigDouble(IronManConfig.BASE_FLIGHT_SPEED, 0.085D);
        double boostAccel = getConfigDouble(IronManConfig.BOOST_FLIGHT_SPEED, 0.16D);

        double speedScale = switch (state.getSpeedTier()) {
            case SuitStateAttachment.SPEED_PRECISION -> 0.55D;
            case SuitStateAttachment.SPEED_SUPERSONIC -> 1.55D;
            default -> 1.0D;
        };
        speedScale *= IronManConfig.getTierFlightSpeedMultiplier(tier);
        speedScale *= SuitCustomizationHelper.getFlightSpeedBonusMultiplier(player);
        speedScale *= com.stark.ironman.suit.nano.NanoCombatController.getFlightSpeedMultiplier(player);

        double accel = (boost ? boostAccel : baseAccel) * speedScale;
        double maxSpeed = (boost ? 1.55D : 0.92D) * speedScale;

        Vec3 look = player.getLookAngle().normalize();
        Vec3 yawForward = Vec3.directionFromRotation(0.0F, player.getYRot()).normalize();
        Vec3 right = yawForward.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();

        Vec3 thrust = Vec3.ZERO;
        if (Math.abs(forwardIn) > 0.01F) {
            // Forward follows mouse look 3D vector; backward retro-thrusts along horizontal look
            Vec3 dir = forwardIn > 0 ? look : yawForward;
            thrust = thrust.add(dir.scale(forwardIn * accel));
        }
        if (Math.abs(strafeIn) > 0.01F) {
            thrust = thrust.add(right.scale(-strafeIn * accel * 0.8D));
        }
        if (ascend) {
            if (player.onGround()) {
                player.setOnGround(false);
            }
            thrust = thrust.add(0.0D, accel * 0.95D, 0.0D);
        }
        if (descend) {
            thrust = thrust.add(0.0D, -accel * 0.95D, 0.0D);
        }

        Vec3 vel = player.getDeltaMovement();
        // Counteract vanilla gravity smoothly when hoverMode or actively thrusting upward/forward
        if (state.isHoverMode() || Math.abs(forwardIn) > 0.05F || ascend) {
            vel = vel.add(0.0D, 0.08D, 0.0D);
        } else {
            // Slight aerodynamic lift even with hover off
            vel = vel.add(0.0D, 0.045D, 0.0D);
        }

        vel = vel.add(thrust);

        // Smooth hover vertical damping when neither ascending nor descending nor looking steep while thrusting
        if (state.isHoverMode() && !ascend && !descend && Math.abs(forwardIn) < 0.05F) {
            vel = new Vec3(vel.x * 0.88D, vel.y * 0.72D, vel.z * 0.88D);
        } else {
            // Aerodynamic drag for smooth acceleration & deceleration feel
            double drag = boost ? 0.94D : 0.90D;
            vel = vel.scale(drag);
        }

        if (vel.length() > maxSpeed) {
            vel = vel.normalize().scale(maxSpeed);
        }

        player.setDeltaMovement(vel);
        boolean isAccel = thrust.lengthSqr() > 0.0001D && (boost || state.getSpeedTier() == SuitStateAttachment.SPEED_SUPERSONIC || Math.abs(forwardIn) > 0.1F);
        state.setAccelerating(isAccel);
    }

    private static void updateFlightPoseAngles(Player player, SuitStateAttachment state) {
        Vec3 vel = player.getDeltaMovement();
        double horizSpeed = Math.hypot(vel.x, vel.z);
        float targetPitch = (float) Mth.clamp(horizSpeed * 75.0D, 0.0D, 68.0D);
        float targetRoll = Mth.clamp(-state.getInputStrafe() * 24.0F, -28.0F, 28.0F);
        state.setFlightPitch(Mth.lerp(0.22F, state.getFlightPitch(), targetPitch));
        state.setFlightRoll(Mth.lerp(0.22F, state.getFlightRoll(), targetRoll));
    }

    public static int computeFlightEnergyCost(IronManSuitTier tier, SuitStateAttachment state) {
        int base = getConfigInt(IronManConfig.FLIGHT_ENERGY_COST, 60);
        double multiplier = 1.0D;
        if (state.isInputBoost() || state.getSpeedTier() == SuitStateAttachment.SPEED_SUPERSONIC) {
            multiplier *= 1.65D;
        } else if (state.getSpeedTier() == SuitStateAttachment.SPEED_PRECISION) {
            multiplier *= 0.65D;
        }
        multiplier *= IronManConfig.getTierFlightEnergyMultiplier(tier);
        return Math.max(1, (int) Math.round(base * multiplier));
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
