package com.stark.ironman.registry;

import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ArcReactorStationBlockEntity;
import com.stark.ironman.block.entity.ArmorStationBlockEntity;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.block.entity.EnergyStorageBlockEntity;
import com.stark.ironman.block.entity.HoloTableBlockEntity;
import com.stark.ironman.block.entity.SuitAssemblyStationBlockEntity;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity;
import com.stark.ironman.compat.create.CreateCompat;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers block entity types for Iron Man infrastructure blocks.
 */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, IronManMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChargingStationBlockEntity>> CHARGING_STATION =
            BLOCK_ENTITIES.register(
                    "charging_station",
                    () -> BlockEntityType.Builder.of(
                            IronManMod.isCreateLoaded()
                                    ? CreateCompat::createChargingStation
                                    : ChargingStationBlockEntity::new,
                            ModBlocks.CHARGING_STATION.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArmorStationBlockEntity>> ARMOR_STATION =
            BLOCK_ENTITIES.register(
                    "armor_station",
                    () -> BlockEntityType.Builder.of(
                            IronManMod.isCreateLoaded()
                                    ? CreateCompat::createArmorStation
                                    : ArmorStationBlockEntity::new,
                            ModBlocks.ARMOR_STATION.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcReactorStationBlockEntity>> ARC_REACTOR_STATION =
            BLOCK_ENTITIES.register(
                    "arc_reactor_station",
                    () -> BlockEntityType.Builder.of(
                            IronManMod.isCreateLoaded()
                                    ? CreateCompat::createArcReactorStation
                                    : ArcReactorStationBlockEntity::new,
                            ModBlocks.ARC_REACTOR_STATION.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EnergyStorageBlockEntity>> ENERGY_STORAGE_BLOCK =
            BLOCK_ENTITIES.register(
                    "energy_storage_block",
                    () -> BlockEntityType.Builder.of(
                            IronManMod.isCreateLoaded()
                                    ? CreateCompat::createEnergyStorage
                                    : EnergyStorageBlockEntity::new,
                            ModBlocks.ENERGY_STORAGE_BLOCK.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SuitAssemblyStationBlockEntity>> SUIT_ASSEMBLY_STATION =
            BLOCK_ENTITIES.register(
                    "suit_assembly_station",
                    () -> BlockEntityType.Builder.of(
                            IronManMod.isCreateLoaded()
                                    ? CreateCompat::createSuitAssemblyStation
                                    : SuitAssemblyStationBlockEntity::new,
                            ModBlocks.SUIT_ASSEMBLY_STATION.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HoloTableBlockEntity>> HOLO_TABLE =
            BLOCK_ENTITIES.register(
                    "holo_table",
                    () -> BlockEntityType.Builder.of(
                            IronManMod.isCreateLoaded()
                                    ? CreateCompat::createHoloTable
                                    : HoloTableBlockEntity::new,
                            ModBlocks.HOLO_TABLE.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SuitGantryPlatformBlockEntity>> SUIT_GANTRY_PLATFORM =
            BLOCK_ENTITIES.register(
                    "suit_gantry_platform",
                    () -> BlockEntityType.Builder.of(
                            IronManMod.isCreateLoaded()
                                    ? CreateCompat::createSuitGantryPlatform
                                    : SuitGantryPlatformBlockEntity::new,
                            ModBlocks.SUIT_GANTRY_PLATFORM.get()
                    ).build(null)
            );

    private ModBlockEntities() {
    }
}
