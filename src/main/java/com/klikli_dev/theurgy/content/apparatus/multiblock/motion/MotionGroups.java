// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltSync;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belts;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.relay.MotionRelayBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.relay.MotionRelayBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.AbstractBeltEndpointBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.WeakHashMap;

/**
 * Motion groups: the drive belts of a level, joined with the power plants they reach.
 * <p>
 * A group is a set of belt endpoints, joined by belts, by motion relays and by plants: all endpoints whose hosts stand in
 * the same power plant (apparatus network) belong to one group, so a plant is one source of motion, whichever of its
 * engines carries the pulley. Every server tick, each level is ticked once, after all block entities ticked. Per level:
 * <ol>
 *     <li>Groups: the engines of the plants of each group, and its consumers and relays. Only engines in loaded, ticking
 *     chunks of complete plants that are not mixed with other machines.</li>
 *     <li>Demand: the sum of the demand of the consumers of the group. Only groups with an engine ask for motion.</li>
 *     <li>Distribution: every switched-on engine runs and burns its idle fuel. The demand is shared by the engines in
 *     proportion to their capacity, limited by the fuel each one can burn this tick; what one engine cannot cover is taken
 *     over by the others, up to their capacity. Each engine then burns its fuel for its share exactly once.</li>
 *     <li>Speed: {@code min(1, supply / demand)} is pushed to all consumers. Running engines turn at that ratio, or at
 *     full speed (1) without demand as soon as at least one engine runs. Pulleys, belts and relays turn at that ratio
 *     only along branches carrying power from a supplying engine to a demanding consumer, and stop (0) otherwise.</li>
 *     <li>Engines that belong to no group (no belt, or no valid plant) are settled after the groups, without demand, so every
 *     switched-on engine with a valid plant burns its idle fuel exactly once per tick.</li>
 * </ol>
 * Consumers, endpoints and relays that leave a group (belt cut, host gone, chunk not ticking) get ratio and flow zero on
 * the next tick, so they never keep a stale speed.
 */
public final class MotionGroups {

    /**
     * Ticks between two safety rescans of the plant cache, in case a change was not reported.
     */
    private static final int SAFETY_RESCAN_TICKS = 200;

    /**
     * Rounds of spreading demand that one engine could not cover over the engines with capacity left.
     */
    private static final int SHARE_ROUNDS = 8;

    private static final Map<LevelReader, State> STATES = new WeakHashMap<>();

    private MotionGroups() {
    }

    /**
     * Per-level cache and the state needed to zero consumers that drop out of a group.
     */
    private static final class State {
        private long version = -1;
        private long ticks;
        private Map<BlockPos, Set<BlockPos>> adjacency = Map.of();
        /**
         * The saved attached block of each belt endpoint, see {@link Belts#hostOf}. Used only for relay blocks; motion
         * machines are resolved live through {@link BeltRules#machineOf}.
         */
        private Map<BlockPos, BlockPos> hosts = Map.of();
        /**
         * Every relay block mapped to the key of its relay: relay blocks that are open towards each other share one key.
         */
        private Map<BlockPos, BlockPos> relays = Map.of();
        /**
         * The relay blocks of each relay key.
         */
        private Map<BlockPos, List<BlockPos>> relayMembers = Map.of();
        private final Map<BlockPos, MotionPool.Result> results = new HashMap<>();
        /**
         * Consumers of groups that have an engine, as of the current tick.
         */
        private final Set<BlockPos> connected = new HashSet<>();
        /**
         * Consumers, endpoints and relays of groups with at least one running engine, as of the current tick.
         */
        private final Set<BlockPos> running = new HashSet<>();
        /**
         * Consumers, endpoints and relays of groups whose engines are all switched off by redstone, as of the current tick.
         */
        private final Set<BlockPos> offByRedstone = new HashSet<>();
        /**
         * Engines that ticked since the last motion tick. Only these are settled, so an engine in an unloaded chunk is not.
         */
        private final Set<BlockPos> ticked = new HashSet<>();
        /**
         * Hand cranks that ticked since the last motion tick, for direct mounting on a consumer's drive socket.
         */
        private final Set<BlockPos> cranks = new HashSet<>();
        private final Map<BlockPos, CachedBranchFlow> branchCache = new HashMap<>();
        private final Map<Belt, Integer> syncedBeltFlows = new HashMap<>();
        private final Map<BlockPos, Integer> syncedRelayFlows = new HashMap<>();
        private final Map<BlockPos, Long> consumerHoldUntil = new HashMap<>();
        private Set<BlockPos> consumers = new HashSet<>();
        private Set<BlockPos> endpoints = new HashSet<>();
        private Set<BlockPos> relayBlocks = new HashSet<>();
    }

    /**
     * Cached result of {@link MotionFlow#activeEdges} for one group, keyed by its first endpoint. Recomputed only when
     * the belt topology, apparatus network cache, or the set of active sources/sinks changes.
     */
    private record CachedBranchFlow(long topologyVersion, long plantVersion, Set<Object> sources, Set<Object> sinks,
                                    Set<Belt> activeBelts, Set<BlockPos> activeEndpoints, Set<BlockPos> activeRelays) {
    }

    /**
     * A power plant as a node of the group graph, identified by its lowest part position.
     */
    private record PlantNode(BlockPos key) {
    }

    /**
     * A motion relay as a node of the group graph, identified by the lowest relay block position of the relay.
     */
    private record RelayNode(BlockPos key) {
    }

