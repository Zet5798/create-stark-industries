package com.stark.ironman.item;

import com.stark.ironman.suit.SuitUpgradeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Modular upgrade component slotted into Powered and Advanced Iron Man armor pieces.
 */
public class SuitModuleItem extends Item {
    private final SuitUpgradeType upgradeType;

    public SuitModuleItem(SuitUpgradeType upgradeType, Properties properties) {
        super(properties);
        this.upgradeType = upgradeType;
    }

    public SuitUpgradeType getUpgradeType() {
        return upgradeType;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable("tooltip.ironman.module." + upgradeType.getId())
                .withStyle(ChatFormatting.AQUA));
        tooltipComponents.add(Component.translatable("tooltip.ironman.module_hint")
                .withStyle(ChatFormatting.GRAY));
    }
}
