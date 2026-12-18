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

package com.buuz135.industrial.item.infinity;

import com.buuz135.industrial.gui.component.InfinityEnergyScreenAddon;
import com.buuz135.industrial.utils.IFAttachments;
import com.hrznstudio.titanium.api.IFactory;
import com.hrznstudio.titanium.component.IComponentHarness;
import com.hrznstudio.titanium.component.energy.EnergyStorageComponent;
import com.hrznstudio.titanium.container.addon.IContainerAddon;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.List;

public class InfinityEnergyStorage<T extends IComponentHarness> extends EnergyStorageComponent<T> {

    private final long capacity;
    private long energy;
    private final ItemAccess itemAccess;
    private final SnapshotJournal<Long> journal = new SnapshotJournal<>() {
        @Override
        protected Long createSnapshot() {
            return energy;
        }

        @Override
        protected void revertToSnapshot(Long snapshot) {
            energy = snapshot;
        }

        @Override
        protected void onRootCommit(Long originalState) {
            if (componentHarness != null) componentHarness.markComponentForUpdate(false);
        }
    };

    public InfinityEnergyStorage(long capacity, int xPos, int yPos) {
        this(capacity, xPos, yPos, null);
    }

    public InfinityEnergyStorage(long capacity, int xPos, int yPos, ItemAccess itemAccess) {
        super(Integer.MAX_VALUE, xPos, yPos);
        this.itemAccess = itemAccess;
        this.energy = 0;
        this.capacity = capacity;
    }

    @Override
    public int insert(int amount, TransactionContext transaction) {
        return (int) insertLong(amount, transaction);
    }

    public long insertLong(long amount, TransactionContext transaction) {
        if (!canReceive()) return 0;
        long stored = getLongEnergyStored();
        long inserted = Math.max(0, Math.min(capacity - stored, amount));
        if (inserted == 0) return 0;
        if (itemAccess != null) {
            var updated = itemAccess.getResource().with(IFAttachments.INFINITY_ITEM_POWER.get(), stored + inserted);
            return itemAccess.exchange(updated, 1, transaction) == 1 ? inserted : 0;
        }
        journal.updateSnapshots(transaction);
        energy += inserted;
        return inserted;
    }

    @Override
    public int extract(int amount, TransactionContext transaction) {
        return 0;
    }

    @Override
    public long getAmountAsLong() {
        return getLongEnergyStored();
    }

    @Override
    public long getCapacityAsLong() {
        return capacity;
    }

    @Override
    public int getEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, getLongEnergyStored());
    }

    public void setEnergyStored(long power) {
        this.energy = power;
        if (this.componentHarness != null) {
            this.componentHarness.markComponentForUpdate(false);
        }
    }

    @Override
    public int getMaxEnergyStored() {
        return (int) Math.min(Integer.MAX_VALUE, capacity);
    }

    public boolean canReceive() {
        return itemAccess == null || itemAccess.getResource().toStack().getOrDefault(IFAttachments.INFINITY_ITEM_CAN_CHARGE, true);
    }

    public long getLongEnergyStored() {
        return itemAccess == null ? this.energy : Math.min(capacity, itemAccess.getResource().toStack().getOrDefault(IFAttachments.INFINITY_ITEM_POWER, 0L));
    }

    public long getLongCapacity() {
        return capacity;
    }

    @Override
    @Nonnull
    public List<IFactory<? extends IContainerAddon>> getContainerAddons() {
        return Collections.emptyList();
    }

    @Override
    public void serialize(ValueOutput output) {
        output.putLong("energy", energy);
    }

    @Override
    public void deserialize(ValueInput input) {
        this.energy = input.getLongOr("energy", 0L);
    }

    @Nonnull
    @Override
    public List<IFactory<?>> getScreenAddons() {
        return Collections.singletonList(() -> new InfinityEnergyScreenAddon(getX(), getY(), this));
    }
}
