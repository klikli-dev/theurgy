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

public record SaltDigestionRecipeDisplay(
        SizedIngredient ingredient,
        ItemStackTemplate output,
        int time,
        SlotDisplay craftingStation
) implements RecipeDisplay {

    public static final MapCodec<SaltDigestionRecipeDisplay> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.fieldOf("ingredient").forGetter(SaltDigestionRecipeDisplay::ingredient),
            ItemStackTemplate.CODEC.fieldOf("output").forGetter(SaltDigestionRecipeDisplay::output),
            Codec.INT.fieldOf("time").forGetter(SaltDigestionRecipeDisplay::time),
            SlotDisplay.CODEC.fieldOf("craftingStation").forGetter(SaltDigestionRecipeDisplay::craftingStation)
    ).apply(instance, SaltDigestionRecipeDisplay::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaltDigestionRecipeDisplay> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC,
            SaltDigestionRecipeDisplay::ingredient,
            ItemStackTemplate.STREAM_CODEC,
            SaltDigestionRecipeDisplay::output,
            ByteBufCodecs.INT,
            SaltDigestionRecipeDisplay::time,
            SlotDisplay.STREAM_CODEC,
            SaltDigestionRecipeDisplay::craftingStation,
            SaltDigestionRecipeDisplay::new
    );

    @Override
    public Type<? extends RecipeDisplay> type() {
        return RecipeDisplayRegistry.SALT_DIGESTION.get();
    }

    @Override
    public SlotDisplay result() {
        return new SlotDisplay.ItemStackSlotDisplay(this.output);
    }
}
