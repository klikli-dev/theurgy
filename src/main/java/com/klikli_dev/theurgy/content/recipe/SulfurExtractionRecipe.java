// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe;

import com.klikli_dev.theurgy.content.recipe.display.SulfurExtractionRecipeDisplay;
import com.klikli_dev.theurgy.content.recipe.input.ItemHandlerWithFluidRecipeInput;
import com.klikli_dev.theurgy.content.storage.FluidStorageHelper;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.RecipeSerializerRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Recipe for the multiblock Maceration Vessel: dissolves matter in a solvent to extract one or more
 * principle sulfur aspect items.
 */
public class SulfurExtractionRecipe implements Recipe<ItemHandlerWithFluidRecipeInput> {

    public static final int DEFAULT_TIME = 100;

    private static final Codec<SizedIngredient> INGREDIENT_CODEC = Codec.either(
            SizedIngredient.NESTED_CODEC,
            Ingredient.CODEC
    ).xmap(
            either -> either.map(Function.identity(), ingredient -> new SizedIngredient(ingredient, 1)),
            Either::left
    );

    public static final MapCodec<SulfurExtractionRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            INGREDIENT_CODEC.fieldOf("ingredient").forGetter(r -> r.ingredient),
            SizedFluidIngredient.CODEC.fieldOf("solvent").forGetter(r -> r.solvent),
            ItemStackTemplate.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("results").forGetter(r -> r.results),
            Codec.INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(r -> r.time)
    ).apply(instance, SulfurExtractionRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SulfurExtractionRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC,
            r -> r.ingredient,
            SizedFluidIngredient.STREAM_CODEC,
            r -> r.solvent,
            ItemStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list()),
            r -> r.results,
            ByteBufCodecs.INT,
            r -> r.time,
            SulfurExtractionRecipe::new
    );

    public static final RecipeSerializer<SulfurExtractionRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    protected final SizedIngredient ingredient;
    protected final SizedFluidIngredient solvent;
    protected final List<ItemStackTemplate> results;
    protected final int time;

    public SulfurExtractionRecipe(SizedIngredient ingredient, SizedFluidIngredient solvent, List<ItemStackTemplate> results, int time) {
        if (results.isEmpty()) {
            throw new IllegalArgumentException("SulfurExtractionRecipe requires at least one result");
        }
        this.ingredient = ingredient;
        this.solvent = solvent;
        this.results = List.copyOf(results);
        this.time = time;
    }

    @Override
    public @NotNull RecipeType<SulfurExtractionRecipe> getType() {
        return RecipeTypeRegistry.SULFUR_EXTRACTION.get();
    }

    @Override
    public boolean matches(@NotNull ItemHandlerWithFluidRecipeInput container, @NotNull Level level) {
        var fluid = FluidStorageHelper.getFluidInTank(container.getTank(), 0);
        return this.ingredient.test(container.getItem(0)) && this.solvent.test(fluid);
    }

    /**
     * @return all output stacks produced by this recipe, freshly copied.
     */
    public List<ItemStack> getResultItems(HolderLookup.Provider registries) {
        List<ItemStack> stacks = new ArrayList<>(this.results.size());
        for (ItemStackTemplate template : this.results) {
            stacks.add(template.create());
        }
        return stacks;
    }

    public List<ItemStackTemplate> getResults() {
        return this.results;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public @NotNull ItemStack assemble(ItemHandlerWithFluidRecipeInput container) {
        return this.results.getFirst().create();
    }

    @Override
    public boolean showNotification() {
        return true;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    public @NotNull ItemStack getToastSymbol() {
        return new ItemStack(BlockRegistry.MACERATION_VESSEL.get());
    }

    public @NotNull NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(this.ingredient.ingredient());
        return list;
    }

    @Override
    public @NotNull RecipeSerializer<SulfurExtractionRecipe> getSerializer() {
        return RecipeSerializerRegistry.SULFUR_EXTRACTION.get();
    }

    public int getTime() {
        return this.time;
    }

    public SizedFluidIngredient getSolvent() {
        return this.solvent;
    }

    public int getSolventAmount() {
        return this.solvent.amount();
    }

    public SizedIngredient sizedIngredient() {
        return this.ingredient;
    }

    public int getIngredientCount() {
        return this.ingredient.count();
    }

    public Ingredient getIngredient() {
        return this.ingredient.ingredient();
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new SulfurExtractionRecipeDisplay(
                this.ingredient,
                this.solvent,
                this.results,
                this.time,
                new SlotDisplay.ItemSlotDisplay(BlockRegistry.MACERATION_VESSEL.get().asItem())
        ));
    }
}
