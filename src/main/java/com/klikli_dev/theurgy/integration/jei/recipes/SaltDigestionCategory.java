// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jei.recipes;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.recipe.SaltDigestionRecipe;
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
import static mezz.jei.api.recipe.RecipeIngredientRole.RENDER_ONLY;

public class SaltDigestionCategory implements IRecipeCategory<RecipeHolder<SaltDigestionRecipe>> {
    private final IDrawableAnimated animatedFire;
    private final IDrawable emptyFire;
    private final IDrawable background;
    private final IDrawable icon;
    private final Component localizedName;
    private final LoadingCache<Integer, IDrawableAnimated> cachedAnimatedArrow;
    private final IDrawable emptyArrow;

    public SaltDigestionCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(82, 43);

        this.animatedFire = guiHelper.createAnimatedRecipeFlame(300);
        this.emptyFire = guiHelper.getRecipeFlameEmpty();

        this.icon = guiHelper.createDrawableItemStack(new ItemStack(BlockRegistry.DIGESTION_VESSEL.get()));
        this.localizedName = Component.translatable(TheurgyConstants.I18n.JEI.SALT_DIGESTION_CATEGORY);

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

    protected IDrawableAnimated getAnimatedArrow(RecipeHolder<SaltDigestionRecipe> recipe) {
        int cookTime = recipe.value().getTime();
        if (cookTime <= 0) {
            cookTime = SaltDigestionRecipe.DEFAULT_TIME;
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
    public void draw(RecipeHolder<SaltDigestionRecipe> recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        this.emptyFire.draw(guiGraphics, 1, 20);
        this.animatedFire.draw(guiGraphics, 1, 20);

        this.emptyArrow.draw(guiGraphics, 24, 8);
        this.getAnimatedArrow(recipe).draw(guiGraphics, 24, 8);

        this.drawCookTime(recipe, guiGraphics, 34);
    }

    protected void drawCookTime(RecipeHolder<SaltDigestionRecipe> recipe, GuiGraphicsExtractor guiGraphics, int y) {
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
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<SaltDigestionRecipe> recipe, @NotNull IFocusGroup focuses) {
        builder.addSlot(INPUT, 1, 1)
                .setStandardSlotBackground()
                .addItemStacks(JeiIngredients.getStacks(recipe.value().getIngredients().getFirst(), recipe.value().getIngredientCount()));

        builder.addSlot(OUTPUT, 61, 9)
                .setOutputSlotBackground()
                .add(recipe.value().getResultItem(RegistryAccess.EMPTY));

        if (recipe.value().requiresCrystallizer()) {
            builder.addSlot(RENDER_ONLY, 28, 26)
                    .add(new ItemStack(BlockRegistry.CRYSTALLIZER.get()))
                    .addRichTooltipCallback((slotView, tooltip) ->
                            tooltip.add(Component.translatable("theurgy.apparatus.digestion.jei.crystallizer")));
        }
    }

    @Override
    public @NotNull IRecipeType<RecipeHolder<SaltDigestionRecipe>> getRecipeType() {
        return JeiRecipeTypes.SALT_DIGESTION;
    }
}
