// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.recipe;

import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.recipe.SaltExtractionRecipe;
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
 * Generates {@code salt_extraction} recipes for the multiblock Calcination Kiln.
 * <p>
 * Fails datagen on duplicate/contradictory ingredient entries.
 * {@link SaltDomain#AETHERIC} intentionally has no extraction recipe yet (comes from Digestion later).
 */
public class SaltExtractionRecipeProvider extends JsonRecipeProvider {

    public static final int TIME = SaltExtractionRecipe.DEFAULT_TIME;

    private Map<String, String> seenIngredients = new HashMap<>();

    public SaltExtractionRecipeProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider, Theurgy.MODID, "salt_extraction");
    }

    @Override
    public String getName() {
        return "Theurgy Salt Extraction Recipes";
    }

    @Override
    public void buildRecipes(BiConsumer<Identifier, JsonObject> recipeConsumer) {
        this.seenIngredients = new HashMap<>();

        // --- Strata (tier 2): stones, earth, nether/end basics, ice, glass ---
        this.saltTag("stone", Tags.Items.STONES, 1, SaltDomain.STRATA, 1);
        this.saltTag("cobblestone", Tags.Items.COBBLESTONES, 1, SaltDomain.STRATA, 1);
        this.saltTag("sandstone", Tags.Items.SANDSTONE_BLOCKS, 1, SaltDomain.STRATA, 1);
        this.saltTag("dirt", ItemTags.DIRT, 1, SaltDomain.STRATA, 1);
        this.saltTag("sand", Tags.Items.SANDS, 1, SaltDomain.STRATA, 1);
        this.saltTag("gravel", Tags.Items.GRAVELS, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.CLAY_BALL, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.CLAY, 1, SaltDomain.STRATA, 4);
        this.saltTag("netherrack", Tags.Items.NETHERRACKS, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.SOUL_SAND, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.SOUL_SOIL, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.BLACKSTONE, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.BASALT, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.TERRACOTTA, 1, SaltDomain.STRATA, 1);
        this.saltTag("concrete", Tags.Items.CONCRETES, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.CRIMSON_NYLIUM, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.WARPED_NYLIUM, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.END_STONE, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.PURPUR_BLOCK, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.MYCELIUM, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.OBSIDIAN, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.CRYING_OBSIDIAN, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.MAGMA_BLOCK, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.SNOWBALL, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.ICE, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.PACKED_ICE, 1, SaltDomain.STRATA, 4);
        this.saltItem(Items.BLUE_ICE, 1, SaltDomain.STRATA, 9);
        this.saltTag("glass_blocks", Tags.Items.GLASS_BLOCKS, 1, SaltDomain.STRATA, 1);
        this.saltTag("coals", ItemTags.COALS, 1, SaltDomain.STRATA, 1);
        this.saltTag("ores_coal", Tags.Items.ORES_COAL, 1, SaltDomain.STRATA, 2);
        this.saltTag("dusts_redstone", Tags.Items.DUSTS_REDSTONE, 1, SaltDomain.STRATA, 1);
        this.saltTag("ores_redstone", Tags.Items.ORES_REDSTONE, 1, SaltDomain.STRATA, 3);
        this.saltItem(Items.GLOWSTONE_DUST, 1, SaltDomain.STRATA, 1);
        this.saltItem(Items.GLOWSTONE, 1, SaltDomain.STRATA, 4);
        this.saltItem(ItemRegistry.CRYSTALLIZED_WATER.get(), 1, SaltDomain.STRATA, 2);
        this.saltItem(ItemRegistry.CRYSTALLIZED_LAVA.get(), 1, SaltDomain.STRATA, 4);

        // --- Vegetal (tier 1): wood, crops, food ---
        this.saltTag("logs", ItemTags.LOGS, 1, SaltDomain.VEGETAL, 1);
        this.saltTag("planks", ItemTags.PLANKS, 4, SaltDomain.VEGETAL, 1);
        this.saltTag("leaves", ItemTags.LEAVES, 1, SaltDomain.VEGETAL, 1);
        this.saltTag("saplings", ItemTags.SAPLINGS, 1, SaltDomain.VEGETAL, 1);
        this.saltTag("small_flowers", ItemTags.SMALL_FLOWERS, 1, SaltDomain.VEGETAL, 1);
        this.saltTag("crops", Tags.Items.CROPS, 1, SaltDomain.VEGETAL, 1);
        this.saltTagExcluding("seeds", Tags.Items.SEEDS, Items.PUMPKIN_SEEDS, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.PUMPKIN_SEEDS, 4, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.APPLE, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.BREAD, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.HONEYCOMB, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.SUGAR_CANE, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.BAMBOO, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.KELP, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.MELON_SLICE, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.PUMPKIN, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.SWEET_BERRIES, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.GLOW_BERRIES, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.COCOA_BEANS, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.BROWN_MUSHROOM, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.RED_MUSHROOM, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.CRIMSON_FUNGUS, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.WARPED_FUNGUS, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.BAKED_POTATO, 1, SaltDomain.VEGETAL, 1);
        this.saltItem(Items.COOKIE, 8, SaltDomain.VEGETAL, 3);
        this.saltItem(Items.GOLDEN_CARROT, 1, SaltDomain.VEGETAL, 1);

        // --- Animus (tier 1): animal and mob drops ---
        this.saltItem(Items.BEEF, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.COOKED_BEEF, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.PORKCHOP, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.COOKED_PORKCHOP, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.MUTTON, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.COOKED_MUTTON, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.CHICKEN, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.COOKED_CHICKEN, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.RABBIT, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.COOKED_RABBIT, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.COD, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.COOKED_COD, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.SALMON, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.COOKED_SALMON, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.TROPICAL_FISH, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.PUFFERFISH, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.LEATHER, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.FEATHER, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.EGG, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.RABBIT_HIDE, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.INK_SAC, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.GLOW_INK_SAC, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.TURTLE_SCUTE, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.ARMADILLO_SCUTE, 1, SaltDomain.ANIMUS, 1);
        this.saltTag("wool", ItemTags.WOOL, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.ROTTEN_FLESH, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.SPIDER_EYE, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.STRING, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.GUNPOWDER, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.BONE, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.BONE_MEAL, 3, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.SLIME_BALL, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.BLAZE_ROD, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.BLAZE_POWDER, 2, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.PHANTOM_MEMBRANE, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.MAGMA_CREAM, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.ENDER_PEARL, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.PRISMARINE_SHARD, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.PRISMARINE_CRYSTALS, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.GHAST_TEAR, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.SHULKER_SHELL, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.RABBIT_FOOT, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.WITHER_SKELETON_SKULL, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.SKELETON_SKULL, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.NETHER_STAR, 1, SaltDomain.ANIMUS, 1);
        this.saltItem(Items.HEART_OF_THE_SEA, 1, SaltDomain.ANIMUS, 1);

        // --- Metallic (tier 3): metals via c: tags (excludes netherite, which is aetheric) ---
        // Finished ingots yield at most 1 salt (<= signature cost). Raw/ore are richer (unfixed matter).
        this.saltTag("ingots_iron", Tags.Items.INGOTS_IRON, 1, SaltDomain.METALLIC, 1);
        this.saltTag("ingots_copper", Tags.Items.INGOTS_COPPER, 1, SaltDomain.METALLIC, 1);
        this.saltTag("ingots_gold", Tags.Items.INGOTS_GOLD, 1, SaltDomain.METALLIC, 1);
        this.saltTag("ingots_zinc", ItemTagRegistry.INGOTS_ZINC, 1, SaltDomain.METALLIC, 1);
        this.saltTag("ingots_brass", ItemTagRegistry.INGOTS_BRASS, 1, SaltDomain.METALLIC, 1);

        this.saltTag("nuggets_iron", Tags.Items.NUGGETS_IRON, 9, SaltDomain.METALLIC, 1);
        this.saltTag("nuggets_gold", Tags.Items.NUGGETS_GOLD, 9, SaltDomain.METALLIC, 1);
        this.saltTag("nuggets_zinc", ItemTagRegistry.NUGGETS_ZINC, 9, SaltDomain.METALLIC, 1);
        this.saltTag("nuggets_brass", ItemTagRegistry.NUGGETS_BRASS, 9, SaltDomain.METALLIC, 1);

        this.saltTag("storage_blocks_iron", Tags.Items.STORAGE_BLOCKS_IRON, 1, SaltDomain.METALLIC, 9);
        this.saltTag("storage_blocks_copper", Tags.Items.STORAGE_BLOCKS_COPPER, 1, SaltDomain.METALLIC, 9);
        this.saltTag("storage_blocks_gold", Tags.Items.STORAGE_BLOCKS_GOLD, 1, SaltDomain.METALLIC, 9);
        this.saltTag("storage_blocks_zinc", ItemTagRegistry.STORAGE_BLOCKS_ZINC, 1, SaltDomain.METALLIC, 9);
        this.saltTag("storage_blocks_brass", ItemTagRegistry.STORAGE_BLOCKS_BRASS, 1, SaltDomain.METALLIC, 9);

        this.saltTag("raw_materials_iron", Tags.Items.RAW_MATERIALS_IRON, 1, SaltDomain.METALLIC, 3);
        this.saltTag("raw_materials_copper", Tags.Items.RAW_MATERIALS_COPPER, 1, SaltDomain.METALLIC, 3);
        this.saltTag("raw_materials_gold", Tags.Items.RAW_MATERIALS_GOLD, 1, SaltDomain.METALLIC, 3);
        this.saltTag("raw_materials_zinc", ItemTagRegistry.RAW_MATERIALS_ZINC, 1, SaltDomain.METALLIC, 3);

        this.saltTag("ores_iron", Tags.Items.ORES_IRON, 1, SaltDomain.METALLIC, 3);
        this.saltTag("ores_copper", Tags.Items.ORES_COPPER, 1, SaltDomain.METALLIC, 4);
        this.saltTag("ores_gold", Tags.Items.ORES_GOLD, 1, SaltDomain.METALLIC, 3);
        this.saltTag("ores_zinc", ItemTagRegistry.ORES_ZINC, 1, SaltDomain.METALLIC, 3);

        // --- Crystalline (tier 3): gems and crystals ---
        this.saltTag("gems_quartz", Tags.Items.GEMS_QUARTZ, 1, SaltDomain.CRYSTALLINE, 1);
        this.saltTag("gems_lapis", Tags.Items.GEMS_LAPIS, 1, SaltDomain.CRYSTALLINE, 1);
        this.saltTag("gems_emerald", Tags.Items.GEMS_EMERALD, 1, SaltDomain.CRYSTALLINE, 1);
        this.saltTag("gems_diamond", Tags.Items.GEMS_DIAMOND, 1, SaltDomain.CRYSTALLINE, 1);
        this.saltTag("gems_amethyst", Tags.Items.GEMS_AMETHYST, 1, SaltDomain.CRYSTALLINE, 1);
        this.saltTag("gems_sal_ammoniac", ItemTagRegistry.GEMS_SAL_AMMONIAC, 1, SaltDomain.CRYSTALLINE, 1);

        this.saltTag("storage_blocks_lapis", Tags.Items.STORAGE_BLOCKS_LAPIS, 1, SaltDomain.CRYSTALLINE, 9);
        this.saltTag("storage_blocks_emerald", Tags.Items.STORAGE_BLOCKS_EMERALD, 1, SaltDomain.CRYSTALLINE, 9);
        this.saltTag("storage_blocks_diamond", Tags.Items.STORAGE_BLOCKS_DIAMOND, 1, SaltDomain.CRYSTALLINE, 9);

        this.saltTag("ores_quartz", Tags.Items.ORES_QUARTZ, 1, SaltDomain.CRYSTALLINE, 3);
        this.saltTag("ores_lapis", Tags.Items.ORES_LAPIS, 1, SaltDomain.CRYSTALLINE, 4);
        this.saltTag("ores_emerald", Tags.Items.ORES_EMERALD, 1, SaltDomain.CRYSTALLINE, 3);
        this.saltTag("ores_diamond", Tags.Items.ORES_DIAMOND, 1, SaltDomain.CRYSTALLINE, 3);
    }

    private void saltTag(String suffix, TagKey<Item> tag, int ingredientCount, SaltDomain domain, int resultCount) {
        String key = "tag:" + tag.location();
        String outputSig = domain.getSerializedName() + ":" + resultCount + "<-" + ingredientCount;
        this.recordIngredient(key, outputSig);

        Item result = PrincipleLookup.itemFor(domain);
        Identifier id = this.modLoc(domain.getSerializedName() + "_salt_from_" + suffix);
        this.recipeConsumer.accept(id, new Builder(result, resultCount)
                .sizedIngredient(tag, ingredientCount)
                .build());
    }

    private void saltTagExcluding(String suffix, TagKey<Item> tag, ItemLike excluded, int ingredientCount,
                                  SaltDomain domain, int resultCount) {
        String key = "tag:" + tag.location() + "-" + this.name(excluded.asItem());
        String outputSig = domain.getSerializedName() + ":" + resultCount + "<-" + ingredientCount;
        this.recordIngredient(key, outputSig);

        Ingredient ingredient = DifferenceIngredient.of(
                Ingredient.of(this.items.getOrThrow(tag)),
                Ingredient.of(excluded)
        );
        Item result = PrincipleLookup.itemFor(domain);
        Identifier id = this.modLoc(domain.getSerializedName() + "_salt_from_" + suffix);
        Builder builder = new Builder(result, resultCount)
                .sizedIngredient(ingredient, ingredientCount);
        if (!VANILLA_BACKED_TAGS.contains(tag)) {
            builder.condition(new NotCondition(new TagEmptyCondition<>(tag)));
        }
        this.recipeConsumer.accept(id, builder.build());
    }

    private void saltItem(ItemLike item, int ingredientCount, SaltDomain domain, int resultCount) {
        String itemName = this.name(item.asItem());
        String key = "item:" + itemName;
        String outputSig = domain.getSerializedName() + ":" + resultCount + "<-" + ingredientCount;
        this.recordIngredient(key, outputSig);

        Item result = PrincipleLookup.itemFor(domain);
        Identifier id = this.modLoc(domain.getSerializedName() + "_salt_from_" + itemName);
        this.recipeConsumer.accept(id, new Builder(result, resultCount)
                .sizedIngredient(item, ingredientCount)
                .build());
    }

    private void recordIngredient(String ingredientKey, String outputSig) {
        String prev = this.seenIngredients.putIfAbsent(ingredientKey, outputSig);
        if (prev != null) {
            throw new IllegalStateException(
                    "Duplicate salt extraction recipe for " + ingredientKey
                            + " (existing=" + prev + ", new=" + outputSig + ")"
            );
        }
    }

    protected class Builder extends RecipeBuilder<Builder> {
        protected Builder(ItemLike result, int count) {
            super(RecipeTypeRegistry.SALT_EXTRACTION);
            this.result(new ItemStackTemplate(result.asItem(), count));
            this.time(TIME);
        }
    }
}
