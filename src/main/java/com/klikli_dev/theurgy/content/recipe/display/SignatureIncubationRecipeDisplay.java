// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe.display;

import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import com.klikli_dev.theurgy.content.recipe.result.RecipeResult;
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

public record SignatureIncubationRecipeDisplay(
        IncubationSignature signature,
        RecipeResult output,
        int time,
        SlotDisplay craftingStation
) implements RecipeDisplay {

    public static final MapCodec<SignatureIncubationRecipeDisplay> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            IncubationSignature.CODEC.fieldOf("signature").forGetter(SignatureIncubationRecipeDisplay::signature),
            RecipeResult.CODEC.fieldOf("output").forGetter(SignatureIncubationRecipeDisplay::output),
            Codec.INT.fieldOf("time").forGetter(SignatureIncubationRecipeDisplay::time),
            SlotDisplay.CODEC.fieldOf("craftingStation").forGetter(SignatureIncubationRecipeDisplay::craftingStation)
    ).apply(instance, SignatureIncubationRecipeDisplay::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SignatureIncubationRecipeDisplay> STREAM_CODEC = StreamCodec.composite(
            IncubationSignature.STREAM_CODEC,
            SignatureIncubationRecipeDisplay::signature,
            RecipeResult.STREAM_CODEC,
            SignatureIncubationRecipeDisplay::output,
            ByteBufCodecs.INT,
            SignatureIncubationRecipeDisplay::time,
            SlotDisplay.STREAM_CODEC,
            SignatureIncubationRecipeDisplay::craftingStation,
            SignatureIncubationRecipeDisplay::new
    );

    @Override
    public Type<? extends RecipeDisplay> type() {
        return RecipeDisplayRegistry.SIGNATURE_INCUBATION.get();
    }

    @Override
    public SlotDisplay result() {
        return new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(this.output.getStack()));
    }
}
