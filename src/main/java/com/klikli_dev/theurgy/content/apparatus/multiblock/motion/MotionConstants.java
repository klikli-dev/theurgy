// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

/**
 * Tuning constants of the motion system. All values are per server tick unless noted otherwise.
 * <p>
 * Motion is pooled per apparatus network. Engines produce motion units, consumers need motion units. A consumer runs at
 * the ratio {@code min(1, supply / demand)} of its speed, so an under-supplied network slows all consumers proportionally.
 */
public final class MotionConstants {

    /**
     * Share of the full fuel rate an engine burns while it is switched on and idle, at load zero. The rest of the fuel rate
     * scales with the load, see {@link MotionFuel#use}.
     */
    public static final double ENGINE_IDLE_FRACTION = 0.1;

    /**
     * Motion units a steam engine provides at full load.
     */
    public static final double STEAM_ENGINE_CAPACITY = 8.0;
    /**
     * Steam (mB) a steam engine burns per tick at full load. Idle engines burn {@link #ENGINE_IDLE_FRACTION} of this.
     */
    public static final double STEAM_ENGINE_STEAM_PER_TICK = 20.0;

    /**
     * Motion units a mercurial engine provides at full load.
     */
    public static final double MERCURIAL_ENGINE_CAPACITY = 8.0;

    /**
     * Motion units a Hand Crank provides at full load, same peak as the steam engine.
     */
    public static final double HAND_CRANK_CAPACITY = 8.0;

    /**
     * Stored work of a fully wound Hand Crank, in motion unit-ticks. A full wind (about 3 seconds of cranking) gives
     * 60 seconds for one Grinder (4 units): 60 s * 20 ticks/s * 4 units = 4800 unit-ticks = 240 unit-seconds.
     */
    public static final double HAND_CRANK_MAX_WORK = 4800.0;
    /**
     * Mercury flux a mercurial engine burns per tick at full load. Idle engines burn {@link #ENGINE_IDLE_FRACTION} of this.
     */
    public static final double MERCURIAL_ENGINE_FLUX_PER_TICK = 2.0;
    /**
     * Capacity of the mercury flux buffer of a mercurial engine.
     */
    public static final int MERCURIAL_ENGINE_FLUX_CAPACITY = 4000;

    /**
     * Capacity of each fluid slot of a boiler (steam and water).
     */
    public static final int BOILER_CAPACITY = 4000;
    /**
     * Steam (mB) a boiler produces per tick while heated, if its steam buffer has room for it.
     */
    public static final int BOILER_STEAM_PER_TICK = 50;
    /**
     * Water (mB) a boiler consumes per tick while heated: {@link #BOILER_STEAM_PER_TICK} steam for this much water.
     */
    public static final int BOILER_WATER_PER_TICK = 5;

    /**
     * Client side: degrees the flywheel turns per tick at full load.
     */
    public static final float ENGINE_ANIMATION_DEGREES_PER_TICK = 18.0F;

    /**
     * Load is synced to clients in steps of this many percent, to avoid a block update every tick.
     */
    public static final int LOAD_SYNC_STEP_PERCENT = 10;

    /**
     * Visual hold-over (in server ticks) for a pulley branch after its consumer stops drawing power. Smooths short
     * bursts (hopper transfers, pump strokes, stage handoffs) without adding demand or fuel burn.
     */
    public static final int BRANCH_HOLD_TICKS = 30;

    /**
     * Quantizes a flow or speed fraction in {@code [0, 1]} to a {@code 0..100} percentage stepped by
     * {@link #LOAD_SYNC_STEP_PERCENT}. Positive fractions that would round to zero are lifted to one step so slow motion
     * stays visible.
     */
    public static int quantizeLoad(double fraction) {
        int step = LOAD_SYNC_STEP_PERCENT;
        int percent = (int) Math.round(fraction * 100 / step) * step;
        if (fraction > 0 && percent == 0) {
            percent = step;
        }
        return Math.max(0, Math.min(100, percent));
    }

    private MotionConstants() {
    }
}
