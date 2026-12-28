// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter;

import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;

/**
 * Single source of truth for balance, timing, fluid, and visual constants of the fermentation multiblock apparatus.
 */
public final class FermentationConstants {

    private FermentationConstants() {
    }

    /** Base total processing time in ticks for a standard fermentation job (grinding + fermenting). */
    public static final int BASE_TIME_TICKS = 400;

    /** Default water consumed in mB per fermentation job. */
    public static final int DEFAULT_WATER_AMOUNT = 250;

    /** Share of recipe time spent grinding before entering the fermenter. */
    public static final double GRIND_SHARE = GrinderBlockEntity.GRIND_SHARE;

    /** Share of recipe time spent fermenting in water inside the fermenter. */
    public static final double FERMENTATION_SHARE = 1.0 - GRIND_SHARE;

    /** Fermentative Sulfur yielded by macerating one Fermented Matter. */
    public static final int FERMENTED_MATTER_SULFUR_YIELD = 2;

    /** Crude Mercury yielded by distilling one Fermented Matter. */
    public static final int FERMENTED_MATTER_MERCURY_YIELD = 1;

    /** Default RGB tint for the fermenting liquid bone (earthy olive-green broth). */
    public static final int LIQUID_COLOR = 0x5C7E32;

    /**
     * @return fermentation stage ticks for a recipe with the given total time.
     */
    public static int fermentationTicks(int totalTime) {
        return Math.max(1, (int) Math.round(totalTime * FERMENTATION_SHARE));
    }

    /**
     * @return grinding stage ticks for a recipe with the given total time.
     */
    public static int grindingTicks(int totalTime) {
        return Math.max(1, (int) Math.round(totalTime * GRIND_SHARE));
    }
}
