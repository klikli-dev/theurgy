// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe;

import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.recipe.display.MercuryExaltationRecipeDisplay;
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
import java.util.Optional;

/**
 * Recipe for the multiblock Exaltation Apparatus: purifies mercury up one tier in an aludel,
 * e.g. 4 crude mercury into 1 refined mercury, gated by the required heat tier.
 */
public class MercuryExaltationRecipe implements Recipe<ItemHandlerRecipeInput> {

    public static final int DEFAULT_TIME = 200;

    public static final MapCodec<MercuryExaltationRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.fieldOf("ingredient").forGetter(r -> r.ingredient),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result),
            Codec.INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(r -> r.time),
            MercuryTier.CODEC.optionalFieldOf("heat_tier", MercuryTier.CRUDE).forGetter(r -> r.requiredHeatTier)
    ).apply(instance, MercuryExaltationRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MercuryExaltationRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC,
            r -> r.ingredient,
            ItemStackTemplate.STREAM_CODEC,
            r -> r.result,
            ByteBufCodecs.INT,
            r -> r.time,
            MercuryTier.STREAM_CODEC,
            r -> r.requiredHeatTier,
            MercuryExaltationRecipe::new
    );

    public static final RecipeSerializer<MercuryExaltationRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    protected final SizedIngredient ingredient;
    protected final ItemStackTemplate result;
    protected final int time;
    protected final MercuryTier requiredHeatTier;

    public MercuryExaltationRecipe(SizedIngredient ingredient, ItemStackTemplate result, int time, MercuryTier requiredHeatTier) {
        this.ingredient = ingredient;
        this.result = result;
        this.time = time;
        this.requiredHeatTier = requiredHeatTier;
    }

    public SizedIngredient sizedIngredient() {
        return this.ingredient;
    }

    public int getIngredientCount() {
        return this.ingredient.count();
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

    public MercuryTier requiredHeatTier() {
        return this.requiredHeatTier;
    }

    /**
     * @return the mercury tier of the single ingredient item, if the ingredient is a principle mercury
     */
    public Optional<MercuryTier> inputMercuryTier() {
        var first = this.ingredient.ingredient().items().findFirst();
        return first.flatMap(holder -> PrincipleLookup.mercuryOf(holder.value()));
    }

    /**
     * @return the mercury tier produced by this recipe, if the result is a principle mercury
     */
    public Optional<MercuryTier> outputMercuryTier() {
        return PrincipleLookup.mercuryOf(this.result.create());
    }

    @Override
    public @NotNull RecipeType<MercuryExaltationRecipe> getType() {
        return RecipeTypeRegistry.MERCURY_EXALTATION.get();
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
        return new ItemStack(BlockRegistry.ALUDEL.get());
    }

    @Override
    public @NotNull RecipeSerializer<MercuryExaltationRecipe> getSerializer() {
        return RecipeSerializerRegistry.MERCURY_EXALTATION.get();
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new MercuryExaltationRecipeDisplay(
                this.ingredient,
                this.result,
                this.time,
                this.requiredHeatTier,
                new SlotDisplay.ItemSlotDisplay(BlockRegistry.ALUDEL.get().asItem())
        ));
    }
}
