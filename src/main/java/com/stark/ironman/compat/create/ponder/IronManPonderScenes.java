package com.stark.ironman.compat.create.ponder;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.stark.ironman.block.ArcReactorStationBlock;
import com.stark.ironman.block.ChargingStationBlock;
import com.stark.ironman.block.EnergyStorageBlock;
import com.stark.ironman.block.SuitAssemblyStationBlock;
import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
import com.stark.ironman.block.entity.ArmorStationBlockEntity;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity.Phase;
import com.stark.ironman.compat.create.CreateCompat;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModBlocks;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.HelmetStyle;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import com.stark.ironman.suit.SuitUpgradeType;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

import java.util.List;

/**
 * Interactive 3D Ponder storyboards for Iron Man workstations, Hall of Armor displays,
 * and every Create-integrated Stark machine & processing chain.
 */
public final class IronManPonderScenes {
    private IronManPonderScenes() {
    }

    private static void populateFullSuit(
            ChargingStationBlockEntity be,
            Item head,
            Item chest,
            Item legs,
            Item feet,
            SuitColorPreset preset
    ) {
        ItemStack h = head.getDefaultInstance();
        ItemStack c = chest.getDefaultInstance();
        ItemStack l = legs.getDefaultInstance();
        ItemStack f = feet.getDefaultInstance();
        if (preset != SuitColorPreset.CLASSIC) {
            SuitCustomizationHelper.setColorPreset(h, preset);
            SuitCustomizationHelper.setColorPreset(c, preset);
            SuitCustomizationHelper.setColorPreset(l, preset);
            SuitCustomizationHelper.setColorPreset(f, preset);
        }
        if (preset != SuitColorPreset.CLASSIC && h.getItem() instanceof IronManArmorItem armor && armor.getSuitTier() == IronManSuitTier.POWERED) {
            SuitCustomizationHelper.setHelmetStyle(h, HelmetStyle.ANGULAR);
        }
        be.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_HEAD, h);
        be.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_CHEST, c);
        be.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_LEGS, l);
        be.getInventory().setStackInSlot(ChargingStationBlockEntity.SLOT_FEET, f);
    }

    public static void kineticDynamo(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("kinetic_dynamo", "Generating Forge Energy with Kinetic Dynamos");
        scene.configureBasePlate(0, 0, 7);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos stationPos = util.grid().at(1, 1, 2);
        BlockPos bankPos = util.grid().at(2, 1, 2);
        BlockPos dynamoPos = util.grid().at(3, 1, 2);
        BlockPos shaftPos = util.grid().at(4, 1, 2);
        BlockPos cogPos = util.grid().at(5, 1, 2);
        BlockPos largeCogPos = util.grid().at(5, 2, 1);
        BlockPos motorPos = util.grid().at(6, 2, 1);

        scene.world().showSection(util.select().fromTo(stationPos, dynamoPos), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(
                util.select().fromTo(shaftPos, cogPos).add(util.select().fromTo(largeCogPos, motorPos)),
                Direction.WEST
        );
        scene.idle(10);

        scene.world().setKineticSpeed(util.select().fromTo(largeCogPos, motorPos), 16.0F);
        scene.world().setKineticSpeed(util.select().fromTo(dynamoPos, cogPos), -32.0F);
        scene.effects().indicateSuccess(dynamoPos);

        scene.overlay().showText(70)
                .text("The Stark Kinetic Dynamo converts Create rotational speed (RPM) into Forge Energy (FE).")
                .pointAt(util.vector().topOf(dynamoPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);

        encaseShaft(scene, util, shaftPos, -32);
        scene.overlay().showText(65)
                .text("Connect a shaft to the rear socket. Right-click it with a Gold-Titanium Casing to enclose it.")
                .pointAt(util.vector().blockSurface(shaftPos, Direction.NORTH))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(75);

        scene.world().setKineticSpeed(util.select().fromTo(largeCogPos, motorPos), 48.0F);
        scene.world().setKineticSpeed(util.select().fromTo(dynamoPos, cogPos), -96.0F);
        scene.effects().rotationSpeedIndicator(dynamoPos);
        scene.overlay().showText(65)
                .colored(PonderPalette.FAST)
                .text("Higher input RPM scales FE output linearly (+8 FE/t per RPM by default).")
                .pointAt(util.vector().topOf(dynamoPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(75);

        for (int lvl = 1; lvl <= 4; lvl++) {
            final int chargeStep = lvl;
            scene.world().modifyBlock(bankPos, s -> s.setValue(EnergyStorageBlock.CHARGE_LEVEL, chargeStep), false);
            scene.overlay().showLine(
                    PonderPalette.BLUE,
                    util.vector().centerOf(dynamoPos),
                    util.vector().centerOf(bankPos),
                    14
            );
            scene.idle(8);
        }
        scene.world().modifyBlock(stationPos, s -> s.setValue(ChargingStationBlock.CHARGING, true), false);
        scene.world().modifyBlockEntity(stationPos, ChargingStationBlockEntity.class, be ->
                populateFullSuit(be,
                        ModItems.POWERED_HELMET.get(),
                        ModItems.POWERED_CHESTPLATE.get(),
                        ModItems.POWERED_LEGGINGS.get(),
                        ModItems.POWERED_BOOTS.get(),
                        SuitColorPreset.CLASSIC));
        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Generated FE flows into adjacent Capacitor Banks, Charging Stations, and Stark workbenches.")
                .pointAt(util.vector().topOf(stationPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);
    }

    public static void chargingStation(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("charging_station", "Powering & Docking Suits at the Charging Station");
        scene.configureBasePlate(0, 0, 7);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos reactorPos = util.grid().at(1, 1, 2);
        BlockPos chargingPos = util.grid().at(2, 1, 2);
        BlockPos bankPos = util.grid().at(3, 1, 2);
        BlockPos dynamoPos = util.grid().at(4, 1, 2);
        BlockPos cogPos = util.grid().at(5, 1, 2);
        BlockPos largeCogPos = util.grid().at(5, 2, 1);
        BlockPos motorPos = util.grid().at(6, 2, 1);

        scene.world().showSection(util.select().fromTo(reactorPos, dynamoPos), Direction.DOWN);
        scene.world().showSection(
                util.select().position(cogPos).add(util.select().fromTo(largeCogPos, motorPos)),
                Direction.WEST
        );
        scene.world().setKineticSpeed(util.select().fromTo(largeCogPos, motorPos), 32.0F);
        scene.world().setKineticSpeed(util.select().fromTo(dynamoPos, cogPos), -64.0F);
        scene.idle(12);

        scene.overlay().showText(70)
                .text("Place a charged Capacitor Bank beside the Charging Station to supply FE.")
                .pointAt(util.vector().topOf(bankPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);

        scene.world().modifyBlock(chargingPos, s -> s.setValue(ChargingStationBlock.CHARGING, true), false);
        scene.world().modifyBlockEntity(chargingPos, ChargingStationBlockEntity.class, be ->
                populateFullSuit(be,
                        ModItems.POWERED_HELMET.get(),
                        ModItems.POWERED_CHESTPLATE.get(),
                        ModItems.POWERED_LEGGINGS.get(),
                        ModItems.POWERED_BOOTS.get(),
                        SuitColorPreset.CLASSIC));
        scene.overlay().showControls(util.vector().topOf(chargingPos).add(0, 1.65, 0), Pointing.DOWN, 45)
                .rightClick()
                .whileSneaking();
        scene.effects().emitParticles(
                util.vector().topOf(chargingPos),
                scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, new Vec3(0, 0.04, 0)),
                1.5F,
                25
        );
        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Sneak-right-click with an empty hand to dock Mark III. Repeat to put it back on.")
                .pointAt(util.vector().topOf(chargingPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.overlay().showControls(util.vector().topOf(chargingPos).add(0, 1.65, 0), Pointing.DOWN, 45)
                .withItem(ModItems.REACTOR_CAPACITY_UPGRADE.get().getDefaultInstance());
        scene.overlay().showText(70)
                .colored(PonderPalette.GREEN)
                .text("Open the station. Use the upgrade/fuel slot to install a reactor in the chestplate, then add a capacity upgrade.")
                .pointAt(util.vector().topOf(chargingPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);

        scene.overlay().showLine(
                PonderPalette.BLUE,
                util.vector().centerOf(chargingPos),
                util.vector().centerOf(reactorPos),
                45
        );
        scene.overlay().showText(70)
                .text("Surplus FE can power an adjacent Arc Reactor Station or Suit Assembly Station.")
                .pointAt(util.vector().topOf(reactorPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);
    }

    public static void arcReactorStation(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("arc_reactor_station", "Synthesizing Arc Reactors");
        scene.configureBasePlate(0, 0, 7);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos depotPos = util.grid().at(1, 1, 2);
        BlockPos funnelPos = util.grid().at(1, 2, 2);
        BlockPos reactorPos = util.grid().at(2, 2, 2);
        BlockPos bankPos = util.grid().at(3, 2, 2);
        BlockPos dynamoPos = util.grid().at(4, 2, 2);
        BlockPos motorPos = util.grid().at(6, 2, 2);

        scene.world().showSection(util.select().fromTo(util.grid().at(2, 1, 2), util.grid().at(6, 2, 2)), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(depotPos, funnelPos), Direction.EAST);
        scene.world().setKineticSpeed(util.select().fromTo(dynamoPos, motorPos), 48.0F);
        scene.idle(12);

        scene.overlay().showLine(
                PonderPalette.BLUE,
                util.vector().centerOf(bankPos),
                util.vector().centerOf(reactorPos),
                45
        );
        scene.overlay().showText(70)
                .text("Power the Arc Reactor Assembly Station with external FE or a connected Kinetic Dynamo before synthesis starts.")
                .pointAt(util.vector().topOf(reactorPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);

        scene.overlay().showText(95)
                .text("Load an Arc Reactor Core Component, a Stark Microprocessor and an Arc Energy Crystal.")
                .pointAt(util.vector().centerOf(reactorPos)).placeNearTarget().attachKeyFrame();
        synthesize(scene, util, reactorPos, depotPos, WorkshopExamples.MK_I);
        scene.overlay().showText(65).colored(PonderPalette.GREEN)
                .text("Collect the Arc Reactor (Mk I). Keep it for the next step.")
                .pointAt(util.vector().topOf(depotPos)).placeNearTarget().attachKeyFrame();
        scene.idle(75);

        scene.world().removeItemsFromBelt(depotPos);
        scene.overlay().showText(95)
                .text("Put the Mk I back in the core slot. Add a Nether Star and a High-Capacity Energy Cell.")
                .pointAt(util.vector().centerOf(reactorPos)).placeNearTarget().attachKeyFrame();
        synthesize(scene, util, reactorPos, depotPos, WorkshopExamples.MK_II);
        scene.overlay().showText(70).colored(PonderPalette.GREEN)
                .text("The second synthesis produces a New Element Arc Reactor (Mk II).")
                .pointAt(util.vector().topOf(depotPos)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
    }

    private static void synthesize(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos station,
                                   BlockPos depot, WorkshopExamples.Reactor recipe) {
        for (ItemLike input : List.of(recipe.core(), recipe.catalyst(), recipe.crystal())) {
            scene.overlay().showControls(util.vector().topOf(station), Pointing.DOWN, 26)
                    .withItem(new ItemStack(input));
            scene.idle(30);
        }
        scene.world().modifyBlockEntity(station, ArcReactorStationBlockEntity.class, recipe::load);
        scene.world().modifyBlock(station, s -> s.setValue(ArcReactorStationBlock.ACTIVE, true), false);
        scene.effects().emitParticles(util.vector().topOf(station),
                scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, new Vec3(0, 0.05, 0)), 1.5F, 30);
        scene.idle(35);
        scene.world().modifyBlockEntity(station, ArcReactorStationBlockEntity.class, be -> {
            for (int slot = 0; slot < ArcReactorStationBlockEntity.SLOT_OUTPUT; slot++) {
                be.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
            }
        });
        scene.world().modifyBlock(station, s -> s.setValue(ArcReactorStationBlock.ACTIVE, false), false);
        scene.world().flapFunnel(depot.above(), true);
        scene.world().createItemOnBeltLike(depot, Direction.EAST, new ItemStack(recipe.output()));
        scene.effects().indicateSuccess(depot);
        scene.idle(10);
    }

    public static void suitAssemblyStation(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("suit_assembly_station", "Engineering Next-Generation Suits");
        scene.configureBasePlate(0, 0, 7);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos armorStationPos = util.grid().at(1, 1, 2);
        BlockPos depotPos = util.grid().at(2, 1, 2);
        BlockPos assemblyPos = util.grid().at(3, 1, 2);
        BlockPos dynamoPos = util.grid().at(5, 1, 2);
        BlockPos motorPos = util.grid().at(6, 1, 2);

        scene.world().showSection(util.select().fromTo(armorStationPos, motorPos), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().fromTo(dynamoPos, motorPos), 64.0F);
        scene.idle(12);

        scene.world().modifyBlockEntity(assemblyPos, SuitAssemblyStationBlockEntity.class, be -> {
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE, ModItems.MARK_II_CHESTPLATE.get().getDefaultInstance());
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_CORE, ModItems.ARC_REACTOR.get().getDefaultInstance());
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING, ModItems.ADVANCED_ARMOR_PLATING.get().getDefaultInstance());
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ModItems.REPULSOR_COMPONENT.get().getDefaultInstance());
        });
        scene.world().modifyBlock(assemblyPos, s -> s.setValue(SuitAssemblyStationBlock.ACTIVE, true), false);
        scene.overlay().showText(75)
                .colored(PonderPalette.SLOW)
                .text("Load the base suit piece, Core, Plating, and Tech component. Unassisted builds project an amber risk hologram.")
                .pointAt(util.vector().topOf(assemblyPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.world().createItemOnBeltLike(depotPos, Direction.UP, ModItems.BLUEPRINT_MARK_III.get().getDefaultInstance());
        scene.overlay().showControls(util.vector().topOf(assemblyPos), Pointing.DOWN, 45)
                .withItem(ModItems.BLUEPRINT_MARK_III.get().getDefaultInstance());
        scene.world().modifyBlockEntity(assemblyPos, SuitAssemblyStationBlockEntity.class, be ->
                be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT, ModItems.BLUEPRINT_MARK_III.get().getDefaultInstance())
        );
        scene.overlay().showText(75)
                .colored(PonderPalette.GREEN)
                .text("Insert the matching reusable Blueprint. Cyan means no defects and a quarter less FE used.")
                .pointAt(util.vector().topOf(assemblyPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.effects().emitParticles(
                util.vector().topOf(assemblyPos),
                scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, new Vec3(0, 0.04, 0)),
                2.0F,
                25
        );
        scene.idle(25);
        scene.world().modifyBlock(assemblyPos, s -> s.setValue(SuitAssemblyStationBlock.ACTIVE, false), false);
        scene.world().modifyBlockEntity(assemblyPos, SuitAssemblyStationBlockEntity.class, be -> {
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE, ItemStack.EMPTY);
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_CORE, ItemStack.EMPTY);
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING, ItemStack.EMPTY);
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ItemStack.EMPTY);
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_OUTPUT, ModItems.POWERED_CHESTPLATE.get().getDefaultInstance());
        });
        scene.effects().indicateSuccess(assemblyPos);
        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Enchantments, custom names, Reactor upgrades, and suit modules carry forward cleanly onto the assembled armor.")
                .pointAt(util.vector().topOf(assemblyPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);
    }

    public static void sequencedAssembly(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("sequenced_assembly", "Mark III Chestplate");
        showAssemblyLine(scene, util);
        BlockPos first = util.grid().at(1, 1, 2);
        BlockPos last = util.grid().at(4, 1, 2);
        scene.world().createItemOnBeltLike(first, Direction.UP, new ItemStack(ModItems.MARK_II_CHESTPLATE.get()));
        scene.overlay().showText(85)
                .text("An alternative to the Suit Assembly Station starts with a Mark II Titanium Chestplate on a Depot.")
                .pointAt(util.vector().topOf(first)).placeNearTarget().attachKeyFrame();
        scene.idle(95);
        scene.overlay().showText(115)
                .text("Move it between Depots. Deploy Gold-Titanium Armor Plating, a Mk I Arc Reactor and a Repulsor Emitter Core.")
                .pointAt(util.vector().topOf(first)).placeNearTarget().attachKeyFrame();
        assemblyPass(scene, util, ModItems.MARK_II_CHESTPLATE,
                ModItems.ADVANCED_ARMOR_PLATING, ModItems.ARC_REACTOR, ModItems.REPULSOR_COMPONENT);
        finishAssembly(scene, last, new ItemStack(ModItems.POWERED_CHESTPLATE.get()));
        scene.overlay().showText(70).colored(PonderPalette.GREEN)
                .text("Press once to finish the Mark III Powered Iron Armor Chestplate.")
                .pointAt(util.vector().topOf(last)).placeNearTarget().attachKeyFrame();
        scene.idle(80);
    }

    public static void programmableNanomaterial(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("programmable_nanomaterial", "Programmable Nanomaterial");
        showAssemblyLine(scene, util);
        BlockPos first = util.grid().at(1, 1, 2);
        BlockPos last = util.grid().at(4, 1, 2);
        scene.world().createItemOnBeltLike(first, Direction.UP, new ItemStack(ModItems.TITANIUM_ALLOY_INGOT.get()));
        scene.overlay().showText(80)
                .text("Start with one Titanium Alloy Ingot. Power three Deployers and a Press, each two blocks above a Depot.")
                .pointAt(util.vector().topOf(first)).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        scene.overlay().showText(120)
                .text("Pass 1 of 2. Move the ingot along the line. Apply a Cobalt Ingot, Lithium Dust and an Arc Energy Crystal, then press.")
                .pointAt(util.vector().topOf(first)).placeNearTarget().attachKeyFrame();
        nanoPass(scene, util);
        scene.idle(20);
        scene.overlay().showLine(PonderPalette.BLUE, util.vector().topOf(last), util.vector().topOf(first), 40);
        scene.overlay().showText(120).colored(PonderPalette.BLUE)
                .text("Pass 2 of 2. Return the unfinished ingot to the first Depot. Repeat all three applications and press again.")
                .pointAt(util.vector().topOf(first)).placeNearTarget().attachKeyFrame();
        scene.idle(20);
        scene.world().removeItemsFromBelt(last);
        scene.world().createItemOnBeltLike(first, Direction.UP, new ItemStack(ModItems.TITANIUM_ALLOY_INGOT.get()));
        nanoPass(scene, util);
        finishAssembly(scene, last, new ItemStack(ModItems.PROGRAMMABLE_NANOMATERIAL.get(), 2));
        scene.overlay().showText(100).colored(PonderPalette.GREEN)
                .text("Expect 2 Programmable Nanomaterial in 85 percent of runs. The other 15 percent yield 1 Defective Nanomaterial Clump.")
                .pointAt(util.vector().topOf(last)).placeNearTarget().attachKeyFrame();
        scene.idle(110);
    }

    private static void nanoPass(CreateSceneBuilder scene, SceneBuildingUtil util) {
        assemblyPass(scene, util, ModItems.TITANIUM_ALLOY_INGOT,
                ModItems.COBALT_INGOT, ModItems.LITHIUM_DUST, ModItems.ENERGY_CRYSTAL);
    }

    private static void showAssemblyLine(CreateSceneBuilder scene, SceneBuildingUtil util) {
        scene.configureBasePlate(0, 0, 7);
        scene.scaleSceneView(0.85F);
        scene.setSceneOffsetY(-0.65F);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().layer(3), Direction.DOWN);
        for (int x = 1; x <= 4; x++) {
            scene.world().setKineticSpeed(util.select().fromTo(x, 3, 2, x, 3, 4), x % 2 == 0 ? 64 : -64);
        }
        scene.idle(15);
    }

    private static void assemblyPass(CreateSceneBuilder scene, SceneBuildingUtil util, ItemLike workpiece,
                                     ItemLike first, ItemLike second, ItemLike third) {
        BlockPos depot = util.grid().at(1, 1, 2);
        for (ItemLike input : List.of(first, second, third)) {
            BlockPos deployer = depot.above(2);
            scene.overlay().showControls(util.vector().topOf(deployer), Pointing.DOWN, 35)
                    .withItem(new ItemStack(input));
            scene.idle(12);
            scene.world().moveDeployer(deployer, 1, 12);
            scene.idle(13);
            scene.world().moveDeployer(deployer, -1, 12);
            scene.idle(15);
            scene.world().removeItemsFromBelt(depot);
            depot = depot.east();
            scene.world().createItemOnBeltLike(depot, Direction.UP, new ItemStack(workpiece));
            scene.idle(6);
        }
        press(scene, depot.above(2));
    }

    private static void press(CreateSceneBuilder scene, BlockPos press) {
        scene.world().modifyBlockEntity(press, MechanicalPressBlockEntity.class,
                be -> be.getPressingBehaviour().start(PressingBehaviour.Mode.BELT));
        scene.idle(16); // At 64 RPM the head meets the workpiece after 15 ticks.
    }

    private static void finishAssembly(CreateSceneBuilder scene, BlockPos depot, ItemStack result) {
        scene.world().removeItemsFromBelt(depot);
        scene.world().createItemOnBeltLike(depot, Direction.UP, result);
        scene.idle(16);
        scene.effects().indicateSuccess(depot);
    }

    public static void armorStation(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("armor_station", "Modular Upgrades & Suit Customization");
        scene.configureBasePlate(0, 0, 5);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos depotPos = util.grid().at(1, 2, 2);
        BlockPos stationPos = util.grid().at(2, 1, 2);
        BlockPos chargerPos = util.grid().at(3, 1, 2);

        scene.world().showSection(
                util.select().fromTo(util.grid().at(1, 1, 2), chargerPos).add(util.select().position(depotPos)),
                Direction.DOWN
        );
        scene.world().createItemOnBeltLike(depotPos, Direction.UP, ModItems.UPGRADE_WEAPON_DAMAGE.get().getDefaultInstance());
        scene.world().modifyBlockEntity(chargerPos, ChargingStationBlockEntity.class, be ->
                populateFullSuit(be,
                        ModItems.POWERED_HELMET.get(),
                        ModItems.POWERED_CHESTPLATE.get(),
                        ModItems.POWERED_LEGGINGS.get(),
                        ModItems.POWERED_BOOTS.get(),
                        SuitColorPreset.CLASSIC));
        scene.idle(10);

        scene.world().modifyBlockEntity(stationPos, ArmorStationBlockEntity.class, be ->
                be.getInventory().setStackInSlot(ArmorStationBlockEntity.SLOT_ARMOR, ModItems.POWERED_HELMET.get().getDefaultInstance())
        );
        scene.overlay().showText(70)
                .text("Insert any Iron Man armor piece into the Suit Customization Station to inspect it in 3D and install upgrades.")
                .pointAt(util.vector().topOf(stationPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(depotPos), Pointing.DOWN, 45)
                .withItem(ModItems.UPGRADE_WEAPON_DAMAGE.get().getDefaultInstance());
        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Install modular upgrades (Energy Capacity on chest, Movement Servo on legs, Flight & Weapons across slots).")
                .pointAt(util.vector().topOf(depotPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.world().modifyBlockEntity(stationPos, ArmorStationBlockEntity.class, be -> {
            ItemStack st = ModItems.POWERED_HELMET.get().getDefaultInstance();
            SuitCustomizationHelper.setColorPreset(st, SuitColorPreset.STEALTH);
            SuitCustomizationHelper.setHelmetStyle(st, HelmetStyle.ANGULAR);
            SuitCustomizationHelper.installUpgrade(st, SuitUpgradeType.WEAPON_DAMAGE);
            be.getInventory().setStackInSlot(ArmorStationBlockEntity.SLOT_ARMOR, st);
        });
        scene.world().modifyBlockEntity(chargerPos, ChargingStationBlockEntity.class, be ->
                populateFullSuit(be,
                        ModItems.POWERED_HELMET.get(),
                        ModItems.POWERED_CHESTPLATE.get(),
                        ModItems.POWERED_LEGGINGS.get(),
                        ModItems.POWERED_BOOTS.get(),
                        SuitColorPreset.STEALTH));
        scene.effects().indicateSuccess(chargerPos);
        scene.overlay().showText(75)
                .colored(PonderPalette.GREEN)
                .text("All tiers except Mark I Prototype support custom paint finishes; all tiers support visor shapes & compact HUD.")
                .pointAt(util.vector().topOf(chargerPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);
    }

    public static void roboticGantry(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("robotic_gantry", "Automating Suit Assembly");
        scene.configureBasePlate(0, 0, 7);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos depotCore = util.grid().at(1, 1, 1);
        BlockPos depotBp = util.grid().at(1, 1, 3);
        BlockPos armPos = util.grid().at(2, 2, 3);
        BlockPos stationPos = util.grid().at(3, 1, 2);
        BlockPos shaftPos = util.grid().at(3, 1, 3);
        BlockPos motorShaftPos = util.grid().at(3, 1, 4);
        BlockPos deployerPos = util.grid().at(3, 3, 2);
        BlockPos motorDeployerPos = util.grid().at(3, 3, 3);
        BlockPos linkPos = util.grid().at(4, 1, 2);
        BlockPos boardTop = util.grid().at(6, 2, 2);

        scene.world().showSection(util.select().fromTo(depotCore, util.grid().at(3, 2, 4))
                .add(util.select().fromTo(linkPos, boardTop)), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(deployerPos, motorDeployerPos)
                .add(util.select().fromTo(5, 3, 2, 5, 3, 3)), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().fromTo(5, 3, 2, 5, 3, 3), 64);
        scene.world().setKineticSpeed(util.select().position(5, 2, 2).add(util.select().position(6, 1, 2)), -64);
        scene.world().setKineticSpeed(util.select().position(6, 2, 2).add(util.select().position(5, 1, 2)), 64);
        scene.world().setKineticSpeed(util.select().position(armPos), -64.0F);
        scene.world().setKineticSpeed(util.select().position(util.grid().at(2, 1, 3)), -64.0F);
        scene.world().setKineticSpeed(util.select().fromTo(util.grid().at(2, 1, 4), util.grid().at(2, 2, 4)), 64.0F);
        scene.world().setKineticSpeed(util.select().fromTo(shaftPos, motorShaftPos), 48.0F);
        scene.world().setKineticSpeed(util.select().fromTo(deployerPos, motorDeployerPos), 32.0F);
        scene.world().createItemOnBeltLike(depotCore, Direction.UP, ModItems.ARC_REACTOR.get().getDefaultInstance());
        scene.world().createItemOnBeltLike(depotBp, Direction.UP, ModItems.BLUEPRINT_MARK_III.get().getDefaultInstance());
        scene.idle(10);

        scene.overlay().showText(85)
                .text("Set the reactor Depot as the arm's input and the Suit Assembly Station as its output. Supply the other parts first.")
                .pointAt(util.vector().topOf(armPos)).placeNearTarget().attachKeyFrame();
        scene.idle(45);
        scene.world().instructArm(armPos, ArmBlockEntity.Phase.MOVE_TO_INPUT, ItemStack.EMPTY, 0);
        scene.idle(18);
        scene.world().removeItemsFromBelt(depotCore);
        scene.world().instructArm(armPos, ArmBlockEntity.Phase.MOVE_TO_OUTPUT, new ItemStack(ModItems.ARC_REACTOR.get()), 0);
        scene.idle(18);
        scene.world().instructArm(armPos, ArmBlockEntity.Phase.SEARCH_INPUTS, ItemStack.EMPTY, -1);
        scene.world().modifyBlockEntity(stationPos, SuitAssemblyStationBlockEntity.class, be -> {
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE, ModItems.MARK_II_CHESTPLATE.get().getDefaultInstance());
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_CORE, ModItems.ARC_REACTOR.get().getDefaultInstance());
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING, ModItems.ADVANCED_ARMOR_PLATING.get().getDefaultInstance());
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ModItems.REPULSOR_COMPONENT.get().getDefaultInstance());
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT, ModItems.BLUEPRINT_MARK_III.get().getDefaultInstance());
        });
        scene.idle(20);

        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Power the station with a rear or bottom shaft. Use a downward-facing Deployer in Use mode to start assembly.")
                .pointAt(util.vector().topOf(shaftPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.world().moveDeployer(deployerPos, 1.0F, 16);
        scene.idle(20);
        scene.world().moveDeployer(deployerPos, -1.0F, 12);
        scene.idle(65);

        scene.world().flashDisplayLink(linkPos);
        scene.world().setDisplayBoardText(boardTop, 0, Component.literal("MARK III"));
        scene.world().setDisplayBoardText(boardTop, 1, Component.literal("FE 180K"));
        scene.effects().indicateSuccess(boardTop);
        scene.overlay().showText(75)
                .colored(PonderPalette.GREEN)
                .text("Select a powered Display Board with a Display Link. Attach the link to the station and select assembly status.")
                .pointAt(util.vector().topOf(boardTop))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);
    }

    public static void fluidCooling(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("fluid_cooling", "Liquid Coolant Loops & Stage 3+ Visor Goggles");
        scene.configureBasePlate(0, 0, 7);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos tankPos = util.grid().at(1, 1, 2);
        BlockPos pumpPos = util.grid().at(2, 1, 2);
        BlockPos reactorPos = util.grid().at(4, 1, 2);
        BlockPos chargerPos = util.grid().at(3, 1, 3);

        scene.world().showSection(
                util.select().fromTo(tankPos, reactorPos).add(util.select().position(chargerPos)).add(util.select().fromTo(util.grid().at(1, 2, 2), util.grid().at(2, 1, 4))),
                Direction.DOWN
        );
        scene.world().setKineticSpeed(util.select().position(pumpPos), 32);
        scene.world().setKineticSpeed(util.select().fromTo(1, 1, 3, 2, 1, 3), -32);
        scene.world().modifyBlockEntity(tankPos, FluidTankBlockEntity.class,
                be -> be.getTankInventory().fill(new FluidStack(Fluids.WATER, 6000), FluidAction.EXECUTE));
        scene.world().modifyBlockEntity(chargerPos, ChargingStationBlockEntity.class, be ->
                populateFullSuit(be,
                        ModItems.ADVANCED_HELMET.get(),
                        ModItems.ADVANCED_CHESTPLATE.get(),
                        ModItems.ADVANCED_LEGGINGS.get(),
                        ModItems.ADVANCED_BOOTS.get(),
                        SuitColorPreset.CLASSIC));
        scene.idle(12);

        scene.world().propagatePipeChange(pumpPos);
        scene.overlay().showLine(PonderPalette.BLUE, util.vector().centerOf(pumpPos), util.vector().centerOf(reactorPos), 65);
        scene.overlay().showLine(PonderPalette.BLUE, util.vector().centerOf(pumpPos.east()), util.vector().centerOf(chargerPos), 65);
        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Point the Stark Pump away from the water tank. Branch the pipe to both stations, then apply a Gold-Titanium Casing.")
                .pointAt(util.vector().topOf(pumpPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.effects().emitParticles(
                util.vector().topOf(reactorPos),
                scene.effects().simpleParticleEmitter(ParticleTypes.SNOWFLAKE, new Vec3(0, 0.04, 0)),
                2.0F,
                35
        );
        scene.overlay().showText(75)
                .colored(PonderPalette.GREEN)
                .text("Water doubles synthesis speed at 5 mB/t. The charger runs 50 percent faster at 2 mB/t.")
                .pointAt(util.vector().topOf(reactorPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.overlay().showControls(util.vector().topOf(chargerPos), Pointing.DOWN, 50)
                .withItem(ModItems.ADVANCED_HELMET.get().getDefaultInstance());
        scene.overlay().showText(75)
                .text("Close any Stage 3+ helmet visor (Mark XLVI+) to activate native Create Engineer's Goggle overlays directly inside your HUD.")
                .pointAt(util.vector().topOf(chargerPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);
    }

    public static void starkProcessing(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("stark_processing", "Crushing, Mixing and Pressing");
        scene.configureBasePlate(0, 0, 8);
        scene.scaleSceneView(0.81F);
        scene.setSceneOffsetY(-0.75F);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos millstonePos = util.grid().at(0, 1, 2);
        BlockPos wheelL = util.grid().at(1, 2, 2);
        BlockPos controllerPos = util.grid().at(2, 2, 2);
        BlockPos wheelR = util.grid().at(3, 2, 2);
        BlockPos crushDepot = util.grid().at(2, 1, 2);
        BlockPos blazePos = util.grid().at(5, 1, 2);
        BlockPos basinPos = util.grid().at(5, 2, 2);
        BlockPos mixerPos = util.grid().at(5, 4, 2);
        BlockPos pressDepot = util.grid().at(7, 1, 2);
        BlockPos pressPos = util.grid().at(7, 3, 2);

        scene.world().showSection(util.select().fromTo(util.grid().at(0, 1, 2), util.grid().at(3, 2, 3)), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(blazePos, util.grid().at(7, 4, 4)), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(millstonePos), -48.0F);
        scene.world().setKineticSpeed(util.select().fromTo(util.grid().at(0, 1, 3), util.grid().at(0, 2, 3)), 48.0F);
        scene.world().setKineticSpeed(util.select().fromTo(wheelL, util.grid().at(1, 2, 3)), 32.0F);
        scene.world().setKineticSpeed(util.select().fromTo(wheelR, util.grid().at(3, 2, 3)), -32.0F);
        scene.world().setKineticSpeed(util.select().position(mixerPos), -48.0F);
        scene.world().setKineticSpeed(util.select().position(util.grid().at(5, 4, 3)), 48.0F);
        scene.world().setKineticSpeed(util.select().fromTo(util.grid().at(5, 3, 4), util.grid().at(5, 4, 4)), -48.0F);
        scene.world().setKineticSpeed(util.select().fromTo(pressPos, util.grid().at(7, 3, 3)), 64.0F);
        scene.idle(12);

        scene.world().createItemOnBeltLike(crushDepot, Direction.UP, ModItems.RAW_TITANIUM.get().getDefaultInstance());
        scene.overlay().showText(75)
                .text("Crush Titanium Ore between inward-turning wheels for Raw Titanium. Milling Basalt can yield Titanium Nuggets.")
                .pointAt(util.vector().topOf(controllerPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.world().modifyBlockEntity(mixerPos, MechanicalMixerBlockEntity.class, MechanicalMixerBlockEntity::startProcessingBasin);
        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Mix Titanium, Iron, Cobalt and Brass Ingots with Coal in a heated Basin for 3 Titanium Alloy Ingots.")
                .pointAt(util.vector().topOf(basinPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.world().createItemOnBeltLike(pressDepot, Direction.UP, new ItemStack(WorkshopExamples.PLATING.input()));
        scene.overlay().showText(65)
                .text("Place one Titanium Ingot on a Depot two blocks below a powered Stark Press.")
                .pointAt(util.vector().topOf(pressDepot))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(70);
        press(scene, pressPos);
        scene.world().removeItemsFromBelt(pressDepot);
        scene.world().createItemOnBeltLike(pressDepot, Direction.UP, new ItemStack(WorkshopExamples.PLATING.output()));
        scene.idle(16);
        scene.effects().indicateSuccess(pressDepot);
        scene.overlay().showText(75)
                .colored(PonderPalette.GREEN)
                .text("Collect one Titanium Armor Plating from the Depot.")
                .pointAt(util.vector().topOf(pressDepot))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);
    }

    public static void starkAutomationTools(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("stark_automation_tools", "Stark Drills, Saws & Gold-Titanium Relays");
        scene.configureBasePlate(0, 0, 7);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos drillPos = util.grid().at(2, 1, 2);
        BlockPos sawPos = util.grid().at(4, 1, 2);
        BlockPos logPos = sawPos.north();
        BlockPos shaftPos = drillPos.west();

        scene.world().showSection(util.select().fromTo(util.grid().at(0, 1, 1), util.grid().at(6, 2, 4)), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().fromTo(util.grid().at(0, 1, 2), drillPos), 48.0F);
        scene.world().setKineticSpeed(util.select().fromTo(sawPos, util.grid().at(4, 1, 4)), 48.0F);
        scene.world().setKineticSpeed(util.select().position(util.grid().at(6, 2, 2)), -48.0F);
        scene.idle(12);

        scene.overlay().showText(75)
                .text("Aim a rotating Stark Drill at the ore. It breaks the block directly in front.")
                .pointAt(util.vector().topOf(drillPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(40);
        scene.world().destroyBlock(drillPos.east());
        scene.idle(45);

        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Connect a shaft behind a horizontal Stark Saw. Face the blade toward a tree trunk to cut it.")
                .pointAt(util.vector().topOf(logPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(40);
        scene.world().destroyBlock(logPos);
        scene.idle(45);

        encaseShaft(scene, util, shaftPos, 48);
        scene.overlay().showText(75)
                .colored(PonderPalette.GREEN)
                .text("Right-click a shaft with a Gold-Titanium Casing. You can also encase small and large cogwheels or fluid pipes.")
                .pointAt(util.vector().topOf(shaftPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);
    }

    private static void encaseShaft(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos shaft, float rpm) {
        scene.overlay().showControls(util.vector().topOf(shaft), Pointing.DOWN, 45)
                .rightClick().withItem(new ItemStack(ModBlocks.GOLD_TITANIUM_CASING.get()));
        scene.idle(20);
        scene.world().setBlock(shaft, CreateCompat.GOLD_TITANIUM_ENCASED_SHAFT.get().defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.X), true);
        scene.world().setKineticSpeed(util.select().position(shaft), rpm);
    }

    public static void suitRemote(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("suit_remote", "Calling a Suit from a Linked Bay");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        BlockPos bay = util.grid().at(4, 1, 2);
        BlockPos bank = bay.south();
        Vec3 target = util.vector().centerOf(bay);
        Vec3 air = util.vector().centerOf(1, 2, 2);
        scene.world().showSection(util.select().fromTo(bay, bank), Direction.DOWN);
        dock(scene, bay, IronManSuitTier.POWERED);
        scene.idle(20);
        scene.overlay().showText(85)
                .text("Use a Charging Station you can access. In Survival the station pays for dispatch, 10,000 FE by default.")
                .pointAt(util.vector().topOf(bank)).placeNearTarget().attachKeyFrame();
        scene.idle(95);
        scene.overlay().showControls(target.add(0, 1.5, 0), Pointing.LEFT, 65)
                .rightClick().whileSneaking().withItem(new ItemStack(ModItems.SUIT_REMOTE.get()));
        scene.overlay().showText(75)
                .text("Sneak-right-click the station with the Suit Remote to link it. Make this your active bay.")
                .pointAt(target).placeNearTarget().attachKeyFrame();
        scene.idle(85);
        scene.overlay().showControls(air, Pointing.DOWN, 50).rightClick().withItem(new ItemStack(ModItems.SUIT_REMOTE.get()));
        scene.effects().indicateRedstone(bay);
        scene.overlay().showText(80).colored(PonderPalette.RED)
                .text("Right-click in the air. Mark III is Stage 2, so the call fails and the suit stays here.")
                .pointAt(target).placeNearTarget().attachKeyFrame();
        scene.idle(90);
        dock(scene, bay, IronManSuitTier.ADVANCED);
        scene.overlay().showText(85)
                .text("Dock a Stage 3+ suit such as Mark XLVI. Sneak-right-click in the air to select among linked bays.")
                .pointAt(target).placeNearTarget().attachKeyFrame();
        scene.idle(95);
        scene.overlay().showControls(air, Pointing.DOWN, 45).rightClick().withItem(new ItemStack(ModItems.SUIT_REMOTE.get()));
        scene.overlay().showText(85).colored(PonderPalette.GREEN)
                .text("Right-click in the air again. The Stage 3 suit flies to you.")
                .pointAt(target.add(0, 1.5, 0)).attachKeyFrame();
        scene.idle(20);
        scene.world().modifyBlockEntity(bay, ChargingStationBlockEntity.class, be -> {
            for (int slot = ChargingStationBlockEntity.SLOT_HEAD; slot <= ChargingStationBlockEntity.SLOT_FEET; slot++) {
                be.getInventory().setStackInSlot(slot, ItemStack.EMPTY);
            }
        });
        scene.overlay().showLine(PonderPalette.GREEN, target, air, 40);
        var suit = mannequin(scene, 4.5, 2, 2.5);
        scene.world().modifyEntity(suit, e -> ModItems.SUIT_SETS.get(IronManSuitTier.ADVANCED)
                .forEach((type, item) -> ((ArmorStand) e).setItemSlot(type.getSlot(), displayPiece(item.get()))));
        for (int step = 1; step <= 24; step++) {
            double progress = step / 24.0;
            scene.world().modifyEntity(suit, e -> e.setPos(4.5 - 3 * progress, 2 - progress, 2.5));
            scene.idle(1);
        }
        scene.effects().indicateSuccess(BlockPos.containing(air));
        scene.idle(55);
    }

    public static void suitGantryPlatform(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("suit_gantry_platform", "Equipping and Returning a Suit");
        scene.configureBasePlate(0, 0, 7);
        scene.showBasePlate();
        BlockPos pad = util.grid().at(3, 1, 2);
        BlockPos bank = pad.south();
        Vec3 center = util.vector().centerOf(pad);
        scene.world().showSection(util.select().fromTo(pad, bank), Direction.DOWN);
        scene.idle(15);
        scene.overlay().showLine(PonderPalette.BLUE, util.vector().topOf(bank), center, 60);
        scene.overlay().showText(75)
                .text("Power the Suit Gantry Platform with an adjacent charged Capacitor Bank. Leave the pad's armor buffer empty.")
                .pointAt(center).placeNearTarget().attachKeyFrame();
        scene.idle(85);
        scene.world().showSection(util.select().position(pad.east()).add(util.select().position(pad.west())), Direction.DOWN);
        dock(scene, pad.east(), IronManSuitTier.POWERED);
        dock(scene, pad.west(), IronManSuitTier.ADVANCED);
        scene.idle(20);
        scene.overlay().showText(110)
                .text("Place two Charging Stations you can access beside the pad. Right-click the empty pad with an empty hand to cycle bays.")
                .pointAt(center).placeNearTarget().attachKeyFrame();
        for (Direction side : List.of(Direction.EAST, Direction.WEST)) {
            scene.overlay().showControls(center.add(0, 1.55, 0), Pointing.DOWN, 35).rightClick();
            scene.world().modifyBlockEntityNBT(util.select().position(pad), SuitGantryPlatformBlockEntity.class,
                    tag -> tag.putString("PreferredLinkedDir", side.getName()));
            scene.overlay().showLine(PonderPalette.BLUE, center, util.vector().topOf(pad.relative(side)), 45);
            scene.effects().indicateSuccess(pad.relative(side));
            scene.idle(60);
        }

        var wearer = mannequin(scene, 3.5, 1, 0.5);
        scene.overlay().showText(90)
                .text("Walk onto the pad without sneaking. Stand still until the selected suit locks into place, boots first.")
                .pointAt(center).placeNearTarget().attachKeyFrame();
        walk(scene, wearer, true, false);
        transferSuit(scene, util, pad, wearer, false);
        scene.overlay().showText(70)
                .text("Step fully off the pad to reset it. Staying on it will not start another cycle.")
                .pointAt(center).placeNearTarget().attachKeyFrame();
        walk(scene, wearer, false, false);
        scene.idle(60);
        scene.overlay().showText(100).colored(PonderPalette.GREEN)
                .text("Sneak as you step back on. The suit returns to the previous bay if it still has room.")
                .pointAt(util.vector().centerOf(pad.west())).placeNearTarget().attachKeyFrame();
        walk(scene, wearer, true, true);
        transferSuit(scene, util, pad, wearer, true);
        walk(scene, wearer, false, false);
        scene.world().modifyEntity(wearer, e -> e.discard());
        scene.idle(15);
        scene.overlay().showControls(center.add(0, 1.55, 0), Pointing.DOWN, 65).rightClick().whileSneaking();
        scene.world().modifyBlockEntity(pad, SuitGantryPlatformBlockEntity.class, be -> be.setAutoTriggerEnabled(false));
        scene.effects().indicateRedstone(pad);
        scene.overlay().showText(110)
                .text("For redstone control, sneak-right-click the pad with an empty hand. Stand on it and send a pulse. Toggle again for walk-on mode.")
                .pointAt(center).placeNearTarget().attachKeyFrame();
        scene.idle(120);
    }

    private static void dock(CreateSceneBuilder scene, BlockPos bay, IronManSuitTier tier) {
        scene.world().modifyBlockEntity(bay, ChargingStationBlockEntity.class, be ->
                ModItems.SUIT_SETS.get(tier).values().forEach(item -> {
                    ItemStack stack = displayPiece(item.get());
                    be.getInventory().setStackInSlot(SuitGantryPlatformBlockEntity.slotIndexForArmor(stack), stack);
                }));
    }

    private static ItemStack displayPiece(IronManArmorItem armor) {
        ItemStack stack = armor.getDefaultInstance();
        if (armor.getSuitTier() == IronManSuitTier.ADVANCED) {
            SuitCustomizationHelper.setColorPreset(stack, SuitColorPreset.STEALTH);
        }
        return stack;
    }

    private static ElementLink<EntityElement> mannequin(CreateSceneBuilder scene, double x, double y, double z) {
        return scene.world().createEntity(level -> {
            ArmorStand stand = new ArmorStand(level, x, y, z);
            stand.setNoGravity(true);
            stand.setShowArms(true);
            stand.setNoBasePlate(true);
            stand.setYRot(180);
            stand.setYBodyRot(180);
            return stand;
        });
    }

    private static void walk(CreateSceneBuilder scene, ElementLink<EntityElement> wearer, boolean enter, boolean sneak) {
        scene.world().modifyEntity(wearer, e -> e.setShiftKeyDown(sneak));
        for (int step = 1; step <= 20; step++) {
            double fraction = (enter ? step : 20 - step) / 20.0;
            scene.world().modifyEntity(wearer, e -> e.setPos(3.5, fraction > 0.6 ? 1.1875 : 1, 0.5 + 2 * fraction));
            scene.idle(1);
        }
    }

    private static void transferSuit(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pad,
                                     ElementLink<EntityElement> wearer, boolean returning) {
        List<Phase> order = List.of(Phase.FEET, Phase.LEGS, Phase.CHEST, Phase.HEAD);
        List<EquipmentSlot> slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        for (Phase phase : returning ? order.reversed() : order) {
            int slot = phase.getSlotIndex();
            scene.world().modifyBlockEntityNBT(util.select().position(pad), SuitGantryPlatformBlockEntity.class, tag -> {
                tag.putInt("Phase", phase.getId());
                tag.putInt("PhaseTicks", phase.getBaseDuration() / 2);
                tag.putString("ActiveSourceDir", Direction.WEST.getName());
                tag.putBoolean("StripMode", returning);
            });
            scene.idle(10);
            scene.world().modifyEntity(wearer, entity -> {
                if (entity instanceof ArmorStand stand && entity.level().getBlockEntity(pad.west()) instanceof ChargingStationBlockEntity bay) {
                    var inventory = bay.getInventory();
                    EquipmentSlot part = slots.get(slot);
                    ItemStack docked = inventory.getStackInSlot(slot);
                    inventory.setStackInSlot(slot, stand.getItemBySlot(part));
                    stand.setItemSlot(part, docked);
                }
            });
            scene.effects().indicateSuccess(returning ? pad.west() : pad);
            scene.idle(10);
        }
        scene.world().modifyBlockEntityNBT(util.select().position(pad), SuitGantryPlatformBlockEntity.class, tag -> {
            tag.putInt("Phase", Phase.IDLE.getId());
            tag.putInt("PhaseTicks", 0);
            tag.remove("ActiveSourceDir");
            tag.putBoolean("StripMode", false);
        });
        scene.idle(20);
    }
}
