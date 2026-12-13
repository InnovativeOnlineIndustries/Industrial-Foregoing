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

package com.buuz135.industrial.utils.data;

import com.buuz135.industrial.block.IndustrialBlock;
import com.buuz135.industrial.module.ModuleCore;
import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.module.ModuleTransportStorage;
import com.buuz135.industrial.utils.Reference;
import com.hrznstudio.titanium.block.RotatableBlock;
import com.mojang.math.Quadrant;

import java.util.List;
import java.util.stream.Stream;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.renderer.block.dispatch.VariantMutator;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.neoforge.common.util.Lazy;

public class IndustrialBlockstateProvider extends ModelProvider {

    private final Lazy<List<Block>> blocks;

    public IndustrialBlockstateProvider(PackOutput output, Lazy<List<Block>> blocks) {
        super(output, Reference.MOD_ID);
        this.blocks = blocks;
    }

    private Stream<Block> generatedBlocks() {
        return Stream.concat(
                blocks.get().stream().filter(IndustrialBlock.class::isInstance),
                Stream.of(ModuleTransportStorage.TRANSPORTER.getBlock(), ModuleCore.PITY.get(), ModuleCore.SIMPLE.get(),
                        ModuleCore.ADVANCED.get(), ModuleCore.SUPREME.get(), ModuleTool.INFINITY_BACKPACK_BLOCK.getBlock())
        ).distinct();
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return generatedBlocks().map(Block::builtInRegistryHolder);
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        return Stream.empty();
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        generatedBlocks().forEach(block -> {
            Identifier modelId = BuiltInRegistries.BLOCK.getKey(block).withPrefix("block/");
            var generator = MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(modelId));
            if (block instanceof RotatableBlock<?> rotatableBlock) {
                for (EnumProperty<Direction> property : rotatableBlock.getRotationType().getProperties()) {
                    generator = generator.with(PropertyDispatch.modify(property).generate(direction -> {
                        Direction facing = direction.getOpposite();
                        if (facing == Direction.UP) return BlockModelGenerators.X_ROT_90;
                        if (facing == Direction.DOWN) return BlockModelGenerators.X_ROT_270;
                        return VariantMutator.Y_ROT.withValue(Quadrant.values()[(int) facing.toYRot() / 90]);
                    }));
                }
            }
            blockModels.blockStateOutput.accept(generator);
        });
    }
}
