// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jade;

import com.klikli_dev.theurgy.config.ClientConfig;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHud;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;

/**
 * Decides when Jade's generic rows on apparatus blocks are redundant because Theurgy's own HUD shows them.
 */
public final class ApparatusJadeCoverage {

    private ApparatusJadeCoverage() {
    }

    public static boolean ownInfoShown() {
        var rendering = ClientConfig.get().rendering;
        return rendering.enableApparatusCrosshairHUD.get() || rendering.enableApparatusJadeInfo.get()
                || rendering.enableInWorldHUD.get();
    }

    /**
     * Whether Theurgy should duplicate its own HUD rows inside Jade. By default Theurgy keeps its details in its own
     * HUD and Jade only shows the block name.
     */
    public static boolean jadeInfoEnabled() {
        return ClientConfig.get().rendering.enableApparatusJadeInfo.get();
    }

    public static boolean isApparatus(Accessor<?> accessor) {
        return accessor instanceof BlockAccessor block && ApparatusHud.isApparatusTarget(block.getBlock());
    }

    public static boolean coversFluid(Accessor<?> accessor) {
        return ownInfoShown() && isApparatus(accessor);
    }

    public static boolean coversItems(Accessor<?> accessor) {
        return ownInfoShown() && isApparatus(accessor);
    }

    public static boolean coversMercuryFlux(Accessor<?> accessor) {
        if (accessor instanceof BlockAccessor block) {
            if (block.getBlock() instanceof MercuryFluxBatteryBlock) {
                // Always keep Jade's energy row for battery banks so fill, capacity and block count stay visible.
                return false;
            }
            if (block.getBlock() instanceof MercuryFluxTransporterBlock
                    || block.getBlock() instanceof MercuryFluxReceiverBlock
                    || block.getBlock() instanceof LogisticsMercuryFluxConnectorBlock) {
                // The dedicated infrastructure provider shows buffer, flow, target and reason itself.
                return true;
            }
        }
        return ownInfoShown() && isApparatus(accessor);
    }
}
