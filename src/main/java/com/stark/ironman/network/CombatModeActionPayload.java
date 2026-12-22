package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.combatmode.CombatModeController;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server payload requesting Combat Mode holster (e.g., on Q drop press).
 */
public record CombatModeActionPayload(int actionId) implements CustomPacketPayload {
    public static final int ACTION_HOLSTER = 0;

    public static final Type<CombatModeActionPayload> TYPE =
            new Type<>(IronManMod.id("combat_mode_action"));

    public static final StreamCodec<ByteBuf, CombatModeActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CombatModeActionPayload::actionId,
            CombatModeActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CombatModeActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()
                    && payload.actionId() == ACTION_HOLSTER
                    && player.getData(ModAttachments.COMBAT_MODE).tryAcquireHolsterCooldown(player.tickCount, 4)) {
                CombatModeController.retractCombatMode(player);
            }
        });
    }
}
