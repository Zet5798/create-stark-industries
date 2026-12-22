package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Private wearer-only server-to-client trigger playing a J.A.R.V.I.S. voice line inside the helmet HUD.
 */
public record JarvisVoicePayload(ResourceLocation soundId, boolean interrupt) implements CustomPacketPayload {
    public static final Type<JarvisVoicePayload> TYPE = new Type<>(IronManMod.id("jarvis_voice"));

    public static final StreamCodec<FriendlyByteBuf, JarvisVoicePayload> STREAM_CODEC =
            StreamCodec.of(JarvisVoicePayload::encode, JarvisVoicePayload::decode);

    private static void encode(FriendlyByteBuf buf, JarvisVoicePayload payload) {
        buf.writeResourceLocation(payload.soundId);
        buf.writeBoolean(payload.interrupt);
    }

    private static JarvisVoicePayload decode(FriendlyByteBuf buf) {
        return new JarvisVoicePayload(buf.readResourceLocation(), buf.readBoolean());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(JarvisVoicePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPayloadHooks.playJarvisVoice(payload.soundId(), payload.interrupt()));
    }
}
