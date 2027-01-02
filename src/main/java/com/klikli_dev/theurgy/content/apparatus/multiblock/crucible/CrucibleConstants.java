// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crucible;

/**
 * Yield model of the Crucible, in whole percent.
 * <p>
 * Recipe JSON keeps meaningful reference numbers: {@code yield_percent} is the unground ore yield and
 * {@code ground_yield_percent} the ground yield while heating with a plain Heater (CRUDE tier), i.e. 150% and 200% for
 * raw ore. The difference between the two is the Grinder bonus (+50% for ore). Every other heat level applies an offset
 * to that CRUDE reference, kept here in one place. Aids add {@link #AID_YIELD_BONUS_PERCENT} each on ground ore only,
 * and the total is capped at {@link #MAX_YIELD_PERCENT}.
 */
public final class CrucibleConstants {

    private CrucibleConstants() {
    }

    /** Hard cap on any Crucible yield in whole percent. */
    public static final int MAX_YIELD_PERCENT = 250;

    /** Heat offset relative to the CRUDE heater reference yield. */
    public static final int HEAT_OFFSET_FIRE_PERCENT = -25;
    /** Heat offset relative to the CRUDE heater reference yield. */
    public static final int HEAT_OFFSET_LAVA_PERCENT = -10;
    /** Heat offset relative to the CRUDE heater reference yield. */
    public static final int HEAT_OFFSET_CRUDE_PERCENT = 0;
    /** Heat offset relative to the CRUDE heater reference yield. */
    public static final int HEAT_OFFSET_REFINED_PERCENT = 25;
    /** Heat offset relative to the CRUDE heater reference yield. */
    public static final int HEAT_OFFSET_SUBLIMATED_PERCENT = 50;

    /** Yield bonus of one effective smelting aid, on ground ore only. */
    public static final int AID_YIELD_BONUS_PERCENT = 25;

    public static int clampYieldPercent(int yieldPercent) {
        return Math.min(MAX_YIELD_PERCENT, yieldPercent);
    }
}
