package com.stark.ironman.suit.nano;

import net.minecraft.network.chat.Component;

import java.util.Arrays;

/**
 * Mark L Nanotech-exclusive modular attachments inspired by Protection Pixel and Iron Man Mark L arsenal.
 * Each attachment must be crafted and unlocked onto a Nanotech Chestplate before quick-swapping
 * with Left Alt + Scroll Wheel.
 */
public enum NanoAttachmentType {
    NANO_WINGS("nano_wings", Category.MOBILITY, false, 16, 120, 0xFFE4B956),
    HEAT_PULSE_THRUSTERS("heat_pulse_thrusters", Category.MOBILITY, true, 40, 2_400, 0xFFFF6B35),
    DISPLACER_SENTRIES("displacer_sentries", Category.SUPPORT, false, 10, 200, 0xFF38E8FF),
    HOOK_CANNON("hook_cannon", Category.UTILITY, true, 16, 600, 0xFF22D3EE),
    CANNON_ARM("cannon_arm", Category.OFFENSE, true, 14, 1_800, 0xFFF59E0B),
    MEGA_CANNON("mega_cannon", Category.OFFENSE, true, 130, 22_000, 0xFF60F8FF),
    ZERO_CANNON("zero_cannon", Category.OFFENSE, true, 100, 14_000, 0xFFA855F7),
    BLADE_BUCKLER("blade_buckler", Category.ARSENAL, false, 8, 450, 0xFFEF4444),
    AEGIS_SHIELD("aegis_shield", Category.DEFENSE, false, 10, 500, 0xFF06B6D4);

    public enum Category {
        MOBILITY("mobility"),
        SUPPORT("support"),
        UTILITY("utility"),
        OFFENSE("offense"),
        ARSENAL("arsenal"),
        DEFENSE("defense");

        private final String key;

        Category(String key) {
            this.key = key;
        }

        public String getKey() {
            return key;
        }
    }

    private final String id;
    private final Category category;
    private final boolean instantTrigger;
    private final int cooldownTicks;
    private final int energyCost;
    private final int accentColor;

    NanoAttachmentType(
            String id,
            Category category,
            boolean instantTrigger,
            int cooldownTicks,
            int energyCost,
            int accentColor
    ) {
        this.id = id;
        this.category = category;
        this.instantTrigger = instantTrigger;
        this.cooldownTicks = cooldownTicks;
        this.energyCost = energyCost;
        this.accentColor = accentColor;
    }

    public String getId() {
        return id;
    }

    public Category getCategory() {
        return category;
    }

    public boolean isInstantTrigger() {
        return instantTrigger;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public int getEnergyCost() {
        return energyCost;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public Component getDisplayName() {
        return Component.translatable("nano_attachment.ironman." + id);
    }

    public Component getShortName() {
        return Component.translatable("nano_attachment.ironman." + id + ".short");
    }

    public static NanoAttachmentType byId(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        return Arrays.stream(values())
                .filter(t -> t.id.equalsIgnoreCase(id))
                .findFirst()
                .orElse(null);
    }
}
