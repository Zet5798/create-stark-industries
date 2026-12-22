package com.stark.ironman.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/**
 * Registers client keybindings for Mark L Nanotech attachment activation.
 * Switching attachments uses Left Alt + Mouse Scroll Wheel dynamically without extra bindings.
 */
public final class NanoKeybinds {
    public static final String CATEGORY = "key.categories.ironman";

    public static final KeyMapping USE_NANO_ATTACHMENT = new KeyMapping(
            "key.ironman.use_nano_attachment",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_Z,
            CATEGORY
    );

    private NanoKeybinds() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(USE_NANO_ATTACHMENT);
    }
}
