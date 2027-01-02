// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt;

import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConsumer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyHost;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Rules for drive belts and their endpoints: how many belts an endpoint takes, whether a new belt is valid, what blocks
 * it, and what happens to belts when an endpoint is broken.
 * <p>
 * Endpoints are pulleys. A pulley takes exactly one belt, whatever its host: an engine, a consumer or a gearbox. A pulley
 * never passes motion on. A consumer host still takes one belt in total over all its pulleys, so a consumer is always a
 * leaf of the belt graph. Motion passes between the pulleys of a gearbox, see {@link GearboxBlock}.
 */
public final class BeltRules {

    /**
     * Belts one pulley takes.
     */
    public static final int MAX_BELTS_PULLEY = 1;
    /**
     * Belts a consumer host takes in total, over all its pulleys.
     */
    public static final int MAX_BELTS_CONSUMER = 1;

    /**
     * Why a belt cannot be linked. Each reason has its own actionbar message.
     */
    public enum Rejection {
        TOO_FAR("too_far"),
        LEANS_BACK("leans_back"),
        BLOCKED("blocked"),
        FULL("full"),
        SAME_ENDPOINT("same_endpoint"),
        INVALID_TARGET("invalid_target"),
        CONSUMER_TO_CONSUMER("consumer_to_consumer");

        private final String key;

        Rejection(String key) {
            this.key = key;
        }

        public String translationKey() {
            return "theurgy.belt.rejected." + this.key;
        }
    }

    /**
     * Spacing of the surface samples along a belt, in samples per block.
     */
    private static final int SURFACE_SAMPLES_PER_BLOCK = 32;

    private BeltRules() {
    }

    public static boolean isPulley(BlockState state) {
        return state.getBlock() instanceof PulleyBlock;
    }

    /**
     * @return true if the loaded block at {@code pos} is a pulley
     */
    public static boolean isEndpoint(LevelReader level, BlockPos pos) {
        return level.hasChunkAt(pos) && isPulley(level.getBlockState(pos));
    }

