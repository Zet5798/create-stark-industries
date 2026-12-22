package com.stark.ironman.client.screen;

import com.stark.ironman.network.SuitActionPayload;
import com.stark.ironman.registry.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Shared Stark workstation screen widget helpers.
 */
public final class StationScreenHelper {
    private StationScreenHelper() {
    }

    /**
     * Builds a compact top-right terminal tab button toggling per-player J.A.R.V.I.S. AI state.
     */
    public static Button createJarvisToggleButton(int leftPos, int topPos, int imageWidth) {
        return Button.builder(jarvisLabel(), btn -> {
            PacketDistributor.sendToServer(new SuitActionPayload(SuitActionPayload.ACTION_TOGGLE_JARVIS));
            btn.setMessage(Component.translatable(
                    isJarvisOn() ? "gui.ironman.jarvis_off" : "gui.ironman.jarvis_on"));
        }).bounds(leftPos + imageWidth - 78, Math.max(2, topPos - 18), 78, 16).build();
    }

    public static void refreshJarvisButton(Button button) {
        if (button != null) {
            button.setMessage(jarvisLabel());
        }
    }

    private static Component jarvisLabel() {
        return Component.translatable(isJarvisOn() ? "gui.ironman.jarvis_on" : "gui.ironman.jarvis_off");
    }

    private static boolean isJarvisOn() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null || mc.player.getData(ModAttachments.SUIT_STATE).isJarvisEnabled();
    }
}
