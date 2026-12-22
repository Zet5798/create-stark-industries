package com.stark.ironman.suit;

import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.entity.HousePartySentryEntity;
import com.stark.ironman.item.SuitRemoteItem;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Coordinates House Party Protocol deployment and recall of autonomous hovering sentry suits
 * sourced from Charging Station docks linked on a {@link SuitRemoteItem}.
 */
public final class HousePartyController {
    private static final int[] DOCK_SLOTS = {
            ChargingStationBlockEntity.SLOT_HEAD,
            ChargingStationBlockEntity.SLOT_CHEST,
            ChargingStationBlockEntity.SLOT_LEGS,
            ChargingStationBlockEntity.SLOT_FEET
    };
    private static final Map<UUID, Map<UUID, ResourceKey<Level>>> ACTIVE_SENTRIES = new ConcurrentHashMap<>();

    private HousePartyController() {
    }

    public static void registerSentry(HousePartySentryEntity sentry) {
        UUID ownerId = sentry.getOwnerUuid();
        if (ownerId == null || sentry.isReturned()) {
            return;
        }
        ACTIVE_SENTRIES
                .computeIfAbsent(ownerId, ignored -> new ConcurrentHashMap<>())
                .put(sentry.getUUID(), sentry.level().dimension());
    }

    public static void unregisterSentry(HousePartySentryEntity sentry) {
        UUID ownerId = sentry.getOwnerUuid();
        if (ownerId == null) {
            return;
        }
        UUID sentryId = sentry.getUUID();
        ACTIVE_SENTRIES.computeIfPresent(ownerId, (ignored, map) -> {
            map.remove(sentryId);
            return map.isEmpty() ? null : map;
        });
    }

    public static boolean hasActiveSentries(UUID ownerId) {
        Map<UUID, ResourceKey<Level>> map = ACTIVE_SENTRIES.get(ownerId);
        return map != null && !map.isEmpty();
    }

    public static void clearTracking() {
        ACTIVE_SENTRIES.clear();
    }

    public static int deployHouseParty(Player player, ItemStack remoteStack) {
        if (!(player.level() instanceof ServerLevel pl) || !player.isAlive() || player.isSpectator()) {
            return 0;
        }
        if (!IronManConfig.isHousePartyEnabled()) {
            player.displayClientMessage(Component.translatable("message.ironman.house_party_disabled"), true);
            return 0;
        }
        LinkedHangarComponent hangar = SuitRemoteItem.getHangar(remoteStack);
        if (hangar.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.ironman.remote_not_linked"), true);
            return 0;
        }
        if (player.getCooldowns().isOnCooldown(remoteStack.getItem())) {
            return 0;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        long now = pl.getGameTime();
        if (!player.getAbilities().instabuild
                && !state.tryAcquireHousePartyAttemptCooldown(now, 40)) {
            return 0;
        }
        if (!player.getAbilities().instabuild
                && !state.canTriggerHouseParty(now, IronManConfig.getHousePartyCooldownTicks())) {
            long waitSec = Math.max(1L, state.getHousePartyCooldownRemainingSeconds(now, IronManConfig.getHousePartyCooldownTicks()));
            player.displayClientMessage(Component.translatable("message.ironman.house_party_cooldown", waitSec), true);
            return 0;
        }

        int maxSuits = IronManConfig.getHousePartyMaxSuits();
        int duration = IronManConfig.getHousePartyDurationTicks();
        int energyCost = IronManConfig.getHousePartyEnergyCost();
        MinecraftServer server = pl.getServer();
        int activeAlready = countActiveForOwner(server, player.getUUID());
        int allowedToDeploy = Math.max(0, maxSuits - activeAlready);
        if (allowedToDeploy <= 0) {
            player.displayClientMessage(Component.translatable("message.ironman.house_party_none_ready"), true);
            return 0;
        }

        int deployed = 0;
        Set<String> visited = new HashSet<>();
        for (LinkedHangarComponent.DockEntry entry : hangar.docks()) {
            if (deployed >= allowedToDeploy) {
                break;
            }
            String key = entry.dimensionId() + "@" + entry.pos().asLong();
            if (!visited.add(key)) {
                continue;
            }
            if (tryDeployOneSentry(pl, server, player, entry, energyCost, duration, activeAlready + deployed)) {
                deployed++;
            }
        }

        if (deployed > 0) {
            state.markHousePartyTriggered(now);
            player.getCooldowns().addCooldown(remoteStack.getItem(), 40);
            pl.playSound(null, player.blockPosition(), ModSounds.SUIT_POWER_UP.get(),
                    SoundSource.PLAYERS, 1.1F, 0.92F);
            pl.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 1.4D, player.getZ(),
                    42, 1.6D, 0.8D, 1.6D, 0.14D);
            if (player instanceof ServerPlayer sp) {
                JarvisVoiceController.onHousePartyDeployed(sp);
            }
            player.displayClientMessage(Component.translatable("message.ironman.house_party_deployed", deployed), true);
        } else {
            player.getCooldowns().addCooldown(remoteStack.getItem(), 20);
            player.displayClientMessage(Component.translatable("message.ironman.house_party_none_ready"), true);
        }
        return deployed;
    }

