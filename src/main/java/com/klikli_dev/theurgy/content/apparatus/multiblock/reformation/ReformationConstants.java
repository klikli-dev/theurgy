// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.reformation;

import com.klikli_dev.theurgy.content.principle.SulfurAspect;

/**
 * Single source of truth for balance, timing and wheel constants of the reformation still multiblock apparatus.
 */
public final class ReformationConstants {

    private ReformationConstants() {
    }

    /** Processing time in ticks for one step around the sulfur wheel. */
    public static final int TICKS_PER_STEP = 100;

    /** Total mercury flux per wheel step (drawn per working tick over {@link #TICKS_PER_STEP}). */
    public static final int FLUX_PER_STEP = 200;

    /** Mercury flux consumed per working tick (drawn gradually over the processing time). */
    public static final int FLUX_PER_TICK = FLUX_PER_STEP / TICKS_PER_STEP;

    /** Input sulfur consumed per job. */
    public static final int INPUT_COUNT = 1;

    /** Output sulfur produced per job. */
    public static final int OUTPUT_COUNT = 1;

    /** Number of aspects around the wheel. */
    public static final int WHEEL_SIZE = SulfurAspect.values().length;

    /**
     * @return the number of steps along the shorter way around the wheel, or 0 if source and target are equal or null
     */
    public static int wheelSteps(SulfurAspect from, SulfurAspect to) {
        if (from == null || to == null || from == to) {
            return 0;
        }
        int difference = Math.abs(from.wheelIndex() - to.wheelIndex());
        return Math.min(difference, WHEEL_SIZE - difference);
    }

    public static int timeForSteps(int steps) {
        return Math.max(0, steps) * TICKS_PER_STEP;
    }

    public static int fluxForSteps(int steps) {
        return Math.max(0, steps) * FLUX_PER_STEP;
    }

    public static int fluxPerTickForSteps(int steps) {
        return steps > 0 ? FLUX_PER_TICK : 0;
    }
}
