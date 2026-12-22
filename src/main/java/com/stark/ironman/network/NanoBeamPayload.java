package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Transient world-space VFX packet for Mark L Nanotech weapons: Displacer Sentry convergence beams,
 * Omega Heavy Cannon discharge, Zero-Point Stasis tether, Nano Blade slash arcs, and Heat Pulse rings.
 */
public record NanoBeamPayload(
        int effectType,
        double x1,
        double y1,
        double z1,
        double x2,
        double y2,
        double z2,
        int entityId
) implements CustomPacketPayload {
    public static final int VFX_SENTRY_CONVERGE = 0;
    public static final int VFX_MEGA_CANNON = 1;
    public static final int VFX_ZERO_STASIS = 2;
    public static final int VFX_NANO_SLASH = 3;
    public static final int VFX_HEAT_PULSE = 4;

    public static final Type<NanoBeamPayload> TYPE = new Type<>(IronManMod.id("nano_beam_vfx"));

    public static final StreamCodec<FriendlyByteBuf, NanoBeamPayload> STREAM_CODEC =
            StreamCodec.of(NanoBeamPayload::encode, NanoBeamPayload::decode);

    private static void encode(FriendlyByteBuf buf, NanoBeamPayload p) {
        buf.writeVarInt(p.effectType);
        buf.writeDouble(p.x1);
        buf.writeDouble(p.y1);
        buf.writeDouble(p.z1);
        buf.writeDouble(p.x2);
        buf.writeDouble(p.y2);
        buf.writeDouble(p.z2);
        buf.writeInt(p.entityId);
    }

    private static NanoBeamPayload decode(FriendlyByteBuf buf) {
        return new NanoBeamPayload(
                buf.readVarInt(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readInt()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(NanoBeamPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPayloadHooks.addNanoBeam(payload));
    }
}
