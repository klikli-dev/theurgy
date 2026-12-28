// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.recipe;

import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter.FermentationConstants;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.conditions.TagEmptyCondition;
import net.neoforged.neoforge.common.crafting.DifferenceIngredient;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Generates {@code matter_fermentation} recipes for the multiblock Fermenter.
 * <p>
 * Covers plausibly organic crops, flora, and mob drops that have direct {@code fermentative_sulfur} or
 * {@code crude_mercury} extraction recipes. Excludes minerals/gems (emerald), metallic foods (golden carrot),
 * and ambiguous tags (dyes). Crafted items that multiply their inputs (planks, cookies, pumpkin seeds)
 * require a full crafting batch so crafting first grants no extra yield.
 */
public class MatterFermentationRecipeProvider extends JsonRecipeProvider {

    private final Set<String> seenIngredients = new LinkedHashSet<>();

    public MatterFermentationRecipeProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider, Theurgy.MODID, "matter_fermentation");
    }

    @Override
    public String getName() {
        return "Theurgy Matter Fermentation Recipes";
    }

    @Override
    public void buildRecipes(BiConsumer<Identifier, JsonObject> recipeConsumer) {
        this.seenIngredients.clear();

        // --- Tags (c: preferred, no overlapping tags) ---
        this.fermentTag(recipeConsumer, "crops", Tags.Items.CROPS, 1, 1);
        this.fermentTagExcluding(recipeConsumer, "seeds", Tags.Items.SEEDS, Items.PUMPKIN_SEEDS, 1, 1);
        this.fermentTag(recipeConsumer, "logs", ItemTags.LOGS, 1, 1);
        this.fermentTag(recipeConsumer, "planks", ItemTags.PLANKS, 4, 1);
        this.fermentTag(recipeConsumer, "saplings", ItemTags.SAPLINGS, 1, 1);
        this.fermentTag(recipeConsumer, "leaves", ItemTags.LEAVES, 1, 1);
        this.fermentTag(recipeConsumer, "small_flowers", ItemTags.SMALL_FLOWERS, 1, 1);
        this.fermentTag(recipeConsumer, "wool", ItemTags.WOOL, 1, 1);

        // --- Crafted items batched to match their crafting ratio ---
        this.fermentItem(recipeConsumer, Items.COOKIE, 8, 3);
        this.fermentItem(recipeConsumer, Items.PUMPKIN_SEEDS, 4, 1);

        // --- Flora & produce ---
        this.fermentItem(recipeConsumer, Items.APPLE, 1, 1);
        this.fermentItem(recipeConsumer, Items.BAMBOO, 1, 1);
        this.fermentItem(recipeConsumer, Items.COCOA_BEANS, 1, 1);
        this.fermentItem(recipeConsumer, Items.GLOW_BERRIES, 1, 1);
        this.fermentItem(recipeConsumer, Items.HONEYCOMB, 1, 1);
        this.fermentItem(recipeConsumer, Items.KELP, 1, 1);
        this.fermentItem(recipeConsumer, Items.MELON_SLICE, 1, 1);
        this.fermentItem(recipeConsumer, Items.PUMPKIN, 1, 1);
        this.fermentItem(recipeConsumer, Items.SUGAR_CANE, 1, 1);
        this.fermentItem(recipeConsumer, Items.SWEET_BERRIES, 1, 1);

        // --- Baked / cooked foods (organic; 1:1 avoids smelting-to-double exploits) ---
        this.fermentItem(recipeConsumer, Items.BREAD, 1, 1);
        this.fermentItem(recipeConsumer, Items.BAKED_POTATO, 1, 1);
        this.fermentItem(recipeConsumer, Items.COOKED_BEEF, 1, 1);
        this.fermentItem(recipeConsumer, Items.COOKED_CHICKEN, 1, 1);
        this.fermentItem(recipeConsumer, Items.COOKED_COD, 1, 1);
        this.fermentItem(recipeConsumer, Items.COOKED_MUTTON, 1, 1);
        this.fermentItem(recipeConsumer, Items.COOKED_PORKCHOP, 1, 1);
        this.fermentItem(recipeConsumer, Items.COOKED_RABBIT, 1, 1);
        this.fermentItem(recipeConsumer, Items.COOKED_SALMON, 1, 1);

        // --- Raw meats, fish & mob drops ---
        this.fermentItem(recipeConsumer, Items.BEEF, 1, 1);
        this.fermentItem(recipeConsumer, Items.CHICKEN, 1, 1);
        this.fermentItem(recipeConsumer, Items.COD, 1, 1);
        this.fermentItem(recipeConsumer, Items.MUTTON, 1, 1);
        this.fermentItem(recipeConsumer, Items.PORKCHOP, 1, 1);
        this.fermentItem(recipeConsumer, Items.RABBIT, 1, 1);
        this.fermentItem(recipeConsumer, Items.SALMON, 1, 1);
        this.fermentItem(recipeConsumer, Items.BONE, 1, 1);
        this.fermentItem(recipeConsumer, Items.EGG, 1, 1);
        this.fermentItem(recipeConsumer, Items.FEATHER, 1, 1);
        this.fermentItem(recipeConsumer, Items.LEATHER, 1, 1);
        this.fermentItem(recipeConsumer, Items.ROTTEN_FLESH, 1, 1);
        this.fermentItem(recipeConsumer, Items.SLIME_BALL, 1, 1);
        this.fermentItem(recipeConsumer, Items.STRING, 1, 1);
    }

    private void fermentTag(BiConsumer<Identifier, JsonObject> consumer, String suffix,
                            TagKey<Item> tag, int inputCount, int outputCount) {
        String key = "tag:" + tag.location();
        if (!this.seenIngredients.add(key)) {
            throw new IllegalStateException("Duplicate matter fermentation recipe for " + key);
        }
        Identifier id = this.modLoc("fermented_matter_from_" + suffix);
        consumer.accept(id, new Builder(outputCount)
                .sizedIngredient(tag, inputCount)
                .water(FermentationConstants.DEFAULT_WATER_AMOUNT)
                .build());
    }

    private void fermentTagExcluding(BiConsumer<Identifier, JsonObject> consumer, String suffix,
                                     TagKey<Item> tag, ItemLike excluded, int inputCount, int outputCount) {
        String key = "tag:" + tag.location() + "-" + this.name(excluded.asItem());
        if (!this.seenIngredients.add(key)) {
            throw new IllegalStateException("Duplicate matter fermentation recipe for " + key);
        }
        Ingredient ingredient = DifferenceIngredient.of(
                Ingredient.of(this.items.getOrThrow(tag)),
                Ingredient.of(excluded)
        );
        Identifier id = this.modLoc("fermented_matter_from_" + suffix);
        Builder builder = new Builder(outputCount)
                .sizedIngredient(ingredient, inputCount)
                .water(FermentationConstants.DEFAULT_WATER_AMOUNT);
        if (!VANILLA_BACKED_TAGS.contains(tag)) {
            builder.condition(new NotCondition(new TagEmptyCondition<>(tag)));
        }
        consumer.accept(id, builder.build());
    }

    private void fermentItem(BiConsumer<Identifier, JsonObject> consumer, ItemLike item,
                             int inputCount, int outputCount) {
        String itemName = this.name(item.asItem());
        String key = "item:" + itemName;
        if (!this.seenIngredients.add(key)) {
            throw new IllegalStateException("Duplicate matter fermentation recipe for " + key);
        }
        Identifier id = this.modLoc("fermented_matter_from_" + itemName);
        consumer.accept(id, new Builder(outputCount)
                .sizedIngredient(item, inputCount)
                .water(FermentationConstants.DEFAULT_WATER_AMOUNT)
                .build());
    }

    protected class Builder extends RecipeBuilder<Builder> {
        protected Builder(int outputCount) {
            super(RecipeTypeRegistry.MATTER_FERMENTATION);
            this.result(new ItemStackTemplate(ItemRegistry.FERMENTED_MATTER.get(), outputCount));
            this.time(FermentationConstants.BASE_TIME_TICKS);
        }

        public Builder water(int amount) {
            this.recipe.addProperty("water", amount);
            return this;
        }
    }
}
