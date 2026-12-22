package com.stark.ironman.network;

import net.minecraft.resources.ResourceLocation;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Common-safe indirection table allowing S2C payload handlers in {@code network/} to invoke
 * client-only rendering, audio, and screen logic without importing client classes.
 * Populated exclusively from {@code IronManModClient} on {@code Dist.CLIENT}.
 */
public final class ClientPayloadHooks {
    private static volatile IntConsumer openHangarScreen = slot -> { };
    private static volatile Runnable stopJarvis = () -> { };
    private static volatile Consumer<BeamEffectPayload> beamEffect = p -> { };
    private static volatile Consumer<HeavyVfxPayload> heavyVfx = p -> { };
    private static volatile Consumer<NanoBeamPayload> nanoBeam = p -> { };
    private static volatile BiConsumer<ResourceLocation, Boolean> playJarvisVoice = (id, interrupt) -> { };

    private ClientPayloadHooks() {
    }

    public static void register(
            IntConsumer openHangarScreenHandler,
            Runnable stopJarvisHandler,
            Consumer<BeamEffectPayload> beamEffectHandler,
            Consumer<HeavyVfxPayload> heavyVfxHandler,
            Consumer<NanoBeamPayload> nanoBeamHandler,
            BiConsumer<ResourceLocation, Boolean> playJarvisVoiceHandler
    ) {
        openHangarScreen = openHangarScreenHandler;
        stopJarvis = stopJarvisHandler;
        beamEffect = beamEffectHandler;
        heavyVfx = heavyVfxHandler;
        nanoBeam = nanoBeamHandler;
        playJarvisVoice = playJarvisVoiceHandler;
    }

    static void openHangarScreen(int remoteSlot) {
        openHangarScreen.accept(remoteSlot);
    }

    static void stopJarvis() {
        stopJarvis.run();
    }

    static void addBeamEffect(BeamEffectPayload payload) {
        beamEffect.accept(payload);
    }

    static void addHeavyVfx(HeavyVfxPayload payload) {
        heavyVfx.accept(payload);
    }

    static void addNanoBeam(NanoBeamPayload payload) {
        nanoBeam.accept(payload);
    }

    static void playJarvisVoice(ResourceLocation soundId, boolean interrupt) {
        playJarvisVoice.accept(soundId, interrupt);
    }
}
