package com.stark.ironman.suit.combatmode;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

/**
 * Persisted player attachment tracking active Combat Mode locked hand slots and safely stashed
 * displaced items so switching into/out of Suit Combat Mode never loses player gear.
 */
public class CombatModeAttachment {
    public static final Codec<CombatModeAttachment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("active", false).forGetter(CombatModeAttachment::isActive),
            Codec.STRING.optionalFieldOf("modeKey", "").forGetter(CombatModeAttachment::getModeKey),
            Codec.INT.optionalFieldOf("boundSlot", -1).forGetter(CombatModeAttachment::getBoundSlot),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("stashedMain", ItemStack.EMPTY)
                    .forGetter(CombatModeAttachment::getStashedMain),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("stashedOffhand", ItemStack.EMPTY)
                    .forGetter(CombatModeAttachment::getStashedOffhand)
    ).apply(instance, CombatModeAttachment::new));

    private boolean active;
    private String modeKey = "";
    private int boundSlot = -1;
    private ItemStack stashedMain = ItemStack.EMPTY;
    private ItemStack stashedOffhand = ItemStack.EMPTY;
    private boolean dirty;
    private transient int lastHolsterTick = -1;

    public boolean tryAcquireHolsterCooldown(int currentTick, int minIntervalTicks) {
        if (this.lastHolsterTick >= 0
                && currentTick >= this.lastHolsterTick
                && currentTick - this.lastHolsterTick < minIntervalTicks) {
            return false;
        }
        this.lastHolsterTick = Math.max(0, currentTick);
        return true;
    }

    public CombatModeAttachment() {
    }

    public CombatModeAttachment(
            boolean active,
            String modeKey,
            int boundSlot,
            ItemStack stashedMain,
            ItemStack stashedOffhand
    ) {
        this.active = active;
        this.modeKey = modeKey == null ? "" : modeKey;
        this.boundSlot = boundSlot;
        this.stashedMain = stashedMain == null ? ItemStack.EMPTY : stashedMain;
        this.stashedOffhand = stashedOffhand == null ? ItemStack.EMPTY : stashedOffhand;
    }

    public boolean isActive() {
        return active;
    }

    public String getModeKey() {
        return modeKey;
    }

    public int getBoundSlot() {
        return boundSlot;
    }

    public ItemStack getStashedMain() {
        return stashedMain;
    }

    public ItemStack getStashedOffhand() {
        return stashedOffhand;
    }

    public void setDeployed(String modeKey, int boundSlot, ItemStack stashedMain, ItemStack stashedOffhand) {
        this.active = true;
        this.modeKey = modeKey == null ? "" : modeKey;
        this.boundSlot = boundSlot;
        this.stashedMain = stashedMain == null ? ItemStack.EMPTY : stashedMain.copy();
        this.stashedOffhand = stashedOffhand == null ? ItemStack.EMPTY : stashedOffhand.copy();
        this.dirty = true;
    }

    public void setPendingRestore(ItemStack stashedMain, ItemStack stashedOffhand) {
        this.active = false;
        this.modeKey = "";
        this.boundSlot = -1;
        this.stashedMain = stashedMain == null ? ItemStack.EMPTY : stashedMain.copy();
        this.stashedOffhand = stashedOffhand == null ? ItemStack.EMPTY : stashedOffhand.copy();
        this.dirty = true;
    }

    public void clearState() {
        if (this.active || !this.modeKey.isEmpty() || this.boundSlot >= 0
                || !this.stashedMain.isEmpty() || !this.stashedOffhand.isEmpty()) {
            this.active = false;
            this.modeKey = "";
            this.boundSlot = -1;
            this.stashedMain = ItemStack.EMPTY;
            this.stashedOffhand = ItemStack.EMPTY;
            this.dirty = true;
        }
    }

    public boolean consumeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    public void applyClientSync(boolean active, String modeKey, int boundSlot) {
        this.active = active;
        this.modeKey = modeKey == null ? "" : modeKey;
        this.boundSlot = boundSlot;
    }
}
