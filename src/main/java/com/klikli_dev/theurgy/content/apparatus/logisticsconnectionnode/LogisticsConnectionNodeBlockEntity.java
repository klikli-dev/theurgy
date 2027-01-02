// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Minimal block entity for {@link LogisticsConnectionNodeBlock}, present only to drive its GeckoLib renderer and
 * off/start/on/stop animation state from the block's {@link LogisticsConnectionNodeBlock#ACTIVE} property.
 * Wire and nexus bookkeeping remain on the block.
 */
public class LogisticsConnectionNodeBlockEntity extends BlockEntity implements GeoBlockEntity {

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<LogisticsConnectionNodeBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("logistics_connector_node", true);

    public LogisticsConnectionNodeBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.LOGISTICS_CONNECTION_NODE.get(), pos, state);
    }

    public boolean isActive() {
        BlockState state = this.getBlockState();
        return state.hasProperty(LogisticsConnectionNodeBlock.ACTIVE)
                && state.getValue(LogisticsConnectionNodeBlock.ACTIVE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<LogisticsConnectionNodeBlockEntity>("controller", 2,
                event -> this.animationDriver.handle(event, this.isActive())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }
}
