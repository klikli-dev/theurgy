// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe.display;

import com.klikli_dev.theurgy.content.principle.MercuryTier;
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

public record MercuryExaltationRecipeDisplay(
        SizedIngredient ingredient,
        ItemStackTemplate output,
        int time,
        MercuryTier requiredHeatTier,
        SlotDisplay craftingStation
) implements RecipeDisplay {

    public static final MapCodec<MercuryExaltationRecipeDisplay> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.fieldOf("ingredient").forGetter(MercuryExaltationRecipeDisplay::ingredient),
            ItemStackTemplate.CODEC.fieldOf("output").forGetter(MercuryExaltationRecipeDisplay::output),
            Codec.INT.fieldOf("time").forGetter(MercuryExaltationRecipeDisplay::time),
            MercuryTier.CODEC.fieldOf("heat_tier").forGetter(MercuryExaltationRecipeDisplay::requiredHeatTier),
            SlotDisplay.CODEC.fieldOf("craftingStation").forGetter(MercuryExaltationRecipeDisplay::craftingStation)
    ).apply(instance, MercuryExaltationRecipeDisplay::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MercuryExaltationRecipeDisplay> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC,
            MercuryExaltationRecipeDisplay::ingredient,
            ItemStackTemplate.STREAM_CODEC,
            MercuryExaltationRecipeDisplay::output,
            ByteBufCodecs.INT,
            MercuryExaltationRecipeDisplay::time,
            MercuryTier.STREAM_CODEC,
            MercuryExaltationRecipeDisplay::requiredHeatTier,
            SlotDisplay.STREAM_CODEC,
            MercuryExaltationRecipeDisplay::craftingStation,
            MercuryExaltationRecipeDisplay::new
    );

    @Override
    public Type<? extends RecipeDisplay> type() {
        return RecipeDisplayRegistry.MERCURY_EXALTATION.get();
    }

    @Override
    public SlotDisplay result() {
        return new SlotDisplay.ItemStackSlotDisplay(this.output);
    }
}
