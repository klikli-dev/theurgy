// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Implemented by machines that define which of their faces accept a {@link MercuryFluxReceiverBlock}. The side is given
 * in world space, as the face of the machine that the receiver sits on. Blocks that do not implement this interface
 * fall back to any side whose flux capability accepts flux, with configured side modes respected.
 */
public interface MercuryFluxReceiverHost {

    /**
     * @param level the level, for block entity based restrictions such as battery bank links and side modes
     * @param pos   position of this machine block
     * @param state state of this machine block
     * @param side  the world face of this machine the receiver is attached to
     * @return true if a receiver attached on that side connects to this machine
     */
    boolean acceptsFluxReceiver(BlockGetter level, BlockPos pos, BlockState state, Direction side);
}
