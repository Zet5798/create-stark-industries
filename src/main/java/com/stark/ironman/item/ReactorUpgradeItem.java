package com.stark.ironman.item;

import com.stark.ironman.energy.SuitEnergyHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Upgrade module installed via the Suit Charging Station to boost Arc Reactor capacity or output.
 */
public class ReactorUpgradeItem extends Item {
    public enum UpgradeKind {
        CAPACITY("capacity"),
        OUTPUT("output");

        private final String key;

        UpgradeKind(String key) {
            this.key = key;
        }

        public String getKey() {
            return key;
        }
    }

    private final UpgradeKind kind;

    public ReactorUpgradeItem(UpgradeKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public UpgradeKind getKind() {
        return kind;
    }

    public boolean applyTo(ItemStack target) {
        return switch (kind) {
            case CAPACITY -> SuitEnergyHelper.addCapacityUpgrade(target);
            case OUTPUT -> SuitEnergyHelper.addOutputUpgrade(target);
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable("tooltip.ironman.upgrade." + kind.getKey())
                .withStyle(ChatFormatting.AQUA));
    }
}
