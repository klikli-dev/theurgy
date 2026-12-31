// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pulley;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltClientCache;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Renders pulleys with GeckoLib, and the drive belts that start at them.
 * <p>
 * A pulley model is built for a host on its NORTH side. {@link PulleyPose} turns it about the block centre so that its
 * {@link Direction} facing points to the host, which covers all six facings.
 * <p>
 * A belt is drawn once, by the renderer of its first endpoint, as a loop around both wheels: two strands 4 pixels from
 * the wheel centres, with arcs around each wheel. The geometry comes from {@link BeltGeometry}. The texture scrolls along
 * the loop, so the two strands move in opposite directions. The scroll phase is accumulated per belt from the time that
 * passed, with partial ticks, so a change of load does not jump the texture.
 */
public class PulleyRenderer<T extends BlockEntity & GeoBlockEntity> extends ApparatusGeoBlockRenderer<T> {

    private static final Identifier BELT_TEXTURE = Theurgy.loc("textures/entity/drive_belt.png");

    /**
     * Scroll phase and the game time it was last advanced to, per belt. Only belts that are drawn are kept.
     */
    private static final Map<Belt, ScrollState> SCROLL = new HashMap<>();

    /**
     * Cached loop samples and shared axis per belt. Rebuilt only when the belt is new or an endpoint's wheel normal changes.
     */
    private static final Map<Belt, CachedLoop> LOOP_CACHE = new HashMap<>();

    private static int lastClearGeneration = -1;

    private final boolean hasFacing;

    public PulleyRenderer(BlockEntityRendererProvider.Context context, String modelName, boolean hasFacing) {
        super(context, ApparatusGeoModel.single(modelName), be -> false, false, false, false);
        this.hasFacing = hasFacing;
    }

    @Override
    protected @Nullable Direction getBlockStateDirection(T animatable) {
        if (!this.hasFacing || !animatable.getBlockState().hasProperty(PulleyBlock.FACING)) {
            return null;
        }
        return animatable.getBlockState().getValue(PulleyBlock.FACING);
    }

    /**
     * GeckoLib has moved the model origin to the bottom centre of the block before this call, so the turn pivots about
     * {@link PulleyPose#PIVOT}, the block centre in that space. See {@link PulleyPose}.
     */
    @Override
    protected void tryRotateByBlockstate(RenderPassInfo<RenderState> passInfo, PoseStack poseStack) {
        Direction facing = passInfo.getGeckolibData(DIRECTION_FACING);
        if (facing == null || facing == Direction.NORTH) {
            return;
        }
        Quaternionf turn = PulleyPose.turnFor(facing);
        poseStack.translate(PulleyPose.PIVOT.x, PulleyPose.PIVOT.y, PulleyPose.PIVOT.z);
        poseStack.mulPose(turn);
        poseStack.translate(-PulleyPose.PIVOT.x, -PulleyPose.PIVOT.y, -PulleyPose.PIVOT.z);
    }

    /**
     * Adds a bone updater that turns the wheel to the shared axis of its belt and spins it with the belt. A pulley without a
     * belt keeps the rest pose of the model.
     */
    @Override
    public void preRenderPass(RenderPassInfo<RenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.preRenderPass(renderPassInfo, renderTasks);
        Direction facing = renderPassInfo.getGeckolibData(DIRECTION_FACING);
        renderPassInfo.addBoneUpdater((info, snapshots) -> {
            BlockPos pos = info.renderState().blockPos;
            Level level = Minecraft.getInstance().level;
            if (facing != null && pos != null && level != null) {
                updateWheel(level, pos, facing, info.renderState().partialTick, snapshots);
            }
        });
    }

    private static void syncCacheGeneration() {
        int gen = BeltClientCache.clearGeneration();
        if (gen != lastClearGeneration) {
            SCROLL.clear();
            LOOP_CACHE.clear();
            lastClearGeneration = gen;
        }
    }

    private static void updateWheel(Level level, BlockPos pos, Direction facing, float partialTick, BoneSnapshots snapshots) {
        syncCacheGeneration();
        Belt belt = BeltClientCache.at(pos);
        if (belt == null) {
            return;
        }
        CachedLoop cached = cachedLoopOf(level, belt);
        Vec3 own = wheelCentre(pos, BlockPos.ZERO);
        Vec3 other = wheelCentre(belt.first().equals(pos) ? belt.second() : belt.first(), BlockPos.ZERO);
        Vector3f axisVec = toVector3f(cached.axis());
        PulleyPose.WheelPose pose = PulleyPose.wheelPose(facing, axisVec, toVector3f(other.subtract(own)));
        ScrollState scroll = scrollOf(level, belt, cached.period(), partialTick);
        float spin = (float) PulleyPose.wheelAngle(facing, pose, axisVec, scroll.wheelPhase);
        snapshots.ifPresent("turntable", bone -> bone.setRotZ((float) pose.turntable()));
        snapshots.ifPresent("tilt", bone -> bone.setRotX((float) pose.tilt()));
        snapshots.ifPresent("wheel", bone -> bone.setRotZ(spin));
    }

