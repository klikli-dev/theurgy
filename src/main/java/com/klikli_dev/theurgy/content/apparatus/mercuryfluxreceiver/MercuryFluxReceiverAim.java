// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxAim;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Client-free aiming of the receiver head. The head rests along the block's FACING (away from the machine) and turns
 * toward the feeding sender, clamped to {@link #MAX_TILT_DEGREES} so the mesh never clips into the machine face.
 */
public final class MercuryFluxReceiverAim {

    /**
     * The head tilts without clipping up to 65 degrees; keep a 5 degree margin.
     */
    public static final double MAX_TILT_DEGREES = 60.0;

    private static final double COS_MAX_TILT = Math.cos(Math.toRadians(MAX_TILT_DEGREES));
    private static final double SIN_MAX_TILT = Math.sin(Math.toRadians(MAX_TILT_DEGREES));

    private MercuryFluxReceiverAim() {
    }

    /**
     * Clamps a sender direction to a cone of at most {@link #MAX_TILT_DEGREES} around the block's facing axis.
     */
    public static Vec3 clampSenderDirection(Direction facing, Vec3 senderDirection) {
        Vec3 axis = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        if (senderDirection.lengthSqr() < 1.0e-12) {
            return axis;
        }
        Vec3 direction = senderDirection.normalize();
        double dot = direction.dot(axis);
        if (dot >= COS_MAX_TILT) {
            return direction;
        }
        Vec3 perpendicular = direction.subtract(axis.scale(dot));
        if (perpendicular.lengthSqr() < 1.0e-12) {
            Vec3 reference = Math.abs(axis.y) < 0.95 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            perpendicular = reference.subtract(axis.scale(reference.dot(axis)));
        }
        perpendicular = perpendicular.normalize();
        return axis.scale(COS_MAX_TILT).add(perpendicular.scale(SIN_MAX_TILT)).normalize();
    }

    /**
     * Head orientation pointing local +y at the sender, clamped to the cone around FACING.
     */
    public static Quaternionf headOrientation(Direction facing, Vec3 senderDirection) {
        return MercuryFluxAim.headOrientation(facing, clampSenderDirection(facing, senderDirection));
    }

    public static Quaternionf headOrientation(Direction facing, BlockPos blockPos, @Nullable BlockPos senderPos) {
        if (senderPos == null) {
            return new Quaternionf();
        }
        Vec3 senderDirection = Vec3.atCenterOf(senderPos).subtract(Vec3.atCenterOf(blockPos));
        if (senderDirection.lengthSqr() < 1.0e-10) {
            return new Quaternionf();
        }
        return headOrientation(facing, senderDirection);
    }

    /**
     * @return the angle in radians between the head's local +y and the rest axis (model +y, which maps to FACING),
     * at most 60 degrees.
     */
    public static double tiltRadians(Quaternionf headOrientation) {
        Vector3f forward = headOrientation.transform(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        double dot = Math.max(-1.0, Math.min(1.0, forward.y));
        return Math.acos(dot);
    }
}
