package com.stark.ironman.item;

import com.stark.ironman.IronManMod;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.combatmode.CombatModeController;
import com.stark.ironman.suit.combatmode.ManifestedForm;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Projected Mark L / War Machine / Hulkbuster Mainhand weapon locked into hand during Combat Mode.
 * Supports left-click melee cleaves/jackhammer smashes and right-click weapon firing.
 */
public class ManifestedWeaponItem extends Item {
    private final ManifestedForm form;

    public ManifestedWeaponItem(ManifestedForm form, Properties properties) {
        super(properties.attributes(createModifiers(form)));
        this.form = form;
    }

    public ManifestedForm getForm() {
        return form;
    }

    private static ItemAttributeModifiers createModifiers(ManifestedForm form) {
        return ItemAttributeModifiers.builder()
                .add(
                        Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(
                                IronManMod.id("manifested_damage_" + form.getId()),
                                form.getAttackDamage(),
                                AttributeModifier.Operation.ADD_VALUE
                        ),
                        EquipmentSlotGroup.MAINHAND
                )
                .add(
                        Attributes.ATTACK_SPEED,
                        new AttributeModifier(
                                IronManMod.id("manifested_speed_" + form.getId()),
                                form.getAttackSpeed(),
                                AttributeModifier.Operation.ADD_VALUE
                        ),
                        EquipmentSlotGroup.MAINHAND
                )
                .build();
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof ServerPlayer sp) {
            if (form == ManifestedForm.NANO_BLADE) {
                CombatModeController.onManifestedBladeSwing(sp);
            } else if (form == ManifestedForm.HB_JACKHAMMER_FIST) {
                CombatModeController.onManifestedJackhammerHit(sp);
            }
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || form == ManifestedForm.NANO_BLADE) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            boolean fired = CombatModeController.fireManifestedMainhand(sp, form);
            return fired ? InteractionResultHolder.consume(stack) : InteractionResultHolder.pass(stack);
        }
        if (!CombatModeController.isCombatModeActive(player)
                || !CombatModeController.isManifestedFor(player, stack)
                || !canTriggerClientSide(player)) {
            return InteractionResultHolder.pass(stack);
        }
        return InteractionResultHolder.success(stack);
    }

    private boolean canTriggerClientSide(Player player) {
        return switch (form) {
            case NANO_CANNON_ARM, NANO_MEGA_CANNON, NANO_ZERO_CANNON ->
                    player.getData(ModAttachments.NANO_STATE).getAttachmentCooldown() <= 0;
            case NANO_HOOK_CANNON -> {
                var nano = player.getData(ModAttachments.NANO_STATE);
                yield nano.getAttachmentCooldown() <= 0 || nano.getHookEntityId() >= 0;
            }
            case WM_ARC_TASER -> player.getData(ModAttachments.HEAVY_STATE).getAttachmentCooldown() <= 0;
            case HB_JACKHAMMER_FIST -> player.getData(ModAttachments.HEAVY_STATE).getJackhammerAnimTicks() <= 4;
            default -> false;
        };
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slotId, boolean isSelected) {
        super.inventoryTick(stack, level, entity, slotId, isSelected);
        if (!level.isClientSide && entity instanceof Player player) {
            CombatModeController.enforceInventoryTick(player, stack, form);
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return form == ManifestedForm.NANO_BLADE || form == ManifestedForm.NANO_ZERO_CANNON;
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
