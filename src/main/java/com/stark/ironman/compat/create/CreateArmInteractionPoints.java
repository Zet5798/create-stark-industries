package com.stark.ironman.compat.create;

import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Registers custom Create {@link ArmInteractionPointType} targets so Mechanical Arms and
 * Stark Mechanical Arms can insert components and extract finished items from Stark workstations.
 */
public final class CreateArmInteractionPoints {
    public static final DeferredRegister<ArmInteractionPointType> ARM_POINT_TYPES =
            DeferredRegister.create(CreateRegistries.ARM_INTERACTION_POINT_TYPE, IronManMod.MODID);

    public static final DeferredHolder<ArmInteractionPointType, ArmInteractionPointType> SUIT_ASSEMBLY =
            ARM_POINT_TYPES.register("suit_assembly_station",
                    () -> new StarkStationArmPointType(ModBlocks.SUIT_ASSEMBLY_STATION::get, 0.92D));
    public static final DeferredHolder<ArmInteractionPointType, ArmInteractionPointType> ARC_REACTOR =
            ARM_POINT_TYPES.register("arc_reactor_station",
                    () -> new StarkStationArmPointType(ModBlocks.ARC_REACTOR_STATION::get, 0.90D));
    public static final DeferredHolder<ArmInteractionPointType, ArmInteractionPointType> CHARGING_STATION =
            ARM_POINT_TYPES.register("charging_station",
                    () -> new StarkStationArmPointType(ModBlocks.CHARGING_STATION::get, 0.56D));

    private CreateArmInteractionPoints() {
    }

    public static void register(IEventBus modEventBus) {
        ARM_POINT_TYPES.register(modEventBus);
    }

    private static final class StarkStationArmPointType extends ArmInteractionPointType {
        private final Supplier<Block> targetBlock;
        private final double interactionHeight;

        private StarkStationArmPointType(Supplier<Block> targetBlock, double interactionHeight) {
            this.targetBlock = targetBlock;
            this.interactionHeight = interactionHeight;
        }

        @Override
        public boolean canCreatePoint(Level level, BlockPos pos, BlockState state) {
            return state.is(targetBlock.get());
        }

        @Override
        public ArmInteractionPoint createPoint(Level level, BlockPos pos, BlockState state) {
            return new StarkStationArmPoint(this, level, pos, state, interactionHeight);
        }

        @Override
        public int getPriority() {
            return 10;
        }
    }

    private static final class StarkStationArmPoint extends AllArmInteractionPointTypes.TopFaceArmInteractionPoint {
        private final double height;

        private StarkStationArmPoint(
                ArmInteractionPointType type,
                Level level,
                BlockPos pos,
                BlockState state,
                double height
        ) {
            super(type, level, pos, state);
            this.height = height;
        }

        @Override
        protected Vec3 getInteractionPositionVector() {
            return Vec3.atBottomCenterOf(this.pos).add(0.0D, this.height, 0.0D);
        }
    }
}
