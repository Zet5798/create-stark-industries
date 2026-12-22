package com.stark.ironman.suit.heavy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Per-player runtime state synced between server and clients for War Machine & Hulkbuster
 * heavy attachments (Shoulder Auto-Turret toggle, tracking aim angles, piston animations,
 * cooldowns, and Hulkbuster tungsten restraint tether locks).
 */
public class HeavyStateAttachment {
    public static final Codec<HeavyStateAttachment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("autoTurretEnabled", false).forGetter(HeavyStateAttachment::isAutoTurretEnabled)
    ).apply(instance, HeavyStateAttachment::new));

    private boolean autoTurretEnabled;
    private int attachmentCooldown;
    private int maxAttachmentCooldown = 1;
    private int minigunSpinTicks;
    private float minigunYawOffset;
    private float minigunPitch;
    private int jackhammerAnimTicks;
    private int sonicPulseTicks;
    private int stompAnimTicks;

    // Server internal counters (not serialized)
    private int autoTurretTimer;
    private int noAmmoWarnCooldown;
    private boolean dirty;

    public HeavyStateAttachment() {
    }

    public HeavyStateAttachment(boolean autoTurretEnabled) {
        this.autoTurretEnabled = autoTurretEnabled;
    }

    public boolean isAutoTurretEnabled() {
        return autoTurretEnabled;
    }

    public void setAutoTurretEnabled(boolean autoTurretEnabled) {
        if (this.autoTurretEnabled != autoTurretEnabled) {
            this.autoTurretEnabled = autoTurretEnabled;
            this.dirty = true;
        }
    }

    public int getAttachmentCooldown() {
        return attachmentCooldown;
    }

    public int getMaxAttachmentCooldown() {
        return maxAttachmentCooldown;
    }

    public void startCooldown(int ticks) {
        this.attachmentCooldown = Math.max(0, ticks);
        this.maxAttachmentCooldown = Math.max(1, ticks);
        this.dirty = true;
    }

    public int getMinigunSpinTicks() {
        return minigunSpinTicks;
    }

    public void triggerMinigunSpin(int ticks, float yawOffset, float pitch) {
        this.minigunSpinTicks = Math.max(this.minigunSpinTicks, ticks);
        this.minigunYawOffset = yawOffset;
        this.minigunPitch = pitch;
        this.dirty = true;
    }

    public float getMinigunYawOffset() {
        return minigunYawOffset;
    }

    public float getMinigunPitch() {
        return minigunPitch;
    }

    public int getJackhammerAnimTicks() {
        return jackhammerAnimTicks;
    }

    public void triggerJackhammerAnim(int ticks) {
        this.jackhammerAnimTicks = Math.max(this.jackhammerAnimTicks, ticks);
        this.dirty = true;
    }

    public int getSonicPulseTicks() {
        return sonicPulseTicks;
    }

    public void triggerSonicPulse(int ticks) {
        this.sonicPulseTicks = Math.max(this.sonicPulseTicks, ticks);
        this.dirty = true;
    }

    public int getStompAnimTicks() {
        return stompAnimTicks;
    }

    public void triggerStompAnim(int ticks) {
        this.stompAnimTicks = Math.max(this.stompAnimTicks, ticks);
        this.dirty = true;
    }

    public int getAutoTurretTimer() {
        return autoTurretTimer;
    }

    public void setAutoTurretTimer(int autoTurretTimer) {
        this.autoTurretTimer = autoTurretTimer;
    }

    public int getNoAmmoWarnCooldown() {
        return noAmmoWarnCooldown;
    }

    public void setNoAmmoWarnCooldown(int noAmmoWarnCooldown) {
        this.noAmmoWarnCooldown = noAmmoWarnCooldown;
    }

    public void tickTimers() {
        if (attachmentCooldown > 0) {
            attachmentCooldown--;
            if (attachmentCooldown == 0) {
                dirty = true;
            }
        }
        if (minigunSpinTicks > 0) {
            minigunSpinTicks--;
        } else {
            minigunYawOffset *= 0.82F;
            minigunPitch *= 0.82F;
        }
        if (jackhammerAnimTicks > 0) {
            jackhammerAnimTicks--;
        }
        if (sonicPulseTicks > 0) {
            sonicPulseTicks--;
        }
        if (stompAnimTicks > 0) {
            stompAnimTicks--;
        }
        if (noAmmoWarnCooldown > 0) {
            noAmmoWarnCooldown--;
        }
    }

    public void resetOnUnequip() {
        if (autoTurretEnabled || stompAnimTicks > 0) {
            autoTurretEnabled = false;
            stompAnimTicks = 0;
            dirty = true;
        }
    }

    private transient int lastSelectTick = -1;
    private transient int lastTurretToggleTick = -1;
    private transient int lastJackhammerPunchTick = -1;
    private transient int lastActionTick = -1;

    public boolean tryAcquireActionCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastActionTick >= 0
                && currentTick >= this.lastActionTick
                && currentTick - this.lastActionTick < minIntervalTicks) {
            return false;
        }
        this.lastActionTick = Math.max(0, currentTick);
        return true;
    }

    public boolean tryAcquireSelectCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastSelectTick >= 0
                && currentTick >= this.lastSelectTick
                && currentTick - this.lastSelectTick < minIntervalTicks) {
            return false;
        }
        this.lastSelectTick = Math.max(0, currentTick);
        return true;
    }

    public boolean tryAcquireTurretToggleCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastTurretToggleTick >= 0
                && currentTick >= this.lastTurretToggleTick
                && currentTick - this.lastTurretToggleTick < minIntervalTicks) {
            return false;
        }
        this.lastTurretToggleTick = Math.max(0, currentTick);
        return true;
    }

    public boolean tryAcquireJackhammerPunchCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastJackhammerPunchTick >= 0
                && currentTick >= this.lastJackhammerPunchTick
                && currentTick - this.lastJackhammerPunchTick < minIntervalTicks) {
            return false;
        }
        this.lastJackhammerPunchTick = Math.max(0, currentTick);
        return true;
    }

    public boolean consumeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    public void applySync(
            boolean autoTurretEnabled,
            int attachmentCooldown,
            int maxAttachmentCooldown,
            int minigunSpinTicks,
            float minigunYawOffset,
            float minigunPitch,
            int jackhammerAnimTicks,
            int sonicPulseTicks,
            int stompAnimTicks
    ) {
        this.autoTurretEnabled = autoTurretEnabled;
        this.attachmentCooldown = attachmentCooldown;
        this.maxAttachmentCooldown = Math.max(1, maxAttachmentCooldown);
        this.minigunSpinTicks = minigunSpinTicks;
        this.minigunYawOffset = minigunYawOffset;
        this.minigunPitch = minigunPitch;
        this.jackhammerAnimTicks = jackhammerAnimTicks;
        this.sonicPulseTicks = sonicPulseTicks;
        this.stompAnimTicks = stompAnimTicks;
    }
}
