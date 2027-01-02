// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.axle;

import net.minecraft.core.Direction;
import org.joml.Quaternionf;

/**
 * How the axle model is turned to its supporting surface and axis. The model is built for a holder on the floor with its
 * axle along Z; its model +Z always ends up pointing along the positive world direction of the axle axis, so the model's
 * a end is west, down or north and its b end east, up or south.
 * <p>
 * The turn happens about the block centre: first the axis turn, then a roll about the model's own Z.
 */
public final class AxlePose {

    private AxlePose() {
    }

    public static boolean isValid(Direction surface, Direction.Axis axis) {
        return surface.getAxis() != axis;
    }

    public static float rollDegrees(Direction surface, Direction.Axis axis) {
        if (!isValid(surface, axis)) {
            return 0.0F;
        }
        return switch (surface) {
            case DOWN -> 0.0F;
            case UP -> 180.0F;
            case NORTH -> axis == Direction.Axis.X ? 90.0F : 180.0F;
            case SOUTH -> axis == Direction.Axis.X ? -90.0F : 0.0F;
            case WEST -> axis == Direction.Axis.Y ? -90.0F : -90.0F;
            case EAST -> 90.0F;
        };
    }

    /**
     * The full model rotation about the block centre for a surface and axis.
     */
    public static Quaternionf rotation(Direction surface, Direction.Axis axis) {
        float roll = (float) Math.toRadians(rollDegrees(surface, axis));
        if (!isValid(surface, axis)) {
            return new Quaternionf();
        }
        return switch (axis) {
            case X -> new Quaternionf().rotationY((float) Math.toRadians(90)).rotateZ(roll);
            case Y -> new Quaternionf().rotationX((float) Math.toRadians(-90)).rotateZ(roll);
            case Z -> new Quaternionf().rotationZ(roll);
        };
    }

    /**
     * @return the world direction of an end of the model: {@code positive} is the b end (model +Z), false the a end
     */
    public static Direction endDirection(Direction.Axis axis, boolean positive) {
        return Direction.fromAxisAndDirection(axis, positive ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
    }
}
