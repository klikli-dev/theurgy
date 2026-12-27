// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry of a drive belt: the loop it runs around two wheels, its width along the wheel axis, and the scroll of
 * its texture. It has no client classes, so the server can test it. The client renderer builds its quads from it.
 */
public final class BeltGeometry {

    /**
     * Distance from a wheel centre to each strand in blocks: 4 pixels.
     */
    public static final double STRAND_RADIUS = 4.0 / 16.0;

    /**
     * Belt thickness and half width in blocks: 0.6 and 1.9 pixels.
     */
    public static final double THICKNESS = 0.6 / 16.0;
    public static final double HALF_WIDTH = 1.9 / 16.0;

    /**
     * Samples per straight part and per half wheel arc.
     */
    public static final int STRAIGHT_STEPS = 8;
    public static final int ARC_STEPS = 12;

    /**
     * Scroll speed at full load in blocks per second: 25.1 pixels.
     */
    public static final double SCROLL_BLOCKS_PER_SECOND = 25.1 / 16.0;

    /**
     * A point of the belt loop on its strand: the position at the strand radius, the outward normal of the strand, the
     * width direction, and the distance along the loop in blocks.
     */
    public record Sample(Vec3 position, Vec3 normal, Vec3 width, double distance) {
    }

    private BeltGeometry() {
    }

    /**
     * Width direction at one point: the wheel axis, perpendicular to the belt. The belt never runs along the axis, see
     * {@link #commonAxis}, so the projection is never zero.
     */
    public static Vec3 widthDirection(Vec3 beltDirection, Vec3 axis) {
        Vec3 dir = beltDirection.normalize();
        Vec3 width = axis.subtract(dir.scale(axis.dot(dir)));
        if (width.lengthSqr() < 1e-9) {
            width = dir.cross(new Vec3(1, 0, 0));
            if (width.lengthSqr() < 1e-9) {
                width = dir.cross(new Vec3(0, 0, 1));
            }
        }
        return width.normalize();
    }

    /**
     * The shared wheel axis of a belt: one unit vector, perpendicular to the belt, used by both of its wheels. It is built
     * from the host directions {@code nA} and {@code nB} (each points from its host to its pulley): both are projected
     * perpendicular to the belt, one is flipped if they oppose, and the two are added. If the sum is zero, the non-zero
     * projection is used. If both are zero, a fixed perpendicular is used. The sign is canonical, so the result is the same
     * for both orders of the ends, and never NaN.
     *
     * @param belt the direction from the first end to the second end, not necessarily unit
     * @param nA   the direction from the host of the first end to its pulley
     * @param nB   the direction from the host of the second end to its pulley
     * @return the unit axis, perpendicular to the belt
     */
    public static Vec3 commonAxis(Vec3 belt, Vec3 nA, Vec3 nB) {
        Vec3 d = belt.normalize();
        Vec3 pa = perpendicular(nA, d);
        Vec3 pb = perpendicular(nB, d);
        if (pa.dot(pb) < 0) {
            pb = pb.scale(-1);
        }
        Vec3 sum = pa.add(pb);
        if (sum.lengthSqr() < EPSILON) {
            sum = pa.lengthSqr() >= EPSILON ? pa : pb;
        }
        if (sum.lengthSqr() < EPSILON) {
            sum = fixedPerpendicular(d);
        }
        return canonicalSign(sum.normalize());
    }

    private static final double EPSILON = 1e-9;

    private static Vec3 perpendicular(Vec3 n, Vec3 unitDir) {
        return n.subtract(unitDir.scale(n.dot(unitDir)));
    }

    /**
     * A perpendicular to the belt that depends only on the line of the belt, not on the sign of its direction: the world
     * axis least aligned with the belt, projected.
     */
    private static Vec3 fixedPerpendicular(Vec3 unitDir) {
        Vec3 best = new Vec3(1, 0, 0);
        double bestDot = Math.abs(unitDir.x);
        if (Math.abs(unitDir.y) < bestDot - EPSILON) {
            best = new Vec3(0, 1, 0);
            bestDot = Math.abs(unitDir.y);
        }
        if (Math.abs(unitDir.z) < bestDot - EPSILON) {
            best = new Vec3(0, 0, 1);
        }
        return perpendicular(best, unitDir);
    }

    /**
     * Flips the vector so its first component that is not zero is positive. Makes the axis independent of the order of
     * the ends.
     */
    private static Vec3 canonicalSign(Vec3 v) {
        double first = Math.abs(v.x) > EPSILON ? v.x : Math.abs(v.y) > EPSILON ? v.y : v.z;
        return first < 0 ? v.scale(-1) : v;
    }

