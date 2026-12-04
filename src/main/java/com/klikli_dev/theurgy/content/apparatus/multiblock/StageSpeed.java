// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

/**
 * Speed of a processing stage that is sped up by duplicating its apparatus.
 * <p>
 * Each additional apparatus adds less than the previous one: with a decay of {@link #DECAY} the speed factor for
 * {@code n} apparatus is {@code 1 + 0.6 + 0.36 + ...}, i.e. 1, 1.6, 1.96, ... for n = 1, 2, 3, ...
 */
public final class StageSpeed {

    /**
     * Each additional apparatus of a stage contributes this fraction of the previous one.
     */
    public static final double DECAY = 0.6;

    /**
     * Ticks reported for a stage without any apparatus. Such a stage never finishes.
     */
    public static final int NEVER = Integer.MAX_VALUE;

    private StageSpeed() {
    }

    /**
     * @param count number of apparatus of the stage
     * @return the speed factor: the sum of {@code DECAY^i} for {@code i} in {@code [0, count)}. Zero for no apparatus.
     */
    public static double speedFactor(int count) {
        double factor = 0;
        double term = 1;
        for (int i = 0; i < count; i++) {
            factor += term;
            term *= DECAY;
        }
        return factor;
    }

    /**
     * Speed factor for a fractional count, linearly interpolated between the whole counts. Used for partial powers,
     * e.g. a bellows that runs at half its power adds half of the next apparatus.
     *
     * @param count number of apparatus, may be fractional, not negative
     * @return the speed factor, equal to {@link #speedFactor(int)} for whole counts
     */
    public static double speedFactor(double count) {
        int whole = (int) Math.floor(count);
        double fraction = count - whole;
        return speedFactor(whole) + fraction * Math.pow(DECAY, whole);
    }

    /**
     * @param baseTicks the ticks one item needs at speed 1
     * @param count     number of apparatus of the stage
     * @return the ticks one item needs in this stage, rounded up. {@link #NEVER} for zero apparatus.
     */
    public static int effectiveTicks(int baseTicks, int count) {
        double factor = speedFactor(count);
        if (factor <= 0) {
            return NEVER;
        }
        return (int) Math.ceil(baseTicks / factor);
    }
}
