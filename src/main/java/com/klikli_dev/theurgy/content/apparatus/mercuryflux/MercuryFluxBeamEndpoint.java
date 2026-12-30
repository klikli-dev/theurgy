// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Common view of a block entity that can be the target or source of a mercury flux beam. Used by aiming, beam visuals
 * and incoming-transfer notifications so receivers share the transmitter and relay aiming and beam endpoint code.
 */
public interface MercuryFluxBeamEndpoint {

    BlockPos getBlockPos();

    BlockState getBlockState();

    /**
     * @return the block this endpoint sends its beam to, or null if it does not send beams (receivers).
     */
    @Nullable BlockPos getBeamTargetPos();

    /**
     * @return the sender block the client should point at, or null when there is no active sender.
     */
    @Nullable BlockPos getClientReceiverTargetPos();

    double getHeadTipDistancePx();

    double getReceiverTipDistancePx();

    /**
     * @return the world point where an incoming beam should end, or null to use the block centre.
     */
    @Nullable Vec3 getClientBeamTargetPoint(double timeSeconds);

    default void onFluxReceivedFrom(BlockPos senderPos, long gameTime) {
    }

    default void onEnergyReceivedFrom(BlockPos senderPos, long gameTime) {
    }
}
