package com.stark.ironman.suit.nano;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Per-player runtime attachment state synced between server and tracking clients for the
 * Mark L Nanotech exclusive arsenal. Persistent unlocks and active selection are stored on the
 * chestplate ItemStack via {@link NanoAttachmentsComponent}.
 */
public class NanoStateAttachment {
    public static final Codec<NanoStateAttachment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("wingsDeployed", false).forGetter(NanoStateAttachment::isWingsDeployed),
            Codec.BOOL.optionalFieldOf("sentriesDeployed", false).forGetter(NanoStateAttachment::isSentriesDeployed),
            Codec.BOOL.optionalFieldOf("aegisActive", false).forGetter(NanoStateAttachment::isAegisActive)
    ).apply(instance, NanoStateAttachment::new));

    private boolean wingsDeployed;
    private boolean sentriesDeployed;
    private boolean aegisActive;
    private boolean shieldBlocking;

    private int attachmentCooldown;
    private int maxAttachmentCooldown;
    private int bladeSwingTicks;
    private int cannonFlashTicks;
    private int megaCannonTicks;
    private int zeroStasisTicks;
    private int zeroStasisTargetId = -1;
    private int hookEntityId = -1;

    // Server-side internal timers (not serialized)
    private int sentryPulseTimer;
    private int aegisRegenTimer;
    private boolean dirty;

    public NanoStateAttachment() {
    }

    public NanoStateAttachment(boolean wingsDeployed, boolean sentriesDeployed, boolean aegisActive) {
        this.wingsDeployed = wingsDeployed;
        this.sentriesDeployed = sentriesDeployed;
        this.aegisActive = aegisActive;
    }

    public boolean isWingsDeployed() {
        return wingsDeployed;
    }

    public void setWingsDeployed(boolean wingsDeployed) {
        if (this.wingsDeployed != wingsDeployed) {
            this.wingsDeployed = wingsDeployed;
            this.dirty = true;
        }
    }

    public boolean isSentriesDeployed() {
        return sentriesDeployed;
    }

    public void setSentriesDeployed(boolean sentriesDeployed) {
        if (this.sentriesDeployed != sentriesDeployed) {
            this.sentriesDeployed = sentriesDeployed;
            this.dirty = true;
        }
    }

    public boolean isAegisActive() {
        return aegisActive;
    }

    public void setAegisActive(boolean aegisActive) {
        if (this.aegisActive != aegisActive) {
            this.aegisActive = aegisActive;
            this.dirty = true;
        }
    }

    public boolean isShieldBlocking() {
        return shieldBlocking;
    }

    public void setShieldBlocking(boolean shieldBlocking) {
        if (this.shieldBlocking != shieldBlocking) {
            this.shieldBlocking = shieldBlocking;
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

    public void setCooldownClient(int cooldown, int maxCooldown) {
        this.attachmentCooldown = Math.max(0, cooldown);
        this.maxAttachmentCooldown = Math.max(1, maxCooldown);
    }

    public int getBladeSwingTicks() {
        return bladeSwingTicks;
    }

    public void triggerBladeSwing(int ticks) {
        this.bladeSwingTicks = Math.max(this.bladeSwingTicks, ticks);
        this.dirty = true;
    }

    public int getCannonFlashTicks() {
        return cannonFlashTicks;
    }

    public void triggerCannonFlash(int ticks) {
        this.cannonFlashTicks = Math.max(this.cannonFlashTicks, ticks);
        this.dirty = true;
    }

    public int getMegaCannonTicks() {
        return megaCannonTicks;
    }

    public void triggerMegaCannon(int ticks) {
        this.megaCannonTicks = Math.max(this.megaCannonTicks, ticks);
        this.dirty = true;
    }

    public int getZeroStasisTicks() {
        return zeroStasisTicks;
    }

    public int getZeroStasisTargetId() {
        return zeroStasisTargetId;
    }

    public void setZeroStasis(int targetEntityId, int ticks) {
        this.zeroStasisTargetId = targetEntityId;
        this.zeroStasisTicks = Math.max(0, ticks);
        this.dirty = true;
    }

    public int getHookEntityId() {
        return hookEntityId;
    }

    public void setHookEntityId(int hookEntityId) {
        if (this.hookEntityId != hookEntityId) {
            this.hookEntityId = hookEntityId;
            this.dirty = true;
        }
    }

    public int getSentryPulseTimer() {
        return sentryPulseTimer;
    }

    public void setSentryPulseTimer(int sentryPulseTimer) {
        this.sentryPulseTimer = sentryPulseTimer;
    }

    public int getAegisRegenTimer() {
        return aegisRegenTimer;
    }

    public void setAegisRegenTimer(int aegisRegenTimer) {
        this.aegisRegenTimer = aegisRegenTimer;
    }

    public void tickTimers() {
        if (attachmentCooldown > 0) {
            attachmentCooldown--;
            if (attachmentCooldown == 0) {
                this.dirty = true;
            }
        }
        if (bladeSwingTicks > 0) {
            bladeSwingTicks--;
        }
        if (cannonFlashTicks > 0) {
            cannonFlashTicks--;
        }
        if (megaCannonTicks > 0) {
            megaCannonTicks--;
        }
        if (zeroStasisTicks > 0) {
            zeroStasisTicks--;
            if (zeroStasisTicks == 0) {
                zeroStasisTargetId = -1;
                this.dirty = true;
            }
        }
    }

    public void resetOnUnequip() {
        if (wingsDeployed || sentriesDeployed || aegisActive || shieldBlocking || zeroStasisTicks > 0 || hookEntityId >= 0) {
            wingsDeployed = false;
            sentriesDeployed = false;
            aegisActive = false;
            shieldBlocking = false;
            zeroStasisTicks = 0;
            zeroStasisTargetId = -1;
            hookEntityId = -1;
            this.dirty = true;
        }
    }

    private transient int lastSelectTick = -1;
    private transient int lastActionTick = -1;
    private transient int lastShieldBlockTick = -1;

    public boolean tryAcquireSelectCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastSelectTick >= 0
                && currentTick >= this.lastSelectTick
                && currentTick - this.lastSelectTick < minIntervalTicks) {
            return false;
        }
        this.lastSelectTick = Math.max(0, currentTick);
        return true;
    }

    public boolean tryAcquireActionCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastActionTick >= 0
                && currentTick >= this.lastActionTick
                && currentTick - this.lastActionTick < minIntervalTicks) {
            return false;
        }
        this.lastActionTick = Math.max(0, currentTick);
        return true;
    }

    public boolean tryAcquireShieldBlockCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastShieldBlockTick >= 0
                && currentTick >= this.lastShieldBlockTick
                && currentTick - this.lastShieldBlockTick < minIntervalTicks) {
            return false;
        }
        this.lastShieldBlockTick = Math.max(0, currentTick);
        return true;
    }

    public boolean consumeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void applySync(
            boolean wingsDeployed,
            boolean sentriesDeployed,
            boolean aegisActive,
            boolean shieldBlocking,
            int attachmentCooldown,
            int maxAttachmentCooldown,
            int bladeSwingTicks,
            int cannonFlashTicks,
            int megaCannonTicks,
            int zeroStasisTicks,
            int zeroStasisTargetId,
            int hookEntityId
    ) {
        this.wingsDeployed = wingsDeployed;
        this.sentriesDeployed = sentriesDeployed;
        this.aegisActive = aegisActive;
        this.shieldBlocking = shieldBlocking;
        this.attachmentCooldown = attachmentCooldown;
        this.maxAttachmentCooldown = Math.max(1, maxAttachmentCooldown);
        this.bladeSwingTicks = bladeSwingTicks;
        this.cannonFlashTicks = cannonFlashTicks;
        this.megaCannonTicks = megaCannonTicks;
        this.zeroStasisTicks = zeroStasisTicks;
        this.zeroStasisTargetId = zeroStasisTargetId;
        this.hookEntityId = hookEntityId;
    }
}
