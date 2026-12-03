// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pipe;

import net.minecraft.core.Direction;

/**
 * The lane a brass pipe occupies inside its block: one offset per axis.
 * <p>
 * Lanes are compared "in plane" when they connect across a face: for a face with normal axis A,
 * only the two components perpendicular to A matter. {@link #inPlane(Direction.Axis)} normalises the
 * component along A to CENTER so that lanes can be compared and stored in sets.
 */
public record PipeLane(PipeLaneOffset x, PipeLaneOffset y, PipeLaneOffset z) {

    public static final int COUNT = 27;

    public static final PipeLane CENTER = new PipeLane(PipeLaneOffset.CENTER, PipeLaneOffset.CENTER, PipeLaneOffset.CENTER);

    public PipeLaneOffset get(Direction.Axis axis) {
        return switch (axis) {
            case X -> this.x;
            case Y -> this.y;
            case Z -> this.z;
        };
    }

    public PipeLane with(Direction.Axis axis, PipeLaneOffset value) {
        return switch (axis) {
            case X -> new PipeLane(value, this.y, this.z);
            case Y -> new PipeLane(this.x, value, this.z);
            case Z -> new PipeLane(this.x, this.y, value);
        };
    }

    /**
     * @return this lane with the component along the given axis reset to CENTER. Used for in-plane comparisons.
     */
    public PipeLane inPlane(Direction.Axis normal) {
        return this.with(normal, PipeLaneOffset.CENTER);
    }

    /**
     * Rotates the lane by 90 degrees clockwise around the Y axis, the same way {@link Direction#getClockWise()} rotates
     * horizontal directions (north to east). Vertical components are unchanged.
     */
    public PipeLane rotateY() {
        return new PipeLane(this.z.negated(), this.y, this.x);
    }

    /**
     * Rotates the lane by the given number of clockwise quarter turns around the Y axis.
     */
    public PipeLane rotateYQuarterTurns(int quarterTurns) {
        PipeLane lane = this;
        for (int i = 0; i < Math.floorMod(quarterTurns, 4); i++) {
            lane = lane.rotateY();
        }
        return lane;
    }

    /**
     * @return dense index in [0, COUNT), used for caching shapes and blockstate models.
     */
    public int index() {
        return this.x.ordinal() * 9 + this.y.ordinal() * 3 + this.z.ordinal();
    }

    public static PipeLane fromIndex(int index) {
        PipeLaneOffset[] values = PipeLaneOffset.values();
        return new PipeLane(values[index / 9], values[(index / 3) % 3], values[index % 3]);
    }

    /**
     * @return the two axes perpendicular to the given normal axis, in X, Y, Z order.
     */
    public static Direction.Axis[] inPlaneAxes(Direction.Axis normal) {
        return switch (normal) {
            case X -> new Direction.Axis[]{Direction.Axis.Y, Direction.Axis.Z};
            case Y -> new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z};
            case Z -> new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Y};
        };
    }
}
