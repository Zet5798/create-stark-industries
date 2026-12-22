package com.stark.ironman.block.entity;

import com.stark.ironman.block.ChargingStationBlock;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.AdjacentEnergyCaches;
import com.stark.ironman.energy.NotifyingEnergyStorage;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.event.IronManArmorEvents;
import com.stark.ironman.item.ArcReactorItem;
import com.stark.ironman.item.ReactorUpgradeItem;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.menu.ChargingStationMenu;
import com.stark.ironman.registry.ModBlockEntities;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.SuitDispatchHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * BlockEntity storing Forge Energy, hosting armor docking slots, accepting fuel/Arc Reactors,
 * installing reactor upgrades, and charging worn suits wirelessly nearby.
 */
public class ChargingStationBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_HEAD = 0;
    public static final int SLOT_CHEST = 1;
    public static final int SLOT_LEGS = 2;
    public static final int SLOT_FEET = 3;
    public static final int SLOT_REACTOR = 4;
    public static final int SLOT_UPGRADE_FUEL = 5;
    public static final int SLOT_COUNT = 6;

    public static final int MAX_STATION_ENERGY = 500_000;
    private static final int CHARGE_RATE_PER_TICK = 4_000;

    private final NotifyingEnergyStorage energyStorage = new NotifyingEnergyStorage(
            MAX_STATION_ENERGY, 10_000, 10_000, this::setChanged
    );
    private final AdjacentEnergyCaches neighborCaches = new AdjacentEnergyCaches();
    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            if (StationBlockEntityHelper.isDroppingInventory()) {
                return;
            }
            setChanged();
            if (level != null && !level.isClientSide) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case SLOT_HEAD -> isArmorForSlot(stack, EquipmentSlot.HEAD);
                case SLOT_CHEST -> isArmorForSlot(stack, EquipmentSlot.CHEST);
                case SLOT_LEGS -> isArmorForSlot(stack, EquipmentSlot.LEGS);
                case SLOT_FEET -> isArmorForSlot(stack, EquipmentSlot.FEET);
                case SLOT_REACTOR -> stack.getItem() instanceof ArcReactorItem
                        || stack.is(ModItems.ENERGY_CELL.get())
                        || stack.is(ModItems.HIGH_CAPACITY_ENERGY_CELL.get());
                case SLOT_UPGRADE_FUEL -> stack.getItem() instanceof ReactorUpgradeItem
                        || stack.getItem() instanceof ArcReactorItem
                        || getFuelValue(stack) > 0;
                default -> false;
            };
        }
    };

    private int lastGenerationPerTick = 0;
    private boolean activelyCharging = false;
    private int lastSyncedEnergy = -1;
    private int lastSyncedGen = -1;
    private int lastSyncedCoolant = -1;
    private boolean showcaseMode = false;
    @Nullable
    private UUID ownerUuid;
    private final FluidTank coolantTank = StationBlockEntityHelper.createCoolantTank(this);

    public ChargingStationBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.CHARGING_STATION.get(), pos, blockState);
    }

    public IEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public IFluidHandler getCoolantHandler() {
        return coolantTank;
    }

    public int getCoolantAmount() {
        return coolantTank.getFluidAmount();
    }

    public int getCoolantCapacity() {
        return coolantTank.getCapacity();
    }

    public boolean isCoolantBoostActive() {
        return coolantTank.getFluidAmount() >= 2;
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public int getLastGenerationPerTick() {
        return lastGenerationPerTick;
    }

    public boolean isActivelyCharging() {
        return activelyCharging;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChargingStationBlockEntity station) {
        station.tickServer((ServerLevel) level, pos, state);
    }

    protected void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
        int prevEnergy = energyStorage.getEnergyStored();
        int genThisTick = 0;
        boolean didCharge = false;
        boolean itemEnergyDirty = false;
        boolean layoutDirty = false;

        // 1. Apply Reactor / Upgrade slot onto Chestplate (Slot 1) or Reactor (Slot 4)
        layoutDirty |= processUpgradeOrReactorInstall();

        // 2. Generate energy from Slot 4 (Arc Reactor or Energy Cell)
        ItemStack powerCore = inventory.getStackInSlot(SLOT_REACTOR);
        if (powerCore.getItem() instanceof ArcReactorItem) {
            int gen = SuitEnergyHelper.getReactorGenerationPerTick(powerCore);
            int added = energyStorage.addInternal(gen);
            if (added > 0) {
                genThisTick += added;
            }
            int stored = SuitEnergyHelper.getEnergy(powerCore);
            if (stored > 0 && energyStorage.getEnergyStored() < energyStorage.getMaxEnergyStored()) {
                int pulled = SuitEnergyHelper.extractEnergy(powerCore, Math.min(2_500, energyStorage.getMaxEnergyStored() - energyStorage.getEnergyStored()), false);
                if (pulled > 0) {
                    energyStorage.addInternal(pulled);
                    itemEnergyDirty = true;
                }
            }
        } else if (powerCore.is(ModItems.ENERGY_CELL.get()) || powerCore.is(ModItems.HIGH_CAPACITY_ENERGY_CELL.get())) {
            int cellEnergy = powerCore.is(ModItems.HIGH_CAPACITY_ENERGY_CELL.get()) ? 120_000 : 30_000;
            if (energyStorage.getMaxEnergyStored() - energyStorage.getEnergyStored() >= cellEnergy) {
                energyStorage.addInternal(cellEnergy);
                powerCore.shrink(1);
                genThisTick += cellEnergy;
                layoutDirty = true;
            }
        }

        // 3. Consume solid energy fuel from Slot 5 when buffer has room
        ItemStack fuelStack = inventory.getStackInSlot(SLOT_UPGRADE_FUEL);
        int fuelEnergy = getFuelValue(fuelStack);
        if (fuelEnergy > 0 && energyStorage.getMaxEnergyStored() - energyStorage.getEnergyStored() >= fuelEnergy) {
            energyStorage.addInternal(fuelEnergy);
            fuelStack.shrink(1);
            genThisTick += fuelEnergy;
            layoutDirty = true;
        }

        // 4. Charge docked armor slots (0..3) — active liquid cooling boosts charge throughput by +50%
        boolean cooledCharging = coolantTank.getFluidAmount() >= 2;
        int baseRate = IronManConfig.getChargingStationTransferRate();
        int chargeRate = cooledCharging ? (baseRate * 3) / 2 : baseRate;
        for (int slot = SLOT_HEAD; slot <= SLOT_FEET; slot++) {
            ItemStack armor = inventory.getStackInSlot(slot);
            if (armor.isEmpty() || energyStorage.getEnergyStored() <= 0) {
                continue;
            }
            IEnergyStorage itemEnergy = armor.getCapability(Capabilities.EnergyStorage.ITEM);
            if (itemEnergy == null || !itemEnergy.canReceive()) {
                continue;
            }
            int toTransfer = Math.min(chargeRate, energyStorage.getEnergyStored());
            int accepted = itemEnergy.receiveEnergy(toTransfer, false);
            if (accepted > 0) {
                energyStorage.consumeInternal(accepted);
                didCharge = true;
                itemEnergyDirty = true;
            }
        }

        // 5. Wireless proximity charging for players standing on or next to the station
        double wirelessRadius = IronManConfig.getChargingStationWirelessRadius();
        if (wirelessRadius > 0.0D && level.getGameTime() % 4 == 0 && energyStorage.getEnergyStored() > 0) {
            AABB padBox = new AABB(pos).inflate(wirelessRadius, 2.0D, wirelessRadius);
            List<Player> nearbyPlayers = level.getEntitiesOfClass(Player.class, padBox);
            for (Player player : nearbyPlayers) {
                for (ItemStack armor : player.getArmorSlots()) {
                    if (armor.isEmpty() || energyStorage.getEnergyStored() <= 0) {
                        continue;
                    }
                    IEnergyStorage itemEnergy = armor.getCapability(Capabilities.EnergyStorage.ITEM);
                    if (itemEnergy == null || !itemEnergy.canReceive()) {
                        continue;
                    }
                    int accepted = itemEnergy.receiveEnergy(Math.min(chargeRate, energyStorage.getEnergyStored()), false);
                    if (accepted > 0) {
                        energyStorage.consumeInternal(accepted);
                        didCharge = true;
                    }
                }
            }
            if (didCharge) {
                level.sendParticles(
                        ParticleTypes.ELECTRIC_SPARK,
                        pos.getX() + 0.5D,
                        pos.getY() + 1.05D,
                        pos.getZ() + 0.5D,
                        4,
                        0.25D,
                        0.15D,
                        0.25D,
                        0.02D
                );
            }
        }

        // 5b. Share surplus FE cleanly with adjacent Stark workstations (Arc Reactor / Suit Assembly Stations)
        if (energyStorage.getEnergyStored() > 0) {
            int transferred = neighborCaches.pushToNeighbors(
                    level,
                    pos,
                    this,
                    energyStorage,
                    4_000,
                    (lvl, neighborPos) -> {
                        if (!lvl.isLoaded(neighborPos)) {
                            return false;
                        }
                        BlockEntity neighborBe = lvl.getBlockEntity(neighborPos);
                        return neighborBe instanceof ArcReactorStationBlockEntity
                                || neighborBe instanceof SuitAssemblyStationBlockEntity;
                    }
            );
            if (transferred > 0) {
                didCharge = true;
            }
        }

        if (didCharge && cooledCharging) {
            coolantTank.drain(2, IFluidHandler.FluidAction.EXECUTE);
        }

        this.lastGenerationPerTick = genThisTick;
        this.activelyCharging = didCharge;

        boolean visualCharging = didCharge || energyStorage.getEnergyStored() > 0;
        if (state.getValue(ChargingStationBlock.CHARGING) != visualCharging) {
            level.setBlock(pos, state.setValue(ChargingStationBlock.CHARGING, visualCharging), 3);
        }
        if (layoutDirty || itemEnergyDirty || prevEnergy != energyStorage.getEnergyStored()) {
            setChanged();
        }
        if (genThisTick != lastSyncedGen || layoutDirty) {
            StationBlockEntityHelper.syncToClient(this);
            lastSyncedGen = genThisTick;
            lastSyncedEnergy = energyStorage.getEnergyStored();
            lastSyncedCoolant = coolantTank.getFluidAmount();
        } else if (itemEnergyDirty && level.getGameTime() % 20 == 0) {
            StationBlockEntityHelper.syncToClient(this);
            lastSyncedEnergy = energyStorage.getEnergyStored();
            lastSyncedCoolant = coolantTank.getFluidAmount();
        } else {
            lastSyncedEnergy = StationBlockEntityHelper.syncEnergyIfNeeded(
                    this, energyStorage.getEnergyStored(), MAX_STATION_ENERGY, lastSyncedEnergy, level.getGameTime());
            lastSyncedCoolant = StationBlockEntityHelper.syncFluidIfNeeded(
                    this, coolantTank.getFluidAmount(), coolantTank.getCapacity(), lastSyncedCoolant, level.getGameTime());
        }
    }

    private boolean processUpgradeOrReactorInstall() {
        ItemStack upgradeOrReactor = inventory.getStackInSlot(SLOT_UPGRADE_FUEL);
        if (upgradeOrReactor.isEmpty()) {
            return false;
        }

        ItemStack chest = inventory.getStackInSlot(SLOT_CHEST);
        if (chest.getItem() instanceof IronManArmorItem armor && armor.getType() == ArmorItem.Type.CHESTPLATE) {
            if (upgradeOrReactor.getItem() instanceof ArcReactorItem reactorItem) {
                int currentTier = SuitEnergyHelper.getReactorTier(chest);
                if (reactorItem.getReactorTier() > currentTier) {
                    int itemStored = SuitEnergyHelper.getEnergy(upgradeOrReactor);
                    SuitEnergyHelper.mergeReactorUpgrades(upgradeOrReactor, chest);
                    SuitEnergyHelper.setReactorTier(chest, reactorItem.getReactorTier());
                    SuitEnergyHelper.setEnergy(chest, SuitEnergyHelper.getEnergy(chest) + itemStored);
                    upgradeOrReactor.shrink(1);
                    return true;
                }
            } else if (upgradeOrReactor.getItem() instanceof ReactorUpgradeItem upgradeItem) {
                if (SuitEnergyHelper.getReactorTier(chest) > 0 && upgradeItem.applyTo(chest)) {
                    upgradeOrReactor.shrink(1);
                    return true;
                }
            }
        }

        // Also allow upgrading a standalone Arc Reactor sitting in Slot 4
        ItemStack standaloneReactor = inventory.getStackInSlot(SLOT_REACTOR);
        if (standaloneReactor.getItem() instanceof ArcReactorItem
                && upgradeOrReactor.getItem() instanceof ReactorUpgradeItem upgradeItem) {
            if (upgradeItem.applyTo(standaloneReactor)) {
                upgradeOrReactor.shrink(1);
                return true;
            }
        }
        return false;
    }

    /**
     * Swaps equipped Iron Man armor between the player and the charging station docking slots.
     */
    public void toggleDockEquippedSuit(Player player) {
        if (this.isRemoved() || !player.isAlive() || player.isSpectator()) {
            return;
        }
        EquipmentSlot[] eqSlots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < 4; i++) {
            EquipmentSlot eqSlot = eqSlots[i];
            ItemStack playerPiece = player.getItemBySlot(eqSlot);
            ItemStack stationPiece = inventory.getStackInSlot(i);
            if (stationPiece.isEmpty()
                    && isArmorForSlot(playerPiece, eqSlot)
                    && SuitDispatchHelper.canSwapArmorSlot(player, playerPiece)) {
                inventory.setStackInSlot(i, playerPiece.copy());
                player.setItemSlot(eqSlot, ItemStack.EMPTY);
            } else if (playerPiece.isEmpty() && !stationPiece.isEmpty() && isArmorForSlot(stationPiece, eqSlot)) {
                player.setItemSlot(eqSlot, stationPiece.copy());
                inventory.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
        IronManArmorEvents.syncHulkbusterScaleModifiers(player);
        player.inventoryMenu.broadcastChanges();
        setChanged();
    }

    private static boolean isArmorForSlot(ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof ArmorItem armor) {
            return armor.getEquipmentSlot() == slot;
        }
        return false;
    }

    private static int getFuelValue(ItemStack stack) {
        if (stack.is(Items.REDSTONE)) {
            return 4_000;
        }
        if (stack.is(Items.REDSTONE_BLOCK)) {
            return 36_000;
        }
        if (stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) {
            return 2_000;
        }
        return 0;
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

    public boolean isShowcaseMode() {
        return showcaseMode;
    }

    public void setShowcaseMode(boolean showcaseMode) {
        if (this.showcaseMode != showcaseMode) {
            this.showcaseMode = showcaseMode;
            setChanged();
            StationBlockEntityHelper.syncToClient(this);
        }
    }

    public boolean toggleShowcaseMode() {
        setShowcaseMode(!this.showcaseMode);
        return this.showcaseMode;
    }

    public void dropInventory(Level level, BlockPos pos) {
        StationBlockEntityHelper.dropInventory(inventory, level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putInt("Energy", energyStorage.getEnergyStored());
        tag.putInt("LastGen", lastGenerationPerTick);
        tag.putBoolean("ActivelyCharging", activelyCharging);
        tag.putBoolean("ShowcaseMode", showcaseMode);
        if (ownerUuid != null) {
            tag.putUUID("Owner", ownerUuid);
        }
        tag.put("Coolant", coolantTank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        energyStorage.setEnergy(tag.getInt("Energy"));
        lastGenerationPerTick = tag.getInt("LastGen");
        activelyCharging = tag.getBoolean("ActivelyCharging");
        showcaseMode = tag.getBoolean("ShowcaseMode");
        ownerUuid = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        if (tag.contains("Coolant")) {
            coolantTank.readFromNBT(registries, tag.getCompound("Coolant"));
        } else {
            coolantTank.setFluid(net.neoforged.neoforge.fluids.FluidStack.EMPTY);
        }
        lastSyncedEnergy = energyStorage.getEnergyStored();
        lastSyncedGen = lastGenerationPerTick;
        lastSyncedCoolant = coolantTank.getFluidAmount();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.ironman.charging_station");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ChargingStationMenu(containerId, playerInventory, this);
    }
}
