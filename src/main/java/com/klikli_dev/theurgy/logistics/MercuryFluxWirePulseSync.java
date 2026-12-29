// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import com.klikli_dev.theurgy.network.Networking;
import com.klikli_dev.theurgy.network.messages.MessageSyncWirePulses;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side tracker of active wire pulse flows for mercury flux, items and fluids. Connectors report successful
 * transfers here; paths are cached per source/destination and validated against loaded chunks and actual wires, and
 * active paths are sent only to players watching the wire chunks at a low fixed rate. When a flow stops or its network
 * unloads, one empty sync clears the client effect.
 */
public final class MercuryFluxWirePulseSync {

    private static final MercuryFluxWirePulseSync INSTANCE = new MercuryFluxWirePulseSync();
    private static final int SYNC_INTERVAL_TICKS = 10;
    private static final long PULSE_TTL_TICKS = 18;
    private static final long PATH_CACHE_TICKS = 20;

    private final Map<FlowKey, ActivePath> activePaths = new HashMap<>();
    private final Map<PathKey, CachedPath> cachedPaths = new HashMap<>();
    private final Map<UUID, ResourceKey<Level>> lastSentNonEmpty = new HashMap<>();
    private long lastPrunedAt = Long.MIN_VALUE;

    private MercuryFluxWirePulseSync() {
    }

    public static MercuryFluxWirePulseSync get() {
        return INSTANCE;
    }

    public void reportFlow(Level level, BlockPos from, BlockPos to) {
        this.reportFlow(level, from, to, LogisticsResourceType.MERCURY_FLUX);
    }

    public void reportFlow(Level level, BlockPos from, BlockPos to, LogisticsResourceType resource) {
        if (!(level instanceof ServerLevel serverLevel) || from.equals(to)) {
            return;
        }
        long now = level.getGameTime();
        PathKey pathKey = new PathKey(level.dimension(), from.immutable(), to.immutable());
        CachedPath cached = this.cachedPaths.get(pathKey);
        if (cached == null || cached.expiresAt < now) {
            List<BlockPos> path = Logistics.get().findWirePath(serverLevel, from, to);
            if (path == null || path.size() < 2) {
                this.cachedPaths.remove(pathKey);
                this.activePaths.remove(new FlowKey(pathKey, resource));
                return;
            }
            cached = new CachedPath(path, now + PATH_CACHE_TICKS);
            this.cachedPaths.put(pathKey, cached);
        }
        FlowKey flowKey = new FlowKey(pathKey, resource);
        ActivePath previous = this.activePaths.get(flowKey);
        long startTick = resource == LogisticsResourceType.MERCURY_FLUX && previous != null
                ? previous.startTick : now;
        this.activePaths.put(flowKey, new ActivePath(cached.nodes, resource, now + PULSE_TTL_TICKS, startTick));
    }

    /**
     * Test helper / server utility exposing the currently tracked pulses for assertions without requiring a client.
     */
    public List<WirePulsePath> activePulsePaths() {
        List<WirePulsePath> result = new ArrayList<>(this.activePaths.size());
        for (Map.Entry<FlowKey, ActivePath> entry : this.activePaths.entrySet()) {
            result.add(new WirePulsePath(entry.getValue().nodes, entry.getValue().resource, entry.getValue().startTick));
        }
        return result;
    }

    public void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        long now = server.overworld().getGameTime();
        if (now == this.lastPrunedAt) {
            return;
        }
        this.lastPrunedAt = now;

