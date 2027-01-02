// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pulley;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleLines;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlockEntity;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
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
    private static final double TWO_PI = Math.PI * 2.0;
    /** Angular speed of the crank handle while winding or unwinding, swapped from the old per-frame steps at 60 fps. */
    private static final double WIND_ANGULAR_RATE = 0.35 * 60.0 / 20.0;
    private static final double UNWIND_ANGULAR_RATE = -0.12 * 60.0 / 20.0;
    /** Hide the front sleeve when the front pulley tilts more than about this angle. */
    private static final float AXLE_PULLEY_HIDE_TILT = (float) Math.toRadians(5.0);

    /**
     * Scroll phase and the game time it was last advanced to, per belt. Only belts that are drawn are kept.
     */
    private static final Map<Belt, ScrollState> SCROLL = new HashMap<>();

    /**
     * Cached loop samples and shared axis per belt. Rebuilt only when the belt is new or an endpoint's wheel normal changes.
     */
    private static final Map<Belt, CachedLoop> LOOP_CACHE = new HashMap<>();

    /**
     * Shared angle of a pulley stack or a crank without a pulley, and the game time it was last advanced to.
     */
    private static final Map<BlockPos, RotationState> ROTATIONS = new HashMap<>();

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
            ROTATIONS.clear();
            lastClearGeneration = gen;
        }
    }

    /**
     * Drops the accumulated angles between levels, called together with {@link HandCrankRenderer#clearStateCache()}.
     */
    public static void clearAngleCache() {
        ROTATIONS.clear();
    }

    /**
     * The shared rotation angle of the axle line through {@code axlePos}, about its positive world axis. The whole line
     * of collinear axles and every pulley on it read this one state, keyed by the lowest block of the line.
     */
    public static float axleLineAngle(Level level, BlockPos axlePos, float partialTick) {
        syncCacheGeneration();
        BlockPos key = AxleLines.lineKey(level, axlePos);
        double now = level.getGameTime() + partialTick;
        RotationState rotation = ROTATIONS.computeIfAbsent(key, k -> new RotationState(now));
        double load = AxleLines.load(level, key);
        double omega = 0.0;
        if (load > 0.0) {
            double rate = AxleLines.touchesGearbox(level, key)
                    ? TWO_PI / 20.0
                    : (BeltGeometry.SCROLL_BLOCKS_PER_SECOND / 20.0) / BeltGeometry.STRAND_RADIUS;
            omega = load * rate;
        }
        double elapsed = now - rotation.lastTime;
        if (elapsed > 0) {
            rotation.angle = wrapAngle(rotation.angle + omega * elapsed);
            rotation.lastTime = now;
        } else if (elapsed < 0) {
            rotation.lastTime = now;
        }
        return (float) rotation.angle;
    }

    /**
     * The rotation angle of the hand crank at {@code crankPos}, shared with any pulley stack mounted on its back. The game
     * time makes the advance idempotent per frame, so the crank renderer and the pulley renderer read one angle without
     * slipping against each other.
     */
    public static float crankAngle(Level level, BlockPos crankPos, float partialTick) {
        syncCacheGeneration();
        double now = level.getGameTime() + partialTick;
        RotationState rotation = ROTATIONS.computeIfAbsent(crankPos, key -> new RotationState(now));
        BlockState crankState = level.getBlockState(crankPos);
        if (crankState.getBlock() instanceof HandCrankBlock) {
            Direction facing = crankState.getValue(HandCrankBlock.FACING);
            BlockPos back = crankPos.relative(facing.getOpposite());
            if (level.hasChunkAt(back)) {
                BlockState backState = level.getBlockState(back);
                if (backState.getBlock() instanceof PulleyBlock && backState.getValue(PulleyBlock.FACING) == facing) {
                    StackVisual stack = stackVisual(level, back, facing, partialTick);
                    for (MemberState member : stack.members()) {
                        if (member.pos().equals(back)) {
                            if (member.driven()) {
                                rotation.lastTime = now;
                                return member.axleAngle();
                            }
                            break;
                        }
                    }
                }
            }
        }
        double elapsed = now - rotation.lastTime;
        if (elapsed > 0) {
            double omega = 0;
            if (level.getBlockEntity(crankPos) instanceof HandCrankBlockEntity crank) {
                if (crank.isWinding()) {
                    omega = WIND_ANGULAR_RATE;
                } else if (crank.isUnwinding()) {
                    omega = UNWIND_ANGULAR_RATE;
                }
            }
            rotation.angle = wrapAngle(rotation.angle + omega * elapsed);
            rotation.lastTime = now;
        } else if (elapsed < 0) {
            rotation.lastTime = now;
        }
        return (float) rotation.angle;
    }

    private static void updateWheel(Level level, BlockPos pos, Direction facing, float partialTick, BoneSnapshots snapshots) {
        syncCacheGeneration();
        StackVisual stack = stackVisual(level, pos, facing, partialTick);
        MemberState own = null;
        for (MemberState member : stack.members()) {
            if (member.pos().equals(pos)) {
                own = member;
                break;
            }
        }
        if (own == null) {
            return;
        }

        //visibility is set even when this pulley has no belt of its own
        MemberState state = own;
        snapshots.ifPresent("axle", bone -> bone.skipRender(!state.showAxle()));
        snapshots.ifPresent("axle_crank", bone -> bone.skipRender(!state.showAxleCrank()));
        snapshots.ifPresent("axle_pulley", bone -> bone.skipRender(!state.showAxlePulley()));
        snapshots.ifPresent("axle_holder", bone -> bone.skipRender(!state.showAxleHolder()));
        snapshots.ifPresent("axle_holder_crank", bone -> bone.skipRender(!state.showHolderCrank()));
        snapshots.ifPresent("axle_through", bone -> bone.skipRender(!state.showAxleThrough()));
        snapshots.ifPresent("base", bone -> bone.skipRender(!state.showMount()));
        snapshots.ifPresent("turntable", bone -> {
            bone.skipRender(!state.showMount());
            bone.setRotZ((float) state.pose().turntable());
        });
        snapshots.ifPresent("tilt", bone -> {
            bone.skipRender(!state.showMount());
            bone.setRotX((float) state.pose().tilt());
        });
        snapshots.ifPresent("wheel", bone -> bone.setRotZ(state.spin()));
        if (state.showAxle() || state.showAxleThrough()) {
            snapshots.ifPresent("axle", bone -> bone.setRotZ(state.axleAngle()));
        }
    }

    private static StackVisual stackVisual(Level level, BlockPos pos, Direction facing, float partialTick) {
        StackInfo info = stackInfo(level, pos, facing);
        List<MemberVisual> visuals = new ArrayList<>(info.members().size());
        for (BlockPos memberPos : info.members()) {
            BlockState state = level.getBlockState(memberPos);
            Direction memberFacing = state.getBlock() instanceof PulleyBlock && state.hasProperty(PulleyBlock.FACING)
                    ? state.getValue(PulleyBlock.FACING) : facing;
            Belt belt = BeltClientCache.at(memberPos);
            if (belt == null) {
                visuals.add(new MemberVisual(memberPos, memberFacing, null, null, null, 0, 1));
                continue;
            }
            CachedLoop cached = cachedLoopOf(level, belt);
            Vec3 own = wheelCentre(memberPos, BlockPos.ZERO);
            Vec3 other = wheelCentre(belt.first().equals(memberPos) ? belt.second() : belt.first(), BlockPos.ZERO);
            Vector3f axisVec = toVector3f(cached.axis());
            PulleyPose.WheelPose pose = PulleyPose.wheelPose(memberFacing, axisVec, toVector3f(other.subtract(own)));
            double load = beltLoad(level, belt);
            int spinSign = PulleyPose.spinSign(memberFacing, pose, axisVec);
            visuals.add(new MemberVisual(memberPos, memberFacing, belt, pose, axisVec, load, spinSign));
        }

        int driverIndex = -1;
        for (int i = 0; i < visuals.size(); i++) {
            MemberVisual member = visuals.get(i);
            if (member.belt() != null && member.load() > 0) {
                driverIndex = i;
                break;
            }
        }
        if (driverIndex < 0) {
            for (int i = 0; i < visuals.size(); i++) {
                if (visuals.get(i).belt() != null) {
                    driverIndex = i;
                    break;
                }
            }
        }
        MemberVisual driver = driverIndex >= 0 ? visuals.get(driverIndex) : null;

        double now = level.getGameTime() + partialTick;
        BlockPos rootHostPos = info.root().relative(info.rootFacing());
        BlockState rootHostState = level.hasChunkAt(rootHostPos) ? level.getBlockState(rootHostPos) : null;
        boolean axleHosted = rootHostState != null && rootHostState.getBlock() instanceof AxleBlock;
        float lineAngle = 0.0F;
        boolean driven;
        RotationState rotation = null;
        if (axleHosted) {
            lineAngle = axleLineAngle(level, rootHostPos, partialTick);
            driven = AxleLines.load(level, rootHostPos) > 0.0;
        } else {
            rotation = ROTATIONS.computeIfAbsent(info.root(), key -> new RotationState(now));
            double elapsed = now - rotation.lastTime;
            driven = driver != null && driver.load() > 0;
            double omega = driven
                    ? driver.spinSign() * driver.load() * (BeltGeometry.SCROLL_BLOCKS_PER_SECOND / 20.0)
                    / BeltGeometry.STRAND_RADIUS
                    : 0;
            if (elapsed > 0) {
                rotation.angle = wrapAngle(rotation.angle + omega * elapsed);
                rotation.lastTime = now;
            } else if (elapsed < 0) {
                rotation.lastTime = now;
            }
        }

        List<PulleyPose.WheelPose> poses = new ArrayList<>(visuals.size());
        for (MemberVisual visual : visuals) {
            PulleyPose.WheelPose pose = visual.pose();
            if (pose == null) {
                pose = driver != null ? driver.pose() : new PulleyPose.WheelPose(0, 0);
            }
            poses.add(pose);
        }

        List<MemberState> states = new ArrayList<>(visuals.size());
        for (int i = 0; i < visuals.size(); i++) {
            MemberVisual visual = visuals.get(i);
            PulleyPose.WheelPose pose = poses.get(i);
            BlockPos hostPos = visual.pos().relative(visual.facing());
            BlockState hostState = level.hasChunkAt(hostPos) ? level.getBlockState(hostPos) : null;
            if (hostState != null && hostState.getBlock() instanceof AxleBlock) {
                Direction sideFromHost = visual.facing().getOpposite();
                int sign = sideFromHost.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : -1;
                float signedAngle = sign * lineAngle;
                float turntable = (float) pose.turntable();
                float spin = signedAngle - turntable;
                boolean showAxleThrough = pose.tilt() <= AXLE_PULLEY_HIDE_TILT;
                states.add(new MemberState(visual.pos(), visual.facing(), pose, spin, signedAngle, driven, false,
                        false, false, false, false, showAxleThrough, !showAxleThrough));
                continue;
            }
            float spin = driver != null && rotation != null ? (float) rotation.angle : 0.0F;
            boolean crankHost = hostState != null && hostState.getBlock() instanceof HandCrankBlock;
            boolean pulleyHost = hostState != null && hostState.getBlock() instanceof PulleyBlock;
            boolean showAxle = crankHost || pulleyHost;
            float frontTilt = i > 0 ? (float) poses.get(i - 1).tilt() : 0.0F;
            boolean showAxlePulley = pulleyHost && frontTilt <= AXLE_PULLEY_HIDE_TILT;
            float axleAngle = (float) pose.turntable() + spin;
            states.add(new MemberState(visual.pos(), visual.facing(), pose, spin, axleAngle, driven, showAxle,
                    crankHost, showAxlePulley, showAxle, crankHost, false, true));
        }
        return new StackVisual(info.root(), states);
    }

    private static StackInfo stackInfo(Level level, BlockPos pos, Direction facing) {
        BlockPos root = pos;
        Direction rootFacing = facing;
        for (int depth = 0; depth < 8; depth++) {
            BlockState state = level.getBlockState(root);
            if (!(state.getBlock() instanceof PulleyBlock) || !state.hasProperty(PulleyBlock.FACING)) {
                break;
            }
            Direction memberFacing = state.getValue(PulleyBlock.FACING);
            rootFacing = memberFacing;
            BlockPos host = root.relative(memberFacing);
            if (!level.hasChunkAt(host)) {
                break;
            }
            BlockState hostState = level.getBlockState(host);
            if (hostState.getBlock() instanceof PulleyBlock && hostState.hasProperty(PulleyBlock.FACING)
                    && hostState.getValue(PulleyBlock.FACING) == memberFacing) {
                root = host;
            } else {
                break;
            }
        }

        List<BlockPos> members = new ArrayList<>();
        BlockPos current = root;
        for (int depth = 0; depth < 8; depth++) {
            members.add(current);
            BlockState state = level.getBlockState(current);
            if (!(state.getBlock() instanceof PulleyBlock) || !state.hasProperty(PulleyBlock.FACING)) {
                break;
            }
            Direction memberFacing = state.getValue(PulleyBlock.FACING);
            BlockPos rear = current.relative(memberFacing.getOpposite());
            if (!level.hasChunkAt(rear)) {
                break;
            }
            BlockState rearState = level.getBlockState(rear);
            if (!(rearState.getBlock() instanceof PulleyBlock) || !rearState.hasProperty(PulleyBlock.FACING)
                    || rearState.getValue(PulleyBlock.FACING) != memberFacing) {
                break;
            }
            current = rear;
        }
        return new StackInfo(root, rootFacing, members);
    }

    private static double beltLoad(Level level, Belt belt) {
        BlockPos origin = belt.first();
        int fallback = level.getBlockEntity(origin) instanceof AbstractBeltEndpointBlockEntity endpoint
                ? endpoint.getLoad()
                : 0;
        return BeltClientCache.flowOrDefault(belt, fallback) / 100.0;
    }

    private static double wrapAngle(double value) {
        double wrapped = value % TWO_PI;
        if (wrapped > Math.PI) {
            wrapped -= TWO_PI;
        } else if (wrapped < -Math.PI) {
            wrapped += TWO_PI;
        }
        return wrapped;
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
        AABB box = PulleyBounds.renderBounds(pos, BeltClientCache.startingAt(pos),
                belt -> BeltRules.axisOf(belt, wheelNormal(level.getBlockState(belt.first())),
                        wheelNormal(level.getBlockState(belt.second()))));
        BlockState state = blockEntity.getBlockState();
        if (state.getBlock() instanceof PulleyBlock && state.hasProperty(PulleyBlock.FACING)) {
            Direction facing = state.getValue(PulleyBlock.FACING);
            BlockPos host = pos.relative(facing);
            if (level.hasChunkAt(host)) {
                Block block = level.getBlockState(host).getBlock();
                if (block instanceof HandCrankBlock || block instanceof PulleyBlock) {
                    box = PulleyBounds.extendTowardsHost(box, pos, facing);
                }
            }
        }
        return box;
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
        double load = beltLoad(level, belt);
        double now = level.getGameTime() + partialTick;
        ScrollState state = SCROLL.computeIfAbsent(belt, key -> new ScrollState(now));
        double elapsed = now - state.lastTime;
        if (elapsed > 0) {
            state.phase = BeltGeometry.advancePhase(state.phase, load, elapsed, period);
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

    private record StackInfo(BlockPos root, Direction rootFacing, List<BlockPos> members) {
    }

    private record MemberVisual(BlockPos pos, Direction facing, Belt belt,
                                PulleyPose.WheelPose pose, Vector3f axis,
                                double load, int spinSign) {
    }

    private record MemberState(BlockPos pos, Direction facing, PulleyPose.WheelPose pose, float spin,
                               float axleAngle, boolean driven, boolean showAxle, boolean showAxleCrank,
                               boolean showAxlePulley, boolean showAxleHolder, boolean showHolderCrank,
                               boolean showAxleThrough, boolean showMount) {
    }

    private record StackVisual(BlockPos root, List<MemberState> members) {
    }

    private static final class RotationState {
        private double lastTime;
        private double angle;

        private RotationState(double lastTime) {
            this.lastTime = lastTime;
        }
    }

    /**
     * The texture phase of a belt, wrapped at its loop length in blocks of strand, and the game time it was advanced to.
     */
    private static final class ScrollState {
        private double lastTime;
        private double phase;

        private ScrollState(double lastTime) {
            this.lastTime = lastTime;
        }
    }
}
