// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.recipe.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class RecipeTypeRegistry {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(
            BuiltInRegistries.RECIPE_TYPE, Theurgy.MODID);
    public static final DeferredHolder<RecipeType<?>, RecipeType<CalcinationRecipe>> CALCINATION = register("calcination");
    public static final DeferredHolder<RecipeType<?>, RecipeType<SaltExtractionRecipe>> SALT_EXTRACTION = register("salt_extraction");
    public static final DeferredHolder<RecipeType<?>, RecipeType<LiquefactionRecipe>> LIQUEFACTION = register("liquefaction");
    public static final DeferredHolder<RecipeType<?>, RecipeType<SulfurExtractionRecipe>> SULFUR_EXTRACTION = register("sulfur_extraction");
    public static final DeferredHolder<RecipeType<?>, RecipeType<DistillationRecipe>> DISTILLATION = register("distillation");
    public static final DeferredHolder<RecipeType<?>, RecipeType<MercuryExtractionRecipe>> MERCURY_EXTRACTION = register("mercury_extraction");
    public static final DeferredHolder<RecipeType<?>, RecipeType<DistillationRecipe>> PYROMANTIC_BRAZIER = register("pyromantic_brazier");
    public static final DeferredHolder<RecipeType<?>, RecipeType<IncubationRecipe>> INCUBATION = register("incubation");
    public static final DeferredHolder<RecipeType<?>, RecipeType<SignatureIncubationRecipe>> SIGNATURE_INCUBATION = register("signature_incubation");
    public static final DeferredHolder<RecipeType<?>, RecipeType<AccumulationRecipe>> ACCUMULATION = register("accumulation");
    public static final DeferredHolder<RecipeType<?>, RecipeType<CatalysationRecipe>> CATALYSATION = register("catalysation");
    public static final DeferredHolder<RecipeType<?>, RecipeType<ReformationRecipe>> REFORMATION = register("reformation");
    public static final DeferredHolder<RecipeType<?>, RecipeType<FermentationRecipe>> FERMENTATION = register("fermentation");
    public static final DeferredHolder<RecipeType<?>, RecipeType<DigestionRecipe>> DIGESTION = register("digestion");
    public static final DeferredHolder<RecipeType<?>, RecipeType<SaltDigestionRecipe>> SALT_DIGESTION = register("salt_digestion");
    public static final DeferredHolder<RecipeType<?>, RecipeType<MatterFermentationRecipe>> MATTER_FERMENTATION = register("matter_fermentation");
    public static final DeferredHolder<RecipeType<?>, RecipeType<MercuryExaltationRecipe>> MERCURY_EXALTATION = register("mercury_exaltation");
    public static final DeferredHolder<RecipeType<?>, RecipeType<SulfurReformationRecipe>> SULFUR_REFORMATION = register("sulfur_reformation");
    public static final DeferredHolder<RecipeType<?>, RecipeType<CrucibleRecipe>> CRUCIBLE = register("crucible");

    static <T extends Recipe<?>> DeferredHolder<RecipeType<?>, RecipeType<T>> register(final String id) {
        return RECIPE_TYPES.register(id, () -> new RecipeType<T>() {
            public String toString() {
                return id;
            }
        });
    }
}
