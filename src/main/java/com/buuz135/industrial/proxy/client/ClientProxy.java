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

package com.buuz135.industrial.proxy.client;

import com.buuz135.industrial.IndustrialForegoing;
import com.buuz135.industrial.api.conveyor.ConveyorUpgradeFactory;
import com.buuz135.industrial.api.transporter.TransporterTypeFactory;
import com.buuz135.industrial.block.generator.tile.MycelialReactorTile;
import com.buuz135.industrial.block.tile.IndustrialAreaWorkingTile;
import com.buuz135.industrial.block.transportstorage.ConveyorBlock;
import com.buuz135.industrial.block.transportstorage.tile.ConveyorTile;
import com.buuz135.industrial.block.transportstorage.tile.TransporterTile;
import com.buuz135.industrial.entity.InfinityLauncherProjectileEntity;
import com.buuz135.industrial.entity.InfinityNukeEntity;
import com.buuz135.industrial.entity.InfinityTridentEntity;
import com.buuz135.industrial.entity.client.*;
import com.buuz135.industrial.fluid.OreTitaniumFluidType;
import com.buuz135.industrial.gui.conveyor.ContainerConveyor;
import com.buuz135.industrial.gui.conveyor.GuiConveyor;
import com.buuz135.industrial.gui.transporter.ContainerTransporter;
import com.buuz135.industrial.gui.transporter.GuiTransporter;
import com.buuz135.industrial.item.MobImprisonmentToolItem;
import com.buuz135.industrial.item.infinity.InfinityTier;
import com.buuz135.industrial.item.infinity.ItemInfinity;
import com.buuz135.industrial.module.*;
import com.buuz135.industrial.plugin.RecipeViewerHelper;
import com.buuz135.industrial.proxy.CommonProxy;
import com.buuz135.industrial.proxy.client.event.IFClientEvents;
import com.buuz135.industrial.proxy.client.model.ConveyorBlockModel;
import com.buuz135.industrial.proxy.client.model.TransporterBlockModel;
import com.buuz135.industrial.proxy.client.particle.ParticleVex;
import com.buuz135.industrial.proxy.client.render.*;
import com.buuz135.industrial.proxy.client.render.item.HydroponicSimProcessorISTER;
import com.buuz135.industrial.proxy.network.BackpackOpenMessage;
import com.buuz135.industrial.utils.ItemStackUtils;
import com.buuz135.industrial.utils.Reference;
import com.buuz135.industrial.utils.data.IndustrialBlockstateProvider;
import com.hrznstudio.titanium.event.handler.EventManager;
import com.hrznstudio.titanium.fluid.ClientFluidTypeExtensions;
import com.hrznstudio.titanium.module.BlockWithTile;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.*;

@EventBusSubscriber(Dist.CLIENT)
public class ClientProxy extends CommonProxy {

