package com.stark.ironman.block.entity;

import com.stark.ironman.block.SuitAssemblyStationBlock;
import com.stark.ironman.energy.NotifyingEnergyStorage;
import com.stark.ironman.menu.SuitAssemblyStationMenu;
import com.stark.ironman.registry.ModBlockEntities;
import com.stark.ironman.suit.SuitAssemblyRecipes;
import com.stark.ironman.suit.SuitAssemblyRecipes.AssemblyRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * BlockEntity driving the Suit Assembly Station: combines base suit frames, reactor/drive cores,
 * structural armor plating, high-tech electronics, and optional reusable Blueprints into
 * complete Iron Man armor pieces with calibrated or risky unassisted assembly.
 */
public class SuitAssemblyStationBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_BASE = 0;
    public static final int SLOT_CORE = 1;
    public static final int SLOT_PLATING = 2;
    public static final int SLOT_TECH = 3;
    public static final int SLOT_BLUEPRINT = 4;
    public static final int SLOT_OUTPUT = 5;
    public static final int SLOT_COUNT = 6;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_ASSEMBLED = 1;
    public static final int STATUS_DEFECTIVE = 2;
    public static final int STATUS_LOW_ENERGY = 3;
    public static final int STATUS_INVALID_COMBO = 4;
    public static final int STATUS_OUTPUT_FULL = 5;

    public static final int MAX_ENERGY = 250_000;

    private final NotifyingEnergyStorage energyStorage = new NotifyingEnergyStorage(
            MAX_ENERGY, 8_000, 0, this::setChanged
    );
    private int lastStatus = STATUS_IDLE;
    private boolean recipeCheckNeeded = true;
    private boolean cachedRecipeReady;
    private Optional<AssemblyRecipe> cachedMatch = Optional.empty();
    private int cachedRecipeEpoch = -1;
    private boolean lastRedstonePowered;
    private int lastSyncedEnergy = -1;

    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            if (StationBlockEntityHelper.isDroppingInventory()) {
                return;
            }
            if (slot != SLOT_OUTPUT) {
                lastStatus = STATUS_IDLE;
                if (slot >= SLOT_BASE && slot <= SLOT_TECH) {
                    recipeCheckNeeded = true;
                    refreshActiveState();
                }
            } else if (lastStatus == STATUS_OUTPUT_FULL && inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) {
                lastStatus = STATUS_IDLE;
            }
            setChanged();
            syncToClient();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != SLOT_OUTPUT && SuitAssemblyRecipes.isValidInputForSlot(level, slot, stack);
        }
    };

    public SuitAssemblyStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SUIT_ASSEMBLY_STATION.get(), pos, state);
    }

    public IEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public int getLastStatus() {
        return lastStatus;
    }

    public Optional<AssemblyRecipe> findMatchingRecipe() {
        int epoch = SuitAssemblyRecipes.getCacheEpoch();
        if (recipeCheckNeeded || cachedRecipeEpoch != epoch) {
            cachedMatch = SuitAssemblyRecipes.findMatch(
                    this.level,
                    inventory.getStackInSlot(SLOT_BASE),
                    inventory.getStackInSlot(SLOT_CORE),
                    inventory.getStackInSlot(SLOT_PLATING),
                    inventory.getStackInSlot(SLOT_TECH)
            );
            cachedRecipeReady = cachedMatch.isPresent();
            cachedRecipeEpoch = epoch;
            recipeCheckNeeded = false;
        }
        return cachedMatch;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SuitAssemblyStationBlockEntity station) {
        station.tickServer((ServerLevel) level, pos, state);
    }

    protected void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
        if (recipeCheckNeeded || cachedRecipeEpoch != SuitAssemblyRecipes.getCacheEpoch()) {
            recipeCheckNeeded = true;
            refreshActiveState();
        }
        lastSyncedEnergy = StationBlockEntityHelper.syncEnergyIfNeeded(
                this, energyStorage.getEnergyStored(), MAX_ENERGY, lastSyncedEnergy, level.getGameTime());
    }

    public void initializeRedstoneState(boolean powered) {
        this.lastRedstonePowered = powered;
        setChanged();
    }

    public void onRedstoneSignalChanged(boolean powered) {
        boolean risingEdge = powered && !this.lastRedstonePowered;
        this.lastRedstonePowered = powered;
        setChanged();
        if (risingEdge && com.stark.ironman.config.IronManConfig.allowAutomatedRedstoneAssembly()) {
            if (findMatchingRecipe().isPresent() && inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) {
                triggerAssembly();
            }
        }
    }

    public int getComparatorSignal() {
        if (!inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) {
            return 15;
        }
        var matchOpt = findMatchingRecipe();
        if (matchOpt.isEmpty()) {
            return 0;
        }
        int cost = matchOpt.get().effectiveEnergyCost(inventory.getStackInSlot(SLOT_BLUEPRINT));
        return energyStorage.getEnergyStored() >= cost ? 7 : 3;
    }

    private void refreshActiveState() {
        if (this.isRemoved() || StationBlockEntityHelper.isDroppingInventory()) {
            return;
        }
        if (recipeCheckNeeded) {
            cachedRecipeReady = findMatchingRecipe().isPresent();
            recipeCheckNeeded = false;
        }
        if (this.level != null && !this.level.isClientSide && this.level.isLoaded(this.worldPosition)) {
            BlockState state = getBlockState();
            BlockState liveState = this.level.getBlockState(this.worldPosition);
            if (liveState.is(state.getBlock())
                    && liveState.hasProperty(SuitAssemblyStationBlock.ACTIVE)
                    && liveState.getValue(SuitAssemblyStationBlock.ACTIVE) != cachedRecipeReady) {
                this.level.setBlock(this.worldPosition, liveState.setValue(SuitAssemblyStationBlock.ACTIVE, cachedRecipeReady), 3);
            }
        }
    }

    /**
     * Executes interactive suit piece assembly from current station components.
     * Blueprints in {@link #SLOT_BLUEPRINT} are never consumed.
     */
    public boolean triggerAssembly() {
        return executeAssembly(false);
    }

    /**
     * Deterministic assembly execution allowing GameTests to exercise selective defect handling reliably.
     */
    public boolean executeAssembly(boolean forceDefectForTest) {
        Optional<AssemblyRecipe> matchOpt = findMatchingRecipe();
        if (matchOpt.isEmpty()) {
            lastStatus = STATUS_INVALID_COMBO;
            setChanged();
            syncToClient();
            return false;
        }
        AssemblyRecipe recipe = matchOpt.get();
        if (!inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) {
            lastStatus = STATUS_OUTPUT_FULL;
            setChanged();
            syncToClient();
            return false;
        }

        ItemStack blueprint = inventory.getStackInSlot(SLOT_BLUEPRINT);
        int energyCost = recipe.effectiveEnergyCost(blueprint);
        if (energyStorage.getEnergyStored() < energyCost) {
            lastStatus = STATUS_LOW_ENERGY;
            setChanged();
            syncToClient();
            return false;
        }

        energyStorage.consumeInternal(energyCost);
        float failChance = recipe.effectiveFailureChance(blueprint);
        boolean rollDefect = recipe.defectOutput() != null
                && ((failChance > 0.0F && level != null && level.random.nextFloat() < failChance)
                || (forceDefectForTest && !recipe.hasBlueprint(blueprint)));

        if (rollDefect) {
            // Preserve the player's base armor chassis! Only expend subcomponents into recoverable scrap.
            inventory.getStackInSlot(SLOT_CORE).shrink(1);
            inventory.getStackInSlot(SLOT_PLATING).shrink(1);
            inventory.getStackInSlot(SLOT_TECH).shrink(1);
            recipeCheckNeeded = true;
            refreshActiveState();
            lastStatus = STATUS_DEFECTIVE;
            inventory.setStackInSlot(SLOT_OUTPUT, recipe.defectOutput().get().getDefaultInstance());
            emitEffects(false);
            return false;
        }

        ItemStack baseCopy = inventory.getStackInSlot(SLOT_BASE).copy();
        inventory.getStackInSlot(SLOT_BASE).shrink(1);
        inventory.getStackInSlot(SLOT_CORE).shrink(1);
        inventory.getStackInSlot(SLOT_PLATING).shrink(1);
        inventory.getStackInSlot(SLOT_TECH).shrink(1);
        recipeCheckNeeded = true;
        refreshActiveState();

        ItemStack output = SuitAssemblyRecipes.createAssembledOutput(baseCopy, recipe);
        lastStatus = STATUS_ASSEMBLED;
        inventory.setStackInSlot(SLOT_OUTPUT, output);
        emitEffects(true);
        return true;
    }

    private void emitEffects(boolean success) {
        if (level instanceof ServerLevel serverLevel) {
            double x = worldPosition.getX() + 0.5D;
            double y = worldPosition.getY() + 0.85D;
            double z = worldPosition.getZ() + 0.5D;
            serverLevel.sendParticles(
                    success ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SMOKE,
                    x, y, z, 18, 0.25D, 0.18D, 0.25D, 0.06D
            );
            serverLevel.playSound(
                    null, worldPosition,
                    success ? SoundEvents.ANVIL_USE : SoundEvents.ITEM_BREAK,
                    SoundSource.BLOCKS, 0.75F, success ? 1.25F : 0.85F
            );
        }
    }

    public void onMenuSlotMutated(int slotIndex) {
        if (slotIndex != SLOT_OUTPUT) {
            lastStatus = STATUS_IDLE;
            if (slotIndex >= SLOT_BASE && slotIndex <= SLOT_TECH) {
                recipeCheckNeeded = true;
                refreshActiveState();
            }
        } else if (lastStatus == STATUS_OUTPUT_FULL && inventory.getStackInSlot(SLOT_OUTPUT).isEmpty()) {
            lastStatus = STATUS_IDLE;
        }
        setChanged();
        syncToClient();
    }

    private void syncToClient() {
        StationBlockEntityHelper.syncToClient(this);
    }

    public void dropInventory(Level level, BlockPos pos) {
        StationBlockEntityHelper.dropInventory(inventory, level, pos);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putInt("Energy", energyStorage.getEnergyStored());
        tag.putInt("LastStatus", lastStatus);
        tag.putBoolean("LastRedstonePowered", lastRedstonePowered);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        energyStorage.setEnergy(tag.getInt("Energy"));
        lastStatus = tag.getInt("LastStatus");
        lastRedstonePowered = tag.getBoolean("LastRedstonePowered");
        lastSyncedEnergy = energyStorage.getEnergyStored();
        recipeCheckNeeded = true;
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
        return Component.translatable("block.ironman.suit_assembly_station");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new SuitAssemblyStationMenu(containerId, playerInventory, this);
    }
}
