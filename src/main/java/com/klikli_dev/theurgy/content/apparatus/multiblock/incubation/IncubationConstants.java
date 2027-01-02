// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.principle.IncubationSignature;

import java.util.Locale;

/**
 * Single source of truth for balance and geometry constants of the incubation multiblock apparatus.
 */
public final class IncubationConstants {

    private IncubationConstants() {
    }

    /** Base yield in whole percent when running with the minimal setup (no pelican, no mold). */
    public static final int BASE_YIELD_PERCENT = 50;

    /** Bonus yield in whole percent granted when at least one complete pelican pair is present. */
    public static final int PELICAN_YIELD_BONUS_PERCENT = 25;

    /** Bonus yield in whole percent granted by at least one coagulation mold while REFINED heat holds for the whole batch. */
    public static final int MOLD_YIELD_BONUS_PERCENT = 25;

    /** Hard cap on batch yield in whole percent. */
    public static final int MAX_YIELD_PERCENT = 100;

    /**
     * Fine yield unit: one eighth of a percent. This represents 87.5 % and 62.5 % exactly without randomness.
     */
    public static final int YIELD_UNITS_PER_PERCENT = 8;

    /** Yield units that make one whole result item (100 %). */
    public static final int YIELD_UNITS_PER_ITEM = 100 * YIELD_UNITS_PER_PERCENT;

    public static final int BASE_YIELD_UNITS = BASE_YIELD_PERCENT * YIELD_UNITS_PER_PERCENT;
    public static final int PELICAN_YIELD_BONUS_UNITS = PELICAN_YIELD_BONUS_PERCENT * YIELD_UNITS_PER_PERCENT;
    public static final int MOLD_YIELD_BONUS_UNITS = MOLD_YIELD_BONUS_PERCENT * YIELD_UNITS_PER_PERCENT;
    /** Half the mold bonus is granted when the batch saw a working tick below REFINED heat. */
    public static final int MOLD_CRUDE_YIELD_BONUS_UNITS = MOLD_YIELD_BONUS_UNITS / 2;
    /** Yield lost when a heat-tracked batch drops below REFINED heat once. */
    public static final int MOLD_HEAT_LOSS_UNITS = MOLD_YIELD_BONUS_UNITS - MOLD_CRUDE_YIELD_BONUS_UNITS;
    public static final int MAX_YIELD_UNITS = MAX_YIELD_PERCENT * YIELD_UNITS_PER_PERCENT;

    /** Share of recipe time spent in the conjunction (pelican) stage when pelicans are present. */
    public static final double CONJUNCTION_SHARE = 0.25;

    /** Share of recipe time spent in the coagulation (mold) stage when molds are present. */
    public static final double COAGULATION_SHARE = 0.25;

    /** Internal mercury flux capacity of each flux coil. */
    public static final int FLUX_COIL_CAPACITY = 2000;

    /** Mercury flux consumed per working tick by a flux coil supporting a sublimated tower. */
    public static final int FLUX_COIL_CONSUMPTION_PER_TICK = 2;

    /** Minimum and maximum number of sulfur regulators allowed in one incubation network. */
    public static final int MIN_REGULATORS = IncubationSignature.MIN_ASPECTS;
    public static final int MAX_REGULATORS = IncubationSignature.MAX_ASPECTS;

    /** Minimum and maximum sulfur regulator dial settings. */
    public static final int MIN_DIAL = IncubationSignature.MIN_PARTS;
    public static final int MAX_DIAL = IncubationSignature.MAX_PARTS;

    /** Maximum number of visual fill stages (salt_1..4, mercury_1..4, sulfur_1..4, embryo_1..4). */
    public static final int MAX_FILL_STAGE = 4;

    /**
     * Computes the deterministic yield in fine units for the given optional apparatus presence.
     *
     * @param refinedHeat whether REFINED heat is held for the whole batch; only affects the mold bonus
     */
    public static int computeYieldUnits(boolean hasPelican, boolean hasMold, boolean refinedHeat) {
        int yield = BASE_YIELD_UNITS;
        if (hasPelican) {
            yield += PELICAN_YIELD_BONUS_UNITS;
        }
        if (hasMold) {
            yield += refinedHeat ? MOLD_YIELD_BONUS_UNITS : MOLD_CRUDE_YIELD_BONUS_UNITS;
        }
        return Math.min(MAX_YIELD_UNITS, yield);
    }

    /** Formats fine yield units as a percentage without trailing zeros, e.g. {@code 87.5}. */
    public static String formatYieldPercent(int yieldUnits) {
        double percent = yieldUnits / (double) YIELD_UNITS_PER_PERCENT;
        if (Math.abs(percent - Math.rint(percent)) < 1e-9) {
            return Long.toString(Math.round(percent));
        }
        String formatted = String.format(Locale.ROOT, "%.3f", percent);
        int end = formatted.length();
        while (end > 0 && formatted.charAt(end - 1) == '0') {
            end--;
        }
        if (end > 0 && formatted.charAt(end - 1) == '.') {
            end--;
        }
        return formatted.substring(0, end);
    }
}
