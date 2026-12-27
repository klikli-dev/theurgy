// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pulley;

import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltGeometry;
import net.minecraft.core.Direction;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How a pulley model is turned to its host side. The model is built for a host on its NORTH side, see
 * {@link PulleyRenderer}. The turn is about the centre of the block, so the pulley stays in its block for every facing.
 * <p>
 * GeckoLib first moves the model origin to the bottom centre of the block (0.5, 0, 0.5) and only then calls the block
 * rotation, so the pivot is given in that space: the block centre minus that offset.
 */
public final class PulleyPose {

    /**
     * Offset GeckoLib applies before the block rotation: the model origin at the bottom centre of the block.
     */
    public static final Vector3f GECKOLIB_ORIGIN = new Vector3f(0.5f, 0, 0.5f);

    /**
     * Pivot of the turn in the space after {@link #GECKOLIB_ORIGIN}: the block centre minus that origin.
     */
    public static final Vector3f PIVOT = new Vector3f(0, 0.5f, 0);

    private PulleyPose() {
    }

    /**
     * The turn that moves the model's host side (NORTH) onto the given facing. Identity for NORTH and no facing.
     */
    public static Quaternionf turnFor(Direction facing) {
        Quaternionf turn = new Quaternionf();
        if (facing == null) {
            return turn;
        }
        return switch (facing) {
            case EAST -> turn.rotationY((float) Math.toRadians(-90));
            case SOUTH -> turn.rotationY((float) Math.toRadians(180));
            case WEST -> turn.rotationY((float) Math.toRadians(90));
            case UP -> turn.rotationX((float) Math.toRadians(90));
            case DOWN -> turn.rotationX((float) Math.toRadians(-90));
            default -> turn;
        };
    }

    /**
     * Where a point of the model ends up in block space: turned about the pivot, then moved to the GeckoLib origin.
     */
    public static Vector3f toBlockLocal(Direction facing, Vector3f model) {
        Vector3f point = new Vector3f(model).sub(PIVOT);
        turnFor(facing).transform(point);
        return point.add(PIVOT).add(GECKOLIB_ORIGIN);
    }

    /**
     * Bone angles of a wheel that carries one belt, in radians. The turntable turns about Z, the tilt about X, both are
     * children of the base. The wheel bone spins about its own Z.
     *
     * @param turntable angle of the turntable bone, rotation about Z
     * @param tilt      angle of the tilt bone, rotation about X, in [0, pi/2]
     */
    public record WheelPose(double turntable, double tilt) {
    }

    /**
     * The bone angles that put the wheel axis of a pulley on the shared axis of its belt.
     *
     * @param facing the pulley's facing, from the pulley to its host
     * @param axis   the shared wheel axis of the belt, a unit vector perpendicular to the belt
     * @param belt   the direction from this pulley to the other end of its belt
     * @return the bone angles
     */
    public static WheelPose wheelPose(Direction facing, Vector3f axis, Vector3f belt) {
        Quaternionf inverse = new Quaternionf(turnFor(facing)).invert();
        Vector3f a = inverse.transform(new Vector3f(axis)).normalize();
        Vector3f d = inverse.transform(new Vector3f(belt)).normalize();
        if (a.z > 0) {
            a.negate();
        }
        double tilt = Math.acos(Math.max(-1, Math.min(1, -a.z)));
        Vector3f s = tilt > 1e-3 ? a : d;
        double turntable = Math.atan2(-s.x, s.y);
        return new WheelPose(turntable, tilt);
    }

    /**
     * The sign of the wheel spin that makes the belt drive the wheel: a positive spin turns the wheel about the shared axis
     * in the same sense as the belt runs over its top strand, so both ends of one belt turn the same way.
     *
     * @return +1 or -1
     */
    public static double wheelAngle(Direction facing, WheelPose pose, Vector3f axis, double phase) {
        return spinSign(facing, pose, axis) * phase / BeltGeometry.STRAND_RADIUS;
    }

    public static int spinSign(Direction facing, WheelPose pose, Vector3f axis) {
        Quaternionf wheel = new Quaternionf(turnFor(facing))
                .rotateZ((float) pose.turntable())
                .rotateX((float) pose.tilt());
        Vector3f wheelAxis = wheel.transform(new Vector3f(0, 0, 1));
        return wheelAxis.dot(axis) >= 0 ? 1 : -1;
    }
}
