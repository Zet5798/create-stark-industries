package com.stark.ironman.gametest;

import com.stark.ironman.IronManMod;
import com.stark.ironman.block.ArcReactorStationBlock;
import com.stark.ironman.block.EnergyStorageBlock;
import com.stark.ironman.block.SuitAssemblyStationBlock;
import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
import com.stark.ironman.block.entity.ArmorStationBlockEntity;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.block.entity.EnergyStorageBlockEntity;
import com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Automated NeoForge GameTests verifying Visual Overhaul blocks, Arc Reactor Assembly Station,
 * Stark Energy Capacitor Bank FE distribution, and expanded armor generation presets.
 */
@GameTestHolder(IronManMod.MODID)
@PrefixGameTestTemplate(false)
public class IronManMilestone7Tests {

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void arcReactorStationAssemblesMkIAndMkII(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.ARC_REACTOR_STATION.get().defaultBlockState());
        BlockPos absPos = helper.absolutePos(pos);

        var be = helper.getLevel().getBlockEntity(absPos);
        helper.assertTrue(be instanceof ArcReactorStationBlockEntity, "ArcReactorStationBlockEntity must exist");
        ArcReactorStationBlockEntity station = (ArcReactorStationBlockEntity) be;

        for (int i = 0; i < 8; i++) {
            station.getEnergyStorage().receiveEnergy(4_000, false);
        }