    private static Vector3f toVector3f(Vec3 v) {
        return new Vector3f((float) v.x, (float) v.y, (float) v.z);
    }

    /**
     * The pulley's unit cube plus every belt starting at it, so the dispatcher does not cull a belt that reaches into view
     * from an off-screen pulley. Only the belts indexed by {@link BeltClientCache#startingAt} are visited, so a pulley
     * starting no belt keeps the NeoForge default, the unit cube at its position. The box is built in world space by
     * {@link PulleyBounds}, which the gametests exercise directly.
     */
    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        BlockPos pos = blockEntity.getBlockPos();
        Level level = blockEntity.getLevel();
        if (level == null) {
            return new AABB(pos);
        }
        return PulleyBounds.renderBounds(pos, BeltClientCache.startingAt(pos),
                belt -> BeltRules.axisOf(belt, wheelNormal(level.getBlockState(belt.first())),
                        wheelNormal(level.getBlockState(belt.second()))));
    }

    /**
     * Belts are drawn from the renderer of their first endpoint, even when that block is off-screen: the belt can reach
     * into view from its other end.
     */
    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public boolean shouldRender(T blockEntity, Vec3 cameraPos) {
        return startsBelt(blockEntity.getBlockPos()) || super.shouldRender(blockEntity, cameraPos);
    }

    private static boolean startsBelt(BlockPos pos) {
        return BeltClientCache.startsBelt(pos);
    }


    @Override
    public void submit(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        super.submit(state, poseStack, submitNodeCollector, camera);
        this.submitBelts(state, poseStack, submitNodeCollector);
    }

    private void submitBelts(RenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        BlockPos origin = state.blockPos;
        if (level == null || origin == null) {
            return;
        }

        syncCacheGeneration();
        List<Belt> belts = BeltClientCache.startingAt(origin);
        SCROLL.keySet().removeIf(belt -> belt.first().equals(origin) && !belts.contains(belt));
        LOOP_CACHE.keySet().removeIf(belt -> belt.first().equals(origin) && !belts.contains(belt));
        if (belts.isEmpty()) {
            return;
        }

        for (Belt belt : belts) {
            CachedLoop cached = cachedLoopOf(level, belt);
            double period = cached.period();
            if (period <= 0) {
                continue;
            }
            double phase = scrollOf(level, belt, period, state.partialTick).phase;
            List<BeltGeometry.Sample> loop = cached.loop();
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(BELT_TEXTURE), (pose, builder) ->
                    putBelt(builder, pose, level, origin, loop, phase, period));
        }
    }

    /**
     * The scroll state of one belt at the current game time, advanced to it. The belt and its two wheels all read this one
     * state, and the advance is idempotent for one game time, so every frame moves each belt once, whichever renderer asks
     * first. Flow comes from {@link BeltClientCache} when synced, falling back to the first endpoint's initial update tag.
     */
    private static ScrollState scrollOf(Level level, Belt belt, double period, float partialTick) {
        BlockPos origin = belt.first();
        int fallback = level.getBlockEntity(origin) instanceof AbstractBeltEndpointBlockEntity endpoint
                ? endpoint.getLoad()
                : 0;
        double load = BeltClientCache.flowOrDefault(belt, fallback) / 100.0;
        double now = level.getGameTime() + partialTick;
        ScrollState state = SCROLL.computeIfAbsent(belt, key -> new ScrollState(now));
        double elapsed = now - state.lastTime;
        if (elapsed > 0) {
            state.phase = BeltGeometry.advancePhase(state.phase, load, elapsed, period);
            state.wheelPhase = BeltGeometry.advanceWheelPhase(state.wheelPhase, load, elapsed);
        }
        state.lastTime = now;
        return state;
    }

    private static CachedLoop cachedLoopOf(Level level, Belt belt) {
        Direction normalFirst = wheelNormal(level.getBlockState(belt.first()));
        Direction normalSecond = wheelNormal(level.getBlockState(belt.second()));
        CachedLoop cached = LOOP_CACHE.get(belt);
        if (cached != null && cached.normalFirst() == normalFirst && cached.normalSecond() == normalSecond) {
            return cached;
        }
        BlockPos origin = belt.first();
        Vec3 centreA = wheelCentre(belt.first(), origin);
        Vec3 centreB = wheelCentre(belt.second(), origin);
        Vec3 axis = BeltRules.axisOf(belt, normalFirst, normalSecond);
        List<BeltGeometry.Sample> loop = BeltGeometry.loop(centreA, centreB, axis);
        double period = BeltGeometry.loopLength(loop);
        CachedLoop fresh = new CachedLoop(normalFirst, normalSecond, axis, loop, period);
        LOOP_CACHE.put(belt, fresh);
        return fresh;
    }

    private static void putBelt(VertexConsumer builder, PoseStack.Pose pose, Level level, BlockPos origin,
                                List<BeltGeometry.Sample> loop, double phase, double period) {
        Vec3 originVec = Vec3.atLowerCornerOf(origin);
        int[] light = new int[loop.size()];
        for (int i = 0; i < loop.size(); i++) {
            Vec3 world = originVec.add(loop.get(i).position());
            light[i] = LevelRenderer.getLightCoords(level, BlockPos.containing(world));
        }
        double halfWidth = BeltGeometry.HALF_WIDTH;
        double thickness = BeltGeometry.THICKNESS;
        for (int i = 0; i + 1 < loop.size(); i++) {
            BeltGeometry.Sample s0 = loop.get(i);
            BeltGeometry.Sample s1 = loop.get(i + 1);
            double v0 = BeltGeometry.textureCoordinate(s0.distance(), phase, period);
            double v1 = BeltGeometry.textureCoordinate(s1.distance(), phase, period);
            Vec3 w0 = s0.width().scale(halfWidth);
            Vec3 w1 = s1.width().scale(halfWidth);
            Vec3 n0 = s0.normal();

            Vec3 inner0 = s0.position();
            Vec3 inner1 = s1.position();
            Vec3 outer0 = inner0.add(n0.scale(thickness));
            Vec3 outer1 = inner1.add(s1.normal().scale(thickness));

            //outer face, on the side away from the wheel centre
            doubleSided(builder, pose, outer0.subtract(w0), outer0.add(w0), outer1.add(w1), outer1.subtract(w1),
                    v0, v1, n0, light[i], light[i + 1]);
            //inner face, on the wheel side
            doubleSided(builder, pose, inner0.subtract(w0), inner0.add(w0), inner1.add(w1), inner1.subtract(w1),
                    v0, v1, n0.scale(-1), light[i], light[i + 1]);
            //the two edges of the belt
            for (int side = -1; side <= 1; side += 2) {
                Vec3 e0 = s0.width().scale(side * halfWidth);
                Vec3 e1 = s1.width().scale(side * halfWidth);
                doubleSided(builder, pose, inner0.add(e0), outer0.add(e0), outer1.add(e1), inner1.add(e1),
                        v0, v1, s0.width().scale(side), light[i], light[i + 1]);
            }
        }
    }

    /**
     * Emits a quad in both windings, so the belt is visible from either side.
     */
    private static void doubleSided(VertexConsumer builder, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                                    double va, double vc, Vec3 normal, int lightA, int lightC) {
        quad(builder, pose, a, b, c, d, va, vc, normal, lightA, lightC);
        quad(builder, pose, d, c, b, a, vc, va, normal.scale(-1), lightC, lightA);
    }

    private static void quad(VertexConsumer builder, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                             double va, double vc, Vec3 normal, int lightA, int lightC) {
        putVertex(builder, pose, a, 0, (float) va, normal, lightA);
        putVertex(builder, pose, b, 1, (float) va, normal, lightA);
        putVertex(builder, pose, c, 1, (float) vc, normal, lightC);
        putVertex(builder, pose, d, 0, (float) vc, normal, lightC);
    }

    private static void putVertex(VertexConsumer builder, PoseStack.Pose pose, Vec3 p, float u, float v, Vec3 normal, int light) {
        builder.addVertex(pose.pose(), (float) p.x, (float) p.y, (float) p.z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    /**
     * Centre of a wheel in block-relative coordinates: the wheel sits in the middle of its pulley's block.
     */
    private static Vec3 wheelCentre(BlockPos pos, BlockPos origin) {
        return Vec3.atLowerCornerOf(pos.subtract(origin)).add(0.5, 0.5, 0.5);
    }

    /**
     * The direction from the host of a pulley to the pulley, see {@link BeltRules#axisOf}. Pulleys are the only endpoints.
     */
    private static Direction wheelNormal(BlockState state) {
        if (state.getBlock() instanceof PulleyBlock && state.hasProperty(PulleyBlock.FACING)) {
            return state.getValue(PulleyBlock.FACING).getOpposite();
        }
        return Direction.UP;
    }

    private record CachedLoop(Direction normalFirst, Direction normalSecond, Vec3 axis,
                              List<BeltGeometry.Sample> loop, double period) {
    }

    /**
     * The texture phase of a belt, wrapped at its loop length, and the phase of its wheels, wrapped at a full turn, both in
     * blocks of strand, and the game time they were advanced to.
     */
    private static final class ScrollState {
        private double lastTime;
        private double phase;
        private double wheelPhase;

        private ScrollState(double lastTime) {
            this.lastTime = lastTime;
        }
    }
}
