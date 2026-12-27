// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt;

import com.klikli_dev.theurgy.network.Networking;
import com.klikli_dev.theurgy.network.messages.MessageAddBelts;
import com.klikli_dev.theurgy.network.messages.MessageRemoveBelts;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Syncs belts to the clients. A player receives a belt while they watch at least one chunk the belt passes through,
 * so a belt is visible as long as one of its ends is in view distance.
 * <p>
 * Mirrors {@link com.klikli_dev.theurgy.logistics.WireSync}, but keeps its own state so belts and logistics wires do not
 * interfere.
 */
public class BeltSync {

    private static final BeltSync INSTANCE = new BeltSync();

    private final Map<UUID, PlayerBeltState> playerStates = new Object2ObjectOpenHashMap<>();

    public static BeltSync get() {
        return INSTANCE;
    }

    private static final class PlayerBeltState {
        private final Set<ChunkPos> watchedChunks = new ObjectOpenHashSet<>();
        /**
         * Number of watched chunks each sent belt touches. The belt is removed from the client when this drops to zero.
         */
        private final Object2IntOpenHashMap<Belt> sentBelts = new Object2IntOpenHashMap<>();
    }

    private static int watchedChunkCount(PlayerBeltState state, Belt belt) {
        int count = 0;
        for (ChunkPos chunk : belt.chunks()) {
            if (state.watchedChunks.contains(chunk)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Sends a newly added belt to all players that watch one of its chunks.
     */
    public void sendAdd(ServerLevel level, Belt belt) {
        for (Map.Entry<UUID, PlayerBeltState> entry : this.playerStates.entrySet()) {
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.level() != level) {
                continue;
            }
            int count = watchedChunkCount(entry.getValue(), belt);
            if (count > 0) {
                entry.getValue().sentBelts.put(belt, count);
                Networking.sendTo(player, new MessageAddBelts(Set.of(belt)));
            }
        }
    }

    /**
     * Sends the removal of a belt to all players that have it.
     */
    public void sendRemove(ServerLevel level, Belt belt) {
        for (Map.Entry<UUID, PlayerBeltState> entry : this.playerStates.entrySet()) {
            if (entry.getValue().sentBelts.removeInt(belt) == 0) {
                continue;
            }
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player != null) {
                Networking.sendTo(player, new MessageRemoveBelts(Set.of(belt)));
            }
        }
    }

    private void watchChunk(ServerPlayer player, ChunkPos chunkPos) {
        PlayerBeltState state = this.playerStates.computeIfAbsent(player.getUUID(), k -> new PlayerBeltState());
        if (!state.watchedChunks.add(chunkPos)) {
            return;
        }

        Set<Belt> toSend = new ObjectOpenHashSet<>();
        for (Belt belt : Belts.get(player.level()).all()) {
            if (!belt.chunks().contains(chunkPos)) {
                continue;
            }
            if (state.sentBelts.getInt(belt) == 0) {
                toSend.add(belt);
            }
            state.sentBelts.addTo(belt, 1);
        }
        if (!toSend.isEmpty()) {
            Networking.sendTo(player, new MessageAddBelts(toSend));
        }
    }

    private void unwatchChunk(ServerPlayer player, ChunkPos chunkPos) {
        PlayerBeltState state = this.playerStates.get(player.getUUID());
        if (state == null || !state.watchedChunks.remove(chunkPos)) {
            return;
        }

        Set<Belt> toRemove = new ObjectOpenHashSet<>();
        for (Belt belt : Belts.get(player.level()).all()) {
            if (!belt.chunks().contains(chunkPos) || state.sentBelts.getInt(belt) == 0) {
                continue;
            }
            int remaining = state.sentBelts.addTo(belt, -1) - 1;
            if (remaining <= 0) {
                state.sentBelts.removeInt(belt);
                toRemove.add(belt);
            }
        }
        if (!toRemove.isEmpty()) {
            Networking.sendTo(player, new MessageRemoveBelts(toRemove));
        }
        if (state.watchedChunks.isEmpty() && state.sentBelts.isEmpty()) {
            this.playerStates.remove(player.getUUID());
        }
    }

    public void onChunkWatch(ChunkWatchEvent.Watch event) {
        this.watchChunk(event.getPlayer(), event.getPos());
    }

    public void onChunkUnWatch(ChunkWatchEvent.UnWatch event) {
        this.unwatchChunk(event.getPlayer(), event.getPos());
    }

    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        this.playerStates.remove(event.getEntity().getUUID());
    }
}
