package com.stark.ironman.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/**
 * Four-slot {@link RecipeInput} matching the Suit Assembly Station slots
 * ({@code 0=base, 1=core, 2=plating, 3=tech}).
 */
public record SuitAssemblyRecipeInput(ItemStack base, ItemStack core, ItemStack plating, ItemStack tech)
        implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return switch (index) {
            case 0 -> base;
            case 1 -> core;
            case 2 -> plating;
            case 3 -> tech;
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public int size() {
        return 4;
    }
}
