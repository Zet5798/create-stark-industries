package com.stark.ironman.suit.combatmode;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.UUID;

/**
 * Unforgable marker attached to materialized suit Combat Mode weapons and shields so
 * projections are owner-locked, non-droppable, and auto-dissolve if removed from hand.
 */
public record ManifestedWeaponComponent(UUID ownerId, String formId) {
    public static final Codec<ManifestedWeaponComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("owner").forGetter(ManifestedWeaponComponent::ownerId),
            Codec.STRING.fieldOf("form").forGetter(ManifestedWeaponComponent::formId)
    ).apply(instance, ManifestedWeaponComponent::new));

    public static final StreamCodec<ByteBuf, ManifestedWeaponComponent> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ManifestedWeaponComponent::ownerId,
            ByteBufCodecs.STRING_UTF8, ManifestedWeaponComponent::formId,
            ManifestedWeaponComponent::new
    );
}
