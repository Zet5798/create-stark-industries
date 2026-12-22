package com.stark.ironman.client.particle;

import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import com.stark.ironman.suit.SuitStateAttachment;
import com.stark.ironman.suit.ThrusterColors;
import com.stark.ironman.suit.heavy.HeavyCombatController;
import com.stark.ironman.suit.heavy.HeavyStateAttachment;
import com.stark.ironman.suit.nano.NanoCombatController;
import com.stark.ironman.suit.nano.NanoStateAttachment;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * Spawns boot/back/palm thruster exhaust particles dynamically tinted to suit preset & tier,
 * plus supersonic Mach vapor rings and Unibeam charge capacitor sparks.
 */
public final class SuitParticleEffects {
    private static final DustParticleOptions MACH_VAPOR =
            new DustParticleOptions(new Vector3f(0.86F, 0.97F, 1.0F), 0.72F);
    private static final DustParticleOptions MARK_II_FROST =
            new DustParticleOptions(new Vector3f(0.80F, 0.94F, 1.0F), 0.58F);
    private static final Map<ThrusterColors.Profile, DustParticleOptions[]> DUST_CACHE = new HashMap<>();

    private SuitParticleEffects() {
    }

    private static DustParticleOptions[] cachedDust(ThrusterColors.Profile profile) {
        return DUST_CACHE.computeIfAbsent(profile, p -> new DustParticleOptions[]{
                new DustParticleOptions(
                        new Vector3f(ThrusterColors.red(p.primaryRgb()), ThrusterColors.green(p.primaryRgb()), ThrusterColors.blue(p.primaryRgb())),
                        p.particleScale()
                ),
                new DustParticleOptions(
                        new Vector3f(ThrusterColors.red(p.secondaryRgb()), ThrusterColors.green(p.secondaryRgb()), ThrusterColors.blue(p.secondaryRgb())),
                        Math.max(0.55F, p.particleScale() * 0.72F)
                )
        });
    }

    public static void spawnFlightParticles(Player player) {
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        Level level = player.level();
        Vec3 forward = Vec3.directionFromRotation(0.0F, player.getYRot()).normalize();
        Vec3 right = forward.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize();

        // Ambient capacitor sparks during Unibeam build-up
        if (state.isChargingUnibeam()) {
            Vec3 reactor = player.position().add(0.0D, 1.25D * player.getScale(), 0.0D).add(forward.scale(0.24D));
            for (int i = 0; i < 3; i++) {
                double offX = (level.random.nextDouble() - 0.5D) * 0.45D;
                double offY = (level.random.nextDouble() - 0.5D) * 0.45D;
                double offZ = (level.random.nextDouble() - 0.5D) * 0.45D;
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, reactor.x + offX, reactor.y + offY, reactor.z + offZ,
                        -offX * 0.25D, -offY * 0.25D, -offZ * 0.25D);
            }
        }

