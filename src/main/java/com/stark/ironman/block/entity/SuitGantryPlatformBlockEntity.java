package com.stark.ironman.block.entity;

import com.stark.ironman.block.SuitGantryPlatformBlock;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.NotifyingEnergyStorage;
import com.stark.ironman.event.IronManArmorEvents;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModBlockEntities;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.JarvisVoiceController;
import com.stark.ironman.suit.SuitDispatchHelper;
import com.stark.ironman.suit.SuitStateAttachment;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Walk-in robotic suit-up gantry platform with a self-contained 4-slot armor buffer
 * and optional deterministic linking to directly adjacent {@link ChargingStationBlockEntity} bays.
 *
 * <p>Armor pieces stay exclusively inside their source slot until the exact server tick each stage
 * completes, guaranteeing zero-loss and zero-dupe transitions even on abort or Curse of Binding.
 */
public class SuitGantryPlatformBlockEntity extends BlockEntity {
    public static final int SLOT_HEAD = 0;
    public static final int SLOT_CHEST = 1;
    public static final int SLOT_LEGS = 2;
    public static final int SLOT_FEET = 3;
    public static final int SLOT_COUNT = 4;

    public static final int MAX_ENERGY = 250_000;
    public static final double ABORT_HORIZONTAL_DIST_SQ = 1.35D * 1.35D;
    public static final double PAD_SURFACE_Y = 0.1875D;

    public static final int BASE_LOCKING_TICKS = 10;
    public static final int BASE_FEET_TICKS = 18;
    public static final int BASE_LEGS_TICKS = 18;
    public static final int BASE_CHEST_TICKS = 20;
    public static final int BASE_HEAD_TICKS = 18;
    public static final int BASE_RETRACTING_TICKS = 14;

    private static final EquipmentSlot[] EQUIP_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final Phase[] EQUIP_ORDER = {Phase.FEET, Phase.LEGS, Phase.CHEST, Phase.HEAD};
    private static final Phase[] STRIP_ORDER = {Phase.HEAD, Phase.CHEST, Phase.LEGS, Phase.FEET};

    public enum Phase {
        IDLE(0, -1, 0),
        LOCKING(1, -1, BASE_LOCKING_TICKS),
        FEET(2, SLOT_FEET, BASE_FEET_TICKS),
        LEGS(3, SLOT_LEGS, BASE_LEGS_TICKS),
        CHEST(4, SLOT_CHEST, BASE_CHEST_TICKS),
        HEAD(5, SLOT_HEAD, BASE_HEAD_TICKS),
        RETRACTING(6, -1, BASE_RETRACTING_TICKS);

        private final int id;
        private final int slotIndex;
        private final int baseDuration;

        Phase(int id, int slotIndex, int baseDuration) {
            this.id = id;
            this.slotIndex = slotIndex;
            this.baseDuration = baseDuration;
        }

        public int getId() {
            return id;
        }

        public int getSlotIndex() {
            return slotIndex;
        }

        public int getBaseDuration() {
            return baseDuration;
        }

        public boolean isArmorStage() {
            return slotIndex >= 0;
        }

        public static Phase fromId(int id) {
            for (Phase p : values()) {
                if (p.id == id) {
                    return p;
                }
            }
            return IDLE;
        }
    }

