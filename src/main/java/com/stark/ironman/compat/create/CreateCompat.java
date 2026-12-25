package com.stark.ironman.compat.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.api.stress.BlockStressValues;
import com.stark.ironman.registry.ModBlocks;
import com.simibubi.create.content.decoration.encasing.EncasingRegistry;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlockEntity;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlockEntity;
import com.simibubi.create.content.kinetics.drill.DrillBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
import com.stark.ironman.block.entity.ArmorStationBlockEntity;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.block.entity.EnergyStorageBlockEntity;
import com.stark.ironman.block.entity.HoloTableBlockEntity;
import com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.registry.ModCreativeTabs;
import com.stark.ironman.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Optional Create 6.0.x integration entrypoint. This class is ONLY classloaded when Create is installed.
 */
public final class CreateCompat {
    public static final DeferredRegister.Blocks CREATE_BLOCKS = DeferredRegister.createBlocks(IronManMod.MODID);
    public static final DeferredRegister.Items CREATE_ITEMS = DeferredRegister.createItems(IronManMod.MODID);
    public static final DeferredRegister<BlockEntityType<?>> CREATE_BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, IronManMod.MODID);

    public static final DeferredBlock<KineticDynamoBlock> KINETIC_DYNAMO = CREATE_BLOCKS.register(
            "kinetic_dynamo",
            () -> new KineticDynamoBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .requiresCorrectToolForDrops()
                            .strength(4.0F, 6.0F)
                            .sound(SoundType.METAL)
                            .noOcclusion()
            )
    );

    public static final DeferredItem<BlockItem> KINETIC_DYNAMO_ITEM = CREATE_ITEMS.register(
            "kinetic_dynamo",
            () -> new BlockItem(KINETIC_DYNAMO.get(), new Item.Properties())
    );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KineticDynamoBlockEntity>> KINETIC_DYNAMO_BE =
            CREATE_BLOCK_ENTITIES.register(
                    "kinetic_dynamo",
                    () -> BlockEntityType.Builder.of(KineticDynamoBlockEntity::new, KINETIC_DYNAMO.get()).build(null)
            );

    public static final DeferredBlock<GoldTitaniumEncasedBlocks.Shaft> GOLD_TITANIUM_ENCASED_SHAFT = CREATE_BLOCKS.register(
            "gold_titanium_encased_shaft",
            () -> new GoldTitaniumEncasedBlocks.Shaft(casingProps())
    );
    public static final DeferredBlock<GoldTitaniumEncasedBlocks.Cogwheel> GOLD_TITANIUM_ENCASED_COGWHEEL = CREATE_BLOCKS.register(
            "gold_titanium_encased_cogwheel",
            () -> new GoldTitaniumEncasedBlocks.Cogwheel(casingProps(), false)
    );
    public static final DeferredBlock<GoldTitaniumEncasedBlocks.Cogwheel> GOLD_TITANIUM_ENCASED_LARGE_COGWHEEL = CREATE_BLOCKS.register(
            "gold_titanium_encased_large_cogwheel",
            () -> new GoldTitaniumEncasedBlocks.Cogwheel(casingProps(), true)
    );
    public static final DeferredBlock<GoldTitaniumEncasedBlocks.Pipe> GOLD_TITANIUM_ENCASED_PIPE = CREATE_BLOCKS.register(
            "gold_titanium_encased_pipe",
            () -> new GoldTitaniumEncasedBlocks.Pipe(casingProps())
    );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KineticBlockEntity>> GOLD_TITANIUM_ENCASED_SHAFT_BE =
            CREATE_BLOCK_ENTITIES.register(
                    "gold_titanium_encased_shaft",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new KineticBlockEntity(CreateCompat.GOLD_TITANIUM_ENCASED_SHAFT_BE.get(), pos, state),
                            GOLD_TITANIUM_ENCASED_SHAFT.get()
                    ).build(null)
            );
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SimpleKineticBlockEntity>> GOLD_TITANIUM_ENCASED_COGWHEEL_BE =
            CREATE_BLOCK_ENTITIES.register(
                    "gold_titanium_encased_cogwheel",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new SimpleKineticBlockEntity(CreateCompat.GOLD_TITANIUM_ENCASED_COGWHEEL_BE.get(), pos, state),
                            GOLD_TITANIUM_ENCASED_COGWHEEL.get()
                    ).build(null)
            );
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SimpleKineticBlockEntity>> GOLD_TITANIUM_ENCASED_LARGE_COGWHEEL_BE =
            CREATE_BLOCK_ENTITIES.register(
                    "gold_titanium_encased_large_cogwheel",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new SimpleKineticBlockEntity(CreateCompat.GOLD_TITANIUM_ENCASED_LARGE_COGWHEEL_BE.get(), pos, state),
                            GOLD_TITANIUM_ENCASED_LARGE_COGWHEEL.get()
                    ).build(null)
            );
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluidPipeBlockEntity>> GOLD_TITANIUM_ENCASED_PIPE_BE =
            CREATE_BLOCK_ENTITIES.register(
                    "gold_titanium_encased_pipe",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new FluidPipeBlockEntity(CreateCompat.GOLD_TITANIUM_ENCASED_PIPE_BE.get(), pos, state),
                            GOLD_TITANIUM_ENCASED_PIPE.get()
                    ).build(null)
            );

    private static BlockBehaviour.Properties casingProps() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.GOLD)
                .requiresCorrectToolForDrops()
                .strength(5.0F, 8.0F)
                .sound(SoundType.METAL)
                .noOcclusion();
    }

    // Stark-themed Create machines (full Create recipe compatibility, ~25% lower SU draw)
    public static final DeferredBlock<StarkCreateMachines.StarkPressBlock> STARK_PRESS =
            CREATE_BLOCKS.register("stark_press", () -> new StarkCreateMachines.StarkPressBlock(machineProps().noOcclusion()));
    public static final DeferredItem<BlockItem> STARK_PRESS_ITEM =
            CREATE_ITEMS.register("stark_press", () -> new BlockItem(STARK_PRESS.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MechanicalPressBlockEntity>> STARK_PRESS_BE =
            CREATE_BLOCK_ENTITIES.register("stark_press",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new MechanicalPressBlockEntity(CreateCompat.STARK_PRESS_BE.get(), pos, state),
                            STARK_PRESS.get()).build(null));

    public static final DeferredBlock<StarkCreateMachines.StarkMixerBlock> STARK_MIXER =
            CREATE_BLOCKS.register("stark_mixer", () -> new StarkCreateMachines.StarkMixerBlock(machineProps().noOcclusion()));
    public static final DeferredItem<BlockItem> STARK_MIXER_ITEM =
            CREATE_ITEMS.register("stark_mixer", () -> new BlockItem(STARK_MIXER.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MechanicalMixerBlockEntity>> STARK_MIXER_BE =
            CREATE_BLOCK_ENTITIES.register("stark_mixer",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new MechanicalMixerBlockEntity(CreateCompat.STARK_MIXER_BE.get(), pos, state),
                            STARK_MIXER.get()).build(null));

    public static final DeferredBlock<StarkCreateMachines.StarkDeployerBlock> STARK_DEPLOYER =
            CREATE_BLOCKS.register("stark_deployer", () -> new StarkCreateMachines.StarkDeployerBlock(machineProps().noOcclusion()));
    public static final DeferredItem<BlockItem> STARK_DEPLOYER_ITEM =
            CREATE_ITEMS.register("stark_deployer", () -> new BlockItem(STARK_DEPLOYER.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StarkCreateMachines.StarkDeployerBlockEntity>> STARK_DEPLOYER_BE =
            CREATE_BLOCK_ENTITIES.register("stark_deployer",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new StarkCreateMachines.StarkDeployerBlockEntity(CreateCompat.STARK_DEPLOYER_BE.get(), pos, state),
                            STARK_DEPLOYER.get()).build(null));

    public static final DeferredBlock<StarkCreateMachines.StarkArmBlock> STARK_ARM =
            CREATE_BLOCKS.register("stark_mechanical_arm", () -> new StarkCreateMachines.StarkArmBlock(machineProps().noOcclusion()));
    public static final DeferredItem<BlockItem> STARK_ARM_ITEM =
            CREATE_ITEMS.register("stark_mechanical_arm", () -> new BlockItem(STARK_ARM.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArmBlockEntity>> STARK_ARM_BE =
            CREATE_BLOCK_ENTITIES.register("stark_mechanical_arm",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new ArmBlockEntity(CreateCompat.STARK_ARM_BE.get(), pos, state),
                            STARK_ARM.get()).build(null));

    public static final DeferredBlock<StarkCreateMachines.StarkSawBlock> STARK_SAW =
            CREATE_BLOCKS.register("stark_saw", () -> new StarkCreateMachines.StarkSawBlock(machineProps().noOcclusion()));
    public static final DeferredItem<BlockItem> STARK_SAW_ITEM =
            CREATE_ITEMS.register("stark_saw", () -> new BlockItem(STARK_SAW.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SawBlockEntity>> STARK_SAW_BE =
            CREATE_BLOCK_ENTITIES.register("stark_saw",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new SawBlockEntity(CreateCompat.STARK_SAW_BE.get(), pos, state),
                            STARK_SAW.get()).build(null));

    public static final DeferredBlock<StarkCreateMachines.StarkDrillBlock> STARK_DRILL =
            CREATE_BLOCKS.register("stark_drill", () -> new StarkCreateMachines.StarkDrillBlock(machineProps().noOcclusion()));
    public static final DeferredItem<BlockItem> STARK_DRILL_ITEM =
            CREATE_ITEMS.register("stark_drill", () -> new BlockItem(STARK_DRILL.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DrillBlockEntity>> STARK_DRILL_BE =
            CREATE_BLOCK_ENTITIES.register("stark_drill",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new DrillBlockEntity(CreateCompat.STARK_DRILL_BE.get(), pos, state),
                            STARK_DRILL.get()).build(null));

    public static final DeferredBlock<StarkCreateMachines.StarkMillstoneBlock> STARK_MILLSTONE =
            CREATE_BLOCKS.register("stark_millstone", () -> new StarkCreateMachines.StarkMillstoneBlock(machineProps().noOcclusion()));
    public static final DeferredItem<BlockItem> STARK_MILLSTONE_ITEM =
            CREATE_ITEMS.register("stark_millstone", () -> new BlockItem(STARK_MILLSTONE.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MillstoneBlockEntity>> STARK_MILLSTONE_BE =
            CREATE_BLOCK_ENTITIES.register("stark_millstone",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new MillstoneBlockEntity(CreateCompat.STARK_MILLSTONE_BE.get(), pos, state),
                            STARK_MILLSTONE.get()).build(null));

    public static final DeferredBlock<StarkCreateMachines.StarkPumpBlock> STARK_PUMP =
            CREATE_BLOCKS.register("stark_pump", () -> new StarkCreateMachines.StarkPumpBlock(machineProps().noOcclusion()));
    public static final DeferredItem<BlockItem> STARK_PUMP_ITEM =
            CREATE_ITEMS.register("stark_pump", () -> new BlockItem(STARK_PUMP.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PumpBlockEntity>> STARK_PUMP_BE =
            CREATE_BLOCK_ENTITIES.register("stark_pump",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new PumpBlockEntity(CreateCompat.STARK_PUMP_BE.get(), pos, state),
                            STARK_PUMP.get()).build(null));

    public static final DeferredBlock<StarkCreateMachines.StarkCrushingWheelBlock> STARK_CRUSHING_WHEEL =
            CREATE_BLOCKS.register("stark_crushing_wheel", () -> new StarkCreateMachines.StarkCrushingWheelBlock(machineProps().noOcclusion()));
    public static final DeferredItem<BlockItem> STARK_CRUSHING_WHEEL_ITEM =
            CREATE_ITEMS.register("stark_crushing_wheel", () -> new BlockItem(STARK_CRUSHING_WHEEL.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrushingWheelBlockEntity>> STARK_CRUSHING_WHEEL_BE =
            CREATE_BLOCK_ENTITIES.register("stark_crushing_wheel",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new CrushingWheelBlockEntity(CreateCompat.STARK_CRUSHING_WHEEL_BE.get(), pos, state),
                            STARK_CRUSHING_WHEEL.get()).build(null));

    public static final DeferredBlock<StarkCreateMachines.StarkCrushingWheelControllerBlock> STARK_CRUSHING_CONTROLLER =
            CREATE_BLOCKS.register("stark_crushing_wheel_controller",
                    () -> new StarkCreateMachines.StarkCrushingWheelControllerBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.NONE).noOcclusion().noLootTable().replaceable().strength(-1.0F, 3600000.0F)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CrushingWheelControllerBlockEntity>> STARK_CRUSHING_CONTROLLER_BE =
            CREATE_BLOCK_ENTITIES.register("stark_crushing_wheel_controller",
                    () -> BlockEntityType.Builder.of(
                            (pos, state) -> new CrushingWheelControllerBlockEntity(CreateCompat.STARK_CRUSHING_CONTROLLER_BE.get(), pos, state),
                            STARK_CRUSHING_CONTROLLER.get()).build(null));

    private static BlockBehaviour.Properties machineProps() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.GOLD)
                .requiresCorrectToolForDrops()
                .strength(4.5F, 7.0F)
                .sound(SoundType.METAL);
    }

    private CreateCompat() {
    }

    /**
     * Instantiates Tony's Wrench as a Create {@code WrenchItem} subclass when Create is loaded.
     */
    public static Item createTonysWrench(Item.Properties properties) {
        return new CreateTonysWrenchItem(properties);
    }

    public static ChargingStationBlockEntity createChargingStation(BlockPos pos, BlockState state) {
        return CreateGoggleWorkstations.createChargingStation(pos, state);
    }

    public static EnergyStorageBlockEntity createEnergyStorage(BlockPos pos, BlockState state) {
        return CreateGoggleWorkstations.createEnergyStorage(pos, state);
    }

    public static ArcReactorStationBlockEntity createArcReactorStation(BlockPos pos, BlockState state) {
        return CreateGoggleWorkstations.createArcReactorStation(pos, state);
    }

    public static SuitAssemblyStationBlockEntity createSuitAssemblyStation(BlockPos pos, BlockState state) {
        return CreateGoggleWorkstations.createSuitAssemblyStation(pos, state);
    }

    public static ArmorStationBlockEntity createArmorStation(BlockPos pos, BlockState state) {
        return CreateGoggleWorkstations.createArmorStation(pos, state);
    }

    public static HoloTableBlockEntity createHoloTable(BlockPos pos, BlockState state) {
        return CreateGoggleWorkstations.createHoloTable(pos, state);
    }

    public static com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity createSuitGantryPlatform(BlockPos pos, BlockState state) {
        return CreateGoggleWorkstations.createSuitGantryPlatform(pos, state);
    }

    public static void register(IEventBus modEventBus) {
        CREATE_BLOCKS.register(modEventBus);
        CREATE_ITEMS.register(modEventBus);
        CREATE_BLOCK_ENTITIES.register(modEventBus);
        CreateDisplaySources.register(modEventBus);
        CreateArmInteractionPoints.register(modEventBus);

        modEventBus.addListener(CreateCompat::onCommonSetup);
        modEventBus.addListener(CreateCompat::onRegisterCapabilities);
        modEventBus.addListener(CreateCompat::onBuildCreativeTab);
        NeoForge.EVENT_BUS.addListener(CreateCompat::onAttackEntity);
    }

    private static void onAttackEntity(AttackEntityEvent event) {
        Entity target = event.getTarget();
        if (!(target instanceof AbstractMinecart cart)) {
            return;
        }
        Player player = event.getEntity();
        if (player == null || player.level().isClientSide || player.isCreative()) {
            return;
        }
        if (player.getMainHandItem().is(ModItems.TONYS_WRENCH.get())) {
            cart.hurt(cart.damageSources().playerAttack(player), 100.0F);
        }
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            BlockStressValues.IMPACTS.register(KINETIC_DYNAMO.get(), IronManConfig::getKineticDynamoStressImpact);
            BlockStressValues.IMPACTS.register(STARK_PRESS.get(), () -> IronManConfig.getStarkMachineStressImpact(6.0D));
            BlockStressValues.IMPACTS.register(STARK_MIXER.get(), () -> IronManConfig.getStarkMachineStressImpact(3.0D));
            BlockStressValues.IMPACTS.register(STARK_DEPLOYER.get(), () -> IronManConfig.getStarkMachineStressImpact(3.0D));
            BlockStressValues.IMPACTS.register(STARK_ARM.get(), () -> IronManConfig.getStarkMachineStressImpact(1.5D));
            BlockStressValues.IMPACTS.register(STARK_SAW.get(), () -> IronManConfig.getStarkMachineStressImpact(3.0D));
            BlockStressValues.IMPACTS.register(STARK_DRILL.get(), () -> IronManConfig.getStarkMachineStressImpact(3.0D));
            BlockStressValues.IMPACTS.register(STARK_MILLSTONE.get(), () -> IronManConfig.getStarkMachineStressImpact(3.0D));
            BlockStressValues.IMPACTS.register(STARK_PUMP.get(), () -> IronManConfig.getStarkMachineStressImpact(3.0D));
            BlockStressValues.IMPACTS.register(STARK_CRUSHING_WHEEL.get(), () -> IronManConfig.getStarkMachineStressImpact(6.0D));
            EncasingRegistry.addVariant(AllBlocks.SHAFT.get(), GOLD_TITANIUM_ENCASED_SHAFT.get());
            EncasingRegistry.addVariant(AllBlocks.COGWHEEL.get(), GOLD_TITANIUM_ENCASED_COGWHEEL.get());
            EncasingRegistry.addVariant(AllBlocks.LARGE_COGWHEEL.get(), GOLD_TITANIUM_ENCASED_LARGE_COGWHEEL.get());
            EncasingRegistry.addVariant(AllBlocks.FLUID_PIPE.get(), GOLD_TITANIUM_ENCASED_PIPE.get());
            CreateDisplaySources.registerBlockAssociations();
            BlockMovementChecks.registerMovementAllowedCheck((state, world, checkPos) ->
                    (state.is(ModBlocks.CHARGING_STATION.get())
                            || state.is(ModBlocks.ENERGY_STORAGE_BLOCK.get())
                            || state.is(ModBlocks.ARC_REACTOR_STATION.get())
                            || state.is(ModBlocks.SUIT_ASSEMBLY_STATION.get())
                            || state.is(ModBlocks.ARMOR_STATION.get())
                            || state.is(ModBlocks.HOLO_TABLE.get())
                            || state.is(KINETIC_DYNAMO.get()))
                            ? BlockMovementChecks.CheckResult.SUCCESS
                            : BlockMovementChecks.CheckResult.PASS
            );
            GogglesItem.addIsWearingPredicate(player -> {
                var helmTier = com.stark.ironman.item.armor.IronManSuitHelper.getPieceTier(
                        player, net.minecraft.world.entity.EquipmentSlot.HEAD);
                return helmTier.isPresent()
                        && helmTier.get().hasEnhancedTargeting()
                        && !com.stark.ironman.item.armor.IronManArmorItem.isHelmetOpen(
                                player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD));
            });
        });
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                KINETIC_DYNAMO_BE.get(),
                (be, side) -> be.getEnergyStorage()
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                STARK_DEPLOYER_BE.get(),
                (be, side) -> be.getExposedItemHandler()
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                STARK_SAW_BE.get(),
                (be, side) -> side == net.minecraft.core.Direction.DOWN ? null : be.inventory
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                STARK_MILLSTONE_BE.get(),
                (be, side) -> be.capability
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                STARK_CRUSHING_CONTROLLER_BE.get(),
                (be, side) -> be.inventory
        );
    }

    private static void onBuildCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == ModCreativeTabs.IRONMAN_TAB.getKey()) {
            event.accept(KINETIC_DYNAMO_ITEM.get());
            event.accept(STARK_PRESS_ITEM.get());
            event.accept(STARK_MIXER_ITEM.get());
            event.accept(STARK_DEPLOYER_ITEM.get());
            event.accept(STARK_ARM_ITEM.get());
            event.accept(STARK_SAW_ITEM.get());
            event.accept(STARK_DRILL_ITEM.get());
            event.accept(STARK_MILLSTONE_ITEM.get());
            event.accept(STARK_PUMP_ITEM.get());
            event.accept(STARK_CRUSHING_WHEEL_ITEM.get());
        }
    }
}
