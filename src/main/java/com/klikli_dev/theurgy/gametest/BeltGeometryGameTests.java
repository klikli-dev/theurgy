// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBounds;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyPose;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Checks of the pure belt and pulley geometry the renderer uses. They run on the server, so they check the math, not
 * pixels: the rendered images are checked offline.
 */
public class BeltGeometryGameTests {

    private static final double EPS = 1e-6;

    private static final Vec3 UP_AXIS = new Vec3(0, 1, 0);

    private static boolean close(Vec3 a, Vec3 b) {
        return a.distanceTo(b) < EPS;
    }

    private static boolean finite(Vec3 v) {
        return Double.isFinite(v.x) && Double.isFinite(v.y) && Double.isFinite(v.z);
    }

    private static Vec3 unitOf(Direction direction) {
        return Vec3.atLowerCornerOf(direction.getUnitVec3i());
    }

    /**
     * Directions of belts: every integer vector with components in -2..2, except zero. Dense enough to cover all
     * orientations a belt can take between two pulleys.
     */
    private static List<Vec3> beltDirections() {
        List<Vec3> directions = new ArrayList<>();
        for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    if (x != 0 || y != 0 || z != 0) {
                        directions.add(new Vec3(x, y, z));
                    }
                }
            }
        }
        return directions;
    }

    /**
     * The belt width runs along the wheel axis. A belt along the axis gets some width perpendicular to itself.
     */
    public static void widthFollowsAxis(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            Vec3 width = BeltGeometry.widthDirection(new Vec3(1, 0, 0), UP_AXIS);
            helper.assertTrue(close(width, UP_AXIS), "The belt width must run along the wheel axis, got " + width);
            Vec3 parallel = BeltGeometry.widthDirection(UP_AXIS, UP_AXIS);
            helper.assertTrue(Math.abs(parallel.length() - 1) < EPS && Math.abs(parallel.dot(UP_AXIS)) < EPS,
                    "A belt along its axis needs a unit width perpendicular to it, got " + parallel);
            helper.succeed();
        });
    }

    /**
     * The shared axis of a belt is a unit vector perpendicular to the belt, for every pair of host sides and a dense set of
     * belt directions. It is never NaN.
     */
    public static void commonAxisPerpendicularAndFinite(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            for (Vec3 belt : beltDirections()) {
                for (Direction na : Direction.values()) {
                    for (Direction nb : Direction.values()) {
                        Vec3 axis = BeltGeometry.commonAxis(belt, unitOf(na), unitOf(nb));
                        helper.assertTrue(finite(axis), "The shared axis must be finite for " + belt + " " + na + " " + nb + ", got " + axis);
                        helper.assertTrue(Math.abs(axis.length() - 1) < EPS, "The shared axis must be a unit vector, got " + axis);
                        helper.assertTrue(Math.abs(axis.dot(belt.normalize())) < EPS,
                                "The shared axis must be perpendicular to the belt " + belt + ", got " + axis);
                    }
                }
            }
            helper.succeed();
        });
    }

    /**
     * Both ends of a belt use the same axis, and the axis does not depend on the order of the ends: swapping the ends swaps
     * their host sides and reverses the belt direction, and gives the same axis.
     */
    public static void commonAxisIndependentOfEndOrder(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            for (Vec3 belt : beltDirections()) {
                for (Direction na : Direction.values()) {
                    for (Direction nb : Direction.values()) {
                        Vec3 forward = BeltGeometry.commonAxis(belt, unitOf(na), unitOf(nb));
                        Vec3 backward = BeltGeometry.commonAxis(belt.scale(-1), unitOf(nb), unitOf(na));
                        helper.assertTrue(close(forward, backward),
                                "The axis must not depend on the order of the ends: " + forward + " vs " + backward + " for " + belt + " " + na + " " + nb);
                    }
                }
            }
            helper.succeed();
        });
    }

    /**
     * A vertical belt between pulleys on two sides of its hosts still gets a perpendicular axis, and a belt that runs
     * exactly into the host of one end (d.n equals the normal) takes the non-zero projection of the other end.
     */
    public static void commonAxisForVerticalAndDegenerateBelts(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            Vec3 up = new Vec3(0, 1, 0);
            Vec3 axis = BeltGeometry.commonAxis(up, unitOf(Direction.NORTH), unitOf(Direction.SOUTH));
            helper.assertTrue(close(axis, new Vec3(0, 0, 1)) || close(axis, new Vec3(0, 0, -1)),
                    "A vertical belt between north and south pulleys needs the horizontal axis, got " + axis);
            Vec3 degenerate = BeltGeometry.commonAxis(up, unitOf(Direction.UP), unitOf(Direction.DOWN));
            helper.assertTrue(finite(degenerate) && Math.abs(degenerate.dot(up)) < EPS,
                    "A belt whose host directions are both along the belt needs a fixed perpendicular, got " + degenerate);
            helper.succeed();
        });
    }

    /**
     * The strands sit 4 pixels from the centre line of a straight belt, and 4 pixels from the centre of each wheel on the
     * arcs. The loop closes on its first point.
     */
    public static void strandsSitFourPixelsFromCentres(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            Vec3 a = new Vec3(0.5, 0.5, 0.5);
            Vec3 b = new Vec3(4.5, 0.5, 0.5);
            List<BeltGeometry.Sample> loop = BeltGeometry.loop(a, b, UP_AXIS);
            helper.assertTrue(loop.size() > 4, "A belt needs a loop of samples, got " + loop.size());
            for (BeltGeometry.Sample sample : loop) {
                Vec3 p = sample.position();
                double distance;
                if (p.x >= a.x - EPS && p.x <= b.x + EPS) {
                    //straight part: distance from the centre line along x
                    distance = Math.sqrt((p.y - a.y) * (p.y - a.y) + (p.z - a.z) * (p.z - a.z));
                } else {
                    distance = Math.min(p.distanceTo(a), p.distanceTo(b));
                }
                helper.assertTrue(Math.abs(distance - BeltGeometry.STRAND_RADIUS) < EPS,
                        "Every strand sits 4 pixels from its centre line or wheel, got " + distance + " at " + p);
            }
            Vec3 first = loop.get(0).position();
            Vec3 last = loop.get(loop.size() - 1).position();
            helper.assertTrue(close(first, last), "The loop must close on its first point, got " + first + " and " + last);
            helper.succeed();
        });
    }

    /**
     * The top strand runs from A to B and the bottom strand runs from B to A along the loop. The texture scrolls along the
     * loop, so the two strands move in opposite directions along the belt.
     */
    public static void strandsMoveOppositeWays(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            Vec3 a = new Vec3(0.5, 0.5, 0.5);
            Vec3 b = new Vec3(4.5, 0.5, 0.5);
            Vec3 dir = new Vec3(1, 0, 0);
            List<BeltGeometry.Sample> loop = BeltGeometry.loop(a, b, UP_AXIS);
            //the straight strands lie on the z side of the belt, the arcs are left out: only the straight parts run one way
            List<BeltGeometry.Sample> top = new ArrayList<>();
            List<BeltGeometry.Sample> bottom = new ArrayList<>();
            for (BeltGeometry.Sample sample : loop) {
                double x = sample.position().x;
                if (x <= a.x + EPS || x >= b.x - EPS) {
                    continue;
                }
                if (sample.normal().z > 0) {
                    top.add(sample);
                } else {
                    bottom.add(sample);
                }
            }
            helper.assertTrue(top.size() >= 3 && bottom.size() >= 3, "Both straight strands need samples, got " + top.size() + " and " + bottom.size());
            helper.assertTrue(increasesWithDistance(top, a, dir), "The top strand must run from A to B along the loop");
            helper.assertTrue(!increasesWithDistance(bottom, a, dir), "The bottom strand must run from B to A along the loop");
            helper.succeed();
        });
    }

    /**
     * True if the samples, ordered by distance along the loop, move along dir in the same sense (increasing).
     */
    private static boolean increasesWithDistance(List<BeltGeometry.Sample> samples, Vec3 origin, Vec3 dir) {
        List<BeltGeometry.Sample> sorted = new ArrayList<>(samples);
        sorted.sort((x, y) -> Double.compare(x.distance(), y.distance()));
        double first = sorted.get(0).position().subtract(origin).dot(dir);
        double last = sorted.get(sorted.size() - 1).position().subtract(origin).dot(dir);
        return last > first;
    }

    /**
     * Phase advances with partial ticks: two half ticks add up to one tick. An unloaded belt does not move. The phase
     * stays wrapped to one loop, so a long time does not lose precision.
     */
    public static void phaseAccumulatesPartialTicks(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            double whole = BeltGeometry.advancePhase(0, 1, 1.0, 100);
            double halves = BeltGeometry.advancePhase(BeltGeometry.advancePhase(0, 1, 0.5, 100), 1, 0.5, 100);
            helper.assertTrue(Math.abs(whole) > 1e-6, "A loaded belt must move, got " + whole);
            helper.assertTrue(Math.abs(whole - halves) < 1e-9, "Two half ticks must add up to one tick, got " + halves + " and " + whole);
            helper.assertTrue(BeltGeometry.advancePhase(3, 0, 50, 100) == 3, "An unloaded belt must not move");

            double long10M = BeltGeometry.advancePhase(0, 1, 10_000_000, 40);
            helper.assertTrue(long10M >= 0 && long10M < 40, "The phase stays wrapped to one loop, got " + long10M);
            double expected = (10_000_000 * BeltGeometry.SCROLL_BLOCKS_PER_SECOND / 20.0) % 40;
            helper.assertTrue(Math.abs(long10M - expected) < 1e-6, "The phase must match the total scroll, got " + long10M + " expected " + expected);
            helper.succeed();
        });
    }

    /**
     * The model's host side turns onto the host's facing, about the centre of the block, for all six facings. The block
     * centre itself stays where it is.
     */
    public static void pulleyTurnsAboutBlockCentre(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            Vec3 centre = new Vec3(0.5, 0.5, 0.5);
            for (Direction facing : Direction.values()) {
                Vec3 expected = centre.add(Vec3.atLowerCornerOf(facing.getUnitVec3i()).scale(0.5));
                Vector3f got = PulleyPose.toBlockLocal(facing, new Vector3f(0, 0.5f, -0.5f));
                Vec3 gotVec = new Vec3(got.x, got.y, got.z);
                helper.assertTrue(close(gotVec, expected),
                        "The host face of the model must turn to " + facing + ": expected " + expected + ", got " + gotVec);
                Vector3f middle = PulleyPose.toBlockLocal(facing, new Vector3f(0, 0.5f, 0));
                helper.assertTrue(close(new Vec3(middle.x, middle.y, middle.z), centre),
                        "The block centre must stay fixed for " + facing + ", got " + middle);
            }
            helper.succeed();
        });
    }

    /**
     * The wheel axis of every pulley, after its pose, is the shared axis of its belt, for all six facings and a dense set of
     * belts. The pose only sets the wheel's line, so the axis may point either way.
     */
    public static void poseMatchesSharedAxisForAllFacings(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            for (Direction facing : Direction.values()) {
                for (Vec3 belt : beltDirections()) {
                    Vec3 axis = BeltGeometry.commonAxis(belt, unitOf(facing.getOpposite()), unitOf(facing.getOpposite()));
                    Vec3 wheel = wheelAxisInWorld(facing, axis, belt);
                    Vec3 cross = wheel.cross(axis);
                    helper.assertTrue(cross.length() < 1e-5,
                            "The wheel axis of a " + facing + " pulley must be the shared axis for belt " + belt + ", got " + wheel + " vs " + axis);
                }
            }
            helper.succeed();
        });
    }

    /**
     * Both ends of a belt turn the same way and their rim moves at the belt speed: the rim point on the top strand, turned
     * by the spin of its wheel, moves along the belt with the belt's speed. Checked at both wheels of a belt for all facing
     * pairs, so the wheels never slip and never turn against each other.
     */
    public static void rimSpeedEqualsBeltSpeedBothEndsTurnSameWay(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            Vec3 centreA = new Vec3(0.5, 0.5, 0.5);
            Vec3 centreB = new Vec3(4.5, 0.5, 0.5);
            Vec3 belt = centreB.subtract(centreA);
            double speed = BeltGeometry.SCROLL_BLOCKS_PER_SECOND;
            for (Direction na : Direction.values()) {
                for (Direction nb : Direction.values()) {
                    Vec3 axis = BeltGeometry.commonAxis(belt, unitOf(na), unitOf(nb));
                    List<BeltGeometry.Sample> loop = BeltGeometry.loop(centreA, centreB, axis);
                    //the top strand touches wheel A at the first sample and wheel B at the sample that ends the straight part.
                    //The belt runs A to B on the top strand, so it travels along +belt at both contacts.
                    Vec3 contactA = loop.get(0).position();
                    Vec3 contactB = loop.get(BeltGeometry.STRAIGHT_STEPS).position();
                    double rimA = rimVelocityAlongBelt(na.getOpposite(), axis, belt, centreA, contactA, belt, speed);
                    double rimB = rimVelocityAlongBelt(nb.getOpposite(), axis, belt.scale(-1), centreB, contactB, belt, speed);
                    helper.assertTrue(Math.abs(rimA - speed) < 1e-5,
                            "The rim of wheel A must move at the belt speed " + speed + ", got " + rimA + " for " + na + " " + nb);
                    helper.assertTrue(Math.abs(rimB - speed) < 1e-5,
                            "The rim of wheel B must move at the belt speed " + speed + ", got " + rimB + " for " + na + " " + nb);
                }
            }
            helper.succeed();
        });
    }

    /**
     * Speed along the travel direction of the belt, of a rim point at the contact, for a wheel spinning at the belt speed in
     * its pose. Positive when the rim moves the way the belt travels.
     *
     * @param poseBelt the direction from this wheel to the other end, which the pose is built for
     * @param travel   the direction the belt travels at the contact
     */
    private static double rimVelocityAlongBelt(Direction facing, Vec3 axis, Vec3 poseBelt, Vec3 centre, Vec3 contact, Vec3 travel, double speed) {
        Vec3 offset = contact.subtract(centre);
        Vec3 wheelAxis = wheelAxisInWorld(facing, axis, poseBelt);
        Vector3f axisF = new Vector3f((float) axis.x, (float) axis.y, (float) axis.z);
        Vector3f beltF = new Vector3f((float) poseBelt.x, (float) poseBelt.y, (float) poseBelt.z).normalize();
        PulleyPose.WheelPose pose = PulleyPose.wheelPose(facing, axisF, beltF);
        int sign = PulleyPose.spinSign(facing, pose, axisF);
        //angular speed about the wheel axis in radians per second, so the rim at the strand radius moves at the belt speed
        double angular = sign * speed / BeltGeometry.STRAND_RADIUS;
        Vec3 velocity = wheelAxis.scale(angular).cross(offset);
        return velocity.dot(travel.normalize());
    }

    /**
     * The render bounds of a belt contain every loop sample expanded by the belt width and thickness, for every belt
     * direction and host-side pair, with either end first. The bounds stay tight: no axis is longer than the centre-line
     * span plus the strand radius, the half width and the thickness on both ends, and they are never infinite.
     */
    public static void boundsContainEveryLoopSample(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            double slack = 2 * (BeltGeometry.STRAND_RADIUS + BeltGeometry.HALF_WIDTH + BeltGeometry.THICKNESS) + 1e-6;
            for (Vec3 belt : beltDirections()) {
                for (Direction na : Direction.values()) {
                    for (Direction nb : Direction.values()) {
                        for (boolean swapped : new boolean[]{false, true}) {
                            Vec3 centreA = new Vec3(0.5, 0.5, 0.5);
                            Vec3 centreB = centreA.add(belt);
                            Vec3 first = swapped ? centreB : centreA;
                            Vec3 second = swapped ? centreA : centreB;
                            Direction firstNormal = swapped ? nb : na;
                            Direction secondNormal = swapped ? na : nb;
                            Vec3 axis = BeltGeometry.commonAxis(second.subtract(first), unitOf(firstNormal), unitOf(secondNormal));
                            AABB box = BeltGeometry.bounds(first, second, axis);
                            helper.assertTrue(box != AABB.INFINITE, "Belt bounds must never be infinite for " + belt + " " + na + " " + nb);
                            helper.assertTrue(box.getXsize() <= Math.abs(second.x - first.x) + slack
                                            && box.getYsize() <= Math.abs(second.y - first.y) + slack
                                            && box.getZsize() <= Math.abs(second.z - first.z) + slack,
                                    "Belt bounds must stay tight for " + belt + " " + na + " " + nb + " swapped=" + swapped + ", got " + box);
                            for (BeltGeometry.Sample sample : BeltGeometry.loop(first, second, axis)) {
                                Vec3 width = sample.width().scale(BeltGeometry.HALF_WIDTH);
                                Vec3 normal = sample.normal().scale(BeltGeometry.THICKNESS);
                                for (int widthSign = -1; widthSign <= 1; widthSign += 2) {
                                    for (int normalSign = -1; normalSign <= 1; normalSign += 2) {
                                        Vec3 corner = sample.position().add(width.scale(widthSign)).add(normal.scale(normalSign));
                                        helper.assertTrue(containsWithSlack(box, corner),
                                                "Belt bounds must contain every loop sample with width and thickness for " + belt + " " + na + " " + nb
                                                        + " swapped=" + swapped + ", corner " + corner + " outside " + box);
                                    }
                                }
                            }
                        }
                    }
                }
            }
            helper.succeed();
        });
    }

    /**
     * The per-pulley world box the renderer uses, at real far-from-origin positions: it contains both pulley blocks
     * and every world-space belt sample with width and thickness, and it is exactly the union of those two, no larger.
     * Covers all six belt directions, a diagonal and a 16-block belt. A box built from centres relative to the pulley
     * sits near the world origin and fails every containment check here.
     */
    public static void renderBoundsFarFromOriginContainEverySample(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            BlockPos base = new BlockPos(123, 64, -87);
            BlockPos[] offsets = {
                    new BlockPos(3, 0, 0), new BlockPos(-3, 0, 0),
                    new BlockPos(0, 3, 0), new BlockPos(0, -3, 0),
                    new BlockPos(0, 0, 3), new BlockPos(0, 0, -3),
                    new BlockPos(3, 2, -3), new BlockPos(16, 0, 0)};
            for (BlockPos offset : offsets) {
                BlockPos first = base;
                BlockPos second = base.offset(offset);
                Belt belt = new Belt(first, second);
                Vec3 centreA = PulleyBounds.worldCentre(first);
                Vec3 centreB = PulleyBounds.worldCentre(second);
                Vec3 axis = BeltGeometry.commonAxis(centreB.subtract(centreA), unitOf(Direction.UP), unitOf(Direction.UP));
                AABB box = PulleyBounds.renderBounds(first, List.of(belt), ignored -> axis);
                helper.assertTrue(box.minX <= first.getX() && box.minY <= first.getY() && box.minZ <= first.getZ()
                                && box.maxX >= first.getX() + 1 && box.maxY >= first.getY() + 1 && box.maxZ >= first.getZ() + 1
                                && box.minX <= second.getX() && box.minY <= second.getY() && box.minZ <= second.getZ()
                                && box.maxX >= second.getX() + 1 && box.maxY >= second.getY() + 1 && box.maxZ >= second.getZ() + 1,
                        "The render box must contain both pulley blocks for offset " + offset + ", got " + box);
                AABB expected = union(new AABB(first), union(new AABB(second), BeltGeometry.bounds(centreA, centreB, axis)));
                helper.assertTrue(Math.abs(box.minX - expected.minX) < EPS && Math.abs(box.minY - expected.minY) < EPS
                                && Math.abs(box.minZ - expected.minZ) < EPS && Math.abs(box.maxX - expected.maxX) < EPS
                                && Math.abs(box.maxY - expected.maxY) < EPS && Math.abs(box.maxZ - expected.maxZ) < EPS,
                        "The render box must be exactly the belt extent plus both pulley blocks for offset " + offset
                                + ", got " + box + " expected " + expected);
                for (BeltGeometry.Sample sample : BeltGeometry.loop(centreA, centreB, axis)) {
                    Vec3 width = sample.width().scale(BeltGeometry.HALF_WIDTH);
                    Vec3 normal = sample.normal().scale(BeltGeometry.THICKNESS);
                    for (int widthSign = -1; widthSign <= 1; widthSign += 2) {
                        for (int normalSign = -1; normalSign <= 1; normalSign += 2) {
                            Vec3 corner = sample.position().add(width.scale(widthSign)).add(normal.scale(normalSign));
                            helper.assertTrue(containsWithSlack(box, corner),
                                    "The render box must contain every world-space belt sample with width and thickness for offset "
                                            + offset + ", corner " + corner + " outside " + box);
                        }
                    }
                }
            }
            AABB alone = PulleyBounds.renderBounds(base, List.of(), ignored -> {
                throw new AssertionError("A pulley starting no belt needs no axis");
            });
            helper.assertTrue(alone.equals(new AABB(base)),
                    "A pulley starting no belt keeps the unit cube at its position, got " + alone);
            helper.succeed();
        });
    }

    /**
     * Inclusive containment with epsilon slack: {@link AABB#contains(Vec3)} is max-exclusive, so a corner lying exactly
     * on the box boundary (as the corners that define the bounds do) would fail it.
     */
    private static boolean containsWithSlack(AABB box, Vec3 corner) {
        return corner.x >= box.minX - EPS && corner.x <= box.maxX + EPS
                && corner.y >= box.minY - EPS && corner.y <= box.maxY + EPS
                && corner.z >= box.minZ - EPS && corner.z <= box.maxZ + EPS;
    }

    private static AABB union(AABB a, AABB b) {
        return new AABB(Math.min(a.minX, b.minX), Math.min(a.minY, b.minY), Math.min(a.minZ, b.minZ),
                Math.max(a.maxX, b.maxX), Math.max(a.maxY, b.maxY), Math.max(a.maxZ, b.maxZ));
    }

    /**
     * The wheel axis of a pulley after its pose, in world space: the wheel's own Z axis, turned by the turntable and tilt.
     */
    private static Vec3 wheelAxisInWorld(Direction facing, Vec3 axis, Vec3 belt) {
        Vector3f axisF = new Vector3f((float) axis.x, (float) axis.y, (float) axis.z);
        Vector3f beltF = new Vector3f((float) belt.x, (float) belt.y, (float) belt.z);
        PulleyPose.WheelPose pose = PulleyPose.wheelPose(facing, axisF, beltF.normalize());
        Quaternionf wheel = new Quaternionf(PulleyPose.turnFor(facing))
                .rotateZ((float) pose.turntable())
                .rotateX((float) pose.tilt());
        Vector3f z = wheel.transform(new Vector3f(0, 0, 1));
        return new Vec3(z.x, z.y, z.z);
    }
}
