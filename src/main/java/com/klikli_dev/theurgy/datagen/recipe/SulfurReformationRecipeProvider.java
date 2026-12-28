// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.recipe;

import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationConstants;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Generates all 30 directed {@code sulfur_reformation} recipes for the Reformation Still:
 * every pair of different sulfur aspects, with time and flux determined by the shorter way around the wheel.
 */
public class SulfurReformationRecipeProvider extends JsonRecipeProvider {

    public SulfurReformationRecipeProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider, Theurgy.MODID, "sulfur_reformation");
    }

    @Override
    public String getName() {
        return "Theurgy Sulfur Reformation Recipes";
    }

    @Override
    public void buildRecipes(BiConsumer<Identifier, JsonObject> recipeConsumer) {
        int count = 0;
        for (SulfurAspect source : SulfurAspect.values()) {
            for (SulfurAspect target : SulfurAspect.values()) {
                if (source == target) {
                    continue;
                }
                int steps = ReformationConstants.wheelSteps(source, target);
                Identifier id = this.modLoc(target.getSerializedName() + "_sulfur_from_" + source.getSerializedName() + "_sulfur");
                recipeConsumer.accept(id, new Builder(source, target, steps).build());
                count++;
            }
        }
        if (count != 30) {
            throw new IllegalStateException("Expected 30 directed sulfur reformation recipes, generated " + count);
        }
    }

    protected class Builder extends RecipeBuilder<Builder> {
        protected Builder(SulfurAspect source, SulfurAspect target, int steps) {
            super(RecipeTypeRegistry.SULFUR_REFORMATION);
            this.recipe.addProperty("source", source.getSerializedName());
            this.recipe.addProperty("target", target.getSerializedName());
            this.time(ReformationConstants.timeForSteps(steps));
            this.recipe.addProperty("flux", ReformationConstants.fluxForSteps(steps));
        }
    }
}
