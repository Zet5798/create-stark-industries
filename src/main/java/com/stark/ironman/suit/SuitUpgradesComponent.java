package com.stark.ironman.suit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable data component storing installed modular upgrade IDs on an Iron Man suit piece.
 */
public record SuitUpgradesComponent(List<String> upgrades) {
    public static final SuitUpgradesComponent EMPTY = new SuitUpgradesComponent(List.of());

    public static final Codec<SuitUpgradesComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.listOf().fieldOf("upgrades").forGetter(SuitUpgradesComponent::upgrades)
    ).apply(instance, SuitUpgradesComponent::new));

    public static final StreamCodec<ByteBuf, SuitUpgradesComponent> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), SuitUpgradesComponent::upgrades,
            SuitUpgradesComponent::new
    );

    public SuitUpgradesComponent {
        upgrades = List.copyOf(upgrades);
    }

    public int countOf(SuitUpgradeType type) {
        int count = 0;
        for (String id : upgrades) {
            if (type.getId().equals(id)) {
                count++;
            }
        }
        return count;
    }

    public SuitUpgradesComponent withAdded(SuitUpgradeType type, int maxSlots) {
        if (upgrades.size() >= maxSlots) {
            return this;
        }
        List<String> next = new ArrayList<>(upgrades);
        next.add(type.getId());
        return new SuitUpgradesComponent(Collections.unmodifiableList(next));
    }

    public SuitUpgradesComponent withRemovedLast() {
        if (upgrades.isEmpty()) {
            return this;
        }
        List<String> next = new ArrayList<>(upgrades.subList(0, upgrades.size() - 1));
        return new SuitUpgradesComponent(Collections.unmodifiableList(next));
    }
}
