// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.SignatureIncubationRecipe;
import com.klikli_dev.theurgy.content.recipe.result.RecipeResult;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Game tests for the principle domain layer: enums, item lookup, incubation signatures,
 * codecs, indexed signature lookup, duplicate determinism, and generated recipe coverage.
 */
public class PrinciplesGameTests {

    /**
     * Signatures compare equal regardless of aspect insertion order, and ratios are never reduced.
     */
    public static void signatureEqualityOrderAndNoReduction(GameTestHelper helper) {
        var mapA = new LinkedHashMap<SulfurAspect, Integer>();
        mapA.put(SulfurAspect.UMBRAL, 1);
        mapA.put(SulfurAspect.FERMENTATIVE, 2);

        var mapB = new LinkedHashMap<SulfurAspect, Integer>();
        mapB.put(SulfurAspect.FERMENTATIVE, 2);
        mapB.put(SulfurAspect.UMBRAL, 1);

        var sigA = new IncubationSignature(SaltDomain.METALLIC, MercuryTier.CRUDE, mapA);
        var sigB = new IncubationSignature(SaltDomain.METALLIC, MercuryTier.CRUDE, mapB);
        helper.assertTrue(sigA.equals(sigB), "Signatures with the same aspects in different insertion order must be equal");
        helper.assertTrue(sigA.hashCode() == sigB.hashCode(), "Equal signatures must share the same hashCode");
        helper.assertTrue(sigA.totalParts() == 3, "Expected totalParts == 3, got " + sigA.totalParts());

        var sigScaled = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE,
                SulfurAspect.FERMENTATIVE, 4, SulfurAspect.UMBRAL, 2);
        helper.assertTrue(!sigA.equals(sigScaled), "Ratios must NOT be reduced: 2:1 must differ from 4:2");
        helper.assertTrue(sigScaled.totalParts() == 6, "Expected totalParts == 6, got " + sigScaled.totalParts());

        var diffSalt = IncubationSignature.of(SaltDomain.STRATA, MercuryTier.CRUDE,
                SulfurAspect.FERMENTATIVE, 2, SulfurAspect.UMBRAL, 1);
        helper.assertTrue(!sigA.equals(diffSalt), "Signatures with different salt domains must differ");

