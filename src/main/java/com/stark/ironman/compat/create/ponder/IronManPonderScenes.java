package com.stark.ironman.compat.create.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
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
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.HelmetStyle;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import com.stark.ironman.suit.SuitUpgradeType;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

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

        scene.overlay().showControls(util.vector().blockSurface(dynamoPos, Direction.EAST), Pointing.RIGHT, 45)
                .rightClick()
                .withItem(AllItems.WRENCH.asStack());
        scene.overlay().showText(65)
                .text("Couple shafts or Gold-Titanium Encased Shafts to the rear socket, or use a Wrench to rotate and pick up.")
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
                .text("Power the Charging Station from a Capacitor Bank, Kinetic Dynamo, direct rear/bottom Shaft, or fuel cells.")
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
        scene.overlay().showControls(util.vector().topOf(chargingPos), Pointing.DOWN, 45)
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
                .text("Sneak + Right-Click to quick-dock or suit up into the full 3D Hall of Armor display, or stand nearby for wireless charging.")
                .pointAt(util.vector().topOf(chargingPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.overlay().showControls(util.vector().topOf(chargingPos), Pointing.DOWN, 45)
                .rightClick()
                .withItem(ModItems.REACTOR_CAPACITY_UPGRADE.get().getDefaultInstance());
        scene.overlay().showText(70)
                .colored(PonderPalette.GREEN)
                .text("Install Arc Reactors and Reactor Upgrade Modules to expand chestplate FE storage and generation.")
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
                .text("Surplus FE transfers directly into neighboring stations, and linked Suit Remotes recall your docked suit anywhere.")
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

        scene.world().modifyBlockEntity(reactorPos, ArcReactorStationBlockEntity.class, be -> {
            be.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CORE, ModItems.ARC_REACTOR_COMPONENT.get().getDefaultInstance());
            be.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CATALYST, ModItems.MICROPROCESSOR.get().getDefaultInstance());
            be.getInventory().setStackInSlot(ArcReactorStationBlockEntity.SLOT_CRYSTAL, ModItems.ENERGY_CRYSTAL.get().getDefaultInstance());
        });
        scene.world().modifyBlock(reactorPos, s -> s.setValue(ArcReactorStationBlock.ACTIVE, true), false);
        scene.effects().emitParticles(
                util.vector().centerOf(reactorPos),
                scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, new Vec3(0, 0.05, 0)),
                2.0F,
                35
        );
        scene.overlay().showText(70)
                .colored(PonderPalette.BLUE)
                .text("Combine Core Components + Catalyst (Microprocessor / Stabilizer) + Energy Crystal to forge an Arc Reactor.")
                .pointAt(util.vector().topOf(reactorPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);

        scene.world().modifyBlock(reactorPos, s -> s.setValue(ArcReactorStationBlock.ACTIVE, false), false);
        scene.world().flapFunnel(funnelPos, true);
        scene.world().createItemOnBeltLike(depotPos, Direction.EAST, ModItems.ADVANCED_ARC_REACTOR.get().getDefaultInstance());
        scene.effects().indicateSuccess(depotPos);
        scene.overlay().showText(75)
                .colored(PonderPalette.GREEN)
                .text("Upgrade a Mk I Core with a Nether Star + High-Capacity Cell for Mk II, and extract finished Reactors via Brass Funnels.")
                .pointAt(util.vector().topOf(depotPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);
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
                .text("Insert a matching reusable Blueprint to switch calibration to cyan (0% defect risk and 25% lower FE cost).")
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
        scene.title("sequenced_assembly", "Automated Suit Fabrication via Sequenced Assembly");
        scene.configureBasePlate(0, 0, 7);
        scene.world().showSection(util.select().layer(0), Direction.UP);
        scene.idle(5);

        BlockPos beltStart = util.grid().at(0, 1, 2);
        BlockPos beltEnd = util.grid().at(5, 1, 2);
        BlockPos deployer1 = util.grid().at(1, 3, 2);
        BlockPos deployer2 = util.grid().at(2, 3, 2);
        BlockPos deployer3 = util.grid().at(3, 3, 2);
        BlockPos pressPos = util.grid().at(4, 3, 2);
        BlockPos funnelPos = util.grid().at(5, 2, 2);
        BlockPos motorPos = util.grid().at(3, 1, 4);

        for (int x = 0; x <= 5; x++) {
            scene.world().modifyBlockEntity(util.grid().at(x, 1, 2), BeltBlockEntity.class, be -> be.setController(beltStart));
        }

        scene.world().showSection(util.select().fromTo(beltStart, beltEnd), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(util.grid().at(6, 1, 2), util.grid().at(6, 2, 2)), Direction.WEST);
        scene.world().showSection(
                util.select().fromTo(util.grid().at(1, 1, 3), util.grid().at(4, 3, 3)).add(util.select().position(motorPos)),
                Direction.NORTH
        );
        scene.idle(8);
        scene.world().showSection(util.select().fromTo(deployer1, pressPos).add(util.select().position(funnelPos)), Direction.DOWN);

        scene.world().setKineticSpeed(util.select().position(motorPos), -32.0F);
        scene.world().setKineticSpeed(util.select().fromTo(beltStart, beltEnd), -32.0F);
        scene.world().setKineticSpeed(util.select().position(util.grid().at(3, 1, 3)), -32.0F);
        scene.world().setKineticSpeed(util.select().position(util.grid().at(3, 2, 3)), 32.0F);
        scene.world().setKineticSpeed(util.select().position(util.grid().at(3, 3, 3)), -32.0F);
        scene.world().setKineticSpeed(util.select().position(deployer3), -32.0F);
        scene.world().setKineticSpeed(util.select().position(util.grid().at(2, 3, 3)), 32.0F);
        scene.world().setKineticSpeed(util.select().position(deployer2), 32.0F);
        scene.world().setKineticSpeed(util.select().position(util.grid().at(1, 3, 3)), -32.0F);
        scene.world().setKineticSpeed(util.select().position(deployer1), -32.0F);
        scene.world().setKineticSpeed(util.select().position(util.grid().at(4, 3, 3)), 32.0F);
        scene.world().setKineticSpeed(util.select().position(pressPos), 32.0F);
        scene.idle(12);

        scene.overlay().showText(70)
                .text("Suit upgrades can also be automated hands-free via Sequenced Assembly using Stark Deployers and a Stark Press.")
                .pointAt(util.vector().topOf(deployer1))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(40);

        var beltItem = scene.world().createItemOnBelt(
                beltStart,
                Direction.WEST,
                ModItems.MARK_II_CHESTPLATE.get().getDefaultInstance()
        );
        scene.idle(24);

        // Step 1: Advanced Armor Plating
        scene.world().stallBeltItem(beltItem, true);
        scene.overlay().showControls(util.vector().centerOf(deployer1), Pointing.UP, 30)
                .withItem(ModItems.ADVANCED_ARMOR_PLATING.get().getDefaultInstance());
        scene.world().moveDeployer(deployer1, 1.0F, 16);
        scene.idle(18);
        scene.world().moveDeployer(deployer1, -1.0F, 12);
        scene.world().stallBeltItem(beltItem, false);
        scene.idle(16);

        // Step 2: Arc Reactor
        scene.world().stallBeltItem(beltItem, true);
        scene.overlay().showControls(util.vector().centerOf(deployer2), Pointing.UP, 30)
                .withItem(ModItems.ARC_REACTOR.get().getDefaultInstance());
        scene.world().moveDeployer(deployer2, 1.0F, 16);
        scene.idle(18);
        scene.world().moveDeployer(deployer2, -1.0F, 12);
        scene.world().stallBeltItem(beltItem, false);
        scene.idle(16);

        // Step 3: Repulsor Component
        scene.world().stallBeltItem(beltItem, true);
        scene.overlay().showControls(util.vector().centerOf(deployer3), Pointing.UP, 30)
                .withItem(ModItems.REPULSOR_COMPONENT.get().getDefaultInstance());
        scene.world().moveDeployer(deployer3, 1.0F, 16);
        scene.idle(18);
        scene.world().moveDeployer(deployer3, -1.0F, 12);
        scene.overlay().showText(70)
                .colored(PonderPalette.BLUE)
                .text("Deploy Advanced Plating, an Arc Reactor, and a Repulsor Component in exact sequence along the Belt.")
                .pointAt(util.vector().topOf(deployer3))
                .placeNearTarget()
                .attachKeyFrame();
        scene.world().stallBeltItem(beltItem, false);
        scene.idle(24);

        // Step 4: Pressing & Funnel Output
        scene.world().stallBeltItem(beltItem, true);
        scene.world().modifyBlockEntity(pressPos, MechanicalPressBlockEntity.class,
                be -> be.getPressingBehaviour().start(PressingBehaviour.Mode.BELT));
        scene.idle(16);
        scene.world().changeBeltItemTo(beltItem, new ItemStack(ModItems.POWERED_CHESTPLATE.get()));
        scene.effects().indicateSuccess(util.grid().at(4, 1, 2));
        scene.world().stallBeltItem(beltItem, false);
        scene.idle(24);
        scene.world().flapFunnel(funnelPos, false);

        scene.overlay().showText(70)
                .colored(PonderPalette.GREEN)
                .text("A Press pass completes the upgrade before storing it cleanly. Check JEI (press R or U) for all 48 sequences.")
                .pointAt(util.vector().topOf(funnelPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(80);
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
        scene.title("robotic_gantry", "Hands-Free Mechanical Arm & Shaft-Driven Assembly");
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
        BlockPos boardBottom = util.grid().at(5, 1, 2);
        BlockPos boardTop = util.grid().at(5, 2, 2);

        scene.world().showSection(util.select().fromTo(depotCore, motorShaftPos).add(util.select().fromTo(linkPos, boardTop)), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(deployerPos, motorDeployerPos), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(armPos), -32.0F);
        scene.world().setKineticSpeed(util.select().position(util.grid().at(2, 1, 3)), -32.0F);
        scene.world().setKineticSpeed(util.select().fromTo(util.grid().at(2, 1, 4), util.grid().at(2, 2, 4)), 32.0F);
        scene.world().setKineticSpeed(util.select().fromTo(shaftPos, motorShaftPos), 48.0F);
        scene.world().setKineticSpeed(util.select().fromTo(deployerPos, motorDeployerPos), 32.0F);
        scene.world().createItemOnBeltLike(depotCore, Direction.UP, ModItems.ARC_REACTOR.get().getDefaultInstance());
        scene.world().createItemOnBeltLike(depotBp, Direction.UP, ModItems.BLUEPRINT_MARK_III.get().getDefaultInstance());
        scene.idle(10);

        scene.world().instructArm(armPos, ArmBlockEntity.Phase.MOVE_TO_INPUT, ItemStack.EMPTY, 0);
        scene.idle(16);
        scene.world().instructArm(armPos, ArmBlockEntity.Phase.MOVE_TO_OUTPUT, ModItems.ARC_REACTOR.get().getDefaultInstance(), 0);
        scene.idle(16);
        scene.world().modifyBlockEntity(stationPos, SuitAssemblyStationBlockEntity.class, be -> {
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BASE, ModItems.MARK_II_CHESTPLATE.get().getDefaultInstance());
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_CORE, ModItems.ARC_REACTOR.get().getDefaultInstance());
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_PLATING, ModItems.ADVANCED_ARMOR_PLATING.get().getDefaultInstance());
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_TECH, ModItems.REPULSOR_COMPONENT.get().getDefaultInstance());
            be.getInventory().setStackInSlot(SuitAssemblyStationBlockEntity.SLOT_BLUEPRINT, ModItems.BLUEPRINT_MARK_III.get().getDefaultInstance());
        });
        scene.overlay().showText(75)
                .text("Mechanical Arms & Stark Mechanical Arms target Suit Assembly, Arc Reactor, and Charging Stations to feed parts and extract outputs.")
                .pointAt(util.vector().topOf(armPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Couple a spinning Create Shaft into the rear or bottom face for direct RPM-to-FE power, and click overhead with a Stark Deployer to trigger builds.")
                .pointAt(util.vector().topOf(shaftPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.world().moveDeployer(deployerPos, 1.0F, 16);
        scene.idle(20);
        scene.world().moveDeployer(deployerPos, -1.0F, 12);
        scene.idle(50);

        scene.world().flashDisplayLink(linkPos);
        scene.world().setDisplayBoardText(boardTop, 0, Component.literal("Mark III (Calibrated)"));
        scene.world().setDisplayBoardText(boardBottom, 0, Component.literal("FE 180k / 250k"));
        scene.effects().indicateSuccess(boardTop);
        scene.overlay().showText(75)
                .colored(PonderPalette.GREEN)
                .text("Attach Display Links to broadcast docked tier, calibration status, RPM, coolant, and FE live onto Create Display Boards.")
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
        BlockPos chargerPos = util.grid().at(5, 1, 2);

        scene.world().showSection(
                util.select().fromTo(tankPos, chargerPos).add(util.select().fromTo(util.grid().at(1, 2, 2), util.grid().at(2, 1, 4))),
                Direction.DOWN
        );
        scene.world().setKineticSpeed(util.select().fromTo(pumpPos, util.grid().at(2, 1, 4)), 32.0F);
        scene.world().modifyBlockEntity(chargerPos, ChargingStationBlockEntity.class, be ->
                populateFullSuit(be,
                        ModItems.ADVANCED_HELMET.get(),
                        ModItems.ADVANCED_CHESTPLATE.get(),
                        ModItems.ADVANCED_LEGGINGS.get(),
                        ModItems.ADVANCED_BOOTS.get(),
                        SuitColorPreset.CLASSIC));
        scene.idle(12);

        scene.world().propagatePipeChange(pumpPos);
        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Pump Water through Gold-Titanium Encased Pipes and a Stark Pump (or Water Bucket) into the 4,000 mB coolant reservoirs.")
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
                .text("Active cooling doubles Arc Reactor synthesis speed (2x at 5 mB/t) and boosts Charging Station throughput by +50% (2 mB/t).")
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
        scene.title("stark_processing", "Stark Ore Crushing, Alloy Mixing & Pressing");
        scene.configureBasePlate(0, 0, 8);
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
        scene.world().setKineticSpeed(util.select().fromTo(pressPos, util.grid().at(7, 3, 3)), 32.0F);
        scene.idle(12);

        scene.world().createItemOnBeltLike(crushDepot, Direction.UP, ModItems.RAW_TITANIUM.get().getDefaultInstance());
        scene.overlay().showText(75)
                .text("Stark Crushing Wheels & Millstones run at 25% lower Stress Impact and extract Titanium, Cobalt, Tungsten, Lithium & Crystals from stone.")
                .pointAt(util.vector().topOf(controllerPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.world().modifyBlockEntity(mixerPos, MechanicalMixerBlockEntity.class, MechanicalMixerBlockEntity::startProcessingBasin);
        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Stark Mixers synthesize renewable Gold-Titanium Alloys, Silicon Wafers, Amethyst Shards, and Lithium in heated Basins.")
                .pointAt(util.vector().topOf(basinPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.world().createItemOnBeltLike(pressDepot, Direction.UP, new ItemStack(Items.IRON_INGOT));
        scene.world().modifyBlockEntity(pressPos, MechanicalPressBlockEntity.class,
                be -> be.getPressingBehaviour().start(PressingBehaviour.Mode.WORLD));
        scene.idle(18);
        scene.world().createItemOnBeltLike(pressDepot, Direction.UP, ModItems.ARMOR_PLATING.get().getDefaultInstance());
        scene.effects().indicateSuccess(pressDepot);
        scene.overlay().showText(75)
                .colored(PonderPalette.GREEN)
                .text("Stark Presses stamp heavy armor plates with identical Create recipe compatibility and reduced SU load.")
                .pointAt(util.vector().topOf(pressPos))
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
        BlockPos logPos = util.grid().at(5, 1, 2);
        BlockPos casingPos = util.grid().at(6, 1, 2);

        scene.world().showSection(util.select().fromTo(util.grid().at(0, 1, 2), util.grid().at(6, 2, 4)), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().fromTo(util.grid().at(0, 1, 2), drillPos), 48.0F);
        scene.world().setKineticSpeed(util.select().fromTo(sawPos, util.grid().at(4, 1, 4)), 48.0F);
        scene.world().setKineticSpeed(util.select().position(util.grid().at(6, 2, 2)), -48.0F);
        scene.idle(12);

        scene.overlay().showText(75)
                .text("Stark Mechanical Drills break ores and stone along Contraptions or stationary rigs with 25% lower Stress Impact.")
                .pointAt(util.vector().topOf(drillPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.overlay().showText(75)
                .colored(PonderPalette.BLUE)
                .text("Stark Mechanical Saws harvest trees & process timber cleanly; ItemHandler capability is exposed on sides/top for automation.")
                .pointAt(util.vector().topOf(logPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);

        scene.overlay().showControls(util.vector().topOf(casingPos), Pointing.DOWN, 45)
                .withItem(ModItems.TITANIUM_ALLOY_INGOT.get().getDefaultInstance());
        scene.overlay().showText(75)
                .colored(PonderPalette.GREEN)
                .text("Apply Gold-Titanium Casings to shafts, cogwheels, and fluid pipes for blast-resistant workshop relays.")
                .pointAt(util.vector().topOf(casingPos))
                .placeNearTarget()
                .attachKeyFrame();
        scene.idle(85);
    }
}
