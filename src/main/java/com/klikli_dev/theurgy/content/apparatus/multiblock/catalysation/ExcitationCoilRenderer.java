// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamGeometry;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.render.MercuryFluxTransporterBeamVisuals;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.ApparatusPipe;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeAnchorProvider;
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
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Renders the excitation coil with active texture and glowmask, hides the shard bone when nothing is loaded and,
 * while actually generating, draws restrained mercury flux arcs from shard to crystal and from crystal to the
 * battery receiving the flux. The beam geometry is the shared client-free {@link MercuryFluxBeamGeometry}.
 */
public class ExcitationCoilRenderer extends ApparatusGeoBlockRenderer<ExcitationCoilBlockEntity> {

    private static final Identifier SOFT_TEXTURE = Theurgy.loc("textures/effect/mercury_flux_soft.png");
    private static final Identifier BEAM_TEXTURE = Theurgy.loc("textures/effect/mercury_flux_beam.png");
    private static final Identifier GLOW_TEXTURE = Theurgy.loc("textures/effect/mercury_flux_glow.png");
    private static final RenderType CORE_RENDER_TYPE = fluxLight(SOFT_TEXTURE);

    private static final DataTicket<Boolean> LOADED = DataTicket.create("theurgy_excitation_coil_loaded", Boolean.class);
    private static final DataTicket<Direction> FACING = DataTicket.create("theurgy_excitation_coil_facing", Direction.class);
    private static final DataTicket<Vec3> TARGET_LOCAL = DataTicket.create("theurgy_excitation_coil_target_local", Vec3.class);
    private static final DataTicket<Float> TIME = DataTicket.create("theurgy_excitation_coil_time", Float.class);
    private static final DataTicket<Float> INNER_FADE = DataTicket.create("theurgy_excitation_coil_inner_fade", Float.class);
    private static final DataTicket<Float> OUTER_FADE = DataTicket.create("theurgy_excitation_coil_outer_fade", Float.class);
    private static final DataTicket<Vec3> CAMERA_POS = DataTicket.create("theurgy_excitation_coil_camera_pos", Vec3.class);
    private static final DataTicket<Integer> PIPE_PORTS = DataTicket.create("theurgy_excitation_coil_pipe_ports", Integer.class);

    private static final int PORT_EAST = 1;
    private static final int PORT_WEST = 2;
    private static final int PORT_SOUTH = 4;

    private static final float FADE_TICKS = 5.0F;

    private static final Map<ExcitationCoilBlockEntity, FadeState[]> FADE_STATES = new WeakHashMap<>();

    public static void clearFadeCache() {
        FADE_STATES.clear();
    }

