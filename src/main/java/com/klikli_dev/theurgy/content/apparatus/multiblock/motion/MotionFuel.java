// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

/**
 * The fuel rule shared by the steam and the mercurial engine: an engine burns {@code fullRate * (IDLE + (1 - IDLE) * load)}
 * per tick, so it burns {@link MotionConstants#ENGINE_IDLE_FRACTION} of its full rate at load zero, and the full rate at load
 * one.
 */
public final class MotionFuel {

    private static final double IDLE = MotionConstants.ENGINE_IDLE_FRACTION;

    private MotionFuel() {
    }

    /**
     * @return the fuel burned per tick at the load, in the unit of the full rate
     */
    public static double use(double fullRate, double load) {
        return fullRate * (IDLE + (1 - IDLE) * clamp(load));
    }

    /**
     * @return the highest load the fuel covers in one tick, in [0, 1], or -1 if the fuel does not cover the idle burn
     */
    public static double maxLoad(double fuel, double fullRate) {
        if (fullRate <= 0 || fuel + 1e-9 < fullRate * IDLE) {
            return -1;
        }
        return clamp((fuel / fullRate - IDLE) / (1 - IDLE));
    }

    /**
     * @return the load of a motion delivery, in [0, 1]
     */
    public static double load(double units, double capacity) {
        return capacity <= 0 ? 0 : clamp(units / capacity);
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }
}
