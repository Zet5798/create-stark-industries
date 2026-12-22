package com.stark.ironman.event;

import com.stark.ironman.IronManMod;
import com.stark.ironman.energy.SuitEnergyHelper;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitHelper;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.suit.SuitCustomizationHelper;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Optional;

/**
 * Handles common armor equipment events such as full-set stat/mobility buffs,
 * energy-aware fall-damage attenuation, full-set Hulkbuster mech scaling, and suit role perks.
 */
public final class IronManArmorEvents {
    private static final ResourceLocation SUIT_SPEED_ID = IronManMod.id("full_suit_movement_speed");
    private static final ResourceLocation SUIT_JUMP_ID = IronManMod.id("full_suit_jump_strength");
    private static final ResourceLocation SUIT_STEP_ID = IronManMod.id("full_suit_step_height");
    private static final ResourceLocation SUIT_SAFE_FALL_ID = IronManMod.id("full_suit_safe_fall");
    private static final ResourceLocation HB_MAX_HEALTH_ID = IronManMod.id("hulkbuster_max_health");
    private static final ResourceLocation HB_ATTACK_DAMAGE_ID = IronManMod.id("hulkbuster_attack_damage");
    private static final ResourceLocation HB_SCALE_ID = IronManMod.id("hulkbuster_scale");
    private static final ResourceLocation HB_STEP_ID = IronManMod.id("hulkbuster_step_height");
    private static final ResourceLocation HB_BLOCK_REACH_ID = IronManMod.id("hulkbuster_block_reach");
    private static final ResourceLocation HB_ENTITY_REACH_ID = IronManMod.id("hulkbuster_entity_reach");
    private static final ResourceLocation HB_SAFE_FALL_ID = IronManMod.id("hulkbuster_safe_fall");
    private static final ResourceLocation HB_KNOCKBACK_RES_ID = IronManMod.id("hulkbuster_knockback_resistance");
    private static final ResourceLocation HB_ATTACK_KB_ID = IronManMod.id("hulkbuster_attack_knockback");

    private IronManArmorEvents() {
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.getData(ModAttachments.SUIT_STATE).isGroundPounding()) {
            event.setDamageMultiplier(0.0F);
            event.setCanceled(true);
            return;
        }
        float baseReduction = IronManSuitHelper.getFallDamageReduction(entity);
        if (baseReduction <= 0.0F) {
            return;
        }

        Optional<IronManSuitTier> bootsTier = IronManSuitHelper.getPieceTier(entity, EquipmentSlot.FEET);
        if (bootsTier.isPresent() && bootsTier.get().getStage() >= 2) {
            // Powered and Advanced boots negate fall damage completely while energized
            int cost = Math.min(1_000, Math.max(50, Math.round(event.getDistance() * 35.0F)));
            if (SuitEnergyHelper.consumePieceOrSuitEnergy(entity, EquipmentSlot.FEET, cost)) {
                event.setDamageMultiplier(0.0F);
                event.setCanceled(true);
            }
            return;
        }

        // Prototype mechanical shock absorption still cushions 50% of fall impact
        if (baseReduction >= 1.0F) {
            event.setDamageMultiplier(0.0F);
            event.setCanceled(true);
        } else {
            event.setDamageMultiplier(event.getDamageMultiplier() * (1.0F - baseReduction));
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && event.getSlot().isArmor()) {
            syncSuitSetModifiers(entity);
            if (event.getSlot() == EquipmentSlot.CHEST
                    && event.getTo().getItem() instanceof IronManArmorItem chestArmor
                    && chestArmor.getSuitTier() == IronManSuitTier.NANOTECH) {
                entity.getData(ModAttachments.SUIT_STATE).triggerSuitDeploy(18);
            }
        }

        if (event.getSlot().isArmor()
                && event.getFrom().getItem() instanceof IronManArmorItem
                && IronManSuitHelper.getFullSuitTier(entity).isEmpty()) {
            MobEffectInstance nv = entity.getEffect(MobEffects.NIGHT_VISION);
            // Clear ambient suit night vision immediately once a full set is no longer worn
            if (nv != null && nv.isAmbient() && !nv.showIcon() && nv.getDuration() <= 260) {
                entity.removeEffect(MobEffects.NIGHT_VISION);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof LivingEntity living) {
            syncSuitSetModifiers(living);
        }
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) {
            return;
        }

        // 1. Mark I Prototype (Full 4/4 Set): Industrial blast & thermal plating (-45% explosion/fire damage)
        if ((event.getSource().is(DamageTypeTags.IS_EXPLOSION) || event.getSource().is(DamageTypeTags.IS_FIRE))
                && IronManSuitHelper.hasFullSuit(victim, IronManSuitTier.PROTOTYPE)) {
            event.setAmount(event.getAmount() * 0.55F);
        }

        // 2. Full Hulkbuster: Fire & lava immunity while energized
        if (event.getSource().is(DamageTypeTags.IS_FIRE)
                && IronManSuitHelper.hasFullSuit(victim, IronManSuitTier.HULKBUSTER)
                && SuitEnergyHelper.hasSuitPower(victim, 10)) {
            victim.clearFire();
            event.setCanceled(true);
            return;
        }

