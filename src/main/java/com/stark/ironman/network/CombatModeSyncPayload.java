package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModAttachments;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Syncs Suit Combat Mode active flag, deployed attachment key, and bound hotbar slot to client.
 */
public record CombatModeSyncPayload(
        int entityId,
        boolean active,
        String modeKey,
        int boundSlot
) implements CustomPacketPayload {
    public static final Type<CombatModeSyncPayload> TYPE =
            new Type<>(IronManMod.id("combat_mode_sync"));

    public static final StreamCodec<FriendlyByteBuf, CombatModeSyncPayload> STREAM_CODEC =
            StreamCodec.of(CombatModeSyncPayload::encode, CombatModeSyncPayload::decode);

    private static void encode(FriendlyByteBuf buf, CombatModeSyncPayload p) {
        buf.writeVarInt(p.entityId);
        buf.writeBoolean(p.active);
        buf.writeUtf(p.modeKey, 64);
        buf.writeVarInt(p.boundSlot);
    }

    private static CombatModeSyncPayload decode(FriendlyByteBuf buf) {
        return new CombatModeSyncPayload(
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readUtf(64),
                buf.readVarInt()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CombatModeSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            if (player == null || player.level() == null) {
                return;
            }
            Entity e = player.level().getEntity(payload.entityId());
            if (e != null) {
                e.getData(ModAttachments.COMBAT_MODE)
                        .applyClientSync(payload.active(), payload.modeKey(), payload.boundSlot());
            }
        });
    }
}
