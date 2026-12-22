package com.stark.ironman.gametest;

import com.stark.ironman.IronManMod;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.entity.RepulsorBlastEntity;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.SuitCombatController;
import com.stark.ironman.suit.SuitTargetingHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Automated NeoForge GameTests verifying Milestone 4 Repulsor projectiles, Unibeam beam damage/cooldown,
 * Ground Pound shockwave impact, and crosshair target scanning.
 */
@GameTestHolder(IronManMod.MODID)
@PrefixGameTestTemplate(false)
public class IronManMilestone4Tests {

    @GameTest(template = "empty")
    public static void repulsorFiresConsumesEnergyAndDamagesTarget(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack chest = ModItems.POWERED_CHESTPLATE.get().getDefaultInstance();
        player.setItemSlot(EquipmentSlot.CHEST, chest);

        BlockPos spawnPos = helper.absolutePos(new BlockPos(2, 2, 2));
        player.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, 0.0F, 0.0F);

        Husk target = new Husk(EntityType.HUSK, helper.getLevel());
        target.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 5.5D, 180.0F, 0.0F);
        helper.getLevel().addFreshEntity(target);
        float startHp = target.getHealth();

        // Crosshair scan finds target ahead
        var scan = SuitTargetingHelper.scanCrosshairTarget(player, 24.0D);
        helper.assertTrue(scan != null && scan.target() == target, "Crosshair targeting should detect Husk ahead");

        int energyBefore = SuitEnergyHelper.getEnergy(chest);
        boolean fired = SuitCombatController.fireRepulsor(player);
        helper.assertTrue(fired, "Powered chestplate should fire Repulsor blast");
        helper.assertTrue(SuitEnergyHelper.getEnergy(chest) < energyBefore, "Repulsor must consume suit energy");

        // Verify projectile entity spawned
        var projectiles = helper.getLevel().getEntitiesOfClass(
                RepulsorBlastEntity.class, player.getBoundingBox().inflate(12.0D)
        );
        helper.assertFalse(projectiles.isEmpty(), "Repulsor projectile must spawn in level");

        // Wait a few ticks for bolt to impact Husk
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(target.getHealth() < startHp, "Repulsor bolt should damage Husk on impact");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void unibeamRequiresAdvancedSuitDealsDamageAndSetsCooldown(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.POWERED_CHESTPLATE.get().getDefaultInstance());
        helper.assertFalse(SuitCombatController.activateUnibeam(player), "Stage 2 Powered suit must not fire Unibeam");

        ItemStack advChest = ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance();
        player.setItemSlot(EquipmentSlot.CHEST, advChest);

        BlockPos origin = helper.absolutePos(new BlockPos(2, 2, 2));
        player.moveTo(origin.getX() + 0.5D, origin.getY(), origin.getZ() + 0.5D, 0.0F, 0.0F);

        Husk target = new Husk(EntityType.HUSK, helper.getLevel());
        target.moveTo(origin.getX() + 0.5D, origin.getY(), origin.getZ() + 6.5D, 180.0F, 0.0F);
        helper.getLevel().addFreshEntity(target);
        float hpBefore = target.getHealth();

        int energyBefore = SuitEnergyHelper.getEnergy(advChest);
        boolean activated = SuitCombatController.activateUnibeam(player);
        helper.assertTrue(activated, "Stage 3 Advanced chestplate must activate Unibeam");
        helper.assertTrue(SuitEnergyHelper.getEnergy(advChest) < energyBefore, "Unibeam must consume energy");
        helper.assertTrue(target.getHealth() < hpBefore, "Unibeam must deal damage along chest beam");
        helper.assertTrue(player.getData(ModAttachments.SUIT_STATE).getUnibeamCooldown() > 0, "Unibeam must trigger cooldown");
        helper.assertFalse(SuitCombatController.activateUnibeam(player), "Unibeam cannot fire while on cooldown");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void groundPoundRequiresAirborneAndDealsAreaDamage(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.POWERED_CHESTPLATE.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.POWERED_BOOTS.get().getDefaultInstance());

        BlockPos center = helper.absolutePos(new BlockPos(4, 2, 4));
        player.moveTo(center.getX() + 0.5D, center.getY() + 4.0D, center.getZ() + 0.5D, 0.0F, 0.0F);
        player.setOnGround(false);

        Husk target = new Husk(EntityType.HUSK, helper.getLevel());
        target.moveTo(center.getX() + 2.5D, center.getY(), center.getZ() + 0.5D, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(target);
        float hpBefore = target.getHealth();

        helper.assertTrue(SuitCombatController.activateGroundPound(player), "Airborne player with Powered boots can activate Ground Pound");
        helper.assertTrue(player.getData(ModAttachments.SUIT_STATE).isGroundPounding(), "GroundPound flag should be active");

        // Simulate landing on ground
        player.moveTo(center.getX() + 0.5D, center.getY(), center.getZ() + 0.5D, 0.0F, 0.0F);
        player.setOnGround(true);
        SuitCombatController.tickGroundPound(player);

        helper.assertFalse(player.getData(ModAttachments.SUIT_STATE).isGroundPounding(), "GroundPound flag should clear on impact");
        helper.assertTrue(target.getHealth() < hpBefore, "GroundPound shockwave should damage nearby Husk");

        helper.succeed();
    }
}
