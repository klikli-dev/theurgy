// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Distributes the motion of one apparatus network each tick.
 * <p>
 * Per tick, in this order:
 * <ol>
 *     <li>Demand: the sum of all {@link MotionConsumer#getMotionDemand()}.</li>
 *     <li>Boilers heat, but only while there is demand, and only while their steam buffer is not full.</li>
 *     <li>Engines provide up to the demand, in position order. Each engine consumes its fuel proportionally.</li>
 *     <li>Ratio: {@code 1} without demand, otherwise {@code min(1, supply / demand)}. Pushed to all consumers.</li>
 * </ol>
 * The pool is ticked by the master controller of a network, see {@link com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity}.
 */
public final class MotionPool {

    private MotionPool() {
    }

    /**
     * @param demand  the motion units the consumers asked for this tick
     * @param supply  the motion units the engines provided this tick
     * @param ratio   the speed ratio given to the consumers, in [0, 1]
     */
    public record Result(double demand, double supply, double ratio) {
        /**
         * Result of a network without demand: nothing is needed, nothing is supplied, everything runs at full speed.
         */
        public static final Result IDLE = new Result(0, 0, 1);
    }

    /**
     * @return the speed ratio for a demand and a supply: one without demand, otherwise {@code min(1, supply / demand)}
     */
    public static double ratio(double demand, double supply) {
        if (demand <= 0) {
            return 1;
        }
        return Math.max(0, Math.min(1, supply / demand));
    }

    /**
     * Runs one tick of motion distribution for the network.
     *
     * @param level          the level the network is in
     * @param network        the scanned network. Must be complete, the caller checks that.
     * @param extraConsumers consumers that are not parts of the network. Used by tests.
     * @return the result of this tick
     */
    public static Result tick(LevelReader level, ApparatusNetwork network, Collection<? extends MotionConsumer> extraConsumers) {
        MotionContext context = new MotionContext(level, network);

        List<MotionConsumer> consumers = consumers(level, network);
        consumers.addAll(extraConsumers);
        double demand = 0;
        for (MotionConsumer consumer : consumers) {
            demand += Math.max(0, consumer.getMotionDemand(context));
        }

        for (BoilerBlockEntity boiler : context.boilers()) {
            boiler.tickBoiler(context, demand > 0);
        }

        double supply = 0;
        for (MotionEngine engine : engines(level, network)) {
            double remaining = demand - supply;
            double take = remaining > 0 ? Math.min(Math.max(0, engine.getAvailableMotion(context)), remaining) : 0;
            engine.provideMotion(context, take);
            supply += take;
        }

        double ratio = ratio(demand, supply);
        for (MotionConsumer consumer : consumers) {
            consumer.setMotionRatio(ratio);
        }
        for (PumpBlockEntity pump : context.pumps()) {
            pump.tickPump(context, ratio);
        }
        return new Result(demand, supply, ratio);
    }

    /**
     * @return all motion engines of the network, sorted by position
     */
    public static List<MotionEngine> engines(LevelReader level, ApparatusNetwork network) {
        List<MotionEngine> result = new ArrayList<>();
        for (BlockPos pos : sorted(network)) {
            if (blockEntityAt(level, pos) instanceof MotionEngine engine) {
                result.add(engine);
            }
        }
        return result;
    }

    /**
     * @return all motion consumers of the network, sorted by position. A new mutable list.
     */
    public static List<MotionConsumer> consumers(LevelReader level, ApparatusNetwork network) {
        List<MotionConsumer> result = new ArrayList<>();
        for (BlockPos pos : sorted(network)) {
            if (blockEntityAt(level, pos) instanceof MotionConsumer consumer) {
                result.add(consumer);
            }
        }
        return result;
    }

    private static List<BlockPos> sorted(ApparatusNetwork network) {
        List<BlockPos> positions = new ArrayList<>(network.getParts());
        positions.sort(Comparator.naturalOrder());
        return positions;
    }

    private static BlockEntity blockEntityAt(LevelReader level, BlockPos pos) {
        return level.hasChunkAt(pos) ? level.getBlockEntity(pos) : null;
    }
}
