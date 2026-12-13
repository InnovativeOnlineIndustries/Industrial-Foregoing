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

import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.concurrent.ConcurrentHashMap;

public class FluidUtils {
    // TODO
    // should item colors from ItemStackUtils also be cached?
    // invalidate cache on resource reload
    public static ConcurrentHashMap<Identifier, Integer> colorCache = new ConcurrentHashMap<>();

    public static int insert(ResourceHandler<FluidResource> handler, FluidStack stack, boolean simulate) {
        if (stack.isEmpty()) return 0;
        try (var transaction = Transaction.openRoot()) {
            int amount = handler.insert(FluidResource.of(stack), stack.getAmount(), transaction);
            if (!simulate) transaction.commit();
            return amount;
        }
    }

    public static FluidStack extract(ResourceHandler<FluidResource> handler, FluidResource fluid, int amount, boolean simulate) {
        if (fluid.isEmpty() || amount <= 0) return FluidStack.EMPTY;
        try (var transaction = Transaction.openRoot()) {
            var extracted = ResourceHandlerUtil.extractFirst(handler, fluid::equals, amount, transaction);
            if (!simulate) transaction.commit();
            return extracted == null ? FluidStack.EMPTY : extracted.resource().toStack(extracted.amount());
        }
    }

    public static FluidStack[] ingredientStacks(SizedFluidIngredient ingredient) {
        return ingredient.ingredient().fluids().stream()
                .map(fluid -> new FluidStack(fluid, ingredient.amount())).toArray(FluidStack[]::new);
    }

    public static void moveFromTank(FluidTankComponent<?> source, ResourceHandler<FluidResource> target, int amount) {
        var resource = source.getResource(0);
        if (resource.isEmpty() || amount <= 0) return;
        try (var transaction = Transaction.openRoot()) {
            int inserted = target.insert(resource, Math.min(amount, source.getFluidAmount()), transaction);
            if (source.extractForced(resource, inserted, transaction) == inserted) transaction.commit();
        }
    }

    public static int insertForced(FluidTankComponent<?> tank, FluidStack stack, boolean simulate) {
        if (stack.isEmpty()) return 0;
        try (var transaction = Transaction.openRoot()) {
            int amount = tank.insertForced(FluidResource.of(stack), stack.getAmount(), transaction);
            if (!simulate) transaction.commit();
            return amount;
        }
    }

    public static FluidStack extractForced(FluidTankComponent<?> tank, int amount, boolean simulate) {
        var resource = tank.getResource(0);
        if (resource.isEmpty() || amount <= 0) return FluidStack.EMPTY;
        try (var transaction = Transaction.openRoot()) {
            int extracted = tank.extractForced(resource, amount, transaction);
            if (!simulate) transaction.commit();
            return resource.toStack(extracted);
        }
    }

    public static FluidModel getFluidModel(Fluid fluid) {
        return Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.defaultFluidState());
    }

    public static int getFluidColor(FluidStack stack) {
        var model = getFluidModel(stack.getFluid());
        int tint = model.fluidTintSource() == null ? -1 : model.fluidTintSource().colorAsStack(stack);
        var location = model.stillMaterial().sprite().contents().name().withPrefix("textures/").withSuffix(".png");
        return ARGB.multiply(colorCache.computeIfAbsent(location, ColorUtils::getColorFrom), tint);
    }

    public static int getFluidColor(Fluid fluid) {
        return getFluidColor(new FluidStack(fluid, 1000));
    }
}
