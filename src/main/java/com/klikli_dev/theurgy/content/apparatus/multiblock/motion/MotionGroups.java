// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belts;
import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.AbstractBeltEndpointBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.entity.BlockEntity;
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
import java.util.TreeSet;
import java.util.WeakHashMap;

/**
 * Motion groups: the drive belts of a level, joined with the power plants they reach.
 * <p>
 * A group is a set of belt endpoints, joined by belts, by gearbox relays and by plants: all endpoints whose hosts stand in
 * the same power plant (apparatus network) belong to one group, so a plant is one source of motion, whichever of its
 * engines carries the pulley. Every server tick, each level is ticked once, after all block entities ticked. Per level:
 * <ol>
 *     <li>Groups: the engines of the plants of each group, and its consumers and gearboxes. Only engines in loaded, ticking
 *     chunks of complete plants that are not mixed with other machines.</li>
 *     <li>Demand: the sum of the demand of the consumers of the group. Only groups with an engine ask for motion.</li>
 *     <li>Distribution: every switched-on engine runs and burns its idle fuel. The demand is shared by the engines in
 *     proportion to their capacity, limited by the fuel each one can burn this tick; what one engine cannot cover is taken
 *     over by the others, up to their capacity. Each engine then burns its fuel for its share exactly once.</li>
 *     <li>Speed: {@code min(1, supply / demand)} is pushed to all consumers. Belts, pulleys, gearboxes and running engines of
 *     the group turn at that ratio, or at full speed (1) without demand as soon as at least one engine runs.</li>
 *     <li>Engines that belong to no group (no belt, or no valid plant) are settled after the groups, without demand, so every
 *     switched-on engine with a valid plant burns its idle fuel exactly once per tick.</li>
 * </ol>
 * Consumers, endpoints and gearboxes that leave a group (belt cut, host gone, chunk not ticking) get ratio and flow zero on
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
         * The saved attached block of each belt endpoint, see {@link Belts#hostOf}. Used only for gearbox relays; motion
         * machines are resolved live through {@link BeltRules#machineOf}.
         */
        private Map<BlockPos, BlockPos> hosts = Map.of();
        /**
         * Every gearbox mapped to the key of its relay: gearboxes that touch face to face share one key.
         */
        private Map<BlockPos, BlockPos> relays = Map.of();
        /**
         * The gearboxes of each relay key.
         */
        private Map<BlockPos, List<BlockPos>> relayMembers = Map.of();
        private final Map<BlockPos, MotionPool.Result> results = new HashMap<>();
        /**
         * Consumers of groups that have an engine, as of the current tick.
         */
        private final Set<BlockPos> connected = new HashSet<>();
        /**
         * Consumers, endpoints and gearboxes of groups with at least one running engine, as of the current tick.
         */
        private final Set<BlockPos> running = new HashSet<>();
        /**
         * Consumers, endpoints and gearboxes of groups whose engines are all switched off by redstone, as of the current tick.
         */
        private final Set<BlockPos> offByRedstone = new HashSet<>();
        /**
         * Engines that ticked since the last motion tick. Only these are settled, so an engine in an unloaded chunk is not.
         */
        private final Set<BlockPos> ticked = new HashSet<>();
        private Set<BlockPos> consumers = new HashSet<>();
        private Set<BlockPos> endpoints = new HashSet<>();
        private Set<BlockPos> gearboxes = new HashSet<>();
    }

    /**
     * A power plant as a node of the group graph, identified by its lowest part position.
     */
    private record PlantNode(BlockPos key) {
    }

    /**
     * A gearbox relay as a node of the group graph, identified by the lowest gearbox position of the relay.
     */
    private record RelayNode(BlockPos key) {
    }

    /**
     * One engine of a group with the context of its plant.
     */
    private record EngineSource(BlockPos host, MotionEngine engine, MotionContext context) {
    }

    /**
     * One consumer of a group with the context of its plant.
     */
    private record ConsumerSource(BlockPos host, MotionConsumer consumer, MotionContext context) {
    }

    /**
     * Everything one group needs during one tick.
     */
    private record Group(List<BlockPos> endpoints, List<BlockPos> gearboxes, List<EngineSource> engines, List<ConsumerSource> consumers) {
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
     * Called by a steam or mercurial engine every server tick it ticks. The motion tick settles the engines that ticked.
     */
    public static void engineTicked(LevelReader level, BlockPos pos) {
        STATES.computeIfAbsent(level, l -> new State()).ticked.add(pos);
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
            state.relays = relays(belts.gearboxes());
            state.relayMembers = relayMembers(state.relays);
            state.version = belts.version();
            MotionPlants.invalidate(level);
        }
        state.ticks++;
        if (state.ticks % SAFETY_RESCAN_TICKS == 0) {
            MotionPlants.invalidate(level);
        }

        List<Group> groups = groups(level, state);

        //connectivity is known before demand, so a part can ask about it while it computes its demand
        state.connected.clear();
        state.running.clear();
        state.offByRedstone.clear();
        Set<BlockPos> consumers = new HashSet<>();
        Set<BlockPos> endpoints = new HashSet<>();
        Set<BlockPos> gearboxes = new HashSet<>();
        for (Group group : groups) {
            endpoints.addAll(group.endpoints());
            gearboxes.addAll(group.gearboxes());
            for (ConsumerSource consumer : group.consumers()) {
                consumers.add(consumer.host());
                if (!group.engines().isEmpty()) {
                    state.connected.add(consumer.host());
                }
            }
        }

        //phase 1: demand of the consumers, per group with an engine
        List<Double> demands = new ArrayList<>(groups.size());
        for (Group group : groups) {
            double demand = 0;
            if (!group.engines().isEmpty()) {
                for (ConsumerSource consumer : group.consumers()) {
                    demand += Math.max(0, consumer.consumer().getMotionDemand(consumer.context()));
                }
            }
            demands.add(demand);
        }

        //phase 2: distribution per group, speed and results
        Map<BlockPos, MotionPool.Result> results = new HashMap<>();
        Set<BlockPos> handled = new HashSet<>();
        for (int i = 0; i < groups.size(); i++) {
            Group group = groups.get(i);
            if (group.engines().isEmpty()) {
                zeroGroup(level, group);
                continue;
            }
            double demand = demands.get(i);
            settle(level, state, group, demand, results, handled);
        }

        //phase 3: engines that belong to no group run without demand
        settleLoneEngines(level, state, handled, results);

        //zero everything that dropped out of a group since the last tick
        for (BlockPos pos : state.consumers) {
            if (!consumers.contains(pos)) {
                setRatio(level, pos, 0);
            }
        }
        for (BlockPos pos : state.endpoints) {
            if (!endpoints.contains(pos)) {
                setEndpointFlow(level, pos, 0);
            }
        }
        for (BlockPos pos : state.gearboxes) {
            if (!gearboxes.contains(pos)) {
                setGearboxFlow(level, pos, 0);
            }
        }

        state.consumers = consumers;
        state.endpoints = endpoints;
        state.gearboxes = gearboxes;
        state.results.clear();
        state.results.putAll(results);
        state.ticked.clear();
    }

    /**
     * Distributes the demand of a group over its engines, lets each engine burn its fuel once, and sets the ratio, the results
     * and the speed of the group.
     */
    private static void settle(ServerLevel level, State state, Group group, double demand,
                               Map<BlockPos, MotionPool.Result> results, Set<BlockPos> handled) {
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

        //with demand the belts, gearboxes and running engines turn at the ratio, without demand at full speed if any runs
        double speed = demand > 0 ? ratio : (anyRunning ? 1 : 0);
        for (int i = 0; i < engines.size(); i++) {
            engines.get(i).engine().setSpeed(distribution.runnable()[i] ? speed : 0);
        }
        for (BlockPos endpoint : group.endpoints()) {
            setEndpointFlow(level, endpoint, speed);
        }
        for (BlockPos gearbox : group.gearboxes()) {
            setGearboxFlow(level, gearbox, speed);
        }

        if (anyRunning) {
            for (ConsumerSource consumer : group.consumers()) {
                state.running.add(consumer.host());
            }
            state.running.addAll(group.endpoints());
            state.running.addAll(group.gearboxes());
        }

        if (engines.stream().allMatch(engine -> engine.engine().isSwitchedOff())) {
            for (ConsumerSource consumer : group.consumers()) {
                state.offByRedstone.add(consumer.host());
            }
            state.offByRedstone.addAll(group.endpoints());
            state.offByRedstone.addAll(group.gearboxes());
        }
    }

    /**
     * A group without engines gives every consumer ratio zero, and its belts and gearboxes stop.
     */
    private static void zeroGroup(ServerLevel level, Group group) {
        for (ConsumerSource consumer : group.consumers()) {
            setRatio(level, consumer.host(), 0);
        }
        for (BlockPos endpoint : group.endpoints()) {
            setEndpointFlow(level, endpoint, 0);
        }
        for (BlockPos gearbox : group.gearboxes()) {
            setGearboxFlow(level, gearbox, 0);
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
                        engines.add(new EngineSource(part, engine, context));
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
        double[] motion = new double[count];
        Map<Object, Double> pools = new HashMap<>();
        Object[] poolOf = new Object[count];
        double[] fullRate = new double[count];
        //pass 1: reserve idle fuel so every engine sharing a pool that can idle runs before any claims full load
        for (int i = 0; i < count; i++) {
            EngineSource source = engines.get(i);
            MotionEngine engine = source.engine();
            capacity[i] = engine.getMotionCapacity();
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
            if (runnable[i]) {
                variableNeed.merge(poolOf[i], fullRate[i] * (1 - MotionConstants.ENGINE_IDLE_FRACTION), Double::sum);
            }
        }
        for (int i = 0; i < count; i++) {
            if (runnable[i]) {
                double need = variableNeed.get(poolOf[i]);
                double load = need <= 0 ? 1 : Math.min(1, pools.get(poolOf[i]) / need);
                max[i] = capacity[i] * load;
            }
        }

        double left = Math.min(Math.max(0, demand), sum(max));
        for (int round = 0; round < SHARE_ROUNDS && left > 1e-9; round++) {
            double weight = 0;
            for (int i = 0; i < count; i++) {
                if (runnable[i] && motion[i] < max[i] - 1e-9) {
                    weight += capacity[i];
                }
            }
            if (weight <= 0) {
                break;
            }
            double spent = 0;
            for (int i = 0; i < count; i++) {
                if (runnable[i] && motion[i] < max[i] - 1e-9) {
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

        double supply = 0;
        for (int i = 0; i < count; i++) {
            supply += motion[i];
        }
        return new Distribution(supply, motion, runnable);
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

        //a pulley on a gearbox joins the relay of its gearbox. The relay is known from the saved topology, so this needs no
        //loaded chunk, and a pulley on an unloaded gearbox still passes motion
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

            List<BlockPos> gearboxes = new ArrayList<>();
            for (BlockPos relay : relays) {
                gearboxes.addAll(state.relayMembers.getOrDefault(relay, List.of()));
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
                        engines.add(new EngineSource(part, engine, context));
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

            groups.add(new Group(groupEndpoints, gearboxes, engines, new ArrayList<>(consumers.values())));
        }
        return groups;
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
     * @return the saved host of each belt endpoint
     */
    private static Map<BlockPos, BlockPos> hosts(Belts belts, Set<BlockPos> endpoints) {
        Map<BlockPos, BlockPos> hosts = new HashMap<>();
        for (BlockPos endpoint : endpoints) {
            BlockPos host = belts.hostOf(endpoint);
            if (host != null) {
                hosts.put(endpoint, host);
            }
        }
        return hosts;
    }

    /**
     * Groups gearboxes that touch face to face. Each gearbox maps to the lowest position of its group, so the key is the
     * same for every gearbox of one relay and does not depend on the order they were placed in.
     */
    private static Map<BlockPos, BlockPos> relays(Set<BlockPos> gearboxes) {
        Map<BlockPos, BlockPos> relays = new HashMap<>();
        List<BlockPos> sorted = new ArrayList<>(gearboxes);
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
                for (Direction side : Direction.values()) {
                    BlockPos next = current.relative(side);
                    if (gearboxes.contains(next) && !relays.containsKey(next)) {
                        relays.put(next, start);
                        queue.add(next);
                    }
                }
            }
        }
        return relays;
    }

    /**
     * @return the gearboxes of each relay key, sorted by position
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
     * @return the relay of the gearbox that hosts the endpoint, or null if the endpoint is not on a gearbox
     */
    private static @Nullable BlockPos relayOf(State state, BlockPos endpoint) {
        BlockPos host = state.hosts.get(endpoint);
        return host == null ? null : state.relays.get(host);
    }

    /**
     * @return true if the consumer at the position is in a motion group that has an engine, as of the last group tick
     */
    public static boolean isConnected(LevelReader level, BlockPos pos) {
        State state = STATES.get(level);
        return state != null && state.connected.contains(pos);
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
     * Sets the flow of a gearbox of a relay. A gearbox placed before its block entity existed gets one here, the chunk creates
     * it on demand.
     */
    private static void setGearboxFlow(ServerLevel level, BlockPos pos, double flow) {
        if (!level.hasChunkAt(pos)) {
            return;
        }
        BlockEntity blockEntity = level.getChunkAt(pos).getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
        if (blockEntity instanceof GearboxBlockEntity gearbox) {
            gearbox.setFlow(flow);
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
