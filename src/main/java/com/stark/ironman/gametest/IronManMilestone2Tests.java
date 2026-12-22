package com.stark.ironman.gametest;

import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Automated NeoForge GameTests verifying Milestone 2 energy distribution, Arc Reactor generation,
 * item/block FE capabilities, and Charging Station mechanics.
 */
@GameTestHolder(IronManMod.MODID)
@PrefixGameTestTemplate(false)
public class IronManMilestone2Tests {

    @GameTest(template = "empty")
    public static void arcReactorGeneratesAndDistributesToArmorSlots(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);

        ItemStack helmet = new ItemStack(ModItems.POWERED_HELMET.get());
        ItemStack chest = new ItemStack(ModItems.POWERED_CHESTPLATE.get());
        ItemStack legs = new ItemStack(ModItems.POWERED_LEGGINGS.get());
        ItemStack boots = new ItemStack(ModItems.POWERED_BOOTS.get());

        // Start uncharged to verify generation + distribution
        SuitEnergyHelper.setEnergy(helmet, 0);
        SuitEnergyHelper.setEnergy(chest, 0);
        SuitEnergyHelper.setEnergy(legs, 0);
        SuitEnergyHelper.setEnergy(boots, 0);

        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        player.setItemSlot(EquipmentSlot.FEET, boots);

        // Tick chestplate multiple times
        for (int i = 0; i < 40; i++) {
            chest.inventoryTick(helper.getLevel(), player, 0, false);
        }

        helper.assertTrue(SuitEnergyHelper.getEnergy(helmet) > 0, "Chestplate should distribute energy to helmet");
        helper.assertTrue(SuitEnergyHelper.getEnergy(legs) > 0, "Chestplate should distribute energy to leggings");
        helper.assertTrue(SuitEnergyHelper.getEnergy(boots) > 0, "Chestplate should distribute energy to boots");

        // Removing the Arc Reactor stops generation and power check
        SuitEnergyHelper.setReactorTier(chest, 0);
        SuitEnergyHelper.setEnergy(chest, 5_000);
        helper.assertFalse(SuitEnergyHelper.hasSuitPower(player, 100), "Powered suit without Arc Reactor must not report active power");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chargingStationChargesArmorAndAppliesUpgrades(GameTestHelper helper) {
        BlockPos stationPos = new BlockPos(2, 2, 2);
        helper.setBlock(stationPos, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        BlockPos worldPos = helper.absolutePos(stationPos);

        var be = helper.getLevel().getBlockEntity(worldPos);
        helper.assertTrue(be instanceof ChargingStationBlockEntity, "BlockEntity must be ChargingStationBlockEntity");
        ChargingStationBlockEntity station = (ChargingStationBlockEntity) be;

        IEnergyStorage blockEnergy = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, worldPos, null);
        helper.assertTrue(blockEnergy != null, "Charging station must expose FE block capability");
        int accepted = blockEnergy.receiveEnergy(50_000, false);
        helper.assertTrue(accepted > 0, "Charging station should accept external FE");

        ItemStack unchargedBoots = new ItemStack(ModItems.POWERED_BOOTS.get());
        SuitEnergyHelper.setEnergy(unchargedBoots, 0);
        station.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_FEET, unchargedBoots);

        ItemStack unchargedChest = new ItemStack(ModItems.POWERED_CHESTPLATE.get());
        SuitEnergyHelper.setReactorTier(unchargedChest, 1);
        SuitEnergyHelper.setEnergy(unchargedChest, 0);
        station.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_CHEST, unchargedChest);
        station.getInventory().setStackInSlot(
                ChargingStationBlockEntity.SLOT_UPGRADE_FUEL,
                new ItemStack(ModItems.REACTOR_CAPACITY_UPGRADE.get())
        );

        helper.runAfterDelay(5, () -> {
            ItemStack dockedBoots = station.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_FEET);
            ItemStack dockedChest = station.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST);
            helper.assertTrue(SuitEnergyHelper.getEnergy(dockedBoots) > 0, "Charging station should charge docked boots");
            helper.assertTrue(SuitEnergyHelper.getCapacityUpgrades(dockedChest) == 1, "Charging station should install capacity upgrade onto chestplate");
            helper.assertTrue(
                    SuitEnergyHelper.getMaxEnergy(dockedChest) > SuitEnergyHelper.getMaxEnergy(new ItemStack(ModItems.POWERED_CHESTPLATE.get())),
                    "Capacity upgrade should increase chestplate max energy"
            );
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void itemEnergyCapabilitiesExposed(GameTestHelper helper) {
        ItemStack reactor = new ItemStack(ModItems.ARC_REACTOR.get());
        IEnergyStorage reactorCap = reactor.getCapability(Capabilities.EnergyStorage.ITEM);
        helper.assertTrue(reactorCap != null && reactorCap.canExtract(), "Arc Reactor item must expose extractable FE capability");

        ItemStack chest = ModItems.POWERED_CHESTPLATE.get().getDefaultInstance();
        IEnergyStorage chestCap = chest.getCapability(Capabilities.EnergyStorage.ITEM);
        helper.assertTrue(chestCap != null && chestCap.getEnergyStored() > 0, "Default Powered Chestplate should carry FE capability");

        helper.succeed();
    }
}
