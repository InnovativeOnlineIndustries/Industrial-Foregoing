/*
 * This file is part of Industrial Foregoing.
 *
 * Copyright 2021, Buuz135
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of
 * this software and associated documentation files (the "Software"), to deal in the
 * Software without restriction, including without limitation the rights to use, copy,
 * modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
 * and to permit persons to whom the Software is furnished to do so, subject to the
 * following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies
 * or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
 * INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
 * PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE
 * FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE,
 * ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.buuz135.industrial.utils;

import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.plugin.RecipeViewerHelper;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.*;

public class CraftingUtils {

    private static final Map<RecipeMap, Map<Integer, List<CraftingRecipe>>> recipesBySize = new WeakHashMap<>();

    public static ItemStack[] ingredientStacks(Ingredient ingredient) {
        return ingredient.items().map(Holder::value).map(Item::getDefaultInstance).toArray(ItemStack[]::new);
    }

    public static ItemStack[] ingredientStacks(SizedIngredient ingredient) {
        return ingredient.ingredient().items().map(item -> new ItemStack(item, ingredient.count())).toArray(ItemStack[]::new);
    }

    public static Ingredient ingredient(TagKey<Item> tag) {
        var items = BuiltInRegistries.ITEM;
        return Ingredient.of(items.get(tag).orElseGet(() -> HolderSet.emptyNamed(items, tag)));
    }

    @SuppressWarnings("unchecked")
    public static <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> getRecipeHolders(Level level, RecipeType<T> type) {
        if (level.recipeAccess() instanceof RecipeManager manager) {
            return manager.getRecipes().stream()
                    .filter(recipe -> recipe.value().getType() == type)
                    .map(recipe -> (RecipeHolder<T>) recipe)
                    .toList();
        }
        return RecipeViewerHelper.clientRecipes().byType(type);
    }

    public static ItemStack findOutput(int size, ItemStack input, Level world) {
        if (input.getCount() < size * size) return ItemStack.EMPTY;
        List<ItemStack> inputs = new ArrayList<>();
        for (int i = 0; i < size * size; i++) inputs.add(input.copyWithCount(1));
        var craftingInput = CraftingInput.of(size, size, inputs);
        for (CraftingRecipe recipe : getRecipesWithSize(size, world)) {
            if (recipe.matches(craftingInput, world)) return recipe.assemble(craftingInput);
        }
        return ItemStack.EMPTY;
    }

    private static synchronized List<CraftingRecipe> getRecipesWithSize(int size, Level world) {
        var recipeMap = getRecipeMap(world);
        return recipesBySize.computeIfAbsent(recipeMap, ignored -> new Int2ObjectArrayMap<>())
                .computeIfAbsent(size, dimension -> recipeMap.byType(RecipeType.CRAFTING).stream()
                        .map(RecipeHolder::value)
                        .filter(recipe -> canCraftInDimensions(recipe, dimension) && allIngredientsEqual(recipe))
                        .toList());
    }

    private static RecipeMap getRecipeMap(Level world) {
        return world.recipeAccess() instanceof RecipeManager manager ? manager.recipeMap() : RecipeViewerHelper.clientRecipes();
    }

    private static boolean canCraftInDimensions(CraftingRecipe recipe, int size) {
        if (recipe instanceof ShapedRecipe shapedRecipe) {
            return shapedRecipe.getWidth() == size && shapedRecipe.getHeight() == size;
        } else if (recipe instanceof ShapelessRecipe shapelessRecipe) {
            return shapelessRecipe.placementInfo().ingredients().size() == (size * size);
        }
        return true;
    }

    private static boolean allIngredientsEqual(CraftingRecipe recipe) {
        List<Ingredient> ingredients = recipe.placementInfo().ingredients();
        int count = ingredients.size();
        if (count <= 1) {
            return true;
        }
        Ingredient firstIngredient = ingredients.getFirst();
        for (int i = 1; i < count; i++) {
            Ingredient ingredient = ingredients.get(i);
            if (!firstIngredient.equals(ingredient)) {
                return false;
            }
        }
        return true;
    }


    public static ItemStack getSmeltOutput(Level world, ItemStack stack) {
        var input = new SingleRecipeInput(stack);
        return getRecipeMap(world).getRecipesFor(RecipeType.SMELTING, input, world)
                .findFirst().map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    public static ItemStack getCrushOutput(Level world, ItemStack stack) {
        for (var holder : getRecipeMap(world).byType(ModuleCore.CRUSHER_TYPE.get())) {
            var recipe = holder.value();
            if (recipe.input.test(stack)) {
                var output = recipe.output.items().findFirst();
                if (output.isPresent()) return output.get().value().getDefaultInstance();
            }
        }
        return ItemStack.EMPTY;
    }

}
