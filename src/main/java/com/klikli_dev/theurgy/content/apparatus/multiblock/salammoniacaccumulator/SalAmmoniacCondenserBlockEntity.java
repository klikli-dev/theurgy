// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;

/**
 * Block entity for {@link SalAmmoniacCondenserBlock}, driving the condensing bell & pressure float
 * animation and holding the client-synced condensation visual state pushed by the master
 * accumulator (see {@link SalAmmoniacAccumulatorBlockEntity#syncCondensers}). The state is saved
 * with the block entity, so it survives chunk reloads and is sent on join; the client interpolates
 * progress between coarse syncs instead of receiving a packet every tick.
 */
public class SalAmmoniacCondenserBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    /** How long the tray pool fades out after a finished job has drained into the accumulator below. */
    public static final int DRAIN_TICKS = 20;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<SalAmmoniacCondenserBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("sal_ammoniac_condenser", true);

    // Synced condensation state (server-written, client-rendered).
    private FluidStack evaporant = FluidStack.EMPTY;
    private FluidStack result = FluidStack.EMPTY;
    private double progress = 0.0;
    private int separationTicks = 1;
    private int cycleCount = 1;
    private double progressPerTick = 0.0;
    private boolean separating = false;
    private boolean hasPool = false;
    // The draining pool of a finished job, kept separate from the current job so a job starting
    // during the drain starts its gas at once while the old pool fades out.
    private FluidStack drainResult = FluidStack.EMPTY;
    private boolean draining = false;
    private long drainStartTick = -1L;

    // Client-only interpolation state (never saved).
    private long receiptTick = -1L;
    private double floorProgress = 0.0;
    private double gasDriftTicks = 0.0;
    private float visualCoreLiftPx = 0.0F;
    private float visualFrostStrength = 0.0F;
    private double lastCoreVisualTime = -1.0;

    public SalAmmoniacCondenserBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.SAL_AMMONIAC_CONDENSER.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.SAL_AMMONIAC_CONDENSER;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<SalAmmoniacCondenserBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(SalAmmoniacCondenserBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public FluidStack getEvaporant() {
        return this.evaporant;
    }

    public FluidStack getResult() {
        return this.result;
    }

    public FluidStack getDrainResult() {
        return this.drainResult;
    }

    public int getSeparationTicks() {
        return this.separationTicks;
    }

    public int getCycleCount() {
        return this.cycleCount;
    }

    public boolean isSeparating() {
        return this.separating;
    }

    public boolean hasPool() {
        return this.hasPool;
    }

    public boolean isDraining() {
        return this.draining;
    }

    public long getDrainStartTickForTicker() {
        return this.drainStartTick;
    }

    /** Server-side ticker: a drain that has faded out is cleared, leaving any current job alone. */
    public void clearSeparationAfterDrain() {
        if (!this.draining) {
            return;
        }
        this.draining = false;
        this.drainStartTick = -1L;
        this.drainResult = FluidStack.EMPTY;
        this.setChanged();
        this.sendUpdate();
    }

    public double getProgressPerTick() {
        return this.progressPerTick;
    }

    public double getGasDriftTicks() {
        return this.gasDriftTicks;
    }

    /**
     * Server-side: pushes a separation snapshot, sending it to clients when it changed.
     * Draining state is tracked separately so a new job starting during a drain shows immediately.
     */
    public void applySeparationSnapshot(FluidStack evaporant, FluidStack result, double progress, int separationTicks,
                                        int cycleCount, double progressPerTick, boolean separating, boolean hasPool) {
        int safeTicks = Math.max(1, separationTicks);
        int safeCycles = Math.max(1, cycleCount);
        if (this.evaporant.equals(evaporant) && this.result.equals(result) && this.progress == progress
                && this.separationTicks == safeTicks && this.cycleCount == safeCycles
                && this.progressPerTick == progressPerTick && this.separating == separating && this.hasPool == hasPool) {
            return;
        }
        this.evaporant = evaporant.copy();
        this.result = result.copy();
        this.progress = progress;
        this.separationTicks = safeTicks;
        this.cycleCount = safeCycles;
        this.progressPerTick = progressPerTick;
        this.separating = separating;
        this.hasPool = hasPool;
        this.setChanged();
        this.sendUpdate();
    }

    /**
     * Server-side: the job finished and its result drained into the accumulator below.
     * Stores the fading pool separately from the current job state.
     */
    public void setDraining(FluidStack result, int separationTicks, int cycleCount, long drainStartTick) {
        this.drainResult = result.copy();
        this.draining = !this.drainResult.isEmpty();
        this.drainStartTick = this.draining ? drainStartTick : -1L;
        this.evaporant = FluidStack.EMPTY;
        this.result = FluidStack.EMPTY;
        this.progress = 0.0;
        this.separationTicks = 1;
        this.cycleCount = 1;
        this.progressPerTick = 0.0;
        this.separating = false;
        this.hasPool = false;
        this.setChanged();
        this.sendUpdate();
    }

    /** Server-side: clears any current job state, leaving an active drain intact. */
    public void clearSeparation() {
        if (this.evaporant.isEmpty() && this.result.isEmpty() && !this.separating && !this.hasPool
                && this.progress == 0.0 && this.progressPerTick == 0.0) {
            return;
        }
        this.evaporant = FluidStack.EMPTY;
        this.result = FluidStack.EMPTY;
        this.progress = 0.0;
        this.separationTicks = 1;
        this.cycleCount = 1;
        this.progressPerTick = 0.0;
        this.separating = false;
        this.hasPool = false;
        this.setChanged();
        this.sendUpdate();
    }

    /** Server-side: clears both current job state and any active drain (e.g. accumulator below removed). */
    public void clearAll() {
        if (this.evaporant.isEmpty() && this.result.isEmpty() && this.drainResult.isEmpty()
                && !this.separating && !this.hasPool && !this.draining
                && this.progress == 0.0 && this.progressPerTick == 0.0) {
            return;
        }
        this.evaporant = FluidStack.EMPTY;
        this.result = FluidStack.EMPTY;
        this.drainResult = FluidStack.EMPTY;
        this.progress = 0.0;
        this.separationTicks = 1;
        this.cycleCount = 1;
        this.progressPerTick = 0.0;
        this.separating = false;
        this.hasPool = false;
        this.draining = false;
        this.drainStartTick = -1L;
        this.setChanged();
        this.sendUpdate();
    }

    /** Server-side: stops client-side interpolation without clearing or resetting the visual state. */
    public void freeze() {
        if (this.progressPerTick == 0.0) {
            return;
        }
        this.progressPerTick = 0.0;
        this.setChanged();
        this.sendUpdate();
    }

    private void sendUpdate() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Progress for rendering: interpolated forward from the last sync with partial tick, bounded so
     * a missed sync cannot run far ahead, monotonic across small backward coarse corrections, and
     * frozen when paused.
     */
    public double interpolatedProgress(float partialTick) {
        if (this.level == null || this.receiptTick < 0) {
            return CondensationVisual.clampProgress(Math.max(this.progress, this.floorProgress), this.separationTicks);
        }
        double elapsedTicks = Math.max(0.0, (this.level.getGameTime() - this.receiptTick) + Math.max(0.0, partialTick));
        double raw = CondensationVisual.interpolatedProgress(this.progress, this.progressPerTick, elapsedTicks);
        return CondensationVisual.clampProgress(Math.max(raw, this.floorProgress), this.separationTicks);
    }

    /** Pool fade during draining, {@code 1} at the drain start down to {@code 0} after {@link #DRAIN_TICKS}. */
    public float drainAlpha(float partialTick) {
        if (!this.draining || this.level == null) {
            return 1.0F;
        }
        double elapsed = Math.max(0.0, (this.level.getGameTime() - this.drainStartTick) + Math.max(0.0, partialTick));
        return (float) Math.max(0.0, Math.min(1.0, 1.0 - elapsed / (double) DRAIN_TICKS));
    }

    /** Advances the real-time gas drift while the separation is actually running. */
    public void advanceGasDrift() {
        if (this.separating && this.progressPerTick > 0.0) {
            this.gasDriftTicks += 1.0;
        }
    }

    /**
     * Client-only: updates the rendered vapor-core lift and frost strength. During an active
     * separation they follow {@link CondensationVisual} directly from interpolated progress (so
     * pauses freeze them and speed changes never jump). Once the job ends or is cleared they ease
     * smoothly back to rest within about half a second.
     */
    public void updateCoreVisual(double nowTicks, boolean active, float targetLiftPx, float targetFrostStrength) {
        float deltaTicks = this.lastCoreVisualTime < 0.0 ? 0.0F : (float) Math.max(0.0, nowTicks - this.lastCoreVisualTime);
        this.lastCoreVisualTime = nowTicks;
        if (active) {
            this.visualCoreLiftPx = targetLiftPx;
            //a job that starts right after another one begins without frost, so the old frost melts instead of vanishing
            this.visualFrostStrength = Math.max(targetFrostStrength,
                    CondensationVisual.easeToward(this.visualFrostStrength, targetFrostStrength, deltaTicks));
        } else {
            this.visualCoreLiftPx = CondensationVisual.easeToward(this.visualCoreLiftPx, 0.0F, deltaTicks);
            this.visualFrostStrength = CondensationVisual.easeToward(this.visualFrostStrength, 0.0F, deltaTicks);
        }
    }

    public float getVisualCoreLiftPx() {
        return this.visualCoreLiftPx;
    }

    public float getVisualFrostStrength() {
        return this.visualFrostStrength;
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        if (!this.evaporant.isEmpty()) {
            output.store("evaporant", FluidStack.CODEC, this.evaporant);
        }
        if (!this.result.isEmpty()) {
            output.store("result", FluidStack.CODEC, this.result);
        }
        if (!this.drainResult.isEmpty()) {
            output.store("drainResult", FluidStack.CODEC, this.drainResult);
        }
        output.putDouble("progress", this.progress);
        output.putInt("separationTicks", this.separationTicks);
        output.putInt("cycleCount", this.cycleCount);
        output.putDouble("progressPerTick", this.progressPerTick);
        output.putBoolean("separating", this.separating);
        output.putBoolean("hasPool", this.hasPool);
        output.putBoolean("draining", this.draining);
        output.putLong("drainStartTick", this.drainStartTick);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        boolean isClient = this.level != null && this.level.isClientSide();
        FluidStack prevEvaporant = this.evaporant;
        FluidStack prevResult = this.result;
        int prevSeparationTicks = this.separationTicks;
        int prevCycleCount = this.cycleCount;
        boolean prevActive = this.separating || this.hasPool;
        long prevReceiptTick = this.receiptTick;
        double prevDisplayed = isClient ? this.interpolatedProgress(0.0F) : 0.0;

        this.evaporant = input.read("evaporant", FluidStack.CODEC).orElse(FluidStack.EMPTY);
        this.result = input.read("result", FluidStack.CODEC).orElse(FluidStack.EMPTY);
        this.drainResult = input.read("drainResult", FluidStack.CODEC).orElse(FluidStack.EMPTY);
        this.progress = input.getDoubleOr("progress", 0.0);
        this.separationTicks = Math.max(1, input.getIntOr("separationTicks", 1));
        int storedCycleCount = input.getIntOr("cycleCount", -1);
        this.cycleCount = storedCycleCount > 0 ? storedCycleCount
                : CondensationVisual.cycleCountForSeparationTicks(this.separationTicks);
        this.progressPerTick = input.getDoubleOr("progressPerTick", 0.0);
        this.separating = input.getBooleanOr("separating", false);
        this.hasPool = input.getBooleanOr("hasPool", false);
        this.draining = input.getBooleanOr("draining", false);
        this.drainStartTick = input.getLongOr("drainStartTick", -1L);
        // Old saves stored the draining fluid in "result" without a separate "drainResult".
        if (this.draining && this.drainResult.isEmpty() && !this.result.isEmpty()) {
            this.drainResult = this.result.copy();
            this.result = FluidStack.EMPTY;
            this.progress = 0.0;
            this.separating = false;
            this.hasPool = false;
        }
        if (isClient) {
            boolean sameJob = prevActive && (this.separating || this.hasPool)
                    && sameFluid(prevEvaporant, this.evaporant)
                    && sameFluid(prevResult, this.result)
                    && prevSeparationTicks == this.separationTicks
                    && prevCycleCount == this.cycleCount;
            if (sameJob && prevReceiptTick >= 0 && prevDisplayed > this.progress
                    && (prevDisplayed - this.progress) <= CondensationVisual.MAX_INTERPOLATION_TICKS) {
                this.floorProgress = prevDisplayed;
            } else {
                this.floorProgress = 0.0;
            }
            this.receiptTick = this.level.getGameTime();
        }
    }

    private static boolean sameFluid(FluidStack a, FluidStack b) {
        return a.isEmpty() ? b.isEmpty() : (!b.isEmpty() && a.is(b.getFluid()));
    }
}
