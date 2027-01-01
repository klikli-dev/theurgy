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

import java.util.List;

public record CrucibleRecipeDisplay(
        List<SizedIngredient> ingredients,
        ItemStackTemplate output,
        int yieldPercent,
        int groundYieldPercent,
        int time,
        SlotDisplay craftingStation
) implements RecipeDisplay {

    public static final MapCodec<CrucibleRecipeDisplay> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.listOf(1, 2).fieldOf("ingredients").forGetter(CrucibleRecipeDisplay::ingredients),
            ItemStackTemplate.CODEC.fieldOf("output").forGetter(CrucibleRecipeDisplay::output),
            Codec.INT.fieldOf("yield_percent").forGetter(CrucibleRecipeDisplay::yieldPercent),
            Codec.INT.fieldOf("ground_yield_percent").forGetter(CrucibleRecipeDisplay::groundYieldPercent),
            Codec.INT.fieldOf("time").forGetter(CrucibleRecipeDisplay::time),
            SlotDisplay.CODEC.fieldOf("craftingStation").forGetter(CrucibleRecipeDisplay::craftingStation)
    ).apply(instance, CrucibleRecipeDisplay::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CrucibleRecipeDisplay> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()),
            CrucibleRecipeDisplay::ingredients,
            ItemStackTemplate.STREAM_CODEC,
            CrucibleRecipeDisplay::output,
            ByteBufCodecs.INT,
            CrucibleRecipeDisplay::yieldPercent,
            ByteBufCodecs.INT,
            CrucibleRecipeDisplay::groundYieldPercent,
            ByteBufCodecs.INT,
            CrucibleRecipeDisplay::time,
            SlotDisplay.STREAM_CODEC,
            CrucibleRecipeDisplay::craftingStation,
            CrucibleRecipeDisplay::new
    );

    @Override
    public Type<? extends RecipeDisplay> type() {
        return RecipeDisplayRegistry.CRUCIBLE.get();
    }

    @Override
    public SlotDisplay result() {
        return new SlotDisplay.ItemStackSlotDisplay(this.output);
    }
}
