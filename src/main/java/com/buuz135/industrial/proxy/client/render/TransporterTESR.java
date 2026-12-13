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

import com.buuz135.industrial.api.transporter.TransporterTypeFactory;
import com.buuz135.industrial.block.transportstorage.tile.TransporterTile;
import com.buuz135.industrial.block.transportstorage.transporter.TransporterFluidType;
import com.buuz135.industrial.block.transportstorage.transporter.TransporterItemType;
import com.buuz135.industrial.utils.FluidUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class TransporterTESR implements BlockEntityRenderer<TransporterTile, TransporterTESR.State> {

    public static Identifier TEXTURE = Identifier.fromNamespaceAndPath("industrialforegoing", "textures/block/transporters/particle.png");

    private static final RenderType TYPE = RenderTypes.text(TEXTURE);

    public TransporterTESR(BlockEntityRendererProvider.Context context) {
    }

    public static Vector3f getPath(Direction from, Direction to, double step, float partialTicks) {
        float totalSteps = 5f;
        if (from.getOpposite() == to) {
            totalSteps = 7f;
            Vec3 vector3d = new Vec3(to.step().x() / totalSteps * step, to.step().y() / totalSteps * step, to.step().z() / totalSteps * step);
            if (from.getAxis() == Direction.Axis.X) {
                vector3d = vector3d.add(0, 0.5, 0.5);
                if (from.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                    vector3d = vector3d.add(1, 0, 0);
                }
            }
            if (from.getAxis() == Direction.Axis.Z) {
                vector3d = vector3d.add(0.5, 0.5, 0);
                if (from.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                    vector3d = vector3d.add(0, 0, 1);
                }
            }
            if (from.getAxis() == Direction.Axis.Y) {
                vector3d = vector3d.add(0.5, 0, 0.5);
                if (from.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                    vector3d = vector3d.add(0, 1, 0);
                }
            }
            float divideSecond = -0.22f;
            vector3d = vector3d.add(from.step().x() * divideSecond, from.step().y() * divideSecond, from.step().z() * divideSecond);
            return new Vector3f((float) vector3d.x, (float) vector3d.y, (float) vector3d.z);
        }
        Vector3f vsrc = from.step();
        Vector3f vdst = to.step();
        Vector3f a = new Vector3f(vsrc);
        a.mul(5 / 16f);
        Vector3f b = new Vector3f(vdst);
        b.mul(6 / 16f);
        Vector3f c = new Vector3f(vsrc);
        c.mul(3 / 16f);
        float sind = -Mth.sin((float) ((step / totalSteps) * Math.PI / 2f));
        float cosd = -Mth.cos((float) ((step / totalSteps) * Math.PI / 2f));
        a.mul(sind);
        b.mul(cosd);
        a.add(b);
        a.add(c);
        float divide = 2.5f;
        a.add(vdst.x() / divide, vdst.y() / divide, vdst.z() / divide);
        a.add(0.5f, 0.5f, 0.5f);
        float divideSecond = 0.15f;
        a.add(vsrc.x() * divideSecond, vsrc.y() * divideSecond, vsrc.z() * divideSecond);
        return a;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(TransporterTile tile, State state, float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTick, cameraPosition, breakProgress);
        state.transfers.clear();
        var transporters = tile.getTransporterTypeMap();
        for (var entry : transporters.entrySet()) {
            var from = entry.getKey();
            var source = entry.getValue();
            if (source.getAction() != TransporterTypeFactory.TransporterAction.EXTRACT) continue;
            for (var destination : transporters.entrySet()) {
                var to = destination.getKey();
                var target = destination.getValue();
                if (from == to || target.getAction() != TransporterTypeFactory.TransporterAction.INSERT
                        || target.getFactory() != source.getFactory()) continue;
                for (int step = 0; step < TransporterItemType.QUEUE_SIZE; step++) {
                    var position = getPath(from, to, step - 1 + partialTick, partialTick);
                    int color = ARGB.linearLerp(step / (float) TransporterItemType.QUEUE_SIZE, 0xFF00FFFF, 0xFF6800FF);
                    if (target instanceof TransporterItemType items) {
                        var stack = items.getTransferredItem(from, step);
                        if (stack.isEmpty()) {
                            state.transfers.add(new Transfer(position, null, color, 0.02F));
                        } else {
                            var item = new ItemStackRenderState();
                            Minecraft.getInstance().getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.NONE, tile.getLevel(), null, 0);
                            state.transfers.add(new Transfer(position, item, -1, 0.1F));
                        }
                    } else if (target instanceof TransporterFluidType fluids) {
                        var fluid = fluids.getTransferredFluid(from, step);
                        state.transfers.add(new Transfer(position, null, fluid.isEmpty() ? color : FluidUtils.getFluidColor(fluid),
                                fluid.isEmpty() ? 0.02F : 0.065F));
                    }
                }
            }
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (var transfer : state.transfers) {
            pose.pushPose();
            pose.translate(transfer.position.x, transfer.position.y, transfer.position.z);
            pose.scale(transfer.scale, transfer.scale, transfer.scale);
            if (transfer.item != null) {
                transfer.item.submit(pose, collector, 0xF000F0, OverlayTexture.NO_OVERLAY, 0);
            } else {
                pose.mulPose(camera.orientation);
                int color = ARGB.opaque(transfer.color);
                collector.submitCustomGeometry(pose, TYPE, (transform, buffer) -> {
                    buffer.addVertex(transform, -0.5F, -0.5F, 0).setColor(color).setUv(0, 1).setLight(0xF000F0);
                    buffer.addVertex(transform, 0.5F, -0.5F, 0).setColor(color).setUv(1, 1).setLight(0xF000F0);
                    buffer.addVertex(transform, 0.5F, 0.5F, 0).setColor(color).setUv(1, 0).setLight(0xF000F0);
                    buffer.addVertex(transform, -0.5F, 0.5F, 0).setColor(color).setUv(0, 0).setLight(0xF000F0);
                });
            }
            pose.popPose();
        }
    }

    public static class State extends BlockEntityRenderState {
        private final List<Transfer> transfers = new ArrayList<>();
    }

    private record Transfer(Vector3f position, ItemStackRenderState item, int color, float scale) {
    }
}
