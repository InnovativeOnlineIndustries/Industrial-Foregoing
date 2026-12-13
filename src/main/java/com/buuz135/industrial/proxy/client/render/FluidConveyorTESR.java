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

package com.buuz135.industrial.proxy.client.render;

import com.buuz135.industrial.block.transportstorage.tile.ConveyorTile;
import com.buuz135.industrial.utils.FluidUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;

public class FluidConveyorTESR implements BlockEntityRenderer<ConveyorTile, FluidConveyorTESR.State> {

    public FluidConveyorTESR(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ConveyorTile tile, State state, float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTick, cameraPosition, breakProgress);
        state.fluid = FluidUtil.getStack(tile.getTank(), 0);
        state.facing = tile.getFacing();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.fluid.isEmpty()) return;
        var model = FluidUtils.getFluidModel(state.fluid.getFluid());
        var sprite = model.flowingMaterial().sprite();
        int color = model.fluidTintSource() == null ? -1 : ARGB.opaque(model.fluidTintSource().colorAsStack(state.fluid));
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-state.facing.toYRot()));
        pose.translate(-0.5, 0, -0.5);
        int light = state.lightCoords;
        collector.submitCustomGeometry(pose, RenderTypes.text(TextureAtlas.LOCATION_BLOCKS), (transform, buffer) -> {
            float y = 3 / 32F;
            float left = 1 / 16F;
            float right = 15 / 16F;
            buffer.addVertex(transform, left, y, 0).setColor(color).setUv(sprite.getU0(), sprite.getV0()).setLight(light);
            buffer.addVertex(transform, left, y, 1).setColor(color).setUv(sprite.getU0(), sprite.getV1()).setLight(light);
            buffer.addVertex(transform, right, y, 1).setColor(color).setUv(sprite.getU1(), sprite.getV1()).setLight(light);
            buffer.addVertex(transform, right, y, 0).setColor(color).setUv(sprite.getU1(), sprite.getV0()).setLight(light);
        });
        pose.popPose();
    }

    public static class State extends BlockEntityRenderState {
        private FluidStack fluid = FluidStack.EMPTY;
        private Direction facing = Direction.SOUTH;
    }
}
