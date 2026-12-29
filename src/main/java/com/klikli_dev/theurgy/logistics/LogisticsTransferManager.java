// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.BlockPos;

import java.util.Collection;
import java.util.Collections;
import java.util.Set;

/**
 * Client-side view of the currently active logistics transfer flows. The server keeps flows alive with a grace
 * period and only sends adds/removes when the active flow set actually changes. The manager also keeps a cheap
 * per-connector reference count so renderers, HUDs and wire pulses can ask whether a connector is transferring
 * without scanning the flow set.
 */
public final class LogisticsTransferManager {

    private static final LogisticsTransferManager INSTANCE = new LogisticsTransferManager();

    private final Set<LogisticsTransferFlow> flows = new ObjectOpenHashSet<>();
    private final Object2IntOpenHashMap<BlockPos> activeCounts = new Object2IntOpenHashMap<>();

    private LogisticsTransferManager() {
        this.activeCounts.defaultReturnValue(0);
    }

    public static LogisticsTransferManager get() {
        return INSTANCE;
    }

    public void apply(Collection<LogisticsTransferFlow> added, Collection<LogisticsTransferFlow> removed) {
        for (LogisticsTransferFlow flow : removed) {
            if (this.flows.remove(flow)) {
                this.decrement(flow.source());
                this.decrement(flow.destination());
            }
        }
        for (LogisticsTransferFlow flow : added) {
            if (this.flows.add(flow)) {
                this.increment(flow.source());
                this.increment(flow.destination());
            }
        }
    }

    private void increment(BlockPos pos) {
        this.activeCounts.addTo(pos, 1);
    }

    private void decrement(BlockPos pos) {
        int count = this.activeCounts.getInt(pos);
        if (count <= 1) {
            this.activeCounts.removeInt(pos);
        } else {
            this.activeCounts.put(pos, count - 1);
        }
    }

    public boolean isTransferring(BlockPos connectorPos) {
        return this.activeCounts.getInt(connectorPos) > 0;
    }

    /**
     * All active flows, for HUD status and future wire pulse rendering. The source and destination are connector
     * block positions.
     */
    public Set<LogisticsTransferFlow> activeFlows() {
        return Collections.unmodifiableSet(this.flows);
    }

    public void clear() {
        this.flows.clear();
        this.activeCounts.clear();
    }
}
