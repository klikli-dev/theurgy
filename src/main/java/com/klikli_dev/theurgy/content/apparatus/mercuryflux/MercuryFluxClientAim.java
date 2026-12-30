// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Client-side time-based aim animation shared by mercury flux transmitters and relays. Orientations are interpolated as
 * quaternions so the receiver's roll can pass through the axis flip without twisting, the step is based on elapsed time
 * so it is independent of the frame rate, and the first update after loading snaps to the desired pose.
 */
public final class MercuryFluxClientAim {

    private static final float HEAD_TURN_SPEED = 9.0F;
    private static final float RECEIVER_TURN_SPEED = 8.0F;
    private static final double MAX_STEP_SECONDS = 0.5;

    private static final Map<MercuryFluxBeamEndpoint, State> STATES = new WeakHashMap<>();

    private MercuryFluxClientAim() {
    }

    public static final class State {
        private final Quaternionf head = new Quaternionf();
        private final Quaternionf receiver = new Quaternionf();
        private boolean receiverVisible;
        private boolean initialized;
        private double lastTimeSeconds;

        public Quaternionf headOrientation() {
            return new Quaternionf(this.head);
        }

        public Quaternionf receiverOrientation() {
            return new Quaternionf(this.receiver);
        }

        public boolean receiverVisible() {
            return this.receiverVisible;
        }
    }

    public static void clear() {
        STATES.clear();
    }

    public static void forget(MercuryFluxBeamEndpoint transporter) {
        STATES.remove(transporter);
    }

    public static State update(MercuryFluxBeamEndpoint transporter, double timeSeconds) {
        State state = STATES.computeIfAbsent(transporter, ignored -> new State());
        Direction facing = MercuryFluxTransporterGeometry.facingOf(transporter.getBlockState());
        BlockPos pos = transporter.getBlockPos();
        Vec3 pivot = Vec3.atCenterOf(pos);

        BlockPos targetPos = transporter.getBeamTargetPos();
        Vec3 targetDirection = targetPos == null ? null : Vec3.atCenterOf(targetPos).subtract(pivot);
        Quaternionf desiredHead;
        if (targetDirection != null && targetDirection.lengthSqr() > 1.0e-10) {
            desiredHead = MercuryFluxAim.headOrientation(facing, targetDirection);
        } else {
            desiredHead = new Quaternionf();
        }

        BlockPos senderPos = transporter.getClientReceiverTargetPos();
        boolean receiverVisible = senderPos != null;
        Quaternionf desiredReceiver = new Quaternionf();
        if (receiverVisible) {
            Vec3 senderDirection = Vec3.atCenterOf(senderPos).subtract(pivot);
            desiredReceiver = MercuryFluxAim.receiverOrientation(facing, senderDirection, targetDirection);
        }

        if (!state.initialized) {
            state.head.set(desiredHead);
            state.receiver.set(desiredReceiver);
            state.receiverVisible = receiverVisible;
            state.lastTimeSeconds = timeSeconds;
            state.initialized = true;
            return state;
        }

        double delta = timeSeconds - state.lastTimeSeconds;
        if (!Double.isFinite(delta) || delta < 0.0) {
            delta = 0.0;
        }
        if (delta > MAX_STEP_SECONDS) {
            delta = MAX_STEP_SECONDS;
        }
        float headAlpha = 1.0F - (float) Math.exp(-delta * HEAD_TURN_SPEED);
        MercuryFluxAim.slerp(state.head, desiredHead, headAlpha);

        if (receiverVisible) {
            float receiverAlpha = 1.0F - (float) Math.exp(-delta * RECEIVER_TURN_SPEED);
            MercuryFluxAim.slerp(state.receiver, desiredReceiver, receiverAlpha);
        } else {
            //Hidden: rest the receiver pointing straight up so it swings out again when a sender appears.
            state.receiver.identity();
        }
        state.receiverVisible = receiverVisible;
        state.lastTimeSeconds = timeSeconds;
        return state;
    }

    public static Quaternionf headOrientation(MercuryFluxBeamEndpoint transporter, double timeSeconds) {
        return update(transporter, timeSeconds).headOrientation();
    }

    public static Quaternionf receiverOrientation(MercuryFluxBeamEndpoint transporter, double timeSeconds) {
        return update(transporter, timeSeconds).receiverOrientation();
    }

    public static boolean receiverVisible(MercuryFluxBeamEndpoint transporter, double timeSeconds) {
        return update(transporter, timeSeconds).receiverVisible();
    }

    public static Vec3 beamOriginWorld(MercuryFluxBeamEndpoint transporter, double timeSeconds) {
        State state = update(transporter, timeSeconds);
        Direction facing = MercuryFluxTransporterGeometry.facingOf(transporter.getBlockState());
        return Vec3.atLowerCornerOf(transporter.getBlockPos())
                .add(MercuryFluxAim.tipLocal(facing, state.head, transporter.getHeadTipDistancePx()));
    }

    public static Vec3 receiverLensWorld(MercuryFluxBeamEndpoint transporter, double timeSeconds) {
        State state = update(transporter, timeSeconds);
        Direction facing = MercuryFluxTransporterGeometry.facingOf(transporter.getBlockState());
        return Vec3.atLowerCornerOf(transporter.getBlockPos())
                .add(MercuryFluxAim.tipLocal(facing, state.receiver, transporter.getReceiverTipDistancePx()));
    }
}
