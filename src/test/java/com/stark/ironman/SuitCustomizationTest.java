package com.stark.ironman;

import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.suit.HelmetStyle;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitUpgradeType;
import com.stark.ironman.suit.SuitUpgradesComponent;
import net.minecraft.world.item.ArmorItem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SuitCustomizationTest {
    @Test
    void upgradeComponentRespectsMaxSlotsAndCountsTypes() {
        SuitUpgradesComponent comp = SuitUpgradesComponent.EMPTY
                .withAdded(SuitUpgradeType.ENERGY_CAPACITY, 2)
                .withAdded(SuitUpgradeType.WEAPON_DAMAGE, 2)
                .withAdded(SuitUpgradeType.FLIGHT_EFFICIENCY, 2);

        assertEquals(2, comp.upgrades().size());
        assertEquals(1, comp.countOf(SuitUpgradeType.ENERGY_CAPACITY));
        assertEquals(1, comp.countOf(SuitUpgradeType.WEAPON_DAMAGE));
        assertEquals(0, comp.countOf(SuitUpgradeType.MOVEMENT_SERVO));
    }

    @Test
    void colorAndStylePresetsCycleThroughAllVariants() {
        assertEquals(SuitColorPreset.CLASSIC, SuitColorPreset.byId("unknown"));
        assertEquals(SuitColorPreset.STEALTH, SuitColorPreset.CLASSIC.next());
        assertEquals(HelmetStyle.ANGULAR, HelmetStyle.STANDARD.next());
    }

    @Test
    void upgradeTypesEnforceCompatibleArmorSlots() {
        assertTrue(SuitUpgradeType.ENERGY_CAPACITY.isCompatibleWith(ArmorItem.Type.CHESTPLATE));
        assertFalse(SuitUpgradeType.ENERGY_CAPACITY.isCompatibleWith(ArmorItem.Type.HELMET));
        assertFalse(SuitUpgradeType.ENERGY_CAPACITY.isCompatibleWith(ArmorItem.Type.LEGGINGS));
        assertFalse(SuitUpgradeType.ENERGY_CAPACITY.isCompatibleWith(ArmorItem.Type.BOOTS));

        assertTrue(SuitUpgradeType.MOVEMENT_SERVO.isCompatibleWith(ArmorItem.Type.LEGGINGS));
        assertFalse(SuitUpgradeType.MOVEMENT_SERVO.isCompatibleWith(ArmorItem.Type.CHESTPLATE));
        assertFalse(SuitUpgradeType.MOVEMENT_SERVO.isCompatibleWith(ArmorItem.Type.HELMET));
        assertFalse(SuitUpgradeType.MOVEMENT_SERVO.isCompatibleWith(ArmorItem.Type.BOOTS));

        for (ArmorItem.Type slot : ArmorItem.Type.values()) {
            assertTrue(SuitUpgradeType.FLIGHT_EFFICIENCY.isCompatibleWith(slot));
            assertTrue(SuitUpgradeType.WEAPON_DAMAGE.isCompatibleWith(slot));
        }
    }

    @Test
    void allPostPrototypeTiersSupportCustomColorFinishes() {
        assertFalse(IronManSuitTier.PROTOTYPE.supportsColorPresets(), "Mark I Prototype stays raw unpainted iron");
        for (IronManSuitTier tier : IronManSuitTier.values()) {
            if (tier != IronManSuitTier.PROTOTYPE) {
                assertTrue(tier.supportsColorPresets(), tier + " should support custom Armor Station finishes");
            }
        }
    }
}
