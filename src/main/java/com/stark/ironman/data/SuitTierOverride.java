package com.stark.ironman.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * Optional NeoForge DataMap entry attached to {@code ironman:*} {@link net.minecraft.world.item.ArmorMaterial}
 * keys allowing modpacks and datapacks to override suit tier stats without Mixins.
 */
public record SuitTierOverride(
        Optional<Integer> maxEnergy,
        Optional<Integer> generationPerTick,
        Optional<Double> movementSpeedBonus,
        Optional<Double> jumpStrengthBonus,
        Optional<Float> stepHeightBonus,
        Optional<Float> fallDamageReduction,
        Optional<Float> flightEnergyMultiplier,
        Optional<Float> flightSpeedMultiplier,
        Optional<Float> weaponDamageScale,
        Optional<Integer> repulsorCooldownTicks,
        Optional<Integer> upgradeSlots
) {
    public static final Codec<SuitTierOverride> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1_000, 100_000_000).optionalFieldOf("max_energy").forGetter(SuitTierOverride::maxEnergy),
            Codec.intRange(0, 100_000).optionalFieldOf("generation_per_tick").forGetter(SuitTierOverride::generationPerTick),
            Codec.doubleRange(0.0D, 2.0D).optionalFieldOf("movement_speed_bonus").forGetter(SuitTierOverride::movementSpeedBonus),
            Codec.doubleRange(0.0D, 1.0D).optionalFieldOf("jump_strength_bonus").forGetter(SuitTierOverride::jumpStrengthBonus),
            Codec.floatRange(0.0F, 3.0F).optionalFieldOf("step_height_bonus").forGetter(SuitTierOverride::stepHeightBonus),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("fall_damage_reduction").forGetter(SuitTierOverride::fallDamageReduction),
            Codec.floatRange(0.0F, 10.0F).optionalFieldOf("flight_energy_multiplier").forGetter(SuitTierOverride::flightEnergyMultiplier),
            Codec.floatRange(0.1F, 5.0F).optionalFieldOf("flight_speed_multiplier").forGetter(SuitTierOverride::flightSpeedMultiplier),
            Codec.floatRange(0.0F, 10.0F).optionalFieldOf("weapon_damage_scale").forGetter(SuitTierOverride::weaponDamageScale),
            Codec.intRange(1, 200).optionalFieldOf("repulsor_cooldown_ticks").forGetter(SuitTierOverride::repulsorCooldownTicks),
            Codec.intRange(0, 16).optionalFieldOf("upgrade_slots").forGetter(SuitTierOverride::upgradeSlots)
    ).apply(instance, SuitTierOverride::new));
}