    public static final Identifier CAT_EARS_MODEL_ID = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "block/catears");
    public static final StandaloneModelKey<BlockStateModel> CAT_EARS_MODEL = new StandaloneModelKey<>(CAT_EARS_MODEL_ID::toString);
    public static final Map<Identifier, StandaloneModelKey<BlockStateModelPart>> CONVEYOR_UPGRADES_CACHE = new HashMap<>();
    public static final Map<Identifier, StandaloneModelKey<BlockStateModelPart>> TRANSPORTER_CACHE = new HashMap<>();
    public static final ContextKey<UUID> PLAYER_ID = new ContextKey<>(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "player_id"));
    public static Identifier GUI = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "textures/gui/machines.png");

    public static KeyMapping OPEN_BACKPACK;

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> new ClientProxy().run());
    }

    @SubscribeEvent
    public static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register((MenuType<? extends ContainerTransporter>) ContainerTransporter.TYPE.get(), GuiTransporter::new);
        event.register((MenuType<? extends ContainerConveyor>) ContainerConveyor.TYPE.get(), GuiConveyor::new);
    }

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        OPEN_BACKPACK = new KeyMapping("key.industrialforegoing.backpack.desc", -1,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "category")));
        event.register(OPEN_BACKPACK);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (OPEN_BACKPACK != null && OPEN_BACKPACK.consumeClick()) {
            IndustrialForegoing.NETWORK.sendToServer(new BackpackOpenMessage(Minecraft.getInstance().hasControlDown()));
        }
    }

    @SubscribeEvent
    public static void addDatagenModels(GatherDataEvent.Client event) {
        event.createProvider(output -> new IndustrialBlockstateProvider(output, Lazy.of(IndustrialForegoing::getDatagenBlocks)));
    }

    @SubscribeEvent
    public static void registerStandaloneModels(ModelEvent.RegisterStandalone event) {
        event.register(CAT_EARS_MODEL, SimpleUnbakedStandaloneModel.blockStateModel(CAT_EARS_MODEL_ID));
        CONVEYOR_UPGRADES_CACHE.clear();
        TRANSPORTER_CACHE.clear();
        for (var factory : TransporterTypeFactory.FACTORIES) {
            for (var side : factory.getValidFacings()) {
                for (var action : TransporterTypeFactory.TransporterAction.values()) {
                    registerTransportModel(event, TRANSPORTER_CACHE, factory.getModel(side, action));
                }
            }
        }
        for (var factory : ConveyorUpgradeFactory.FACTORIES) {
            for (var side : factory.getValidFacings()) {
                for (var facing : ConveyorBlock.FACING.getPossibleValues()) {
                    registerTransportModel(event, CONVEYOR_UPGRADES_CACHE, factory.getModel(side, facing));
                }
            }
        }
    }

    private static void registerTransportModel(ModelEvent.RegisterStandalone event,
                                               Map<Identifier, StandaloneModelKey<BlockStateModelPart>> models, Identifier id) {
        var key = new StandaloneModelKey<BlockStateModelPart>(id::toString);
        if (models.putIfAbsent(id, key) == null) {
            event.register(key, SimpleUnbakedStandaloneModel.simpleModelWrapper(id));
        }
    }

    @SubscribeEvent
    public static void modifyBakingResult(ModelEvent.ModifyBakingResult event) {
        event.getBakingResult().blockStateModels().replaceAll((state, model) -> {
            if (state.is(ModuleTransportStorage.CONVEYOR.getBlock())) return new ConveyorBlockModel(model);
            if (state.is(ModuleTransportStorage.TRANSPORTER.getBlock())) return new TransporterBlockModel(model);
            return model;
        });
    }

    @SubscribeEvent
    public static void registerRenderStates(RegisterRenderStateModifiersEvent event) {
        event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                state.setRenderData(PLAYER_ID, avatar.getUUID());
            }
        });
    }

    @SubscribeEvent
    public static void registerRenderPipelines(RegisterRenderPipelinesEvent event) {
        MycelialReactorTESR.registerRenderPipelines(event);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        registerAreaRender(event, ModuleCore.FLUID_EXTRACTOR);
        registerAreaRender(event, ModuleAgricultureHusbandry.PLANT_GATHERER);
        registerAreaRender(event, ModuleAgricultureHusbandry.PLANT_SOWER);
        registerAreaRender(event, ModuleAgricultureHusbandry.SEWER);
        registerAreaRender(event, ModuleAgricultureHusbandry.PLANT_FERTILIZER);
        registerAreaRender(event, ModuleAgricultureHusbandry.SLAUGHTER_FACTORY);
        registerAreaRender(event, ModuleAgricultureHusbandry.ANIMAL_RANCHER);
        registerAreaRender(event, ModuleAgricultureHusbandry.ANIMAL_FEEDER);
        registerAreaRender(event, ModuleAgricultureHusbandry.ANIMAL_BABY_SEPARATOR);
        registerAreaRender(event, ModuleAgricultureHusbandry.MOB_CRUSHER);
        registerAreaRender(event, ModuleAgricultureHusbandry.WITHER_BUILDER);
        registerAreaRender(event, ModuleMisc.STASIS_CHAMBER);
        registerAreaRender(event, ModuleResourceProduction.BLOCK_BREAKER);
        registerAreaRender(event, ModuleResourceProduction.BLOCK_PLACER);
        registerAreaRender(event, ModuleResourceProduction.FLUID_COLLECTOR);
        registerAreaRender(event, ModuleResourceProduction.FLUID_PLACER);
        registerAreaRender(event, ModuleResourceProduction.LASER_DRILL);
        registerAreaRender(event, ModuleResourceProduction.MARINE_FISHER);
        registerAreaRender(event, ModuleAgricultureHusbandry.MOB_DUPLICATOR);
        registerAreaRender(event, ModuleMisc.MOB_DETECTOR);

        event.registerBlockEntityRenderer((BlockEntityType<? extends MycelialReactorTile>) ModuleGenerator.MYCELIAL_REACTOR.type().get(), MycelialReactorTESR::new);

        event.registerEntityRenderer((EntityType<? extends InfinityTridentEntity>) ModuleTool.TRIDENT_ENTITY_TYPE.value(), InfinityTridentRenderer::new);
        event.registerEntityRenderer((EntityType<? extends InfinityNukeEntity>) ModuleTool.INFINITY_NUKE_ENTITY_TYPE.value(), InfinityNukeRenderer::new);
        event.registerEntityRenderer((EntityType<? extends InfinityLauncherProjectileEntity>) ModuleTool.INFINITY_LAUNCHER_PROJECTILE_ENTITY_TYPE.value(), InfinityLauncherProjectileRenderer::new);

        event.registerBlockEntityRenderer(((BlockEntityType<? extends TransporterTile>) ModuleTransportStorage.TRANSPORTER.type().get()), TransporterTESR::new);

        event.registerBlockEntityRenderer(((BlockEntityType<? extends ConveyorTile>) ModuleTransportStorage.CONVEYOR.type().get()), FluidConveyorTESR::new);
    }

    private static void registerAreaRender(EntityRenderersEvent.RegisterRenderers event, BlockWithTile pair) {
        event.registerBlockEntityRenderer((BlockEntityType<? extends IndustrialAreaWorkingTile>) pair.type().get(), WorkingAreaTESR::new);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerModelType skin : event.getSkins()) {
            var playerRenderer = event.getPlayerRenderer(skin);
            if (playerRenderer != null) {
                playerRenderer.addLayer(new ContributorsCatEarsRender(playerRenderer));
                playerRenderer.addLayer(new InfinityLauncherProjectileArmorLayer(playerRenderer,
                        new InfinityLauncherProjectileModel(Minecraft.getInstance().getEntityModels().bakeLayer(InfinityLauncherProjectileRenderer.PROJECTILE_LAYER))));
            }
        }
    }

    public static IClientFluidTypeExtensions createFluidRenderProperties(String name) {
        String texture = "block/fluids/" + name;
        return new ClientFluidTypeExtensions(
                Identifier.fromNamespaceAndPath(Reference.MOD_ID, texture + "_still"),
                Identifier.fromNamespaceAndPath(Reference.MOD_ID, texture + "_flow"));
    }

    @SubscribeEvent
    public static void registerFluidModels(RegisterFluidModelsEvent event) {
        for (var fluid : List.of(ModuleCore.RAW_ORE_MEAT, ModuleCore.FERMENTED_ORE_MEAT)) {
            event.register(new FluidModel.Unbaked(new Material(fluid.getStillTexture()), new Material(fluid.getFlowingTexture()),
                    null, new OreTitaniumFluidType.Client()), fluid.getSourceFluid(), fluid.getFlowingFluid());
        }
    }

    @SubscribeEvent
    public static void registerParticleGroups(RegisterParticleGroupsEvent event) {
        event.register(ParticleVex.RENDER, ParticleVex.Group::new);
    }

    @SubscribeEvent
    public static void layerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(InfinityTridentRenderer.TRIDENT_LAYER, InfinityTridentModel::createBodyLayer);
        event.registerLayerDefinition(InfinityNukeRenderer.NUKE_LAYER, InfinityNukeModel::createBodyLayer);
        event.registerLayerDefinition(InfinityNukeRenderer.NUKE_ARMED_LAYER, () -> InfinityNukeModelArmed.createBodyLayer(new CubeDeformation(0f)));
        event.registerLayerDefinition(InfinityNukeRenderer.NUKE_ARMED_BIG_LAYER, () -> InfinityNukeModelArmed.createBodyLayer(new CubeDeformation(0.2f)));
        event.registerLayerDefinition(InfinityLauncherProjectileRenderer.PROJECTILE_LAYER, InfinityLauncherProjectileModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerItemModels(RegisterItemModelsEvent event) {
        event.register(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "hydroponic_processor"), HydroponicSimProcessorISTER.Unbaked.CODEC);
    }

    @SubscribeEvent
    public static void registerBlockTints(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(java.util.List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return -1;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return level.getBlockEntity(pos) instanceof ConveyorTile conveyor ? ARGB.opaque(conveyor.getColor()) : -1;
            }
        }), ModuleTransportStorage.CONVEYOR.getBlock());
    }

    @SubscribeEvent
    public static void registerItemTints(RegisterColorHandlersEvent.ItemTintSources event) {
        event.register(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "infinity_tier"), InfinityTierTint.CODEC);
        event.register(Identifier.fromNamespaceAndPath(Reference.MOD_ID, "imprisoned_mob"), ImprisonedMobTint.CODEC);
    }

    @Override
    public void run() {

        NeoForge.EVENT_BUS.register(new IFClientEvents());
        RecipeViewerHelper.registerRecipeSync();

        //((IReloadableResourceManager) Minecraft.getInstance().getResourceManager()).addReloadListener(resourceManager -> FluidUtils.colorCache.clear());

        EventManager.forge(ItemTooltipEvent.class).filter(event -> BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).getNamespace().equals(Reference.MOD_ID)).process(event -> {
            if (Calendar.getInstance().get(Calendar.DAY_OF_MONTH) == 1 && Calendar.getInstance().get(Calendar.MONTH) == Calendar.APRIL) {
                event.getToolTip().add(Component.literal(Component.translatable("text.industrialforegoing.proxy.client.alt_f4").getString()).withStyle(ChatFormatting.DARK_AQUA));
            }
        }).subscribe();

    }

    private record InfinityTierTint() implements ItemTintSource {
        private static final MapCodec<InfinityTierTint> CODEC = MapCodec.unit(new InfinityTierTint());

        @Override
        public int calculate(ItemStack stack, ClientLevel level, LivingEntity owner) {
            return ARGB.opaque(InfinityTier.getTierBraquet(ItemInfinity.getPowerFromStack(stack)).getLeft().getTextureColor());
        }

        @Override
        public MapCodec<? extends ItemTintSource> type() {
            return CODEC;
        }
    }

    private record ImprisonedMobTint(int layer) implements ItemTintSource {
        private static final MapCodec<ImprisonedMobTint> CODEC = RecordCodecBuilder.mapCodec(instance ->
                instance.group(Codec.intRange(1, 3).fieldOf("layer").forGetter(ImprisonedMobTint::layer)).apply(instance, ImprisonedMobTint::new));

        @Override
        public int calculate(ItemStack stack, ClientLevel level, LivingEntity owner) {
            if (!(stack.getItem() instanceof MobImprisonmentToolItem tool) || !tool.containsEntity(stack))
                return 0xFF636363;
            var id = Identifier.tryParse(tool.getID(stack));
            var entity = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getValue(id);
            if (entity == null) return 0xFF636363;
            if (layer == 3) return tool.isBlacklisted(entity) ? 0xFFDB201A : 0xFF636363;
            var egg = SpawnEggItem.byId(entity);
            if (egg.isEmpty()) return 0xFF636363;
            int color = ItemStackUtils.getColor(egg.get().value().getDefaultInstance());
            return layer == 1 ? color : ARGB.scaleRGB(color, 0.6F);
        }

        @Override
        public MapCodec<? extends ItemTintSource> type() {
            return CODEC;
        }
    }

}
