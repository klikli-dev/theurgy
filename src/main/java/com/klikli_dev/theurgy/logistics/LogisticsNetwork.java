// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;


import com.google.common.collect.HashMultimap;
import com.google.common.collect.SetMultimap;
import com.klikli_dev.theurgy.content.behaviour.logistics.ExtractorNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.InserterNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.LeafNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.LeafNodeMode;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.GlobalPos;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;

import java.util.Set;

/**
 * Represents one network within the full logistics graph
 * <p>
 * A network is simply a collection of nodes that are connected directly or indirectly.
 * The interesting feature of the network is the leaf nodes - only those are interacted with by the outside.
 * The leaf nodes form sub-networks that are defined by the capability type they support, and by a colour.
 */
public class LogisticsNetwork {
    private final Set<GlobalPos> nodes = new ObjectOpenHashSet<>();
    private final Set<TrackedLeafNode> leafNodes = new ObjectOpenHashSet<>();
    private final SetMultimap<Key, GlobalPos> keyToLeafNodes = HashMultimap.create();
    private long version;

    public Set<GlobalPos> nodes() {
        return this.nodes;
    }

    /**
     * Monotonic change counter for caches that depend on the set of nodes, leaf nodes, frequencies or target
     * capabilities of this network. Any mutation of those bumps the version.
     */
    public long version() {
        return this.version;
    }

    private void bumpVersion() {
        this.version++;
    }

    public Set<GlobalPos> getLeafNodes(Key key) {
        return this.keyToLeafNodes.get(key);
    }

    public Set<GlobalPos> getLeafNodes(BlockCapability<?, ?> capability, @Nullable DyeColor colour) {
        return this.getLeafNodes(new Key(capability, colour));
    }

    public void addNode(GlobalPos pos) {
        if (this.nodes.add(pos)) {
            this.bumpVersion();
        }
    }

    public void removeNode(GlobalPos pos) {
        if (this.nodes.remove(pos)) {
            this.bumpVersion();
        }
    }

    public void addLeafNode(LeafNodeBehaviour<?, ?> leafNode) {
        this.trackLeafNode(leafNode);

        if (leafNode.mode() == LeafNodeMode.INSERT) {
            this.onLoadInsertNode(leafNode.asInserter());
        }
        if (leafNode.mode() == LeafNodeMode.EXTRACT) {
            this.onLoadExtractNode(leafNode.asExtractor());
        }
        this.bumpVersion();
    }

    public void removeLeafNode(LeafNodeBehaviour<?, ?> leafNode) {
        this.untrackLeafNode(leafNode);

        if (leafNode.mode() == LeafNodeMode.INSERT) {
            this.onUnloadInsertNode(leafNode.asInserter());
        }
        if (leafNode.mode() == LeafNodeMode.EXTRACT) {
            this.onUnloadExtractNode(leafNode.asExtractor());
        }
        this.bumpVersion();
    }

    /**
     * Registers a loaded leaf node with this network without notifying other nodes.
     * Used when reconstructing a network after graph changes so caches can be rebuilt afterwards.
     */
    public void trackLeafNode(LeafNodeBehaviour<?, ?> leafNode) {
        var pos = leafNode.globalPos();
        this.leafNodes.add(new TrackedLeafNode(pos, leafNode.capabilityType()));
        this.keyToLeafNodes.put(new Key(leafNode.capabilityType(), leafNode.colour()), pos);
        this.bumpVersion();
    }

    public void untrackLeafNode(LeafNodeBehaviour<?, ?> leafNode) {
        var pos = leafNode.globalPos();
        this.leafNodes.remove(new TrackedLeafNode(pos, leafNode.capabilityType()));
        this.keyToLeafNodes.remove(new Key(leafNode.capabilityType(), leafNode.colour()), pos);
        this.bumpVersion();
    }

    public <T, C> void onInserterNodeTargetAdded(GlobalPos targetPos, BlockCapabilityCache<T, C> capability, InserterNodeBehaviour<T, C> leafNode) {
        this.bumpVersion();
        var otherNodes = this.getLeafNodes(leafNode.capabilityType(), leafNode.colour());
        for (var other : otherNodes) {
            if (other.equals(leafNode.globalPos())) { //skip self
                continue;
            }

            var otherLeafNode = Logistics.get().getLeafNode(other, LeafNodeMode.EXTRACT, leafNode.capabilityType());
            if (otherLeafNode == null) {
                continue;
            }

            var extractNode = otherLeafNode.asExtractor();
            extractNode.onTargetAddedToGraph(targetPos, capability, leafNode);
        }
    }

