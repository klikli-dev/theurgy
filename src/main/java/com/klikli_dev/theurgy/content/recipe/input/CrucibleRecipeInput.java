// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe.input;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Recipe input for the early-tier Crucible, carrying up to two input stacks (single ore refining or two-input alloying).
 */
public record CrucibleRecipeInput(List<ItemStack> items) implements RecipeInput {

    public CrucibleRecipeInput {
        items = List.copyOf(items);
    }

    @Override
    public @NotNull ItemStack getItem(int slot) {
        if (slot < 0 || slot >= this.items.size()) {
            return ItemStack.EMPTY;
        }
        return this.items.get(slot);
    }

    @Override
    public int size() {
        return this.items.size();
    }
}
