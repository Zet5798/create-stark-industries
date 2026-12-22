package com.stark.ironman.suit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stark.ironman.config.IronManConfig;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Per-player suit runtime state synchronized across server and tracking clients.
 */
public class SuitStateAttachment {
    public static final int SPEED_PRECISION = 0;
    public static final int SPEED_CRUISE = 1;
    public static final int SPEED_SUPERSONIC = 2;
    public static final int UNIBEAM_CHARGE_DURATION = 8;
    public static final int SUIT_DEPLOY_DURATION = 24;

    public static final Codec<SuitStateAttachment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("flight_active").forGetter(s -> s.flightActive),
            Codec.BOOL.fieldOf("hover_mode").forGetter(s -> s.hoverMode),
            Codec.INT.fieldOf("speed_tier").forGetter(s -> s.speedTier),
            Codec.BOOL.fieldOf("hud_enabled").forGetter(s -> s.hudEnabled),
            Codec.BOOL.fieldOf("hostile_highlight").forGetter(s -> s.hostileHighlightEnabled),
            Codec.INT.fieldOf("selected_weapon").forGetter(s -> s.selectedWeapon),
            Codec.BOOL.optionalFieldOf("jarvis_enabled", true).forGetter(s -> s.jarvisEnabled),
            Codec.LONG.optionalFieldOf("last_house_party_game_time", Long.MIN_VALUE).forGetter(s -> s.lastHousePartyGameTime)
    ).apply(instance, SuitStateAttachment::new));

    public static final StreamCodec<ByteBuf, SuitStateAttachment> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public SuitStateAttachment decode(ByteBuf buf) {
            SuitStateAttachment s = new SuitStateAttachment();
            s.flightActive = ByteBufCodecs.BOOL.decode(buf);
            s.hoverMode = ByteBufCodecs.BOOL.decode(buf);
            s.speedTier = Math.max(SPEED_PRECISION, Math.min(SPEED_SUPERSONIC, ByteBufCodecs.VAR_INT.decode(buf)));
            s.autoDescending = ByteBufCodecs.BOOL.decode(buf);
            s.accelerating = ByteBufCodecs.BOOL.decode(buf);
            s.groundPounding = ByteBufCodecs.BOOL.decode(buf);
            s.flightPitch = sanitizeAngle(ByteBufCodecs.FLOAT.decode(buf));
            s.flightRoll = sanitizeAngle(ByteBufCodecs.FLOAT.decode(buf));
            s.unibeamCooldown = Math.max(0, ByteBufCodecs.VAR_INT.decode(buf));
            s.repulsorCooldown = Math.max(0, ByteBufCodecs.VAR_INT.decode(buf));
            s.repulsorFlashTicks = Math.max(0, ByteBufCodecs.VAR_INT.decode(buf));
            s.repulsorRightHand = ByteBufCodecs.BOOL.decode(buf);
            s.unibeamFlashTicks = Math.max(0, ByteBufCodecs.VAR_INT.decode(buf));
            s.unibeamChargeTicks = Math.max(0, ByteBufCodecs.VAR_INT.decode(buf));
            s.hudEnabled = ByteBufCodecs.BOOL.decode(buf);
            s.hostileHighlightEnabled = ByteBufCodecs.BOOL.decode(buf);
            s.selectedWeapon = ((ByteBufCodecs.VAR_INT.decode(buf) % 3) + 3) % 3;
            s.lockedTargetEntityId = ByteBufCodecs.VAR_INT.decode(buf);
            s.jarvisEnabled = ByteBufCodecs.BOOL.decode(buf);
            s.suitDeployTicks = Math.max(0, Math.min(SUIT_DEPLOY_DURATION, ByteBufCodecs.VAR_INT.decode(buf)));
            return s;
        }

        @Override
        public void encode(ByteBuf buf, SuitStateAttachment s) {
            ByteBufCodecs.BOOL.encode(buf, s.flightActive);
            ByteBufCodecs.BOOL.encode(buf, s.hoverMode);
            ByteBufCodecs.VAR_INT.encode(buf, s.speedTier);
            ByteBufCodecs.BOOL.encode(buf, s.autoDescending);
            ByteBufCodecs.BOOL.encode(buf, s.accelerating);
            ByteBufCodecs.BOOL.encode(buf, s.groundPounding);
            ByteBufCodecs.FLOAT.encode(buf, s.flightPitch);
            ByteBufCodecs.FLOAT.encode(buf, s.flightRoll);
            ByteBufCodecs.VAR_INT.encode(buf, s.unibeamCooldown);
            ByteBufCodecs.VAR_INT.encode(buf, s.repulsorCooldown);
            ByteBufCodecs.VAR_INT.encode(buf, s.repulsorFlashTicks);
            ByteBufCodecs.BOOL.encode(buf, s.repulsorRightHand);
            ByteBufCodecs.VAR_INT.encode(buf, s.unibeamFlashTicks);
            ByteBufCodecs.VAR_INT.encode(buf, s.unibeamChargeTicks);
            ByteBufCodecs.BOOL.encode(buf, s.hudEnabled);
            ByteBufCodecs.BOOL.encode(buf, s.hostileHighlightEnabled);
            ByteBufCodecs.VAR_INT.encode(buf, s.selectedWeapon);
            ByteBufCodecs.VAR_INT.encode(buf, s.lockedTargetEntityId);
            ByteBufCodecs.BOOL.encode(buf, s.jarvisEnabled);
            ByteBufCodecs.VAR_INT.encode(buf, s.suitDeployTicks);
        }
    };

    private boolean flightActive;
    private boolean hoverMode = true;
    private int speedTier = SPEED_CRUISE;
    private boolean autoDescending;
    private boolean accelerating;
    private boolean groundPounding;
    private float flightPitch;
    private float flightRoll;

    private int unibeamCooldown;
    private int repulsorCooldown;
    private int repulsorFlashTicks;
    private boolean repulsorRightHand = true;
    private int unibeamFlashTicks;
    private int unibeamChargeTicks;
    private int suitDeployTicks;
    private boolean hudEnabled = true;
    private boolean hostileHighlightEnabled = defaultHostileHighlight();
    private int selectedWeapon = 0; // 0 = Repulsors, 1 = Unibeam, 2 = Ground Pound
    private boolean jarvisEnabled = true;

    private static boolean defaultHostileHighlight() {
        try {
            return IronManConfig.DEFAULT_HOSTILE_HIGHLIGHT.get();
        } catch (IllegalStateException ignored) {
            return true;
        }
    }
    private int lockedTargetEntityId = -1;
    private transient int lastVisorToggleTick = -1;
    private transient int lastCallSuitTick = -1;
    private transient int lastSuitActionTick = -1;
    private transient int lastHangarActionTick = -1;
    private transient int lastSentryRecallTick = -1;
    private transient long lastRemoteChunkLoadGameTime = Long.MIN_VALUE;
    private transient long lastHousePartyAttemptGameTime = Long.MIN_VALUE;
    private long lastHousePartyGameTime = Long.MIN_VALUE;

    private static float sanitizeAngle(float value) {
        if (!Float.isFinite(value)) {
            return 0.0F;
        }
        return Math.max(-180.0F, Math.min(180.0F, value));
    }

    // Transient server-side player flight inputs (synced from owning client)
    private transient float inputForward;
    private transient float inputStrafe;
    private transient boolean inputAscend;
    private transient boolean inputDescend;
    private transient boolean inputBoost;
    private transient boolean dirty;

    public SuitStateAttachment() {
    }

    public SuitStateAttachment(
            boolean flightActive,
            boolean hoverMode,
            int speedTier,
            boolean hudEnabled,
            boolean hostileHighlightEnabled,
            int selectedWeapon
    ) {
        this(flightActive, hoverMode, speedTier, hudEnabled, hostileHighlightEnabled, selectedWeapon, true);
    }

    public SuitStateAttachment(
            boolean flightActive,
            boolean hoverMode,
            int speedTier,
            boolean hudEnabled,
            boolean hostileHighlightEnabled,
            int selectedWeapon,
            boolean jarvisEnabled
    ) {
        this(flightActive, hoverMode, speedTier, hudEnabled, hostileHighlightEnabled, selectedWeapon, jarvisEnabled, Long.MIN_VALUE);
    }

    public SuitStateAttachment(
            boolean flightActive,
            boolean hoverMode,
            int speedTier,
            boolean hudEnabled,
            boolean hostileHighlightEnabled,
            int selectedWeapon,
            boolean jarvisEnabled,
            long lastHousePartyGameTime
    ) {
        this.flightActive = flightActive;
        this.hoverMode = hoverMode;
        this.speedTier = speedTier;
        this.hudEnabled = hudEnabled;
        this.hostileHighlightEnabled = hostileHighlightEnabled;
        this.selectedWeapon = selectedWeapon;
        this.jarvisEnabled = jarvisEnabled;
        this.lastHousePartyGameTime = lastHousePartyGameTime;
    }

    public boolean isFlightActive() {
        return flightActive;
    }

    public void setFlightActive(boolean flightActive) {
        if (this.flightActive != flightActive) {
            this.flightActive = flightActive;
            this.dirty = true;
        }
    }

    public boolean isHoverMode() {
        return hoverMode;
    }

    public void setHoverMode(boolean hoverMode) {
        if (this.hoverMode != hoverMode) {
            this.hoverMode = hoverMode;
            this.dirty = true;
        }
    }

    public int getSpeedTier() {
        return speedTier;
    }

    public void setSpeedTier(int speedTier) {
        int clamped = Math.max(SPEED_PRECISION, Math.min(SPEED_SUPERSONIC, speedTier));
        if (this.speedTier != clamped) {
            this.speedTier = clamped;
            this.dirty = true;
        }
    }

    public boolean isAutoDescending() {
        return autoDescending;
    }

    public void setAutoDescending(boolean autoDescending) {
        if (this.autoDescending != autoDescending) {
            this.autoDescending = autoDescending;
            this.dirty = true;
        }
    }

    public boolean isAccelerating() {
        return accelerating;
    }

    public void setAccelerating(boolean accelerating) {
        if (this.accelerating != accelerating) {
            this.accelerating = accelerating;
            this.dirty = true;
        }
    }

    public boolean isGroundPounding() {
        return groundPounding;
    }

    public void setGroundPounding(boolean groundPounding) {
        if (this.groundPounding != groundPounding) {
            this.groundPounding = groundPounding;
            this.dirty = true;
        }
    }

    public float getFlightPitch() {
        return flightPitch;
    }

    public void setFlightPitch(float flightPitch) {
        this.flightPitch = flightPitch;
    }

    public float getFlightRoll() {
        return flightRoll;
    }

    public void setFlightRoll(float flightRoll) {
        this.flightRoll = flightRoll;
    }

    public int getUnibeamCooldown() {
        return unibeamCooldown;
    }

    public void setUnibeamCooldown(int unibeamCooldown) {
        int clamped = Math.max(0, unibeamCooldown);
        if (this.unibeamCooldown != clamped) {
            this.unibeamCooldown = clamped;
            this.dirty = true;
        }
    }

    public int getRepulsorCooldown() {
        return repulsorCooldown;
    }

    public void setRepulsorCooldown(int repulsorCooldown) {
        this.repulsorCooldown = Math.max(0, repulsorCooldown);
    }

    public int getRepulsorFlashTicks() {
        return repulsorFlashTicks;
    }

    public boolean isRepulsorRightHand() {
        return repulsorRightHand;
    }

    public void triggerRepulsorFlash(boolean rightHand) {
        this.repulsorFlashTicks = 8;
        this.repulsorRightHand = rightHand;
        this.dirty = true;
    }

    public int getUnibeamFlashTicks() {
        return unibeamFlashTicks;
    }

    public void triggerUnibeamFlash() {
        this.unibeamFlashTicks = 12;
        this.unibeamChargeTicks = 0;
        this.dirty = true;
    }

    public int getUnibeamChargeTicks() {
        return unibeamChargeTicks;
    }

    public boolean isChargingUnibeam() {
        return unibeamChargeTicks > 0;
    }

    public void beginUnibeamCharge() {
        if (this.unibeamChargeTicks != 1) {
            this.unibeamChargeTicks = 1;
            this.dirty = true;
        }
    }

    public void cancelUnibeamCharge() {
        if (this.unibeamChargeTicks != 0) {
            this.unibeamChargeTicks = 0;
            this.dirty = true;
        }
    }

    public boolean advanceUnibeamCharge() {
        if (this.unibeamChargeTicks <= 0) {
            return false;
        }
        if (this.unibeamChargeTicks < UNIBEAM_CHARGE_DURATION) {
            this.unibeamChargeTicks++;
            return false;
        }
        this.unibeamChargeTicks = 0;
        this.dirty = true;
        return true;
    }

    public void tickWeaponFlashes() {
        if (this.repulsorFlashTicks > 0) {
            this.repulsorFlashTicks--;
            if (this.repulsorFlashTicks == 0) {
                this.dirty = true;
            }
        }
        if (this.unibeamFlashTicks > 0) {
            this.unibeamFlashTicks--;
            if (this.unibeamFlashTicks == 0) {
                this.dirty = true;
            }
        }
        if (this.suitDeployTicks > 0) {
            this.suitDeployTicks--;
            if (this.suitDeployTicks == 0) {
                this.dirty = true;
            }
        }
    }

    public int getSuitDeployTicks() {
        return suitDeployTicks;
    }

    public void triggerSuitDeploy(int ticks) {
        int clamped = Math.max(0, Math.min(40, ticks));
        if (clamped > this.suitDeployTicks) {
            this.suitDeployTicks = clamped;
            this.dirty = true;
        }
    }

    public void tickWeaponTimers() {
        tickWeaponFlashes();
        if (this.unibeamCooldown > 0) {
            this.unibeamCooldown--;
            if (this.unibeamCooldown == 0) {
                this.dirty = true;
            }
        }
        if (this.repulsorCooldown > 0) {
            this.repulsorCooldown--;
        }
    }

    public boolean tryAcquireVisorToggleCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastVisorToggleTick >= 0
                && currentTick >= this.lastVisorToggleTick
                && currentTick - this.lastVisorToggleTick < minIntervalTicks) {
            return false;
        }
        this.lastVisorToggleTick = Math.max(0, currentTick);
        return true;
    }

    public boolean tryAcquireCallSuitCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastCallSuitTick >= 0
                && currentTick >= this.lastCallSuitTick
                && currentTick - this.lastCallSuitTick < minIntervalTicks) {
            return false;
        }
        this.lastCallSuitTick = Math.max(0, currentTick);
        return true;
    }

    public boolean tryAcquireSuitActionCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastSuitActionTick >= 0
                && currentTick >= this.lastSuitActionTick
                && currentTick - this.lastSuitActionTick < minIntervalTicks) {
            return false;
        }
        this.lastSuitActionTick = Math.max(0, currentTick);
        return true;
    }

    public boolean tryAcquireHangarCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastHangarActionTick >= 0
                && currentTick >= this.lastHangarActionTick
                && currentTick - this.lastHangarActionTick < minIntervalTicks) {
            return false;
        }
        this.lastHangarActionTick = Math.max(0, currentTick);
        return true;
    }

    public boolean tryAcquireSentryRecallCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastSentryRecallTick >= 0
                && currentTick >= this.lastSentryRecallTick
                && currentTick - this.lastSentryRecallTick < minIntervalTicks) {
            return false;
        }
        this.lastSentryRecallTick = Math.max(0, currentTick);
        return true;
    }

    public boolean tryAcquireRemoteChunkLoadCooldown(long gameTime, int cooldownTicks) {
        if (this.lastRemoteChunkLoadGameTime != Long.MIN_VALUE
                && gameTime >= this.lastRemoteChunkLoadGameTime
                && gameTime - this.lastRemoteChunkLoadGameTime < cooldownTicks) {
            return false;
        }
        this.lastRemoteChunkLoadGameTime = gameTime;
        return true;
    }

    public boolean tryAcquireHousePartyAttemptCooldown(long gameTime, int cooldownTicks) {
        if (this.lastHousePartyAttemptGameTime != Long.MIN_VALUE
                && gameTime >= this.lastHousePartyAttemptGameTime
                && gameTime - this.lastHousePartyAttemptGameTime < cooldownTicks) {
            return false;
        }
        this.lastHousePartyAttemptGameTime = gameTime;
        return true;
    }

    public boolean canTriggerHouseParty(long gameTime, int cooldownTicks) {
        return this.lastHousePartyGameTime == Long.MIN_VALUE
                || gameTime < this.lastHousePartyGameTime
                || gameTime - this.lastHousePartyGameTime >= cooldownTicks;
    }

    public long getHousePartyCooldownRemainingSeconds(long gameTime, int cooldownTicks) {
        if (canTriggerHouseParty(gameTime, cooldownTicks)) {
            return 0L;
        }
        return ((cooldownTicks - (gameTime - this.lastHousePartyGameTime)) + 19L) / 20L;
    }

    public void markHousePartyTriggered(long gameTime) {
        this.lastHousePartyGameTime = gameTime;
    }

    public boolean isHudEnabled() {
        return hudEnabled;
    }

    public void setHudEnabled(boolean hudEnabled) {
        if (this.hudEnabled != hudEnabled) {
            this.hudEnabled = hudEnabled;
            this.dirty = true;
        }
    }

    public boolean isJarvisEnabled() {
        return jarvisEnabled;
    }

    public void setJarvisEnabled(boolean jarvisEnabled) {
        if (this.jarvisEnabled != jarvisEnabled) {
            this.jarvisEnabled = jarvisEnabled;
            this.dirty = true;
        }
    }

    public boolean isHostileHighlightEnabled() {
        return hostileHighlightEnabled;
    }

    public void setHostileHighlightEnabled(boolean hostileHighlightEnabled) {
        if (this.hostileHighlightEnabled != hostileHighlightEnabled) {
            this.hostileHighlightEnabled = hostileHighlightEnabled;
            this.dirty = true;
        }
    }

    public int getSelectedWeapon() {
        return selectedWeapon;
    }

    public void setSelectedWeapon(int selectedWeapon) {
        int wrapped = ((selectedWeapon % 3) + 3) % 3;
        if (this.selectedWeapon != wrapped) {
            this.selectedWeapon = wrapped;
            this.dirty = true;
        }
    }

    public int getLockedTargetEntityId() {
        return lockedTargetEntityId;
    }

    public void setLockedTargetEntityId(int lockedTargetEntityId) {
        if (this.lockedTargetEntityId != lockedTargetEntityId) {
            this.lockedTargetEntityId = lockedTargetEntityId;
            this.dirty = true;
        }
    }

    public void setFlightInputs(float forward, float strafe, boolean ascend, boolean descend, boolean boost) {
        this.inputForward = forward;
        this.inputStrafe = strafe;
        this.inputAscend = ascend;
        this.inputDescend = descend;
        this.inputBoost = boost;
    }

    public float getInputForward() {
        return inputForward;
    }

    public float getInputStrafe() {
        return inputStrafe;
    }

    public boolean isInputAscend() {
        return inputAscend;
    }

    public boolean isInputDescend() {
        return inputDescend;
    }

    public boolean isInputBoost() {
        return inputBoost;
    }

    public boolean consumeDirty() {
        boolean wasDirty = dirty;
        dirty = false;
        return wasDirty;
    }

    public void markDirty() {
        this.dirty = true;
    }

    public void copyFrom(SuitStateAttachment other) {
        this.flightActive = other.flightActive;
        this.hoverMode = other.hoverMode;
        this.speedTier = other.speedTier;
        this.autoDescending = other.autoDescending;
        this.accelerating = other.accelerating;
        this.groundPounding = other.groundPounding;
        this.flightPitch = other.flightPitch;
        this.flightRoll = other.flightRoll;
        this.unibeamCooldown = other.unibeamCooldown;
        this.repulsorCooldown = other.repulsorCooldown;
        this.repulsorFlashTicks = other.repulsorFlashTicks;
        this.repulsorRightHand = other.repulsorRightHand;
        this.unibeamFlashTicks = other.unibeamFlashTicks;
        this.unibeamChargeTicks = other.unibeamChargeTicks;
        this.hudEnabled = other.hudEnabled;
        this.hostileHighlightEnabled = other.hostileHighlightEnabled;
        this.selectedWeapon = other.selectedWeapon;
        this.lockedTargetEntityId = other.lockedTargetEntityId;
        this.jarvisEnabled = other.jarvisEnabled;
        this.suitDeployTicks = other.suitDeployTicks;
    }
}
