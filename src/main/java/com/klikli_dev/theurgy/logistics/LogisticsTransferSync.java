// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlock;
import com.klikli_dev.theurgy.network.Networking;
import com.klikli_dev.theurgy.network.messages.MessageSyncLogisticsTransfers;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Server-side tracker for "recently transferring" item and fluid connectors and their flows. Extractors report a
 * successful transfer here; the flow is held for a grace period longer than the one-second extraction interval so a
 * steady flow never flickers. Only transitions of the active flow set are sent to clients, and connector blockstates
 * are only updated when the active state flips. The same flow data (source connector, destination connector,
 * resource type) is what future HUD status and wire pulse rendering need.
 */
public final class LogisticsTransferSync {

    private static final LogisticsTransferSync INSTANCE = new LogisticsTransferSync();
    /**
     * Held slightly longer than the 20 tick extraction interval, so consecutive transfers of a steady flow overlap
     * and the client never sees a gap.
     */
    public static final int GRACE_TICKS = 25;

    private final Map<FlowKey, ActiveFlow> activeFlows = new HashMap<>();
    private final Map<ResourceKey<Level>, Object2IntOpenHashMap<BlockPos>> activeConnectors = new HashMap<>();
    private final Map<ResourceKey<Level>, Set<LogisticsTransferFlow>> pendingAdded = new HashMap<>();
    private final Map<ResourceKey<Level>, Set<LogisticsTransferFlow>> pendingRemoved = new HashMap<>();

    private LogisticsTransferSync() {
    }

    public static LogisticsTransferSync get() {
        return INSTANCE;
    }

    /**
     * Reports a successful transfer from an extractor connector to the inserter connector it delivered to.
     */
    public void reportTransfer(Level level, BlockPos source, BlockPos destination, LogisticsResourceType resource) {
        if (!(level instanceof ServerLevel serverLevel) || source.equals(destination)) {
            return;
        }
        LogisticsTransferFlow flow = new LogisticsTransferFlow(source, destination, resource);
        ResourceKey<Level> dimension = serverLevel.dimension();
        FlowKey key = new FlowKey(dimension, flow);
        long now = serverLevel.getGameTime();
        ActiveFlow existing = this.activeFlows.get(key);
        if (existing == null) {
            this.activeFlows.put(key, new ActiveFlow(now + GRACE_TICKS));
            this.incrementConnector(dimension, flow.source());
            this.incrementConnector(dimension, flow.destination());
            this.pendingAdded.computeIfAbsent(dimension, ignored -> new ObjectOpenHashSet<>()).add(flow);
        } else {
            existing.expiresAt = now + GRACE_TICKS;
        }
        // Redstone can clear the blockstate active flag while a flow is still within its grace period; a new
        // transfer must restore it. This is still a no-op while the state already matches.
        setConnectorActive(serverLevel, flow.source(), true);
        setConnectorActive(serverLevel, flow.destination(), true);

        // Also start the short wire pulse along the actual wire path (if a same-dimension wire path exists).
        MercuryFluxWirePulseSync.get().reportFlow(serverLevel, flow.source(), flow.destination(), resource);
    }

    private void incrementConnector(ResourceKey<Level> dimension, BlockPos pos) {
        this.activeConnectors.computeIfAbsent(dimension, ignored -> {
            Object2IntOpenHashMap<BlockPos> map = new Object2IntOpenHashMap<>();
            map.defaultReturnValue(0);
            return map;
        }).addTo(pos, 1);
    }

    private void decrementConnector(ServerLevel level, BlockPos pos) {
        Object2IntOpenHashMap<BlockPos> counts = this.activeConnectors.get(level.dimension());
        if (counts == null) {
            return;
        }
        int count = counts.getInt(pos);
        if (count <= 1) {
            counts.removeInt(pos);
            setConnectorActive(level, pos, false);
        } else {
            counts.put(pos, count - 1);
        }
    }

