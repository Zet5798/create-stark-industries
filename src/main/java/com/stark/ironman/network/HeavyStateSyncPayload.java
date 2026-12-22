package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.heavy.HeavyStateAttachment;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-to-client synchronization packet for War Machine & Hulkbuster attachment state.
 */
public record HeavyStateSyncPayload(
        int entityId,
        boolean autoTurretEnabled,
        int attachmentCooldown,
        int maxAttachmentCooldown,
        int minigunSpinTicks,
        float minigunYawOffset,
        float minigunPitch,
        int jackhammerAnimTicks,
        int sonicPulseTicks,
        int stompAnimTicks
) implements CustomPacketPayload {
    public static final Type<HeavyStateSyncPayload> TYPE = new Type<>(IronManMod.id("heavy_state_sync"));

    public static final StreamCodec<FriendlyByteBuf, HeavyStateSyncPayload> STREAM_CODEC =
            StreamCodec.of(HeavyStateSyncPayload::encode, HeavyStateSyncPayload::decode);

    public static HeavyStateSyncPayload fromEntity(Entity entity, HeavyStateAttachment state) {
        return new HeavyStateSyncPayload(
                entity.getId(),
                state.isAutoTurretEnabled(),
                state.getAttachmentCooldown(),
                state.getMaxAttachmentCooldown(),
                state.getMinigunSpinTicks(),
                state.getMinigunYawOffset(),
                state.getMinigunPitch(),
                state.getJackhammerAnimTicks(),
                state.getSonicPulseTicks(),
                state.getStompAnimTicks()
        );
    }

    private static void encode(FriendlyByteBuf buf, HeavyStateSyncPayload p) {
        buf.writeVarInt(p.entityId);
        buf.writeBoolean(p.autoTurretEnabled);
        buf.writeVarInt(p.attachmentCooldown);
        buf.writeVarInt(p.maxAttachmentCooldown);
        buf.writeVarInt(p.minigunSpinTicks);
        buf.writeFloat(p.minigunYawOffset);
        buf.writeFloat(p.minigunPitch);
        buf.writeVarInt(p.jackhammerAnimTicks);
        buf.writeVarInt(p.sonicPulseTicks);
        buf.writeVarInt(p.stompAnimTicks);
    }

    private static HeavyStateSyncPayload decode(FriendlyByteBuf buf) {
        return new HeavyStateSyncPayload(
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readFloat(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(HeavyStateSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            if (player == null || player.level() == null) {
                return;
            }
            Entity entity = player.level().getEntity(payload.entityId());
            if (entity != null) {
                float yaw = Float.isFinite(payload.minigunYawOffset()) ? payload.minigunYawOffset() : 0.0F;
                float pitch = Float.isFinite(payload.minigunPitch()) ? payload.minigunPitch() : 0.0F;
                entity.getData(ModAttachments.HEAVY_STATE).applySync(
                        payload.autoTurretEnabled(),
                        payload.attachmentCooldown(),
                        payload.maxAttachmentCooldown(),
                        payload.minigunSpinTicks(),
                        yaw,
                        pitch,
                        payload.jackhammerAnimTicks(),
                        payload.sonicPulseTicks(),
                        payload.stompAnimTicks()
                );
            }
        });
    }
}
