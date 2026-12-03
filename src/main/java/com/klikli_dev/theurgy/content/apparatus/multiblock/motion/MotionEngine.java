// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

/**
 * Implemented by apparatus parts that produce motion from fuel (steam engine, mercurial engine).
 * <p>
 * Each tick the {@link MotionPool} asks every engine how much it can provide, and then tells it how much to provide.
 * Engines consume fuel proportionally to what they provide, so idle engines do not consume anything.
 */
public interface MotionEngine {

    /**
     * Pure query, must not change any state.
     *
     * @return the motion units this engine can provide this tick, limited by its capacity and by the fuel available
     * to it in the network right now. Fuel already drawn by earlier engines in the same tick is taken into account.
     */
    double getAvailableMotion(MotionContext context);

    /**
     * Provides motion and consumes the fuel for it. Called for every engine every tick, with 0 for idle engines.
     *
     * @param units the motion to provide, at most the value {@link #getAvailableMotion(MotionContext)} returned
     */
    void provideMotion(MotionContext context, double units);
}
