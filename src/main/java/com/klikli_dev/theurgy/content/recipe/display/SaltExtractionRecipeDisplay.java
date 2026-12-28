// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe.display;

import com.klikli_dev.theurgy.registry.RecipeDisplayRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

public record SaltExtractionRecipeDisplay(
        SizedIngredient ingredient,
        ItemStackTemplate output,
        int time,
        SlotDisplay craftingStation
) implements RecipeDisplay {

    public static final MapCodec<SaltExtractionRecipeDisplay> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.fieldOf("ingredient").forGetter(SaltExtractionRecipeDisplay::ingredient),
            ItemStackTemplate.CODEC.fieldOf("output").forGetter(SaltExtractionRecipeDisplay::output),
            Codec.INT.fieldOf("time").forGetter(SaltExtractionRecipeDisplay::time),
            SlotDisplay.CODEC.fieldOf("craftingStation").forGetter(SaltExtractionRecipeDisplay::craftingStation)
    ).apply(instance, SaltExtractionRecipeDisplay::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaltExtractionRecipeDisplay> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC,
            SaltExtractionRecipeDisplay::ingredient,
            ItemStackTemplate.STREAM_CODEC,
            SaltExtractionRecipeDisplay::output,
            ByteBufCodecs.INT,
            SaltExtractionRecipeDisplay::time,
            SlotDisplay.STREAM_CODEC,
            SaltExtractionRecipeDisplay::craftingStation,
            SaltExtractionRecipeDisplay::new
    );

    @Override
    public Type<? extends RecipeDisplay> type() {
        return RecipeDisplayRegistry.SALT_EXTRACTION.get();
    }

    @Override
    public SlotDisplay result() {
        return new SlotDisplay.ItemStackSlotDisplay(this.output);
    }
}
