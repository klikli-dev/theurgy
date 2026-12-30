// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter;

import com.klikli_dev.theurgy.content.behaviour.logistics.InserterNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.MercuryFluxNetworkNode;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The logistics leaf node of a cabled mercury flux transmitter. It has no attached capability target exposed to
 * the wire network; instead it is a flux sink: connectors of the same colour forward flux into the transmitter's internal
 * buffer, and the transmitter beams that flux to its own target. Relays are beam-only and have no leaf node.
 */
public class MercuryFluxTransmitterLeafNodeBehaviour extends InserterNodeBehaviour<MercuryFluxHandler, @Nullable Direction>
        implements MercuryFluxNetworkNode {

    private final MercuryFluxTransmitterBlockEntity emitter;
    private final MercuryFluxHandler wireSink = new WireSinkHandler();

    public MercuryFluxTransmitterLeafNodeBehaviour(MercuryFluxTransmitterBlockEntity emitter) {
        super(emitter, CapabilityRegistry.MERCURY_FLUX_HANDLER);
        this.emitter = emitter;
    }

    @Override
    public @Nullable Direction getTargetContext(BlockPos targetPos) {
        return null;
    }

    @Override
    public void onLoad() {
        if (!this.enabled()) {
            return;
        }
        super.onLoad();
    }

    @Override
    public boolean isActiveForNetworkFlux() {
        return this.enabled() && this.emitter.isWireSideActive();
    }

    @Override
    public List<FluxSink> networkFluxSinks() {
        if (!this.isActiveForNetworkFlux()) {
            return List.of();
        }
        BlockPos pos = this.emitter.getBlockPos();
        return List.of(new FluxSink(pos, pos, this.wireSink));
    }

    /**
     * Flux sink exposed to connectors on the wire network. It inserts into the transmitter buffer and refuses
     * extraction, so the wire network can only feed it, never drain it. It refuses inserts while it is disabled.
     */
    private class WireSinkHandler implements MercuryFluxHandler {
        @Override
        public long getAmountAsLong() {
            return MercuryFluxTransmitterLeafNodeBehaviour.this.emitter.mercuryFluxHandler.getAmountAsLong();
        }

        @Override
        public long getCapacityAsLong() {
            return MercuryFluxTransmitterLeafNodeBehaviour.this.emitter.mercuryFluxHandler.getCapacityAsLong();
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            if (!MercuryFluxTransmitterLeafNodeBehaviour.this.emitter.isWireSideActive()) {
                return 0;
            }
            return MercuryFluxTransmitterLeafNodeBehaviour.this.emitter.mercuryFluxHandler.insert(amount, transaction);
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            return 0;
        }
    }
}
