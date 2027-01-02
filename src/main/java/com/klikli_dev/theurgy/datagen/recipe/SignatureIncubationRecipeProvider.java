// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.recipe;

import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.FindTarget;
import com.klikli_dev.theurgy.content.recipe.result.RecipeResult;
import com.klikli_dev.theurgy.registry.BlockTagRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Generates starter {@code signature_incubation} recipes covering all 6 salt domains,
 * all 3 mercury tiers, and 1-, 2-, and 3-aspect signatures.
 * <p>
 * Fails datagen if any two generated recipes share the same {@link IncubationSignature}.
 */
public class SignatureIncubationRecipeProvider extends JsonRecipeProvider {

    private Map<IncubationSignature, Identifier> seenSignatures = new HashMap<>();

    public SignatureIncubationRecipeProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider, Theurgy.MODID, "signature_incubation");
    }

    @Override
    public String getName() {
        return "Theurgy Signature Incubation Recipes";
    }

    @Override
    public void buildRecipes(BiConsumer<Identifier, JsonObject> recipeConsumer) {
        this.seenSignatures = new HashMap<>();

        // Vegetal (tier 1) — wood, crops, food
        this.makeRecipe(Items.OAK_LOG,
                IncubationSignature.of(SaltDomain.VEGETAL, MercuryTier.CRUDE,
                        SulfurAspect.FERMENTATIVE, 1),
                80);
        this.makeRecipe(Items.APPLE,
                IncubationSignature.of(SaltDomain.VEGETAL, MercuryTier.CRUDE,
                        SulfurAspect.FERMENTATIVE, 2),
                80);
        this.makeRecipe(Items.BREAD,
                IncubationSignature.of(SaltDomain.VEGETAL, MercuryTier.CRUDE,
                        SulfurAspect.FERMENTATIVE, 1, SulfurAspect.CALORIC, 1),
                100);
        this.makeRecipe(Items.HONEYCOMB,
                IncubationSignature.of(SaltDomain.VEGETAL, MercuryTier.REFINED,
                        SulfurAspect.FERMENTATIVE, 1, SulfurAspect.SOLAR, 2),
                120);

        // Animus (tier 1) — mob drops
        this.makeRecipe(Items.BONE,
                IncubationSignature.of(SaltDomain.ANIMUS, MercuryTier.CRUDE,
                        SulfurAspect.UMBRAL, 1),
                80);
        this.makeRecipe(Items.ROTTEN_FLESH,
                IncubationSignature.of(SaltDomain.ANIMUS, MercuryTier.CRUDE,
                        SulfurAspect.FERMENTATIVE, 1, SulfurAspect.UMBRAL, 1),
                80);
        this.makeRecipe(Items.BLAZE_ROD,
                IncubationSignature.of(SaltDomain.ANIMUS, MercuryTier.REFINED,
                        SulfurAspect.CALORIC, 2, SulfurAspect.SOLAR, 1),
                140);
        this.makeRecipe(Items.ENDER_PEARL,
                IncubationSignature.of(SaltDomain.ANIMUS, MercuryTier.REFINED,
                        SulfurAspect.VITREOUS, 1, SulfurAspect.UMBRAL, 2),
                140);

        // Strata (tier 2) — stone, fuels, dusts
        this.makeRecipe(Items.COBBLESTONE,
                IncubationSignature.of(SaltDomain.STRATA, MercuryTier.CRUDE,
                        SulfurAspect.FIXATIVE, 1),
                80);
        this.makeRecipe(Items.COAL,
                IncubationSignature.of(SaltDomain.STRATA, MercuryTier.CRUDE,
                        SulfurAspect.CALORIC, 1, SulfurAspect.FIXATIVE, 1),
                100, FindTarget.ofTag(Tags.Blocks.ORES_COAL));
        this.makeRecipe(Items.REDSTONE,
                IncubationSignature.of(SaltDomain.STRATA, MercuryTier.CRUDE,
                        SulfurAspect.CALORIC, 2),
                100, FindTarget.ofTag(Tags.Blocks.ORES_REDSTONE));
        this.makeRecipe(ItemRegistry.CRYSTALLIZED_LAVA.get(),
                IncubationSignature.of(SaltDomain.STRATA, MercuryTier.CRUDE,
                        SulfurAspect.CALORIC, 2, SulfurAspect.FIXATIVE, 1),
                120);
        this.makeRecipe(Items.GLOWSTONE_DUST,
                IncubationSignature.of(SaltDomain.STRATA, MercuryTier.REFINED,
                        SulfurAspect.CALORIC, 1, SulfurAspect.SOLAR, 2),
                120);
        this.makeRecipe(Items.OBSIDIAN,
                IncubationSignature.of(SaltDomain.STRATA, MercuryTier.REFINED,
                        SulfurAspect.FIXATIVE, 2, SulfurAspect.UMBRAL, 1),
                140);

        // Metallic (tier 3) — base metals cheap (2-3 parts), noble/alloy refined
        this.makeRecipe(Items.COPPER_INGOT,
                IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE,
                        SulfurAspect.FIXATIVE, 2),
                100, FindTarget.ofTag(Tags.Blocks.ORES_COPPER));
        this.makeRecipe(Items.IRON_INGOT,
                IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE,
                        SulfurAspect.FIXATIVE, 3),
                120, FindTarget.ofTag(Tags.Blocks.ORES_IRON));
        this.makeRecipe(ItemRegistry.ZINC_INGOT.get(),
                IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE,
                        SulfurAspect.FIXATIVE, 1, SulfurAspect.VITREOUS, 1),
                100, FindTarget.ofTag(BlockTagRegistry.ZINC_ORES));
        this.makeRecipe(Items.GOLD_INGOT,
                IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.REFINED,
                        SulfurAspect.SOLAR, 2, SulfurAspect.FIXATIVE, 1),
                140, FindTarget.ofTag(Tags.Blocks.ORES_GOLD));
        this.makeRecipe(ItemRegistry.BRASS_INGOT.get(),
                IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.REFINED,
                        SulfurAspect.CALORIC, 1, SulfurAspect.SOLAR, 1, SulfurAspect.FIXATIVE, 1),
                160);

        // Crystalline (tier 3) — gems and lattices
        this.makeRecipe(Items.QUARTZ,
                IncubationSignature.of(SaltDomain.CRYSTALLINE, MercuryTier.CRUDE,
                        SulfurAspect.VITREOUS, 1),
                100, FindTarget.ofBlock(Blocks.NETHER_QUARTZ_ORE));
        this.makeRecipe(Items.LAPIS_LAZULI,
                IncubationSignature.of(SaltDomain.CRYSTALLINE, MercuryTier.CRUDE,
                        SulfurAspect.VITREOUS, 2),
                100, FindTarget.ofTag(Tags.Blocks.ORES_LAPIS));
        this.makeRecipe(Items.EMERALD,
                IncubationSignature.of(SaltDomain.CRYSTALLINE, MercuryTier.REFINED,
                        SulfurAspect.FERMENTATIVE, 1, SulfurAspect.VITREOUS, 2),
                140, FindTarget.ofTag(Tags.Blocks.ORES_EMERALD));
        this.makeRecipe(Items.DIAMOND,
                IncubationSignature.of(SaltDomain.CRYSTALLINE, MercuryTier.SUBLIMATED,
                        SulfurAspect.FIXATIVE, 2, SulfurAspect.VITREOUS, 3),
                200, FindTarget.ofTag(Tags.Blocks.ORES_DIAMOND));

        // Aetheric (tier 4) — netherite
        this.makeRecipe(Items.NETHERITE_INGOT,
                IncubationSignature.of(SaltDomain.AETHERIC, MercuryTier.SUBLIMATED,
                        SulfurAspect.CALORIC, 2, SulfurAspect.FIXATIVE, 2, SulfurAspect.UMBRAL, 3),
                240, FindTarget.ofTag(Tags.Blocks.ORES_NETHERITE_SCRAP));
    }

    private void makeRecipe(Item result, IncubationSignature signature, int time) {
        this.makeRecipe(result, 1, signature, time, null);
    }

    private void makeRecipe(Item result, IncubationSignature signature, int time, FindTarget target) {
        this.makeRecipe(result, 1, signature, time, target);
    }

    private void makeRecipe(Item result, int count, IncubationSignature signature, int time, FindTarget target) {
        Identifier id = this.modLoc(this.name(result));
        Identifier previous = this.seenSignatures.putIfAbsent(signature, id);
        if (previous != null) {
            throw new IllegalStateException(
                    "Duplicate signature incubation recipe signature " + signature.format()
                            + " for '" + id + "' (already used by '" + previous + "')"
            );
        }

        var builder = new Builder(RecipeResult.of(new ItemStackTemplate(result, count)))
                .signature(signature)
                .time(time);
        if (target != null) {
            builder.target(target);
        }
        var recipe = builder.build();

        this.recipeConsumer.accept(id, recipe);
    }

    protected class Builder extends RecipeBuilder<Builder> {
        protected Builder(RecipeResult result) {
            super(RecipeTypeRegistry.SIGNATURE_INCUBATION);
            this.result(result);
        }

        public Builder signature(IncubationSignature signature) {
            this.recipe.add("signature", IncubationSignature.CODEC.encodeStart(JsonOps.INSTANCE, signature).getOrThrow());
            return this.getThis();
        }

        public Builder target(FindTarget target) {
            this.recipe.add("target", FindTarget.CODEC.encodeStart(JsonOps.INSTANCE, target).getOrThrow());
            return this.getThis();
        }
    }
}
