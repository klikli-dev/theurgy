// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jei.recipes;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.CatalysationConstants;
import com.klikli_dev.theurgy.content.recipe.CatalysationRecipe;
import com.klikli_dev.theurgy.integration.jei.JeiIngredients;
import com.klikli_dev.theurgy.integration.jei.JeiRecipeTypes;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.NotNull;

import static mezz.jei.api.recipe.RecipeIngredientRole.INPUT;

/**
 * JEI category for catalysation, used by the legacy Mercury Catalyst and the multiblock Mercury Catalyst
 * (Excitation Coil).
 */
public class CatalysationCategory implements IRecipeCategory<RecipeHolder<CatalysationRecipe>> {

    private static final int WIDTH = 170;
    private static final int HEIGHT = 54;

    private final IDrawable background;
    private final IDrawable icon;
    private final Component localizedName;

    public CatalysationCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(BlockRegistry.EXCITATION_COIL.get()));
        this.localizedName = Component.translatable(TheurgyConstants.I18n.JEI.CATALYSATION_CATEGORY);
    }

    public @NotNull IDrawable getBackground() {
        return this.background;
    }

    @Override
    public @NotNull Component getTitle() {
        return this.localizedName;
    }

    @Override
    public int getWidth() {
        return this.background.getWidth();
    }

    @Override
    public int getHeight() {
        return this.background.getHeight();
    }

    @Override
    public @NotNull IDrawable getIcon() {
        return this.icon;
    }

    @Override
    public void draw(RecipeHolder<CatalysationRecipe> recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        CatalysationRecipe value = recipe.value();
        int coilRate = CatalysationConstants.baseFluxPerTick(value);
        int legacyRate = Math.max(1, value.mercuryFluxPerTick());
        int groundTotal = CatalysationConstants.groundTotalFlux(value.totalMercuryFlux());

        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.CATALYSATION_TOTAL, value.totalMercuryFlux()),
                30, 5, 0xFF404040, false);
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.CATALYSATION_RATE, coilRate, legacyRate),
                30, 18, 0xFF555555, false);
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.CATALYSATION_GROUND,
                CatalysationConstants.GROUND_YIELD_BONUS_PERCENT, value.totalMercuryFlux(), groundTotal),
                30, 31, 0xFF555555, false);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CatalysationRecipe> recipe, @NotNull IFocusGroup focuses) {
        builder.addSlot(INPUT, 5, 15)
                .setStandardSlotBackground()
                .addItemStacks(JeiIngredients.getStacks(recipe.value().ingredient(), 1));
    }

    @Override
    public @NotNull IRecipeType<RecipeHolder<CatalysationRecipe>> getRecipeType() {
        return JeiRecipeTypes.CATALYSATION;
    }
}
