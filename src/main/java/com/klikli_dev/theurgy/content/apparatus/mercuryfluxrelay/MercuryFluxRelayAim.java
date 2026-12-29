// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Client-free aiming math for the mercury flux relay.
 * <p>
 * All directions are converted into GeckoLib's unrotated model space (undoing the FACING rotation; the geo JSON
 * mirrors x, so the receiver arc sits on model +x). The head rests along model +y and the receiver rests along model
 * +y; their rotations are computed as quaternions around the model pivot {@code (0, 8, 0)} px so they can be
 * interpolated and converted to GeckoLib's bone snapshot Euler angles (Rz * Ry * Rx).
 */
public final class MercuryFluxRelayAim {

    public static final double HEAD_TIP_DISTANCE_PX = 7.4;
    public static final double RECEIVER_LENS_DISTANCE_PX = 7.5;
    public static final double MODEL_PIVOT_Y_PX = MercuryFluxTransporterGeometry.MODEL_PIVOT_PX.y;

    private static final Vector3f UP = new Vector3f(0.0F, 1.0F, 0.0F);
    private static final Vector3f POSITIVE_X = new Vector3f(1.0F, 0.0F, 0.0F);
    private static final float EPSILON = 1.0e-6F;

    private MercuryFluxRelayAim() {
    }

    /**
     * Converts a world-space direction (world axes, any length) to a unit direction in the unrotated GeckoLib model
     * space, undoing the FACING rotation. Zero vectors fall back to model up.
     */
    public static Vector3f toModelDirection(Direction facing, Vec3 worldDirection) {
        if (worldDirection.lengthSqr() < 1.0e-12) {
            return new Vector3f(UP);
        }
        Vector3f direction = new Vector3f((float) worldDirection.x, (float) worldDirection.y, (float) worldDirection.z).normalize();
        MercuryFluxTransporterGeometry.rotationFor(facing).conjugate().transform(direction);
        return direction.normalize();
    }

    /**
     * Shortest-arc orientation that points the head's local +y along the given world-space direction.
     */
    public static Quaternionf headOrientation(Direction facing, Vec3 targetWorldDirection) {
        return headOrientationFromModelDirection(toModelDirection(facing, targetWorldDirection));
    }

    public static Quaternionf headOrientationFromModelDirection(Vector3f targetModelDirection) {
        Vector3f direction = normalizeOrUp(targetModelDirection);
        Vector3f axis = new Vector3f(UP).cross(direction);
        float sin = axis.length();
        float dot = UP.dot(direction);
        if (sin < 1.0e-6F) {
            return dot >= 0.0F ? new Quaternionf() : new Quaternionf().rotationX((float) Math.PI);
        }
        axis.normalize();
        float angle = (float) Math.atan2(sin, dot);
        return new Quaternionf().fromAxisAngleRad(axis, angle).normalize();
    }

    /**
     * Receiver orientation: local +y points at the sender (r) while local +x (the arc side) is rolled to the
     * side derived from the target direction (h). Both vectors are world-space directions; h may be null if the relay
     * has no target.
     */
    public static Quaternionf receiverOrientation(Direction facing, Vec3 senderWorldDirection,
                                                  @Nullable Vec3 targetWorldDirection) {
        Vector3f r = toModelDirection(facing, senderWorldDirection);
        Vector3f h = targetWorldDirection == null ? new Vector3f(UP) : toModelDirection(facing, targetWorldDirection);
        return receiverOrientationFromModelDirections(r, h);
    }

    public static Quaternionf receiverOrientationFromModelDirections(Vector3f senderModelDirection,
                                                                     @Nullable Vector3f targetModelDirection) {
        Vector3f r = normalizeOrUp(senderModelDirection);
        Vector3f h = targetModelDirection == null ? new Vector3f(UP) : normalizeOrUp(targetModelDirection);

        Vector3f a = new Vector3f(r).cross(h);
        if (a.lengthSquared() < EPSILON) {
            a.set(r).cross(UP);
        }
        if (a.lengthSquared() < EPSILON) {
            a.set(POSITIVE_X);
        }
        a.normalize();
        if (a.y < 0.0F) {
            a.negate();
        }

        Vector3f z = new Vector3f(a).cross(r).normalize();
        Matrix3f basis = new Matrix3f().set(a, r, z);
        return new Quaternionf().setFromNormalized(basis).normalize();
    }

