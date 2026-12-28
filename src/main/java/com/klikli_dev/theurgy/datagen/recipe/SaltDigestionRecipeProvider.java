// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.recipe;

import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel.DigestionConstants;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

/**
 * Generates all 16 directed single-hop {@code salt_digestion} recipes for the multiblock Digestion Vessel:
 * <ul>
 *     <li>Lateral within tier: 2:1 ({@link DigestionConstants#LATERAL_TIME_TICKS} ticks)</li>
 *     <li>Down one tier: 1:3 ({@link DigestionConstants#DOWN_TIME_TICKS} ticks)</li>
 *     <li>Up one tier: 4:1 ({@link DigestionConstants#UP_TIME_TICKS} ticks)</li>
 * </ul>
 */
public class SaltDigestionRecipeProvider extends JsonRecipeProvider {

    public SaltDigestionRecipeProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider, Theurgy.MODID, "salt_digestion");
    }

    @Override
    public String getName() {
        return "Theurgy Salt Digestion Recipes";
    }

    @Override
    public void buildRecipes(BiConsumer<Identifier, JsonObject> recipeConsumer) {
        int count = 0;
        for (SaltDomain from : SaltDomain.values()) {
            for (SaltDomain to : SaltDomain.values()) {
                if (!DigestionConstants.isOneHop(from, to)) {
                    continue;
                }
                int inCount = DigestionConstants.inputCountFor(from, to);
                int outCount = DigestionConstants.outputCountFor(from, to);
                int time = DigestionConstants.baseTimeFor(from, to);
                Item inItem = PrincipleLookup.itemFor(from);
                Item outItem = PrincipleLookup.itemFor(to);
                Identifier id = this.modLoc(to.getSerializedName() + "_salt_from_" + from.getSerializedName() + "_salt");
                recipeConsumer.accept(id, new Builder(outItem, outCount, time)
                        .sizedIngredient(inItem, inCount)
                        .build());
                count++;
            }
        }
        if (count != 16) {
            throw new IllegalStateException("Expected 16 directed salt digestion recipes, generated " + count);
        }
    }

    protected class Builder extends RecipeBuilder<Builder> {
        protected Builder(Item result, int count, int time) {
            super(RecipeTypeRegistry.SALT_DIGESTION);
            this.result(new ItemStackTemplate(result, count));
            this.time(time);
        }
    }
}