    public ExcitationCoilRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.activeTexture("excitation_coil", "excitation_coil_active"),
                be -> be.getBlockState().hasProperty(ExcitationCoilBlock.ACTIVE)
                        && be.getBlockState().getValue(ExcitationCoilBlock.ACTIVE),
                true, false, false);
    }

    @Override
    public void addRenderData(ExcitationCoilBlockEntity animatable, @Nullable Void relatedObject, RenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        BlockState state = animatable.getBlockState();
        Direction facing = state.hasProperty(ExcitationCoilBlock.FACING)
                ? state.getValue(ExcitationCoilBlock.FACING) : Direction.NORTH;
        renderState.addGeckolibData(FACING, facing);
        renderState.addGeckolibData(LOADED, animatable.isLoadedVisual());

        Level level = animatable.getLevel();
        double now = level != null ? level.getGameTime() + partialTick : 0.0;
        renderState.addGeckolibData(TIME, (float) now);

        BlockPos pos = animatable.getBlockPos();
        int pipePorts = 0;
        if (level != null) {
            int turns = PipeAnchorProvider.quarterTurns(state);
            if (isPipeConnected(level, pos, rotateHorizontal(Direction.EAST, turns))) {
                pipePorts |= PORT_EAST;
            }
            if (isPipeConnected(level, pos, rotateHorizontal(Direction.WEST, turns))) {
                pipePorts |= PORT_WEST;
            }
            if (isPipeConnected(level, pos, rotateHorizontal(Direction.SOUTH, turns))) {
                pipePorts |= PORT_SOUTH;
            }
        }
        renderState.addGeckolibData(PIPE_PORTS, pipePorts);
        boolean active = state.hasProperty(ExcitationCoilBlock.ACTIVE) && state.getValue(ExcitationCoilBlock.ACTIVE);
        BlockPos target = animatable.getChargeTarget();
        boolean innerTarget = active;
        boolean outerTarget = active && target != null;
        FadeState[] states = FADE_STATES.get(animatable);
        if (states == null) {
            states = new FadeState[2];
            FADE_STATES.put(animatable, states);
        }
        float innerFade = this.nextFade(states, 0, innerTarget, now);
        float outerFade = this.nextFade(states, 1, outerTarget, now);
        if (states[0] == null && states[1] == null) {
            FADE_STATES.remove(animatable);
        }
        renderState.addGeckolibData(INNER_FADE, innerFade);
        renderState.addGeckolibData(OUTER_FADE, outerFade);
        if (outerTarget) {
            Vec3 targetWorld = MercuryFluxTransporterBeamVisuals.targetWorld(level, target, now / 20.0);
            Vec3 targetLocal = targetWorld.subtract(Vec3.atLowerCornerOf(pos));
            renderState.addGeckolibData(TARGET_LOCAL, targetLocal);
        }
    }

    private float nextFade(FadeState[] states, int kind, boolean active, double now) {
        FadeState previous = states[kind];
        float target = active ? 1.0F : 0.0F;
        float fade;
        if (previous == null) {
            fade = target;
        } else {
            double delta = Mth.clamp(now - previous.time, 0.0, 1.0);
            fade = moveTowards(previous.fade, target, (float) (delta / FADE_TICKS));
        }
        if (fade <= 0.001F && target == 0.0F) {
            states[kind] = null;
        } else {
            states[kind] = new FadeState(fade, now);
        }
        return fade;
    }

    @Override
    public void extractRenderState(ExcitationCoilBlockEntity blockEntity, RenderState renderState, float partialTick,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(blockEntity, renderState, partialTick, cameraPosition, breakProgress);
        renderState.addGeckolibData(CAMERA_POS, cameraPosition);
    }

    @Override
    public AABB getRenderBoundingBox(ExcitationCoilBlockEntity blockEntity) {
        AABB box = new AABB(blockEntity.getBlockPos()).inflate(1.0);
        BlockPos target = blockEntity.getChargeTarget();
        if (target != null) {
            Vec3 end = Vec3.atCenterOf(target);
            box = new AABB(
                    Math.min(box.minX, end.x - 1.0), Math.min(box.minY, end.y - 1.0), Math.min(box.minZ, end.z - 1.0),
                    Math.max(box.maxX, end.x + 1.0), Math.max(box.maxY, end.y + 1.0), Math.max(box.maxZ, end.z + 1.0)
            );
        }
        return box;
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<RenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        if (!renderPassInfo.renderState().getOrDefaultGeckolibData(LOADED, false)) {
            snapshots.ifPresent("shard", bone -> bone.skipRender(true));
        }
        int pipePorts = renderPassInfo.renderState().getOrDefaultGeckolibData(PIPE_PORTS, 0);
        snapshots.ifPresent("pipe_flange_east", bone -> bone.skipRender((pipePorts & PORT_EAST) == 0));
        snapshots.ifPresent("pipe_flange_west", bone -> bone.skipRender((pipePorts & PORT_WEST) == 0));
        snapshots.ifPresent("pipe_flange_south", bone -> bone.skipRender((pipePorts & PORT_SOUTH) == 0));
    }

    private static Direction rotateHorizontal(Direction localFace, int clockwiseTurns) {
        Direction dir = localFace;
        for (int i = 0; i < clockwiseTurns; i++) {
            dir = dir.getClockWise();
        }
        return dir;
    }

    private static boolean isPipeConnected(Level level, BlockPos pos, Direction worldFace) {
        BlockPos neighbourPos = pos.relative(worldFace);
        if (!level.hasChunkAt(neighbourPos)) {
            return false;
        }
        BlockState neighbourState = level.getBlockState(neighbourPos);
        return neighbourState.getBlock() instanceof ApparatusPipe
                && ApparatusPipe.isConnected(neighbourState, worldFace.getOpposite());
    }

    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        if (state.blockPos == null) {
            return;
        }
        Direction facing = state.getOrDefaultGeckolibData(FACING, Direction.NORTH);
        float time = state.getOrDefaultGeckolibData(TIME, 0.0F);
        Vec3 cameraWorld = state.getOrDefaultGeckolibData(CAMERA_POS, Vec3.ZERO);
        Vec3 origin = Vec3.atLowerCornerOf(state.blockPos);
        Vec3 cameraLocal = cameraWorld.subtract(origin);

        Vec3 shard = ExcitationCoilGeometry.shardLocal(facing);
        Vec3 crystal = ExcitationCoilGeometry.crystalTipLocal(facing);

        float innerFade = state.getOrDefaultGeckolibData(INNER_FADE, 0.0F);
        if (innerFade > 0.001F) {
            submitBeam(submitNodeCollector, poseStack, shard, crystal, time, innerFade * 0.6F, cameraLocal);
        }
        float outerFade = state.getOrDefaultGeckolibData(OUTER_FADE, 0.0F);
        if (outerFade > 0.001F && state.hasGeckolibData(TARGET_LOCAL)) {
            Vec3 targetLocal = state.getOrDefaultGeckolibData(TARGET_LOCAL, crystal);
            submitBeam(submitNodeCollector, poseStack, crystal, targetLocal, time, outerFade * 0.5F, cameraLocal);
        }
    }

    private static void submitBeam(SubmitNodeCollector submitNodeCollector, PoseStack poseStack,
                                   Vec3 source, Vec3 target, float time, float intensity, Vec3 cameraLocal) {
        MercuryFluxBeamGeometry.BeamMesh mesh = MercuryFluxBeamGeometry.build(source, target, time, intensity, cameraLocal);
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
