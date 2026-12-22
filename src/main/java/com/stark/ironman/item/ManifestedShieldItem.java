package com.stark.ironman.item;

import com.stark.ironman.suit.combatmode.CombatModeController;
import com.stark.ironman.suit.combatmode.ManifestedForm;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Projected Mark L Physical Buckler or Aegis Hard-Light Energy Shield materialized directly
 * into the Offhand slot during Combat Mode for native first-person & third-person blocking.
 */
public class ManifestedShieldItem extends ShieldItem {
    private final ManifestedForm form;

    public ManifestedShieldItem(ManifestedForm form, Properties properties) {
        super(properties);
        this.form = form;
    }

    public ManifestedForm getForm() {
        return form;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide && entity instanceof Player player) {
            CombatModeController.enforceInventoryTick(player, stack, form);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return form == ManifestedForm.AEGIS_SHIELD;
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable("tooltip.ironman.manifested_locked")
                .withStyle(ChatFormatting.AQUA));
        tooltipComponents.add(Component.translatable("tooltip.ironman.manifested_holster_hint")
                .withStyle(ChatFormatting.GRAY));
    }
}
