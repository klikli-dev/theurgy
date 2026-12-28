// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.emi;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.recipe.SulfurExtractionRecipe;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class SulfurExtractionEmiRecipe implements EmiRecipe {
    private static final int OUTPUT_START_X = 76;
    private static final int OUTPUT_SLOT_SPACING = 18;
    private static final int MAX_SINGLE_ROW_OUTPUTS = 3;

    private final RecipeHolder<SulfurExtractionRecipe> recipe;

    public SulfurExtractionEmiRecipe(RecipeHolder<SulfurExtractionRecipe> recipe) {
        this.recipe = recipe;
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return EmiPlugin.SULFUR_EXTRACTION_CATEGORY;
    }

    @Override
    public @Nullable Identifier getId() {
        return this.recipe.id().location();
    }

    @Override
    public List<EmiIngredient> getInputs() {
        var inputs = new ArrayList<EmiIngredient>();
        inputs.add(EmiIngredient.of(this.recipe.value().getSolvent().ingredient().fluids()
                .stream().map(f -> EmiStack.of(f.value(), this.recipe.value().getSolvent().amount())).toList()));
        inputs.add(EmiIngredient.of(this.recipe.value().sizedIngredient().ingredient(), this.recipe.value().sizedIngredient().count()));
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return this.recipe.value().getResultItems(RegistryAccess.EMPTY).stream()
                .map(EmiStack::of)
                .toList();
    }

    @Override
    public int getDisplayWidth() {
        return 136;
    }

    @Override
    public int getDisplayHeight() {
        return 43;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 45, 8);

        widgets.addSlot(EmiIngredient.of(this.recipe.value().getSolvent().ingredient().fluids()
                .stream().map(f -> EmiStack.of(f.value(), this.recipe.value().getSolvent().amount())).toList()), 1, 1);

        widgets.addSlot(EmiIngredient.of(this.recipe.value().sizedIngredient().ingredient(), this.recipe.value().sizedIngredient().count()), 19, 1);

        List<ItemStack> outputs = this.recipe.value().getResultItems(RegistryAccess.EMPTY);
        boolean twoRows = outputs.size() > MAX_SINGLE_ROW_OUTPUTS;
        for (int i = 0; i < outputs.size(); i++) {
            int col = i % MAX_SINGLE_ROW_OUTPUTS;
            int row = i / MAX_SINGLE_ROW_OUTPUTS;
            int x = OUTPUT_START_X + col * OUTPUT_SLOT_SPACING;
            int y = twoRows ? (2 + row * OUTPUT_SLOT_SPACING) : 9;
            widgets.addSlot(EmiStack.of(outputs.get(i)), x, y).recipeContext(this);
        }

        int cookTime = this.recipe.value().getTime();
        if (cookTime > 0) {
            int cookTimeSeconds = cookTime / 20;
            Component timeString = Component.translatable(TheurgyConstants.I18n.Gui.SMELTING_TIME_SECONDS, cookTimeSeconds);
            Minecraft minecraft = Minecraft.getInstance();
            Font font = minecraft.font;
            int stringWidth = font.width(timeString);
            widgets.addText(timeString, this.getDisplayWidth() - stringWidth, 34, 0xFF808080, false);
        }
    }
}
