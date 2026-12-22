package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-to-client trigger opening the Stark Multi-Dock Hangar Selector GUI for the given inventory slot.
 */
public record OpenHangarScreenPayload(int remoteSlot) implements CustomPacketPayload {
    public static final Type<OpenHangarScreenPayload> TYPE = new Type<>(IronManMod.id("open_hangar_screen"));

    public static final StreamCodec<ByteBuf, OpenHangarScreenPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, OpenHangarScreenPayload::remoteSlot,
            OpenHangarScreenPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(OpenHangarScreenPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPayloadHooks.openHangarScreen(payload.remoteSlot()));
    }
}
