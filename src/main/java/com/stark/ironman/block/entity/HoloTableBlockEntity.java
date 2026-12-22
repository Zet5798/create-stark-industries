package com.stark.ironman.block.entity;

import com.stark.ironman.item.ArcReactorItem;
import com.stark.ironman.item.SuitBlueprintItem;
import com.stark.ironman.item.armor.IronManArmorItem;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModBlockEntities;
import com.stark.ironman.registry.ModItems;
import com.stark.ironman.suit.HelmetStyle;
import com.stark.ironman.suit.SuitColorPreset;
import com.stark.ironman.suit.SuitCustomizationHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Interactive Stark holographic projection table cycling between 3D Suit CAD Blueprints,
 * 24-block Tactical Threat Radar, and Arc Reactor Core Diagnostics.
 */
public class HoloTableBlockEntity extends BlockEntity {
    public static final int MODE_SUIT_BLUEPRINT = 0;
    public static final int MODE_TACTICAL_RADAR = 1;
    public static final int MODE_ARC_DIAGNOSTIC = 2;
    public static final int MODE_COUNT = 3;

    private int projectionMode = MODE_SUIT_BLUEPRINT;
    private int tierOrdinal = IronManSuitTier.ADVANCED.ordinal();
    private ItemStack previewStack = ItemStack.EMPTY;

    private transient int cachedTierOrd = -1;
    private transient SuitColorPreset cachedPreset = SuitColorPreset.CLASSIC;
    private transient HelmetStyle cachedHelmetStyle = HelmetStyle.STANDARD;
    private transient ItemStack[] cachedVirtualSuit;

