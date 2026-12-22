package com.stark.ironman.registry;

import com.stark.ironman.IronManMod;
import com.stark.ironman.block.ArcReactorStationBlock;
import com.stark.ironman.block.ArmorStationBlock;
import com.stark.ironman.block.ChargingStationBlock;
import com.stark.ironman.block.EnergyStorageBlock;
import com.stark.ironman.block.HoloTableBlock;
import com.stark.ironman.block.SuitAssemblyStationBlock;
import com.stark.ironman.block.SuitGantryPlatformBlock;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers all blocks introduced by the Iron Man mod.
 */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(IronManMod.MODID);

    public static final DeferredBlock<Block> TITANIUM_ORE = BLOCKS.register(
            "titanium_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(1, 3),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .requiresCorrectToolForDrops()
                            .strength(3.5F, 4.0F)
                            .sound(SoundType.STONE)
            )
    );

    public static final DeferredBlock<Block> DEEPSLATE_TITANIUM_ORE = BLOCKS.register(
            "deepslate_titanium_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(1, 3),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DEEPSLATE)
                            .requiresCorrectToolForDrops()
                            .strength(4.8F, 4.5F)
                            .sound(SoundType.DEEPSLATE)
            )
    );

    public static final DeferredBlock<Block> TITANIUM_BLOCK = BLOCKS.registerSimpleBlock(
            "titanium_block",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(5.5F, 8.0F)
                    .sound(SoundType.METAL)
    );

    public static final DeferredBlock<Block> RAW_TITANIUM_BLOCK = BLOCKS.registerSimpleBlock(
            "raw_titanium_block",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.RAW_IRON)
                    .requiresCorrectToolForDrops()
                    .strength(4.5F, 6.0F)
                    .sound(SoundType.STONE)
    );

    public static final DeferredBlock<Block> TITANIUM_ALLOY_BLOCK = BLOCKS.registerSimpleBlock(
            "titanium_alloy_block",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .requiresCorrectToolForDrops()
                    .strength(6.0F, 9.0F)
                    .sound(SoundType.METAL)
    );

    public static final DeferredBlock<Block> GOLD_TITANIUM_CASING = BLOCKS.registerSimpleBlock(
            "gold_titanium_casing",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 8.0F)
                    .sound(SoundType.METAL)
    );

    public static final DeferredBlock<Block> ENERGY_CRYSTAL_ORE = BLOCKS.register(
            "energy_crystal_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(2, 5),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .requiresCorrectToolForDrops()
                            .strength(3.8F, 4.5F)
                            .lightLevel(state -> 5)
                            .sound(SoundType.STONE)
            )
    );

    public static final DeferredBlock<Block> DEEPSLATE_ENERGY_CRYSTAL_ORE = BLOCKS.register(
            "deepslate_energy_crystal_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(2, 5),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DEEPSLATE)
                            .requiresCorrectToolForDrops()
                            .strength(5.0F, 5.0F)
                            .lightLevel(state -> 5)
                            .sound(SoundType.DEEPSLATE)
            )
    );

    public static final DeferredBlock<Block> ENERGY_CRYSTAL_BLOCK = BLOCKS.registerSimpleBlock(
            "energy_crystal_block",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .requiresCorrectToolForDrops()
                    .strength(4.0F, 6.0F)
                    .lightLevel(state -> 11)
                    .sound(SoundType.AMETHYST)
    );

    public static final DeferredBlock<ChargingStationBlock> CHARGING_STATION = BLOCKS.register(
            "charging_station",
            () -> new ChargingStationBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .requiresCorrectToolForDrops()
                            .strength(4.5F, 8.0F)
                            .noOcclusion()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(ChargingStationBlock.CHARGING) ? 10 : 3)
            )
    );

    public static final DeferredBlock<ArmorStationBlock> ARMOR_STATION = BLOCKS.register(
            "armor_station",
            () -> new ArmorStationBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .requiresCorrectToolForDrops()
                            .strength(4.0F, 6.0F)
                            .noOcclusion()
                            .sound(SoundType.METAL)
            )
    );

    public static final DeferredBlock<ArcReactorStationBlock> ARC_REACTOR_STATION = BLOCKS.register(
            "arc_reactor_station",
            () -> new ArcReactorStationBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .requiresCorrectToolForDrops()
                            .strength(4.5F, 7.0F)
                            .noOcclusion()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(ArcReactorStationBlock.ACTIVE) ? 11 : 4)
            )
    );

    public static final DeferredBlock<EnergyStorageBlock> ENERGY_STORAGE_BLOCK = BLOCKS.register(
            "energy_storage_block",
            () -> new EnergyStorageBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .requiresCorrectToolForDrops()
                            .strength(5.0F, 8.0F)
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(EnergyStorageBlock.CHARGE_LEVEL) * 2)
            )
    );

    public static final DeferredBlock<Block> COBALT_ORE = BLOCKS.register(
            "cobalt_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(1, 3),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .requiresCorrectToolForDrops()
                            .strength(3.6F, 4.0F)
                            .sound(SoundType.STONE)
            )
    );

    public static final DeferredBlock<Block> DEEPSLATE_COBALT_ORE = BLOCKS.register(
            "deepslate_cobalt_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(1, 3),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DEEPSLATE)
                            .requiresCorrectToolForDrops()
                            .strength(4.8F, 4.5F)
                            .sound(SoundType.DEEPSLATE)
            )
    );

    public static final DeferredBlock<Block> LITHIUM_ORE = BLOCKS.register(
            "lithium_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(1, 3),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.QUARTZ)
                            .requiresCorrectToolForDrops()
                            .strength(3.0F, 3.5F)
                            .lightLevel(state -> 2)
                            .sound(SoundType.CALCITE)
            )
    );

    public static final DeferredBlock<Block> DEEPSLATE_LITHIUM_ORE = BLOCKS.register(
            "deepslate_lithium_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(1, 3),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DEEPSLATE)
                            .requiresCorrectToolForDrops()
                            .strength(4.2F, 4.0F)
                            .lightLevel(state -> 2)
                            .sound(SoundType.DEEPSLATE)
            )
    );

    public static final DeferredBlock<Block> TUNGSTEN_ORE = BLOCKS.register(
            "tungsten_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(2, 5),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .requiresCorrectToolForDrops()
                            .strength(5.0F, 6.0F)
                            .sound(SoundType.STONE)
            )
    );

    public static final DeferredBlock<Block> DEEPSLATE_TUNGSTEN_ORE = BLOCKS.register(
            "deepslate_tungsten_ore",
            () -> new DropExperienceBlock(
                    UniformInt.of(2, 5),
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DEEPSLATE)
                            .requiresCorrectToolForDrops()
                            .strength(6.5F, 6.5F)
                            .sound(SoundType.DEEPSLATE)
            )
    );

    public static final DeferredBlock<Block> TUNGSTEN_BLOCK = BLOCKS.registerSimpleBlock(
            "tungsten_block",
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .requiresCorrectToolForDrops()
                    .strength(7.5F, 12.0F)
                    .sound(SoundType.NETHERITE_BLOCK)
    );

    public static final DeferredBlock<SuitAssemblyStationBlock> SUIT_ASSEMBLY_STATION = BLOCKS.register(
            "suit_assembly_station",
            () -> new SuitAssemblyStationBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .requiresCorrectToolForDrops()
                            .strength(4.5F, 8.0F)
                            .noOcclusion()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(SuitAssemblyStationBlock.ACTIVE) ? 9 : 3)
            )
    );

    public static final DeferredBlock<HoloTableBlock> HOLO_TABLE = BLOCKS.register(
            "holo_table",
            () -> new HoloTableBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .requiresCorrectToolForDrops()
                            .strength(3.8F, 6.0F)
                            .noOcclusion()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> 9)
            )
    );

    public static final DeferredBlock<SuitGantryPlatformBlock> SUIT_GANTRY_PLATFORM = BLOCKS.register(
            "suit_gantry_platform",
            () -> new SuitGantryPlatformBlock(
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .requiresCorrectToolForDrops()
                            .strength(4.5F, 6.0F)
                            .noOcclusion()
                            .sound(SoundType.METAL)
                            .lightLevel(state -> state.getValue(SuitGantryPlatformBlock.ACTIVE) ? 6 : 0)
            )
    );

    private ModBlocks() {
    }
}
