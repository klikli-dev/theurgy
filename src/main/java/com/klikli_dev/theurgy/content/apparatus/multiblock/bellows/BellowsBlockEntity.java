// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.bellows;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConsumer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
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

/**
 * Bellows: blows air into the heater in front of its nozzle, which raises the heat of the heater.
 * <p>
 * The bellows is a motion consumer. It demands {@link #DEMAND} motion units while the heater in front of it provides
 * heat, and its effective power is its motion ratio then. The heater sums the power of all bellows blowing into it, see
 * {@link HeaterBlockEntity#getBellowsPower()}.
 */
public class BellowsBlockEntity extends ApparatusPartBlockEntity implements MotionConsumer {

    /**
     * Motion units the bellows needs while it blows.
     */
    public static final double DEMAND = 2;

    /**
     * Client side: radians per tick of the board cycle at full power.
     */
    private static final float CYCLE_RADIANS_PER_TICK = 0.3F;

    /**
     * Client side: the board is closed at 0 and open at this angle, in degrees.
     */
    public static final float MAX_BOARD_DEGREES = 22.5F;

    /**
     * Motion ratio given by the pool in the last tick.
     */
    private double motionRatio = 0;

    /**
     * Effective power in percent, synced to clients for the animation.
     */
    private int load = 0;

    /**
     * Client side only: the phase of the board cycle, and the board angle in degrees.
     */
    private float phase = 0;
    private float boardDegrees = 0;

    public BellowsBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.BELLOWS.get(), pos, state);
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
    public @Nullable HeaterBlockEntity getFrontHeater() {
        BlockPos front = this.getBlockPos().relative(this.getNozzleDirection());
        if (this.level == null || !this.level.hasChunkAt(front)) {
            return null;
        }
        return this.level.getBlockEntity(front) instanceof HeaterBlockEntity heater ? heater : null;
    }

    /**
     * @return true if a heater in front of the nozzle provides heat, so the bellows is blowing
     */
    public boolean isBlowing() {
        HeaterBlockEntity heater = this.getFrontHeater();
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

    /**
     * @return the board angle in degrees, 0 when closed
     */
    public float getBoardDegrees() {
        return this.boardDegrees;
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

    /**
     * Client side: advances the board cycle. Closes the board when the bellows is not blowing.
     */
    public void tickClient() {
        if (this.load <= 0) {
            this.boardDegrees = Math.max(0, this.boardDegrees - 1.5F);
            return;
        }
        this.phase += this.load / 100F * CYCLE_RADIANS_PER_TICK;
        this.boardDegrees = MAX_BOARD_DEGREES * (1 - (float) Math.cos(this.phase)) / 2F;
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
