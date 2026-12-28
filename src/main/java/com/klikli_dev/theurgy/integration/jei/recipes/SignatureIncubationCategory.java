// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jei.recipes;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationConstants;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.SignatureIncubationRecipe;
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
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Map;

import static mezz.jei.api.recipe.RecipeIngredientRole.INPUT;
import static mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;

public class SignatureIncubationCategory implements IRecipeCategory<RecipeHolder<SignatureIncubationRecipe>> {
    private static final int WIDTH = 184;
    private static final int HEIGHT = 108;
    private static final int REGULATOR_START_Y = 26;
    private static final int REGULATOR_ROW_HEIGHT = 19;

    private final IDrawableAnimated animatedFire;
    private final IDrawable emptyFire;
    private final IDrawable background;
    private final IDrawable icon;
    private final Component localizedName;
    private final LoadingCache<Integer, IDrawableAnimated> cachedAnimatedArrow;
    private final IDrawable emptyArrow;

    public SignatureIncubationCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);

        this.animatedFire = guiHelper.createAnimatedRecipeFlame(300);
        this.emptyFire = guiHelper.getRecipeFlameEmpty();

        this.icon = guiHelper.createDrawableItemStack(new ItemStack(BlockRegistry.INCUBATION_PEDESTAL.get()));
        this.localizedName = Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_CATEGORY);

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

    protected IDrawableAnimated getAnimatedArrow(RecipeHolder<SignatureIncubationRecipe> recipe) {
        int cookTime = recipe.value().time();
        if (cookTime <= 0) {
            cookTime = SignatureIncubationRecipe.DEFAULT_TIME;
        }
        return this.cachedAnimatedArrow.getUnchecked(cookTime);
    }

    public static Component heatRequirementText(MercuryTier tier) {
        return switch (tier) {
            case CRUDE -> Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_HEAT_CRUDE);
            case REFINED -> Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_HEAT_REFINED);
            case SUBLIMATED -> Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_HEAT_SUBLIMATED);
        };
    }

    public static Component yieldText() {
        return Component.translatable(
                TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_YIELD,
                IncubationConstants.BASE_YIELD_PERCENT,
                IncubationConstants.PELICAN_YIELD_BONUS_PERCENT,
                IncubationConstants.MOLD_YIELD_BONUS_PERCENT
        );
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
    public void draw(RecipeHolder<SignatureIncubationRecipe> recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        IncubationSignature signature = recipe.value().signature();

        this.emptyArrow.draw(guiGraphics, 54, 4);
        this.getAnimatedArrow(recipe).draw(guiGraphics, 54, 4);

        this.emptyFire.draw(guiGraphics, 114, 4);
        this.animatedFire.draw(guiGraphics, 114, 4);

        // Processing time next to flame
        int cookTime = recipe.value().time();
        if (cookTime > 0) {
            int cookTimeSeconds = cookTime / 20;
            Component timeString = Component.translatable(TheurgyConstants.I18n.Gui.SMELTING_TIME_SECONDS, cookTimeSeconds);
            guiGraphics.text(font, timeString, 134, 8, 0xFF808080, false);
        }

        // Dial value label next to each regulator slot
        int row = 0;
        for (Map.Entry<SulfurAspect, Integer> entry : signature.aspects().entrySet()) {
            int y = REGULATOR_START_Y + row * REGULATOR_ROW_HEIGHT + 4;
            Component dialLabel = Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_DIAL, entry.getValue())
                    .append(" — ")
                    .append(Component.translatable(entry.getKey().translationKey()));
            guiGraphics.text(font, dialLabel, 24, y, 0xFF3F3F3F, false);
            row++;
        }

        // Tier heat requirement and yield formula
        Component heatLine = heatRequirementText(signature.mercury());
        guiGraphics.text(font, heatLine, 2, 85, 0xFF555555, false);

        Component yieldLine = yieldText();
        guiGraphics.text(font, yieldLine, 2, 96, 0xFF707070, false);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<SignatureIncubationRecipe> recipe, @NotNull IFocusGroup focuses) {
        IncubationSignature signature = recipe.value().signature();

        // Salt Vessel slot
        builder.addSlot(INPUT, 2, 4)
                .setStandardSlotBackground()
                .add(new ItemStack(PrincipleLookup.itemFor(signature.salt()), 1))
                .addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_SLOT_SALT).withStyle(ChatFormatting.GRAY)));

        // Mercury Vessel slot
        builder.addSlot(INPUT, 24, 4)
                .setStandardSlotBackground()
                .add(new ItemStack(PrincipleLookup.itemFor(signature.mercury()), 1))
                .addRichTooltipCallback((view, tooltip) ->
                        tooltip.add(Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_SLOT_MERCURY).withStyle(ChatFormatting.GRAY)));

        // Output slot
        builder.addSlot(OUTPUT, 88, 4)
                .setOutputSlotBackground()
                .addItemStacks(Arrays.asList(recipe.value().result().getStacks()));

        // One slot per Sulfur Regulator (item count equals dial parts)
        int row = 0;
        for (Map.Entry<SulfurAspect, Integer> entry : signature.aspects().entrySet()) {
            int parts = entry.getValue();
            int y = REGULATOR_START_Y + row * REGULATOR_ROW_HEIGHT;
            builder.addSlot(INPUT, 2, y)
                    .setStandardSlotBackground()
                    .add(new ItemStack(PrincipleLookup.itemFor(entry.getKey()), parts))
                    .addRichTooltipCallback((view, tooltip) ->
                            tooltip.add(Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_SLOT_REGULATOR,
                                    Component.translatable(entry.getKey().translationKey()), parts).withStyle(ChatFormatting.GOLD)));
            row++;
        }
    }

    @Override
    public @NotNull IRecipeType<RecipeHolder<SignatureIncubationRecipe>> getRecipeType() {
        return JeiRecipeTypes.SIGNATURE_INCUBATION;
    }
}