        // 3. War Machine (Full 4/4 Set): +25% anti-armor ballistic penetration against armored targets
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && victim.getArmorValue() > 0
                && IronManSuitHelper.hasFullSuit(attacker, IronManSuitTier.WAR_MACHINE)) {
            event.setAmount(event.getAmount() * 1.25F);
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        var player = event.getEntity();
        if (IronManSuitHelper.hasFullSuit(player, IronManSuitTier.PROTOTYPE)) {
            event.setNewSpeed(event.getNewSpeed() * 1.25F);
        }
    }

    @SubscribeEvent
    public static void onLivingVisibility(LivingEvent.LivingVisibilityEvent event) {
        LivingEntity entity = event.getEntity();
        if (IronManSuitHelper.hasFullSuit(entity, IronManSuitTier.MARK_V)) {
            event.modifyVisibility(0.62D);
        }
    }

    /**
     * Synchronizes all full-set armor attribute buffs (mobility, jump, step, safe fall,
     * and full 4/4 Hulkbuster health, melee, reach, scale, and siege knockback resistance).
     */
    public static void syncSuitSetModifiers(LivingEntity entity) {
        Optional<IronManSuitTier> fullTierOpt = IronManSuitHelper.getFullSuitTier(entity);
        boolean fullSuit = fullTierOpt.isPresent();
        IronManSuitTier fullTier = fullTierOpt.orElse(IronManSuitTier.PROTOTYPE);

        double moveUpgrade = fullSuit
                ? SuitCustomizationHelper.getMovementUpgradeBonus(entity.getItemBySlot(EquipmentSlot.LEGS))
                : 0.0D;
        double safeFallBonus = fullTier == IronManSuitTier.PROTOTYPE ? 3.0D : 12.0D;

        setTransientModifier(entity, Attributes.MOVEMENT_SPEED, SUIT_SPEED_ID,
                fullTier.getMovementSpeedBonus() + moveUpgrade, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, fullSuit);
        setTransientModifier(entity, Attributes.JUMP_STRENGTH, SUIT_JUMP_ID,
                fullTier.getJumpStrengthBonus() + moveUpgrade * 0.25D, AttributeModifier.Operation.ADD_VALUE, fullSuit);
        setTransientModifier(entity, Attributes.STEP_HEIGHT, SUIT_STEP_ID,
                fullTier.getStepHeightBonus(), AttributeModifier.Operation.ADD_VALUE, fullSuit && fullTier.getStepHeightBonus() > 0.0F);
        setTransientModifier(entity, Attributes.SAFE_FALL_DISTANCE, SUIT_SAFE_FALL_ID,
                safeFallBonus, AttributeModifier.Operation.ADD_VALUE, fullSuit);

        boolean hulkbuster = IronManSuitHelper.hasFullSuit(entity, IronManSuitTier.HULKBUSTER);
        boolean healthChanged = setTransientModifier(entity, Attributes.MAX_HEALTH, HB_MAX_HEALTH_ID,
                6.0D, AttributeModifier.Operation.ADD_VALUE, hulkbuster);
        setTransientModifier(entity, Attributes.ATTACK_DAMAGE, HB_ATTACK_DAMAGE_ID,
                4.0D, AttributeModifier.Operation.ADD_VALUE, hulkbuster);
        boolean scaleChanged = setTransientModifier(entity, Attributes.SCALE, HB_SCALE_ID,
                0.72D, AttributeModifier.Operation.ADD_VALUE, hulkbuster);
        setTransientModifier(entity, Attributes.STEP_HEIGHT, HB_STEP_ID,
                1.00D, AttributeModifier.Operation.ADD_VALUE, hulkbuster);
        setTransientModifier(entity, Attributes.BLOCK_INTERACTION_RANGE, HB_BLOCK_REACH_ID,
                1.50D, AttributeModifier.Operation.ADD_VALUE, hulkbuster);
        setTransientModifier(entity, Attributes.ENTITY_INTERACTION_RANGE, HB_ENTITY_REACH_ID,
                1.50D, AttributeModifier.Operation.ADD_VALUE, hulkbuster);
        setTransientModifier(entity, Attributes.SAFE_FALL_DISTANCE, HB_SAFE_FALL_ID,
                8.00D, AttributeModifier.Operation.ADD_VALUE, hulkbuster);
        setTransientModifier(entity, Attributes.KNOCKBACK_RESISTANCE, HB_KNOCKBACK_RES_ID,
                1.00D, AttributeModifier.Operation.ADD_VALUE, hulkbuster);
        setTransientModifier(entity, Attributes.ATTACK_KNOCKBACK, HB_ATTACK_KB_ID,
                1.50D, AttributeModifier.Operation.ADD_VALUE, hulkbuster);

        if (healthChanged && entity.getHealth() > entity.getMaxHealth()) {
            entity.setHealth(entity.getMaxHealth());
        }
        if (scaleChanged) {
            entity.refreshDimensions();
        }
    }

    /**
     * Compatibility alias calling {@link #syncSuitSetModifiers(LivingEntity)}.
     */
    public static void syncHulkbusterScaleModifiers(LivingEntity entity) {
        syncSuitSetModifiers(entity);
    }

    private static boolean setTransientModifier(
            LivingEntity entity,
            Holder<Attribute> attribute,
            ResourceLocation id,
            double amount,
            AttributeModifier.Operation operation,
            boolean active
    ) {
        AttributeInstance inst = entity.getAttribute(attribute);
        if (inst == null) {
            return false;
        }
        if (active) {
            AttributeModifier existing = inst.getModifier(id);
            if (existing == null || existing.operation() != operation || Double.compare(existing.amount(), amount) != 0) {
                inst.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
                return true;
            }
        } else if (inst.hasModifier(id)) {
            inst.removeModifier(id);
            return true;
        }
        return false;
    }
}
