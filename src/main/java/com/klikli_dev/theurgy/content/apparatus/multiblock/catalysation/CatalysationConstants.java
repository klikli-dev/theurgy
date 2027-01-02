// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation;

import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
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
     * Derived from the default crude mercury recipe (800 flux at the legacy 20 flux/tick).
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
     * Hysteresis for generation while the battery banks are full: resume once the free space reaches this percentage
     * of the aggregate bank capacity. This prevents brief battery push passes and consumers from toggling generation
     * on and off every few ticks. Capped so very large banks do not wait absurdly long, and floored at several push
     * passes so even a small bank needs a meaningful drain before resuming.
     * <p>
     * For a single battery (capacity 500,000) this yields 25,000 free flux: a 40/t drain pauses ~31 s and runs ~62 s
     * at 60/t generation; a 400/t drain pauses ~3.1 s and runs ~3.7 s at 60/t generation. A 256-battery bank
     * (capacity 128,000,000) is capped at 100,000 free flux.
     */
    public static final int RESUME_FREE_PERCENT = 5;
    public static final long MAX_RESUME_FREE_FLUX = 100_000L;
    public static final long MIN_RESUME_FREE_FLUX = 4L * MercuryFluxBatteryBlockEntity.PUSH_RATE_PER_FACE_PER_PASS;

    /**
     * @return the free flux that must be available before full-bank pausing resumes, for the given aggregate capacity
     */
    public static long resumeFreeFlux(long capacity) {
        if (capacity <= 0L) {
            return 0L;
        }
        long percentFree = capacity / 100L * RESUME_FREE_PERCENT
                + capacity % 100L * RESUME_FREE_PERCENT / 100L;
        return Math.clamp(percentFree, MIN_RESUME_FREE_FLUX, MAX_RESUME_FREE_FLUX);
    }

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
