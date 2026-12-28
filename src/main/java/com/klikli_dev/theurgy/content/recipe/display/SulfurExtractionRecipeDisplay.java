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
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.List;

public record SulfurExtractionRecipeDisplay(
        SizedIngredient ingredient,
        SizedFluidIngredient solvent,
        List<ItemStackTemplate> outputs,
        int time,
        SlotDisplay craftingStation
) implements RecipeDisplay {

    public static final MapCodec<SulfurExtractionRecipeDisplay> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.fieldOf("ingredient").forGetter(SulfurExtractionRecipeDisplay::ingredient),
            SizedFluidIngredient.CODEC.fieldOf("solvent").forGetter(SulfurExtractionRecipeDisplay::solvent),
            ItemStackTemplate.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("outputs").forGetter(SulfurExtractionRecipeDisplay::outputs),
            Codec.INT.fieldOf("time").forGetter(SulfurExtractionRecipeDisplay::time),
            SlotDisplay.CODEC.fieldOf("craftingStation").forGetter(SulfurExtractionRecipeDisplay::craftingStation)
    ).apply(instance, SulfurExtractionRecipeDisplay::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SulfurExtractionRecipeDisplay> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC,
            SulfurExtractionRecipeDisplay::ingredient,
            SizedFluidIngredient.STREAM_CODEC,
            SulfurExtractionRecipeDisplay::solvent,
            ItemStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list()),
            SulfurExtractionRecipeDisplay::outputs,
            ByteBufCodecs.INT,
            SulfurExtractionRecipeDisplay::time,
            SlotDisplay.STREAM_CODEC,
            SulfurExtractionRecipeDisplay::craftingStation,
            SulfurExtractionRecipeDisplay::new
    );

    @Override
    public Type<? extends RecipeDisplay> type() {
        return RecipeDisplayRegistry.SULFUR_EXTRACTION.get();
    }

    @Override
    public SlotDisplay result() {
        return new SlotDisplay.ItemStackSlotDisplay(this.outputs.getFirst());
    }
}
