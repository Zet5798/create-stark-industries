package com.stark.ironman.compat.create;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import com.stark.ironman.item.TonysWrenchHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

/**
 * Create-integrated flex variant of Tony's Wrench.
 * Extends Create's {@link WrenchItem} directly so it behaves identically to Create's Brass Wrench on
 * all Create kinetics, contraptions, {@code create:wrench_pickup} redstone/rails, and IWrenchable blocks,
 * while retaining full support for Stark Industries stations and Tony's custom rotating Arc Core renderer.
 */
public class CreateTonysWrenchItem extends WrenchItem {
    public CreateTonysWrenchItem(Properties properties) {
        super(properties);
    }

    @SuppressWarnings("removal")
    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        // Intentional no-op: keep Create's brass-cog WrenchItemRenderer off Tony's Wrench so our
        // red-and-gold + spinning Arc Core renderer via RegisterClientExtensionsEvent always renders.
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        if (state.getBlock() instanceof IWrenchable) {
            return super.useOn(context);
        }
        InteractionResult ironManResult = TonysWrenchHelper.tryHandleIronManBlock(context);
        if (ironManResult.consumesAction()) {
            return ironManResult;
        }
        return super.useOn(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        TonysWrenchHelper.appendWrenchTooltip(tooltipComponents);
    }
}
