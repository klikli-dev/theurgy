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
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity of the glass chamber on top of an incubation pedestal.
 * <p>
 * The glass keeps no job or state of its own. It is only an apparatus part of the pedestal's network, and it
 * renders the state of the pedestal below: embryo stage, preview item, and the active animation.
 */
public class IncubationChamberBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<IncubationChamberBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("incubation_chamber", true);

    public IncubationChamberBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.INCUBATION_CHAMBER.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.INCUBATION_CHAMBER;
    }

    /**
     * @return the pedestal this glass sits on, or null if it is not loaded or not a pedestal
     */
    public @Nullable IncubationPedestalBlockEntity getPedestal() {
        if (this.level == null || !this.level.hasChunkAt(this.getBlockPos().below())) {
            return null;
        }
        return this.level.getBlockEntity(this.getBlockPos().below()) instanceof IncubationPedestalBlockEntity pedestal
                ? pedestal : null;
    }

    /**
     * @return true while the pedestal below is running the incubation
     */
    public boolean isPedestalActive() {
        if (this.level == null || !this.level.hasChunkAt(this.getBlockPos().below())) {
            return false;
        }
        BlockState below = this.level.getBlockState(this.getBlockPos().below());
        return below.hasProperty(IncubationPedestalBlock.ACTIVE) && below.getValue(IncubationPedestalBlock.ACTIVE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<IncubationChamberBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.isPedestalActive())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
