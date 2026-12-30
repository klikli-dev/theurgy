// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client-free outline geometry of the mercury flux receiver. The model is authored standing on the machine face with
 * its base at y = 0; the head turns about the block centre (model y = 8 px) and the lens sits at that same pivot, so
 * the incoming beam always ends at the block centre and never moves when the head turns.
 */
public final class MercuryFluxReceiverGeometry {

    /**
     * Distance from the aim pivot (block centre) to the lens centre. The lens is centred on the pivot, so the beam
     * ends exactly at the block centre.
     */
    public static final double LENS_DISTANCE_PX = 0.0;

    private static final double MODEL_MIN_X = -3.5;
    private static final double MODEL_MIN_Y = 0.0;
    private static final double MODEL_MIN_Z = -3.5;
    private static final double MODEL_MAX_X = 3.5;
    private static final double MODEL_MAX_Y = 10.2;
    private static final double MODEL_MAX_Z = 3.5;

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.values()) {
            SHAPES.put(facing, MercuryFluxTransporterGeometry.shapeFor(facing,
                    MODEL_MIN_X, MODEL_MIN_Y, MODEL_MIN_Z, MODEL_MAX_X, MODEL_MAX_Y, MODEL_MAX_Z));
        }
    }

    private MercuryFluxReceiverGeometry() {
    }

    public static VoxelShape shapeFor(Direction facing) {
        return SHAPES.get(facing);
    }

    public static Vec3 lensLocal(Direction facing, Quaternionf headOrientation) {
        return MercuryFluxAim.tipLocal(facing, headOrientation, LENS_DISTANCE_PX);
    }

    public static Vec3 lensWorld(BlockPos pos, Direction facing, Quaternionf headOrientation) {
        return Vec3.atLowerCornerOf(pos).add(lensLocal(facing, headOrientation));
    }

    public static Direction facingOf(BlockState state) {
        return MercuryFluxTransporterGeometry.facingOf(state);
    }
}
