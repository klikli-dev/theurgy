// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.recipe;

import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.ExaltationConstants;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Generates {@code mercury_exaltation} recipes for the Exaltation Apparatus (aludel):
 * <ul>
 *     <li>4 Crude Mercury -> 1 Refined Mercury (200 ticks, refined heat tier)</li>
 *     <li>4 Refined Mercury -> 1 Sublimated Mercury (400 ticks, sublimated heat tier)</li>
 * </ul>
 * Mercury never changes down a tier.
 */
public class MercuryExaltationRecipeProvider extends JsonRecipeProvider {

    public MercuryExaltationRecipeProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider, Theurgy.MODID, "mercury_exaltation");
    }

    @Override
    public String getName() {
        return "Theurgy Mercury Exaltation Recipes";
    }

    @Override
    public void buildRecipes(BiConsumer<Identifier, JsonObject> recipeConsumer) {
        this.makeRecipe(recipeConsumer, "refined_mercury_from_crude_mercury",
                ItemRegistry.CRUDE_MERCURY.get(), ExaltationConstants.REFINE_INPUT_COUNT,
                ItemRegistry.REFINED_MERCURY.get(), ExaltationConstants.REFINE_OUTPUT_COUNT,
                ExaltationConstants.REFINE_TIME_TICKS, MercuryTier.REFINED);
        this.makeRecipe(recipeConsumer, "sublimated_mercury_from_refined_mercury",
                ItemRegistry.REFINED_MERCURY.get(), ExaltationConstants.SUBLIMATE_INPUT_COUNT,
                ItemRegistry.SUBLIMATED_MERCURY.get(), ExaltationConstants.SUBLIMATE_OUTPUT_COUNT,
                ExaltationConstants.SUBLIMATE_TIME_TICKS, MercuryTier.SUBLIMATED);
    }

    private void makeRecipe(BiConsumer<Identifier, JsonObject> recipeConsumer, String id,
                            Item input, int inputCount, Item output, int outputCount, int time, MercuryTier heatTier) {
        recipeConsumer.accept(this.modLoc(id), new Builder(output, outputCount, time, heatTier)
                .sizedIngredient(input, inputCount)
                .build());
    }

    protected class Builder extends RecipeBuilder<Builder> {
        protected Builder(Item result, int count, int time, MercuryTier heatTier) {
            super(RecipeTypeRegistry.MERCURY_EXALTATION);
            this.result(new ItemStackTemplate(result, count));
            this.time(time);
            this.recipe.addProperty("heat_tier", heatTier.getSerializedName());
        }
    }
}
