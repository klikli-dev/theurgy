// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.heater;

import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.SoundRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Mercury-flux-powered heater part of an apparatus: sits below a calcination kiln or boiler and converts mercury flux
 * into heat on demand.
 */
public class MercurialHeaterBlock extends AbstractHeaterBlock {

    public MercurialHeaterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected SoundEvent workingSound() {
        return SoundRegistry.APPARATUS_MERCURIAL_HEATER_WORK.get();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return BlockEntityRegistry.MERCURIAL_HEATER.get().create(pos, state);
    }
}
