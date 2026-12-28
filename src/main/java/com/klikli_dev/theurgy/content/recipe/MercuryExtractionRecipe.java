// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe;

import com.klikli_dev.theurgy.content.recipe.display.MercuryExtractionRecipeDisplay;
import com.klikli_dev.theurgy.content.recipe.input.ItemHandlerRecipeInput;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.RecipeSerializerRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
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
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Recipe for the multiblock Distillation Chamber: extracts principle mercury from matter.
 */
public class MercuryExtractionRecipe implements Recipe<ItemHandlerRecipeInput> {

    public static final int DEFAULT_TIME = 100;

    public static final MapCodec<MercuryExtractionRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.fieldOf("ingredient").forGetter(r -> r.ingredient),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result),
            Codec.INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(r -> r.time)
    ).apply(instance, MercuryExtractionRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MercuryExtractionRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC,
            r -> r.ingredient,
            ItemStackTemplate.STREAM_CODEC,
            r -> r.result,
            ByteBufCodecs.INT,
            r -> r.time,
            MercuryExtractionRecipe::new
    );

    public static final RecipeSerializer<MercuryExtractionRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    protected final SizedIngredient ingredient;
    protected final ItemStackTemplate result;
    protected final int time;

    public MercuryExtractionRecipe(SizedIngredient ingredient, ItemStackTemplate result, int time) {
        this.ingredient = ingredient;
        this.result = result;
        this.time = time;
    }

    @Override
    public @NotNull RecipeType<MercuryExtractionRecipe> getType() {
        return RecipeTypeRegistry.MERCURY_EXTRACTION.get();
    }

    @Override
    public boolean matches(@NotNull ItemHandlerRecipeInput container, @NotNull Level level) {
        return this.ingredient.test(container.getItem(0));
    }

    @Override
    public @NotNull ItemStack assemble(ItemHandlerRecipeInput container) {
        return this.result.create();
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
    public boolean isSpecial() {
        return true;
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.create(this.ingredient.ingredient());
    }

    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.result.create();
    }

    public @NotNull NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(this.ingredient.ingredient());
        return list;
    }

    public SizedIngredient getIngredient() {
        return this.ingredient;
    }

    public int getIngredientCount() {
        return this.ingredient.count();
    }

    public @NotNull ItemStack getToastSymbol() {
        return new ItemStack(BlockRegistry.DISTILLATION_CHAMBER.get());
    }

    @Override
    public @NotNull RecipeSerializer<MercuryExtractionRecipe> getSerializer() {
        return RecipeSerializerRegistry.MERCURY_EXTRACTION.get();
    }

    public int getTime() {
        return this.time;
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new MercuryExtractionRecipeDisplay(
                this.ingredient,
                this.result,
                this.time,
                new SlotDisplay.ItemSlotDisplay(BlockRegistry.DISTILLATION_CHAMBER.get().asItem())
        ));
    }
}
