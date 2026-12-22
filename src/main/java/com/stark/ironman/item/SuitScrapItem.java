package com.stark.ironman.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Recoverable scrap or damaged subsystem output from unstable advanced manufacturing processes.
 */
public class SuitScrapItem extends Item {
    private final String recoveryHintKey;

    public SuitScrapItem(String recoveryHintKey, Properties properties) {
        super(properties);
        this.recoveryHintKey = recoveryHintKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable("tooltip.ironman.defective_warning")
                .withStyle(ChatFormatting.RED));
        tooltipComponents.add(Component.translatable(recoveryHintKey)
                .withStyle(ChatFormatting.GOLD));
    }
}
