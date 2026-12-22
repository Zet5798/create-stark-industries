package com.stark.ironman.item;

import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import com.stark.ironman.suit.nano.NanoAttachmentsComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Unlockable modular attachment chip exclusive to the Stage 4 Nanotech (Mark L) chestplate.
 * Can be installed at the Suit Customization Station or field-integrated via Sneak + Right-Click.
 */
public class NanoAttachmentItem extends Item {
    private final NanoAttachmentType attachmentType;

    public NanoAttachmentItem(NanoAttachmentType attachmentType, Properties properties) {
        super(properties);
        this.attachmentType = attachmentType;
    }

    public NanoAttachmentType getAttachmentType() {
        return attachmentType;
    }

    /**
     * Unlocks this attachment on the provided armor stack if it is a Mark L Nanotech chestplate
     * and does not already have this module unlocked.
     */
    public static boolean tryUnlockOnArmor(ItemStack armorStack, NanoAttachmentType type) {
        if (!(armorStack.getItem() instanceof IronManArmorItem armorItem)
                || armorItem.getSuitTier() != IronManSuitTier.NANOTECH
                || armorItem.getType() != net.minecraft.world.item.ArmorItem.Type.CHESTPLATE) {
            return false;
        }
        NanoAttachmentsComponent comp = armorStack.getOrDefault(
                ModDataComponents.NANO_ATTACHMENTS.get(),
                NanoAttachmentsComponent.EMPTY
        );
        if (comp.hasUnlocked(type)) {
            return false;
        }
        armorStack.set(ModDataComponents.NANO_ATTACHMENTS.get(), comp.withUnlocked(type));
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof IronManArmorItem armorItem)
                || armorItem.getSuitTier() != IronManSuitTier.NANOTECH) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.ironman.nano_attach_requires_mark_l"), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide) {
            if (tryUnlockOnArmor(chest, attachmentType)) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                if (level instanceof ServerLevel sl) {
                    sl.sendParticles(
                            ParticleTypes.ELECTRIC_SPARK,
                            player.getX(), player.getY() + 1.1D, player.getZ(),
                            18, 0.35D, 0.45D, 0.35D, 0.08D
                    );
                }
                level.playSound(null, player.blockPosition(), ModSounds.SUIT_POWER_UP.get(),
                        player.getSoundSource(), 0.8F, 1.35F);
                player.displayClientMessage(
                        Component.translatable("message.ironman.nano_attach_unlocked", attachmentType.getDisplayName()),
                        true
                );
            } else {
                player.displayClientMessage(
                        Component.translatable("message.ironman.nano_attach_already_unlocked", attachmentType.getDisplayName()),
                        true
                );
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable("tooltip.ironman.nano_exclusive")
                .withStyle(ChatFormatting.GOLD));
        tooltipComponents.add(Component.translatable("tooltip.ironman.nano_attach." + attachmentType.getId())
                .withStyle(ChatFormatting.AQUA));
        tooltipComponents.add(Component.translatable("tooltip.ironman.nano_attach_unlock_hint")
                .withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(Component.translatable("tooltip.ironman.nano_attach_swap_hint")
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
