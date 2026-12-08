// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;

/**
 * Crystallizer part of an apparatus. Has no state of its own: the controller drives its active flag for visuals.
 */
public class CrystallizerBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    public static final int MAX_CRYSTAL_STAGES = 6;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int crystalStage = 0;
    private int lastClientCrystalStage = 0;

    public CrystallizerBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.CRYSTALLIZER.get(), pos, state);
    }

    public int getCrystalStage() {
        return this.crystalStage;
    }

    public void setCrystalStage(int stage) {
        int clamped = Mth.clamp(stage, 0, MAX_CRYSTAL_STAGES);
        if (this.crystalStage == clamped) {
            return;
        }
        this.crystalStage = clamped;
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Client-side helper: returns true once when the synced crystal stage has grown since the last client tick.
     */
    public boolean consumeClientStageIncrement() {
        boolean grew = this.crystalStage > this.lastClientCrystalStage;
        this.lastClientCrystalStage = this.crystalStage;
        return grew;
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("crystalStage", this.crystalStage);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.crystalStage = Mth.clamp(input.getIntOr("crystalStage", 0), 0, MAX_CRYSTAL_STAGES);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.CRYSTALLIZER;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
