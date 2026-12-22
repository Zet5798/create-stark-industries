package com.stark.ironman.block;

import com.mojang.serialization.MapCodec;
import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.HoloTableBlockEntity;
import com.stark.ironman.compat.create.CreateCompat;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Stark Holo-Table projecting interactive 3D suit CAD blueprints, tactical radar maps,
 * and Arc Reactor diagnostic holograms directly above its optical tabletop lens.
 */
public class HoloTableBlock extends BaseEntityBlock {
    public static final MapCodec<HoloTableBlock> CODEC = simpleCodec(HoloTableBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 9.0D, 14.0D),
            Block.box(0.0D, 9.0D, 0.0D, 16.0D, 14.0D, 16.0D)
    );

    public HoloTableBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return IronManMod.isCreateLoaded()
                ? CreateCompat.createHoloTable(pos, state)
                : new HoloTableBlockEntity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult
    ) {
        if (level.getBlockEntity(pos) instanceof HoloTableBlockEntity table && !stack.isEmpty()) {
            if (!level.isClientSide && table.inspectItem(stack)) {
                level.playSound(null, pos, ModSounds.SUIT_POWER_UP.get(), player.getSoundSource(), 0.5F, 1.35F);
                player.displayClientMessage(
                        Component.translatable("message.ironman.holo_table.scanned", stack.getHoverName()),
                        true
                );
                return ItemInteractionResult.CONSUME;
            }
            if (level.isClientSide && table.canInspectItem(stack)) {
                return ItemInteractionResult.SUCCESS;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hitResult
    ) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HoloTableBlockEntity table) {
            if (player.isShiftKeyDown()) {
                IronManSuitTier tier = table.cycleTier();
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, player.getSoundSource(), 0.65F, 1.25F);
                player.displayClientMessage(
                        Component.translatable("message.ironman.holo_table.tier", tier.getDisplayName()),
                        true
                );
            } else {
                int mode = table.cycleMode();
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, player.getSoundSource(), 0.65F, 1.15F);
                player.displayClientMessage(
                        Component.translatable(HoloTableBlockEntity.getModeLangKey(mode)),
                        true
                );
            }
            level.updateNeighbourForOutputSignal(pos, this);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof HoloTableBlockEntity table)) {
            return 0;
        }
        if (table.getProjectionMode() == HoloTableBlockEntity.MODE_TACTICAL_RADAR) {
            int hostiles = level.getEntitiesOfClass(
                    net.minecraft.world.entity.LivingEntity.class,
                    new AABB(pos).inflate(24.0D),
                    e -> e.isAlive() && e instanceof Enemy
            ).size();
            return Math.min(15, hostiles);
        }
        return table.getProjectedTier().getStage() * 3;
    }
}
