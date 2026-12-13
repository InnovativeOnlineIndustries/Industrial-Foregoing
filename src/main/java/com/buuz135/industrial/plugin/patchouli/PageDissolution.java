package com.buuz135.industrial.plugin.patchouli;

import com.buuz135.industrial.block.core.tile.DissolutionChamberTile;
import com.buuz135.industrial.recipe.DissolutionChamberRecipe;
import com.buuz135.industrial.utils.FluidUtils;
import com.buuz135.industrial.utils.Reference;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.neoforged.neoforge.fluids.crafting.display.FluidStackSlotDisplay;

import vazkii.patchouli.client.book.gui.GuiBook;
import vazkii.patchouli.client.book.page.abstr.PageDoubleRecipeRegistry;

public class PageDissolution extends PageDoubleRecipeRegistry<DissolutionChamberRecipe, ShapelessCraftingRecipeDisplay> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Reference.MOD_ID, "textures/gui/patchouli.png");

    public PageDissolution() {
        super(com.buuz135.industrial.module.ModuleCore.DISSOLUTION_TYPE.get(), ShapelessCraftingRecipeDisplay.class);
    }

    @Override
    protected void drawRecipe(GuiGraphicsExtractor graphics, ShapelessCraftingRecipeDisplay recipe, ContextMap context,
                              int recipeX, int recipeY, int mouseX, int mouseY, boolean second) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, recipeX - 6, recipeY, 0, 0, 128, 70, 128, 128);
        parent.drawCenteredStringNoShadow(graphics, getTitle(second).getVisualOrderText(), GuiBook.PAGE_WIDTH / 2, recipeY - 10, book.headerColor);
        int slot = 0;
        for (var ingredient : recipe.ingredients()) {
            if (ingredient instanceof FluidStackSlotDisplay fluidDisplay) {
                var fluid = fluidDisplay.stack();
                var model = FluidUtils.getFluidModel(fluid.getFluid());
                int color = model.fluidTintSource() == null ? -1 : model.fluidTintSource().colorAsStack(fluid);
                int x = recipeX + 22;
                int y = recipeY + 28;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, model.stillMaterial().sprite(), x, y, 16, 16, color);
                if (parent.isMouseInRelativeRange(mouseX, mouseY, x, y, 16, 16)) {
                    parent.setTooltip(fluid.getHoverName(), Component.literal(fluid.getAmount() + " mB").withStyle(ChatFormatting.GRAY));
                }
                break;
            }
            var position = DissolutionChamberTile.getSlotPos(slot++);
            var stack = ingredient.resolveForFirstStack(context);
            if (!stack.isEmpty())
                parent.renderItemStack(graphics, recipeX + position.getLeft(), recipeY + position.getRight() + 6, mouseX, mouseY, stack);
        }
        var result = recipe.result().resolveForFirstStack(context);
        if (!result.isEmpty()) parent.renderItemStack(graphics, recipeX + 79, recipeY + 28, mouseX, mouseY, result);
        parent.renderItemStack(graphics, recipeX + 79, recipeY + 49, mouseX, mouseY, recipe.craftingStation().resolveForFirstStack(context));
    }

    @Override
    protected int getRecipeHeight() {
        return 70;
    }
}
