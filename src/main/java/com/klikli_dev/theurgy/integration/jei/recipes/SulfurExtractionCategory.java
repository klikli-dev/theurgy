// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jei.recipes;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.recipe.SulfurExtractionRecipe;
import com.klikli_dev.theurgy.integration.jei.JeiIngredients;
import com.klikli_dev.theurgy.integration.jei.JeiRecipeTypes;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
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
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static mezz.jei.api.recipe.RecipeIngredientRole.INPUT;
import static mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;

public class SulfurExtractionCategory implements IRecipeCategory<RecipeHolder<SulfurExtractionRecipe>> {
    private static final int OUTPUT_START_X = 76;
    private static final int OUTPUT_SLOT_SPACING = 18;
    private static final int MAX_SINGLE_ROW_OUTPUTS = 3;

    private final IDrawableAnimated animatedFire;
    private final IDrawable emptyFire;
    private final IDrawable background;
    private final IDrawable icon;
    private final Component localizedName;
    private final LoadingCache<Integer, IDrawableAnimated> cachedAnimatedArrow;
    private final IDrawable emptyArrow;

    public SulfurExtractionCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(136, 43);

        this.animatedFire = guiHelper.createAnimatedRecipeFlame(300);
        this.emptyFire = guiHelper.getRecipeFlameEmpty();

        this.icon = guiHelper.createDrawableItemStack(new ItemStack(BlockRegistry.MACERATION_VESSEL.get()));
        this.localizedName = Component.translatable(TheurgyConstants.I18n.JEI.SULFUR_EXTRACTION_CATEGORY);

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

    protected IDrawableAnimated getAnimatedArrow(RecipeHolder<SulfurExtractionRecipe> recipe) {
        int cookTime = recipe.value().getTime();
        if (cookTime <= 0) {
            cookTime = SulfurExtractionRecipe.DEFAULT_TIME;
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
    public void draw(RecipeHolder<SulfurExtractionRecipe> recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        this.emptyFire.draw(guiGraphics, 12, 20);
        this.animatedFire.draw(guiGraphics, 12, 20);

        this.emptyArrow.draw(guiGraphics, 45, 8);
        this.getAnimatedArrow(recipe).draw(guiGraphics, 45, 8);

        this.drawCookTime(recipe, guiGraphics, 34);
    }

    protected void drawCookTime(RecipeHolder<SulfurExtractionRecipe> recipe, GuiGraphicsExtractor guiGraphics, int y) {
        int cookTime = recipe.value().getTime();
        if (cookTime > 0) {
            int cookTimeSeconds = cookTime / 20;
            Component timeString = Component.translatable(TheurgyConstants.I18n.Gui.SMELTING_TIME_SECONDS, cookTimeSeconds);
            Minecraft minecraft = Minecraft.getInstance();
            Font font = minecraft.font;
            int stringWidth = font.width(timeString);
            guiGraphics.text(font, timeString, this.background.getWidth() - stringWidth, y, 0xFF808080, false);
        }
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, @NotNull RecipeHolder<SulfurExtractionRecipe> recipe, @NotNull IFocusGroup focuses) {
        builder.addSlot(INPUT, 1, 1)
                .setStandardSlotBackground()
                .addIngredients(NeoForgeTypes.FLUID_STACK, this.getFluids(recipe))
                .setFluidRenderer(1000, false, 16, 16);

        builder.addSlot(INPUT, 19, 1)
                .setStandardSlotBackground()
                .addItemStacks(JeiIngredients.getStacks(recipe.value().sizedIngredient()));

        List<ItemStack> outputs = recipe.value().getResultItems(RegistryAccess.EMPTY);
        boolean twoRows = outputs.size() > MAX_SINGLE_ROW_OUTPUTS;
        for (int i = 0; i < outputs.size(); i++) {
            int col = i % MAX_SINGLE_ROW_OUTPUTS;
            int row = i / MAX_SINGLE_ROW_OUTPUTS;
            int x = OUTPUT_START_X + col * OUTPUT_SLOT_SPACING;
            int y = twoRows ? (2 + row * OUTPUT_SLOT_SPACING) : 9;
            builder.addSlot(OUTPUT, x, y)
                    .setStandardSlotBackground()
                    .add(outputs.get(i));
        }

        // Add the solvent bucket as an invisible input so bucket lookups find these recipes
        builder.addInvisibleIngredients(INPUT).addItemStacks(
                recipe.value().getSolvent().ingredient().fluids().stream()
                        .map(f -> new ItemStack(f.value().getBucket()))
                        .toList()
        );
    }

    public List<FluidStack> getFluids(RecipeHolder<SulfurExtractionRecipe> recipe) {
        return recipe.value().getSolvent().ingredient().fluids().stream()
                .map(f -> new FluidStack(f.value(), recipe.value().getSolventAmount()))
                .toList();
    }

    @Override
    public @NotNull IRecipeType<RecipeHolder<SulfurExtractionRecipe>> getRecipeType() {
        return JeiRecipeTypes.SULFUR_EXTRACTION;
    }
}
