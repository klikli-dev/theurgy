// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.joml.Quaternionf;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Client-side time-based head aim of a receiver, reusing the relay's quaternion interpolation and MercuryFluxAim
 * minimum-arc orientation, with the receiver's 60 degree tilt clamp. The first update after loading snaps to the pose.
 */
public final class MercuryFluxReceiverClientAim {

    private static final float HEAD_TURN_SPEED = 8.0F;
    private static final double MAX_STEP_SECONDS = 0.5;

    private static final Map<MercuryFluxReceiverBlockEntity, State> STATES = new WeakHashMap<>();

    private MercuryFluxReceiverClientAim() {
    }

    public static final class State {
        private final Quaternionf head = new Quaternionf();
        private boolean initialized;
        private double lastTimeSeconds;

        public Quaternionf headOrientation() {
            return new Quaternionf(this.head);
        }
    }

    public static void clear() {
        STATES.clear();
    }

    public static void forget(MercuryFluxReceiverBlockEntity receiver) {
        STATES.remove(receiver);
    }

    public static State update(MercuryFluxReceiverBlockEntity receiver, double timeSeconds) {
        State state = STATES.computeIfAbsent(receiver, ignored -> new State());
        Direction facing = MercuryFluxTransporterGeometry.facingOf(receiver.getBlockState());
        BlockPos pos = receiver.getBlockPos();
        BlockPos senderPos = receiver.getClientReceiverTargetPos();
        Quaternionf desired = MercuryFluxReceiverAim.headOrientation(facing, pos, senderPos);
        if (!state.initialized) {
            state.head.set(desired);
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
        float alpha = 1.0F - (float) Math.exp(-delta * HEAD_TURN_SPEED);
        MercuryFluxAim.slerp(state.head, desired, alpha);
        state.lastTimeSeconds = timeSeconds;
        return state;
    }

    public static Quaternionf headOrientation(MercuryFluxReceiverBlockEntity receiver, double timeSeconds) {
        return update(receiver, timeSeconds).headOrientation();
    }
}