        Iterator<Map.Entry<PathKey, CachedPath>> cachedIterator = this.cachedPaths.entrySet().iterator();
        while (cachedIterator.hasNext()) {
            if (cachedIterator.next().getValue().expiresAt < now) {
                cachedIterator.remove();
            }
        }
        if (!this.activePaths.isEmpty()) {
            Iterator<Map.Entry<FlowKey, ActivePath>> iterator = this.activePaths.entrySet().iterator();
            while (iterator.hasNext()) {
                if (iterator.next().getValue().expiresAt < now) {
                    iterator.remove();
                }
            }
        }
        if (now % SYNC_INTERVAL_TICKS != 0) {
            return;
        }
        if (!this.activePaths.isEmpty()) {
            Iterator<Map.Entry<FlowKey, ActivePath>> iterator = this.activePaths.entrySet().iterator();
            while (iterator.hasNext()) {
                var entry = iterator.next();
                ServerLevel level = server.getLevel(entry.getKey().path().dimension());
                if (level == null || !pathValid(level, entry.getValue().nodes)) {
                    iterator.remove();
                }
            }
        }

        Map<UUID, List<WirePulsePath>> byPlayer = new HashMap<>();
        Map<UUID, ResourceKey<Level>> playerDimension = new HashMap<>();
        for (var entry : this.activePaths.entrySet()) {
            FlowKey key = entry.getKey();
            ServerLevel level = server.getLevel(key.path().dimension());
            if (level == null) {
                continue;
            }
            Set<Wire> wires = new HashSet<>();
            List<BlockPos> nodes = entry.getValue().nodes;
            for (int i = 0; i + 1 < nodes.size(); i++) {
                Wire wire = Wires.get(level).getWire(nodes.get(i), nodes.get(i + 1));
                if (wire != null) {
                    wires.add(wire);
                }
            }
            if (wires.isEmpty()) {
                continue;
            }
            for (UUID uuid : WireSync.get().watchingPlayers(wires)) {
                ServerPlayer player = server.getPlayerList().getPlayer(uuid);
                if (player == null || player.level() != level) {
                    continue;
                }
                byPlayer.computeIfAbsent(uuid, ignored -> new ArrayList<>()).add(
                        new WirePulsePath(nodes, entry.getValue().resource, entry.getValue().startTick));
                playerDimension.put(uuid, key.path().dimension());
            }
        }

        for (var entry : byPlayer.entrySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                continue;
            }
            Networking.sendTo(player, new MessageSyncWirePulses(entry.getValue()));
            this.lastSentNonEmpty.put(entry.getKey(), playerDimension.get(entry.getKey()));
        }

        Iterator<Map.Entry<UUID, ResourceKey<Level>>> clearIterator = this.lastSentNonEmpty.entrySet().iterator();
        while (clearIterator.hasNext()) {
            var entry = clearIterator.next();
            if (byPlayer.containsKey(entry.getKey())) {
                continue;
            }
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player != null && player.level().dimension().equals(entry.getValue())) {
                Networking.sendTo(player, new MessageSyncWirePulses(List.of()));
            }
            clearIterator.remove();
        }
    }

    public void onServerStopped(ServerStoppedEvent event) {
        this.activePaths.clear();
        this.cachedPaths.clear();
        this.lastSentNonEmpty.clear();
        this.lastPrunedAt = Long.MIN_VALUE;
    }

    public void clear() {
        this.activePaths.clear();
        this.cachedPaths.clear();
        this.lastSentNonEmpty.clear();
        this.lastPrunedAt = Long.MIN_VALUE;
    }

    private static boolean pathValid(ServerLevel level, List<BlockPos> nodes) {
        if (nodes.size() < 2) {
            return false;
        }
        for (BlockPos node : nodes) {
            if (!level.hasChunkAt(node)) {
                return false;
            }
        }
        var wires = Wires.get(level);
        for (int i = 0; i + 1 < nodes.size(); i++) {
            if (wires.getWire(nodes.get(i), nodes.get(i + 1)) == null) {
                return false;
            }
        }
        return true;
    }

    private record PathKey(ResourceKey<Level> dimension, BlockPos from, BlockPos to) {
    }

    private record FlowKey(PathKey path, LogisticsResourceType resource) {
    }

    private record ActivePath(List<BlockPos> nodes, LogisticsResourceType resource, long expiresAt, long startTick) {
    }

    private record CachedPath(List<BlockPos> nodes, long expiresAt) {
    }
}
