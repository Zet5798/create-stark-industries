package com.stark.ironman.item;

import com.stark.ironman.energy.SuitEnergyHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Portable Arc Reactor core that continuously generates Forge Energy and powers Iron Man suits.
 */
public class ArcReactorItem extends Item {
    private final int reactorTier;

    public ArcReactorItem(int reactorTier, Properties properties) {
        super(properties);
        this.reactorTier = reactorTier;
    }

    public int getReactorTier() {
        return reactorTier;
    }

    @Override
    public ItemStack getDefaultInstance() {
        ItemStack stack = super.getDefaultInstance();
        SuitEnergyHelper.setEnergy(stack, SuitEnergyHelper.getMaxEnergy(stack));
        return stack;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (level.isClientSide) {
            return;
        }
        if (entity.tickCount % 5 != 0) {
            return;
        }
        int gen = SuitEnergyHelper.getReactorGenerationPerTick(stack) * 5;
        int current = SuitEnergyHelper.getEnergy(stack);
        int max = SuitEnergyHelper.getMaxEnergy(stack);
        if (current < max) {
            SuitEnergyHelper.setEnergy(stack, Math.min(max, current + gen));
        }

        // If carried in player inventory, trickle-charge worn suit pieces as a backup power reserve
        if (entity instanceof Player player) {
            int available = SuitEnergyHelper.getEnergy(stack);
            if (available > 0) {
                for (ItemStack armor : player.getArmorSlots()) {
                    if (armor.isEmpty()) {
                        continue;
                    }
                    int accepted = SuitEnergyHelper.receiveEnergy(armor, Math.min(available, 1_500), false);
                    if (accepted > 0) {
                        SuitEnergyHelper.consumeDirect(stack, accepted);
                        available -= accepted;
                        if (available <= 0) {
                            break;
                        }
                    }
                }
            }
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        int max = Math.max(1, SuitEnergyHelper.getMaxEnergy(stack));
        return Math.round(13.0F * SuitEnergyHelper.getEnergy(stack) / max);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x4CE8FF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable(
                "tooltip.ironman.energy",
                SuitEnergyHelper.getEnergy(stack),
                SuitEnergyHelper.getMaxEnergy(stack)
        ).withStyle(ChatFormatting.AQUA));
        tooltipComponents.add(Component.translatable(
                "tooltip.ironman.reactor_gen",
                SuitEnergyHelper.getReactorGenerationPerTick(stack)
        ).withStyle(ChatFormatting.GREEN));
        int capUp = SuitEnergyHelper.getCapacityUpgrades(stack);
        int outUp = SuitEnergyHelper.getOutputUpgrades(stack);
        if (capUp > 0 || outUp > 0) {
            tooltipComponents.add(Component.translatable("tooltip.ironman.reactor_upgrades", capUp, outUp)
                    .withStyle(ChatFormatting.YELLOW));
        }
        tooltipComponents.add(Component.translatable("tooltip.ironman.reactor_hint")
                .withStyle(ChatFormatting.GRAY));
    }
}
