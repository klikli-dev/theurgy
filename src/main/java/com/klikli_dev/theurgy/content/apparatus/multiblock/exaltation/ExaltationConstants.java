// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation;

/**
 * Single source of truth for balance and timing constants of the Exaltation multiblock apparatus.
 */
public final class ExaltationConstants {

    private ExaltationConstants() {
    }

    /** Input mercury consumed per refining batch (crude -> refined). */
    public static final int REFINE_INPUT_COUNT = 4;

    /** Refined mercury produced per refining batch. */
    public static final int REFINE_OUTPUT_COUNT = 1;

    /** Base processing time in ticks for refining crude mercury into refined mercury. */
    public static final int REFINE_TIME_TICKS = 200;

    /** Input mercury consumed per sublimation batch (refined -> sublimated). */
    public static final int SUBLIMATE_INPUT_COUNT = 4;

    /** Sublimated mercury produced per sublimation batch. */
    public static final int SUBLIMATE_OUTPUT_COUNT = 1;

    /** Base processing time in ticks for sublimating refined mercury into sublimated mercury. */
    public static final int SUBLIMATE_TIME_TICKS = 400;
}
