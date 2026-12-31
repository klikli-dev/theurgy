// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux.render;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

import static com.klikli_dev.theurgy.content.render.RenderTypes.fluxLight;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

/**
 * Shared renderer for mercury flux transmitter and relay: GeckoLib model with active texture/glowmask and off/start/on/stop
 * animation, plus the extruded mercury flux beam while flux really flows. Geometry generation is in the client-free
 * {@link MercuryFluxBeamGeometry}; this class only converts its quads to vertices and fades the beam smoothly.
 */
public abstract class MercuryFluxTransporterRenderer<T extends MercuryFluxTransporterBlockEntity>
        extends ApparatusGeoBlockRenderer<T> {

    protected static final Identifier SOFT_TEXTURE = Theurgy.loc("textures/effect/mercury_flux_soft.png");
    protected static final Identifier BEAM_TEXTURE = Theurgy.loc("textures/effect/mercury_flux_beam.png");
    protected static final Identifier GLOW_TEXTURE = Theurgy.loc("textures/effect/mercury_flux_glow.png");
    private static final RenderType CORE_RENDER_TYPE = fluxLight(SOFT_TEXTURE);

    public static final DataTicket<Vec3> BEAM_TARGET = DataTicket.create("theurgy_transporter_beam_target", Vec3.class);
    public static final DataTicket<Vec3> BEAM_SOURCE = DataTicket.create("theurgy_transporter_beam_source", Vec3.class);
    public static final DataTicket<Float> BEAM_TIME = DataTicket.create("theurgy_transporter_beam_time", Float.class);
    public static final DataTicket<Float> BEAM_FADE = DataTicket.create("theurgy_transporter_beam_fade", Float.class);
    public static final DataTicket<Vec3> CAMERA_POS = DataTicket.create("theurgy_transporter_camera_pos", Vec3.class);
    public static final DataTicket<Direction> TRANSPORTER_FACING = DataTicket.create("theurgy_transporter_facing", Direction.class);

    protected static final Vector3f ROTATION_PIVOT = new Vector3f(0.0F, 0.5F, 0.0F);
    protected static final float FADE_TICKS = 5.0F;

    private static final Map<MercuryFluxTransporterBlockEntity, FadeState> FADE_STATES = new WeakHashMap<>();

    public static void clearFadeCache() {
        FADE_STATES.clear();
    }

    protected MercuryFluxTransporterRenderer(BlockEntityRendererProvider.Context context,
                                             ApparatusGeoModel<T> model,
                                             Predicate<T> activePredicate,
                                             boolean hasActiveGlowmask) {
        super(context, model, activePredicate, hasActiveGlowmask, false, false);
    }

    @Override
    protected @Nullable Direction getBlockStateDirection(T animatable) {
        BlockState state = animatable.getBlockState();
        return state.hasProperty(MercuryFluxTransporterBlock.FACING)
                ? state.getValue(MercuryFluxTransporterBlock.FACING)
                : null;
    }

    @Override
    protected void tryRotateByBlockstate(RenderPassInfo<RenderState> passInfo, PoseStack poseStack) {
        Direction facing = passInfo.getGeckolibData(DIRECTION_FACING);
        if (facing == null || facing == Direction.UP) {
            return;
        }
        Quaternionf turn = MercuryFluxTransporterGeometry.rotationFor(facing);
        poseStack.translate(ROTATION_PIVOT.x, ROTATION_PIVOT.y, ROTATION_PIVOT.z);
        poseStack.mulPose(turn);
        poseStack.translate(-ROTATION_PIVOT.x, -ROTATION_PIVOT.y, -ROTATION_PIVOT.z);
    }

    @Override
    public void addRenderData(T animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        BlockState state = animatable.getBlockState();
        Direction facing = state.hasProperty(MercuryFluxTransporterBlock.FACING)
                ? state.getValue(MercuryFluxTransporterBlock.FACING) : Direction.UP;
        renderState.addGeckolibData(TRANSPORTER_FACING, facing);

        Level level = animatable.getLevel();
        double now = level != null ? level.getGameTime() + partialTick : 0.0;
        double timeSeconds = now / 20.0;
        float targetFade = animatable.isBeaming() ? 1.0F : 0.0F;
        FadeState previous = FADE_STATES.get(animatable);
        float fade;
        if (previous == null) {
            fade = targetFade;
        } else {
            double delta = Mth.clamp(now - previous.time, 0.0, 1.0);
            fade = moveTowards(previous.fade, targetFade, (float) (delta / FADE_TICKS));
        }
        if (fade <= 0.001F && targetFade == 0.0F) {
            FADE_STATES.remove(animatable);
        } else {
            FADE_STATES.put(animatable, new FadeState(fade, now));
        }
        renderState.addGeckolibData(BEAM_FADE, fade);
        renderState.addGeckolibData(BEAM_TIME, (float) now);

        this.addTransporterRenderData(animatable, renderState, partialTick, now, timeSeconds);

        BlockPos targetPos = animatable.getBeamTargetPos();
        if (targetPos != null) {
            renderState.addGeckolibData(BEAM_SOURCE, MercuryFluxTransporterBeamVisuals.originWorld(animatable, timeSeconds));
            renderState.addGeckolibData(BEAM_TARGET, MercuryFluxTransporterBeamVisuals.targetWorld(level, targetPos, timeSeconds));
        }
    }

    protected void addTransporterRenderData(T animatable, RenderState renderState, float partialTick,
                                            double nowTicks, double timeSeconds) {
    }

    @Override
    public void extractRenderState(T blockEntity, RenderState renderState, float partialTick,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, renderState, partialTick, cameraPosition, breakProgress);
        renderState.addGeckolibData(CAMERA_POS, cameraPosition);
    }

    protected double renderBoundingBoxInflate() {
        return 0.25;
    }

    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        BlockPos pos = blockEntity.getBlockPos();
        AABB box = new AABB(pos).inflate(this.renderBoundingBoxInflate());
        BlockPos targetPos = blockEntity.getBeamTargetPos();
        if (targetPos != null) {
            Vec3 start = blockEntity.getLineOfSightStartWorld();
            Vec3 end = Vec3.atCenterOf(targetPos);
            double minX = Math.min(box.minX, Math.min(start.x, end.x) - 0.8);
            double minY = Math.min(box.minY, Math.min(start.y, end.y) - 0.8);
            double minZ = Math.min(box.minZ, Math.min(start.z, end.z) - 0.8);
            double maxX = Math.max(box.maxX, Math.max(start.x, end.x) + 0.8);
            double maxY = Math.max(box.maxY, Math.max(start.y, end.y) + 0.8);
            double maxZ = Math.max(box.maxZ, Math.max(start.z, end.z) + 0.8);
            box = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
        }
        return box;
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (state.blockPos == null || !state.hasGeckolibData(BEAM_TARGET)) {
            return;
        }
        float fade = state.getOrDefaultGeckolibData(BEAM_FADE, 0.0F);
        if (fade <= 0.001F) {
            return;
        }
        Vec3 targetWorld = state.getOrDefaultGeckolibData(BEAM_TARGET, Vec3.ZERO);
        Vec3 sourceWorld = state.getOrDefaultGeckolibData(BEAM_SOURCE, Vec3.atCenterOf(state.blockPos));
        float time = state.getOrDefaultGeckolibData(BEAM_TIME, 0.0F);
        Vec3 cameraWorld = state.getOrDefaultGeckolibData(CAMERA_POS, Vec3.ZERO);
        Vec3 origin = Vec3.atLowerCornerOf(state.blockPos);
        Vec3 sourceLocal = sourceWorld.subtract(origin);
        Vec3 targetLocal = targetWorld.subtract(origin);
        Vec3 cameraLocal = cameraWorld.subtract(origin);

        MercuryFluxBeamGeometry.BeamMesh mesh = MercuryFluxBeamGeometry.build(sourceLocal, targetLocal, time, fade, cameraLocal);
        if (!mesh.core().isEmpty()) {
            submitNodeCollector.submitCustomGeometry(poseStack, CORE_RENDER_TYPE,
                    (pose, builder) -> drawLightQuads(builder, pose, mesh.core()));
        }
        if (!mesh.beam().isEmpty()) {
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(BEAM_TEXTURE),
                    (pose, builder) -> drawQuads(builder, pose, mesh.beam()));
        }
        if (!mesh.glow().isEmpty()) {
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(GLOW_TEXTURE),
                    (pose, builder) -> drawQuads(builder, pose, mesh.glow()));
        }
    }

    private static void drawLightQuads(VertexConsumer builder, PoseStack.Pose pose, List<MercuryFluxBeamGeometry.Quad> quads) {
        for (MercuryFluxBeamGeometry.Quad quad : quads) {
            putLightVertex(builder, pose, quad.a());
            putLightVertex(builder, pose, quad.b());
            putLightVertex(builder, pose, quad.c());
            putLightVertex(builder, pose, quad.d());
        }
    }

    private static void putLightVertex(VertexConsumer builder, PoseStack.Pose pose, MercuryFluxBeamGeometry.Vertex vertex) {
        builder.addVertex(pose, (float) vertex.pos().x, (float) vertex.pos().y, (float) vertex.pos().z)
                .setColor(vertex.argb())
                .setUv(vertex.u(), vertex.v());
    }

    private static void drawQuads(VertexConsumer builder, PoseStack.Pose pose, List<MercuryFluxBeamGeometry.Quad> quads) {
        for (MercuryFluxBeamGeometry.Quad quad : quads) {
            putVertex(builder, pose, quad.a());
            putVertex(builder, pose, quad.b());
            putVertex(builder, pose, quad.c());
            putVertex(builder, pose, quad.d());
        }
    }

    private static void putVertex(VertexConsumer builder, PoseStack.Pose pose, MercuryFluxBeamGeometry.Vertex vertex) {
        int color = vertex.argb();
        int alpha = (color >>> 24) & 0xFF;
        int red = (color >>> 16) & 0xFF;
        int green = (color >>> 8) & 0xFF;
        int blue = color & 0xFF;
        builder.addVertex(pose, (float) vertex.pos().x, (float) vertex.pos().y, (float) vertex.pos().z)
                .setColor(red, green, blue, alpha)
                .setUv(vertex.u(), vertex.v())
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT)
                .setNormal(pose, (float) vertex.normal().x, (float) vertex.normal().y, (float) vertex.normal().z);
    }

    private static float moveTowards(float current, float target, float maxDelta) {
        if (current < target) {
            return Math.min(target, current + maxDelta);
        }
        return Math.max(target, current - maxDelta);
    }

    private record FadeState(float fade, double time) {
    }
}
