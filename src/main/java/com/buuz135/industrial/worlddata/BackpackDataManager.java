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

package com.buuz135.industrial.worlddata;

import com.buuz135.industrial.utils.ItemStackUtils;
import com.buuz135.industrial.utils.Reference;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;

public class BackpackDataManager extends SavedData {
    public static HashMap<String, BackpackItemHandler> CLIENT_SIDE_BACKPACKS = new HashMap<>();

    public static final String NAME = "IFBackpack";
    private static final SavedDataType<BackpackDataManager> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(Reference.MOD_ID, "backpack"), level -> new BackpackDataManager(),
            level -> CompoundTag.CODEC.xmap(tag -> load(level.registryAccess(), tag),
                    data -> data.save(new CompoundTag(), level.registryAccess())));

    public static final int SLOT_AMOUNT = 4 * 8;
    public HashMap<String, BackpackItemHandler> itemHandlers;

    public BackpackDataManager(String name) {
        itemHandlers = new HashMap<>();
    }

    public BackpackDataManager() {
        itemHandlers = new HashMap<>();
    }

    public void createBackPack(UUID uuid) {
        getOrCreateBackpack(uuid.toString());
    }

    public BackpackItemHandler getOrCreateBackpack(String id) {
        return itemHandlers.computeIfAbsent(id, key -> {
            setDirty();
            return new BackpackItemHandler(this);
        });
    }

    public BackpackItemHandler getBackpack(String id) {
        return itemHandlers.get(id);
    }

    public static BackpackDataManager load(HolderLookup.Provider provider, CompoundTag nbt) {
        BackpackDataManager manager = new BackpackDataManager();
        manager.itemHandlers = new HashMap<>();
        CompoundTag backpacks = nbt.getCompoundOrEmpty("Backpacks");
        for (String s : backpacks.keySet()) {
            BackpackItemHandler hander = new BackpackItemHandler(manager);
            hander.deserializeNBT(provider, backpacks.getCompoundOrEmpty(s));
            manager.itemHandlers.put(s, hander);
        }

        return manager;
    }

    @Nullable
    public static BackpackDataManager getData(LevelAccessor world) {
        if (world instanceof ServerLevel) {
            ServerLevel serverWorld = ((ServerLevel) world).getServer().getLevel(Level.OVERWORLD);
            var storage = serverWorld.getDataStorage();
            BackpackDataManager data = storage.get(TYPE);
            if (data != null) return data;
            var legacyFile = serverWorld.getServer().getWorldPath(LevelResource.ROOT).resolve("data").resolve(NAME + ".dat");
            if (Files.isRegularFile(legacyFile)) {
                try {
                    var legacyData = storage.readTagFromDisk(legacyFile, null, SharedConstants.getCurrentVersion().dataVersion().version());
                    data = load(serverWorld.registryAccess(), legacyData.getCompoundOrEmpty("data"));
                    storage.set(TYPE, data);
                    data.setDirty();
                    return data;
                } catch (IOException exception) {
                    throw new UncheckedIOException("Failed to load " + legacyFile, exception);
                }
            }
            return storage.computeIfAbsent(TYPE);
        }
        return null;
    }

    public CompoundTag save(CompoundTag compound, HolderLookup.Provider provider) {
        CompoundTag nbt = new CompoundTag();
        itemHandlers.forEach((s, iItemHandler) -> nbt.put(s, iItemHandler.serializeNBT(provider)));
        compound.put("Backpacks", nbt);
        return compound;
    }

    public static class BackpackItemHandler implements ResourceHandler<ItemResource> {

        private List<SlotDefinition> definitionList;
        private int maxAmount;
        private BackpackDataManager dataManager;

        public BackpackItemHandler(BackpackDataManager manager) {
            definitionList = new ArrayList<>();
            for (int i = 0; i < SLOT_AMOUNT; i++) {
                definitionList.add(new SlotDefinition(this));
            }
            this.maxAmount = 2048;
            this.dataManager = manager;
        }

        public CompoundTag serializeNBT(HolderLookup.Provider provider) {
            CompoundTag slots = new CompoundTag();
            for (int i = 0; i < definitionList.size(); i++) {
                slots.put(i + "", definitionList.get(i).serializeNBT(provider));
            }
            CompoundTag output = new CompoundTag();
            output.put("Slots", slots);
            output.putInt("MaxAmount", this.maxAmount);
            return output;
        }

        public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
            CompoundTag slots = nbt.getCompoundOrEmpty("Slots");
            for (String s : slots.keySet()) {
                definitionList.get(Integer.parseInt(s)).deserializeNBT(provider, slots.getCompoundOrEmpty(s));
            }
            this.maxAmount = nbt.getIntOr("MaxAmount", 0);
        }

        public int getSlots() {
            return definitionList.size();
        }

        @Nonnull
        public ItemStack getStackInSlot(int slot) {
            return definitionList.get(slot).getStack().copyWithCount(definitionList.get(slot).getAmount());
        }

        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            try (var transaction = Transaction.openRoot()) {
                int inserted = insert(slot, ItemResource.of(stack), stack.getCount(), transaction);
                if (!simulate) transaction.commit();
                return stack.copyWithCount(stack.getCount() - inserted);
            }
        }

        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            var resource = getResource(slot);
            if (resource.isEmpty()) return ItemStack.EMPTY;
            try (var transaction = Transaction.openRoot()) {
                int extracted = extract(slot, resource, amount, transaction);
                if (!simulate) transaction.commit();
                return resource.toStack(extracted);
            }
        }

        @Override
        public int size() {
            return definitionList.size();
        }

        @Override
        public ItemResource getResource(int index) {
            var slot = definitionList.get(index);
            return slot.amount == 0 ? ItemResource.EMPTY : ItemResource.of(slot.stack);
        }

        @Override
        public long getAmountAsLong(int index) {
            return definitionList.get(index).amount;
        }

        @Override
        public long getCapacityAsLong(int index, ItemResource resource) {
            return isValid(index, resource) ? maxAmount : 0;
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return isItemValid(index, resource.toStack());
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            if (amount <= 0 || resource.isEmpty() || !isValid(index, resource)) return 0;
            var slot = definitionList.get(index);
            int stored = Math.min(amount, Math.max(0, maxAmount - slot.amount));
            if (stored > 0) {
                slot.updateSnapshots(transaction);
                slot.stack = resource.toStack();
                slot.amount += stored;
            }
            return slot.voidItems ? amount : stored;
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            if (amount <= 0 || resource.isEmpty() || !resource.equals(getResource(index))) return 0;
            var slot = definitionList.get(index);
            int extracted = Math.min(amount, slot.amount);
            slot.updateSnapshots(transaction);
            slot.amount -= extracted;
            return extracted;
        }

        public int getSlotLimit(int slot) {
            return maxAmount;
        }

        public boolean isItemValid(int slot, @Nonnull ItemStack stack) {
            SlotDefinition def = definitionList.get(slot);
            return def.getStack().isEmpty() || ItemStack.isSameItemSameComponents(def.getStack(), stack);
        }

        public void setMaxAmount(int maxAmount) {
            this.maxAmount = maxAmount;
            markDirty();
        }

        public void markDirty() {
            if (dataManager != null) dataManager.setDirty();
        }

        public SlotDefinition getSlotDefinition(int slot) {
            return definitionList.get(slot);
        }
    }

    public static class SlotDefinition extends SnapshotJournal<SlotDefinition.Snapshot> {

        @Override
        protected Snapshot createSnapshot() {
            return new Snapshot(stack, amount);
        }

        @Override
        protected void revertToSnapshot(Snapshot snapshot) {
            stack = snapshot.stack();
            amount = snapshot.amount();
        }

        @Override
        protected void onRootCommit(Snapshot snapshot) {
            parent.markDirty();
        }

        public CompoundTag serializeNBT(HolderLookup.Provider provider) {
            CompoundTag compoundNBT = new CompoundTag();
            compoundNBT.put("Stack", ItemStackUtils.writeStack(provider, stack));
            compoundNBT.putInt("Amount", amount);
            compoundNBT.putBoolean("Void", voidItems);
            compoundNBT.putBoolean("Refill", refillItems);
            return compoundNBT;
        }

        private ItemStack stack;
        private int amount;
        private boolean voidItems;
        private boolean refillItems;
        private BackpackItemHandler parent;

        public SlotDefinition(BackpackItemHandler parent) {
            this.stack = ItemStack.EMPTY;
            this.amount = 0;
            this.voidItems = true;
            this.refillItems = false;
            this.parent = parent;
        }

        public ItemStack getStack() {
            return stack;
        }

        public void setStack(ItemStack stack) {
            this.stack = stack.copyWithCount(1);
            parent.markDirty();
        }

        public int getAmount() {
            return amount;
        }

        public void setAmount(int amount) {
            this.amount = amount;
            parent.markDirty();
        }

        public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
            this.stack = ItemStackUtils.readStack(provider, nbt.getCompoundOrEmpty("Stack"));
            this.amount = nbt.getIntOr("Amount", 0);
            this.voidItems = nbt.getBooleanOr("Void", false);
            this.refillItems = nbt.getBooleanOr("Refill", false);
        }

        protected record Snapshot(ItemStack stack, int amount) {
        }

        public boolean isVoidItems() {
            return voidItems;
        }

        public void setVoidItems(boolean voidItems) {
            this.voidItems = voidItems;
            parent.markDirty();
        }

        public boolean isRefillItems() {
            return refillItems;
        }

        public void setRefillItems(boolean refillItems) {
            this.refillItems = refillItems;
            parent.markDirty();
        }
    }
}
