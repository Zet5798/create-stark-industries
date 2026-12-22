package com.stark.ironman.config;

import com.stark.ironman.item.armor.IronManSuitTier;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.EnumMap;
import java.util.Map;

/**
 * Common configuration specification for suit balancing, all 8 armor generations,
 * Nanotech/Heavy ordnance multipliers, grief-protection toggles, Create integration tuning,
 * and HUD defaults.
 */
public final class IronManConfig {
    public enum CgsAmmoMode {
        /** Require CGS physical ammo in survival when cgs is loaded; use FE when cgs is absent. */
        REQUIRE_WHEN_LOADED,
        /** Prefer CGS physical ammo for reduced FE cost, falling back to full FE when out of ammo. */
        PREFER_WITH_FE_FALLBACK,
        /** Ignore CGS physical ammo requirements and always fire using Forge Energy. */
        FE_ONLY
    }

    public record TierConfigValues(
            ModConfigSpec.DoubleValue flightSpeedMultiplier,
            ModConfigSpec.DoubleValue flightEnergyMultiplier,
            ModConfigSpec.DoubleValue weaponDamageScale
    ) {
    }

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue PROTOTYPE_MAX_ENERGY;
    public static final ModConfigSpec.IntValue MARK_II_MAX_ENERGY;
    public static final ModConfigSpec.IntValue POWERED_MAX_ENERGY;
    public static final ModConfigSpec.IntValue MARK_V_MAX_ENERGY;
    public static final ModConfigSpec.IntValue ADVANCED_MAX_ENERGY;
    public static final ModConfigSpec.IntValue WAR_MACHINE_MAX_ENERGY;
    public static final ModConfigSpec.IntValue HULKBUSTER_MAX_ENERGY;
    public static final ModConfigSpec.IntValue NANOTECH_MAX_ENERGY;

    public static final ModConfigSpec.IntValue ARC_REACTOR_GEN_MK1;
    public static final ModConfigSpec.IntValue ARC_REACTOR_GEN_MK2;
    public static final ModConfigSpec.IntValue CHARGING_STATION_TRANSFER_RATE;
    public static final ModConfigSpec.DoubleValue CHARGING_STATION_WIRELESS_RADIUS;

    public static final ModConfigSpec.IntValue FLIGHT_ENERGY_COST;
    public static final ModConfigSpec.DoubleValue BASE_FLIGHT_SPEED;
    public static final ModConfigSpec.DoubleValue BOOST_FLIGHT_SPEED;

    public static final ModConfigSpec.DoubleValue REPULSOR_DAMAGE;
    public static final ModConfigSpec.IntValue REPULSOR_ENERGY_COST;
    public static final ModConfigSpec.DoubleValue UNIBEAM_DAMAGE;
    public static final ModConfigSpec.IntValue UNIBEAM_ENERGY_COST;
    public static final ModConfigSpec.IntValue UNIBEAM_COOLDOWN_TICKS;
    public static final ModConfigSpec.DoubleValue GROUND_POUND_DAMAGE;
    public static final ModConfigSpec.DoubleValue GROUND_POUND_RADIUS;
    public static final ModConfigSpec.IntValue GROUND_POUND_ENERGY_COST;
    public static final ModConfigSpec.IntValue PROTOTYPE_FLAMER_FE_COST;
    public static final ModConfigSpec.DoubleValue PROTOTYPE_FLAMER_DAMAGE;
    public static final ModConfigSpec.DoubleValue PROTOTYPE_FLAMER_RANGE;
    public static final ModConfigSpec.IntValue PROTOTYPE_FLAMER_COOLDOWN_TICKS;
    public static final ModConfigSpec.IntValue SUIT_DISPATCH_ENERGY_COST;
    public static final ModConfigSpec.DoubleValue VERONICA_IMPACT_RADIUS;
    public static final ModConfigSpec.DoubleValue VERONICA_IMPACT_DAMAGE;

    public static final ModConfigSpec.DoubleValue NANO_ABILITY_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue NANO_ABILITY_ENERGY_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue NANO_ABILITY_COOLDOWN_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue HEAVY_ABILITY_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue HEAVY_ABILITY_ENERGY_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue HEAVY_ABILITY_COOLDOWN_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue ALLOW_JACKHAMMER_BLOCK_BREAKING;
    public static final ModConfigSpec.BooleanValue ALLOW_SONIC_CANNON_BLOCK_BREAKING;
    public static final ModConfigSpec.BooleanValue ALLOW_SEISMIC_SURFACE_CRACKING;
    public static final ModConfigSpec.EnumValue<CgsAmmoMode> CGS_AMMO_MODE;

