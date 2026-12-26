// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.incubator;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.ItemTagRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

public class IncubatorMercuryVesselBlockEntity extends IncubatorVesselBlockEntity {

    public IncubatorMercuryVesselBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(BlockEntityRegistry.INCUBATOR_MERCURY_VESSEL.get(), pPos, pBlockState);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.INCUBATOR_MERCURY_VESSEL;
    }

    @Override
    public TagKey<Item> acceptedTag() {
        return ItemTagRegistry.ALCHEMICAL_MERCURIES;
    }
}
