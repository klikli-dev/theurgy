// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.world.level.block.Block;

import java.util.Set;

public class MercuryFluxEmitterBlockItem extends MercuryFluxTransporterBlockItem {

    public MercuryFluxEmitterBlockItem(Block pBlock, Properties pProperties) {
        super(pBlock, pProperties, () -> ApparatusGeoModel.single("mercury_flux_emitter"), Set.of());
    }
}