    public static final ModConfigSpec.DoubleValue ASSEMBLY_ENERGY_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue ASSEMBLY_FAILURE_CHANCE_MULTIPLIER;
    public static final ModConfigSpec.BooleanValue ALLOW_AUTOMATED_REDSTONE_ASSEMBLY;

    public static final ModConfigSpec.IntValue KINETIC_DYNAMO_FE_PER_RPM;
    public static final ModConfigSpec.DoubleValue KINETIC_DYNAMO_STRESS_IMPACT;
    public static final ModConfigSpec.DoubleValue STARK_MACHINE_STRESS_SCALE;

    public static final ModConfigSpec.BooleanValue DEFAULT_HOSTILE_HIGHLIGHT;
    public static final ModConfigSpec.BooleanValue ENABLE_JARVIS_VOICE;

    public static final ModConfigSpec.BooleanValue ENABLE_HOUSE_PARTY;
    public static final ModConfigSpec.IntValue HOUSE_PARTY_MAX_SUITS;
    public static final ModConfigSpec.IntValue HOUSE_PARTY_DURATION_TICKS;
    public static final ModConfigSpec.IntValue HOUSE_PARTY_ENERGY_COST;
    public static final ModConfigSpec.IntValue HOUSE_PARTY_COOLDOWN_TICKS;

    public static final ModConfigSpec.IntValue GANTRY_ENERGY_COST;
    public static final ModConfigSpec.BooleanValue GANTRY_AUTO_CENTER;
    public static final ModConfigSpec.BooleanValue GANTRY_ALLOW_BACKUP_UNPOWERED;

    public static final Map<IronManSuitTier, TierConfigValues> TIER_CONFIGS = new EnumMap<>(IronManSuitTier.class);

