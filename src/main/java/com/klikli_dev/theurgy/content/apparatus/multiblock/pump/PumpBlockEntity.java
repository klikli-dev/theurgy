// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pump;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConsumer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPool;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.storage.MonitoredFluidTank;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * Pump: draws source fluids from the block below into its extract-only internal chamber, then pushes pulses of fluid
 * evenly into connected apparatus tanks on a power-scaled stroke cycle.
 * <p>
 * Runs slowly on its own ({@link #PASSIVE_PUMP_PER_TICK} mB/tick, discharging {@link #PASSIVE_STROKE_PUSH} mB every
 * {@link #PASSIVE_STROKE_INTERVAL} ticks) and speeds up to {@link #PUMP_PER_TICK} mB/tick (discharging up to
 * {@link #POWERED_STROKE_PUSH} mB every {@link #POWERED_STROKE_INTERVAL} ticks) when powered by motion in either a
 * controller-driven multiblock or a standalone {@code Pump + Pipe + Tank (+ Engine)} network. Water sources are
 * infinite (never consumed); other fluid sources are consumed once {@code 1000} mB is pumped.
 */
public class PumpBlockEntity extends ApparatusPartBlockEntity implements MotionConsumer, GeoBlockEntity {

    /**
     * Passive baseline pump rate (mB/tick) without engine motion.
     */
    public static final int PASSIVE_PUMP_PER_TICK = 1;

    /**
     * Fluid (mB) pumped per tick at full motion ratio.
     */
    public static final int PUMP_PER_TICK = 50;

    /**
     * Capacity (mB) of the pump's own extract-only internal buffer.
     */
    public static final int BUFFER_CAPACITY = 4000;

    /**
     * Motion units the pump requests while it can pump.
     */
    public static final double DEMAND = 2;

    /**
     * Ticks between discharge strokes when unpowered vs fully powered.
     */
    public static final int PASSIVE_STROKE_INTERVAL = 40;
    public static final int POWERED_STROKE_INTERVAL = 20;

    /**
     * Maximum mB pushed from the internal chamber into connected tanks per discharge stroke.
     * Exceeds the fluid gathered during one interval so the internal chamber visibly dips on each stroke.
     */
    public static final int PASSIVE_STROKE_PUSH = 50;
    public static final int POWERED_STROKE_PUSH = 1250;

    private static final int STANDALONE_RESCAN_INTERVAL_TICKS = 20;

    /**
     * Diagnostic state of the pump.
     */
    public enum Status {
        NO_SOURCE,
        FULL,
        RUNNING,
        IDLE
    }

    public final PumpTank tank;

    private double motionRatio = 0;
    /**
     * Fluid progress owed / accumulated as fractions of a mB (or towards 1000 mB for non-water sources). Not persisted.
     */
    private double carry = 0;
    /**
     * Progress [0, 1) towards the next discharge stroke into connected tanks. Not persisted.
     */
    private double strokeProgress = 0;
    private boolean pumpedLastTick = false;

    /**
     * Load in percent, synced to clients for the beam animation.
     */
    private int load = 0;

    @Nullable
    private ApparatusNetwork standaloneScan;
    private boolean standaloneDirty = true;
    private int ticksSinceScan = 0;
    @Nullable
    private MotionPool.Result lastStandaloneMotion;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.LoadDriver<PumpBlockEntity> animDriver =
            new ApparatusAnimationHelper.LoadDriver<>("pump", true);

    public PumpBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.PUMP.get(), pos, state);
        this.tank = new PumpTank(BUFFER_CAPACITY);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<PumpBlockEntity>("controller", 10,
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

    public void markNetworkDirty() {
        this.standaloneDirty = true;
    }

    public @Nullable MotionPool.Result getLastStandaloneMotion() {
        return this.lastStandaloneMotion;
    }

    /**
     * @return the source fluid below the pump (amount {@link FluidType#BUCKET_VOLUME}), or {@link FluidStack#EMPTY}.
     */
    public FluidStack peekSourceFluidBelow() {
        if (this.level == null || !this.level.hasChunkAt(this.getBlockPos().below())) {
            return FluidStack.EMPTY;
        }
        FluidState fluid = this.level.getFluidState(this.getBlockPos().below());
        if (fluid.isEmpty() || !fluid.isSource()) {
            return FluidStack.EMPTY;
        }
        return new FluidStack(fluid.getType(), FluidType.BUCKET_VOLUME);
    }

    /**
     * @return true if the block below is a water source. Sources are never consumed.
     */
    public boolean hasWaterSourceBelow() {
        return this.peekSourceFluidBelow().is(Tags.Fluids.WATER);
    }

    private int bufferSpaceFor(FluidStack source) {
        if (this.tank.isEmpty() || FluidStack.isSameFluidSameComponents(this.tank.getFluid(), source)) {
            return this.tank.getSpace();
        }
        return 0;
    }

    /**
     * @return true if connected tanks or the pump's internal buffer can accept {@code source} (requiring 1000 mB room
     * for non-water source blocks).
     */
    public boolean hasRoomFor(MotionContext context, FluidStack source) {
        if (source.isEmpty()) {
            return false;
        }
        int totalRoom = context.fluidRoom(source) + this.bufferSpaceFor(source);
        return source.is(Tags.Fluids.WATER) ? totalRoom > 0 : totalRoom >= FluidType.BUCKET_VOLUME;
    }

    public Status getStatus(MotionContext context) {
        FluidStack source = this.peekSourceFluidBelow();
        if (source.isEmpty()) {
            return Status.NO_SOURCE;
        }
        if (!this.hasRoomFor(context, source)) {
            return Status.FULL;
        }
        return this.pumpedLastTick ? Status.RUNNING : Status.IDLE;
    }

    private boolean canDischargeToTanks(MotionContext context) {
        return !this.tank.isEmpty() && context.fluidRoom(this.tank.getFluid()) > 0;
    }

    @Override
    public double getMotionDemand(MotionContext context) {
        FluidStack source = this.peekSourceFluidBelow();
        return (!source.isEmpty() && this.hasRoomFor(context, source)) || this.canDischargeToTanks(context) ? DEMAND : 0;
    }

    @Override
    public void setMotionRatio(double ratio) {
        this.motionRatio = ratio;
    }

    public double getMotionRatio() {
        return this.motionRatio;
    }

    /**
     * Resets transient intake and stroke accumulators. Intended for deterministic test setup.
     */
    public void resetCycle() {
        this.carry = 0;
        this.strokeProgress = 0;
    }

    /**
     * Draws fluid from the source block below into the pump's internal chamber and pushes pulses evenly into connected
     * tanks on a power-scaled stroke cadence.
     */
    public void tickPump(MotionContext context, double ratio) {
        this.motionRatio = ratio;
        FluidStack source = this.peekSourceFluidBelow();
        boolean canIntake = !source.isEmpty() && this.hasRoomFor(context, source);
        boolean canDischarge = this.canDischargeToTanks(context);
        if (!canIntake && !canDischarge) {
            this.carry = 0;
            this.strokeProgress = 0;
            this.pumpedLastTick = false;
            this.setLoad(0);
            return;
        }

        double clampedRatio = Math.max(0.0, Math.min(1.0, ratio));
        double rate = PASSIVE_PUMP_PER_TICK + (PUMP_PER_TICK - PASSIVE_PUMP_PER_TICK) * clampedRatio;

        if (canIntake) {
            if (source.is(Tags.Fluids.WATER)) {
                double need = rate + this.carry;
                int whole = (int) Math.floor(need);
                int moved = whole > 0 ? this.tank.fillInternal(new FluidStack(source.getFluid(), whole)) : 0;
                this.carry = moved < whole ? 0 : need - whole;
            } else {
                this.carry += rate;
                if (this.carry >= FluidType.BUCKET_VOLUME && this.level != null) {
                    BlockPos below = this.getBlockPos().below();
                    BlockState belowState = this.level.getBlockState(below);
                    if (belowState.getBlock() instanceof BucketPickup pickup) {
                        pickup.pickupBlock(null, this.level, below, belowState);
                    } else {
                        this.level.setBlock(below, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }

                    FluidStack bucket = source.copyWithAmount(FluidType.BUCKET_VOLUME);
                    int buffered = this.tank.fillInternal(bucket);
                    int overflow = FluidType.BUCKET_VOLUME - buffered;
                    if (overflow > 0) {
                        context.fillFluidEvenly(source.copyWithAmount(overflow));
                    }
                    this.carry -= FluidType.BUCKET_VOLUME;
                }
            }
        } else {
            this.carry = 0;
        }

        if (canIntake || this.canDischargeToTanks(context)) {
            double strokeInterval = PASSIVE_STROKE_INTERVAL
                    - (PASSIVE_STROKE_INTERVAL - POWERED_STROKE_INTERVAL) * clampedRatio;
            this.strokeProgress += 1.0 / strokeInterval;
            if (this.strokeProgress >= 1.0 - 1e-9) {
                if (this.canDischargeToTanks(context)) {
                    this.strokeProgress = 0;
                    int pushLimit = (int) Math.round(
                            PASSIVE_STROKE_PUSH + (POWERED_STROKE_PUSH - PASSIVE_STROKE_PUSH) * clampedRatio);
                    FluidStack buffered = this.tank.getFluid();
                    int toPush = Math.min(buffered.getAmount(), pushLimit);
                    if (toPush > 0) {
                        int pushed = context.fillFluidEvenly(buffered.copyWithAmount(toPush));
                        if (pushed > 0) {
                            this.tank.drain(pushed, false);
                        }
                    }
                } else {
                    this.strokeProgress = 1.0;
                }
            }
        } else {
            this.strokeProgress = 0;
        }

        this.pumpedLastTick = true;
        this.setLoad(rate / PUMP_PER_TICK);
    }

    /**
     * Ticks the pump when it is not part of a controller-driven multiblock (e.g., standalone or connected via brass pipes
     * to tanks/engines without a machine controller).
     */
    public void tickServer() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        if (this.getController() != null) {
            this.standaloneScan = null;
            this.lastStandaloneMotion = null;
            return;
        }

        this.ticksSinceScan++;
        if (this.standaloneDirty || this.standaloneScan == null || this.ticksSinceScan >= STANDALONE_RESCAN_INTERVAL_TICKS) {
            this.standaloneScan = ApparatusNetwork.scan(this.level, this.getBlockPos());
            this.standaloneDirty = false;
            this.ticksSinceScan = 0;
        }

        if (!this.standaloneScan.isComplete() || !this.standaloneScan.getControllers().isEmpty()) {
            this.lastStandaloneMotion = null;
            return;
        }

        Set<BlockPos> pumps = this.standaloneScan.getPartsWithRole(ApparatusRole.PUMP);
        BlockPos leader = null;
        for (BlockPos candidate : pumps) {
            if (leader == null || candidate.compareTo(leader) < 0) {
                leader = candidate;
            }
        }
        if (!this.getBlockPos().equals(leader)) {
            return;
        }

        this.lastStandaloneMotion = MotionPool.tick(this.level, this.standaloneScan, List.of());
    }

    public int getLoad() {
        return this.load;
    }

    private void setLoad(double ratio) {
        int step = MotionConstants.LOAD_SYNC_STEP_PERCENT;
        int percent = (int) Math.round(ratio * 100 / step) * step;
        if (ratio > 0 && percent == 0) {
            percent = step;
        }
        percent = Math.max(0, Math.min(100, percent));
        if (percent != this.load) {
            this.load = percent;
            this.setChanged();
            this.sendBlockUpdated();
        }
    }

    public void sendBlockUpdated() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("load", this.load);
        ValueOutput tankOutput = output.child("tank");
        this.tank.serialize(tankOutput);
        if (tankOutput.isEmpty()) {
            output.discard("tank");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.load = input.getIntOr("load", 0);
        input.child("tank").ifPresentOrElse(this.tank::deserialize, () -> this.tank.setFluid(FluidStack.EMPTY));
    }

    /**
     * Extract-only internal fluid buffer for external pipes and machinery.
     */
    public class PumpTank extends MonitoredFluidTank {

        public PumpTank(int capacity) {
            super(capacity);
        }

        @Override
        public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        int fillInternal(FluidStack stack) {
            if (stack.isEmpty()) {
                return 0;
            }
            try (var tx = Transaction.openRoot()) {
                int inserted = super.insert(0, FluidResource.of(stack), stack.getAmount(), tx);
                if (inserted > 0) {
                    tx.commit();
                }
                return inserted;
            }
        }

        @Override
        protected void onContentsChanged() {
            PumpBlockEntity.this.setChanged();
            PumpBlockEntity.this.sendBlockUpdated();
        }
    }
}
