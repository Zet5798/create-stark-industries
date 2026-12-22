package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers all NeoForge custom network payloads for client/server suit synchronization.
 */
public final class ModNetworking {
    private ModNetworking() {
    }

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(IronManMod.MODID).versioned("2");
        registrar.playToServer(FlightInputPayload.TYPE, FlightInputPayload.STREAM_CODEC, FlightInputPayload::handle);
        registrar.playToServer(SuitActionPayload.TYPE, SuitActionPayload.STREAM_CODEC, SuitActionPayload::handle);
        registrar.playToClient(SuitStateSyncPayload.TYPE, SuitStateSyncPayload.STREAM_CODEC, SuitStateSyncPayload::handle);
        registrar.playToClient(BeamEffectPayload.TYPE, BeamEffectPayload.STREAM_CODEC, BeamEffectPayload::handle);
        registrar.playToServer(SelectNanoAttachmentPayload.TYPE, SelectNanoAttachmentPayload.STREAM_CODEC, SelectNanoAttachmentPayload::handle);
        registrar.playToServer(NanoActionPayload.TYPE, NanoActionPayload.STREAM_CODEC, NanoActionPayload::handle);
        registrar.playToClient(NanoStateSyncPayload.TYPE, NanoStateSyncPayload.STREAM_CODEC, NanoStateSyncPayload::handle);
        registrar.playToClient(NanoBeamPayload.TYPE, NanoBeamPayload.STREAM_CODEC, NanoBeamPayload::handle);
        registrar.playToServer(SelectHeavyAttachmentPayload.TYPE, SelectHeavyAttachmentPayload.STREAM_CODEC, SelectHeavyAttachmentPayload::handle);
        registrar.playToServer(HeavyActionPayload.TYPE, HeavyActionPayload.STREAM_CODEC, HeavyActionPayload::handle);
        registrar.playToClient(HeavyStateSyncPayload.TYPE, HeavyStateSyncPayload.STREAM_CODEC, HeavyStateSyncPayload::handle);
        registrar.playToClient(HeavyVfxPayload.TYPE, HeavyVfxPayload.STREAM_CODEC, HeavyVfxPayload::handle);
        registrar.playToClient(CombatModeSyncPayload.TYPE, CombatModeSyncPayload.STREAM_CODEC, CombatModeSyncPayload::handle);
        registrar.playToServer(CombatModeActionPayload.TYPE, CombatModeActionPayload.STREAM_CODEC, CombatModeActionPayload::handle);
        registrar.playToClient(JarvisVoicePayload.TYPE, JarvisVoicePayload.STREAM_CODEC, JarvisVoicePayload::handle);
        registrar.playToServer(HangarActionPayload.TYPE, HangarActionPayload.STREAM_CODEC, HangarActionPayload::handle);
        registrar.playToClient(OpenHangarScreenPayload.TYPE, OpenHangarScreenPayload.STREAM_CODEC, OpenHangarScreenPayload::handle);
    }
}
