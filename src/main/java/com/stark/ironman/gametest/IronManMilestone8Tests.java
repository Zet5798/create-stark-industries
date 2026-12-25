package com.stark.ironman.gametest;

import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
import com.stark.ironman.block.entity.ArmorStationBlockEntity;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.block.entity.HoloTableBlockEntity;
import com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity;
import com.stark.ironman.compat.jei.IronManJeiRecipes;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.entity.VeronicaPodEntity;
import com.stark.ironman.item.SuitBlueprintItem;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.SuitAssemblyRecipes;
import com.stark.ironman.suit.SuitCombatController;
import com.stark.ironman.suit.SuitCustomizationHelper;
import com.stark.ironman.suit.SuitDispatchHelper;
import com.stark.ironman.suit.SuitUpgradeType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Automated NeoForge GameTests verifying all 8 suit generations, selective resource additions,
 * dual Discovery/Engineering blueprint mechanics, the Suit Assembly Station, selective failure & recovery,
 * exploration loot tables, and per-generation combat/nano perks.
 */
@GameTestHolder(IronManMod.MODID)
@PrefixGameTestTemplate(false)
public class IronManMilestone8Tests {

    @GameTest(template = "empty")
    public static void allEightSuitGenerationsAndSelectiveResourcesRegistered(GameTestHelper helper) {
        helper.assertTrue(IronManSuitTier.values().length == 8, "Must have 8 distinct suit generations");
        for (IronManSuitTier tier : IronManSuitTier.values()) {
            var set = ModItems.SUIT_SETS.get(tier);
            helper.assertTrue(set != null && set.size() == 4, "Every suit generation must expose 4 armor slots: " + tier);
        }

        helper.assertTrue(ModBlocks.COBALT_ORE.get() != null, "Cobalt ore registered");
        helper.assertTrue(ModBlocks.LITHIUM_ORE.get() != null, "Lithium ore registered");
        helper.assertTrue(ModBlocks.TUNGSTEN_ORE.get() != null, "Tungsten ore registered");
        helper.assertTrue(ModBlocks.SUIT_ASSEMBLY_STATION.get() != null, "Suit Assembly Station registered");

        ItemStack bp = new ItemStack(ModItems.BLUEPRINT_WAR_MACHINE.get());
        helper.assertTrue(bp.getItem() instanceof SuitBlueprintItem, "Blueprint must be SuitBlueprintItem");
        helper.assertTrue(bp.hasCraftingRemainingItem(), "Blueprints must be reusable across crafting");
        helper.assertFalse(bp.getCraftingRemainingItem().isEmpty(), "Crafting remaining blueprint must be non-empty");

        helper.assertTrue(SuitAssemblyRecipes.getAll().size() == 28, "7 upgraded suit generations x 4 slots = 28 assembly recipes");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void suitAssemblyStationGuidedAndUnassistedSelectiveFailure(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, ModBlocks.SUIT_ASSEMBLY_STATION.get().defaultBlockState());
        BlockPos absPos = helper.absolutePos(pos);

        var be = helper.getLevel().getBlockEntity(absPos);
        helper.assertTrue(be instanceof SuitAssemblyStationBlockEntity, "SuitAssemblyStationBlockEntity must exist");
        SuitAssemblyStationBlockEntity station = (SuitAssemblyStationBlockEntity) be;

        for (int i = 0; i < 20; i++) {
            station.getEnergyStorage().receiveEnergy(8_000, false);
        }

        // 1. Assemble Mark I -> Mark II via Guided Blueprint
        ItemStack protoChest = ModItems.PROTOTYPE_CHESTPLATE.get().getDefaultInstance();
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE, protoChest);
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_CORE, ModItems.ARC_REACTOR.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING, ModItems.ARMOR_PLATING.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ModItems.MAGNETIC_STABILIZER.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT, ModItems.BLUEPRINT_MARK_II.get().getDefaultInstance());

        helper.assertTrue(station.triggerAssembly(), "Guided Mark II assembly should succeed");
        ItemStack mk2Chest = station.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT);
        helper.assertTrue(mk2Chest.is(ModItems.MARK_II_CHESTPLATE.get()), "Output must be Mark II Chestplate");
        helper.assertTrue(
                station.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT).is(ModItems.BLUEPRINT_MARK_II.get()),
                "Blueprint must not be consumed by Suit Assembly Station"
        );

        // 2. Test upgrade preservation + Selective Unassisted Defect on Nanotech
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        ItemStack advChest = ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance();
        SuitCustomizationHelper.installUpgrade(advChest, SuitUpgradeType.WEAPON_DAMAGE);
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE, advChest);
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_CORE, ModItems.NANOBOT_CONTROLLER.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING, ModItems.PROGRAMMABLE_NANOMATERIAL.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ModItems.MOLECULAR_PROCESSOR.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT, ItemStack.EMPTY);

        // Force selective defect on unassisted Nanotech assembly
        helper.assertFalse(station.executeAssembly(true), "Unassisted Nanotech defect run returns false");
        helper.assertTrue(
                station.getLastStatus() == SuitAssemblyStationBlockEntity.STATUS_DEFECTIVE,
                "Status should indicate recoverable defect"
        );
        helper.assertTrue(
                station.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT).is(ModItems.DEFECTIVE_NANOMATERIAL.get()),
                "Unassisted Nanotech defect must yield recoverable Defective Nanomaterial"
        );
        helper.assertTrue(
                station.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE).is(ModItems.ADVANCED_CHESTPLATE.get()),
                "Base armor piece MUST be preserved on assembly defect"
        );

        // 3. Re-try with Nanotech Blueprint -> overrides defect risk to 0% and preserves installed upgrade!
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_CORE, ModItems.NANOBOT_CONTROLLER.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING, ModItems.PROGRAMMABLE_NANOMATERIAL.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ModItems.MOLECULAR_PROCESSOR.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT, ModItems.BLUEPRINT_NANOTECH.get().getDefaultInstance());

        helper.assertTrue(station.executeAssembly(true), "Guided Blueprint must prevent defect and succeed 100%");
        ItemStack nanoOut = station.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT);
        helper.assertTrue(nanoOut.is(ModItems.NANOTECH_CHESTPLATE.get()), "Output must be Nanotech Chestplate");
        helper.assertTrue(
                SuitCustomizationHelper.getUpgrades(nanoOut).countOf(SuitUpgradeType.WEAPON_DAMAGE) == 1,
                "Carried modular upgrade must transfer onto upgraded armor generation"
        );

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void generationRecipesAndExplorationLootLoadedCleanly(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();
        boolean createLoaded = IronManMod.isCreateLoaded();

        // Always-present recipes (blueprints, recovery, weapons modules)
        String[] alwaysPresent = {
                "blueprint_mark_ii",
                "blueprint_mark_iii",
                "blueprint_mark_v",
                "blueprint_advanced",
                "blueprint_war_machine",
                "blueprint_hulkbuster",
                "blueprint_nanotech",
                "ballistic_module",
                "ammunition_system",
                "hydraulic_actuator",
                "reinforced_joint",
                "recovery_scorched_slag_smelt",
                "recovery_damaged_processor_repair",
                "recovery_damaged_processor_smelt"
        };
        for (String id : alwaysPresent) {
            helper.assertTrue(recipes.byKey(IronManMod.id(id)).isPresent(), "Missing progression recipe: " + id);
        }

        if (createLoaded) {
            String[] createSpecific = {
                    "create/crafting/charging_station",
                    "create/crafting/armor_station",
                    "create/crafting/arc_reactor_station",
                    "create/crafting/suit_assembly_station",
                    "create/crafting/energy_storage_block",
                    "create/sequenced_assembly/upgrade_mark_ii_chestplate",
                    "create/sequenced_assembly/upgrade_powered_chestplate",
                    "create/sequenced_assembly/upgrade_mark_v_chestplate",
                    "create/sequenced_assembly/upgrade_advanced_chestplate",
                    "create/sequenced_assembly/upgrade_war_machine_chestplate",
                    "create/sequenced_assembly/upgrade_hulkbuster_chestplate",
                    "create/sequenced_assembly/upgrade_nanotech_chestplate",
                    "create/mixing/silicon_wafer",
                    "create/mixing/heavy_alloy_ingot",
                    "create/pressing/heavy_armor_plating",
                    "create/deploying/folding_mechanism",
                    "create/sequenced_assembly/programmable_nanomaterial",
                    "create/sequenced_assembly/molecular_processor",
                    "create/mechanical_crafting/nanobot_controller",
                    "create/mechanical_crafting/mark_ii_helmet",
                    "create/mechanical_crafting/mark_ii_chestplate",
                    "create/mechanical_crafting/mark_ii_leggings",
                    "create/mechanical_crafting/mark_ii_boots",
                    "create/mechanical_crafting/powered_helmet",
                    "create/mechanical_crafting/powered_chestplate",
                    "create/mechanical_crafting/mark_v_helmet",
                    "create/mechanical_crafting/mark_v_chestplate",
                    "create/mechanical_crafting/advanced_helmet",
                    "create/mechanical_crafting/war_machine_helmet",
                    "create/mechanical_crafting/war_machine_chestplate",
                    "create/mechanical_crafting/hulkbuster_helmet",
                    "create/mechanical_crafting/hulkbuster_chestplate",
                    "create/mechanical_crafting/hulkbuster_leggings",
                    "create/mechanical_crafting/nanotech_helmet",
                    "create/mechanical_crafting/nanotech_chestplate",
                    "create/mechanical_crafting/nanotech_boots"
            };
            for (String id : createSpecific) {
                helper.assertTrue(recipes.byKey(IronManMod.id(id)).isPresent(), "Missing Create progression recipe: " + id);
            }
        } else {
            String[] standaloneSpecific = {
                    "suit_assembly_station",
                    "silicon_wafer",
                    "heavy_alloy_ingot",
                    "heavy_armor_plating",
                    "folding_mechanism",
                    "programmable_nanomaterial",
                    "molecular_processor",
                    "nanobot_controller",
                    "mark_ii_chestplate",
                    "war_machine_chestplate",
                    "hulkbuster_chestplate",
                    "nanotech_chestplate"
            };
            for (String id : standaloneSpecific) {
                helper.assertTrue(recipes.byKey(IronManMod.id(id)).isPresent(), "Missing standalone progression recipe: " + id);
            }
        }

        // Verify exploration chest sub-tables load cleanly
        var registries = helper.getLevel().getServer().reloadableRegistries();
        for (String sub : new String[]{
                "chests/discovery_early",
                "chests/discovery_temple",
                "chests/discovery_maritime",
                "chests/discovery_nether",
                "chests/discovery_apex"
        }) {
            var key = ResourceKey.create(Registries.LOOT_TABLE, IronManMod.id(sub));
            helper.assertTrue(registries.getLootTable(key) != LootTable.EMPTY, "Missing discovery loot table: " + sub);
        }

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void specializedSuitPerksAndNanotechSelfRepairOperate(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);

        // 1. Partial Hulkbuster chestplate alone must NOT grant +6 max health or +4 attack damage
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.HULKBUSTER_CHESTPLATE.get().getDefaultInstance());
        player.tick();
        helper.assertTrue(player.getAttributeValue(Attributes.MAX_HEALTH) < 25.0D,
                "Partial Hulkbuster must not grant full-set max health buff");

        // Full 4/4 Hulkbuster grants +6 max health and +4 attack damage
        player.setItemSlot(EquipmentSlot.HEAD, ModItems.HULKBUSTER_HELMET.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.HULKBUSTER_LEGGINGS.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.HULKBUSTER_BOOTS.get().getDefaultInstance());
        player.tick();
        helper.assertTrue(player.getAttributeValue(Attributes.MAX_HEALTH) >= 26.0D, "Full Hulkbuster must boost max health");
        helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) >= 5.0D, "Full Hulkbuster must boost melee attack damage");

        // 2. Full 4/4 War Machine fires rapid Repulsor bursts with 4-tick cooldown
        player.setItemSlot(EquipmentSlot.HEAD, ModItems.WAR_MACHINE_HELMET.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.WAR_MACHINE_CHESTPLATE.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.WAR_MACHINE_LEGGINGS.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.WAR_MACHINE_BOOTS.get().getDefaultInstance());
        helper.assertTrue(SuitCombatController.fireRepulsor(player), "Full War Machine set should fire ordnance repulsor");
        helper.assertTrue(
                player.getData(ModAttachments.SUIT_STATE).getRepulsorCooldown() == 4,
                "Full War Machine Repulsor cooldown must be 4 ticks"
        );

        // 3. Partial Nanotech does NOT self-repair; Full 4/4 Nanotech self-repairs damaged piece while energized
        ItemStack nanoChest = ModItems.NANOTECH_CHESTPLATE.get().getDefaultInstance();
        nanoChest.setDamageValue(12);
        player.setItemSlot(EquipmentSlot.CHEST, nanoChest);
        for (int i = 0; i < 45; i++) {
            player.tickCount++;
            nanoChest.inventoryTick(helper.getLevel(), player, 0, false);
        }
        helper.assertTrue(nanoChest.getDamageValue() == 12, "Partial Nanotech must NOT self-repair without full set");

        player.setItemSlot(EquipmentSlot.HEAD, ModItems.NANOTECH_HELMET.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.NANOTECH_LEGGINGS.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.NANOTECH_BOOTS.get().getDefaultInstance());
        for (int i = 0; i < 45; i++) {
            player.tickCount++;
            nanoChest.inventoryTick(helper.getLevel(), player, 0, false);
        }
        helper.assertTrue(nanoChest.getDamageValue() < 12, "Full energized Nanotech set must self-repair durability");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hudCapabilitiesAccurateAndWeaponCycleSkipsLocked(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);

        // Mark I Prototype: zero flight, repulsor, unibeam, ground pound, or target scan
        player.setItemSlot(EquipmentSlot.HEAD, ModItems.PROTOTYPE_HELMET.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.PROTOTYPE_CHESTPLATE.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.PROTOTYPE_LEGGINGS.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.PROTOTYPE_BOOTS.get().getDefaultInstance());

        var mk1Caps = SuitCombatController.resolveCapabilities(player);
        helper.assertFalse(mk1Caps.canFly(), "Prototype must not report flight capability");
        helper.assertFalse(mk1Caps.canRepulsor(), "Prototype must not report repulsor capability");
        helper.assertFalse(mk1Caps.canUnibeam(), "Prototype must not report unibeam capability");
        helper.assertFalse(mk1Caps.canGroundPound(), "Prototype must not report ground pound capability");
        helper.assertFalse(mk1Caps.canBasicScan(), "Prototype must not report HUD target scan");

        // Mark III (Stage 2): flight, repulsor, ground pound YES; Unibeam & enhanced targeting NO
        player.setItemSlot(EquipmentSlot.HEAD, ModItems.POWERED_HELMET.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.POWERED_CHESTPLATE.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.POWERED_BOOTS.get().getDefaultInstance());
        var mk3Caps = SuitCombatController.resolveCapabilities(player);
        helper.assertTrue(mk3Caps.canFly() && mk3Caps.canRepulsor() && mk3Caps.canGroundPound(), "Stage 2 has flight/repulsor/ground pound");
        helper.assertFalse(mk3Caps.canUnibeam(), "Stage 2 Powered suit must NOT report Unibeam");
        helper.assertFalse(mk3Caps.canEnhancedTargeting(), "Stage 2 Powered helmet must NOT report target lock");

        // Cycling weapon on Stage 2 must skip locked mode 1 (Unibeam) -> 0 to 2 to 0
        var state = player.getData(ModAttachments.SUIT_STATE);
        state.setSelectedWeapon(0);
        SuitCombatController.cycleWeaponMode(player);
        helper.assertTrue(state.getSelectedWeapon() == 2, "Stage 2 weapon cycle must skip locked Unibeam (1) to Ground Pound (2)");
        SuitCombatController.cycleWeaponMode(player);
        helper.assertTrue(state.getSelectedWeapon() == 0, "Stage 2 weapon cycle returns to Repulsor (0)");

        // Stage 3 Advanced unlocks Unibeam (1) cleanly
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance());
        SuitCombatController.cycleWeaponMode(player);
        helper.assertTrue(state.getSelectedWeapon() == 1, "Stage 3 weapon cycle must include Unibeam (1)");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stationsHaveNoMagicEnergyAndSupportAutomationAndRealFeed(GameTestHelper helper) {
        BlockPos reactorPos = new BlockPos(1, 2, 1);
        BlockPos assemblyPos = new BlockPos(3, 2, 1);
        BlockPos chargerPos = new BlockPos(4, 2, 1);

        helper.setBlock(reactorPos, ModBlocks.ARC_REACTOR_STATION.get().defaultBlockState());
        helper.setBlock(assemblyPos, ModBlocks.SUIT_ASSEMBLY_STATION.get().defaultBlockState());
        helper.setBlock(chargerPos, ModBlocks.CHARGING_STATION.get().defaultBlockState());

        var reactorBe = (ArcReactorStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(reactorPos));
        var assemblyBe = (SuitAssemblyStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(assemblyPos));
        var chargerBe = (ChargingStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(chargerPos));

        // Put Redstone Block in ChargingStation to test honest fuel -> FE -> neighbor SuitAssembly transfer
        chargerBe.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_UPGRADE_FUEL, new ItemStack(Items.REDSTONE_BLOCK));

        // Verify ItemHandler capability exposes slot-safe automation for Create Belts / Funnels
        IItemHandler asmItems = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(assemblyPos), Direction.NORTH);
        helper.assertTrue(asmItems != null, "Suit Assembly Station must expose ItemHandler capability");
        ItemStack leftover = asmItems.insertItem(SuitAssemblyStationBlockEntity.SLOT_OUTPUT, new ItemStack(ModItems.PROTOTYPE_CHESTPLATE.get()), false);
        helper.assertFalse(leftover.isEmpty(), "Automation must not insert directly into output slot");

        helper.runAfterDelay(15, () -> {
            // Standalone ArcReactorStation with NO power source nearby must remain strictly at 0 FE
            helper.assertTrue(reactorBe.getEnergyStorage().getEnergyStored() == 0, "Arc Reactor Station must NOT generate free magic FE");
            // SuitAssemblyStation adjacent to fueled ChargingStation receives real honest FE
            helper.assertTrue(assemblyBe.getEnergyStorage().getEnergyStored() > 0, "Suit Assembly Station should receive FE from adjacent fueled Charging Station");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void jeiRecipesCoverAllUpgradesReactorsAndAssemblies(GameTestHelper helper) {
        var assemblies = IronManJeiRecipes.getSuitAssemblies();
        helper.assertTrue(assemblies.size() == 28, "JEI Suit Assembly category must cover all 28 upgrade builds");
        for (var entry : assemblies) {
            helper.assertFalse(entry.bases().isEmpty(), "Assembly bases must be non-empty");
            helper.assertFalse(entry.output().isEmpty(), "Assembly output must be non-empty");
        }

        var modules = IronManJeiRecipes.getArmorUpgrades();
        helper.assertTrue(modules.size() == 21, "JEI Armor Upgrades must include 4 modules + customization + 9 Nano + 7 Heavy mounts");
        for (var entry : modules) {
            helper.assertTrue(
                    entry.armorInputs().size() == entry.armorOutputs().size(),
                    "Armor upgrade focus link lists must stay equal length"
            );
            helper.assertFalse(entry.moduleOrCatalyst().isEmpty(), "Upgrade catalyst must be non-empty");
        }

        var reactors = IronManJeiRecipes.getReactorUpgrades();
        helper.assertTrue(reactors.size() == 5, "JEI Reactor Upgrades must include MkI, MkII, Cap, Out, and Charge cards");
        for (var entry : reactors) {
            helper.assertTrue(
                    entry.targetInputs().size() == entry.upgradedOutputs().size(),
                    "Reactor upgrade focus link lists must stay equal length"
            );
            helper.assertFalse(entry.installItems().isEmpty(), "Reactor installer items must be non-empty");
        }

        var synth = IronManJeiRecipes.getArcReactorSyntheses();
        helper.assertTrue(synth.size() == 2, "JEI Arc Reactor Station category must cover Mk I and Mk II cores");

        if (IronManMod.isCreateLoaded()) {
            com.stark.ironman.compat.create.CreateGameTestHelper.verifyPonderSchematicsLoad(helper);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ponderWorkshopExamplesMatchGameplay(GameTestHelper helper) {
        if (IronManMod.isCreateLoaded()) {
            com.stark.ironman.compat.create.CreateGameTestHelper.verifyWorkshopExamples(helper);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ponderRemoteRejectsStageTwoThenDispatchesStageThree(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.CHARGING_STATION.get());
        var bay = (ChargingStationBlockEntity) helper.getBlockEntity(pos);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var remote = new ItemStack(ModItems.SUIT_REMOTE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, remote);
        int cost = IronManConfig.getSuitDispatchEnergyCost();
        for (int i = 0; i < 100 && bay.getEnergyStorage().getEnergyStored() < cost; i++) {
            bay.getEnergyStorage().receiveEnergy(cost, false);
        }
        int before = bay.getEnergyStorage().getEnergyStored();
        helper.assertTrue(before >= cost, "Demo bay must have enough energy to dispatch");
        var inventory = bay.getInventory();
        inventory.setStackInSlot(ChargingStationBlockEntity.SLOT_CHEST, ModItems.POWERED_CHESTPLATE.get().getDefaultInstance());
        BlockPos target = bay.getBlockPos();
        player.setShiftKeyDown(true);
        var hit = new BlockHitResult(Vec3.atCenterOf(target), Direction.UP, target, false);
        var link = remote.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(link.consumesAction() && player.getUUID().equals(bay.getOwnerUuid()),
                "Sneak-click must link and claim an unowned bay");
        player.setShiftKeyDown(false);
        var rejected = remote.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!rejected.getResult().consumesAction()
                        && inventory.getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST).is(ModItems.POWERED_CHESTPLATE.get())
                        && bay.getEnergyStorage().getEnergyStored() == before,
                "A powered Stage 2 call must leave the armor and FE in the station");

        player.getCooldowns().removeCooldown(remote.getItem());
        inventory.setStackInSlot(ChargingStationBlockEntity.SLOT_CHEST, ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance());
        var dispatched = remote.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(dispatched.getResult().consumesAction()
                        && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ADVANCED_CHESTPLATE.get())
                        && inventory.getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST).isEmpty()
                        && bay.getEnergyStorage().getEnergyStored() == before - cost,
                "The same linked bay must dispatch Stage 3 and pay the configured FE cost once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nanotechExclusiveAttachmentsUnlockSwapAndTrigger(GameTestHelper helper) {
        var serverPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stage3Chest = ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance();
        helper.assertFalse(
                com.stark.ironman.item.NanoAttachmentItem.tryUnlockOnArmor(
                        stage3Chest, com.stark.ironman.suit.nano.NanoAttachmentType.NANO_WINGS),
                "Stage 3 Advanced chestplate must NOT unlock Mark L Nano attachments"
        );

        ItemStack nanoChest = ModItems.NANOTECH_CHESTPLATE.get().getDefaultInstance();
        helper.assertTrue(
                com.stark.ironman.suit.nano.NanoCombatController.getUnlockedOrdered(serverPlayer).isEmpty(),
                "Player without Mark L chestplate starts with 0 Nano attachments"
        );

        // Must start completely locked
        serverPlayer.setItemSlot(EquipmentSlot.CHEST, nanoChest);
        helper.assertTrue(
                com.stark.ironman.suit.nano.NanoCombatController.getUnlockedOrdered(serverPlayer).isEmpty(),
                "Fresh Mark L chestplate must start with all 9 attachments locked"
        );

        // Unlock wings & displacer sentries onto Mark L chestplate
        ItemStack wornChest = serverPlayer.getItemBySlot(EquipmentSlot.CHEST);
        helper.assertTrue(
                com.stark.ironman.item.NanoAttachmentItem.tryUnlockOnArmor(
                        wornChest, com.stark.ironman.suit.nano.NanoAttachmentType.NANO_WINGS),
                "Mark L chestplate must unlock NANO_WINGS"
        );
        helper.assertFalse(
                com.stark.ironman.item.NanoAttachmentItem.tryUnlockOnArmor(
                        wornChest, com.stark.ironman.suit.nano.NanoAttachmentType.NANO_WINGS),
                "Duplicate unlock must be rejected cleanly"
        );
        helper.assertTrue(
                com.stark.ironman.item.NanoAttachmentItem.tryUnlockOnArmor(
                        wornChest, com.stark.ironman.suit.nano.NanoAttachmentType.DISPLACER_SENTRIES),
                "Mark L chestplate must unlock DISPLACER_SENTRIES"
        );

        var unlocked = com.stark.ironman.suit.nano.NanoCombatController.getUnlockedOrdered(serverPlayer);
        helper.assertTrue(unlocked.size() == 2, "Must report exactly 2 unlocked attachments");

        // Verify Deployed Nano Wings flight speed bonus strictly requires a full 4/4 Mark L suit
        serverPlayer.getData(ModAttachments.NANO_STATE).setWingsDeployed(true);
        helper.assertTrue(
                com.stark.ironman.suit.nano.NanoCombatController.getFlightSpeedMultiplier(serverPlayer) == 1.0D,
                "Partial Mark L chestplate must not grant Deployed Nano Wings speed buff"
        );
        serverPlayer.setItemSlot(EquipmentSlot.HEAD, ModItems.NANOTECH_HELMET.get().getDefaultInstance());
        serverPlayer.setItemSlot(EquipmentSlot.LEGS, ModItems.NANOTECH_LEGGINGS.get().getDefaultInstance());
        serverPlayer.setItemSlot(EquipmentSlot.FEET, ModItems.NANOTECH_BOOTS.get().getDefaultInstance());
        helper.assertTrue(
                com.stark.ironman.suit.nano.NanoCombatController.getFlightSpeedMultiplier(serverPlayer) > 1.2D,
                "Full 4/4 Mark L suit with Deployed Nano Wings must boost flight multiplier"
        );
        serverPlayer.getData(ModAttachments.NANO_STATE).setSentriesDeployed(true);
        helper.assertTrue(
                com.stark.ironman.suit.nano.NanoCombatController.areDisplacerSentriesDeployed(serverPlayer),
                "Displacer Sentries active state must reflect when unlocked and toggled"
        );

        // Verify Stage 4 ore tags / models exist cleanly
        helper.assertTrue(ModBlocks.ENERGY_CRYSTAL_ORE.get() != null, "Energy Crystal Ore registered");
        helper.assertTrue(ModBlocks.DEEPSLATE_ENERGY_CRYSTAL_ORE.get() != null, "Deepslate Energy Crystal Ore registered");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void warMachineAndHulkbusterWorkstationAttachmentsAndCombat(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);

        // 1. Cross-suit exclusivity via HeavyAttachmentItem + ArmorStationBlockEntity
        ItemStack wmChest = ModItems.WAR_MACHINE_CHESTPLATE.get().getDefaultInstance();
        ItemStack hbChest = ModItems.HULKBUSTER_CHESTPLATE.get().getDefaultInstance();

        helper.assertFalse(
                com.stark.ironman.item.HeavyAttachmentItem.tryInstallOnArmor(
                        wmChest, com.stark.ironman.suit.heavy.HeavyAttachmentType.HB_JACKHAMMER_ARM),
                "War Machine chestplate must reject Hulkbuster Jackhammer mount"
        );
        helper.assertFalse(
                com.stark.ironman.item.HeavyAttachmentItem.tryInstallOnArmor(
                        hbChest, com.stark.ironman.suit.heavy.HeavyAttachmentType.WM_SHOULDER_MINIGUN),
                "Hulkbuster chestplate must reject War Machine Minigun mount"
        );

        // Bolt War Machine hardware through ArmorStationBlockEntity slot
        BlockPos stationPos = new BlockPos(2, 2, 2);
        helper.setBlock(stationPos, ModBlocks.ARMOR_STATION.get().defaultBlockState());
        var station = (com.stark.ironman.block.entity.ArmorStationBlockEntity)
                helper.getLevel().getBlockEntity(helper.absolutePos(stationPos));
        station.getInventory().setStackInSlot(
                com.stark.ironman.block.entity.ArmorStationBlockEntity.SLOT_ARMOR, wmChest.copy());
        station.getInventory().setStackInSlot(
                com.stark.ironman.block.entity.ArmorStationBlockEntity.SLOT_MODULE,
                new ItemStack(ModItems.getHeavyAttachmentItem(
                        com.stark.ironman.suit.heavy.HeavyAttachmentType.WM_SHOULDER_MINIGUN).get())
        );
        helper.assertTrue(station.installSlottedModule(), "ArmorStation must permanently install Shoulder Minigun onto War Machine");
        ItemStack upgradedWm = station.getInventory().getStackInSlot(
                com.stark.ironman.block.entity.ArmorStationBlockEntity.SLOT_ARMOR);
        player.setItemSlot(EquipmentSlot.CHEST, upgradedWm);
        helper.assertTrue(
                com.stark.ironman.suit.heavy.HeavyCombatController.getInstalledForSuit(player).size() == 1,
                "War Machine player must expose installed shoulder minigun"
        );

        // Toggle Auto-Turret cleanly on ServerPlayer or check HeavyStateAttachment
        var heavyState = player.getData(ModAttachments.HEAVY_STATE);
        heavyState.setAutoTurretEnabled(true);
        helper.assertTrue(heavyState.isAutoTurretEnabled(), "War Machine Auto-Turret state must toggle ON");

        // 2. Bolt all 3 Hulkbuster hardware mounts cleanly
        helper.assertTrue(com.stark.ironman.item.HeavyAttachmentItem.tryInstallOnArmor(
                hbChest, com.stark.ironman.suit.heavy.HeavyAttachmentType.HB_JACKHAMMER_ARM), "Install Jackhammer");
        helper.assertTrue(com.stark.ironman.item.HeavyAttachmentItem.tryInstallOnArmor(
                hbChest, com.stark.ironman.suit.heavy.HeavyAttachmentType.HB_MISSILE_PODS), "Install HB Pods");
        helper.assertTrue(com.stark.ironman.item.HeavyAttachmentItem.tryInstallOnArmor(
                hbChest, com.stark.ironman.suit.heavy.HeavyAttachmentType.HB_SEISMIC_STOMP), "Install Seismic Foot Smash");
        player.setItemSlot(EquipmentSlot.CHEST, hbChest);
        helper.assertTrue(
                com.stark.ironman.suit.heavy.HeavyCombatController.getInstalledForSuit(player).size() == 3,
                "Hulkbuster player must expose all 3 permanently bolted mounts"
        );
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void suitCombatModeDeploysMorphsAndRestoresStashedGearSafely(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack totem = new ItemStack(Items.TOTEM_OF_UNDYING);
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, pickaxe.copy());
        player.setItemSlot(EquipmentSlot.OFFHAND, totem.copy());

        ItemStack nanoChest = ModItems.NANOTECH_CHESTPLATE.get().getDefaultInstance();
        com.stark.ironman.item.NanoAttachmentItem.tryUnlockOnArmor(
                nanoChest, com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER);
        com.stark.ironman.item.NanoAttachmentItem.tryUnlockOnArmor(
                nanoChest, com.stark.ironman.suit.nano.NanoAttachmentType.MEGA_CANNON);
        com.stark.ironman.item.NanoAttachmentItem.tryUnlockOnArmor(
                nanoChest, com.stark.ironman.suit.nano.NanoAttachmentType.AEGIS_SHIELD);
        player.setItemSlot(EquipmentSlot.CHEST, nanoChest);

        // 1. Deploy Dual Sword + Shield Combat Mode
        com.stark.ironman.suit.combatmode.CombatModeController.engageNanoMode(
                player, com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER);
        helper.assertTrue(
                com.stark.ironman.suit.combatmode.CombatModeController.isHoldingForm(
                        player, com.stark.ironman.suit.combatmode.ManifestedForm.NANO_BLADE),
                "Mainhand must materialize Nano Blade"
        );
        helper.assertTrue(
                com.stark.ironman.suit.combatmode.CombatModeController.isHoldingForm(
                        player, com.stark.ironman.suit.combatmode.ManifestedForm.NANO_BUCKLER),
                "Offhand must materialize Nano Buckler"
        );

        // 2. Morph into Mega Cannon -> Mainhand becomes Mega Cannon, Offhand restores Totem cleanly
        com.stark.ironman.suit.combatmode.CombatModeController.engageNanoMode(
                player, com.stark.ironman.suit.nano.NanoAttachmentType.MEGA_CANNON);
        helper.assertTrue(
                com.stark.ironman.suit.combatmode.CombatModeController.isHoldingForm(
                        player, com.stark.ironman.suit.combatmode.ManifestedForm.NANO_MEGA_CANNON),
                "Mainhand must morph cleanly into Mega Cannon"
        );
        helper.assertTrue(player.getOffhandItem().is(Items.TOTEM_OF_UNDYING),
                "Totem must immediately return to Offhand when switching to Mainhand-only Cannon");

        // 3. Morph into Aegis Shield -> Mainhand restores Pickaxe, Offhand deploys Aegis Shield
        com.stark.ironman.suit.combatmode.CombatModeController.engageNanoMode(
                player, com.stark.ironman.suit.nano.NanoAttachmentType.AEGIS_SHIELD);
        helper.assertTrue(player.getMainHandItem().is(Items.DIAMOND_PICKAXE),
                "Pickaxe must return to Mainhand when switching to Offhand-only Aegis Shield");
        helper.assertTrue(
                com.stark.ironman.suit.combatmode.CombatModeController.isHoldingForm(
                        player, com.stark.ironman.suit.combatmode.ManifestedForm.AEGIS_SHIELD),
                "Offhand must materialize Aegis Hard-Light Shield"
        );

        // 4. Retract Combat Mode -> restores both original items with zero lingering manifested items
        com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(player);
        helper.assertFalse(com.stark.ironman.suit.combatmode.CombatModeController.isCombatModeActive(player),
                "Combat Mode must retract cleanly");
        helper.assertTrue(player.getMainHandItem().is(Items.DIAMOND_PICKAXE),
                "Pickaxe preserved accurately in hotbar slot 0");
        helper.assertTrue(player.getOffhandItem().is(Items.TOTEM_OF_UNDYING),
                "Totem preserved accurately in Offhand");
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            helper.assertFalse(
                    com.stark.ironman.suit.combatmode.CombatModeController.isManifestedStack(player.getInventory().getItem(i)),
                    "Inventory must have zero leaked manifested items after retraction"
            );
        }

        // 5. Verify moving/copying a manifested stack into a non-bound inventory slot self-destructs cleanly
        ItemStack stolenBlade = com.stark.ironman.suit.combatmode.CombatModeController
                .createManifestedStack(player, com.stark.ironman.suit.combatmode.ManifestedForm.NANO_BLADE);
        player.getInventory().setItem(5, stolenBlade);
        stolenBlade.inventoryTick(helper.getLevel(), player, 5, false);
        helper.assertTrue(stolenBlade.isEmpty(),
                "Stray manifested weapon placed into non-bound inventory slot must evaporate immediately");

        // 5b. Verify players can freely switch hotbar slots during Combat Mode without snapping back
        com.stark.ironman.suit.combatmode.CombatModeController.engageNanoMode(
                player, com.stark.ironman.suit.nano.NanoAttachmentType.MEGA_CANNON);
        player.getInventory().selected = 2;
        com.stark.ironman.suit.combatmode.CombatModeController.tickCombatMode(player);
        helper.assertTrue(player.getInventory().selected == 2,
                "Hotbar selection must stay on slot 2 during Combat Mode");
        helper.assertTrue(
                com.stark.ironman.suit.combatmode.CombatModeController.isManifestedFor(
                        player, player.getInventory().getItem(0)),
                "Manifested weapon must remain safely in its bound slot while another hotbar slot is selected"
        );
        // Switching away must mean player is no longer holding the manifested weapon in Mainhand
        helper.assertFalse(
                com.stark.ironman.suit.combatmode.CombatModeController.isHoldingForm(
                        player, com.stark.ironman.suit.combatmode.ManifestedForm.NANO_MEGA_CANNON),
                "isHoldingForm must be false when another hotbar slot is selected"
        );
        player.getInventory().selected = 0;
        com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(player);
        helper.assertFalse(
                com.stark.ironman.suit.combatmode.CombatModeController.isFormAuthorized(
                        player, com.stark.ironman.suit.combatmode.ManifestedForm.NANO_MEGA_CANNON),
                "isFormAuthorized must be false when Combat Mode is retracted"
        );

        // 6. Verify Hulkbuster Jackhammer Piston Fist materializes in Mainhand too
        ItemStack hbChest = ModItems.HULKBUSTER_CHESTPLATE.get().getDefaultInstance();
        com.stark.ironman.item.HeavyAttachmentItem.tryInstallOnArmor(
                hbChest, com.stark.ironman.suit.heavy.HeavyAttachmentType.HB_JACKHAMMER_ARM);
        player.setItemSlot(EquipmentSlot.CHEST, hbChest);
        com.stark.ironman.suit.combatmode.CombatModeController.engageHeavyMode(
                player, com.stark.ironman.suit.heavy.HeavyAttachmentType.HB_JACKHAMMER_ARM);
        helper.assertTrue(
                com.stark.ironman.suit.combatmode.CombatModeController.isHoldingForm(
                        player, com.stark.ironman.suit.combatmode.ManifestedForm.HB_JACKHAMMER_FIST),
                "Hulkbuster Jackhammer Piston Fist must deploy into Mainhand"
        );
        com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorEnchantabilitySupport(GameTestHelper helper) {
        var enchReg = helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> prot = enchReg.getHolderOrThrow(Enchantments.PROTECTION);
        Holder<Enchantment> unbreaking = enchReg.getHolderOrThrow(Enchantments.UNBREAKING);
        Holder<Enchantment> mending = enchReg.getHolderOrThrow(Enchantments.MENDING);
        Holder<Enchantment> respiration = enchReg.getHolderOrThrow(Enchantments.RESPIRATION);
        Holder<Enchantment> aquaAffinity = enchReg.getHolderOrThrow(Enchantments.AQUA_AFFINITY);
        Holder<Enchantment> thorns = enchReg.getHolderOrThrow(Enchantments.THORNS);
        Holder<Enchantment> swiftSneak = enchReg.getHolderOrThrow(Enchantments.SWIFT_SNEAK);
        Holder<Enchantment> featherFalling = enchReg.getHolderOrThrow(Enchantments.FEATHER_FALLING);
        Holder<Enchantment> depthStrider = enchReg.getHolderOrThrow(Enchantments.DEPTH_STRIDER);

        for (IronManSuitTier tier : IronManSuitTier.values()) {
            var set = ModItems.SUIT_SETS.get(tier);
            ItemStack helm = new ItemStack(set.get(ArmorItem.Type.HELMET).get());
            ItemStack chest = new ItemStack(set.get(ArmorItem.Type.CHESTPLATE).get());
            ItemStack legs = new ItemStack(set.get(ArmorItem.Type.LEGGINGS).get());
            ItemStack boots = new ItemStack(set.get(ArmorItem.Type.BOOTS).get());

            for (ItemStack piece : new ItemStack[]{helm, chest, legs, boots}) {
                helper.assertTrue(piece.isEnchantable(), "Armor piece must be enchantable: " + piece);
                helper.assertTrue(piece.getEnchantmentValue() > 0, "Armor enchantmentValue must be > 0: " + piece);
                helper.assertTrue(piece.supportsEnchantment(prot), "Must support Protection: " + piece);
                helper.assertTrue(piece.supportsEnchantment(unbreaking), "Must support Unbreaking: " + piece);
                helper.assertTrue(piece.supportsEnchantment(mending), "Must support Mending: " + piece);
            }

            helper.assertTrue(helm.supportsEnchantment(respiration), "Helmet must support Respiration: " + tier);
            helper.assertTrue(helm.supportsEnchantment(aquaAffinity), "Helmet must support Aqua Affinity: " + tier);
            helper.assertTrue(chest.supportsEnchantment(thorns), "Chestplate must support Thorns: " + tier);
            helper.assertTrue(legs.supportsEnchantment(swiftSneak), "Leggings must support Swift Sneak: " + tier);
            helper.assertTrue(boots.supportsEnchantment(featherFalling), "Boots must support Feather Falling: " + tier);
            helper.assertTrue(boots.supportsEnchantment(depthStrider), "Boots must support Depth Strider: " + tier);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tonysWrenchRotationAndPickup(GameTestHelper helper) {
        helper.assertTrue(
                helper.getLevel().getRecipeManager().byKey(IronManMod.id("tonys_wrench")).isPresent(),
                "Tony's Wrench recipe must load"
        );
        ItemStack wrench = new ItemStack(ModItems.TONYS_WRENCH.get());
        helper.assertTrue(wrench.is(Tags.Items.TOOLS_WRENCH), "Tony's Wrench must carry c:tools/wrench tag");

        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, wrench);

        BlockPos relPos = new BlockPos(2, 2, 2);
        helper.setBlock(relPos, ModBlocks.ARMOR_STATION.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        BlockPos worldPos = helper.absolutePos(relPos);

        // Normal Right-Click rotates clockwise (NORTH -> EAST)
        wrench.useOn(new UseOnContext(
                helper.getLevel(),
                player,
                InteractionHand.MAIN_HAND,
                wrench,
                new BlockHitResult(Vec3.atCenterOf(worldPos), Direction.UP, worldPos, false)
        ));
        helper.assertTrue(
                helper.getBlockState(relPos).getValue(HorizontalDirectionalBlock.FACING) == Direction.EAST,
                "Tony's Wrench right-click must rotate Stark machine clockwise"
        );

        // Sneak + Right-Click dismantles cleanly into inventory
        player.setShiftKeyDown(true);
        wrench.useOn(new UseOnContext(
                helper.getLevel(),
                player,
                InteractionHand.MAIN_HAND,
                wrench,
                new BlockHitResult(Vec3.atCenterOf(worldPos), Direction.UP, worldPos, false)
        ));
        helper.assertTrue(helper.getBlockState(relPos).isAir(),
                "Sneak + Right-Click with Tony's Wrench must dismantle station");
        helper.assertTrue(player.getInventory().countItem(ModItems.ARMOR_STATION.get()) >= 1,
                "Dismantled station must enter survival player's inventory");

        if (IronManMod.isCreateLoaded()) {
            com.stark.ironman.compat.create.CreateGameTestHelper.verifyTonysWrenchCreateFlexParity(helper);
            com.stark.ironman.compat.create.CreateGameTestHelper.verifyCrushingWheelDeployerAndDynamoFixes(helper);
            com.stark.ironman.compat.create.CreateGameTestHelper.verifyWorkstationGoggleInformation(helper);
        }

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void jarvisVoiceEventsAndTriggersValid(GameTestHelper helper) {
        var sounds = new net.minecraft.sounds.SoundEvent[]{
                com.stark.ironman.registry.ModSounds.JARVIS_BOOT_GENERIC.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_BOOT_POWERED.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_BOOT_MARK_V.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_BOOT_ADVANCED.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_BOOT_WAR_MACHINE.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_BOOT_HULKBUSTER.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_BOOT_NANOTECH.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_UNIBEAM.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_NANO_WINGS.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_NANO_SENTRIES.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_NANO_AEGIS.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_NANO_CANNON.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_WM_TURRET.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_HB_JACKHAMMER.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_LOW_POWER.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_EGG_HOUSE_PARTY.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_EGG_ICED.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_EGG_GOGGLES.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_EGG_SLEEP.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_EGG_TEETH.get(),
                com.stark.ironman.registry.ModSounds.JARVIS_EGG_ESPRESSO.get()
        };
        helper.assertTrue(sounds.length == 21, "All 21 JARVIS sound events must resolve");

        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.NANOTECH_CHESTPLATE.get().getDefaultInstance());
        com.stark.ironman.suit.JarvisVoiceController.tickPlayer(player);
        com.stark.ironman.suit.JarvisVoiceController.onUnibeamFired(player);
        com.stark.ironman.suit.JarvisVoiceController.onNanoWingsDeployed(player);
        com.stark.ironman.suit.JarvisVoiceController.onNanoSentriesDeployed(player);
        com.stark.ironman.suit.JarvisVoiceController.onNanoModeEngaged(
                player, com.stark.ironman.suit.nano.NanoAttachmentType.MEGA_CANNON);
        com.stark.ironman.suit.JarvisVoiceController.onWarMachineTurretOnline(player);
        com.stark.ironman.suit.JarvisVoiceController.onHulkbusterJackhammerEngaged(player);
        com.stark.ironman.suit.JarvisVoiceController.onHulkbusterJackhammerHit(player);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hulkbusterScaleAndSeismicFootSmash(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);

        // Partial suit must NOT trigger ~3-block Hulkbuster scaling
        ItemStack hbChest = ModItems.HULKBUSTER_CHESTPLATE.get().getDefaultInstance();
        com.stark.ironman.item.HeavyAttachmentItem.tryInstallOnArmor(
                hbChest, com.stark.ironman.suit.heavy.HeavyAttachmentType.HB_SEISMIC_STOMP);
        player.setItemSlot(EquipmentSlot.CHEST, hbChest);
        com.stark.ironman.event.IronManArmorEvents.syncHulkbusterScaleModifiers(player);
        helper.assertTrue(
                Math.abs(player.getScale() - 1.0F) < 0.05F,
                "Partial Hulkbuster must keep normal 1.0 player scale"
        );

        // Full 4/4 Hulkbuster grows both Player and ArmorStand to 1.72x (~3.10 blocks)
        player.setItemSlot(EquipmentSlot.HEAD, ModItems.HULKBUSTER_HELMET.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.HULKBUSTER_LEGGINGS.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.HULKBUSTER_BOOTS.get().getDefaultInstance());
        com.stark.ironman.event.IronManArmorEvents.syncHulkbusterScaleModifiers(player);
        helper.assertTrue(
                player.getScale() >= 1.68F && player.getBbHeight() >= 3.0F,
                "Full 4/4 Hulkbuster must scale player to ~3.1 blocks tall, got height=" + player.getBbHeight()
        );

        var stand = new net.minecraft.world.entity.decoration.ArmorStand(helper.getLevel(), 0, 0, 0);
        stand.setPos(helper.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        stand.setItemSlot(EquipmentSlot.HEAD, ModItems.HULKBUSTER_HELMET.get().getDefaultInstance());
        stand.setItemSlot(EquipmentSlot.CHEST, ModItems.HULKBUSTER_CHESTPLATE.get().getDefaultInstance());
        stand.setItemSlot(EquipmentSlot.LEGS, ModItems.HULKBUSTER_LEGGINGS.get().getDefaultInstance());
        stand.setItemSlot(EquipmentSlot.FEET, ModItems.HULKBUSTER_BOOTS.get().getDefaultInstance());
        helper.getLevel().addFreshEntity(stand);
        com.stark.ironman.event.IronManArmorEvents.syncHulkbusterScaleModifiers(stand);
        helper.assertTrue(
                stand.getScale() >= 1.68F,
                "Display ArmorStand wearing 4/4 Hulkbuster must also scale to towering ~3 blocks"
        );

        // Removing helmet resets scale cleanly back to 1.0
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        com.stark.ironman.event.IronManArmorEvents.syncHulkbusterScaleModifiers(player);
        helper.assertTrue(
                Math.abs(player.getScale() - 1.0F) < 0.05F,
                "Removing Hulkbuster piece must revert scale cleanly back to 1.0"
        );

        // Trigger Seismic Foot Smash against nearby Husk
        BlockPos origin = new BlockPos(3, 2, 3);
        player.setPos(helper.absolutePos(origin).getBottomCenter());
        var husk = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, 4, 2, 3);
        float beforeHp = husk.getHealth();
        com.stark.ironman.suit.heavy.HeavyCombatController.handleSelectAttachment(
                player, com.stark.ironman.suit.heavy.HeavyAttachmentType.HB_SEISMIC_STOMP.getId());
        com.stark.ironman.suit.heavy.HeavyCombatController.handleUseActive(player, false);
        helper.assertTrue(husk.getHealth() < beforeHp, "Seismic Foot Smash must damage nearby enemies");
        helper.assertTrue(
                player.getData(ModAttachments.HEAVY_STATE).getStompAnimTicks() > 0,
                "Seismic Foot Smash must trigger stomp boot animation"
        );
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void markVBriefcaseAndSuitRemoteVeronicaFlow(GameTestHelper helper) {
        helper.assertTrue(
                helper.getLevel().getRecipeManager().byKey(IronManMod.id("mark_v_briefcase")).isPresent(),
                "Mark V Briefcase recipe must load"
        );
        helper.assertTrue(
                helper.getLevel().getRecipeManager().byKey(IronManMod.id("suit_remote")).isPresent(),
                "Suit Remote recipe must load"
        );
        helper.assertTrue(
                helper.getLevel().getRecipeManager().byKey(IronManMod.id("heavy_attachment_hb_seismic_stomp")).isPresent(),
                "Seismic Foot Smash attachment recipe must load"
        );

        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absolutePos(new BlockPos(2, 2, 2)).getBottomCenter());

        // 1. Mark V Briefcase fold + deploy roundtrip with existing clothing swap
        ItemStack briefcase = new ItemStack(ModItems.MARK_V_BRIEFCASE.get());
        ItemStack oldHelm = new ItemStack(Items.IRON_HELMET);
        player.setItemSlot(EquipmentSlot.HEAD, oldHelm);
        player.getInventory().add(ModItems.MARK_V_HELMET.get().getDefaultInstance());
        player.getInventory().add(ModItems.MARK_V_CHESTPLATE.get().getDefaultInstance());
        player.getInventory().add(ModItems.MARK_V_LEGGINGS.get().getDefaultInstance());
        player.getInventory().add(ModItems.MARK_V_BOOTS.get().getDefaultInstance());

        helper.assertTrue(
                com.stark.ironman.item.SuitBriefcaseItem.packMarkVIntoBriefcase(player, briefcase),
                "Briefcase must fold Mark V pieces cleanly"
        );
        helper.assertTrue(
                com.stark.ironman.item.SuitBriefcaseItem.deployOrToggleBriefcase(player, briefcase),
                "Briefcase must deploy Mark V suit onto player"
        );
        helper.assertTrue(
                com.stark.ironman.item.armor.IronManSuitHelper.hasFullSuit(player, IronManSuitTier.MARK_V),
                "Player must be wearing full 4/4 Mark V after briefcase deployment"
        );
        helper.assertTrue(
                player.getInventory().countItem(Items.IRON_HELMET) >= 1,
                "Displaced Iron Helmet must be preserved safely in inventory"
        );

        // 2. Charging Station dock + SuitRemote dispatch (Stage 3 Advanced direct swap + Hulkbuster Veronica Pod)
        BlockPos dockRel = new BlockPos(4, 2, 2);
        helper.setBlock(dockRel, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        BlockPos dockAbs = helper.absolutePos(dockRel);
        var station = (com.stark.ironman.block.entity.ChargingStationBlockEntity) helper.getLevel().getBlockEntity(dockAbs);
        helper.assertTrue(station != null, "Charging Station must exist");
        for (int i = 0; i < 6; i++) {
            station.getEnergyStorage().receiveEnergy(10_000, false);
        }

        // Dock Mark XLVI Advanced chest & call via Remote
        station.getInventory().setStackInSlot(
                com.stark.ironman.block.entity.ChargingStationBlockEntity.SLOT_CHEST,
                ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance()
        );
        ItemStack remote = new ItemStack(ModItems.SUIT_REMOTE.get());
        remote.set(com.stark.ironman.registry.ModDataComponents.LINKED_DOCK.get(),
                new com.stark.ironman.suit.LinkedDockComponent(helper.getLevel().dimension().location(), dockAbs));

        helper.assertTrue(
                com.stark.ironman.suit.SuitDispatchHelper.dispatchFromRemote(player, remote),
                "Linked Remote must dispatch docked Stage 3 suit"
        );
        helper.assertTrue(
                player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ADVANCED_CHESTPLATE.get()),
                "Player must equip dispatched Advanced Chestplate"
        );
        helper.assertTrue(
                station.getInventory().getStackInSlot(com.stark.ironman.block.entity.ChargingStationBlockEntity.SLOT_CHEST)
                        .is(ModItems.MARK_V_CHESTPLATE.get()),
                "Previous Mark V Chestplate must park cleanly back inside linked dock"
        );

        // Dock Hulkbuster set and summon Veronica Pod
        player.getCooldowns().removeCooldown(ModItems.SUIT_REMOTE.get());
        station.getInventory().setStackInSlot(com.stark.ironman.block.entity.ChargingStationBlockEntity.SLOT_HEAD,
                ModItems.HULKBUSTER_HELMET.get().getDefaultInstance());
        station.getInventory().setStackInSlot(com.stark.ironman.block.entity.ChargingStationBlockEntity.SLOT_CHEST,
                ModItems.HULKBUSTER_CHESTPLATE.get().getDefaultInstance());
        station.getInventory().setStackInSlot(com.stark.ironman.block.entity.ChargingStationBlockEntity.SLOT_LEGS,
                ModItems.HULKBUSTER_LEGGINGS.get().getDefaultInstance());
        station.getInventory().setStackInSlot(com.stark.ironman.block.entity.ChargingStationBlockEntity.SLOT_FEET,
                ModItems.HULKBUSTER_BOOTS.get().getDefaultInstance());
        helper.assertTrue(
                com.stark.ironman.suit.SuitDispatchHelper.dispatchFromRemote(player, remote),
                "Calling docked Hulkbuster must launch Veronica orbital pod"
        );
        var pods = helper.getLevel().getEntitiesOfClass(
                com.stark.ironman.entity.VeronicaPodEntity.class,
                player.getBoundingBox().inflate(10.0D, 64.0D, 10.0D)
        );
        helper.assertTrue(!pods.isEmpty(), "VeronicaPodEntity must spawn above calling player");

        // Fast-forward pod ticks until orbital touchdown & auto-equip
        for (int t = 0; t < 30 && pods.get(0).isAlive(); t++) {
            pods.get(0).tick();
        }
        helper.assertTrue(
                com.stark.ironman.item.armor.IronManSuitHelper.hasFullSuit(player, IronManSuitTier.HULKBUSTER),
                "Veronica touchdown must auto-equip full 4/4 Hulkbuster suit"
        );
        helper.assertTrue(
                player.getScale() >= 1.68F,
                "Veronica touchdown must activate ~3-block Hulkbuster scale"
        );
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void securityDataIntegrityAndRegressionFixes(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);

        // 1. Upgrade slot enforcement: ENERGY_CAPACITY -> CHESTPLATE only, MOVEMENT_SERVO -> LEGGINGS only
        ItemStack helmet = ModItems.POWERED_HELMET.get().getDefaultInstance();
        ItemStack chest = ModItems.POWERED_CHESTPLATE.get().getDefaultInstance();
        ItemStack legs = ModItems.POWERED_LEGGINGS.get().getDefaultInstance();
        ItemStack boots = ModItems.POWERED_BOOTS.get().getDefaultInstance();
        helper.assertFalse(
                SuitCustomizationHelper.installUpgrade(helmet, SuitUpgradeType.ENERGY_CAPACITY),
                "Energy Capacity module must not install onto helmets"
        );
        helper.assertTrue(
                SuitCustomizationHelper.installUpgrade(chest, SuitUpgradeType.ENERGY_CAPACITY),
                "Energy Capacity module must install onto chestplates"
        );
        helper.assertFalse(
                SuitCustomizationHelper.installUpgrade(chest, SuitUpgradeType.MOVEMENT_SERVO),
                "Movement Servo module must not install onto chestplates"
        );
        helper.assertTrue(
                SuitCustomizationHelper.installUpgrade(legs, SuitUpgradeType.MOVEMENT_SERVO),
                "Movement Servo module must install onto leggings"
        );
        helper.assertFalse(
                SuitCustomizationHelper.installUpgrade(boots, SuitUpgradeType.MOVEMENT_SERVO),
                "Movement Servo module must not install onto boots"
        );

        // 2. Suit Assembly preserves Enchantments & Custom Name across tier upgrades
        ItemStack mk2Chest = ModItems.MARK_II_CHESTPLATE.get().getDefaultInstance();
        var enchLookup = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Holder<Enchantment> protHolder = enchLookup.getOrThrow(Enchantments.PROTECTION);
        mk2Chest.enchant(protHolder, 3);
        mk2Chest.set(
                net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                net.minecraft.network.chat.Component.literal("Mark II Custom")
        );
        var mk3Recipe = SuitAssemblyRecipes.findMatch(
                mk2Chest,
                ModItems.ARC_REACTOR.get().getDefaultInstance(),
                ModItems.ADVANCED_ARMOR_PLATING.get().getDefaultInstance(),
                ModItems.REPULSOR_COMPONENT.get().getDefaultInstance()
        ).orElseThrow();
        ItemStack mk3Output = SuitAssemblyRecipes.createAssembledOutput(mk2Chest, mk3Recipe);
        helper.assertTrue(
                mk3Output.getEnchantmentLevel(protHolder) == 3,
                "Suit Assembly must preserve armor enchantments across tier upgrades"
        );
        helper.assertTrue(
                mk3Output.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME),
                "Suit Assembly must preserve custom item names across tier upgrades"
        );

        // 3. VeronicaPodEntity must not refund/duplicate pieces on chunk unload, only on destruction
        ItemStack[] podPieces = new ItemStack[]{
                ModItems.HULKBUSTER_HELMET.get().getDefaultInstance(),
                ModItems.HULKBUSTER_CHESTPLATE.get().getDefaultInstance(),
                ModItems.HULKBUSTER_LEGGINGS.get().getDefaultInstance(),
                ModItems.HULKBUSTER_BOOTS.get().getDefaultInstance()
        };
        var unloadedPod = new com.stark.ironman.entity.VeronicaPodEntity(helper.getLevel(), player, null, podPieces);
        helper.getLevel().addFreshEntity(unloadedPod);
        unloadedPod.remove(net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);
        helper.assertTrue(
                player.getInventory().countItem(ModItems.HULKBUSTER_CHESTPLATE.get()) == 0,
                "Chunk unload removal of Veronica pod must not duplicate armor into player inventory"
        );

        var destroyedPod = new com.stark.ironman.entity.VeronicaPodEntity(helper.getLevel(), player, null, podPieces);
        helper.getLevel().addFreshEntity(destroyedPod);
        destroyedPod.remove(net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        helper.assertTrue(
                player.getInventory().countItem(ModItems.HULKBUSTER_CHESTPLATE.get()) == 1,
                "Non-unload removal of undelivered Veronica pod must refund Hulkbuster pieces safely"
        );
        player.getInventory().clearContent();

        // 4. Curse of Binding armor cannot be stripped by Charging Station dock toggle in survival
        Holder<Enchantment> bindingHolder = enchLookup.getOrThrow(Enchantments.BINDING_CURSE);
        ItemStack cursedHelm = new ItemStack(Items.IRON_HELMET);
        cursedHelm.enchant(bindingHolder, 1);
        player.setItemSlot(EquipmentSlot.HEAD, cursedHelm);
        BlockPos stationRel = new BlockPos(2, 2, 2);
        helper.setBlock(stationRel, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        var dock = (ChargingStationBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(stationRel));
        helper.assertTrue(dock != null, "Charging Station must exist");
        dock.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_HEAD, ModItems.POWERED_HELMET.get().getDefaultInstance());
        dock.toggleDockEquippedSuit(player);
        helper.assertTrue(
                player.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET),
                "Charging Station swap must not strip Curse of Binding armor in survival mode"
        );

        // 5. CgsAmmoHelper peek helpers read ammo status without consuming inventory items
        var gatlingPeek = com.stark.ironman.suit.heavy.CgsAmmoHelper.peekGatlingRound(player);
        helper.assertTrue(
                gatlingPeek != com.stark.ironman.suit.heavy.CgsAmmoHelper.BulletResult.NONE,
                "peekGatlingRound must return a valid result"
        );
        var rocketPeek = com.stark.ironman.suit.heavy.CgsAmmoHelper.peekRocket(player);
        helper.assertTrue(
                rocketPeek != com.stark.ironman.suit.heavy.CgsAmmoHelper.RocketResult.NONE,
                "peekRocket must return a valid result"
        );

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void p0AutomationJarvisAndConfigVerification(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos stationPos = new BlockPos(3, 2, 3);
        BlockPos redstonePos = new BlockPos(3, 2, 4);
        helper.setBlock(stationPos, ModBlocks.SUIT_ASSEMBLY_STATION.get().defaultBlockState());
        BlockPos absStation = helper.absolutePos(stationPos);

        var be = level.getBlockEntity(absStation);
        helper.assertTrue(be instanceof SuitAssemblyStationBlockEntity, "SuitAssemblyStationBlockEntity must exist");
        SuitAssemblyStationBlockEntity station = (SuitAssemblyStationBlockEntity) be;
        for (int i = 0; i < 16; i++) {
            station.getEnergyStorage().receiveEnergy(8_000, false);
        }

        // Load Mark I -> Mark II guided recipe and check comparator signal == 7 (ready)
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE, ModItems.PROTOTYPE_CHESTPLATE.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_CORE, ModItems.ARC_REACTOR.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING, ModItems.ARMOR_PLATING.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ModItems.MAGNETIC_STABILIZER.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT, ModItems.BLUEPRINT_MARK_II.get().getDefaultInstance());

        helper.assertTrue(
                helper.getBlockState(stationPos).getAnalogOutputSignal(level, absStation) == 7,
                "Ready Suit Assembly Station must emit comparator signal 7"
        );

        // 1. Rising-edge redstone pulse triggers Suit Assembly Station automatically
        helper.setBlock(redstonePos, net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.assertTrue(
                station.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT).is(ModItems.MARK_II_CHESTPLATE.get()),
                "Redstone rising edge must automatically assemble Mark II Chestplate"
        );
        helper.assertTrue(
                helper.getBlockState(stationPos).getAnalogOutputSignal(level, absStation) == 15,
                "Suit Assembly Station with assembled output must emit comparator signal 15"
        );

        // 2. FakePlayer (e.g. Create Deployer) right-clicking station triggers assembly cleanly without opening GUI
        helper.setBlock(redstonePos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE, ModItems.PROTOTYPE_HELMET.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_CORE, ModItems.ENERGY_CELL.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING, ModItems.ARMOR_PLATING.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ModItems.ADVANCED_CIRCUITRY.get().getDefaultInstance());
        var fakePlayer = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        helper.getBlockState(stationPos).useWithoutItem(
                level,
                fakePlayer,
                new BlockHitResult(Vec3.atCenterOf(absStation), Direction.UP, absStation, false)
        );
        helper.assertTrue(
                station.getInventory().getStackInSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT).is(ModItems.MARK_II_HELMET.get()),
                "FakePlayer Deployer interaction must trigger automated assembly"
        );

        // 3. Per-player J.A.R.V.I.S. attachment flag & IronManConfig 8-tier defaults
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var state = player.getData(ModAttachments.SUIT_STATE);
        helper.assertTrue(state.isJarvisEnabled(), "J.A.R.V.I.S. must default to enabled per player");
        state.setJarvisEnabled(false);
        helper.assertFalse(state.isJarvisEnabled(), "Per-player J.A.R.V.I.S. toggle must persist on SuitStateAttachment");

        for (IronManSuitTier tier : IronManSuitTier.values()) {
            helper.assertTrue(
                    com.stark.ironman.config.IronManConfig.getTierMaxEnergy(tier) == tier.getBaseMaxEnergy(),
                    "Config max FE default must match tier base max FE for " + tier
            );
        }

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void p1SuitRolesAndQuickDockVerification(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos chargerPos = new BlockPos(4, 2, 4);
        helper.setBlock(chargerPos, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        BlockPos absCharger = helper.absolutePos(chargerPos);

        // 1. Charging Station Sneak+Right-Click quick-docks worn armor
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.PROTOTYPE_CHESTPLATE.get().getDefaultInstance());
        player.setShiftKeyDown(true);
        helper.getBlockState(chargerPos).useWithoutItem(
                level,
                player,
                new BlockHitResult(Vec3.atCenterOf(absCharger), Direction.UP, absCharger, false)
        );
        var charger = (ChargingStationBlockEntity) level.getBlockEntity(absCharger);
        helper.assertTrue(charger != null && charger.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST).is(ModItems.PROTOTYPE_CHESTPLATE.get()),
                "Sneak+Right-Click on Charging Station must quick-dock worn suit piece");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).isEmpty(),
                "Quick-docked piece must move off player");
        player.setShiftKeyDown(false);

        // 2. Mark XLVI (Advanced) Surgical Unibeam gets 35% shorter cooldown ONLY when wearing full 4/4 set
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance());
        helper.assertTrue(SuitCombatController.activateUnibeam(player), "Partial Advanced Chestplate can fire base Unibeam");
        helper.assertTrue(
                player.getData(ModAttachments.SUIT_STATE).getUnibeamCooldown() == com.stark.ironman.config.IronManConfig.UNIBEAM_COOLDOWN_TICKS.get(),
                "Partial Advanced Chestplate must receive standard cooldown without full set"
        );
        player.getData(ModAttachments.SUIT_STATE).setUnibeamCooldown(0);

        player.setItemSlot(EquipmentSlot.HEAD, ModItems.ADVANCED_HELMET.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.ADVANCED_LEGGINGS.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.ADVANCED_BOOTS.get().getDefaultInstance());
        helper.assertTrue(SuitCombatController.activateUnibeam(player), "Full Mark XLVI Unibeam must fire");
        int advCd = player.getData(ModAttachments.SUIT_STATE).getUnibeamCooldown();
        helper.assertTrue(advCd > 0 && advCd < com.stark.ironman.config.IronManConfig.UNIBEAM_COOLDOWN_TICKS.get(),
                "Full Mark XLVI Unibeam must have reduced cooldown, got " + advCd);

        // Also verify partial Leggings/Boots alone do NOT grant speed/fall buffs
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.tick();
        helper.assertTrue(
                Math.abs(player.getAttributeValue(Attributes.MOVEMENT_SPEED) - player.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)) < 0.0001D,
                "Partial Leggings/Boots must NOT grant suit movement speed buff"
        );
        helper.assertTrue(
                com.stark.ironman.item.armor.IronManSuitHelper.getFallDamageReduction(player) == 0.0F,
                "Partial Boots must NOT grant full-suit fall damage reduction"
        );

        // 3. Full Hulkbuster negates fire damage when energized
        player.setItemSlot(EquipmentSlot.HEAD, ModItems.HULKBUSTER_HELMET.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.HULKBUSTER_CHESTPLATE.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.HULKBUSTER_LEGGINGS.get().getDefaultInstance());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.HULKBUSTER_BOOTS.get().getDefaultInstance());
        float hpBefore = player.getHealth();
        player.hurt(level.damageSources().inFire(), 6.0F);
        helper.assertTrue(player.getHealth() == hpBefore, "Full Hulkbuster must negate fire damage when energized");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void p2CoolantAndDeepCreateVerification(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos reactorRel = new BlockPos(1, 2, 2);
        BlockPos chargerRel = new BlockPos(2, 2, 2);
        helper.setBlock(reactorRel, ModBlocks.ARC_REACTOR_STATION.get().defaultBlockState());
        helper.setBlock(chargerRel, ModBlocks.CHARGING_STATION.get().defaultBlockState());

        BlockPos absReactor = helper.absolutePos(reactorRel);
        BlockPos absCharger = helper.absolutePos(chargerRel);

        // 1. Standalone FluidHandler capability accepts Water coolant and boosts Arc Reactor synthesis (2x)
        var reactorFluid = level.getCapability(Capabilities.FluidHandler.BLOCK, absReactor, Direction.UP);
        var chargerFluid = level.getCapability(Capabilities.FluidHandler.BLOCK, absCharger, Direction.UP);
        helper.assertTrue(reactorFluid != null && chargerFluid != null,
                "Arc Reactor Station and Charging Station must expose FluidHandler coolant capability");

        int filledR = reactorFluid.fill(new net.neoforged.neoforge.fluids.FluidStack(
                net.minecraft.world.level.material.Fluids.WATER, 1_000),
                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        int filledC = chargerFluid.fill(new net.neoforged.neoforge.fluids.FluidStack(
                net.minecraft.world.level.material.Fluids.WATER, 1_000),
                net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(filledR == 1_000 && filledC == 1_000, "Water coolant must fill both stations cleanly");

        var reactorBe = (ArcReactorStationBlockEntity) level.getBlockEntity(absReactor);
        helper.assertTrue(reactorBe != null, "ArcReactorStationBlockEntity missing");
        reactorBe.getEnergyStorage().receiveEnergy(4_000, false);
        reactorBe.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CORE, ModItems.ARC_REACTOR_COMPONENT.get().getDefaultInstance());
        reactorBe.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CATALYST, ModItems.MICROPROCESSOR.get().getDefaultInstance());
        reactorBe.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CRYSTAL, ModItems.ENERGY_CRYSTAL.get().getDefaultInstance());
        ArcReactorStationBlockEntity.serverTick(level, absReactor, helper.getBlockState(reactorRel), reactorBe);
        helper.assertTrue(reactorBe.getProgress() == 2,
                "Cooled Arc Reactor Station must advance at 2x speed per tick, got " + reactorBe.getProgress());
        helper.assertTrue(reactorBe.getCoolantAmount() == 995,
                "Cooled synthesis tick must consume 5 mB coolant, remaining " + reactorBe.getCoolantAmount());

        // 2. Cooled Charging Station boosts docked suit charge throughput by +50% on high-tier suits (12,000 FE/t receive cap)
        var chargerBe = (ChargingStationBlockEntity) level.getBlockEntity(absCharger);
        helper.assertTrue(chargerBe != null, "ChargingStationBlockEntity missing");
        chargerBe.getEnergyStorage().receiveEnergy(10_000, false);
        ItemStack discharged = ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance();
        com.stark.ironman.energy.SuitEnergyHelper.setEnergy(discharged, 0);
        chargerBe.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_CHEST, discharged);
        int baseRate = com.stark.ironman.config.IronManConfig.getChargingStationTransferRate();
        ChargingStationBlockEntity.serverTick(level, absCharger, helper.getBlockState(chargerRel), chargerBe);
        int charged = com.stark.ironman.energy.SuitEnergyHelper.getEnergy(
                chargerBe.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST));
        helper.assertTrue(charged > baseRate,
                "Cooled Charging Station must charge faster than base rate (" + baseRate + "), got " + charged);

        if (IronManMod.isCreateLoaded()) {
            com.stark.ironman.compat.create.CreateGameTestHelper.verifyP2DeepCreateIntegration(helper);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void p3VisualAndImmersionFeatures(GameTestHelper helper) {
        var level = helper.getLevel();

        // 1. Charging Station Glass Showcase Pod toggle & NBT persistence
        BlockPos chargerRel = new BlockPos(1, 2, 1);
        helper.setBlock(chargerRel, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        BlockPos absCharger = helper.absolutePos(chargerRel);
        var chargerBe = (ChargingStationBlockEntity) level.getBlockEntity(absCharger);
        helper.assertTrue(chargerBe != null, "ChargingStationBlockEntity missing");
        helper.assertFalse(chargerBe.isShowcaseMode(), "Showcase pod mode should default to false");

        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(absCharger.getX() + 0.5D, absCharger.getY() + 1.0D, absCharger.getZ() + 0.5D);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_PANE, 1));
        var glassHit = new BlockHitResult(Vec3.atCenterOf(absCharger), Direction.NORTH, absCharger, false);
        helper.getBlockState(chargerRel).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, glassHit);
        helper.assertTrue(chargerBe.isShowcaseMode(), "Clicking Charging Station with Glass Pane must enable Showcase Pod");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "Toggling showcase pod with glass must not consume the glass pane");

        var savedTag = chargerBe.saveWithoutMetadata(level.registryAccess());
        var reloadedCharger = new ChargingStationBlockEntity(absCharger, helper.getBlockState(chargerRel));
        reloadedCharger.loadWithComponents(savedTag, level.registryAccess());
        helper.assertTrue(reloadedCharger.isShowcaseMode(), "Showcase pod flag must persist across NBT save/load");

        // 2. Stark Holo-Table modes, tier cycling, preview inspection, and Tactical Radar comparator signal
        BlockPos tableRel = new BlockPos(3, 2, 1);
        helper.setBlock(tableRel, ModBlocks.HOLO_TABLE.get().defaultBlockState());
        BlockPos absTable = helper.absolutePos(tableRel);
        var tableBe = (HoloTableBlockEntity) level.getBlockEntity(absTable);
        helper.assertTrue(tableBe != null, "HoloTableBlockEntity missing");
        helper.assertTrue(tableBe.getProjectionMode() == HoloTableBlockEntity.MODE_SUIT_BLUEPRINT, "Holo-Table must start in Suit Blueprint mode");

        helper.assertTrue(tableBe.cycleMode() == HoloTableBlockEntity.MODE_TACTICAL_RADAR, "Mode must cycle to Tactical Radar");
        var zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new BlockPos(3, 2, 4));
        helper.assertTrue(zombie != null, "Test Husk missing");
        int radarSignal = helper.getBlockState(tableRel).getAnalogOutputSignal(level, absTable);
        helper.assertTrue(radarSignal >= 1, "Tactical Radar mode must emit comparator signal >= 1 near hostiles, got " + radarSignal);

        helper.assertTrue(tableBe.inspectItem(ModItems.MARK_II_CHESTPLATE.get().getDefaultInstance()),
                "Inspecting Mark II armor must configure Holo-Table");
        helper.assertTrue(tableBe.getProjectedTier() == IronManSuitTier.MARK_II, "Projected tier must update to Mark II");
        helper.assertTrue(tableBe.getProjectedArmorSet().length == 4, "Holo-Table must project full 4-piece armor hologram");
        helper.assertTrue(helper.getBlockState(tableRel).is(com.stark.ironman.item.TonysWrenchHelper.WRENCH_PICKUP_TAG),
                "Holo-Table must support wrench_pickup tag");

        // 3. Veronica orbital drop target sync
        ItemStack[] hbSet = {
                ModItems.HULKBUSTER_HELMET.get().getDefaultInstance(),
                ModItems.HULKBUSTER_CHESTPLATE.get().getDefaultInstance(),
                ModItems.HULKBUSTER_LEGGINGS.get().getDefaultInstance(),
                ModItems.HULKBUSTER_BOOTS.get().getDefaultInstance()
        };
        VeronicaPodEntity pod = new VeronicaPodEntity(level, player, null, hbSet);
        Vec3 target = pod.getSyncedTargetPos();
        helper.assertTrue(Math.abs(target.x - player.getX()) < 0.2D && Math.abs(target.z - player.getZ()) < 0.2D,
                "Veronica pod must sync player XZ drop target");

        // 4. Unibeam capacitor wind-up before discharge
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance());
        helper.assertTrue(SuitCombatController.startUnibeamCharge(player), "Stage 3 chestplate must start Unibeam charge");
        var state = player.getData(ModAttachments.SUIT_STATE);
        helper.assertTrue(state.isChargingUnibeam(), "Unibeam charge flag must be active after startUnibeamCharge");
        helper.assertTrue(state.getUnibeamCooldown() == 0, "Cooldown must not start until wind-up completes");

        for (int t = 0; t < com.stark.ironman.suit.SuitStateAttachment.UNIBEAM_CHARGE_DURATION; t++) {
            SuitCombatController.tickUnibeamCharge(player);
        }
        helper.assertFalse(state.isChargingUnibeam(), "Unibeam charge must reset after firing");
        helper.assertTrue(state.getUnibeamCooldown() > 0, "Unibeam cooldown must apply after wind-up fires");
        helper.assertTrue(state.getUnibeamFlashTicks() == 12, "Unibeam recoil flash must trigger after wind-up fires");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void phase6VisualSyncAndFinishParityVerification(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos stationRel = new BlockPos(2, 2, 2);
        helper.setBlock(stationRel, ModBlocks.ARMOR_STATION.get().defaultBlockState());
        var station = (ArmorStationBlockEntity) level.getBlockEntity(helper.absolutePos(stationRel));
        helper.assertTrue(station != null, "ArmorStationBlockEntity missing");

        // 1. Custom finish parity: Mark I stays raw, post-Prototype tiers cycle finishes
        station.getInventory().setStackInSlot(ArmorStationBlockEntity.SLOT_ARMOR, ModItems.PROTOTYPE_CHESTPLATE.get().getDefaultInstance());
        helper.assertFalse(station.cycleColorPreset(), "Mark I Prototype must reject color finish cycling");

        for (ItemStack chest : new ItemStack[]{
                ModItems.MARK_II_CHESTPLATE.get().getDefaultInstance(),
                ModItems.WAR_MACHINE_CHESTPLATE.get().getDefaultInstance(),
                ModItems.HULKBUSTER_CHESTPLATE.get().getDefaultInstance(),
                ModItems.NANOTECH_CHESTPLATE.get().getDefaultInstance()
        }) {
            station.getInventory().setStackInSlot(ArmorStationBlockEntity.SLOT_ARMOR, chest);
            helper.assertTrue(station.cycleColorPreset(), chest.getItem() + " must support custom color finish cycling");
            helper.assertTrue(
                    SuitCustomizationHelper.getColorPreset(station.getInventory().getStackInSlot(ArmorStationBlockEntity.SLOT_ARMOR)) == com.stark.ironman.suit.SuitColorPreset.STEALTH,
                    chest.getItem() + " must advance cleanly to STEALTH preset"
            );
        }

        // 2. Synced deploy sweep timer + STREAM_CODEC round-trip
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        SuitDispatchHelper.equipDispatchedSuit(player, new ItemStack[]{
                ModItems.NANOTECH_HELMET.get().getDefaultInstance(),
                ModItems.NANOTECH_CHESTPLATE.get().getDefaultInstance(),
                ModItems.NANOTECH_LEGGINGS.get().getDefaultInstance(),
                ModItems.NANOTECH_BOOTS.get().getDefaultInstance()
        }, null);
        var suitState = player.getData(ModAttachments.SUIT_STATE);
        helper.assertTrue(suitState.getSuitDeployTicks() == com.stark.ironman.suit.SuitStateAttachment.SUIT_DEPLOY_DURATION,
                "Remote/dispatch equip must start bystander suitDeployTicks wave");

        var buf = io.netty.buffer.Unpooled.buffer();
        try {
            com.stark.ironman.suit.SuitStateAttachment.STREAM_CODEC.encode(buf, suitState);
            var decoded = com.stark.ironman.suit.SuitStateAttachment.STREAM_CODEC.decode(buf);
            helper.assertTrue(decoded.getSuitDeployTicks() == suitState.getSuitDeployTicks(),
                    "SuitStateAttachment STREAM_CODEC must round-trip suitDeployTicks");
        } finally {
            buf.release();
        }

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void highSeverityBugRegressionChecks(GameTestHelper helper) {
        var level = helper.getLevel();

        // 1. Breaking an ACTIVE=true SuitAssemblyStation must leave AIR (never respawn via dropInventory)
        BlockPos asmRel = new BlockPos(2, 2, 2);
        BlockPos asmAbs = helper.absolutePos(asmRel);
        helper.setBlock(asmRel, ModBlocks.SUIT_ASSEMBLY_STATION.get().defaultBlockState());
        var station = (SuitAssemblyStationBlockEntity) level.getBlockEntity(asmAbs);
        helper.assertTrue(station != null, "SuitAssemblyStationBlockEntity missing");
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE, ModItems.PROTOTYPE_CHESTPLATE.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_CORE, ModItems.ARC_REACTOR.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING, ModItems.ARMOR_PLATING.get().getDefaultInstance());
        station.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ModItems.MAGNETIC_STABILIZER.get().getDefaultInstance());
        helper.assertTrue(
                level.getBlockState(asmAbs).getValue(com.stark.ironman.block.SuitAssemblyStationBlock.ACTIVE),
                "SuitAssemblyStation should become ACTIVE=true with a valid recipe"
        );
        level.removeBlock(asmAbs, false);
        helper.assertTrue(level.isEmptyBlock(asmAbs), "Breaking ACTIVE SuitAssemblyStation must leave AIR");

        // 2. Mark V briefcase packing must respect Curse of Binding in armor slots
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack boundMarkV = ModItems.MARK_V_CHESTPLATE.get().getDefaultInstance();
        var enchReg = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        boundMarkV.enchant(enchReg.getHolderOrThrow(Enchantments.BINDING_CURSE), 1);
        player.setItemSlot(EquipmentSlot.CHEST, boundMarkV);
        ItemStack briefcase = ModItems.MARK_V_BRIEFCASE.get().getDefaultInstance();
        com.stark.ironman.item.SuitBriefcaseItem.packMarkVIntoBriefcase(player, briefcase);
        helper.assertTrue(
                player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.MARK_V_CHESTPLATE.get()),
                "Curse of Binding Mark V chestplate must stay equipped when packing briefcase"
        );

        // 3. Remote dispatch failure must apply cooldown (prevents unthrottled unloaded-chunk thrashing)
        ItemStack remote = new ItemStack(ModItems.SUIT_REMOTE.get());
        remote.set(com.stark.ironman.registry.ModDataComponents.LINKED_DOCK.get(),
                new com.stark.ironman.suit.LinkedDockComponent(level.dimension().location(), asmAbs));
        helper.assertFalse(SuitDispatchHelper.dispatchFromRemote(player, remote), "Missing dock must fail dispatch");
        helper.assertTrue(player.getCooldowns().isOnCooldown(ModItems.SUIT_REMOTE.get()),
                "Failed remote dispatch must apply short cooldown");

        // 4. Switching into AEGIS_SHIELD in Combat Mode must consume FE (or retract if depleted) & clear aegisActive on swap
        ItemStack nanoChest = ModItems.NANOTECH_CHESTPLATE.get().getDefaultInstance();
        SuitEnergyHelper.setReactorTier(nanoChest, 2);
        SuitEnergyHelper.setEnergy(nanoChest, 50_000);
        var nanoComp = com.stark.ironman.suit.nano.NanoAttachmentsComponent.EMPTY
                .withUnlocked(com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER)
                .withUnlocked(com.stark.ironman.suit.nano.NanoAttachmentType.AEGIS_SHIELD)
                .withActive(com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER);
        nanoChest.set(com.stark.ironman.registry.ModDataComponents.NANO_ATTACHMENTS.get(), nanoComp);
        player.setItemSlot(EquipmentSlot.CHEST, nanoChest);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        var nanoState = player.getData(ModAttachments.NANO_STATE);
        com.stark.ironman.suit.combatmode.CombatModeController.engageNanoMode(
                player, com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER);
        helper.assertTrue(
                com.stark.ironman.suit.combatmode.CombatModeController.isCombatModeActive(player),
                "Should enter Combat Mode with BLADE_BUCKLER"
        );
        int beforeFe = SuitEnergyHelper.getEnergy(player.getItemBySlot(EquipmentSlot.CHEST));
        com.stark.ironman.suit.nano.NanoCombatController.handleSelectAttachment(
                player, com.stark.ironman.suit.nano.NanoAttachmentType.AEGIS_SHIELD.getId());
        helper.assertTrue(nanoState.isAegisActive(), "Swapping to AEGIS_SHIELD in Combat Mode must activate aegisActive");
        helper.assertTrue(SuitEnergyHelper.getEnergy(player.getItemBySlot(EquipmentSlot.CHEST)) < beforeFe,
                "Swapping to AEGIS_SHIELD in Combat Mode must consume FE");

        com.stark.ironman.suit.nano.NanoCombatController.handleSelectAttachment(
                player, com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER.getId());
        helper.assertFalse(nanoState.isAegisActive(), "Swapping off AEGIS_SHIELD must clear aegisActive");

        SuitEnergyHelper.setEnergy(player.getItemBySlot(EquipmentSlot.CHEST), 0);
        com.stark.ironman.suit.nano.NanoCombatController.handleSelectAttachment(
                player, com.stark.ironman.suit.nano.NanoAttachmentType.AEGIS_SHIELD.getId());
        helper.assertFalse(nanoState.isAegisActive(), "Unpowered swap to AEGIS_SHIELD must not activate aegisActive");
        helper.assertFalse(com.stark.ironman.suit.combatmode.CombatModeController.isCombatModeActive(player),
                "Unpowered swap to AEGIS_SHIELD must retract Combat Mode instead of manifesting a free shield");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mediumSeverityBugRegressionChecks(GameTestHelper helper) {
        var level = helper.getLevel();

        // 1. ChargingStation ItemHandler protects reactor/upgrade slots and uncharged armor, releases charged armor
        BlockPos chargerRel = new BlockPos(2, 2, 2);
        BlockPos chargerAbs = helper.absolutePos(chargerRel);
        helper.setBlock(chargerRel, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        var charger = (ChargingStationBlockEntity) level.getBlockEntity(chargerAbs);
        helper.assertTrue(charger != null, "ChargingStationBlockEntity missing");
        ItemStack unchargedHelm = ModItems.POWERED_HELMET.get().getDefaultInstance();
        SuitEnergyHelper.setEnergy(unchargedHelm, 0);
        charger.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_HEAD, unchargedHelm);
        charger.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_REACTOR, ModItems.ARC_REACTOR.get().getDefaultInstance());
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, chargerAbs, Direction.UP);
        helper.assertTrue(handler != null, "ChargingStation ItemHandler capability missing");
        helper.assertTrue(handler.extractItem(ChargingStationBlockEntity.SLOT_REACTOR, 1, false).isEmpty(),
                "Must not extract installed Arc Reactor via automation");
        helper.assertTrue(handler.extractItem(ChargingStationBlockEntity.SLOT_HEAD, 1, false).isEmpty(),
                "Must not extract uncharged armor via automation");
        SuitEnergyHelper.setEnergy(
                charger.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_HEAD),
                SuitEnergyHelper.getMaxEnergy(unchargedHelm)
        );
        helper.assertFalse(handler.extractItem(ChargingStationBlockEntity.SLOT_HEAD, 1, true).isEmpty(),
                "Must allow extracting fully charged armor via automation");

        // 2. Ground Pound rejects re-triggering while already groundPounding (no wasted FE)
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack advChest = ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance();
        SuitEnergyHelper.setReactorTier(advChest, 2);
        SuitEnergyHelper.setEnergy(advChest, 50_000);
        ItemStack advBoots = ModItems.ADVANCED_BOOTS.get().getDefaultInstance();
        SuitEnergyHelper.setEnergy(advBoots, 50_000);
        player.setItemSlot(EquipmentSlot.CHEST, advChest);
        player.setItemSlot(EquipmentSlot.FEET, advBoots);
        player.setOnGround(false);
        player.getData(ModAttachments.SUIT_STATE).setGroundPounding(true);
        helper.assertFalse(SuitCombatController.activateGroundPound(player),
                "activateGroundPound must reject re-trigger while already pounding");
        helper.assertTrue(SuitEnergyHelper.getEnergy(player.getItemBySlot(EquipmentSlot.FEET)) == 50_000,
                "Rejected Ground Pound must not consume FE");
        player.getData(ModAttachments.SUIT_STATE).setGroundPounding(false);

        // 3. Integrated Nano shield blocking is disallowed during Combat Mode
        ItemStack nanoChest = ModItems.NANOTECH_CHESTPLATE.get().getDefaultInstance();
        SuitEnergyHelper.setReactorTier(nanoChest, 2);
        SuitEnergyHelper.setEnergy(nanoChest, 50_000);
        nanoChest.set(com.stark.ironman.registry.ModDataComponents.NANO_ATTACHMENTS.get(),
                com.stark.ironman.suit.nano.NanoAttachmentsComponent.EMPTY
                        .withUnlocked(com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER)
                        .withActive(com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER));
        player.setItemSlot(EquipmentSlot.CHEST, nanoChest);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        var nanoState = player.getData(ModAttachments.NANO_STATE);
        nanoState.setShieldBlocking(true);
        com.stark.ironman.suit.combatmode.CombatModeController.engageNanoMode(
                player, com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER);
        helper.assertFalse(com.stark.ironman.suit.nano.NanoCombatController.isIntegratedShieldBlocking(player),
                "Integrated shield blocking must be false while Combat Mode is active");
        com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(player);

        // 4. SuitActionPayload cooldown helper allows first press, rejects immediate spam, resets after interval
        var suitState = player.getData(ModAttachments.SUIT_STATE);
        helper.assertTrue(suitState.tryAcquireSuitActionCooldown(10, 3), "First action at tick 10 allowed");
        helper.assertFalse(suitState.tryAcquireSuitActionCooldown(12, 3), "Action at tick 12 blocked by 3-tick cooldown");
        helper.assertTrue(suitState.tryAcquireSuitActionCooldown(13, 3), "Action at tick 13 allowed");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void phase51MultiDockHangarAndHouseParty(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absolutePos(new BlockPos(5, 2, 5)).getBottomCenter());

        // Set up 3 docks: Dock 0 = Prototype (Stage 1, ineligible for House Party), Dock 1 = Mark III (energized Stage 2), Dock 2 = Advanced (Stage 3)
        BlockPos d0Rel = new BlockPos(1, 2, 1);
        BlockPos d1Rel = new BlockPos(3, 2, 1);
        BlockPos d2Rel = new BlockPos(5, 2, 1);
        BlockPos d0Abs = helper.absolutePos(d0Rel);
        BlockPos d1Abs = helper.absolutePos(d1Rel);
        BlockPos d2Abs = helper.absolutePos(d2Rel);
        helper.setBlock(d0Rel, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        helper.setBlock(d1Rel, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        helper.setBlock(d2Rel, ModBlocks.CHARGING_STATION.get().defaultBlockState());

        var st0 = (ChargingStationBlockEntity) level.getBlockEntity(d0Abs);
        var st1 = (ChargingStationBlockEntity) level.getBlockEntity(d1Abs);
        var st2 = (ChargingStationBlockEntity) level.getBlockEntity(d2Abs);
        helper.assertTrue(st0 != null && st1 != null && st2 != null, "All 3 ChargingStations must exist");

        st0.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_CHEST, ModItems.PROTOTYPE_CHESTPLATE.get().getDefaultInstance());
        ItemStack mk3 = ModItems.POWERED_CHESTPLATE.get().getDefaultInstance();
        SuitEnergyHelper.setReactorTier(mk3, 1);
        SuitEnergyHelper.setEnergy(mk3, 60_000);
        st1.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_CHEST, mk3);
        st1.getEnergyStorage().receiveEnergy(100_000, false);
        st1.getEnergyStorage().receiveEnergy(100_000, false);
        st1.getEnergyStorage().receiveEnergy(100_000, false);

        ItemStack adv = ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance();
        SuitEnergyHelper.setReactorTier(adv, 2);
        SuitEnergyHelper.setEnergy(adv, 100_000);
        st2.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_CHEST, adv);
        st2.getEnergyStorage().receiveEnergy(100_000, false);
        st2.getEnergyStorage().receiveEnergy(100_000, false);
        st2.getEnergyStorage().receiveEnergy(100_000, false);

        // Link all 3 docks onto one SuitRemoteItem via LinkedHangarComponent
        var dim = level.dimension().location();
        var hangar = com.stark.ironman.suit.LinkedHangarComponent.EMPTY
                .withAddedOrUpdated(dim, d0Abs, "Proto Bay")
                .withAddedOrUpdated(dim, d1Abs, "Mark III Bay")
                .withAddedOrUpdated(dim, d2Abs, "Mark XLVI Bay");
        helper.assertTrue(hangar != null && hangar.docks().size() == 3, "Remote must store 3 named docks");
        hangar = hangar.withRenamed(1, "Alpha Guard");
        helper.assertTrue("Alpha Guard".equals(hangar.getEntry(1).label()), "Dock rename must persist");

        ItemStack remote = new ItemStack(ModItems.SUIT_REMOTE.get());
        com.stark.ironman.item.SuitRemoteItem.setHangar(remote, hangar);

        // 1. Trigger House Party Protocol: Prototype skipped; Mark III + Advanced launched as autonomous sentries
        int deployed = com.stark.ironman.suit.HousePartyController.deployHouseParty(player, remote);
        helper.assertTrue(deployed == 2, "Expected 2 energized Stage 2+ suits launched, got " + deployed);
        helper.assertTrue(!st0.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST).isEmpty(),
                "Stage 1 Prototype must remain docked");
        helper.assertTrue(st1.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST).isEmpty(),
                "Launched Mark III must be removed atomically from dock");
        helper.assertTrue(st2.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST).isEmpty(),
                "Launched Advanced must be removed atomically from dock");

        // 2. Spawn nearby Husk and step sentries so they target & fire RepulsorBlastEntity bolts
        var husk = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, 7, 2, 5);
        var sentries = level.getEntitiesOfClass(
                com.stark.ironman.entity.HousePartySentryEntity.class,
                player.getBoundingBox().inflate(16.0D)
        );
        helper.assertTrue(sentries.size() == 2, "2 HousePartySentryEntity companions must exist");
        for (int t = 0; t < 20; t++) {
            for (var sentry : sentries) {
                if (sentry.isAlive()) {
                    sentry.tick();
                }
            }
        }
        var bolts = level.getEntitiesOfClass(
                com.stark.ironman.entity.RepulsorBlastEntity.class,
                husk.getBoundingBox().inflate(24.0D)
        );
        helper.assertTrue(!bolts.isEmpty(), "House Party sentries must fire RepulsorBlastEntity at hostile Husk");

        // 3. Recall returns every chestplate cleanly back to its linked dock (zero loss / zero dupe)
        int recalled = com.stark.ironman.suit.HousePartyController.recallAllForOwner(player);
        helper.assertTrue(recalled == 2, "Recall must dismiss both active sentries");
        helper.assertTrue(st1.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST).is(ModItems.POWERED_CHESTPLATE.get()),
                "Mark III chestplate must return safely to dock 1");
        helper.assertTrue(st2.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST).is(ModItems.ADVANCED_CHESTPLATE.get()),
                "Advanced chestplate must return safely to dock 2");

        // 4. Multi-dock direct dispatch targeting index 2 (Mark XLVI) works after clearing remote cooldown
        player.getCooldowns().removeCooldown(ModItems.SUIT_REMOTE.get());
        helper.assertTrue(SuitDispatchHelper.dispatchFromRemote(player, remote, 2),
                "Multi-dock direct dispatch from index 2 must succeed");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.ADVANCED_CHESTPLATE.get()),
                "Player must receive Advanced chestplate from dock index 2");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void phase52DataDrivenRecipesAndDataMaps(GameTestHelper helper) {
        var level = helper.getLevel();

        // 1. All 28 ironman:suit_assembly recipes must load from datapack RecipeManager
        var holders = level.getRecipeManager().getAllRecipesFor(
                com.stark.ironman.registry.ModRecipes.SUIT_ASSEMBLY_TYPE.get());
        helper.assertTrue(holders.size() == 28,
                "Expected 28 loaded ironman:suit_assembly recipes from RecipeManager, got " + holders.size());

        // 2. Live SuitAssemblyRecipes.findMatch(level, ...) matches datapack entries (e.g., Mark I -> Mark II chest)
        var matchOpt = SuitAssemblyRecipes.findMatch(
                level,
                ModItems.PROTOTYPE_CHESTPLATE.get().getDefaultInstance(),
                ModItems.ARC_REACTOR.get().getDefaultInstance(),
                ModItems.ARMOR_PLATING.get().getDefaultInstance(),
                ModItems.MAGNETIC_STABILIZER.get().getDefaultInstance()
        );
        helper.assertTrue(matchOpt.isPresent(), "RecipeManager-backed SuitAssemblyRecipes must match Mark II chestplate");
        helper.assertTrue(matchOpt.get().output().get() == ModItems.MARK_II_CHESTPLATE.get(),
                "Matched datapack recipe must output Mark II chestplate");

        // 3. ModDataMaps.SUIT_TIER_OVERRIDES must be registered and safe to query (returns null when unset)
        var override = com.stark.ironman.registry.ModDataMaps.getTierOverride(IronManSuitTier.MARK_II);
        helper.assertTrue(override == null, "Default empty suit_tier_overrides.json should yield null override");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void markIFlamethrowerBurstTest(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pRel = new BlockPos(2, 2, 2);
        player.setPos(helper.absolutePos(pRel).getBottomCenter());
        player.setYRot(-90.0F); // Face +X toward Husk at (5, 2, 2)
        player.setXRot(0.0F);

        ItemStack protoChest = ModItems.PROTOTYPE_CHESTPLATE.get().getDefaultInstance();
        SuitEnergyHelper.setEnergy(protoChest, 0);
        player.setItemSlot(EquipmentSlot.CHEST, protoChest);

        var husk = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, 5, 2, 2);
        float beforeHp = husk.getHealth();

        // 1. Out of coal and FE -> rejected cleanly
        helper.assertFalse(SuitCombatController.fireRepulsor(player),
                "Mark I Flamethrower must fail with no coal and 0 FE");

        // 2. Coal consumption -> ignites & damages Husk in front cone
        player.getInventory().add(new ItemStack(net.minecraft.world.item.Items.COAL, 1));
        helper.assertTrue(SuitCombatController.fireRepulsor(player),
                "Mark I Flamethrower must fire using 1 coal");
        helper.assertTrue(player.getInventory().countItem(net.minecraft.world.item.Items.COAL) == 0,
                "Mark I Flamethrower must consume 1 coal");
        helper.assertTrue(husk.getHealth() < beforeHp && husk.isOnFire(),
                "Mark I Flamethrower must damage and ignite Husk inside forward cone");

        // 3. After cooldown, falls back cleanly to 1,200 FE when out of coal
        player.getData(ModAttachments.SUIT_STATE).setRepulsorCooldown(0);
        SuitEnergyHelper.setEnergy(player.getItemBySlot(EquipmentSlot.CHEST), 2_000);
        helper.assertTrue(SuitCombatController.fireRepulsor(player),
                "Mark I Flamethrower must fall back to FE when out of coal");
        helper.assertTrue(SuitEnergyHelper.getEnergy(player.getItemBySlot(EquipmentSlot.CHEST)) == 800,
                "FE fallback must consume exactly 1,200 FE");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sidednessAndSecurityGuardsTest(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var husk = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, 4, 2, 2);

        // 1. Renamed ProjectileCombatHelper.isValidLivingTarget matches non-self, non-allied semantics
        helper.assertFalse(
                com.stark.ironman.entity.ProjectileCombatHelper.isValidLivingTarget(player, player),
                "Owner must not be a valid living projectile target"
        );
        helper.assertTrue(
                com.stark.ironman.entity.ProjectileCombatHelper.isValidLivingTarget(player, husk),
                "Hostile Husk must be a valid living projectile target"
        );

        // 2. HeavyStateAttachment Jackhammer left-click punch cooldown prevents spam
        var heavyState = player.getData(ModAttachments.HEAVY_STATE);
        helper.assertTrue(heavyState.tryAcquireJackhammerPunchCooldown(10, 12), "First punch must acquire cooldown");
        helper.assertFalse(heavyState.tryAcquireJackhammerPunchCooldown(15, 12), "Punch within 12t must be rejected");
        helper.assertTrue(heavyState.tryAcquireJackhammerPunchCooldown(22, 12), "Punch after 12t must succeed");

        // 3. HousePartyController rejects dispatch while SuitRemoteItem is on cooldown
        ItemStack remote = new ItemStack(ModItems.SUIT_REMOTE.get());
        var dim = helper.getLevel().dimension().location();
        var hangar = com.stark.ironman.suit.LinkedHangarComponent.EMPTY
                .withAddedOrUpdated(dim, helper.absolutePos(new BlockPos(2, 2, 2)), "Test Bay");
        com.stark.ironman.item.SuitRemoteItem.setHangar(remote, hangar);
        player.getCooldowns().addCooldown(ModItems.SUIT_REMOTE.get(), 40);
        helper.assertTrue(
                com.stark.ironman.suit.HousePartyController.deployHouseParty(player, remote) == 0,
                "HousePartyController must respect SuitRemoteItem cooldown"
        );

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tickAndPersistenceFixesTest(GameTestHelper helper) {
        var level = helper.getLevel();

        // 1. SuitAssemblyRecipes.getAll(level) caches per RecipeManager and clears on epoch bump
        int epochBefore = SuitAssemblyRecipes.getCacheEpoch();
        var listA = SuitAssemblyRecipes.getAll(level);
        var listB = SuitAssemblyRecipes.getAll(level);
        helper.assertTrue(listA == listB && listA.size() == 28,
                "Repeated getAll(level) must return cached immutable 28-recipe instance");
        SuitAssemblyRecipes.clearCache();
        helper.assertTrue(SuitAssemblyRecipes.getCacheEpoch() == epochBefore + 1,
                "clearCache() must advance cache epoch");
        var listC = SuitAssemblyRecipes.getAll(level);
        helper.assertTrue(listC.size() == 28 && listC != listA,
                "getAll(level) must rebuild cleanly after clearCache()");

        // 2. RepulsorBlastEntity persists TargetId and clamps MaxLifetime >= 1
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var bolt = new com.stark.ironman.entity.RepulsorBlastEntity(level, player, 8.0F, 0.5F, 42, 0.0F);
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        bolt.saveWithoutId(tag);
        helper.assertTrue(tag.getInt("TargetId") == 42, "RepulsorBlastEntity must save TargetId");
        tag.putInt("MaxLifetime", 0);
        var loaded = new com.stark.ironman.entity.RepulsorBlastEntity(level, player, 8.0F, 0.5F, -1, 0.0F);
        loaded.load(tag);
        net.minecraft.nbt.CompoundTag reSaved = new net.minecraft.nbt.CompoundTag();
        loaded.saveWithoutId(reSaved);
        helper.assertTrue(reSaved.getInt("TargetId") == 42 && reSaved.getInt("MaxLifetime") >= 1,
                "RepulsorBlastEntity must restore TargetId and clamp MaxLifetime >= 1");

        // 3. HoloTableBlockEntity.canInspectItem is read-only and validates armor vs non-scannable item
        BlockPos hPos = new BlockPos(2, 2, 2);
        helper.setBlock(hPos, ModBlocks.HOLO_TABLE.get().defaultBlockState());
        var table = (com.stark.ironman.block.entity.HoloTableBlockEntity) level.getBlockEntity(helper.absolutePos(hPos));
        helper.assertTrue(table != null && table.canInspectItem(ModItems.POWERED_CHESTPLATE.get().getDefaultInstance()),
                "canInspectItem must accept Iron Man armor");
        helper.assertFalse(table.canInspectItem(new ItemStack(Items.DIRT)),
                "canInspectItem must reject unrelated items");

        // 4. SuitStateAttachment.CODEC persists lastHousePartyGameTime
        var state = new com.stark.ironman.suit.SuitStateAttachment();
        state.markHousePartyTriggered(12345L);
        var enc = com.stark.ironman.suit.SuitStateAttachment.CODEC.encodeStart(
                net.minecraft.nbt.NbtOps.INSTANCE, state).getOrThrow();
        var dec = com.stark.ironman.suit.SuitStateAttachment.CODEC.parse(
                net.minecraft.nbt.NbtOps.INSTANCE, enc).getOrThrow();
        helper.assertFalse(dec.canTriggerHouseParty(12400L, 200),
                "Persisted lastHousePartyGameTime must preserve House Party cooldown across codec round-trip");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void criticalAndHighAuditFixesTest(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        var intruder = helper.makeMockPlayer(GameType.SURVIVAL);
        owner.setPos(helper.absolutePos(new BlockPos(2, 2, 2)).getBottomCenter());
        intruder.setPos(helper.absolutePos(new BlockPos(4, 2, 2)).getBottomCenter());

        // 1. COMBAT_MODE attachment copies on death so pendingRestore items survive canceled drops
        try {
            var copyOnDeathField = net.neoforged.neoforge.attachment.AttachmentType.class.getDeclaredField("copyOnDeath");
            copyOnDeathField.setAccessible(true);
            helper.assertTrue(copyOnDeathField.getBoolean(ModAttachments.COMBAT_MODE.get()),
                    "COMBAT_MODE attachment must enable copyOnDeath()");
        } catch (ReflectiveOperationException e) {
            helper.fail("Failed to inspect AttachmentType#copyOnDeath: " + e.getMessage());
            return;
        }

        // 2. Deploying Combat Mode flushes pendingRestore items instead of deleting them
        ItemStack nanoChest = ModItems.NANOTECH_CHESTPLATE.get().getDefaultInstance();
        SuitEnergyHelper.setReactorTier(nanoChest, 2);
        SuitEnergyHelper.setEnergy(nanoChest, 50_000);
        var nanoComp = com.stark.ironman.suit.nano.NanoAttachmentsComponent.EMPTY
                .withUnlocked(com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER)
                .withUnlocked(com.stark.ironman.suit.nano.NanoAttachmentType.AEGIS_SHIELD)
                .withActive(com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER);
        nanoChest.set(com.stark.ironman.registry.ModDataComponents.NANO_ATTACHMENTS.get(), nanoComp);
        owner.setItemSlot(EquipmentSlot.CHEST, nanoChest);
        var cmState = owner.getData(ModAttachments.COMBAT_MODE);
        cmState.setPendingRestore(new ItemStack(Items.DIAMOND, 3), new ItemStack(Items.EMERALD, 2));
        com.stark.ironman.suit.combatmode.CombatModeController.engageNanoMode(
                owner, com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER);
        int diamondCount = owner.getInventory().countItem(Items.DIAMOND)
                + (cmState.getStashedMain().is(Items.DIAMOND) ? cmState.getStashedMain().getCount() : 0)
                + (cmState.getStashedOffhand().is(Items.DIAMOND) ? cmState.getStashedOffhand().getCount() : 0);
        int emeraldCount = owner.getInventory().countItem(Items.EMERALD)
                + (cmState.getStashedMain().is(Items.EMERALD) ? cmState.getStashedMain().getCount() : 0)
                + (cmState.getStashedOffhand().is(Items.EMERALD) ? cmState.getStashedOffhand().getCount() : 0);
        helper.assertTrue(diamondCount == 3 && emeraldCount == 2,
                "deployOrMorph must preserve pendingRestore items instead of overwriting them");
        com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(owner);

        // 3. AEGIS_SHIELD cooldown blocks rapid re-enable (preventing instant Absorption II refresh)
        owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        owner.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        var nanoState = owner.getData(ModAttachments.NANO_STATE);
        nanoState.setCooldownClient(0, 1);
        com.stark.ironman.suit.combatmode.CombatModeController.engageNanoMode(
                owner, com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER);
        com.stark.ironman.suit.nano.NanoCombatController.handleSelectAttachment(
                owner, com.stark.ironman.suit.nano.NanoAttachmentType.AEGIS_SHIELD.getId());
        helper.assertTrue(nanoState.isAegisActive() && nanoState.getAttachmentCooldown() > 0,
                "Enabling AEGIS_SHIELD must activate it and start cooldown");
        com.stark.ironman.suit.nano.NanoCombatController.handleSelectAttachment(
                owner, com.stark.ironman.suit.nano.NanoAttachmentType.BLADE_BUCKLER.getId());
        helper.assertFalse(nanoState.isAegisActive(), "Switching off AEGIS_SHIELD must deactivate it");
        int feBeforeBlocked = SuitEnergyHelper.getEnergy(owner.getItemBySlot(EquipmentSlot.CHEST));
        com.stark.ironman.suit.nano.NanoCombatController.handleSelectAttachment(
                owner, com.stark.ironman.suit.nano.NanoAttachmentType.AEGIS_SHIELD.getId());
        helper.assertFalse(nanoState.isAegisActive(),
                "AEGIS_SHIELD must not re-enable while attachmentCooldown > 0");
        helper.assertTrue(SuitEnergyHelper.getEnergy(owner.getItemBySlot(EquipmentSlot.CHEST)) == feBeforeBlocked,
                "Cooldown-blocked AEGIS_SHIELD re-enable must not drain FE");

        // 4. ChargingStation ownership blocks unauthorized remote dispatch, House Party, and foreign dock return
        BlockPos dockRel = new BlockPos(3, 2, 3);
        helper.setBlock(dockRel, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        BlockPos dockAbs = helper.absolutePos(dockRel);
        var station = (ChargingStationBlockEntity) level.getBlockEntity(dockAbs);
        helper.assertTrue(station != null, "ChargingStation must exist");
        station.setOwnerUuid(owner.getUUID());
        for (int i = 0; i < 3; i++) {
            station.getEnergyStorage().receiveEnergy(10_000, false);
        }
        ItemStack advChest = ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance();
        SuitEnergyHelper.setReactorTier(advChest, 2);
        SuitEnergyHelper.setEnergy(advChest, 50_000);
        station.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_CHEST, advChest);

        ItemStack remote = new ItemStack(ModItems.SUIT_REMOTE.get());
        var hangar = com.stark.ironman.suit.LinkedHangarComponent.EMPTY
                .withAddedOrUpdated(level.dimension().location(), dockAbs, "Owner Bay");
        com.stark.ironman.item.SuitRemoteItem.setHangar(remote, hangar);

        helper.assertFalse(SuitDispatchHelper.dispatchFromRemote(intruder, remote),
                "Intruder must not dispatch from another player's ChargingStation");
        helper.assertTrue(
                com.stark.ironman.suit.HousePartyController.deployHouseParty(intruder, remote) == 0,
                "Intruder must not launch House Party sentries from another player's ChargingStation");
        helper.assertTrue(!station.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST).isEmpty(),
                "Owner's armor must remain untouched in ChargingStation");

        ItemStack[] foreignReturn = {ModItems.POWERED_HELMET.get().getDefaultInstance(),
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
        ItemStack[] leftovers = SuitDispatchHelper.returnItemsToDock(
                level.getServer(),
                new com.stark.ironman.suit.LinkedDockComponent(level.dimension().location(), dockAbs),
                foreignReturn,
                intruder.getUUID()
        );
        helper.assertTrue(!leftovers[0].isEmpty()
                        && station.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_HEAD).isEmpty(),
                "returnItemsToDock must refuse depositing another player's armor into an owned dock");

        // 5. HousePartyController active sentry tracking updates cleanly on deploy and recall
        helper.assertFalse(com.stark.ironman.suit.HousePartyController.hasActiveSentries(owner.getUUID()),
                "Owner must start with no tracked sentries");
        int launched = com.stark.ironman.suit.HousePartyController.deployHouseParty(owner, remote);
        helper.assertTrue(launched == 1 && com.stark.ironman.suit.HousePartyController.hasActiveSentries(owner.getUUID()),
                "Deployed sentry must register in active sentry tracker");
        int recalled = com.stark.ironman.suit.HousePartyController.recallAllForOwner(owner);
        helper.assertTrue(recalled == 1 && !com.stark.ironman.suit.HousePartyController.hasActiveSentries(owner.getUUID()),
                "Recalled sentry must unregister from active sentry tracker");

        // 6. Retracting nano:aegis_shield via CombatModeController clears aegisActive & aegisRegenTimer
        nanoState.setCooldownClient(0, 1);
        com.stark.ironman.suit.combatmode.CombatModeController.engageNanoMode(
                owner, com.stark.ironman.suit.nano.NanoAttachmentType.AEGIS_SHIELD);
        nanoState.setAegisActive(true);
        nanoState.setAegisRegenTimer(5);
        com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(owner);
        helper.assertFalse(nanoState.isAegisActive() || nanoState.getAegisRegenTimer() > 0,
                "Retracting nano:aegis_shield must clear aegisActive and aegisRegenTimer");

        // 7. SuitStateSyncPayload.fromPlayer snapshots state instead of retaining mutable reference
        var ownerSuitState = owner.getData(ModAttachments.SUIT_STATE);
        ownerSuitState.setHudEnabled(true);
        var syncPayload = com.stark.ironman.network.SuitStateSyncPayload.fromPlayer(owner, ownerSuitState);
        ownerSuitState.setHudEnabled(false);
        helper.assertTrue(syncPayload.state().isHudEnabled(),
                "SuitStateSyncPayload must snapshot SuitStateAttachment instead of aliasing live state");

        // 8. SuitAssemblyRecipe.Serializer.CODEC rejects invalid tier and negative energy_cost via DataResult.error
        com.google.gson.JsonObject badJson = new com.google.gson.JsonObject();
        badJson.addProperty("target_tier", "nonexistent_tier");
        badJson.addProperty("slot", "chestplate");
        var badTierResult = com.stark.ironman.recipe.SuitAssemblyRecipe.Serializer.CODEC.codec()
                .parse(com.mojang.serialization.JsonOps.INSTANCE, badJson);
        helper.assertTrue(badTierResult.isError(),
                "SuitAssemblyRecipe CODEC must return DataResult.error for unknown target_tier instead of throwing");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void suitGantryEquipStripAndAbortTest(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = helper.makeMockPlayer(GameType.SURVIVAL);
        var intruder = helper.makeMockPlayer(GameType.SURVIVAL);

        BlockPos gantryRel = new BlockPos(3, 2, 3);
        helper.setBlock(gantryRel, ModBlocks.SUIT_GANTRY_PLATFORM.get().defaultBlockState());
        BlockPos gantryAbs = helper.absolutePos(gantryRel);
        var gantry = (com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity) level.getBlockEntity(gantryAbs);
        helper.assertTrue(gantry != null, "SuitGantryPlatformBlockEntity must exist");
        gantry.setOwnerUuid(owner.getUUID());
        // Each scenario must work with backup disabled, including the final return.
        Runnable chargeForTwoCycles = () -> {
            var buffer = gantry.getEnergyStorage();
            int target = 2 * IronManConfig.getGantryEnergyCost();
            while (buffer.getEnergyStored() < target) {
                helper.assertTrue(buffer.receiveEnergy(target - buffer.getEnergyStored(), false) > 0,
                        "Could not charge gantry for the test");
            }
        };
        chargeForTwoCycles.run();

        // Load a full 4-piece Mark III suit into the gantry buffer
        gantry.getInventory().setStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_HEAD,
                ModItems.POWERED_HELMET.get().getDefaultInstance());
        gantry.getInventory().setStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_CHEST,
                ModItems.POWERED_CHESTPLATE.get().getDefaultInstance());
        gantry.getInventory().setStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_LEGS,
                ModItems.POWERED_LEGGINGS.get().getDefaultInstance());
        gantry.getInventory().setStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_FEET,
                ModItems.POWERED_BOOTS.get().getDefaultInstance());

        // 1. Unauthorized player cannot trigger owned gantry
        intruder.setPos(gantryAbs.getX() + 0.5D, gantryAbs.getY() + 0.2D, gantryAbs.getZ() + 0.5D);
        intruder.setShiftKeyDown(false);
        helper.assertFalse(gantry.tryStartSequence(level, intruder, false),
                "Unauthorized player must not start another player's gantry");
        helper.assertTrue(gantry.getPhase() == com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.IDLE,
                "Gantry must remain IDLE after unauthorized attempt");

        // 2. Full equip sequence equips FEET -> LEGS -> CHEST -> HEAD atomically and drains FE
        intruder.setPos(gantryAbs.getX() + 5.5D, gantryAbs.getY() + 0.2D, gantryAbs.getZ() + 5.5D);
        owner.setPos(gantryAbs.getX() + 0.5D, gantryAbs.getY() + 0.2D, gantryAbs.getZ() + 0.5D);
        owner.setShiftKeyDown(false);
        int energyBefore = gantry.getEnergyStorage().getEnergyStored();
        helper.assertTrue(gantry.tryStartSequence(level, owner, false),
                "Owner stepping on pad must start equip sequence");
        helper.assertTrue(gantry.getPhase() == com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.LOCKING,
                "Sequence must start in LOCKING phase");
        helper.assertTrue(gantry.getEnergyStorage().getEnergyStored() == energyBefore - com.stark.ironman.config.IronManConfig.getGantryEnergyCost(),
                "Gantry must consume gantryEnergyCost on start");

        var expectedOrder = new com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase[]{
                com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.FEET,
                com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.LEGS,
                com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.CHEST,
                com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.HEAD,
                com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.RETRACTING,
                com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.IDLE
        };
        int seenIdx = 0;
        for (int t = 0; t < 160 && seenIdx < expectedOrder.length; t++) {
            com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.serverTick(
                    level, gantryAbs, level.getBlockState(gantryAbs), gantry);
            if (gantry.getPhase() == expectedOrder[seenIdx]) {
                seenIdx++;
            }
        }
        helper.assertTrue(seenIdx == expectedOrder.length,
                "Equip sequence must progress through FEET -> LEGS -> CHEST -> HEAD -> RETRACTING -> IDLE (idx=" + seenIdx + ")");
        helper.assertTrue(owner.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.POWERED_HELMET.get())
                        && owner.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.POWERED_CHESTPLATE.get())
                        && owner.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.POWERED_LEGGINGS.get())
                        && owner.getItemBySlot(EquipmentSlot.FEET).is(ModItems.POWERED_BOOTS.get()),
                "All 4 armor pieces must be equipped on player");
        helper.assertTrue(gantry.countStoredPieces() == 0,
                "Gantry buffer must be empty after equipping all 4 pieces (no dupes)");

        // 3. Sneaking on pad strips worn armor back into the gantry cleanly
        owner.setShiftKeyDown(true);
        helper.assertTrue(gantry.tryStartSequence(level, owner, true),
                "Sneaking owner must start strip sequence");
        for (int t = 0; t < 160 && gantry.getPhase() != com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.IDLE; t++) {
            com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.serverTick(
                    level, gantryAbs, level.getBlockState(gantryAbs), gantry);
        }
        helper.assertTrue(gantry.countStoredPieces() == 4,
                "All 4 worn pieces must return to gantry buffer after strip");
        helper.assertTrue(owner.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                        && owner.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                        && owner.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                        && owner.getItemBySlot(EquipmentSlot.FEET).isEmpty(),
                "Player armor slots must be empty after strip (no dupes)");

        // 4. Walk-off mid-sequence aborts cleanly and preserves remaining pieces
        chargeForTwoCycles.run();
        owner.setShiftKeyDown(false);
        helper.assertTrue(gantry.tryStartSequence(level, owner, false),
                "Owner must start second equip sequence for abort test");
        for (int t = 0; t < 35; t++) {
            com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.serverTick(
                    level, gantryAbs, level.getBlockState(gantryAbs), gantry);
        }
        owner.setPos(gantryAbs.getX() + 4.5D, gantryAbs.getY() + 0.2D, gantryAbs.getZ() + 0.5D);
        for (int t = 0; t < 40 && gantry.getPhase() != com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.IDLE; t++) {
            com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.serverTick(
                    level, gantryAbs, level.getBlockState(gantryAbs), gantry);
        }
        int totalPieces = gantry.countStoredPieces()
                + (owner.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? 0 : 1)
                + (owner.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 0 : 1)
                + (owner.getItemBySlot(EquipmentSlot.LEGS).isEmpty() ? 0 : 1)
                + (owner.getItemBySlot(EquipmentSlot.FEET).isEmpty() ? 0 : 1);
        helper.assertTrue(totalPieces == 4 && gantry.countStoredPieces() >= 2,
                "Abort on walk-off must retract cleanly with zero piece loss (stored=" + gantry.countStoredPieces() + ", total=" + totalPieces + ")");

        // 5. Curse of Binding worn helmet is respected and never overwritten
        var enchReg = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ItemStack boundHelm = new ItemStack(Items.IRON_HELMET);
        boundHelm.enchant(enchReg.getOrThrow(Enchantments.BINDING_CURSE), 1);
        owner.setItemSlot(EquipmentSlot.HEAD, boundHelm);
        owner.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        owner.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        owner.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        gantry.getInventory().setStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_HEAD,
                ModItems.POWERED_HELMET.get().getDefaultInstance());
        gantry.getInventory().setStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_CHEST,
                ItemStack.EMPTY);
        gantry.getInventory().setStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_LEGS,
                ItemStack.EMPTY);
        gantry.getInventory().setStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_FEET,
                ItemStack.EMPTY);
        owner.setPos(gantryAbs.getX() + 0.5D, gantryAbs.getY() + 0.2D, gantryAbs.getZ() + 0.5D);
        helper.assertFalse(gantry.tryStartSequence(level, owner, false),
                "Gantry must not replace a Curse of Binding helmet in survival");
        helper.assertTrue(owner.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET)
                        && gantry.getInventory().getStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_HEAD).is(ModItems.POWERED_HELMET.get()),
                "Curse of Binding helmet and gantry piece must both remain untouched");

        // 6. Adjacent ChargingStation linking: cycle bays, pull from selected bay, return on strip
        chargeForTwoCycles.run();
        owner.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        gantry.getInventory().setStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_HEAD,
                ItemStack.EMPTY);
        BlockPos bayARel = gantryRel.south();
        BlockPos bayBRel = gantryRel.east();
        helper.setBlock(bayARel, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        helper.setBlock(bayBRel, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        var bayA = (ChargingStationBlockEntity) level.getBlockEntity(helper.absolutePos(bayARel));
        var bayB = (ChargingStationBlockEntity) level.getBlockEntity(helper.absolutePos(bayBRel));
        helper.assertTrue(bayA != null && bayB != null, "Adjacent ChargingStations must exist");
        bayA.setOwnerUuid(owner.getUUID());
        bayB.setOwnerUuid(owner.getUUID());
        bayA.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_CHEST,
                ModItems.MARK_II_CHESTPLATE.get().getDefaultInstance());
        bayB.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_CHEST,
                ModItems.ADVANCED_CHESTPLATE.get().getDefaultInstance());

        net.minecraft.core.Direction firstDir = gantry.cyclePreferredAdjacentStation(owner);
        net.minecraft.core.Direction secondDir = gantry.cyclePreferredAdjacentStation(owner);
        helper.assertTrue(firstDir != null && secondDir != null && firstDir != secondDir,
                "Cycling adjacent bays must toggle deterministically between ChargingStations");

        // Pull from currently selected bay (secondDir = EAST -> ADVANCED_CHESTPLATE)
        helper.assertTrue(gantry.tryStartSequence(level, owner, false),
                "Empty gantry must pull suit from selected adjacent ChargingStation");
        for (int t = 0; t < 120 && gantry.getPhase() != com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.IDLE; t++) {
            com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.serverTick(
                    level, gantryAbs, level.getBlockState(gantryAbs), gantry);
        }
        var expectedChest = secondDir == net.minecraft.core.Direction.EAST
                ? ModItems.ADVANCED_CHESTPLATE.get()
                : ModItems.MARK_II_CHESTPLATE.get();
        var targetBay = secondDir == net.minecraft.core.Direction.EAST ? bayB : bayA;
        helper.assertTrue(owner.getItemBySlot(EquipmentSlot.CHEST).is(expectedChest),
                "Gantry must equip chestplate from the selected adjacent bay");
        helper.assertTrue(targetBay.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST).isEmpty(),
                "Selected adjacent bay slot must be emptied after equip");

        // Sneaking strips back to lastSourceDir (exact bay it came from!)
        owner.setShiftKeyDown(true);
        helper.assertTrue(gantry.tryStartSequence(level, owner, true),
                "Owner must strip back to the adjacent bay it equipped from");
        for (int t = 0; t < 120 && gantry.getPhase() != com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase.IDLE; t++) {
            com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.serverTick(
                    level, gantryAbs, level.getBlockState(gantryAbs), gantry);
        }
        helper.assertTrue(targetBay.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST).is(expectedChest)
                        && gantry.countStoredPieces() == 0,
                "Stripping must return suit back into its originating adjacent ChargingStation");

        // 7. NBT round-trip preserves owner, autoTrigger flag, preferredLinkedDir, lastSourceDir, and inventory
        gantry.setAutoTriggerEnabled(false);
        gantry.getInventory().setStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_FEET,
                ModItems.POWERED_BOOTS.get().getDefaultInstance());
        var saved = gantry.saveWithoutMetadata(level.registryAccess());
        var restored = new com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity(
                gantryAbs, level.getBlockState(gantryAbs));
        restored.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(owner.getUUID().equals(restored.getOwnerUuid())
                        && !restored.isAutoTriggerEnabled()
                        && restored.getPreferredLinkedDir() == secondDir
                        && restored.getLastSourceDir() == secondDir
                        && restored.getInventory().getStackInSlot(com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.SLOT_FEET).is(ModItems.POWERED_BOOTS.get()),
                "NBT round-trip must preserve owner, autoTrigger, linked dirs, and inventory");

        helper.succeed();
    }
}
