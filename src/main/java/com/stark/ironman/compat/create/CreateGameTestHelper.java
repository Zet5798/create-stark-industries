package com.stark.ironman.compat.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlock;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlockEntity;
import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.compat.create.ponder.WorkshopExamples;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.items.IItemHandler;

import java.io.InputStream;
import java.util.List;

/**
 * Isolated Create-only GameTest assertions, only classloaded when Create is installed.
 */
public final class CreateGameTestHelper {
    private CreateGameTestHelper() {
    }

    public static void verifyKineticDynamoFeedsChargingStation(GameTestHelper helper) {
        BlockPos stationPos = new BlockPos(2, 2, 2);
        BlockPos dynamoPos = new BlockPos(2, 2, 3);
        BlockPos motorPos = new BlockPos(2, 2, 4);

        helper.setBlock(stationPos, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        helper.setBlock(
                dynamoPos,
                CreateCompat.KINETIC_DYNAMO.get().defaultBlockState().setValue(KineticDynamoBlock.FACING, Direction.NORTH)
        );
        helper.setBlock(
                motorPos,
                AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(KineticDynamoBlock.FACING, Direction.NORTH)
        );

        BlockPos absDynamo = helper.absolutePos(dynamoPos);
        BlockPos absStation = helper.absolutePos(stationPos);

        helper.runAfterDelay(8, () -> {
            var be = helper.getLevel().getBlockEntity(absDynamo);
            helper.assertTrue(be instanceof KineticDynamoBlockEntity, "KineticDynamoBlockEntity must exist");
            KineticDynamoBlockEntity dynamo = (KineticDynamoBlockEntity) be;
            helper.assertTrue(Math.abs(dynamo.getSpeed()) > 0.0F, "Creative motor must spin Kinetic Dynamo via Create network");
            helper.assertTrue(dynamo.getGenerationPerTick() > 0, "Spinning Kinetic Dynamo must generate FE");

            var stationBe = helper.getLevel().getBlockEntity(absStation);
            helper.assertTrue(stationBe instanceof ChargingStationBlockEntity, "Station BE missing");
            ChargingStationBlockEntity station = (ChargingStationBlockEntity) stationBe;
            helper.assertTrue(
                    station.getEnergyStorage().getEnergyStored() > 0,
                    "Kinetic Dynamo must transfer FE into adjacent Charging Station"
            );
            helper.succeed();
        });
    }

    public static void verifyPonderSchematicsLoad(GameTestHelper helper) {
        List<String> files = List.of(
                "kinetic_dynamo.nbt",
                "charging_station.nbt",
                "suit_remote.nbt",
                "suit_gantry_platform.nbt",
                "programmable_nanomaterial.nbt",
                "arc_reactor_station.nbt",
                "suit_assembly_station.nbt",
                "sequenced_assembly.nbt",
                "armor_station.nbt",
                "robotic_gantry.nbt",
                "fluid_cooling.nbt",
                "stark_processing.nbt",
                "stark_automation_tools.nbt"
        );
        for (String name : files) {
            String path = "/assets/ironman/ponder/" + name;
            try (InputStream stream = CreateGameTestHelper.class.getResourceAsStream(path)) {
                helper.assertTrue(stream != null, "Missing Ponder schematic: " + path);
                CompoundTag nbt = NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
                ListTag palette = nbt.getList("palette", Tag.TAG_COMPOUND);
                helper.assertTrue(!palette.isEmpty(), "Empty palette in schematic: " + name);
                for (int i = 0; i < palette.size(); i++) {
                    CompoundTag entry = palette.getCompound(i);
                    String blockName = entry.getString("Name");
                    ResourceLocation id = ResourceLocation.parse(blockName);
                    helper.assertTrue(
                            BuiltInRegistries.BLOCK.containsKey(id),
                            "Unknown block " + id + " referenced in Ponder schematic " + name
                    );
                    if (entry.contains("Properties", Tag.TAG_COMPOUND)) {
                        net.minecraft.world.level.block.Block block = BuiltInRegistries.BLOCK.get(id);
                        CompoundTag props = entry.getCompound("Properties");
                        for (String key : props.getAllKeys()) {
                            var prop = block.getStateDefinition().getProperty(key);
                            helper.assertTrue(
                                    prop != null,
                                    "Unknown property '" + key + "' on block " + id + " in Ponder schematic " + name
                            );
                            String val = props.getString(key);
                            helper.assertTrue(
                                    prop.getValue(val).isPresent(),
                                    "Invalid property value '" + val + "' for '" + key + "' on block " + id + " in Ponder schematic " + name
                            );
                        }
                    }
                }
                StructureTemplate template = new StructureTemplate();
                template.load(BuiltInRegistries.BLOCK.asLookup(), nbt);
                helper.assertTrue(template.getSize().getX() > 0, "Invalid schematic dimensions: " + name);
                ListTag blocks = nbt.getList("blocks", Tag.TAG_COMPOUND);
                helper.assertTrue(!blocks.isEmpty(), "Empty block list in schematic: " + name);
                boolean displayController = false;
                for (int i = 0; i < blocks.size(); i++) {
                    CompoundTag blk = blocks.getCompound(i);
                    int stateIdx = blk.getInt("state");
                    helper.assertTrue(
                            stateIdx >= 0 && stateIdx < palette.size(),
                            "Out-of-bounds palette index " + stateIdx + " in Ponder schematic " + name
                    );
                    // Create needs initialized flap cycles before Ponder can animate board text.
                    if ("create:display_board".equals(palette.getCompound(stateIdx).getString("Name"))) {
                        CompoundTag board = blk.getCompound("nbt");
                        if (board.getBoolean("Controller")) {
                            displayController = true;
                            for (int row = 0; row < 2; row++) {
                                ListTag sections = board.getCompound("Display" + row).getList("Sections", Tag.TAG_COMPOUND);
                                helper.assertTrue(!sections.isEmpty() && !sections.getCompound(0).getString("Cycle").isEmpty(),
                                        "Missing flap cycle for display row " + row + " in " + name);
                            }
                        }
                    }
                }
                if (name.equals("robotic_gantry.nbt")) {
                    helper.assertTrue(displayController, "The assembly tutorial needs a Display Board controller");
                }
            } catch (Exception e) {
                helper.fail("Failed loading Ponder schematic " + name + ": " + e.getMessage());
                return;
            }
        }
        helper.succeed();
    }

    public static void verifyWorkshopExamples(GameTestHelper helper) {
        var level = helper.getLevel();
        var press = WorkshopExamples.PLATING;
        var recipe = level.getRecipeManager().byKey(IronManMod.id("create/pressing/armor_plating"))
                .orElseThrow().value();
        helper.assertTrue(recipe.getType() == com.simibubi.create.AllRecipeTypes.PRESSING.getType()
                        && recipe.getIngredients().size() == 1
                        && recipe.getIngredients().getFirst().test(new ItemStack(press.input())),
                "Ponder press input must match the loaded pressing recipe");
        ItemStack result = recipe.getResultItem(level.registryAccess());
        helper.assertTrue(result.is(press.output().asItem()) && result.getCount() == 1,
                "Ponder press output must match the loaded pressing recipe");

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.ARC_REACTOR_STATION.get());
        var station = (ArcReactorStationBlockEntity) helper.getBlockEntity(pos);
        ItemStack previous = ItemStack.EMPTY;
        for (var example : List.of(WorkshopExamples.MK_I, WorkshopExamples.MK_II)) {
            example.load(station);
            if (!previous.isEmpty()) {
                helper.assertTrue(previous.is(example.core().asItem()), "Mk II must reuse the Mk I result");
                station.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CORE, previous);
            }
            for (int tick = 0; tick < ArcReactorStationBlockEntity.ASSEMBLY_TIME; tick++) {
                station.getEnergyStorage().receiveEnergy(4000, false);
                ArcReactorStationBlockEntity.serverTick(level, station.getBlockPos(), station.getBlockState(), station);
            }
            previous = station.getInventory().extractItem(ArcReactorStationBlockEntity.SLOT_OUTPUT, 1, false);
            helper.assertTrue(previous.is(example.output().asItem()), "Station did not produce " + example.output());
        }
        helper.succeed();
    }

    /**
     * Verifies full Create flex parity for Tony's Wrench: subclasses {@link WrenchItem}, dismantles
     * Create blocks natively on sneak-right-click, lets Create's Wrench rotate Stark stations, and
     * exposes mutual 1:1 flex swap recipes.
     */
    public static void verifyTonysWrenchCreateFlexParity(GameTestHelper helper) {
        helper.assertTrue(
                ModItems.TONYS_WRENCH.get() instanceof WrenchItem,
                "When Create is loaded, Tony's Wrench must extend Create's WrenchItem"
        );
        helper.assertTrue(
                helper.getLevel().getRecipeManager().byKey(IronManMod.id("create/wrench_to_tonys_wrench")).isPresent(),
                "Create Wrench -> Tony's Wrench flex swap recipe must load"
        );
        helper.assertTrue(
                helper.getLevel().getRecipeManager().byKey(IronManMod.id("create/tonys_wrench_to_wrench")).isPresent(),
                "Tony's Wrench -> Create Wrench flex swap recipe must load"
        );

        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack tonysWrench = new ItemStack(ModItems.TONYS_WRENCH.get());
        ItemStack createWrench = new ItemStack(AllItems.WRENCH.get());
        helper.assertTrue(tonysWrench.is(Tags.Items.TOOLS_WRENCH), "Tony's Wrench must have c:tools/wrench");
        helper.assertTrue(createWrench.is(Tags.Items.TOOLS_WRENCH), "Create Wrench must have c:tools/wrench");

        // 1. Tony's Wrench can sneak-pickup Create cogwheel like Create's Wrench
        BlockPos cogPos = new BlockPos(3, 2, 2);
        helper.setBlock(cogPos, AllBlocks.COGWHEEL.getDefaultState());
        BlockPos absCog = helper.absolutePos(cogPos);
        player.setItemInHand(InteractionHand.MAIN_HAND, tonysWrench);
        player.setShiftKeyDown(true);
        tonysWrench.useOn(new UseOnContext(
                helper.getLevel(),
                player,
                InteractionHand.MAIN_HAND,
                tonysWrench,
                new BlockHitResult(Vec3.atCenterOf(absCog), Direction.UP, absCog, false)
        ));
        helper.assertTrue(helper.getBlockState(cogPos).isAir(),
                "Tony's Wrench must sneak-pickup Create Cogwheel just like Create's Wrench");

        // 2. Create's Brass Wrench can also rotate Iron Man stations cleanly on right-click
        BlockPos stationPos = new BlockPos(3, 2, 3);
        helper.setBlock(stationPos, ModBlocks.ARMOR_STATION.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH));
        BlockPos absStation = helper.absolutePos(stationPos);
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, createWrench);
        var rc = new PlayerInteractEvent.RightClickBlock(
                player,
                InteractionHand.MAIN_HAND,
                absStation,
                new BlockHitResult(Vec3.atCenterOf(absStation), Direction.UP, absStation, false)
        );
        NeoForge.EVENT_BUS.post(rc);
        helper.assertTrue(rc.isCanceled(), "RightClickBlock with Create Wrench must intercept station GUI");
        helper.assertTrue(
                helper.getBlockState(stationPos).getValue(HorizontalDirectionalBlock.FACING) == Direction.EAST,
                "Create Wrench must rotate Iron Man station identically to Tony's Wrench"
        );
    }

    /**
     * Verifies Stark Crushing Wheel survival & controller cleanup, pre-tick Deployer capability init,
     * and Kinetic Dynamo pickaxe mineability tag.
     */
    public static void verifyCrushingWheelDeployerAndDynamoFixes(GameTestHelper helper) {
        helper.assertTrue(
                CreateCompat.KINETIC_DYNAMO.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE),
                "Kinetic Dynamo must carry minecraft:mineable/pickaxe for tool drops"
        );

        var level = helper.getLevel();
        BlockState wheelZ = CreateCompat.STARK_CRUSHING_WHEEL.get().defaultBlockState()
                .setValue(CrushingWheelBlock.AXIS, Direction.Axis.Z);
        BlockState wheelX = CreateCompat.STARK_CRUSHING_WHEEL.get().defaultBlockState()
                .setValue(CrushingWheelBlock.AXIS, Direction.Axis.X);

        BlockPos w1Rel = new BlockPos(2, 2, 5);
        BlockPos adjacentSideRel = new BlockPos(3, 2, 5);
        BlockPos w2Rel = new BlockPos(4, 2, 5);
        BlockPos axialNeighborRel = new BlockPos(2, 2, 6);
        BlockPos aboveControllerRel = new BlockPos(3, 3, 5);

        helper.setBlock(w1Rel, wheelZ);
        helper.assertFalse(
                wheelZ.canSurvive(level, helper.absolutePos(adjacentSideRel)),
                "Stark crushing wheels must reject zero-gap side-by-side placement"
        );
        helper.assertFalse(
                wheelX.canSurvive(level, helper.absolutePos(axialNeighborRel)),
                "Stark crushing wheel must reject mismatched axis next to an existing wheel"
        );
        helper.assertTrue(
                wheelZ.canSurvive(level, helper.absolutePos(axialNeighborRel)),
                "Stark crushing wheel must allow same-axis axial stacking"
        );
        helper.assertTrue(
                wheelZ.canSurvive(level, helper.absolutePos(w2Rel)),
                "Stark crushing wheel must allow valid 1-block controller gap placement"
        );

        helper.setBlock(w2Rel, wheelZ);
        if (level.getBlockEntity(helper.absolutePos(w1Rel)) instanceof CrushingWheelBlockEntity cw) {
            cw.fixControllers();
        }
        helper.assertTrue(
                helper.getBlockState(adjacentSideRel).getBlock() instanceof StarkCreateMachines.StarkCrushingWheelControllerBlock,
                "Paired Stark crushing wheels must form StarkCrushingWheelControllerBlock between them"
        );
        helper.assertFalse(
                wheelZ.canSurvive(level, helper.absolutePos(aboveControllerRel)),
                "Stark crushing wheel must reject placement perpendicular-adjacent to controller"
        );

        level.removeBlock(helper.absolutePos(w1Rel), false);
        helper.assertTrue(
                helper.getBlockState(adjacentSideRel).isAir(),
                "Breaking a Stark crushing wheel must immediately remove its controller"
        );

        BlockPos deployerRel = new BlockPos(6, 2, 5);
        helper.setBlock(deployerRel, CreateCompat.STARK_DEPLOYER.get().defaultBlockState());
        IItemHandler deployerCap = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(deployerRel), Direction.UP);
        helper.assertTrue(deployerCap != null, "Stark Deployer must expose IItemHandler capability");
        ItemStack remainder = deployerCap.insertItem(0, new ItemStack(Items.IRON_INGOT), false);
        helper.assertTrue(remainder.isEmpty(), "Pre-tick Stark Deployer item insertion must succeed cleanly");
        helper.assertTrue(
                deployerCap.getStackInSlot(0).is(Items.IRON_INGOT),
                "Stark Deployer must initialize FakePlayer & retain inserted item on first capability query"
        );

        // Verify STARK_SAW capability is absent on Direction.DOWN and present on UP
        BlockPos sawRel = new BlockPos(5, 2, 5);
        helper.setBlock(sawRel, CreateCompat.STARK_SAW.get().defaultBlockState());
        BlockPos sawAbs = helper.absolutePos(sawRel);
        helper.assertTrue(
                level.getCapability(Capabilities.ItemHandler.BLOCK, sawAbs, Direction.UP) != null,
                "Stark Saw must expose ItemHandler on top"
        );
        helper.assertTrue(
                level.getCapability(Capabilities.ItemHandler.BLOCK, sawAbs, Direction.DOWN) == null,
                "Stark Saw must not expose ItemHandler on bottom"
        );

        // Verify TonysWrenchHelper does not hijack Create-based Stark machines or encased blocks
        BlockPos pressRel = new BlockPos(4, 2, 6);
        helper.setBlock(pressRel, CreateCompat.STARK_PRESS.get().defaultBlockState());
        var testPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack createWrench = AllItems.WRENCH.asStack();
        BlockPos pressAbs = helper.absolutePos(pressRel);
        testPlayer.setItemInHand(InteractionHand.MAIN_HAND, createWrench);
        var pressEvent = new PlayerInteractEvent.RightClickBlock(
                testPlayer,
                InteractionHand.MAIN_HAND,
                pressAbs,
                new BlockHitResult(Vec3.atCenterOf(pressAbs), Direction.NORTH, pressAbs, false)
        );
        NeoForge.EVENT_BUS.post(pressEvent);
        helper.assertFalse(pressEvent.isCanceled(), "TonysWrenchHelper must not intercept Stark Press");

        // Verify all 4 Gold-Titanium Encased Block loot tables are present and valid
        for (String id : List.of(
                "blocks/gold_titanium_encased_shaft",
                "blocks/gold_titanium_encased_cogwheel",
                "blocks/gold_titanium_encased_large_cogwheel",
                "blocks/gold_titanium_encased_pipe"
        )) {
            var key = net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.LOOT_TABLE,
                    IronManMod.id(id)
            );
            var table = level.getServer().reloadableRegistries().getLootTable(key);
            helper.assertTrue(
                    table != net.minecraft.world.level.storage.loot.LootTable.EMPTY,
                    "Missing encased block loot table: " + id
            );
        }
    }

    /**
     * Verifies all Stark workstations implement {@link IHaveGoggleInformation} when Create is loaded
     * and populate formatted Create Engineer's Goggle tooltips without errors.
     */
    public static void verifyWorkstationGoggleInformation(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos[] positions = {
                new BlockPos(2, 2, 2),
                new BlockPos(3, 2, 2),
                new BlockPos(4, 2, 2),
                new BlockPos(5, 2, 2),
                new BlockPos(6, 2, 2)
        };
        helper.setBlock(positions[0], ModBlocks.CHARGING_STATION.get().defaultBlockState());
        helper.setBlock(positions[1], ModBlocks.ENERGY_STORAGE_BLOCK.get().defaultBlockState());
        helper.setBlock(positions[2], ModBlocks.ARC_REACTOR_STATION.get().defaultBlockState());
        helper.setBlock(positions[3], ModBlocks.SUIT_ASSEMBLY_STATION.get().defaultBlockState());
        helper.setBlock(positions[4], ModBlocks.ARMOR_STATION.get().defaultBlockState());

        for (BlockPos rel : positions) {
            var be = level.getBlockEntity(helper.absolutePos(rel));
            helper.assertTrue(
                    be instanceof IHaveGoggleInformation,
                    "Workstation BlockEntity must implement IHaveGoggleInformation when Create is loaded: " + rel
            );
            java.util.List<net.minecraft.network.chat.Component> tooltip = new java.util.ArrayList<>();
            boolean handled = ((IHaveGoggleInformation) be).addToGoggleTooltip(tooltip, true);
            helper.assertTrue(handled && tooltip.size() >= 2,
                    "Workstation goggle tooltip must populate lines for " + be.getClass().getSimpleName());
        }

        // Verify Stage 3+ closed helmet natively activates Create Engineer's Goggles
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack advHelm = ModItems.ADVANCED_HELMET.get().getDefaultInstance();
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, advHelm);
        helper.assertTrue(GogglesItem.isWearingGoggles(player),
                "Closed Stage 3+ helmet must count as Create Engineer's Goggles");
        com.stark.ironman.item.armor.IronManArmorItem.setHelmetOpen(advHelm, true);
        helper.assertFalse(GogglesItem.isWearingGoggles(player),
                "Opened Stage 3+ helmet visor must disable integrated Engineer's Goggles");
    }

    /**
     * Verifies all P2 Create-native features: Display Sources, custom Mechanical Arm interaction points,
     * Contraption movement checks, Ponder schematics/tags, and direct rear/bottom shaft kinetic drive.
     */
    public static void verifyP2DeepCreateIntegration(GameTestHelper helper) {
        var level = helper.getLevel();

        // 1. Direct kinetic shaft coupling into Suit Assembly Station (rear NORTH facing SOUTH)
        BlockPos asmPos = new BlockPos(3, 2, 4);
        BlockPos motorPos = new BlockPos(3, 2, 3);
        helper.setBlock(asmPos, ModBlocks.SUIT_ASSEMBLY_STATION.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));
        helper.setBlock(motorPos, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(KineticDynamoBlock.FACING, Direction.SOUTH));
        BlockPos absAsm = helper.absolutePos(asmPos);

        // 2. Mechanical Arm Interaction Points & insert/extract routing
        BlockPos reactorPos = new BlockPos(4, 2, 4);
        BlockPos chargerPos = new BlockPos(5, 2, 4);
        BlockPos bankPos = new BlockPos(6, 2, 4);
        helper.setBlock(reactorPos, ModBlocks.ARC_REACTOR_STATION.get().defaultBlockState());
        helper.setBlock(chargerPos, ModBlocks.CHARGING_STATION.get().defaultBlockState());
        helper.setBlock(bankPos, ModBlocks.ENERGY_STORAGE_BLOCK.get().defaultBlockState());
        BlockPos absReactor = helper.absolutePos(reactorPos);
        BlockPos absCharger = helper.absolutePos(chargerPos);
        BlockPos absBank = helper.absolutePos(bankPos);

        for (BlockPos target : List.of(absAsm, absReactor, absCharger)) {
            BlockState st = level.getBlockState(target);
            helper.assertTrue(
                    com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint.isInteractable(level, target, st),
                    "Station must support Create Mechanical Arm targeting: " + st.getBlock()
            );
            var point = com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint.create(level, target, st);
            helper.assertTrue(point != null, "ArmInteractionPoint.create must succeed for " + st.getBlock());
            if (target.equals(absAsm)) {
                ItemStack left = point.insert(null, ModItems.BLUEPRINT_MARK_II.get().getDefaultInstance(), false);
                helper.assertTrue(left.isEmpty(), "Mechanical Arm point must insert valid blueprint into Suit Assembly Station");
            }
        }

        // 3. Create Display Link sources on all stations + DisplayLinkContext evaluation
        BlockPos linkPos = new BlockPos(5, 2, 5);
        helper.setBlock(linkPos, AllBlocks.DISPLAY_LINK.getDefaultState()
                .setValue(com.simibubi.create.content.redstone.displayLink.DisplayLinkBlock.FACING, Direction.SOUTH));
        var linkBe = (com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity)
                level.getBlockEntity(helper.absolutePos(linkPos));
        helper.assertTrue(linkBe != null, "DisplayLinkBlockEntity must exist");
        var ctx = new com.simibubi.create.content.redstone.displayLink.DisplayLinkContext(level, linkBe);
        var stats = new com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats(2, 32, null);

        for (BlockPos srcPos : List.of(absCharger, absBank, absReactor, absAsm)) {
            var sources = com.simibubi.create.api.behaviour.display.DisplaySource.getAll(level, srcPos);
            helper.assertFalse(sources.isEmpty(), "DisplaySource must be registered for " + level.getBlockState(srcPos).getBlock());
            var text = sources.getFirst().provideText(ctx, stats);
            helper.assertFalse(text.isEmpty(), "DisplaySource.provideText must emit rows for " + level.getBlockState(srcPos).getBlock());
        }

        // 4. Create Contraption & Train movement permission
        for (BlockPos movePos : List.of(absAsm, absReactor, absCharger, absBank)) {
            helper.assertTrue(
                    com.simibubi.create.api.contraption.BlockMovementChecks.isMovementAllowed(level.getBlockState(movePos), level, movePos),
                    "Stark station must be allowed on Create Contraptions/Trains"
            );
        }

        // 5. After 6 ticks verify direct shaft drive delivered FE into SuitAssemblyStation without any KineticDynamo
        helper.runAfterDelay(6, () -> {
            var asmBe = (com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity) level.getBlockEntity(absAsm);
            helper.assertTrue(asmBe != null && asmBe.getEnergyStorage().getEnergyStored() > 0,
                    "Direct rear Create shaft must feed FE into SuitAssemblyStation");
            helper.assertTrue(
                    asmBe.getInventory().getStackInSlot(com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT)
                            .is(ModItems.BLUEPRINT_MARK_II.get()),
                    "Inserted blueprint via Mechanical Arm point must persist in SuitAssemblyStation"
            );
            helper.succeed();
        });
    }
}
