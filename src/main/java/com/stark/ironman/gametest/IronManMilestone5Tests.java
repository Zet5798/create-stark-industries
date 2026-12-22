package com.stark.ironman.gametest;

import com.stark.ironman.IronManMod;
import com.stark.ironman.compat.create.CreateGameTestHelper;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Automated NeoForge GameTests verifying Milestone 5 progression recipes, optional Create
 * recipe loading, and stress-powered Kinetic Dynamo energy transfer when Create is present.
 */
@GameTestHolder(IronManMod.MODID)
@PrefixGameTestTemplate(false)
public class IronManMilestone5Tests {

    @GameTest(template = "empty")
    public static void progressionRecipesLoadedAccordingToCreatePresence(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();

        helper.assertTrue(
                recipes.byKey(IronManMod.id("prototype_chestplate")).isPresent(),
                "Prototype chestplate recipe must always be present"
        );
        helper.assertTrue(
                recipes.byKey(IronManMod.id("incomplete_arc_reactor")).isPresent(),
                "Multi-stage incomplete Arc Reactor recipe must be present"
        );

        boolean createLoaded = IronManMod.isCreateLoaded();
        if (createLoaded) {
            helper.assertTrue(
                    recipes.byKey(IronManMod.id("create/pressing/armor_plating")).isPresent(),
                    "Create pressing recipe must load when Create is installed"
            );
            helper.assertTrue(
                    recipes.byKey(IronManMod.id("create/mixing/titanium_alloy_ingot")).isPresent(),
                    "Create mixing recipe must load when Create is installed"
            );
            helper.assertTrue(
                    recipes.byKey(IronManMod.id("create/sequenced_assembly/arc_reactor")).isPresent(),
                    "Create sequenced assembly Arc Reactor recipe must load when Create is installed"
            );
            helper.assertTrue(
                    recipes.byKey(IronManMod.id("create/mechanical_crafting/powered_chestplate")).isPresent(),
                    "Create mechanical crafting Powered Chestplate recipe must load when Create is installed"
            );
        } else {
            helper.assertTrue(
                    recipes.byKey(IronManMod.id("arc_reactor_smithing")).isPresent(),
                    "Standalone multi-stage Smithing Arc Reactor recipe must load without Create"
            );
            helper.assertTrue(
                    recipes.byKey(IronManMod.id("powered_chestplate")).isPresent(),
                    "Standalone Powered Chestplate recipe must load without Create"
            );
        }

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void createKineticDynamoGeneratesAndFeedsChargingStation(GameTestHelper helper) {
        if (!IronManMod.isCreateLoaded()) {
            helper.succeed();
            return;
        }
        CreateGameTestHelper.verifyKineticDynamoFeedsChargingStation(helper);
    }
}
