package com.stark.ironman.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.stark.ironman.item.armor.IronManSuitTier;
import com.stark.ironman.registry.ModRecipes;
import com.stark.ironman.suit.SuitAssemblyRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Data-driven {@code ironman:suit_assembly} recipe loaded from datapacks or KubeJS.
 * Converts seamlessly to {@link SuitAssemblyRecipes.AssemblyRecipe} for station, renderer, Goggles, and JEI consumers.
 */
public record SuitAssemblyRecipe(
        IronManSuitTier targetTier,
        ArmorItem.Type slotType,
        Ingredient base,
        Ingredient core,
        Ingredient plating,
        Ingredient tech,
        Optional<Item> blueprint,
        Item result,
        int energyCost,
        float unassistedFailureChance,
        Optional<Item> defectOutput
) implements Recipe<SuitAssemblyRecipeInput> {
    @Override
    public boolean matches(SuitAssemblyRecipeInput input, Level level) {
        return !input.base().isEmpty() && base.test(input.base())
                && !input.core().isEmpty() && core.test(input.core())
                && !input.plating().isEmpty() && plating.test(input.plating())
                && !input.tech().isEmpty() && tech.test(input.tech());
    }

    @Override
    public ItemStack assemble(SuitAssemblyRecipeInput input, HolderLookup.Provider registries) {
        return new ItemStack(result);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 4;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(result);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.SUIT_ASSEMBLY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.SUIT_ASSEMBLY_TYPE.get();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    public SuitAssemblyRecipes.AssemblyRecipe toAssemblyRecipe(ResourceLocation id) {
        @Nullable Item bpItem = blueprint.filter(i -> i != Items.AIR).orElse(null);
        @Nullable Item defectItem = defectOutput.filter(i -> i != Items.AIR).orElse(null);
        return new SuitAssemblyRecipes.AssemblyRecipe(
                id.getPath(),
                targetTier,
                slotType,
                ingredientItems(base),
                ingredientItems(core),
                ingredientItems(plating),
                ingredientItems(tech),
                bpItem != null ? () -> bpItem : null,
                () -> result,
                energyCost,
                unassistedFailureChance,
                defectItem != null ? () -> defectItem : null
        );
    }

    private static Set<Item> ingredientItems(Ingredient ingredient) {
        Set<Item> items = new LinkedHashSet<>();
        for (ItemStack stack : ingredient.getItems()) {
            if (!stack.isEmpty()) {
                items.add(stack.getItem());
            }
        }
        return Set.copyOf(items);
    }

    public static IronManSuitTier parseTier(String id) {
        for (IronManSuitTier tier : IronManSuitTier.values()) {
            if (tier.getSerializedName().equals(id)) {
                return tier;
            }
        }
        throw new IllegalArgumentException("Unknown ironman suit tier: " + id);
    }

    public static ArmorItem.Type parseSlot(String id) {
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            if (type.getSerializedName().equals(id)) {
                return type;
            }
        }
        // Also allow short alias "chest" / "legs" / "head" / "feet"
        return switch (id) {
            case "head", "helmet" -> ArmorItem.Type.HELMET;
            case "chest", "chestplate" -> ArmorItem.Type.CHESTPLATE;
            case "legs", "leggings" -> ArmorItem.Type.LEGGINGS;
            case "feet", "boots" -> ArmorItem.Type.BOOTS;
            default -> throw new IllegalArgumentException("Unknown armor slot: " + id);
        };
    }

    public static final class Serializer implements RecipeSerializer<SuitAssemblyRecipe> {
        private static final Codec<IronManSuitTier> TIER_CODEC = Codec.STRING.comapFlatMap(
                raw -> {
                    try {
                        return DataResult.success(parseTier(raw));
                    } catch (IllegalArgumentException e) {
                        return DataResult.error(e::getMessage);
                    }
                },
                IronManSuitTier::getSerializedName
        );
        private static final Codec<ArmorItem.Type> SLOT_CODEC = Codec.STRING.comapFlatMap(
                raw -> {
                    try {
                        return DataResult.success(parseSlot(raw));
                    } catch (IllegalArgumentException e) {
                        return DataResult.error(e::getMessage);
                    }
                },
                ArmorItem.Type::getSerializedName
        );

        public static final MapCodec<SuitAssemblyRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                TIER_CODEC.fieldOf("target_tier").forGetter(SuitAssemblyRecipe::targetTier),
                SLOT_CODEC.fieldOf("slot").forGetter(SuitAssemblyRecipe::slotType),
                Ingredient.CODEC_NONEMPTY.fieldOf("base").forGetter(SuitAssemblyRecipe::base),
                Ingredient.CODEC_NONEMPTY.fieldOf("core").forGetter(SuitAssemblyRecipe::core),
                Ingredient.CODEC_NONEMPTY.fieldOf("plating").forGetter(SuitAssemblyRecipe::plating),
                Ingredient.CODEC_NONEMPTY.fieldOf("tech").forGetter(SuitAssemblyRecipe::tech),
                BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("blueprint").forGetter(SuitAssemblyRecipe::blueprint),
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("result").forGetter(SuitAssemblyRecipe::result),
                Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("energy_cost", 4_000).forGetter(SuitAssemblyRecipe::energyCost),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("failure_chance", 0.0F).forGetter(SuitAssemblyRecipe::unassistedFailureChance),
                BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("defect_output").forGetter(SuitAssemblyRecipe::defectOutput)
        ).apply(instance, SuitAssemblyRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, SuitAssemblyRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::encode, Serializer::decode);

        private static void encode(RegistryFriendlyByteBuf buf, SuitAssemblyRecipe recipe) {
            ByteBufCodecs.STRING_UTF8.encode(buf, recipe.targetTier.getSerializedName());
            ByteBufCodecs.STRING_UTF8.encode(buf, recipe.slotType.getSerializedName());
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.base);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.core);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.plating);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.tech);
            buf.writeBoolean(recipe.blueprint.isPresent());
            recipe.blueprint.ifPresent(item -> buf.writeResourceLocation(BuiltInRegistries.ITEM.getKey(item)));
            buf.writeResourceLocation(BuiltInRegistries.ITEM.getKey(recipe.result));
            buf.writeVarInt(recipe.energyCost);
            buf.writeFloat(recipe.unassistedFailureChance);
            buf.writeBoolean(recipe.defectOutput.isPresent());
            recipe.defectOutput.ifPresent(item -> buf.writeResourceLocation(BuiltInRegistries.ITEM.getKey(item)));
        }

        private static SuitAssemblyRecipe decode(RegistryFriendlyByteBuf buf) {
            IronManSuitTier tier = parseTier(ByteBufCodecs.STRING_UTF8.decode(buf));
            ArmorItem.Type slot = parseSlot(ByteBufCodecs.STRING_UTF8.decode(buf));
            Ingredient base = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
            Ingredient core = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
            Ingredient plating = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
            Ingredient tech = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
            Optional<Item> blueprint = buf.readBoolean()
                    ? Optional.of(BuiltInRegistries.ITEM.get(buf.readResourceLocation()))
                    : Optional.empty();
            Item result = BuiltInRegistries.ITEM.get(buf.readResourceLocation());
            int energyCost = Math.max(0, buf.readVarInt());
            float rawFailChance = buf.readFloat();
            float failChance = Float.isFinite(rawFailChance)
                    ? Math.max(0.0F, Math.min(1.0F, rawFailChance))
                    : 0.0F;
            Optional<Item> defect = buf.readBoolean()
                    ? Optional.of(BuiltInRegistries.ITEM.get(buf.readResourceLocation()))
                    : Optional.empty();
            return new SuitAssemblyRecipe(tier, slot, base, core, plating, tech, blueprint, result, energyCost, failChance, defect);
        }

        @Override
        public MapCodec<SuitAssemblyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SuitAssemblyRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