    /**
     * The belt loop between two wheel centres, both wheels turning about the shared axis. It starts with the top strand
     * from A to B, then runs around B, then the bottom strand from B to A, then around A. The last sample equals the first.
     * The top strand lies on the side {@code dir x width}, the bottom strand on the other side.
     */
    public static List<Sample> loop(Vec3 centreA, Vec3 centreB, Vec3 axis) {
        Vec3 offset = centreB.subtract(centreA);
        Vec3 dir = offset.normalize();
        List<Sample> points = new ArrayList<>();

        //top strand, A to B
        Vec3 width = widthDirection(dir, axis);
        Vec3 radial = dir.cross(width).normalize();
        for (int i = 0; i <= STRAIGHT_STEPS; i++) {
            double t = (double) i / STRAIGHT_STEPS;
            points.add(new Sample(centreA.lerp(centreB, t).add(radial.scale(STRAND_RADIUS)), radial, width, 0));
        }

        //arc around B, from the top strand over the far side to the bottom strand
        Vec3 radialB = radial;
        for (int j = 1; j <= ARC_STEPS; j++) {
            double phi = Math.PI * j / ARC_STEPS;
            Vec3 arc = radialB.scale(Math.cos(phi)).add(dir.scale(Math.sin(phi)));
            points.add(new Sample(centreB.add(arc.scale(STRAND_RADIUS)), arc, width, 0));
        }

        //bottom strand, B to A
        Vec3 bottom = radial.scale(-1);
        for (int i = 1; i <= STRAIGHT_STEPS; i++) {
            double t = 1.0 - (double) i / STRAIGHT_STEPS;
            points.add(new Sample(centreA.lerp(centreB, t).add(bottom.scale(STRAND_RADIUS)), bottom, width, 0));
        }

        //arc around A, from the bottom strand over the far side back to the top strand
        for (int j = 1; j <= ARC_STEPS; j++) {
            double phi = Math.PI * j / ARC_STEPS;
            Vec3 arc = bottom.scale(Math.cos(phi)).add(dir.scale(-Math.sin(phi)));
            points.add(new Sample(centreA.add(arc.scale(STRAND_RADIUS)), arc, width, 0));
        }

        //cumulative distance along the loop
        List<Sample> loop = new ArrayList<>(points.size());
        double distance = 0;
        Vec3 previous = null;
        for (Sample sample : points) {
            if (previous != null) {
                distance += sample.position().distanceTo(previous);
            }
            loop.add(new Sample(sample.position(), sample.normal(), sample.width(), distance));
            previous = sample.position();
        }
        return loop;
    }

    /**
     * The axis-aligned box enclosing a belt loop as drawn: every sample expanded by {@link #HALF_WIDTH} along its width
     * direction and by {@link #THICKNESS} along its normal, so the box contains the belt's outer and inner faces and both
     * edges. It is tight for the drawn belt: only the strand radius and the width and thickness add to the wheel centres.
     */
    public static AABB bounds(List<Sample> loop) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        for (Sample sample : loop) {
            Vec3 width = sample.width().scale(HALF_WIDTH);
            Vec3 normal = sample.normal().scale(THICKNESS);
            for (int widthSign = -1; widthSign <= 1; widthSign += 2) {
                for (int normalSign = -1; normalSign <= 1; normalSign += 2) {
                    Vec3 corner = sample.position()
                            .add(width.scale(widthSign))
                            .add(normal.scale(normalSign));
                    minX = Math.min(minX, corner.x);
                    minY = Math.min(minY, corner.y);
                    minZ = Math.min(minZ, corner.z);
                    maxX = Math.max(maxX, corner.x);
                    maxY = Math.max(maxY, corner.y);
                    maxZ = Math.max(maxZ, corner.z);
                }
            }
        }
        if (loop.isEmpty()) {
            return new AABB(0, 0, 0, 0, 0, 0);
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /**
     * The box enclosing the belt loop between two wheel centres about the shared axis, see {@link #bounds(List)}.
     */
    public static AABB bounds(Vec3 centreA, Vec3 centreB, Vec3 axis) {
        return bounds(loop(centreA, centreB, axis));
    }

    /**
     * Length of the loop in blocks, the period of its texture.
     */
    public static double loopLength(List<Sample> loop) {
        return loop.isEmpty() ? 0 : loop.get(loop.size() - 1).distance();
    }

    /**
     * The number of texture repeats around a loop: the loop length rounded to whole blocks, at least one. A whole number, so
     * the texture closes at the loop seam without a visible join.
     */
    public static int textureRepeats(double loopLength) {
        return Math.max(1, (int) Math.round(loopLength));
    }

    /**
     * The texture coordinate of a point of the loop, in texture repeats. The texture moves with the belt surface: a texture
     * feature keeps its coordinate while the phase grows, so it moves towards larger distance, the direction the top strand
     * runs in. The coordinate scales the distance to {@link #textureRepeats} whole repeats per loop, so the coordinate at the
     * loop end is a whole number of repeats more than at its start. Wrapping the phase at the loop length therefore moves the
     * texture by whole repeats only.
     *
     * @param distance   the distance along the loop in blocks
     * @param phase      the scroll phase in blocks, see {@link #advancePhase}
     * @param loopLength the length of the loop in blocks
     */
    public static double textureCoordinate(double distance, double phase, double loopLength) {
        if (loopLength <= 0) {
            return 0;
        }
        return (distance - phase) * textureRepeats(loopLength) / loopLength;
    }

    /**
     * Advances the scroll phase of one belt by some ticks at a load, wrapped to one loop. Ticks may be fractional
     * (partial ticks), so the phase of a belt adds up exactly however the time is split.
     */
    public static double advancePhase(double phase, double load, double ticks, double period) {
        if (period <= 0) {
            return 0;
        }
        double advanced = phase + load * (SCROLL_BLOCKS_PER_SECOND / 20.0) * ticks;
        return advanced % period;
    }

    /**
     * The length of one full turn of a wheel along its strand, in blocks: the wheel angle is the phase over
     * {@link #STRAND_RADIUS}, so a full turn is {@code 2 pi * STRAND_RADIUS} blocks.
     */
    public static final double WHEEL_TURN_BLOCKS = 2 * Math.PI * STRAND_RADIUS;

    /**
     * Advances the phase of a wheel by some ticks at a load, wrapped to one full turn. The wheel keeps its own phase, apart
     * from the texture phase, which wraps at the loop length. Wrapping at a full turn keeps the wheel angle continuous.
     */
    public static double advanceWheelPhase(double wheelPhase, double load, double ticks) {
        double advanced = wheelPhase + load * (SCROLL_BLOCKS_PER_SECOND / 20.0) * ticks;
        return advanced % WHEEL_TURN_BLOCKS;
    }
}
