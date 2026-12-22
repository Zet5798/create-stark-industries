package com.stark.ironman.suit.heavy;

import com.stark.ironman.item.armor.IronManSuitTier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Server-side event handler wiring Hulkbuster empty-hand Jackhammer Piston Arm punches
 * on entity attack and block strikes.
 */
public final class HeavyArmorEvents {
    private HeavyArmorEvents() {
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.isAlive()
                && !player.isSpectator()
                && player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()
                && HeavyCombatController.getHeavyChestTier(player).orElse(null) == IronManSuitTier.HULKBUSTER
                && HeavyCombatController.getChestComponent(player).hasInstalled(HeavyAttachmentType.HB_JACKHAMMER_ARM)) {
            HeavyCombatController.performJackhammerPunch(player, false);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START
                && event.getEntity() instanceof ServerPlayer player
                && player.isAlive()
                && !player.isSpectator()
                && (player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()
                        || com.stark.ironman.suit.combatmode.CombatModeController.isHoldingForm(
                                player, com.stark.ironman.suit.combatmode.ManifestedForm.HB_JACKHAMMER_FIST))
                && HeavyCombatController.getHeavyChestTier(player).orElse(null) == IronManSuitTier.HULKBUSTER
                && HeavyCombatController.getChestComponent(player).hasInstalled(HeavyAttachmentType.HB_JACKHAMMER_ARM)) {
            HeavyCombatController.performJackhammerPunch(player, false);
        }
    }
}
