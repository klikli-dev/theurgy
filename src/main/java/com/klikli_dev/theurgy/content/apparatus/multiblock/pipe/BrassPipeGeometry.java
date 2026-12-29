// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pipe;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Procedural geometry of a brass pipe, in block-local pixel space (0..16).
 * <p>
 * Every pipe has its 4x4x4 hub at the centre of the block {@code [6..10]} and connects to neighbouring pipes at the
 * centre of each face. When connected to an {@link ApparatusBlock} whose port anchor is off-centre, the arm routes
 * orthogonally from the centre hub to the exact port offset on the neighbour's face.
 * <p>
 * Both collision/outline {@link VoxelShape}s and {@code BrassPipeRenderer} use these segments so visuals and hitboxes match.
 */
public final class BrassPipeGeometry {

    public static final double CENTER = 8.0;
    public static final double HALF_SIZE = 2.0;
    public static final double JOG_DEPTH = 2.5;
    public static final double COLLAR_DEPTH = 1.0;
    public static final double COLLAR_HALF_SIZE = 2.6;

    private static final double EPSILON = 1e-6;

    private BrassPipeGeometry() {
    }

    public enum HubKind {
        STUB,
        STRAIGHT_X,
        STRAIGHT_Y,
        STRAIGHT_Z,
        JOINT
    }

    public enum SegmentKind {
        TUBE,
        JOG_CORNER,
        JOG_BAND
    }

    public record Segment(
            double[] box,
            SegmentKind kind,
            @Nullable Direction.Axis runAxis,
            int omittedFaceMask,
            @Nullable Direction boreFace
    ) {
    }

    public static int faceBit(Direction direction) {
        return 1 << direction.ordinal();
    }

    /**
     * @return the centered 4x4x4 hub box as {@code {minX, minY, minZ, maxX, maxY, maxZ}} in block pixels
     */
    public static double[] hubBox() {
        return new double[]{
                CENTER - HALF_SIZE, CENTER - HALF_SIZE, CENTER - HALF_SIZE,
                CENTER + HALF_SIZE, CENTER + HALF_SIZE, CENTER + HALF_SIZE
        };
    }

    /**
     * Determines the hub style for the given pipe block state.
     */
    public static HubKind hubKind(BlockState state) {
        int count = 0;
        Direction first = null;
        Direction second = null;
        for (Direction dir : Direction.values()) {
            if (ApparatusPipe.isConnected(state, dir)) {
                count++;
                if (first == null) {
                    first = dir;
                } else if (second == null) {
                    second = dir;
                }
            }
        }
        if (count <= 1) {
            return HubKind.STUB;
        }
        if (count == 2 && second != null && first.getOpposite() == second) {
            return switch (first.getAxis()) {
                case X -> HubKind.STRAIGHT_X;
                case Y -> HubKind.STRAIGHT_Y;
                case Z -> HubKind.STRAIGHT_Z;
            };
        }
        return HubKind.JOINT;
    }

    /**
     * Resolves the in-plane anchor for the neighbour in direction {@code dir}.
     * Adjacent pipes and centered ports return {@link PipeLane#CENTER}.
     */
    public static PipeLane partnerAnchor(BlockGetter level, BlockPos pos, Direction dir) {
        BlockState neighbour = level.getBlockState(pos.relative(dir));
        if (neighbour.getBlock() instanceof ApparatusPipe) {
            return PipeLane.CENTER;
        }
        if (neighbour.getBlock() instanceof ApparatusBlock apparatus) {
            Set<PipeLane> anchors = apparatus.getPipeAnchors(neighbour, dir.getOpposite());
            if (anchors.isEmpty() || anchors.contains(PipeLane.CENTER)) {
                return PipeLane.CENTER;
            }
            PipeLane best = null;
            for (PipeLane candidate : anchors) {
                PipeLane normalized = candidate.inPlane(dir.getAxis());
                if (best == null || normalized.index() < best.index()) {
                    best = normalized;
                }
            }
            return best != null ? best : PipeLane.CENTER;
        }
        return PipeLane.CENTER;
    }

    /**
     * @return how far the pipe has to reach into its apparatus neighbour in direction {@code dir}, in pixels
     */
    public static double partnerInset(BlockGetter level, BlockPos pos, Direction dir) {
        BlockState neighbour = level.getBlockState(pos.relative(dir));
        return neighbour.getBlock() instanceof ApparatusBlock apparatus && !(neighbour.getBlock() instanceof ApparatusPipe)
                ? apparatus.getPipeInset(neighbour, dir.getOpposite())
                : 0.0;
    }

