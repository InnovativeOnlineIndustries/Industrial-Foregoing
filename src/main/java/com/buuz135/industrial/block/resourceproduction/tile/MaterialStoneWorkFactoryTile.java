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
import com.buuz135.industrial.config.machine.resourceproduction.MaterialStoneWorkFactoryConfig;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.module.ModuleResourceProduction;
import com.buuz135.industrial.recipe.StoneWorkGenerateRecipe;
import com.buuz135.industrial.utils.CraftingUtils;
import com.buuz135.industrial.utils.Reference;
import com.hrznstudio.titanium.annotation.Save;
import com.hrznstudio.titanium.api.IFactory;
import com.hrznstudio.titanium.api.client.AssetTypes;
import com.hrznstudio.titanium.client.screen.addon.BasicButtonAddon;
import com.hrznstudio.titanium.client.screen.asset.IAssetProvider;
import com.hrznstudio.titanium.component.button.ButtonComponent;
import com.hrznstudio.titanium.component.energy.EnergyStorageComponent;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.component.fluid.SidedFluidTankComponent;
import com.hrznstudio.titanium.component.inventory.SidedInventoryComponent;
import com.hrznstudio.titanium.util.AssetUtil;
import com.hrznstudio.titanium.util.LangUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;

public class MaterialStoneWorkFactoryTile extends IndustrialProcessingTile<MaterialStoneWorkFactoryTile> {

