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

public record MatterFermentationRecipeDisplay(
        SizedIngredient ingredient,
        int waterAmount,
        ItemStackTemplate output,
        int time,
        SlotDisplay craftingStation
) implements RecipeDisplay {

    public static final MapCodec<MatterFermentationRecipeDisplay> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.fieldOf("ingredient").forGetter(MatterFermentationRecipeDisplay::ingredient),
            Codec.INT.fieldOf("water").forGetter(MatterFermentationRecipeDisplay::waterAmount),
            ItemStackTemplate.CODEC.fieldOf("output").forGetter(MatterFermentationRecipeDisplay::output),
            Codec.INT.fieldOf("time").forGetter(MatterFermentationRecipeDisplay::time),
            SlotDisplay.CODEC.fieldOf("craftingStation").forGetter(MatterFermentationRecipeDisplay::craftingStation)
    ).apply(instance, MatterFermentationRecipeDisplay::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MatterFermentationRecipeDisplay> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC,
            MatterFermentationRecipeDisplay::ingredient,
            ByteBufCodecs.INT,
            MatterFermentationRecipeDisplay::waterAmount,
            ItemStackTemplate.STREAM_CODEC,
            MatterFermentationRecipeDisplay::output,
            ByteBufCodecs.INT,
            MatterFermentationRecipeDisplay::time,
            SlotDisplay.STREAM_CODEC,
            MatterFermentationRecipeDisplay::craftingStation,
            MatterFermentationRecipeDisplay::new
    );

    @Override
    public Type<? extends RecipeDisplay> type() {
        return RecipeDisplayRegistry.MATTER_FERMENTATION.get();
    }

    @Override
    public SlotDisplay result() {
        return new SlotDisplay.ItemStackSlotDisplay(this.output);
    }
}
