package com.stark.ironman.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Client-only preferences for J.A.R.V.I.S. AI audio channels, HUD subtitles,
 * visor opacity, and flight/particle feedback.
 */
public final class IronManClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLE_JARVIS_VOICE;
    public static final ModConfigSpec.DoubleValue JARVIS_VOLUME;
    public static final ModConfigSpec.BooleanValue JARVIS_BOOT_GREETINGS;
    public static final ModConfigSpec.BooleanValue JARVIS_COMBAT_CALLOUTS;
    public static final ModConfigSpec.BooleanValue JARVIS_LOW_POWER_WARNINGS;
    public static final ModConfigSpec.BooleanValue JARVIS_EASTER_EGGS;
    public static final ModConfigSpec.BooleanValue ENABLE_JARVIS_SUBTITLES;
    public static final ModConfigSpec.IntValue JARVIS_SUBTITLE_DURATION_MS;

    public static final ModConfigSpec.DoubleValue HUD_OPACITY;
    public static final ModConfigSpec.IntValue HUD_HORIZONTAL_MARGIN;
    public static final ModConfigSpec.IntValue HUD_VERTICAL_MARGIN;
    public static final ModConfigSpec.BooleanValue ENABLE_THRUSTER_SOUND;
    public static final ModConfigSpec.BooleanValue ENABLE_THRUSTER_PARTICLES;
    public static final ModConfigSpec.BooleanValue ENABLE_VISOR_IMPACT_EFFECTS;

    static {
        BUILDER.push("jarvis");
        ENABLE_JARVIS_VOICE = BUILDER
                .comment("Play J.A.R.V.I.S. voice lines on this client when J.A.R.V.I.S. is turned on")
                .define("enableJarvisVoice", true);
        JARVIS_VOLUME = BUILDER
                .comment("Volume scale for J.A.R.V.I.S. helmet AI audio")
                .defineInRange("jarvisVolume", 0.92D, 0.0D, 1.0D);
        JARVIS_BOOT_GREETINGS = BUILDER
                .comment("Play suit boot greetings when equipping or deploying Stage 2+ suits")
                .define("jarvisBootGreetings", true);
        JARVIS_COMBAT_CALLOUTS = BUILDER
                .comment("Play tactical callouts for Unibeam, Nanotech wings/sentries/shields, and War Machine turret")
                .define("jarvisCombatCallouts", true);
        JARVIS_LOW_POWER_WARNINGS = BUILDER
                .comment("Play low-power warning alerts when suit reserves drop below 15%")
                .define("jarvisLowPowerWarnings", true);
        JARVIS_EASTER_EGGS = BUILDER
                .comment("Play rare contextual J.A.R.V.I.S. Easter egg remarks")
                .define("jarvisEasterEggs", true);
        ENABLE_JARVIS_SUBTITLES = BUILDER
                .comment("Display a J.A.R.V.I.S. diagnostic subtitle banner inside the Iron Man helmet HUD")
                .define("enableJarvisSubtitles", true);
        JARVIS_SUBTITLE_DURATION_MS = BUILDER
                .comment("How long J.A.R.V.I.S. HUD subtitles remain visible (milliseconds)")
                .defineInRange("jarvisSubtitleDurationMs", 4_500, 1_500, 10_000);
        BUILDER.pop();

        BUILDER.push("hudAndVisuals");
        HUD_OPACITY = BUILDER
                .comment("Opacity multiplier for Iron Man visor HUD panels")
                .defineInRange("hudOpacity", 1.0D, 0.15D, 1.0D);
        HUD_HORIZONTAL_MARGIN = BUILDER
                .comment("Horizontal screen edge margin (pixels) for HUD panels")
                .defineInRange("hudHorizontalMargin", 14, 4, 64);
        HUD_VERTICAL_MARGIN = BUILDER
                .comment("Vertical screen edge margin (pixels) for HUD panels")
                .defineInRange("hudVerticalMargin", 14, 4, 64);
        ENABLE_THRUSTER_SOUND = BUILDER
                .comment("Play continuous thruster audio loop while flying")
                .define("enableThrusterSound", true);
        ENABLE_THRUSTER_PARTICLES = BUILDER
                .comment("Render jet thruster particles on flying Iron Man players")
                .define("enableThrusterParticles", true);
        ENABLE_VISOR_IMPACT_EFFECTS = BUILDER
                .comment("Render brief cockpit visor boot scanlines and heavy-hit impact telemetry flashes inside the Iron Man HUD")
                .define("enableVisorImpactEffects", true);
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private IronManClientConfig() {
    }

    public static boolean isJarvisVoiceAudioEnabled() {
        return safeBool(ENABLE_JARVIS_VOICE, true);
    }

    public static float getJarvisVolume() {
        return (float) safeDouble(JARVIS_VOLUME, 0.92D);
    }

    public static boolean allowBootGreetings() {
        return safeBool(JARVIS_BOOT_GREETINGS, true);
    }

    public static boolean allowCombatCallouts() {
        return safeBool(JARVIS_COMBAT_CALLOUTS, true);
    }

    public static boolean allowLowPowerWarnings() {
        return safeBool(JARVIS_LOW_POWER_WARNINGS, true);
    }

    public static boolean allowEasterEggs() {
        return safeBool(JARVIS_EASTER_EGGS, true);
    }

    public static boolean isJarvisSubtitlesEnabled() {
        return safeBool(ENABLE_JARVIS_SUBTITLES, true);
    }

    public static long getJarvisSubtitleDurationMs() {
        return safeInt(JARVIS_SUBTITLE_DURATION_MS, 4_500);
    }

    public static float getHudOpacity() {
        return (float) safeDouble(HUD_OPACITY, 1.0D);
    }

    public static int getHudHorizontalMargin() {
        return safeInt(HUD_HORIZONTAL_MARGIN, 14);
    }

    public static int getHudVerticalMargin() {
        return safeInt(HUD_VERTICAL_MARGIN, 14);
    }

    public static boolean isThrusterSoundEnabled() {
        return safeBool(ENABLE_THRUSTER_SOUND, true);
    }

    public static boolean isThrusterParticlesEnabled() {
        return safeBool(ENABLE_THRUSTER_PARTICLES, true);
    }

    public static boolean isVisorImpactEffectsEnabled() {
        return safeBool(ENABLE_VISOR_IMPACT_EFFECTS, true);
    }

    private static boolean safeBool(ModConfigSpec.BooleanValue value, boolean fallback) {
        try {
            return value.get();
        } catch (IllegalStateException ignored) {
            return fallback;
        }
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
}
