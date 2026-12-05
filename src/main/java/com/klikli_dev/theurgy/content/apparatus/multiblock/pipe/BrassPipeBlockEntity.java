// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pipe;

import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block entity for {@link BrassPipeBlock}, enabling custom dynamic rendering of routed jog connections.
 */
public class BrassPipeBlockEntity extends BlockEntity {

    public BrassPipeBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.BRASS_PIPE.get(), pos, state);
    }
}
