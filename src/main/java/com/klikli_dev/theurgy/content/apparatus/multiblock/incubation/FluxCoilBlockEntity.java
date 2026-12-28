// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationStillBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.capability.SimpleMercuryFluxHandler;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.NotNull;

/**
 * Block entity for the flux coil of mercury towers. Stores mercury flux via capability and supplies sublimated
 * incubation pedestals and aludels directly adjacent to its front face, or a reformation still placed on top of it.
 * A coil with a still on top serves only the still and never a horizontal tower.
 */
public class FluxCoilBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<FluxCoilBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("flux_coil", true);

    public final SimpleMercuryFluxHandler mercuryFlux;

    public FluxCoilBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.FLUX_COIL.get(), pos, state);
        this.mercuryFlux = new SimpleMercuryFluxHandler(
                IncubationConstants.FLUX_COIL_CAPACITY,
                IncubationConstants.FLUX_COIL_CAPACITY,
                IncubationConstants.FLUX_COIL_CAPACITY
        );
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.FLUX_COIL;
    }

    public boolean isServingStill() {
        if (this.level == null) {
            return false;
        }
        BlockPos above = this.getBlockPos().above();
        return this.level.hasChunkAt(above) && this.level.getBlockState(above).getBlock() instanceof ReformationStillBlock;
    }

    public boolean isFacing(BlockPos targetPos) {
        if (this.isServingStill()) {
            return false;
        }
        Direction facing = this.getBlockState().getValue(FluxCoilBlock.FACING);
        return this.getBlockPos().relative(facing).equals(targetPos);
    }

    public boolean hasFlux(int amount) {
        return this.mercuryFlux.getAmountAsLong() >= amount;
    }

    public boolean tryConsumeFlux(int amount) {
        if (this.level == null || this.level.isClientSide() || amount <= 0) {
            return false;
        }
        try (var tx = Transaction.openRoot()) {
            if (this.mercuryFlux.extract(amount, tx) == amount) {
                tx.commit();
                this.setChanged();
                return true;
            }
        }
        return false;
    }

    @Override
    public void setApparatusActive(boolean active) {
        super.setApparatusActive(active);
        BlockState state = this.getBlockState();
        if (this.level != null && state.hasProperty(FluxCoilBlock.ACTIVE)
                && state.getValue(FluxCoilBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(FluxCoilBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<FluxCoilBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(FluxCoilBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput fluxOutput = output.child("mercuryFlux");
        this.mercuryFlux.serialize(fluxOutput);
        if (fluxOutput.isEmpty()) {
            output.discard("mercuryFlux");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("mercuryFlux").ifPresentOrElse(this.mercuryFlux::deserialize,
                () -> this.mercuryFlux.set(0));
    }
}
