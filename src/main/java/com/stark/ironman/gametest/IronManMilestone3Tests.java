package com.stark.ironman.gametest;

import com.stark.ironman.IronManMod;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.SuitFlightController;
import com.stark.ironman.suit.SuitStateAttachment;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Automated NeoForge GameTests verifying Milestone 3 flight eligibility, energy drain,
 * directional thrust physics, and low-energy controlled auto-descent.
 */
@GameTestHolder(IronManMod.MODID)
@PrefixGameTestTemplate(false)
public class IronManMilestone3Tests {

    @GameTest(template = "empty")
    public static void prototypeCannotFlyWhilePoweredCan(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setItemSlot(EquipmentSlot.CHEST, ModItems.PROTOTYPE_CHESTPLATE.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.PROTOTYPE_BOOTS.get().getDefaultInstance());
        helper.assertTrue(SuitFlightController.getFlightSuitTier(player).isEmpty(), "Prototype suit must not unlock flight");

        player.setItemSlot(EquipmentSlot.CHEST, ModItems.POWERED_CHESTPLATE.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.POWERED_BOOTS.get().getDefaultInstance());
        helper.assertTrue(
                SuitFlightController.getFlightSuitTier(player).orElse(null) == IronManSuitTier.POWERED,
                "Powered chestplate + boots must unlock flight"
        );

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void flightConsumesEnergyAndAutoDescendsWhenDepleted(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);

        ItemStack chest = ModItems.POWERED_CHESTPLATE.get().getDefaultInstance();
        ItemStack boots = ModItems.POWERED_BOOTS.get().getDefaultInstance();
        SuitEnergyHelper.setReactorTier(chest, 0); // Disable regeneration so energy strictly drains
        SuitEnergyHelper.setEnergy(chest, 500);
        // Temporarily keep reactor tier 1 during flight check, then test low energy
        SuitEnergyHelper.setReactorTier(chest, 1);
        SuitEnergyHelper.setEnergy(chest, 500);

        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setItemSlot(EquipmentSlot.FEET, boots);

        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        state.setFlightActive(true);
        state.setHoverMode(true);
        state.setFlightInputs(1.0F, 0.0F, true, false, false);

        int energyBefore = SuitEnergyHelper.getEnergy(chest);
        SuitFlightController.tickPlayerFlight(player);
        int energyAfter = SuitEnergyHelper.getEnergy(chest);

        helper.assertTrue(energyAfter < energyBefore, "Flying must consume chestplate energy");
        helper.assertTrue(player.getDeltaMovement().y > 0.0D, "Ascending thrust must propel player upward");

        // Deplete energy and verify safe auto-descent activates
        SuitEnergyHelper.setEnergy(chest, 0);
        player.setOnGround(false);
        SuitFlightController.tickPlayerFlight(player);

        helper.assertTrue(state.isAutoDescending(), "Depleted energy during flight must trigger controlled auto-descent");
        helper.assertTrue(player.getDeltaMovement().y >= -0.22D, "Auto-descent must clamp downward velocity safely");

        helper.succeed();
    }
}
