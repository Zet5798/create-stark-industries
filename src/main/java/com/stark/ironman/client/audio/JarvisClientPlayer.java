package com.stark.ironman.client.audio;

import com.stark.ironman.config.IronManClientConfig;
import com.stark.ironman.config.IronManConfig;
import com.stark.ironman.registry.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

import javax.annotation.Nullable;

/**
 * Plays non-attenuated internal HUD J.A.R.V.I.S. AI voice lines for the local player,
 * applies client channel filters and volume preferences, and drives the visual HUD subtitle banner.
 */
public final class JarvisClientPlayer {
    public record SubtitleEntry(Component text, long shownAtMs, long expiresAtMs) {
    }

    private static SoundInstance activeVoice;
    private static SubtitleEntry activeSubtitle;
    private static long lastPlayMs;

    private JarvisClientPlayer() {
    }

    public static void play(ResourceLocation soundId, boolean interrupt) {
        if (!IronManConfig.isJarvisGloballyEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.getData(ModAttachments.SUIT_STATE).isJarvisEnabled()) {
            return;
        }
        if (!isChannelEnabled(soundId)) {
            return;
        }

        long now = System.currentTimeMillis();
        float volume = IronManClientConfig.getJarvisVolume();
        if (!IronManClientConfig.isJarvisVoiceAudioEnabled() || volume <= 0.001F) {
            updateSubtitle(soundId, now);
            return;
        }

        SoundManager manager = mc.getSoundManager();
        if (activeVoice != null && manager.isActive(activeVoice)) {
            if (!interrupt) {
                return;
            }
            manager.stop(activeVoice);
        }

        if (!interrupt && now - lastPlayMs < 3_500L) {
            return;
        }

        updateSubtitle(soundId, now);
        activeVoice = new SimpleSoundInstance(
                soundId,
                SoundSource.VOICE,
                volume,
                1.0F,
                SoundInstance.createUnseededRandom(),
                false,
                0,
                SoundInstance.Attenuation.NONE,
                0.0D,
                0.0D,
                0.0D,
                true
        );
        lastPlayMs = now;
        manager.play(activeVoice);
    }

    private static void updateSubtitle(ResourceLocation soundId, long now) {
        if (IronManClientConfig.isJarvisSubtitlesEnabled()) {
            long duration = IronManClientConfig.getJarvisSubtitleDurationMs();
            activeSubtitle = new SubtitleEntry(
                    Component.translatable("subtitles.ironman." + soundId.getPath()),
                    now,
                    now + duration
            );
        }
    }

    public static void stopActive() {
        activeSubtitle = null;
        Minecraft mc = Minecraft.getInstance();
        if (activeVoice != null) {
            mc.getSoundManager().stop(activeVoice);
            activeVoice = null;
        }
    }

    public static void reset() {
        stopActive();
        lastPlayMs = 0L;
    }

    @Nullable
    public static SubtitleEntry getActiveSubtitle() {
        SubtitleEntry entry = activeSubtitle;
        if (entry == null) {
            return null;
        }
        if (System.currentTimeMillis() >= entry.expiresAtMs()) {
            activeSubtitle = null;
            return null;
        }
        return entry;
    }

    private static boolean isChannelEnabled(ResourceLocation soundId) {
        String path = soundId.getPath();
        if (path.startsWith("jarvis_boot_")) {
            return IronManClientConfig.allowBootGreetings();
        }
        if ("jarvis_low_power".equals(path)) {
            return IronManClientConfig.allowLowPowerWarnings();
        }
        if (path.startsWith("jarvis_egg_")) {
            return IronManClientConfig.allowEasterEggs();
        }
        return IronManClientConfig.allowCombatCallouts();
    }
}
