// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.recipe;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.recipe.SignatureIncubationRecipe;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class TheurgyRecipeManager {
    private static final TheurgyRecipeManager INSTANCE = new TheurgyRecipeManager();
    private static final Lazy<List<RecipeType<?>>> SYNCED_RECIPE_TYPES = Lazy.of(() -> List.of(
            RecipeType.CRAFTING,
            RecipeTypeRegistry.CALCINATION.get(),
            RecipeTypeRegistry.SALT_EXTRACTION.get(),
            RecipeTypeRegistry.LIQUEFACTION.get(),
            RecipeTypeRegistry.SULFUR_EXTRACTION.get(),
            RecipeTypeRegistry.DISTILLATION.get(),
            RecipeTypeRegistry.MERCURY_EXTRACTION.get(),
            RecipeTypeRegistry.INCUBATION.get(),
            RecipeTypeRegistry.SIGNATURE_INCUBATION.get(),
            RecipeTypeRegistry.ACCUMULATION.get(),
            RecipeTypeRegistry.CATALYSATION.get(),
            RecipeTypeRegistry.REFORMATION.get(),
            RecipeTypeRegistry.FERMENTATION.get(),
            RecipeTypeRegistry.MATTER_FERMENTATION.get(),
            RecipeTypeRegistry.DIGESTION.get(),
            RecipeTypeRegistry.SALT_DIGESTION.get(),
            RecipeTypeRegistry.MERCURY_EXALTATION.get(),
            RecipeTypeRegistry.SULFUR_REFORMATION.get(),
            RecipeTypeRegistry.CRUCIBLE.get()
    ));

    private final Map<RecipeType<?>, Collection<RecipeHolder<?>>> clientRecipeCache = new ConcurrentHashMap<>();
    private final Map<RecipeType<?>, Map<ResourceKey<Recipe<?>>, RecipeHolder<?>>> clientRecipeByKeyCache = new ConcurrentHashMap<>();
    private volatile Map<IncubationSignature, RecipeHolder<SignatureIncubationRecipe>> clientSignatureIndex = Map.of();
    private volatile RecipeManager indexedServerRecipeManager;
    private volatile long indexedServerGeneration = -1;
    private volatile Map<IncubationSignature, RecipeHolder<SignatureIncubationRecipe>> serverSignatureIndex = Map.of();
    private volatile long recipeGeneration;

    private TheurgyRecipeManager() {
    }

    public static TheurgyRecipeManager get() {
        return INSTANCE;
    }

    private List<RecipeType<?>> syncedRecipeTypes() {
        return SYNCED_RECIPE_TYPES.get();
    }

    public long getRecipeGeneration() {
        return this.recipeGeneration;
    }

    public <C extends RecipeInput, T extends Recipe<C>> Collection<RecipeHolder<T>> getRecipesByType(RecipeType<T> type, Level level) {
        if (level == null) {
            return List.of();
        }

        if (level.isClientSide()) {
            //noinspection unchecked
            return (Collection<RecipeHolder<T>>) (Collection<?>) this.clientRecipeCache.getOrDefault(type, List.of());
        }

        return level.getServer().getRecipeManager().recipeMap().byType(type);
    }

    public <C extends RecipeInput, T extends Recipe<C>> Optional<RecipeHolder<T>> getRecipeFor(RecipeType<T> type, C input, Level level) {
        return this.getRecipeFor(type, input, level, null);
    }

    public <C extends RecipeInput, T extends Recipe<C>> Optional<RecipeHolder<T>> getRecipeFor(RecipeType<T> type, C input, Level level, ResourceKey<Recipe<?>> lastRecipe) {
        if (level == null) {
            return Optional.empty();
        }

        if (lastRecipe != null) {
            var cachedRecipe = this.getRecipeByKey(type, lastRecipe, level);
            if (cachedRecipe.isPresent() && cachedRecipe.get().value().matches(input, level)) {
                return cachedRecipe;
            }
        }

        if (level.isClientSide()) {
            return this.getRecipesByType(type, level).stream()
                    .filter(recipe -> recipe.value().matches(input, level))
                    .findFirst();
        }

        return level.getServer().getRecipeManager().getRecipeFor(type, input, level);
    }

    @SuppressWarnings("unchecked")
    public <T extends Recipe<?>> Optional<RecipeHolder<T>> getRecipeByKey(RecipeType<T> type, ResourceKey<Recipe<?>> key, Level level) {
        if (key == null || level == null) {
            return Optional.empty();
        }

        if (level.isClientSide()) {
            var typeMap = this.clientRecipeByKeyCache.get(type);
            if (typeMap != null) {
                return Optional.ofNullable((RecipeHolder<T>) typeMap.get(key));
            }
            return Optional.empty();
        }

        return level.getServer().getRecipeManager().byKey(key)
                .filter(recipe -> recipe.value().getType() == type)
                .map(recipe -> (RecipeHolder<T>) recipe);
    }

    /**
     * Looks up a {@link SignatureIncubationRecipe} by its exact {@link IncubationSignature}
     * using a pre-built hash index rather than a linear scan.
     */
    public Optional<RecipeHolder<SignatureIncubationRecipe>> getSignatureIncubationRecipe(IncubationSignature signature, Level level) {
        if (signature == null || level == null) {
            return Optional.empty();
        }

        if (level.isClientSide()) {
            return Optional.ofNullable(this.clientSignatureIndex.get(signature));
        }

        var server = level.getServer();
        if (server == null) {
            return Optional.empty();
        }

        var recipeManager = server.getRecipeManager();
        var generation = this.recipeGeneration;
        var index = this.serverSignatureIndex;
        if (this.indexedServerRecipeManager != recipeManager || this.indexedServerGeneration != generation) {
            synchronized (this) {
                if (this.indexedServerRecipeManager != recipeManager || this.indexedServerGeneration != this.recipeGeneration) {
                    index = buildSignatureIndex(recipeManager.recipeMap().byType(RecipeTypeRegistry.SIGNATURE_INCUBATION.get()));
                    this.serverSignatureIndex = index;
                    this.indexedServerRecipeManager = recipeManager;
                    this.indexedServerGeneration = this.recipeGeneration;
                } else {
                    index = this.serverSignatureIndex;
                }
            }
        }

        return Optional.ofNullable(index.get(signature));
    }

    /**
     * Builds a deterministic signature index. If multiple recipes declare the same signature,
     * an error is logged and the recipe with the lexicographically smallest id is kept.
     */
    public static Map<IncubationSignature, RecipeHolder<SignatureIncubationRecipe>> buildSignatureIndex(
            Iterable<RecipeHolder<SignatureIncubationRecipe>> recipes
    ) {
        var sorted = new ArrayList<RecipeHolder<SignatureIncubationRecipe>>();
        for (var holder : recipes) {
            sorted.add(holder);
        }
        sorted.sort(Comparator.comparing(holder -> holder.id().identifier().toString()));

        var index = new HashMap<IncubationSignature, RecipeHolder<SignatureIncubationRecipe>>(sorted.size());
        for (var holder : sorted) {
            var signature = holder.value().signature();
            var existing = index.putIfAbsent(signature, holder);
            if (existing != null) {
                Theurgy.LOGGER.error(
                        "Duplicate signature incubation recipe for {}: keeping '{}' and ignoring '{}'.",
                        signature.format(),
                        existing.id().identifier(),
                        holder.id().identifier()
                );
            }
        }
        return Map.copyOf(index);
    }

    public void onDatapackSync(OnDatapackSyncEvent event) {
        this.recipeGeneration++;
        var server = event.getPlayerList().getServer();
        if (server != null) {
            synchronized (this) {
                var recipeManager = server.getRecipeManager();
                this.serverSignatureIndex = buildSignatureIndex(recipeManager.recipeMap().byType(RecipeTypeRegistry.SIGNATURE_INCUBATION.get()));
                this.indexedServerRecipeManager = recipeManager;
                this.indexedServerGeneration = this.recipeGeneration;
            }
        } else {
            this.indexedServerRecipeManager = null;
        }
        this.syncedRecipeTypes().forEach(event::sendRecipes);
    }

    void clearClientCache() {
        this.recipeGeneration++;
        this.clientRecipeCache.clear();
        this.clientRecipeByKeyCache.clear();
        this.clientSignatureIndex = Map.of();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    void storeClientRecipesUnchecked(RecipeMap recipeMap, RecipeType<?> type) {
        this.storeClientRecipes(recipeMap, (RecipeType) type);
    }

    private <I extends RecipeInput, T extends Recipe<I>> void storeClientRecipes(RecipeMap recipeMap, RecipeType<T> type) {
        this.storeClientRecipes(type, recipeMap.byType(type));
    }

    private <T extends Recipe<?>> void storeClientRecipes(RecipeType<T> type, Iterable<RecipeHolder<T>> recipes) {
        var recipeList = new ArrayList<RecipeHolder<?>>();
        var recipesByKey = new ConcurrentHashMap<ResourceKey<Recipe<?>>, RecipeHolder<?>>();

        for (var recipe : recipes) {
            recipeList.add(recipe);
            recipesByKey.put(recipe.id(), recipe);
        }

        this.clientRecipeCache.put(type, List.copyOf(recipeList));
        this.clientRecipeByKeyCache.put(type, recipesByKey);

        if (type == RecipeTypeRegistry.SIGNATURE_INCUBATION.get()) {
            //noinspection unchecked
            this.clientSignatureIndex = buildSignatureIndex((Iterable<RecipeHolder<SignatureIncubationRecipe>>) (Iterable<?>) recipes);
        }
    }
}
