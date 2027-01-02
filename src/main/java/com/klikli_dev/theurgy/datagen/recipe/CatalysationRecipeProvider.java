// SPDX-FileCopyrightText: 2022 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.recipe;

import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.recipe.CatalysationRecipe;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public class CatalysationRecipeProvider extends JsonRecipeProvider {

    public static final int PER_TICK = CatalysationRecipe.DEFAULT_MERCURY_FLUX_PER_TICK;

    public CatalysationRecipeProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider, Theurgy.MODID, "catalysation");
    }

    @Override
    public void buildRecipes(BiConsumer<Identifier, JsonObject> recipeConsumer) {
        //one coal = one crude mercury
        //one coal burns 200t in a furnace/generator and usually yields 40 FE / t = 8000FE
        //that means we should make one crude mercury give mercury flux equivalent to 8000 FE
        //let's assume a conversion factor of 1:10 and give 800
        //each purity tier yields 4x the flux of the previous one
        this.makeRecipe("mercury_flux_from_crude_mercury", Ingredient.of(ItemRegistry.CRUDE_MERCURY.get()), 800, PER_TICK);
        this.makeRecipe("mercury_flux_from_refined_mercury", Ingredient.of(ItemRegistry.REFINED_MERCURY.get()), 800 * 4, PER_TICK);
        this.makeRecipe("mercury_flux_from_sublimated_mercury", Ingredient.of(ItemRegistry.SUBLIMATED_MERCURY.get()), 800 * 16, PER_TICK);
    }

    public void makeRecipe(String name, Ingredient ingredient, int totalMercuryFlux, int mercuryFluxPerTick) {
        this.recipeConsumer.accept(
                this.modLoc(name),
                this.makeRecipeJson(
                        ingredient, totalMercuryFlux, mercuryFluxPerTick));
    }

    public JsonObject makeRecipeJson(Ingredient ingredient, int totalMercuryFlux, int mercuryFluxPerTick) {
        var recipe = new CatalysationRecipe(ingredient, totalMercuryFlux, mercuryFluxPerTick);

        var json = CatalysationRecipe.CODEC.codec().encodeStart(this.registryOps, recipe)
                .resultOrPartial(Theurgy.LOGGER::error).get().getAsJsonObject();
        json.addProperty("type", "theurgy:catalysation");
        return json;
    }

    @Override
    public String getName() {
        return "Catalysation Recipes";
    }
}
