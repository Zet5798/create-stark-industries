package com.stark.ironman.suit.heavy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable DataComponent storing permanently bolted heavy attachments installed on a
 * War Machine or Hulkbuster chestplate, plus the currently selected trigger channel.
 */
public record HeavyAttachmentsComponent(List<String> installedIds, String activeAttachmentId) {
    public static final HeavyAttachmentsComponent EMPTY = new HeavyAttachmentsComponent(List.of(), "");

    public static final Codec<HeavyAttachmentsComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().fieldOf("installed").forGetter(HeavyAttachmentsComponent::installedIds),
            Codec.STRING.optionalFieldOf("active", "").forGetter(HeavyAttachmentsComponent::activeAttachmentId)
    ).apply(instance, HeavyAttachmentsComponent::new));

    public static final StreamCodec<ByteBuf, HeavyAttachmentsComponent> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), HeavyAttachmentsComponent::installedIds,
            ByteBufCodecs.STRING_UTF8, HeavyAttachmentsComponent::activeAttachmentId,
            HeavyAttachmentsComponent::new
    );

    public HeavyAttachmentsComponent {
        installedIds = installedIds == null ? List.of() : List.copyOf(installedIds);
        activeAttachmentId = activeAttachmentId == null ? "" : activeAttachmentId;
    }

    public boolean hasInstalled(HeavyAttachmentType type) {
        return type != null && installedIds.contains(type.getId());
    }

    public HeavyAttachmentType getActiveType() {
        return HeavyAttachmentType.byId(activeAttachmentId);
    }

    public HeavyAttachmentsComponent withInstalled(HeavyAttachmentType type) {
        if (type == null || hasInstalled(type)) {
            return this;
        }
        List<String> next = new ArrayList<>(installedIds);
        next.add(type.getId());
        String nextActive = activeAttachmentId.isBlank() ? type.getId() : activeAttachmentId;
        return new HeavyAttachmentsComponent(Collections.unmodifiableList(next), nextActive);
    }

    public HeavyAttachmentsComponent withActive(HeavyAttachmentType type) {
        if (type == null) {
            return new HeavyAttachmentsComponent(installedIds, "");
        }
        if (!hasInstalled(type)) {
            return this;
        }
        return new HeavyAttachmentsComponent(installedIds, type.getId());
    }
}
