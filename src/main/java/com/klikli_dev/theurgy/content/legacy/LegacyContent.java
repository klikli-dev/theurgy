// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.legacy;

import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.NiterRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import com.klikli_dev.theurgy.registry.SaltRegistry;
import com.klikli_dev.theurgy.registry.SulfurRegistry;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Single source of truth for legacy content kept in 26.1.2 only so existing worlds lose nothing (THEURGY-23).
 * <p>
 * Everything listed here is replaced by a new machine or material and is hidden from JEI and EMI. The item list is
 * also exported to the {@code theurgy:legacy} item tag by datagen. In 26.4 this class, the tag and everything it
 * names are removed together.
 */
public final class LegacyContent {

    private LegacyContent() {
    }

    private static final class Holder {
        private static final List<Item> ITEMS = buildItems();
        private static final Set<Item> ITEM_SET = Set.copyOf(ITEMS);
        private static final Set<RecipeType<?>> RECIPE_TYPES = Set.of(
                RecipeTypeRegistry.CALCINATION.get(),
                RecipeTypeRegistry.LIQUEFACTION.get(),
                RecipeTypeRegistry.DISTILLATION.get(),
                RecipeTypeRegistry.PYROMANTIC_BRAZIER.get(),
                RecipeTypeRegistry.INCUBATION.get(),
                RecipeTypeRegistry.FERMENTATION.get(),
                RecipeTypeRegistry.DIGESTION.get(),
                RecipeTypeRegistry.REFORMATION.get()
        );
    }

    private static List<Item> buildItems() {
        Set<Item> items = new LinkedHashSet<>();

        // Legacy single-block / old-shape machines replaced by the multiblock machines.
        items.add(ItemRegistry.CALCINATION_OVEN.get()); // replaced by Calcination Kiln
        items.add(ItemRegistry.PYROMANTIC_BRAZIER.get()); // replaced by Heater / Mercurial Heater
        items.add(ItemRegistry.LIQUEFACTION_CAULDRON.get()); // replaced by Maceration Vessel
        items.add(ItemRegistry.DISTILLER.get()); // replaced by Distillation Chamber + Centrifuge
        items.add(ItemRegistry.INCUBATOR.get()); // replaced by Incubation Pedestal + Chamber
        items.add(ItemRegistry.INCUBATOR_MERCURY_VESSEL.get()); // replaced by Mercury Vessel
        items.add(ItemRegistry.INCUBATOR_SALT_VESSEL.get()); // replaced by Salt Vessel
        items.add(ItemRegistry.INCUBATOR_SULFUR_VESSEL.get()); // replaced by Sulfur Vessel
        items.add(ItemRegistry.FERMENTATION_VAT.get()); // replaced by Fermenter
        items.add(ItemRegistry.DIGESTION_VAT.get()); // replaced by Digestion Vessel
        items.add(ItemRegistry.MERCURY_CATALYST.get()); // replaced by Excitation Coil
        items.add(ItemRegistry.CALORIC_FLUX_EMITTER.get()); // replaced by Mercurial Heater / heater placement
        items.add(ItemRegistry.SULFURIC_FLUX_EMITTER.get()); // replaced by Reformation Still
        items.add(ItemRegistry.MERCURY_FLUX_EMITTER.get()); // deprecated, replaced by Transmitter + Receiver
        items.add(ItemRegistry.MERCURY_CAPACITOR.get()); // legacy single-block storage, replaced by Battery
        items.add(ItemRegistry.REFORMATION_SOURCE_PEDESTAL.get()); // replaced by Reformation Still
        items.add(ItemRegistry.REFORMATION_TARGET_PEDESTAL.get()); // replaced by Reformation Still
        items.add(ItemRegistry.REFORMATION_RESULT_PEDESTAL.get()); // replaced by Reformation Still

        // Legacy materials and tools kept for existing worlds.
        items.add(ItemRegistry.MERCURY_SHARD.get()); // legacy mercury from the old Distiller
        items.add(ItemRegistry.MERCURY_CRYSTAL.get()); // legacy mercury from the old Distiller
        items.add(ItemRegistry.PURIFIED_GOLD.get()); // only used by legacy digestion recipes
        items.add(ItemRegistry.FERMENTATION_STARTER.get()); // only used by legacy fermentation recipes
        items.add(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT.get()); // replaced by Divination Cradle
        items.add(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_COMMON.get());
        items.add(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_RARE.get());
        items.add(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_PRECIOUS.get());

        // Legacy alchemical salts, sulfurs and niters.
        SaltRegistry.SALTS.getEntries().forEach(holder -> items.add(holder.get()));
        SulfurRegistry.SULFURS.getEntries().forEach(holder -> items.add(holder.get()));
        NiterRegistry.NITERS.getEntries().forEach(holder -> items.add(holder.get()));

        return List.copyOf(new ArrayList<>(items));
    }

    /** Ordered legacy items; datagen writes this list to the {@code theurgy:legacy} item tag. */
    public static List<Item> items() {
        return Holder.ITEMS;
    }

    public static boolean isLegacyItem(ItemLike item) {
        return Holder.ITEM_SET.contains(item.asItem());
    }

    public static boolean isLegacyItem(ItemStack stack) {
        return !stack.isEmpty() && isLegacyItem(stack.getItem());
    }

    public static boolean isLegacyRecipeType(RecipeType<?> type) {
        return Holder.RECIPE_TYPES.contains(type);
    }

    public static List<ItemStack> legacyStacks() {
        List<ItemStack> stacks = new ArrayList<>(Holder.ITEMS.size());
        for (Item item : Holder.ITEMS) {
            stacks.add(new ItemStack(item));
        }
        return stacks;
    }
}