    /**
     * Computes the purely visual piece that continues an arm at the centre of the face into the neighbouring block:
     * a tube with a collar at its end. Not part of the shape, because the neighbour owns that space.
     */
    public static List<Segment> insetSegments(Direction dir, double inset) {
        if (inset <= 0.0) {
            return List.of();
        }
        List<Segment> segments = new ArrayList<>();
        double collar = Math.min(COLLAR_DEPTH, inset);
        if (inset > collar) {
            segments.add(new Segment(insetBox(dir, 0.0, inset - collar, HALF_SIZE), SegmentKind.TUBE, dir.getAxis(),
                    faceBit(dir) | faceBit(dir.getOpposite()), null));
        }
        segments.add(new Segment(insetBox(dir, inset - collar, inset, COLLAR_HALF_SIZE), SegmentKind.JOG_BAND, dir.getAxis(), 0, null));
        return segments;
    }

    private static double[] insetBox(Direction dir, double from, double to, double half) {
        double[] box = {CENTER - half, CENTER - half, CENTER - half, CENTER + half, CENTER + half, CENTER + half};
        int axis = dir.getAxis().ordinal();
        int step = dir.getAxisDirection().getStep();
        double face = step > 0 ? 16.0 : 0.0;
        box[axis] = Math.min(face + step * from, face + step * to);
        box[axis + 3] = Math.max(face + step * from, face + step * to);
        return box;
    }

    /**
     * Computes all segments for one arm towards {@code dir} ending at {@code anchor} on the face boundary.
     */
    public static List<Segment> armSegments(Direction dir, PipeLane anchor) {
        List<Segment> segments = new ArrayList<>();
        PipeLane inPlane = anchor.inPlane(dir.getAxis());
        Direction.Axis a0 = dir.getAxis();
        int axisIdx = a0.ordinal();
        int s0 = dir.getAxisDirection().getStep();
        double faceCoord = s0 > 0 ? 16.0 : 0.0;

        if (inPlane.equals(PipeLane.CENTER)) {
            double[] box = hubBox();
            double hubEdge = CENTER + s0 * HALF_SIZE;
            box[axisIdx] = Math.min(hubEdge, faceCoord);
            box[axisIdx + 3] = Math.max(hubEdge, faceCoord);
            segments.add(new Segment(box, SegmentKind.TUBE, a0, faceBit(dir.getOpposite()), dir));
            return segments;
        }

        double[] target = {inPlane.x().centerPx(), inPlane.y().centerPx(), inPlane.z().centerPx()};
        target[axisIdx] = faceCoord;

        List<double[]> points = new ArrayList<>();
        double[] p0 = {CENTER, CENTER, CENTER};
        points.add(p0);

        double[] p1 = p0.clone();
        p1[axisIdx] = faceCoord - s0 * JOG_DEPTH;
        points.add(p1);

        double[] current = p1;
        for (Direction.Axis ap : Direction.Axis.values()) {
            if (ap == a0) {
                continue;
            }
            if (Math.abs(target[ap.ordinal()] - CENTER) > EPSILON) {
                double[] next = current.clone();
                next[ap.ordinal()] = target[ap.ordinal()];
                points.add(next);
                current = next;
            }
        }
        points.add(target);

        // 1. Neck tube from hub edge to first interior corner near edge
        double hubEdge = CENTER + s0 * HALF_SIZE;
        double cornerNearEdge = p1[axisIdx] - s0 * HALF_SIZE;
        double[] neckBox = hubBox();
        neckBox[axisIdx] = Math.min(hubEdge, cornerNearEdge);
        neckBox[axisIdx + 3] = Math.max(hubEdge, cornerNearEdge);
        segments.add(new Segment(neckBox, SegmentKind.TUBE, a0, faceBit(dir) | faceBit(dir.getOpposite()), null));

        // 2. Interior corners and intermediate lateral tubes/bands
        for (int k = 1; k <= points.size() - 2; k++) {
            double[] prev = points.get(k - 1);
            double[] corner = points.get(k);
            double[] next = points.get(k + 1);

            Direction enterDir = stepDirection(prev, corner).getOpposite();
            Direction exitDir = stepDirection(corner, next);
            segments.add(new Segment(
                    cubeAt(corner, HALF_SIZE),
                    SegmentKind.JOG_CORNER,
                    null,
                    faceBit(enterDir) | faceBit(exitDir),
                    null
            ));

            if (k < points.size() - 2) {
                Direction.Axis stepAxis = exitDir.getAxis();
                int stepIdx = stepAxis.ordinal();
                double stepDist = Math.abs(next[stepIdx] - corner[stepIdx]);
                if (stepDist > 4.0 + EPSILON) {
                    int stepSign = exitDir.getAxisDirection().getStep();
                    double start = corner[stepIdx] + stepSign * HALF_SIZE;
                    double end = next[stepIdx] - stepSign * HALF_SIZE;
                    double[] midBox = cubeAt(corner, HALF_SIZE);
                    midBox[stepIdx] = Math.min(start, end);
                    midBox[stepIdx + 3] = Math.max(start, end);
                    segments.add(new Segment(
                            midBox,
                            SegmentKind.TUBE,
                            stepAxis,
                            faceBit(exitDir) | faceBit(exitDir.getOpposite()),
                            null
                    ));
                }

                double[] bandCenter = {
                        (corner[0] + next[0]) / 2.0,
                        (corner[1] + next[1]) / 2.0,
                        (corner[2] + next[2]) / 2.0
                };
                double perpHalf = switch (stepAxis) {
                    case Y -> 2.15;
                    case Z -> 2.13;
                    case X -> 2.11;
                };
                double[] bandBox = new double[6];
                for (int i = 0; i < 3; i++) {
                    double half = i == stepIdx ? 0.7 : perpHalf;
                    bandBox[i] = bandCenter[i] - half;
                    bandBox[i + 3] = bandCenter[i] + half;
                }
                segments.add(new Segment(bandBox, SegmentKind.JOG_BAND, stepAxis, 0, null));
            }
        }

        // 3. Final stub tube from last interior corner outer edge to the block boundary at target
        double[] lastCorner = points.get(points.size() - 2);
        double outerEdge = lastCorner[axisIdx] + s0 * HALF_SIZE;
        double[] stubBox = cubeAt(target, HALF_SIZE);
        stubBox[axisIdx] = Math.min(outerEdge, faceCoord);
        stubBox[axisIdx + 3] = Math.max(outerEdge, faceCoord);
        segments.add(new Segment(stubBox, SegmentKind.TUBE, a0, faceBit(dir.getOpposite()), dir));

        return segments;
    }

