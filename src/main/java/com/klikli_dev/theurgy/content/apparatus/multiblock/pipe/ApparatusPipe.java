// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pipe;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.Map;

/**
 * Implemented by blocks that participate in the apparatus pipe network as pipe pieces
 * (e.g. {@link BrassPipeBlock} and pipe-mounted parts such as the sulfur regulator).
 * <p>
 * Implementing blocks must include all six {@link #CONNECTIONS} boolean properties in their
 * block state definition.
 */
public interface ApparatusPipe {

    Map<Direction, BooleanProperty> CONNECTIONS = Map.of(
            Direction.DOWN, BlockStateProperties.DOWN,
            Direction.UP, BlockStateProperties.UP,
            Direction.NORTH, BlockStateProperties.NORTH,
            Direction.SOUTH, BlockStateProperties.SOUTH,
            Direction.WEST, BlockStateProperties.WEST,
            Direction.EAST, BlockStateProperties.EAST
    );

    /**
     * Whether this pipe piece is allowed to connect on the given world face.
     * Override to block specific faces (e.g. a regulator's front dial face).
     */
    default boolean canConnectOnFace(BlockState state, Direction direction) {
        return true;
    }

    static void addConnectionProperties(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(
                BlockStateProperties.DOWN, BlockStateProperties.UP,
                BlockStateProperties.NORTH, BlockStateProperties.SOUTH,
                BlockStateProperties.WEST, BlockStateProperties.EAST
        );
    }

    static BlockState withNoConnections(BlockState state) {
        for (BooleanProperty connection : CONNECTIONS.values()) {
            state = state.setValue(connection, false);
        }
        return state;
    }

    static boolean isConnected(BlockState state, Direction direction) {
        BooleanProperty property = CONNECTIONS.get(direction);
        return state.hasProperty(property) && state.getValue(property);
    }

    /**
     * @return bit mask of connected directions, bit i is set for the direction with ordinal i
     */
    static int connectionMask(BlockState state) {
        int mask = 0;
        for (Direction direction : Direction.values()) {
            if (isConnected(state, direction)) {
                mask |= 1 << direction.ordinal();
            }
        }
        return mask;
    }

    /**
     * Whether a pipe piece with {@code selfState} connects across {@code direction} to {@code neighbour}.
     */
    static boolean canConnect(BlockState selfState, Direction direction, BlockState neighbour) {
        if (selfState.getBlock() instanceof ApparatusPipe self && !self.canConnectOnFace(selfState, direction)) {
            return false;
        }
        return canConnectFromPipe(direction, neighbour);
    }

    /**
     * Whether an unrestricted pipe face connects across {@code direction} to {@code neighbour}.
     */
    static boolean canConnectFromPipe(Direction direction, BlockState neighbour) {
        Block block = neighbour.getBlock();
        if (block instanceof ApparatusPipe other) {
            return other.canConnectOnFace(neighbour, direction.getOpposite());
        }
        if (block instanceof ApparatusBlock apparatus) {
            return !apparatus.getPipeAnchors(neighbour, direction.getOpposite()).isEmpty();
        }
        return false;
    }

    /**
     * Computes all six connection bits of {@code baseState} from the current neighbours in {@code level}.
     */
    static BlockState computeConnections(BlockState baseState, LevelReader level, BlockPos pos) {
        BlockState state = baseState;
        for (Direction direction : Direction.values()) {
            BlockPos neighbourPos = pos.relative(direction);
            boolean connected = level.hasChunkAt(neighbourPos)
                    && canConnect(state, direction, level.getBlockState(neighbourPos));
            state = state.setValue(CONNECTIONS.get(direction), connected);
        }
        return state;
    }
}
