package com.stark.ironman.block.entity;

import com.stark.ironman.block.ArcReactorStationBlock;
import com.stark.ironman.energy.NotifyingEnergyStorage;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.ArcReactorItem;
import com.stark.ironman.menu.ArcReactorStationMenu;
import com.stark.ironman.registry.ModBlockEntities;
import com.stark.ironman.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * BlockEntity driving the Arc Reactor Assembly Station: assembles Mk I and Mk II Arc Reactors
 * from core components, stabilizers, and energy crystals, and syncs live state for the 3D chamber renderer.
 */
public class ArcReactorStationBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOT_CORE = 0;       // arc_reactor_component, incomplete_arc_reactor, or arc_reactor
    public static final int SLOT_CATALYST = 1;   // microprocessor / nether_star / stabilizer
    public static final int SLOT_CRYSTAL = 2;    // energy_crystal / energy_cell / high_capacity_energy_cell
    public static final int SLOT_OUTPUT = 3;     // assembled arc_reactor / advanced_arc_reactor
    public static final int SLOT_COUNT = 4;

    public static final int MAX_ENERGY = 200_000;
    public static final int ASSEMBLY_TIME = 80;
    private static final int ENERGY_PER_TICK = 120;

    private record InputSignature(Item core, Item catalyst, Item crystal) {
    }

    private final NotifyingEnergyStorage energyStorage = new NotifyingEnergyStorage(
            MAX_ENERGY, 4_000, 0, this::setChanged
    );
    private final ItemStackHandler inventory = new ItemStackHandler(SLOT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            if (StationBlockEntityHelper.isDroppingInventory()) {
                return;
            }
            if (slot != SLOT_OUTPUT) {
                updateProgressInputSignature();
            }
            setChanged();
            syncToClient();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case SLOT_CORE -> stack.is(ModItems.ARC_REACTOR_COMPONENT.get())
                        || stack.is(ModItems.INCOMPLETE_ARC_REACTOR.get())
                        || stack.is(ModItems.ARC_REACTOR.get());
                case SLOT_CATALYST -> stack.is(ModItems.MICROPROCESSOR.get())
                        || stack.is(ModItems.MAGNETIC_STABILIZER.get())
                        || stack.is(Items.NETHER_STAR)
                        || stack.is(Items.DIAMOND);
                case SLOT_CRYSTAL -> stack.is(ModItems.ENERGY_CRYSTAL.get())
                        || stack.is(ModItems.ENERGY_CELL.get())
                        || stack.is(ModItems.HIGH_CAPACITY_ENERGY_CELL.get());
                default -> false;
            };
        }
    };

    private int progress = 0;
    private @Nullable InputSignature progressInputSignature;
    private int lastSyncedEnergy = -1;
    private int lastSyncedProgress = -1;
    private int lastSyncedCoolant = -1;
    private final FluidTank coolantTank = StationBlockEntityHelper.createCoolantTank(this);

    public ArcReactorStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARC_REACTOR_STATION.get(), pos, state);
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
        return coolantTank.getFluidAmount() >= 5;
    }

    public ItemStackHandler getInventory() {
        return inventory;
    }

    public int getProgress() {
        return progress;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcReactorStationBlockEntity station) {
        station.tickServer((ServerLevel) level, pos, state);
    }

    protected void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
        if (progressInputSignature == null) {
            progressInputSignature = getInputSignature();
        }
        ItemStack resultPreview = getMatchingResult();
        boolean canRun = !resultPreview.isEmpty() && canInsertResult(resultPreview);

        if (canRun && energyStorage.getEnergyStored() >= ENERGY_PER_TICK) {
            energyStorage.consumeInternal(ENERGY_PER_TICK);
            boolean cooled = coolantTank.getFluidAmount() >= 5;
            if (cooled) {
                coolantTank.drain(5, IFluidHandler.FluidAction.EXECUTE);
                progress = Math.min(ASSEMBLY_TIME, progress + 2);
            } else {
                progress++;
            }
            if (level.getGameTime() % 5 == 0) {
                level.sendParticles(
                        cooled ? ParticleTypes.SNOWFLAKE : ParticleTypes.ELECTRIC_SPARK,
                        pos.getX() + 0.5D,
                        pos.getY() + 0.72D,
                        pos.getZ() + 0.5D,
                        2, 0.16D, 0.12D, 0.16D, 0.01D
                );
            }
            boolean dirtyHandled = false;
            if (progress >= ASSEMBLY_TIME) {
                progress = 0;
                dirtyHandled = completeAssembly(resultPreview);
                if (!dirtyHandled) {
                    syncToClient();
                }
            }
            if (!dirtyHandled) {
                setChanged();
            }
        } else if (progress > 0 && !canRun) {
            progress = 0;
            setChanged();
        }

        boolean active = canRun && progress > 0;
        if (state.getValue(ArcReactorStationBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(ArcReactorStationBlock.ACTIVE, active), 3);
        }

        if (progress != lastSyncedProgress && (progress == 0 || level.getGameTime() % 10 == 0)) {
            syncToClient();
            lastSyncedProgress = progress;
            lastSyncedEnergy = energyStorage.getEnergyStored();
            lastSyncedCoolant = coolantTank.getFluidAmount();
        } else {
            lastSyncedEnergy = StationBlockEntityHelper.syncEnergyIfNeeded(
                    this, energyStorage.getEnergyStored(), MAX_ENERGY, lastSyncedEnergy, level.getGameTime());
            lastSyncedCoolant = StationBlockEntityHelper.syncFluidIfNeeded(
                    this, coolantTank.getFluidAmount(), coolantTank.getCapacity(), lastSyncedCoolant, level.getGameTime());
        }
    }

    private InputSignature getInputSignature() {
        return new InputSignature(
                inventory.getStackInSlot(SLOT_CORE).getItem(),
                inventory.getStackInSlot(SLOT_CATALYST).getItem(),
                inventory.getStackInSlot(SLOT_CRYSTAL).getItem()
        );
    }

    private void updateProgressInputSignature() {
        InputSignature current = getInputSignature();
        if (progressInputSignature != null && !progressInputSignature.equals(current)) {
            progress = 0;
        }
        progressInputSignature = current;
    }

    private ItemStack getMatchingResult() {
        ItemStack core = inventory.getStackInSlot(SLOT_CORE);
        ItemStack catalyst = inventory.getStackInSlot(SLOT_CATALYST);
        ItemStack crystal = inventory.getStackInSlot(SLOT_CRYSTAL);

        // Mk I Arc Reactor assembly
        if ((core.is(ModItems.ARC_REACTOR_COMPONENT.get()) || core.is(ModItems.INCOMPLETE_ARC_REACTOR.get()))
                && (catalyst.is(ModItems.MICROPROCESSOR.get()) || catalyst.is(ModItems.MAGNETIC_STABILIZER.get()) || catalyst.is(Items.DIAMOND))
                && (crystal.is(ModItems.ENERGY_CRYSTAL.get()) || crystal.is(ModItems.ENERGY_CELL.get()))) {
            return ModItems.ARC_REACTOR.get().getDefaultInstance();
        }

        // Mk II New Element Arc Reactor assembly
        if (core.is(ModItems.ARC_REACTOR.get())
                && catalyst.is(Items.NETHER_STAR)
                && (crystal.is(ModItems.HIGH_CAPACITY_ENERGY_CELL.get()) || crystal.is(ModItems.ENERGY_CRYSTAL.get()))) {
            return ModItems.ADVANCED_ARC_REACTOR.get().getDefaultInstance();
        }

        return ItemStack.EMPTY;
    }

    private boolean canInsertResult(ItemStack result) {
        ItemStack out = inventory.getStackInSlot(SLOT_OUTPUT);
        if (out.isEmpty()) {
            return true;
        }
        if (result.getItem() instanceof ArcReactorItem) {
            return false;
        }
        return ItemStack.isSameItemSameComponents(out, result) && out.getCount() + result.getCount() <= out.getMaxStackSize();
    }

    private boolean completeAssembly(ItemStack result) {
        ItemStack core = inventory.getStackInSlot(SLOT_CORE);
        ItemStack reactorSource = core.getItem() instanceof ArcReactorItem ? core.copy() : ItemStack.EMPTY;
        inventory.extractItem(SLOT_CORE, 1, false);
        inventory.extractItem(SLOT_CATALYST, 1, false);
        inventory.extractItem(SLOT_CRYSTAL, 1, false);
        progressInputSignature = getInputSignature();

        ItemStack out = inventory.getStackInSlot(SLOT_OUTPUT);
        if (out.isEmpty()) {
            if (result.getItem() instanceof ArcReactorItem) {
                if (!reactorSource.isEmpty()) {
                    SuitEnergyHelper.mergeReactorUpgrades(reactorSource, result);
                }
                SuitEnergyHelper.setEnergy(result, SuitEnergyHelper.getMaxEnergy(result));
            }
            inventory.setStackInSlot(SLOT_OUTPUT, result);
            return true;
        }
        ItemStack merged = out.copy();
        merged.grow(result.getCount());
        inventory.setStackInSlot(SLOT_OUTPUT, merged);
        return true;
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
        tag.putInt("Progress", progress);
        tag.put("Coolant", coolantTank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        energyStorage.setEnergy(tag.getInt("Energy"));
        progress = tag.getInt("Progress");
        if (tag.contains("Coolant")) {
            coolantTank.readFromNBT(registries, tag.getCompound("Coolant"));
        } else {
            coolantTank.setFluid(net.neoforged.neoforge.fluids.FluidStack.EMPTY);
        }
        progressInputSignature = getInputSignature();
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
        return Component.translatable("block.ironman.arc_reactor_station");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ArcReactorStationMenu(containerId, playerInventory, this);
    }
}
