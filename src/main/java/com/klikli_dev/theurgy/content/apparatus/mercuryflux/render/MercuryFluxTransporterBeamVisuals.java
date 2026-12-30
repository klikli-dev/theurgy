// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux.render;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamEndpoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side endpoints of a mercury flux beam. The beam leaves the real, rotated crystal tip of a relay, or the
 * fixed crystal tip of a transmitter, and ends at the receiver lens of a relay or flux receiver target.
 */
public final class MercuryFluxTransporterBeamVisuals {

    private MercuryFluxTransporterBeamVisuals() {
    }

    public static Vec3 originWorld(MercuryFluxTransporterBlockEntity transporter, double timeSeconds) {
        return transporter.getClientBeamOriginWorld(timeSeconds);
    }

    public static Vec3 targetWorld(Level level, BlockPos targetPos, double timeSeconds) {
        if (level != null && level.hasChunkAt(targetPos)
                && level.getBlockEntity(targetPos) instanceof MercuryFluxBeamEndpoint targetEndpoint) {
            Vec3 point = targetEndpoint.getClientBeamTargetPoint(timeSeconds);
            if (point != null) {
                return point;
            }
        }
        return Vec3.atCenterOf(targetPos);
    }
}
