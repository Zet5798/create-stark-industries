package com.stark.ironman.compat.create;

import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import com.stark.ironman.registry.ModBlocks;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Create encased block subclasses backed by {@link ModBlocks#GOLD_TITANIUM_CASING} and
 * Iron Man's registered encased BlockEntityTypes.
 */
public final class GoldTitaniumEncasedBlocks {
    private GoldTitaniumEncasedBlocks() {
    }

    public static final class Shaft extends EncasedShaftBlock {
        public Shaft(Properties properties) {
            super(properties, ModBlocks.GOLD_TITANIUM_CASING::get);
        }

        @Override
        public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
            return CreateCompat.GOLD_TITANIUM_ENCASED_SHAFT_BE.get();
        }
    }

    public static final class Cogwheel extends EncasedCogwheelBlock {
        public Cogwheel(Properties properties, boolean large) {
            super(properties, large, ModBlocks.GOLD_TITANIUM_CASING::get);
        }

        @Override
        public BlockEntityType<? extends SimpleKineticBlockEntity> getBlockEntityType() {
            return isLarge
                    ? CreateCompat.GOLD_TITANIUM_ENCASED_LARGE_COGWHEEL_BE.get()
                    : CreateCompat.GOLD_TITANIUM_ENCASED_COGWHEEL_BE.get();
        }
    }

    public static final class Pipe extends EncasedPipeBlock {
        public Pipe(Properties properties) {
            super(properties, ModBlocks.GOLD_TITANIUM_CASING::get);
        }

        @Override
        public BlockEntityType<? extends FluidPipeBlockEntity> getBlockEntityType() {
            return CreateCompat.GOLD_TITANIUM_ENCASED_PIPE_BE.get();
        }
    }
}
