// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logistics.render;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.config.ClientConfig;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorEffectGeometry;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorGeometry;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlock;
import static com.klikli_dev.theurgy.content.render.RenderTypes.logisticsGlowPipeline;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorVisual;
import com.klikli_dev.theurgy.logistics.LogisticsTransferManager;
import com.klikli_dev.theurgy.logistics.WireRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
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
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Renders the floating terminal of logistics connectors and their energy effect between connector and terminal.
 * Terminal rotation and effect transitions are driven by accumulated time, so speed changes never jump. The effect
 * geometry comes from the client-free {@link LogisticsConnectorEffectGeometry}; this renderer only writes its vertex
 * arrays to the entity translucent render types and draws the terminal mesh with the world light.
 */
public class LogisticsConnectorRenderer<T extends BlockEntity & LogisticsConnectorVisual>
        implements BlockEntityRenderer<T, LogisticsConnectorRenderer.RenderState> {

    private static final Identifier STREAK_TEXTURE = Theurgy.loc("textures/effect/logistics_effect_streak.png");
    private static final Identifier STRAND_TEXTURE = Theurgy.loc("textures/effect/logistics_effect_strand.png");
    private static final Identifier DROPLET_TEXTURE = Theurgy.loc("textures/effect/logistics_effect_droplet.png");
    private static final Identifier GLOW_TEXTURE = Theurgy.loc("textures/effect/logistics_effect_glow.png");

    // Full-bright alpha blended layers: the vanilla "eyes" pipeline skips cardinal lighting and has no alpha cutout,
    // so soft textured ribbons keep their vertex colour on both bright and dark backgrounds.
    private static final RenderType STREAK_EFFECT = translucentEffect(STREAK_TEXTURE);
    private static final RenderType STRAND_EFFECT = translucentEffect(STRAND_TEXTURE);
    private static final RenderType DROPLET_EFFECT = translucentEffect(DROPLET_TEXTURE);
    // Additive halo/spark layer, using the shared logistics glow pipeline. The glow texture
    // carries its falloff in RGB and is premultiplied by the vertex alpha in putEffectVertices.
    private static final RenderType GLOW_EFFECT = additiveGlowEffect(GLOW_TEXTURE);

    public static final int VIEW_DISTANCE = 48;
    private static final double EFFECT_DISTANCE_SQR = 32.0 * 32.0;
    private static final float TWO_PI = (float) (Math.PI * 2.0);

    private static final Map<BlockEntity, VisualState> STATES =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static RenderType translucentEffect(Identifier texture) {
        return RenderType.create("theurgy_logistics_effect", RenderSetup.builder(RenderPipelines.EYES)
                .withTexture("Sampler0", texture)
                .createRenderSetup());
    }

    private static RenderType additiveGlowEffect(Identifier texture) {
        return RenderType.create("theurgy_logistics_effect_glow", RenderSetup.builder(logisticsGlowPipeline())
                .withTexture("Sampler0", texture)
                .useOverlay()
                .useLightmap()
                .createRenderSetup());
    }

    public static void clearStateCache() {
        STATES.clear();
    }

    private final LogisticsConnectorKind kind;

    public LogisticsConnectorRenderer(LogisticsConnectorKind kind) {
        this.kind = kind;
    }

    @Override
    public RenderState createRenderState() {
        return new RenderState();
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public void extractRenderState(T blockEntity, RenderState state, float partialTick, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(blockEntity, state, breakProgress);
        extractVisualState(blockEntity, this.kind, state, partialTick, cameraPosition);
    }

    /**
     * Extracts terminal rotation and beam-effect state for any logistics connector block entity so GeckoLib-backed
     * connector renderers can share the exact same animation, effect culling, and state cache.
     */
    public static <T extends BlockEntity & LogisticsConnectorVisual> void extractVisualState(
            T blockEntity, LogisticsConnectorKind kind, RenderState state, float partialTick, Vec3 cameraPosition) {
        Level level = blockEntity.getLevel();
        if (level == null) {
            state.renderEffect = false;
            state.effectMesh = null;
            return;
        }
        BlockState blockState = blockEntity.getBlockState();
        if (!(blockState.getBlock() instanceof DirectionalBlock)) {
            state.renderEffect = false;
            state.effectMesh = null;
            return;
        }
        Direction facing = blockState.getValue(DirectionalBlock.FACING);
        LogisticsConnectorDirection direction = kind == LogisticsConnectorKind.FLUX
                ? LogisticsConnectorDirection.PUTS_IN
                : blockState.getValue(LogisticsConnectorDirection.PROPERTY);
        var effectKind = LogisticsConnectorEffectGeometry.effectKind(kind, direction);

        boolean enabled = blockEntity.isEnabled() && !blockEntity.isRedstonePowered();
        boolean hasWire = WireRenderer.get().hasWireAt(blockEntity.getBlockPos());
        boolean connected = enabled && hasWire;
        boolean transferring;
        if (kind == LogisticsConnectorKind.FLUX) {
            transferring = blockState.hasProperty(LogisticsMercuryFluxConnectorBlock.ACTIVE)
                    && blockState.getValue(LogisticsMercuryFluxConnectorBlock.ACTIVE);
        } else {
            transferring = LogisticsTransferManager.get().isTransferring(blockEntity.getBlockPos());
        }

        BlockPos pos = blockEntity.getBlockPos();
        int seed = pos.hashCode();
        double now = level.getGameTime() + partialTick;
        VisualState visual = STATES.computeIfAbsent(blockEntity, ignored -> VisualState.create(seed, now));
        float delta = Mth.clamp((float) (now - visual.lastTime), 0.0F, 20.0F);
        visual.lastTime = now;
        visual.advance(effectKind, connected, transferring, delta);

        state.lightCoords = blockEntity.getLevel() != null ? state.lightCoords : LightCoordsUtil.FULL_BRIGHT;
        state.facing = facing;
        state.direction = direction;
        state.effectKind = effectKind;
        state.rotationDegrees = visual.rotationDegrees;
        state.transferBlend = visual.transferBlend;
        state.visibility = visual.visibility;
        state.timeTicks = (float) now + (Math.floorMod(seed, 256)) * 0.137F;
        state.flowPhase = visual.flowPhase;
        state.shapeCycle = visual.shapeCycle;
        state.spinRadians = visual.spinRadians;
        state.seed = seed;
        state.cameraLocal = cameraPosition.subtract(Vec3.atLowerCornerOf(pos));
        double distanceSqr = cameraPosition.distanceToSqr(Vec3.atCenterOf(pos));
        state.renderEffect = visual.visibility > 0.001F
                && distanceSqr <= EFFECT_DISTANCE_SQR
                && ClientConfig.get().rendering.enableConnectorEffects.get();
        state.effectMesh = null;
        if (state.renderEffect) {
            if (visual.effectMesh == null) {
                visual.effectMesh = new LogisticsConnectorEffectGeometry.Mesh();
            }
            LogisticsConnectorEffectGeometry.build(visual.effectMesh, state.effectKind, state.facing,
                    state.transferBlend, state.visibility, state.timeTicks, state.flowPhase, state.shapeCycle,
                    state.spinRadians, state.seed, state.cameraLocal);
            state.effectMesh = visual.effectMesh;
        }
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        submitVisuals(this.kind, state, poseStack, submitNodeCollector);
    }

    /**
     * Submits the floating terminal and beam effect geometry previously extracted into {@code state}.
     */
    public static void submitVisuals(LogisticsConnectorKind kind, RenderState state, PoseStack poseStack,
                                     SubmitNodeCollector submitNodeCollector) {
        if (state.renderEffect && state.effectMesh != null) {
            submitEffectLayer(state, poseStack, submitNodeCollector, LogisticsConnectorEffectGeometry.LAYER_STREAK, STREAK_EFFECT, false);
            submitEffectLayer(state, poseStack, submitNodeCollector, LogisticsConnectorEffectGeometry.LAYER_STRAND, STRAND_EFFECT, false);
            submitEffectLayer(state, poseStack, submitNodeCollector, LogisticsConnectorEffectGeometry.LAYER_DROPLET, DROPLET_EFFECT, false);
            submitEffectLayer(state, poseStack, submitNodeCollector, LogisticsConnectorEffectGeometry.LAYER_GLOW, GLOW_EFFECT, true);
        }
        submitTerminal(kind, state, poseStack, submitNodeCollector);
    }

    private static void submitEffectLayer(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                          int layer, RenderType renderType, boolean additive) {
        var mesh = state.effectMesh;
        if (mesh == null) {
            return;
        }
        int vertexCount = mesh.vertexCount(layer);
        if (vertexCount <= 0) {
            return;
        }
        float[] vertices = mesh.vertices(layer);
        submitNodeCollector.submitCustomGeometry(poseStack, renderType,
                (pose, builder) -> putEffectVertices(builder, pose, vertices, vertexCount, additive));
    }

    private static void putEffectVertices(VertexConsumer builder, PoseStack.Pose pose, float[] vertices, int vertexCount,
                                          boolean additive) {
        int stride = LogisticsConnectorEffectGeometry.FLOATS_PER_VERTEX;
        for (int i = 0; i < vertexCount; i++) {
            int offset = i * stride;
            float red = vertices[offset + 5];
            float green = vertices[offset + 6];
            float blue = vertices[offset + 7];
            float alpha = vertices[offset + 8];
            if (additive) {
                // Additive blending ignores the alpha channel; premultiply so the fade and per-quad alpha still apply.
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
                    // Both effect pipelines read the vertex normal through the entity shader; an upright normal keeps
                    // the additive glow at full brightness.
                    .setNormal(pose, 0.0F, 1.0F, 0.0F);
        }
    }

    private static void submitTerminal(LogisticsConnectorKind kind, RenderState state, PoseStack poseStack,
                                       SubmitNodeCollector submitNodeCollector) {
        var terminal = LogisticsConnectorTerminalMesh.get();
        if (terminal.parts().isEmpty()) {
            return;
        }
        Vec3 center = LogisticsConnectorGeometry.terminalCenterLocal(state.facing, kind, state.direction);
        Quaternionf rotation = new Quaternionf().rotationAxis(
                (float) Math.toRadians(state.rotationDegrees),
                state.facing.getStepX(), state.facing.getStepY(), state.facing.getStepZ());
        poseStack.pushPose();
        poseStack.translate((float) center.x, (float) center.y, (float) center.z);
        poseStack.mulPose(rotation);
        poseStack.translate(-0.5F, -0.5F, -0.5F);
        for (var part : terminal.parts()) {
            int light = state.lightCoords;
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(part.texture()),
                    (pose, builder) -> putTerminalVertices(builder, pose, part.vertices(), light));
        }
        poseStack.popPose();
    }

    private static void putTerminalVertices(VertexConsumer builder, PoseStack.Pose pose, float[] vertices, int light) {
        int stride = 8;
        for (int i = 0; i < vertices.length; i += stride) {
            builder.addVertex(pose, vertices[i], vertices[i + 1], vertices[i + 2])
                    .setColor(255, 255, 255, 255)
                    .setUv(vertices[i + 3], vertices[i + 4])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, vertices[i + 5], vertices[i + 6], vertices[i + 7]);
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

    public static class RenderState extends BlockEntityRenderState {
        public Direction facing = Direction.UP;
        public LogisticsConnectorDirection direction = LogisticsConnectorDirection.PUTS_IN;
        public LogisticsConnectorEffectGeometry.EffectKind effectKind = LogisticsConnectorEffectGeometry.EffectKind.ITEM_IN;
        public float rotationDegrees;
        public float transferBlend;
        public float visibility;
        public float timeTicks;
        public float flowPhase;
        public float shapeCycle;
        public float spinRadians;
        public int seed;
        public Vec3 cameraLocal = Vec3.ZERO;
        public boolean renderEffect;
        public LogisticsConnectorEffectGeometry.Mesh effectMesh;
    }

    private static final class VisualState {
        private float rotationDegrees;
        private float transferBlend;
        private float visibility;
        private float flowPhase;
        private float shapeCycle;
        private float spinRadians;
        private double lastTime;
        private LogisticsConnectorEffectGeometry.Mesh effectMesh;

        private static VisualState create(int seed, double now) {
            VisualState state = new VisualState();
            state.rotationDegrees = Math.floorMod(seed, 360);
            state.flowPhase = Math.floorMod(seed * 31, 1000) / 1000.0F;
            state.shapeCycle = Math.floorMod(seed * 17, 20);
            state.spinRadians = (Math.floorMod(seed * 13, 1024) / 1024.0F) * TWO_PI;
            state.lastTime = now;
            return state;
        }

        private void advance(LogisticsConnectorEffectGeometry.EffectKind kind, boolean connected, boolean transferring, float delta) {
            float targetTransfer = connected && transferring ? 1.0F : 0.0F;
            this.transferBlend = moveTowards(this.transferBlend, targetTransfer, delta / 4.0F);
            float targetVisibility = connected ? 1.0F : 0.0F;
            if (targetVisibility > this.visibility) {
                this.visibility = moveTowards(this.visibility, targetVisibility, delta / 10.0F);
            } else {
                this.visibility = moveTowards(this.visibility, targetVisibility, delta / 6.0F);
            }
            if (connected) {
                this.rotationDegrees += LogisticsConnectorEffectGeometry.terminalRotationDegreesPerTick(this.transferBlend) * delta;
                this.rotationDegrees %= 360.0F;
            }
            if (connected || this.visibility > 0.0F) {
                this.flowPhase += LogisticsConnectorEffectGeometry.flowPhaseSpeed(kind, this.transferBlend) * delta;
                this.flowPhase %= 1.0F;
                this.shapeCycle += LogisticsConnectorEffectGeometry.shapeCycleSpeed(kind, this.transferBlend) * delta;
                this.shapeCycle %= 20.0F;
                this.spinRadians += LogisticsConnectorEffectGeometry.fluxSpinRadiansPerTick(this.transferBlend) * delta;
                this.spinRadians %= TWO_PI;
            }
        }
    }
}
