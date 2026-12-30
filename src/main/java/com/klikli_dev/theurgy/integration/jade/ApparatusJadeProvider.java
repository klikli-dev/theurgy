// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jade;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHud;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import net.minecraft.resources.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * Shows crosshair HUD rows inside Jade when {@code enableApparatusJadeInfo} is enabled. The snapshot already contains
 * all apparatus and wire endpoint details, so no dedicated Jade providers are needed.
 */
public class ApparatusJadeProvider implements IBlockComponentProvider {

    public static final Identifier ID = Theurgy.loc("apparatus");
    public static final ApparatusJadeProvider INSTANCE = new ApparatusJadeProvider();

    @Override
    public Identifier getUid() {
        return ID;
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (!ApparatusJadeCoverage.jadeInfoEnabled() || !ApparatusHud.isApparatusTarget(accessor.getBlock())) {
            return;
        }
        ApparatusHudSnapshot snapshot = ApparatusHud.get().getSnapshotFor(accessor.getPosition());
        if (snapshot.isEmpty()) {
            return;
        }
        ApparatusJadeRows.add(tooltip, ApparatusHud.buildRows(snapshot, accessor.getLevel(), accessor.getPosition(), false));
    }
}
