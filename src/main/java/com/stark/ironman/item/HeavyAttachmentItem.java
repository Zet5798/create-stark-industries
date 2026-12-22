package com.stark.ironman.item;

import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.heavy.HeavyAttachmentsComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Heavy hardware upgrade bolted permanently onto a War Machine or Hulkbuster chestplate at the
 * Suit Customization Station.
 */
public class HeavyAttachmentItem extends Item {
    private final HeavyAttachmentType attachmentType;

    public HeavyAttachmentItem(HeavyAttachmentType attachmentType, Properties properties) {
        super(properties);
        this.attachmentType = attachmentType;
    }

    public HeavyAttachmentType getAttachmentType() {
        return attachmentType;
    }

    /**
     * Permanently bolts this heavy attachment onto the target chestplate if it matches
     * the required suit tier ({@code WAR_MACHINE} or {@code HULKBUSTER}) and is not yet installed.
     */
    public static boolean tryInstallOnArmor(ItemStack armorStack, HeavyAttachmentType type) {
        if (type == null || !(armorStack.getItem() instanceof IronManArmorItem armorItem)
                || armorItem.getType() != ArmorItem.Type.CHESTPLATE
                || armorItem.getSuitTier() != type.getRequiredTier()) {
            return false;
        }
        HeavyAttachmentsComponent comp = armorStack.getOrDefault(
                ModDataComponents.HEAVY_ATTACHMENTS.get(),
                HeavyAttachmentsComponent.EMPTY
        );
        if (comp.hasInstalled(type)) {
            return false;
        }
        armorStack.set(ModDataComponents.HEAVY_ATTACHMENTS.get(), comp.withInstalled(type));
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            player.displayClientMessage(
                    Component.translatable("message.ironman.heavy_install_at_station",
                            attachmentType.getDisplayName(),
                            attachmentType.getRequiredTier().getDisplayName()),
                    true
            );
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        tooltipComponents.add(Component.translatable("tooltip.ironman.heavy_exclusive",
                attachmentType.getRequiredTier().getDisplayName()).withStyle(ChatFormatting.GOLD));
        tooltipComponents.add(Component.translatable("tooltip.ironman.heavy_attach." + attachmentType.getId())
                .withStyle(ChatFormatting.AQUA));
        tooltipComponents.add(Component.translatable("tooltip.ironman.heavy_install_station_hint")
                .withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(Component.translatable("tooltip.ironman.heavy_controls_hint")
                .withStyle(ChatFormatting.DARK_AQUA));
    }
}
