// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pipe;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Geometry of a brass pipe, in block pixels (0..16).
 * <p>
 * A pipe consists of a 4x4x4 core at its lane, plus one 4x4 arm per connected face. An arm keeps the two lane
 * components perpendicular to its direction and spans from the core to the block boundary.
 * Shapes are cached for every lane and connection combination; datagen uses the same boxes for its models.
 */
public final class BrassPipeGeometry {

    /** Half the size of the core cube and of an arm's cross-section. */
    public static final double HALF_SIZE = 2;

    private static final VoxelShape[] SHAPES = buildShapes();

    private BrassPipeGeometry() {
    }

    /**
     * @return the core box of a lane as {minX, minY, minZ, maxX, maxY, maxZ} in block pixels
     */
    public static double[] coreBox(PipeLane lane) {
        double cx = lane.x().centerPx();
        double cy = lane.y().centerPx();
        double cz = lane.z().centerPx();
        return new double[]{cx - HALF_SIZE, cy - HALF_SIZE, cz - HALF_SIZE, cx + HALF_SIZE, cy + HALF_SIZE, cz + HALF_SIZE};
    }

    /**
     * @return the arm box in the given direction as {minX, minY, minZ, maxX, maxY, maxZ} in block pixels.
     * The arm runs from the core to the block boundary on that side.
     */
    public static double[] armBox(Direction direction, PipeLane lane) {
        double[] core = coreBox(lane);
        double minX = core[0];
        double minY = core[1];
        double minZ = core[2];
        double maxX = core[3];
        double maxY = core[4];
        double maxZ = core[5];
        return switch (direction) {
            case DOWN -> new double[]{minX, 0, minZ, maxX, minY, maxZ};
            case UP -> new double[]{minX, maxY, minZ, maxX, 16, maxZ};
            case NORTH -> new double[]{minX, minY, 0, maxX, maxY, minZ};
            case SOUTH -> new double[]{minX, minY, maxZ, maxX, maxY, 16};
            case WEST -> new double[]{0, minY, minZ, minX, maxY, maxZ};
            case EAST -> new double[]{maxX, minY, minZ, 16, maxY, maxZ};
        };
    }

    /**
     * @return the collision and outline shape of a pipe in the given state
     */
    public static VoxelShape shape(BlockState state) {
        return SHAPES[BrassPipeBlock.laneOf(state).index() * 64 + BrassPipeBlock.connectionMask(state)];
    }

    private static VoxelShape[] buildShapes() {
        VoxelShape[] shapes = new VoxelShape[PipeLane.COUNT * 64];
        for (int laneIndex = 0; laneIndex < PipeLane.COUNT; laneIndex++) {
            PipeLane lane = PipeLane.fromIndex(laneIndex);
            VoxelShape core = box(coreBox(lane));

            VoxelShape[] arms = new VoxelShape[6];
            for (Direction direction : Direction.values()) {
                arms[direction.ordinal()] = box(armBox(direction, lane));
            }

            for (int mask = 0; mask < 64; mask++) {
                VoxelShape shape = core;
                for (Direction direction : Direction.values()) {
                    if ((mask & (1 << direction.ordinal())) != 0) {
                        shape = Shapes.or(shape, arms[direction.ordinal()]);
                    }
                }
                shapes[laneIndex * 64 + mask] = shape;
            }
        }
        return shapes;
    }

    private static VoxelShape box(double[] b) {
        return Block.box(b[0], b[1], b[2], b[3], b[4], b[5]);
    }
}
