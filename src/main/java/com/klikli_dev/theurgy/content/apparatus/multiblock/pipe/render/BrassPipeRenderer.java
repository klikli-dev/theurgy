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
import java.util.List;

/**
 * Renders a {@link BrassPipeBlockEntity} from {@link BrassPipeGeometry} using the 64x64 Theurgy brass pipe atlas.
 */
public class BrassPipeRenderer implements BlockEntityRenderer<BrassPipeBlockEntity, BrassPipeRenderer.RenderState> {

    private static final Identifier TEXTURE = Theurgy.loc("textures/block/brass_pipe.png");
    private static final float TEX_SIZE = 64.0f;

    /** Largest supported reach of a pipe into its neighbour, in blocks. */
    public static final double MAX_INSET = 0.25;

    private static final float[] UV_BORE = uv(0, 6, 4, 10);
    private static final float[] UV_HUB_SIDE = uv(16, 0, 20, 4);
    private static final float[] UV_HUB_CAP = uv(16, 6, 20, 10);
    private static final float[] UV_HOUSING = uv(24, 0, 29, 5);
    private static final float[] UV_BAND_H = uv(24, 8, 30, 10);
    private static final float[] UV_BAND_V = uv(32, 0, 34, 6);
    private static final float[] UV_BAND_CAP = uv(36, 0, 42, 6);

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
        int connMask = ApparatusPipe.connectionMask(blockState);
        addHubBoxes(out, BrassPipeGeometry.hubKind(blockState), connMask);

