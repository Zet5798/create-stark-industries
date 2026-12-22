package com.stark.ironman.block;

import com.mojang.serialization.MapCodec;
import com.stark.ironman.IronManMod;
import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.block.entity.StationBlockEntityHelper;
import com.stark.ironman.compat.create.CreateCompat;
import com.stark.ironman.registry.ModBlockEntities;
import com.stark.ironman.registry.ModSounds;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import org.jetbrains.annotations.Nullable;

/**
 * Powered docking pedestal and energy charger for Iron Man armor suits and Arc Reactors.
 */
public class ChargingStationBlock extends BaseEntityBlock {
    public static final MapCodec<ChargingStationBlock> CODEC = simpleCodec(ChargingStationBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty CHARGING = BooleanProperty.create("charging");

    public ChargingStationBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CHARGING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CHARGING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(CHARGING, false);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player
                && level.getBlockEntity(pos) instanceof ChargingStationBlockEntity station) {
            station.setOwnerUuid(player.getUUID());
        }
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return IronManMod.isCreateLoaded()
                ? CreateCompat.createChargingStation(pos, state)
                : new ChargingStationBlockEntity(pos, state);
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
        return createTickerHelper(blockEntityType, ModBlockEntities.CHARGING_STATION.get(), ChargingStationBlockEntity::serverTick);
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
        if ((stack.is(Items.GLASS) || stack.is(Items.GLASS_PANE) || stack.is(Items.TINTED_GLASS))
                && level.getBlockEntity(pos) instanceof ChargingStationBlockEntity station) {
            if (!level.isClientSide) {
                boolean enabled = station.toggleShowcaseMode();
                level.playSound(null, pos, enabled ? SoundEvents.GLASS_PLACE : SoundEvents.IRON_TRAPDOOR_OPEN,
                        player.getSoundSource(), 0.7F, enabled ? 1.15F : 0.9F);
                player.displayClientMessage(
                        Component.translatable(enabled ? "message.ironman.showcase_pod_on" : "message.ironman.showcase_pod_off"),
                        true
                );
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return StationBlockEntityHelper.tryInteractFluidContainer(stack, level, pos, player, hand, hitResult);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ChargingStationBlockEntity station) {
            if (player.isShiftKeyDown()) {
                station.toggleDockEquippedSuit(player);
                level.playSound(null, pos, ModSounds.SUIT_POWER_UP.get(), player.getSoundSource(), 0.65F, 1.15F);
            } else {
                player.openMenu(station, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof ChargingStationBlockEntity station) {
                station.dropInventory(level, pos);
            }
            super.onRemove(state, level, pos, newState, movedByPiston);
        }
    }
}
