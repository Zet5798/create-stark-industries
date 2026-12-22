package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.suit.heavy.HeavyCombatController;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server payload switching active trigger channel among installed War Machine
 * or Hulkbuster chestplate attachments.
 */
public record SelectHeavyAttachmentPayload(String attachmentId) implements CustomPacketPayload {
    public static final Type<SelectHeavyAttachmentPayload> TYPE =
            new Type<>(IronManMod.id("select_heavy_attachment"));

    public static final StreamCodec<ByteBuf, SelectHeavyAttachmentPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), SelectHeavyAttachmentPayload::attachmentId,
            SelectHeavyAttachmentPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelectHeavyAttachmentPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()
                    && player.containerMenu == player.inventoryMenu
                    && player.getData(com.stark.ironman.registry.ModAttachments.HEAVY_STATE)
                    .tryAcquireSelectCooldown(player.tickCount, 2)) {
                HeavyCombatController.handleSelectAttachment(player, payload.attachmentId());
            }
        });
    }
}
