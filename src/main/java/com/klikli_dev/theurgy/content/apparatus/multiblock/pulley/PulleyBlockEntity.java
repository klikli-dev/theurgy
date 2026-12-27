// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pulley;

import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block entity of a {@link PulleyBlock}. Its host is the block its {@link PulleyBlock#FACING} points to.
 */
public class PulleyBlockEntity extends AbstractBeltEndpointBlockEntity {

    public PulleyBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.PULLEY.get(), pos, state);
    }

    /**
     * @return the block this pulley is attached to
     */
    public BlockPos hostPos() {
        return this.getBlockPos().relative(this.getBlockState().getValue(PulleyBlock.FACING));
    }

    /**
     * @return the side of the host the pulley is attached to, as a direction from the host to the pulley
     */
    public Direction sideOfHost() {
        return this.getBlockState().getValue(PulleyBlock.FACING).getOpposite();
    }

    /**
     * Checks survival on the next tick when loaded from an older world so pulleys on disallowed sides drop cleanly with
     * their belts once.
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide() && !this.getBlockState().canSurvive(this.level, this.getBlockPos())) {
            this.level.scheduleTick(this.getBlockPos(), this.getBlockState().getBlock(), 1);
        }
    }
}
