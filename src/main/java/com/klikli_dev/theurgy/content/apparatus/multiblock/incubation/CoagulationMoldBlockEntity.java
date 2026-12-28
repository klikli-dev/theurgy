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
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Dumb part block entity for the incubation multiblock's coagulation mold. All job state lives on the master chamber.
 */
public class CoagulationMoldBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<CoagulationMoldBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("coagulation_mold", true);

    public CoagulationMoldBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.COAGULATION_MOLD.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.COAGULATION_MOLD;
    }

    @Override
    public void setApparatusActive(boolean active) {
        super.setApparatusActive(active);
        BlockState state = this.getBlockState();
        if (this.level != null && state.hasProperty(CoagulationMoldBlock.ACTIVE)
                && state.getValue(CoagulationMoldBlock.ACTIVE) != active) {
            this.level.setBlock(this.getBlockPos(), state.setValue(CoagulationMoldBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<CoagulationMoldBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(CoagulationMoldBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
