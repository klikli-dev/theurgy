// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.logistics;

import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlock;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.Wire;
import com.klikli_dev.theurgy.logistics.Wires;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;

/**
 * On-demand network statistics for connection node HUD/Jade data: number of wires and connectors in the network.
 */
public final class LogisticsNetworkStats {

    public static final LogisticsNetworkStats EMPTY = new LogisticsNetworkStats(0, 0);

    private final int wires;
    private final int connectors;

    private LogisticsNetworkStats(int wires, int connectors) {
        this.wires = wires;
        this.connectors = connectors;
    }

    public int wires() {
        return this.wires;
    }

    public int connectors() {
        return this.connectors;
    }

    public static LogisticsNetworkStats forNode(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return EMPTY;
        }
        var network = Logistics.get().getNetwork(GlobalPos.of(serverLevel.dimension(), pos));
        if (network == null) {
            return EMPTY;
        }
        var nodes = network.nodes();
        Set<Wire> uniqueWires = new HashSet<>();
        Set<Wire> visited = new HashSet<>();
        int connectorCount = 0;

        for (GlobalPos node : nodes) {
            var nodeLevel = serverLevel.getServer().getLevel(node.dimension());
            if (nodeLevel == null || !nodeLevel.isLoaded(node.pos())) {
                continue;
            }
            var state = nodeLevel.getBlockState(node.pos());
            if (state.getBlock() instanceof LogisticsItemConnectorBlock
                    || state.getBlock() instanceof LogisticsFluidConnectorBlock) {
                connectorCount++;
            }
            for (Wire wire : Wires.get(nodeLevel).getWires(node.pos())) {
                if (!visited.add(wire)) {
                    continue;
                }
                BlockPos other = wire.from().equals(node.pos()) ? wire.to() : wire.from();
                if (nodes.contains(GlobalPos.of(node.dimension(), other))) {
                    uniqueWires.add(wire);
                }
            }
        }
        return new LogisticsNetworkStats(uniqueWires.size(), connectorCount);
    }
}
