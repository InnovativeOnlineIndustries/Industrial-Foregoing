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

package com.buuz135.industrial.recipe.provider;

import com.buuz135.industrial.api.conveyor.ConveyorUpgradeFactory;
import com.buuz135.industrial.api.transporter.TransporterTypeFactory;
import com.buuz135.industrial.module.ModuleAgricultureHusbandry;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.utils.Reference;
import com.hrznstudio.titanium.api.IRecipeProvider;
import com.hrznstudio.titanium.block.BasicBlock;
import com.hrznstudio.titanium.recipe.generator.TitaniumShapedRecipeBuilder;
import com.hrznstudio.titanium.recipe.generator.TitaniumShapelessRecipeBuilder;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.Util;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.registries.DeferredHolder;

public class IndustrialRecipeProvider extends RecipeProvider {

    private final Lazy<List<Block>> blocks;

    private IndustrialRecipeProvider(HolderLookup.Provider registries, RecipeOutput output, Lazy<List<Block>> blocksToProcess) {
        super(registries, output);
        this.blocks = blocksToProcess;
    }

    public static Runner runner(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> registries,
                                Lazy<List<Block>> blocks, ResourceManager existingResources) {
        return new Runner(packOutput, registries) {
            @Override
            public String getName() {
                return "Industrial Foregoing recipes";
            }

            @Override
            protected RecipeProvider createRecipeProvider(HolderLookup.Provider provider, RecipeOutput output) {
                var location = new PackLocationInfo(Reference.MOD_ID, Component.empty(), PackSource.BUILT_IN, Optional.empty());
                var generatedPack = new PathPackResources(location, packOutput.getOutputFolder());
                var packs = Stream.concat(existingResources.listPacks(), Stream.of(generatedPack)).toList();
                var resources = new MultiPackResourceManager(PackType.SERVER_DATA, packs);
                var staticRegistries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
                var tags = TagLoader.loadTagsForExistingRegistries(resources, staticRegistries);
                tags.forEach(Registry.PendingTags::apply);
                var registryData = RegistryDataLoader.load(resources, staticRegistries.listRegistries().toList(),
                        RegistryDataLoader.WORLDGEN_REGISTRIES, Util.backgroundExecutor(), tags).join();
                var componentsContext = HolderLookup.Provider.create(Stream.concat(staticRegistries.listRegistries(), registryData.listRegistries()));
                BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(componentsContext)
                        .forEach(DataComponentInitializers.PendingComponents::apply);
                return new IndustrialRecipeProvider(provider, output, blocks);
            }
        };
    }

    @Override
    public void buildRecipes() {
        var consumer = this.output;
        this.blocks.get().stream().filter(block -> block instanceof BasicBlock).map(block -> (BasicBlock) block).forEach(blockBase -> blockBase.registerRecipe(consumer));
        TitaniumShapedRecipeBuilder.shapedRecipe(ModuleCore.PINK_SLIME_BLOCK.get())
                .pattern("PPP").pattern("PPP").pattern("PPP")
                .define('P', ModuleCore.PINK_SLIME_ITEM.get())
                .save(consumer);
        TitaniumShapelessRecipeBuilder.shapelessRecipe(ModuleCore.PINK_SLIME_ITEM.get(), 9)
                .requires(ModuleCore.PINK_SLIME_BLOCK.get())
                .save(consumer);
        //TRANSPORT
        ConveyorUpgradeFactory.FACTORIES.forEach(conveyorUpgradeFactory -> conveyorUpgradeFactory.registerRecipe(consumer));
        TransporterTypeFactory.FACTORIES.forEach(typeFactory -> typeFactory.registerRecipe(consumer));
        //TOOL
        ((IRecipeProvider) ModuleTool.MOB_IMPRISONMENT_TOOL.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleTool.MEAT_FEEDER.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleTool.INFINITY_DRILL.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleTool.INFINITY_SAW.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleTool.INFINITY_HAMMER.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleTool.INFINITY_TRIDENT.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleTool.INFINITY_BACKPACK.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleTool.INFINITY_LAUNCHER.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleTool.INFINITY_NUKE.get()).registerRecipe(consumer);
        //CORE
        ((IRecipeProvider) ModuleCore.STRAW.get()).registerRecipe(consumer);
        for (DeferredHolder<Item, Item> rangeAddon : ModuleCore.RANGE_ADDONS) {
            ((IRecipeProvider) rangeAddon.get()).registerRecipe(consumer);
        }
        ((IRecipeProvider) ModuleCore.SPEED_ADDON_1.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleCore.SPEED_ADDON_2.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleCore.EFFICIENCY_ADDON_1.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleCore.EFFICIENCY_ADDON_2.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleCore.PROCESSING_ADDON_1.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleCore.PROCESSING_ADDON_2.get()).registerRecipe(consumer);
        ((IRecipeProvider) ModuleCore.MACHINE_SETTINGS_COPIER.get()).registerRecipe(consumer);
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModuleCore.DRY_RUBBER.get()), RecipeCategory.MISC, CookingBookCategory.MISC, new ItemStackTemplate(ModuleCore.PLASTIC.get()), 0.3f, 200).unlockedBy("has_plastic", this.has(ModuleCore.DRY_RUBBER.get())).save(consumer);
        TitaniumShapedRecipeBuilder.shapedRecipe(ModuleCore.PITY.get())
                .pattern("WIW").pattern("IRI").pattern("WIW")
                .define('W', ItemTags.LOGS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.STORAGE_BLOCKS_REDSTONE)
                .save(consumer);
        TitaniumShapedRecipeBuilder.shapedRecipe(ModuleCore.IRON_GEAR.get())
                .pattern(" P ").pattern("P P").pattern(" P ")
                .define('P', Items.IRON_INGOT)
                .save(consumer);
        TitaniumShapedRecipeBuilder.shapedRecipe(ModuleCore.GOLD_GEAR.get())
                .pattern(" P ").pattern("P P").pattern(" P ")
                .define('P', Items.GOLD_INGOT)
                .save(consumer);
        TitaniumShapedRecipeBuilder.shapedRecipe(ModuleCore.DIAMOND_GEAR.get())
                .pattern(" P ").pattern("P P").pattern(" P ")
                .define('P', Items.DIAMOND)
                .save(consumer);
        ((IRecipeProvider) ModuleAgricultureHusbandry.HYDROPONIC_SIMULATION_PROCESSOR.get()).registerRecipe(consumer);
        for (DeferredHolder<Item, Item> laserLen : ModuleCore.LASER_LENS) {
            ((IRecipeProvider) laserLen.get()).registerRecipe(consumer);
        }
        for (DyeColor value : DyeColor.values()) {
            net.minecraft.data.recipes.ShapelessRecipeBuilder.shapeless(BuiltInRegistries.ITEM, RecipeCategory.MISC, ModuleCore.LASER_LENS[value.getId()].get())
                    .requires(Ingredient.of(Arrays.stream(ModuleCore.LASER_LENS).map(DeferredHolder::get)), 1)
                    .requires(value.getTag())
                    .unlockedBy("has_dye", has(value.getTag()))
                    .save(consumer, Reference.MOD_ID + ":laser_lens_" + value.getSerializedName() + "_recolor");
        }
        IndustrialSerializableProvider.init(consumer);
    }
}