    static {
        BUILDER.push("energy");
        PROTOTYPE_MAX_ENERGY = BUILDER
                .comment("Maximum energy storage (FE) for Mark I (Prototype) chestplate")
                .defineInRange("prototypeMaxEnergy", 50_000, 1_000, 100_000_000);
        MARK_II_MAX_ENERGY = BUILDER
                .comment("Maximum energy storage (FE) for Mark II chestplate")
                .defineInRange("markIiMaxEnergy", 160_000, 5_000, 100_000_000);
        POWERED_MAX_ENERGY = BUILDER
                .comment("Maximum energy storage (FE) for Mark III (Powered) chestplate")
                .defineInRange("poweredMaxEnergy", 250_000, 10_000, 100_000_000);
        MARK_V_MAX_ENERGY = BUILDER
                .comment("Maximum energy storage (FE) for Mark V (Briefcase) chestplate")
                .defineInRange("markVMaxEnergy", 220_000, 10_000, 100_000_000);
        ADVANCED_MAX_ENERGY = BUILDER
                .comment("Maximum energy storage (FE) for Mark XLVI (Advanced) chestplate")
                .defineInRange("advancedMaxEnergy", 1_000_000, 50_000, 100_000_000);
        WAR_MACHINE_MAX_ENERGY = BUILDER
                .comment("Maximum energy storage (FE) for War Machine chestplate")
                .defineInRange("warMachineMaxEnergy", 1_200_000, 50_000, 100_000_000);
        HULKBUSTER_MAX_ENERGY = BUILDER
                .comment("Maximum energy storage (FE) for Hulkbuster chestplate")
                .defineInRange("hulkbusterMaxEnergy", 1_500_000, 50_000, 100_000_000);
        NANOTECH_MAX_ENERGY = BUILDER
                .comment("Maximum energy storage (FE) for Mark L (Nanotech) chestplate")
                .defineInRange("nanotechMaxEnergy", 2_500_000, 50_000, 100_000_000);
        ARC_REACTOR_GEN_MK1 = BUILDER
                .comment("Passive energy generation per tick (FE/t) for standard Arc Reactor")
                .defineInRange("arcReactorGenMk1", 120, 1, 100_000);
        ARC_REACTOR_GEN_MK2 = BUILDER
                .comment("Passive energy generation per tick (FE/t) for Advanced Arc Reactor")
                .defineInRange("arcReactorGenMk2", 350, 1, 100_000);
        CHARGING_STATION_TRANSFER_RATE = BUILDER
                .comment("Maximum FE/t transferred by the Charging Station to docked or nearby armor")
                .defineInRange("chargingStationTransferRate", 4_000, 100, 1_000_000);
        CHARGING_STATION_WIRELESS_RADIUS = BUILDER
                .comment("Wireless charging aura radius in blocks around the Charging Station")
                .defineInRange("chargingStationWirelessRadius", 2.2D, 0.0D, 16.0D);
        BUILDER.pop();

        BUILDER.push("flight");
        FLIGHT_ENERGY_COST = BUILDER
                .comment("Energy consumed per tick while flying (FE/t)")
                .defineInRange("flightEnergyCost", 60, 0, 50_000);
        BASE_FLIGHT_SPEED = BUILDER
                .comment("Base powered flight acceleration/speed factor")
                .defineInRange("baseFlightSpeed", 0.085D, 0.01D, 1.0D);
        BOOST_FLIGHT_SPEED = BUILDER
                .comment("Boosted flight acceleration/speed factor")
                .defineInRange("boostFlightSpeed", 0.16D, 0.02D, 2.0D);
        BUILDER.pop();

        BUILDER.push("weapons");
        REPULSOR_DAMAGE = BUILDER
                .comment("Base damage dealt by Repulsor blasts")
                .defineInRange("repulsorDamage", 9.0D, 1.0D, 200.0D);
        REPULSOR_ENERGY_COST = BUILDER
                .comment("Energy consumed per Repulsor shot (FE)")
                .defineInRange("repulsorEnergyCost", 1_500, 0, 1_000_000);
        UNIBEAM_DAMAGE = BUILDER
                .comment("Base damage dealt by chest Unibeam")
                .defineInRange("unibeamDamage", 28.0D, 1.0D, 500.0D);
        UNIBEAM_ENERGY_COST = BUILDER
                .comment("Energy consumed per Unibeam discharge (FE)")
                .defineInRange("unibeamEnergyCost", 35_000, 0, 10_000_000);
        UNIBEAM_COOLDOWN_TICKS = BUILDER
                .comment("Cooldown in ticks after firing the Unibeam (20 ticks = 1 second)")
                .defineInRange("unibeamCooldownTicks", 200, 20, 6000);
        GROUND_POUND_DAMAGE = BUILDER
                .comment("Base area damage dealt by Ground Pound impact")
                .defineInRange("groundPoundDamage", 16.0D, 1.0D, 300.0D);
        GROUND_POUND_RADIUS = BUILDER
                .comment("Blast radius in blocks of Ground Pound impact")
                .defineInRange("groundPoundRadius", 6.0D, 1.0D, 32.0D);
        GROUND_POUND_ENERGY_COST = BUILDER
                .comment("Energy consumed by Ground Pound (FE)")
                .defineInRange("groundPoundEnergyCost", 5_000, 0, 1_000_000);
        PROTOTYPE_FLAMER_FE_COST = BUILDER
                .comment("Fallback FE consumed by the Mark I Prototype flamethrower when out of coal/charcoal")
                .defineInRange("prototypeFlamerFeCost", 1_200, 0, 50_000);
        PROTOTYPE_FLAMER_DAMAGE = BUILDER
                .comment("Base damage dealt by the Mark I Prototype flamethrower burst")
                .defineInRange("prototypeFlamerDamage", 6.0D, 0.5D, 100.0D);
        PROTOTYPE_FLAMER_RANGE = BUILDER
                .comment("Forward cone range in blocks for the Mark I Prototype flamethrower")
                .defineInRange("prototypeFlamerRange", 7.5D, 2.0D, 20.0D);
        PROTOTYPE_FLAMER_COOLDOWN_TICKS = BUILDER
                .comment("Cooldown in ticks after firing the Mark I Prototype flamethrower")
                .defineInRange("prototypeFlamerCooldownTicks", 24, 5, 200);
        SUIT_DISPATCH_ENERGY_COST = BUILDER
                .comment("FE drawn from a Charging Station when dispatching a linked suit remotely")
                .defineInRange("suitDispatchEnergyCost", 10_000, 0, 500_000);
        VERONICA_IMPACT_RADIUS = BUILDER
                .comment("Shockwave radius in blocks when the Veronica Hulkbuster orbital drop lands")
                .defineInRange("veronicaImpactRadius", 7.0D, 1.0D, 24.0D);
        VERONICA_IMPACT_DAMAGE = BUILDER
                .comment("Maximum damage dealt to hostile mobs when the Veronica drop pod lands")
                .defineInRange("veronicaImpactDamage", 12.0D, 0.0D, 100.0D);
        NANO_ABILITY_DAMAGE_MULTIPLIER = BUILDER
                .comment("Global damage multiplier applied to Mark L Nanotech weapons and abilities")
                .defineInRange("nanoAbilityDamageMultiplier", 1.0D, 0.1D, 10.0D);
        NANO_ABILITY_ENERGY_MULTIPLIER = BUILDER
                .comment("Global FE cost multiplier applied to Mark L Nanotech modules")
                .defineInRange("nanoAbilityEnergyMultiplier", 1.0D, 0.0D, 10.0D);
        NANO_ABILITY_COOLDOWN_MULTIPLIER = BUILDER
                .comment("Global cooldown multiplier applied to Mark L Nanotech modules")
                .defineInRange("nanoAbilityCooldownMultiplier", 1.0D, 0.1D, 5.0D);
        HEAVY_ABILITY_DAMAGE_MULTIPLIER = BUILDER
                .comment("Global damage multiplier applied to War Machine and Hulkbuster heavy attachments")
                .defineInRange("heavyAbilityDamageMultiplier", 1.0D, 0.1D, 10.0D);
        HEAVY_ABILITY_ENERGY_MULTIPLIER = BUILDER
                .comment("Global FE cost multiplier applied to War Machine and Hulkbuster heavy attachments")
                .defineInRange("heavyAbilityEnergyMultiplier", 1.0D, 0.0D, 10.0D);
        HEAVY_ABILITY_COOLDOWN_MULTIPLIER = BUILDER
                .comment("Global cooldown multiplier applied to War Machine and Hulkbuster heavy attachments")
                .defineInRange("heavyAbilityCooldownMultiplier", 1.0D, 0.1D, 5.0D);
        ALLOW_JACKHAMMER_BLOCK_BREAKING = BUILDER
                .comment("Whether Hulkbuster Jackhammer Arm punches break 3x3 blocks")
                .define("allowJackhammerBlockBreaking", true);
        ALLOW_SONIC_CANNON_BLOCK_BREAKING = BUILDER
                .comment("Whether War Machine Sonic Cannon shatters glass and ice blocks")
                .define("allowSonicCannonBlockBreaking", true);
        ALLOW_SEISMIC_SURFACE_CRACKING = BUILDER
                .comment("Whether Hulkbuster Seismic Foot Smash cracks surface blocks when mobGriefing is enabled")
                .define("allowSeismicSurfaceCracking", true);
        CGS_AMMO_MODE = BUILDER
                .comment("Create: Gunsmithing (cgs) ammunition policy: REQUIRE_WHEN_LOADED, PREFER_WITH_FE_FALLBACK, or FE_ONLY")
                .defineEnum("cgsAmmoMode", CgsAmmoMode.REQUIRE_WHEN_LOADED);
        BUILDER.pop();

        BUILDER.push("assembly");
        ASSEMBLY_ENERGY_MULTIPLIER = BUILDER
                .comment("FE cost multiplier for Suit Assembly Station recipes")
                .defineInRange("assemblyEnergyMultiplier", 1.0D, 0.1D, 10.0D);
        ASSEMBLY_FAILURE_CHANCE_MULTIPLIER = BUILDER
                .comment("Failure risk multiplier when assembling suits without a Blueprint (0.0 disables random defects)")
                .defineInRange("assemblyFailureChanceMultiplier", 1.0D, 0.0D, 5.0D);
        ALLOW_AUTOMATED_REDSTONE_ASSEMBLY = BUILDER
                .comment("Allow a redstone rising-edge pulse or Deployer interaction to trigger Suit Assembly Station fabrication")
                .define("allowAutomatedRedstoneAssembly", true);
        BUILDER.pop();

        BUILDER.push("create");
        KINETIC_DYNAMO_FE_PER_RPM = BUILDER
                .comment("Forge Energy generated per tick per RPM by the Stark Kinetic Dynamo")
                .defineInRange("kineticDynamoFePerRpm", 8, 1, 256);
        KINETIC_DYNAMO_STRESS_IMPACT = BUILDER
                .comment("Stress Unit (SU/RPM) impact of the Stark Kinetic Dynamo")
                .defineInRange("kineticDynamoStressImpact", 4.0D, 0.0D, 64.0D);
        STARK_MACHINE_STRESS_SCALE = BUILDER
                .comment("Global SU impact multiplier for all 9 stark_* Create machine variants")
                .defineInRange("starkMachineStressScale", 1.0D, 0.0D, 4.0D);
        BUILDER.pop();

        BUILDER.push("tiers");
        for (IronManSuitTier tier : IronManSuitTier.values()) {
            BUILDER.push(tier.getSerializedName());
            var speedMult = BUILDER
                    .comment("Flight speed multiplier for " + tier.getSerializedName())
                    .defineInRange("flightSpeedMultiplier", (double) tier.getFlightSpeedMultiplier(), 0.1D, 5.0D);
            var energyMult = BUILDER
                    .comment("Flight FE cost multiplier for " + tier.getSerializedName())
                    .defineInRange("flightEnergyMultiplier", (double) tier.getFlightEnergyMultiplier(), 0.0D, 5.0D);
            var weaponScale = BUILDER
                    .comment("Weapon damage scale for " + tier.getSerializedName())
                    .defineInRange("weaponDamageScale", (double) tier.getWeaponDamageScale(), 0.0D, 10.0D);
            TIER_CONFIGS.put(tier, new TierConfigValues(speedMult, energyMult, weaponScale));
            BUILDER.pop();
        }
        BUILDER.pop();

        BUILDER.push("hud");
        DEFAULT_HOSTILE_HIGHLIGHT = BUILDER
                .comment("Whether Advanced Helmet hostile mob highlighting is enabled by default")
                .define("defaultHostileHighlight", true);
        ENABLE_JARVIS_VOICE = BUILDER
                .comment("Server-wide master switch enabling J.A.R.V.I.S. AI dialogue triggers (players can also mute individually)")
                .define("enableJarvisVoice", true);
        BUILDER.pop();

        BUILDER.push("houseParty");
        ENABLE_HOUSE_PARTY = BUILDER
                .comment("Enable House Party Protocol emergency deployment of docked energized spare suits")
                .define("enableHouseParty", true);
        HOUSE_PARTY_MAX_SUITS = BUILDER
                .comment("Maximum number of autonomous companion suits deployed per House Party trigger")
                .defineInRange("housePartyMaxSuits", 4, 1, 8);
        HOUSE_PARTY_DURATION_TICKS = BUILDER
                .comment("Active duration in ticks before House Party suits return to their linked docks")
                .defineInRange("housePartyDurationTicks", 1_200, 200, 6_000);
        HOUSE_PARTY_ENERGY_COST = BUILDER
                .comment("Dock FE cost per suit launched by House Party Protocol")
                .defineInRange("housePartyEnergyCost", 20_000, 0, 500_000);
        HOUSE_PARTY_COOLDOWN_TICKS = BUILDER
                .comment("Per-player cooldown in ticks between House Party Protocol activations")
                .defineInRange("housePartyCooldownTicks", 2_400, 100, 12_000);
        BUILDER.pop();

        BUILDER.push("suitGantry");
        GANTRY_ENERGY_COST = BUILDER
                .comment("FE cost per Suit Gantry Platform equip or strip sequence")
                .defineInRange("gantryEnergyCost", 2_500, 0, 100_000);
        GANTRY_AUTO_CENTER = BUILDER
                .comment("Gently nudge standing players to the center of the gantry pad when locking starts")
                .define("gantryAutoCenter", true);
        GANTRY_ALLOW_BACKUP_UNPOWERED = BUILDER
                .comment("Allow the Suit Gantry Platform to run at half speed when unpowered")
                .define("gantryAllowBackupUnpowered", true);
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private IronManConfig() {
    }

    public static int getTierMaxEnergy(IronManSuitTier tier) {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(tier);
        if (override != null && override.maxEnergy().isPresent()) {
            return override.maxEnergy().get();
        }
        ModConfigSpec.IntValue value = switch (tier) {
            case PROTOTYPE -> PROTOTYPE_MAX_ENERGY;
            case MARK_II -> MARK_II_MAX_ENERGY;
            case POWERED -> POWERED_MAX_ENERGY;
            case MARK_V -> MARK_V_MAX_ENERGY;
            case ADVANCED -> ADVANCED_MAX_ENERGY;
            case WAR_MACHINE -> WAR_MACHINE_MAX_ENERGY;
            case HULKBUSTER -> HULKBUSTER_MAX_ENERGY;
            case NANOTECH -> NANOTECH_MAX_ENERGY;
        };
        return safeInt(value, tier.getBaseMaxEnergy());
    }

    public static float getTierFlightSpeedMultiplier(IronManSuitTier tier) {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(tier);
        if (override != null && override.flightSpeedMultiplier().isPresent()) {
            return override.flightSpeedMultiplier().get();
        }
        TierConfigValues values = TIER_CONFIGS.get(tier);
        return values == null
                ? tier.getFlightSpeedMultiplier()
                : (float) safeDouble(values.flightSpeedMultiplier(), tier.getFlightSpeedMultiplier());
    }

    public static float getTierFlightEnergyMultiplier(IronManSuitTier tier) {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(tier);
        if (override != null && override.flightEnergyMultiplier().isPresent()) {
            return override.flightEnergyMultiplier().get();
        }
        TierConfigValues values = TIER_CONFIGS.get(tier);
        return values == null
                ? tier.getFlightEnergyMultiplier()
                : (float) safeDouble(values.flightEnergyMultiplier(), tier.getFlightEnergyMultiplier());
    }

    public static float getTierWeaponDamageScale(IronManSuitTier tier) {
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(tier);
        if (override != null && override.weaponDamageScale().isPresent()) {
            return override.weaponDamageScale().get();
        }
        TierConfigValues values = TIER_CONFIGS.get(tier);
        return values == null
                ? tier.getWeaponDamageScale()
                : (float) safeDouble(values.weaponDamageScale(), tier.getWeaponDamageScale());
    }

    public static int getChargingStationTransferRate() {
        return safeInt(CHARGING_STATION_TRANSFER_RATE, 4_000);
    }

    public static double getChargingStationWirelessRadius() {
        return safeDouble(CHARGING_STATION_WIRELESS_RADIUS, 2.2D);
    }

    public static float getNanoDamageScale() {
        return (float) safeDouble(NANO_ABILITY_DAMAGE_MULTIPLIER, 1.0D);
    }

    public static int scaleNanoEnergy(int baseCost) {
        if (baseCost <= 0) {
            return 0;
        }
        return Math.max(0, (int) Math.round(baseCost * safeDouble(NANO_ABILITY_ENERGY_MULTIPLIER, 1.0D)));
    }

    public static int scaleNanoCooldown(int baseCooldown) {
        return Math.max(1, (int) Math.round(baseCooldown * safeDouble(NANO_ABILITY_COOLDOWN_MULTIPLIER, 1.0D)));
    }

    public static float getHeavyDamageScale() {
        return (float) safeDouble(HEAVY_ABILITY_DAMAGE_MULTIPLIER, 1.0D);
    }

    public static int scaleHeavyEnergy(int baseCost) {
        if (baseCost <= 0) {
            return 0;
        }
        return Math.max(0, (int) Math.round(baseCost * safeDouble(HEAVY_ABILITY_ENERGY_MULTIPLIER, 1.0D)));
    }

    public static int scaleHeavyCooldown(int baseCooldown) {
        return Math.max(1, (int) Math.round(baseCooldown * safeDouble(HEAVY_ABILITY_COOLDOWN_MULTIPLIER, 1.0D)));
    }

    public static boolean allowJackhammerBlockBreaking() {
        return safeBool(ALLOW_JACKHAMMER_BLOCK_BREAKING, true);
    }

    public static boolean allowSonicCannonBlockBreaking() {
        return safeBool(ALLOW_SONIC_CANNON_BLOCK_BREAKING, true);
    }

    public static boolean allowSeismicSurfaceCracking() {
        return safeBool(ALLOW_SEISMIC_SURFACE_CRACKING, true);
    }

    public static CgsAmmoMode getCgsAmmoMode() {
        try {
            return CGS_AMMO_MODE.get();
        } catch (IllegalStateException ignored) {
            return CgsAmmoMode.REQUIRE_WHEN_LOADED;
        }
    }

    public static int scaleAssemblyEnergy(int baseCost) {
        return Math.max(500, (int) Math.round(baseCost * safeDouble(ASSEMBLY_ENERGY_MULTIPLIER, 1.0D)));
    }

    public static float scaleAssemblyFailureChance(float baseChance) {
        if (baseChance <= 0.0F) {
            return 0.0F;
        }
        double scaled = baseChance * safeDouble(ASSEMBLY_FAILURE_CHANCE_MULTIPLIER, 1.0D);
        return (float) Math.max(0.0D, Math.min(1.0D, scaled));
    }

    public static boolean allowAutomatedRedstoneAssembly() {
        return safeBool(ALLOW_AUTOMATED_REDSTONE_ASSEMBLY, true);
    }

    public static int getKineticDynamoFePerRpm() {
        return safeInt(KINETIC_DYNAMO_FE_PER_RPM, 8);
    }

    public static double getKineticDynamoStressImpact() {
        return safeDouble(KINETIC_DYNAMO_STRESS_IMPACT, 4.0D);
    }

    public static double getStarkMachineStressImpact(double baseImpact) {
        return Math.max(0.0D, baseImpact * safeDouble(STARK_MACHINE_STRESS_SCALE, 1.0D));
    }

    public static boolean isJarvisGloballyEnabled() {
        return safeBool(ENABLE_JARVIS_VOICE, true);
    }

    public static boolean isHousePartyEnabled() {
        return safeBool(ENABLE_HOUSE_PARTY, true);
    }

    public static int getHousePartyMaxSuits() {
        return safeInt(HOUSE_PARTY_MAX_SUITS, 4);
    }

    public static int getHousePartyDurationTicks() {
        return safeInt(HOUSE_PARTY_DURATION_TICKS, 1_200);
    }

    public static int getHousePartyEnergyCost() {
        return safeInt(HOUSE_PARTY_ENERGY_COST, 20_000);
    }

    public static int getHousePartyCooldownTicks() {
        return safeInt(HOUSE_PARTY_COOLDOWN_TICKS, 2_400);
    }

    public static int getGantryEnergyCost() {
        return safeInt(GANTRY_ENERGY_COST, 2_500);
    }

    public static boolean isGantryAutoCenter() {
        return safeBool(GANTRY_AUTO_CENTER, true);
    }

    public static boolean allowGantryBackupUnpowered() {
        return safeBool(GANTRY_ALLOW_BACKUP_UNPOWERED, true);
    }

    public static int getRepulsorEnergyCost() {
        return safeInt(REPULSOR_ENERGY_COST, 1_500);
    }

    public static double getRepulsorDamage() {
        return safeDouble(REPULSOR_DAMAGE, 9.0D);
    }

    public static int getPrototypeFlamerFeCost() {
        return safeInt(PROTOTYPE_FLAMER_FE_COST, 1_200);
    }

    public static float getPrototypeFlamerDamage() {
        return (float) safeDouble(PROTOTYPE_FLAMER_DAMAGE, 6.0D);
    }

    public static double getPrototypeFlamerRange() {
        return safeDouble(PROTOTYPE_FLAMER_RANGE, 7.5D);
    }

    public static int getPrototypeFlamerCooldownTicks() {
        return safeInt(PROTOTYPE_FLAMER_COOLDOWN_TICKS, 24);
    }

    public static int getSuitDispatchEnergyCost() {
        return safeInt(SUIT_DISPATCH_ENERGY_COST, 10_000);
    }

    public static double getVeronicaImpactRadius() {
        return safeDouble(VERONICA_IMPACT_RADIUS, 7.0D);
    }

    public static float getVeronicaImpactDamage() {
        return (float) safeDouble(VERONICA_IMPACT_DAMAGE, 12.0D);
    }

    private static int safeInt(ModConfigSpec.IntValue value, int fallback) {
        try {
            return value.get();
        } catch (IllegalStateException ignored) {
            return fallback;
        }
    }

    private static double safeDouble(ModConfigSpec.DoubleValue value, double fallback) {
        try {
            return value.get();
        } catch (IllegalStateException ignored) {
            return fallback;
        }
    }

    private static boolean safeBool(ModConfigSpec.BooleanValue value, boolean fallback) {
        try {
            return value.get();
        } catch (IllegalStateException ignored) {
            return fallback;
        }
    }
}
