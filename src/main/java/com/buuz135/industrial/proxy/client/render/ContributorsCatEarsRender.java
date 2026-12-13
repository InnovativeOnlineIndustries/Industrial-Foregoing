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

import com.buuz135.industrial.proxy.client.ClientProxy;
import com.buuz135.industrial.utils.Reference;
import com.hrznstudio.titanium.reward.storage.ClientRewardStorage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;

import java.util.Calendar;

public class ContributorsCatEarsRender extends RenderLayer<AvatarRenderState, PlayerModel> {

    private static final Identifier REWARD = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "cat_ears");

    public ContributorsCatEarsRender(AvatarRenderer<?> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yaw, float pitch) {
        var playerId = state.getRenderData(ClientProxy.PLAYER_ID);
        if (playerId == null) return;
        var reward = ClientRewardStorage.REWARD_STORAGE.getRewards().get(playerId);
        if (reward == null) return;
        String variant = reward.getEnabled().get(REWARD);
        if (variant == null) return;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        pose.translate(0, state.headEquipment.isEmpty() ? -0.015F : -0.035F, 0);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        pose.mulPose(Axis.XP.rotationDegrees(180));
        var manager = Minecraft.getInstance().getModelManager();
        int month = Calendar.getInstance().get(Calendar.MONTH);
        boolean spooky = variant.equalsIgnoreCase("spooky") || variant.equalsIgnoreCase("normal") && month == Calendar.OCTOBER;
        boolean snowy = variant.equalsIgnoreCase("snowy") || variant.equalsIgnoreCase("normal") && month == Calendar.DECEMBER;
        if (spooky || snowy) {
            var block = snowy ? Blocks.CAKE : state.ageInTicks % 200 < 100 ? Blocks.CARVED_PUMPKIN : Blocks.JACK_O_LANTERN;
            var model = manager.getBlockStateModelSet().get(block.defaultBlockState());
            pose.mulPose(Axis.YN.rotationDegrees(90));
            pose.translate(0.08F, 0.485F, -0.1F);
            pose.scale(0.125F, 0.125F, 0.125F);
            submitModel(model, pose, collector, light);
            pose.translate(-2.24F, 0, 0);
            submitModel(model, pose, collector, light);
        } else {
            var model = manager.getStandaloneModel(ClientProxy.CAT_EARS_MODEL);
            if (model != null) submitModel(model, pose, collector, light);
        }
        pose.popPose();
    }

    private void submitModel(BlockStateModel model, PoseStack pose, SubmitNodeCollector collector, int light) {
        var parts = new java.util.ArrayList<net.minecraft.client.renderer.block.dispatch.BlockStateModelPart>();
        model.collectParts(RandomSource.create(0), parts);
        collector.submitBlockModel(pose, RenderTypes.itemCutout(TextureAtlas.LOCATION_BLOCKS), parts, new int[0], light, OverlayTexture.NO_OVERLAY, 0);
    }
}
