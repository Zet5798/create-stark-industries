package com.stark.ironman.suit.combatmode;

import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.ManifestedShieldItem;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Event-driven anti-duplication, container safety, item-recovery, and native shield parry
 * handlers for Combat Mode manifested weapons & shields.
 */
public final class CombatModeEvents {
    private CombatModeEvents() {
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        if (CombatModeController.isManifestedStack(stack)) {
            event.setCanceled(true);
            Player player = event.getPlayer();
            if (!player.level().isClientSide) {
                CombatModeController.retractCombatMode(player);
            }
        }
    }

    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && !(event.getContainer() instanceof InventoryMenu)) {
            CombatModeController.retractCombatMode(player);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (CombatModeController.isManifestedStack(event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (CombatModeController.isManifestedStack(event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide) {
            // Run after cancellation checks, still before dropAllDeathLoot/LivingDropsEvent snapshots drops
            CombatModeController.retractForDeath(player);
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        event.getDrops().removeIf(itemEntity -> CombatModeController.isManifestedStack(itemEntity.getItem()));

        CombatModeAttachment state = player.getData(ModAttachments.COMBAT_MODE);
        if (!state.getStashedMain().isEmpty()) {
            ItemStack main = state.getStashedMain().copy();
            if (!CombatModeController.isManifestedStack(main)) {
                event.getDrops().add(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), main));
            }
        }
        if (!state.getStashedOffhand().isEmpty()) {
            ItemStack off = state.getStashedOffhand().copy();
            if (!CombatModeController.isManifestedStack(off)) {
                event.getDrops().add(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), off));
            }
        }
        state.clearState();
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        CombatModeController.retractOnLogout(event.getEntity());
    }

    @SubscribeEvent
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        LivingEntity entity = event.getEntity();
        ItemStack useItem = entity.getUseItem();
        if (!(useItem.getItem() instanceof ManifestedShieldItem shieldItem)) {
            return;
        }
        // Projected shields draw suit power rather than wearing down item durability
        event.setShieldDamage(0.0F);
        boolean isAegis = shieldItem.getForm() == ManifestedForm.AEGIS_SHIELD;
        int feCost = isAegis ? 240 : 160;
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(entity, EquipmentSlot.CHEST, feCost)) {
            event.setBlocked(false);
            if (entity instanceof Player p && !entity.level().isClientSide) {
                CombatModeController.retractCombatMode(p);
            }
            return;
        }

        if (isAegis && com.stark.ironman.entity.ProjectileCombatHelper.isDeflectableProjectile(event.getDamageSource().getDirectEntity())
                && event.getDamageSource().getDirectEntity() instanceof Projectile projectile) {
            Vec3 look = entity.getLookAngle().normalize();
            projectile.setOwner(entity);
            projectile.setDeltaMovement(look.scale(Math.max(1.35D, projectile.getDeltaMovement().length() * 1.15D)));
            projectile.hurtMarked = true;
        }

        if (entity.level() instanceof ServerLevel sl) {
            Vec3 front = entity.getEyePosition().add(entity.getLookAngle().scale(0.85D));
            sl.sendParticles(
                    isAegis ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.CRIT,
                    front.x, front.y - 0.15D, front.z,
                    12, 0.25D, 0.25D, 0.25D, 0.06D
            );
        }
        entity.level().playSound(null, entity.blockPosition(),
                isAegis ? ModSounds.SUIT_POWER_UP.get() : ModSounds.HELMET_TOGGLE.get(),
                entity.getSoundSource(), 0.75F, isAegis ? 1.5F : 0.9F);
    }
}
