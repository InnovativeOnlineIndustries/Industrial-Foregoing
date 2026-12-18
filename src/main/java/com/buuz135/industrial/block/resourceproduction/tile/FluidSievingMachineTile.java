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
package com.buuz135.industrial.block.resourceproduction.tile;

import com.buuz135.industrial.block.tile.IndustrialProcessingTile;
import com.buuz135.industrial.config.machine.resourceproduction.FluidSievingMachineConfig;
import com.buuz135.industrial.fluid.OreTitaniumFluidType;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.module.ModuleResourceProduction;
import com.buuz135.industrial.utils.ItemStackUtils;
import com.hrznstudio.titanium.annotation.Save;
import com.hrznstudio.titanium.api.IFactory;
import com.hrznstudio.titanium.component.energy.EnergyStorageComponent;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.component.fluid.SidedFluidTankComponent;
import com.hrznstudio.titanium.component.inventory.SidedInventoryComponent;
import com.hrznstudio.titanium.container.addon.IContainerAddon;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;

public class FluidSievingMachineTile extends IndustrialProcessingTile<FluidSievingMachineTile> {

    @Save
    private SidedFluidTankComponent<FluidSievingMachineTile> input;
    @Save
    private SidedInventoryComponent<FluidSievingMachineTile> sand;
    @Save
    private SidedInventoryComponent<FluidSievingMachineTile> output;

    public FluidSievingMachineTile(BlockPos blockPos, BlockState blockState) {
        super(ModuleResourceProduction.FLUID_SIEVING_MACHINE, 106, 40, blockPos, blockState);
        addTank(this.input = (SidedFluidTankComponent<FluidSievingMachineTile>) new SidedFluidTankComponent<FluidSievingMachineTile>("input", FluidSievingMachineConfig.maxTankSize, 35, 20, 0) {
            @Override
            public boolean isValid(int index, FluidResource resource) {
                return resource.getFluid().isSame(ModuleCore.FERMENTED_ORE_MEAT.getSourceFluid());
            }

            @Override
            protected void onContentsChanged(int index, FluidStack previousContents) {
                        syncObject(FluidSievingMachineTile.this.input);
                    }

                    @Override
                    public List<IFactory<? extends IContainerAddon>> getContainerAddons() {
                        return Collections.emptyList();
                    }
                }
                        .setColor(DyeColor.BROWN)
                        .setTankAction(FluidTankComponent.Action.FILL)
        );
        addInventory(this.sand = (SidedInventoryComponent<FluidSievingMachineTile>) new SidedInventoryComponent<FluidSievingMachineTile>("sand", 60, 31, 4, 1)
                .setColor(DyeColor.YELLOW)
                .setInputFilter((stack, integer) -> stack.is(ItemTags.SAND))
                .setSlotToItemStackRender(0, new ItemStack(Blocks.SAND))
                .setSlotToItemStackRender(1, new ItemStack(Blocks.SAND))
                .setSlotToItemStackRender(2, new ItemStack(Blocks.SAND))
                .setSlotToItemStackRender(3, new ItemStack(Blocks.SAND))
                .setOutputFilter((stack, integer) -> false)
                .setRange(2, 2)
        );
        addInventory(this.output = (SidedInventoryComponent<FluidSievingMachineTile>) new SidedInventoryComponent<FluidSievingMachineTile>("output", 140, 40, 1, 2)
                .setColor(DyeColor.ORANGE)
                .setInputFilter((stack, integer) -> false)
        );
    }

    @Override
    public boolean canIncrease() {
        if (this.input.getFluidAmount() < 100 || ItemStackUtils.getFirstOccupiedSlot(this.sand) < 0) return false;
        ItemStack result = OreTitaniumFluidType.getOutputDust(this.input.getFluid());
        return !result.isEmpty() && ItemStackUtils.insertForced(this.output, result, true).isEmpty();
    }

    @Override
    public Runnable onFinish() {
        return () -> {
            int slot = ItemStackUtils.getFirstOccupiedSlot(this.sand);
            if (slot < 0 || !canIncrease()) return;
            ItemStack result = OreTitaniumFluidType.getOutputDust(this.input.getFluid());
            try (var transaction = Transaction.openRoot()) {
                if (!ItemStackUtils.insertForced(this.output, result, transaction).isEmpty()) return;
                if (ItemStackUtils.extractForced(this.sand, slot, 1, transaction).isEmpty()) return;
                if (this.input.extractForced(this.input.getResource(0), 100, transaction) != 100) return;
                transaction.commit();
            }
        };
    }

    @Override
    public int getMaxProgress() {
        return FluidSievingMachineConfig.maxProgress;
    }

    @Override
    protected int getTickPower() {
        return FluidSievingMachineConfig.powerPerTick;
    }

    @Nonnull
    @Override
    public FluidSievingMachineTile getSelf() {
        return this;
    }

    @Override
    protected EnergyStorageComponent<FluidSievingMachineTile> createEnergyStorage() {
        return new EnergyStorageComponent<>(FluidSievingMachineConfig.maxStoredPower, 10, 20);
    }

}
