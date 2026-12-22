package com.stark.ironman.registry;

import com.stark.ironman.IronManMod;
import com.stark.ironman.recipe.SuitAssemblyRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers custom data-driven {@link RecipeType}s and {@link RecipeSerializer}s for Stark workstations.
 */
public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, IronManMod.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, IronManMod.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<SuitAssemblyRecipe>> SUIT_ASSEMBLY_TYPE =
            RECIPE_TYPES.register("suit_assembly", () -> RecipeType.simple(IronManMod.id("suit_assembly")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SuitAssemblyRecipe>> SUIT_ASSEMBLY_SERIALIZER =
            RECIPE_SERIALIZERS.register("suit_assembly", SuitAssemblyRecipe.Serializer::new);

    private ModRecipes() {
    }
}
