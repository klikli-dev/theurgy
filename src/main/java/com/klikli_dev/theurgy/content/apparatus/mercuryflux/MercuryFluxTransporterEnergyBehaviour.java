// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Separate NeoForge Energy / FE channel of a mercury flux transporter. It is independent from the mercury flux beam
 * and keeps working while the mercury flux buffer is empty.
 */
public class MercuryFluxTransporterEnergyBehaviour {
    public static final int ENERGY_PER_TRANSFER = 40;
    public static final int ENERGY_TRANSFER_INTERVAL = 20;
    private final MercuryFluxTransporterBlockEntity blockEntity;

    public MercuryFluxTransporterEnergyBehaviour(MercuryFluxTransporterBlockEntity blockEntity) {
        this.blockEntity = blockEntity;
    }

    public void tickServer() {
        var level = this.blockEntity.getLevel();
        if (level == null || level.isClientSide()) return;
        if (level.getGameTime() % ENERGY_TRANSFER_INTERVAL != 0) return;
        if (!this.blockEntity.isEnabledByRedstone()) return;
        if (this.blockEntity.getSelectedPoints().isEmpty()) return;
        var selectedPoint = this.blockEntity.getSelectedPoints().getFirst();
        var targetPos = selectedPoint.getBlockPos();
        if (!MercuryFluxTransporterRange.isInRange(this.blockEntity.getBlockPos(), targetPos)) return;
        if (MercuryFluxTransporterLinkCheck.wouldCreateLoop(level, this.blockEntity.getBlockPos(), targetPos)) return;
        if (!level.hasChunkAt(targetPos)) return;
        var targetState = level.getBlockState(targetPos);
        if (targetState.isAir() || !MercuryFluxBeamTargets.isValidTarget(targetState)) return;
        if (this.blockEntity.energyStorage.getAmountAsInt() <= 0) return;
        EnergyHandler target = level.getCapability(Capabilities.Energy.BLOCK, targetPos, targetState, null, null);
        if (target == null) return;
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = this.blockEntity.energyStorage.extract(ENERGY_PER_TRANSFER, tx);
            if (extracted <= 0) return;
            int inserted = target.insert(extracted, tx);
            if (inserted <= 0) return;
            int remainder = extracted - inserted;
            if (remainder > 0 && this.blockEntity.energyStorage.insert(remainder, tx) != remainder) return;
            tx.commit();
            if (inserted > 0 && level.getBlockEntity(targetPos) instanceof MercuryFluxBeamEndpoint endpoint) {
                endpoint.onEnergyReceivedFrom(this.blockEntity.getBlockPos(), level.getGameTime());
            }
        }
    }
}
