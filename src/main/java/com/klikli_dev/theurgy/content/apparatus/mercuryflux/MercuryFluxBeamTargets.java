// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlock;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * Shared beam target rules for transmitters and relays (flux and FE alike). Only flux receivers, relays and transmitters are
 * valid targets; a link to a machine stays saved but is inert until a receiver is placed on the machine.
 */
public final class MercuryFluxBeamTargets {

    private MercuryFluxBeamTargets() {
    }

    public static boolean isValidTarget(BlockState state) {
        return state.getBlock() instanceof MercuryFluxBeamTarget;
    }

    /**
     * @return true if the block is a flux or FE machine, i.e. the kind of block that used to be targeted directly and
     * now needs a mercury flux receiver placed on it.
     */
    @SuppressWarnings({"deprecation", "removal"})
    public static boolean needsReceiver(Level level, BlockPos pos, BlockState state) {
        if (isValidTarget(state) || state.getBlock() instanceof MercuryFluxEmitterBlock) {
            return false;
        }
        return level.getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER, pos, state, null, null) != null
                || level.getCapability(Capabilities.Energy.BLOCK, pos, state, null, null) != null;
    }
}
