package com.stark.ironman.item;

import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Stark-engineered utility wrench ("Tony's Wrench") used when Create is not loaded.
 * When Create is loaded, {@code CreateTonysWrenchItem} extends Create's {@code WrenchItem} so both
 * wrenches share full Create kinetic/contraption behavior and Stark workstation control.
 */
public class TonysWrenchItem extends Item {
    public static final TagKey<Block> WRENCH_PICKUP_TAG = TonysWrenchHelper.WRENCH_PICKUP_TAG;

    public TonysWrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return TonysWrenchHelper.tryHandleIronManBlock(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        TonysWrenchHelper.appendWrenchTooltip(tooltipComponents);
    }
}
