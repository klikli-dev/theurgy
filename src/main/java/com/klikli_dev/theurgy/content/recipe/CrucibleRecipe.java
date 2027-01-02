// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe;

import com.klikli_dev.theurgy.content.recipe.display.CrucibleRecipeDisplay;
import com.klikli_dev.theurgy.content.recipe.input.CrucibleRecipeInput;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Recipe for the early-tier Crucible: refines raw ore into ingots or alloys two inputs (such as copper + zinc -> brass).
 * <p>
 * For grindable ore recipes, {@code yield_percent} and {@code ground_yield_percent} are the CRUDE-heater reference
 * yields: unground ore yield and ground ore yield (including the Grinder bonus). Other heat levels add their offsets
 * from {@code CrucibleConstants}, aids add +25 each on ground ore, and the total is capped at 250%. Non-grindable
 * recipes keep their fixed {@code yield_percent} regardless of heat, Grinder or aids.
 */
public class CrucibleRecipe implements Recipe<CrucibleRecipeInput> {

    public static final int DEFAULT_TIME = 400;
    /** CRUDE-heater reference yield of raw ore, unground. */
    public static final int DEFAULT_YIELD_PERCENT = 150;
    /** CRUDE-heater reference yield of raw ore, ground by a Grinder. */
    public static final int DEFAULT_GROUND_YIELD_PERCENT = 200;

    public static final MapCodec<CrucibleRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SizedIngredient.NESTED_CODEC.listOf(1, 2).fieldOf("ingredients").forGetter(r -> r.ingredients),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result),
            Codec.INT.optionalFieldOf("yield_percent", DEFAULT_YIELD_PERCENT).forGetter(r -> r.yieldPercent),
            Codec.INT.optionalFieldOf("ground_yield_percent", DEFAULT_GROUND_YIELD_PERCENT).forGetter(r -> r.groundYieldPercent),
            Codec.INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(r -> r.time)
    ).apply(instance, CrucibleRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CrucibleRecipe> STREAM_CODEC = StreamCodec.composite(
            SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()),
            r -> r.ingredients,
            ItemStackTemplate.STREAM_CODEC,
            r -> r.result,
            ByteBufCodecs.INT,
            r -> r.yieldPercent,
            ByteBufCodecs.INT,
            r -> r.groundYieldPercent,
            ByteBufCodecs.INT,
            r -> r.time,
            CrucibleRecipe::new
    );

    public static final RecipeSerializer<CrucibleRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    protected final List<SizedIngredient> ingredients;
    protected final ItemStackTemplate result;
    protected final int yieldPercent;
    protected final int groundYieldPercent;
    protected final int time;

    public CrucibleRecipe(List<SizedIngredient> ingredients, ItemStackTemplate result, int yieldPercent, int groundYieldPercent, int time) {
        if (ingredients.isEmpty() || ingredients.size() > 2) {
            throw new IllegalArgumentException("CrucibleRecipe requires 1 or 2 ingredients, got " + ingredients.size());
        }
        this.ingredients = List.copyOf(ingredients);
        this.result = result;
        this.yieldPercent = yieldPercent;
        this.groundYieldPercent = groundYieldPercent;
        this.time = time;
    }

    public List<SizedIngredient> getSizedIngredients() {
        return this.ingredients;
    }

    public int getYieldPercent() {
        return this.yieldPercent;
    }

    public int getGroundYieldPercent() {
        return this.groundYieldPercent;
    }

    public int getTime() {
        return this.time;
    }

    public boolean acceptsIngredient(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (SizedIngredient ingredient : this.ingredients) {
            if (ingredient.ingredient().test(stack)) {
                return true;
            }
        }
        return false;
    }

    public boolean isGrindable() {
        return this.ingredients.size() == 1 && this.groundYieldPercent > this.yieldPercent;
    }

    public boolean matchesSingleGround(ItemStack stack) {
        return this.isGrindable() && !stack.isEmpty() && this.ingredients.getFirst().test(stack);
    }

    /**
     * Finds a slot assignment matching each recipe ingredient to a distinct non-empty input slot.
     *
     * @return array of slot indices (one per ingredient) or null if the input does not match
     */
    public int[] matchSlots(CrucibleRecipeInput input) {
        int needed = this.ingredients.size();
        List<Integer> nonEmpty = new ArrayList<>();
        for (int i = 0; i < input.size(); i++) {
            if (!input.getItem(i).isEmpty()) {
                nonEmpty.add(i);
            }
        }
        if (nonEmpty.size() < needed) {
            return null;
        }
        if (needed == 1) {
            SizedIngredient ing = this.ingredients.getFirst();
            for (int slot : nonEmpty) {
                if (ing.test(input.getItem(slot))) {
                    return new int[]{slot};
                }
            }
            return null;
        }
        SizedIngredient ing0 = this.ingredients.get(0);
        SizedIngredient ing1 = this.ingredients.get(1);
        for (int i = 0; i < nonEmpty.size(); i++) {
            int slotA = nonEmpty.get(i);
            if (!ing0.test(input.getItem(slotA))) {
                continue;
            }
            for (int j = 0; j < nonEmpty.size(); j++) {
                if (i == j) {
                    continue;
                }
                int slotB = nonEmpty.get(j);
                if (ing1.test(input.getItem(slotB))) {
                    return new int[]{slotA, slotB};
                }
            }
        }
        return null;
    }

    @Override
    public @NotNull RecipeType<CrucibleRecipe> getType() {
        return RecipeTypeRegistry.CRUCIBLE.get();
    }

    @Override
    public boolean matches(CrucibleRecipeInput input, @NotNull Level level) {
        return this.matchSlots(input) != null;
    }

    @Override
    public @NotNull ItemStack assemble(CrucibleRecipeInput input) {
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
        for (SizedIngredient ingredient : this.ingredients) {
            list.add(ingredient.ingredient());
        }
        return list;
    }

    public @NotNull ItemStack getToastSymbol() {
        return new ItemStack(BlockRegistry.CRUCIBLE.get());
    }

    @Override
    public @NotNull RecipeSerializer<CrucibleRecipe> getSerializer() {
        return RecipeSerializerRegistry.CRUCIBLE.get();
    }

    @Override
    public List<RecipeDisplay> display() {
        return List.of(new CrucibleRecipeDisplay(
                this.ingredients,
                this.result,
                this.yieldPercent,
                this.groundYieldPercent,
                this.time,
                new SlotDisplay.ItemSlotDisplay(BlockRegistry.CRUCIBLE.get().asItem())
        ));
    }
}
