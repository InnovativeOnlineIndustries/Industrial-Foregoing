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

import com.hrznstudio.titanium.component.inventory.InventoryComponent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public class ItemStackUtils {

    public static CompoundTag writeStack(HolderLookup.Provider provider, ItemStack stack) {
        return (CompoundTag) ItemStack.OPTIONAL_CODEC.encodeStart(provider.createSerializationContext(NbtOps.INSTANCE), stack).getOrThrow();
    }

    public static ItemStack readStack(HolderLookup.Provider provider, CompoundTag tag) {
        return ItemStack.OPTIONAL_CODEC.parse(provider.createSerializationContext(NbtOps.INSTANCE), tag).result().orElse(ItemStack.EMPTY);
    }

    public static Identifier getOreTag(ItemStack stack) {
        Item item = stack.getItem();
        for (Identifier resourceLocation : stack.typeHolder().tags().map(TagKey::location).toList()) {
            if (resourceLocation.toString().startsWith("c:raw_materials/")) {
                return resourceLocation;
            }
        }
        return null;
    }

    public static boolean isInventoryFull(ResourceHandler<ItemResource> handler) {
        return net.neoforged.neoforge.transfer.ResourceHandlerUtil.isFull(handler);
    }

    public static boolean isInventoryFull(InventoryComponent<?> inventory) {
        for (int slot = 0; slot < inventory.size(); slot++) {
            var resource = inventory.getResource(slot);
            int capacity = resource.isEmpty() ? inventory.getSlotLimit(slot) : Math.min(inventory.getSlotLimit(slot), resource.getMaxStackSize());
            if (inventory.getAmountAsInt(slot) < capacity) return false;
        }
        return true;
    }

    public static int getFirstOccupiedSlot(ResourceHandler<ItemResource> handler) {
        for (int slot = 0; slot < handler.size(); slot++) {
            if (!handler.getResource(slot).isEmpty()) return slot;
        }
        return -1;
    }

    public static ItemStack insertForced(InventoryComponent<?> inventory, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (simulate) {
            var resource = ItemResource.of(stack);
            int remaining = stack.getCount();
            for (int slot = 0; slot < inventory.size() && remaining > 0; slot++) {
                var stored = inventory.getResource(slot);
                if (stored.isEmpty() || stored.equals(resource)) {
                    int capacity = Math.min(inventory.getSlotLimit(slot), resource.getMaxStackSize());
                    remaining -= Math.max(0, capacity - inventory.getAmountAsInt(slot));
                }
            }
            return stack.copyWithCount(Math.max(0, remaining));
        }
        try (var transaction = Transaction.openRoot()) {
            ItemStack remaining = insertForced(inventory, stack, transaction);
            transaction.commit();
            return remaining;
        }
    }

    public static ItemStack insertForced(InventoryComponent<?> inventory, ItemStack stack, TransactionContext transaction) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        var filter = inventory.getInsertPredicate();
        inventory.setInputFilter((item, slot) -> true);
        try {
            int inserted = inventory.insert(ItemResource.of(stack), stack.getCount(), transaction);
            return stack.copyWithCount(stack.getCount() - inserted);
        } finally {
            inventory.setInputFilter(filter);
        }
    }

    public static ItemStack extractForced(InventoryComponent<?> inventory, int slot, int amount) {
        try (var transaction = Transaction.openRoot()) {
            ItemStack extracted = extractForced(inventory, slot, amount, transaction);
            transaction.commit();
            return extracted;
        }
    }

    public static ItemStack extractForced(InventoryComponent<?> inventory, int slot, int amount, TransactionContext transaction) {
        var resource = inventory.getResource(slot);
        if (resource.isEmpty()) return ItemStack.EMPTY;
        var filter = inventory.getExtractPredicate();
        inventory.setOutputFilter((item, index) -> true);
        try {
            int extracted = inventory.extract(slot, resource, amount, transaction);
            return resource.toStack(extracted);
        } finally {
            inventory.setOutputFilter(filter);
        }
    }

    public static boolean isChorusFlower(ItemStack stack) {
        return !Block.byItem(stack.getItem()).equals(Blocks.AIR) && Block.byItem(stack.getItem()).equals(Blocks.CHORUS_FLOWER);
    }

    public static boolean acceptsFluidItem(ItemStack stack) {
        return !stack.isEmpty() && ItemAccess.forStack(stack).getCapability(Capabilities.Fluid.ITEM) != null;// && !stack.getItem().equals(ForgeModContainer.getInstance().universalBucket);
    }


    public static int getColor(ItemStack stack) {
        return Client.getColor(stack);
    }

    private static class Client {
        private static int getColor(ItemStack stack) {
            var minecraft = Minecraft.getInstance();
            var renderState = new ItemStackRenderState();
            minecraft.getItemModelResolver().updateForTopItem(renderState, stack, ItemDisplayContext.GUI, minecraft.level, minecraft.player, 0);
            var material = renderState.pickParticleMaterial(RandomSource.create());
            return material == null ? -1 : ColorUtils.getColorFrom(material.sprite());
        }
    }
}
