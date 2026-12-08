// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.tank;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.storage.MonitoredFluidTank;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;

/**
 * Tank part of an apparatus. Holds {@link #CAPACITY} mB of any fluid. Synced to clients for rendering the fluid.
 */
public class TankBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    public static final int CAPACITY = 8000;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<TankBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("tank", false);

    public final Tank tank;

    public TankBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.TANK.get(), pos, state);
        this.tank = new Tank(CAPACITY);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.TANK;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<TankBlockEntity>("controller", 0,
                event -> this.animationDriver.handle(event, this.isApparatusActive())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public void sendBlockUpdated() {
        Level level = this.getLevel();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput tankOutput = output.child("tank");
        this.tank.serialize(tankOutput);
        if (tankOutput.isEmpty()) {
            output.discard("tank");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("tank").ifPresentOrElse(this.tank::deserialize, () -> this.tank.setFluid(FluidStack.EMPTY));
    }

    public class Tank extends MonitoredFluidTank {

        public Tank(int capacity) {
            super(capacity);
        }

        @Override
        protected void onContentsChanged() {
            TankBlockEntity.this.setChanged();
            TankBlockEntity.this.sendBlockUpdated();
        }
    }
}
