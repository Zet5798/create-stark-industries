package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.suit.nano.NanoCombatController;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server payload selecting an unlocked Mark L Nanotech attachment from the
 * Left Alt + Scroll quick-swap arsenal bar.
 */
public record SelectNanoAttachmentPayload(String attachmentId) implements CustomPacketPayload {
    public static final Type<SelectNanoAttachmentPayload> TYPE =
            new Type<>(IronManMod.id("select_nano_attachment"));

    public static final StreamCodec<ByteBuf, SelectNanoAttachmentPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), SelectNanoAttachmentPayload::attachmentId,
            SelectNanoAttachmentPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelectNanoAttachmentPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()
                    && player.containerMenu == player.inventoryMenu
                    && player.getData(com.stark.ironman.registry.ModAttachments.NANO_STATE)
                    .tryAcquireSelectCooldown(player.tickCount, 2)) {
                NanoCombatController.handleSelectAttachment(player, payload.attachmentId());
            }
        });
    }
}
