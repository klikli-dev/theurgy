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

public record MercuryExtractionRecipeDisplay(
        SizedIngredient ingredient,
        ItemStackTemplate output,
        int time,
        SlotDisplay craftingStation
) implements RecipeDisplay {

    public static final MapCodec<MercuryExtractionRecipeDisplay> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.fieldOf("ingredient").forGetter(MercuryExtractionRecipeDisplay::ingredient),
            ItemStackTemplate.CODEC.fieldOf("output").forGetter(MercuryExtractionRecipeDisplay::output),
            Codec.INT.fieldOf("time").forGetter(MercuryExtractionRecipeDisplay::time),
            SlotDisplay.CODEC.fieldOf("craftingStation").forGetter(MercuryExtractionRecipeDisplay::craftingStation)
    ).apply(instance, MercuryExtractionRecipeDisplay::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MercuryExtractionRecipeDisplay> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC,
            MercuryExtractionRecipeDisplay::ingredient,
            ItemStackTemplate.STREAM_CODEC,
            MercuryExtractionRecipeDisplay::output,
            ByteBufCodecs.INT,
            MercuryExtractionRecipeDisplay::time,
            SlotDisplay.STREAM_CODEC,
            MercuryExtractionRecipeDisplay::craftingStation,
            MercuryExtractionRecipeDisplay::new
    );

    @Override
    public Type<? extends RecipeDisplay> type() {
        return RecipeDisplayRegistry.MERCURY_EXTRACTION.get();
    }

    @Override
    public SlotDisplay result() {
        return new SlotDisplay.ItemStackSlotDisplay(this.output);
    }
}