    private static boolean tryDeployOneSentry(
            ServerLevel targetLevel,
            MinecraftServer server,
            Player owner,
            LinkedHangarComponent.DockEntry entry,
            int energyCost,
            int durationTicks,
            int orbitSlot
    ) {
        ServerLevel dockLevel = server.getLevel(ResourceKey.create(Registries.DIMENSION, entry.dimensionId()));
        if (dockLevel == null) {
            return false;
        }
        BlockPos dockPos = entry.pos();
        if (!dockLevel.mayInteract(owner, dockPos)) {
            return false;
        }
        ChunkPos cp = new ChunkPos(dockPos);
        boolean wasLoaded = dockLevel.hasChunk(cp.x, cp.z);
        boolean chunkForced = false;
        try {
            if (!wasLoaded) {
                IronManMod.SUIT_CALL_TICKETS.forceChunk(dockLevel, dockPos, cp.x, cp.z, true, false);
                chunkForced = true;
                dockLevel.getChunk(cp.x, cp.z);
            }
            if (!(dockLevel.getBlockEntity(dockPos) instanceof ChargingStationBlockEntity station)
                    || !station.isAccessibleBy(owner)) {
                return false;
            }
            ItemStack chest = station.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST);
            if (!(chest.getItem() instanceof IronManArmorItem armor)
                    || armor.getSuitTier().getStage() < 2
                    || SuitEnergyHelper.getReactorTier(chest) <= 0
                    || SuitEnergyHelper.getEnergy(chest) <= 0) {
                return false;
            }
            if (!owner.getAbilities().instabuild && station.getEnergyStorage().getEnergyStored() < energyCost) {
                return false;
            }

            ItemStack[] pieces = new ItemStack[4];
            for (int i = 0; i < 4; i++) {
                ItemStack st = station.getInventory().getStackInSlot(DOCK_SLOTS[i]);
                if (!st.isEmpty() && st.getItem() instanceof IronManArmorItem) {
                    pieces[i] = st.copy();
                    station.getInventory().setStackInSlot(DOCK_SLOTS[i], ItemStack.EMPTY);
                } else {
                    pieces[i] = ItemStack.EMPTY;
                }
            }
            if (!owner.getAbilities().instabuild && energyCost > 0) {
                int remaining = energyCost;
                while (remaining > 0) {
                    int drained = station.getEnergyStorage().extractEnergy(remaining, false);
                    if (drained <= 0) {
                        break;
                    }
                    remaining -= drained;
                }
            }
            station.setChanged();

            LinkedDockComponent dockRef = entry.toLinkedDock();
            HousePartySentryEntity sentry = new HousePartySentryEntity(
                    targetLevel, owner, dockRef, pieces, durationTicks, orbitSlot
            );
            if (!targetLevel.addFreshEntity(sentry)) {
                ItemStack[] leftovers = SuitDispatchHelper.returnItemsToDock(server, dockRef, pieces, owner.getUUID());
                for (ItemStack rem : leftovers) {
                    if (!rem.isEmpty() && !owner.getInventory().add(rem.copy())) {
                        owner.drop(rem.copy(), false);
                    }
                }
                if (!owner.getAbilities().instabuild && energyCost > 0) {
                    int remaining = energyCost;
                    while (remaining > 0) {
                        int refunded = station.getEnergyStorage().receiveEnergy(remaining, false);
                        if (refunded <= 0) {
                            break;
                        }
                        remaining -= refunded;
                    }
                    station.setChanged();
                }
                return false;
            }
            return true;
        } finally {
            if (chunkForced) {
                IronManMod.SUIT_CALL_TICKETS.forceChunk(dockLevel, dockPos, cp.x, cp.z, false, false);
            }
        }
    }

    private static int countActiveForOwner(MinecraftServer server, UUID ownerId) {
        Map<UUID, ResourceKey<Level>> tracked = ACTIVE_SENTRIES.get(ownerId);
        if (tracked == null || tracked.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (Map.Entry<UUID, ResourceKey<Level>> entry : new ArrayList<>(tracked.entrySet())) {
            ServerLevel level = server.getLevel(entry.getValue());
            Entity entity = level != null ? level.getEntity(entry.getKey()) : null;
            if (entity instanceof HousePartySentryEntity sentry
                    && !sentry.isRemoved()
                    && ownerId.equals(sentry.getOwnerUuid())
                    && !sentry.isReturned()
                    && sentry.isAlive()) {
                count++;
            } else {
                pruneSentryEntry(ownerId, entry.getKey());
            }
        }
        return count;
    }

    public static int recallAllForOwner(Player owner) {
        if (!(owner.level() instanceof ServerLevel sl)) {
            return 0;
        }
        UUID ownerId = owner.getUUID();
        Map<UUID, ResourceKey<Level>> tracked = ACTIVE_SENTRIES.get(ownerId);
        if (tracked == null || tracked.isEmpty()) {
            return 0;
        }
        List<HousePartySentryEntity> sentries = new ArrayList<>();
        MinecraftServer server = sl.getServer();
        for (Map.Entry<UUID, ResourceKey<Level>> entry : new ArrayList<>(tracked.entrySet())) {
            ServerLevel level = server.getLevel(entry.getValue());
            Entity entity = level != null ? level.getEntity(entry.getKey()) : null;
            if (entity instanceof HousePartySentryEntity sentry
                    && !sentry.isRemoved()
                    && ownerId.equals(sentry.getOwnerUuid())
                    && !sentry.isReturned()) {
                sentries.add(sentry);
            } else {
                pruneSentryEntry(ownerId, entry.getKey());
            }
        }
        for (HousePartySentryEntity sentry : sentries) {
            sentry.returnAndDiscard();
        }
        if (!sentries.isEmpty()) {
            owner.displayClientMessage(Component.translatable("message.ironman.house_party_recalled", sentries.size()), true);
        }
        return sentries.size();
    }

    private static void pruneSentryEntry(UUID ownerId, UUID sentryId) {
        ACTIVE_SENTRIES.computeIfPresent(ownerId, (ignored, map) -> {
            map.remove(sentryId);
            return map.isEmpty() ? null : map;
        });
    }
}
