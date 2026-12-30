// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client-free geometry of the mercury flux emitter: model facing rotation, beam origin, wire attachment and block
 * outline. The model is authored standing on the floor and emitting upwards; the rotation maps the model up axis to
 * the block's facing and always turns about the block centre, so the emitter stays in its block for all six facings.
 * <p>
 * Coordinates of the geo model put the origin at the bottom centre of the block, with y up. A model point
 * {@code (mx, my, mz)} in pixels therefore lands at {@code (0.5 + mx/16, my/16, 0.5 + mz/16)} in block-local space
 * before rotation.
 */
public final class MercuryFluxEmitterGeometry {

    /**
     * Beam origin in model pixels: the crystal tip, just above the crystal bone.
     */
    public static final Vec3 BEAM_ORIGIN_MODEL_PX = new Vec3(0.0, 11.7, 0.0);
    /**
     * Top of the wire terminal knob in model pixels, where wires end on the emitter.
     */
    public static final Vec3 WIRE_TERMINAL_MODEL_PX = MercuryFluxTransporterGeometry.WIRE_TERMINAL_MODEL_PX;
    /**
     * Rotation pivot in model pixels: the block centre.
     */
    public static final Vec3 MODEL_PIVOT_PX = MercuryFluxTransporterGeometry.MODEL_PIVOT_PX;
    /**
     * Distance in model pixels from the block-centre aim pivot to the crystal tip, where the aimed beam leaves.
     */
    public static final double AIMED_TIP_DISTANCE_PX = BEAM_ORIGIN_MODEL_PX.y - MODEL_PIVOT_PX.y;

    private static final double MODEL_MIN_X = -4.75;
    private static final double MODEL_MIN_Y = 0.0;
    private static final double MODEL_MIN_Z = -4.0;
    private static final double MODEL_MAX_X = 4.75;
    private static final double MODEL_MAX_Y = 11.6;
    private static final double MODEL_MAX_Z = 4.95;

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.values()) {
            SHAPES.put(facing, MercuryFluxTransporterGeometry.shapeFor(facing,
                    MODEL_MIN_X, MODEL_MIN_Y, MODEL_MIN_Z, MODEL_MAX_X, MODEL_MAX_Y, MODEL_MAX_Z));
        }
    }

    private MercuryFluxEmitterGeometry() {
    }

    /**
     * Rotation from the authored upwards-facing model to the given facing, about the block centre.
     */
    public static Quaternionf rotationFor(Direction facing) {
        return MercuryFluxTransporterGeometry.rotationFor(facing);
    }

    /**
     * Converts a model point in pixels to block-local coordinates (relative to the block's min corner).
     */
    public static Vec3 toBlockLocal(Direction facing, double modelX, double modelY, double modelZ) {
        return MercuryFluxTransporterGeometry.toBlockLocal(facing, modelX, modelY, modelZ);
    }

    public static Vec3 toBlockLocal(Direction facing, Vec3 modelPx) {
        return MercuryFluxTransporterGeometry.toBlockLocal(facing, modelPx);
    }

    public static Vec3 beamOriginLocal(Direction facing) {
        return toBlockLocal(facing, BEAM_ORIGIN_MODEL_PX);
    }

    public static Vec3 wireTerminalLocal(Direction facing) {
        return MercuryFluxTransporterGeometry.wireTerminalLocal(facing);
    }

    public static Vec3 beamOriginWorld(Level level, BlockPos pos, BlockState state) {
        return Vec3.atLowerCornerOf(pos).add(beamOriginLocal(facingOf(state)));
    }

    public static Vec3 wireTerminalWorld(BlockPos pos, BlockState state) {
        return MercuryFluxTransporterGeometry.wireTerminalWorld(pos, state);
    }

    public static Direction facingOf(BlockState state) {
        return MercuryFluxTransporterGeometry.facingOf(state);
    }

    public static VoxelShape shapeFor(Direction facing) {
        return SHAPES.get(facing);
    }
}
