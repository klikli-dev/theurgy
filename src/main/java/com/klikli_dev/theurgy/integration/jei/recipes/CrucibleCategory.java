// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jei.recipes;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crucible.CrucibleConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crucible.CrucibleHeatLevel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crucible.SmeltingAid;
import com.klikli_dev.theurgy.content.recipe.CrucibleRecipe;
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
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static mezz.jei.api.recipe.RecipeIngredientRole.INPUT;
import static mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;

/**
 * JEI category for the early-tier Crucible: shows the recipe inputs and output plus a compact view of the heat yield
 * table, the Grinder bonus, the smelting aids and the 250% cap.
 */
public class CrucibleCategory implements IRecipeCategory<RecipeHolder<CrucibleRecipe>> {

    private static final int WIDTH = 288;
    private static final int HEIGHT = 112;

    private final IDrawable background;
    private final IDrawable icon;
    private final Component localizedName;
    private final LoadingCache<Integer, IDrawableAnimated> cachedAnimatedArrow;
    private final IDrawable emptyArrow;

    public CrucibleCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(BlockRegistry.CRUCIBLE.get()));
        this.localizedName = Component.translatable(TheurgyConstants.I18n.JEI.CRUCIBLE_CATEGORY);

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

    protected IDrawableAnimated getAnimatedArrow(RecipeHolder<CrucibleRecipe> recipe) {
        int cookTime = recipe.value().getTime();
        if (cookTime <= 0) {
            cookTime = CrucibleRecipe.DEFAULT_TIME;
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
    public void draw(RecipeHolder<CrucibleRecipe> recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        this.emptyArrow.draw(guiGraphics, 44, 8);
        this.getAnimatedArrow(recipe).draw(guiGraphics, 44, 8);

        Font font = Minecraft.getInstance().font;
        CrucibleRecipe value = recipe.value();
        if (!value.isGrindable()) {
            guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.CRUCIBLE_FIXED_YIELD,
                    value.getYieldPercent()), 1, 34, 0xFF555555, false);
            return;
        }

        int base = value.getYieldPercent();
        int y = 32;
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.CRUCIBLE_HEAT_HEADER),
                1, y, 0xFF555555, false);
        y += 11;
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.CRUCIBLE_HEAT_FIRE_LAVA,
                        heatYield(base, CrucibleHeatLevel.FIRE), heatYield(base, CrucibleHeatLevel.LAVA)),
                1, y, 0xFF707070, false);
        y += 11;
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.CRUCIBLE_HEAT_HEATER_REFINED,
                        heatYield(base, CrucibleHeatLevel.CRUDE), heatYield(base, CrucibleHeatLevel.REFINED)),
                1, y, 0xFF707070, false);
        y += 11;
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.CRUCIBLE_HEAT_SUBLIMATED,
                        heatYield(base, CrucibleHeatLevel.SUBLIMATED)),
                1, y, 0xFF707070, false);
        y += 12;
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.CRUCIBLE_GRINDER_BONUS,
                        value.getGroundYieldPercent() - value.getYieldPercent()),
                1, y, 0xFF555555, false);
        y += 11;
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.CRUCIBLE_AIDS,
                        SmeltingAid.SALT.yieldBonusPercent(), SmeltingAid.MERCURY.yieldBonusPercent()),
                1, y, 0xFF555555, false);
        y += 11;
        guiGraphics.text(font, Component.translatable(TheurgyConstants.I18n.JEI.CRUCIBLE_CAP,
                        CrucibleConstants.MAX_YIELD_PERCENT),
                1, y, 0xFF555555, false);
    }

    private static int heatYield(int baseYieldPercent, CrucibleHeatLevel heatLevel) {
        return CrucibleConstants.clampYieldPercent(baseYieldPercent + heatLevel.yieldOffsetPercent());
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CrucibleRecipe> recipe, @NotNull IFocusGroup focuses) {
        List<SizedIngredient> ingredients = recipe.value().getSizedIngredients();
        for (int i = 0; i < ingredients.size(); i++) {
            builder.addSlot(INPUT, 1 + i * 20, 4)
                    .setStandardSlotBackground()
                    .addItemStacks(JeiIngredients.getStacks(ingredients.get(i)));
        }

        builder.addSlot(OUTPUT, 68, 8)
                .setOutputSlotBackground()
                .add(recipe.value().getResultItem(RegistryAccess.EMPTY));
    }

    @Override
    public @NotNull IRecipeType<RecipeHolder<CrucibleRecipe>> getRecipeType() {
        return JeiRecipeTypes.CRUCIBLE;
    }
}
