package com.stark.ironman.event;

import com.stark.ironman.network.CombatModeSyncPayload;
import com.stark.ironman.network.HeavyStateSyncPayload;
import com.stark.ironman.network.NanoStateSyncPayload;
import com.stark.ironman.network.SuitStateSyncPayload;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.HousePartyController;
import com.stark.ironman.suit.SuitCombatController;
import com.stark.ironman.suit.SuitFlightController;
import com.stark.ironman.suit.SuitStateAttachment;
import com.stark.ironman.suit.combatmode.CombatModeAttachment;
import com.stark.ironman.suit.combatmode.CombatModeController;
import com.stark.ironman.suit.heavy.HeavyCombatController;
import com.stark.ironman.suit.heavy.HeavyStateAttachment;
import com.stark.ironman.suit.nano.NanoCombatController;
import com.stark.ironman.suit.nano.NanoStateAttachment;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Drives server-authoritative flight ticking and multiplayer synchronization of suit state.
 */
public final class IronManFlightEvents {
    private IronManFlightEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide || player.isLocalPlayer()) {
            SuitFlightController.tickPlayerFlight(player);
        } else {
            player.getData(ModAttachments.SUIT_STATE).tickWeaponTimers();
        }
        if (!player.level().isClientSide) {
            SuitCombatController.tickUnibeamCharge(player);
        } else {
            SuitStateAttachment clientState = player.getData(ModAttachments.SUIT_STATE);
            if (clientState.getUnibeamChargeTicks() > 0
                    && clientState.getUnibeamChargeTicks() < SuitStateAttachment.UNIBEAM_CHARGE_DURATION) {
                clientState.advanceUnibeamCharge();
            }
        }
        SuitCombatController.tickGroundPound(player);
        NanoCombatController.tickPlayerNanoSystems(player);
        HeavyCombatController.tickPlayerHeavySystems(player);
        CombatModeController.tickCombatMode(player);
        com.stark.ironman.suit.JarvisVoiceController.tickPlayer(player);

        if (!player.level().isClientSide && player instanceof ServerPlayer serverPlayer) {
            SuitStateAttachment state = serverPlayer.getData(ModAttachments.SUIT_STATE);
            if (state.consumeDirty() || (state.isFlightActive() && serverPlayer.tickCount % 10 == 0)) {
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                        serverPlayer,
                        SuitStateSyncPayload.fromPlayer(serverPlayer, state)
                );
            }
            NanoStateAttachment nanoState = serverPlayer.getData(ModAttachments.NANO_STATE);
            if (nanoState.consumeDirty()
                    || (NanoCombatController.hasNanotechChestplate(serverPlayer) && serverPlayer.tickCount % 20 == 0)) {
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                        serverPlayer,
                        NanoStateSyncPayload.fromEntity(serverPlayer, nanoState)
                );
            }
            HeavyStateAttachment heavyState = serverPlayer.getData(ModAttachments.HEAVY_STATE);
            if (heavyState.consumeDirty()
                    || (HeavyCombatController.hasHeavyChestplate(serverPlayer) && serverPlayer.tickCount % 20 == 0)) {
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                        serverPlayer,
                        HeavyStateSyncPayload.fromEntity(serverPlayer, heavyState)
                );
            }
            CombatModeAttachment cmState = serverPlayer.getData(ModAttachments.COMBAT_MODE);
            if (cmState.consumeDirty()) {
                CombatModeController.syncState(serverPlayer, cmState);
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer tracked && event.getEntity() instanceof ServerPlayer observer) {
            SuitStateAttachment state = tracked.getData(ModAttachments.SUIT_STATE);
            PacketDistributor.sendToPlayer(observer, SuitStateSyncPayload.fromPlayer(tracked, state));
            NanoStateAttachment nano = tracked.getData(ModAttachments.NANO_STATE);
            PacketDistributor.sendToPlayer(observer, NanoStateSyncPayload.fromEntity(tracked, nano));
            HeavyStateAttachment heavy = tracked.getData(ModAttachments.HEAVY_STATE);
            PacketDistributor.sendToPlayer(observer, HeavyStateSyncPayload.fromEntity(tracked, heavy));
            CombatModeAttachment cm = tracked.getData(ModAttachments.COMBAT_MODE);
            PacketDistributor.sendToPlayer(observer, new CombatModeSyncPayload(tracked.getId(), cm.isActive(), cm.getModeKey(), cm.getBoundSlot()));
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatModeController.restorePendingOnLogin(player);
            syncAllToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HousePartyController.recallAllForOwner(player);
            com.stark.ironman.suit.JarvisVoiceController.clearPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HousePartyController.recallAllForOwner(player);
            com.stark.ironman.suit.JarvisVoiceController.clearPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            HousePartyController.recallAllForOwner(player);
            SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
            state.setLockedTargetEntityId(-1);
            state.setGroundPounding(false);
            state.setFlightInputs(0.0F, 0.0F, false, false, false);
            NanoStateAttachment nano = player.getData(ModAttachments.NANO_STATE);
            nano.setZeroStasis(-1, 0);
            nano.setHookEntityId(-1);
            syncAllToPlayer(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            CombatModeController.retractCombatMode(player);
            SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
            state.setFlightActive(false);
            state.setAutoDescending(false);
            state.setAccelerating(false);
            state.setGroundPounding(false);
            state.setLockedTargetEntityId(-1);
            NanoStateAttachment nano = player.getData(ModAttachments.NANO_STATE);
            nano.resetOnUnequip();
            HeavyStateAttachment heavy = player.getData(ModAttachments.HEAVY_STATE);
            heavy.resetOnUnequip();
            syncAllToPlayer(player);
        }
    }

    private static void syncAllToPlayer(ServerPlayer player) {
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        PacketDistributor.sendToPlayer(player, SuitStateSyncPayload.fromPlayer(player, state));
        NanoStateAttachment nano = player.getData(ModAttachments.NANO_STATE);
        PacketDistributor.sendToPlayer(player, NanoStateSyncPayload.fromEntity(player, nano));
        HeavyStateAttachment heavy = player.getData(ModAttachments.HEAVY_STATE);
        PacketDistributor.sendToPlayer(player, HeavyStateSyncPayload.fromEntity(player, heavy));
        CombatModeAttachment cm = player.getData(ModAttachments.COMBAT_MODE);
        PacketDistributor.sendToPlayer(player, new CombatModeSyncPayload(player.getId(), cm.isActive(), cm.getModeKey(), cm.getBoundSlot()));
    }
}
