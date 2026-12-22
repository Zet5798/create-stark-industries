package com.stark.ironman.suit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Multi-dock DataComponent storing up to {@value #MAX_DOCKS} named {@code ChargingStationBlockEntity}
 * hangar coordinates on a single {@code SuitRemoteItem}, alongside the active target index.
 */
public record LinkedHangarComponent(List<DockEntry> docks, int activeIndex) {
    public static final int MAX_DOCKS = 8;
    public static final int MAX_LABEL_LENGTH = 24;
    public static final LinkedHangarComponent EMPTY = new LinkedHangarComponent(List.of(), 0);

    public record DockEntry(ResourceLocation dimensionId, BlockPos pos, String label) {
        public static final Codec<DockEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("dimension").forGetter(DockEntry::dimensionId),
                BlockPos.CODEC.fieldOf("pos").forGetter(DockEntry::pos),
                Codec.STRING.optionalFieldOf("label", "").forGetter(DockEntry::label)
        ).apply(instance, (dim, pos, label) -> new DockEntry(dim, pos, sanitizeLabel(label))));

        public static final StreamCodec<ByteBuf, DockEntry> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, DockEntry::dimensionId,
                BlockPos.STREAM_CODEC, DockEntry::pos,
                ByteBufCodecs.stringUtf8(MAX_LABEL_LENGTH), DockEntry::label,
                (dim, pos, label) -> new DockEntry(dim, pos, sanitizeLabel(label))
        );

        public DockEntry {
            pos = pos.immutable();
            label = sanitizeLabel(label);
        }

        public boolean matchesLocation(ResourceLocation dim, BlockPos otherPos) {
            return this.dimensionId.equals(dim) && this.pos.equals(otherPos);
        }

        public LinkedDockComponent toLinkedDock() {
            return new LinkedDockComponent(dimensionId, pos);
        }

        public String displayLabel(int slotIndex) {
            return label.isEmpty() ? ("Dock #" + (slotIndex + 1)) : label;
        }
    }

    public static final Codec<LinkedHangarComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            DockEntry.CODEC.listOf().fieldOf("docks").forGetter(LinkedHangarComponent::docks),
            Codec.INT.optionalFieldOf("active_index", 0).forGetter(LinkedHangarComponent::activeIndex)
    ).apply(instance, LinkedHangarComponent::new));

    public static final StreamCodec<ByteBuf, LinkedHangarComponent> STREAM_CODEC = StreamCodec.composite(
            DockEntry.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_DOCKS)), LinkedHangarComponent::docks,
            ByteBufCodecs.VAR_INT, LinkedHangarComponent::activeIndex,
            LinkedHangarComponent::new
    );

    public LinkedHangarComponent {
        List<DockEntry> trimmed = docks.size() > MAX_DOCKS
                ? List.copyOf(docks.subList(0, MAX_DOCKS))
                : List.copyOf(docks);
        docks = trimmed;
        activeIndex = trimmed.isEmpty() ? 0 : Math.max(0, Math.min(trimmed.size() - 1, activeIndex));
    }

    public static LinkedHangarComponent fromLegacy(LinkedDockComponent legacy) {
        if (legacy == null) {
            return EMPTY;
        }
        return new LinkedHangarComponent(
                List.of(new DockEntry(legacy.dimensionId(), legacy.pos(), "Dock #1")),
                0
        );
    }

    public static String sanitizeLabel(@Nullable String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        String trimmed = raw.trim();
        boolean lastWasSpace = false;
        for (int i = 0; i < trimmed.length() && sb.length() < MAX_LABEL_LENGTH; i++) {
            char c = trimmed.charAt(i);
            if (c == '\u00A7') {
                i++;
                continue;
            }
            if (c < 32 || c == 127) {
                if (!lastWasSpace && sb.length() > 0) {
                    sb.append(' ');
                    lastWasSpace = true;
                }
                continue;
            }
            if (c == ' ') {
                if (!lastWasSpace && sb.length() > 0) {
                    sb.append(' ');
                    lastWasSpace = true;
                }
            } else {
                sb.append(c);
                lastWasSpace = false;
            }
        }
        return sb.toString().trim();
    }

    public boolean isEmpty() {
        return docks.isEmpty();
    }

    public @Nullable DockEntry getActiveEntry() {
        if (docks.isEmpty()) {
            return null;
        }
        return docks.get(activeIndex);
    }

    public @Nullable DockEntry getEntry(int index) {
        if (index < 0 || index >= docks.size()) {
            return null;
        }
        return docks.get(index);
    }

    public @Nullable LinkedDockComponent toActiveLinkedDock() {
        DockEntry entry = getActiveEntry();
        return entry != null ? entry.toLinkedDock() : null;
    }

    /**
     * Adds a new dock entry (up to {@link #MAX_DOCKS}), or updates the existing entry matching
     * the same dimension and block position (preserving a user-assigned label if {@code defaultLabel}
     * is blank or updating when explicitly provided). Returns {@code null} if the hangar is already full.
     */
    public @Nullable LinkedHangarComponent withAddedOrUpdated(ResourceLocation dim, BlockPos pos, String defaultLabel) {
        List<DockEntry> next = new ArrayList<>(docks);
        for (int i = 0; i < next.size(); i++) {
            DockEntry existing = next.get(i);
            if (existing.matchesLocation(dim, pos)) {
                String updatedLabel = existing.label().isEmpty() ? sanitizeLabel(defaultLabel) : existing.label();
                next.set(i, new DockEntry(dim, pos, updatedLabel));
                return new LinkedHangarComponent(next, i);
            }
        }
        if (next.size() >= MAX_DOCKS) {
            return null;
        }
        String label = sanitizeLabel(defaultLabel);
        if (label.isEmpty()) {
            label = "Dock #" + (next.size() + 1);
        }
        next.add(new DockEntry(dim, pos, label));
        return new LinkedHangarComponent(next, next.size() - 1);
    }

    public LinkedHangarComponent withActiveIndex(int index) {
        if (docks.isEmpty()) {
            return EMPTY;
        }
        int clamped = Math.max(0, Math.min(docks.size() - 1, index));
        return clamped == activeIndex ? this : new LinkedHangarComponent(docks, clamped);
    }

    public LinkedHangarComponent withRenamed(int index, String newLabel) {
        if (index < 0 || index >= docks.size()) {
            return this;
        }
        List<DockEntry> next = new ArrayList<>(docks);
        DockEntry old = next.get(index);
        String sanitized = sanitizeLabel(newLabel);
        next.set(index, new DockEntry(old.dimensionId(), old.pos(), sanitized.isEmpty() ? ("Dock #" + (index + 1)) : sanitized));
        return new LinkedHangarComponent(next, activeIndex);
    }

    public LinkedHangarComponent withRemoved(int index) {
        if (index < 0 || index >= docks.size()) {
            return this;
        }
        List<DockEntry> next = new ArrayList<>(docks);
        next.remove(index);
        int nextActive = next.isEmpty() ? 0 : Math.min(activeIndex, next.size() - 1);
        if (index < activeIndex) {
            nextActive = Math.max(0, activeIndex - 1);
        }
        return new LinkedHangarComponent(next, nextActive);
    }
}
