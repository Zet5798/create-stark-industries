package com.stark.ironman.compat.create;

import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlock;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlockEntity;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlock;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.drill.DrillBlock;
import com.simibubi.create.content.kinetics.drill.DrillBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlock;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlock;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlock;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlock;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.saw.SawBlock;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.createmod.catnip.data.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Stark-themed Create kinetic and fluid machine variants retaining full Create recipe/network
 * compatibility with lower Stress Unit (SU) draw.
 */
public final class StarkCreateMachines {
    private StarkCreateMachines() {
    }

    public static final class StarkPressBlock extends MechanicalPressBlock {
        public StarkPressBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntityType<? extends MechanicalPressBlockEntity> getBlockEntityType() {
            return CreateCompat.STARK_PRESS_BE.get();
        }
    }

    public static final class StarkMixerBlock extends MechanicalMixerBlock {
        public StarkMixerBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntityType<? extends MechanicalMixerBlockEntity> getBlockEntityType() {
            return CreateCompat.STARK_MIXER_BE.get();
        }
    }

    public static final class StarkDeployerBlock extends DeployerBlock {
        public StarkDeployerBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntityType<? extends DeployerBlockEntity> getBlockEntityType() {
            return CreateCompat.STARK_DEPLOYER_BE.get();
        }
    }

    public static final class StarkDeployerBlockEntity extends DeployerBlockEntity {
        private static final Field INV_HANDLER_FIELD;
        private static final Method INIT_HANDLER_METHOD;
        private static boolean loggedReflectionFailure;

        static {
            Field f = null;
            Method m = null;
            try {
                f = DeployerBlockEntity.class.getDeclaredField("invHandler");
                f.setAccessible(true);
                m = DeployerBlockEntity.class.getDeclaredMethod("initHandler");
                m.setAccessible(true);
            } catch (ReflectiveOperationException e) {
                com.stark.ironman.IronManMod.LOGGER.warn("Failed to access DeployerBlockEntity internal inventory handler.", e);
            }
            INV_HANDLER_FIELD = f;
            INIT_HANDLER_METHOD = m;
        }

        public StarkDeployerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        @Override
        protected Vec3 getMovementVector() {
            BlockState state = getBlockState();
            if (!(state.getBlock() instanceof DeployerBlock)) {
                return Vec3.ZERO;
            }
            return Vec3.atLowerCornerOf(state.getValue(DeployerBlock.FACING).getNormal());
        }

        public IItemHandler getExposedItemHandler() {
            if (INV_HANDLER_FIELD == null || INIT_HANDLER_METHOD == null) {
                return null;
            }
            try {
                IItemHandlerModifiable existing = (IItemHandlerModifiable) INV_HANDLER_FIELD.get(this);
                if (existing == null && this.level instanceof net.minecraft.server.level.ServerLevel) {
                    INIT_HANDLER_METHOD.invoke(this);
                    existing = (IItemHandlerModifiable) INV_HANDLER_FIELD.get(this);
                }
                return existing;
            } catch (ReflectiveOperationException e) {
                if (!loggedReflectionFailure) {
                    loggedReflectionFailure = true;
                    com.stark.ironman.IronManMod.LOGGER.warn("StarkDeployerBlockEntity failed to expose item handler.", e);
                }
                return null;
            }
        }
    }

    public static final class StarkArmBlock extends ArmBlock {
        public StarkArmBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntityType<? extends ArmBlockEntity> getBlockEntityType() {
            return CreateCompat.STARK_ARM_BE.get();
        }
    }

    public static final class StarkSawBlock extends SawBlock {
        public StarkSawBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntityType<? extends SawBlockEntity> getBlockEntityType() {
            return CreateCompat.STARK_SAW_BE.get();
        }
    }

    public static final class StarkDrillBlock extends DrillBlock {
        public StarkDrillBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntityType<? extends DrillBlockEntity> getBlockEntityType() {
            return CreateCompat.STARK_DRILL_BE.get();
        }
    }

    public static final class StarkMillstoneBlock extends MillstoneBlock {
        public StarkMillstoneBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntityType<? extends MillstoneBlockEntity> getBlockEntityType() {
            return CreateCompat.STARK_MILLSTONE_BE.get();
        }
    }

    public static final class StarkPumpBlock extends PumpBlock {
        public StarkPumpBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntityType<? extends PumpBlockEntity> getBlockEntityType() {
            return CreateCompat.STARK_PUMP_BE.get();
        }
    }

    public static final class StarkCrushingWheelBlock extends CrushingWheelBlock {
        public StarkCrushingWheelBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntityType<? extends CrushingWheelBlockEntity> getBlockEntityType() {
            return CreateCompat.STARK_CRUSHING_WHEEL_BE.get();
        }

