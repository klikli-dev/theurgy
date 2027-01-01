// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.recipe.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class RecipeSerializerRegistry {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(
            BuiltInRegistries.RECIPE_SERIALIZER, Theurgy.MODID);

    public static final Supplier<RecipeSerializer<DivinationRodRecipe>> DIVINATION_ROD = RECIPE_SERIALIZERS.register("divination_rod",
            () -> DivinationRodRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<LogisticsNexusRecipe>> LOGISTICS_NEXUS = RECIPE_SERIALIZERS.register("logistics_nexus",
            () -> LogisticsNexusRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<CalcinationRecipe>> CALCINATION = RECIPE_SERIALIZERS.register("calcination",
            () -> CalcinationRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<SaltExtractionRecipe>> SALT_EXTRACTION = RECIPE_SERIALIZERS.register("salt_extraction",
            () -> SaltExtractionRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<LiquefactionRecipe>> LIQUEFACTION = RECIPE_SERIALIZERS.register("liquefaction",
            () -> LiquefactionRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<SulfurExtractionRecipe>> SULFUR_EXTRACTION = RECIPE_SERIALIZERS.register("sulfur_extraction",
            () -> SulfurExtractionRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<DistillationRecipe>> DISTILLATION = RECIPE_SERIALIZERS.register("distillation",
            () -> DistillationRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<MercuryExtractionRecipe>> MERCURY_EXTRACTION = RECIPE_SERIALIZERS.register("mercury_extraction",
            () -> MercuryExtractionRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<IncubationRecipe>> INCUBATION = RECIPE_SERIALIZERS.register("incubation",
            () -> IncubationRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<SignatureIncubationRecipe>> SIGNATURE_INCUBATION = RECIPE_SERIALIZERS.register("signature_incubation",
            () -> SignatureIncubationRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<AccumulationRecipe>> ACCUMULATION = RECIPE_SERIALIZERS.register("accumulation",
            () -> AccumulationRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<CatalysationRecipe>> CATALYSATION = RECIPE_SERIALIZERS.register("catalysation",
            () -> CatalysationRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<ReformationRecipe>> REFORMATION = RECIPE_SERIALIZERS.register("reformation", () -> ReformationRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<FermentationRecipe>> FERMENTATION = RECIPE_SERIALIZERS.register("fermentation", () -> FermentationRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<DigestionRecipe>> DIGESTION = RECIPE_SERIALIZERS.register("digestion", () -> DigestionRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<SaltDigestionRecipe>> SALT_DIGESTION = RECIPE_SERIALIZERS.register("salt_digestion", () -> SaltDigestionRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<MatterFermentationRecipe>> MATTER_FERMENTATION = RECIPE_SERIALIZERS.register("matter_fermentation", () -> MatterFermentationRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<MercuryExaltationRecipe>> MERCURY_EXALTATION = RECIPE_SERIALIZERS.register("mercury_exaltation", () -> MercuryExaltationRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<SulfurReformationRecipe>> SULFUR_REFORMATION = RECIPE_SERIALIZERS.register("sulfur_reformation", () -> SulfurReformationRecipe.SERIALIZER);

    public static final Supplier<RecipeSerializer<CrucibleRecipe>> CRUCIBLE = RECIPE_SERIALIZERS.register("crucible", () -> CrucibleRecipe.SERIALIZER);

}
