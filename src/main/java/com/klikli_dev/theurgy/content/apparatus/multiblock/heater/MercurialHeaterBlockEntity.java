// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.heater;

import com.klikli_dev.theurgy.content.capability.SimpleMercuryFluxHandler;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;

/**
 * Mercury-flux-powered heater of an apparatus: consumes {@link #FLUX_PER_TICK} mercury flux per heated tick.
 */
public class MercurialHeaterBlockEntity extends AbstractHeaterBlockEntity {

    public static final int FLUX_CAPACITY = 1000;
    public static final int FLUX_PER_TICK = 1;

    public final SimpleMercuryFluxHandler mercuryFlux;
    private double fluxCarry = 0;

    public MercurialHeaterBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.MERCURIAL_HEATER.get(), pos, state, "mercurial_heater");
        this.mercuryFlux = new SimpleMercuryFluxHandler(FLUX_CAPACITY, FLUX_CAPACITY, FLUX_CAPACITY);
    }

    @Override
    public boolean hasHeatSource() {
        return this.mercuryFlux.getAmountAsLong() >= FLUX_PER_TICK;
    }

    @Override
    public String noHeatDiagnosticKey() {
        return "theurgy.apparatus.kiln.blocked.no_flux";
    }

    @Override
    public boolean tryProvideHeat(double rate) {
        if (this.level == null || this.level.isClientSide()) {
            return false;
        }
        double need = this.fluxCarry + FLUX_PER_TICK * rate;
        int amount = (int) Math.floor(need);
        if (amount <= 0) {
            this.fluxCarry = need;
            this.markHeatedThisTick();
            return true;
        }
        try (var tx = Transaction.openRoot()) {
            if (this.mercuryFlux.extract(amount, tx) == amount) {
                tx.commit();
                this.fluxCarry = need - amount;
                this.markHeatedThisTick();
                return true;
            }
        }
        return false;
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putDouble("fluxCarry", this.fluxCarry);

        ValueOutput fluxOutput = output.child("mercuryFlux");
        this.mercuryFlux.serialize(fluxOutput);
        if (fluxOutput.isEmpty()) {
            output.discard("mercuryFlux");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.fluxCarry = input.getDoubleOr("fluxCarry", 0);
        input.child("mercuryFlux").ifPresentOrElse(this.mercuryFlux::deserialize,
                () -> this.mercuryFlux.set(0));
    }
}
