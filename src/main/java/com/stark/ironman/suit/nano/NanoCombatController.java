package com.stark.ironman.suit.nano;

import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.entity.NanoCannonShellEntity;
import com.stark.ironman.entity.NanoHookEntity;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.network.NanoBeamPayload;
import com.stark.ironman.network.NanoStateSyncPayload;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModDataComponents;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.SuitCustomizationHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-authoritative gameplay & combat controller for all 9 Mark L Nanotech exclusive
 * Protection Pixel-inspired attachments. Strictly gated to {@link IronManSuitTier#NANOTECH}
 * chestplates and unlocked modules in {@link NanoAttachmentsComponent}.
 */
public final class NanoCombatController {
    private NanoCombatController() {
    }

    public static boolean hasNanotechChestplate(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof IronManArmorItem armor
                && armor.getType() == ArmorItem.Type.CHESTPLATE
                && armor.getSuitTier() == IronManSuitTier.NANOTECH;
    }

    public static NanoAttachmentsComponent getChestComponent(LivingEntity entity) {
        if (!hasNanotechChestplate(entity)) {
            return NanoAttachmentsComponent.EMPTY;
        }
        return entity.getItemBySlot(EquipmentSlot.CHEST)
                .getOrDefault(ModDataComponents.NANO_ATTACHMENTS.get(), NanoAttachmentsComponent.EMPTY);
    }

    public static List<NanoAttachmentType> getUnlockedOrdered(LivingEntity entity) {
        NanoAttachmentsComponent comp = getChestComponent(entity);
        List<NanoAttachmentType> list = new ArrayList<>();
        for (NanoAttachmentType type : NanoAttachmentType.values()) {
            if (comp.hasUnlocked(type)) {
                list.add(type);
            }
        }
        return list;
    }

    public static NanoAttachmentType getActiveAttachment(LivingEntity entity) {
        NanoAttachmentsComponent comp = getChestComponent(entity);
        NanoAttachmentType active = comp.getActiveType();
        if (active != null && comp.hasUnlocked(active)) {
            return active;
        }
        List<NanoAttachmentType> unlocked = getUnlockedOrdered(entity);
        return unlocked.isEmpty() ? null : unlocked.get(0);
    }

    public static double getFlightSpeedMultiplier(LivingEntity entity) {
        if (!com.stark.ironman.item.armor.IronManSuitHelper.hasFullSuit(entity, IronManSuitTier.NANOTECH)) {
            return 1.0D;
        }
        NanoAttachmentsComponent comp = getChestComponent(entity);
        NanoStateAttachment state = entity.getData(ModAttachments.NANO_STATE);
        if (state.isWingsDeployed() && comp.hasUnlocked(NanoAttachmentType.NANO_WINGS)) {
            return 1.25D;
        }
        return 1.0D;
    }

    public static boolean areDisplacerSentriesDeployed(LivingEntity entity) {
        if (!hasNanotechChestplate(entity)) {
            return false;
        }
        return entity.getData(ModAttachments.NANO_STATE).isSentriesDeployed()
                && getChestComponent(entity).hasUnlocked(NanoAttachmentType.DISPLACER_SENTRIES);
    }

    public static boolean isIntegratedShieldBlocking(LivingEntity entity) {
        if (!hasNanotechChestplate(entity)) {
            return false;
        }
        if (entity.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof com.stark.ironman.item.ManifestedShieldItem
                || (entity instanceof Player p && com.stark.ironman.suit.combatmode.CombatModeController.isCombatModeActive(p))
                || !entity.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
            return false;
        }
        NanoStateAttachment state = entity.getData(ModAttachments.NANO_STATE);
        if (!state.isShieldBlocking()) {
            return false;
        }
        NanoAttachmentType active = getActiveAttachment(entity);
        return active == NanoAttachmentType.BLADE_BUCKLER || active == NanoAttachmentType.AEGIS_SHIELD;
    }

    public static void handleSelectAttachment(Player player, String attachmentId) {
        if (player == null || player.level().isClientSide || !player.isAlive() || player.isSpectator() || !hasNanotechChestplate(player)) {
            return;
        }
        NanoAttachmentType target = NanoAttachmentType.byId(attachmentId);
        if (target == null) {
            return;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        NanoAttachmentsComponent comp = chest.getOrDefault(
                ModDataComponents.NANO_ATTACHMENTS.get(), NanoAttachmentsComponent.EMPTY);
        if (!comp.hasUnlocked(target) || comp.getActiveType() == target) {
            return;
        }
        chest.set(ModDataComponents.NANO_ATTACHMENTS.get(), comp.withActive(target));
        NanoStateAttachment state = player.getData(ModAttachments.NANO_STATE);
        if (target != NanoAttachmentType.BLADE_BUCKLER && target != NanoAttachmentType.AEGIS_SHIELD) {
            state.setShieldBlocking(false);
        }
        if (target != NanoAttachmentType.AEGIS_SHIELD && state.isAegisActive()) {
            state.setAegisActive(false);
            state.setAegisRegenTimer(0);
        }
        // If already in Suit Combat Mode, seamlessly morph held projection (or exit cleanly for back systems)
        if (com.stark.ironman.suit.combatmode.CombatModeController.isCombatModeActive(player)) {
            if (com.stark.ironman.suit.combatmode.ManifestedForm.fromNano(target) != null
                    || target == NanoAttachmentType.AEGIS_SHIELD) {
                if (target == NanoAttachmentType.AEGIS_SHIELD
                        && !state.isAegisActive()
                        && !toggleAegis(player, state, true)) {
                    com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(player);
                    if (player instanceof ServerPlayer sp) {
                        syncNow(sp, state);
                    }
                    return;
                }
                com.stark.ironman.suit.combatmode.CombatModeController.engageNanoMode(player, target);
            } else {
                com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(player);
            }
        }
        if (player instanceof ServerPlayer sp) {
            syncNow(sp, state);
        }
    }

    public static void setShieldBlocking(ServerPlayer player, boolean blocking) {
        NanoStateAttachment state = player.getData(ModAttachments.NANO_STATE);
        if (!blocking || !player.isAlive() || player.isSpectator()
                || player.containerMenu != player.inventoryMenu
                || player.isSprinting()
                || !hasNanotechChestplate(player)
                || !player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()
                || player.getItemInHand(InteractionHand.OFF_HAND).getItem() instanceof com.stark.ironman.item.ManifestedShieldItem
                || com.stark.ironman.suit.combatmode.CombatModeController.isCombatModeActive(player)) {
            state.setShieldBlocking(false);
            return;
        }
        NanoAttachmentType active = getActiveAttachment(player);
        boolean canShield = active == NanoAttachmentType.BLADE_BUCKLER || active == NanoAttachmentType.AEGIS_SHIELD;
        state.setShieldBlocking(canShield);
    }

    public static void handleUseOrToggle(ServerPlayer player, boolean sneaking) {
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu) {
            return;
        }
        if (!hasNanotechChestplate(player)) {
            player.displayClientMessage(Component.translatable("message.ironman.nano_attach_requires_mark_l"), true);
            return;
        }
        NanoAttachmentType active = getActiveAttachment(player);
        if (active == null) {
            player.displayClientMessage(Component.translatable("message.ironman.nano_no_attachments"), true);
            return;
        }

        // Combat Mode (held/offhand weapons & shields): first Z deploys, Sneak+Z holsters (Z also toggles shields!)
        boolean hasHandForm = com.stark.ironman.suit.combatmode.ManifestedForm.fromNano(active) != null
                || active == NanoAttachmentType.AEGIS_SHIELD;
        if (hasHandForm) {
            String key = "nano:" + active.getId();
            if (sneaking && com.stark.ironman.suit.combatmode.CombatModeController.isCombatModeActive(player)) {
                com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(player);
                if (active == NanoAttachmentType.AEGIS_SHIELD && player.getData(ModAttachments.NANO_STATE).isAegisActive()) {
                    toggleAegis(player, player.getData(ModAttachments.NANO_STATE), false);
                }
                return;
            }
            if (!com.stark.ironman.suit.combatmode.CombatModeController.isModeDeployed(player, key)) {
                if (active == NanoAttachmentType.AEGIS_SHIELD
                        && !toggleAegis(player, player.getData(ModAttachments.NANO_STATE), true)) {
                    return;
                }
                com.stark.ironman.suit.combatmode.CombatModeController.engageNanoMode(player, active);
                return;
            }
            if (active == NanoAttachmentType.BLADE_BUCKLER || active == NanoAttachmentType.AEGIS_SHIELD) {
                com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(player);
                if (active == NanoAttachmentType.AEGIS_SHIELD && player.getData(ModAttachments.NANO_STATE).isAegisActive()) {
                    toggleAegis(player, player.getData(ModAttachments.NANO_STATE), false);
                }
                return;
            }
        }

        NanoStateAttachment state = player.getData(ModAttachments.NANO_STATE);
        if (active == NanoAttachmentType.HOOK_CANNON && state.getHookEntityId() >= 0) {
            fireHookCannon(player, state);
            return;
        }
        if (active.isInstantTrigger() && state.getAttachmentCooldown() > 0) {
            return;
        }

        if (!SuitEnergyHelper.hasSuitPower(player, IronManConfig.scaleNanoEnergy(active.getEnergyCost()))) {
            player.displayClientMessage(Component.translatable("message.ironman.insufficient_energy"), true);
            return;
        }

        switch (active) {
            case NANO_WINGS -> toggleWings(player, state);
            case DISPLACER_SENTRIES -> toggleSentries(player, state);
            case AEGIS_SHIELD -> toggleAegis(player, state, !state.isAegisActive());
            case HEAT_PULSE_THRUSTERS -> fireHeatPulseThrusters(player, state);
            case HOOK_CANNON -> fireHookCannon(player, state);
            case CANNON_ARM -> fireCannonArm(player, state, false);
            case MEGA_CANNON -> fireCannonArm(player, state, true);
            case ZERO_CANNON -> fireZeroCannon(player, state);
            case BLADE_BUCKLER -> performBladeSlash(player);
        }
    }

    public static boolean triggerCannonFromHand(ServerPlayer player, boolean mega) {
        NanoAttachmentType type = mega ? NanoAttachmentType.MEGA_CANNON : NanoAttachmentType.CANNON_ARM;
        if (!hasNanotechChestplate(player) || !getChestComponent(player).hasUnlocked(type)) {
            return false;
        }
        NanoStateAttachment state = player.getData(ModAttachments.NANO_STATE);
        if (state.getAttachmentCooldown() > 0) {
            return false;
        }
        return fireCannonArm(player, state, mega);
    }

    public static boolean triggerZeroCannonFromHand(ServerPlayer player) {
        if (!hasNanotechChestplate(player) || !getChestComponent(player).hasUnlocked(NanoAttachmentType.ZERO_CANNON)) {
            return false;
        }
        NanoStateAttachment state = player.getData(ModAttachments.NANO_STATE);
        if (state.getAttachmentCooldown() > 0) {
            return false;
        }
        return fireZeroCannon(player, state);
    }

    public static boolean triggerHookCannonFromHand(ServerPlayer player) {
        if (!hasNanotechChestplate(player) || !getChestComponent(player).hasUnlocked(NanoAttachmentType.HOOK_CANNON)) {
            return false;
        }
        NanoStateAttachment state = player.getData(ModAttachments.NANO_STATE);
        if (state.getAttachmentCooldown() > 0 && state.getHookEntityId() < 0) {
            return false;
        }
        return fireHookCannon(player, state);
    }

    private static void toggleWings(ServerPlayer player, NanoStateAttachment state) {
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                IronManConfig.scaleNanoEnergy(NanoAttachmentType.NANO_WINGS.getEnergyCost()))) {
            return;
        }
        boolean next = !state.isWingsDeployed();
        state.setWingsDeployed(next);
        state.startCooldown(IronManConfig.scaleNanoCooldown(NanoAttachmentType.NANO_WINGS.getCooldownTicks()));
        player.level().playSound(null, player.blockPosition(), ModSounds.HELMET_TOGGLE.get(),
                player.getSoundSource(), 0.75F, next ? 1.35F : 0.85F);
        player.displayClientMessage(Component.translatable(
                next ? "message.ironman.nano_wings_deployed" : "message.ironman.nano_wings_retracted"), true);
        if (next) {
            com.stark.ironman.suit.JarvisVoiceController.onNanoWingsDeployed(player);
        }
        syncNow(player, state);
    }

    private static void toggleSentries(ServerPlayer player, NanoStateAttachment state) {
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                IronManConfig.scaleNanoEnergy(NanoAttachmentType.DISPLACER_SENTRIES.getEnergyCost()))) {
            return;
        }
        boolean next = !state.isSentriesDeployed();
        state.setSentriesDeployed(next);
        state.startCooldown(IronManConfig.scaleNanoCooldown(NanoAttachmentType.DISPLACER_SENTRIES.getCooldownTicks()));
        player.level().playSound(null, player.blockPosition(), ModSounds.SUIT_POWER_UP.get(),
                player.getSoundSource(), 0.75F, next ? 1.45F : 0.75F);
        player.displayClientMessage(Component.translatable(
                next ? "message.ironman.nano_sentries_deployed" : "message.ironman.nano_sentries_retracted"), true);
        if (next) {
            com.stark.ironman.suit.JarvisVoiceController.onNanoSentriesDeployed(player);
        }
        syncNow(player, state);
    }

    private static boolean toggleAegis(Player player, NanoStateAttachment state, boolean targetState) {
        if (state.isAegisActive() == targetState) {
            return true;
        }
        if (targetState && state.getAttachmentCooldown() > 0) {
            return false;
        }
        if (targetState && !SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                IronManConfig.scaleNanoEnergy(NanoAttachmentType.AEGIS_SHIELD.getEnergyCost()))) {
            player.displayClientMessage(Component.translatable("message.ironman.insufficient_energy"), true);
            return false;
        }
        state.setAegisActive(targetState);
        state.setAegisRegenTimer(0);
        if (targetState && player.getAbsorptionAmount() < 8.0F) {
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1, false, false, true));
        }
        state.startCooldown(IronManConfig.scaleNanoCooldown(NanoAttachmentType.AEGIS_SHIELD.getCooldownTicks()));
        player.level().playSound(null, player.blockPosition(), ModSounds.SUIT_POWER_UP.get(),
                player.getSoundSource(), 0.85F, targetState ? 1.25F : 0.65F);
        player.displayClientMessage(Component.translatable(
                targetState ? "message.ironman.nano_aegis_enabled" : "message.ironman.nano_aegis_disabled"), true);
        if (player instanceof ServerPlayer sp) {
            if (targetState) {
                com.stark.ironman.suit.JarvisVoiceController.onNanoModeEngaged(sp, NanoAttachmentType.AEGIS_SHIELD);
            }
            syncNow(sp, state);
        }
        return true;
    }

    private static void fireHeatPulseThrusters(ServerPlayer player, NanoStateAttachment state) {
        NanoAttachmentType type = NanoAttachmentType.HEAT_PULSE_THRUSTERS;
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                IronManConfig.scaleNanoEnergy(type.getEnergyCost()))) {
            return;
        }
        Vec3 origin = player.position().add(0.0D, 0.8D, 0.0D);
        Vec3 look = player.getLookAngle().normalize();
        Vec3 impulse = player.isShiftKeyDown()
                ? look.scale(-0.95D).add(0.0D, 0.45D, 0.0D)
                : look.scale(1.62D).add(0.0D, 0.28D, 0.0D);
        player.setDeltaMovement(impulse);
        player.resetFallDistance();
        player.hurtMarked = true;

        float mult = SuitCustomizationHelper.getWeaponDamageMultiplier(player) * IronManConfig.getNanoDamageScale();
        AABB blastBox = player.getBoundingBox().inflate(4.0D);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, blastBox)) {
            if (target == player || !target.isAlive() || target.isSpectator() || player.isAlliedTo(target)) {
                continue;
            }
            if (target.hurt(player.damageSources().playerAttack(player), 6.5F * mult)) {
                target.igniteForSeconds(4.0F);
                Vec3 away = target.position().subtract(player.position());
                Vec3 push = away.lengthSqr() > 0.01D ? away.normalize().scale(1.25D) : new Vec3(0.0D, 0.6D, 0.0D);
                target.push(push.x, 0.45D, push.z);
                target.hurtMarked = true;
            }
        }

        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new NanoBeamPayload(
                NanoBeamPayload.VFX_HEAT_PULSE, origin.x, origin.y, origin.z,
                origin.x, origin.y, origin.z, player.getId()));
        if (player.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.FLAME, origin.x, origin.y, origin.z, 34, 0.7D, 0.4D, 0.7D, 0.14D);
        }
        player.level().playSound(null, player.blockPosition(), ModSounds.GROUND_POUND_IMPACT.get(),
                player.getSoundSource(), 0.9F, 1.35F);

        state.startCooldown(IronManConfig.scaleNanoCooldown(type.getCooldownTicks()));
        syncNow(player, state);
    }

    private static boolean fireHookCannon(ServerPlayer player, NanoStateAttachment state) {
        // Toggle-retract active grapple hook if still flying/anchored
        if (state.getHookEntityId() >= 0) {
            Entity existing = player.level().getEntity(state.getHookEntityId());
            if (existing instanceof NanoHookEntity) {
                existing.discard();
            }
            state.setHookEntityId(-1);
            syncNow(player, state);
            return true;
        }
        NanoAttachmentType type = NanoAttachmentType.HOOK_CANNON;
        int energyCost = IronManConfig.scaleNanoEnergy(type.getEnergyCost());
        if (!SuitEnergyHelper.hasSuitPower(player, energyCost)) {
            return false;
        }
        Vec3 look = player.getLookAngle().normalize();
        Vec3 spawnPos = getArmMuzzlePos(player, look);
        NanoHookEntity hook = new NanoHookEntity(player.level(), player);
        hook.setPos(spawnPos);
        hook.setDeltaMovement(look.scale(2.55D));
        if (!player.level().addFreshEntity(hook)) {
            return false;
        }
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST, energyCost)) {
            hook.discard();
            return false;
        }
        state.setHookEntityId(hook.getId());
        state.triggerCannonFlash(6);
        state.startCooldown(IronManConfig.scaleNanoCooldown(type.getCooldownTicks()));

        player.level().playSound(null, player.blockPosition(), ModSounds.REPULSOR_FIRE.get(),
                player.getSoundSource(), 0.6F, 1.55F);
        syncNow(player, state);
        return true;
    }

    private static boolean fireCannonArm(ServerPlayer player, NanoStateAttachment state, boolean mega) {
        NanoAttachmentType type = mega ? NanoAttachmentType.MEGA_CANNON : NanoAttachmentType.CANNON_ARM;
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                IronManConfig.scaleNanoEnergy(type.getEnergyCost()))) {
            return false;
        }

        Vec3 look = player.getLookAngle().normalize();
        Vec3 muzzle = getArmMuzzlePos(player, look);
        boolean sentriesBoost = areDisplacerSentriesDeployed(player);
        float mult = SuitCustomizationHelper.getWeaponDamageMultiplier(player)
                * IronManConfig.getNanoDamageScale()
                * (sentriesBoost ? 1.45F : 1.0F);
        int kind = mega ? NanoCannonShellEntity.KIND_MEGA : NanoCannonShellEntity.KIND_MICRO;
        float dmg = (mega ? 26.0F : 12.5F) * mult;
        float radius = mega ? (sentriesBoost ? 5.2F : 4.2F) : 2.6F;

        NanoCannonShellEntity shell = new NanoCannonShellEntity(player.level(), player, kind, dmg, radius);
        shell.setPos(muzzle);
        shell.setDeltaMovement(look.scale(mega ? 2.05D : 2.45D));
        player.level().addFreshEntity(shell);

        if (mega) {
            state.triggerMegaCannon(18);
            Vec3 endBeam = muzzle.add(look.scale(18.0D));
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new NanoBeamPayload(
                    NanoBeamPayload.VFX_MEGA_CANNON, muzzle.x, muzzle.y, muzzle.z,
                    endBeam.x, endBeam.y, endBeam.z, player.getId()));
            // Heavy weapon recoil impulse
            Vec3 recoil = look.scale(-0.26D);
            player.push(recoil.x, 0.04D, recoil.z);
            player.hurtMarked = true;
            player.level().playSound(null, player.blockPosition(), ModSounds.UNIBEAM_FIRE.get(),
                    player.getSoundSource(), 1.15F, 0.85F);
        } else {
            state.triggerCannonFlash(8);
            player.level().playSound(null, player.blockPosition(), ModSounds.REPULSOR_FIRE.get(),
                    player.getSoundSource(), 0.9F, 0.72F);
        }

        if (sentriesBoost) {
            broadcastSentryConvergence(player, muzzle.add(look.scale(2.2D)));
        }

        state.startCooldown(IronManConfig.scaleNanoCooldown(type.getCooldownTicks()));
        syncNow(player, state);
        return true;
    }

    private static boolean fireZeroCannon(ServerPlayer player, NanoStateAttachment state) {
        NanoAttachmentType type = NanoAttachmentType.ZERO_CANNON;
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                IronManConfig.scaleNanoEnergy(type.getEnergyCost()))) {
            return false;
        }

        Vec3 look = player.getLookAngle().normalize();
        Vec3 muzzle = getArmMuzzlePos(player, look);
        float mult = SuitCustomizationHelper.getWeaponDamageMultiplier(player) * IronManConfig.getNanoDamageScale();
        NanoCannonShellEntity zero = new NanoCannonShellEntity(
                player.level(), player, NanoCannonShellEntity.KIND_ZERO, 14.0F * mult, 3.6F);
        zero.setPos(muzzle);
        zero.setDeltaMovement(look.scale(2.15D));
        player.level().addFreshEntity(zero);

        state.triggerCannonFlash(12);
        state.startCooldown(IronManConfig.scaleNanoCooldown(type.getCooldownTicks()));
        player.level().playSound(null, player.blockPosition(), ModSounds.SUIT_POWER_UP.get(),
                player.getSoundSource(), 0.9F, 0.65F);
        syncNow(player, state);
        return true;
    }

    public static void performBladeSlash(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.containerMenu != player.inventoryMenu
                || !hasNanotechChestplate(player)) {
            return;
        }
        NanoAttachmentType active = getActiveAttachment(player);
        if (active != NanoAttachmentType.BLADE_BUCKLER
                || !getChestComponent(player).hasUnlocked(NanoAttachmentType.BLADE_BUCKLER)) {
            return;
        }
        if (!player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()
                && !com.stark.ironman.suit.combatmode.CombatModeController.isHoldingForm(
                        player, com.stark.ironman.suit.combatmode.ManifestedForm.NANO_BLADE)) {
            return;
        }
        NanoStateAttachment state = player.getData(ModAttachments.NANO_STATE);
        if (state.getBladeSwingTicks() > 3) {
            return;
        }
        if (!SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                IronManConfig.scaleNanoEnergy(NanoAttachmentType.BLADE_BUCKLER.getEnergyCost()))) {
            player.displayClientMessage(Component.translatable("message.ironman.insufficient_energy"), true);
            return;
        }

        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();
        float dmg = 16.0F * SuitCustomizationHelper.getWeaponDamageMultiplier(player) * IronManConfig.getNanoDamageScale();
        AABB sweep = player.getBoundingBox().expandTowards(look.scale(3.6D)).inflate(1.6D);

        int hits = 0;
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, sweep)) {
            if (target == player || !target.isAlive() || target.isSpectator() || player.isAlliedTo(target)) {
                continue;
            }
            Vec3 toTarget = target.getBoundingBox().getCenter().subtract(eye);
            if (toTarget.lengthSqr() > 4.2D * 4.2D) {
                continue;
            }
            if (toTarget.lengthSqr() > 0.01D && toTarget.normalize().dot(look) < 0.15D) {
                continue;
            }
            if (target.hurt(player.damageSources().playerAttack(player), dmg)) {
                Vec3 push = look.scale(0.65D);
                target.push(push.x, 0.24D, push.z);
                target.hurtMarked = true;
                hits++;
            }
        }

        state.triggerBladeSwing(10);
        Vec3 arcTip = eye.add(look.scale(2.4D));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new NanoBeamPayload(
                NanoBeamPayload.VFX_NANO_SLASH, eye.x, eye.y - 0.15D, eye.z,
                arcTip.x, arcTip.y, arcTip.z, player.getId()));
        player.level().playSound(null, player.blockPosition(), ModSounds.REPULSOR_FIRE.get(),
                player.getSoundSource(), 0.75F, hits > 0 ? 1.8F : 1.45F);
        syncNow(player, state);
    }

    public static void broadcastSentryConvergence(LivingEntity owner, Vec3 targetPoint) {
        if (owner instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(sp, new NanoBeamPayload(
                    NanoBeamPayload.VFX_SENTRY_CONVERGE,
                    sp.getX(), sp.getY() + 1.2D, sp.getZ(),
                    targetPoint.x, targetPoint.y, targetPoint.z,
                    sp.getId()
            ));
        }
    }

    public static void tickPlayerNanoSystems(Player player) {
        if (player.level().isClientSide) {
            NanoStateAttachment state = player.getData(ModAttachments.NANO_STATE);
            state.tickTimers();
            return;
        }

        NanoStateAttachment state = player.getData(ModAttachments.NANO_STATE);
        if (!hasNanotechChestplate(player)) {
            state.resetOnUnequip();
            state.tickTimers();
            return;
        }

        NanoAttachmentsComponent comp = getChestComponent(player);
        int zeroBefore = state.getZeroStasisTicks();
        int zeroTargetId = state.getZeroStasisTargetId();

        // Zero-Point Stasis / Gravity suspension and final downward slam
        if (zeroBefore > 0 && zeroTargetId >= 0) {
            tickZeroPointStasis(player, state, zeroTargetId, zeroBefore);
        }

        state.tickTimers();

        // Validate deployed toggles stay unlocked & powered
        if (state.isWingsDeployed()) {
            if (!comp.hasUnlocked(NanoAttachmentType.NANO_WINGS)
                    || (player.tickCount % 4 == 0 && !SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                    IronManConfig.scaleNanoEnergy(48)))) {
                state.setWingsDeployed(false);
            }
        }

        if (state.isSentriesDeployed()) {
            if (!comp.hasUnlocked(NanoAttachmentType.DISPLACER_SENTRIES)
                    || (player.tickCount % 4 == 0 && !SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                    IronManConfig.scaleNanoEnergy(60)))) {
                state.setSentriesDeployed(false);
            } else {
                tickSentryProximityPulse(player, state);
            }
        }

        if (state.isShieldBlocking() && (!isIntegratedShieldBlocking(player)
                || player.isSprinting()
                || player.containerMenu != player.inventoryMenu
                || !player.isAlive()
                || player.isSpectator())) {
            state.setShieldBlocking(false);
        }

        if (state.isAegisActive()) {
            if (!comp.hasUnlocked(NanoAttachmentType.AEGIS_SHIELD)
                    || (player.tickCount % 10 == 0 && !SuitEnergyHelper.consumePieceOrSuitEnergy(player, EquipmentSlot.CHEST,
                    IronManConfig.scaleNanoEnergy(80)))) {
                state.setAegisActive(false);
                if (player instanceof ServerPlayer sp
                        && com.stark.ironman.suit.combatmode.CombatModeController.isModeDeployed(sp, "nano:aegis_shield")) {
                    com.stark.ironman.suit.combatmode.CombatModeController.retractCombatMode(sp);
                }
            } else {
                int timer = state.getAegisRegenTimer() + 1;
                if (timer >= 80) {
                    timer = 0;
                    if (player.getAbsorptionAmount() < 8.0F) {
                        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 220, 1, false, false, true));
                    }
                }
                state.setAegisRegenTimer(timer);
            }
        }
    }

    private static void tickZeroPointStasis(Player owner, NanoStateAttachment state, int targetId, int ticksLeft) {
        Entity target = owner.level().getEntity(targetId);
        if (!(target instanceof LivingEntity living) || !living.isAlive()) {
            state.setZeroStasis(-1, 0);
            return;
        }

        if (ticksLeft == 1) {
            // Final Gravity Slam downward
            living.setDeltaMovement(0.0D, -1.75D, 0.0D);
            living.hurtMarked = true;
            float slamDmg = 18.0F * SuitCustomizationHelper.getWeaponDamageMultiplier(owner) * IronManConfig.getNanoDamageScale();
            living.hurt(owner.damageSources().playerAttack(owner), slamDmg);
            if (owner.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.EXPLOSION, living.getX(), living.getY() + 0.3D, living.getZ(),
                        2, 0.3D, 0.2D, 0.3D, 0.05D);
            }
            owner.level().playSound(null, living.blockPosition(), ModSounds.GROUND_POUND_IMPACT.get(),
                    owner.getSoundSource(), 1.0F, 0.72F);
        } else {
            // Suspend target nearly motionless in zero-point stasis field
            double targetVy = living.onGround() ? 0.14D : 0.035D;
            living.setDeltaMovement(0.0D, targetVy, 0.0D);
            living.resetFallDistance();
            living.hurtMarked = true;
            if (ticksLeft % 6 == 0 && owner instanceof ServerPlayer sp) {
                PacketDistributor.sendToPlayersTrackingEntityAndSelf(sp, new NanoBeamPayload(
                        NanoBeamPayload.VFX_ZERO_STASIS,
                        sp.getX(), sp.getY() + 1.2D, sp.getZ(),
                        living.getX(), living.getY() + living.getBbHeight() * 0.5D, living.getZ(),
                        living.getId()
                ));
            }
        }
    }

    private static void tickSentryProximityPulse(Player player, NanoStateAttachment state) {
        int pulse = state.getSentryPulseTimer() + 1;
        if (pulse < 26) {
            state.setSentryPulseTimer(pulse);
            return;
        }
        state.setSentryPulseTimer(0);

        AABB guard = player.getBoundingBox().inflate(2.5D);
        for (LivingEntity mob : player.level().getEntitiesOfClass(LivingEntity.class, guard)) {
            if (mob == player || !mob.isAlive() || !(mob instanceof Enemy)) {
                continue;
            }
            Vec3 away = mob.position().subtract(player.position());
            Vec3 push = away.lengthSqr() > 0.01D ? away.normalize().scale(0.85D) : new Vec3(0.5D, 0.25D, 0.0D);
            mob.hurt(player.damageSources().indirectMagic(player, player), 3.0F * IronManConfig.getNanoDamageScale());
            mob.push(push.x, 0.28D, push.z);
            mob.hurtMarked = true;
            broadcastSentryConvergence(player, mob.getBoundingBox().getCenter());
            break;
        }
    }

    private static Vec3 getArmMuzzlePos(LivingEntity entity, Vec3 look) {
        Vec3 right = look.cross(new Vec3(0.0D, 1.0D, 0.0D));
        Vec3 rightNorm = right.lengthSqr() > 0.001D ? right.normalize() : new Vec3(1.0D, 0.0D, 0.0D);
        return entity.getEyePosition()
                .add(look.scale(0.85D))
                .add(rightNorm.scale(0.32D))
                .add(0.0D, -0.22D, 0.0D);
    }

    public static void syncNow(ServerPlayer player, NanoStateAttachment state) {
        state.consumeDirty();
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(
                player, NanoStateSyncPayload.fromEntity(player, state));
    }
}
