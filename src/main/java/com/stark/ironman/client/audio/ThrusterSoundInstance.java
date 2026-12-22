package com.stark.ironman.client.audio;

import com.stark.ironman.registry.ModAttachments;
import com.stark.ironman.registry.ModSounds;
import com.stark.ironman.suit.SuitStateAttachment;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * Looping thruster audio whose pitch and volume dynamically track the player's flight speed and boost.
 */
public class ThrusterSoundInstance extends AbstractTickableSoundInstance {
    private final Player player;

    public ThrusterSoundInstance(Player player) {
        super(ModSounds.THRUSTER_LOOP.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.player = player;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.05F;
        this.pitch = 0.85F;
        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();
    }

    @Override
    public void tick() {
        if (player.isRemoved() || !player.isAlive()) {
            this.stop();
            return;
        }
        SuitStateAttachment state = player.getData(ModAttachments.SUIT_STATE);
        if (!state.isFlightActive()) {
            this.stop();
            return;
        }

        this.x = player.getX();
        this.y = player.getY();
        this.z = player.getZ();

        double speed = player.getDeltaMovement().length();
        float targetVol = state.isAutoDescending()
                ? 0.12F
                : (float) Mth.clamp(0.18D + speed * 0.42D + (state.isAccelerating() ? 0.16D : 0.0D), 0.15D, 0.72D);
        float targetPitch = state.isAutoDescending()
                ? 0.65F
                : (float) Mth.clamp(0.85D + speed * 0.55D + (state.isAccelerating() ? 0.2D : 0.0D), 0.80D, 1.55D);

        this.volume = Mth.lerp(0.2F, this.volume, targetVol);
        this.pitch = Mth.lerp(0.2F, this.pitch, targetPitch);
    }
}