        // Assemble Mk I Arc Reactor
        station.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CORE, ModItems.ARC_REACTOR_COMPONENT.get().getDefaultInstance());
        station.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CATALYST, ModItems.MICROPROCESSOR.get().getDefaultInstance());
        station.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CRYSTAL, ModItems.ENERGY_CRYSTAL.get().getDefaultInstance());

        helper.runAfterDelay(5, () -> {
            helper.assertTrue(
                    helper.getBlockState(pos).getValue(ArcReactorStationBlock.ACTIVE),
                    "Arc Reactor Station should enter ACTIVE state during assembly"
            );
        });

        helper.runAfterDelay(ArcReactorStationBlockEntity.ASSEMBLY_TIME + 5, () -> {
            ItemStack mk1 = station.getInventory().getStackInSlot(ArcReactorStationBlockEntity.SLOT_OUTPUT);
            helper.assertTrue(mk1.is(ModItems.ARC_REACTOR.get()), "Station must assemble Mk I Arc Reactor");
            helper.assertTrue(SuitEnergyHelper.getEnergy(mk1) == SuitEnergyHelper.getMaxEnergy(mk1), "Assembled Mk I reactor must start fully charged");

            // Feed Mk I + Nether Star + Energy Crystal to assemble Mk II New Element Arc Reactor
            station.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_OUTPUT, ItemStack.EMPTY);
            station.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CORE, mk1.copy());
            station.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CATALYST, new ItemStack(Items.NETHER_STAR));
            station.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CRYSTAL, ModItems.ENERGY_CRYSTAL.get().getDefaultInstance());
        });

        helper.runAfterDelay(ArcReactorStationBlockEntity.ASSEMBLY_TIME * 2 + 15, () -> {
            ItemStack mk2 = station.getInventory().getStackInSlot(ArcReactorStationBlockEntity.SLOT_OUTPUT);
            helper.assertTrue(mk2.is(ModItems.ADVANCED_ARC_REACTOR.get()), "Station must upgrade Mk I into New Element Arc Reactor (Mk II)");
            helper.assertFalse(
                    helper.getBlockState(pos).getValue(ArcReactorStationBlock.ACTIVE),
                    "Station should return to idle when assembly finishes"
            );
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void energyStorageBankStoresAndDistributesPower(GameTestHelper helper) {
        BlockPos bankPos = new BlockPos(2, 2, 2);
        BlockPos chargerPos = new BlockPos(3, 2, 2);
        helper.setBlock(bankPos, ModBlocks.ENERGY_STORAGE_BLOCK.get().defaultBlockState());
        helper.setBlock(chargerPos, ModBlocks.CHARGING_STATION.get().defaultBlockState());

        var bankBe = helper.getLevel().getBlockEntity(helper.absolutePos(bankPos));
        var chargerBe = helper.getLevel().getBlockEntity(helper.absolutePos(chargerPos));
        helper.assertTrue(bankBe instanceof EnergyStorageBlockEntity, "EnergyStorageBlockEntity must exist");
        helper.assertTrue(chargerBe instanceof ChargingStationBlockEntity, "Adjacent ChargingStationBlockEntity must exist");

        EnergyStorageBlockEntity bank = (EnergyStorageBlockEntity) bankBe;
        ChargingStationBlockEntity charger = (ChargingStationBlockEntity) chargerBe;

        for (int i = 0; i < 40; i++) {
            bank.getEnergyStorage().receiveEnergy(15_000, false);
        }
        int before = bank.getEnergyStorage().getEnergyStored();
        helper.assertTrue(before >= 600_000, "Capacitor bank must accept FE deposits");

        helper.runAfterDelay(5, () -> {
            int chargerEnergy = charger.getEnergyStorage().getEnergyStored();
            helper.assertTrue(chargerEnergy > 0, "Capacitor bank must push FE into adjacent Charging Station");
            helper.assertTrue(bank.getEnergyStorage().getEnergyStored() < before, "Bank FE must decrease as power transfers");
            helper.assertTrue(
                    helper.getBlockState(bankPos).getValue(EnergyStorageBlock.CHARGE_LEVEL) > 0,
                    "Capacitor bank blockstate CHARGE_LEVEL must reflect stored energy"
            );
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void armorGenerationPresetsAndOverhaulItemsValid(GameTestHelper helper) {
        helper.assertTrue(SuitColorPreset.values().length == 9, "All 9 SuitColorPreset generations must be registered");
        helper.assertTrue(SuitColorPreset.byId("mark_ii") == SuitColorPreset.MARK_II, "mark_ii preset must resolve");
        helper.assertTrue(SuitColorPreset.byId("mark_v") == SuitColorPreset.MARK_V, "mark_v preset must resolve");

        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.ARMOR_STATION.get().defaultBlockState());
        var station = (ArmorStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        helper.assertTrue(station != null, "ArmorStationBlockEntity must exist");

        station.getInventory().setStackInSlot(ArmorStationBlockEntity.SLOT_ARMOR, ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance());
        for (int i = 0; i < SuitColorPreset.values().length; i++) {
            helper.assertTrue(station.cycleColorPreset(), "Preset cycle " + i + " must succeed");
        }
        helper.assertTrue(
                SuitCustomizationHelper.getColorPreset(station.getInventory().getStackInSlot(0)) == SuitColorPreset.CLASSIC,
                "Cycling through all 9 presets must return to CLASSIC"
        );

        helper.assertFalse(ModItems.TITANIUM_ROD.get().getDefaultInstance().isEmpty(), "Titanium rod valid");
        helper.assertFalse(ModItems.ENERGY_CRYSTAL.get().getDefaultInstance().isEmpty(), "Energy crystal valid");
        helper.assertFalse(ModItems.PRECISION_GEAR.get().getDefaultInstance().isEmpty(), "Precision gear valid");
        helper.assertFalse(ModItems.TARGETING_PROCESSOR.get().getDefaultInstance().isEmpty(), "Targeting processor valid");
        helper.assertFalse(ModItems.FOCUSING_LENS.get().getDefaultInstance().isEmpty(), "Focusing lens valid");
        helper.assertFalse(ModItems.UNIBEAM_CORE.get().getDefaultInstance().isEmpty(), "Unibeam core valid");
        helper.assertFalse(ModItems.MAGNETIC_STABILIZER.get().getDefaultInstance().isEmpty(), "Magnetic stabilizer valid");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void arcReactorInputSwapResetsProgressAndSuitStationUpdatesActive(GameTestHelper helper) {
        BlockPos reactorPos = new BlockPos(2, 2, 2);
        BlockPos suitPos = new BlockPos(5, 2, 2);
        helper.setBlock(reactorPos, ModBlocks.ARC_REACTOR_STATION.get().defaultBlockState());
        helper.setBlock(suitPos, ModBlocks.SUIT_ASSEMBLY_STATION.get().defaultBlockState());

        var reactorBe = helper.getLevel().getBlockEntity(helper.absolutePos(reactorPos));
        var suitBe = helper.getLevel().getBlockEntity(helper.absolutePos(suitPos));
        helper.assertTrue(reactorBe instanceof ArcReactorStationBlockEntity, "ArcReactorStationBlockEntity must exist");
        helper.assertTrue(suitBe instanceof SuitAssemblyStationBlockEntity, "SuitAssemblyStationBlockEntity must exist");

        ArcReactorStationBlockEntity reactor = (ArcReactorStationBlockEntity) reactorBe;
        SuitAssemblyStationBlockEntity suit = (SuitAssemblyStationBlockEntity) suitBe;

        // Suit Assembly Station should reflect ACTIVE state synchronously when inputs change
        helper.assertFalse(helper.getBlockState(suitPos).getValue(SuitAssemblyStationBlock.ACTIVE), "Starts inactive");
        for (int i = 0; i < 6; i++) {
            suit.getEnergyStorage().receiveEnergy(8_000, false);
        }
        suit.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE, ModItems.PROTOTYPE_CHESTPLATE.get().getDefaultInstance());
        suit.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_CORE, ModItems.ARC_REACTOR.get().getDefaultInstance());
        suit.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING, ModItems.ARMOR_PLATING.get().getDefaultInstance());
        suit.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ModItems.MAGNETIC_STABILIZER.get().getDefaultInstance());
        helper.assertTrue(helper.getBlockState(suitPos).getValue(SuitAssemblyStationBlock.ACTIVE), "Valid inputs must mark station ACTIVE");

        suit.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ItemStack.EMPTY);
        helper.assertFalse(helper.getBlockState(suitPos).getValue(SuitAssemblyStationBlock.ACTIVE), "Removing ingredient must clear ACTIVE");

        suit.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ModItems.MAGNETIC_STABILIZER.get().getDefaultInstance());
        helper.assertTrue(suit.triggerAssembly(), "Assembly with valid inputs must succeed");
        helper.assertFalse(helper.getBlockState(suitPos).getValue(SuitAssemblyStationBlock.ACTIVE), "Consumed inputs must clear ACTIVE");

        // Arc Reactor Station should keep progress when stack count changes cleanly, but reset when item identity changes
        for (int i = 0; i < 5; i++) {
            reactor.getEnergyStorage().receiveEnergy(4_000, false);
        }
        reactor.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CORE, ModItems.ARC_REACTOR_COMPONENT.get().getDefaultInstance());
        reactor.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CATALYST, new ItemStack(ModItems.MICROPROCESSOR.get(), 2));
        reactor.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CRYSTAL, ModItems.ENERGY_CRYSTAL.get().getDefaultInstance());

        helper.runAfterDelay(10, () -> {
            int progressBefore = reactor.getProgress();
            helper.assertTrue(progressBefore > 0, "Assembly progress should advance");
            reactor.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CATALYST, new ItemStack(ModItems.MICROPROCESSOR.get(), 1));
            helper.assertTrue(reactor.getProgress() == progressBefore, "Adjusting count of same ingredient must preserve progress");

            reactor.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CATALYST, new ItemStack(Items.DIAMOND));
            helper.assertTrue(reactor.getProgress() == 0, "Swapping catalyst item identity must reset progress");
            helper.succeed();
        });
    }
}
