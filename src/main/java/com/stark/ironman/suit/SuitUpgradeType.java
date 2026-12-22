package com.stark.ironman.suit;

import net.minecraft.world.item.ArmorItem;

import java.util.Arrays;

/**
 * Modular armor upgrades installable into Stage 2+ suits via the Armor Customization Station.
 */
public enum SuitUpgradeType {
    ENERGY_CAPACITY("energy_capacity"),
    FLIGHT_EFFICIENCY("flight_efficiency"),
    WEAPON_DAMAGE("weapon_damage"),
    MOVEMENT_SERVO("movement_servo");

    private final String id;

    SuitUpgradeType(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public boolean isCompatibleWith(ArmorItem.Type slotType) {
        return switch (this) {
            case ENERGY_CAPACITY -> slotType == ArmorItem.Type.CHESTPLATE;
            case MOVEMENT_SERVO -> slotType == ArmorItem.Type.LEGGINGS;
            case FLIGHT_EFFICIENCY, WEAPON_DAMAGE -> true;
        };
    }

    public static SuitUpgradeType byId(String id) {
        return Arrays.stream(values())
                .filter(t -> t.id.equalsIgnoreCase(id))
                .findFirst()
                .orElse(null);
    }
}
