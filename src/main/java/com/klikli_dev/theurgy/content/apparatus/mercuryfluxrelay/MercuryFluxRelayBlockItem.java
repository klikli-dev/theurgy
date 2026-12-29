// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.world.level.block.Block;

import java.util.Set;

public class MercuryFluxRelayBlockItem extends MercuryFluxTransporterBlockItem {

    public MercuryFluxRelayBlockItem(Block block, Properties properties) {
        super(block, properties, () -> ApparatusGeoModel.single("mercury_flux_relay"), Set.of("receiver", "lens"));
    }
}
