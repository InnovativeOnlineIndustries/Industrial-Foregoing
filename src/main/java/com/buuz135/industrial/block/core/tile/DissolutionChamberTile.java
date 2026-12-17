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

import com.buuz135.industrial.block.tile.IndustrialProcessingTile;
import com.buuz135.industrial.config.machine.core.DissolutionChamberConfig;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.recipe.DissolutionChamberRecipe;
import com.buuz135.industrial.utils.ItemStackUtils;
import com.hrznstudio.titanium.annotation.Save;
import com.hrznstudio.titanium.component.bundle.LockableInventoryBundle;
import com.hrznstudio.titanium.component.energy.EnergyStorageComponent;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.component.fluid.SidedFluidTankComponent;
import com.hrznstudio.titanium.component.inventory.SidedInventoryComponent;
import com.hrznstudio.titanium.util.RecipeUtil;

import javax.annotation.Nonnull;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import org.apache.commons.lang3.tuple.Pair;

public class DissolutionChamberTile extends IndustrialProcessingTile<DissolutionChamberTile> {

    private int maxProgress;
    private int powerPerTick;

    @Save
    private LockableInventoryBundle<DissolutionChamberTile> input;
    @Save
    private SidedFluidTankComponent<DissolutionChamberTile> inputFluid;
    @Save
    private SidedInventoryComponent<DissolutionChamberTile> output;
    @Save
    private SidedFluidTankComponent<DissolutionChamberTile> outputFluid;
    private DissolutionChamberRecipe currentRecipe;
    private boolean transferringItems;

    public DissolutionChamberTile(BlockPos blockPos, BlockState blockState) {
        super(ModuleCore.DISSOLUTION_CHAMBER, 102, 41, blockPos, blockState);
        int slotSpacing = 22;
        this.addBundle(this.input = new LockableInventoryBundle<>(this, new SidedInventoryComponent<DissolutionChamberTile>("input", 34, 19, 8, 0).
                setColor(DyeColor.LIGHT_BLUE).
                setSlotPosition(integer -> getSlotPos(integer)).
                setSlotLimit(1).
                setOutputFilter((stack, integer) -> transferringItems).
                setComponentHarness(this).
                setInputFilter(((stack, integer) -> !canIncrease())).
                setOnSlotChanged((stack, integer) -> checkForRecipe()), 100, 64, false));
        this.addTank(this.inputFluid = (SidedFluidTankComponent<DissolutionChamberTile>) new SidedFluidTankComponent<DissolutionChamberTile>("input_fluid", DissolutionChamberConfig.maxInputTankSize, 33 + slotSpacing, 18 + slotSpacing, 1).
                setColor(DyeColor.LIME).
                setTankType(FluidTankComponent.Type.SMALL).
                setComponentHarness(this).
                setOnContentChange(() -> checkForRecipe())
        );
        this.addInventory(this.output = (SidedInventoryComponent<DissolutionChamberTile>) new SidedInventoryComponent<DissolutionChamberTile>("output", 129, 22, 3, 2).
                setColor(DyeColor.ORANGE).
                setRange(1, 3).
                setInputFilter((stack, integer) -> transferringItems).
                setComponentHarness(this));
        this.addTank(this.outputFluid = (SidedFluidTankComponent<DissolutionChamberTile>) new SidedFluidTankComponent<DissolutionChamberTile>("output_fluid", DissolutionChamberConfig.maxOutputTankSize, 149, 20, 3).
                setColor(DyeColor.MAGENTA).
                setComponentHarness(this).
                setTankAction(FluidTankComponent.Action.DRAIN));
        this.maxProgress = DissolutionChamberConfig.maxProgress;
        this.powerPerTick = DissolutionChamberConfig.powerPerTick;
    }

    private void checkForRecipe() {
        if (isServer()) {
            if (currentRecipe != null && currentRecipe.matches(input.getInventory(), inputFluid)) {
                return;
            }
            currentRecipe = RecipeUtil.getRecipes(this.level, (RecipeType<DissolutionChamberRecipe>) ModuleCore.DISSOLUTION_TYPE.get()).stream().filter(dissolutionChamberRecipe -> dissolutionChamberRecipe.matches(input.getInventory(), inputFluid)).findFirst().orElse(null);
        }
    }

    @Override
    public void setChanged() {
        super.setChanged();
        checkForRecipe();
    }

    @Override
    public void setLevel(Level p_155231_) {
        super.setLevel(p_155231_);
        checkForRecipe();
    }

