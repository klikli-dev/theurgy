// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionEngine;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Mercurial engine: sits directly on a {@link MercurialEnginePedestalBlockEntity} and turns its mercury flux into
 * motion.
 * <p>
 * Consumes {@link MotionConstants#FLUX_PER_MOTION_UNIT} flux per motion unit it provides.
 */
public class MercurialEngineBlockEntity extends ApparatusPartBlockEntity implements MotionEngine, GeoBlockEntity {

    /**
     * Load in percent of the capacity, synced to clients.
     */
    private int load = 0;

    /**
     * Flux that is owed but not yet drawn, as fractions. Not persisted.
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
                event -> this.animDriver.handle(event, this.load)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.MERCURIAL_ENGINE;
    }

    public int getLoad() {
        return this.load;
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
    public double getAvailableMotion(MotionContext context) {
        MercurialEnginePedestalBlockEntity pedestal = this.getPedestal();
        if (pedestal == null) {
            return 0;
        }
        return Math.min(MotionConstants.MERCURIAL_ENGINE_CAPACITY, pedestal.mercuryFlux.getAmountAsInt() / MotionConstants.FLUX_PER_MOTION_UNIT);
    }

    @Override
    public void provideMotion(MotionContext context, double units) {
        MercurialEnginePedestalBlockEntity pedestal = this.getPedestal();
        if (pedestal == null) {
            this.stop();
            return;
        }

        double need = units * MotionConstants.FLUX_PER_MOTION_UNIT + this.fluxCarry;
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

        this.setApparatusActive(units > 0);
        pedestal.setApparatusActive(units > 0);
        this.setLoad(units / MotionConstants.MERCURIAL_ENGINE_CAPACITY);
    }

    public void stop() {
        this.fluxCarry = 0;
        this.setApparatusActive(false);
        this.setLoad(0);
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
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.load = input.getIntOr("load", 0);
    }
}