    /**
     * The block a pulley is physically attached to, or null for other blocks and for pulleys whose chunk is not loaded.
     * The attached block gives the pulley its support, its wheel normal and its obstruction exemption. It is not
     * necessarily the motion machine the pulley serves, see {@link #machineOf}.
     */
    public static @Nullable BlockPos hostOf(LevelReader level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof PulleyBlock)) {
            return null;
        }
        return pos.relative(state.getValue(PulleyBlock.FACING));
    }

    /**
     * The motion machine a pulley serves: the engine or consumer its belt drives, resolved from the attached block
     * through {@link PulleyHost#motionMachineOf}. For most pulleys this is the attached block itself; a pulley on the
     * mercurial engine pedestal serves the engine directly above it.
     *
     * @return the motion machine's position, or null if the pulley has no attached block, the attached block is not a
     * {@link PulleyHost}, or no machine is present (or its chunk is not loaded)
     */
    public static @Nullable BlockPos machineOf(LevelReader level, BlockPos pos) {
        BlockPos host = hostOf(level, pos);
        if (host == null || !level.hasChunkAt(host)) {
            return null;
        }
        BlockState hostState = level.getBlockState(host);
        if (!(hostState.getBlock() instanceof PulleyHost pulleyHost)) {
            return null;
        }
        return pulleyHost.motionMachineOf(level, host, hostState);
    }

    /**
     * The direction from a host to one of its pulleys, the normal of the pulley's wheel plane. Read from the positions
     * alone, so it needs no loaded chunk.
     *
     * @return the direction, or null if the two positions are not next to each other
     */
    public static @Nullable Direction normal(BlockPos pulley, BlockPos host) {
        Vec3i delta = pulley.subtract(host);
        for (Direction direction : Direction.values()) {
            if (direction.getUnitVec3i().equals(delta)) {
                return direction;
            }
        }
        return null;
    }

    private static @Nullable BlockEntity machineEntity(LevelReader level, BlockPos pulley) {
        BlockPos machine = machineOf(level, pulley);
        if (machine == null || !level.hasChunkAt(machine)) {
            return null;
        }
        return level.getBlockEntity(machine);
    }

    /**
     * @return true if the endpoint is a pulley serving a motion consumer (grinder, pump, bellows, centrifuge motor),
     * resolved through the motion machine, not the attached block
     */
    public static boolean isConsumerEndpoint(LevelReader level, BlockPos pos) {
        return machineEntity(level, pos) instanceof MotionConsumer;
    }

    /**
     * @return the number of belts a pulley may take: 1 if it is a pulley on a side its attached block allows, 0 if it is
     * not a pulley, its chunk is not loaded, or its attached block does not accept it. The attached block decides,
     * not the motion machine: a pulley on the mercurial engine pedestal may take a belt before the engine above it is
     * placed, and keeps it if the engine is removed.
     */
    public static int maxBelts(LevelReader level, BlockPos endpoint) {
        if (!isEndpoint(level, endpoint)) {
            return 0;
        }
        BlockPos host = hostOf(level, endpoint);
        if (host == null || !level.hasChunkAt(host)) {
            return 0;
        }
        Direction normal = normal(endpoint, host);
        BlockState hostState = level.getBlockState(host);
        return normal != null && hostState.getBlock() instanceof PulleyHost pulleyHost
                && pulleyHost.allowsPulleyOn(level, host, hostState, normal)
                ? MAX_BELTS_PULLEY
                : 0;
    }

    /**
     * @return the belts taken by all pulleys attached to one block together, including pulleys stacked on those pulleys,
     * used for the consumer limit of the attached block (a consumer's attached block is its motion machine)
     */
    public static int hostBeltCount(ServerLevel level, BlockPos host) {
        int count = 0;
        for (Direction direction : Direction.values()) {
            BlockPos neighbour = host.relative(direction);
            if (level.hasChunkAt(neighbour) && isPulley(level.getBlockState(neighbour))
                    && host.equals(hostOf(level, neighbour))) {
                count += stackBeltCount(level, neighbour, 0);
            }
        }
        return count;
    }

    private static int stackBeltCount(ServerLevel level, BlockPos pulley, int depth) {
        if (depth >= 8) {
            return 0;
        }
        int count = Belts.get(level).count(pulley);
        BlockState state = level.getBlockState(pulley);
        Direction back = state.getValue(PulleyBlock.FACING).getOpposite();
        BlockPos rear = pulley.relative(back);
        if (level.hasChunkAt(rear) && isPulley(level.getBlockState(rear))
                && pulley.equals(hostOf(level, rear))) {
            count += stackBeltCount(level, rear, depth + 1);
        }
        return count;
    }

    /**
     * The root host at the end of a pulley stack, or null if the pulley has no host. A pulley mounted on another pulley
     * resolves through the stack to the block the front pulley is attached to; a pulley directly on a host resolves to that
     * host.
     */
    public static @Nullable BlockPos rootHostOf(LevelReader level, BlockPos pulley) {
        BlockPos host = hostOf(level, pulley);
        if (host == null) {
            return null;
        }
        for (int depth = 0; depth < 8; depth++) {
            if (!level.hasChunkAt(host) || !(level.getBlockState(host).getBlock() instanceof PulleyBlock)) {
                return host;
            }
            BlockPos parent = hostOf(level, host);
            if (parent == null || parent.equals(host)) {
                return host;
            }
            host = parent;
        }
        return host;
    }

    /**
     * @return true if both hosts are axles on one straight line with the same axis, so both pulleys sit on one shaft
     */
    private static boolean sameAxleLine(LevelReader level, BlockPos first, BlockPos second) {
        BlockState firstState = level.getBlockState(first);
        BlockState secondState = level.getBlockState(second);
        if (!(firstState.getBlock() instanceof AxleBlock) || !(secondState.getBlock() instanceof AxleBlock)) {
            return false;
        }
        if (firstState.getValue(AxleBlock.AXIS) != secondState.getValue(AxleBlock.AXIS)) {
            return false;
        }
        BlockPos delta = second.subtract(first);
        return switch (firstState.getValue(AxleBlock.AXIS)) {
            case X -> delta.getY() == 0 && delta.getZ() == 0;
            case Y -> delta.getX() == 0 && delta.getZ() == 0;
            case Z -> delta.getX() == 0 && delta.getY() == 0;
        };
    }

    /**
     * A belt cannot lean back: seen from each end, the belt must not run towards the host of that end's pulley. Running
     * exactly sideways (perpendicular to the host direction) is allowed.
     *
     * @return true if the belt leans back into the host of its first or second end
     */
    public static boolean leansBack(Belt belt, Direction normalA, Direction normalB) {
        Vec3i delta = belt.second().subtract(belt.first());
        return dot(delta, normalA.getUnitVec3i()) < 0
                || dot(delta.multiply(-1), normalB.getUnitVec3i()) < 0;
    }

    private static int dot(Vec3i a, Vec3i b) {
        return a.getX() * b.getX() + a.getY() * b.getY() + a.getZ() * b.getZ();
    }

    /**
     * The shared wheel axis of a belt, see {@link BeltGeometry#commonAxis}.
     *
     * @param normalA the direction from the host of the first end to its pulley
     * @param normalB the direction from the host of the second end to its pulley
     */
    public static Vec3 axisOf(Belt belt, Direction normalA, Direction normalB) {
        Vec3 offset = belt.second().getCenter().subtract(belt.first().getCenter());
        return BeltGeometry.commonAxis(offset, Vec3.atLowerCornerOf(normalA.getUnitVec3i()),
                Vec3.atLowerCornerOf(normalB.getUnitVec3i()));
    }

    /**
     * Checks whether a belt between two pulleys may be linked. Does not change anything.
     *
     * @return the rejection, or null if the belt is valid
     */
    public static @Nullable Rejection validate(ServerLevel level, BlockPos a, BlockPos b) {
        if (a.equals(b)) {
            return Rejection.SAME_ENDPOINT;
        }
        if (!isEndpoint(level, a) || !isEndpoint(level, b)) {
            return Rejection.INVALID_TARGET;
        }
        BlockPos hostA = hostOf(level, a);
        BlockPos hostB = hostOf(level, b);
        if (hostA != null && hostA.equals(hostB)) {
            return Rejection.INVALID_TARGET;
        }
        BlockPos rootHostA = rootHostOf(level, a);
        BlockPos rootHostB = rootHostOf(level, b);
        if (rootHostA != null && rootHostA.equals(rootHostB)) {
            return Rejection.INVALID_TARGET;
        }
        if (rootHostA != null && rootHostB != null && sameAxleLine(level, rootHostA, rootHostB)) {
            return Rejection.INVALID_TARGET;
        }
        boolean consumerA = isConsumerEndpoint(level, a);
        boolean consumerB = isConsumerEndpoint(level, b);
        if (consumerA && consumerB) {
            return Rejection.CONSUMER_TO_CONSUMER;
        }
        Belt belt = new Belt(a, b);
        if (belt.length() > Belt.MAX_LENGTH) {
            return Rejection.TOO_FAR;
        }
        Direction normalA = hostA == null ? null : normal(a, hostA);
        Direction normalB = hostB == null ? null : normal(b, hostB);
        if (normalA == null || normalB == null) {
            return Rejection.INVALID_TARGET;
        }
        //the belt stores its ends in canonical order, so the normals follow the ends of the belt, not the arguments
        boolean swapped = !belt.first().equals(a);
        Direction normalFirst = swapped ? normalB : normalA;
        Direction normalSecond = swapped ? normalA : normalB;
        if (leansBack(belt, normalFirst, normalSecond)) {
            return Rejection.LEANS_BACK;
        }
        Belts belts = Belts.get(level);
        if (belts.count(a) >= maxBelts(level, a) || belts.count(b) >= maxBelts(level, b)) {
            return Rejection.FULL;
        }
        if ((consumerA && hostBeltCount(level, hostA) >= MAX_BELTS_CONSUMER)
                || (consumerB && hostBeltCount(level, hostB) >= MAX_BELTS_CONSUMER)) {
            return Rejection.FULL;
        }
        if (blockedBy(level, belt, axisOf(belt, normalA, normalB), hostA, hostB) != null) {
            return Rejection.BLOCKED;
        }
        return null;
    }

    /**
     * The cells of one belt: the cells of its centre line, and the cells that its two drawn strands pass through. Computed
     * once per belt and kept, since a belt never changes its line. Used by {@link Belts} for its cell index.
     */
    public static Cells cellsOf(Belt belt, Vec3 axis) {
        Vec3 start = belt.first().getCenter();
        Vec3 end = belt.second().getCenter();
        int steps = Math.max(1, (int) Math.ceil(belt.length() * 16));
        Set<BlockPos> centre = new LinkedHashSet<>();
        for (int i = 0; i <= steps; i++) {
            centre.add(BlockPos.containing(start.lerp(end, (double) i / steps)).immutable());
        }
        Set<BlockPos> strand = new LinkedHashSet<>();
        for (Vec3 point : surfacePoints(belt, axis)) {
            strand.add(BlockPos.containing(point).immutable());
        }
        Set<BlockPos> all = new LinkedHashSet<>(centre);
        all.addAll(strand);
        return new Cells(List.copyOf(centre), Set.copyOf(all));
    }

    /**
     * Points on the drawn surface of both strands of a belt: the strand, with its thickness and its width. Sampled
     * densely along the loop, so a block the belt really touches has a sample inside it.
     */
    static List<Vec3> surfacePoints(Belt belt, Vec3 axis) {
        List<BeltGeometry.Sample> loop = BeltGeometry.loop(belt.first().getCenter(), belt.second().getCenter(), axis);
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i + 1 < loop.size(); i++) {
            BeltGeometry.Sample s0 = loop.get(i);
            BeltGeometry.Sample s1 = loop.get(i + 1);
            int pieces = Math.max(1, (int) Math.ceil(s1.position().distanceTo(s0.position()) * SURFACE_SAMPLES_PER_BLOCK));
            for (int k = 0; k < pieces; k++) {
                double t = (double) k / pieces;
                Vec3 centre = s0.position().lerp(s1.position(), t);
                Vec3 normal = s0.normal().lerp(s1.normal(), t).normalize();
                Vec3 width = s0.width();
                for (double thickness : new double[]{0, BeltGeometry.THICKNESS}) {
                    Vec3 surface = centre.add(normal.scale(thickness));
                    for (double across : new double[]{-BeltGeometry.HALF_WIDTH, 0, BeltGeometry.HALF_WIDTH}) {
                        points.add(surface.add(width.scale(across)));
                    }
                }
            }
        }
        return points;
    }

    /**
     * Finds the first block that obstructs a belt. The centre line of the belt obstructs through any block with a
     * collision shape in its cell. A drawn strand obstructs when it really enters the collision shape of a block in
     * another cell. The endpoints and their hosts never obstruct. Unloaded chunks are not judged, so this returns null
     * for them.
     *
     * @param axis      the shared wheel axis of the belt, see {@link #axisOf}
     * @param hostA     the host of the first end, or null if unknown
     * @param hostB     the host of the second end, or null if unknown
     * @return the position of the obstructing block, or null if the belt is free
     */
    public static @Nullable BlockPos blockedBy(LevelReader level, Belt belt, Vec3 axis, @Nullable BlockPos hostA, @Nullable BlockPos hostB) {
        Set<BlockPos> ignored = new HashSet<>();
        ignored.add(belt.first());
        ignored.add(belt.second());
        if (hostA != null) {
            ignored.add(hostA);
        }
        if (hostB != null) {
            ignored.add(hostB);
        }

        Cells cells = cellsOf(belt, axis);
        for (BlockPos cell : cells.centre()) {
            if (ignored.contains(cell) || !level.hasChunkAt(cell)) {
                continue;
            }
            if (!level.getBlockState(cell).getCollisionShape(level, cell).isEmpty()) {
                return cell;
            }
        }

        //strand cells: a block only counts if a surface point of the strand is inside its collision shape
        //only the strand-only cells with a collision shape can obstruct, so the strand is sampled only if one of them exists
        Set<BlockPos> centre = new HashSet<>(cells.centre());
        Map<BlockPos, List<AABB>> boxes = new HashMap<>();
        for (BlockPos cell : cells.all()) {
            if (ignored.contains(cell) || centre.contains(cell) || !level.hasChunkAt(cell)) {
                continue;
            }
            List<AABB> cellBoxes = level.getBlockState(cell).getCollisionShape(level, cell).toAabbs();
            if (!cellBoxes.isEmpty()) {
                boxes.put(cell.immutable(), cellBoxes);
            }
        }
        if (boxes.isEmpty()) {
            return null;
        }
        for (Vec3 point : surfacePoints(belt, axis)) {
            BlockPos cell = BlockPos.containing(point);
            List<AABB> cellBoxes = boxes.get(cell);
            if (cellBoxes == null) {
                continue;
            }
            double x = point.x - cell.getX();
            double y = point.y - cell.getY();
            double z = point.z - cell.getZ();
            for (AABB box : cellBoxes) {
                if (x >= box.minX && x <= box.maxX && y >= box.minY && y <= box.maxY && z >= box.minZ && z <= box.maxZ) {
                    return cell.immutable();
                }
            }
        }
        return null;
    }

    /**
     * Finds the pulley that is attached to a block, on any of its six sides. The block is the attached block of the
     * pulley, not necessarily its motion machine.
     *
     * @return the pulley position, or null if the block has no pulley
     */
    public static @Nullable BlockPos pulleyOf(LevelReader level, BlockPos host) {
        BlockPos unbelted = null;
        for (Direction side : Direction.values()) {
            BlockPos pos = host.relative(side);
            if (!level.hasChunkAt(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (isPulley(state) && state.getValue(PulleyBlock.FACING) == side.getOpposite()) {
                BlockPos belted = beltedPulleyInStack(level, pos, 0);
                if (belted != null) {
                    return belted;
                }
                if (unbelted == null) {
                    unbelted = pos;
                }
            }
        }
        return unbelted;
    }

    private static @Nullable BlockPos beltedPulleyInStack(LevelReader level, BlockPos pulley, int depth) {
        if (depth >= 8) {
            return null;
        }
        if (beltCount(level, pulley) > 0) {
            return pulley;
        }
        BlockState state = level.getBlockState(pulley);
        Direction back = state.getValue(PulleyBlock.FACING).getOpposite();
        BlockPos rear = pulley.relative(back);
        if (level.hasChunkAt(rear) && isPulley(level.getBlockState(rear))
                && pulley.equals(hostOf(level, rear))) {
            return beltedPulleyInStack(level, rear, depth + 1);
        }
        return null;
    }

    /**
     * Number of drive belts at a pulley. Uses the saved belts on a server and the synced belts on a client.
     */
    public static int beltCount(LevelReader level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            return Belts.get(server).count(pos);
        }
        return BeltClientCache.count(pos);
    }

    /**
     * @param centre the cells of the centre line, in order
     * @param all    the centre cells and the cells of both strands
     */
    public record Cells(List<BlockPos> centre, Set<BlockPos> all) {
    }

    /**
     * A block changed in the world. Marks the belts whose line or strands pass through its position, see
     * {@link Belts#markDirty}. Only marks: the belts are judged at the end of the tick, so no belt is broken inside the event.
     * <p>
     * Registered with {@code receiveCanceled}, so the change is seen even when another mod cancels the notification.
     */
    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            Belts.get(level).markDirty(event.getPos());
        }
    }

    /**
     * Breaks a belt if a block now obstructs it. Belts with an unloaded endpoint are not judged, and unloaded cells never
     * obstruct, so unloaded chunks never break a belt. Each broken belt drops exactly one drive belt item.
     */
    private static void breakIfBlocked(ServerLevel level, Belts belts, Belt belt) {
        if (!belts.contains(belt) || !level.hasChunkAt(belt.first()) || !level.hasChunkAt(belt.second())) {
            return;
        }
        Vec3 axis = belts.axisOf(belt);
        if (axis == null) {
            return;
        }
        BlockPos blocker = blockedBy(level, belt, axis, belts.hostOf(belt.first()), belts.hostOf(belt.second()));
        if (blocker != null && belts.remove(level, belt)) {
            Block.popResource(level, blocker, new ItemStack(ItemRegistry.DRIVE_BELT.get()));
        }
    }

    /**
     * At the end of every server tick: judges the belts that a block change marked, then a slice of the safety sweep.
     * The sweep catches writes that send no neighbour update (flag 2 only) and changes made while part of a belt was
     * unloaded. It checks each belt about once per {@link Belts#SWEEP_PERIOD_TICKS} ticks, and reconciles the gearboxes of
     * the loaded chunks against the saved topology.
     */
    public static void onServerTick(ServerTickEvent.Post event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            Belts belts = Belts.get(level);
            if (belts.all().isEmpty() && belts.relays().isEmpty()) {
                continue;
            }
            for (Belt belt : belts.takeDirty()) {
                breakIfBlocked(level, belts, belt);
            }
            int budget = belts.sweepTick(level);
            for (int i = 0; i < budget; i++) {
                Belt belt = belts.nextSweep();
                if (belt == null) {
                    break;
                }
                boolean dropped = dropIfUnsupported(level, belt.first());
                dropped |= dropIfUnsupported(level, belt.second());
                if (!dropped) {
                    breakIfBlocked(level, belts, belt);
                }
            }
        }
    }

    /**
     * Drops a loaded pulley whose host is also loaded and no longer accepts it (catches old-world pulleys whose host chunk
     * loaded after the pulley's own {@code onLoad}). Removing the pulley drops its attached belts once via {@link #breakAt}.
     */
    private static boolean dropIfUnsupported(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof PulleyBlock && !state.canSurvive(level, pos)) {
            level.destroyBlock(pos, true);
            return true;
        }
        return false;
    }

    /**
     * Removes all belts at a broken endpoint and drops one drive belt item per removed belt. Belts are removed only once,
     * so breaking both ends of a belt drops exactly one item.
     */
    public static void breakAt(ServerLevel level, BlockPos pos) {
        List<Belt> removed = Belts.get(level).removeAt(level, pos);
        if (!removed.isEmpty()) {
            Block.popResource(level, pos, new ItemStack(ItemRegistry.DRIVE_BELT.get(), removed.size()));
        }
    }
}
