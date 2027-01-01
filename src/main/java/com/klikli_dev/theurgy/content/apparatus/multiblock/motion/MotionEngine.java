// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

import org.jetbrains.annotations.Nullable;

/**
 * Implemented by apparatus parts that produce motion from fuel (steam engine, mercurial engine).
 * <p>
 * An engine that is switched on always runs and burns fuel, even without a consumer: {@link MotionFuel#use} gives the
 * burn rate for a load, which is {@link MotionConstants#ENGINE_IDLE_FRACTION} of the full rate at load zero. The
 * {@link MotionGroups} tick settles the load of every engine once per tick, and each engine draws its fuel exactly once
 * in that tick, either through {@link #provideMotion} (it runs, at the load of the motion it delivers) or
 * {@link #stopMotion} (it is switched off, or it has no fuel to cover its idle burn).
 */
public interface MotionEngine {

    /**
     * @return the most motion units per tick this engine can ever provide. Used to derive the load of the belts.
     */
    double getMotionCapacity();

    /**
     * @return true if this engine runs from stored work rather than a fuel pool (e.g. a Hand Crank). Stored-work
     * engines have no idle burn, drain only the motion they actually deliver, and are used after fuel engines in the
     * same group so they do not drain needlessly.
     */
    default boolean usesStoredWork() {
        return false;
    }

    /**
     * @return the fuel burned per tick at full load: steam in mB, or mercury flux
     */
    double getFullFuelRate();

    /**
     * @return true if a redstone signal switches the engine off. A switched-off engine burns nothing and provides nothing.
     */
    boolean isSwitchedOff();

    /**
     * @return the key of the fuel pool this engine draws from, so engines that share fuel share one budget per tick, or
     * null if the engine has no fuel source at all
     */
    @Nullable Object getFuelPool(MotionContext context);

    /**
     * Pure query, must not change any state.
     *
     * @return the fuel the engine can draw from its pool right now, before any engine of this tick has drawn from it
     */
    double getAvailableFuel(MotionContext context);

    /**
     * Pure query, must not change any state.
     *
     * @return the motion units this engine can provide this tick with the fuel of its pool, limited by its capacity. Zero if
     * it is switched off or cannot cover its idle burn.
     */
    default double getAvailableMotion(MotionContext context) {
        if (this.isSwitchedOff() || this.getFuelPool(context) == null) {
            return 0;
        }
        double load = MotionFuel.maxLoad(this.getAvailableFuel(context), this.getFullFuelRate());
        return load < 0 ? 0 : this.getMotionCapacity() * load;
    }

    /**
     * Provides motion at the given units and burns the fuel for it. Called once per tick for every switched-on engine that
     * has the fuel to cover its idle burn.
     *
     * @param units the motion to provide, from 0 to the capacity
     */
    void provideMotion(MotionContext context, double units);

    /**
     * Ends the tick without motion: the engine is switched off or has no fuel. Load and activity go to zero, nothing is
     * burned.
     */
    void stopMotion();

    /**
     * Sets the synced animation speed of the engine as a fraction in [0, 1], independent of its load: an idling running
     * engine turns at full speed (1), an overloaded engine at its group ratio, and a stopped engine at 0.
     */
    default void setSpeed(double fraction) {
    }
}
