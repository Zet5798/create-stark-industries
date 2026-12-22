package com.stark.ironman.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/**
 * Registers client keybindings specific to War Machine & Hulkbuster heavy attachments.
 */
public final class HeavyKeybinds {
    public static final KeyMapping TOGGLE_AUTO_TURRET = new KeyMapping(
            "key.ironman.toggle_auto_turret",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            NanoKeybinds.CATEGORY
    );

    private HeavyKeybinds() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_AUTO_TURRET);
    }
}
