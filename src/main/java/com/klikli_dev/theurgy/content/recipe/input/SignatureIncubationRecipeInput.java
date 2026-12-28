// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.recipe.input;

import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

import java.util.Objects;

/**
 * Recipe input wrapping an {@link IncubationSignature} for signature incubation lookups.
 */
public record SignatureIncubationRecipeInput(IncubationSignature signature) implements RecipeInput {
    public SignatureIncubationRecipeInput {
        Objects.requireNonNull(signature, "signature must not be null");
    }

    @Override
    public ItemStack getItem(int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public int size() {
        return 0;
    }

    @Override
    public boolean isEmpty() {
        return false;
    }
}
