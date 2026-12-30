// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.world.level.block.Block;

import java.util.Set;

public class MercuryFluxTransmitterBlockItem extends MercuryFluxTransporterBlockItem {

    public MercuryFluxTransmitterBlockItem(Block pBlock, Properties pProperties) {
        super(pBlock, pProperties, () -> ApparatusGeoModel.single("mercury_flux_transmitter"), Set.of());
    }
}