    private final NotifyingEnergyStorage energyStorage = new NotifyingEnergyStorage(
            MAX_ENERGY, 10_000, 10_000, this::setChanged
    );

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            if (StationBlockEntityHelper.isDroppingInventory()) {
                return;
            }
            setChanged();
            StationBlockEntityHelper.syncToClient(SuitGantryPlatformBlockEntity.this);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot >= SLOT_HEAD && slot <= SLOT_FEET && isArmorForSlot(stack, EQUIP_SLOTS[slot]);
        }
    };

    @Nullable
    private UUID ownerUuid;
    private Phase phase = Phase.IDLE;
    private boolean stripMode = false;
    private boolean backupSlowMode = false;
    private boolean autoTriggerEnabled = true;
    private boolean lastRedstonePowered = false;
    private boolean equippedAnyThisSequence = false;
    private @Nullable IronManSuitTier lastCompletedTier;
    private int phaseTicks = 0;
    // A swap can leave the old suit in the source. Never auto-equip it on the same visit.
    private boolean waitingForPadExit;
    private int activePlayerId = -1;
    private @Nullable UUID activePlayerUuid;
    private @Nullable WeakReference<Player> activePlayerRef;
    /** Currently active adjacent ChargingStation direction for the running sequence (null = own buffer). */
    private @Nullable Direction activeSourceDir;
    /** Player-selected preferred adjacent ChargingStation direction (when gantry buffer is empty). */
    private @Nullable Direction preferredLinkedDir;
    /** Remembers which adjacent station last supplied a suit so sneaking back returns it there. */
    private @Nullable Direction lastSourceDir;
    private int lastSyncedEnergy = -1;
    private int powerWarningCooldown = 0;

    public SuitGantryPlatformBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.SUIT_GANTRY_PLATFORM.get(), pos, blockState);
    }

    public IEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public @Nullable UUID getOwnerUuid() {
        return ownerUuid;
    }

    public void setOwnerUuid(@Nullable UUID ownerUuid) {
        if (!Objects.equals(this.ownerUuid, ownerUuid)) {
            this.ownerUuid = ownerUuid;
            setChanged();
        }
    }

    public boolean isAccessibleBy(Player player) {
        return this.ownerUuid == null || this.ownerUuid.equals(player.getUUID());
    }

    public boolean isAccessibleBy(@Nullable UUID playerUuid) {
        return this.ownerUuid == null || (playerUuid != null && this.ownerUuid.equals(playerUuid));
    }

    public Phase getPhase() {
        return phase;
    }

    public boolean isStripMode() {
        return stripMode;
    }

    public boolean isBackupSlowMode() {
        return backupSlowMode;
    }

    public boolean isAutoTriggerEnabled() {
        return autoTriggerEnabled;
    }

    public int getPhaseTicks() {
        return phaseTicks;
    }

    public boolean isWaitingForPadExit() {
        return waitingForPadExit;
    }

    public int getActivePlayerId() {
        return activePlayerId;
    }

    public @Nullable Direction getActiveSourceDir() {
        return activeSourceDir;
    }

    public @Nullable Direction getPreferredLinkedDir() {
        return preferredLinkedDir;
    }

    public @Nullable Direction getLastSourceDir() {
        return lastSourceDir;
    }

    public int getCurrentStageDuration() {
        int base = phase.getBaseDuration();
        if (base <= 0) {
            return 1;
        }
        return backupSlowMode ? base * 2 : base;
    }

    public int countStoredPieces() {
        return countArmorSlots(inventory);
    }

    private static int countArmorSlots(ItemStackHandler inventory) {
        int count = 0;
        for (int i = SLOT_HEAD; i <= SLOT_FEET; i++) {
            if (!inventory.getStackInSlot(i).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public boolean hasStoredPieces() {
        return countStoredPieces() > 0;
    }

    public boolean toggleAutoTrigger() {
        this.autoTriggerEnabled = !this.autoTriggerEnabled;
        setChanged();
        StationBlockEntityHelper.syncToClient(this);
        return this.autoTriggerEnabled;
    }

    public void setAutoTriggerEnabled(boolean enabled) {
        if (this.autoTriggerEnabled != enabled) {
            this.autoTriggerEnabled = enabled;
            setChanged();
            StationBlockEntityHelper.syncToClient(this);
        }
    }

    public static boolean isArmorForSlot(ItemStack stack, EquipmentSlot slot) {
        return !stack.isEmpty() && stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot;
    }

    public static int slotIndexForArmor(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ArmorItem armor)) {
            return -1;
        }
        return switch (armor.getEquipmentSlot()) {
            case HEAD -> SLOT_HEAD;
            case CHEST -> SLOT_CHEST;
            case LEGS -> SLOT_LEGS;
            case FEET -> SLOT_FEET;
            default -> -1;
        };
    }

    /**
     * Deterministic search order for directly adjacent {@link ChargingStationBlockEntity} bays:
     * behind, below, right, left, front (relative to gantry facing).
     */
    public Direction[] getAdjacentSearchOrder() {
        Direction facing = getBlockState().hasProperty(SuitGantryPlatformBlock.FACING)
                ? getBlockState().getValue(SuitGantryPlatformBlock.FACING)
                : Direction.NORTH;
        return new Direction[]{
                facing.getOpposite(),
                Direction.DOWN,
                facing.getClockWise(),
                facing.getCounterClockWise(),
                facing
        };
    }

    private @Nullable ChargingStationBlockEntity getAdjacentStation(Level lvl, Direction dir, @Nullable UUID playerUuid) {
        BlockPos target = worldPosition.relative(dir);
        if (!lvl.isLoaded(target)) {
            return null;
        }
        if (lvl.getBlockEntity(target) instanceof ChargingStationBlockEntity station
                && station.isAccessibleBy(playerUuid)) {
            return station;
        }
        return null;
    }

    public record SupplyPreview(@Nullable Direction bay, int pieces) {
    }

    /**
     * Public displays have no player context. Use the same selection as the pad owner,
     * or only public stations for an unclaimed pad. Never expose stacks or player data.
     */
    public SupplyPreview previewSupply() {
        int local = countStoredPieces();
        if (local > 0 || level == null) {
            return new SupplyPreview(null, local);
        }
        Direction bay = findEffectiveEquipAdjacentDir(level, ownerUuid);
        ChargingStationBlockEntity station = bay == null ? null : getAdjacentStation(level, bay, ownerUuid);
        return station == null ? new SupplyPreview(null, 0)
                : new SupplyPreview(bay, countArmorSlots(station.getInventory()));
    }

    private @Nullable Direction findEffectiveEquipAdjacentDir(Level lvl, @Nullable UUID playerUuid) {
        if (hasStoredPieces()) {
            return null;
        }
        if (preferredLinkedDir != null) {
            ChargingStationBlockEntity preferred = getAdjacentStation(lvl, preferredLinkedDir, playerUuid);
            if (preferred != null && countArmorSlots(preferred.getInventory()) > 0) {
                return preferredLinkedDir;
            }
        }
        for (Direction dir : getAdjacentSearchOrder()) {
            ChargingStationBlockEntity station = getAdjacentStation(lvl, dir, playerUuid);
            if (station != null && countArmorSlots(station.getInventory()) > 0) {
                return dir;
            }
        }
        return null;
    }

    private List<Direction> getAccessibleAdjacentStationDirs(Level lvl, @Nullable UUID playerUuid) {
        List<Direction> dirs = new ArrayList<>();
        for (Direction dir : getAdjacentSearchOrder()) {
            if (getAdjacentStation(lvl, dir, playerUuid) != null) {
                dirs.add(dir);
            }
        }
        return dirs;
    }

    /**
     * Cycles the player's selected adjacent {@link ChargingStationBlockEntity} bay when multiple
     * bays border this gantry and its own buffer is empty.
     */
    public @Nullable Direction cyclePreferredAdjacentStation(Player player) {
        if (level == null || level.isClientSide || !isAccessibleBy(player)) {
            return null;
        }
        List<Direction> dirs = getAccessibleAdjacentStationDirs(level, player.getUUID());
        if (dirs.size() < 2) {
            preferredLinkedDir = dirs.isEmpty() ? null : dirs.get(0);
            setChanged();
            StationBlockEntityHelper.syncToClient(this);
            return preferredLinkedDir;
        }
        int idx = preferredLinkedDir != null ? dirs.indexOf(preferredLinkedDir) : -1;
        preferredLinkedDir = dirs.get((idx + 1) % dirs.size());
        setChanged();
        StationBlockEntityHelper.syncToClient(this);
        return preferredLinkedDir;
    }

    /**
     * Returns the display armor stack for a given slot (either own buffer or live adjacent linked bay).
     */
    public ItemStack getDisplayStackForSlot(int slot) {
        if (slot < SLOT_HEAD || slot > SLOT_FEET) {
            return ItemStack.EMPTY;
        }
        ItemStack own = inventory.getStackInSlot(slot);
        if (!own.isEmpty()) {
            return own;
        }
        if (level == null) {
            return ItemStack.EMPTY;
        }
        Direction dir = phase != Phase.IDLE ? activeSourceDir : resolveClientPreviewDir();
        if (dir != null) {
            ChargingStationBlockEntity station = getAdjacentStation(level, dir, ownerUuid);
            if (station != null) {
                return station.getInventory().getStackInSlot(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    public @Nullable Direction resolveClientPreviewDir() {
        if (level == null || hasStoredPieces()) {
            return null;
        }
        return findEffectiveEquipAdjacentDir(level, ownerUuid);
    }

    public @Nullable Component getStationSuitLabel(Direction dir) {
        if (level == null) {
            return null;
        }
        ChargingStationBlockEntity station = getAdjacentStation(level, dir, ownerUuid);
        if (station == null) {
            return null;
        }
        ItemStack chest = station.getInventory().getStackInSlot(SLOT_CHEST);
        if (chest.getItem() instanceof IronManArmorItem armor) {
            return armor.getSuitTier().getDisplayName();
        }
        for (int i = SLOT_HEAD; i <= SLOT_FEET; i++) {
            ItemStack s = station.getInventory().getStackInSlot(i);
            if (s.getItem() instanceof IronManArmorItem armor) {
                return armor.getSuitTier().getDisplayName();
            }
            if (!s.isEmpty()) {
                return s.getHoverName();
            }
        }
        return Component.translatable("message.ironman.gantry.empty_bay");
    }

    /**
     * Attempts to insert a held armor piece directly into the gantry buffer.
     */
    public boolean tryInsertArmor(Player player, ItemStack stack) {
        if (level == null || level.isClientSide || phase != Phase.IDLE || !isAccessibleBy(player)) {
            return false;
        }
        int slot = slotIndexForArmor(stack);
        if (slot < 0 || !inventory.getStackInSlot(slot).isEmpty()) {
            return false;
        }
        ItemStack single = stack.copyWithCount(1);
        inventory.setStackInSlot(slot, single);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        lastSourceDir = null;
        setChanged();
        StationBlockEntityHelper.syncToClient(this);
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        return true;
    }

    /**
     * Extracts one armor piece from the gantry buffer (top-down: head -> chest -> legs -> feet).
     */
    public ItemStack tryExtractOneArmor(Player player) {
        if (level == null || level.isClientSide || phase != Phase.IDLE || !isAccessibleBy(player)) {
            return ItemStack.EMPTY;
        }
        for (int slot = SLOT_HEAD; slot <= SLOT_FEET; slot++) {
            ItemStack stored = inventory.getStackInSlot(slot);
            if (!stored.isEmpty()) {
                ItemStack out = stored.copy();
                inventory.setStackInSlot(slot, ItemStack.EMPTY);
                if (!player.getInventory().add(out.copy())) {
                    player.drop(out.copy(), false);
                }
                setChanged();
                StationBlockEntityHelper.syncToClient(this);
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
                return out;
            }
        }
        return ItemStack.EMPTY;
    }

    public void onRedstoneSignalChanged(boolean powered) {
        boolean risingEdge = powered && !lastRedstonePowered;
        lastRedstonePowered = powered;
        setChanged();
        if (risingEdge && level instanceof ServerLevel sl && phase == Phase.IDLE) {
            // A new pulse is an explicit request, even during the same visit.
            tryTriggerForStandingPlayer(sl, true);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SuitGantryPlatformBlockEntity gantry) {
        if (level instanceof ServerLevel sl) {
            gantry.tickServer(sl, pos, state);
        }
    }

    protected void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
        if (powerWarningCooldown > 0) {
            powerWarningCooldown--;
        }

        if (phase != Phase.IDLE) {
            tickActiveSequence(level, pos, state);
        }

        // A player can step off and return while the arms retract. Only IDLE can start a visit.
        boolean checkExit = waitingForPadExit && (phase == Phase.RETRACTING || phase == Phase.IDLE);
        if ((checkExit || (phase == Phase.IDLE && autoTriggerEnabled)) && level.getGameTime() % 2L == 0L) {
            tryTriggerForStandingPlayer(level, false);
        }

        lastSyncedEnergy = StationBlockEntityHelper.syncEnergyIfNeeded(
                this, energyStorage.getEnergyStored(), energyStorage.getMaxEnergyStored(),
                lastSyncedEnergy, level.getGameTime()
        );
    }

    private AABB getPadTriggerBox() {
        return new AABB(
                worldPosition.getX() + 0.15D,
                worldPosition.getY() + 0.15D,
                worldPosition.getZ() + 0.15D,
                worldPosition.getX() + 0.85D,
                worldPosition.getY() + 0.90D,
                worldPosition.getZ() + 0.85D
        );
    }

    private void tryTriggerForStandingPlayer(ServerLevel level, boolean redstonePulse) {
        List<Player> players = level.getEntitiesOfClass(Player.class, getPadTriggerBox(),
                p -> p.isAlive() && !p.isSpectator() && isAccessibleBy(p));
        if (players.isEmpty()) {
            if (waitingForPadExit) {
                waitingForPadExit = false;
                setChanged();
            }
            return;
        }
        if (phase != Phase.IDLE || (!redstonePulse && (waitingForPadExit || !autoTriggerEnabled))) {
            return;
        }
        for (Player player : players) {
            if (tryStartSequence(level, player, player.isShiftKeyDown())) {
                return;
            }
        }
    }

    public boolean tryStartSequence(ServerLevel level, Player player, boolean strip) {
        if (phase != Phase.IDLE || !player.isAlive() || player.isSpectator() || !isAccessibleBy(player)) {
            return false;
        }

        Direction sourceDir = null;
        if (strip) {
            sourceDir = resolveStripTargetDir(level, player);
            if (!hasAnyStrippablePiece(level, player, sourceDir)) {
                return false;
            }
        } else {
            sourceDir = findEffectiveEquipAdjacentDir(level, player.getUUID());
            if (!hasAnyEquippablePiece(level, player, sourceDir)) {
                return false;
            }
        }

        int energyCost = IronManConfig.getGantryEnergyCost();
        boolean slowBackup = false;
        if (!player.getAbilities().instabuild && energyCost > 0) {
            if (energyStorage.getEnergyStored() >= energyCost) {
                energyStorage.consumeInternal(energyCost);
            } else if (IronManConfig.allowGantryBackupUnpowered()) {
                slowBackup = true;
            } else {
                if (powerWarningCooldown == 0) {
                    player.displayClientMessage(
                            Component.translatable("message.ironman.gantry.low_power", energyCost),
                            true
                    );
                    powerWarningCooldown = 40;
                }
                return false;
            }
        }

        this.waitingForPadExit = true;
        this.stripMode = strip;
        this.backupSlowMode = slowBackup;
        this.activeSourceDir = sourceDir;
        this.activePlayerId = player.getId();
        this.activePlayerUuid = player.getUUID();
        this.activePlayerRef = new WeakReference<>(player);
        this.equippedAnyThisSequence = false;
        this.lastCompletedTier = null;
        this.phase = Phase.LOCKING;
        this.phaseTicks = 0;

        if (IronManConfig.isGantryAutoCenter()) {
            double cx = worldPosition.getX() + 0.5D;
            double cy = worldPosition.getY() + PAD_SURFACE_Y;
            double cz = worldPosition.getZ() + 0.5D;
            double dx = player.getX() - cx;
            double dz = player.getZ() - cz;
            if (dx * dx + dz * dz > 0.04D) {
                player.teleportTo(cx, cy, cz);
            }
        }

        level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.75F,
                slowBackup ? 0.75F : 1.05F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                worldPosition.getX() + 0.5D, worldPosition.getY() + 0.35D, worldPosition.getZ() + 0.5D,
                10, 0.35D, 0.12D, 0.35D, 0.04D);

        setActiveState(level, true);
        setChanged();
        StationBlockEntityHelper.syncToClient(this);
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        return true;
    }

    private @Nullable Direction resolveStripTargetDir(ServerLevel level, Player player) {
        if (!hasStoredPieces() && lastSourceDir != null) {
            ChargingStationBlockEntity lastStation = getAdjacentStation(level, lastSourceDir, player.getUUID());
            if (lastStation != null && canReceiveAnyWornIronMan(player, lastStation.getInventory())) {
                return lastSourceDir;
            }
        }
        return null;
    }

    private boolean canReceiveAnyWornIronMan(Player player, ItemStackHandler targetInv) {
        for (int i = SLOT_HEAD; i <= SLOT_FEET; i++) {
            ItemStack worn = player.getItemBySlot(EQUIP_SLOTS[i]);
            if (!worn.isEmpty()
                    && worn.getItem() instanceof IronManArmorItem
                    && SuitDispatchHelper.canSwapArmorSlot(player, worn)
                    && targetInv.getStackInSlot(i).isEmpty()
                    && targetInv.isItemValid(i, worn)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasAnyStrippablePiece(ServerLevel level, Player player, @Nullable Direction preferredTargetDir) {
        if (preferredTargetDir != null) {
            ChargingStationBlockEntity st = getAdjacentStation(level, preferredTargetDir, player.getUUID());
            if (st != null && canReceiveAnyWornIronMan(player, st.getInventory())) {
                return true;
            }
        }
        if (canReceiveAnyWornIronMan(player, inventory)) {
            return true;
        }
        for (Direction dir : getAdjacentSearchOrder()) {
            ChargingStationBlockEntity st = getAdjacentStation(level, dir, player.getUUID());
            if (st != null && canReceiveAnyWornIronMan(player, st.getInventory())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasAnyEquippablePiece(ServerLevel level, Player player, @Nullable Direction sourceDir) {
        ItemStackHandler sourceInv = resolveEquipInventory(level, sourceDir, player.getUUID());
        if (sourceInv == null) {
            return false;
        }
        for (int i = SLOT_HEAD; i <= SLOT_FEET; i++) {
            ItemStack incoming = sourceInv.getStackInSlot(i);
            if (!incoming.isEmpty() && isArmorForSlot(incoming, EQUIP_SLOTS[i])
                    && SuitDispatchHelper.canSwapArmorSlot(player, player.getItemBySlot(EQUIP_SLOTS[i]))) {
                return true;
            }
        }
        return false;
    }

    private @Nullable ItemStackHandler resolveEquipInventory(
            ServerLevel level,
            @Nullable Direction sourceDir,
            @Nullable UUID playerUuid
    ) {
        if (sourceDir == null) {
            return inventory;
        }
        ChargingStationBlockEntity station = getAdjacentStation(level, sourceDir, playerUuid);
        return station != null ? station.getInventory() : null;
    }

    private void tickActiveSequence(ServerLevel level, BlockPos pos, BlockState state) {
        phaseTicks++;

        if (phase != Phase.RETRACTING) {
            Player player = findActiveValidPlayer(level);
            if (player == null) {
                beginRetract(level, true);
                return;
            }
            if (phaseTicks >= getCurrentStageDuration()) {
                if (phase == Phase.LOCKING) {
                    Phase next = findNextApplicableStage(level, player, -1);
                    if (next == null) {
                        beginRetract(level, true);
                    } else {
                        enterPhase(level, next);
                    }
                } else if (phase.isArmorStage()) {
                    executeArmorStage(level, player, phase);
                    int currentOrderIdx = findOrderIndex(phase);
                    Phase next = findNextApplicableStage(level, player, currentOrderIdx);
                    if (next == null) {
                        finishSequenceIntoRetract(level, player);
                    } else {
                        enterPhase(level, next);
                    }
                }
            }
        } else if (phaseTicks >= getCurrentStageDuration()) {
            finishRetract(level);
        }
    }

    private @Nullable Player findActiveValidPlayer(ServerLevel level) {
        if (activePlayerUuid == null) {
            return null;
        }
        Player player = activePlayerRef != null ? activePlayerRef.get() : null;
        if (player == null || !player.getUUID().equals(activePlayerUuid) || player.isRemoved()) {
            player = level.getPlayerByUUID(activePlayerUuid);
            activePlayerRef = player != null ? new WeakReference<>(player) : null;
        }
        if (player == null || player.isRemoved() || !player.isAlive() || player.isSpectator() || player.level() != level) {
            return null;
        }
        double dx = player.getX() - (worldPosition.getX() + 0.5D);
        double dz = player.getZ() - (worldPosition.getZ() + 0.5D);
        double dy = player.getY() - worldPosition.getY();
        if (dx * dx + dz * dz > ABORT_HORIZONTAL_DIST_SQ || dy < -0.5D || dy > 2.5D) {
            return null;
        }
        return player;
    }

    private Phase[] getOrder() {
        return stripMode ? STRIP_ORDER : EQUIP_ORDER;
    }

    private int findOrderIndex(Phase target) {
        Phase[] order = getOrder();
        for (int i = 0; i < order.length; i++) {
            if (order[i] == target) {
                return i;
            }
        }
        return -1;
    }

    private @Nullable Phase findNextApplicableStage(ServerLevel level, Player player, int afterOrderIdx) {
        Phase[] order = getOrder();
        for (int i = afterOrderIdx + 1; i < order.length; i++) {
            Phase candidate = order[i];
            if (isStageApplicable(level, player, candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private boolean isStageApplicable(ServerLevel level, Player player, Phase stage) {
        int slot = stage.getSlotIndex();
        if (slot < 0) {
            return false;
        }
        EquipmentSlot eqSlot = EQUIP_SLOTS[slot];
        ItemStack worn = player.getItemBySlot(eqSlot);
        if (stripMode) {
            return !worn.isEmpty()
                    && worn.getItem() instanceof IronManArmorItem
                    && SuitDispatchHelper.canSwapArmorSlot(player, worn)
                    && findStripTargetInventory(level, player, slot, worn) != null;
        }
        ItemStackHandler sourceInv = resolveEquipInventory(level, activeSourceDir, player.getUUID());
        if (sourceInv == null) {
            return false;
        }
        ItemStack incoming = sourceInv.getStackInSlot(slot);
        return !incoming.isEmpty()
                && isArmorForSlot(incoming, eqSlot)
                && SuitDispatchHelper.canSwapArmorSlot(player, worn);
    }

    private @Nullable ItemStackHandler findStripTargetInventory(
            ServerLevel level,
            Player player,
            int slot,
            ItemStack worn
    ) {
        if (activeSourceDir != null) {
            ChargingStationBlockEntity st = getAdjacentStation(level, activeSourceDir, player.getUUID());
            if (st != null && st.getInventory().getStackInSlot(slot).isEmpty()
                    && st.getInventory().isItemValid(slot, worn)) {
                return st.getInventory();
            }
        }
        if (inventory.getStackInSlot(slot).isEmpty() && inventory.isItemValid(slot, worn)) {
            return inventory;
        }
        for (Direction dir : getAdjacentSearchOrder()) {
            ChargingStationBlockEntity st = getAdjacentStation(level, dir, player.getUUID());
            if (st != null && st.getInventory().getStackInSlot(slot).isEmpty()
                    && st.getInventory().isItemValid(slot, worn)) {
                return st.getInventory();
            }
        }
        return null;
    }

    private void executeArmorStage(ServerLevel level, Player player, Phase stage) {
        int slot = stage.getSlotIndex();
        if (slot < 0) {
            return;
        }
        EquipmentSlot eqSlot = EQUIP_SLOTS[slot];
        ItemStack worn = player.getItemBySlot(eqSlot);

        if (stripMode) {
            if (worn.isEmpty() || !(worn.getItem() instanceof IronManArmorItem)
                    || !SuitDispatchHelper.canSwapArmorSlot(player, worn)) {
                return;
            }
            ItemStackHandler targetInv = findStripTargetInventory(level, player, slot, worn);
            if (targetInv == null) {
                return;
            }
            targetInv.setStackInSlot(slot, worn.copy());
            player.setItemSlot(eqSlot, ItemStack.EMPTY);
            if (eqSlot == EquipmentSlot.CHEST) {
                IronManArmorEvents.syncHulkbusterScaleModifiers(player);
            }
            player.inventoryMenu.broadcastChanges();
            playStageFx(level, slot, true);
        } else {
            ItemStackHandler sourceInv = resolveEquipInventory(level, activeSourceDir, player.getUUID());
            if (sourceInv == null) {
                return;
            }
            ItemStack incoming = sourceInv.getStackInSlot(slot);
            if (incoming.isEmpty() || !isArmorForSlot(incoming, eqSlot)
                    || !SuitDispatchHelper.canSwapArmorSlot(player, worn)) {
                return;
            }
            ItemStack incomingCopy = incoming.copy();
            ItemStack displaced = worn.copy();

            sourceInv.setStackInSlot(slot, ItemStack.EMPTY);
            player.setItemSlot(eqSlot, incomingCopy);

            if (!displaced.isEmpty()) {
                if (sourceInv.getStackInSlot(slot).isEmpty() && sourceInv.isItemValid(slot, displaced)) {
                    sourceInv.setStackInSlot(slot, displaced);
                } else if (!player.getInventory().add(displaced)) {
                    player.drop(displaced, false);
                }
            }

            if (eqSlot == EquipmentSlot.CHEST) {
                IronManArmorEvents.syncHulkbusterScaleModifiers(player);
            }
            player.inventoryMenu.broadcastChanges();
            equippedAnyThisSequence = true;
            if (incomingCopy.getItem() instanceof IronManArmorItem armor) {
                lastCompletedTier = armor.getSuitTier();
            }
            lastSourceDir = activeSourceDir;
            playStageFx(level, slot, false);
        }
        setChanged();
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    private void playStageFx(ServerLevel level, int slot, boolean stripping) {
        double cx = worldPosition.getX() + 0.5D;
        double cz = worldPosition.getZ() + 0.5D;
        double py = worldPosition.getY() + switch (slot) {
            case SLOT_FEET -> 0.35D;
            case SLOT_LEGS -> 0.85D;
            case SLOT_CHEST -> 1.30D;
            default -> 1.75D;
        };
        float pitch = stripping ? 0.85F : 1.05F + (SLOT_FEET - slot) * 0.08F;
        level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.BLOCKS, 0.85F, pitch);
        level.playSound(null, worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.5F,
                stripping ? 0.9F : 1.25F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, py, cz, 14, 0.32D, 0.16D, 0.32D, 0.06D);
    }

    private void enterPhase(ServerLevel level, Phase next) {
        this.phase = next;
        this.phaseTicks = 0;
        setChanged();
        StationBlockEntityHelper.syncToClient(this);
    }

    private void finishSequenceIntoRetract(ServerLevel level, Player player) {
        if (!stripMode && equippedAnyThisSequence) {
            player.getData(ModAttachments.SUIT_STATE)
                    .triggerSuitDeploy(SuitStateAttachment.SUIT_DEPLOY_DURATION);
            level.playSound(null, worldPosition, ModSounds.SUIT_POWER_UP.get(), SoundSource.BLOCKS, 0.9F, 1.15F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    worldPosition.getX() + 0.5D, worldPosition.getY() + 1.15D, worldPosition.getZ() + 0.5D,
                    28, 0.45D, 0.65D, 0.45D, 0.10D);
            if (player instanceof ServerPlayer sp && lastCompletedTier != null) {
                JarvisVoiceController.triggerImmediateTierBoot(sp, lastCompletedTier);
            }
        }
        beginRetract(level, false);
    }

    private void beginRetract(ServerLevel level, boolean aborted) {
        this.phase = Phase.RETRACTING;
        this.phaseTicks = 0;
        if (aborted) {
            level.playSound(null, worldPosition, SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.65F, 0.72F);
        }
        setChanged();
        StationBlockEntityHelper.syncToClient(this);
    }

    private void finishRetract(ServerLevel level) {
        this.phase = Phase.IDLE;
        this.phaseTicks = 0;
        this.activePlayerId = -1;
        this.activePlayerUuid = null;
        this.activePlayerRef = null;
        this.activeSourceDir = null;
        this.equippedAnyThisSequence = false;
        this.lastCompletedTier = null;
        this.backupSlowMode = false;
        setActiveState(level, false);
        setChanged();
        StationBlockEntityHelper.syncToClient(this);
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    private void setActiveState(ServerLevel level, boolean active) {
        BlockState state = getBlockState();
        if (state.hasProperty(SuitGantryPlatformBlock.ACTIVE)
                && state.getValue(SuitGantryPlatformBlock.ACTIVE) != active) {
            level.setBlock(worldPosition, state.setValue(SuitGantryPlatformBlock.ACTIVE, active), 3);
        }
    }

    public int getAnalogOutput() {
        if (phase != Phase.IDLE) {
            return 15;
        }
        return countStoredPieces();
    }

    public void dropInventory(Level level, BlockPos pos) {
        StationBlockEntityHelper.dropInventory(inventory, level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putInt("Energy", energyStorage.getEnergyStored());
        if (ownerUuid != null) {
            tag.putUUID("Owner", ownerUuid);
        }
        tag.putInt("Phase", phase.getId());
        tag.putBoolean("StripMode", stripMode);
        tag.putBoolean("BackupSlowMode", backupSlowMode);
        tag.putBoolean("AutoTrigger", autoTriggerEnabled);
        tag.putBoolean("LastRedstone", lastRedstonePowered);
        tag.putBoolean("EquippedAny", equippedAnyThisSequence);
        if (lastCompletedTier != null) {
            tag.putString("LastTier", lastCompletedTier.getSerializedName());
        }
        tag.putInt("PhaseTicks", phaseTicks);
        tag.putBoolean("WaitingForPadExit", waitingForPadExit);
        tag.putInt("ActivePlayerId", activePlayerId);
        if (activePlayerUuid != null) {
            tag.putUUID("ActivePlayerUuid", activePlayerUuid);
        }
        if (activeSourceDir != null) {
            tag.putString("ActiveSourceDir", activeSourceDir.getName());
        }
        if (preferredLinkedDir != null) {
            tag.putString("PreferredLinkedDir", preferredLinkedDir.getName());
        }
        if (lastSourceDir != null) {
            tag.putString("LastSourceDir", lastSourceDir.getName());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        energyStorage.setEnergy(tag.getInt("Energy"));
        ownerUuid = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        phase = Phase.fromId(tag.getInt("Phase"));
        stripMode = tag.getBoolean("StripMode");
        backupSlowMode = tag.getBoolean("BackupSlowMode");
        autoTriggerEnabled = !tag.contains("AutoTrigger") || tag.getBoolean("AutoTrigger");
        lastRedstonePowered = tag.getBoolean("LastRedstone");
        equippedAnyThisSequence = tag.getBoolean("EquippedAny");
        lastCompletedTier = tag.contains("LastTier")
                ? findTierByName(tag.getString("LastTier"))
                : null;
        phaseTicks = Math.max(0, tag.getInt("PhaseTicks"));
        // Older saves only recorded a cooldown after retraction.
        waitingForPadExit = tag.contains("WaitingForPadExit")
                ? tag.getBoolean("WaitingForPadExit")
                : phase != Phase.IDLE || tag.getInt("ExitCooldown") > 0;
        activePlayerId = tag.contains("ActivePlayerId") ? tag.getInt("ActivePlayerId") : -1;
        activePlayerUuid = tag.hasUUID("ActivePlayerUuid") ? tag.getUUID("ActivePlayerUuid") : null;
        activePlayerRef = null;
        activeSourceDir = tag.contains("ActiveSourceDir") ? Direction.byName(tag.getString("ActiveSourceDir")) : null;
        preferredLinkedDir = tag.contains("PreferredLinkedDir") ? Direction.byName(tag.getString("PreferredLinkedDir")) : null;
        lastSourceDir = tag.contains("LastSourceDir") ? Direction.byName(tag.getString("LastSourceDir")) : null;
        lastSyncedEnergy = energyStorage.getEnergyStored();
    }

    private static @Nullable IronManSuitTier findTierByName(String name) {
        for (IronManSuitTier tier : IronManSuitTier.values()) {
            if (tier.getSerializedName().equals(name)) {
                return tier;
            }
        }
        return null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
