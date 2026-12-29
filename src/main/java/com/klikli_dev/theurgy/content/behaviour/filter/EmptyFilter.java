// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.filter;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

public class EmptyFilter extends Filter {
    protected EmptyFilter() {
        super(RegistryAccess.EMPTY, ItemStack.EMPTY);
    }

    @Override
    protected void initFromFilterItemStack(HolderLookup.Provider provider, ItemStack filterItemStack) {

    }

    @Override
    public boolean test(Level level, ItemStack stack, boolean matchDataComponents) {
        return true;
    }

    @Override
    public boolean test(Level level, FluidStack stack, boolean matchDataComponents) {
        return true;
    }

    @Override
    public boolean restricts() {
        return false;
    }
}
