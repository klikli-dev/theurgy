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
     * Motion units a steam engine provides at full load.
     */
    public static final double STEAM_ENGINE_CAPACITY = 8.0;
    /**
     * Steam (mB) a steam engine consumes per tick at full load. Scales linearly with the motion it provides.
     */
    public static final double STEAM_ENGINE_STEAM_PER_TICK = 20.0;
    public static final double STEAM_PER_MOTION_UNIT = STEAM_ENGINE_STEAM_PER_TICK / STEAM_ENGINE_CAPACITY;

    /**
     * Motion units a mercurial engine provides at full load.
     */
    public static final double MERCURIAL_ENGINE_CAPACITY = 8.0;
    /**
     * Mercury flux a mercurial engine consumes per tick at full load. Scales linearly with the motion it provides.
     */
    public static final double MERCURIAL_ENGINE_FLUX_PER_TICK = 2.0;
    public static final double FLUX_PER_MOTION_UNIT = MERCURIAL_ENGINE_FLUX_PER_TICK / MERCURIAL_ENGINE_CAPACITY;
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
