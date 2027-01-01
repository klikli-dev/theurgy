// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.recipe.display.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class RecipeDisplayRegistry {
    public static final DeferredRegister<RecipeDisplay.Type<?>> RECIPE_DISPLAYS = DeferredRegister.create(Registries.RECIPE_DISPLAY, Theurgy.MODID);

    public static final Supplier<RecipeDisplay.Type<AccumulationRecipeDisplay>> ACCUMULATION = RECIPE_DISPLAYS.register("accumulation", () -> new RecipeDisplay.Type<>(AccumulationRecipeDisplay.CODEC, AccumulationRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<CalcinationRecipeDisplay>> CALCINATION = RECIPE_DISPLAYS.register("calcination", () -> new RecipeDisplay.Type<>(CalcinationRecipeDisplay.CODEC, CalcinationRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<CatalysationRecipeDisplay>> CATALYSATION = RECIPE_DISPLAYS.register("catalysation", () -> new RecipeDisplay.Type<>(CatalysationRecipeDisplay.CODEC, CatalysationRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<DigestionRecipeDisplay>> DIGESTION = RECIPE_DISPLAYS.register("digestion", () -> new RecipeDisplay.Type<>(DigestionRecipeDisplay.CODEC, DigestionRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<DistillationRecipeDisplay>> DISTILLATION = RECIPE_DISPLAYS.register("distillation", () -> new RecipeDisplay.Type<>(DistillationRecipeDisplay.CODEC, DistillationRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<FermentationRecipeDisplay>> FERMENTATION = RECIPE_DISPLAYS.register("fermentation", () -> new RecipeDisplay.Type<>(FermentationRecipeDisplay.CODEC, FermentationRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<IncubationRecipeDisplay>> INCUBATION = RECIPE_DISPLAYS.register("incubation", () -> new RecipeDisplay.Type<>(IncubationRecipeDisplay.CODEC, IncubationRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<LiquefactionRecipeDisplay>> LIQUEFACTION = RECIPE_DISPLAYS.register("liquefaction", () -> new RecipeDisplay.Type<>(LiquefactionRecipeDisplay.CODEC, LiquefactionRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<MercuryExtractionRecipeDisplay>> MERCURY_EXTRACTION = RECIPE_DISPLAYS.register("mercury_extraction", () -> new RecipeDisplay.Type<>(MercuryExtractionRecipeDisplay.CODEC, MercuryExtractionRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<ReformationRecipeDisplay>> REFORMATION = RECIPE_DISPLAYS.register("reformation", () -> new RecipeDisplay.Type<>(ReformationRecipeDisplay.CODEC, ReformationRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<SaltExtractionRecipeDisplay>> SALT_EXTRACTION = RECIPE_DISPLAYS.register("salt_extraction", () -> new RecipeDisplay.Type<>(SaltExtractionRecipeDisplay.CODEC, SaltExtractionRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<SignatureIncubationRecipeDisplay>> SIGNATURE_INCUBATION = RECIPE_DISPLAYS.register("signature_incubation", () -> new RecipeDisplay.Type<>(SignatureIncubationRecipeDisplay.CODEC, SignatureIncubationRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<SulfurExtractionRecipeDisplay>> SULFUR_EXTRACTION = RECIPE_DISPLAYS.register("sulfur_extraction", () -> new RecipeDisplay.Type<>(SulfurExtractionRecipeDisplay.CODEC, SulfurExtractionRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<SaltDigestionRecipeDisplay>> SALT_DIGESTION = RECIPE_DISPLAYS.register("salt_digestion", () -> new RecipeDisplay.Type<>(SaltDigestionRecipeDisplay.CODEC, SaltDigestionRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<MatterFermentationRecipeDisplay>> MATTER_FERMENTATION = RECIPE_DISPLAYS.register("matter_fermentation", () -> new RecipeDisplay.Type<>(MatterFermentationRecipeDisplay.CODEC, MatterFermentationRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<MercuryExaltationRecipeDisplay>> MERCURY_EXALTATION = RECIPE_DISPLAYS.register("mercury_exaltation", () -> new RecipeDisplay.Type<>(MercuryExaltationRecipeDisplay.CODEC, MercuryExaltationRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<SulfurReformationRecipeDisplay>> SULFUR_REFORMATION = RECIPE_DISPLAYS.register("sulfur_reformation", () -> new RecipeDisplay.Type<>(SulfurReformationRecipeDisplay.CODEC, SulfurReformationRecipeDisplay.STREAM_CODEC));
    public static final Supplier<RecipeDisplay.Type<CrucibleRecipeDisplay>> CRUCIBLE = RECIPE_DISPLAYS.register("crucible", () -> new RecipeDisplay.Type<>(CrucibleRecipeDisplay.CODEC, CrucibleRecipeDisplay.STREAM_CODEC));

}
