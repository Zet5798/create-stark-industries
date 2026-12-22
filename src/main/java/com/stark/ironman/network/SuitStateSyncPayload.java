package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.SuitStateAttachment;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-to-client synchronization payload replicating a player's {@link SuitStateAttachment}
 * to the player and all nearby tracking clients.
 */
public record SuitStateSyncPayload(
        int playerId,
        SuitStateAttachment state
) implements CustomPacketPayload {

    public static final Type<SuitStateSyncPayload> TYPE = new Type<>(IronManMod.id("suit_state_sync"));

    public static final StreamCodec<ByteBuf, SuitStateSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SuitStateSyncPayload::playerId,
            SuitStateAttachment.STREAM_CODEC, SuitStateSyncPayload::state,
            SuitStateSyncPayload::new
    );

    public static SuitStateSyncPayload fromPlayer(Player player, SuitStateAttachment state) {
        SuitStateAttachment snapshot = new SuitStateAttachment();
        snapshot.copyFrom(state);
        return new SuitStateSyncPayload(player.getId(), snapshot);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SuitStateSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            if (player == null || player.level() == null) {
                return;
            }
            Entity entity = player.level().getEntity(payload.playerId());
            if (entity instanceof Player target) {
                target.getData(ModAttachments.SUIT_STATE).copyFrom(payload.state());
                if (target == player && !payload.state().isJarvisEnabled()) {
                    ClientPayloadHooks.stopJarvis();
                }
            }
        });
    }
}
