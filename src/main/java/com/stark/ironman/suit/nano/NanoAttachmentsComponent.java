package com.stark.ironman.suit.nano;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable DataComponent persisted on a {@code NANOTECH} chestplate storing all unlocked
 * Nanotech attachments and the currently highlighted quick-swap attachment ID.
 */
public record NanoAttachmentsComponent(List<String> unlockedIds, String activeAttachmentId) {
    public static final NanoAttachmentsComponent EMPTY = new NanoAttachmentsComponent(List.of(), "");

    public static final Codec<NanoAttachmentsComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().fieldOf("unlocked").forGetter(NanoAttachmentsComponent::unlockedIds),
            Codec.STRING.optionalFieldOf("active", "").forGetter(NanoAttachmentsComponent::activeAttachmentId)
    ).apply(instance, NanoAttachmentsComponent::new));

    public static final StreamCodec<ByteBuf, NanoAttachmentsComponent> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), NanoAttachmentsComponent::unlockedIds,
            ByteBufCodecs.STRING_UTF8, NanoAttachmentsComponent::activeAttachmentId,
            NanoAttachmentsComponent::new
    );

    public NanoAttachmentsComponent {
        unlockedIds = unlockedIds == null ? List.of() : List.copyOf(unlockedIds);
        activeAttachmentId = activeAttachmentId == null ? "" : activeAttachmentId;
    }

    public boolean hasUnlocked(NanoAttachmentType type) {
        return type != null && unlockedIds.contains(type.getId());
    }

    public NanoAttachmentType getActiveType() {
        return NanoAttachmentType.byId(activeAttachmentId);
    }

    public NanoAttachmentsComponent withUnlocked(NanoAttachmentType type) {
        if (type == null || hasUnlocked(type)) {
            return this;
        }
        List<String> next = new ArrayList<>(unlockedIds);
        next.add(type.getId());
        String nextActive = activeAttachmentId.isBlank() ? type.getId() : activeAttachmentId;
        return new NanoAttachmentsComponent(Collections.unmodifiableList(next), nextActive);
    }

    public NanoAttachmentsComponent withActive(NanoAttachmentType type) {
        if (type == null) {
            return new NanoAttachmentsComponent(unlockedIds, "");
        }
        if (!hasUnlocked(type)) {
            return this;
        }
        return new NanoAttachmentsComponent(unlockedIds, type.getId());
    }
}
