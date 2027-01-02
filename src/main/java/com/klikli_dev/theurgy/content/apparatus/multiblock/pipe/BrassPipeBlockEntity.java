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

    /**
     * Re-checks the pipe's connection bits on the next tick after loading an existing world, so stale connections to
     * blocks whose ports changed (for example the Heater without pipe ports) drop cleanly instead of leaving a
     * dangling arm. The connection shape is derived from the current anchors, the only state that can age.
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()
                && !this.getBlockState().equals(ApparatusPipe.computeConnections(this.getBlockState(), this.level, this.getBlockPos()))) {
            this.level.scheduleTick(this.getBlockPos(), this.getBlockState().getBlock(), 1);
        }
    }
}
