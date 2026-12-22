package com.stark.ironman.network;

import com.stark.ironman.IronManMod;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitHelper;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.JarvisVoiceController;
import com.stark.ironman.suit.SuitCombatController;
import com.stark.ironman.suit.SuitDispatchHelper;
import com.stark.ironman.suit.SuitFlightController;
import com.stark.ironman.suit.SuitStateAttachment;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client-to-server discrete suit action trigger (flight toggle, hover, speed cycle, weapons, HUD/visor).
 */
public record SuitActionPayload(int actionId) implements CustomPacketPayload {
    public static final int ACTION_TOGGLE_FLIGHT = 0;
    public static final int ACTION_TOGGLE_HOVER = 1;
    public static final int ACTION_CYCLE_SPEED = 2;
    public static final int ACTION_TOGGLE_HUD = 3;
    public static final int ACTION_TOGGLE_VISOR = 4;
    public static final int ACTION_FIRE_REPULSOR = 5;
    public static final int ACTION_ACTIVATE_UNIBEAM = 6;
    public static final int ACTION_GROUND_POUND = 7;
    public static final int ACTION_CYCLE_WEAPON = 8;
    public static final int ACTION_TOGGLE_HOSTILE_HIGHLIGHT = 9;
    public static final int ACTION_LOCK_TARGET = 10;
    public static final int ACTION_CALL_SUIT = 11;
    public static final int ACTION_TOGGLE_JARVIS = 12;
    public static final int ACTION_START_UNIBEAM_CHARGE = 13;

    public static final Type<SuitActionPayload> TYPE = new Type<>(IronManMod.id("suit_action"));

    public static final StreamCodec<ByteBuf, SuitActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SuitActionPayload::actionId,
            SuitActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SuitActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
                return;
            }
            SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
            boolean wearingAnySuit = isWearingAnySuitPiece(player);
            boolean noContainerOpen = (player.containerMenu == player.inventoryMenu);
            switch (payload.actionId()) {
                case ACTION_TOGGLE_FLIGHT -> {
                    if (noContainerOpen && state.tryAcquireSuitActionCooldown(player.tickCount, 3)) {
                        SuitFlightController.toggleFlight(player);
                    }
                }
                case ACTION_TOGGLE_HOVER -> {
                    if (!noContainerOpen || !wearingAnySuit || !state.tryAcquireSuitActionCooldown(player.tickCount, 3)) {
                        return;
                    }
                    boolean next = !state.isHoverMode();
                    state.setHoverMode(next);
                    player.displayClientMessage(
                            Component.translatable(next ? "message.ironman.hover_on" : "message.ironman.hover_off"),
                            true
                    );
                }
                case ACTION_CYCLE_SPEED -> {
                    if (!noContainerOpen || !wearingAnySuit || !state.tryAcquireSuitActionCooldown(player.tickCount, 3)) {
                        return;
                    }
                    int nextSpeed = (state.getSpeedTier() + 1) % 3;
                    state.setSpeedTier(nextSpeed);
                    String key = switch (nextSpeed) {
                        case SuitStateAttachment.SPEED_PRECISION -> "message.ironman.speed_precision";
                        case SuitStateAttachment.SPEED_SUPERSONIC -> "message.ironman.speed_supersonic";
                        default -> "message.ironman.speed_cruise";
                    };
                    player.displayClientMessage(Component.translatable(key), true);
                }
                case ACTION_TOGGLE_HUD -> {
                    if (!wearingAnySuit || !state.tryAcquireSuitActionCooldown(player.tickCount, 3)) {
                        return;
                    }
                    boolean nextHud = !state.isHudEnabled();
                    state.setHudEnabled(nextHud);
                    player.displayClientMessage(
                            Component.translatable(nextHud ? "message.ironman.hud_on" : "message.ironman.hud_off"),
                            true
                    );
                }
                case ACTION_TOGGLE_VISOR -> {
                    ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
                    if (noContainerOpen
                            && helmet.getItem() instanceof IronManArmorItem
                            && state.tryAcquireVisorToggleCooldown(player.tickCount, 4)) {
                        boolean nextOpen = !IronManArmorItem.isHelmetOpen(helmet);
                        IronManArmorItem.setHelmetOpen(helmet, nextOpen);
                        player.level().playSound(null, player.blockPosition(), ModSounds.HELMET_TOGGLE.get(),
                                player.getSoundSource(), 0.65F, nextOpen ? 1.25F : 0.9F);
                        player.displayClientMessage(
                                Component.translatable(nextOpen ? "message.ironman.visor_opened" : "message.ironman.visor_closed"),
                                true
                        );
                    }
                }
                case ACTION_FIRE_REPULSOR -> {
                    if (noContainerOpen && state.tryAcquireSuitActionCooldown(player.tickCount, 2)) {
                        SuitCombatController.fireRepulsor(player);
                    }
                }
                case ACTION_ACTIVATE_UNIBEAM, ACTION_START_UNIBEAM_CHARGE -> {
                    if (noContainerOpen && state.tryAcquireSuitActionCooldown(player.tickCount, 2)) {
                        SuitCombatController.startUnibeamCharge(player);
                    }
                }
                case ACTION_GROUND_POUND -> {
                    if (noContainerOpen && state.tryAcquireSuitActionCooldown(player.tickCount, 2)) {
                        SuitCombatController.activateGroundPound(player);
                    }
                }
                case ACTION_CYCLE_WEAPON -> {
                    if (noContainerOpen && wearingAnySuit && state.tryAcquireSuitActionCooldown(player.tickCount, 3)) {
                        SuitCombatController.cycleWeaponMode(player);
                    }
                }
                case ACTION_TOGGLE_HOSTILE_HIGHLIGHT -> {
                    if (wearingAnySuit && state.tryAcquireSuitActionCooldown(player.tickCount, 3)) {
                        state.setHostileHighlightEnabled(!state.isHostileHighlightEnabled());
                    }
                }
                case ACTION_LOCK_TARGET -> {
                    if (noContainerOpen && wearingAnySuit && state.tryAcquireSuitActionCooldown(player.tickCount, 3)) {
                        SuitCombatController.toggleTargetLock(player);
                    }
                }
                case ACTION_CALL_SUIT -> {
                    if (noContainerOpen && state.tryAcquireCallSuitCooldown(player.tickCount, 10)) {
                        SuitDispatchHelper.handleCallKeybind(player);
                    }
                }
                case ACTION_TOGGLE_JARVIS -> {
                    if (state.tryAcquireSuitActionCooldown(player.tickCount, 3)) {
                        JarvisVoiceController.toggleJarvis(player);
                    }
                }
                default -> {
                }
            }
            if (state.consumeDirty()) {
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, SuitStateSyncPayload.fromPlayer(player, state));
            }
        });
    }

    private static boolean isWearingAnySuitPiece(ServerPlayer player) {
        return IronManSuitHelper.getPieceTier(player, EquipmentSlot.HEAD).isPresent()
                || IronManSuitHelper.getPieceTier(player, EquipmentSlot.CHEST).isPresent()
                || IronManSuitHelper.getPieceTier(player, EquipmentSlot.LEGS).isPresent()
                || IronManSuitHelper.getPieceTier(player, EquipmentSlot.FEET).isPresent();
    }
}
