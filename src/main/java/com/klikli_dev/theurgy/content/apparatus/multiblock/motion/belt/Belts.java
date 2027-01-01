// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt;

import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * All drive belts and the relay topology of one server level. Stored in its own saved data, separate from the logistics
 * wires: breaking a logistics wire node never touches belts, and vice versa.
 * <p>
 * The topology is saved with the belts, so motion can pass through gearboxes and belts in unloaded chunks: it holds the
 * position of every gearbox, and the attached block of every pulley that has a belt. The attached block never changes
 * while its belts exist and gives the belt its wheel normal and obstruction exemption. The motion machine a pulley
 * serves is not saved: it is resolved live through {@link BeltRules#machineOf}, so an engine placed after its pulley
 * takes over its belts and removing the engine stops the motion without dropping the pulley. Both saved entries are
 * updated on place, remove and link, and reconciled with the loaded blocks by the safety sweep.
 * <p>
 * Changes bump {@link #version()}, so the motion groups are cached per version instead of being rebuilt every tick.
 * Belts are synced to clients through {@link BeltSync}.
 */
public class Belts extends SavedData {

    public static final String ID = "theurgy.belts";

    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * The attached block of one pulley that has a belt.
     */
    public record Host(BlockPos pulley, BlockPos host) {
        public static final Codec<Host> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("pulley").forGetter(Host::pulley),
                BlockPos.CODEC.fieldOf("host").forGetter(Host::host)
        ).apply(instance, Host::new));
    }

    public static final Codec<Belts> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Belt.CODEC.listOf().fieldOf("belts").forGetter(Belts::asList),
            Host.CODEC.listOf().optionalFieldOf("hosts", List.of()).forGetter(Belts::hostList),
            BlockPos.CODEC.listOf().optionalFieldOf("gearboxes", List.of()).forGetter(Belts::gearboxList)
    ).apply(instance, Belts::new));

    private static final SavedDataType<Belts> TYPE = new SavedDataType<>(
            Identifier.parse(ID), () -> new Belts(List.of(), List.of(), List.of()), CODEC, DataFixTypes.LEVEL);

    /**
     * Ticks over which the safety sweep visits every belt once, see {@link #sweepTick(LevelReader)}.
     */
    public static final int SWEEP_PERIOD_TICKS = 100;

    private final Set<Belt> belts = new ObjectOpenHashSet<>();
    private final Map<BlockPos, Set<Belt>> byEndpoint = new HashMap<>();
    /**
     * The attached block of each pulley that has a belt. A pulley's attached block never changes while its belts exist.
     */
    private final Map<BlockPos, BlockPos> hosts = new HashMap<>();
    /**
     * Belts by every cell their line and strands pass, keyed by {@link BlockPos#asLong()}. Kept in sync on add, remove and
     * load, so a block change finds its belts without scanning all of them.
     */
    private final Long2ObjectOpenHashMap<Set<Belt>> byCell = new Long2ObjectOpenHashMap<>();
    /**
     * The cells of each indexed belt, computed once with the belt's axis when it is indexed, so removal unindexes exactly
     * the cells that were indexed.
     */
    private final Map<Belt, BeltRules.Cells> cellsByBelt = new HashMap<>();
    /**
     * Positions of all gearboxes, whether or not they carry pulleys: gearboxes touching face to face join into one relay.
     */
    private final Set<BlockPos> gearboxes = new HashSet<>();
    /**
     * Belts a block change touched since the last server tick. They are judged at the end of the tick, never inside the
     * event that marked them.
     */
    private final Set<Belt> dirty = new ObjectOpenHashSet<>();
    /**
     * Belts in sweep order, mapped to the {@link #sweepTicks} at which they are next due. Maintained incrementally on
     * add, remove and sweep in non-decreasing due-tick order, so a belt added mid-pass enters the tail and is still
     * visited within {@link #SWEEP_PERIOD_TICKS} active sweep ticks.
     */
    private final LinkedHashMap<Belt, Long> sweepQueue = new LinkedHashMap<>();
    private long sweepTicks = 0;
    private long lastReconcileTick = -SWEEP_PERIOD_TICKS;
    private boolean sweepEnabled = true;
    private long version = 0;

    private Belts(List<Belt> initial, List<Host> hostEntries, List<BlockPos> gearboxEntries) {
        for (Host host : hostEntries) {
            this.hosts.put(host.pulley(), host.host());
        }
        this.gearboxes.addAll(gearboxEntries);
        for (Belt belt : initial) {
            Vec3 axis = this.axisIfKnown(belt);
            if (axis == null) {
                //saved without its hosts: the belt cannot be placed on its wheels, so it is dropped rather than crashing the load
                LOGGER.warn("Dropping drive belt {} that was saved without its pulley hosts", belt);
                continue;
            }
            this.index(belt, axis);
        }
    }

    public static Belts get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    private List<Belt> asList() {
        return new ArrayList<>(this.belts);
    }

    private List<Host> hostList() {
        List<Host> result = new ArrayList<>(this.hosts.size());
        for (Map.Entry<BlockPos, BlockPos> entry : this.hosts.entrySet()) {
            result.add(new Host(entry.getKey(), entry.getValue()));
        }
        return result;
    }

    private List<BlockPos> gearboxList() {
        return new ArrayList<>(this.gearboxes);
    }

    /**
     * @return the host of a pulley that has a belt, or null if the pulley has no belt
     */
    public @Nullable BlockPos hostOf(BlockPos pulley) {
        return this.hosts.get(pulley);
    }

    /**
     * @return the direction from the host of an endpoint to the endpoint, see {@link BeltRules#normal}, or null if the
     * endpoint has no known host
     */
    public @Nullable Direction normalOf(BlockPos pulley) {
        BlockPos host = this.hosts.get(pulley);
        return host == null ? null : BeltRules.normal(pulley, host);
    }

    /**
     * @return the shared wheel axis of a belt, from the saved hosts alone, or null if an end has no known host
     */
    public @Nullable Vec3 axisOf(Belt belt) {
        return this.axisIfKnown(belt);
    }

    private @Nullable Vec3 axisIfKnown(Belt belt) {
        Direction normalA = this.normalOf(belt.first());
        Direction normalB = this.normalOf(belt.second());
        if (normalA == null || normalB == null) {
            return null;
        }
        return BeltRules.axisOf(belt, normalA, normalB);
    }

    private void index(Belt belt, Vec3 axis) {
        this.belts.add(belt);
        this.byEndpoint.computeIfAbsent(belt.first(), pos -> new ObjectOpenHashSet<>()).add(belt);
        this.byEndpoint.computeIfAbsent(belt.second(), pos -> new ObjectOpenHashSet<>()).add(belt);
        BeltRules.Cells cells = BeltRules.cellsOf(belt, axis);
        this.cellsByBelt.put(belt, cells);
        for (BlockPos cell : cells.all()) {
            this.byCell.computeIfAbsent(cell.asLong(), key -> new ObjectOpenHashSet<>()).add(belt);
        }
        this.sweepQueue.put(belt, this.sweepTicks + SWEEP_PERIOD_TICKS);
    }

    private void unindexCells(Belt belt, Set<BlockPos> cells) {
        for (BlockPos cell : cells) {
            Set<Belt> set = this.byCell.get(cell.asLong());
            if (set != null) {
                set.remove(belt);
                if (set.isEmpty()) {
                    this.byCell.remove(cell.asLong());
                }
            }
        }
    }

    /**
     * @return the belts whose line or strands pass through {@code cell}, read-only view
     */
    public Set<Belt> through(BlockPos cell) {
        Set<Belt> set = this.byCell.get(cell.asLong());
        return set == null ? Collections.emptySet() : Collections.unmodifiableSet(set);
    }

    /**
     * Marks the belts whose line or strands pass through a changed block. Called by the neighbour notify event, so it must
     * not allocate when no belt is there.
     */
    public void markDirty(BlockPos cell) {
        if (this.byCell.isEmpty()) {
            return;
        }
        Set<Belt> set = this.byCell.get(cell.asLong());
        if (set != null) {
            this.dirty.addAll(set);
        }
    }

    /**
     * @return the belts marked since the last call, and forgets them
     */
    public List<Belt> takeDirty() {
        if (this.dirty.isEmpty()) {
            return List.of();
        }
        List<Belt> result = new ArrayList<>(this.dirty);
        this.dirty.clear();
        return result;
    }

    /**
     * Enables or disables the slow safety sweep. Tests disable it so that only the block change event can break a belt.
     */
    public void setSweepEnabled(boolean enabled) {
        this.sweepEnabled = enabled;
    }

    /**
     * Starts the tick of the safety sweep and returns how many belts it checks this tick. Belts are kept in FIFO order
     * with a due tick of {@link #SWEEP_PERIOD_TICKS} after they were added or last checked, and work is spread evenly
     * across the period. Any belts that reach their due tick (for example after other belts are removed) are included so
     * no belt waits longer than one period of active sweep ticks. The gearboxes are reconciled with the loaded world at
     * most once per period. Returns 0 when the sweep is disabled or empty.
     */
    public int sweepTick(LevelReader level) {
        if (!this.sweepEnabled) {
            return 0;
        }
        long tick = this.sweepTicks;
        if (tick - this.lastReconcileTick >= SWEEP_PERIOD_TICKS) {
            this.reconcileGearboxes(level);
            this.lastReconcileTick = tick;
        }
        this.sweepTicks++;
        if (this.sweepQueue.isEmpty()) {
            return 0;
        }
        int evenBudget = Math.max(1, (this.sweepQueue.size() + SWEEP_PERIOD_TICKS - 1) / SWEEP_PERIOD_TICKS);
        int overdue = 0;
        for (Map.Entry<Belt, Long> entry : this.sweepQueue.entrySet()) {
            if (entry.getValue() > tick) {
                break;
            }
            overdue++;
        }
        return Math.min(this.sweepQueue.size(), Math.max(evenBudget, overdue));
    }

    /**
     * @return the next belt to sweep, moving it to the back of the queue with a new due tick one period from now, or
     * null when no belts remain
     */
    public @Nullable Belt nextSweep() {
        Iterator<Map.Entry<Belt, Long>> iterator = this.sweepQueue.entrySet().iterator();
        if (!iterator.hasNext()) {
            return null;
        }
        Belt belt = iterator.next().getKey();
        iterator.remove();
        this.sweepQueue.put(belt, this.sweepTicks - 1 + SWEEP_PERIOD_TICKS);
        return belt;
    }

    /**
     * @return all belts, read-only view
     */
    public Set<Belt> all() {
        return Collections.unmodifiableSet(this.belts);
    }

    /**
     * @return the positions of all gearboxes, read-only view
     */
    public Set<BlockPos> gearboxes() {
        return Collections.unmodifiableSet(this.gearboxes);
    }

    public boolean isGearbox(BlockPos pos) {
        return this.gearboxes.contains(pos);
    }

    /**
     * The relay of a gearbox from the saved topology: the gearboxes that touch it face to face, found by walking only through
     * saved gearboxes, so no block is read. The start is always included, saved or not.
     *
     * @param limit the most gearboxes the walk collects
     * @return the relay, including the start
     */
    public Set<BlockPos> gearboxRelay(BlockPos start, int limit) {
        Set<BlockPos> relay = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        relay.add(start);
        queue.add(start);
        while (!queue.isEmpty() && relay.size() < limit) {
            BlockPos current = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (!relay.contains(next) && this.gearboxes.contains(next)) {
                    relay.add(next);
                    queue.add(next);
                }
            }
        }
        return relay;
    }

    /**
     * @return the saved pulleys that carry a belt and whose host, or the root host of their pulley stack, is one of the
     * given hosts
     */
    public List<BlockPos> pulleysOn(Collection<BlockPos> hostPositions) {
        List<BlockPos> result = new ArrayList<>();
        for (BlockPos pulley : this.byEndpoint.keySet()) {
            BlockPos current = pulley;
            for (int depth = 0; depth < 8; depth++) {
                BlockPos host = current == null ? null : this.hosts.get(current);
                if (host == null) {
                    break;
                }
                if (hostPositions.contains(host)) {
                    result.add(pulley);
                    break;
                }
                current = this.hosts.containsKey(host) ? host : null;
            }
        }
        return result;
    }

    /**
     * @return the belts touching {@code pos}, read-only view. Copy it before changing belts while iterating.
     */
    public Set<Belt> at(BlockPos pos) {
        return Collections.unmodifiableSet(this.byEndpoint.getOrDefault(pos, Collections.emptySet()));
    }

    public int count(BlockPos pos) {
        return this.byEndpoint.getOrDefault(pos, Collections.emptySet()).size();
    }

    public boolean contains(Belt belt) {
        return this.belts.contains(belt);
    }

    /**
     * @return a monotonic counter, bumped on every change of the belts or the topology. Used to cache derived data.
     */
    public long version() {
        return this.version;
    }

    /**
     * Records a gearbox placed in the level. Its pulleys are placed separately, see {@link GearboxBlock}.
     */
    public boolean addGearbox(BlockPos pos) {
        if (!this.gearboxes.add(pos.immutable())) {
            return false;
        }
        this.version++;
        this.setDirty();
        return true;
    }

    /**
     * Forgets a gearbox that was removed from the level.
     */
    public boolean removeGearbox(BlockPos pos) {
        if (!this.gearboxes.remove(pos)) {
            return false;
        }
        this.version++;
        this.setDirty();
        return true;
    }

    /**
     * Reconciles the saved gearboxes with the loaded chunks, once per sweep pass. Forgets a gearbox whose chunk is loaded
     * and whose block is gone, which catches a removal that sent no event. Learns the gearboxes that are missing from the
     * saved set: the gearboxes that carry a belted pulley, and every gearbox that touches a known one, found by walking
     * face to face through loaded gearboxes.
     */
    public void reconcileGearboxes(LevelReader level) {
        for (BlockPos pos : List.copyOf(this.gearboxes)) {
            if (level.hasChunkAt(pos) && !(level.getBlockState(pos).getBlock() instanceof GearboxBlock)) {
                this.removeGearbox(pos);
            }
        }
        Deque<BlockPos> queue = new ArrayDeque<>(this.gearboxes);
        queue.addAll(this.hosts.values());
        Set<BlockPos> visited = new HashSet<>();
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            if (!visited.add(pos) || !level.hasChunkAt(pos) || !(level.getBlockState(pos).getBlock() instanceof GearboxBlock)) {
                continue;
            }
            this.addGearbox(pos);
            for (Direction direction : Direction.values()) {
                queue.add(pos.relative(direction));
            }
        }
    }

    /**
     * Adds a belt and syncs it to the players watching it. The hosts of both endpoints are learned from the loaded
     * pulleys, so the belt must be linked while its endpoints are loaded. Does not validate the belt, see
     * {@link BeltRules#validate}.
     *
     * @return true if the belt was added
     */
    public boolean add(ServerLevel level, Belt belt) {
        if (this.belts.contains(belt)) {
            return false;
        }
        BlockPos hostA = this.hostFor(level, belt.first());
        BlockPos hostB = this.hostFor(level, belt.second());
        if (hostA == null || hostB == null) {
            return false;
        }
        this.hosts.put(belt.first(), hostA);
        this.hosts.put(belt.second(), hostB);
        this.rememberHostChain(level, belt.first());
        this.rememberHostChain(level, belt.second());
        Vec3 axis = this.axisIfKnown(belt);
        if (axis == null) {
            return false;
        }
        this.index(belt, axis);
        this.version++;
        this.setDirty();
        BeltSync.get().sendAdd(level, belt);
        return true;
    }

    /**
     * Saves the loaded hosts of the pulleys in a stack up to the root host, so the relay topology of a pulley stacked on
     * another pulley is known even when the chunks are not loaded.
     */
    private void rememberHostChain(ServerLevel level, BlockPos pulley) {
        BlockPos current = pulley;
        for (int depth = 0; depth < 8; depth++) {
            BlockPos host = this.hosts.get(current);
            if (host == null) {
                host = BeltRules.hostOf(level, current);
                if (host == null) {
                    return;
                }
                this.hosts.put(current, host);
            }
            if (!level.hasChunkAt(host) || !(level.getBlockState(host).getBlock() instanceof PulleyBlock)) {
                return;
            }
            current = host;
        }
    }

    private void pruneHosts() {
        Map<BlockPos, BlockPos> all = new HashMap<>(this.hosts);
        this.hosts.clear();
        for (BlockPos endpoint : this.byEndpoint.keySet()) {
            BlockPos current = endpoint;
            for (int depth = 0; depth < 8; depth++) {
                BlockPos host = all.get(current);
                if (host == null) {
                    break;
                }
                this.hosts.put(current, host);
                current = all.containsKey(host) ? host : null;
            }
        }
    }

    /**
     * @return the saved host of a pulley, or the host from the loaded world, or null if neither is known
     */
    private @Nullable BlockPos hostFor(ServerLevel level, BlockPos pulley) {
        BlockPos saved = this.hosts.get(pulley);
        return saved != null ? saved : BeltRules.hostOf(level, pulley);
    }

    /**
     * Removes a belt and syncs the removal to the players watching it.
     *
     * @return true if the belt existed
     */
    public boolean remove(ServerLevel level, Belt belt) {
        if (!this.belts.contains(belt)) {
            return false;
        }
        BeltRules.Cells cells = this.cellsByBelt.remove(belt);
        BeltSync.get().sendRemove(level, belt);
        this.belts.remove(belt);
        this.unindex(belt.first(), belt);
        this.unindex(belt.second(), belt);
        if (cells != null) {
            this.unindexCells(belt, cells.all());
        }
        this.sweepQueue.remove(belt);
        this.dirty.remove(belt);
        this.pruneHosts();
        this.version++;
        this.setDirty();
        return true;
    }

    private void unindex(BlockPos pos, Belt belt) {
        Set<Belt> set = this.byEndpoint.get(pos);
        if (set != null) {
            set.remove(belt);
            if (set.isEmpty()) {
                this.byEndpoint.remove(pos);
            }
        }
    }

    /**
     * Removes all belts touching {@code pos}.
     *
     * @return the removed belts, empty if there were none
     */
    public List<Belt> removeAt(ServerLevel level, BlockPos pos) {
        List<Belt> removed = new ArrayList<>(this.at(pos));
        for (Belt belt : removed) {
            this.remove(level, belt);
        }
        return removed;
    }
}
