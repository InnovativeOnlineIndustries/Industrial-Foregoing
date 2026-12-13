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
import com.buuz135.industrial.utils.Reference;
import com.google.common.collect.Sets;
import com.hrznstudio.titanium.recipe.generator.TitaniumShapedRecipeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;
import java.util.Locale;
import java.util.Set;

public class TransporterWorldType extends FilteredTransporterType<ItemStack, ResourceHandler<ItemResource>> {

    private int extractSlot;

    public TransporterWorldType(IBlockContainer<?> container, TransporterTypeFactory factory, Direction side, TransporterTypeFactory.TransporterAction action) {
        super(container, factory, side, action);
        this.extractSlot = 0;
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

        if (!(container instanceof TransporterTile)) return;

        var origin = getLevel().getCapability(Capabilities.Item.BLOCK, getPos().relative(this.getSide()), getSide().getOpposite());
        if (origin == null) return;

        if (getAction() == TransporterTypeFactory.TransporterAction.EXTRACT) {
            this.handleExtract(origin);
        } else {
            this.handleInsert(origin);
        }
    }

    private void handleExtract(@NotNull ResourceHandler<ItemResource> origin) {
        if (origin.size() <= 0) return;

        if (extractSlot >= origin.size()
                || ItemUtil.getStack(origin, extractSlot).isEmpty()
                || !this.getFilter().canExtract(ItemUtil.getStack(origin, extractSlot), origin)
        ) findSlot(origin);

        ItemStack extractSlotStack = ItemUtil.getStack(origin, extractSlot);
        if (extractSlotStack.isEmpty() || !this.getFilter().canExtract(extractSlotStack, origin)) return;

        int amount = Math.min((int) Math.ceil(1 * getEfficiency()), this.getFilter().getExtractAmount(extractSlotStack, origin));
        if (amount <= 0) return;
        var resource = origin.getResource(extractSlot);
        try (var transaction = Transaction.openRoot()) {
            int extracted = origin.extract(extractSlot, resource, amount, transaction);
            if (extracted == 0) return;
            ItemEntity item = new ItemEntity(getLevel(), getPos().getX() + 0.5, getPos().getY() + 0.2, getPos().getZ() + 0.5, resource.toStack(extracted));
            item.setDeltaMovement(0, 0, 0);
            item.setPickUpDelay(4);
            if (getLevel().addFreshEntity(item)) transaction.commit();
        }
    }

    private void handleInsert(ResourceHandler<ItemResource> origin) {
        AABB aabb = new AABB(this.getPos().getX(), this.getPos().getY(), this.getPos().getZ(), this.getPos().getX() + 1, this.getPos().getY() + 1, this.getPos().getZ() + 1);
        for (ItemEntity item : this.getLevel().getEntitiesOfClass(ItemEntity.class, aabb, EntitySelector.ENTITY_STILL_ALIVE)) {
            ItemStack stack = item.getItem().copy();
            ItemStack originStack = item.getItem().copy();
            int possibleAmount = Math.min((int) Math.ceil(1 * getEfficiency()), getFilter().getInsertAmount(stack, origin));
            if (possibleAmount <= 0) continue;

            stack.setCount(Math.min(stack.getCount(), possibleAmount));

            int preInsertionCount = stack.getCount();
            ItemStack insertItem = ItemUtil.insertItemReturnRemaining(origin, stack, false, null);
            originStack.shrink(preInsertionCount - insertItem.getCount());
            if (originStack.isEmpty()) {
                item.setItem(ItemStack.EMPTY);
                item.discard();
            } else {
                item.setItem(originStack);
            }
        }
    }

    private void findSlot(@NotNull ResourceHandler<ItemResource> itemHandler) {
        for (int i = this.extractSlot; i < itemHandler.size(); i++) {
            if (!ItemUtil.getStack(itemHandler, i).isEmpty() && getFilter().canExtract(ItemUtil.getStack(itemHandler, i), itemHandler)) {
                this.extractSlot = i;
                return;
            }
        }
        this.extractSlot = 0;
    }

    @Override
    public void updateClient() {
        super.updateClient();
    }


    public static class Factory extends TransporterTypeFactory {

        public Factory() {
            super("world");
        }

        @Override
        public TransporterType create(IBlockContainer container, Direction face, TransporterAction action) {
            return new TransporterWorldType(container, this, face, action);
        }

        @Override
        @Nonnull
        public Identifier getModel(Direction upgradeSide, TransporterAction action) {
            return Identifier.fromNamespaceAndPath(Reference.MOD_ID, "block/transporters/world_transporter_" + action.name().toLowerCase(Locale.ROOT) + "_" + upgradeSide.getSerializedName().toLowerCase(Locale.ROOT));
        }

        @Override
        public Set<Identifier> getTextures() {
            return Sets.newHashSet(Identifier.parse("industrialforegoing:block/transporters/world"), Identifier.parse("industrialforegoing:block/base/bottom"));
        }

        @Override
        public boolean canBeAttachedAgainst(Level world, BlockPos pos, Direction face) {
            return world.getCapability(Capabilities.Item.BLOCK, pos, face) != null;
        }

        @Nonnull
        @Override
        public Identifier getItemModel() {
            return Identifier.fromNamespaceAndPath(Reference.MOD_ID, "block/transporters/world_transporter_" + TransporterAction.EXTRACT.name().toLowerCase(Locale.ROOT) + "_" + Direction.NORTH.getSerializedName().toLowerCase(Locale.ROOT));
        }

        @Override
        public void registerRecipe(RecipeOutput consumer) {
            TitaniumShapedRecipeBuilder.shapedRecipe(getUpgradeItem(), 2)
                    .pattern("IPI").pattern("GMG").pattern("ICI")
                    .define('I', Tags.Items.DUSTS_REDSTONE)
                    .define('P', Items.ENDER_PEARL)
                    .define('G', Items.HOPPER)
                    .define('M', IndustrialTags.Items.MACHINE_FRAME_PITY)
                    .define('C', Items.DROPPER)
                    .save(consumer);
        }
    }
}
