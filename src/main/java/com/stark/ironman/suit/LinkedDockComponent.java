package com.stark.ironman.suit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * DataComponent binding a {@code SuitRemoteItem} to a home {@code ChargingStationBlockEntity} coordinate.
 */
public record LinkedDockComponent(ResourceLocation dimensionId, BlockPos pos) {
    public static final Codec<LinkedDockComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("dimension").forGetter(LinkedDockComponent::dimensionId),
            BlockPos.CODEC.fieldOf("pos").forGetter(LinkedDockComponent::pos)
    ).apply(instance, LinkedDockComponent::new));

    public static final StreamCodec<ByteBuf, LinkedDockComponent> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, LinkedDockComponent::dimensionId,
            BlockPos.STREAM_CODEC, LinkedDockComponent::pos,
            LinkedDockComponent::new
    );
}