    public <T, C> void onInserterNodeTargetRemoved(GlobalPos targetPos, InserterNodeBehaviour<T, C> leafNode) {
        this.bumpVersion();
        var otherNodes = this.getLeafNodes(leafNode.capabilityType(), leafNode.colour());
        for (var other : otherNodes) {
            if (other.equals(leafNode.globalPos())) { //skip self
                continue;
            }

            var otherLeafNode = Logistics.get().getLeafNode(other, LeafNodeMode.EXTRACT, leafNode.capabilityType());
            if (otherLeafNode == null) {
                continue;
            }

            var extractNode = otherLeafNode.asExtractor();
            extractNode.onTargetRemovedFromGraph(targetPos, leafNode);
        }
    }


    public <T, C> void onColourChange(LeafNodeBehaviour<T, C> leafNode, BlockCapability<T, C> capability, @Nullable DyeColor oldColour, @Nullable DyeColor newColour) {
        var pos = leafNode.globalPos();
        var oldKey = new Key(capability, oldColour);
        var newKey = new Key(capability, newColour);

        this.keyToLeafNodes.remove(oldKey, pos);
        this.keyToLeafNodes.put(newKey, pos);
        this.bumpVersion();

        //Note: When we update the network, it only updates currently loaded leaf nodes.
        //      That is ok -> the unloaded ones re-query their status when they are loaded.

        if (leafNode.mode() == LeafNodeMode.INSERT) {
            this.onInsertNodeColourChange(leafNode.asInserter(), oldKey, newKey);
        }
        if (leafNode.mode() == LeafNodeMode.EXTRACT) {
            this.onExtractNodeColourChange(leafNode.asExtractor(), oldKey, newKey);
        }
    }

    protected <T, C> void onExtractNodeColourChange(ExtractorNodeBehaviour<T, C> leafNode, Key oldKey, Key newKey) {
        this.onUnloadExtractNode(leafNode, oldKey);
        this.onLoadExtractNode(leafNode, newKey);
    }

    protected <T, C> void onInsertNodeColourChange(InserterNodeBehaviour<T, C> leafNode, Key oldKey, Key newKey) {
        this.onUnloadInsertNode(leafNode, oldKey);
        this.onLoadInsertNode(leafNode, newKey);
    }

    /**
     * Shorthand for loads called from the node itself.
     * Does not need to provide the key separately, because it is unchanged.
     * The main overload is also used for colour changes so we need to be able to manually specify a key.
     */
    public <T, C> void onLoadExtractNode(ExtractorNodeBehaviour<T, C> leafNode) {
        this.onLoadExtractNode(leafNode, new Key(leafNode.capabilityType(), leafNode.colour()));
    }

    /**
     * Called when an extract node is loaded on / added to the graph
     * It rebuilds the cache of insert targets for the node.
     */
    public <T, C> void onLoadExtractNode(ExtractorNodeBehaviour<T, C> leafNode, Key newKey) {
        var otherNodes = this.getLeafNodes(newKey);

        for (var other : otherNodes) {
            if (other.equals(leafNode.globalPos())) { //skip self
                continue;
            }

            var otherLeafNode = Logistics.get().getLeafNode(other, LeafNodeMode.INSERT, leafNode.capabilityType());
            if (otherLeafNode == null) {
                continue;
            }

            leafNode.onLeafNodeAddedToGraph(other, otherLeafNode);
        }
    }

    /**
     * Shorthand for unloads called from the node itself.
     * Does not need to provide the key separately, because it is unchanged.
     * The main overload is also used for colour changes so we need to be able to manually specify a key.
     */
    public <T, C> void onUnloadExtractNode(ExtractorNodeBehaviour<T, C> leafNode) {
        this.onUnloadExtractNode(leafNode, new Key(leafNode.capabilityType(), leafNode.colour()));
    }

    /**
     * Resets the node's cache of insert targets.
     */
    public <T, C> void onUnloadExtractNode(ExtractorNodeBehaviour<T, C> leafNode, Key oldKey) {
        //here we just reset the cache -> that way we avoid iterating the old ones
        leafNode.resetInsertTargets();
    }

