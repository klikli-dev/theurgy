// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe;

import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.recipe.display.SignatureIncubationRecipeDisplay;
import com.klikli_dev.theurgy.content.recipe.input.SignatureIncubationRecipeInput;
import com.klikli_dev.theurgy.content.recipe.result.RecipeResult;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.RecipeSerializerRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * Recipe for the multiblock incubation apparatus: maps an exact {@link IncubationSignature}
 * to a resulting item stack and processing duration in ticks.
 */
public record SignatureIncubationRecipe(
        IncubationSignature signature,
        RecipeResult result,
        int time,
        Optional<FindTarget> findTarget
) implements Recipe<SignatureIncubationRecipeInput> {

    public static final int DEFAULT_TIME = 100;

    public SignatureIncubationRecipe(IncubationSignature signature, RecipeResult result, int time) {
        this(signature, result, time, Optional.empty());
    }

    public static final MapCodec<SignatureIncubationRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            IncubationSignature.CODEC.fieldOf("signature").forGetter(SignatureIncubationRecipe::signature),
            RecipeResult.CODEC.fieldOf("result").forGetter(SignatureIncubationRecipe::result),
            Codec.INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(SignatureIncubationRecipe::time),
            FindTarget.CODEC.optionalFieldOf("target").forGetter(SignatureIncubationRecipe::findTarget)
    ).apply(instance, SignatureIncubationRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SignatureIncubationRecipe> STREAM_CODEC = StreamCodec.composite(
            IncubationSignature.STREAM_CODEC,
            SignatureIncubationRecipe::signature,
            RecipeResult.STREAM_CODEC,
            SignatureIncubationRecipe::result,
            ByteBufCodecs.INT,
            SignatureIncubationRecipe::time,
            ByteBufCodecs.optional(FindTarget.STREAM_CODEC),
            SignatureIncubationRecipe::findTarget,
            SignatureIncubationRecipe::new
    );

    public static final RecipeSerializer<SignatureIncubationRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public @NotNull RecipeType<SignatureIncubationRecipe> getType() {
        return RecipeTypeRegistry.SIGNATURE_INCUBATION.get();
    }

    @Override
    public boolean matches(@NotNull SignatureIncubationRecipeInput input, @NotNull Level level) {
        return this.signature.equals(input.signature());
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull SignatureIncubationRecipeInput input) {
        return this.result.getStack().copy();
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

    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.result.getStack();
    }

    public @NotNull ItemStack getToastSymbol() {
        return new ItemStack(BlockRegistry.INCUBATION_PEDESTAL.get());
    }

    @Override
    public @NotNull RecipeSerializer<SignatureIncubationRecipe> getSerializer() {
        return RecipeSerializerRegistry.SIGNATURE_INCUBATION.get();
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new SignatureIncubationRecipeDisplay(
                this.signature,
                this.result,
                this.time,
                new SlotDisplay.ItemSlotDisplay(BlockRegistry.INCUBATION_PEDESTAL.get().asItem())
        ));
    }
}
