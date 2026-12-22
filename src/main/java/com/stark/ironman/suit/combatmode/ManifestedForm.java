package com.stark.ironman.suit.combatmode;

import com.stark.ironman.suit.heavy.HeavyAttachmentType;
import com.stark.ironman.suit.nano.NanoAttachmentType;
import org.jetbrains.annotations.Nullable;

/**
 * Defines all arm/hand-held Combat Mode projections that materialize into the player's
 * Mainhand and/or Offhand when deployed from Mark L Nanotech, War Machine, or Hulkbuster.
 * Back/shoulder systems (Wings, Displacer Sentries, Minigun, Missile Pods, Sonic Cannon) stay
 * mounted on the suit chassis cleanly so Combat Mode is exclusive to hand-held armaments.
 */
public enum ManifestedForm {
    NANO_BLADE("nano_blade", 12.0F, -2.2F, true, false),
    NANO_BUCKLER("nano_buckler", 0.0F, 0.0F, false, true),
    AEGIS_SHIELD("aegis_shield", 0.0F, 0.0F, false, true),
    NANO_CANNON_ARM("nano_cannon_arm", 3.0F, -2.0F, true, false),
    NANO_MEGA_CANNON("nano_mega_cannon", 4.0F, -2.6F, true, false),
    NANO_ZERO_CANNON("nano_zero_cannon", 3.0F, -2.2F, true, false),
    NANO_HOOK_CANNON("nano_hook_cannon", 2.0F, -2.0F, true, false),
    WM_ARC_TASER("wm_arc_taser", 2.0F, -1.8F, true, false),
    HB_JACKHAMMER_FIST("hb_jackhammer_fist", 16.0F, -2.7F, true, false);

    private final String id;
    private final float attackDamage;
    private final float attackSpeed;
    private final boolean mainHand;
    private final boolean offHandShield;

    ManifestedForm(String id, float attackDamage, float attackSpeed, boolean mainHand, boolean offHandShield) {
        this.id = id;
        this.attackDamage = attackDamage;
        this.attackSpeed = attackSpeed;
        this.mainHand = mainHand;
        this.offHandShield = offHandShield;
    }

    public String getId() {
        return id;
    }

    public float getAttackDamage() {
        return attackDamage;
    }

    public float getAttackSpeed() {
        return attackSpeed;
    }

    public boolean isMainHand() {
        return mainHand;
    }

    public boolean isOffHandShield() {
        return offHandShield;
    }

    /**
     * Returns true when this Combat Mode projection transforms the suit's own forearm/gauntlet
     * in 1st & 3rd person instead of rendering a separate held item stick.
     */
    public boolean isArmMorph() {
        return mainHand && this != NANO_BLADE;
    }

    public static @Nullable ManifestedForm fromNano(NanoAttachmentType type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case BLADE_BUCKLER -> NANO_BLADE;
            case AEGIS_SHIELD -> AEGIS_SHIELD;
            case CANNON_ARM -> NANO_CANNON_ARM;
            case MEGA_CANNON -> NANO_MEGA_CANNON;
            case ZERO_CANNON -> NANO_ZERO_CANNON;
            case HOOK_CANNON -> NANO_HOOK_CANNON;
            default -> null;
        };
    }

    public static @Nullable ManifestedForm fromHeavy(HeavyAttachmentType type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case WM_NONLETHAL_TASER -> WM_ARC_TASER;
            case HB_JACKHAMMER_ARM -> HB_JACKHAMMER_FIST;
            default -> null;
        };
    }

    public static boolean isShieldDeployment(NanoAttachmentType type) {
        return type == NanoAttachmentType.BLADE_BUCKLER || type == NanoAttachmentType.AEGIS_SHIELD;
    }

    public static @Nullable ManifestedForm offhandForNano(NanoAttachmentType type) {
        if (type == NanoAttachmentType.BLADE_BUCKLER) {
            return NANO_BUCKLER;
        }
        if (type == NanoAttachmentType.AEGIS_SHIELD) {
            return AEGIS_SHIELD;
        }
        return null;
    }
}
