// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.render;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.render.MercuryFluxTransporterRenderer;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Renders the GeckoLib emitter model and the mercury flux beam through the shared transporter renderer.
 */
public class MercuryFluxEmitterRenderer extends MercuryFluxTransporterRenderer<MercuryFluxEmitterBlockEntity> {

    public static void clearFadeCache() {
        MercuryFluxTransporterRenderer.clearFadeCache();
    }

    public MercuryFluxEmitterRenderer(BlockEntityRendererProvider.Context context) {
        super(context,
                ApparatusGeoModel.activeTexture("mercury_flux_emitter", "mercury_flux_emitter_active"),
                MercuryFluxEmitterBlockEntity::isBeaming,
                true);
    }
}
