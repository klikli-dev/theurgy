// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe;

import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.recipe.display.SaltDigestionRecipeDisplay;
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
import net.minecraft.world.item.ItemStackTemplate;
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
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * Recipe for the multiblock Digestion Vessel: converts one salt domain into an adjacent salt domain
 * (exactly one hop per job: lateral 2:1, down 1:3, up 4:1).
 */
public class SaltDigestionRecipe implements Recipe<ItemHandlerRecipeInput> {

    public static final int DEFAULT_TIME = 200;

    public static final MapCodec<SaltDigestionRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.fieldOf("ingredient").forGetter(r -> r.ingredient),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result),
            Codec.INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(r -> r.time)
    ).apply(instance, SaltDigestionRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaltDigestionRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC,
            r -> r.ingredient,
            ItemStackTemplate.STREAM_CODEC,
            r -> r.result,
            ByteBufCodecs.INT,
            r -> r.time,
            SaltDigestionRecipe::new
    );

    public static final RecipeSerializer<SaltDigestionRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    protected final SizedIngredient ingredient;
    protected final ItemStackTemplate result;
    protected final int time;

    public SaltDigestionRecipe(SizedIngredient ingredient, ItemStackTemplate result, int time) {
        this.ingredient = ingredient;
        this.result = result;
        this.time = time;
    }

    public SizedIngredient sizedIngredient() {
        return this.ingredient;
    }

    public int getIngredientCount() {
        return this.ingredient.count();
    }

    public ItemStackTemplate resultTemplate() {
        return this.result;
    }

    /**
     * Resolves the single input salt domain if this recipe takes a single principle salt item.
     */
    public Optional<SaltDomain> inputDomain() {
        var first = this.ingredient.ingredient().items().findFirst();
        return first.flatMap(holder -> PrincipleLookup.saltOf(holder.value()));
    }

    /**
     * Resolves the output salt domain if this recipe produces a principle salt item.
     */
    public Optional<SaltDomain> outputDomain() {
        return PrincipleLookup.saltOf(this.result.create());
    }

    /**
     * True when either the input or output domain is tier 3 or 4, requiring a Crystallizer in the network.
     */
    public boolean requiresCrystallizer() {
        boolean inputHigh = this.inputDomain().map(d -> d.tier() >= 3).orElse(false);
        boolean outputHigh = this.outputDomain().map(d -> d.tier() >= 3).orElse(false);
        return inputHigh || outputHigh;
    }

    @Override
    public @NotNull RecipeType<SaltDigestionRecipe> getType() {
        return RecipeTypeRegistry.SALT_DIGESTION.get();
    }

    @Override
    public boolean matches(ItemHandlerRecipeInput input, @NotNull Level level) {
        return this.ingredient.test(input.getItem(0));
    }

    @Override
    public @NotNull ItemStack assemble(ItemHandlerRecipeInput input) {
        return this.result.create();
    }

    @Override
    public boolean showNotification() {
        return true;
    }

    @Override
    public String group() {
        return "";
    }

    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.result.create();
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
        list.add(this.ingredient.ingredient());
        return list;
    }

    public @NotNull ItemStack getToastSymbol() {
        return new ItemStack(BlockRegistry.DIGESTION_VESSEL.get());
    }

    @Override
    public @NotNull RecipeSerializer<SaltDigestionRecipe> getSerializer() {
        return RecipeSerializerRegistry.SALT_DIGESTION.get();
    }

    public int getTime() {
        return this.time;
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new SaltDigestionRecipeDisplay(
                this.ingredient,
                this.result,
                this.time,
                new SlotDisplay.ItemSlotDisplay(BlockRegistry.DIGESTION_VESSEL.get().asItem())
        ));
    }
}
