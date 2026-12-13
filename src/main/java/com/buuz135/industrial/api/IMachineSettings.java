package com.buuz135.industrial.api;

import com.buuz135.industrial.utils.ItemStackUtils;
import com.hrznstudio.titanium.component.inventory.InventoryComponent;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public interface IMachineSettings {

    public static CompoundTag writeInventory(RegistryAccess registryAccess, InventoryComponent component) {
        CompoundTag tag = new CompoundTag();
        for (int i = 0; i < component.getSlots(); i++) {
            var stack = component.getStackInSlot(i);
            if (!stack.isEmpty()) {
                tag.put(i + "", ItemStackUtils.writeStack(registryAccess, stack));
            }
        }
        return tag;
    }

    public static List<ItemStack> readInventory(RegistryAccess registryAccess, CompoundTag tag) {
        List<ItemStack> stacks = new ArrayList<>();
        for (String allKey : tag.keySet()) {
            stacks.add(ItemStackUtils.readStack(registryAccess, tag.getCompoundOrEmpty(allKey)));
        }
        return stacks;
    }

    void loadSettings(Player player, CompoundTag tag);

    void saveSettings(Player player, CompoundTag tag);
}
