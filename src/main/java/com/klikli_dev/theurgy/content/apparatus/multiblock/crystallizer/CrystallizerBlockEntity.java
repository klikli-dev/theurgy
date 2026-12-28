// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationStillBlockEntity;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Crystallizer part of an apparatus. The controller drives its active flag and crystal stage for visuals.
 * In a reformation network it also carries the shared target sulfur aspect (the seed crystal); in every other machine
 * that field stays unused.
 */
public class CrystallizerBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    public static final int MAX_CRYSTAL_STAGES = 6;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int crystalStage = 0;
    private int lastClientCrystalStage = 0;
    @Nullable
    private SulfurAspect targetAspect;

    public CrystallizerBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.CRYSTALLIZER.get(), pos, state);
    }

    public @Nullable SulfurAspect getTargetAspect() {
        return this.targetAspect;
    }

    public void setTargetAspect(@Nullable SulfurAspect aspect) {
        if (this.targetAspect == aspect) {
            return;
        }
        this.targetAspect = aspect;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void setControllerPos(@Nullable BlockPos controllerPos) {
        super.setControllerPos(controllerPos);
        if (controllerPos != null && this.level != null && !this.level.isClientSide()
                && this.level.hasChunkAt(controllerPos)
                && this.level.getBlockEntity(controllerPos) instanceof ApparatusControllerBlockEntity controller
                && !(controller instanceof ReformationStillBlockEntity)) {
            this.setTargetAspect(null);
        }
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
        if (this.targetAspect != null) {
            output.store("targetAspect", SulfurAspect.CODEC, this.targetAspect);
        } else {
            output.discard("targetAspect");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.crystalStage = Mth.clamp(input.getIntOr("crystalStage", 0), 0, MAX_CRYSTAL_STAGES);
        this.targetAspect = input.read("targetAspect", SulfurAspect.CODEC).orElse(null);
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
