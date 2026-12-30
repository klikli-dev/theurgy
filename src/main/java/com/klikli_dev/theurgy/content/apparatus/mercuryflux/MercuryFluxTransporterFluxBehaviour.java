// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxBeamLineOfSight;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Server-side flux transfer of a mercury flux transporter. It validates its target (range, loaded chunk, line of
 * sight, relay loop and capability), moves up to {@link MercuryFluxTransporterBlockEntity#FLUX_PER_TRANSFER} flux in
 * small intervals and updates the synced beaming state only when it changes.
 */
public class MercuryFluxTransporterFluxBehaviour {
    private final MercuryFluxTransporterBlockEntity blockEntity;

    public MercuryFluxTransporterFluxBehaviour(MercuryFluxTransporterBlockEntity blockEntity) {
        this.blockEntity = blockEntity;
    }

    public void tickServer() {
        var level = this.blockEntity.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        long gameTime = level.getGameTime();

        if (!this.blockEntity.isEnabledByRedstone()) {
            this.blockEntity.setStatus(MercuryFluxTransporterStatus.DISABLED);
            this.blockEntity.clearTransfer();
            this.blockEntity.updateBeaming(gameTime, false);
            return;
        }

        if (gameTime % MercuryFluxTransporterBlockEntity.TRANSFER_INTERVAL == 0) {
            TransferResult result = this.tryTransfer(level, gameTime);
            this.blockEntity.setStatus(result.status);
            this.blockEntity.recordTransfer(gameTime, result.moved);
        }

        boolean shouldBeam = this.blockEntity.hasRecentTransfer(gameTime);
        this.blockEntity.updateBeaming(gameTime, shouldBeam);
    }

    private TransferResult tryTransfer(Level level, long gameTime) {
        if (this.blockEntity.getSelectedPoints().isEmpty()) {
            return TransferResult.idle(MercuryFluxTransporterStatus.NO_TARGET);
        }
        BlockPos targetPos = this.blockEntity.getSelectedPoints().getFirst().getBlockPos();
        BlockPos sourcePos = this.blockEntity.getBlockPos();

        if (!MercuryFluxTransporterRange.isInRange(sourcePos, targetPos)) {
            return TransferResult.idle(MercuryFluxTransporterStatus.OUT_OF_RANGE);
        }
        if (MercuryFluxTransporterLinkCheck.wouldCreateLoop(level, sourcePos, targetPos)) {
            return TransferResult.idle(MercuryFluxTransporterStatus.LOOP);
        }
        if (!level.hasChunkAt(targetPos)) {
            return TransferResult.idle(MercuryFluxTransporterStatus.TARGET_INVALID);
        }
        BlockState targetState = level.getBlockState(targetPos);
        if (targetState.isAir()) {
            return TransferResult.idle(MercuryFluxTransporterStatus.TARGET_INVALID);
        }
        if (!MercuryFluxBeamTargets.isValidTarget(targetState)) {
            return TransferResult.idle(MercuryFluxBeamTargets.needsReceiver(level, targetPos, targetState)
                    ? MercuryFluxTransporterStatus.NEEDS_RECEIVER
                    : MercuryFluxTransporterStatus.TARGET_INVALID);
        }

        Vec3 start = this.blockEntity.getLineOfSightStartWorld();
        Vec3 end = Vec3.atCenterOf(targetPos);
        if (!MercuryFluxBeamLineOfSight.isClear(level, sourcePos, targetPos, start, end)) {
            return TransferResult.idle(MercuryFluxTransporterStatus.BLOCKED);
        }

        var target = level.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, targetPos, targetState, null, null);
        if (target == null) {
            return TransferResult.idle(MercuryFluxTransporterStatus.TARGET_INVALID);
        }
        if (this.blockEntity.mercuryFluxHandler.getAmountAsInt() <= 0) {
            return TransferResult.idle(MercuryFluxTransporterStatus.NO_FLUX);
        }

        try (Transaction tx = Transaction.openRoot()) {
            int extracted = this.blockEntity.mercuryFluxHandler.extract(MercuryFluxTransporterBlockEntity.FLUX_PER_TRANSFER, tx);
            if (extracted <= 0) {
                return TransferResult.idle(MercuryFluxTransporterStatus.NO_FLUX);
            }
            int inserted = target.insert(extracted, tx);
            if (inserted <= 0) {
                return TransferResult.idle(MercuryFluxTransporterStatus.TARGET_FULL);
            }
            int remainder = extracted - inserted;
            if (remainder > 0 && this.blockEntity.mercuryFluxHandler.insert(remainder, tx) != remainder) {
                return TransferResult.idle(MercuryFluxTransporterStatus.TARGET_FULL);
            }
            tx.commit();
            if (inserted > 0 && level.getBlockEntity(targetPos) instanceof MercuryFluxBeamEndpoint endpoint) {
                endpoint.onFluxReceivedFrom(sourcePos, gameTime);
            }
            return new TransferResult(MercuryFluxTransporterStatus.ACTIVE, inserted);
        }
    }

    private record TransferResult(MercuryFluxTransporterStatus status, int moved) {
        private static TransferResult idle(MercuryFluxTransporterStatus status) {
            return new TransferResult(status, 0);
        }
    }
}
