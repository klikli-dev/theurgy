// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.behaviour.logistics;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public interface HasWireEndPoint {

    /**
     * Block-local point where wires end and begin, relative to the block's min corner. Defaults to the block centre.
     * Override for blocks whose wire terminal is not in the centre (for example the crystal emitter's terminal knob).
     */
    default Vec3 getWireAttachment(BlockState state) {
        return new Vec3(0.5, 0.5, 0.5);
    }
}
