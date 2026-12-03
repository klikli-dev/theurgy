// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render;

import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.client.model.geom.ModelLayerLocation;

public class TheurgyModelLayers {
    public static ModelLayerLocation DIGESTION_VAT_BASE = new ModelLayerLocation(Theurgy.loc("digestion_vat_base"), "main");
    public static ModelLayerLocation DIGESTION_VAT_SIDES = new ModelLayerLocation(Theurgy.loc("digestion_vat_sides"), "main");
    public static ModelLayerLocation STEAM_ENGINE = new ModelLayerLocation(Theurgy.loc("steam_engine"), "main");
    public static ModelLayerLocation MERCURIAL_ENGINE = new ModelLayerLocation(Theurgy.loc("mercurial_engine"), "main");
}