    /**
     * Returns the structural bounding boxes (tubes and jog corners, excluding decorative bands) for one arm.
     */
    public static List<double[]> armBoxes(Direction dir, PipeLane anchor) {
        List<double[]> boxes = new ArrayList<>();
        for (Segment seg : armSegments(dir, anchor)) {
            if (seg.kind() != SegmentKind.JOG_BAND) {
                boxes.add(seg.box());
            }
        }
        return boxes;
    }

    /**
     * Computes the collision and outline shape of the pipe at {@code pos}.
     */
    public static VoxelShape shape(BlockGetter level, BlockPos pos, BlockState state) {
        VoxelShape shape = toVoxelShape(hubBox());
        for (Direction dir : Direction.values()) {
            if (!ApparatusPipe.isConnected(state, dir)) {
                continue;
            }
            PipeLane anchor = partnerAnchor(level, pos, dir);
            for (double[] box : armBoxes(dir, anchor)) {
                shape = Shapes.or(shape, toVoxelShape(box));
            }
        }
        return shape;
    }

    private static double[] cubeAt(double[] center, double half) {
        return new double[]{
                center[0] - half, center[1] - half, center[2] - half,
                center[0] + half, center[1] + half, center[2] + half
        };
    }

    private static Direction stepDirection(double[] from, double[] to) {
        double dx = to[0] - from[0];
        double dy = to[1] - from[1];
        double dz = to[2] - from[2];
        if (Math.abs(dx) >= Math.abs(dy) && Math.abs(dx) >= Math.abs(dz)) {
            return dx > 0 ? Direction.EAST : Direction.WEST;
        }
        if (Math.abs(dy) >= Math.abs(dz)) {
            return dy > 0 ? Direction.UP : Direction.DOWN;
        }
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static VoxelShape toVoxelShape(double[] b) {
        return Block.box(b[0], b[1], b[2], b[3], b[4], b[5]);
    }
}
