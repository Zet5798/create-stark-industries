package com.stark.ironman.registry;

import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity;
import com.stark.ironman.energy.SuitItemEnergyStorage;
import com.stark.ironman.item.armor.IronManArmorItem;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import java.util.function.BooleanSupplier;

/**
 * Attaches NeoForge {@link Capabilities.EnergyStorage} capabilities to suit items, Arc Reactors,
 * and the Suit Charging Station.
 */
public final class ModCapabilities {
    private ModCapabilities() {
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // Armor pieces (can receive FE; chestplate can also distribute/extract)
        ModItems.SUIT_SETS.values().forEach(slotMap ->
                slotMap.values().forEach(holder -> event.registerItem(
                        Capabilities.EnergyStorage.ITEM,
                        (stack, ctx) -> new SuitItemEnergyStorage(
                                stack,
                                true,
                                stack.getItem() instanceof IronManArmorItem armor
                                        && armor.getType() == net.minecraft.world.item.ArmorItem.Type.CHESTPLATE
                        ),
                        holder.get()
                ))
        );

        // Arc Reactors expose FE storage (can both output generated power and accept external top-off)
        event.registerItem(
                Capabilities.EnergyStorage.ITEM,
                (stack, ctx) -> new SuitItemEnergyStorage(stack, true, true),
                ModItems.ARC_REACTOR.get(),
                ModItems.ADVANCED_ARC_REACTOR.get()
        );

        // Charging Station, Arc Reactor Station & Energy Storage Bank expose FE
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.CHARGING_STATION.get(),
                (blockEntity, side) -> blockEntity.getEnergyStorage()
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.ARC_REACTOR_STATION.get(),
                (blockEntity, side) -> blockEntity.getEnergyStorage()
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.ENERGY_STORAGE_BLOCK.get(),
                (blockEntity, side) -> blockEntity.getEnergyStorage()
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.SUIT_ASSEMBLY_STATION.get(),
                (blockEntity, side) -> blockEntity.getEnergyStorage()
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.SUIT_GANTRY_PLATFORM.get(),
                (blockEntity, side) -> blockEntity.getEnergyStorage()
        );

        // Expose FluidHandler coolant reservoirs on Arc Reactor Station & Charging Station for Create Pipes & Pumps
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                ModBlockEntities.ARC_REACTOR_STATION.get(),
                (blockEntity, side) -> blockEntity.getCoolantHandler()
        );
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                ModBlockEntities.CHARGING_STATION.get(),
                (blockEntity, side) -> blockEntity.getCoolantHandler()
        );

        // Expose slot-filtered ItemHandler capabilities so Create Funnels, Chutes, Belts, and Mechanical Arms
        // automate or feed Stark Stations natively in Create modpacks
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.CHARGING_STATION.get(),
                (blockEntity, side) -> new ChargingStationItemHandler(blockEntity.getInventory())
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.ARC_REACTOR_STATION.get(),
                (blockEntity, side) -> new StationAutomationItemHandler(
                        blockEntity.getInventory(),
                        com.stark.ironman.block.entity.ArcReactorStationBlockEntity.SLOT_OUTPUT
                )
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.SUIT_ASSEMBLY_STATION.get(),
                (blockEntity, side) -> new StationAutomationItemHandler(
                        blockEntity.getInventory(),
                        com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity.SLOT_OUTPUT
                )
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.SUIT_GANTRY_PLATFORM.get(),
                (blockEntity, side) -> new StationAutomationItemHandler(
                        blockEntity.getInventory(),
                        -1,
                        () -> blockEntity.getPhase() == SuitGantryPlatformBlockEntity.Phase.IDLE
                )
        );
    }

    /**
     * Automation-safe wrapper: inserts into valid input slots and restricts extraction to completed output slot (or any when no dedicated output).
     */
    private static final class StationAutomationItemHandler implements net.neoforged.neoforge.items.IItemHandler {
        private final net.neoforged.neoforge.items.ItemStackHandler delegate;
        private final int outputSlot;
        // A funnel may cache the capability before a sequence starts.
        private final BooleanSupplier available;

        StationAutomationItemHandler(net.neoforged.neoforge.items.ItemStackHandler delegate, int outputSlot) {
            this(delegate, outputSlot, () -> true);
        }

        StationAutomationItemHandler(net.neoforged.neoforge.items.ItemStackHandler delegate, int outputSlot,
                                     BooleanSupplier available) {
            this.delegate = delegate;
            this.outputSlot = outputSlot;
            this.available = available;
        }

        @Override
        public int getSlots() {
            return delegate.getSlots();
        }

        @Override
        public net.minecraft.world.item.ItemStack getStackInSlot(int slot) {
            return delegate.getStackInSlot(slot);
        }

        @Override
        public net.minecraft.world.item.ItemStack insertItem(int slot, net.minecraft.world.item.ItemStack stack, boolean simulate) {
            if (!available.getAsBoolean() || slot == outputSlot || !delegate.isItemValid(slot, stack)) {
                return stack;
            }
            return delegate.insertItem(slot, stack, simulate);
        }

        @Override
        public net.minecraft.world.item.ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!available.getAsBoolean() || (outputSlot >= 0 && slot != outputSlot)) {
                return net.minecraft.world.item.ItemStack.EMPTY;
            }
            return delegate.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return delegate.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, net.minecraft.world.item.ItemStack stack) {
            return slot != outputSlot && delegate.isItemValid(slot, stack);
        }
    }

    /**
     * Charging Station automation wrapper: accepts valid inputs, protects installed reactor/upgrade slots
     * from extraction, and only releases armor slots once fully charged.
     */
    private static final class ChargingStationItemHandler implements net.neoforged.neoforge.items.IItemHandler {
        private final net.neoforged.neoforge.items.ItemStackHandler delegate;

        ChargingStationItemHandler(net.neoforged.neoforge.items.ItemStackHandler delegate) {
            this.delegate = delegate;
        }

        @Override
        public int getSlots() {
            return delegate.getSlots();
        }

        @Override
        public net.minecraft.world.item.ItemStack getStackInSlot(int slot) {
            return delegate.getStackInSlot(slot);
        }

        @Override
        public net.minecraft.world.item.ItemStack insertItem(int slot, net.minecraft.world.item.ItemStack stack, boolean simulate) {
            if (!delegate.isItemValid(slot, stack)) {
                return stack;
            }
            return delegate.insertItem(slot, stack, simulate);
        }

        @Override
        public net.minecraft.world.item.ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot == com.stark.ironman.block.entity.ChargingStationBlockEntity.SLOT_REACTOR
                    || slot == com.stark.ironman.block.entity.ChargingStationBlockEntity.SLOT_UPGRADE_FUEL) {
                return net.minecraft.world.item.ItemStack.EMPTY;
            }
            net.minecraft.world.item.ItemStack current = delegate.getStackInSlot(slot);
            if (current.isEmpty()) {
                return net.minecraft.world.item.ItemStack.EMPTY;
            }
            int max = com.stark.ironman.energy.SuitEnergyHelper.getMaxEnergy(current);
            if (max > 0 && com.stark.ironman.energy.SuitEnergyHelper.getEnergy(current) < max) {
                return net.minecraft.world.item.ItemStack.EMPTY;
            }
            return delegate.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return delegate.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, net.minecraft.world.item.ItemStack stack) {
            return delegate.isItemValid(slot, stack);
        }
    }
}