    public static Identifier DEFAULT = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "stonework_generate/cobblestone");

    private int maxProgress;
    private int powerPerOperation;

    public static StoneWorkAction[] ACTION_RECIPES = new StoneWorkAction[]{
            new StoneWorkAction(new ItemStack(Blocks.FURNACE), CraftingUtils::getSmeltOutput, 1, "smelt"),
            new StoneWorkAction(new ItemStack(Items.DIAMOND_PICKAXE), CraftingUtils::getCrushOutput, 1, "crush"),
            new StoneWorkAction(new ItemStack(Blocks.OAK_PLANKS), (world1, stack) -> CraftingUtils.findOutput(2, stack, world1), 4, "small_craft"),
            new StoneWorkAction(new ItemStack(Blocks.CRAFTING_TABLE), (world1, stack) -> CraftingUtils.findOutput(3, stack, world1), 9, "big_craft"),
            new StoneWorkAction(new ItemStack(Blocks.BARRIER), (world1, stack) -> ItemStack.EMPTY, 0, "none")
    };

    @Save
    private SidedFluidTankComponent<MaterialStoneWorkFactoryTile> water;
    @Save
    private SidedFluidTankComponent<MaterialStoneWorkFactoryTile> lava;
    @Save
    private SidedInventoryComponent<MaterialStoneWorkFactoryTile> inventoryGenerator;
    @Save
    private String generatorRecipe;
    private String previousGeneratorRecipeString;
    private Identifier cachedGeneratorRecipeResourceLocation;
    @Save
    private SidedInventoryComponent<MaterialStoneWorkFactoryTile> inventoryFirst;
    @Save
    private int firstRecipeId;
    @Save
    private SidedInventoryComponent<MaterialStoneWorkFactoryTile> inventorySecond;
    @Save
    private int secondRecipeId;
    @Save
    private SidedInventoryComponent<MaterialStoneWorkFactoryTile> inventoryThird;
    @Save
    private int thirdRecipeId;
    @Save
    private SidedInventoryComponent<MaterialStoneWorkFactoryTile> inventoryFourth;
    @Save
    private int fourthRecipeId;

    public MaterialStoneWorkFactoryTile(BlockPos blockPos, BlockState blockState) {
        super(ModuleResourceProduction.MATERIAL_STONEWORK_FACTORY, 48, 40, blockPos, blockState);
        addTank(water = (SidedFluidTankComponent<MaterialStoneWorkFactoryTile>) new SidedFluidTankComponent<MaterialStoneWorkFactoryTile>("water", MaterialStoneWorkFactoryConfig.maxWaterTankSize, 30, 23, 0) {
            @Override
            public boolean isValid(int index, FluidResource resource) {
                return resource.getFluid().isSame(Fluids.WATER);
            }
        }
                .setColor(DyeColor.BLUE)
                .setTankType(FluidTankComponent.Type.SMALL)
                .setTankAction(FluidTankComponent.Action.FILL)
                .setComponentHarness(this));
        addTank(lava = (SidedFluidTankComponent<MaterialStoneWorkFactoryTile>) new SidedFluidTankComponent<MaterialStoneWorkFactoryTile>("lava", MaterialStoneWorkFactoryConfig.maxLavaTankSize, 30, 55, 1) {
            @Override
            public boolean isValid(int index, FluidResource resource) {
                return resource.getFluid().isSame(Fluids.LAVA);
            }
        }
                .setColor(DyeColor.ORANGE)
                .setTankType(FluidTankComponent.Type.SMALL)
                .setTankAction(FluidTankComponent.Action.FILL)
                .setComponentHarness(this));
        this.generatorRecipe = DEFAULT.toString();
        this.previousGeneratorRecipeString = generatorRecipe;
        this.cachedGeneratorRecipeResourceLocation = DEFAULT;
        addButton(new ButtonComponent(54, 64, 18, 18) {
            @Override
            public List<IFactory<?>> getScreenAddons() {
                return Collections.singletonList(() -> new BasicButtonAddon(this) {
                    @Override
                    public void drawBackgroundLayer(GuiGraphicsExtractor guiGraphics, Screen screen, IAssetProvider provider, int guiX, int guiY, int mouseX, int mouseY, float partialTicks) {
                        getRecipe().ifPresent(recipe -> {
                            AssetUtil.drawAsset(guiGraphics, screen, provider.getAsset(AssetTypes.ITEM_BACKGROUND), guiX + getPosX(), guiY + getPosY());
                            //RenderSystem.setupGui3DDiffuseLighting();
                            guiGraphics.item(recipe.getOutput(), guiX + getPosX() + 1, guiY + getPosY() + 1);
//                            Lighting.turnOff();
//                            RenderSystem.enableAlphaTest();
                        });
                    }

                    @Override
                    public List<Component> getTooltipLines() {
                        List<Component> lines = new ArrayList<>();
                        getRecipe().ifPresent(recipe -> {
                            lines.add(Component.literal(ChatFormatting.GOLD + LangUtil.getString("tooltip.industrialforegoing.generating") + ChatFormatting.WHITE + recipe.getOutput().getHoverName().getString()));
                            lines.add(Component.literal(ChatFormatting.GOLD + LangUtil.getString("tooltip.industrialforegoing.needs")));
                            lines.add(Component.literal(ChatFormatting.YELLOW + " - " + ChatFormatting.WHITE + recipe.waterNeed + ChatFormatting.DARK_AQUA + LangUtil.getString("tooltip.industrialforegoing.mb_of", LangUtil.getString("block.minecraft.water"))));
                            lines.add(Component.literal(ChatFormatting.YELLOW + " - " + ChatFormatting.WHITE + recipe.lavaNeed + ChatFormatting.DARK_AQUA + LangUtil.getString("tooltip.industrialforegoing.mb_of", LangUtil.getString("block.minecraft.lava"))));
                            lines.add(Component.literal(ChatFormatting.GOLD + LangUtil.getString("tooltip.industrialforegoing.consumes")));
                            lines.add(Component.literal(ChatFormatting.YELLOW + " - " + ChatFormatting.WHITE + recipe.waterConsume + ChatFormatting.DARK_AQUA + LangUtil.getString("tooltip.industrialforegoing.mb_of", LangUtil.getString("block.minecraft.water"))));
                            lines.add(Component.literal(ChatFormatting.YELLOW + " - " + ChatFormatting.WHITE + recipe.lavaConsume + ChatFormatting.DARK_AQUA + LangUtil.getString("tooltip.industrialforegoing.mb_of", LangUtil.getString("block.minecraft.lava"))));
                        });
                        return lines;
                    }
                });
            }
        }.setPredicate((playerEntity, compoundNBT) -> {
            int button = 0;
            if (compoundNBT.contains("Button")) {
                button = compoundNBT.getIntOr("Button", 0);
            }
            getNextRecipe(button == 0);
            markForUpdate();
        }));
        addInventory(inventoryGenerator = (SidedInventoryComponent<MaterialStoneWorkFactoryTile>) new SidedInventoryComponent<MaterialStoneWorkFactoryTile>("inventoryGenerator", 74, 23, 2, 2)
                .setColor(DyeColor.LIME)
                .setSlotPosition(integer -> integer == 0 ? Pair.of(0, 0) : Pair.of(0, 18))
                .setComponentHarness(this));
        addInventory(inventoryFirst = (SidedInventoryComponent<MaterialStoneWorkFactoryTile>) new SidedInventoryComponent<MaterialStoneWorkFactoryTile>("inventoryFirst", 74 + 20 * 1, 23, 2, 3)
                .setColor(DyeColor.CYAN)
                .setSlotPosition(integer -> integer == 0 ? Pair.of(0, 0) : Pair.of(0, 18))
                .setComponentHarness(this));
        addInventory(inventorySecond = (SidedInventoryComponent<MaterialStoneWorkFactoryTile>) new SidedInventoryComponent<MaterialStoneWorkFactoryTile>("inventorySecond", 74 + 20 * 2, 23, 2, 4)
                .setColor(DyeColor.YELLOW)
                .setSlotPosition(integer -> integer == 0 ? Pair.of(0, 0) : Pair.of(0, 18))
                .setComponentHarness(this));
        addInventory(inventoryThird = (SidedInventoryComponent<MaterialStoneWorkFactoryTile>) new SidedInventoryComponent<MaterialStoneWorkFactoryTile>("inventoryThird", 74 + 20 * 3, 23, 2, 5)
                .setColor(DyeColor.RED)
                .setSlotPosition(integer -> integer == 0 ? Pair.of(0, 0) : Pair.of(0, 18))
                .setComponentHarness(this));
        addInventory(inventoryFourth = (SidedInventoryComponent<MaterialStoneWorkFactoryTile>) new SidedInventoryComponent<MaterialStoneWorkFactoryTile>("inventoryFour", 74 + 20 * 4, 23, 2, 6)
                .setColor(DyeColor.GREEN)
                .setSlotPosition(integer -> integer == 0 ? Pair.of(0, 0) : Pair.of(0, 18))
                .setComponentHarness(this));
        this.firstRecipeId = 0;
        this.secondRecipeId = 0;
        this.thirdRecipeId = 0;
        this.fourthRecipeId = 0;
        addButton(new ButtonComponent(62 + 20 * 1, 64, 18, 18) {
            @Override
            public List<IFactory<?>> getScreenAddons() {
                return Collections.singletonList(() -> new BasicButtonAddon(this) {
                    @Override
                    public void drawBackgroundLayer(GuiGraphicsExtractor guiGraphics, Screen screen, IAssetProvider provider, int guiX, int guiY, int mouseX, int mouseY, float partialTicks) {
                        AssetUtil.drawAsset(guiGraphics, screen, provider.getAsset(AssetTypes.ITEM_BACKGROUND), guiX + getPosX(), guiY + getPosY());
                        //RenderSystem.setupGui3DDiffuseLighting();
                        guiGraphics.item(ACTION_RECIPES[firstRecipeId].icon, guiX + getPosX() + 1, guiY + getPosY() + 1);
//                        Lighting.turnOff();
//                        RenderSystem.enableAlphaTest();
                    }

                    @Override
                    public List<Component> getTooltipLines() {
                        List<Component> lines = new ArrayList<>();
                        lines.add(Component.literal(ChatFormatting.GOLD + LangUtil.getString("tooltip.industrialforegoing.type") + ChatFormatting.WHITE + LangUtil.getString("tooltip.industrialforegoing.stonework." + ACTION_RECIPES[firstRecipeId].getAction())));
                        return lines;
                    }
                });
            }
        }.setPredicate((playerEntity, compoundNBT) -> {
            this.firstRecipeId = (this.firstRecipeId + 1) % ACTION_RECIPES.length;
            markForUpdate();
        }));
        addButton(new ButtonComponent(62 + 20 * 2, 64, 18, 18) {
            @Override
            public List<IFactory<?>> getScreenAddons() {
                return Collections.singletonList(() -> new BasicButtonAddon(this) {
                    @Override
                    public void drawBackgroundLayer(GuiGraphicsExtractor guiGraphics, Screen screen, IAssetProvider provider, int guiX, int guiY, int mouseX, int mouseY, float partialTicks) {
                        AssetUtil.drawAsset(guiGraphics, screen, provider.getAsset(AssetTypes.ITEM_BACKGROUND), guiX + getPosX(), guiY + getPosY());
                        //RenderSystem.setupGui3DDiffuseLighting();
                        guiGraphics.item(ACTION_RECIPES[secondRecipeId].icon, guiX + getPosX() + 1, guiY + getPosY() + 1);
//                        Lighting.turnOff();
//                        RenderSystem.enableAlphaTest();
                    }

                    @Override
                    public List<Component> getTooltipLines() {
                        List<Component> lines = new ArrayList<>();
                        lines.add(Component.literal(ChatFormatting.GOLD + LangUtil.getString("tooltip.industrialforegoing.type") + ChatFormatting.WHITE + LangUtil.getString("tooltip.industrialforegoing.stonework." + ACTION_RECIPES[secondRecipeId].getAction())));
                        return lines;
                    }
                });
            }
        }.setPredicate((playerEntity, compoundNBT) -> {
            this.secondRecipeId = (this.secondRecipeId + 1) % ACTION_RECIPES.length;
            markForUpdate();
        }));
        addButton(new ButtonComponent(62 + 20 * 3, 64, 18, 18) {
            @Override
            public List<IFactory<?>> getScreenAddons() {
                return Collections.singletonList(() -> new BasicButtonAddon(this) {
                    @Override
                    public void drawBackgroundLayer(GuiGraphicsExtractor guiGraphics, Screen screen, IAssetProvider provider, int guiX, int guiY, int mouseX, int mouseY, float partialTicks) {
                        AssetUtil.drawAsset(guiGraphics, screen, provider.getAsset(AssetTypes.ITEM_BACKGROUND), guiX + getPosX(), guiY + getPosY());
                        //RenderSystem.setupGui3DDiffuseLighting();
                        guiGraphics.item(ACTION_RECIPES[thirdRecipeId].icon, guiX + getPosX() + 1, guiY + getPosY() + 1);
//                        Lighting.turnOff();
//                        RenderSystem.enableAlphaTest();
                    }

                    @Override
                    public List<Component> getTooltipLines() {
                        List<Component> lines = new ArrayList<>();
                        lines.add(Component.literal(ChatFormatting.GOLD + LangUtil.getString("tooltip.industrialforegoing.type") + ChatFormatting.WHITE + LangUtil.getString("tooltip.industrialforegoing.stonework." + ACTION_RECIPES[thirdRecipeId].getAction())));
                        return lines;
                    }
                });
            }
        }.setPredicate((playerEntity, compoundNBT) -> {
            this.thirdRecipeId = (this.thirdRecipeId + 1) % ACTION_RECIPES.length;
            markForUpdate();
        }));
        addButton(new ButtonComponent(62 + 20 * 4, 64, 18, 18) {
            @Override
            public List<IFactory<?>> getScreenAddons() {
                return Collections.singletonList(() -> new BasicButtonAddon(this) {
                    @Override
                    public void drawBackgroundLayer(GuiGraphicsExtractor guiGraphics, Screen screen, IAssetProvider provider, int guiX, int guiY, int mouseX, int mouseY, float partialTicks) {
                        AssetUtil.drawAsset(guiGraphics, screen, provider.getAsset(AssetTypes.ITEM_BACKGROUND), guiX + getPosX(), guiY + getPosY());
                        //RenderSystem.setupGui3DDiffuseLighting();
                        guiGraphics.item(ACTION_RECIPES[fourthRecipeId].icon, guiX + getPosX() + 1, guiY + getPosY() + 1);
//                        Lighting.turnOff();
//                        RenderSystem.enableAlphaTest();
                    }

                    @Override
                    public List<Component> getTooltipLines() {
                        List<Component> lines = new ArrayList<>();
                        lines.add(Component.literal(ChatFormatting.GOLD + LangUtil.getString("tooltip.industrialforegoing.type") + ChatFormatting.WHITE + LangUtil.getString("tooltip.industrialforegoing.stonework." + ACTION_RECIPES[fourthRecipeId].getAction())));
                        return lines;
                    }
                });
            }
        }.setPredicate((playerEntity, compoundNBT) -> {
            this.fourthRecipeId = (this.fourthRecipeId + 1) % ACTION_RECIPES.length;
            markForUpdate();
        }));
        this.maxProgress = MaterialStoneWorkFactoryConfig.maxProgress;
        this.powerPerOperation = MaterialStoneWorkFactoryConfig.powerPerTick;
    }

    @Override
    protected EnergyStorageComponent<MaterialStoneWorkFactoryTile> createEnergyStorage() {
        return new EnergyStorageComponent<>(MaterialStoneWorkFactoryConfig.maxStoredPower, 10, 20);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public boolean canIncrease() {
        return getRecipe().map(recipe -> recipe.canIncrease(water, lava) && ItemUtil.insertItemReturnRemaining(inventoryGenerator, recipe.getOutput(), true, null).isEmpty()).orElse(false)
                || process(inventoryThird, inventoryFourth, ACTION_RECIPES[fourthRecipeId], true)
                || process(inventorySecond, inventoryThird, ACTION_RECIPES[thirdRecipeId], true)
                || process(inventoryFirst, inventorySecond, ACTION_RECIPES[secondRecipeId], true)
                || process(inventoryGenerator, inventoryFirst, ACTION_RECIPES[firstRecipeId], true);
    }

    private Identifier getGeneratorRecipeLocation() {
        if (generatorRecipe != null && !generatorRecipe.equals(previousGeneratorRecipeString)) {
            cachedGeneratorRecipeResourceLocation = Identifier.parse(generatorRecipe);
            // Strings are immutable so this is fine.
            previousGeneratorRecipeString = generatorRecipe;
        }
        return cachedGeneratorRecipeResourceLocation;
    }

    public Optional<StoneWorkGenerateRecipe> getRecipe() {
        var recipes = CraftingUtils.getRecipeHolders(this.level, ModuleCore.STONEWORK_GENERATE_TYPE.get());
        for (RecipeHolder<StoneWorkGenerateRecipe> recipe : recipes) {

            if (recipe.id().identifier().equals(this.getGeneratorRecipeLocation())) {
                return Optional.of(recipe.value());
            }
        }
        return recipes.stream().filter(stoneWorkGenerateRecipe -> stoneWorkGenerateRecipe.id().identifier().equals(DEFAULT)).map(RecipeHolder::value).findFirst();
    }

    public Identifier getNextRecipe(boolean next) {
        if (generatorRecipe != null) {
            List<Identifier> rls = CraftingUtils.getRecipeHolders(this.level, ModuleCore.STONEWORK_GENERATE_TYPE.get()).stream().map(recipe -> recipe.id().identifier()).toList();
            if (rls.isEmpty()) return DEFAULT;
            int currentIndex = rls.indexOf(this.getGeneratorRecipeLocation());
            if (next) {
                this.generatorRecipe = rls.get((currentIndex + 1) % rls.size()).toString();
            } else {
                --currentIndex;
                if (currentIndex < 0) {
                    currentIndex = rls.size() - 1;
                }
                this.generatorRecipe = rls.get(currentIndex).toString();
            }
        }
        return DEFAULT;
    }

    @Override
    public Runnable onFinish() {
        return () -> {
            if (!process(inventoryThird, inventoryFourth, ACTION_RECIPES[fourthRecipeId], false) && !process(inventorySecond, inventoryThird, ACTION_RECIPES[thirdRecipeId], false) && !process(inventoryFirst, inventorySecond, ACTION_RECIPES[secondRecipeId], false) && !process(inventoryGenerator, inventoryFirst, ACTION_RECIPES[firstRecipeId], false)) {
                getRecipe().ifPresent(recipe -> {
                    ItemStack output = recipe.getOutput();
                    if (!recipe.canIncrease(water, lava)) return;
                    try (var transaction = Transaction.openRoot()) {
                        if (recipe.waterConsume > 0 && (water.getResource(0).isEmpty() || water.extractForced(water.getResource(0), recipe.waterConsume, transaction) != recipe.waterConsume))
                            return;
                        if (recipe.lavaConsume > 0 && (lava.getResource(0).isEmpty() || lava.extractForced(lava.getResource(0), recipe.lavaConsume, transaction) != recipe.lavaConsume))
                            return;
                        if (inventoryGenerator.insert(ItemResource.of(output), output.getCount(), transaction) != output.getCount())
                            return;
                        transaction.commit();
                    }
                });
            }
        };
    }

    @Override
    protected int getTickPower() {
        return powerPerOperation;
    }

    private boolean process(SidedInventoryComponent<?> input, SidedInventoryComponent<?> output, StoneWorkAction action, boolean simulate) {
        boolean full = true;
        for (int i = 0; i < output.getSlots(); i++) {
            ItemStack stack = output.getStackInSlot(i);
            if (stack.isEmpty() || stack.getCount() < stack.getMaxStackSize()) full = false;
        }
        if (full) return false;
        for (int slot = 0; slot < input.getSlots(); slot++) {
            ItemStack inputStack = input.getStackInSlot(slot);
            if (inputStack.isEmpty() || inputStack.getCount() < action.getShrinkAmount()) continue;
            ItemStack outputStack = action.work.apply(this.level, inputStack.copy()).copy();
            if (outputStack.isEmpty()) continue;
            try (var transaction = Transaction.openRoot()) {
                if (output.insert(ItemResource.of(outputStack), outputStack.getCount(), transaction) != outputStack.getCount())
                    continue;
                if (input.extract(slot, input.getResource(slot), action.getShrinkAmount(), transaction) != action.getShrinkAmount())
                    continue;
                if (!simulate) transaction.commit();
                return true;
            }
        }
        return false;
    }

    @Nonnull
    @Override
    public MaterialStoneWorkFactoryTile getSelf() {
        return this;
    }

    @Override
    public int getMaxProgress() {
        return maxProgress;
    }

    @Override
    public void saveSettings(Player player, CompoundTag tag) {
        tag.putString("MSWF_generatorRecipe", this.generatorRecipe);
        tag.putInt("MSWF_firstRecipeId", firstRecipeId);
        tag.putInt("MSWF_secondRecipeId", secondRecipeId);
        tag.putInt("MSWF_thirdRecipeId", thirdRecipeId);
        tag.putInt("MSWF_fourthRecipeId", fourthRecipeId);
        super.saveSettings(player, tag);
    }

    @Override
    public void loadSettings(Player player, CompoundTag tag) {
        if (tag.contains("MSWF_generatorRecipe")) {
            this.generatorRecipe = tag.getStringOr("MSWF_generatorRecipe", "");
        }
        if (tag.contains("MSWF_firstRecipeId")) {
            this.firstRecipeId = tag.getIntOr("MSWF_firstRecipeId", 0);
        }
        if (tag.contains("MSWF_secondRecipeId")) {
            this.secondRecipeId = tag.getIntOr("MSWF_secondRecipeId", 0);
        }
        if (tag.contains("MSWF_thirdRecipeId")) {
            this.thirdRecipeId = tag.getIntOr("MSWF_thirdRecipeId", 0);
        }
        if (tag.contains("MSWF_fourthRecipeId")) {
            this.fourthRecipeId = tag.getIntOr("MSWF_fourthRecipeId", 0);
        }
        super.loadSettings(player, tag);
    }

    public static class StoneWorkAction {

        private final ItemStack icon;
        private final BiFunction<Level, ItemStack, ItemStack> work;
        private final int shrinkAmount;
        private final String action;

        private StoneWorkAction(ItemStack icon, BiFunction<Level, ItemStack, ItemStack> work, int shrinkAmount, String action) {
            this.icon = icon;
            this.work = work;
            this.shrinkAmount = shrinkAmount;
            this.action = action;
        }

        public ItemStack getIcon() {
            return icon;
        }

        public BiFunction<Level, ItemStack, ItemStack> getWork() {
            return work;
        }

        public int getShrinkAmount() {
            return shrinkAmount;
        }

        public String getAction() {
            return action;
        }
    }
}
