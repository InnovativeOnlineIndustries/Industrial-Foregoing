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
package com.buuz135.industrial.block.transportstorage.transporter;

import com.buuz135.industrial.api.IBlockContainer;
import com.buuz135.industrial.api.transporter.FilteredTransporterType;
import com.buuz135.industrial.api.transporter.TransporterType;
import com.buuz135.industrial.api.transporter.TransporterTypeFactory;
import com.buuz135.industrial.block.transportstorage.tile.TransporterTile;
import com.buuz135.industrial.block.transportstorage.transporter.filter.ItemFilter;
import com.buuz135.industrial.proxy.block.filter.RegulatorFilter;
import com.buuz135.industrial.utils.IndustrialTags;
import com.buuz135.industrial.utils.ItemStackUtils;
import com.buuz135.industrial.utils.Reference;
import com.google.common.collect.Sets;
import com.hrznstudio.titanium.recipe.generator.TitaniumShapedRecipeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import java.util.*;

public class TransporterItemType extends FilteredTransporterType<ItemStack, ResourceHandler<ItemResource>> {

    public static final int QUEUE_SIZE = 6;

    private final HashMap<Direction, List<ItemStack>> queue;
    private int extractSlot;

    public TransporterItemType(IBlockContainer<?> container, TransporterTypeFactory factory, Direction side, TransporterTypeFactory.TransporterAction action) {
        super(container, factory, side, action);
        this.queue = new HashMap<>();
        this.extractSlot = 0;
        for (Direction value : Direction.values()) {
            while (this.queue.computeIfAbsent(value, direction -> new ArrayList<>()).size() < QUEUE_SIZE)
                this.queue.get(value).addFirst(ItemStack.EMPTY);

            if (this.queue.size() > QUEUE_SIZE)
                this.queue.get(value).removeLast();
        }
    }

    @Override
    public RegulatorFilter<ItemStack, ResourceHandler<ItemResource>> createFilter() {
        return new ItemFilter(20, 20, 5, 3, 16, 64, 1024 * 8, "");
    }

    @Override
    public void update() {
        super.update();
        float speed = getSpeed();
        if (getLevel().isClientSide() || getLevel().getGameTime() % (Math.max(1, 4 - speed)) != 0) return;

        IBlockContainer<?> container = getContainer();
        if (getAction() != TransporterTypeFactory.TransporterAction.EXTRACT || !(container instanceof TransporterTile transporterTile)) return;

        for (Direction direction : transporterTile.getTransporterTypeMap().keySet()) {
            TransporterType transporterType = transporterTile.getTransporterTypeMap().get(direction);
            if (transporterType instanceof TransporterItemType itemTransporter && transporterType.getAction() == TransporterTypeFactory.TransporterAction.INSERT) {
                var origin = getLevel().getCapability(Capabilities.Item.BLOCK, getPos().relative(this.getSide()), getSide().getOpposite());
                if (origin == null) continue;

                var destination = getLevel().getCapability(Capabilities.Item.BLOCK, getPos().relative(direction), direction.getOpposite());
                if (destination == null) continue;

                if (origin.size() == 0) continue;
                findSlot(origin, destination, itemTransporter);
                var resource = origin.getResource(extractSlot);
                if (resource.isEmpty()) continue;
                ItemStack available = ItemUtil.getStack(origin, extractSlot);
                int maxAmount = (int) Math.ceil(getEfficiency());
                int permitted = Math.min(getFilter().getExtractAmount(available, origin),
                        itemTransporter.getFilter().getInsertAmount(available, destination));
                if (permitted <= 0) continue;
                var source = RangedResourceHandler.ofSingleIndex(origin, extractSlot);
                int moved = ResourceHandlerUtil.move(source, destination, item -> item.equals(resource), Math.min(maxAmount, permitted), null);
                if (moved > 0) {
                    itemTransporter.addTransferedStack(getSide(), resource.toStack(moved));
                } else {
                    extractSlot = (extractSlot + 1) % origin.size();
                }

                container.requestSync();
            }
        }
    }

