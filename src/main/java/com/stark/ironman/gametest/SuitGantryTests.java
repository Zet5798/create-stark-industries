package com.stark.ironman.gametest;

import com.mojang.authlib.GameProfile;
import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.UUID;

/** Exercise the real world ticker and player query, without calling tryStartSequence. */
@GameTestHolder(IronManMod.MODID)
@PrefixGameTestTemplate(false)
public class SuitGantryTests {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final ArmorItem.Type[] TYPES = {
            ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS
    };

    @GameTest(template = "empty", timeoutTicks = 470)
    public static void oneSwapPerVisit(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        for (int i = 0; i < SLOTS.length; i++) {
            rig.player.setItemSlot(SLOTS[i], namedPiece(IronManSuitTier.MARK_II, i));
            rig.pad.getInventory().setStackInSlot(i, namedPiece(IronManSuitTier.POWERED, i));
        }
        // A capability obtained before locking must respect all transfer phases.
        for (int tick : new int[]{5, 16, 34, 52, 74, 90}) {
            rig.at(tick, () -> {
                helper.assertTrue(rig.pad.getPhase() != Phase.IDLE, "Walk-on did not start or ended early");
                for (boolean simulate : new boolean[]{true, false}) {
                    helper.assertTrue(rig.handler.extractItem(0, 1, simulate).isEmpty(),
                            "Automation extracted armor during " + rig.pad.getPhase());
                }
            });
        }
        rig.at(112, () -> {
            rig.checkSwap(1, IronManSuitTier.POWERED, IronManSuitTier.MARK_II);
            helper.assertFalse(rig.handler.extractItem(0, 1, true).isEmpty(), "Idle automation stayed locked");
            var saved = rig.pad.saveWithoutMetadata(helper.getLevel().registryAccess());
            var copy = new SuitGantryPlatformBlockEntity(rig.pos, rig.pad.getBlockState());
            copy.loadWithComponents(saved, helper.getLevel().registryAccess());
            helper.assertTrue(copy.isWaitingForPadExit(), "Lost occupied state on reload");
            saved.remove("WaitingForPadExit");
            saved.putInt("ExitCooldown", 12);
            copy.loadWithComponents(saved, helper.getLevel().registryAccess());
            helper.assertTrue(copy.isWaitingForPadExit(), "Legacy cooldown failed to migrate");
        });
        rig.at(300, () -> {
            rig.checkSwap(1, IronManSuitTier.POWERED, IronManSuitTier.MARK_II);
            rig.pad.setAutoTriggerEnabled(false);
            rig.move(2);
        });
        rig.at(308, () -> {
            helper.assertFalse(rig.pad.isWaitingForPadExit(), "Exit missed while auto disabled");
            rig.pad.setAutoTriggerEnabled(true);
            rig.move(0);
        });
        rig.at(425, () -> {
            rig.checkSwap(2, IronManSuitTier.MARK_II, IronManSuitTier.POWERED);
            rig.finish();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 460)
    public static void stripWaitsForExitButAcceptsFreshPulse(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        rig.player.setShiftKeyDown(true);
        rig.player.setItemSlot(EquipmentSlot.HEAD, namedPiece(IronManSuitTier.POWERED, 0));
        rig.at(6, () -> {
            helper.assertTrue(rig.pad.isStripMode(), "Sneaking should remove armor");
            for (boolean simulate : new boolean[]{true, false}) {
                var incoming = namedPiece(IronManSuitTier.MARK_II, 0);
                helper.assertTrue(rig.handler.insertItem(0, incoming, simulate).getCount() == 1,
                        "Automation occupied the strip destination during locking");
            }
        });
        rig.at(55, () -> {
            rig.player.setShiftKeyDown(false);
            rig.pad.setAutoTriggerEnabled(false);
        });
        rig.at(65, () -> rig.pad.setAutoTriggerEnabled(true));
        rig.at(160, () -> {
            rig.checkIdle(1);
            helper.assertTrue(rig.player.getItemBySlot(EquipmentSlot.HEAD).isEmpty(),
                    "Releasing sneak or toggling auto should not re-equip");
            rig.pad.onRedstoneSignalChanged(true);
            helper.assertTrue(rig.pad.getPhase() == Phase.LOCKING, "Fresh pulse should bypass the exit requirement");
        });
        rig.at(225, () -> {
            // Leave a valid replacement available. A duplicate high signal must not equip it.
            var extra = namedPiece(IronManSuitTier.MARK_II, 0);
            helper.assertTrue(rig.handler.insertItem(0, extra, false).isEmpty(), "Idle automation cannot insert");
            rig.pad.onRedstoneSignalChanged(true);
        });
        rig.at(310, () -> {
            rig.checkIdle(2);
            helper.assertTrue(rig.player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.POWERED_HELMET.get()),
                    "Pulse did not equip the returned helmet");
            rig.finish();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 230)
    public static void sharedGantryWaitsForClearPad(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        rig.pad.setOwnerUuid(null);
        rig.pad.getInventory().setStackInSlot(0, namedPiece(IronManSuitTier.POWERED, 0));
        rig.player.setItemSlot(EquipmentSlot.HEAD, namedPiece(IronManSuitTier.MARK_II, 0));
        rig.at(60, () -> {
            rig.checkIdle(1);
            rig.second = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "GantryGuest"));
            rig.second.setPos(rig.player.getX(), rig.player.getY(), rig.player.getZ());
            helper.getLevel().addNewPlayer(rig.second);
            rig.move(2);
        });
        rig.at(155, () -> {
            rig.checkIdle(1);
            helper.assertTrue(rig.second.getItemBySlot(EquipmentSlot.HEAD).isEmpty(),
                    "A second player must not receive displaced gear until the pad clears");
            rig.second.setPos(rig.pos.getX() + 2.5D, rig.player.getY(), rig.player.getZ());
        });
        rig.at(165, () -> {
            helper.assertFalse(rig.pad.isWaitingForPadExit(), "Empty shared pad should rearm");
            rig.finish();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 130)
    public static void missingSourceDoesNotSwitchBays(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        BlockPos source = new BlockPos(4, 2, 3);
        helper.setBlock(source, ModBlocks.CHARGING_STATION.get());
        var bay = (ChargingStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(source));
        bay.getInventory().setStackInSlot(0, namedPiece(IronManSuitTier.POWERED, 0));
        bay.getInventory().setStackInSlot(3, namedPiece(IronManSuitTier.POWERED, 3));
        rig.at(35, () -> {
            helper.assertTrue(rig.player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.POWERED_BOOTS.get()),
                    "Boots should already be equipped before removing the source");
            helper.setBlock(source, Blocks.AIR);
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(helper.absolutePos(source)).inflate(1.0D),
                    item -> ItemStack.matches(item.getItem(), namedPiece(IronManSuitTier.POWERED, 0)));
            helper.assertTrue(drops.size() == 1, "Removed bay must drop exactly one remaining helmet");
            BlockPos alternate = new BlockPos(2, 2, 3);
            helper.setBlock(alternate, ModBlocks.CHARGING_STATION.get());
            var other = (ChargingStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(alternate));
            other.getInventory().setStackInSlot(0, namedPiece(IronManSuitTier.MARK_II, 0));
        });
        rig.at(105, () -> {
            rig.checkIdle(1);
            helper.assertTrue(rig.player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                    && rig.pad.countStoredPieces() == 0, "A removed source must not trigger a replacement transfer");
            rig.finish();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 105)
    public static void playerRemovalDuringTransfer(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        for (int i = 0; i < SLOTS.length; i++) {
            rig.pad.getInventory().setStackInSlot(i, namedPiece(IronManSuitTier.POWERED, i));
        }
        rig.at(35, () -> {
            helper.assertTrue(rig.pad.getPhase() == Phase.LEGS, "Expected only the boots to have transferred");
            rig.removePlayer();
        });
        rig.at(80, () -> {
            rig.checkIdle(1);
            helper.assertFalse(rig.pad.isWaitingForPadExit(), "Absent player should no longer hold the pad");
            for (int i = 0; i < SLOTS.length; i++) {
                var worn = rig.player.getItemBySlot(SLOTS[i]);
                var stored = rig.pad.getInventory().getStackInSlot(i);
                boolean moved = SLOTS[i] == EquipmentSlot.FEET;
                helper.assertTrue(ItemStack.matches(moved ? worn : stored, namedPiece(IronManSuitTier.POWERED, i))
                        && (moved ? stored : worn).isEmpty(), "Missing or duplicated piece " + SLOTS[i]);
            }
            rig.finish();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 140)
    public static void leaveAndReturnDuringRetraction(GameTestHelper helper) {
        Rig rig = new Rig(helper);
        rig.player.setItemSlot(EquipmentSlot.HEAD, namedPiece(IronManSuitTier.MARK_II, 0));
        rig.pad.getInventory().setStackInSlot(0, namedPiece(IronManSuitTier.POWERED, 0));
        rig.at(32, () -> {
            helper.assertTrue(rig.pad.getPhase() == Phase.RETRACTING, "Expected arms to retract");
            rig.move(2);
        });
        rig.at(38, () -> {
            helper.assertFalse(rig.pad.isWaitingForPadExit(), "Exit during retraction went unnoticed");
            var saved = rig.pad.saveWithoutMetadata(helper.getLevel().registryAccess());
            rig.pad.loadWithComponents(saved, helper.getLevel().registryAccess());
            helper.assertFalse(rig.pad.isWaitingForPadExit(), "Reload lost the exit during retraction");
            rig.move(0);
        });
        rig.at(105, () -> {
            rig.checkIdle(2);
            helper.assertTrue(rig.player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.MARK_II_HELMET.get()),
                    "Returning during retraction should start one new swap once idle");
            rig.finish();
        });
    }

    @GameTest(template = "empty")
    public static void gantryDisplayTracksAccessibleSupply(GameTestHelper helper) {
        if (IronManMod.isCreateLoaded()) {
            com.stark.ironman.compat.create.GantryDisplayChecks.verifySupply(helper);
        } else {
            helper.succeed();
        }
    }

    @GameTest(template = "empty")
    public static void gantryDisplayTracksPowerAndTransfers(GameTestHelper helper) {
        if (IronManMod.isCreateLoaded()) {
            com.stark.ironman.compat.create.GantryDisplayChecks.verifyTransfer(helper);
        } else {
            helper.succeed();
        }
    }

    private static ItemStack namedPiece(IronManSuitTier tier, int index) {
        var stack = ModItems.SUIT_SETS.get(tier).get(TYPES[index]).get().getDefaultInstance();
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(tier.name() + "-" + index));
        return stack;
    }

    private static final class Rig {
        final GameTestHelper helper;
        final BlockPos pos;
        final SuitGantryPlatformBlockEntity pad;
        final IItemHandler handler;
        final FakePlayer player;
        FakePlayer second;
        final int initialEnergy;

        Rig(GameTestHelper helper) {
            this.helper = helper;
            BlockPos relative = new BlockPos(3, 2, 3);
            helper.setBlock(relative, ModBlocks.SUIT_GANTRY_PLATFORM.get());
            pos = helper.absolutePos(relative);
            var level = helper.getLevel();
            pad = (SuitGantryPlatformBlockEntity) level.getBlockEntity(pos);
            handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.NORTH);
            helper.assertTrue(handler != null, "Missing gantry item handler");
            int target = Math.max(10_000, 2 * IronManConfig.getGantryEnergyCost());
            while (pad.getEnergyStorage().getEnergyStored() < target) {
                helper.assertTrue(pad.getEnergyStorage().receiveEnergy(10_000, false) > 0, "Cannot power gantry");
            }
            initialEnergy = pad.getEnergyStorage().getEnergyStored();
            player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "GantryTest"));
            player.setGameMode(GameType.SURVIVAL);
            player.setNoGravity(true);
            player.getData(ModAttachments.SUIT_STATE).setJarvisEnabled(false);
            pad.setOwnerUuid(player.getUUID());
            move(0);
            level.addNewPlayer(player);
            at(3, () -> helper.assertTrue(level.getEntitiesOfClass(FakePlayer.class, new AABB(pos)).contains(player),
                    "Test player missing from the pad's entity query"));
        }

        void move(int offset) {
            player.setPos(pos.getX() + 0.5D + offset, pos.getY() + 0.1875D, pos.getZ() + 0.5D);
        }

        void at(int tick, Runnable check) {
            helper.runAfterDelay(tick, () -> {
                try {
                    check.run();
                } catch (RuntimeException | AssertionError failure) {
                    removePlayer();
                    throw failure;
                }
            });
        }

        void checkIdle(int starts) {
            helper.assertTrue(pad.getPhase() == Phase.IDLE, "Unexpected extra cycle " + pad.getPhase());
            helper.assertTrue(pad.getEnergyStorage().getEnergyStored() == initialEnergy - starts * IronManConfig.getGantryEnergyCost(),
                    "Expected exactly " + starts + " energy charges");
        }

        void checkSwap(int starts, IronManSuitTier worn, IronManSuitTier stored) {
            checkIdle(starts);
            for (int i = 0; i < SLOTS.length; i++) {
                helper.assertTrue(ItemStack.matches(player.getItemBySlot(SLOTS[i]), namedPiece(worn, i)),
                        "Unexpected worn armor in " + SLOTS[i]);
                helper.assertTrue(ItemStack.matches(pad.getInventory().getStackInSlot(i), namedPiece(stored, i)),
                        "Unexpected stored armor in " + SLOTS[i]);
            }
        }

        void removePlayer() {
            if (!player.isRemoved()) {
                helper.getLevel().removePlayerImmediately(player, Entity.RemovalReason.DISCARDED);
            }
            if (second != null) {
                helper.getLevel().removePlayerImmediately(second, Entity.RemovalReason.DISCARDED);
            }
        }

        void finish() {
            removePlayer();
            helper.succeed();
        }
    }
}