    private static void setConnectorActive(ServerLevel level, BlockPos pos, boolean active) {
        if (!level.hasChunkAt(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!isTrackedConnector(state)) {
            return;
        }
        if (state.getValue(LogisticsItemConnectorBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(LogisticsItemConnectorBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    private static boolean isTrackedConnector(BlockState state) {
        if (!state.hasProperty(LogisticsItemConnectorBlock.ACTIVE)) {
            return false;
        }
        if (state.getBlock() instanceof LogisticsMercuryFluxConnectorBlock) {
            return false;
        }
        return state.getBlock() instanceof LogisticsItemConnectorBlock
                || state.getBlock() instanceof LogisticsFluidConnectorBlock;
    }

    /**
     * @return true while the connector is an active endpoint of at least one flow (server side).
     */
    public boolean isConnectorActive(Level level, BlockPos pos) {
        Object2IntMap<BlockPos> counts = this.activeConnectors.get(level.dimension());
        return counts != null && counts.getInt(pos) > 0;
    }

    /**
     * Processes expiries and sends pending add/remove deltas for the given level. Called every server tick.
     */
    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        ResourceKey<Level> dimension = level.dimension();
        Iterator<Map.Entry<FlowKey, ActiveFlow>> iterator = this.activeFlows.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<FlowKey, ActiveFlow> entry = iterator.next();
            if (!entry.getKey().dimension().equals(dimension)) {
                continue;
            }
            if (entry.getValue().expiresAt <= now) {
                iterator.remove();
                LogisticsTransferFlow flow = entry.getKey().flow();
                this.pendingRemoved.computeIfAbsent(dimension, ignored -> new ObjectOpenHashSet<>()).add(flow);
                this.decrementConnector(level, flow.source());
                this.decrementConnector(level, flow.destination());
            }
        }
        Set<LogisticsTransferFlow> added = this.pendingAdded.remove(dimension);
        Set<LogisticsTransferFlow> removed = this.pendingRemoved.remove(dimension);
        if ((added == null || added.isEmpty()) && (removed == null || removed.isEmpty())) {
            return;
        }
        sendDelta(level, added == null ? List.of() : added, removed == null ? List.of() : removed);
    }

    private static void sendDelta(ServerLevel level, Collection<LogisticsTransferFlow> added,
                                  Collection<LogisticsTransferFlow> removed) {
        Map<ChunkPos, List<LogisticsTransferFlow>> addedByChunk = new HashMap<>();
        Map<ChunkPos, List<LogisticsTransferFlow>> removedByChunk = new HashMap<>();
        Set<ChunkPos> touched = new HashSet<>();
        for (LogisticsTransferFlow flow : added) {
            ChunkPos sourceChunk = ChunkPos.containing(flow.source());
            ChunkPos destinationChunk = ChunkPos.containing(flow.destination());
            addedByChunk.computeIfAbsent(sourceChunk, ignored -> new ArrayList<>()).add(flow);
            touched.add(sourceChunk);
            if (!destinationChunk.equals(sourceChunk)) {
                addedByChunk.computeIfAbsent(destinationChunk, ignored -> new ArrayList<>()).add(flow);
                touched.add(destinationChunk);
            }
        }
        for (LogisticsTransferFlow flow : removed) {
            ChunkPos sourceChunk = ChunkPos.containing(flow.source());
            ChunkPos destinationChunk = ChunkPos.containing(flow.destination());
            removedByChunk.computeIfAbsent(sourceChunk, ignored -> new ArrayList<>()).add(flow);
            touched.add(sourceChunk);
            if (!destinationChunk.equals(sourceChunk)) {
                removedByChunk.computeIfAbsent(destinationChunk, ignored -> new ArrayList<>()).add(flow);
                touched.add(destinationChunk);
            }
        }
        for (ChunkPos chunk : touched) {
            boolean hasAdded = addedByChunk.containsKey(chunk);
            boolean hasRemoved = removedByChunk.containsKey(chunk);
            if (!hasAdded && !hasRemoved) {
                continue;
            }
            Networking.sendToTracking(level, chunk, new MessageSyncLogisticsTransfers(
                    hasAdded ? addedByChunk.get(chunk) : List.of(),
                    hasRemoved ? removedByChunk.get(chunk) : List.of()));
        }
    }

    public void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        for (ServerLevel level : server.getAllLevels()) {
            this.tick(level);
        }
    }

    public void onChunkWatch(ChunkWatchEvent.Watch event) {
        ServerPlayer player = event.getPlayer();
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        ResourceKey<Level> dimension = level.dimension();
        ChunkPos chunk = event.getPos();
        List<LogisticsTransferFlow> flows = new ArrayList<>();
        for (Map.Entry<FlowKey, ActiveFlow> entry : this.activeFlows.entrySet()) {
            if (!entry.getKey().dimension().equals(dimension)) {
                continue;
            }
            LogisticsTransferFlow flow = entry.getKey().flow();
            if (ChunkPos.containing(flow.source()).equals(chunk) || ChunkPos.containing(flow.destination()).equals(chunk)) {
                flows.add(flow);
            }
        }
        if (!flows.isEmpty()) {
            Networking.sendTo(player, new MessageSyncLogisticsTransfers(flows, List.of()));
        }
    }

    public void onServerStopped(ServerStoppedEvent event) {
        this.activeFlows.clear();
        this.activeConnectors.clear();
        this.pendingAdded.clear();
        this.pendingRemoved.clear();
    }

    /**
     * Test helper / server utility to drop all tracked state.
     */
    public void clear() {
        this.activeFlows.clear();
        this.activeConnectors.clear();
        this.pendingAdded.clear();
        this.pendingRemoved.clear();
    }

    private record FlowKey(ResourceKey<Level> dimension, LogisticsTransferFlow flow) {
    }

    private static final class ActiveFlow {
        private long expiresAt;

        private ActiveFlow(long expiresAt) {
            this.expiresAt = expiresAt;
        }
    }
}
