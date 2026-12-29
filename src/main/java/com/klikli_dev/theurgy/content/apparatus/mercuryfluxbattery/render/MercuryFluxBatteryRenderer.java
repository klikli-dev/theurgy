// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.render;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.config.ClientConfig;
import com.klikli_dev.theurgy.config.ClientConfig.BatteryLightQuality;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryLight;
import com.klikli_dev.theurgy.content.render.RenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Draws the light inside the mercury flux battery. Metal and glass are not drawn here: they are the baked parts of the
 * multipart block model and belong to the chunk mesh.
 * <p>
 * The light is drawn before translucent terrain, so the front glass covers it, and it is hidden by everything solid,
 * including the dark back wall of the jar.
 */
public class MercuryFluxBatteryRenderer implements BlockEntityRenderer<MercuryFluxBatteryBlockEntity, MercuryFluxBatteryRenderer.MercuryFluxBatteryRenderState> {

    private static final RenderType SOFT = RenderTypes.fluxLight(Theurgy.loc("textures/effect/mercury_flux_soft.png"));
    private static final RenderType STREAKS = RenderTypes.fluxLight(Theurgy.loc("textures/effect/mercury_flux_beam.png"));
    private static final RenderType GLOWS = RenderTypes.fluxLight(Theurgy.loc("textures/effect/mercury_flux_glow.png"));

    /** Only used on the render thread. */
    private static final MercuryFluxBatteryLight LIGHT = new MercuryFluxBatteryLight();
    private static final BufferSink BUFFER_SINK = new BufferSink();

    /** The halos of the bulbs reach this far out of the block. */
    private static final double HALO = 0.3;

    public MercuryFluxBatteryRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public MercuryFluxBatteryRenderState createRenderState() {
        return new MercuryFluxBatteryRenderState();
    }

    @Override
    public int getViewDistance() {
        return ClientConfig.get().rendering.batteryLightMaxDistance.get();
    }

    @Override
    public AABB getRenderBoundingBox(MercuryFluxBatteryBlockEntity blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(HALO);
    }

    @Override
    public void extractRenderState(MercuryFluxBatteryBlockEntity blockEntity, MercuryFluxBatteryRenderState state,
                                   float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(blockEntity, state, breakProgress);
        BlockPos pos = blockEntity.getBlockPos();
        Level level = blockEntity.getLevel();
        MercuryFluxBatteryLight.View view = state.view;
        view.columnIndex = blockEntity.getColumnIndex();
        view.columnHeight = blockEntity.getColumnHeight();
        view.fill = blockEntity.getDisplayedFill(partialTick);
        view.time = level == null ? 0.0 : (level.getGameTime() + (double) partialTick) / 20.0;
        view.cameraX = cameraPosition.x - pos.getX();
        view.cameraY = cameraPosition.y - pos.getY();
        view.cameraZ = cameraPosition.z - pos.getZ();
        view.worldX = pos.getX();
        view.worldY = pos.getY();
        view.worldZ = pos.getZ();
        int connections = blockEntity.getConnectionMask();
        view.linkEast = (connections & 1 << Direction.EAST.get3DDataValue()) != 0;
        view.linkWest = (connections & 1 << Direction.WEST.get3DDataValue()) != 0;
        view.linkSouth = (connections & 1 << Direction.SOUTH.get3DDataValue()) != 0;
        view.linkNorth = (connections & 1 << Direction.NORTH.get3DDataValue()) != 0;
        ClientConfig.Rendering rendering = ClientConfig.get().rendering;
        BatteryLightQuality quality = rendering.batteryLightQuality.get();
        view.streakStride = quality == BatteryLightQuality.REDUCED ? 2 : 1;
        view.streaks = quality != BatteryLightQuality.MINIMAL;
        view.streakHeads = quality != BatteryLightQuality.MINIMAL;
        view.linkPulses = quality != BatteryLightQuality.MINIMAL;
        view.detailFromCamera(rendering.batteryLightNearDistance.get(), rendering.batteryLightMidDistance.get());
    }

    @Override
    public void submit(MercuryFluxBatteryRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        submitLight(state.view, poseStack, submitNodeCollector);
    }

    /**
     * Submits the light of one jar. Also used by the item renderer.
     */
    static void submitLight(MercuryFluxBatteryLight.View view, PoseStack poseStack, OrderedSubmitNodeCollector submitNodeCollector) {
        submitNodeCollector.submitCustomGeometry(poseStack, SOFT, (pose, builder) -> {
            BUFFER_SINK.prepare(pose, builder);
            LIGHT.emitSoft(view, BUFFER_SINK);
        });
        if (view.streaks && view.detail != MercuryFluxBatteryLight.Detail.FAR) {
            submitNodeCollector.submitCustomGeometry(poseStack, STREAKS, (pose, builder) -> {
                BUFFER_SINK.prepare(pose, builder);
                LIGHT.emitStreaksPrimitive(view, BUFFER_SINK);
            });
        }
        submitNodeCollector.submitCustomGeometry(poseStack, GLOWS, (pose, builder) -> {
            BUFFER_SINK.prepare(pose, builder);
            LIGHT.emitGlows(view, BUFFER_SINK);
        });
    }

    /**
     * Writes vertices straight into the buffer after transforming them by the pose once per call, without the
     * temporary vector that the default {@link VertexConsumer#addVertex(PoseStack.Pose, float, float, float)} allocates
     * for every vertex.
     */
    private static final class BufferSink implements MercuryFluxBatteryLight.VertexSink, MercuryFluxBatteryLight.FloatVertexSink {
        private VertexConsumer builder;
        private float m00;
        private float m01;
        private float m02;
        private float m10;
        private float m11;
        private float m12;
        private float m20;
        private float m21;
        private float m22;
        private float m30;
        private float m31;
        private float m32;

        void prepare(PoseStack.Pose pose, VertexConsumer builder) {
            Matrix4f matrix = pose.pose();
            this.m00 = matrix.m00();
            this.m01 = matrix.m01();
            this.m02 = matrix.m02();
            this.m10 = matrix.m10();
            this.m11 = matrix.m11();
            this.m12 = matrix.m12();
            this.m20 = matrix.m20();
            this.m21 = matrix.m21();
            this.m22 = matrix.m22();
            this.m30 = matrix.m30();
            this.m31 = matrix.m31();
            this.m32 = matrix.m32();
            this.builder = builder;
        }

        @Override
        public void vertex(double x, double y, double z, float u, float v, int argb) {
            this.vertex((float) x, (float) y, (float) z, u, v, argb);
        }

        @Override
        public void vertex(float x, float y, float z, float u, float v, int argb) {
            float tx = this.m00 * x + this.m10 * y + this.m20 * z + this.m30;
            float ty = this.m01 * x + this.m11 * y + this.m21 * z + this.m31;
            float tz = this.m02 * x + this.m12 * y + this.m22 * z + this.m32;
            this.builder.addVertex(tx, ty, tz).setColor(argb).setUv(u, v);
        }
    }

    public static class MercuryFluxBatteryRenderState extends BlockEntityRenderState {
        final MercuryFluxBatteryLight.View view = new MercuryFluxBatteryLight.View();
    }
}