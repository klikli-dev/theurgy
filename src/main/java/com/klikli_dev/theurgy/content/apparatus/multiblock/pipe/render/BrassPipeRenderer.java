// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.render;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.ApparatusPipe;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Renders a {@link BrassPipeBlockEntity} from {@link BrassPipeGeometry} using the 64x64 Theurgy brass pipe atlas.
 */
public class BrassPipeRenderer implements BlockEntityRenderer<BrassPipeBlockEntity, BrassPipeRenderer.RenderState> {

    private static final Identifier TEXTURE = Theurgy.loc("textures/block/brass_pipe.png");
    private static final float TEX_SIZE = 64.0f;

    /** Largest supported reach of a pipe into its neighbour, in blocks. */
    public static final double MAX_INSET = 0.25;

    /** Iron flange on the block edge: length, and how far it stands out from the tube. */
    private static final double FLANGE_LENGTH = 0.8;
    private static final double FLANGE_GROW = 0.6;
    /** Copper collar behind the flange: its far end, measured from the block edge, and how far it stands out. */
    private static final double COLLAR_END = 1.6;
    private static final double COLLAR_GROW = 0.3;
    /** Half size of the joint housing. Stays below 2.6, so the neck of the regulators covers it. */
    private static final double HOUSING_HALF = 2.5;
    /** Iron socket around an arm and brass boss on a free side, measured from the housing. */
    private static final double SOCKET_LENGTH = 0.8;
    private static final double BOSS_LENGTH = 0.4;
    private static final double BOSS_HALF = 1.5;

    /** Tube texture, 16 x 4 and 4 x 16 pixels: one pixel per pixel of the block along the run. */
    private static final int TUBE_H_U = 0;
    private static final int TUBE_H_V = 0;
    private static final int TUBE_V_U = 0;
    private static final int TUBE_V_V = 5;

    // _H: the pipe runs horizontally on the face, _V: vertically.
    private static final float[] UV_ELBOW = uv(17, 0, 21, 4);
    private static final float[] UV_COUPLING_H = uv(5, 12, 6, 17);
    private static final float[] UV_COUPLING_V = uv(7, 12, 12, 13);
    private static final float[] UV_COUPLING_FACE = uv(5, 18, 10, 23);
    private static final float[] UV_BORE = uv(11, 18, 16, 23);
    private static final float[] UV_HOUSING = uv(5, 5, 10, 10);
    private static final float[] UV_CAP = uv(11, 5, 16, 10);
    private static final float[] UV_BAND_H = uv(17, 5, 19, 10);
    private static final float[] UV_BAND_V = uv(20, 5, 25, 7);
    private static final float[] UV_FLANGE_H = uv(13, 12, 14, 17);
    private static final float[] UV_FLANGE_V = uv(15, 12, 20, 13);
    private static final float[] UV_FLANGE_FACE = uv(17, 18, 22, 23);
    private static final float[] UV_BOSS = uv(5, 24, 8, 27);
    private static final float[] UV_BOSS_H = uv(9, 24, 10, 27);
    private static final float[] UV_BOSS_V = uv(11, 24, 14, 25);

    public BrassPipeRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public void extractRenderState(BrassPipeBlockEntity blockEntity, RenderState state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(blockEntity, state, breakProgress);

        state.boxes.clear();
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }

