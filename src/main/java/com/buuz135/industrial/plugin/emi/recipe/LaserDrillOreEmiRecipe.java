package com.buuz135.industrial.plugin.emi.recipe;

import com.buuz135.industrial.plugin.emi.IFEmiPlugin;
import com.buuz135.industrial.recipe.LaserDrillOreRecipe;
import com.buuz135.industrial.recipe.data.EntityIngredient;
import com.buuz135.industrial.utils.CraftingUtils;
import com.hrznstudio.titanium.client.screen.addon.SlotsScreenAddon;
import com.hrznstudio.titanium.client.screen.asset.DefaultAssetProvider;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;
import org.apache.commons.lang3.text.WordUtils;
import org.apache.commons.lang3.tuple.Pair;

import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class LaserDrillOreEmiRecipe extends CustomEmiRecipe {

    private final RecipeHolder<LaserDrillOreRecipe> recipe;

    public LaserDrillOreEmiRecipe(RecipeHolder<LaserDrillOreRecipe> recipe) {
        super(recipe.id().identifier(), IFEmiPlugin.LASER_DRILL_ORE_EMI_CATEGORY,
                List.of(),
                Arrays.stream(CraftingUtils.ingredientStacks(recipe.value().output)).map(EmiStack::of).toList());
        this.recipe = recipe;
    }

    @Override
    public int getDisplayWidth() {
        return 82 + 70;
    }

    @Override
    public int getDisplayHeight() {
        return 35 + 60;
    }

    @Override
    public List<EmiIngredient> getCatalysts() {
        return List.of(EmiIngredient.of(this.recipe.value().catalyst));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {

        widgets.addSlot(this.getCatalysts().get(0), 36, 5).drawBack(false);

        widgets.addSlot(this.getOutputs().get(0), 60 + 36, 5).drawBack(false).recipeContext(this);

        widgets.addDrawable(0, 0, 0, 0, (draw, mouseX, mouseY, delta) -> {
            int recipeWidth = 82 + 35 + 35;
            var toasts = Identifier.fromNamespaceAndPath("minecraft", "toast/tree");
            draw.blitSprite(RenderPipelines.GUI_TEXTURED, toasts, recipeWidth / 10 * 2, 30 + (Minecraft.getInstance().font.lineHeight + 2) * 4, 20, 20);
            draw.blitSprite(RenderPipelines.GUI_TEXTURED, toasts, recipeWidth / 10 * 7, 30 + (Minecraft.getInstance().font.lineHeight + 2) * 4, 20, 20);
            var icons = Identifier.fromNamespaceAndPath("neoforge", "textures/gui/icons.png");
            draw.blit(RenderPipelines.GUI_TEXTURED, icons, recipeWidth / 10 * 7 + 1, 30 + (Minecraft.getInstance().font.lineHeight + 2) * 4 + 3, 0, 16, 16, 16, 256, 256);

            String minY = Component.translatable("text.industrialforegoing.miny").getString() + " " + recipe.value().rarity.get(recipe.value().pointer).depth_min();
            String maxY = Component.translatable("text.industrialforegoing.maxy").getString() + " " + recipe.value().rarity.get(recipe.value().pointer).depth_max();
            String wight = Component.translatable("text.industrialforegoing.weight").getString() + " " + recipe.value().rarity.get(recipe.value().pointer).weight();
            String biomes = Component.translatable("text.industrialforegoing.requirements").getString();

            draw.text(Minecraft.getInstance().font, ChatFormatting.DARK_GRAY + minY, recipeWidth / 10, 30, 0xFFFFFFFF, false);
            draw.text(Minecraft.getInstance().font, ChatFormatting.DARK_GRAY + maxY, recipeWidth / 10 * 6, 30, 0xFFFFFFFF, false);
            draw.text(Minecraft.getInstance().font, ChatFormatting.DARK_GRAY + wight, recipeWidth / 10, 30 + (Minecraft.getInstance().font.lineHeight + 2), 0xFFFFFFFF, false);
            if (recipe.value().entityData.isPresent()) {
                EntityIngredient entityIngredient = recipe.value().entityData.get().getEntity();
                String name = entityIngredient.isTag() ? "#" + entityIngredient.tag().location() : entityIngredient.getType().getDescription().getString();
                String entity = Component.translatable("text.industrialforegoing.jei.recipe.over").getString() + name;
                draw.text(Minecraft.getInstance().font, ChatFormatting.DARK_GRAY + entity, recipeWidth / 10, 30 + (Minecraft.getInstance().font.lineHeight + 2) * 2, 0xFFFFFFFF, false);
            }
            draw.text(Minecraft.getInstance().font, ChatFormatting.DARK_GRAY + "" + ChatFormatting.UNDERLINE + biomes, recipeWidth / 2 - Minecraft.getInstance().font.width(biomes) / 2, 30 + (Minecraft.getInstance().font.lineHeight + 2) * 3, 0xFFFFFFFF, false);

            SlotsScreenAddon.drawAsset(draw, Minecraft.getInstance().screen, DefaultAssetProvider.DEFAULT_PROVIDER, 37, 6, 0, 0, 1, integer -> Pair.of(0, 0), integer -> ItemStack.EMPTY, true, integer -> new Color(DyeColor.YELLOW.getFireworkColor()), integer -> true, 1);
            SlotsScreenAddon.drawAsset(draw, Minecraft.getInstance().screen, DefaultAssetProvider.DEFAULT_PROVIDER, 60 + 37, 6, 0, 0, 1, integer -> Pair.of(0, 0), integer -> ItemStack.EMPTY, true, integer -> new Color(DyeColor.ORANGE.getFireworkColor()), integer -> true, 1);


            List<Component> components = new ArrayList<>();
            getTooltip(components, this.recipe.value(), mouseX, mouseY);
            draw.setComponentTooltipForNextFrame(Minecraft.getInstance().font, components, mouseX, mouseY);
        });

        widgets.addButton(0, 70, 12, 12, 0, 0, () -> recipe.value().pointer > 0, (mouseX, mouseY, button) -> {
            if (recipe.value().pointer > 0) recipe.value().pointer--;
        });
        widgets.addButton(137, 70, 12, 12, 12, 0, () -> recipe.value().pointer < recipe.value().rarity.size() - 1, (mouseX, mouseY, button) -> {
            if (recipe.value().pointer < recipe.value().rarity.size() - 1) recipe.value().pointer++;
        });


    }


    public void getTooltip(List<Component> tooltip, LaserDrillOreRecipe recipe, double mouseX, double mouseY) {
        if (mouseX > 0 && mouseX < 14 && mouseY > 70 && mouseY < 84 && recipe.pointer > 0) { // Inside the back button
            tooltip.add(Component.translatable("text.industrialforegoing.button.jei.prev_rarity"));
        }
        if (mouseX > 137 && mouseX < (137 + 14) && mouseY > 70 && mouseY < 84 && recipe.pointer < recipe.rarity.size() - 1) { //Inside the next button
            tooltip.add(Component.translatable("text.industrialforegoing.button.jei.next_rarity"));
        }
        if (recipe.entityData.isPresent()) {
            EntityIngredient entityIngredient = recipe.entityData.get().getEntity();
            String name = entityIngredient.isTag() ? "#" + entityIngredient.tag().location() : entityIngredient.getType().getDescription().getString();
            String text = Component.translatable("text.industrialforegoing.jei.recipe.over").getString() + name;
            int width = Minecraft.getInstance().font.width(text);
            if (mouseX > 12 && mouseX < 12 + width + 4 && mouseY > 28 + (Minecraft.getInstance().font.lineHeight + 2) * 2 && mouseY < 28 + (Minecraft.getInstance().font.lineHeight + 2) * 3) {
                if (!recipe.entityData.get().getData().isEmpty()) {
                    tooltip.add(Component.translatable("text.industrialforegoing.tooltip.data").withStyle(ChatFormatting.UNDERLINE).withStyle(ChatFormatting.GOLD));
                    tooltip.add(recipe.entityData.get().getDisplay());
                }
            }
        }
        if (mouseX > 13 * 2 && mouseX < 13 * 2 + 20 && mouseY > 30 + (Minecraft.getInstance().font.lineHeight + 2) * 4 && mouseY < 30 + (Minecraft.getInstance().font.lineHeight + 2) * 4 + 20) { //Inside the whitelisted biomes
            tooltip.add(Component.translatable("text.industrialforegoing.tooltip.whitelisted_dimensions").withStyle(ChatFormatting.UNDERLINE).withStyle(ChatFormatting.GOLD));
            if (recipe.rarity.get(recipe.pointer).dimensionRarity().whitelist().isEmpty())
                tooltip.add(Component.literal(Component.translatable("text.industrialforegoing.jei.recipe.any").getString()));
            else {
                for (ResourceKey<DimensionType> registryKey : recipe.rarity.get(recipe.pointer).dimensionRarity().whitelist()) {
                    tooltip.add(Component.literal("- " + WordUtils.capitalize(Arrays.stream(registryKey.identifier().getPath().split("_")).reduce((string, string2) -> string + " " + string2).get())));
                }
            }
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("text.industrialforegoing.tooltip.whitelisted_biomes").withStyle(ChatFormatting.UNDERLINE).withStyle(ChatFormatting.GOLD));
            if (recipe.rarity.get(recipe.pointer).biomeRarity().whitelist().isEmpty())
                tooltip.add(Component.literal(Component.translatable("text.industrialforegoing.jei.recipe.any").getString()));
            else {
                for (TagKey<Biome> registryKey : recipe.rarity.get(recipe.pointer).biomeRarity().whitelist()) {
                    for (Holder<Biome> biomeHolder : Minecraft.getInstance().level.registryAccess().lookupOrThrow(Registries.BIOME).getTagOrEmpty(registryKey)) {
                        tooltip.add(Component.literal("- ").append(Component.translatable("biome." + biomeHolder.getKey().identifier().getNamespace() + "." + biomeHolder.getKey().identifier().getPath())));
                    }
                }
            }
        }
        if (mouseX > 13 * 8 && mouseX < 13 * 8 + 20 && mouseY > 30 + (Minecraft.getInstance().font.lineHeight + 2) * 4 && mouseY < 30 + (Minecraft.getInstance().font.lineHeight + 2) * 4 + 20) { //Inside the whitelisted biomes
            tooltip.add(Component.translatable("text.industrialforegoing.tooltip.blacklisted_dimensions").withStyle(ChatFormatting.UNDERLINE).withStyle(ChatFormatting.GOLD));
            if (recipe.rarity.get(recipe.pointer).dimensionRarity().blacklist().isEmpty())
                tooltip.add(Component.literal(Component.translatable("text.industrialforegoing.jei.recipe.none").getString()));
            else {
                for (ResourceKey<DimensionType> registryKey : recipe.rarity.get(recipe.pointer).dimensionRarity().blacklist()) {
                    tooltip.add(Component.literal("- " + WordUtils.capitalize(Arrays.stream(registryKey.identifier().getPath().split("_")).reduce((string, string2) -> string + " " + string2).get())));
                }
            }
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("text.industrialforegoing.tooltip.blacklisted_biomes").withStyle(ChatFormatting.UNDERLINE).withStyle(ChatFormatting.GOLD));
            if (recipe.rarity.get(recipe.pointer).biomeRarity().blacklist().isEmpty())
                tooltip.add(Component.literal(Component.translatable("text.industrialforegoing.jei.recipe.none").getString()));
            else {
                for (TagKey<Biome> registryKey : recipe.rarity.get(recipe.pointer).biomeRarity().blacklist()) {
                    for (Holder<Biome> biomeHolder : Minecraft.getInstance().level.registryAccess().lookupOrThrow(Registries.BIOME).getTagOrEmpty(registryKey)) {
                        tooltip.add(Component.literal("- ").append(Component.translatable("biome." + biomeHolder.getKey().identifier().getNamespace() + "." + biomeHolder.getKey().identifier().getPath())));
                    }
                }
            }
        }
    }

}
