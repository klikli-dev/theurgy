// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.logistics;

import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import net.minecraft.core.BlockPos;

import java.util.List;

/**
 * A logistics leaf node that participates in the mercury flux network.
 * <p>
 * Both logistics flux connectors and cabled mercury flux emitters implement this contract, so the connector
 * forwarding pass does not need to know the concrete leaf node type. A node exposes zero or more flux sinks together
 * with the logistics node position that reaches them through the wire graph.
 */
public interface MercuryFluxNetworkNode {

    /**
     * @return true if this node currently accepts flux from the logistics network. This is cheap and read-only.
     */
    boolean isActiveForNetworkFlux();

    /**
     * Returns the sinks this node makes available to other nodes in the same colour network.
     * Must not load chunks.
     */
    List<FluxSink> networkFluxSinks();

    /**
     * @param nodePos   position of the logistics node (connector or emitter) that exposes the sink
     * @param targetPos position of the block that receives the flux; for an emitter this is the emitter itself
     * @param handler   the flux handler to insert into
     */
    record FluxSink(BlockPos nodePos, BlockPos targetPos, MercuryFluxHandler handler) {
    }
}
