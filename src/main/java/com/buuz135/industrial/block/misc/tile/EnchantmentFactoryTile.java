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

package com.buuz135.industrial.block.misc.tile;

import com.buuz135.industrial.block.tile.IndustrialProcessingTile;
import com.buuz135.industrial.config.machine.misc.EnchantmentFactoryConfig;
import com.buuz135.industrial.gui.component.TextureScreenAddon;
import com.buuz135.industrial.module.ModuleMisc;
import com.buuz135.industrial.utils.IndustrialTags;
import com.buuz135.industrial.utils.ItemStackUtils;
import com.buuz135.industrial.utils.Reference;
import com.hrznstudio.titanium.Titanium;
import com.hrznstudio.titanium.annotation.Save;
import com.hrznstudio.titanium.client.screen.addon.TextScreenAddon;
import com.hrznstudio.titanium.client.screen.addon.WidgetScreenAddon;
import com.hrznstudio.titanium.client.screen.asset.IAssetProvider;
import com.hrznstudio.titanium.component.energy.EnergyStorageComponent;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.component.fluid.SidedFluidTankComponent;
import com.hrznstudio.titanium.component.inventory.SidedInventoryComponent;
import com.hrznstudio.titanium.network.locator.instance.TileEntityLocatorInstance;
import com.hrznstudio.titanium.network.messages.ButtonClickNetworkMessage;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public class EnchantmentFactoryTile extends IndustrialProcessingTile<EnchantmentFactoryTile> {

    private static final int XP_30 = 1410;

    @Save
    private SidedFluidTankComponent<EnchantmentFactoryTile> tank;
    @Save
    private SidedInventoryComponent<EnchantmentFactoryTile> inputFirst;
    @Save
    private SidedInventoryComponent<EnchantmentFactoryTile> output;
    @Save
    private int selectedLevel;

    public EnchantmentFactoryTile(BlockPos blockPos, BlockState blockState) {
        super(ModuleMisc.ENCHANTMENT_FACTORY, 100, 54, blockPos, blockState);
        this.selectedLevel = 30;
        this.addTank(tank = (SidedFluidTankComponent<EnchantmentFactoryTile>) new SidedFluidTankComponent<EnchantmentFactoryTile>("essence", EnchantmentFactoryConfig.tankSize, 34, 20, 0) {
                    @Override
                    public boolean isValid(int index, FluidResource resource) {
                        return resource.getFluid().is(IndustrialTags.Fluids.EXPERIENCE);
                    }
                }.
                setColor(DyeColor.LIME).
                setTankAction(FluidTankComponent.Action.FILL).
                setOnContentChange(() -> syncObject(this.tank)).
                        setComponentHarness(this)
        );
        this.addInventory(inputFirst = (SidedInventoryComponent<EnchantmentFactoryTile>) new SidedInventoryComponent<EnchantmentFactoryTile>("input", 70, 54, 1, 1).
                setColor(DyeColor.BLUE).
                setInputFilter((stack, integer) -> (!isEnchanted(stack) && stack.isEnchantable()) || stack.getItem().equals(Items.BOOK)).
                setSlotLimit(1).
                setOutputFilter((stack, integer) -> false).
                setComponentHarness(this)
        );
        this.addInventory(output = (SidedInventoryComponent<EnchantmentFactoryTile>) new SidedInventoryComponent<EnchantmentFactoryTile>("output", 135, 54, 1, 2).
                setColor(DyeColor.ORANGE).
                setInputFilter((stack, integer) -> false).
                setComponentHarness(this)
        );
    }

    @Override
    public void initClient() {
        super.initClient();
        this.addGuiAddonFactory(() -> new TextScreenAddon(Component.translatable("text.industrialforegoing.display.enchantment_level").getString(), 60, 24, false));
        this.addGuiAddonFactory(() -> new TextScreenAddon(Component.translatable("text.industrialforegoing.display.cost").getString(), 60, 38, false) {
            @Override
            public String getText() {
                return super.getText() + ChatFormatting.DARK_GREEN + new DecimalFormat().format(EnchantmentApplicatorTile.getEssenceConsumed(selectedLevel)) + ChatFormatting.DARK_GRAY + "mb";
            }
        });
        ClientScreen.addLevelInput(this);
        Identifier res = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "textures/gui/machines.png");
        this.addGuiAddonFactory(() -> new TextureScreenAddon(158, 4, 14, 14, res, 96, 233) {

            @Override
            public List<Component> getTooltipLines() {
                List<Component> components = new ArrayList<>();
                components.add(Component.translatable("text.industrialforegoing.tooltip.accepts_fluid_on_top"));
                return components;
            }
        });
    }

    @Override
    public void handleButtonMessage(int id, Player playerEntity, CompoundTag compound) {
        super.handleButtonMessage(id, playerEntity, compound);
        if (id == 5487) {
            this.selectedLevel = compound.getIntOr("EnchantmentLevel", 0);
            markForUpdate();
        }
    }

    @Override
    public boolean canIncrease() {
        if (this.selectedLevel <= 0 || this.inputFirst.getStackInSlot(0).isEmpty() || !this.output.getStackInSlot(0).isEmpty())
            return false;
        var capability = this.level.getCapability(Capabilities.Fluid.BLOCK, this.worldPosition.above(), Direction.DOWN);
        try (var transaction = Transaction.openRoot()) {
            return EnchantmentApplicatorTile.consumeEssence(EnchantmentApplicatorTile.getEssenceConsumed(this.selectedLevel), capability, this.tank, transaction);
        }
    }

    @Override
    public Runnable onFinish() {
        return () -> {
            if (!canIncrease()) return;
            ItemStack output = EnchantmentHelper.enchantItem(this.level.getRandom(), this.inputFirst.getStackInSlot(0).copy(), this.selectedLevel, this.level.registryAccess(), Optional.empty());
            var amount = EnchantmentApplicatorTile.getEssenceConsumed(this.selectedLevel);
            var capability = this.level.getCapability(Capabilities.Fluid.BLOCK, this.worldPosition.above(), Direction.DOWN);
            try (var transaction = Transaction.openRoot()) {
                if (!EnchantmentApplicatorTile.consumeEssence(amount, capability, this.tank, transaction)) return;
                if (!ItemStackUtils.insertForced(this.output, output, transaction).isEmpty()) return;
                if (ItemStackUtils.extractForced(this.inputFirst, 0, 1, transaction).isEmpty()) return;
                transaction.commit();
            }
        };
    }

    @Override
    protected int getTickPower() {
        return EnchantmentFactoryConfig.powerPerTick;
    }

    @Override
    public EnchantmentFactoryTile getSelf() {
        return this;
    }

    private boolean isEnchanted(ItemStack stack) {
        return stack.isEnchanted() || stack.is(Items.ENCHANTED_BOOK);
    }

    @Override
    protected EnergyStorageComponent<EnchantmentFactoryTile> createEnergyStorage() {
        return new EnergyStorageComponent<>(EnchantmentFactoryConfig.maxStoredPower, 10, 20);
    }

    @Override
    public int getMaxProgress() {
        return EnchantmentFactoryConfig.maxProgress;
    }

    @Override
    public void loadSettings(Player player, CompoundTag tag) {
        super.loadSettings(player, tag);
        this.selectedLevel = tag.getIntOr("SelectedLevel", 0);
    }

    @Override
    public void saveSettings(Player player, CompoundTag tag) {
        super.saveSettings(player, tag);
        tag.putInt("SelectedLevel", this.selectedLevel);
    }

    private static class ClientScreen {
        private static void addLevelInput(EnchantmentFactoryTile tile) {
            tile.addGuiAddonFactory(() -> {
                var edit = new EditBox(Minecraft.getInstance().font, 0, 0, 40, 12,
                        Component.translatable("text.industrialforegoing.display.enchantment_level"));
                edit.setValue(Integer.toString(tile.selectedLevel));
                edit.setFilter(string -> {
                    if (string.isEmpty()) return true;
                    try {
                        Integer.decode(string);
                        return true;
                    } catch (NumberFormatException e) {
                        return false;
                    }
                });
                Consumer<String> sendLevel = string -> {
                    if (!string.isEmpty()) {
                        CompoundTag compoundTag = new CompoundTag();
                        compoundTag.putInt("EnchantmentLevel", Integer.decode(string));
                        Titanium.NETWORK.sendToServer(new ButtonClickNetworkMessage(new TileEntityLocatorInstance(tile.getBlockPos()), 5487, compoundTag));
                    }
                };
                edit.setResponder(sendLevel);
                return new WidgetScreenAddon(120, 22, edit) {
                    @Override
                    public boolean isMouseOver(double mouseX, double mouseY) {
                        return edit.isMouseOver(mouseX, mouseY);
                    }

                    @Override
                    public void drawForegroundLayer(GuiGraphicsExtractor graphics, Screen screen, IAssetProvider provider, int guiX, int guiY, int mouseX, int mouseY, float partialTicks) {
                        String level = Integer.toString(tile.selectedLevel);
                        if (!edit.isFocused() && !edit.getValue().equals(level)) {
                            edit.setResponder(null);
                            edit.setValue(level);
                            edit.setResponder(sendLevel);
                        }
                        super.drawForegroundLayer(graphics, screen, provider, guiX, guiY, mouseX, mouseY, partialTicks);
                    }
                };
            });
        }
    }
}