    @Override
    public void updateClient() {
        super.updateClient();
        for (Direction value : Direction.values()) {
            while (this.queue.computeIfAbsent(value, direction -> new ArrayList<>()).size() < QUEUE_SIZE) {
                this.queue.get(value).addFirst(ItemStack.EMPTY);
            }
            this.queue.get(value).addFirst(ItemStack.EMPTY);
            while (this.queue.get(value).size() > QUEUE_SIZE) {
                this.queue.get(value).removeLast();
            }
        }
    }

    private void findSlot(@NotNull ResourceHandler<ItemResource> origin, ResourceHandler<ItemResource> destination, TransporterItemType otherTile) {
        for (int i = this.extractSlot; i < origin.size(); i++) {
            if (!ItemUtil.getStack(origin, i).isEmpty()
                    && this.getFilter().canExtract(ItemUtil.getStack(origin, i), origin)
                    && otherTile.getFilter().canInsert(ItemUtil.getStack(origin, i), destination)
            ) {
                this.extractSlot = i;
                return;
            }
        }
        this.extractSlot = 0;
    }

    public void addTransferedStack(Direction direction, @NotNull ItemStack stack) {
        syncRender(direction, ItemStackUtils.writeStack(getLevel().registryAccess(), stack));
    }

    @Override
    public void handleRenderSync(Direction origin, CompoundTag compoundNBT) {
        this.queue.computeIfAbsent(origin, direction -> new ArrayList<>()).addFirst(ItemStackUtils.readStack(getLevel().registryAccess(), compoundNBT));
    }

    public ItemStack getTransferredItem(Direction from, int index) {
        var entries = queue.get(from);
        return entries == null || index >= entries.size() ? ItemStack.EMPTY : entries.get(index).copy();
    }

    public static class Factory extends TransporterTypeFactory {

        public Factory() {
            super("item");
        }

        @Override
        public TransporterType create(IBlockContainer container, Direction face, TransporterAction action) {
            return new TransporterItemType(container, this, face, action);
        }

        @Override
        @Nonnull
        public Identifier getModel(Direction upgradeSide, TransporterAction action) {
            return Identifier.fromNamespaceAndPath(Reference.MOD_ID, "block/transporters/item_transporter_" + action.name().toLowerCase(Locale.ROOT) + "_" + upgradeSide.getSerializedName().toLowerCase(Locale.ROOT));
        }

        @Override
        public Set<Identifier> getTextures() {
            return Sets.newHashSet(Identifier.parse("industrialforegoing:block/transporters/item"), Identifier.parse("industrialforegoing:block/base/bottom"));
        }

        @Override
        public boolean canBeAttachedAgainst(Level world, BlockPos pos, Direction face) {
            return world.getCapability(Capabilities.Item.BLOCK, pos, face) != null;
        }

        @Nonnull
        @Override
        public Identifier getItemModel() {
            return Identifier.fromNamespaceAndPath(Reference.MOD_ID, "block/transporters/item_transporter_" + TransporterAction.EXTRACT.name().toLowerCase(Locale.ROOT) + "_" + Direction.NORTH.getSerializedName().toLowerCase(Locale.ROOT));
        }

        @Override
        public void registerRecipe(RecipeOutput consumer) {
            TitaniumShapedRecipeBuilder.shapedRecipe(getUpgradeItem(), 2)
                    .pattern("IPI").pattern("GMG").pattern("ICI")
                    .define('I', Tags.Items.DUSTS_REDSTONE)
                    .define('P', Items.ENDER_PEARL)
                    .define('G', Tags.Items.INGOTS_GOLD)
                    .define('M', IndustrialTags.Items.MACHINE_FRAME_PITY)
                    .define('C', Items.PISTON)
                    .save(consumer);
        }
    }
}