    public HoloTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOLO_TABLE.get(), pos, state);
    }

    public int getProjectionMode() {
        return projectionMode;
    }

    public void setProjectionMode(int mode) {
        int wrapped = ((mode % MODE_COUNT) + MODE_COUNT) % MODE_COUNT;
        if (this.projectionMode != wrapped) {
            this.projectionMode = wrapped;
            setChanged();
            StationBlockEntityHelper.syncToClient(this);
        }
    }

    public int cycleMode() {
        int next = (this.projectionMode + 1) % MODE_COUNT;
        setProjectionMode(next);
        return next;
    }

    public IronManSuitTier getProjectedTier() {
        IronManSuitTier[] tiers = IronManSuitTier.values();
        return tiers[Math.max(0, Math.min(tiers.length - 1, tierOrdinal))];
    }

    public void setProjectedTier(IronManSuitTier tier) {
        int ord = tier.ordinal();
        if (this.tierOrdinal != ord || !this.previewStack.isEmpty()) {
            this.tierOrdinal = ord;
            this.previewStack = ItemStack.EMPTY;
            invalidateCachedSuit();
            setChanged();
            StationBlockEntityHelper.syncToClient(this);
        }
    }

    public IronManSuitTier cycleTier() {
        IronManSuitTier[] tiers = IronManSuitTier.values();
        IronManSuitTier next = tiers[(this.tierOrdinal + 1) % tiers.length];
        setProjectedTier(next);
        return next;
    }

    public ItemStack getPreviewStack() {
        return previewStack;
    }

    public boolean canInspectItem(ItemStack held) {
        return !held.isEmpty() && (held.getItem() instanceof IronManArmorItem
                || held.getItem() instanceof SuitBlueprintItem
                || held.getItem() instanceof ArcReactorItem);
    }

    /**
     * Stamps a scanned armor piece, suit blueprint, or Arc Reactor onto the projector
     * without consuming or removing the player's held item.
     */
    public boolean inspectItem(ItemStack held) {
        if (held.isEmpty()) {
            return false;
        }
        if (held.getItem() instanceof IronManArmorItem armor) {
            this.tierOrdinal = armor.getSuitTier().ordinal();
            this.previewStack = held.copyWithCount(1);
            this.projectionMode = MODE_SUIT_BLUEPRINT;
            invalidateCachedSuit();
            setChanged();
            StationBlockEntityHelper.syncToClient(this);
            return true;
        }
        if (held.getItem() instanceof SuitBlueprintItem bp) {
            this.tierOrdinal = bp.getTargetTier().ordinal();
            this.previewStack = held.copyWithCount(1);
            this.projectionMode = MODE_SUIT_BLUEPRINT;
            invalidateCachedSuit();
            setChanged();
            StationBlockEntityHelper.syncToClient(this);
            return true;
        }
        if (held.getItem() instanceof ArcReactorItem) {
            this.previewStack = held.copyWithCount(1);
            this.projectionMode = MODE_ARC_DIAGNOSTIC;
            invalidateCachedSuit();
            setChanged();
            StationBlockEntityHelper.syncToClient(this);
            return true;
        }
        return false;
    }

    /**
     * Builds or retrieves cached virtual 4-piece armor stacks matching the projected tier & custom styling.
     */
    public ItemStack[] getProjectedArmorSet() {
        IronManSuitTier tier = getProjectedTier();
        SuitColorPreset preset = previewStack.isEmpty() || !tier.supportsColorPresets()
                ? SuitColorPreset.CLASSIC
                : SuitCustomizationHelper.getColorPreset(previewStack);
        HelmetStyle style = previewStack.isEmpty()
                ? HelmetStyle.STANDARD
                : SuitCustomizationHelper.getHelmetStyle(previewStack);

        if (cachedVirtualSuit == null || cachedTierOrd != tier.ordinal()
                || cachedPreset != preset || cachedHelmetStyle != style) {
            cachedTierOrd = tier.ordinal();
            cachedPreset = preset;
            cachedHelmetStyle = style;
            var slotMap = ModItems.SUIT_SETS.get(tier);
            ArmorItem.Type[] types = {
                    ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS
            };
            ItemStack[] built = new ItemStack[4];
            for (int i = 0; i < 4; i++) {
                ItemStack piece = slotMap.get(types[i]).get().getDefaultInstance();
                if (preset != SuitColorPreset.CLASSIC) {
                    SuitCustomizationHelper.setColorPreset(piece, preset);
                }
                if (types[i] == ArmorItem.Type.HELMET && style != HelmetStyle.STANDARD) {
                    SuitCustomizationHelper.setHelmetStyle(piece, style);
                }
                built[i] = piece;
            }
            cachedVirtualSuit = built;
        }
        return cachedVirtualSuit;
    }

    private void invalidateCachedSuit() {
        cachedVirtualSuit = null;
        cachedTierOrd = -1;
    }

    public static String getModeLangKey(int mode) {
        return switch (((mode % MODE_COUNT) + MODE_COUNT) % MODE_COUNT) {
            case MODE_TACTICAL_RADAR -> "message.ironman.holo_table.mode_radar";
            case MODE_ARC_DIAGNOSTIC -> "message.ironman.holo_table.mode_reactor";
            default -> "message.ironman.holo_table.mode_suit";
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("ProjectionMode", projectionMode);
        tag.putInt("TierOrdinal", tierOrdinal);
        if (!previewStack.isEmpty()) {
            tag.put("PreviewStack", previewStack.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int rawMode = tag.getInt("ProjectionMode");
        this.projectionMode = ((rawMode % MODE_COUNT) + MODE_COUNT) % MODE_COUNT;
        IronManSuitTier[] tiers = IronManSuitTier.values();
        int rawTier = tag.getInt("TierOrdinal");
        this.tierOrdinal = Math.max(0, Math.min(tiers.length - 1, rawTier));
        if (tag.contains("PreviewStack")) {
            this.previewStack = ItemStack.parseOptional(registries, tag.getCompound("PreviewStack"));
        } else {
            this.previewStack = ItemStack.EMPTY;
        }
        invalidateCachedSuit();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
