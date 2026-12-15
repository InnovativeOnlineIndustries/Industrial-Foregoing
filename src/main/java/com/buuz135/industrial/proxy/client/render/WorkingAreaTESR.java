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

import com.buuz135.industrial.block.tile.IndustrialAreaWorkingTile;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class WorkingAreaTESR implements BlockEntityRenderer<IndustrialAreaWorkingTile, WorkingAreaTESR.State> {

    private static final GizmoStyle BOUNDARY = GizmoStyle.strokeAndFill(0xA03BCEE8, 1.5F, 0x1412BBD4);
    private static final int GRID_COLOR = 0x744FD5E8;
    private static final int CORNER_COLOR = 0xF4BDF7FF;
    private static final int SCAN_PERIOD = 100;
    private static final double BOUNDS_OFFSET = 0.002;

    public WorkingAreaTESR(BlockEntityRendererProvider.Context context) {

    }

    @Override
    public State createRenderState() {
        return new State();
    }

    private static void drawGrid(AABB area, AABB bounds) {
        int spacing = Math.max(1, Mth.ceil(Math.max(area.getXsize(), area.getZsize()) / 24));
        double y = bounds.maxY;
        for (int x = Mth.floor(area.minX) + spacing; x < area.maxX; x += spacing) {
            Gizmos.line(new Vec3(x, y, bounds.minZ), new Vec3(x, y, bounds.maxZ), GRID_COLOR, 1F);
        }
        for (int z = Mth.floor(area.minZ) + spacing; z < area.maxZ; z += spacing) {
            Gizmos.line(new Vec3(bounds.minX, y, z), new Vec3(bounds.maxX, y, z), GRID_COLOR, 1F);
        }
    }

    private static void drawCornerBrackets(AABB bounds, double height, double vertical) {
        double x = Math.min(0.38, bounds.getXsize() * 0.25);
        double z = Math.min(0.38, bounds.getZsize() * 0.25);
        drawCorner(new Vec3(bounds.minX, height, bounds.minZ), x, vertical, z);
        drawCorner(new Vec3(bounds.minX, height, bounds.maxZ), x, vertical, -z);
        drawCorner(new Vec3(bounds.maxX, height, bounds.minZ), -x, vertical, z);
        drawCorner(new Vec3(bounds.maxX, height, bounds.maxZ), -x, vertical, -z);
    }

    private static void drawCorner(Vec3 corner, double x, double y, double z) {
        Gizmos.line(corner, corner.add(x, 0, 0), CORNER_COLOR, 2.75F);
        Gizmos.line(corner, corner.add(0, y, 0), CORNER_COLOR, 2.75F);
        Gizmos.line(corner, corner.add(0, 0, z), CORNER_COLOR, 2.75F);
    }

    private static void drawScan(AABB bounds, float phase) {
        float visibility = Mth.sin(phase * Mth.PI);
        GizmoStyle style = GizmoStyle.strokeAndFill(ARGB.multiplyAlpha(0xB46BFCFF, visibility), 1.5F,
                ARGB.multiplyAlpha(0x342EF2EC, visibility));
        if (bounds.getXsize() >= bounds.getZsize()) {
            double x = Mth.lerp(phase, bounds.minX, bounds.maxX);
            Gizmos.rect(new Vec3(x, bounds.minY, bounds.minZ), new Vec3(x, bounds.maxY, bounds.maxZ), Direction.EAST, style);
        } else {
            double z = Mth.lerp(phase, bounds.minZ, bounds.maxZ);
            Gizmos.rect(new Vec3(bounds.minX, bounds.minY, z), new Vec3(bounds.maxX, bounds.maxY, z), Direction.SOUTH, style);
        }
    }

    @Override
    public void extractRenderState(IndustrialAreaWorkingTile tile, State state, float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partialTick, cameraPosition, breakProgress);
        if (tile.isShowingArea()) {
            var area = tile.getWorkingArea();
            state.area = area.isEmpty() ? null : area.bounds();
            long tick = tile.getLevel().getGameTime();
            int offset = Math.floorMod(state.blockPos.asLong(), SCAN_PERIOD);
            state.scanPhase = (Math.floorMod(tick + offset, SCAN_PERIOD) + partialTick) / SCAN_PERIOD;
        } else {
            state.area = null;
        }
    }

    @Override
    public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.area == null) return;
        AABB area = state.area;
        AABB bounds = area.inflate(BOUNDS_OFFSET);
        Gizmos.cuboid(bounds, BOUNDARY);
        drawGrid(area, bounds);
        double bracketHeight = Math.min(0.3, bounds.getYsize() * 0.3);
        drawCornerBrackets(bounds, bounds.maxY, -bracketHeight);
        drawCornerBrackets(bounds, area.minY + BOUNDS_OFFSET, bracketHeight);
        drawScan(bounds, state.scanPhase);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(IndustrialAreaWorkingTile blockEntity) {
        if (blockEntity.isShowingArea()) {
            var area = blockEntity.getWorkingArea();
            if (!area.isEmpty()) return area.bounds().inflate(BOUNDS_OFFSET);
        }
        return BlockEntityRenderer.super.getRenderBoundingBox(blockEntity);
    }

    public static class State extends BlockEntityRenderState {
        private AABB area;
        private float scanPhase;
    }
}
