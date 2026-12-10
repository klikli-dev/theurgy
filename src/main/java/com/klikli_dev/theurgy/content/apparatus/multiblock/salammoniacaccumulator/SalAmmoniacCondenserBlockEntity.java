// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator;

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

/**
 * Block entity for {@link SalAmmoniacCondenserBlock}, driving the condensing bell & pressure float animation.
 */
public class SalAmmoniacCondenserBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<SalAmmoniacCondenserBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("sal_ammoniac_condenser", true);

    public SalAmmoniacCondenserBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.SAL_AMMONIAC_CONDENSER.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.SAL_AMMONIAC_CONDENSER;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<SalAmmoniacCondenserBlockEntity>("controller", 6,
                event -> this.animationDriver.handle(event, this.getBlockState().getValue(SalAmmoniacCondenserBlock.ACTIVE))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
