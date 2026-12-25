package com.stark.ironman.compat.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlock;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;

import java.util.ArrayList;
import java.util.List;

/** Server-side checks that drive Create's actual link, target and flap text. */
public final class GantryDisplayChecks {
    private final GameTestHelper helper;
    private final SuitGantryPlatformBlockEntity pad;
    private final DisplayLinkBlockEntity link;
    private final FlapDisplayBlockEntity board;
    private final DisplaySource source;

    private GantryDisplayChecks(GameTestHelper helper) {
        this.helper = helper;
        BlockPos pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos, ModBlocks.SUIT_GANTRY_PLATFORM.get());
        pad = (SuitGantryPlatformBlockEntity) helper.getBlockEntity(pos);
        helper.setBlock(pos.south(), AllBlocks.DISPLAY_LINK.getDefaultState()
                .setValue(DisplayLinkBlock.FACING, Direction.SOUTH));
        link = (DisplayLinkBlockEntity) helper.getBlockEntity(pos.south());
        helper.assertTrue(link.getSourcePosition().equals(pad.getBlockPos()), "Link must face the platform");
        source = DisplaySource.get(IronManMod.id("gantry_status"));
        helper.assertTrue(source != null && DisplaySource.getAll(helper.getLevel(), pad.getBlockPos()).contains(source),
                "Missing gantry_status association");
        helper.assertTrue(source.getPassiveRefreshTicks() <= SuitGantryPlatformBlockEntity.BASE_LOCKING_TICKS,
                "Refresh interval skips the locking stage");

        for (int x = 1; x <= 5; x++) {
            helper.setBlock(new BlockPos(x, 2, 1), AllBlocks.DISPLAY_BOARD.getDefaultState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        }
        board = (FlapDisplayBlockEntity) helper.getBlockEntity(new BlockPos(5, 2, 1));
        board.updateControllerStatus();
        board.tick(); // Allow initial kinetic validation before supplying the test speed.
        board.setSpeed(64);
        board.tick();
        helper.assertTrue(board.isController && board.isRunning, "Display Board must be powered");
        link.target(board.getBlockPos());
        link.activeSource = source;
    }

    private void expect(String first, int comparator) {
        int energy = pad.getEnergyStorage().getEnergyStored();
        for (int i = 0; i < source.getPassiveRefreshTicks(); i++) {
            link.tick();
        }
        Component row = board.getLines().getFirst().getSections().getFirst().getText();
        helper.assertTrue(row != null && first.equals(row.getString()), "Expected " + first + ", got " + row);
        var single = source.provideText(new DisplayLinkContext(helper.getLevel(), link), new DisplayTargetStats(1, 32, null));
        helper.assertTrue(single.size() == 1 && single.getFirst().getString().equals(first), "Single-row mismatch");
        helper.assertTrue(pad.getAnalogOutput() == comparator, "Wrong comparator during " + first);
        helper.assertTrue(pad.getEnergyStorage().getEnergyStored() == energy, "Reading the display consumed FE");
    }

    private void expectCompact(int width, String status, String detail) {
        var rows = source.provideText(new DisplayLinkContext(helper.getLevel(), link),
                new DisplayTargetStats(2, width, null));
        helper.assertTrue(rows.size() == 2 && status.equals(rows.getFirst().getString())
                && detail.equals(rows.getLast().getString()), "Unexpected compact display " + rows);
    }

    private void tickPad(int ticks) {
        for (int i = 0; i < ticks; i++) {
            SuitGantryPlatformBlockEntity.serverTick(helper.getLevel(), pad.getBlockPos(), pad.getBlockState(), pad);
        }
    }