        if (state.isFlightActive()) {
            spawnFlightParticlesInternal(player, level, state, forward, right);
        }
        spawnTierEnvironmentAndAddonParticles(player, level, state, forward, right);
    }

    /**
     * Spawns visible environmental tier signatures and addon mechanical/nanite effects for bystanders:
     * Mark II high-altitude frost crystals above Y=185, Mark I steam/soot vents, Hulkbuster footsteps/steam,
     * War Machine brass shell ejections, and Nanotech Displacer Sentry tether sparks.
     */
    private static void spawnTierEnvironmentAndAddonParticles(
            Player player,
            Level level,
            SuitStateAttachment state,
            Vec3 forward,
            Vec3 right
    ) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof IronManArmorItem chestArmor)) {
            return;
        }
        IronManSuitTier tier = chestArmor.getSuitTier();

        // 1. Mark II High-Altitude Icing Frost Crystals (Y >= 185)
        if (tier == IronManSuitTier.MARK_II && player.getY() >= 185.0D && player.tickCount % 3 == 0) {
            double ox = (level.random.nextDouble() - 0.5D) * 0.85D;
            double oy = 0.45D + level.random.nextDouble() * 1.45D;
            double oz = (level.random.nextDouble() - 0.5D) * 0.85D;
            level.addParticle(ParticleTypes.SNOWFLAKE, player.getX() + ox, player.getY() + oy, player.getZ() + oz,
                    0.0D, -0.02D, 0.0D);
            if (level.random.nextInt(2) == 0) {
                level.addParticle(MARK_II_FROST, player.getX() - ox * 0.6D, player.getY() + oy, player.getZ() - oz * 0.6D,
                        0.0D, -0.01D, 0.0D);
            }
        }

        // 2. Mark I Industrial Steam & Soot Exhaust Vents
        if (tier == IronManSuitTier.PROTOTYPE && !player.isInWater()) {
            int interval = player.isSprinting() ? 3 : 8;
            if (player.tickCount % interval == 0) {
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        player.getX() + (level.random.nextDouble() - 0.5D) * 0.4D,
                        player.getY() + 1.15D,
                        player.getZ() + (level.random.nextDouble() - 0.5D) * 0.4D,
                        0.0D, 0.04D, 0.0D);
                if (player.isSprinting() && level.random.nextInt(2) == 0) {
                    level.addParticle(ParticleTypes.SMOKE, player.getX(), player.getY() + 1.05D, player.getZ(), 0.0D, 0.02D, 0.0D);
                }
            }
        }

        // 3. Hulkbuster Hydraulic Steam & Heavy Footstep Dust Ripples
        if (tier == IronManSuitTier.HULKBUSTER) {
            HeavyStateAttachment heavy = player.getData(ModAttachments.HEAVY_STATE);
            if ((heavy.getJackhammerAnimTicks() > 0 || heavy.getStompAnimTicks() > 0) && player.tickCount % 2 == 0) {
                level.addParticle(ParticleTypes.CLOUD,
                        player.getX() + (level.random.nextDouble() - 0.5D) * 0.7D,
                        player.getY() + 1.1D * player.getScale(),
                        player.getZ() + (level.random.nextDouble() - 0.5D) * 0.7D,
                        (level.random.nextDouble() - 0.5D) * 0.08D, 0.06D, (level.random.nextDouble() - 0.5D) * 0.08D);
            }
            if (!state.isFlightActive() && player.onGround()
                    && player.getDeltaMovement().horizontalDistanceSqr() > 0.008D
                    && player.tickCount % 7 == 0) {
                for (int i = 0; i < 6; i++) {
                    double ang = (Math.PI * 2.0D * i) / 6.0D;
                    double dx = Math.cos(ang);
                    double dz = Math.sin(ang);
                    level.addParticle(ParticleTypes.POOF,
                            player.getX() + dx * 0.55D,
                            player.getY() + 0.08D,
                            player.getZ() + dz * 0.55D,
                            dx * 0.04D, 0.02D, dz * 0.04D);
                }
            }
        }

        // 4. War Machine Minigun Shell Casing Ejection & Chamber Sparks
        if (tier == IronManSuitTier.WAR_MACHINE && HeavyCombatController.hasHeavyChestplate(player)) {
            HeavyStateAttachment heavy = player.getData(ModAttachments.HEAVY_STATE);
            if (heavy.getMinigunSpinTicks() > 0 && player.tickCount % 2 == 0) {
                level.addParticle(ParticleTypes.CRIT,
                        player.getX() + right.x * 0.42D,
                        player.getY() + 1.65D * player.getScale(),
                        player.getZ() + right.z * 0.42D,
                        right.x * 0.22D, 0.14D, right.z * 0.22D);
            }
        }

        // 5. Nanotech Displacer Sentry Back Tether Glints
        if (tier == IronManSuitTier.NANOTECH && NanoCombatController.hasNanotechChestplate(player)) {
            NanoStateAttachment nano = player.getData(ModAttachments.NANO_STATE);
            if (nano.isSentriesDeployed() && player.tickCount % 5 == 0) {
                double side = (player.tickCount % 10 == 0) ? 0.55D : -0.55D;
                level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                        player.getX() + right.x * side - forward.x * 0.22D,
                        player.getY() + 1.38D,
                        player.getZ() + right.z * side - forward.z * 0.22D,
                        0.0D, 0.02D, 0.0D);
            }
        }
    }

    private static void spawnFlightParticlesInternal(
            Player player,
            Level level,
            SuitStateAttachment state,
            Vec3 forward,
            Vec3 right
    ) {

        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack sourceStack = chest.getItem() instanceof IronManArmorItem ? chest : boots;
        IronManSuitTier tier = sourceStack.getItem() instanceof IronManArmorItem a
                ? a.getSuitTier()
                : IronManSuitTier.POWERED;
        SuitColorPreset preset = tier.supportsColorPresets()
                ? SuitCustomizationHelper.getColorPreset(sourceStack)
                : SuitColorPreset.CLASSIC;

        ThrusterColors.Profile profile = ThrusterColors.resolve(tier, preset);
        DustParticleOptions[] dust = cachedDust(profile);

        Vec3 vel = player.getDeltaMovement();
        float bodyScale = player.getScale();
        // Left and right boot sole thruster exhausts
        for (int side = -1; side <= 1; side += 2) {
            Vec3 bootPos = player.position()
                    .add(right.scale(side * 0.16D * bodyScale))
                    .add(0.0D, 0.08D * bodyScale, 0.0D)
                    .subtract(forward.scale(state.getFlightPitch() / 90.0D * 0.45D * bodyScale));

            level.addParticle(
                    profile.plasmaSoulFlame() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                    bootPos.x, bootPos.y, bootPos.z,
                    -vel.x * 0.25D + (level.random.nextDouble() - 0.5D) * 0.02D,
                    -0.16D,
                    -vel.z * 0.25D + (level.random.nextDouble() - 0.5D) * 0.02D
            );
            level.addParticle(
                    dust[0],
                    bootPos.x, bootPos.y, bootPos.z,
                    0.0D, -0.08D, 0.0D
            );
        }

        // Back thruster & swept Mach vapor trails
        if (state.isAccelerating() || vel.lengthSqr() > 0.35D) {
            Vec3 backPos = player.position().add(0.0D, 1.15D * bodyScale, 0.0D).subtract(forward.scale(0.32D * bodyScale));
            for (int side = -1; side <= 1; side += 2) {
                Vec3 vent = backPos.add(right.scale(side * 0.18D * bodyScale));
                level.addParticle(
                        dust[1],
                        vent.x, vent.y, vent.z,
                        -vel.x * 0.18D, -vel.y * 0.18D, -vel.z * 0.18D
                );
                if (level.random.nextInt(2) == 0) {
                    level.addParticle(
                            ParticleTypes.END_ROD,
                            vent.x, vent.y, vent.z,
                            -vel.x * 0.15D, -vel.y * 0.15D, -vel.z * 0.15D
                    );
                }
            }
            if (state.getSpeedTier() == SuitStateAttachment.SPEED_SUPERSONIC && player.tickCount % 4 == 0) {
                Vec3 moveDir = vel.lengthSqr() > 0.04D
                        ? vel.normalize()
                        : Vec3.directionFromRotation(state.getFlightPitch(), player.getYRot()).normalize();
                Vec3 up = Math.abs(moveDir.y) > 0.9D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
                Vec3 orthoRight = moveDir.cross(up).normalize();
                Vec3 orthoUp = orthoRight.cross(moveDir).normalize();
                Vec3 ringCenter = player.position().add(0.0D, 0.95D * bodyScale, 0.0D).subtract(moveDir.scale(0.45D));
                double ringRad = 0.85D * bodyScale;
                for (int i = 0; i < 14; i++) {
                    double ang = (Math.PI * 2.0D * i) / 14.0D;
                    Vec3 radial = orthoRight.scale(Math.cos(ang)).add(orthoUp.scale(Math.sin(ang)));
                    Vec3 pPos = ringCenter.add(radial.scale(ringRad));
                    level.addParticle(
                            MACH_VAPOR,
                            pPos.x, pPos.y, pPos.z,
                            radial.x * 0.04D - moveDir.x * 0.12D,
                            radial.y * 0.04D - moveDir.y * 0.12D,
                            radial.z * 0.04D - moveDir.z * 0.12D
                    );
                }
            }
            if (level.random.nextInt(3) == 0) {
                level.addParticle(
                        dust[0],
                        player.getX() + (level.random.nextDouble() - 0.5D) * 0.6D,
                        player.getY() + 0.8D + (level.random.nextDouble() - 0.5D) * 0.5D,
                        player.getZ() + (level.random.nextDouble() - 0.5D) * 0.6D,
                        -vel.x * 0.15D, -vel.y * 0.15D, -vel.z * 0.15D
                );
            }
        }
    }
}
