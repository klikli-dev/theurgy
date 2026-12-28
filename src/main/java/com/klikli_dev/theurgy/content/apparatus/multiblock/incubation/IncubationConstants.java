// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.principle.IncubationSignature;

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

    /** Bonus yield in whole percent granted when at least one coagulation mold is present. */
    public static final int MOLD_YIELD_BONUS_PERCENT = 25;

    /** Hard cap on batch yield in whole percent. */
    public static final int MAX_YIELD_PERCENT = 100;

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

    /** Computes the deterministic yield percent for the given optional apparatus presence. */
    public static int computeYieldPercent(boolean hasPelican, boolean hasMold) {
        int yield = BASE_YIELD_PERCENT;
        if (hasPelican) {
            yield += PELICAN_YIELD_BONUS_PERCENT;
        }
        if (hasMold) {
            yield += MOLD_YIELD_BONUS_PERCENT;
        }
        return Math.min(MAX_YIELD_PERCENT, yield);
    }
}
