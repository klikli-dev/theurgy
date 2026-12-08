// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.modonomicon.page.accumulation;

import com.klikli_dev.modonomicon.book.page.BookRecipePage;
import com.klikli_dev.modonomicon.client.gui.book.entry.BookEntryScreen;
import com.klikli_dev.modonomicon.client.render.page.BookRecipePageRenderer;
import com.klikli_dev.modonomicon.fluid.NeoFluidHolder;
import com.klikli_dev.theurgy.content.gui.GuiSprites;
import com.klikli_dev.theurgy.content.recipe.AccumulationRecipe;
import com.klikli_dev.theurgy.content.recipe.display.AccumulationRecipeDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.neoforged.neoforge.fluids.FluidInstance;

public class BookAccumulationRecipePageRenderer extends BookRecipePageRenderer<AccumulationRecipe, BookRecipePage<AccumulationRecipe>> {
    public BookAccumulationRecipePageRenderer(BookAccumulationRecipePage page) {
        super(page);
    }

    @Override
    protected int getRecipeHeight() {
        return 60;
    }

    @Override
    protected void drawRecipe(GuiGraphicsExtractor guiGraphics, RecipeDisplayEntry recipeDisplayEntry, int recipeX, int recipeY, int mouseX, int mouseY, boolean second) {
        recipeY += 10;

        if (!(recipeDisplayEntry.display() instanceof AccumulationRecipeDisplay display))
            return;

        if (!second) {
            if (!this.page.getTitle1().isEmpty()) {
                this.renderTitle(guiGraphics, this.page.getTitle1(), false, BookEntryScreen.PAGE_WIDTH / 2, 0);
            }
        } else {
            if (!this.page.getTitle2().isEmpty()) {
                this.renderTitle(guiGraphics, this.page.getTitle2(), false, BookEntryScreen.PAGE_WIDTH / 2,
                        recipeY - (this.page.getTitle2().getString().isEmpty() ? 10 : 0) - 10);
            }
        }

        if (display.evaporant().isPresent()) {
            GuiSprites.MODONOMICON_SLOT.extractRenderState(guiGraphics, recipeX, recipeY); //render the fluid input slot            this.parentScreen.renderFluidStacks(guiGraphics, recipeX + 2, recipeY + 2, mouseX, mouseY, display.evaporant().ingredient().fluids().stream().map(f -> (FluidHolder) new NeoFluidHolder(new net.neoforged.neoforge.fluids.FluidStack(f.value(), display.evaporantAmount()))).toList(), FluidInstance.BUCKET_VOLUME);;
        }

        if (display.solute().isPresent()) {
            GuiSprites.MODONOMICON_SLOT.extractRenderState(guiGraphics, recipeX, recipeY + 24); //render the item input slot
            this.parentScreen.renderItemStacks(guiGraphics, recipeX + 3, recipeY + 24 + 3, mouseX, mouseY, display.solute().get().resolveForStacks(SlotDisplayContext.fromLevel(Minecraft.getInstance().level)));
        }

        GuiSprites.MODONOMICON_SLOT.extractRenderState(guiGraphics, recipeX + 61, recipeY); //render the fluid output slot
        this.parentScreen.renderFluidStack(guiGraphics, recipeX + 61 + 2, recipeY + 2, mouseX, mouseY, new NeoFluidHolder(
                display.resultFluidStack()), FluidInstance.BUCKET_VOLUME);

        GuiSprites.MODONOMICON_ARROW_RIGHT.extractRenderState(guiGraphics, recipeX + 40, recipeY + 7); //render the arrow
        this.parentScreen.renderItemStack(guiGraphics, recipeX + 36, recipeY + 20, mouseX, mouseY, display.craftingStation().resolveForFirstStack(SlotDisplayContext.fromLevel(Minecraft.getInstance().level)));
    }
}
