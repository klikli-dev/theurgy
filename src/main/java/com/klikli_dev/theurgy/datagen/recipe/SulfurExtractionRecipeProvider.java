// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.SulfurExtractionRecipe;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.ItemTagRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.mojang.serialization.JsonOps;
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
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.NotCondition;
import net.neoforged.neoforge.common.conditions.TagEmptyCondition;
import net.neoforged.neoforge.common.crafting.DifferenceIngredient;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Generates {@code sulfur_extraction} recipes for the multiblock Maceration Vessel.
 * <p>
 * Each recipe dissolves an item in Sal Ammoniac and yields one or more principle sulfur aspects.
 * Fails datagen on duplicate/contradictory ingredient entries.
 */
public class SulfurExtractionRecipeProvider extends JsonRecipeProvider {

    public static final int TIME = SulfurExtractionRecipe.DEFAULT_TIME;

    private Map<String, String> seenIngredients = new HashMap<>();

    public SulfurExtractionRecipeProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider, Theurgy.MODID, "sulfur_extraction");
    }

    @Override
    public String getName() {
        return "Theurgy Sulfur Extraction Recipes";
    }

    @Override
    public void buildRecipes(BiConsumer<Identifier, JsonObject> recipeConsumer) {
        this.seenIngredients = new HashMap<>();
        Fluid salAmmoniac = FluidRegistry.SAL_AMMONIAC.get();

        // --- Vegetal / Fermentative (crops, wood, food) ---
        this.sulfurTag("logs", ItemTags.LOGS, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurTag("planks", ItemTags.PLANKS, 4, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurTag("leaves", ItemTags.LEAVES, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurTag("saplings", ItemTags.SAPLINGS, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurTag("small_flowers", ItemTags.SMALL_FLOWERS, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurTag("crops", Tags.Items.CROPS, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurTagExcluding("seeds", Tags.Items.SEEDS, Items.PUMPKIN_SEEDS, 1, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.PUMPKIN_SEEDS, 4, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.APPLE, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.BREAD, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1), out(SulfurAspect.CALORIC, 1));
        this.sulfurItem(Items.HONEYCOMB, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1), out(SulfurAspect.SOLAR, 1));
        this.sulfurItem(Items.SUGAR_CANE, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.BAMBOO, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.KELP, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.MELON_SLICE, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.PUMPKIN, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.SWEET_BERRIES, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.GLOW_BERRIES, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1), out(SulfurAspect.SOLAR, 1));
        this.sulfurItem(Items.COCOA_BEANS, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.BAKED_POTATO, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1), out(SulfurAspect.CALORIC, 1));
        this.sulfurItem(Items.COOKIE, 8, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 3));
        this.sulfurItem(Items.GOLDEN_CARROT, salAmmoniac, 15, out(SulfurAspect.FERMENTATIVE, 1), out(SulfurAspect.SOLAR, 1));

        // --- Stones / Earth / Fixative / Caloric / Solar / Umbral ---
        // Cheap sulfur sources yield a quarter of their original output (4:1 or 1:1 on compressed blocks).
        this.sulfurTag("stone", Tags.Items.STONES, 4, salAmmoniac, 10, out(SulfurAspect.FIXATIVE, 1));
        this.sulfurTag("cobblestone", Tags.Items.COBBLESTONES, 4, salAmmoniac, 10, out(SulfurAspect.FIXATIVE, 1));
        this.sulfurTag("sandstone", Tags.Items.SANDSTONE_BLOCKS, 4, salAmmoniac, 10, out(SulfurAspect.FIXATIVE, 1));
        this.sulfurTag("dirt", ItemTags.DIRT, 4, salAmmoniac, 10, out(SulfurAspect.FIXATIVE, 1));
        this.sulfurTag("sand", Tags.Items.SANDS, 4, salAmmoniac, 10, out(SulfurAspect.VITREOUS, 1));
        this.sulfurTag("gravel", Tags.Items.GRAVELS, 4, salAmmoniac, 10, out(SulfurAspect.FIXATIVE, 1));
        this.sulfurItem(Items.CLAY_BALL, 4, salAmmoniac, 10, out(SulfurAspect.FIXATIVE, 1));
        this.sulfurItem(Items.CLAY, 1, salAmmoniac, 15, out(SulfurAspect.FIXATIVE, 1));
        this.sulfurTag("netherrack", Tags.Items.NETHERRACKS, salAmmoniac, 10, out(SulfurAspect.CALORIC, 1));
        this.sulfurItem(Items.SOUL_SAND, salAmmoniac, 10, out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.SOUL_SOIL, salAmmoniac, 10, out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.BLACKSTONE, salAmmoniac, 10, out(SulfurAspect.FIXATIVE, 1), out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.BASALT, salAmmoniac, 10, out(SulfurAspect.FIXATIVE, 1));
        this.sulfurItem(Items.END_STONE, salAmmoniac, 10, out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.PURPUR_BLOCK, salAmmoniac, 10, out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.OBSIDIAN, salAmmoniac, 15, out(SulfurAspect.FIXATIVE, 1), out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.CRYING_OBSIDIAN, salAmmoniac, 20, out(SulfurAspect.FIXATIVE, 1), out(SulfurAspect.UMBRAL, 2));
        this.sulfurItem(Items.MAGMA_BLOCK, salAmmoniac, 15, out(SulfurAspect.CALORIC, 2));
        this.sulfurItem(Items.SNOWBALL, salAmmoniac, 5, out(SulfurAspect.VITREOUS, 1));
        this.sulfurItem(Items.ICE, salAmmoniac, 10, out(SulfurAspect.VITREOUS, 1));
        this.sulfurItem(Items.PACKED_ICE, salAmmoniac, 15, out(SulfurAspect.VITREOUS, 4));
        this.sulfurItem(Items.BLUE_ICE, salAmmoniac, 20, out(SulfurAspect.VITREOUS, 9));
        this.sulfurTag("glass_blocks", Tags.Items.GLASS_BLOCKS, 4, salAmmoniac, 10, out(SulfurAspect.VITREOUS, 1));
        this.sulfurTag("coals", ItemTags.COALS, salAmmoniac, 10, out(SulfurAspect.CALORIC, 1));
        this.sulfurTag("ores_coal", Tags.Items.ORES_COAL, salAmmoniac, 15, out(SulfurAspect.CALORIC, 2));
        this.sulfurTag("dusts_redstone", Tags.Items.DUSTS_REDSTONE, salAmmoniac, 10, out(SulfurAspect.CALORIC, 1));
        this.sulfurTag("ores_redstone", Tags.Items.ORES_REDSTONE, salAmmoniac, 15, out(SulfurAspect.CALORIC, 3));
        this.sulfurItem(Items.GLOWSTONE_DUST, 4, salAmmoniac, 10, out(SulfurAspect.SOLAR, 1));
        this.sulfurItem(Items.GLOWSTONE, 1, salAmmoniac, 20, out(SulfurAspect.SOLAR, 1));

        // --- Animal and Mob Drops ---
        this.sulfurItem(Items.BEEF, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.COOKED_BEEF, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1), out(SulfurAspect.CALORIC, 1));
        this.sulfurItem(Items.PORKCHOP, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.COOKED_PORKCHOP, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1), out(SulfurAspect.CALORIC, 1));
        this.sulfurItem(Items.MUTTON, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.CHICKEN, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.RABBIT, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.COD, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.SALMON, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.LEATHER, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.FEATHER, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.EGG, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurTag("wool", ItemTags.WOOL, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.INK_SAC, salAmmoniac, 10, out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.GLOW_INK_SAC, salAmmoniac, 10, out(SulfurAspect.SOLAR, 1), out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.BONE, salAmmoniac, 10, out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.ROTTEN_FLESH, salAmmoniac, 10, out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.SPIDER_EYE, salAmmoniac, 10, out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.STRING, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.GUNPOWDER, salAmmoniac, 10, out(SulfurAspect.CALORIC, 1), out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.SLIME_BALL, salAmmoniac, 10, out(SulfurAspect.FERMENTATIVE, 1));
        this.sulfurItem(Items.BLAZE_ROD, salAmmoniac, 15, out(SulfurAspect.CALORIC, 1), out(SulfurAspect.SOLAR, 1));
        this.sulfurItem(Items.BLAZE_POWDER, salAmmoniac, 10, out(SulfurAspect.CALORIC, 1));
        this.sulfurItem(Items.MAGMA_CREAM, salAmmoniac, 15, out(SulfurAspect.CALORIC, 1));
        this.sulfurItem(Items.PHANTOM_MEMBRANE, salAmmoniac, 15, out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.ENDER_PEARL, salAmmoniac, 15, out(SulfurAspect.VITREOUS, 1), out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.PRISMARINE_SHARD, salAmmoniac, 15, out(SulfurAspect.VITREOUS, 1));
        this.sulfurItem(Items.PRISMARINE_CRYSTALS, salAmmoniac, 15, out(SulfurAspect.VITREOUS, 1), out(SulfurAspect.SOLAR, 1));
        this.sulfurItem(Items.GHAST_TEAR, salAmmoniac, 20, out(SulfurAspect.VITREOUS, 1), out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.SHULKER_SHELL, salAmmoniac, 20, out(SulfurAspect.UMBRAL, 2));
        this.sulfurItem(Items.WITHER_SKELETON_SKULL, salAmmoniac, 25, out(SulfurAspect.UMBRAL, 2));
        this.sulfurItem(Items.SKELETON_SKULL, salAmmoniac, 20, out(SulfurAspect.UMBRAL, 1));
        this.sulfurItem(Items.NETHER_STAR, salAmmoniac, 50, out(SulfurAspect.SOLAR, 2), out(SulfurAspect.UMBRAL, 2));

        // --- Metals (finished <= signature cost; raw ~3x ingot's sulfur) ---
        this.sulfurTag("ingots_copper", Tags.Items.INGOTS_COPPER, salAmmoniac, 10,
                out(SulfurAspect.FIXATIVE, 1));
        this.sulfurTag("ingots_iron", Tags.Items.INGOTS_IRON, salAmmoniac, 10,
                out(SulfurAspect.FIXATIVE, 2));
        this.sulfurTag("ingots_zinc", ItemTagRegistry.INGOTS_ZINC, salAmmoniac, 10,
                out(SulfurAspect.FIXATIVE, 1), out(SulfurAspect.VITREOUS, 1));
        this.sulfurTag("ingots_gold", Tags.Items.INGOTS_GOLD, salAmmoniac, 15,
                out(SulfurAspect.SOLAR, 1), out(SulfurAspect.FIXATIVE, 1));
        this.sulfurTag("ingots_brass", ItemTagRegistry.INGOTS_BRASS, salAmmoniac, 15,
                out(SulfurAspect.CALORIC, 1), out(SulfurAspect.SOLAR, 1), out(SulfurAspect.FIXATIVE, 1));
        this.sulfurTag("ingots_netherite", Tags.Items.INGOTS_NETHERITE, salAmmoniac, 40,
                out(SulfurAspect.CALORIC, 1), out(SulfurAspect.FIXATIVE, 1), out(SulfurAspect.UMBRAL, 2));

        this.sulfurTag("storage_blocks_copper", Tags.Items.STORAGE_BLOCKS_COPPER, salAmmoniac, 40,
                out(SulfurAspect.FIXATIVE, 9));
        this.sulfurTag("storage_blocks_iron", Tags.Items.STORAGE_BLOCKS_IRON, salAmmoniac, 40,
                out(SulfurAspect.FIXATIVE, 18));
        this.sulfurTag("storage_blocks_zinc", ItemTagRegistry.STORAGE_BLOCKS_ZINC, salAmmoniac, 40,
                out(SulfurAspect.FIXATIVE, 9), out(SulfurAspect.VITREOUS, 9));
        this.sulfurTag("storage_blocks_gold", Tags.Items.STORAGE_BLOCKS_GOLD, salAmmoniac, 60,
                out(SulfurAspect.SOLAR, 9), out(SulfurAspect.FIXATIVE, 9));
        this.sulfurTag("storage_blocks_brass", ItemTagRegistry.STORAGE_BLOCKS_BRASS, salAmmoniac, 60,
                out(SulfurAspect.CALORIC, 9), out(SulfurAspect.SOLAR, 9), out(SulfurAspect.FIXATIVE, 9));

        // One raw ore provides enough sulfur for 4 ingots at full incubation yield (2 basic / 3 +Pelican / 4 +Pelican+Mold).
        this.sulfurTag("raw_materials_copper", Tags.Items.RAW_MATERIALS_COPPER, salAmmoniac, 15,
                out(SulfurAspect.FIXATIVE, 8));
        this.sulfurTag("raw_materials_iron", Tags.Items.RAW_MATERIALS_IRON, salAmmoniac, 15,
                out(SulfurAspect.FIXATIVE, 12));
        this.sulfurTag("raw_materials_zinc", ItemTagRegistry.RAW_MATERIALS_ZINC, salAmmoniac, 15,
                out(SulfurAspect.FIXATIVE, 4), out(SulfurAspect.VITREOUS, 4));
        this.sulfurTag("raw_materials_gold", Tags.Items.RAW_MATERIALS_GOLD, salAmmoniac, 20,
                out(SulfurAspect.SOLAR, 8), out(SulfurAspect.FIXATIVE, 4));

        this.sulfurTag("ores_copper", Tags.Items.ORES_COPPER, salAmmoniac, 20,
                out(SulfurAspect.FIXATIVE, 10));
        this.sulfurTag("ores_iron", Tags.Items.ORES_IRON, salAmmoniac, 20,
                out(SulfurAspect.FIXATIVE, 12));
        this.sulfurTag("ores_zinc", ItemTagRegistry.ORES_ZINC, salAmmoniac, 20,
                out(SulfurAspect.FIXATIVE, 4), out(SulfurAspect.VITREOUS, 4));
        this.sulfurTag("ores_gold", Tags.Items.ORES_GOLD, salAmmoniac, 25,
                out(SulfurAspect.SOLAR, 8), out(SulfurAspect.FIXATIVE, 4));
        this.sulfurTag("ores_netherite_scrap", Tags.Items.ORES_NETHERITE_SCRAP, salAmmoniac, 40,
                out(SulfurAspect.CALORIC, 1), out(SulfurAspect.UMBRAL, 2));

        // --- Gems / Crystalline (finished <= signature cost) ---
        this.sulfurTag("gems_quartz", Tags.Items.GEMS_QUARTZ, salAmmoniac, 10,
                out(SulfurAspect.VITREOUS, 1));
        this.sulfurTag("gems_lapis", Tags.Items.GEMS_LAPIS, salAmmoniac, 10,
                out(SulfurAspect.VITREOUS, 1));
        this.sulfurTag("gems_emerald", Tags.Items.GEMS_EMERALD, salAmmoniac, 20,
                out(SulfurAspect.FERMENTATIVE, 1), out(SulfurAspect.VITREOUS, 1));
        this.sulfurTag("gems_diamond", Tags.Items.GEMS_DIAMOND, salAmmoniac, 30,
                out(SulfurAspect.FIXATIVE, 1), out(SulfurAspect.VITREOUS, 2));
        this.sulfurTag("gems_amethyst", Tags.Items.GEMS_AMETHYST, salAmmoniac, 10,
                out(SulfurAspect.VITREOUS, 1));
        this.sulfurTag("gems_sal_ammoniac", ItemTagRegistry.GEMS_SAL_AMMONIAC, salAmmoniac, 10,
                out(SulfurAspect.VITREOUS, 1));

        this.sulfurTag("storage_blocks_lapis", Tags.Items.STORAGE_BLOCKS_LAPIS, salAmmoniac, 40,
                out(SulfurAspect.VITREOUS, 9));
        this.sulfurTag("storage_blocks_emerald", Tags.Items.STORAGE_BLOCKS_EMERALD, salAmmoniac, 80,
                out(SulfurAspect.FERMENTATIVE, 9), out(SulfurAspect.VITREOUS, 9));
        this.sulfurTag("storage_blocks_diamond", Tags.Items.STORAGE_BLOCKS_DIAMOND, salAmmoniac, 100,
                out(SulfurAspect.FIXATIVE, 9), out(SulfurAspect.VITREOUS, 18));

        this.sulfurTag("ores_quartz", Tags.Items.ORES_QUARTZ, salAmmoniac, 20,
                out(SulfurAspect.VITREOUS, 3));
        this.sulfurTag("ores_lapis", Tags.Items.ORES_LAPIS, salAmmoniac, 20,
                out(SulfurAspect.VITREOUS, 4));
        this.sulfurTag("ores_emerald", Tags.Items.ORES_EMERALD, salAmmoniac, 30,
                out(SulfurAspect.FERMENTATIVE, 2), out(SulfurAspect.VITREOUS, 3));
        this.sulfurTag("ores_diamond", Tags.Items.ORES_DIAMOND, salAmmoniac, 40,
                out(SulfurAspect.FIXATIVE, 2), out(SulfurAspect.VITREOUS, 4));

        // --- Fermented Matter (organic booster from the multiblock Fermenter) ---
        this.sulfurItem(ItemRegistry.FERMENTED_MATTER.get(), salAmmoniac, 10,
                out(SulfurAspect.FERMENTATIVE, 2));
    }

    private static AspectOutput out(SulfurAspect aspect, int count) {
        return new AspectOutput(aspect, count);
    }

    private void sulfurTag(String suffix, TagKey<Item> tag, Fluid solvent, int solventAmount, AspectOutput... outputs) {
        this.sulfurTag(suffix, tag, 1, solvent, solventAmount, outputs);
    }

    private void sulfurTag(String suffix, TagKey<Item> tag, int inputCount, Fluid solvent, int solventAmount, AspectOutput... outputs) {
        String key = "tag:" + tag.location();
        this.recordIngredient(key, formatOutputs(outputs));

        Identifier id = this.modLoc("sulfur_from_" + suffix);
        this.recipeConsumer.accept(id, new Builder(outputs)
                .sizedIngredient(tag, inputCount)
                .solvent(solvent, solventAmount)
                .build());
    }

    private void sulfurTagExcluding(String suffix, TagKey<Item> tag, ItemLike excluded, int inputCount,
                                    Fluid solvent, int solventAmount, AspectOutput... outputs) {
        String key = "tag:" + tag.location() + "-" + this.name(excluded.asItem());
        this.recordIngredient(key, formatOutputs(outputs));

        Ingredient ingredient = DifferenceIngredient.of(
                Ingredient.of(this.items.getOrThrow(tag)),
                Ingredient.of(excluded)
        );
        Identifier id = this.modLoc("sulfur_from_" + suffix);
        Builder builder = new Builder(outputs)
                .sizedIngredient(ingredient, inputCount)
                .solvent(solvent, solventAmount);
        if (!VANILLA_BACKED_TAGS.contains(tag)) {
            builder.condition(new NotCondition(new TagEmptyCondition<>(tag)));
        }
        this.recipeConsumer.accept(id, builder.build());
    }

    private void sulfurItem(ItemLike item, Fluid solvent, int solventAmount, AspectOutput... outputs) {
        this.sulfurItem(item, 1, solvent, solventAmount, outputs);
    }

    private void sulfurItem(ItemLike item, int inputCount, Fluid solvent, int solventAmount, AspectOutput... outputs) {
        String itemName = this.name(item.asItem());
        String key = "item:" + itemName;
        this.recordIngredient(key, formatOutputs(outputs));

        Identifier id = this.modLoc("sulfur_from_" + itemName);
        this.recipeConsumer.accept(id, new Builder(outputs)
                .sizedIngredient(item, inputCount)
                .solvent(solvent, solventAmount)
                .build());
    }

    private static String formatOutputs(AspectOutput... outputs) {
        List<String> parts = new ArrayList<>(outputs.length);
        for (AspectOutput output : outputs) {
            parts.add(output.aspect.getSerializedName() + ":" + output.count);
        }
        return String.join(",", parts);
    }

    private void recordIngredient(String ingredientKey, String outputSig) {
        String prev = this.seenIngredients.putIfAbsent(ingredientKey, outputSig);
        if (prev != null) {
            throw new IllegalStateException(
                    "Duplicate sulfur extraction recipe for " + ingredientKey
                            + " (existing=" + prev + ", new=" + outputSig + ")"
            );
        }
    }

    private record AspectOutput(SulfurAspect aspect, int count) {
    }

    protected class Builder extends RecipeBuilder<Builder> {
        protected Builder(AspectOutput... outputs) {
            super(RecipeTypeRegistry.SULFUR_EXTRACTION);
            JsonArray resultsArray = new JsonArray();
            for (AspectOutput output : outputs) {
                ItemStackTemplate template = new ItemStackTemplate(PrincipleLookup.itemFor(output.aspect), output.count);
                resultsArray.add(ItemStackTemplate.CODEC.encodeStart(JsonOps.INSTANCE, template).getOrThrow());
            }
            this.recipe.add("results", resultsArray);
            this.time(TIME);
        }

        public Builder solvent(Fluid fluid, int amount) {
            return this.sizedFluidIngredient("solvent", fluid, amount);
        }
    }
}
