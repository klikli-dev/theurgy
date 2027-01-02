// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.item.divinationrod.DivinationRodItem;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.SulfurRegistry;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Set;

public class DivinationRodGameTests {

    private static final int GRID_SIZE = 3;

    public static void craftNormalT1Rod(GameTestHelper helper) {
        var input = CraftingInput.of(GRID_SIZE, GRID_SIZE, t1Ingredients());
        var recipe = requireRecipe(helper, input, "Expected the normal t1 divination rod recipe to resolve");

        var output = recipe.value().assemble(input);

        helper.assertTrue(ItemStack.isSameItemSameComponents(output, new ItemStack(ItemRegistry.DIVINATION_ROD_T1.get())), "Crafted normal t1 divination rod should match the expected item");
        helper.assertTrue(output.getOrDefault(DataComponentRegistry.DIVINATION_SETTINGS_ALLOW_ATTUNING, false), "Normal t1 divination rod should keep its default attunement setting");
        helper.assertTrue(output.has(DataComponentRegistry.DIVINATION_SETTINGS_ALLOWED_BLOCKS_TAG), "Normal t1 divination rod should keep its allowed-block tag component");
        helper.assertTrue(output.has(DataComponentRegistry.DIVINATION_SETTINGS_DISALLOWED_BLOCKS_TAG), "Normal t1 divination rod should keep its disallowed-block tag component");
        helper.assertTrue(output.getOrDefault(DataComponentRegistry.DIVINATION_SETTINGS_RANGE, -1) == 96, "Normal t1 divination rod should keep its default range");
        helper.assertTrue(output.getOrDefault(DataComponentRegistry.DIVINATION_SETTINGS_DURATION, -1) == 40, "Normal t1 divination rod should keep its default duration");
        helper.assertTrue(output.getOrDefault(DataComponentRegistry.DIVINATION_SETTINGS_MAX_DAMAGE, -1) == 8, "Normal t1 divination rod should keep its default durability");
        helper.succeed();
    }

    public static void sulfurAttunedRodRecipesRemoved(GameTestHelper helper) {
        var level = helper.getLevel();
        for (var input : List.of(CraftingInput.of(GRID_SIZE, GRID_SIZE, sulfurIngredients()),
                CraftingInput.of(GRID_SIZE, GRID_SIZE, copperSulfurIngredients()))) {
            helper.assertTrue(level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).isEmpty(),
                    "Sulfur-attuned divination rods must no longer be craftable");
        }

        Set<Item> sulfurRods = Set.of(
                ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT.get(),
                ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_COMMON.get(),
                ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_RARE.get(),
                ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_PRECIOUS.get()
        );
        long matches = level.getServer().getRecipeManager().recipeMap().byType(RecipeType.CRAFTING).stream()
                .filter(holder -> holder.value() instanceof ShapedRecipe shaped
                        && shaped.result != null && sulfurRods.contains(shaped.result.item().value()))
                .count();
        helper.assertTrue(matches == 0, "Expected no crafting recipes for sulfur-attuned divination rods, found " + matches);

        ItemStack existingRod = new ItemStack(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT.get());
        existingRod.set(DataComponentRegistry.DIVINATION_LINKED_BLOCK, Blocks.DIRT.builtInRegistryHolder());
        helper.assertTrue(DivinationRodItem.getLinkedBlockStack(existingRod).is(Blocks.DIRT.asItem()),
                "Existing sulfur-attuned rods must keep working");
        helper.assertTrue(!existingRod.getOrDefault(DataComponentRegistry.DIVINATION_SETTINGS_ALLOW_ATTUNING, true),
                "Sulfur-attuned rods must keep attuning disabled");
        helper.succeed();
    }

    private static List<ItemStack> t1Ingredients() {
        return List.of(
                ItemStack.EMPTY, new ItemStack(Items.GLASS), new ItemStack(Items.STICK),
                ItemStack.EMPTY, new ItemStack(Items.STICK), new ItemStack(Items.GLASS),
                new ItemStack(Items.STICK), ItemStack.EMPTY, ItemStack.EMPTY
        );
    }

    private static List<ItemStack> sulfurIngredients() {
        return List.of(
                ItemStack.EMPTY, new ItemStack(Items.GLASS), new ItemStack(SulfurRegistry.DIRT.get()),
                ItemStack.EMPTY, new ItemStack(Items.STICK), new ItemStack(Items.GLASS),
                new ItemStack(Items.STICK), ItemStack.EMPTY, ItemStack.EMPTY
        );
    }

    private static List<ItemStack> copperSulfurIngredients() {
        return List.of(
                ItemStack.EMPTY, new ItemStack(Items.GLASS), new ItemStack(SulfurRegistry.COPPER.get()),
                ItemStack.EMPTY, new ItemStack(Items.STICK), new ItemStack(Items.GLASS),
                new ItemStack(Items.STICK), ItemStack.EMPTY, ItemStack.EMPTY
        );
    }

    private static RecipeHolder<CraftingRecipe> requireRecipe(GameTestHelper helper, CraftingInput input, String failureMessage) {
        var recipe = helper.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        if (recipe.isPresent()) {
            return recipe.get();
        }

        var matchingRecipes = helper.getLevel().getServer().getRecipeManager().recipeMap().byType(RecipeType.CRAFTING).stream()
                .filter(entry -> entry.value().matches(input, helper.getLevel()))
                .map(RecipeHolder::id)
                .map(ResourceKey::identifier)
                .map(Object::toString)
                .toList();

        helper.fail(failureMessage + "; matching recipes: " + matchingRecipes);
        throw new IllegalStateException("Unreachable after helper.fail");
    }
}