        for (Direction dir : Direction.values()) {
            if (!ApparatusPipe.isConnected(blockState, dir)) {
                continue;
            }
            PipeLane anchor = BrassPipeGeometry.partnerAnchor(level, pos, dir);
            for (BrassPipeGeometry.Segment seg : BrassPipeGeometry.armSegments(dir, anchor)) {
                addSegmentBox(out, seg);
            }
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

    private static void addHubBoxes(List<QuadBox> out, BrassPipeGeometry.HubKind kind, int connMask) {
        double[] hub = BrassPipeGeometry.hubBox();
        switch (kind) {
            case STUB -> {
                float[][] faces = new float[6][];
                for (Direction side : Direction.values()) {
                    if ((connMask & BrassPipeGeometry.faceBit(side)) != 0) {
                        continue;
                    }
                    faces[side.ordinal()] = side.getAxis() == Direction.Axis.Y ? UV_HUB_CAP : UV_HUB_SIDE;
                }
                out.add(new QuadBox(hub, faces));
            }
            case STRAIGHT_X -> addStraightHub(out, hub, Direction.Axis.X);
            case STRAIGHT_Y -> addStraightHub(out, hub, Direction.Axis.Y);
            case STRAIGHT_Z -> addStraightHub(out, hub, Direction.Axis.Z);
            case JOINT -> {
                out.add(new QuadBox(
                        new double[]{5.5, 5.5, 5.5, 10.5, 10.5, 10.5},
                        uniformFaces(UV_HOUSING)
                ));
                out.add(new QuadBox(
                        new double[]{5.2, 6.8, 5.2, 10.8, 9.2, 10.8},
                        bandFaces(Direction.Axis.Y)
                ));
                out.add(new QuadBox(
                        new double[]{5.22, 5.22, 6.82, 10.78, 10.78, 9.18},
                        bandFaces(Direction.Axis.Z)
                ));
                out.add(new QuadBox(
                        new double[]{6.84, 5.24, 5.24, 9.16, 10.76, 10.76},
                        bandFaces(Direction.Axis.X)
                ));
            }
        }
    }

    private static void addStraightHub(List<QuadBox> out, double[] hub, Direction.Axis runAxis) {
        float[][] faces = new float[6][];
        for (Direction side : Direction.values()) {
            if (side.getAxis() == runAxis) {
                continue;
            }
            faces[side.ordinal()] = pipeSideUv(side, runAxis, 4);
        }
        out.add(new QuadBox(hub, faces));
    }

    private static void addSegmentBox(List<QuadBox> out, BrassPipeGeometry.Segment seg) {
        float[][] faces = new float[6][];
        switch (seg.kind()) {
            case TUBE -> {
                Direction.Axis runAxis = seg.runAxis();
                if (runAxis == null) {
                    return;
                }
                int axisIdx = runAxis.ordinal();
                int lengthPx = Math.clamp((int) Math.round(seg.box()[axisIdx + 3] - seg.box()[axisIdx]), 1, 8);
                for (Direction side : Direction.values()) {
                    if ((seg.omittedFaceMask() & BrassPipeGeometry.faceBit(side)) != 0) {
                        continue;
                    }
                    if (side.getAxis() == runAxis) {
                        if (side == seg.boreFace()) {
                            faces[side.ordinal()] = UV_BORE;
                        }
                    } else {
                        faces[side.ordinal()] = pipeSideUv(side, runAxis, lengthPx);
                    }
                }
            }
            case JOG_CORNER -> {
                for (Direction side : Direction.values()) {
                    if ((seg.omittedFaceMask() & BrassPipeGeometry.faceBit(side)) != 0) {
                        continue;
                    }
                    faces[side.ordinal()] = UV_HOUSING;
                }
            }
            case JOG_BAND -> {
                Direction.Axis bandAxis = seg.runAxis() != null ? seg.runAxis() : Direction.Axis.Y;
                faces = bandFaces(bandAxis);
            }
        }
        out.add(new QuadBox(seg.box(), faces));
    }

    private static float[][] uniformFaces(float[] uvRect) {
        float[][] faces = new float[6][];
        for (int i = 0; i < 6; i++) {
            faces[i] = uvRect;
        }
        return faces;
    }

    private static float[][] bandFaces(Direction.Axis bandAxis) {
        float[][] faces = new float[6][];
        switch (bandAxis) {
            case Y -> {
                faces[Direction.NORTH.ordinal()] = UV_BAND_H;
                faces[Direction.SOUTH.ordinal()] = UV_BAND_H;
                faces[Direction.WEST.ordinal()] = UV_BAND_H;
                faces[Direction.EAST.ordinal()] = UV_BAND_H;
                faces[Direction.UP.ordinal()] = UV_BAND_CAP;
                faces[Direction.DOWN.ordinal()] = UV_BAND_CAP;
            }
            case Z -> {
                faces[Direction.NORTH.ordinal()] = UV_BAND_CAP;
                faces[Direction.SOUTH.ordinal()] = UV_BAND_CAP;
                faces[Direction.WEST.ordinal()] = UV_BAND_V;
                faces[Direction.EAST.ordinal()] = UV_BAND_V;
                faces[Direction.UP.ordinal()] = UV_BAND_H;
                faces[Direction.DOWN.ordinal()] = UV_BAND_H;
            }
            case X -> {
                faces[Direction.NORTH.ordinal()] = UV_BAND_V;
                faces[Direction.SOUTH.ordinal()] = UV_BAND_V;
                faces[Direction.WEST.ordinal()] = UV_BAND_CAP;
                faces[Direction.EAST.ordinal()] = UV_BAND_CAP;
                faces[Direction.UP.ordinal()] = UV_BAND_V;
                faces[Direction.DOWN.ordinal()] = UV_BAND_V;
            }
        }
        return faces;
    }

    private static float[] pipeSideUv(Direction side, Direction.Axis runAxis, int lengthPx) {
        boolean horizontalOnFace = switch (side) {
            case UP, DOWN -> runAxis == Direction.Axis.X;
            default -> runAxis != Direction.Axis.Y;
        };
        if (horizontalOnFace) {
            return uv(0, 0, lengthPx, 4);
        }
        return uv(10, 0, 14, lengthPx);
    }

    private static float[] uv(int x1, int y1, int x2, int y2) {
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
