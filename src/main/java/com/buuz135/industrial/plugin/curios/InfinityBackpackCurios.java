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

package com.buuz135.industrial.plugin.curios;

import com.buuz135.industrial.module.ModuleTool;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public class InfinityBackpackCurios implements ICurioItem {

    @Override
    public boolean canEquip(SlotContext context, ItemStack stack) {
        return context.identifier().equals("back");
    }

    @Override
    public void curioTick(SlotContext context, ItemStack stack) {
        var entity = context.entity();
        if (entity.level() instanceof ServerLevel level) {
            ModuleTool.INFINITY_BACKPACK.get().inventoryTick(stack, level, entity, null);
        }
    }

    public static final class Renderer implements ICurioRenderer {
        public static void register() {
            top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(ModuleTool.INFINITY_BACKPACK.get(), Renderer::new);
        }

        @Override
        public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(
                ItemStack stack, SlotContext context, PoseStack pose, SubmitNodeCollector collector, int light,
                S state, RenderLayerParent<S, M> parent, EntityRendererProvider.Context rendererContext, float yaw, float pitch) {
            var entity = context.entity();
            var item = new ItemStackRenderState();
            Minecraft.getInstance().getItemModelResolver().updateForLiving(item, stack, ItemDisplayContext.FIXED, entity);
            pose.pushPose();
            if (entity.isCrouching()) {
                pose.translate(0, 0.2, 0);
                pose.mulPose(Axis.XP.rotationDegrees((float) (90F / Math.PI)));
            }
            pose.mulPose(Axis.XP.rotationDegrees(180));
            pose.translate(0, -0.4, -0.2);
            pose.scale(0.65F, 0.65F, 0.65F);
            item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
            pose.popPose();
        }
    }
}