    @Override
    public boolean canIncrease() {
        if (currentRecipe == null) return false;
        var fluid = currentRecipe.getFluidOutput();
        if (!fluid.isEmpty()) {
            var stored = outputFluid.getResource(0);
            if (!stored.isEmpty() && !stored.matches(fluid)) return false;
            if (fluid.getAmount() > outputFluid.getCapacity() - outputFluid.getFluidAmount()) return false;
        }

        // This also runs inside the input filter, where a pipe can already have a transaction open.
        var result = currentRecipe.getItemOutput();
        if (result.isEmpty()) return true;
        int remaining = result.getCount();
        for (int slot = 0; slot < output.getSlots(); slot++) {
            var stored = output.getResource(slot);
            if (!stored.isEmpty() && !stored.matches(result)) continue;
            int limit = Math.min(output.getSlotLimit(slot), result.getMaxStackSize());
            remaining -= Math.max(0, limit - output.getAmountAsInt(slot));
            if (remaining <= 0) return true;
        }
        return false;
    }

    @Override
    public Runnable onFinish() {
        return () -> {
            var recipe = currentRecipe;
            var inventory = input.getInventory();
            if (recipe == null || !recipe.matches(inventory, inputFluid) || !canIncrease()) return;

            var result = recipe.getItemOutput();
            if (!result.isEmpty()) result.onCraftedBySystem(level);
            var fluid = recipe.getFluidOutput();
            try (var transaction = Transaction.openRoot()) {
                int amount = recipe.inputFluid.amount();
                if (inputFluid.extractForced(inputFluid.getResource(0), amount, transaction) != amount) return;
                if (!fluid.isEmpty() && outputFluid.insertForced(FluidResource.of(fluid), fluid.getAmount(), transaction) != fluid.getAmount()) return;

                // Only the chamber can take from inputs or put into outputs. Restore the
                // automation filters before commit runs any inventory or tank callbacks.
                transferringItems = true;
                try {
                    if (!result.isEmpty() && output.insert(ItemResource.of(result), result.getCount(), transaction) != result.getCount()) return;
                    for (int slot = 0; slot < inventory.getSlots(); slot++) {
                        var resource = inventory.getResource(slot);
                        if (!resource.isEmpty() && inventory.extract(slot, resource, 1, transaction) != 1) return;
                    }
                } finally {
                    transferringItems = false;
                }
                transaction.commit();
            }
            checkForRecipe();
        };
    }

    @Override
    protected EnergyStorageComponent<DissolutionChamberTile> createEnergyStorage() {
        return new EnergyStorageComponent<>(DissolutionChamberConfig.maxStoredPower, 10, 20);
    }

    @Override
    protected int getTickPower() {
        return powerPerTick;
    }

    @Override
    public int getMaxProgress() {
        return currentRecipe != null ? currentRecipe.processingTime : maxProgress;
    }

    public static Pair<Integer, Integer> getSlotPos(int slot) {
        int slotSpacing = 22;
        int offset = 2;
        switch (slot) {
            case 1:
                return Pair.of(slotSpacing, -offset);
            case 2:
                return Pair.of(slotSpacing * 2, 0);
            case 3:
                return Pair.of(-offset, slotSpacing);
            case 4:
                return Pair.of(slotSpacing * 2 + offset, slotSpacing);
            case 5:
                return Pair.of(0, slotSpacing * 2);
            case 6:
                return Pair.of(slotSpacing, slotSpacing * 2 + offset);
            case 7:
                return Pair.of(slotSpacing * 2, slotSpacing * 2);
            default:
                return Pair.of(0, 0);
        }
    }

    @Nonnull
    @Override
    public DissolutionChamberTile getSelf() {
        return this;
    }

    @Override
    public void loadSettings(Player player, CompoundTag tag) {
        if (tag.contains("DC_locked")) {
            input.setLocked(tag.getBooleanOr("DC_locked", false));
        }
        if (tag.contains("DC_filter")) {
            for (String psFilter : tag.getCompoundOrEmpty("DC_filter").keySet()) {
                input.getFilter()[Integer.parseInt(psFilter)] = ItemStackUtils.readStack(this.level.registryAccess(), tag.getCompoundOrEmpty("DC_filter").getCompoundOrEmpty(psFilter));
            }
        }
        super.loadSettings(player, tag);
    }

    @Override
    public void saveSettings(Player player, CompoundTag tag) {
        tag.putBoolean("DC_locked", input.isLocked());
        CompoundTag filterTag = new CompoundTag();
        for (int i = 0; i < input.getFilter().length; i++) {
            filterTag.put(i + "", ItemStackUtils.writeStack(this.level.registryAccess(), input.getFilter()[i]));
        }
        tag.put("DC_filter", filterTag);
        super.saveSettings(player, tag);
    }
}
