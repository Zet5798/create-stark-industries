package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.combatmode.CombatModeController;
import com.stark.ironman.suit.combatmode.ManifestedForm;
import com.stark.ironman.suit.heavy.HeavyCombatController;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server payload executing active War Machine or Hulkbuster weapons, toggling the
 * Shoulder Auto-Turret, or triggering Hulkbuster empty-hand Jackhammer Piston punches.
 */
public record HeavyActionPayload(int actionId, boolean flag) implements CustomPacketPayload {
    public static final int ACTION_USE_ACTIVE = 0;
    public static final int ACTION_TOGGLE_AUTO_TURRET = 1;
    public static final int ACTION_JACKHAMMER_PUNCH = 2;

    public static final Type<HeavyActionPayload> TYPE = new Type<>(IronManMod.id("heavy_action"));

    public static final StreamCodec<ByteBuf, HeavyActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HeavyActionPayload::actionId,
            ByteBufCodecs.BOOL, HeavyActionPayload::flag,
            HeavyActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(HeavyActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player
                    && player.isAlive()
                    && !player.isSpectator()
                    && player.containerMenu == player.inventoryMenu) {
                var heavyState = player.getData(ModAttachments.HEAVY_STATE);
                switch (payload.actionId()) {
                    case ACTION_USE_ACTIVE -> {
                        if (heavyState.tryAcquireActionCooldown(player.tickCount, 4)) {
                            HeavyCombatController.handleUseActive(player, payload.flag());
                        }
                    }
                    case ACTION_TOGGLE_AUTO_TURRET -> {
                        if (heavyState.tryAcquireTurretToggleCooldown(player.tickCount, 4)) {
                            HeavyCombatController.toggleAutoTurret(player);
                        }
                    }
                    case ACTION_JACKHAMMER_PUNCH -> {
                        ItemStack main = player.getItemInHand(InteractionHand.MAIN_HAND);
                        if ((main.isEmpty() || CombatModeController.isHoldingForm(player, ManifestedForm.HB_JACKHAMMER_FIST))
                                && heavyState.tryAcquireActionCooldown(player.tickCount, 3)) {
                            HeavyCombatController.performJackhammerPunch(player, false);
                        }
                    }
                    default -> {
                    }
                }
            }
        });
    }
}
