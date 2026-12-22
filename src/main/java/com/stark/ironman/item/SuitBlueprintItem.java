package com.stark.ironman.item;

import com.stark.ironman.item.armor.IronManSuitTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Reusable technological schematic for guided assembly of advanced Iron Man armor generations.
 * Never consumed during crafting or Suit Assembly Station calibration.
 */
public class SuitBlueprintItem extends Item {
    private final IronManSuitTier targetTier;
    private final String discoveryHintKey;

    public SuitBlueprintItem(IronManSuitTier targetTier, String discoveryHintKey, Properties properties) {
        super(properties.stacksTo(1));
        this.targetTier = targetTier;
        this.discoveryHintKey = discoveryHintKey;
    }

    public IronManSuitTier getTargetTier() {
        return targetTier;
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack itemStack) {
        return itemStack.copyWithCount(1);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable("tooltip.ironman.blueprint_tier", targetTier.getDisplayName())
                .withStyle(ChatFormatting.AQUA));
        tooltipComponents.add(Component.translatable("tooltip.ironman.blueprint_reusable")
                .withStyle(ChatFormatting.GREEN));
        tooltipComponents.add(Component.translatable(discoveryHintKey)
                .withStyle(ChatFormatting.GRAY));
    }
}
