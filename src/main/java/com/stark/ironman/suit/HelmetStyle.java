package com.stark.ironman.suit;

import java.util.Arrays;

/**
 * Helmet faceplate geometry and visor appearance variants.
 */
public enum HelmetStyle {
    STANDARD("standard"),
    ANGULAR("angular"),
    TACTICAL("tactical"),
    RETRO("retro");

    private final String id;

    HelmetStyle(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public static HelmetStyle byId(String id) {
        if (id == null) {
            return STANDARD;
        }
        return Arrays.stream(values())
                .filter(s -> s.id.equalsIgnoreCase(id))
                .findFirst()
                .orElse(STANDARD);
    }

    public HelmetStyle next() {
        HelmetStyle[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }
}
