package com.stark.ironman.item;

import com.stark.ironman.IronManMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.List;

/**
 * Shared wrench interaction helper for Stark Industries workstations and flex wrench parity.
 * Ensures both Tony's Wrench and any mod's {@code c:tools/wrench} (such as Create's Brass Wrench)
 * rotate and dismantle Stark stations identically on right-click.
 */
public final class TonysWrenchHelper {
    public static final TagKey<Block> WRENCH_PICKUP_TAG = TagKey.create(
            Registries.BLOCK,
            IronManMod.id("wrench_pickup")
    );

    private TonysWrenchHelper() {
    }

    /**
     * Intercepts block right-clicks with any {@code c:tools/wrench} item on Stark stations so
     * right-clicking rotates cleanly instead of opening the machine screen, and sneaking picks up.
     */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled()) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        if (player == null || !player.mayBuild() || held.isEmpty() || !held.is(Tags.Items.TOOLS_WRENCH)) {
            return;
        }

        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!IronManMod.MODID.equals(key.getNamespace())
                || "kinetic_dynamo".equals(key.getPath())
                || !state.is(WRENCH_PICKUP_TAG)) {
            // Leave Kinetic Dynamo, Stark Create machines, and Gold-Titanium casings to Create's IWrenchable handler.
            return;
        }

        UseOnContext context = new UseOnContext(player, event.getHand(), event.getHitVec());
        InteractionResult result = tryHandleIronManBlock(context);
        if (result.consumesAction()) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }

    /**
     * Handles Stark block rotation (normal right-click) and safe dismantling (Sneak + Right-Click).
     */
    public static InteractionResult tryHandleIronManBlock(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();

        var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!IronManMod.MODID.equals(key.getNamespace())
                || "kinetic_dynamo".equals(key.getPath())
                || !state.is(WRENCH_PICKUP_TAG)) {
            return InteractionResult.PASS;
        }
        if (player != null && (!player.mayBuild() || !level.mayInteract(player, pos))) {
            return InteractionResult.PASS;
        }

        if (player != null && player.isShiftKeyDown() && state.is(WRENCH_PICKUP_TAG)) {
            if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
                List<ItemStack> drops = Block.getDrops(
                        state, serverLevel, pos, level.getBlockEntity(pos), player, context.getItemInHand()
                );
                level.removeBlock(pos, false);
                if (!player.getAbilities().instabuild) {
                    for (ItemStack drop : drops) {
                        player.getInventory().placeItemBackInInventory(drop);
                    }
                }
                level.playSound(null, pos, SoundEvents.COPPER_BREAK, SoundSource.BLOCKS, 0.75F, 1.35F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        BlockState rotated = rotateBlockState(state);
        if (rotated != null) {
            if (!level.isClientSide) {
                level.setBlock(pos, rotated, Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.85F, 1.15F);
                level.playSound(null, pos, SoundEvents.COPPER_HIT, SoundSource.BLOCKS, 0.45F, 1.45F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.PASS;
    }

    public static void appendWrenchTooltip(List<Component> tooltipComponents) {
        tooltipComponents.add(Component.translatable("tooltip.ironman.tonys_wrench.flavor")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        tooltipComponents.add(Component.translatable("tooltip.ironman.tonys_wrench.use")
                .withStyle(ChatFormatting.AQUA));
    }

    private static BlockState rotateBlockState(BlockState state) {
        if (state.hasProperty(HorizontalDirectionalBlock.FACING)) {
            Direction cur = state.getValue(HorizontalDirectionalBlock.FACING);
            return state.setValue(HorizontalDirectionalBlock.FACING, cur.getClockWise());
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            Direction cur = state.getValue(BlockStateProperties.FACING);
            Direction next = cur.getAxis().isHorizontal() ? cur.getClockWise() : cur;
            if (next != cur) {
                return state.setValue(BlockStateProperties.FACING, next);
            }
        }
        return null;
    }
}