    public static void verifySupply(GameTestHelper helper) {
        var rig = new GantryDisplayChecks(helper);
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        var stranger = helper.makeMockPlayer(GameType.SURVIVAL);
        var pad = rig.pad;
        BlockPos pos = pad.getBlockPos();
        var level = helper.getLevel();
        for (int i = 0; i < 10; i++) {
            pad.getEnergyStorage().receiveEnergy(10_000, false);
        }
        rig.expect("Empty", 0);
        level.setBlockAndUpdate(pos.east(), ModBlocks.CHARGING_STATION.get().defaultBlockState());
        var east = (ChargingStationBlockEntity) level.getBlockEntity(pos.east());
        east.setOwnerUuid(owner.getUUID());
        east.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_REACTOR, new ItemStack(ModItems.ARC_REACTOR.get()));
        east.getInventory().setStackInSlot(0, new ItemStack(ModItems.POWERED_HELMET.get()));
        rig.expect("Empty", 0); // Unclaimed pad cannot advertise a private bay.
        pad.setOwnerUuid(owner.getUUID());
        rig.expect("Ready - East 1/4", 0);
        rig.expectCompact(4, "E1/4", "100k");
        rig.expectCompact(8, "East 1/4", "FE 100k");
        helper.assertFalse(pad.tryStartSequence(level, stranger, false), "Bystander triggered owned pad");
        helper.assertFalse(pad.tryStartSequence(level, stranger, true), "Bystander started return");
        level.setBlockAndUpdate(pos.west(), ModBlocks.CHARGING_STATION.get().defaultBlockState());
        var west = (ChargingStationBlockEntity) level.getBlockEntity(pos.west());
        west.getInventory().setStackInSlot(1, new ItemStack(ModItems.ADVANCED_CHESTPLATE.get()));
        west.getInventory().setStackInSlot(3, new ItemStack(ModItems.ADVANCED_BOOTS.get()));
        pad.cyclePreferredAdjacentStation(owner);
        rig.expect("Ready - East 1/4", 0);
        pad.cyclePreferredAdjacentStation(owner);
        rig.expect("Ready - West 2/4", 0);
        var tooltip = new ArrayList<Component>();
        ((IHaveGoggleInformation) pad).addToGoggleTooltip(tooltip, false);
        helper.assertTrue(tooltip.stream().flatMap(line -> line.getSiblings().stream())
                .anyMatch(part -> part.getContents() instanceof TranslatableContents text
                        && text.getKey().equals("tooltip.ironman.goggles.gantry_linked_bay")
                        && "WEST".equals(text.getArgs()[0]) && Integer.valueOf(2).equals(text.getArgs()[2])),
                "Goggles must show the board's bay and piece count");

        pad.getInventory().setStackInSlot(2, new ItemStack(ModItems.POWERED_LEGGINGS.get()));
        rig.expect("Ready - Local 1/4", 1);
        pad.getInventory().setStackInSlot(2, ItemStack.EMPTY);
        rig.expect("Ready - West 2/4", 0);
        var saved = pad.saveWithoutMetadata(level.registryAccess());
        pad.loadWithComponents(saved, level.registryAccess());
        rig.expect("Ready - West 2/4", 0);
        west.setOwnerUuid(stranger.getUUID());
        rig.expect("Ready - East 1/4", 0);
        west.setOwnerUuid(owner.getUUID());
        rig.expect("Ready - West 2/4", 0);
        level.setBlockAndUpdate(pos.west(), Blocks.AIR.defaultBlockState());
        rig.expect("Ready - East 1/4", 0);
        east.getInventory().setStackInSlot(0, ItemStack.EMPTY);
        rig.expect("Empty", 0);
        helper.succeed();
    }

    public static void verifyTransfer(GameTestHelper helper) {
        var rig = new GantryDisplayChecks(helper);
        var pad = rig.pad;
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = pad.getBlockPos();
        player.setPos(pos.getX() + 0.5, pos.getY() + 0.1875, pos.getZ() + 0.5);
        pad.setOwnerUuid(player.getUUID());
        pad.getInventory().setStackInSlot(1, new ItemStack(ModItems.POWERED_CHESTPLATE.get()));
        int cost = IronManConfig.getGantryEnergyCost();
        if (cost > 0) {
            rig.expect(IronManConfig.allowGantryBackupUnpowered() ? "Slow backup" : "Needs power", 1);
        }
        for (int i = 0; i < 10; i++) {
            pad.getEnergyStorage().receiveEnergy(cost - pad.getEnergyStorage().getEnergyStored(), false);
        }
        rig.expect("Ready - Local 1/4", 1);
        helper.assertTrue(pad.tryStartSequence(helper.getLevel(), player, false), "Could not start equip");
        rig.expect("Equipping - Locking", 15);
        rig.tickPad(pad.getCurrentStageDuration());
        rig.expect("Equipping - Chest", 15);
        player.setPos(pos.getX() + 4, pos.getY(), pos.getZ());
        rig.tickPad(1);
        rig.expect("Equipping - Retracting", 15);
        rig.expectCompact(4, "+Ret", "FE 0");
        rig.expectCompact(8, "+Retract", "FE 0");
        rig.tickPad(pad.getCurrentStageDuration());
        helper.assertTrue(pad.countStoredPieces() == 1, "Abort lost the chestplate");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.POWERED_HELMET.get()));
        player.setPos(pos.getX() + 0.5, pos.getY() + 0.1875, pos.getZ() + 0.5);
        boolean canReturn = cost == 0 || IronManConfig.allowGantryBackupUnpowered();
        helper.assertTrue(pad.tryStartSequence(helper.getLevel(), player, true) == canReturn, "Power policy mismatch");
        if (canReturn) {
            rig.tickPad(pad.getCurrentStageDuration());
            rig.expect("Stripping - Head", 15);
            helper.assertTrue(pad.isBackupSlowMode() == (cost > 0), "Unexpected return speed");
        } else {
            rig.expect("Needs power", 1);
        }
        helper.succeed();
    }
}
