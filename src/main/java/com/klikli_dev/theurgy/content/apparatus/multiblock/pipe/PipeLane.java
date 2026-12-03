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
     * Builds the lane of an anchor on a face of a north-facing apparatus block.
     * <p>
     * {@code u} runs along the face, positive is to the right when looking at the face from outside;
     * {@code v} is vertical, positive is up. For the up and down faces, {@code u} is the X offset and {@code v} the Z offset.
     * Offsets are in block pixels relative to the centre and must be -4, 0 or 4.
     *
     * @param localFace a face in the north-facing local frame
     * @param u         offset along the face, see above
     * @param v         offset across the face, see above
     * @return the in-plane lane of the anchor, with the component along the face normal at CENTER
     */
    public static PipeLane onFace(Direction localFace, int u, int v) {
        PipeLaneOffset pu = PipeLaneOffset.fromPixels(u);
        PipeLaneOffset pv = PipeLaneOffset.fromPixels(v);
        return switch (localFace) {
            //looking at the north face from outside, right is west
            case NORTH -> new PipeLane(pu.negated(), pv, PipeLaneOffset.CENTER);
            //looking at the south face from outside, right is east
            case SOUTH -> new PipeLane(pu, pv, PipeLaneOffset.CENTER);
            //looking at the east face from outside, right is north
            case EAST -> new PipeLane(PipeLaneOffset.CENTER, pv, pu.negated());
            //looking at the west face from outside, right is south
            case WEST -> new PipeLane(PipeLaneOffset.CENTER, pv, pu);
            case UP, DOWN -> new PipeLane(pu, PipeLaneOffset.CENTER, pv);
        };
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
