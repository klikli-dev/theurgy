// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion.relay;

/**
 * Common flow access of the block entities of relay blocks (gearbox, axle). The flow is not saved: a reloaded relay
 * starts at zero and the next motion tick sets the flow of its relay again. It is synced to clients only when it changes.
 */
public interface MotionRelayBlockEntity {

    /**
     * @return the flow through the relay in percent, as last synced
     */
    int getLoad();

    /**
     * Sets the transient flow through the relay, as a fraction in [0, 1].
     */
    void setFlow(double fraction);

    /**
     * Applies a server-synced flow percentage directly on the client.
     */
    void setClientLoad(int load);
}
