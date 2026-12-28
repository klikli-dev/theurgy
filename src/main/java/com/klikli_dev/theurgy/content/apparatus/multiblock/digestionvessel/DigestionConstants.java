// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel;

import com.klikli_dev.theurgy.content.principle.SaltDomain;

/**
 * Single source of truth for balance, timing, ratio, and water-bath constants of the digestion multiblock apparatus.
 */
public final class DigestionConstants {

    private DigestionConstants() {
    }

    /** Base processing time in ticks for lateral conversions within the same tier (2:1). */
    public static final int LATERAL_TIME_TICKS = 200;

    /** Base processing time in ticks for stepping down one tier (1:3). */
    public static final int DOWN_TIME_TICKS = 200;

    /** Base processing time in ticks for stepping up one tier (4:1). */
    public static final int UP_TIME_TICKS = 400;

    /** Conversion ratio counts. */
    public static final int LATERAL_INPUT_COUNT = 2;
    public static final int LATERAL_OUTPUT_COUNT = 1;
    public static final int DOWN_INPUT_COUNT = 1;
    public static final int DOWN_OUTPUT_COUNT = 3;
    public static final int UP_INPUT_COUNT = 4;
    public static final int UP_OUTPUT_COUNT = 1;

    /** Share of recipe time spent in the heated water-bath digestion stage when a crystallizer stage is active. */
    public static final double DIGESTION_SHARE = 0.50;

    /** Share of recipe time spent in the pelican circulation stage. */
    public static final double CIRCULATION_SHARE = 0.25;

    /** Share of recipe time spent in the crystallizer stage (when required or present). */
    public static final double CRYSTALLIZATION_SHARE = 0.25;

    /** Gentle water-bath water consumption in mB per active digestion tick (0.25 mB/t = 50 mB per 200t, 100 mB per 400t). */
    public static final double WATER_BATH_WATER_PER_TICK = 0.25;

    /** Any conversion involving a tier 3 or 4 salt requires at least one Crystallizer in the network. */
    public static final int CRYSTALLIZER_MIN_TIER = 3;

    /**
     * @return true if converting from {@code from} to {@code to} is a valid single-hop conversion
     * (either lateral within the same tier, or exactly one tier up/down).
     */
    public static boolean isOneHop(SaltDomain from, SaltDomain to) {
        if (from == null || to == null || from == to) {
            return false;
        }
        return Math.abs(from.tier() - to.tier()) <= 1;
    }

    /**
     * @return true if a conversion between {@code from} and {@code to} involves a tier 3 or 4 salt
     * and therefore requires a Crystallizer.
     */
    public static boolean requiresCrystallizer(SaltDomain from, SaltDomain to) {
        return (from != null && from.tier() >= CRYSTALLIZER_MIN_TIER)
                || (to != null && to.tier() >= CRYSTALLIZER_MIN_TIER);
    }

    /**
     * @return the base ticks for a single-hop conversion between {@code from} and {@code to}.
     */
    public static int baseTimeFor(SaltDomain from, SaltDomain to) {
        return to.tier() > from.tier() ? UP_TIME_TICKS
                : to.tier() < from.tier() ? DOWN_TIME_TICKS
                : LATERAL_TIME_TICKS;
    }

    /**
     * @return the required input count for a single-hop conversion.
     */
    public static int inputCountFor(SaltDomain from, SaltDomain to) {
        return to.tier() > from.tier() ? UP_INPUT_COUNT
                : to.tier() < from.tier() ? DOWN_INPUT_COUNT
                : LATERAL_INPUT_COUNT;
    }

    /**
     * @return the output count produced by a single-hop conversion.
     */
    public static int outputCountFor(SaltDomain from, SaltDomain to) {
        return to.tier() > from.tier() ? UP_OUTPUT_COUNT
                : to.tier() < from.tier() ? DOWN_OUTPUT_COUNT
                : LATERAL_OUTPUT_COUNT;
    }
}
