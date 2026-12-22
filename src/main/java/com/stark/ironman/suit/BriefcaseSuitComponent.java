package com.stark.ironman.suit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

/**
 * DataComponent storing the four folded Mark V armor pieces carried inside a {@code SuitBriefcaseItem}.
 */
public record BriefcaseSuitComponent(
        ItemStack helmet,
        ItemStack chestplate,
        ItemStack leggings,
        ItemStack boots
) {
    public static final BriefcaseSuitComponent EMPTY = new BriefcaseSuitComponent(
            ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY
    );

    public static final Codec<BriefcaseSuitComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.OPTIONAL_CODEC.fieldOf("helmet").forGetter(BriefcaseSuitComponent::helmet),
            ItemStack.OPTIONAL_CODEC.fieldOf("chestplate").forGetter(BriefcaseSuitComponent::chestplate),
            ItemStack.OPTIONAL_CODEC.fieldOf("leggings").forGetter(BriefcaseSuitComponent::leggings),
            ItemStack.OPTIONAL_CODEC.fieldOf("boots").forGetter(BriefcaseSuitComponent::boots)
    ).apply(instance, BriefcaseSuitComponent::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, BriefcaseSuitComponent> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, BriefcaseSuitComponent::helmet,
            ItemStack.OPTIONAL_STREAM_CODEC, BriefcaseSuitComponent::chestplate,
            ItemStack.OPTIONAL_STREAM_CODEC, BriefcaseSuitComponent::leggings,
            ItemStack.OPTIONAL_STREAM_CODEC, BriefcaseSuitComponent::boots,
            BriefcaseSuitComponent::new
    );

    public BriefcaseSuitComponent {
        helmet = helmet == null ? ItemStack.EMPTY : helmet.copy();
        chestplate = chestplate == null ? ItemStack.EMPTY : chestplate.copy();
        leggings = leggings == null ? ItemStack.EMPTY : leggings.copy();
        boots = boots == null ? ItemStack.EMPTY : boots.copy();
    }

    public boolean isEmpty() {
        return helmet.isEmpty() && chestplate.isEmpty() && leggings.isEmpty() && boots.isEmpty();
    }

    public int countPieces() {
        int c = 0;
        if (!helmet.isEmpty()) c++;
        if (!chestplate.isEmpty()) c++;
        if (!leggings.isEmpty()) c++;
        if (!boots.isEmpty()) c++;
        return c;
    }

    public ItemStack getSlot(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> helmet.copy();
            case CHEST -> chestplate.copy();
            case LEGS -> leggings.copy();
            case FEET -> boots.copy();
            default -> ItemStack.EMPTY;
        };
    }

    public BriefcaseSuitComponent withSlot(EquipmentSlot slot, ItemStack stack) {
        ItemStack safe = stack == null ? ItemStack.EMPTY : stack.copy();
        return switch (slot) {
            case HEAD -> new BriefcaseSuitComponent(safe, chestplate, leggings, boots);
            case CHEST -> new BriefcaseSuitComponent(helmet, safe, leggings, boots);
            case LEGS -> new BriefcaseSuitComponent(helmet, chestplate, safe, boots);
            case FEET -> new BriefcaseSuitComponent(helmet, chestplate, leggings, safe);
            default -> this;
        };
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof BriefcaseSuitComponent other)) {
            return false;
        }
        return ItemStack.matches(this.helmet, other.helmet)
                && ItemStack.matches(this.chestplate, other.chestplate)
                && ItemStack.matches(this.leggings, other.leggings)
                && ItemStack.matches(this.boots, other.boots);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                stackHash(this.helmet),
                stackHash(this.chestplate),
                stackHash(this.leggings),
                stackHash(this.boots)
        );
    }

    private static int stackHash(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        return Objects.hash(stack.getCount(), ItemStack.hashItemAndComponents(stack));
    }
}
