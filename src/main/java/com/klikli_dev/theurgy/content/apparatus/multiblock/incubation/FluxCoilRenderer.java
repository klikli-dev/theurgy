// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import static com.klikli_dev.theurgy.content.render.RenderTypes.logisticsGlowPipeline;

/**
 * Renders the flux coil with a smoothly pulsing blue core glowmask while active and jagged cyan
 * electrical arcs dancing around the copper windings.
 */
public class FluxCoilRenderer extends ApparatusGeoBlockRenderer<FluxCoilBlockEntity> {

    private static final Identifier GLOWMASK_TEXTURE = Theurgy.loc("textures/block/flux_coil_active_glowmask.png");
    private static final Identifier STREAK_TEXTURE = Theurgy.loc("textures/effect/logistics_effect_streak.png");
    private static final Identifier GLOW_TEXTURE = Theurgy.loc("textures/effect/logistics_effect_glow.png");

    private static final RenderType STREAK_EFFECT = RenderType.create("theurgy_flux_coil_arc",
            RenderSetup.builder(RenderPipelines.EYES)
                    .withTexture("Sampler0", STREAK_TEXTURE)
                    .createRenderSetup());
    private static final RenderType GLOW_EFFECT = RenderType.create("theurgy_flux_coil_arc_glow",
            RenderSetup.builder(logisticsGlowPipeline())
                    .withTexture("Sampler0", GLOW_TEXTURE)
                    .useOverlay()
                    .useLightmap()
                    .createRenderSetup());

    private static final DataTicket<Float> GLOW_INTENSITY = DataTicket.create("theurgy_flux_coil_glow_intensity", Float.class);
    private static final DataTicket<FluxCoilEffectGeometry.Mesh> ARC_MESH = DataTicket.create("theurgy_flux_coil_arc_mesh", FluxCoilEffectGeometry.Mesh.class);

    private static final double EFFECT_DISTANCE_SQR = 32.0 * 32.0;

    private static final Map<FluxCoilBlockEntity, VisualState> STATES =
            Collections.synchronizedMap(new WeakHashMap<>());

    public static void clearStateCache() {
        STATES.clear();
    }

