package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-to-client payload spawning transient 3D visual effects (Unibeam laser beams and Ground Pound shockwave rings).
 */
public record BeamEffectPayload(
        int effectType,
        double startX,
        double startY,
        double startZ,
        double endX,
        double endY,
        double endZ,
        float radius
) implements CustomPacketPayload {
    public static final int EFFECT_UNIBEAM = 0;
    public static final int EFFECT_GROUND_POUND_RING = 1;

    public static final Type<BeamEffectPayload> TYPE = new Type<>(IronManMod.id("beam_effect"));

    public static final StreamCodec<ByteBuf, BeamEffectPayload> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public BeamEffectPayload decode(ByteBuf buf) {
            return new BeamEffectPayload(
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.DOUBLE.decode(buf),
                    ByteBufCodecs.FLOAT.decode(buf)
            );
        }

        @Override
        public void encode(ByteBuf buf, BeamEffectPayload p) {
            ByteBufCodecs.VAR_INT.encode(buf, p.effectType);
            ByteBufCodecs.DOUBLE.encode(buf, p.startX);
            ByteBufCodecs.DOUBLE.encode(buf, p.startY);
            ByteBufCodecs.DOUBLE.encode(buf, p.startZ);
            ByteBufCodecs.DOUBLE.encode(buf, p.endX);
            ByteBufCodecs.DOUBLE.encode(buf, p.endY);
            ByteBufCodecs.DOUBLE.encode(buf, p.endZ);
            ByteBufCodecs.FLOAT.encode(buf, p.radius);
        }
    };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(BeamEffectPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPayloadHooks.addBeamEffect(payload));
    }
}
