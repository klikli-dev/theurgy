// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe;

import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationConstants;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.display.SulfurReformationRecipeDisplay;
import com.klikli_dev.theurgy.content.recipe.input.ItemHandlerRecipeInput;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.RecipeSerializerRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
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

/**
 * Recipe for the multiblock Reformation Still: converts one sulfur aspect into another aspect along the shorter way
 * around the six-aspect wheel, 1:1. Time and mercury flux scale with the number of wheel steps.
 */
public class SulfurReformationRecipe implements Recipe<ItemHandlerRecipeInput> {

    public static final MapCodec<SulfurReformationRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SulfurAspect.CODEC.fieldOf("source").forGetter(r -> r.source),
            SulfurAspect.CODEC.fieldOf("target").forGetter(r -> r.target),
            Codec.INT.optionalFieldOf("time", -1).forGetter(r -> r.time),
            Codec.INT.optionalFieldOf("flux", -1).forGetter(r -> r.flux)
    ).apply(instance, SulfurReformationRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SulfurReformationRecipe> STREAM_CODEC = StreamCodec.composite(
            SulfurAspect.STREAM_CODEC,
            r -> r.source,
            SulfurAspect.STREAM_CODEC,
            r -> r.target,
            ByteBufCodecs.INT,
            r -> r.time,
            ByteBufCodecs.INT,
            r -> r.flux,
            SulfurReformationRecipe::new
    );

    public static final RecipeSerializer<SulfurReformationRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    protected final SulfurAspect source;
    protected final SulfurAspect target;
    protected final int time;
    protected final int flux;
    protected final Ingredient ingredient;

    public SulfurReformationRecipe(SulfurAspect source, SulfurAspect target, int time, int flux) {
        this.source = source;
        this.target = target;
        int steps = ReformationConstants.wheelSteps(source, target);
        this.time = time > 0 ? time : ReformationConstants.timeForSteps(steps);
        this.flux = flux >= 0 ? flux : ReformationConstants.fluxForSteps(steps);
        this.ingredient = Ingredient.of(PrincipleLookup.itemFor(source));
    }

    public SulfurAspect source() {
        return this.source;
    }

    public SulfurAspect target() {
        return this.target;
    }

    public int steps() {
        return ReformationConstants.wheelSteps(this.source, this.target);
    }

    public int getTime() {
        return this.time;
    }

    public int getFlux() {
        return this.flux;
    }

    public int getFluxPerTick() {
        return this.time > 0 ? this.flux / this.time : 0;
    }

    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(PrincipleLookup.itemFor(this.target), ReformationConstants.OUTPUT_COUNT);
    }

    @Override
    public @NotNull RecipeType<SulfurReformationRecipe> getType() {
        return RecipeTypeRegistry.SULFUR_REFORMATION.get();
    }

    @Override
    public boolean matches(ItemHandlerRecipeInput input, @NotNull Level level) {
        return PrincipleLookup.sulfurOf(input.getItem(0)).map(aspect -> aspect == this.source).orElse(false);
    }

    @Override
    public @NotNull ItemStack assemble(ItemHandlerRecipeInput input) {
        return new ItemStack(PrincipleLookup.itemFor(this.target), ReformationConstants.OUTPUT_COUNT);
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
    public boolean isSpecial() {
        return true;
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        if (!this.ingredient.isEmpty()) {
            list.add(this.ingredient);
        }
        return list;
    }

    public @NotNull ItemStack getToastSymbol() {
        return new ItemStack(BlockRegistry.REFORMATION_STILL.get());
    }

    @Override
    public @NotNull RecipeSerializer<SulfurReformationRecipe> getSerializer() {
        return RecipeSerializerRegistry.SULFUR_REFORMATION.get();
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new SulfurReformationRecipeDisplay(
                this.source,
                this.target,
                this.time,
                this.flux,
                new SlotDisplay.ItemSlotDisplay(BlockRegistry.REFORMATION_STILL.get().asItem())
        ));
    }
}