    public FluxCoilRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.single("flux_coil"),
                be -> be.getBlockState().hasProperty(FluxCoilBlock.ACTIVE)
                        && be.getBlockState().getValue(FluxCoilBlock.ACTIVE),
                false, false, false);
        this.withRenderLayer(new PulsingGlowLayer(this));
    }

    @Override
    public void extractRenderState(FluxCoilBlockEntity blockEntity, RenderState renderState, float partialTick,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, renderState, partialTick, cameraPosition, breakProgress);
        Level level = blockEntity.getLevel();
        if (level == null) {
            return;
        }
        BlockState blockState = blockEntity.getBlockState();
        boolean active = blockState.hasProperty(FluxCoilBlock.ACTIVE) && blockState.getValue(FluxCoilBlock.ACTIVE);
        Direction facing = blockState.hasProperty(FluxCoilBlock.FACING)
                ? blockState.getValue(FluxCoilBlock.FACING)
                : Direction.NORTH;

        BlockPos pos = blockEntity.getBlockPos();
        int seed = pos.hashCode();
        double now = level.getGameTime() + partialTick;
        VisualState visual = STATES.computeIfAbsent(blockEntity, ignored -> VisualState.create(seed, now));
        float delta = Mth.clamp((float) (now - visual.lastTime), 0.0F, 20.0F);
        visual.lastTime = now;
        visual.advance(active, delta);

        float timeTicks = (float) now + Math.floorMod(seed, 256) * 0.137F;
        float glowIntensity = FluxCoilEffectGeometry.glowIntensity(timeTicks, visual.activeBlend);
        renderState.addGeckolibData(GLOW_INTENSITY, glowIntensity);

        double distanceSqr = cameraPosition.distanceToSqr(Vec3.atCenterOf(pos));
        if (visual.activeBlend > 0.001F && distanceSqr <= EFFECT_DISTANCE_SQR) {
            if (visual.arcMesh == null) {
                visual.arcMesh = new FluxCoilEffectGeometry.Mesh();
            }
            Vec3 cameraLocal = cameraPosition.subtract(Vec3.atLowerCornerOf(pos));
            FluxCoilEffectGeometry.build(visual.arcMesh, facing, visual.activeBlend, timeTicks,
                    visual.flowPhase, visual.shapeCycle, seed, cameraLocal);
            renderState.addGeckolibData(ARC_MESH, visual.arcMesh);
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        FluxCoilEffectGeometry.Mesh mesh = state.getGeckolibData(ARC_MESH);
        if (mesh != null) {
            submitEffectLayer(mesh, poseStack, submitNodeCollector, FluxCoilEffectGeometry.LAYER_STREAK, STREAK_EFFECT, false);
            submitEffectLayer(mesh, poseStack, submitNodeCollector, FluxCoilEffectGeometry.LAYER_GLOW, GLOW_EFFECT, true);
        }
    }

    private static void submitEffectLayer(FluxCoilEffectGeometry.Mesh mesh, PoseStack poseStack,
                                          SubmitNodeCollector submitNodeCollector, int layer,
                                          RenderType renderType, boolean additive) {
        int vertexCount = mesh.vertexCount(layer);
        if (vertexCount <= 0) {
            return;
        }
        float[] vertices = mesh.vertices(layer);
        submitNodeCollector.submitCustomGeometry(poseStack, renderType,
                (pose, builder) -> putEffectVertices(builder, pose, vertices, vertexCount, additive));
    }

    private static void putEffectVertices(VertexConsumer builder, PoseStack.Pose pose, float[] vertices,
                                          int vertexCount, boolean additive) {
        int stride = FluxCoilEffectGeometry.FLOATS_PER_VERTEX;
        for (int i = 0; i < vertexCount; i++) {
            int offset = i * stride;
            float red = vertices[offset + 5];
            float green = vertices[offset + 6];
            float blue = vertices[offset + 7];
            float alpha = vertices[offset + 8];
            if (additive) {
                red *= alpha;
                green *= alpha;
                blue *= alpha;
                alpha = 1.0F;
            }
            builder.addVertex(pose, vertices[offset], vertices[offset + 1], vertices[offset + 2])
                    .setColor(toByte(red), toByte(green), toByte(blue), toByte(alpha))
                    .setUv(vertices[offset + 3], vertices[offset + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightCoordsUtil.FULL_BRIGHT)
                    .setNormal(pose, 0.0F, 1.0F, 0.0F);
        }
    }

    private static int toByte(float value) {
        return Mth.clamp(Math.round(value * 255.0F), 0, 255);
    }

    private static float moveTowards(float current, float target, float maxDelta) {
        if (current < target) {
            return Math.min(target, current + maxDelta);
        }
        return Math.max(target, current - maxDelta);
    }

    private static final class PulsingGlowLayer extends GeoRenderLayer<FluxCoilBlockEntity, Void, RenderState> {

        private PulsingGlowLayer(GeoRenderer<FluxCoilBlockEntity, Void, RenderState> renderer) {
            super(renderer);
        }

        @Override
        protected Identifier getTextureResource(RenderState renderState) {
            return GLOWMASK_TEXTURE;
        }

        @Override
        public void submitRenderTask(RenderPassInfo<RenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
            if (!renderPassInfo.willRender() || renderPassInfo.model().isMissingno()) {
                return;
            }
            float intensity = renderPassInfo.renderState().getOrDefaultGeckolibData(GLOW_INTENSITY, 0.0F);
            if (intensity <= 0.005F) {
                return;
            }
            int channel = toByte(intensity);
            int argb = (255 << 24) | (channel << 16) | (channel << 8) | channel;
            RenderType renderType = RenderTypes.eyes(GLOWMASK_TEXTURE);
            renderTasks.submitCustomGeometry(renderPassInfo.poseStack(), renderType, (pose, vertexConsumer) -> {
                PoseStack poseStack = renderPassInfo.poseStack();
                poseStack.pushPose();
                poseStack.last().set(pose);
                renderPassInfo.renderPosed(() -> renderPassInfo.model().render(
                        renderPassInfo, vertexConsumer, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, argb));
                poseStack.popPose();
            });
        }
    }

    private static final class VisualState {
        private float activeBlend;
        private float flowPhase;
        private float shapeCycle;
        private double lastTime;
        private FluxCoilEffectGeometry.@Nullable Mesh arcMesh;

        private static VisualState create(int seed, double now) {
            VisualState state = new VisualState();
            state.flowPhase = Math.floorMod(seed * 31, 1000) / 1000.0F;
            state.shapeCycle = Math.floorMod(seed * 17, 200);
            state.lastTime = now;
            return state;
        }

        private void advance(boolean active, float delta) {
            float target = active ? 1.0F : 0.0F;
            this.activeBlend = moveTowards(this.activeBlend, target, delta / 8.0F);
            if (this.activeBlend > 0.0F) {
                this.flowPhase = (this.flowPhase + FluxCoilEffectGeometry.flowPhaseSpeed() * delta) % 1.0F;
                this.shapeCycle = (this.shapeCycle + FluxCoilEffectGeometry.shapeCycleSpeed() * delta) % 10000.0F;
            }
        }
    }
}