        var diffMercury = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.REFINED,
                SulfurAspect.FERMENTATIVE, 2, SulfurAspect.UMBRAL, 1);
        helper.assertTrue(!sigA.equals(diffMercury), "Signatures with different mercury tiers must differ");

        // Invalid constructions must throw
        assertThrows(helper, () -> new IncubationSignature(SaltDomain.VEGETAL, MercuryTier.CRUDE, Map.of()),
                "Empty aspects map must be rejected");
        assertThrows(helper, () -> new IncubationSignature(SaltDomain.VEGETAL, MercuryTier.CRUDE, Map.of(
                SulfurAspect.FERMENTATIVE, 1,
                SulfurAspect.CALORIC, 1,
                SulfurAspect.SOLAR, 1,
                SulfurAspect.FIXATIVE, 1
        )), "4 aspects must be rejected");
        assertThrows(helper, () -> IncubationSignature.of(SaltDomain.VEGETAL, MercuryTier.CRUDE, SulfurAspect.CALORIC, 0),
                "0 parts must be rejected");
        assertThrows(helper, () -> IncubationSignature.of(SaltDomain.VEGETAL, MercuryTier.CRUDE, SulfurAspect.CALORIC, 5),
                "5 parts must be rejected");

        helper.succeed();
    }

    /**
     * Verifies JSON codec and stream codec round-tripping and rejection of invalid payloads.
     */
    public static void signatureCodecRoundTripAndRejection(GameTestHelper helper) {
        var original = IncubationSignature.of(
                SaltDomain.AETHERIC, MercuryTier.SUBLIMATED,
                SulfurAspect.UMBRAL, 3, SulfurAspect.CALORIC, 2, SulfurAspect.FIXATIVE, 2
        );

        // JSON round-trip
        var encoded = IncubationSignature.CODEC.encodeStart(JsonOps.INSTANCE, original).getOrThrow();
        var decoded = IncubationSignature.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();
        helper.assertTrue(original.equals(decoded), "JSON round-trip mismatch: " + decoded);

        // Stream codec round-trip
        var buf = Unpooled.buffer();
        try {
            IncubationSignature.STREAM_CODEC.encode(buf, original);
            var streamDecoded = IncubationSignature.STREAM_CODEC.decode(buf);
            helper.assertTrue(original.equals(streamDecoded), "Stream codec round-trip mismatch: " + streamDecoded);
        } finally {
            buf.release();
        }

        // JSON rejections
        assertDecodeError(helper, signatureJson("metallic", "crude", Map.of()), "empty aspects");
        assertDecodeError(helper, signatureJson("metallic", "crude", Map.of(
                "fermentative", 1, "caloric", 1, "solar", 1, "fixative", 1
        )), "4 aspects");
        assertDecodeError(helper, signatureJson("metallic", "crude", Map.of("fixative", 0)), "0 parts");
        assertDecodeError(helper, signatureJson("metallic", "crude", Map.of("fixative", 5)), "5 parts");
        assertDecodeError(helper, signatureJson("bogus", "crude", Map.of("fixative", 1)), "unknown salt");
        assertDecodeError(helper, signatureJson("metallic", "bogus", Map.of("fixative", 1)), "unknown mercury");
        assertDecodeError(helper, signatureJson("metallic", "crude", Map.of("bogus", 1)), "unknown aspect");

        helper.succeed();
    }

    /**
     * Verifies indexed lookup hits on known signatures, misses on unknown signatures,
     * and deterministic duplicate handling in buildSignatureIndex.
     */
    public static void signatureLookupHitMissAndDuplicateDeterminism(GameTestHelper helper) {
        var level = helper.getLevel();
        var ironSig = IncubationSignature.of(SaltDomain.METALLIC, MercuryTier.CRUDE, SulfurAspect.FIXATIVE, 3);
        var ironHit = TheurgyRecipeManager.get().getSignatureIncubationRecipe(ironSig, level);
        helper.assertTrue(ironHit.isPresent(), "Expected signature lookup hit for iron_ingot: " + ironSig.format());
        helper.assertTrue(ironHit.get().value().result().getStack().is(Items.IRON_INGOT),
                "Expected iron_ingot result, got " + ironHit.get().value().result().getStack());

        var missSig = IncubationSignature.of(SaltDomain.AETHERIC, MercuryTier.CRUDE, SulfurAspect.SOLAR, 4);
        var miss = TheurgyRecipeManager.get().getSignatureIncubationRecipe(missSig, level);
        helper.assertTrue(miss.isEmpty(), "Expected signature lookup miss for " + missSig.format());

        // Duplicate resolution must pick the lexicographically smallest id regardless of input order
        var dupSig = IncubationSignature.of(SaltDomain.STRATA, MercuryTier.REFINED, SulfurAspect.VITREOUS, 2);
        var keyA = ResourceKey.create(Registries.RECIPE, Theurgy.loc("dup_alpha"));
        var keyB = ResourceKey.create(Registries.RECIPE, Theurgy.loc("dup_beta"));
        var holderA = new RecipeHolder<SignatureIncubationRecipe>(keyA,
                new SignatureIncubationRecipe(dupSig, RecipeResult.of(new ItemStackTemplate(Items.STONE)), 100));
        var holderB = new RecipeHolder<SignatureIncubationRecipe>(keyB,
                new SignatureIncubationRecipe(dupSig, RecipeResult.of(new ItemStackTemplate(Items.DIRT)), 100));

        var indexAB = TheurgyRecipeManager.buildSignatureIndex(List.of(holderA, holderB));
        var indexBA = TheurgyRecipeManager.buildSignatureIndex(List.of(holderB, holderA));
        helper.assertTrue(indexAB.get(dupSig).id().equals(keyA), "Expected dup_alpha to win for AB order");
        helper.assertTrue(indexBA.get(dupSig).id().equals(keyA), "Expected dup_alpha to win for BA order");

        helper.succeed();
    }

    /**
     * Verifies all loaded signature_incubation recipes have unique signatures and cover
     * all 6 salt domains, all 3 mercury tiers, and 1-, 2-, and 3-aspect signatures.
     */
    public static void generatedRecipesUniqueAndComplete(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SIGNATURE_INCUBATION.get(), level);
        helper.assertTrue(recipes.size() >= 15, "Expected at least 15 starter signature_incubation recipes, got " + recipes.size());

        Set<IncubationSignature> seen = new HashSet<>();
        EnumSet<SaltDomain> domains = EnumSet.noneOf(SaltDomain.class);
        EnumSet<MercuryTier> tiers = EnumSet.noneOf(MercuryTier.class);
        Set<Integer> aspectCounts = new HashSet<>();

        for (var holder : recipes) {
            var sig = holder.value().signature();
            helper.assertTrue(seen.add(sig),
                    "Duplicate signature " + sig.format() + " found in loaded recipe " + holder.id().identifier());
            domains.add(sig.salt());
            tiers.add(sig.mercury());
            aspectCounts.add(sig.aspects().size());
        }

        helper.assertTrue(domains.size() == SaltDomain.values().length,
                "Expected all 6 salt domains in starter recipes, got " + domains);
        helper.assertTrue(tiers.size() == MercuryTier.values().length,
                "Expected all 3 mercury tiers in starter recipes, got " + tiers);
        helper.assertTrue(aspectCounts.containsAll(List.of(1, 2, 3)),
                "Expected 1-, 2-, and 3-aspect signatures in starter recipes, got " + aspectCounts);

        helper.succeed();
    }

    /**
     * Verifies central PrincipleLookup for Item, ItemStack, and ItemResource across all 15 items,
     * and confirms legacy/non-principle items return empty.
     */
    public static void principleLookupFromItems(GameTestHelper helper) {
        for (var domain : SaltDomain.values()) {
            var item = PrincipleLookup.itemFor(domain);
            var stack = new ItemStack(item);
            var resource = ItemResource.of(stack);
            helper.assertTrue(PrincipleLookup.saltOf(item).orElse(null) == domain, "saltOf(Item) mismatch for " + domain);
            helper.assertTrue(PrincipleLookup.saltOf(stack).orElse(null) == domain, "saltOf(ItemStack) mismatch for " + domain);
            helper.assertTrue(PrincipleLookup.saltOf(resource).orElse(null) == domain, "saltOf(ItemResource) mismatch for " + domain);
            helper.assertTrue(PrincipleLookup.sulfurOf(item).isEmpty(), "Salt item must not resolve as sulfur: " + domain);
            helper.assertTrue(PrincipleLookup.mercuryOf(item).isEmpty(), "Salt item must not resolve as mercury: " + domain);
        }

        for (var aspect : SulfurAspect.values()) {
            var item = PrincipleLookup.itemFor(aspect);
            var stack = new ItemStack(item);
            var resource = ItemResource.of(stack);
            helper.assertTrue(PrincipleLookup.sulfurOf(item).orElse(null) == aspect, "sulfurOf(Item) mismatch for " + aspect);
            helper.assertTrue(PrincipleLookup.sulfurOf(stack).orElse(null) == aspect, "sulfurOf(ItemStack) mismatch for " + aspect);
            helper.assertTrue(PrincipleLookup.sulfurOf(resource).orElse(null) == aspect, "sulfurOf(ItemResource) mismatch for " + aspect);
            helper.assertTrue(PrincipleLookup.saltOf(item).isEmpty(), "Sulfur item must not resolve as salt: " + aspect);
            helper.assertTrue(PrincipleLookup.mercuryOf(item).isEmpty(), "Sulfur item must not resolve as mercury: " + aspect);
        }

        for (var tier : MercuryTier.values()) {
            var item = PrincipleLookup.itemFor(tier);
            var stack = new ItemStack(item);
            var resource = ItemResource.of(stack);
            helper.assertTrue(PrincipleLookup.mercuryOf(item).orElse(null) == tier, "mercuryOf(Item) mismatch for " + tier);
            helper.assertTrue(PrincipleLookup.mercuryOf(stack).orElse(null) == tier, "mercuryOf(ItemStack) mismatch for " + tier);
            helper.assertTrue(PrincipleLookup.mercuryOf(resource).orElse(null) == tier, "mercuryOf(ItemResource) mismatch for " + tier);
            helper.assertTrue(PrincipleLookup.saltOf(item).isEmpty(), "Mercury item must not resolve as salt: " + tier);
            helper.assertTrue(PrincipleLookup.sulfurOf(item).isEmpty(), "Mercury item must not resolve as sulfur: " + tier);
        }

        // Legacy/empty items must return empty
        helper.assertTrue(PrincipleLookup.mercuryOf(ItemRegistry.MERCURY_SHARD.get()).isEmpty(),
                "Legacy mercury_shard must not resolve as a principle mercury");
        helper.assertTrue(PrincipleLookup.saltOf(ItemStack.EMPTY).isEmpty(), "Empty stack must return empty salt");
        helper.assertTrue(PrincipleLookup.sulfurOf(ItemResource.EMPTY).isEmpty(), "Empty resource must return empty sulfur");
        helper.assertTrue(PrincipleLookup.mercuryOf(Items.IRON_INGOT).isEmpty(), "Regular item must return empty mercury");

        helper.succeed();
    }

    private static JsonObject signatureJson(String salt, String mercury, Map<String, Integer> aspects) {
        var json = new JsonObject();
        json.addProperty("salt", salt);
        json.addProperty("mercury", mercury);
        var aspectsJson = new JsonObject();
        for (var entry : aspects.entrySet()) {
            aspectsJson.addProperty(entry.getKey(), entry.getValue());
        }
        json.add("aspects", aspectsJson);
        return json;
    }

    private static void assertDecodeError(GameTestHelper helper, JsonObject json, String label) {
        var result = IncubationSignature.CODEC.parse(JsonOps.INSTANCE, json);
        helper.assertTrue(result.isError(), "Expected codec rejection for " + label + " but succeeded: " + result.result().orElse(null));
    }

    private static void assertThrows(GameTestHelper helper, Runnable action, String message) {
        try {
            action.run();
        } catch (IllegalArgumentException e) {
            return;
        }
        helper.fail(message);
    }
}
