// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.recipe.CrucibleRecipe;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.ItemTagRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.conditions.TagEmptyCondition;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Generates {@code crucible} recipes for the early-tier Crucible:
 * <ul>
 *     <li>Raw ore refining: 150% unground, 200% ground via a Grinder connected through brass pipes; smelting aids
 *     add another 25 percentage points each on ground ore, up to 250%.</li>
 *     <li>Brass alloying: copper ingot + zinc ingot -> 2 brass ingots.</li>
 * </ul>
 */
public class CrucibleRecipeProvider extends JsonRecipeProvider {

    public CrucibleRecipeProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider, Theurgy.MODID, "crucible");
    }

    @Override
    public String getName() {
        return "Theurgy Crucible Recipes";
    }

    @Override
    public void buildRecipes(BiConsumer<Identifier, JsonObject> recipeConsumer) {
        this.rawOre("copper_ingot_from_raw_copper", Tags.Items.RAW_MATERIALS_COPPER, Items.COPPER_INGOT);
        this.rawOre("iron_ingot_from_raw_iron", Tags.Items.RAW_MATERIALS_IRON, Items.IRON_INGOT);
        this.rawOre("gold_ingot_from_raw_gold", Tags.Items.RAW_MATERIALS_GOLD, Items.GOLD_INGOT);
        this.rawOre("zinc_ingot_from_raw_zinc", ItemTagRegistry.RAW_MATERIALS_ZINC, ItemRegistry.ZINC_INGOT.get());

        // Brass alloying replaces the placeholder crafting table recipe.
        this.recipeConsumer.accept(this.modLoc("brass_ingot_from_copper_and_zinc"),
                new Builder(ItemRegistry.BRASS_INGOT.get(), 2)
                        .addIngredient(Tags.Items.INGOTS_COPPER, 1)
                        .addIngredient(ItemTagRegistry.INGOTS_ZINC, 1)
                        .yieldPercent(100)
                        .groundYieldPercent(100)
                        .time(200)
                        .build());
    }

    private void rawOre(String name, TagKey<Item> rawTag, ItemLike ingot) {
        this.recipeConsumer.accept(this.modLoc(name),
                new Builder(ingot, 1)
                        .addIngredient(rawTag, 1)
                        .yieldPercent(CrucibleRecipe.DEFAULT_YIELD_PERCENT)
                        .groundYieldPercent(CrucibleRecipe.DEFAULT_GROUND_YIELD_PERCENT)
                        .time(CrucibleRecipe.DEFAULT_TIME)
                        .build());
    }

    protected class Builder extends RecipeBuilder<Builder> {
        private final JsonArray ingredients = new JsonArray();

        protected Builder(ItemLike result, int count) {
            super(RecipeTypeRegistry.CRUCIBLE);
            this.recipe.add("ingredients", this.ingredients);
            this.result(new ItemStackTemplate(result.asItem(), count));
            this.time(CrucibleRecipe.DEFAULT_TIME);
        }

        public Builder addIngredient(TagKey<Item> tag, int amount) {
            this.ingredients.add(SizedIngredient.NESTED_CODEC.encodeStart(
                    CrucibleRecipeProvider.this.registryOps,
                    new SizedIngredient(Ingredient.of(CrucibleRecipeProvider.this.items.getOrThrow(tag)), amount)
            ).getOrThrow());
            if (!VANILLA_BACKED_TAGS.contains(tag)) {
                this.condition(new NotCondition(new TagEmptyCondition<>(tag)));
            }
            return this.getThis();
        }

        public Builder addIngredient(ItemLike item, int amount) {
            this.ingredients.add(SizedIngredient.NESTED_CODEC.encodeStart(
                    CrucibleRecipeProvider.this.registryOps,
                    new SizedIngredient(Ingredient.of(item), amount)
            ).getOrThrow());
            return this.getThis();
        }

        public Builder yieldPercent(int yieldPercent) {
            this.recipe.addProperty("yield_percent", yieldPercent);
            return this.getThis();
        }

        public Builder groundYieldPercent(int groundYieldPercent) {
            this.recipe.addProperty("ground_yield_percent", groundYieldPercent);
            return this.getThis();
        }
    }
}
