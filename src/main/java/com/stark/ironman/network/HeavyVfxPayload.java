package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Transient world-space VFX packet for War Machine tracers, Sonic Cannon rings, Taser arcs,
 * Hulkbuster Jackhammer shockwaves, and Tungsten Restraint cages.
 */
public record HeavyVfxPayload(
        int effectType,
        double x1,
        double y1,
        double z1,
        double x2,
        double y2,
        double z2,
        int entityId
) implements CustomPacketPayload {
    public static final int VFX_MINIGUN_TRACER = 0;
    public static final int VFX_MINIGUN_PIERCING = 1;
    public static final int VFX_SONIC_WAVE = 2;
    public static final int VFX_TASER_ARC = 3;
    public static final int VFX_JACKHAMMER_SHOCK = 4;
    public static final int VFX_SEISMIC_STOMP = 5;

    public static final Type<HeavyVfxPayload> TYPE = new Type<>(IronManMod.id("heavy_vfx"));

    public static final StreamCodec<FriendlyByteBuf, HeavyVfxPayload> STREAM_CODEC =
            StreamCodec.of(HeavyVfxPayload::encode, HeavyVfxPayload::decode);

    private static void encode(FriendlyByteBuf buf, HeavyVfxPayload p) {
        buf.writeVarInt(p.effectType);
        buf.writeDouble(p.x1);
        buf.writeDouble(p.y1);
        buf.writeDouble(p.z1);
        buf.writeDouble(p.x2);
        buf.writeDouble(p.y2);
        buf.writeDouble(p.z2);
        buf.writeInt(p.entityId);
    }

    private static HeavyVfxPayload decode(FriendlyByteBuf buf) {
        return new HeavyVfxPayload(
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

    public static void handle(HeavyVfxPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPayloadHooks.addHeavyVfx(payload));
    }
}
