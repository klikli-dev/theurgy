// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.axle;

import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.relay.MotionRelayBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Client-side helpers for the shared rotation of an axle line: the key of a straight line of collinear axles, its synced
 * flow and whether it is coupled to a gearbox.
 */
public final class AxleLines {

    private static final int MAX_RELAY_WALK = 256;

    private AxleLines() {
    }

    /**
     * @return the lowest position of the straight line of collinear axles through {@code axlePos}, used as the shared
     * rotation key of the whole line
     */
    public static BlockPos lineKey(LevelReader level, BlockPos axlePos) {
        if (!level.hasChunkAt(axlePos)) {
            return axlePos.immutable();
        }
        BlockState state = level.getBlockState(axlePos);
        if (!(state.getBlock() instanceof AxleBlock)) {
            return axlePos.immutable();
        }
        Direction.Axis axis = state.getValue(AxleBlock.AXIS);
        BlockPos min = axlePos;
        BlockPos moved = axlePos;
        for (int i = 0; i < MAX_RELAY_WALK; i++) {
            BlockPos next = moved.relative(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE));
            if (!level.hasChunkAt(next)) {
                break;
            }
            BlockState nextState = level.getBlockState(next);
            if (!(nextState.getBlock() instanceof AxleBlock) || nextState.getValue(AxleBlock.AXIS) != axis) {
                break;
            }
            moved = next;
        }
        min = moved;
        moved = axlePos;
        for (int i = 0; i < MAX_RELAY_WALK; i++) {
            BlockPos next = moved.relative(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE));
            if (!level.hasChunkAt(next)) {
                break;
            }
            BlockState nextState = level.getBlockState(next);
            if (!(nextState.getBlock() instanceof AxleBlock) || nextState.getValue(AxleBlock.AXIS) != axis) {
                break;
            }
            moved = next;
            if (moved.compareTo(min) < 0) {
                min = moved;
            }
        }
        return min.immutable();
    }

    /**
     * @return the synced flow of the axle line, in [0, 1], taken from the block entity at its shared key
     */
    public static double load(Level level, BlockPos axlePos) {
        BlockPos key = lineKey(level, axlePos);
        if (level.getBlockEntity(key) instanceof AxleBlockEntity axle) {
            return axle.getLoad() / 100.0;
        }
        return 0.0;
    }

    /**
     * @return true if the axle line is coupled to a gearbox through mutually open relay faces
     */
    public static boolean touchesGearbox(LevelReader level, BlockPos axlePos) {
        if (!level.hasChunkAt(axlePos)) {
            return false;
        }
        Set<BlockPos> visited = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        visited.add(axlePos);
        queue.add(axlePos);
        while (!queue.isEmpty() && visited.size() < MAX_RELAY_WALK) {
            BlockPos current = queue.poll();
            BlockState state = level.getBlockState(current);
            if (!(state.getBlock() instanceof MotionRelayBlock relay)) {
                continue;
            }
            int open = relay.openFaceMask(state);
            for (Direction side : Direction.values()) {
                if (!MotionRelayBlock.isOpen(open, side)) {
                    continue;
                }
                BlockPos next = current.relative(side);
                if (!visited.add(next) || !level.hasChunkAt(next)) {
                    continue;
                }
                BlockState nextState = level.getBlockState(next);
                if (!(nextState.getBlock() instanceof MotionRelayBlock nextRelay)
                        || !MotionRelayBlock.isOpen(nextRelay.openFaceMask(nextState), side.getOpposite())) {
                    continue;
                }
                if (nextState.getBlock() instanceof GearboxBlock) {
                    return true;
                }
                queue.add(next);
            }
        }
        return false;
    }
}
