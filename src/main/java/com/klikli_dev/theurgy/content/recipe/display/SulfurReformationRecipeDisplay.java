// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe.display;

import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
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

public record SulfurReformationRecipeDisplay(
        SulfurAspect source,
        SulfurAspect target,
        int time,
        int flux,
        SlotDisplay craftingStation
) implements RecipeDisplay {

    public static final MapCodec<SulfurReformationRecipeDisplay> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SulfurAspect.CODEC.fieldOf("source").forGetter(SulfurReformationRecipeDisplay::source),
            SulfurAspect.CODEC.fieldOf("target").forGetter(SulfurReformationRecipeDisplay::target),
            Codec.INT.fieldOf("time").forGetter(SulfurReformationRecipeDisplay::time),
            Codec.INT.fieldOf("flux").forGetter(SulfurReformationRecipeDisplay::flux),
            SlotDisplay.CODEC.fieldOf("craftingStation").forGetter(SulfurReformationRecipeDisplay::craftingStation)
    ).apply(instance, SulfurReformationRecipeDisplay::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SulfurReformationRecipeDisplay> STREAM_CODEC = StreamCodec.composite(
            SulfurAspect.STREAM_CODEC,
            SulfurReformationRecipeDisplay::source,
            SulfurAspect.STREAM_CODEC,
            SulfurReformationRecipeDisplay::target,
            ByteBufCodecs.INT,
            SulfurReformationRecipeDisplay::time,
            ByteBufCodecs.INT,
            SulfurReformationRecipeDisplay::flux,
            SlotDisplay.STREAM_CODEC,
            SulfurReformationRecipeDisplay::craftingStation,
            SulfurReformationRecipeDisplay::new
    );

    @Override
    public Type<? extends RecipeDisplay> type() {
        return RecipeDisplayRegistry.SULFUR_REFORMATION.get();
    }

    @Override
    public SlotDisplay result() {
        return new SlotDisplay.ItemStackSlotDisplay(new ItemStackTemplate(PrincipleLookup.itemFor(this.target), 1));
    }
}
