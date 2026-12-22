package com.stark.ironman.block;

import com.mojang.serialization.MapCodec;
import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.SuitGantryPlatformBlockEntity;
import com.stark.ironman.compat.create.CreateCompat;
import com.stark.ironman.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Low walk-on Stark suit-up gantry pad whose articulated robotic arms equip or strip
 * armor pieces sequentially around the player standing on it.
 */
public class SuitGantryPlatformBlock extends BaseEntityBlock {
    public static final MapCodec<SuitGantryPlatformBlock> CODEC = simpleCodec(SuitGantryPlatformBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private static final VoxelShape SHAPE = Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 0.1875D, 1.0D);

    public SuitGantryPlatformBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(ACTIVE, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(ACTIVE, false);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof SuitGantryPlatformBlockEntity gantry) {
            gantry.setOwnerUuid(player.getUUID());
        }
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
                ? CreateCompat.createSuitGantryPlatform(pos, state)
                : new SuitGantryPlatformBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level,
            BlockState state,
            BlockEntityType<T> blockEntityType
    ) {
        if (level.isClientSide) {
            return null;
        }
        return createTickerHelper(blockEntityType, ModBlockEntities.SUIT_GANTRY_PLATFORM.get(),
                SuitGantryPlatformBlockEntity::serverTick);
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
        if (!stack.isEmpty() && SuitGantryPlatformBlockEntity.slotIndexForArmor(stack) >= 0
                && level.getBlockEntity(pos) instanceof SuitGantryPlatformBlockEntity gantry) {
            if (!level.isClientSide) {
                if (!gantry.isAccessibleBy(player)) {
                    player.displayClientMessage(
                            Component.translatable("message.ironman.gantry.unauthorized"), true);
                    return ItemInteractionResult.FAIL;
                }
                if (gantry.tryInsertArmor(player, stack)) {
                    level.playSound(null, pos, SoundEvents.ARMOR_EQUIP_IRON.value(),
                            player.getSoundSource(), 0.75F, 1.1F);
                    player.displayClientMessage(
                            Component.translatable("message.ironman.gantry.loaded",
                                    stack.getHoverName(), gantry.countStoredPieces()),
                            true
                    );
                    return ItemInteractionResult.CONSUME;
                }
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            return ItemInteractionResult.SUCCESS;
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
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SuitGantryPlatformBlockEntity gantry) {
            if (!gantry.isAccessibleBy(player)) {
                player.displayClientMessage(
                        Component.translatable("message.ironman.gantry.unauthorized"), true);
                return InteractionResult.FAIL;
            }
            if (player.isShiftKeyDown()) {
                boolean auto = gantry.toggleAutoTrigger();
                level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(),
                        player.getSoundSource(), 0.65F, auto ? 1.25F : 0.85F);
                player.displayClientMessage(
                        Component.translatable(auto
                                ? "message.ironman.gantry.auto_on"
                                : "message.ironman.gantry.auto_off"),
                        true
                );
            } else if (gantry.hasStoredPieces()) {
                ItemStack extracted = gantry.tryExtractOneArmor(player);
                if (!extracted.isEmpty()) {
                    level.playSound(null, pos, SoundEvents.ITEM_PICKUP,
                            player.getSoundSource(), 0.65F, 0.95F);
                    player.displayClientMessage(
                            Component.translatable("message.ironman.gantry.unloaded",
                                    extracted.getHoverName(), gantry.countStoredPieces()),
                            true
                    );
                }
            } else {
                Direction selected = gantry.cyclePreferredAdjacentStation(player);
                if (selected != null) {
                    Component label = gantry.getStationSuitLabel(selected);
                    level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(),
                            player.getSoundSource(), 0.55F, 1.25F);
                    player.displayClientMessage(
                            Component.translatable("message.ironman.gantry.linked_bay",
                                    selected.getName().toUpperCase(Locale.ROOT),
                                    label != null ? label : Component.translatable("message.ironman.gantry.empty_bay")),
                            true
                    );
                } else {
                    String modeKey = gantry.isAutoTriggerEnabled()
                            ? "message.ironman.gantry.mode_auto"
                            : "message.ironman.gantry.mode_redstone";
                    player.displayClientMessage(
                            Component.translatable("message.ironman.gantry.status",
                                    gantry.countStoredPieces(),
                                    gantry.getEnergyStorage().getEnergyStored(),
                                    Component.translatable(modeKey)),
                            true
                    );
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void neighborChanged(
            BlockState state,
            Level level,
            BlockPos pos,
            Block neighborBlock,
            BlockPos neighborPos,
            boolean movedByPiston
    ) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SuitGantryPlatformBlockEntity gantry) {
            gantry.onRedstoneSignalChanged(level.hasNeighborSignal(pos));
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof SuitGantryPlatformBlockEntity gantry) {
                gantry.dropInventory(level, pos);
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof SuitGantryPlatformBlockEntity gantry)) {
            return 0;
        }
        return gantry.getAnalogOutput();
    }
}
