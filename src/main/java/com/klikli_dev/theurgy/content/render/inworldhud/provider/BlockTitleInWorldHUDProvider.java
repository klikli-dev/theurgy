// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render.inworldhud.provider;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.ApparatusPipe;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDBuilder;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDProvider;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Adds the looked-at block name as the title of every Theurgy HUD. The registry only queries Theurgy blocks, so this
 * provider applies to all of them; it activates the HUD on its own only for legacy title-only targets (apparatus blocks
 * and blocks exposing a storage or flux capability). Other blocks rely on their dedicated provider to activate the HUD,
 * and then automatically get their title from here.
 */
public class BlockTitleInWorldHUDProvider implements InWorldHUDProvider {

    @Override
    public boolean activatesHUD() {
        return false;
    }

    @Override
    public boolean activatesHUD(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return state.getBlock() instanceof ApparatusBlock
                || state.getBlock() instanceof ApparatusPipe
                || level.getCapability(CapabilityRegistry.ITEM_HANDLER, pos, state, blockEntity, null) != null
                || level.getCapability(CapabilityRegistry.FLUID_HANDLER, pos, state, blockEntity, null) != null
                || level.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, pos, state, blockEntity, null) != null;
    }

    @Override
    public boolean applies(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return true;
    }

    @Override
    public void appendClientData(InWorldHUDBuilder builder, Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        builder.setTitleIfAbsent(state.getBlock().getName());
    }
}
