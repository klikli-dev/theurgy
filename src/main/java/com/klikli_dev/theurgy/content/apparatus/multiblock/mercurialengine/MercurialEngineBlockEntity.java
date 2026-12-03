// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionEngine;
import com.klikli_dev.theurgy.content.capability.SimpleMercuryFluxHandler;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;

/**
 * Mercurial engine: turns mercury flux into motion. Holds its own flux buffer, which other flux logistics can fill
 * through the mercury flux capability.
 * <p>
 * Consumes {@link MotionConstants#FLUX_PER_MOTION_UNIT} flux per motion unit it provides.
 */
public class MercurialEngineBlockEntity extends ApparatusPartBlockEntity implements MotionEngine {

    public final SimpleMercuryFluxHandler mercuryFlux;

    /**
     * Load in percent of the capacity, synced to clients.
     */
    private int load = 0;

    /**
     * Flux that is owed but not yet drawn, as fractions. Not persisted.
     */
    private double fluxCarry = 0;

    /**
     * Client side only: accumulated rotation of the outer ring in degrees. The inner ring turns against it.
     */
    private float ringDegrees = 0;

    public MercurialEngineBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.MERCURIAL_ENGINE.get(), pos, state);
        this.mercuryFlux = new SimpleMercuryFluxHandler(MotionConstants.MERCURIAL_ENGINE_FLUX_CAPACITY,
                MotionConstants.MERCURIAL_ENGINE_FLUX_CAPACITY, MotionConstants.MERCURIAL_ENGINE_FLUX_CAPACITY);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.MERCURIAL_ENGINE;
    }

    public int getLoad() {
        return this.load;
    }

    /**
     * @return the outer ring rotation in degrees, interpolated for the given partial tick
     */
    public float getRingDegrees(float partialTick) {
        return this.ringDegrees + partialTick * this.load / 100F * MotionConstants.ENGINE_ANIMATION_DEGREES_PER_TICK;
    }

    /**
     * Client side: advances the rings by one tick at the current load.
     */
    public void tickClient() {
        this.ringDegrees = (this.ringDegrees + this.load / 100F * MotionConstants.ENGINE_ANIMATION_DEGREES_PER_TICK) % 360F;
    }

    @Override
    public double getAvailableMotion(MotionContext context) {
        return Math.min(MotionConstants.MERCURIAL_ENGINE_CAPACITY, this.mercuryFlux.getAmountAsInt() / MotionConstants.FLUX_PER_MOTION_UNIT);
    }

    @Override
    public void provideMotion(MotionContext context, double units) {
        double need = units * MotionConstants.FLUX_PER_MOTION_UNIT + this.fluxCarry;
        int amount = (int) Math.floor(need);
        int drawn = 0;
        if (amount > 0) {
            try (var tx = Transaction.openRoot()) {
                drawn = this.mercuryFlux.extract(amount, tx);
                tx.commit();
            }
        }
        this.fluxCarry = drawn < amount ? 0 : need - amount;

        this.setApparatusActive(units > 0);
        this.setLoad(units / MotionConstants.MERCURIAL_ENGINE_CAPACITY);
    }

    private void setLoad(double fraction) {
        int step = MotionConstants.LOAD_SYNC_STEP_PERCENT;
        int percent = (int) Math.round(fraction * 100 / step) * step;
        percent = Math.max(0, Math.min(100, percent));
        if (percent != this.load) {
            this.load = percent;
            this.setChanged();
            if (this.level != null) {
                this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("load", this.load);

        ValueOutput fluxOutput = output.child("mercuryFlux");
        this.mercuryFlux.serialize(fluxOutput);
        if (fluxOutput.isEmpty()) {
            output.discard("mercuryFlux");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.load = input.getIntOr("load", 0);
        input.child("mercuryFlux").ifPresent(this.mercuryFlux::deserialize);
    }
}
