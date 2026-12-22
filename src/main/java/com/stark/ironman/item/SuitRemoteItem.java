package com.stark.ironman.item;

import com.stark.ironman.block.entity.ChargingStationBlockEntity;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.network.OpenHangarScreenPayload;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.LinkedDockComponent;
import com.stark.ironman.suit.LinkedHangarComponent;
import com.stark.ironman.suit.SuitDispatchHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Stark Multi-Dock Suit Telemetry Remote.
 * Sneak+Right-Click up to {@value LinkedHangarComponent#MAX_DOCKS} {@link ChargingStationBlockEntity}
 * docks to link them, Right-Click (or press {@code K}) to summon the active Stage 3+ dock,
 * or Sneak+Right-Click in air to open the Hangar Selector and House Party Protocol console.
 */
public class SuitRemoteItem extends Item {
    public SuitRemoteItem(Properties properties) {
        super(properties);
    }

    public static LinkedHangarComponent getHangar(ItemStack stack) {
        LinkedHangarComponent hangar = stack.get(ModDataComponents.LINKED_HANGAR.get());
        if (hangar != null && !hangar.isEmpty()) {
            return hangar;
        }
        LinkedDockComponent legacy = stack.get(ModDataComponents.LINKED_DOCK.get());
        return legacy != null ? LinkedHangarComponent.fromLegacy(legacy) : LinkedHangarComponent.EMPTY;
    }

    public static void setHangar(ItemStack stack, LinkedHangarComponent hangar) {
        if (hangar == null || hangar.isEmpty()) {
            stack.remove(ModDataComponents.LINKED_HANGAR.get());
            stack.remove(ModDataComponents.LINKED_DOCK.get());
            return;
        }
        stack.set(ModDataComponents.LINKED_HANGAR.get(), hangar);
        LinkedDockComponent activeDock = hangar.toActiveLinkedDock();
        if (activeDock != null) {
            stack.set(ModDataComponents.LINKED_DOCK.get(), activeDock);
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player != null && player.isShiftKeyDown()
                && level.mayInteract(player, pos)
                && level.getBlockEntity(pos) instanceof ChargingStationBlockEntity station) {
            if (!level.isClientSide) {
                if (!station.isAccessibleBy(player)) {
                    player.displayClientMessage(Component.translatable("message.ironman.remote_dock_unauthorized"), true);
                    return InteractionResult.FAIL;
                }
                if (station.getOwnerUuid() == null) {
                    station.setOwnerUuid(player.getUUID());
                }
                ItemStack stack = context.getItemInHand();
                LinkedHangarComponent current = getHangar(stack);
                String defaultLabel = inferDefaultLabel(station, current.docks().size() + 1);
                LinkedHangarComponent updated = current.withAddedOrUpdated(
                        level.dimension().location(), pos.immutable(), defaultLabel);
                if (updated == null) {
                    player.displayClientMessage(
                            Component.translatable("message.ironman.remote_hangar_full", LinkedHangarComponent.MAX_DOCKS),
                            true
                    );
                    return InteractionResult.FAIL;
                }
                setHangar(stack, updated);
                LinkedHangarComponent.DockEntry active = updated.getActiveEntry();
                String label = active != null ? active.displayLabel(updated.activeIndex()) : defaultLabel;
                level.playSound(null, pos, ModSounds.SUIT_POWER_UP.get(), SoundSource.BLOCKS, 0.85F, 1.55F);
                player.displayClientMessage(
                        Component.translatable("message.ironman.remote_linked_named",
                                label, updated.docks().size(), LinkedHangarComponent.MAX_DOCKS),
                        true
                );
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useOn(context);
    }

    private static String inferDefaultLabel(ChargingStationBlockEntity station, int nextNum) {
        ItemStack chest = station.getInventory().getStackInSlot(ChargingStationBlockEntity.SLOT_CHEST);
        if (chest.getItem() instanceof IronManArmorItem armor) {
            return LinkedHangarComponent.sanitizeLabel(armor.getSuitTier().getDisplayName().getString());
        }
        return "Dock #" + nextNum;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                int slot = hand == InteractionHand.OFF_HAND
                        ? Inventory.SLOT_OFFHAND
                        : sp.getInventory().selected;
                PacketDistributor.sendToPlayer(sp, new OpenHangarScreenPayload(slot));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        boolean ok = SuitDispatchHelper.dispatchFromRemote(player, stack);
        return ok
                ? InteractionResultHolder.sidedSuccess(stack, false)
                : InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
        LinkedHangarComponent hangar = getHangar(stack);
        if (hangar.isEmpty()) {
            tooltipComponents.add(Component.translatable("tooltip.ironman.remote_unlinked")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            LinkedHangarComponent.DockEntry active = hangar.getActiveEntry();
            if (active != null) {
                BlockPos p = active.pos();
                tooltipComponents.add(Component.translatable("tooltip.ironman.remote_hangar_active",
                                active.displayLabel(hangar.activeIndex()),
                                p.getX(), p.getY(), p.getZ(),
                                active.dimensionId().getPath(),
                                hangar.docks().size(),
                                LinkedHangarComponent.MAX_DOCKS)
                        .withStyle(ChatFormatting.AQUA));
            }
        }
        tooltipComponents.add(Component.translatable("tooltip.ironman.remote_use")
                .withStyle(ChatFormatting.GOLD));
    }
}
