// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client-free outline geometry of the mercury flux relay. The outline covers the fixed base and the central head
 * mount for every facing; the rotating head and receiver may swing beyond it.
 */
public final class MercuryFluxRelayGeometry {

    public static final double HEAD_TIP_DISTANCE_PX = 7.4;
    public static final double RECEIVER_LENS_DISTANCE_PX = 7.5;

    private static final double MODEL_MIN_X = -3.1;
    private static final double MODEL_MIN_Y = 0.0;
    private static final double MODEL_MIN_Z = -3.1;
    private static final double MODEL_MAX_X = 3.1;
    private static final double MODEL_MAX_Y = 13.2;
    private static final double MODEL_MAX_Z = 3.1;

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.values()) {
            SHAPES.put(facing, MercuryFluxTransporterGeometry.shapeFor(facing,
                    MODEL_MIN_X, MODEL_MIN_Y, MODEL_MIN_Z, MODEL_MAX_X, MODEL_MAX_Y, MODEL_MAX_Z));
        }
    }

    private MercuryFluxRelayGeometry() {
    }

    public static VoxelShape shapeFor(Direction facing) {
        return SHAPES.get(facing);
    }
}
