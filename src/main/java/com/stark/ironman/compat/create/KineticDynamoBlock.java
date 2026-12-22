package com.stark.ironman.compat.create;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Create-integrated rotational kinetic dynamo that consumes rotational stress (SU)
 * and converts kinetic RPM into Forge Energy for nearby Iron Man Charging Stations.
 */
public class KineticDynamoBlock extends DirectionalKineticBlock implements IBE<KineticDynamoBlockEntity> {
    public KineticDynamoBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    public Class<KineticDynamoBlockEntity> getBlockEntityClass() {
        return KineticDynamoBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends KineticDynamoBlockEntity> getBlockEntityType() {
        return CreateCompat.KINETIC_DYNAMO_BE.get();
    }
}
