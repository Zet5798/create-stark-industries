package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.combatmode.CombatModeController;
import com.stark.ironman.suit.combatmode.ManifestedForm;
import com.stark.ironman.suit.nano.NanoCombatController;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server payload triggering Nanotech attachment activation/toggles, empty-hand
 * integrated Nano Blade strikes, and empty-hand Buckler/Aegis blocking state.
 */
public record NanoActionPayload(int actionId, boolean flag) implements CustomPacketPayload {
    public static final int ACTION_USE_OR_TOGGLE = 0;
    public static final int ACTION_BLADE_STRIKE = 1;
    public static final int ACTION_SET_SHIELD_BLOCK = 2;

    public static final Type<NanoActionPayload> TYPE = new Type<>(IronManMod.id("nano_action"));

    public static final StreamCodec<ByteBuf, NanoActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NanoActionPayload::actionId,
            ByteBufCodecs.BOOL, NanoActionPayload::flag,
            NanoActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(NanoActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.isAlive()
                    && !player.isSpectator()
                    && player.containerMenu == player.inventoryMenu) {
                var nanoState = player.getData(ModAttachments.NANO_STATE);
                switch (payload.actionId()) {
                    case ACTION_USE_OR_TOGGLE -> {
                        if (nanoState.tryAcquireActionCooldown(player.tickCount, 4)) {
                            NanoCombatController.handleUseOrToggle(player, payload.flag());
                        }
                    }
                    case ACTION_BLADE_STRIKE -> {
                        ItemStack main = player.getItemInHand(InteractionHand.MAIN_HAND);
                        if ((main.isEmpty() || CombatModeController.isHoldingForm(player, ManifestedForm.NANO_BLADE))
                                && nanoState.tryAcquireActionCooldown(player.tickCount, 3)) {
                            NanoCombatController.performBladeSlash(player);
                        }
                    }
                    case ACTION_SET_SHIELD_BLOCK -> {
                        if (payload.flag() != nanoState.isShieldBlocking()
                                && (!payload.flag() || nanoState.tryAcquireShieldBlockCooldown(player.tickCount, 3))) {
                            NanoCombatController.setShieldBlocking(player, payload.flag());
                        }
                    }
                    default -> {
                    }
                }
            }
        });
    }
}
