// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.recipe;

import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.recipe.MercuryExtractionRecipe;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.ItemTagRegistry;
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

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Generates {@code mercury_extraction} recipes for the multiblock Distillation Chamber.
 * <p>
 * Distillation yields {@link MercuryTier#CRUDE} mercury only; refined and sublimated come from the Exaltation Apparatus.
 * Fails datagen on duplicate/contradictory ingredient entries.
 */
public class MercuryExtractionRecipeProvider extends JsonRecipeProvider {

    public static final int TIME = MercuryExtractionRecipe.DEFAULT_TIME;

    private Map<String, String> seenIngredients = new HashMap<>();

    public MercuryExtractionRecipeProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider, Theurgy.MODID, "mercury_extraction");
    }

    @Override
    public String getName() {
        return "Theurgy Mercury Extraction Recipes";
    }

    @Override
    public void buildRecipes(BiConsumer<Identifier, JsonObject> recipeConsumer) {
        this.seenIngredients = new HashMap<>();

        // --- Stones, Earth, Nether/End basics, Glass, Ice ---
        this.crudeTag("stone", Tags.Items.STONES, 8, 1);
        this.crudeTag("cobblestone", Tags.Items.COBBLESTONES, 8, 1);
        this.crudeTag("sandstone", Tags.Items.SANDSTONE_BLOCKS, 8, 1);
        this.crudeTag("dirt", ItemTags.DIRT, 16, 1);
        this.crudeTag("sand", Tags.Items.SANDS, 12, 1);
        this.crudeTag("gravel", Tags.Items.GRAVELS, 12, 1);
        this.crudeTag("glass_blocks", Tags.Items.GLASS_BLOCKS, 8, 1);
        this.crudeTag("netherrack", Tags.Items.NETHERRACKS, 12, 1);
        this.crudeItem(Items.SOUL_SAND, 8, 1);
        this.crudeItem(Items.SOUL_SOIL, 8, 1);
        this.crudeItem(Items.BLACKSTONE, 8, 1);
        this.crudeItem(Items.END_STONE, 4, 1);
        this.crudeItem(Items.OBSIDIAN, 1, 1);
        this.crudeItem(Items.ICE, 8, 1);
        this.crudeItem(Items.PACKED_ICE, 2, 1);
        this.crudeItem(Items.BLUE_ICE, 1, 2);

        // --- Fuels & Dusts ---
        this.crudeTag("coals", ItemTags.COALS, 2, 1);
        this.crudeTag("ores_coal", Tags.Items.ORES_COAL, 1, 1);
        this.crudeTag("dusts_redstone", Tags.Items.DUSTS_REDSTONE, 2, 1);
        this.crudeTag("ores_redstone", Tags.Items.ORES_REDSTONE, 1, 2);
        this.crudeItem(Items.GLOWSTONE_DUST, 2, 1);

        // --- Wood, Crops, Plants, Food ---
        this.crudeTag("logs", ItemTags.LOGS, 2, 1);
        this.crudeTag("planks", ItemTags.PLANKS, 8, 1);
        this.crudeTag("leaves", ItemTags.LEAVES, 6, 1);
        this.crudeTag("saplings", ItemTags.SAPLINGS, 3, 1);
        this.crudeTag("small_flowers", ItemTags.SMALL_FLOWERS, 3, 1);
        this.crudeTag("crops", Tags.Items.CROPS, 3, 1);
        this.crudeTagExcluding("seeds", Tags.Items.SEEDS, Items.PUMPKIN_SEEDS, 3, 1);
        this.crudeItem(Items.PUMPKIN_SEEDS, 12, 1);
        this.crudeTag("dyes", Tags.Items.DYES, 3, 1);
        this.crudeItem(Items.APPLE, 3, 1);
        this.crudeItem(Items.BREAD, 2, 1);
        this.crudeItem(Items.HONEYCOMB, 2, 1);

        // --- Animal & Mob Drops ---
        this.crudeItem(Items.BEEF, 2, 1);
        this.crudeItem(Items.COOKED_BEEF, 1, 1);
        this.crudeItem(Items.PORKCHOP, 2, 1);
        this.crudeItem(Items.COOKED_PORKCHOP, 1, 1);
        this.crudeItem(Items.MUTTON, 2, 1);
        this.crudeItem(Items.COOKED_MUTTON, 1, 1);
        this.crudeItem(Items.CHICKEN, 2, 1);
        this.crudeItem(Items.COOKED_CHICKEN, 1, 1);
        this.crudeItem(Items.RABBIT, 2, 1);
        this.crudeItem(Items.COOKED_RABBIT, 1, 1);
        this.crudeItem(Items.COD, 2, 1);
        this.crudeItem(Items.COOKED_COD, 1, 1);
        this.crudeItem(Items.SALMON, 2, 1);
        this.crudeItem(Items.COOKED_SALMON, 1, 1);
        this.crudeTag("wool", ItemTags.WOOL, 2, 1);
        this.crudeItem(Items.BONE, 2, 1);
        this.crudeItem(Items.ROTTEN_FLESH, 2, 1);
        this.crudeItem(Items.BLAZE_ROD, 1, 1);
        this.crudeItem(Items.ENDER_PEARL, 1, 1);

        // --- Metals (ingots <= 1 crude per ingot; raw/ore richer) ---
        this.crudeTag("ingots_copper", Tags.Items.INGOTS_COPPER, 1, 1);
        this.crudeTag("ingots_iron", Tags.Items.INGOTS_IRON, 1, 1);
        this.crudeTag("ingots_zinc", ItemTagRegistry.INGOTS_ZINC, 1, 1);
        this.crudeTag("ingots_gold", Tags.Items.INGOTS_GOLD, 1, 1);
        this.crudeTag("ingots_brass", ItemTagRegistry.INGOTS_BRASS, 1, 1);
        this.crudeTag("ingots_netherite", Tags.Items.INGOTS_NETHERITE, 1, 1);

        this.crudeTag("storage_blocks_copper", Tags.Items.STORAGE_BLOCKS_COPPER, 1, 9);
        this.crudeTag("storage_blocks_iron", Tags.Items.STORAGE_BLOCKS_IRON, 1, 9);
        this.crudeTag("storage_blocks_zinc", ItemTagRegistry.STORAGE_BLOCKS_ZINC, 1, 9);
        this.crudeTag("storage_blocks_gold", Tags.Items.STORAGE_BLOCKS_GOLD, 1, 9);
        this.crudeTag("storage_blocks_brass", ItemTagRegistry.STORAGE_BLOCKS_BRASS, 1, 9);

        this.crudeTag("raw_materials_copper", Tags.Items.RAW_MATERIALS_COPPER, 1, 2);
        this.crudeTag("raw_materials_iron", Tags.Items.RAW_MATERIALS_IRON, 1, 2);
        this.crudeTag("raw_materials_zinc", ItemTagRegistry.RAW_MATERIALS_ZINC, 1, 2);
        this.crudeTag("raw_materials_gold", Tags.Items.RAW_MATERIALS_GOLD, 1, 3);

        this.crudeTag("ores_copper", Tags.Items.ORES_COPPER, 1, 3);
        this.crudeTag("ores_iron", Tags.Items.ORES_IRON, 1, 3);
        this.crudeTag("ores_zinc", ItemTagRegistry.ORES_ZINC, 1, 3);
        this.crudeTag("ores_gold", Tags.Items.ORES_GOLD, 1, 4);
        this.crudeTag("ores_netherite_scrap", Tags.Items.ORES_NETHERITE_SCRAP, 1, 4);

        // --- Gems / Crystalline (finished <= 1 crude per gem; ores richer) ---
        this.crudeTag("gems_quartz", Tags.Items.GEMS_QUARTZ, 2, 1);
        this.crudeTag("gems_lapis", Tags.Items.GEMS_LAPIS, 2, 1);
        this.crudeTag("gems_emerald", Tags.Items.GEMS_EMERALD, 1, 1);
        this.crudeTag("gems_diamond", Tags.Items.GEMS_DIAMOND, 1, 1);
        this.crudeTag("gems_amethyst", Tags.Items.GEMS_AMETHYST, 2, 1);
        this.crudeTag("gems_sal_ammoniac", ItemTagRegistry.GEMS_SAL_AMMONIAC, 1, 1);

        this.crudeTag("ores_quartz", Tags.Items.ORES_QUARTZ, 1, 2);
        this.crudeTag("ores_lapis", Tags.Items.ORES_LAPIS, 1, 2);
        this.crudeTag("ores_emerald", Tags.Items.ORES_EMERALD, 1, 3);
        this.crudeTag("ores_diamond", Tags.Items.ORES_DIAMOND, 1, 3);

        // --- Fermented Matter (organic booster from the multiblock Fermenter) ---
        this.crudeItem(ItemRegistry.FERMENTED_MATTER.get(), 1, 1);
    }

    private void crudeTag(String suffix, TagKey<Item> tag, int ingredientCount, int mercuryCount) {
        String key = "tag:" + tag.location();
        String outputSig = "crude:" + mercuryCount + "<-" + ingredientCount;
        this.recordIngredient(key, outputSig);

        Item crude = PrincipleLookup.itemFor(MercuryTier.CRUDE);
        Identifier id = this.modLoc("crude_mercury_from_" + suffix);
        this.recipeConsumer.accept(id, new Builder(crude, mercuryCount)
                .sizedIngredient(tag, ingredientCount)
                .build());
    }

    private void crudeTagExcluding(String suffix, TagKey<Item> tag, ItemLike excluded, int ingredientCount, int mercuryCount) {
        String key = "tag:" + tag.location() + "-" + this.name(excluded.asItem());
        String outputSig = "crude:" + mercuryCount + "<-" + ingredientCount;
        this.recordIngredient(key, outputSig);

        Item crude = PrincipleLookup.itemFor(MercuryTier.CRUDE);
        Ingredient ingredient = DifferenceIngredient.of(
                Ingredient.of(this.items.getOrThrow(tag)),
                Ingredient.of(excluded)
        );
        Identifier id = this.modLoc("crude_mercury_from_" + suffix);
        Builder builder = new Builder(crude, mercuryCount)
                .sizedIngredient(ingredient, ingredientCount);
        if (!VANILLA_BACKED_TAGS.contains(tag)) {
            builder.condition(new NotCondition(new TagEmptyCondition<>(tag)));
        }
        this.recipeConsumer.accept(id, builder.build());
    }

    private void crudeItem(ItemLike item, int ingredientCount, int mercuryCount) {
        String itemName = this.name(item.asItem());
        String key = "item:" + itemName;
        String outputSig = "crude:" + mercuryCount + "<-" + ingredientCount;
        this.recordIngredient(key, outputSig);

        Item crude = PrincipleLookup.itemFor(MercuryTier.CRUDE);
        Identifier id = this.modLoc("crude_mercury_from_" + itemName);
        this.recipeConsumer.accept(id, new Builder(crude, mercuryCount)
                .sizedIngredient(item, ingredientCount)
                .build());
    }

    private void recordIngredient(String ingredientKey, String outputSig) {
        String prev = this.seenIngredients.putIfAbsent(ingredientKey, outputSig);
        if (prev != null) {
            throw new IllegalStateException(
                    "Duplicate mercury extraction recipe for " + ingredientKey
                            + " (existing=" + prev + ", new=" + outputSig + ")"
            );
        }
    }

    protected class Builder extends RecipeBuilder<Builder> {
        protected Builder(ItemLike result, int count) {
            super(RecipeTypeRegistry.MERCURY_EXTRACTION);
            this.result(new ItemStackTemplate(result.asItem(), count));
            this.time(TIME);
        }
    }
}
