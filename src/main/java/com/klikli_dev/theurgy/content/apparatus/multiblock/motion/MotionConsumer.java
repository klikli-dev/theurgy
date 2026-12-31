// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

/**
 * Implemented by apparatus parts that consume motion (e.g. bellows, grinders, pumps). Any part of a network implementing
 * this interface is picked up by the {@link MotionPool} of the network, regardless of its role.
 */
public interface MotionConsumer {

    /**
     * Called once per tick, before the pool distributes motion. Must not change any state.
     *
     * @param context the fluid storage and parts of the network
     * @return the motion units per tick this consumer needs at full speed right now. Zero if it is idle.
     */
    double getMotionDemand(MotionContext context);

    /**
     * Called once per tick by the pool with the share of the demand that the network can supply.
     *
     * @param ratio the speed ratio in [0, 1]. One if the network covers all demand.
     */
    void setMotionRatio(double ratio);

    /**
     * @return the speed ratio last given by the motion group, in [0, 1]. Zero if the part is not in a group with an engine.
     */
    double getMotionRatio();

    /**
     * Visual-only hint: when true, the pulley branch feeding this consumer stays visually running while a running
     * engine is connected, even during non-motion stages of the consumer's multiblock. Never adds demand or fuel burn.
     */
    default boolean keepsBranchRunning(MotionContext context) {
        return false;
    }
}
