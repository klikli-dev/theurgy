// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux.render;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side endpoints of a mercury flux beam. The beam leaves the real, rotated crystal tip of a relay, or the
 * fixed crystal tip of an emitter, and ends at the receiver lens of a relay target when it is receiving.
 */
public final class MercuryFluxTransporterBeamVisuals {

    private MercuryFluxTransporterBeamVisuals() {
    }

    public static Vec3 originWorld(MercuryFluxTransporterBlockEntity transporter, double timeSeconds) {
        return transporter.getClientBeamOriginWorld(timeSeconds);
    }

    public static Vec3 targetWorld(Level level, BlockPos targetPos, double timeSeconds) {
        if (level != null && level.hasChunkAt(targetPos)
                && level.getBlockEntity(targetPos) instanceof MercuryFluxTransporterBlockEntity targetTransporter) {
            Vec3 point = targetTransporter.getClientBeamTargetPoint(timeSeconds);
            if (point != null) {
                return point;
            }
        }
        return Vec3.atCenterOf(targetPos);
    }
}
