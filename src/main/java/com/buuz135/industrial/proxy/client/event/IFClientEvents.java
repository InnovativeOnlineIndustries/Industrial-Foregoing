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

package com.buuz135.industrial.proxy.client.event;

import com.buuz135.industrial.block.tile.IndustrialMachineTile;
import com.buuz135.industrial.item.infinity.ItemInfinity;
import com.buuz135.industrial.item.infinity.item.ItemInfinityDrill;
import com.hrznstudio.titanium.client.screen.addon.LockableOverlayAddon;
import com.hrznstudio.titanium.client.screen.container.BasicAddonScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.Comparator;

public class IFClientEvents {

    @SubscribeEvent
    public void onMachineScreenInit(ScreenEvent.Init.Post event) {
        var player = Minecraft.getInstance().player;
        if (player != null && event.getScreen() instanceof BasicAddonScreen screen
                && screen.getMenu().getLocatorInstance().locale(player).filter(IndustrialMachineTile.class::isInstance).isPresent()) {
            screen.getAddons().sort(Comparator.comparing(addon -> addon instanceof LockableOverlayAddon));
        }
    }

    @SubscribeEvent
    public void blockOverlayEvent(ExtractBlockOutlineRenderStateEvent event) {
        var player = Minecraft.getInstance().player;
        if (player == null || !(player.getMainHandItem().getItem() instanceof ItemInfinityDrill drill)) return;

        var hit = event.getHitResult();
        var tier = ItemInfinity.getSelectedTier(player.getMainHandItem());
        var area = drill.getArea(hit.getBlockPos(), hit.getDirection(), tier, false);
        var level = event.getLevel();
        var outlines = new ArrayList<Outline>();
        for (var pos : BlockPos.betweenClosed(area.getLeft(), area.getRight())) {
            var state = level.getBlockState(pos);
            if (state.isAir() || state.getBlock() instanceof LiquidBlock || state.getDestroySpeed(level, pos) < 0)
                continue;
            var shape = state.getShape(level, pos);
            if (!shape.isEmpty()) outlines.add(new Outline(pos.immutable(), shape));
        }

        var camera = event.getCamera().position();
        var outline = event.getLevelRenderState().blockOutlineRenderState;
        int color = outline != null && outline.highContrast() ? 0xFF580061 : ARGB.black(89);
        float width = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
        event.addCustomRenderer((state, buffer, poses, translucent, levelState) -> {
            var lines = buffer.getBuffer(RenderTypes.lines());
            for (var entry : outlines) {
                var pos = entry.pos();
                ShapeRenderer.renderShape(poses, lines, entry.shape(), pos.getX() - camera.x, pos.getY() - camera.y,
                        pos.getZ() - camera.z, color, width);
            }
            return true;
        });
    }

    private record Outline(BlockPos pos, VoxelShape shape) {
    }
}
