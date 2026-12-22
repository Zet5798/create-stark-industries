package com.stark.ironman.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

import java.util.function.BiPredicate;

/**
 * Per-direction {@link BlockCapabilityCache} helper for BlockEntities pushing FE to adjacent blocks
 * without repeating world capability or neighbor BlockEntity lookups every idle tick.
 */
public final class AdjacentEnergyCaches {
    private static final Direction[] DIRECTIONS = Direction.values();

    @SuppressWarnings("unchecked")
    private final BlockCapabilityCache<IEnergyStorage, Direction>[] caches = new BlockCapabilityCache[DIRECTIONS.length];
    private final boolean[] filterChecked = new boolean[DIRECTIONS.length];
    private final boolean[] targetAllowed = new boolean[DIRECTIONS.length];

    /**
     * Pushes up to {@code maxPerNeighbor} FE per adjacent face while energy remains in {@code source}.
     *
     * @return total FE transferred across all neighbors this call
     */
    public int pushToNeighbors(
            ServerLevel level,
            BlockPos pos,
            BlockEntity owner,
            NotifyingEnergyStorage source,
            int maxPerNeighbor,
            BiPredicate<ServerLevel, BlockPos> targetFilter
    ) {
        if (owner.isRemoved() || source.getEnergyStored() <= 0 || maxPerNeighbor <= 0) {
            return 0;
        }

        int totalSent = 0;
        for (int i = 0; i < DIRECTIONS.length; i++) {
            Direction dir = DIRECTIONS[i];
            BlockPos neighborPos = pos.relative(dir);
            BlockCapabilityCache<IEnergyStorage, Direction> cache = getOrCreateCache(level, owner, i, neighborPos, dir);
            IEnergyStorage neighbor = cache.getCapability();
            if (neighbor == null) {
                filterChecked[i] = true;
                targetAllowed[i] = false;
                continue;
            }
            if (!filterChecked[i]) {
                targetAllowed[i] = targetFilter.test(level, neighborPos);
                filterChecked[i] = true;
            }
            if (!targetAllowed[i] || !neighbor.canReceive()) {
                continue;
            }

            int offered = Math.min(maxPerNeighbor, source.getEnergyStored());
            int rawSent = neighbor.receiveEnergy(offered, false);
            int sent = Math.max(0, Math.min(offered, rawSent));
            if (sent > 0) {
                source.consumeInternal(sent);
                totalSent += sent;
                if (source.getEnergyStored() <= 0) {
                    break;
                }
            }
        }
        return totalSent;
    }

    private BlockCapabilityCache<IEnergyStorage, Direction> getOrCreateCache(
            ServerLevel level,
            BlockEntity owner,
            int index,
            BlockPos neighborPos,
            Direction dir
    ) {
        BlockCapabilityCache<IEnergyStorage, Direction> existing = caches[index];
        if (existing != null && existing.level() == level && existing.pos().equals(neighborPos)) {
            return existing;
        }
        filterChecked[index] = false;
        targetAllowed[index] = false;
        BlockCapabilityCache<IEnergyStorage, Direction> created = BlockCapabilityCache.create(
                Capabilities.EnergyStorage.BLOCK,
                level,
                neighborPos,
                dir.getOpposite(),
                () -> !owner.isRemoved(),
                () -> filterChecked[index] = false
        );
        caches[index] = created;
        return created;
    }
}
