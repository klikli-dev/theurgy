// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Crystallizer part of an apparatus. Has no state of its own: the controller drives its active flag for visuals.
 */
public class CrystallizerBlockEntity extends ApparatusPartBlockEntity {

    public CrystallizerBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.CRYSTALLIZER.get(), pos, state);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.CRYSTALLIZER;
    }
}
