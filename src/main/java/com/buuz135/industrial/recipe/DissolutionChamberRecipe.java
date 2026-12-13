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

package com.buuz135.industrial.recipe;

import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.utils.FluidUtils;
import com.buuz135.industrial.utils.Reference;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.util.InventoryUtil;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.criterion.RecipeUnlockedTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.conditions.RegisteredCondition;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.fluids.crafting.display.FluidStackSlotDisplay;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

public class DissolutionChamberRecipe implements Recipe<CraftingInput> {

    public static final MapCodec<DissolutionChamberRecipe> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            Ingredient.CODEC.listOf(0, 8).fieldOf("input").forGetter(o -> o.input),
            SizedFluidIngredient.CODEC.fieldOf("inputFluid").forGetter(o -> o.inputFluid),
            ItemStackTemplate.CODEC.optionalFieldOf("output").forGetter(o -> o.output),
            FluidStackTemplate.CODEC.optionalFieldOf("outputFluid").forGetter(o -> o.outputFluid),
            Codec.INT.fieldOf("processingTime").forGetter(o -> o.processingTime)
    ).apply(in, DissolutionChamberRecipe::new));

    public List<Ingredient> input;
    public SizedFluidIngredient inputFluid;
    public int processingTime;
    private final Optional<ItemStackTemplate> output;
    private final Optional<FluidStackTemplate> outputFluid;

    private DissolutionChamberRecipe(List<Ingredient> input, SizedFluidIngredient inputFluid, Optional<ItemStackTemplate> output,
                                     Optional<FluidStackTemplate> outputFluid, int processingTime) {
        this.input = input;
        this.inputFluid = inputFluid;
        this.processingTime = processingTime;
        this.output = output;
        this.outputFluid = outputFluid;
    }

    public DissolutionChamberRecipe(List<Ingredient> input, SizedFluidIngredient inputFluid, int processingTime,
                                    Optional<ItemStack> output, Optional<FluidStack> outputFluid) {
        this(input, inputFluid, output.map(ItemStackTemplate::fromNonEmptyStack),
                outputFluid.map(FluidStackTemplate::fromNonEmptyStack), processingTime);
    }

    public DissolutionChamberRecipe(List<Ingredient> input, FluidStack inputFluid, int processingTime, Optional<ItemStack> output, Optional<FluidStack> outputFluid) {
        this(input, new SizedFluidIngredient(FluidIngredient.of(inputFluid), inputFluid.getAmount()), processingTime, output, outputFluid);
    }

    public static void createRecipe(RecipeOutput recipeOutput, String name, DissolutionChamberRecipe recipe) {
        var rl = generateRL(name);
        var key = ResourceKey.create(Registries.RECIPE, rl);
        var advancementHolder = recipeOutput.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(key))
                .rewards(AdvancementRewards.Builder.recipe(key))
                .requirements(AdvancementRequirements.Strategy.OR).build(rl);
        List<ICondition> conditions = new ArrayList<>();
        if (recipe.output.isPresent())
            conditions.add(new RegisteredCondition<>(recipe.output.get().typeHolder().unwrapKey().orElseThrow()));
        recipeOutput.accept(key, recipe, advancementHolder, conditions.toArray(new ICondition[conditions.size()]));
    }

    public static Identifier generateRL(String key) {
        return Identifier.fromNamespaceAndPath(Reference.MOD_ID, "dissolution_chamber/" + key);
    }

    public boolean matches(ResourceHandler<ItemResource> handler, FluidTankComponent<?> tank) {
        if (input == null || tank == null || inputFluid == null || !inputFluid.test(tank.getFluid())) return false;
        List<ItemStack> remaining = new ArrayList<>(InventoryUtil.getStacks(handler));
        for (Ingredient ingredient : input) {
            int matchedSlot = 0;
            while (matchedSlot < remaining.size() && !ingredient.test(remaining.get(matchedSlot))) matchedSlot++;
            if (matchedSlot == remaining.size()) return false;
            remaining.remove(matchedSlot);
        }
        return remaining.isEmpty();
    }

    @Override
    public boolean matches(CraftingInput craftingInput, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(CraftingInput craftingInput) {
        return ItemStack.EMPTY;
    }


    public ItemStack getResultItem(HolderLookup.Provider provider) {
        return getItemOutput();
    }

    public ItemStack getItemOutput() {
        return output.map(ItemStackTemplate::create).orElse(ItemStack.EMPTY);
    }

    public FluidStack getFluidOutput() {
        return outputFluid.map(FluidStackTemplate::create).orElse(FluidStack.EMPTY);
    }

    @Override
    public List<RecipeDisplay> display() {
        var ingredients = new ArrayList<>(input.stream().map(Ingredient::display).toList());
        if (inputFluid != null) {
            for (var fluid : FluidUtils.ingredientStacks(inputFluid)) ingredients.add(new FluidStackSlotDisplay(fluid));
        }
        SlotDisplay result = output.<SlotDisplay>map(SlotDisplay.ItemStackSlotDisplay::new)
                .orElse(SlotDisplay.Empty.INSTANCE);
        return List.of(new ShapelessCraftingRecipeDisplay(ingredients, result,
                new SlotDisplay.ItemSlotDisplay(ModuleCore.DISSOLUTION_CHAMBER.getBlock().asItem().builtInRegistryHolder())));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    @Override
    public RecipeSerializer<? extends Recipe<CraftingInput>> getSerializer() {
        return ModuleCore.DISSOLUTION_SERIALIZER.get();
    }

    @Override
    public RecipeType<? extends Recipe<CraftingInput>> getType() {
        return ModuleCore.DISSOLUTION_TYPE.get();
    }
}
