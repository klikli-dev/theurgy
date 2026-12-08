// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.capability.SimpleMercuryFluxHandler;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;

/**
 * Pedestal for a mercurial engine: holds the mercury flux buffer, which other flux logistics can fill through the
 * mercury flux capability. A {@link MercurialEngineBlockEntity} placed directly above draws flux from it.
 */
public class MercurialEnginePedestalBlockEntity extends ApparatusPartBlockEntity implements GeoBlockEntity {

    public final SimpleMercuryFluxHandler mercuryFlux;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public MercurialEnginePedestalBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.MERCURIAL_ENGINE_PEDESTAL.get(), pos, state);
        this.mercuryFlux = new SimpleMercuryFluxHandler(MotionConstants.MERCURIAL_ENGINE_FLUX_CAPACITY,
                MotionConstants.MERCURIAL_ENGINE_FLUX_CAPACITY, MotionConstants.MERCURIAL_ENGINE_FLUX_CAPACITY);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Static pedestal model
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.MERCURIAL_ENGINE_PEDESTAL;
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