    /**
     * Shorthand for loads called from the node itself.
     * Does not need to provide the key separately, because it is unchanged.
     * The main overload is also used for colour changes so we need to be able to manually specify a key.
     */
    public <T, C> void onLoadInsertNode(InserterNodeBehaviour<T, C> leafNode) {
        this.onLoadInsertNode(leafNode, new Key(leafNode.capabilityType(), leafNode.colour()));
    }

    /**
     * Informs live nodes to add us to their cache
     */
    public <T, C> void onLoadInsertNode(InserterNodeBehaviour<T, C> leafNode, Key newKey) {
        //we need to inform all our new nodes that they have to add us
        var newSet = this.keyToLeafNodes.get(newKey);
        for (var other : newSet) {
            if (other.equals(leafNode.globalPos())) {
                continue;
            }

            var otherLeafNode = Logistics.get().getLeafNode(other, LeafNodeMode.EXTRACT, leafNode.capabilityType());
            if (otherLeafNode == null) {
                continue;
            }

            var extractNode = otherLeafNode.asExtractor();
            extractNode.onLeafNodeAddedToGraph(leafNode.globalPos(), leafNode);
        }
    }

    /**
     * Shorthand for unloads called from the node itself.
     * Does not need to provide the key separately, because it is unchanged.
     * The main overload is also used for colour changes so we need to be able to manually specify a key.
     */
    public <T, C> void onUnloadInsertNode(InserterNodeBehaviour<T, C> leafNode) {
        this.onUnloadInsertNode(leafNode, new Key(leafNode.capabilityType(), leafNode.colour()));
    }

    /**
     * Informs live nodes to remove us from their cache.
     */
    public <T, C> void onUnloadInsertNode(InserterNodeBehaviour<T, C> leafNode, Key oldKey) {
        //we need to inform all our nodes that they have to remove us
        var oldSet = this.keyToLeafNodes.get(oldKey);
        for (var other : oldSet) {
            if (other.equals(leafNode.globalPos())) {
                continue;
            }

            var otherLeafNode = Logistics.get().getLeafNode(other, LeafNodeMode.EXTRACT, leafNode.capabilityType());
            if (otherLeafNode == null) {
                continue;
            }

            var extractNode = otherLeafNode.asExtractor();
            extractNode.onLeafNodeRemovedFromGraph(leafNode.globalPos(), leafNode);
        }
    }

    /**
     * Merges the other network into this one.
     */
    public void merge(LogisticsNetwork other) {
        this.nodes.addAll(other.nodes);
        this.leafNodes.addAll(other.leafNodes);
        this.keyToLeafNodes.putAll(other.keyToLeafNodes);
        this.bumpVersion();
    }

    /**
     * Forces all nodes to rebuild their caches.
     */
    public void rebuildCaches() {
        Logistics.get().enableLeafNodeCache();
        //first unload all to unlink them
        for (var leafNode : this.leafNodes) {
            var node = Logistics.get().getLeafNode(leafNode.pos(), leafNode.capability());
            if (node != null) {
                if (node.mode() == LeafNodeMode.EXTRACT) {
                    this.onUnloadExtractNode(node.asExtractor());
                }
                if (node.mode() == LeafNodeMode.INSERT) {
                    //no need to call unload here as it just notifies the extractors, which we reset anyway
                    //this.onUnloadInsertNode(node.asInserter());
                }
            }
        }
        //then load all to link them
        for (var leafNode : this.leafNodes) {
            var node = Logistics.get().getLeafNode(leafNode.pos(), leafNode.capability());
            if (node != null) {
                if (node.mode() == LeafNodeMode.EXTRACT) {
                    //now there is no need to call load here, as the load insert will notify the extractors
                    //this.onLoadExtractNode(node.asExtractor());
                }
                if (node.mode() == LeafNodeMode.INSERT) {
                    this.onLoadInsertNode(node.asInserter());
                }
            }
        }
        Logistics.get().disableLeafNodeCache();
        this.bumpVersion();
    }

    public record Key(BlockCapability<?, ?> capability, @Nullable DyeColor colour) {
    }

    public record TrackedLeafNode(GlobalPos pos, BlockCapability<?, ?> capability) {
    }
}
