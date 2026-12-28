// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe;

import com.klikli_dev.theurgy.content.recipe.display.MatterFermentationRecipeDisplay;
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
 * Recipe for the multiblock Fermenter apparatus: grinds an organic ingredient and ferments it in water
 * into {@code fermented_matter}. Named {@code matter_fermentation} so it does not collide with the legacy
 * single-block {@code fermentation} recipe type.
 */
public class MatterFermentationRecipe implements Recipe<ItemHandlerRecipeInput> {

    public static final int DEFAULT_TIME = 400;
    public static final int DEFAULT_WATER_AMOUNT = 250;

    public static final MapCodec<MatterFermentationRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.fieldOf("ingredient").forGetter(r -> r.ingredient),
            Codec.INT.optionalFieldOf("water", DEFAULT_WATER_AMOUNT).forGetter(r -> r.waterAmount),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result),
            Codec.INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(r -> r.time)
    ).apply(instance, MatterFermentationRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MatterFermentationRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC,
            r -> r.ingredient,
            ByteBufCodecs.INT,
            r -> r.waterAmount,
            ItemStackTemplate.STREAM_CODEC,
            r -> r.result,
            ByteBufCodecs.INT,
            r -> r.time,
            MatterFermentationRecipe::new
    );

    public static final RecipeSerializer<MatterFermentationRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    protected final SizedIngredient ingredient;
    protected final int waterAmount;
    protected final ItemStackTemplate result;
    protected final int time;

    public MatterFermentationRecipe(SizedIngredient ingredient, int waterAmount, ItemStackTemplate result, int time) {
        this.ingredient = ingredient;
        this.waterAmount = waterAmount;
        this.result = result;
        this.time = time;
    }

    public SizedIngredient sizedIngredient() {
        return this.ingredient;
    }

    public int getIngredientCount() {
        return this.ingredient.count();
    }

    public int getWaterAmount() {
        return this.waterAmount;
    }

    public ItemStackTemplate resultTemplate() {
        return this.result;
    }

    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.result.create();
    }

    public int getTime() {
        return this.time;
    }

    @Override
    public @NotNull RecipeType<MatterFermentationRecipe> getType() {
        return RecipeTypeRegistry.MATTER_FERMENTATION.get();
    }

    @Override
    public boolean matches(ItemHandlerRecipeInput input, @NotNull Level level) {
        return this.ingredient.test(input.getItem(0));
    }

    @Override
    public @NotNull ItemStack assemble(ItemHandlerRecipeInput input) {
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
        return PlacementInfo.NOT_PLACEABLE;
    }

    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(this.ingredient.ingredient());
        return list;
    }

    public @NotNull ItemStack getToastSymbol() {
        return new ItemStack(BlockRegistry.FERMENTER.get());
    }

    @Override
    public @NotNull RecipeSerializer<MatterFermentationRecipe> getSerializer() {
        return RecipeSerializerRegistry.MATTER_FERMENTATION.get();
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new MatterFermentationRecipeDisplay(
                this.ingredient,
                this.waterAmount,
                this.result,
                this.time,
                new SlotDisplay.ItemSlotDisplay(BlockRegistry.FERMENTER.get().asItem())
        ));
    }
}
