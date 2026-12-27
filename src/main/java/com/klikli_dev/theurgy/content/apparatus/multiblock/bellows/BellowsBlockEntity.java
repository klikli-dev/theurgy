// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.bellows;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.AbstractHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConsumer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionEngine;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Bellows: blows air into the heater in front of its nozzle, which raises the heat of the heater.
 * <p>
 * The bellows is a motion consumer. It demands {@link #DEMAND} motion units while the heater in front of it provides
 * heat, and its effective power is its motion ratio then. The heater sums the power of all bellows blowing into it, see
 * {@link HeaterBlockEntity#getBellowsPower()}.
 */
public class BellowsBlockEntity extends ApparatusPartBlockEntity implements MotionConsumer, GeoBlockEntity {

    /**
     * Motion units the bellows needs while it blows.
     */
    public static final double DEMAND = 2;

    /**
     * Diagnostic state of the bellows.
     */
    public enum Status {
        NO_HEATER,
        NO_MOTION,
        BLOWING,
        IDLE
    }

    /**
     * @return the status of the bellows. Without a connection to an engine (its belt does not reach one) it has no motion.
     */
    public Status getStatus() {
        if (this.getFrontHeater() == null) {
            return Status.NO_HEATER;
        }
        if (!MotionGroups.isConnected(this.level, this.getBlockPos()) || (this.isBlowing() && this.getEffectivePower() <= 0)) {
            return Status.NO_MOTION;
        }
        return this.isBlowing() ? Status.BLOWING : Status.IDLE;
    }

    /**
     * Motion ratio given by the pool in the last tick.
     */
    private double motionRatio = 0;

    /**
     * Effective power in percent, synced to clients for the animation.
     */
    private int load = 0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.LoadDriver<BellowsBlockEntity> animDriver =
            new ApparatusAnimationHelper.LoadDriver<>("bellows", true);

    public BellowsBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.BELLOWS.get(), pos, state);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<BellowsBlockEntity>("controller", 10,
                event -> this.animDriver.handle(event, this.load)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.BELLOWS;
    }

    public Direction getNozzleDirection() {
        return this.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    /**
     * @return true if the nozzle of this bellows points at the given position
     */
    public boolean isNozzleAt(BlockPos pos) {
        return pos.equals(this.getBlockPos().relative(this.getNozzleDirection()));
    }

    /**
     * @return the heater in front of the nozzle, or null if there is none (or it is not loaded)
     */
    public @Nullable AbstractHeaterBlockEntity getFrontHeater() {
        BlockPos front = this.getBlockPos().relative(this.getNozzleDirection());
        if (this.level == null || !this.level.hasChunkAt(front)) {
            return null;
        }
        return this.level.getBlockEntity(front) instanceof AbstractHeaterBlockEntity heater ? heater : null;
    }

    /**
     * @return true if a heater in front of the nozzle provides heat, so the bellows is blowing
     */
    public boolean isBlowing() {
        AbstractHeaterBlockEntity heater = this.getFrontHeater();
        return heater != null && heater.isProvidingHeat();
    }

    /**
     * @return the power the bellows adds to its heater: the motion ratio while blowing, otherwise 0
     */
    public double getEffectivePower() {
        return this.isBlowing() ? this.motionRatio : 0;
    }

    public int getLoad() {
        return this.load;
    }

    @Override
    public double getMotionDemand(MotionContext context) {
        return this.isBlowing() ? DEMAND : 0;
    }

    @Override
    public void setMotionRatio(double ratio) {
        this.motionRatio = ratio;
        this.setLoad(this.getEffectivePower());
    }

    public double getMotionRatio() {
        return this.motionRatio;
    }

    private void setLoad(double power) {
        int step = MotionConstants.LOAD_SYNC_STEP_PERCENT;
        int percent = (int) Math.round(power * 100 / step) * step;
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
