// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.emi;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationConstants;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.SignatureIncubationRecipe;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class SignatureIncubationEmiRecipe implements EmiRecipe {
    private static final int WIDTH = 184;
    private static final int HEIGHT = 108;
    private static final int REGULATOR_START_Y = 26;
    private static final int REGULATOR_ROW_HEIGHT = 19;

    private final RecipeHolder<SignatureIncubationRecipe> recipe;

    public SignatureIncubationEmiRecipe(RecipeHolder<SignatureIncubationRecipe> recipe) {
        this.recipe = recipe;
    }

    private static Component heatRequirementText(MercuryTier tier) {
        return switch (tier) {
            case CRUDE -> Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_HEAT_CRUDE);
            case REFINED -> Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_HEAT_REFINED);
            case SUBLIMATED -> Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_HEAT_SUBLIMATED);
        };
    }

    private static Component yieldText() {
        return Component.translatable(
                TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_YIELD,
                IncubationConstants.BASE_YIELD_PERCENT,
                IncubationConstants.PELICAN_YIELD_BONUS_PERCENT,
                IncubationConstants.MOLD_YIELD_BONUS_PERCENT
        );
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return EmiPlugin.SIGNATURE_INCUBATION_CATEGORY;
    }

    @Override
    public @Nullable Identifier getId() {
        return this.recipe.id().location();
    }

    @Override
    public List<EmiIngredient> getInputs() {
        IncubationSignature signature = this.recipe.value().signature();
        List<EmiIngredient> inputs = new ArrayList<>();
        inputs.add(EmiStack.of(PrincipleLookup.itemFor(signature.salt()), 1));
        inputs.add(EmiStack.of(PrincipleLookup.itemFor(signature.mercury()), 1));
        for (Map.Entry<SulfurAspect, Integer> entry : signature.aspects().entrySet()) {
            inputs.add(EmiStack.of(PrincipleLookup.itemFor(entry.getKey()), entry.getValue()));
        }
        return inputs;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return Arrays.stream(this.recipe.value().result().getStacks()).map(EmiStack::of).toList();
    }

    @Override
    public List<EmiIngredient> getCatalysts() {
        return List.of(
                EmiStack.of(ItemRegistry.SALT_VESSEL.get()),
                EmiStack.of(ItemRegistry.MERCURY_VESSEL.get()),
                EmiStack.of(ItemRegistry.SULFUR_VESSEL.get()),
                EmiStack.of(ItemRegistry.SULFUR_REGULATOR.get()),
                EmiStack.of(ItemRegistry.SALT_SELECTOR.get()),
                EmiStack.of(ItemRegistry.MERCURY_SELECTOR.get())
        );
    }

    @Override
    public int getDisplayWidth() {
        return WIDTH;
    }

    @Override
    public int getDisplayHeight() {
        return HEIGHT;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        IncubationSignature signature = this.recipe.value().signature();

        widgets.addTexture(EmiTexture.EMPTY_ARROW, 54, 4);
        widgets.addTexture(EmiTexture.EMPTY_FLAME, 114, 4);

        // Salt Vessel slot
        widgets.addSlot(EmiStack.of(PrincipleLookup.itemFor(signature.salt()), 1), 2, 4)
                .appendTooltip(Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_SLOT_SALT).withStyle(ChatFormatting.GRAY));

        // Mercury Vessel slot
        widgets.addSlot(EmiStack.of(PrincipleLookup.itemFor(signature.mercury()), 1), 24, 4)
                .appendTooltip(Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_SLOT_MERCURY).withStyle(ChatFormatting.GRAY));

        // Output slot
        widgets.addSlot(EmiIngredient.of(Arrays.stream(this.recipe.value().result().getStacks())
                .map(i -> EmiStack.of(i.getItem(), i.getCount()))
                .toList()), 88, 4).recipeContext(this);

        // Processing time
        int cookTime = this.recipe.value().time();
        if (cookTime > 0) {
            int cookTimeSeconds = cookTime / 20;
            Component timeString = Component.translatable(TheurgyConstants.I18n.Gui.SMELTING_TIME_SECONDS, cookTimeSeconds);
            widgets.addText(timeString, 134, 8, 0xFF808080, false);
        }

        // One slot per Sulfur Regulator (item count equals dial parts)
        int row = 0;
        for (Map.Entry<SulfurAspect, Integer> entry : signature.aspects().entrySet()) {
            int parts = entry.getValue();
            int y = REGULATOR_START_Y + row * REGULATOR_ROW_HEIGHT;
            widgets.addSlot(EmiStack.of(PrincipleLookup.itemFor(entry.getKey()), parts), 2, y)
                    .appendTooltip(Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_SLOT_REGULATOR,
                            Component.translatable(entry.getKey().translationKey()), parts).withStyle(ChatFormatting.GOLD));
            Component dialLabel = Component.translatable(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_DIAL, parts)
                    .append(" — ")
                    .append(Component.translatable(entry.getKey().translationKey()));
            widgets.addText(dialLabel, 24, y + 4, 0xFF3F3F3F, false);
            row++;
        }

        // Tier heat requirement and yield formula
        widgets.addText(heatRequirementText(signature.mercury()), 2, 85, 0xFF555555, false);
        widgets.addText(yieldText(), 2, 96, 0xFF707070, false);
    }
}
