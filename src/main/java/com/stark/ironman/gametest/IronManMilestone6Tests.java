package com.stark.ironman.gametest;

import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ArmorStationBlockEntity;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.network.SuitStateSyncPayload;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.HelmetStyle;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import com.stark.ironman.suit.SuitStateAttachment;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Automated NeoForge GameTests verifying Milestone 6 armor customization station,
 * color/style/HUD toggles, modular upgrade slot caps & stat bonuses, and multiplayer state codecs.
 */
@GameTestHolder(IronManMod.MODID)
@PrefixGameTestTemplate(false)
public class IronManMilestone6Tests {

    @GameTest(template = "empty")
    public static void armorStationCustomizesAndInstallsModularUpgrades(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.ARMOR_STATION.get().defaultBlockState());
        BlockPos absPos = helper.absolutePos(pos);

        var be = helper.getLevel().getBlockEntity(absPos);
        helper.assertTrue(be instanceof ArmorStationBlockEntity, "ArmorStationBlockEntity must exist");
        ArmorStationBlockEntity station = (ArmorStationBlockEntity) be;

        // Place Powered Helmet (2 upgrade slots)
        ItemStack helmet = ModItems.POWERED_HELMET.get().getDefaultInstance();
        station.getInventory().setStackInSlot(ArmorStationBlockEntity.SLOT_ARMOR, helmet);

        helper.assertTrue(station.cycleColorPreset(), "Color preset should cycle");
        helper.assertTrue(
                SuitCustomizationHelper.getColorPreset(station.getInventory().getStackInSlot(0)) == SuitColorPreset.STEALTH,
                "First cycle from CLASSIC should select STEALTH"
        );
        helper.assertTrue(station.cycleHelmetStyle(), "Helmet style should cycle");
        helper.assertTrue(
                SuitCustomizationHelper.getHelmetStyle(station.getInventory().getStackInSlot(0)) == HelmetStyle.ANGULAR,
                "First style cycle should select ANGULAR"
        );
        helper.assertTrue(station.toggleCompactHud(), "Compact HUD toggle should succeed on helmet");
        helper.assertTrue(
                SuitCustomizationHelper.isCompactHud(station.getInventory().getStackInSlot(0)),
                "Compact HUD flag should toggle true"
        );

        // Install 2 capacity modules into Powered Chestplate and reject a 3rd (max = 2)
        ItemStack chest = ModItems.POWERED_CHESTPLATE.get().getDefaultInstance();
        int baseMax = SuitEnergyHelper.getMaxEnergy(chest);
        station.getInventory().setStackInSlot(ArmorStationBlockEntity.SLOT_ARMOR, chest);

        station.getInventory().setStackInSlot(
                ArmorStationBlockEntity.SLOT_MODULE,
                new ItemStack(ModItems.UPGRADE_ENERGY_CAPACITY.get(), 3)
        );
        helper.assertTrue(station.installSlottedModule(), "Module 1 should install");
        helper.assertTrue(station.installSlottedModule(), "Module 2 should install");
        helper.assertFalse(station.installSlottedModule(), "Module 3 should be rejected at Powered 2-slot cap");

        ItemStack upgradedChest = station.getInventory().getStackInSlot(ArmorStationBlockEntity.SLOT_ARMOR);
        helper.assertTrue(
                SuitEnergyHelper.getMaxEnergy(upgradedChest) == baseMax + 300_000,
                "Two energy capacity modules must add 300,000 FE capacity"
        );

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void modularUpgradesAffectPlayerSuitMultipliers(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack chest = ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance();
        ItemStack boots = ModItems.ADVANCED_BOOTS.get().getDefaultInstance();
        SuitCustomizationHelper.installUpgrade(chest, com.stark.ironman.suit.SuitUpgradeType.WEAPON_DAMAGE);
        SuitCustomizationHelper.installUpgrade(boots, com.stark.ironman.suit.SuitUpgradeType.FLIGHT_EFFICIENCY);

        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.FEET, boots);

