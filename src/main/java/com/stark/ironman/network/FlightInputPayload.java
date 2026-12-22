package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.SuitStateAttachment;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server payload transmitting current movement & thruster control inputs.
 */
public record FlightInputPayload(
        float forward,
        float strafe,
        boolean ascend,
        boolean descend,
        boolean boost
) implements CustomPacketPayload {

    public static final Type<FlightInputPayload> TYPE = new Type<>(IronManMod.id("flight_input"));

    public static final StreamCodec<ByteBuf, FlightInputPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, FlightInputPayload::forward,
            ByteBufCodecs.FLOAT, FlightInputPayload::strafe,
            ByteBufCodecs.BOOL, FlightInputPayload::ascend,
            ByteBufCodecs.BOOL, FlightInputPayload::descend,
            ByteBufCodecs.BOOL, FlightInputPayload::boost,
            FlightInputPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FlightInputPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer serverPlayer) {
                SuitStateAttachment state = serverPlayer.getData(ModAttachments.SUIT_STATE);
                if (!serverPlayer.isAlive() || serverPlayer.isSpectator()
                        || serverPlayer.isPassenger() || !state.isFlightActive()) {
                    state.setFlightInputs(0.0F, 0.0F, false, false, false);
                    return;
                }
                state.setFlightInputs(
                        clampUnit(payload.forward()),
                        clampUnit(payload.strafe()),
                        payload.ascend(),
                        payload.descend(),
                        payload.boost()
                );
            }
        });
    }

    private static float clampUnit(float value) {
        if (!Float.isFinite(value)) {
            return 0.0F;
        }
        return Math.max(-1.0F, Math.min(1.0F, value));
    }
}
