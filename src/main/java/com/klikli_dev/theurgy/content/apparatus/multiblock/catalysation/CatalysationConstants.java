// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation;

import com.klikli_dev.theurgy.content.recipe.CatalysationRecipe;

/**
 * Single source of truth for balance constants of the Mercury Catalyst (catalysation) multiblock.
 */
public final class CatalysationConstants {

    private CatalysationConstants() {
    }

    /**
     * The multiblock coil converts twice as fast as the legacy single-block catalyst for the same total flux.
     */
    public static final int BASE_RATE_MULTIPLIER = 2;

    /**
     * Fallback base conversion time in ticks for diagnostics and grinder timing when no recipe matches.
     * Derived from the default shard recipe (800 flux at the legacy 20 flux/tick).
     */
    public static final int DEFAULT_RECIPE_TICKS = 40;

    /**
     * Ground input (from a powered grinder) yields 25% more mercury flux in total.
     */
    public static final int GROUND_YIELD_BONUS_PERCENT = 25;

    /**
     * Ground input also converts faster: its base flux per tick is multiplied by this factor before the grinder stage
     * speed (StageSpeed) is applied.
     */
    public static final double GROUND_RATE_MULTIPLIER = 1.5;

    /**
     * @return the base flux per tick of one coil for the recipe, derived from the recipe's own per-tick value
     */
    public static int baseFluxPerTick(CatalysationRecipe recipe) {
        int recipeRate = recipe.mercuryFluxPerTick();
        if (recipeRate <= 0) {
            recipeRate = CatalysationRecipe.DEFAULT_MERCURY_FLUX_PER_TICK;
        }
        return Math.max(1, recipeRate * BASE_RATE_MULTIPLIER);
    }

    /**
     * @return the total flux a ground item yields, including the ground yield bonus
     */
    public static int groundTotalFlux(int baseTotalFlux) {
        if (baseTotalFlux <= 0) {
            return 0;
        }
        long boosted = ((long) baseTotalFlux * (100 + GROUND_YIELD_BONUS_PERCENT) + 99L) / 100L;
        return (int) Math.min(Integer.MAX_VALUE, boosted);
    }
}
