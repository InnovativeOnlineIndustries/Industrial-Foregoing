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

package com.buuz135.industrial.plugin;

import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.plugin.curios.InfinityBackpackCurios;
import com.buuz135.industrial.plugin.curios.MeatFeedCurios;
import com.hrznstudio.titanium.annotation.plugin.FeaturePlugin;
import com.hrznstudio.titanium.network.locator.PlayerInventoryFinder;
import com.hrznstudio.titanium.plugin.FeaturePluginInstance;
import com.hrznstudio.titanium.plugin.PluginPhase;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import top.theillusivec4.curios.api.CuriosApi;

@FeaturePlugin(value = "curios", type = FeaturePlugin.FeaturePluginType.MOD)
public class CuriosPlugin implements FeaturePluginInstance {

    public static final String CURIOS = "curios";


    public static ItemStack getStack(LivingEntity entity, String preset, int index) {
        return Access.getStack(entity, preset, index);
    }

    public static void setStack(LivingEntity entity, String preset, int index, ItemStack stack) {
        Access.setStack(entity, preset, index, stack);
    }

    @Override
    public void execute(PluginPhase phase) {
        if (phase == PluginPhase.CONSTRUCTION) {
            com.hrznstudio.titanium.event.handler.EventManager.mod(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent.class).process(event ->
                    event.enqueueWork(Access::registerCurios)).subscribe();
            PlayerInventoryFinder.FINDERS.put(CURIOS, new PlayerInventoryFinder(playerEntity -> 1, (playerEntity, integer) -> getStack(playerEntity, "back", 0), (playerEntity, slot, stack) -> setStack(playerEntity, "back", slot, stack)));
        }
        if (phase == PluginPhase.CLIENT_SETUP) {
            InfinityBackpackCurios.Renderer.register();
        }
    }

    private static final class Access {
        private static void registerCurios() {
            CuriosApi.registerCurio(ModuleTool.MEAT_FEEDER.get(), new MeatFeedCurios());
            CuriosApi.registerCurio(ModuleTool.INFINITY_BACKPACK.get(), new InfinityBackpackCurios());
        }

        private static ItemStack getStack(LivingEntity entity, String preset, int index) {
            return CuriosApi.getCuriosInventory(entity).flatMap(handler -> handler.getStacksHandler(preset))
                    .filter(handler -> index >= 0 && index < handler.getStacks().getSlots())
                    .map(handler -> handler.getStacks().getStackInSlot(index)).orElse(ItemStack.EMPTY);
        }

        private static void setStack(LivingEntity entity, String preset, int index, ItemStack stack) {
            CuriosApi.getCuriosInventory(entity).flatMap(handler -> handler.getStacksHandler(preset))
                    .filter(handler -> index >= 0 && index < handler.getStacks().getSlots())
                    .ifPresent(handler -> handler.getStacks().setStackInSlot(index, stack));
        }
    }
}