    /**
     * Rotates the rest tip at {@code distancePx} along model +y by the model-space orientation and returns the
     * block-local position for the given facing.
     */
    public static Vec3 tipLocal(Direction facing, Quaternionf modelOrientation, double distancePx) {
        Vector3f offset = new Vector3f(0.0F, (float) distancePx, 0.0F);
        modelOrientation.transform(offset);
        Vec3 modelPoint = new Vec3(
                MercuryFluxTransporterGeometry.MODEL_PIVOT_PX.x + offset.x,
                MODEL_PIVOT_Y_PX + offset.y,
                MercuryFluxTransporterGeometry.MODEL_PIVOT_PX.z + offset.z
        );
        return MercuryFluxTransporterGeometry.toBlockLocal(facing, modelPoint);
    }

    public static Vec3 beamOriginLocal(Direction facing, Quaternionf headOrientation) {
        return tipLocal(facing, headOrientation, HEAD_TIP_DISTANCE_PX);
    }

    public static Vec3 receiverLensLocal(Direction facing, Quaternionf receiverOrientation) {
        return tipLocal(facing, receiverOrientation, RECEIVER_LENS_DISTANCE_PX);
    }

    public static Vec3 beamOriginWorld(BlockPos pos, Direction facing, Quaternionf headOrientation) {
        return Vec3.atLowerCornerOf(pos).add(beamOriginLocal(facing, headOrientation));
    }

    public static Vec3 receiverLensWorld(BlockPos pos, Direction facing, Quaternionf receiverOrientation) {
        return Vec3.atLowerCornerOf(pos).add(receiverLensLocal(facing, receiverOrientation));
    }

    /**
     * Spherically interpolates {@code current} towards {@code target}, mutating and returning {@code current}.
     */
    public static Quaternionf slerp(Quaternionf current, Quaternionf target, float alpha) {
        return current.slerp(target, alpha);
    }

    /**
     * Converts a model-space orientation to the Euler angles expected by GeckoLib's {@code BoneSnapshot}, which
     * applies Z, then Y, then X (R = Rz * Ry * Rx).
     *
     * @return (rotX, rotY, rotZ) in radians
     */
    public static Vector3f toGeckoLibEuler(Quaternionf orientation) {
        Matrix3f matrix = new Matrix3f().set(orientation);
        //JOML matrices are column-major and Matrix3f.get(column, row) takes column first.
        double m20 = matrix.get(0, 2);
        double sy = Math.max(-1.0, Math.min(1.0, -m20));
        double y = Math.asin(sy);
        double cy = Math.cos(y);
        double x;
        double z;
        if (Math.abs(cy) > 1.0e-3) {
            x = Math.atan2(matrix.get(1, 2), matrix.get(2, 2));
            z = Math.atan2(matrix.get(0, 1), matrix.get(0, 0));
        } else {
            x = 0.0;
            if (sy > 0.0) {
                z = -Math.atan2(matrix.get(1, 0), matrix.get(2, 0));
            } else {
                z = Math.atan2(-matrix.get(1, 0), -matrix.get(2, 0));
            }
        }
        return new Vector3f((float) x, (float) y, (float) z);
    }

    /**
     * Rebuilds a quaternion from GeckoLib Euler angles (R = Rz * Ry * Rx); inverse of {@link #toGeckoLibEuler}.
     */
    public static Quaternionf fromGeckoLibEuler(float rotX, float rotY, float rotZ) {
        return new Quaternionf().rotationZ(rotZ)
                .mul(new Quaternionf().rotationY(rotY))
                .mul(new Quaternionf().rotationX(rotX))
                .normalize();
    }

    private static Vector3f normalizeOrUp(Vector3f direction) {
        if (direction.lengthSquared() < EPSILON) {
            return new Vector3f(UP);
        }
        return new Vector3f(direction).normalize();
    }
}
