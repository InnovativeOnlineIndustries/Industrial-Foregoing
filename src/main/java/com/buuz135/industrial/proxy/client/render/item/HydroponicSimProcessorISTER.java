package com.buuz135.industrial.proxy.client.render.item;

import com.buuz135.industrial.item.HydroponicSimulationProcessorItem;
import com.buuz135.industrial.utils.IFAttachments;
import com.mojang.serialization.MapCodec;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import org.joml.Matrix4fc;

public record HydroponicSimProcessorISTER(ItemModel base) implements ItemModel {

    @Override
    public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context,
                       ClientLevel level, ItemOwner owner, int seed) {
        var tag = stack.get(IFAttachments.HYDROPONIC_SIMULATION_PROCESSOR);
        ItemStack crop = tag == null ? ItemStack.EMPTY : new HydroponicSimulationProcessorItem.Simulation(tag).getCrop();
        boolean showCrop = context == ItemDisplayContext.GUI && Minecraft.getInstance().hasShiftDown();
        if (crop.isEmpty() || !showCrop) base.update(output, stack, resolver, context, level, owner, seed);
        if (!crop.isEmpty() && crop.getItem() != stack.getItem()) {
            if (showCrop) {
                resolver.appendItemLayers(output, crop, context, level, owner, seed);
            } else {
                var preview = new ItemStackRenderState();
                resolver.updateForTopItem(preview, crop, context, level, owner, seed);
                output.appendModelIdentityElement(crop);
                output.newLayer().setupSpecialModel(new CropPreview(), preview);
            }
        }
        output.setAnimated();
    }

    private static class CropPreview implements net.minecraft.client.renderer.special.SpecialModelRenderer<ItemStackRenderState> {
        @Override
        public void submit(ItemStackRenderState state, com.mojang.blaze3d.vertex.PoseStack pose,
                           net.minecraft.client.renderer.SubmitNodeCollector collector, int light, int overlay, boolean foil, int outlineColor) {
            if (state == null) return;
            pose.pushPose();
            pose.translate(0.65, 0.3, 0.8);
            pose.scale(0.5F, 0.5F, 0.5F);
            state.submit(pose, collector, light, overlay, outlineColor);
            pose.popPose();
        }

        @Override
        public void getExtents(java.util.function.Consumer<org.joml.Vector3fc> output) {
        }

        @Override
        public ItemStackRenderState extractArgument(ItemStack stack) {
            return null;
        }
    }

    public record Unbaked(ItemModel.Unbaked base) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC = ItemModels.CODEC.fieldOf("base").xmap(Unbaked::new, Unbaked::base);

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transform) {
            return new HydroponicSimProcessorISTER(base.bake(context, transform));
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            base.resolveDependencies(resolver);
        }
    }
}
