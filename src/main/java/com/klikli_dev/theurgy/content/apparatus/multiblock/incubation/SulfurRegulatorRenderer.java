// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Renders the pipe-mounted sulfur regulator with its aspect icon on the centre frame and its 1..4 parts pointer.
 */
public class SulfurRegulatorRenderer extends RegulatorRenderer<SulfurRegulatorBlockEntity> {

    /**
     * Placement on the fixed centre frame of the sulfur regulator model: frame opening x/y 6.2..9.8, surface z=0.6 px.
     */
    private static final PrincipleIconRenderer.Placement ICON_PLACEMENT =
            new PrincipleIconRenderer.Placement(0.5F, 8.0F / 16.0F, 0.35F / 16.0F, 3.5F / 16.0F);

    public SulfurRegulatorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.activeTexture("sulfur_regulator", "sulfur_regulator_active"), true, ICON_PLACEMENT);
    }
}
