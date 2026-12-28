// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jei.recipes;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationConstants;
import com.klikli_dev.theurgy.content.recipe.SulfurReformationRecipe;
import com.klikli_dev.theurgy.integration.jei.JeiIngredients;
import com.klikli_dev.theurgy.integration.jei.JeiRecipeTypes;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.NotNull;

import static mezz.jei.api.recipe.RecipeIngredientRole.INPUT;
import static mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;

/**
 * JEI category for the Reformation Still: shows source and target sulfur, wheel steps, time and mercury flux.
 */
public class SulfurReformationCategory implements IRecipeCategory<RecipeHolder<SulfurReformationRecipe>> {

    private static final int WIDTH = 150;
    private static final int HEIGHT = 50;

    private final IDrawable background;
    private final IDrawable icon;
    private final Component localizedName;
    private final LoadingCache<Integer, IDrawableAnimated> cachedAnimatedArrow;
    private final IDrawable emptyArrow;

    public SulfurReformationCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(BlockRegistry.REFORMATION_STILL.get()));
        this.localizedName = Component.translatable(TheurgyConstants.I18n.JEI.SULFUR_REFORMATION_CATEGORY);

        this.cachedAnimatedArrow = CacheBuilder.newBuilder()
                .maximumSize(25)
                .build(new CacheLoader<>() {
                    @Override
                    public @NotNull IDrawableAnimated load(@NotNull Integer cookTime) {
                        return guiHelper.createAnimatedRecipeArrow(cookTime);
                    }
                });
        this.emptyArrow = guiHelper.getRecipeArrow();
    }

    protected IDrawableAnimated getAnimatedArrow(RecipeHolder<SulfurReformationRecipe> recipe) {
        int cookTime = recipe.value().getTime();
        if (cookTime <= 0) {
            cookTime = 1;
        }
        return this.cachedAnimatedArrow.getUnchecked(cookTime);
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
    public void draw(RecipeHolder<SulfurReformationRecipe> recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;

        this.emptyArrow.draw(guiGraphics, 23, 4);
        this.getAnimatedArrow(recipe).draw(guiGraphics, 23, 4);

        SulfurReformationRecipe value = recipe.value();
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.SULFUR_REFORMATION_STEPS, value.steps()),
                1, 24, 0xFF555555, false);
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.SULFUR_REFORMATION_TIME, value.getTime() / 20),
                78, 24, 0xFF555555, false);
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.SULFUR_REFORMATION_FLUX, value.getFlux()),
                1, 37, 0xFF555555, false);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<SulfurReformationRecipe> recipe, @NotNull IFocusGroup focuses) {
        builder.addSlot(INPUT, 1, 1)
                .setStandardSlotBackground()
                .addItemStacks(JeiIngredients.getStacks(recipe.value().getIngredients().getFirst(), ReformationConstants.INPUT_COUNT));

        builder.addSlot(OUTPUT, 60, 1)
                .setOutputSlotBackground()
                .add(recipe.value().getResultItem(RegistryAccess.EMPTY));
    }

    @Override
    public @NotNull IRecipeType<RecipeHolder<SulfurReformationRecipe>> getRecipeType() {
        return JeiRecipeTypes.SULFUR_REFORMATION;
    }
}
