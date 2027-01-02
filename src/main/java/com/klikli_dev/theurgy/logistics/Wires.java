// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimaps;
import com.google.common.collect.SetMultimap;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class Wires extends SavedData {

    public static final String ID = "theurgy.wires";
    public static final Codec<Wires> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Wire.CODEC.listOf().xmap(list -> (Set<Wire>) new ObjectOpenHashSet<>(list), set -> new ArrayList<>(set)).fieldOf("wireConnections").forGetter(wires -> wires.wires),
            Codec.BOOL.fieldOf("isClient").forGetter(wires -> wires.isClient)
    ).apply(instance, Wires::new));
    private static final SavedDataType<Wires> TYPE = new SavedDataType<>(Identifier.parse(Wires.ID), () -> new Wires(false), Wires.CODEC, DataFixTypes.LEVEL);

    private static WeakReference<ServerLevel> cachedServerLevel = new WeakReference<>(null);
    private static WeakReference<Wires> cachedServerWires = new WeakReference<>(null);

    private static WeakReference<Level> cachedClientLevel = new WeakReference<>(null);
    private static WeakReference<Wires> cachedClientWires = new WeakReference<>(null);

    /**
     * Store all wire connections.
     * Server only - if we modify this on the logical client we get into trouble because this is a singleton - we'd remove them permanently
     */
    private final Set<Wire> wires = new ObjectOpenHashSet<>();

    /**
     * Store all wires per chunk to access for e.g. players watching a chunk.
     */
    private final SetMultimap<ChunkPos, Wire> chunkToWires = Multimaps.synchronizedSetMultimap(HashMultimap.create());
    /**
     * Also store reverse map, mainly to make removal from chunkToWires easier.
     */
    private final SetMultimap<Wire, ChunkPos> wiresToChunk = Multimaps.synchronizedSetMultimap(HashMultimap.create());

    /**
     * Maps the wire start and end point to the wire.
     */
    private final SetMultimap<BlockPos, Wire> blockPosToWire = Multimaps.synchronizedSetMultimap(HashMultimap.create());

    private final boolean isClient;
    private WeakReference<ServerLevel> serverLevel = new WeakReference<>(null);

    public Wires(boolean isClient) {
        this.isClient = isClient;
    }

    public Wires(Set<Wire> wires, boolean isClient) {
        this(isClient);

        if (!isClient) {
            this.wires.addAll(wires);

            //restore chunkToWires and wiresToChunk and blockPosToWire
            this.wires.forEach(wire -> {
                this.calculateChunkPosForWire(wire).forEach(chunkPos -> {
                    this.chunkToWires.put(chunkPos, wire);
                    this.wiresToChunk.put(wire, chunkPos);
                });

                this.blockPosToWire.put(wire.from(), wire);
                this.blockPosToWire.put(wire.to(), wire);
            });
        }

    }

    public static Wires get(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            if (cachedServerLevel.get() == level) {
                if (cachedServerWires.get() != null)
                    return cachedServerWires.get();
            }

            var wires = serverLevel.getDataStorage().computeIfAbsent(TYPE);
            wires.serverLevel = new WeakReference<>(serverLevel);

            cachedServerLevel = new WeakReference<>(serverLevel);
            cachedServerWires = new WeakReference<>(wires);

            return wires;
        } else {
            if (cachedClientLevel.get() == level) {
                if (cachedClientWires.get() != null)
                    return cachedClientWires.get();
            }

            //on client data is not stored in the world, so we make an empty
            //it will be filled via the chunk watch events that cause a sync from server
            var wires = new Wires(true);

            cachedClientLevel = new WeakReference<>(level);
            cachedClientWires = new WeakReference<>(wires);

            return wires;
        }
    }

    /**
     * We have to reset save data on unload to handle world changes
     * (mainly on the client, server usually just shuts down and restarts, if it ever changes the main level)
     * -> unloaded overworld means we completely left the game towards the main menu.
     */
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() == cachedServerLevel.get()) {
            var wires = cachedServerWires.get();
            if (wires != null) {
                wires.serverLevel = new WeakReference<>(null);
            }
            cachedServerLevel = new WeakReference<>(null);
            cachedServerWires = new WeakReference<>(null);
        } else if (event.getLevel() == cachedClientLevel.get()) {
            cachedClientLevel = new WeakReference<>(null);
            cachedClientWires = new WeakReference<>(null);
            WireRenderer.get().clear();
            WirePulseManager.get().clear();
        }
    }

    /**
     * Gets all wires connected to the given block pos
     */
    public Set<Wire> getWires(BlockPos pos) {
        if (this.isClient)
            return this.getClientWires(pos);

        return this.blockPosToWire.get(pos);
    }

    /**
     * For item interactions with wires we may need to check if a wire exists return the correct interaction result.
     * The client does not keep a high-performance full cache of the wires, so we have to search the full list in the renderer.
     */
    public Set<Wire> getClientWires(BlockPos pos) {
        return WireRenderer.get().wiresAt(pos);
    }

    public @Nullable Wire getWire(BlockPos a, BlockPos b) {
        if (this.isClient)
            return this.getClientWire(a, b);

        var wires = this.getWires(a);
        for (Wire wire : wires) {
            if (wire.from().equals(a) && wire.to().equals(b) || wire.from().equals(b) && wire.to().equals(a)) {
                return wire;
            }
        }

        return null;
    }

    /**
     * For item interactions with wires we may need to check if a wire exists return the correct interaction result.
     * The client does not keep a high-performance full cache of the wires, so we have to search the full list in the renderer.
     */
    private @Nullable Wire getClientWire(BlockPos a, BlockPos b) {
        return WireRenderer.get().findWire(a, b);
    }

    /**
     * Gets all wires in a chunk
     */
    public Set<Wire> getWires(ChunkPos chunk) {
        if (this.isClient)
            throw new UnsupportedOperationException("Cannot get all wires in a chunk on the client");
        return this.chunkToWires.get(chunk);
    }

    /**
     * Gets all chunks a wire is in
     */
    public Set<ChunkPos> getChunks(Wire wire) {
        if (this.isClient)
            throw new UnsupportedOperationException("Cannot get all chunks a wire is in on the client");
        return this.wiresToChunk.get(wire);
    }

    Stream<ChunkPos> calculateChunkPosForWire(Wire wire) {
        return Arrays.stream(WireSlackHelper.getInterpolatedPoints(wire.from().getCenter(), wire.to().getCenter())).map(pos -> new ChunkPos(
                SectionPos.blockToSectionCoord(pos.x()),
                SectionPos.blockToSectionCoord(pos.z())
        ));
    }

    public void addWire(Wire wire) {
        if (this.isClient) {
            //we just add it to the renderer's set.
            WireRenderer.get().addWire(wire);
        } else {
            //add to our complete view of wires
            this.wires.add(wire);

            //then add to our per-chunk view
            this.calculateChunkPosForWire(wire).forEach(chunkPos -> {
                this.chunkToWires.put(chunkPos, wire);
                this.wiresToChunk.put(wire, chunkPos);
            });

            this.blockPosToWire.put(wire.from(), wire);
            this.blockPosToWire.put(wire.to(), wire);

            //needs to be called last because it relies on the new state
            ServerLevel level = this.serverLevel.get();
            WireSync.get().sendAddWireToWatchingPlayers(level, wire);
            if (level != null) {
                LogisticsConnectionNodeBlock.updateActiveState(level, wire.from());
                LogisticsConnectionNodeBlock.updateActiveState(level, wire.to());
            }
        }
        this.setDirty();
    }

    public int removeWiresFor(BlockPos pos) {
        var wires = this.getWires(pos);
        var copy = new ArrayList<>(wires); //removeWires modifies the underlying set so we can't iterate on it
        copy.forEach(this::removeWire);
        return copy.size();
    }

    public void removeWire(Wire wire) {
        if (this.isClient) {
            //we just add it to the renderer's set.
            WireRenderer.get().removeWire(wire);
        } else {
            ServerLevel level = this.serverLevel.get();
            //needs to be called first because it relies on the old state
            WireSync.get().sendRemoveWireToWatchingPlayers(level, wire);

            this.wires.remove(wire);
            this.blockPosToWire.remove(wire.from(), wire);
            this.blockPosToWire.remove(wire.to(), wire);

            Set<ChunkPos> chunks = this.wiresToChunk.get(wire);
            for (ChunkPos chunkPos : chunks) {
                this.chunkToWires.remove(chunkPos, wire);
            }
            this.wiresToChunk.removeAll(wire);

            //needs to be called after removal so node state sees the updated wires
            if (level != null) {
                LogisticsConnectionNodeBlock.updateActiveState(level, wire.from());
                LogisticsConnectionNodeBlock.updateActiveState(level, wire.to());
            }
        }
        this.setDirty();
    }

}
