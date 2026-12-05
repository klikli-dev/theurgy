// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pump;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConsumer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.NotNull;

/**
 * Pump: pumps water from the source block below it into the tanks of its network.
 * <p>
 * The source is not consumed. The pump demands {@link #DEMAND} motion while it can pump: a water source below it and room
 * in a water or empty tank. The motion pool calls {@link #tickPump(MotionContext, double)} each tick, which moves
 * {@link #PUMP_PER_TICK} mB times the motion ratio.
 */
public class PumpBlockEntity extends ApparatusPartBlockEntity implements MotionConsumer, GeoBlockEntity {

    /**
     * Water (mB) pumped per tick at full motion ratio.
     */
    public static final int PUMP_PER_TICK = 50;

    /**
     * Motion units the pump needs while it can pump.
     */
    public static final double DEMAND = 2;

    /**
     * Diagnostic state of the pump.
     */
    public enum Status {
        NO_SOURCE,
        FULL,
        RUNNING,
        IDLE
    }

    private double motionRatio = 0;
    /**
     * Water that is owed but not yet moved, as fractions of a mB. Not persisted.
     */
    private double carry = 0;
    private boolean pumpedLastTick = false;

    /**
     * Load in percent, synced to clients for the beam animation.
     */
    private int load = 0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.LoadDriver<PumpBlockEntity> animDriver =
            new ApparatusAnimationHelper.LoadDriver<>("pump", true);

    public PumpBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.PUMP.get(), pos, state);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<PumpBlockEntity>("controller", 0,
                event -> this.animDriver.handle(event, this.load)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.PUMP;
    }

    /**
     * @return true if the block below is a water source. Sources are never consumed.
     */
    public boolean hasWaterSourceBelow() {
        if (this.level == null || !this.level.hasChunkAt(this.getBlockPos().below())) {
            return false;
        }
        FluidState fluid = this.level.getFluidState(this.getBlockPos().below());
        return fluid.is(Tags.Fluids.WATER) && fluid.isSource();
    }

    public Status getStatus(MotionContext context) {
        if (!this.hasWaterSourceBelow()) {
            return Status.NO_SOURCE;
        }
        if (!context.hasWaterRoom()) {
            return Status.FULL;
        }
        return this.pumpedLastTick ? Status.RUNNING : Status.IDLE;
    }

    @Override
    public double getMotionDemand(MotionContext context) {
        return this.hasWaterSourceBelow() && context.hasWaterRoom() ? DEMAND : 0;
    }

    @Override
    public void setMotionRatio(double ratio) {
        this.motionRatio = ratio;
    }

    public double getMotionRatio() {
        return this.motionRatio;
    }

    /**
     * Pumps water into the network tanks, scaled by the motion ratio. Called by the motion pool every tick.
     *
     * @param context the fluid storage of the network
     * @param ratio   the motion ratio of this tick
     */
    public void tickPump(MotionContext context, double ratio) {
        this.motionRatio = ratio;
        if (!this.hasWaterSourceBelow()) {
            this.pumpedLastTick = false;
            this.setLoad(0);
            return;
        }

        double need = PUMP_PER_TICK * ratio + this.carry;
        int whole = (int) Math.floor(need);
        int moved = whole > 0 ? context.fillWater(whole) : 0;
        this.carry = moved < whole ? 0 : need - whole;
        this.pumpedLastTick = moved > 0;
        this.setLoad(this.pumpedLastTick ? ratio : 0);
    }

    public int getLoad() {
        return this.load;
    }

    private void setLoad(double ratio) {
        int step = MotionConstants.LOAD_SYNC_STEP_PERCENT;
        int percent = (int) Math.round(ratio * 100 / step) * step;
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
