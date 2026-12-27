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

    private MotionConstants() {
    }
}
