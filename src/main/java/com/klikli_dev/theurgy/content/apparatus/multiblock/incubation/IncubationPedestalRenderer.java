// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGlassLayer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.Identifier;

/**
 * Renders the pedestal of the incubation apparatus: the static body with its glass overlay and the active glowmask.
 * The glass chamber on top is rendered by {@link IncubationChamberRenderer}.
 */
public class IncubationPedestalRenderer extends ApparatusGeoBlockRenderer<IncubationPedestalBlockEntity> {

    private static final Identifier GLASS_TEXTURE = Theurgy.loc("textures/block/incubation_chamber_glass.png");

    public IncubationPedestalRenderer(BlockEntityRendererProvider.Context context) {
        super(context, ApparatusGeoModel.sharedTexture("incubation_pedestal", "incubation_chamber", "incubation_chamber_active", false),
                be -> be.getBlockState().getValue(IncubationPedestalBlock.ACTIVE), true, false, false);
        this.withRenderLayer(new ApparatusGlassLayer<>(this, GLASS_TEXTURE));
    }
}