        @Override
        public void updateControllers(BlockState state, Level world, BlockPos pos, Direction side) {
            if (side.getAxis() == state.getValue(AXIS)) {
                return;
            }
            if (world == null) {
                return;
            }
            BlockPos controllerPos = pos.relative(side);
            BlockPos otherWheelPos = pos.relative(side, 2);
            if (!world.isLoaded(controllerPos) || !world.isLoaded(otherWheelPos)) {
                return;
            }
            BlockState otherState = world.getBlockState(otherWheelPos);

            BlockState controllerCurrent = world.getBlockState(controllerPos);
            boolean controllerExists = controllerCurrent.getBlock() instanceof CrushingWheelControllerBlock;
            boolean validPair = otherState.getBlock() instanceof CrushingWheelBlock
                    && otherState.getValue(AXIS) == state.getValue(AXIS);

            if (!validPair) {
                if (controllerExists) {
                    world.setBlockAndUpdate(controllerPos, Blocks.AIR.defaultBlockState());
                }
                return;
            }

            if (controllerCurrent.canBeReplaced() || controllerExists) {
                if (world.getBlockEntity(pos) instanceof CrushingWheelBlockEntity be1
                        && world.getBlockEntity(otherWheelPos) instanceof CrushingWheelBlockEntity be2) {
                    float speed1 = be1.getSpeed();
                    float speed2 = be2.getSpeed();
                    boolean validSpeed = speed1 != 0 && speed2 != 0 && (speed1 > 0) != (speed2 > 0);
                    Direction facing = Direction.DOWN;
                    if (validSpeed) {
                        Direction.Axis wheelAxis = state.getValue(AXIS);
                        Direction.Axis sideAxis = side.getAxis();
                        int facingSpeed = Math.round(Math.signum(speed1)) * side.getAxisDirection().getStep();
                        Vec3 facingVec = new Vec3(
                                wheelAxis == Direction.Axis.X ? 1 : 0,
                                wheelAxis == Direction.Axis.Y ? 1 : 0,
                                wheelAxis == Direction.Axis.Z ? 1 : 0
                        ).cross(new Vec3(
                                sideAxis == Direction.Axis.X ? 1 : 0,
                                sideAxis == Direction.Axis.Y ? 1 : 0,
                                sideAxis == Direction.Axis.Z ? 1 : 0
                        ));
                        facing = Direction.getNearest(
                                facingVec.x * facingSpeed,
                                facingVec.y * facingSpeed,
                                facingVec.z * facingSpeed
                        );
                    }
                    BlockState baseController = controllerExists
                            ? controllerCurrent
                            : CreateCompat.STARK_CRUSHING_CONTROLLER.get().defaultBlockState();
                    BlockState updatedController = baseController
                            .setValue(CrushingWheelControllerBlock.VALID, validSpeed)
                            .setValue(DirectionalKineticBlock.FACING, facing);
                    if (!updatedController.equals(controllerCurrent)) {
                        world.setBlockAndUpdate(controllerPos, updatedController);
                    }
                    BlockState latestController = world.getBlockState(controllerPos);
                    if (latestController.getBlock() instanceof CrushingWheelControllerBlock ctrl) {
                        ctrl.updateSpeed(latestController, world, controllerPos);
                    }
                }
            }
        }

        @Override
        public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving) {
            if (!state.is(newState.getBlock()) || state.getValue(AXIS) != newState.getValue(AXIS)) {
                for (Direction direction : Iterate.directions) {
                    if (direction.getAxis() == state.getValue(AXIS)) {
                        continue;
                    }
                    BlockPos controllerPos = pos.relative(direction);
                    if (world.isLoaded(controllerPos)
                            && world.getBlockState(controllerPos).getBlock() instanceof CrushingWheelControllerBlock) {
                        world.removeBlock(controllerPos, isMoving);
                    }
                }
            }
            super.onRemove(state, world, pos, newState, isMoving);
        }

        @Override
        public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
            Direction.Axis stateAxis = state.getValue(AXIS);
            for (Direction direction : Iterate.directions) {
                BlockState adjacentState = world.getBlockState(pos.relative(direction));
                if (adjacentState.getBlock() instanceof CrushingWheelControllerBlock
                        && direction.getAxis() != stateAxis) {
                    return false;
                }
                if (adjacentState.getBlock() instanceof CrushingWheelBlock
                        && (adjacentState.getValue(AXIS) != stateAxis || stateAxis != direction.getAxis())) {
                    return false;
                }
            }
            return true;
        }
    }

    public static final class StarkCrushingWheelControllerBlock extends CrushingWheelControllerBlock {
        public StarkCrushingWheelControllerBlock(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntityType<? extends CrushingWheelControllerBlockEntity> getBlockEntityType() {
            return CreateCompat.STARK_CRUSHING_CONTROLLER_BE.get();
        }

        @Override
        public void updateSpeed(BlockState state, LevelAccessor world, BlockPos pos) {
            withBlockEntityDo(world, pos, be -> {
                if (!state.getValue(VALID)) {
                    if (be.crushingspeed != 0) {
                        be.crushingspeed = 0;
                        be.sendData();
                    }
                    return;
                }
                boolean foundWheel = false;
                for (Direction d : Iterate.directions) {
                    BlockPos np = pos.relative(d);
                    boolean loaded = world instanceof Level lvl
                            ? lvl.isLoaded(np)
                            : world.hasChunk(np.getX() >> 4, np.getZ() >> 4);
                    if (!loaded) {
                        continue;
                    }
                    BlockState neighbor = world.getBlockState(np);
                    if (!(neighbor.getBlock() instanceof CrushingWheelBlock)) {
                        continue;
                    }
                    if (neighbor.getValue(CrushingWheelBlock.AXIS) == d.getAxis()) {
                        continue;
                    }
                    BlockEntity nbe = world.getBlockEntity(np);
                    if (nbe instanceof CrushingWheelBlockEntity cw) {
                        float newSpeed = Math.abs(cw.getSpeed() / 50f);
                        if (Float.compare(be.crushingspeed, newSpeed) != 0) {
                            be.crushingspeed = newSpeed;
                            be.sendData();
                        }
                        foundWheel = true;
                        break;
                    }
                }
                if (!foundWheel && be.crushingspeed != 0) {
                    be.crushingspeed = 0;
                    be.sendData();
                }
            });
        }

        @Override
        public BlockState updateShape(BlockState state, Direction facing, BlockState facingState,
                                      LevelAccessor world, BlockPos pos, BlockPos facingPos) {
            updateSpeed(state, world, pos);
            return super.updateShape(state, facing, facingState, world, pos, facingPos);
        }
    }
}
