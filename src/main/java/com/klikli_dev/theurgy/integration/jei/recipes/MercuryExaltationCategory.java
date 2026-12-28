// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jei.recipes;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.recipe.MercuryExaltationRecipe;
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

public class MercuryExaltationCategory implements IRecipeCategory<RecipeHolder<MercuryExaltationRecipe>> {

    private static final int WIDTH = 180;
    private static final int HEIGHT = 46;

    private final IDrawable background;
    private final IDrawable icon;
    private final Component localizedName;
    private final LoadingCache<Integer, IDrawableAnimated> cachedAnimatedArrow;
    private final IDrawable emptyArrow;

    public MercuryExaltationCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(BlockRegistry.ALUDEL.get()));
        this.localizedName = Component.translatable(TheurgyConstants.I18n.JEI.MERCURY_EXALTATION_CATEGORY);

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

    public static Component heatRequirementText(MercuryTier tier) {
        return switch (tier) {
            case CRUDE -> Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_HEAT_CRUDE);
            case REFINED -> Component.translatable(TheurgyConstants.I18n.JEI.MERCURY_EXALTATION_HEAT_REFINED);
            case SUBLIMATED -> Component.translatable(TheurgyConstants.I18n.JEI.MERCURY_EXALTATION_HEAT_SUBLIMATED);
        };
    }

    protected IDrawableAnimated getAnimatedArrow(RecipeHolder<MercuryExaltationRecipe> recipe) {
        int cookTime = recipe.value().getTime();
        if (cookTime <= 0) {
            cookTime = MercuryExaltationRecipe.DEFAULT_TIME;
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
    public void draw(RecipeHolder<MercuryExaltationRecipe> recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;

        this.emptyArrow.draw(guiGraphics, 24, 14);
        this.getAnimatedArrow(recipe).draw(guiGraphics, 24, 14);

        int cookTime = recipe.value().getTime();
        if (cookTime > 0) {
            int cookTimeSeconds = cookTime / 20;
            Component timeString = Component.translatable(TheurgyConstants.I18n.Gui.SMELTING_TIME_SECONDS, cookTimeSeconds);
            guiGraphics.text(font, timeString, 82, 18, 0xFF808080, false);
        }

        Component heatLine = heatRequirementText(recipe.value().requiredHeatTier());
        guiGraphics.text(font, heatLine, 1, 34, 0xFF555555, false);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<MercuryExaltationRecipe> recipe, @NotNull IFocusGroup focuses) {
        builder.addSlot(INPUT, 1, 10)
                .setStandardSlotBackground()
                .addItemStacks(JeiIngredients.getStacks(recipe.value().getIngredients().getFirst(), recipe.value().getIngredientCount()));

        builder.addSlot(OUTPUT, 61, 10)
                .setOutputSlotBackground()
                .add(recipe.value().getResultItem(RegistryAccess.EMPTY));
    }

    @Override
    public @NotNull IRecipeType<RecipeHolder<MercuryExaltationRecipe>> getRecipeType() {
        return JeiRecipeTypes.MERCURY_EXALTATION;
    }
}