        BlockState blockState = blockEntity.getBlockState();
        extractPipeBoxes(level, blockEntity.getBlockPos(), blockState, state.boxes);
    }

    /**
     * Extracts all procedural hub and arm boxes for any {@link ApparatusPipe} block state into {@code out}.
     * Shared by {@link BrassPipeRenderer} and pipe-mounted apparatus renderers (such as the sulfur regulator).
     */
    public static void extractPipeBoxes(Level level, BlockPos pos, BlockState blockState, List<QuadBox> out) {
        out.clear();
        Map<Direction, PipeLane> arms = new EnumMap<>(Direction.class);
        for (Direction dir : Direction.values()) {
            if (ApparatusPipe.isConnected(blockState, dir)) {
                arms.put(dir, BrassPipeGeometry.partnerAnchor(level, pos, dir));
            }
        }
        addPipeBoxes(out, BrassPipeGeometry.hubKind(blockState), arms);

        for (Direction dir : arms.keySet()) {
            for (BrassPipeGeometry.Segment seg : BrassPipeGeometry.insetSegments(dir, BrassPipeGeometry.partnerInset(level, pos, dir))) {
                addSegmentBox(out, seg);
            }
        }
    }

    /**
     * Pipes can reach a little into the block they connect to.
     */
    @Override
    public AABB getRenderBoundingBox(BrassPipeBlockEntity blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(MAX_INSET);
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        submitPipeBoxes(state.boxes, poseStack, submitNodeCollector, state.lightCoords, state.breakProgress);
    }

    /**
     * Submits procedural pipe geometry (and optional block-crumbling overlay) using the brass pipe atlas.
     */
    public static void submitPipeBoxes(List<QuadBox> boxes, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                       int lightCoords, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        if (boxes.isEmpty()) {
            return;
        }

        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(TEXTURE), (pose, builder) -> {
            for (QuadBox box : boxes) {
                putBox(builder, pose, box, lightCoords);
            }
        });

        if (breakProgress != null) {
            var destroyType = ModelBakery.DESTROY_TYPES.get(breakProgress.progress());
            var cameraPose = breakProgress.cameraPose();
            submitNodeCollector.submitCustomGeometry(poseStack, destroyType, (pose, builder) -> {
                VertexConsumer breakingBuffer = new SheetedDecalTextureGenerator(builder, cameraPose, 1.0F);
                for (QuadBox box : boxes) {
                    putBox(breakingBuffer, pose, box, lightCoords);
                }
            });
        }
    }

    /**
     * Adds all boxes of one pipe inside its own block.
     *
     * @param arms the connected directions with the port anchor of each
     */
    static void addPipeBoxes(List<QuadBox> out, BrassPipeGeometry.HubKind kind, Map<Direction, PipeLane> arms) {
        boolean joint = kind == BrassPipeGeometry.HubKind.JOINT || arms.isEmpty();
        if (joint) {
            addJoint(out, arms.keySet());
        } else {
            addStraightTube(out, arms);
            if (arms.size() == 1) {
                addEndCap(out, arms.keySet().iterator().next().getOpposite());
            }
        }

        arms.forEach((dir, anchor) -> {
            boolean centered = anchor.inPlane(dir.getAxis()).equals(PipeLane.CENTER);
            for (BrassPipeGeometry.Segment seg : BrassPipeGeometry.armSegments(dir, anchor)) {
                if (seg.boreFace() == null) {
                    addSegmentBox(out, seg);
                    continue;
                }
                // The last piece of an arm. A routed arm ends in a piece so short that the coupling covers it.
                if (joint && centered) {
                    out.add(new QuadBox(seg.box(), tubeFaces(seg.box(), dir.getAxis())));
                }
                addCoupling(out, seg.box(), dir);
            }
        });
    }

    /**
     * Adds the hub of an end piece or a straight piece. Arms at the centre of their face are part of the same box.
     */
    private static void addStraightTube(List<QuadBox> out, Map<Direction, PipeLane> arms) {
        double[] tube = BrassPipeGeometry.hubBox();
        Direction.Axis axis = arms.keySet().iterator().next().getAxis();
        arms.forEach((dir, anchor) -> {
            if (!anchor.inPlane(axis).equals(PipeLane.CENTER)) {
                return;
            }
            if (dir.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                tube[axis.ordinal() + 3] = 16.0;
            } else {
                tube[axis.ordinal()] = 0.0;
            }
        });
        out.add(new QuadBox(tube, tubeFaces(tube, axis)));
    }

    /**
     * Adds the flange and its collar at the outer end of an arm. Two neighbouring pipes each draw one half of it.
     */
    private static void addCoupling(List<QuadBox> out, double[] tube, Direction dir) {
        double length = tube[dir.getAxis().ordinal() + 3] - tube[dir.getAxis().ordinal()];
        out.add(new QuadBox(ringBox(tube, dir, 0.0, Math.min(FLANGE_LENGTH, length), FLANGE_GROW),
                ringFaces(dir, UV_FLANGE_H, UV_FLANGE_V, UV_BORE, UV_FLANGE_FACE)));
        if (length >= COLLAR_END) {
            out.add(new QuadBox(ringBox(tube, dir, FLANGE_LENGTH, COLLAR_END, COLLAR_GROW),
                    ringFaces(dir, UV_COUPLING_H, UV_COUPLING_V, null, UV_COUPLING_FACE)));
        }
    }

    /**
     * Adds the closed end of a pipe with a single arm. {@code dir} points away from the arm.
     */
    private static void addEndCap(List<QuadBox> out, Direction dir) {
        double[] hub = BrassPipeGeometry.hubBox();
        out.add(new QuadBox(ringBox(hub, dir, 0.0, 1.0, 0.5),
                ringFaces(dir, UV_FLANGE_H, UV_FLANGE_V, UV_CAP, UV_FLANGE_FACE)));
        out.add(new QuadBox(ringBox(hub, dir, 1.0, 1.8, COLLAR_GROW),
                ringFaces(dir, UV_COUPLING_H, UV_COUPLING_V, null, UV_COUPLING_FACE)));
    }

    /**
     * Adds the joint of corners, junctions and lone pipes: a socket around every arm, a boss on every free side.
     */
    private static void addJoint(List<QuadBox> out, Set<Direction> arms) {
        double[] housing = housingBox();
        out.add(new QuadBox(housing, uniformFaces(UV_HOUSING)));
        for (Direction dir : Direction.values()) {
            if (arms.contains(dir)) {
                out.add(new QuadBox(ringBox(housing, dir, -SOCKET_LENGTH, 0.0, COLLAR_GROW + BrassPipeGeometry.HALF_SIZE - HOUSING_HALF),
                        ringFaces(dir, UV_FLANGE_H, UV_FLANGE_V, UV_FLANGE_FACE, null)));
            } else {
                out.add(new QuadBox(ringBox(housing, dir, -BOSS_LENGTH, 0.0, BOSS_HALF - HOUSING_HALF),
                        ringFaces(dir, UV_BOSS_H, UV_BOSS_V, UV_BOSS, null)));
            }
        }
    }

    private static double[] housingBox() {
        double min = BrassPipeGeometry.CENTER - HOUSING_HALF;
        double max = BrassPipeGeometry.CENTER + HOUSING_HALF;
        return new double[]{min, min, min, max, max, max};
    }

    private static void addSegmentBox(List<QuadBox> out, BrassPipeGeometry.Segment seg) {
        float[][] faces = new float[6][];
        switch (seg.kind()) {
            case TUBE -> {
                if (seg.runAxis() == null) {
                    return;
                }
                faces = tubeFaces(seg.box(), seg.runAxis());
            }
            case JOG_CORNER -> {
                for (Direction side : Direction.values()) {
                    if ((seg.omittedFaceMask() & BrassPipeGeometry.faceBit(side)) == 0) {
                        faces[side.ordinal()] = UV_ELBOW;
                    }
                }
            }
            case JOG_BAND -> {
                Direction.Axis axis = seg.runAxis() != null ? seg.runAxis() : Direction.Axis.Y;
                faces = ringFaces(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE),
                        UV_BAND_H, UV_BAND_V, UV_FLANGE_FACE, UV_FLANGE_FACE);
            }
        }
        out.add(new QuadBox(seg.box(), faces));
    }

    private static float[][] uniformFaces(float[] uvRect) {
        float[][] faces = new float[6][];
        Arrays.fill(faces, uvRect);
        return faces;
    }

    /**
     * Box around the end of {@code inner} towards {@code dir}.
     *
     * @param from start, measured inwards from that end
     * @param to   end, measured inwards from that end
     * @param grow how far the box stands out from {@code inner} on the other four sides
     */
    private static double[] ringBox(double[] inner, Direction dir, double from, double to, double grow) {
        double[] box = new double[6];
        for (int i = 0; i < 3; i++) {
            box[i] = inner[i] - grow;
            box[i + 3] = inner[i + 3] + grow;
        }
        int axis = dir.getAxis().ordinal();
        if (dir.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            box[axis] = inner[axis + 3] - to;
            box[axis + 3] = inner[axis + 3] - from;
        } else {
            box[axis] = inner[axis] + from;
            box[axis + 3] = inner[axis] + to;
        }
        return box;
    }

    /**
     * @param h     texture of the sides on which the pipe runs horizontally
     * @param v     texture of the sides on which the pipe runs vertically
     * @param outer texture of the face towards {@code dir}, or null to leave it out
     * @param inner texture of the opposite face, or null to leave it out
     */
    private static float[][] ringFaces(Direction dir, float[] h, float[] v, float @Nullable [] outer, float @Nullable [] inner) {
        float[][] faces = new float[6][];
        for (Direction side : Direction.values()) {
            if (side.getAxis() != dir.getAxis()) {
                faces[side.ordinal()] = runsHorizontally(side, dir.getAxis()) ? h : v;
            }
        }
        faces[dir.ordinal()] = outer;
        faces[dir.getOpposite().ordinal()] = inner;
        return faces;
    }

    /**
     * The four sides of a tube. The position in the texture follows the position in the block, so a piece of any length
     * keeps one texture pixel per model pixel.
     */
    private static float[][] tubeFaces(double[] box, Direction.Axis axis) {
        float[][] faces = new float[6][];
        float min = (float) box[axis.ordinal()];
        float max = (float) box[axis.ordinal() + 3];
        for (Direction side : Direction.values()) {
            if (side.getAxis() == axis) {
                continue;
            }
            // On these sides the texture runs against the axis.
            boolean reversed = axis == Direction.Axis.Y || side == Direction.SOUTH || side == Direction.WEST
                    || (side == Direction.UP && axis == Direction.Axis.Z);
            float start = reversed ? 16.0f - max : min;
            float end = reversed ? 16.0f - min : max;
            faces[side.ordinal()] = runsHorizontally(side, axis)
                    ? uv(TUBE_H_U + start, TUBE_H_V, TUBE_H_U + end, TUBE_H_V + 4)
                    : uv(TUBE_V_U, TUBE_V_V + start, TUBE_V_U + 4, TUBE_V_V + end);
        }
        return faces;
    }

    private static boolean runsHorizontally(Direction side, Direction.Axis runAxis) {
        return side.getAxis() == Direction.Axis.Y ? runAxis == Direction.Axis.X : runAxis != Direction.Axis.Y;
    }

    private static float[] uv(float x1, float y1, float x2, float y2) {
        return new float[]{x1 / TEX_SIZE, y1 / TEX_SIZE, x2 / TEX_SIZE, y2 / TEX_SIZE};
    }

    private static void putBox(VertexConsumer builder, PoseStack.Pose pose, QuadBox box, int light) {
        double[] c = box.coords();
        float x1 = (float) c[0] / 16.0f;
        float y1 = (float) c[1] / 16.0f;
        float z1 = (float) c[2] / 16.0f;
        float x2 = (float) c[3] / 16.0f;
        float y2 = (float) c[4] / 16.0f;
        float z2 = (float) c[5] / 16.0f;

        float[][] f = box.faceUvs();
        if (f[Direction.DOWN.ordinal()] != null) {
            putFace(builder, pose, Direction.DOWN, f[Direction.DOWN.ordinal()], light,
                    x1, y1, z2, x1, y1, z1, x2, y1, z1, x2, y1, z2);
        }
        if (f[Direction.UP.ordinal()] != null) {
            putFace(builder, pose, Direction.UP, f[Direction.UP.ordinal()], light,
                    x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1);
        }
        if (f[Direction.NORTH.ordinal()] != null) {
            putFace(builder, pose, Direction.NORTH, f[Direction.NORTH.ordinal()], light,
                    x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1);
        }
        if (f[Direction.SOUTH.ordinal()] != null) {
            putFace(builder, pose, Direction.SOUTH, f[Direction.SOUTH.ordinal()], light,
                    x2, y1, z2, x2, y2, z2, x1, y2, z2, x1, y1, z2);
        }
        if (f[Direction.WEST.ordinal()] != null) {
            putFace(builder, pose, Direction.WEST, f[Direction.WEST.ordinal()], light,
                    x1, y1, z2, x1, y2, z2, x1, y2, z1, x1, y1, z1);
        }
        if (f[Direction.EAST.ordinal()] != null) {
            putFace(builder, pose, Direction.EAST, f[Direction.EAST.ordinal()], light,
                    x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2);
        }
    }

    private static void putFace(VertexConsumer builder, PoseStack.Pose pose, Direction face, float[] uvRect, int light,
                                float x1, float y1, float z1,
                                float x2, float y2, float z2,
                                float x3, float y3, float z3,
                                float x4, float y4, float z4) {
        float u0 = uvRect[0];
        float v0 = uvRect[1];
        float u1 = uvRect[2];
        float v1 = uvRect[3];

        putVertex(builder, pose, x1, y1, z1, u0, v1, face, light);
        putVertex(builder, pose, x2, y2, z2, u0, v0, face, light);
        putVertex(builder, pose, x3, y3, z3, u1, v0, face, light);
        putVertex(builder, pose, x4, y4, z4, u1, v1, face, light);
    }

    private static void putVertex(VertexConsumer builder, PoseStack.Pose pose, float x, float y, float z, float u, float v, Direction face, int light) {
        Vec3i normal = face.getUnitVec3i();
        builder.addVertex(pose.pose(), x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, normal.getX(), normal.getY(), normal.getZ());
    }

    public record QuadBox(double[] coords, float[][] faceUvs) {
    }

    public static class RenderState extends BlockEntityRenderState {
        public final List<QuadBox> boxes = new ArrayList<>();
    }
}
