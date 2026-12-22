package com.stark.ironman.suit;

import java.util.Arrays;

/**
 * Available metallic armor generations and colorways for Iron Man suits and HUD accents.
 */
public enum SuitColorPreset {
    CLASSIC("classic", 0xFFB62024, 0xFFD8A22C, 0xFF74ECFF),
    STEALTH("stealth", 0xFF242934, 0xFF38BDF8, 0xFF38BDF8),
    SILVER_CENTURION("silver_centurion", 0xFFA61C1C, 0xFFD4DCE4, 0xFF74ECFF),
    WAR_MACHINE("war_machine", 0xFF404650, 0xFF9CA3AF, 0xFFFF5555),
    GOLD_TITANIUM("gold_titanium", 0xFFD8A22C, 0xFF8C1C1C, 0xFF74ECFF),
    HULKBUSTER("hulkbuster", 0xFF991414, 0xFFE59A24, 0xFF74ECFF),
    HEARTBREAKER("heartbreaker", 0xFF1E2026, 0xFFC89B3C, 0xFF74ECFF),
    MARK_II("mark_ii", 0xFFB8C6D8, 0xFF6B7B8E, 0xFF74ECFF),
    MARK_V("mark_v", 0xFFC22628, 0xFFC8D4E2, 0xFF74ECFF);

    private final String id;
    private final int primaryColor;
    private final int secondaryColor;
    private final int hudAccentColor;

    SuitColorPreset(String id, int primaryColor, int secondaryColor, int hudAccentColor) {
        this.id = id;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.hudAccentColor = hudAccentColor;
    }

    public String getId() {
        return id;
    }

    public int getPrimaryColor() {
        return primaryColor;
    }

    public int getSecondaryColor() {
        return secondaryColor;
    }

    public int getHudAccentColor() {
        return hudAccentColor;
    }

    public static SuitColorPreset byId(String id) {
        if (id == null) {
            return CLASSIC;
        }
        return Arrays.stream(values())
                .filter(p -> p.id.equalsIgnoreCase(id))
                .findFirst()
                .orElse(CLASSIC);
    }

    public SuitColorPreset next() {
        SuitColorPreset[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }
}