    /**
     * A motion consumer as its own leaf node of the branch flow graph, so consumers sharing an apparatus network do not
     * bridge flow into an idle sibling's branch.
     */
    private record ConsumerNode(BlockPos host) {
    }

    /**
     * A belt endpoint that belongs to neither a relay, a valid engine plant nor a motion consumer.
     */
    private record EndpointNode(BlockPos pos) {
    }

    /**
     * One engine of a group with the context of its plant.
     */
    private record EngineSource(BlockPos host, BlockPos plantKey, MotionEngine engine, MotionContext context) {
    }

    /**
     * One consumer of a group with the context of its plant.
     */
    private record ConsumerSource(BlockPos host, MotionConsumer consumer, MotionContext context) {
    }

    /**
     * Everything one group needs during one tick.
     */
    private record Group(List<BlockPos> endpoints, List<BlockPos> relays, List<EngineSource> engines,
                         List<ConsumerSource> consumers, Map<BlockPos, Object> endpointNodes) {
    }

    /**
     * The outcome of distributing the demand over engines.
     *
     * @param supply   the motion delivered in total
     * @param motion   the motion each engine delivers
     * @param runnable whether each engine runs this tick
     */
    private record Distribution(double supply, double[] motion, boolean[] runnable) {
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            tick(level);
        }
    }

    /**
     * Called by a steam, mercurial or hand crank engine every server tick it ticks. The motion tick settles the engines
     * that ticked.
     */
    public static void engineTicked(LevelReader level, BlockPos pos) {
        State state = STATES.computeIfAbsent(level, l -> new State());
        state.ticked.add(pos);
        if (level.getBlockEntity(pos) instanceof HandCrankBlockEntity) {
            state.cranks.add(pos.immutable());
        }
    }

    /**
     * Ticks all motion groups of the level once.
     */
    public static void tick(ServerLevel level) {
        State state = STATES.computeIfAbsent(level, l -> new State());
        Belts belts = Belts.get(level);
        if (state.version != belts.version()) {
            state.adjacency = adjacency(belts);
            state.hosts = hosts(belts, state.adjacency.keySet());
            state.relays = relays(belts.relays());
            state.relayMembers = relayMembers(state.relays);
            state.branchCache.clear();
            state.version = belts.version();
            MotionPlants.invalidate(level);
        }
        state.ticks++;
        if (state.ticks % SAFETY_RESCAN_TICKS == 0) {
            state.branchCache.clear();
            long now = state.ticks;
            state.consumerHoldUntil.values().removeIf(until -> until < now);
            MotionPlants.invalidate(level);
        }

        List<Group> groups = groups(level, state);
        addDirectCrankGroups(level, state, groups);

        //connectivity is known before demand, so a part can ask about it while it computes its demand
        state.connected.clear();
        state.running.clear();
        state.offByRedstone.clear();
        Set<BlockPos> consumers = new HashSet<>();
        Set<BlockPos> endpoints = new HashSet<>();
        Set<BlockPos> relayBlocks = new HashSet<>();
        for (Group group : groups) {
            endpoints.addAll(group.endpoints());
            relayBlocks.addAll(group.relays());
            for (ConsumerSource consumer : group.consumers()) {
                consumers.add(consumer.host());
                if (!group.engines().isEmpty()) {
                    state.connected.add(consumer.host());
                }
            }
        }

        //phase 1: demand of the consumers, per group with an engine (visual holds never affect demand or fuel burn)
        List<Double> demands = new ArrayList<>(groups.size());
        List<Set<BlockPos>> visualConsumers = new ArrayList<>(groups.size());
        for (Group group : groups) {
            double demand = 0;
            Set<BlockPos> visual = new HashSet<>();
            if (!group.engines().isEmpty()) {
                for (ConsumerSource consumer : group.consumers()) {
                    double consumerDemand = Math.max(0, consumer.consumer().getMotionDemand(consumer.context()));
                    demand += consumerDemand;
                    boolean activeNow = consumerDemand > MotionPool.Result.DEMAND_EPSILON
                            || consumer.consumer().keepsBranchRunning(consumer.context());
                    if (activeNow) {
                        state.consumerHoldUntil.put(consumer.host(), state.ticks + MotionConstants.BRANCH_HOLD_TICKS);
                        visual.add(consumer.host());
                    } else {
                        Long holdUntil = state.consumerHoldUntil.get(consumer.host());
                        if (holdUntil != null && state.ticks <= holdUntil) {
                            visual.add(consumer.host());
                        } else if (holdUntil != null) {
                            state.consumerHoldUntil.remove(consumer.host());
                        }
                    }
                }
            }
            demands.add(demand);
            visualConsumers.add(visual);
        }

        //phase 2: distribution per group, speed and results
        Map<BlockPos, MotionPool.Result> results = new HashMap<>();
        Set<BlockPos> handled = new HashSet<>();
        Map<Belt, Integer> desiredBeltFlows = new HashMap<>();
        Map<BlockPos, Integer> desiredRelayFlows = new HashMap<>();
        for (int i = 0; i < groups.size(); i++) {
            Group group = groups.get(i);
            if (group.engines().isEmpty()) {
                zeroGroup(level, group);
                continue;
            }
            double demand = demands.get(i);
            settle(level, state, group, demand, visualConsumers.get(i), results, handled, desiredBeltFlows, desiredRelayFlows);
        }

        //phase 3: engines that belong to no group run without demand
        settleLoneEngines(level, state, handled, results);

        //zero everything that dropped out of a group since the last tick
        for (BlockPos pos : state.consumers) {
            if (!consumers.contains(pos)) {
                state.consumerHoldUntil.remove(pos);
                setRatio(level, pos, 0);
            }
        }
        for (BlockPos pos : state.endpoints) {
            if (!endpoints.contains(pos)) {
                setEndpointFlow(level, pos, 0);
            }
        }
        for (BlockPos pos : state.relayBlocks) {
            if (!relayBlocks.contains(pos)) {
                setRelayFlow(level, pos, 0);
            }
        }

        //send one batched packet per watching player containing only belts and relays whose quantized flow changed
        Map<Belt, Integer> changedBelts = diffFlows(state.syncedBeltFlows, desiredBeltFlows);
        Map<BlockPos, Integer> changedRelays = diffFlows(state.syncedRelayFlows, desiredRelayFlows);
        if (!changedBelts.isEmpty() || !changedRelays.isEmpty()) {
            BeltSync.get().sendMotionFlows(level, changedBelts, changedRelays);
        }

        state.consumers = consumers;
        state.endpoints = endpoints;
        state.relayBlocks = relayBlocks;
        state.results.clear();
        state.results.putAll(results);
        state.ticked.clear();
    }

    private static <K> Map<K, Integer> diffFlows(Map<K, Integer> previous, Map<K, Integer> desired) {
        Map<K, Integer> changed = new HashMap<>();
        for (Map.Entry<K, Integer> entry : previous.entrySet()) {
            if (!desired.containsKey(entry.getKey())) {
                changed.put(entry.getKey(), 0);
            }
        }
        for (Map.Entry<K, Integer> entry : desired.entrySet()) {
            Integer old = previous.get(entry.getKey());
            if (old == null || !old.equals(entry.getValue())) {
                changed.put(entry.getKey(), entry.getValue());
            }
        }
        if (!changed.isEmpty()) {
            previous.clear();
            previous.putAll(desired);
        }
        return changed;
    }

    /**
     * Distributes the demand of a group over its engines, lets each engine burn its fuel once, and sets the ratio, the results
     * and the speed of the group.
     */
    private static void settle(ServerLevel level, State state, Group group, double demand, Set<BlockPos> visualConsumers,
                               Map<BlockPos, MotionPool.Result> results, Set<BlockPos> handled,
                               Map<Belt, Integer> desiredBeltFlows, Map<BlockPos, Integer> desiredRelayFlows) {
        List<EngineSource> engines = group.engines();
        Distribution distribution = distribute(engines, demand);
        apply(engines, distribution);
        for (EngineSource engine : engines) {
            handled.add(engine.host());
        }

        double ratio = MotionPool.ratio(demand, distribution.supply());
        MotionPool.Result result = new MotionPool.Result(demand, distribution.supply(), ratio);
        for (ConsumerSource consumer : group.consumers()) {
            consumer.consumer().setMotionRatio(ratio);
            results.put(consumer.host(), result);
        }
        for (EngineSource engine : engines) {
            results.put(engine.host(), result);
        }
        for (ConsumerSource consumer : group.consumers()) {
            results.putIfAbsent(consumer.host(), result);
        }
        for (BlockPos endpoint : group.endpoints()) {
            results.put(endpoint, result);
        }

        boolean anyRunning = false;
        for (boolean runs : distribution.runnable()) {
            if (runs) {
                anyRunning = true;
                break;
            }
        }

        //running engines turn at the ratio with demand or at full speed while idling
        double engineSpeed = demand > 0 ? ratio : (anyRunning ? 1 : 0);
        for (int i = 0; i < engines.size(); i++) {
            engines.get(i).engine().setSpeed(distribution.runnable()[i] ? engineSpeed : 0);
        }

        //pulleys, belts and relays turn along branches feeding demanding, operating, or recently-active consumers
        boolean hasDemand = demand > MotionPool.Result.DEMAND_EPSILON;
        double visualSpeed = hasDemand ? ratio : (anyRunning ? 1 : 0);
        Set<Belt> activeBelts = Set.of();
        Set<BlockPos> activeEndpoints = Set.of();
        Set<BlockPos> activeRelays = Set.of();
        if (visualSpeed > 0 && !visualConsumers.isEmpty() && !group.endpoints().isEmpty()) {
            Set<Object> sources = new HashSet<>();
            for (int i = 0; i < engines.size(); i++) {
                boolean activeEngine = hasDemand
                        ? distribution.motion()[i] > MotionPool.Result.DEMAND_EPSILON
                        : distribution.runnable()[i];
                if (activeEngine) {
                    sources.add(new PlantNode(engines.get(i).plantKey()));
                }
            }
            Set<Object> sinks = new HashSet<>();
            for (BlockPos consumer : visualConsumers) {
                sinks.add(new ConsumerNode(consumer));
            }
            CachedBranchFlow branch = resolveActiveBranch(level, state, group, sources, sinks);
            activeBelts = branch.activeBelts();
            activeEndpoints = branch.activeEndpoints();
            activeRelays = branch.activeRelays();
        }

        int flowPercent = MotionConstants.quantizeLoad(visualSpeed);
        if (flowPercent > 0) {
            for (Belt belt : activeBelts) {
                desiredBeltFlows.put(belt, flowPercent);
            }
        }
        for (BlockPos endpoint : group.endpoints()) {
            setEndpointFlow(level, endpoint, activeEndpoints.contains(endpoint) ? visualSpeed : 0);
        }
        for (BlockPos relayBlock : group.relays()) {
            BlockPos relay = state.relays.get(relayBlock);
            boolean active = relay != null && activeRelays.contains(relay);
            setRelayFlow(level, relayBlock, active ? visualSpeed : 0);
            if (active && flowPercent > 0) {
                desiredRelayFlows.put(relayBlock, flowPercent);
            }
        }

        if (anyRunning) {
            for (ConsumerSource consumer : group.consumers()) {
                state.running.add(consumer.host());
            }
            state.running.addAll(group.endpoints());
            state.running.addAll(group.relays());
        }

        if (engines.stream().allMatch(engine -> engine.engine().isSwitchedOff())) {
            for (ConsumerSource consumer : group.consumers()) {
                state.offByRedstone.add(consumer.host());
            }
            state.offByRedstone.addAll(group.endpoints());
            state.offByRedstone.addAll(group.relays());
        }
    }

    /**
     * A group without engines gives every consumer ratio zero, and its belts and relays stop.
     */
    private static void zeroGroup(ServerLevel level, Group group) {
        for (ConsumerSource consumer : group.consumers()) {
            setRatio(level, consumer.host(), 0);
        }
        for (BlockPos endpoint : group.endpoints()) {
            setEndpointFlow(level, endpoint, 0);
        }
        for (BlockPos relay : group.relays()) {
            setRelayFlow(level, relay, 0);
        }
    }

    /**
     * Settles the engines that ticked but belong to no group: their plant gets no demand, so they burn their idle fuel, or
     * stop if the plant is not valid.
     */
    private static void settleLoneEngines(ServerLevel level, State state, Set<BlockPos> handled, Map<BlockPos, MotionPool.Result> results) {
        List<BlockPos> ticked = new ArrayList<>(state.ticked);
        ticked.sort(Comparator.naturalOrder());
        Set<BlockPos> plantsDone = new HashSet<>();
        for (BlockPos pos : ticked) {
            if (handled.contains(pos) || !level.isPositionEntityTicking(pos) || !(level.getBlockEntity(pos) instanceof MotionEngine)) {
                continue;
            }
            ApparatusNetwork plant = MotionPlants.of(level, pos);
            BlockPos key = plantKey(plant);
            if (key == null || !plantsDone.add(key)) {
                continue;
            }
            MotionContext context = new MotionContext(level, plant);
            List<EngineSource> engines = new ArrayList<>();
            if (plant.isComplete() && !plant.hasMixedMachines()) {
                List<BlockPos> parts = new ArrayList<>(plant.getParts());
                parts.sort(Comparator.naturalOrder());
                for (BlockPos part : parts) {
                    if (level.isPositionEntityTicking(part) && level.getBlockEntity(part) instanceof MotionEngine engine) {
                        engines.add(new EngineSource(part, key, engine, context));
                    }
                }
            } else {
                List<BlockPos> parts = new ArrayList<>(plant.getParts());
                for (BlockPos part : parts) {
                    if (level.isPositionEntityTicking(part) && level.getBlockEntity(part) instanceof MotionEngine engine) {
                        engine.stopMotion();
                        handled.add(part);
                    }
                }
                continue;
            }
            Distribution distribution = distribute(engines, 0);
            apply(engines, distribution);
            MotionPool.Result result = new MotionPool.Result(0, distribution.supply(), 1);
            for (int i = 0; i < engines.size(); i++) {
                EngineSource engine = engines.get(i);
                engine.engine().setSpeed(distribution.runnable()[i] ? 1 : 0);
                handled.add(engine.host());
                results.put(engine.host(), result);
            }
        }
    }

    /**
     * Shares the demand over the engines. Each engine can give at most what its fuel covers this tick, given the fuel already
     * reserved by the engines before it in the same fuel pool, so the pool is never burned twice. The demand is shared in
     * proportion to the capacity; an engine that cannot cover its share hands the rest to the others.
     */
    private static Distribution distribute(List<EngineSource> engines, double demand) {
        int count = engines.size();
        double[] capacity = new double[count];
        double[] max = new double[count];
        boolean[] runnable = new boolean[count];
        boolean[] stored = new boolean[count];
        double[] motion = new double[count];
        Map<Object, Double> pools = new HashMap<>();
        Object[] poolOf = new Object[count];
        double[] fullRate = new double[count];
        //pass 1: reserve idle fuel so every engine sharing a pool that can idle runs before any claims full load
        for (int i = 0; i < count; i++) {
            EngineSource source = engines.get(i);
            MotionEngine engine = source.engine();
            capacity[i] = engine.getMotionCapacity();
            stored[i] = engine.usesStoredWork();
            if (stored[i]) {
                continue;
            }
            Object pool = engine.getFuelPool(source.context());
            if (pool == null || engine.isSwitchedOff()) {
                continue;
            }
            double fuel = pools.computeIfAbsent(pool, key -> engine.getAvailableFuel(source.context()));
            double full = engine.getFullFuelRate();
            double idle = full * MotionConstants.ENGINE_IDLE_FRACTION;
            if (full <= 0 || fuel + 1e-9 < idle) {
                continue;
            }
            runnable[i] = true;
            poolOf[i] = pool;
            fullRate[i] = full;
            pools.put(pool, Math.max(0, fuel - idle));
        }

        //pass 2: share each pool's remaining fuel proportionally to variable rate across its runnable engines
        Map<Object, Double> variableNeed = new HashMap<>();
        for (int i = 0; i < count; i++) {
            if (runnable[i] && !stored[i]) {
                variableNeed.merge(poolOf[i], fullRate[i] * (1 - MotionConstants.ENGINE_IDLE_FRACTION), Double::sum);
            }
        }
        for (int i = 0; i < count; i++) {
            if (stored[i]) {
                EngineSource source = engines.get(i);
                if (source.engine().isSwitchedOff()) {
                    continue;
                }
                double available = Math.min(capacity[i], Math.max(0, source.engine().getAvailableMotion(source.context())));
                max[i] = available;
                runnable[i] = available > 1e-9;
                continue;
            }
            if (runnable[i]) {
                double need = variableNeed.get(poolOf[i]);
                double load = need <= 0 ? 1 : Math.min(1, pools.get(poolOf[i]) / need);
                max[i] = capacity[i] * load;
            }
        }

        double left = Math.min(Math.max(0, demand), sum(max));
        //fuel engines first, so a stored-work crank is not drained needlessly while an engine can cover the demand
        left = allocate(count, capacity, max, runnable, stored, motion, left, false);
        left = allocate(count, capacity, max, runnable, stored, motion, left, true);

        double supply = 0;
        for (int i = 0; i < count; i++) {
            supply += motion[i];
        }
        return new Distribution(supply, motion, runnable);
    }

    private static double allocate(int count, double[] capacity, double[] max, boolean[] runnable, boolean[] stored,
                                   double[] motion, double left, boolean storedPass) {
        for (int round = 0; round < SHARE_ROUNDS && left > 1e-9; round++) {
            double weight = 0;
            for (int i = 0; i < count; i++) {
                if (runnable[i] && stored[i] == storedPass && motion[i] < max[i] - 1e-9) {
                    weight += capacity[i];
                }
            }
            if (weight <= 0) {
                break;
            }
            double spent = 0;
            for (int i = 0; i < count; i++) {
                if (runnable[i] && stored[i] == storedPass && motion[i] < max[i] - 1e-9) {
                    double add = Math.min(left * capacity[i] / weight, max[i] - motion[i]);
                    motion[i] += add;
                    spent += add;
                }
            }
            left -= spent;
            if (spent <= 1e-12) {
                break;
            }
        }
        return left;
    }

    /**
     * Each engine provides its share and burns its fuel for it, or stops if it cannot run.
     */
    private static void apply(List<EngineSource> engines, Distribution distribution) {
        for (int i = 0; i < engines.size(); i++) {
            EngineSource source = engines.get(i);
            if (distribution.runnable()[i]) {
                source.engine().provideMotion(source.context(), distribution.motion()[i]);
            } else {
                source.engine().stopMotion();
            }
        }
    }

    private static double sum(double[] values) {
        double total = 0;
        for (double value : values) {
            total += value;
        }
        return total;
    }

    /**
     * Joins the endpoints of the belts with the plants of their hosts and groups them.
     */
    private static List<Group> groups(ServerLevel level, State state) {
        Map<Object, Object> parent = new HashMap<>();
        List<BlockPos> endpoints = new ArrayList<>(state.adjacency.keySet());
        endpoints.sort(Comparator.naturalOrder());

        for (BlockPos endpoint : endpoints) {
            find(parent, endpoint);
            for (BlockPos next : state.adjacency.get(endpoint)) {
                union(parent, endpoint, next);
            }
        }

        //a pulley on a relay block joins the relay. The relay is known from the saved topology, so this needs no
        //loaded chunk, and a pulley on an unloaded relay still passes motion
        for (BlockPos endpoint : endpoints) {
            BlockPos relay = relayOf(state, endpoint);
            if (relay != null) {
                union(parent, endpoint, new RelayNode(relay));
            }
        }

        //the motion machine of an endpoint joins its plant, if the plant is complete and its chunk ticks. The machine
        //is resolved from the attached block, so a pulley on the mercurial engine pedestal joins the plant of the engine
        //above it, and joins nothing while no engine stands there
        Map<BlockPos, BlockPos> machineOf = new HashMap<>();
        Map<BlockPos, BlockPos> plantKeyOf = new HashMap<>();
        Map<BlockPos, ApparatusNetwork> plants = new HashMap<>();
        for (BlockPos endpoint : endpoints) {
            if (relayOf(state, endpoint) != null) {
                continue;
            }
            BlockPos machine = BeltRules.machineOf(level, endpoint);
            if (machine == null || !level.isPositionEntityTicking(machine)) {
                continue;
            }
            BlockEntity machineEntity = level.getBlockEntity(machine);
            if (!(machineEntity instanceof MotionEngine) && !(machineEntity instanceof MotionConsumer)) {
                continue;
            }
            ApparatusNetwork plant = MotionPlants.of(level, machine);
            BlockPos key = plantKey(plant);
            if (!plant.isComplete() || key == null) {
                continue;
            }
            plants.putIfAbsent(key, plant);
            machineOf.put(endpoint, machine);
            plantKeyOf.put(endpoint, key);
            union(parent, endpoint, new PlantNode(key));
        }

        //collect the groups in the order of their first endpoint
        Map<Object, List<BlockPos>> endpointsByRoot = new LinkedHashMap<>();
        for (BlockPos endpoint : endpoints) {
            endpointsByRoot.computeIfAbsent(find(parent, endpoint), root -> new ArrayList<>()).add(endpoint);
        }

        Map<BlockPos, MotionContext> contexts = new HashMap<>();
        List<Group> groups = new ArrayList<>(endpointsByRoot.size());
        for (List<BlockPos> groupEndpoints : endpointsByRoot.values()) {
            Set<BlockPos> plantKeys = new TreeSet<>();
            Set<BlockPos> relays = new TreeSet<>();
            for (BlockPos endpoint : groupEndpoints) {
                if (plantKeyOf.containsKey(endpoint)) {
                    plantKeys.add(plantKeyOf.get(endpoint));
                }
                BlockPos relay = relayOf(state, endpoint);
                if (relay != null) {
                    relays.add(relay);
                }
            }

            List<BlockPos> relayBlocks = new ArrayList<>();
            for (BlockPos relay : relays) {
                relayBlocks.addAll(state.relayMembers.getOrDefault(relay, List.of()));
            }

            List<EngineSource> engines = new ArrayList<>();
            for (BlockPos key : plantKeys) {
                ApparatusNetwork plant = plants.get(key);
                if (plant.hasMixedMachines()) {
                    //an engine sharing its pipes with another machine is invalid and supplies nothing
                    continue;
                }
                MotionContext context = contexts.computeIfAbsent(key, k -> new MotionContext(level, plant));
                List<BlockPos> parts = new ArrayList<>(plant.getParts());
                parts.sort(Comparator.naturalOrder());
                for (BlockPos part : parts) {
                    if (level.isPositionEntityTicking(part) && level.getBlockEntity(part) instanceof MotionEngine engine) {
                        engines.add(new EngineSource(part, key, engine, context));
                    }
                }
            }

            Map<BlockPos, ConsumerSource> consumers = new LinkedHashMap<>();
            for (BlockPos endpoint : groupEndpoints) {
                BlockPos machine = machineOf.get(endpoint);
                if (machine == null || consumers.containsKey(machine)) {
                    continue;
                }
                if (level.getBlockEntity(machine) instanceof MotionConsumer consumer) {
                    MotionContext context = contexts.computeIfAbsent(plantKeyOf.get(endpoint),
                            k -> new MotionContext(level, plants.get(k)));
                    consumers.put(machine, new ConsumerSource(machine, consumer, context));
                }
            }

            Map<BlockPos, Object> nodeOf = new HashMap<>();
            for (BlockPos endpoint : groupEndpoints) {
                BlockPos relay = relayOf(state, endpoint);
                if (relay != null) {
                    nodeOf.put(endpoint, new RelayNode(relay));
                    continue;
                }
                BlockPos machine = machineOf.get(endpoint);
                BlockPos key = plantKeyOf.get(endpoint);
                if (machine != null && key != null) {
                    BlockEntity entity = level.getBlockEntity(machine);
                    if (entity instanceof MotionEngine && !plants.get(key).hasMixedMachines()) {
                        nodeOf.put(endpoint, new PlantNode(key));
                        continue;
                    }
                    if (entity instanceof MotionConsumer) {
                        nodeOf.put(endpoint, new ConsumerNode(machine));
                        continue;
                    }
                }
                nodeOf.put(endpoint, new EndpointNode(endpoint));
            }

            groups.add(new Group(groupEndpoints, relayBlocks, engines, new ArrayList<>(consumers.values()), nodeOf));
        }
        return groups;
    }

    /**
     * Adds groups for Hand Cranks mounted directly on a consumer's drive socket (no pulley). If the crank already
     * belongs to a belt group through a pulley on its back, the directly driven consumer is added to that group instead,
     * so one crank's stored work is shared by all the work in that group.
     */
    private static void addDirectCrankGroups(ServerLevel level, State state, List<Group> groups) {
        if (state.cranks.isEmpty()) {
            return;
        }
        Map<BlockPos, List<BlockPos>> cranksByConsumer = new TreeMap<>();
        state.cranks.removeIf(crankPos -> {
            if (!level.hasChunkAt(crankPos)) {
                return true;
            }
            if (!(level.getBlockEntity(crankPos) instanceof HandCrankBlockEntity)) {
                return true;
            }
            BlockState crankState = level.getBlockState(crankPos);
            if (!(crankState.getBlock() instanceof HandCrankBlock)) {
                return true;
            }
            BlockPos hostPos = crankPos.relative(crankState.getValue(HandCrankBlock.FACING));
            if (!level.hasChunkAt(hostPos) || !(level.getBlockEntity(hostPos) instanceof MotionConsumer)) {
                return false;
            }
            cranksByConsumer.computeIfAbsent(hostPos, key -> new ArrayList<>()).add(crankPos);
            return false;
        });

        for (Map.Entry<BlockPos, List<BlockPos>> entry : cranksByConsumer.entrySet()) {
            BlockPos consumerPos = entry.getKey();
            List<BlockPos> crankPositions = entry.getValue();
            crankPositions.sort(Comparator.naturalOrder());
            if (!(level.getBlockEntity(consumerPos) instanceof MotionConsumer consumer)) {
                continue;
            }
            ApparatusNetwork consumerNetwork = MotionPlants.of(level, consumerPos);
            if (!consumerNetwork.isComplete()) {
                continue;
            }
            MotionContext consumerContext = new MotionContext(level, consumerNetwork);
            List<EngineSource> engines = new ArrayList<>();
            for (BlockPos crankPos : crankPositions) {
                if (!(level.getBlockEntity(crankPos) instanceof HandCrankBlockEntity crank)) {
                    continue;
                }
                ApparatusNetwork crankNetwork = MotionPlants.of(level, crankPos);
                if (!crankNetwork.isComplete()) {
                    continue;
                }
                BlockPos crankKey = plantKey(crankNetwork);
                if (crankKey == null) {
                    continue;
                }
                engines.add(new EngineSource(crankPos, crankKey, crank, new MotionContext(level, crankNetwork)));
            }
            if (engines.isEmpty()) {
                continue;
            }

            int target = -1;
            for (int i = 0; i < groups.size(); i++) {
                Group group = groups.get(i);
                boolean hasCrank = group.engines().stream().anyMatch(engine -> crankPositions.contains(engine.host()));
                boolean drivesConsumer = group.consumers().stream().anyMatch(c -> c.host().equals(consumerPos));
                if (hasCrank || drivesConsumer) {
                    target = i;
                    break;
                }
            }
            if (target < 0) {
                groups.add(new Group(List.of(), List.of(), engines,
                        List.of(new ConsumerSource(consumerPos, consumer, consumerContext)), Map.of()));
                continue;
            }

            Group existing = groups.get(target);
            List<EngineSource> newEngines = new ArrayList<>(existing.engines());
            for (EngineSource engine : engines) {
                if (newEngines.stream().noneMatch(e -> e.host().equals(engine.host()))) {
                    newEngines.add(engine);
                }
            }
            List<ConsumerSource> newConsumers = new ArrayList<>(existing.consumers());
            if (newConsumers.stream().noneMatch(c -> c.host().equals(consumerPos))) {
                newConsumers.add(new ConsumerSource(consumerPos, consumer, consumerContext));
            }
            groups.set(target, new Group(existing.endpoints(), existing.relays(), newEngines, newConsumers,
                    existing.endpointNodes()));
        }
    }

    private static CachedBranchFlow resolveActiveBranch(ServerLevel level, State state, Group group,
                                                        Set<Object> sources, Set<Object> sinks) {
        BlockPos cacheKey = group.endpoints().getFirst();
        long plantVersion = MotionPlants.version(level);
        CachedBranchFlow cached = state.branchCache.get(cacheKey);
        if (cached != null
                && cached.topologyVersion() == state.version
                && cached.plantVersion() == plantVersion
                && cached.sources().equals(sources)
                && cached.sinks().equals(sinks)) {
            return cached;
        }

        Map<BlockPos, Object> nodeOf = group.endpointNodes();
        List<MotionFlow.Edge<Belt>> edges = new ArrayList<>();
        for (BlockPos endpoint : group.endpoints()) {
            for (BlockPos neighbor : state.adjacency.getOrDefault(endpoint, Set.of())) {
                if (endpoint.compareTo(neighbor) < 0) {
                    edges.add(new MotionFlow.Edge<>(nodeOf.get(endpoint), nodeOf.get(neighbor), new Belt(endpoint, neighbor)));
                }
            }
        }

        Set<Belt> activeBelts = MotionFlow.activeEdges(edges, sources, sinks);
        Set<BlockPos> activeEndpoints = new HashSet<>();
        Set<BlockPos> activeRelays = new HashSet<>();
        for (Belt belt : activeBelts) {
            activeEndpoints.add(belt.first());
            activeEndpoints.add(belt.second());
            BlockPos relayFirst = relayOf(state, belt.first());
            if (relayFirst != null) {
                activeRelays.add(relayFirst);
            }
            BlockPos relaySecond = relayOf(state, belt.second());
            if (relaySecond != null) {
                activeRelays.add(relaySecond);
            }
        }

        CachedBranchFlow computed = new CachedBranchFlow(state.version, plantVersion,
                Set.copyOf(sources), Set.copyOf(sinks),
                Set.copyOf(activeBelts), Set.copyOf(activeEndpoints), Set.copyOf(activeRelays));
        state.branchCache.put(cacheKey, computed);
        return computed;
    }

    /**
     * @return the lowest part position of the plant, or null for a plant without parts
     */
    private static @Nullable BlockPos plantKey(ApparatusNetwork plant) {
        BlockPos lowest = null;
        for (BlockPos part : plant.getParts()) {
            if (lowest == null || part.compareTo(lowest) < 0) {
                lowest = part;
            }
        }
        return lowest;
    }

    private static Object find(Map<Object, Object> parent, Object node) {
        parent.putIfAbsent(node, node);
        Object root = node;
        while (!parent.get(root).equals(root)) {
            root = parent.get(root);
        }
        //path compression
        Object current = node;
        while (!current.equals(root)) {
            Object next = parent.get(current);
            parent.put(current, root);
            current = next;
        }
        return root;
    }

    private static void union(Map<Object, Object> parent, Object a, Object b) {
        Object rootA = find(parent, a);
        Object rootB = find(parent, b);
        if (!rootA.equals(rootB)) {
            parent.put(rootA, rootB);
        }
    }

    private static Map<BlockPos, Set<BlockPos>> adjacency(Belts belts) {
        Map<BlockPos, Set<BlockPos>> adjacency = new HashMap<>();
        for (Belt belt : belts.all()) {
            adjacency.computeIfAbsent(belt.first(), pos -> new HashSet<>()).add(belt.second());
            adjacency.computeIfAbsent(belt.second(), pos -> new HashSet<>()).add(belt.first());
        }
        return adjacency;
    }

    /**
     * @return the saved host of each belt endpoint and of the pulleys in its stack
     */
    private static Map<BlockPos, BlockPos> hosts(Belts belts, Set<BlockPos> endpoints) {
        Map<BlockPos, BlockPos> hosts = new HashMap<>();
        for (BlockPos endpoint : endpoints) {
            BlockPos current = endpoint;
            for (int depth = 0; depth < 8; depth++) {
                BlockPos host = belts.hostOf(current);
                if (host == null) {
                    break;
                }
                hosts.put(current, host);
                current = belts.hostOf(host) != null ? host : null;
            }
        }
        return hosts;
    }

    /**
     * Groups relay blocks that are open towards each other. Each relay block maps to the lowest position of its group, so
     * the key is the same for every block of one relay and does not depend on the order they were placed in.
     */
    private static Map<BlockPos, BlockPos> relays(Map<BlockPos, Integer> relayFaces) {
        Map<BlockPos, BlockPos> relays = new HashMap<>();
        List<BlockPos> sorted = new ArrayList<>(relayFaces.keySet());
        sorted.sort(Comparator.naturalOrder());
        for (BlockPos start : sorted) {
            if (relays.containsKey(start)) {
                continue;
            }
            relays.put(start, start);
            Deque<BlockPos> queue = new ArrayDeque<>();
            queue.add(start);
            while (!queue.isEmpty()) {
                BlockPos current = queue.poll();
                int currentOpen = relayFaces.getOrDefault(current, 0);
                for (Direction side : Direction.values()) {
                    BlockPos next = current.relative(side);
                    Integer nextOpen = relayFaces.get(next);
                    if (nextOpen != null && !relays.containsKey(next)
                            && MotionRelayBlock.connects(currentOpen, nextOpen, side)) {
                        relays.put(next, start);
                        queue.add(next);
                    }
                }
            }
        }
        return relays;
    }

    /**
     * @return the relay blocks of each relay key, sorted by position
     */
    private static Map<BlockPos, List<BlockPos>> relayMembers(Map<BlockPos, BlockPos> relays) {
        Map<BlockPos, List<BlockPos>> members = new HashMap<>();
        for (Map.Entry<BlockPos, BlockPos> entry : relays.entrySet()) {
            members.computeIfAbsent(entry.getValue(), key -> new ArrayList<>()).add(entry.getKey());
        }
        for (List<BlockPos> list : members.values()) {
            list.sort(Comparator.naturalOrder());
        }
        return members;
    }

    /**
     * @return the relay of the relay block that hosts the endpoint or its pulley stack, or null if the endpoint is not on
     * a relay block
     */
    private static @Nullable BlockPos relayOf(State state, BlockPos endpoint) {
        BlockPos current = state.hosts.get(endpoint);
        for (int depth = 0; current != null && depth < 8; depth++) {
            BlockPos relay = state.relays.get(current);
            if (relay != null) {
                return relay;
            }
            if (!state.hosts.containsKey(current)) {
                return null;
            }
            current = state.hosts.get(current);
        }
        return null;
    }

    /**
     * @return true if the consumer at the position is in a motion group that has an engine, as of the last group tick
     */
    public static boolean isConnected(LevelReader level, BlockPos pos) {
        State state = STATES.get(level);
        return state != null && state.connected.contains(pos);
    }

    /**
     * @return the last synced quantized flow ({@code 0..100}) for a belt
     */
    public static int beltFlow(LevelReader level, Belt belt) {
        State state = STATES.get(level);
        return state == null ? 0 : state.syncedBeltFlows.getOrDefault(belt, 0);
    }

    /**
     * @return all non-zero synced relay flows ({@code 0..100}) inside the given chunk
     */
    public static Map<BlockPos, Integer> relayFlowsInChunk(LevelReader level, ChunkPos chunkPos) {
        State state = STATES.get(level);
        if (state == null || state.syncedRelayFlows.isEmpty()) {
            return Map.of();
        }
        Map<BlockPos, Integer> result = null;
        for (Map.Entry<BlockPos, Integer> entry : state.syncedRelayFlows.entrySet()) {
            BlockPos pos = entry.getKey();
            if ((pos.getX() >> 4) == chunkPos.x() && (pos.getZ() >> 4) == chunkPos.z()) {
                if (result == null) {
                    result = new HashMap<>();
                }
                result.put(entry.getKey(), entry.getValue());
            }
        }
        return result == null ? Map.of() : result;
    }

    /**
     * @return true if the part at the position is in a motion group with at least one running engine, as of the last group
     * tick
     */
    public static boolean isRunning(LevelReader level, BlockPos pos) {
        State state = STATES.get(level);
        return state != null && state.running.contains(pos);
    }

    /**
     * @return true if the part at the position is in a motion group whose engines are all switched off by redstone, as of the
     * last group tick
     */
    public static boolean isSwitchedOff(LevelReader level, BlockPos pos) {
        State state = STATES.get(level);
        return state != null && state.offByRedstone.contains(pos);
    }

    private static void setRatio(ServerLevel level, BlockPos pos, double ratio) {
        if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof MotionConsumer consumer) {
            consumer.setMotionRatio(ratio);
        }
    }

    private static void setEndpointFlow(ServerLevel level, BlockPos pos, double flow) {
        if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof AbstractBeltEndpointBlockEntity endpoint) {
            endpoint.setFlow(flow);
        }
    }

    /**
     * Sets the flow of a relay block. A relay placed before its block entity existed gets one here, the chunk creates it
     * on demand.
     */
    private static void setRelayFlow(ServerLevel level, BlockPos pos, double flow) {
        if (!level.hasChunkAt(pos)) {
            return;
        }
        BlockEntity blockEntity = level.getChunkAt(pos).getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
        if (blockEntity instanceof MotionRelayBlockEntity relay) {
            relay.setFlow(flow);
        }
    }

    /**
     * @return the result of the last group tick that included one of the given positions, or null if there is none.
     */
    public static @Nullable MotionPool.Result lastResultFor(@Nullable LevelReader level, Collection<BlockPos> positions) {
        State state = level == null ? null : STATES.get(level);
        if (state == null) {
            return null;
        }
        List<BlockPos> sorted = new ArrayList<>(positions);
        sorted.sort(Comparator.naturalOrder());
        for (BlockPos pos : sorted) {
            MotionPool.Result result = state.results.get(pos);
            if (result != null) {
                return result;
            }
        }
        return null;
    }
}
