// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Shared motion helpers: the speed ratio and the result record. The distribution itself runs per motion group, see
 * {@link MotionGroups}.
 * <p>
 * Per group, in order: demand of the consumers, boilers heat if asked, engines provide up to the demand in position
 * order, ratio {@code min(1, supply / demand)} is pushed to the consumers.
 */
public final class MotionPool {

    private MotionPool() {
    }

    /**
     * @param demand the motion units the consumers asked for this tick
     * @param supply the motion units the engines provided this tick
     * @param ratio  the speed ratio given to the consumers, in [0, 1]
     */
    public record Result(double demand, double supply, double ratio) {
        /**
         * Tolerance below which a group's demand counts as zero (idle).
         */
        public static final double DEMAND_EPSILON = 1e-9;

        /**
         * Result of a group without demand: nothing is needed, nothing is supplied, everything runs at full speed.
         */
        public static final Result IDLE = new Result(0, 0, 1);

        /**
         * @return true if the group has no demand (within {@link #DEMAND_EPSILON})
         */
        public boolean isIdle() {
            return this.demand <= DEMAND_EPSILON;
        }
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
