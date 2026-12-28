// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.principle;

import com.klikli_dev.theurgy.content.item.principle.PrincipleMercuryItem;
import com.klikli_dev.theurgy.content.item.principle.PrincipleSaltItem;
import com.klikli_dev.theurgy.content.item.principle.PrincipleSulfurItem;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.Optional;

/**
 * Single central lookup between items/stacks/resources and the three alchemical principles.
 */
public final class PrincipleLookup {
    private PrincipleLookup() {
    }

    public static Optional<SaltDomain> saltOf(Item item) {
        if (item instanceof PrincipleSaltItem saltItem) {
            return Optional.of(saltItem.domain());
        }
        return Optional.empty();
    }

    public static Optional<SaltDomain> saltOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return saltOf(stack.getItem());
    }

    public static Optional<SaltDomain> saltOf(ItemResource resource) {
        if (resource == null || resource.isEmpty()) {
            return Optional.empty();
        }
        return saltOf(resource.getItem());
    }

    public static Optional<SulfurAspect> sulfurOf(Item item) {
        if (item instanceof PrincipleSulfurItem sulfurItem) {
            return Optional.of(sulfurItem.aspect());
        }
        return Optional.empty();
    }

    public static Optional<SulfurAspect> sulfurOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return sulfurOf(stack.getItem());
    }

    public static Optional<SulfurAspect> sulfurOf(ItemResource resource) {
        if (resource == null || resource.isEmpty()) {
            return Optional.empty();
        }
        return sulfurOf(resource.getItem());
    }

    public static Optional<MercuryTier> mercuryOf(Item item) {
        if (item instanceof PrincipleMercuryItem mercuryItem) {
            return Optional.of(mercuryItem.tier());
        }
        return Optional.empty();
    }

    public static Optional<MercuryTier> mercuryOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return mercuryOf(stack.getItem());
    }

    public static Optional<MercuryTier> mercuryOf(ItemResource resource) {
        if (resource == null || resource.isEmpty()) {
            return Optional.empty();
        }
        return mercuryOf(resource.getItem());
    }

    public static Item itemFor(SaltDomain domain) {
        return switch (domain) {
            case VEGETAL -> ItemRegistry.VEGETAL_SALT.get();
            case ANIMUS -> ItemRegistry.ANIMUS_SALT.get();
            case STRATA -> ItemRegistry.STRATA_SALT.get();
            case METALLIC -> ItemRegistry.METALLIC_SALT.get();
            case CRYSTALLINE -> ItemRegistry.CRYSTALLINE_SALT.get();
            case AETHERIC -> ItemRegistry.AETHERIC_SALT.get();
        };
    }

    public static Item itemFor(SulfurAspect aspect) {
        return switch (aspect) {
            case FERMENTATIVE -> ItemRegistry.FERMENTATIVE_SULFUR.get();
            case CALORIC -> ItemRegistry.CALORIC_SULFUR.get();
            case SOLAR -> ItemRegistry.SOLAR_SULFUR.get();
            case FIXATIVE -> ItemRegistry.FIXATIVE_SULFUR.get();
            case VITREOUS -> ItemRegistry.VITREOUS_SULFUR.get();
            case UMBRAL -> ItemRegistry.UMBRAL_SULFUR.get();
        };
    }

    public static Item itemFor(MercuryTier tier) {
        return switch (tier) {
            case CRUDE -> ItemRegistry.CRUDE_MERCURY.get();
            case REFINED -> ItemRegistry.REFINED_MERCURY.get();
            case SUBLIMATED -> ItemRegistry.SUBLIMATED_MERCURY.get();
        };
    }
}
