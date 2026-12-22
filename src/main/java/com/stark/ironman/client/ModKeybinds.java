package com.stark.ironman.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/**
 * Configurable keybindings for Iron Man flight, weapons, and HUD controls.
 */
public final class ModKeybinds {
    public static final String CATEGORY = "key.categories.ironman";

    public static final KeyMapping TOGGLE_FLIGHT = key("toggle_flight", GLFW.GLFW_KEY_V);
    public static final KeyMapping TOGGLE_HOVER = key("toggle_hover", GLFW.GLFW_KEY_H);
    public static final KeyMapping CYCLE_SPEED = key("cycle_speed", GLFW.GLFW_KEY_B);
    public static final KeyMapping FIRE_REPULSOR = key("fire_repulsor", GLFW.GLFW_KEY_G);
    public static final KeyMapping ACTIVATE_UNIBEAM = key("activate_unibeam", GLFW.GLFW_KEY_U);
    public static final KeyMapping GROUND_POUND = key("ground_pound", GLFW.GLFW_KEY_X);
    public static final KeyMapping TOGGLE_HUD = key("toggle_hud", GLFW.GLFW_KEY_N);
    public static final KeyMapping TOGGLE_VISOR = key("toggle_visor", GLFW.GLFW_KEY_M);
    public static final KeyMapping LOCK_TARGET = key("lock_target", GLFW.GLFW_KEY_T);
    public static final KeyMapping CYCLE_WEAPON = key("cycle_weapon", GLFW.GLFW_KEY_Y);
    public static final KeyMapping CALL_SUIT = key("call_suit", GLFW.GLFW_KEY_K);
    public static final KeyMapping TOGGLE_JARVIS = key("toggle_jarvis", GLFW.GLFW_KEY_O);
    public static final KeyMapping SUIT_WHEEL = key("suit_wheel", GLFW.GLFW_KEY_R);

    private ModKeybinds() {
    }

    private static KeyMapping key(String name, int defaultKey) {
        return new KeyMapping(
                "key.ironman." + name,
                KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM,
                defaultKey,
                CATEGORY
        );
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_FLIGHT);
        event.register(TOGGLE_HOVER);
        event.register(CYCLE_SPEED);
        event.register(FIRE_REPULSOR);
        event.register(ACTIVATE_UNIBEAM);
        event.register(GROUND_POUND);
        event.register(TOGGLE_HUD);
        event.register(TOGGLE_VISOR);
        event.register(LOCK_TARGET);
        event.register(CYCLE_WEAPON);
        event.register(CALL_SUIT);
        event.register(TOGGLE_JARVIS);
        event.register(SUIT_WHEEL);
    }
}
