// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge;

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
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionEngine;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Motion-consuming drive motor at the base of a 3-block centrifuge assembly (motor -> chamber -> cap).
 * Demands {@link #DEMAND} motion units while the linked distillation machine has separation work and the stack is complete.
 */
public class CentrifugeMotorBlockEntity extends ApparatusPartBlockEntity implements MotionConsumer, GeoBlockEntity {

    public static final double DEMAND = 4.0;

    public enum Status {
        INCOMPLETE_STACK,
        NO_MOTION,
        RUNNING,
        IDLE
    }

    private double motionRatio = 0;
    private int load = 0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.LoadDriver<CentrifugeMotorBlockEntity> animDriver =
            new ApparatusAnimationHelper.LoadDriver<>("centrifuge_motor", true);

    public CentrifugeMotorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.CENTRIFUGE_MOTOR.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.CENTRIFUGE_MOTOR;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<CentrifugeMotorBlockEntity>("controller", 12,
                event -> this.animDriver.handle(event, this.load)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public @Nullable CentrifugeChamberBlockEntity getChamber() {
        if (this.level == null) {
            return null;
        }
        BlockPos chamberPos = this.getBlockPos().above();
        if (!this.level.hasChunkAt(chamberPos)) {
            return null;
        }
        return this.level.getBlockEntity(chamberPos) instanceof CentrifugeChamberBlockEntity chamber ? chamber : null;
    }

    public @Nullable CentrifugeCapBlockEntity getCap() {
        if (this.level == null) {
            return null;
        }
        BlockPos capPos = this.getBlockPos().above(2);
        if (!this.level.hasChunkAt(capPos)) {
            return null;
        }
        return this.level.getBlockEntity(capPos) instanceof CentrifugeCapBlockEntity cap ? cap : null;
    }

    public boolean isStackComplete() {
        return this.getChamber() != null && this.getCap() != null;
    }

    private boolean isControllerSeparating() {
        return this.getController() instanceof CentrifugeController controller && controller.hasSeparationWork();
    }

    public boolean isDemandingMotion(ApparatusNetwork network) {
        if (!this.isStackComplete()) {
            return false;
        }
        if (this.getController() instanceof CentrifugeController controller) {
            return controller.hasSeparationWork();
        }
        if (this.level == null) {
            return false;
        }
        for (Identifier machineId : network.getControllers().keySet()) {
            boolean working = network.getMasterController(machineId)
                    .filter(this.level::hasChunkAt)
                    .map(this.level::getBlockEntity)
                    .filter(CentrifugeController.class::isInstance)
                    .map(CentrifugeController.class::cast)
                    .map(CentrifugeController::hasSeparationWork)
                    .orElse(false);
            if (working) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return the status of the motor. Without a connection to an engine (its belt does not reach one) it has no motion.
     */
    public Status getStatus() {
        if (!this.isStackComplete()) {
            return Status.INCOMPLETE_STACK;
        }
        boolean separating = this.isControllerSeparating();
        if (!MotionGroups.isConnected(this.level, this.getBlockPos()) || (separating && this.motionRatio <= 0)) {
            return Status.NO_MOTION;
        }
        return separating ? Status.RUNNING : Status.IDLE;
    }

    @Override
    public double getMotionDemand(MotionContext context) {
        return this.isDemandingMotion(context.network()) ? DEMAND : 0;
    }

    @Override
    public boolean keepsBranchRunning(MotionContext context) {
        if (!this.isStackComplete()) {
            return false;
        }
        return this.getController() != null && this.getController().isApparatusOperating(context.network());
    }

    @Override
    public void setMotionRatio(double ratio) {
        this.motionRatio = ratio;
        boolean working = this.isStackComplete() && this.isControllerSeparating();
        this.setLoad(working ? ratio : 0);
        this.syncStackLoad();
    }

    public double getMotionRatio() {
        return this.motionRatio;
    }

    public int getLoad() {
        return this.load;
    }

    public void stop() {
        this.motionRatio = 0;
        this.setLoad(0);
        this.syncStackLoad();
    }

    private void syncStackLoad() {
        CentrifugeChamberBlockEntity chamber = this.getChamber();
        if (chamber != null) {
            chamber.setLoad(this.load);
        }
        CentrifugeCapBlockEntity cap = this.getCap();
        if (cap != null) {
            cap.setLoad(this.load);
        }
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
