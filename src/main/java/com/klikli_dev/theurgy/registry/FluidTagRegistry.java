// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

public class FluidTagRegistry {
    public static final TagKey<Fluid> SOLVENT = tag("solvent");
    public static final TagKey<Fluid> SAL_AMMONIAC = tag("sal_ammoniac");
    /**
     * Steam, for other mods to use as well. The c-namespace tag is the common steam tag.
     */
    public static final TagKey<Fluid> STEAM = tag(Identifier.fromNamespaceAndPath("c", "steam"));

    public static TagKey<Fluid> tag(String id) {
        return tag(Theurgy.loc(id));
    }

    public static TagKey<Fluid> tag(Identifier id) {
        return TagKey.create(Registries.FLUID, id);
    }
}
