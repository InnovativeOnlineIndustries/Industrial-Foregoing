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

package com.buuz135.industrial.block.core.tile;

import com.buuz135.industrial.block.tile.IndustrialAreaWorkingTile;
import com.buuz135.industrial.block.tile.RangeManager;
import com.buuz135.industrial.config.machine.core.FluidExtractorConfig;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.recipe.FluidExtractorRecipe;
import com.buuz135.industrial.utils.CraftingUtils;
import com.buuz135.industrial.utils.FluidUtils;
import com.hrznstudio.titanium.annotation.Save;
import com.hrznstudio.titanium.component.energy.EnergyStorageComponent;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.component.fluid.SidedFluidTankComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collection;
import java.util.HashMap;

public class FluidExtractorTile extends IndustrialAreaWorkingTile<FluidExtractorTile> {

    public static HashMap<ResourceKey<Level>, HashMap<ChunkPos, HashMap<BlockPos, FluidExtractionProgress>>> EXTRACTION = new HashMap<>();

    private int maxProgress;
    private int powerPerOperation;
    private RecipeHolder<FluidExtractorRecipe> currentRecipe;
    @Save
    private SidedFluidTankComponent<FluidExtractorTile> tank;

    public FluidExtractorTile(BlockPos blockPos, BlockState blockState) {
        super(ModuleCore.FLUID_EXTRACTOR, RangeManager.RangeType.BEHIND, false, FluidExtractorConfig.powerPerOperation, blockPos, blockState);
        addTank(tank = (SidedFluidTankComponent<FluidExtractorTile>) new SidedFluidTankComponent<FluidExtractorTile>("latex", FluidExtractorConfig.maxLatexTankSize, 43, 20, 0).
                setColor(DyeColor.LIGHT_GRAY).
                setTankAction(FluidTankComponent.Action.DRAIN).
                setComponentHarness(this)
        );
        this.maxProgress = FluidExtractorConfig.maxProgress;
        this.powerPerOperation = FluidExtractorConfig.powerPerOperation;
    }

    @Override
    public WorkAction work() {
        BlockPos pos = getPointedBlockPos();
        if (!isLoaded(pos)) return new WorkAction(1, 0);

        BlockState target = this.level.getBlockState(pos);
        if (target.isAir()) {
            currentRecipe = null;
        } else if (currentRecipe == null || currentRecipe.value().defaultRecipe || !currentRecipe.value().matches(this.level, pos)
                || this.level.recipeAccess() instanceof RecipeManager manager && manager.byKey(currentRecipe.id()).orElse(null) != currentRecipe) {
            currentRecipe = findRecipeHolder(this.level, pos);
        }

        var chunkProgress = getChunkProgress(pos);
        var extractionProgress = chunkProgress == null ? null : chunkProgress.get(pos);
        if (extractionProgress != null && (currentRecipe == null || !target.is(extractionProgress.targetBlock))) {
            resetProgress(pos, chunkProgress);
            extractionProgress = null;
        }
        if (currentRecipe == null || this.tank.getFluidAmount() >= this.tank.getCapacity()) {
            return new WorkAction(1, 0);
        }

        FluidExtractorRecipe recipe = currentRecipe.value();
        boolean powered = hasEnergy(powerPerOperation);
        FluidStack output = recipe.getFluidOutput();
        if (recipe.outputsLatex()) {
            output.setAmount(output.getAmount() * (powered ? 3 : 1));
        }
        if (FluidUtils.insertForced(tank, output, false) == 0) return new WorkAction(1, 0);
        if (extractionProgress == null) {
            chunkProgress = EXTRACTION.computeIfAbsent(this.level.dimension(), dimension -> new HashMap<>())
                    .computeIfAbsent(ChunkPos.containing(pos), chunkPos -> new HashMap<>());
            extractionProgress = new FluidExtractionProgress(this.level, target.getBlock());
            chunkProgress.put(pos, extractionProgress);
        }
        if (this.level.getRandom().nextDouble() <= recipe.breakChance) {
            extractionProgress.setProgress(extractionProgress.getProgress() + 1);
        }
        if (extractionProgress.getProgress() > 7) {
            resetProgress(pos, chunkProgress);
            this.level.setBlockAndUpdate(pos, recipe.result);
            if (recipe.outputsLatex()) {
                FluidStack bonus = recipe.getFluidOutput();
                bonus.setAmount(bonus.getAmount() * (powered ? 200 : 1));
                FluidUtils.insertForced(tank, bonus, false);
            }
        }
        if (powered) return new WorkAction(0.4f, powerPerOperation);
        return new WorkAction(1f, 0);
    }

    @Override
    public void onNeighborChanged(Block blockIn, BlockPos fromPos) {
        super.onNeighborChanged(blockIn, fromPos);
        if (this.level instanceof ServerLevel) {
            var chunkProgress = getChunkProgress(fromPos);
            var extractionProgress = chunkProgress == null ? null : chunkProgress.get(fromPos);
            if (extractionProgress != null && fromPos.equals(getPointedBlockPos())
                    && !this.level.getBlockState(fromPos).is(extractionProgress.targetBlock)) {
                resetProgress(fromPos, chunkProgress);
            }
        }
    }

    @Nullable
    private HashMap<BlockPos, FluidExtractionProgress> getChunkProgress(BlockPos pos) {
        var dimensionProgress = EXTRACTION.get(this.level.dimension());
        return dimensionProgress == null ? null : dimensionProgress.get(ChunkPos.containing(pos));
    }

    private void resetProgress(BlockPos pos, HashMap<BlockPos, FluidExtractionProgress> chunkProgress) {
        FluidExtractionProgress extractionProgress = chunkProgress.remove(pos);
        if (extractionProgress != null) {
            this.level.destroyBlockProgress(extractionProgress.getBreakID(), pos, -1);
        }
    }

    @Override
    protected EnergyStorageComponent<FluidExtractorTile> createEnergyStorage() {
        return new EnergyStorageComponent<>(FluidExtractorConfig.maxStoredPower, 10, 20);
    }

    @Override
    public int getMaxProgress() {
        return maxProgress;
    }

    @Nullable
    public FluidExtractorRecipe findRecipe(Level world, BlockPos pos) {
        var recipe = findRecipeHolder(world, pos);
        return recipe == null ? null : recipe.value();
    }

    @Nullable
    private RecipeHolder<FluidExtractorRecipe> findRecipeHolder(Level world, BlockPos pos) {
        Collection<RecipeHolder<FluidExtractorRecipe>> recipeList = CraftingUtils.getRecipeHolders(world, (RecipeType<FluidExtractorRecipe>) ModuleCore.FLUID_EXTRACTOR_TYPE.get());
        for (var recipe : recipeList) {
            if (!recipe.value().defaultRecipe && recipe.value().matches(world, pos)) return recipe;
        }
        for (var recipe : recipeList) {
            if (recipe.value().defaultRecipe && recipe.value().matches(world, pos)) return recipe;
        }
        return null;
    }

    @Nonnull
    @Override
    public FluidExtractorTile getSelf() {
        return this;
    }

    public static class FluidExtractionProgress {

        private int progress;
        private int breakID;
        private final Block targetBlock;

        public FluidExtractionProgress(Level world, Block targetBlock) {
            this.progress = 0;
            this.breakID = world.getRandom().nextInt();
            this.targetBlock = targetBlock;
        }

        public int getProgress() {
            return progress;
        }

        public void setProgress(int progress) {
            this.progress = progress;
        }

        public int getBreakID() {
            return breakID;
        }

    }
}
