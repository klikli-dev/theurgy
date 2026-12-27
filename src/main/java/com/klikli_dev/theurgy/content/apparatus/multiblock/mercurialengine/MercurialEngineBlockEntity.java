// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusMachineType;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionEngine;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionFuel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.powerplant.PowerPlant;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Mercurial engine: sits directly on a {@link MercurialEnginePedestalBlockEntity} and turns its mercury flux into motion.
 * <p>
 * Like the steam engine it is switched on by default and a redstone signal switches it off. A switched-on engine burns flux
 * every tick, {@link MotionFuel#use} gives the burn at its load: 0.2 per tick idle and
 * {@link MotionConstants#MERCURIAL_ENGINE_FLUX_PER_TICK} at full load. Its pedestal shows the same active state.
 */
public class MercurialEngineBlockEntity extends ApparatusControllerBlockEntity implements MotionEngine, GeoBlockEntity {

    /**
     * Load in percent of the capacity, synced to clients for HUD and texts.
     */
    private int load = 0;

    /**
     * Animation speed in percent, synced to clients independently of {@link #load} so an idling engine keeps spinning at 100.
     */
    private int speed = 0;

    /**
     * True while a redstone signal switches the engine off. Saved and synced.
     */
    private boolean switchedOff = false;

    /**
     * Flux that is owed but not yet burned, as fractions. Not persisted.
     */
    private double fluxCarry = 0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.LoadDriver<MercurialEngineBlockEntity> animDriver =
            new ApparatusAnimationHelper.LoadDriver<>("mercurial_engine", true);

    public MercurialEngineBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.MERCURIAL_ENGINE.get(), pos, state);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<MercurialEngineBlockEntity>("controller", 12,
                event -> this.animDriver.handle(event, this.speed)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.MERCURIAL_ENGINE;
    }

    @Override
    public ApparatusMachineType getMachineType() {
        return PowerPlant.MACHINE_TYPE;
    }

    /**
     * A mercurial engine is valid as a power plant with its pedestal below it, which the machine type checks.
     */
    @Override
    public ApparatusStatus evaluate(ApparatusNetwork network) {
        ApparatusStatus base = super.evaluate(network);
        List<Component> problems = new ArrayList<>(base.problems());
        problems.addAll(PowerPlant.kindProblems(network, ApparatusRole.MERCURIAL_ENGINE));
        return new ApparatusStatus(problems.isEmpty(), problems);
    }

    /**
     * @return the load in percent of the capacity, as last synced
     */
    public int getLoad() {
        return this.load;
    }

    /**
     * @return the animation speed in percent, as last synced (100 while idling, ratio while overloaded, 0 when stopped)
     */
    public int getSpeed() {
        return this.speed;
    }

    /**
     * @return the pedestal directly below the mercurial engine, or null if there is none (or it is not loaded)
     */
    public @Nullable MercurialEnginePedestalBlockEntity getPedestal() {
        if (this.level == null || !this.level.hasChunkAt(this.getBlockPos().below())) {
            return null;
        }
        return this.level.getBlockEntity(this.getBlockPos().below()) instanceof MercurialEnginePedestalBlockEntity pedestal ? pedestal : null;
    }

    @Override
    public boolean isSwitchedOff() {
        return this.switchedOff;
    }

    /**
     * Sets the redstone switch. Called by the block when its neighbours change, and every tick as a safety net. Only a change
     * is saved and synced.
     *
     * @param signal true if the engine receives a redstone signal, which switches it off
     */
    public void updateRedstone(boolean signal) {
        if (this.switchedOff == signal) {
            return;
        }
        this.switchedOff = signal;
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void serverTick() {
        super.serverTick();
        if (this.level != null) {
            this.updateRedstone(this.level.hasNeighborSignal(this.getBlockPos()));
            MotionGroups.engineTicked(this.level, this.getBlockPos());
        }
    }

    @Override
    public double getMotionCapacity() {
        return MotionConstants.MERCURIAL_ENGINE_CAPACITY;
    }

    @Override
    public double getFullFuelRate() {
        return MotionConstants.MERCURIAL_ENGINE_FLUX_PER_TICK;
    }

    /**
     * Each mercurial engine draws from the flux of its own pedestal.
     */
    @Override
    public @Nullable Object getFuelPool(MotionContext context) {
        MercurialEnginePedestalBlockEntity pedestal = this.getPedestal();
        return pedestal == null ? null : pedestal.getBlockPos();
    }

    @Override
    public double getAvailableFuel(MotionContext context) {
        MercurialEnginePedestalBlockEntity pedestal = this.getPedestal();
        return pedestal == null ? 0 : pedestal.mercuryFlux.getAmountAsInt();
    }

    @Override
    public void provideMotion(MotionContext context, double units) {
        MercurialEnginePedestalBlockEntity pedestal = this.getPedestal();
        if (pedestal == null) {
            this.stopMotion();
            return;
        }
        double load = MotionFuel.load(units, this.getMotionCapacity());
        double need = MotionFuel.use(this.getFullFuelRate(), load) + this.fluxCarry;
        int amount = (int) Math.floor(need);
        int drawn = 0;
        if (amount > 0) {
            try (var tx = Transaction.openRoot()) {
                drawn = pedestal.mercuryFlux.extract(amount, tx);
                tx.commit();
            }
            if (drawn > 0) {
                pedestal.setChanged();
            }
        }
        this.fluxCarry = drawn < amount ? 0 : need - amount;

        this.setApparatusActive(true);
        pedestal.setApparatusActive(true);
        this.setLoad(load);
    }

    @Override
    public void stopMotion() {
        this.fluxCarry = 0;
        MercurialEnginePedestalBlockEntity pedestal = this.getPedestal();
        if (pedestal != null) {
            pedestal.setApparatusActive(false);
        }
        this.setApparatusActive(false);
        this.setLoad(0);
        this.setSpeed(0);
    }

    @Override
    public void setSpeed(double fraction) {
        int step = MotionConstants.LOAD_SYNC_STEP_PERCENT;
        int percent = (int) Math.round(fraction * 100 / step) * step;
        if (fraction > 0 && percent == 0) {
            percent = step;
        }
        percent = Math.max(0, Math.min(100, percent));
        if (percent != this.speed) {
            this.speed = percent;
            this.setChanged();
            if (this.level != null) {
                this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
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
        output.putInt("speed", this.speed);
        output.putBoolean("switchedOff", this.switchedOff);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.load = input.getIntOr("load", 0);
        this.speed = input.getIntOr("speed", 0);
        this.switchedOff = input.getBooleanOr("switchedOff", false);
    }
}
