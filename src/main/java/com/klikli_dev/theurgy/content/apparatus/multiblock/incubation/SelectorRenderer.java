// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Shared renderer for the salt and mercury selectors: the single {@code selector} model with one texture and no glow,
 * and the selected principle's item icon flat on its black panel.
 */
public abstract class SelectorRenderer<T extends RegulatorBlockEntity<?>> extends RegulatorRenderer<T> {

    /** Placement for the selector black panel (x/y 5..11 px, surface z=3.4 px). */
    public static final PrincipleIconRenderer.Placement ICON_PLACEMENT =
            new PrincipleIconRenderer.Placement(0.5F, 8.0F / 16.0F, 3.3F / 16.0F, 5.5F / 16.0F);

    protected SelectorRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.single("selector"), false, ICON_PLACEMENT);
    }
}
