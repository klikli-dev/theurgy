// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge;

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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;

/**
 * Centrifuge cap block entity. Receives its synced governor load from the {@link CentrifugeMotorBlockEntity} below the chamber.
 */
public class CentrifugeCapBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    private int load = 0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.LoadDriver<CentrifugeCapBlockEntity> animDriver =
            new ApparatusAnimationHelper.LoadDriver<>("centrifuge_cap", true);

    public CentrifugeCapBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.CENTRIFUGE_CAP.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.CENTRIFUGE_CAP;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<CentrifugeCapBlockEntity>("controller", 12,
                event -> this.animDriver.handle(event, this.load)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public int getLoad() {
        return this.load;
    }

    public void setLoad(int percent) {
        int clamped = Math.max(0, Math.min(100, percent));
        if (this.load == clamped) {
            return;
        }
        this.load = clamped;
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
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