        // Partial suit must NOT unlock modular armor multipliers
        helper.assertTrue(
                Math.abs(SuitCustomizationHelper.getWeaponDamageMultiplier(player) - 1.0F) < 0.001F,
                "Partial suit must not grant weapon damage module multiplier"
        );
        helper.assertTrue(
                Math.abs(SuitCustomizationHelper.getFlightEfficiencyMultiplier(player) - 1.0F) < 0.001F,
                "Partial suit must not grant flight efficiency module multiplier"
        );

        // Complete 4/4 suit unlocks modular armor multipliers
        player.setItemSlot(EquipmentSlot.HEAD, ModItems.ADVANCED_HELMET.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.ADVANCED_LEGGINGS.get().getDefaultInstance());

        helper.assertTrue(
                SuitCustomizationHelper.getWeaponDamageMultiplier(player) > 1.15F,
                "Full suit must activate weapon damage module multiplier"
        );
        helper.assertTrue(
                SuitCustomizationHelper.getFlightEfficiencyMultiplier(player) < 0.90F,
                "Full suit must activate flight efficiency energy discount"
        );
        helper.assertTrue(
                SuitCustomizationHelper.getFlightSpeedBonusMultiplier(player) > 1.05F,
                "Full suit must activate flight efficiency speed bonus"
        );

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void multiplayerSuitStateSyncCodecRoundTripsCleanly(GameTestHelper helper) {
        SuitStateAttachment original = new SuitStateAttachment();
        original.setFlightActive(true);
        original.setHoverMode(false);
        original.setSpeedTier(SuitStateAttachment.SPEED_SUPERSONIC);
        original.setUnibeamCooldown(145);
        original.triggerRepulsorFlash(false);
        original.triggerUnibeamFlash();
        original.setSelectedWeapon(2);
        original.setLockedTargetEntityId(42);
        original.setHudEnabled(false);

        SuitStateSyncPayload payload = new SuitStateSyncPayload(77, original);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SuitStateSyncPayload.STREAM_CODEC.encode(buf, payload);
        SuitStateSyncPayload decoded = SuitStateSyncPayload.STREAM_CODEC.decode(buf);

        helper.assertTrue(decoded.playerId() == 77, "Player ID must round-trip");
        helper.assertTrue(decoded.state().isFlightActive(), "Flight active must round-trip");
        helper.assertFalse(decoded.state().isHoverMode(), "Hover mode must round-trip");
        helper.assertTrue(decoded.state().getSpeedTier() == SuitStateAttachment.SPEED_SUPERSONIC, "Speed tier must round-trip");
        helper.assertTrue(decoded.state().getUnibeamCooldown() == 145, "Unibeam cooldown must round-trip");
        helper.assertTrue(decoded.state().getRepulsorFlashTicks() == 8, "Repulsor flash ticks must round-trip");
        helper.assertFalse(decoded.state().isRepulsorRightHand(), "Repulsor active hand must round-trip");
        helper.assertTrue(decoded.state().getUnibeamFlashTicks() == 12, "Unibeam flash ticks must round-trip");
        helper.assertTrue(decoded.state().getSelectedWeapon() == 2, "Selected weapon must round-trip");
        helper.assertTrue(decoded.state().getLockedTargetEntityId() == 42, "Locked target must round-trip");
        helper.assertFalse(decoded.state().isHudEnabled(), "HUD enabled must round-trip");

        SuitStateAttachment charging = new SuitStateAttachment();
        charging.beginUnibeamCharge();
        FriendlyByteBuf buf2 = new FriendlyByteBuf(Unpooled.buffer());
        SuitStateSyncPayload.STREAM_CODEC.encode(buf2, new SuitStateSyncPayload(78, charging));
        SuitStateSyncPayload decoded2 = SuitStateSyncPayload.STREAM_CODEC.decode(buf2);
        helper.assertTrue(decoded2.state().getUnibeamChargeTicks() == 1, "Unibeam charge ticks must round-trip");

        helper.succeed();
    }
}
