// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.heater;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Shared base for heater block entities: provides heat on demand and supports adjacent bellows.
 */
public abstract class AbstractHeaterBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    /**
     * Fuel and flux burn this much faster per unit of bellows power: a fully powered bellows burns 50% more.
     */
    public static final double FUEL_RATE_PER_BELLOWS = 0.5;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<AbstractHeaterBlockEntity> animationDriver;

    private boolean heatedThisTick = false;
    private boolean heatedLastTick = false;

    protected AbstractHeaterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, String animName) {
        super(type, pos, state);
        this.animationDriver = new ApparatusAnimationHelper.StateDriver<>(animName, true);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.HEATER;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<AbstractHeaterBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(BlockStateProperties.LIT))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /**
     * @return true if this heater can provide heat right now, without consuming anything. Used by diagnostics.
     */
    public abstract boolean hasHeatSource();

    /**
     * Requests one tick of heat at the given consumption rate.
     *
     * @param rate how fast the heat is consumed, 1 is normal
     * @return true if the heater provided heat for this tick
     */
    public abstract boolean tryProvideHeat(double rate);

    /**
     * @return translation key for the diagnostic line when this heater has no heat source
     */
    public abstract String noHeatDiagnosticKey();

    /**
     * Requests one tick of normal heat.
     */
    public boolean tryProvideHeat() {
        return this.tryProvideHeat(1);
    }

    protected final void markHeatedThisTick() {
        this.heatedThisTick = true;
    }

    /**
     * @return true if the heater provided heat in the last server tick. Bellows use this to know they are blowing.
     */
    public boolean isProvidingHeat() {
        return this.heatedLastTick;
    }

    /**
     * @return the sum of the motion ratios of all bellows blowing into this heater, 0 without bellows
     */
    public double getBellowsPower() {
        if (this.level == null) {
            return 0;
        }
        double power = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos neighbour = this.getBlockPos().relative(direction);
            if (this.level.hasChunkAt(neighbour) && this.level.getBlockEntity(neighbour) instanceof BellowsBlockEntity bellows
                    && bellows.isNozzleAt(this.getBlockPos())) {
                power += bellows.getEffectivePower();
            }
        }
        return power;
    }

    /**
     * @return the speed factor of the heat: the calcination and boilers run this much faster. One without bellows.
     */
    public double getHeatMultiplier() {
        return StageSpeed.speedFactor(1 + this.getBellowsPower());
    }

    /**
     * Called by the block every server tick. Updates the LIT state from the heat provided during the last tick.
     */
    public void tickServer() {
        boolean lit = this.heatedThisTick;
        this.heatedLastTick = lit;
        this.heatedThisTick = false;

        BlockState state = this.getBlockState();
        if (this.level != null && state.getValue(BlockStateProperties.LIT) != lit) {
            this.level.setBlock(this.getBlockPos(), state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_CLIENTS);
        }
    }
}
