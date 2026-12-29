// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryflux;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.Map;

/**
 * Shared client-free geometry of mercury flux transporters. The geo model puts the origin at the bottom centre of the
 * block, with y up; GeckoLib bakes the Bedrock geometry with x mirrored, so all model-space coordinates used here are
 * already in GeckoLib's model space. The rotation maps the model's +Y axis to the block's facing and turns about the
 * block centre, so the model stays inside its block for all six facings.
 */
public final class MercuryFluxTransporterGeometry {

    /**
     * Top of the wire terminal knob in model pixels, where wires end on the emitter.
     */
    public static final Vec3 WIRE_TERMINAL_MODEL_PX = new Vec3(0.0, 2.9, -3.45);
    /**
     * Rotation pivot in model pixels: the block centre (y = 8 px), which corresponds to {@code (0, 0.5, 0)} after
     * GeckoLib moved the model origin to the bottom centre.
     */
    public static final Vec3 MODEL_PIVOT_PX = new Vec3(0.0, 8.0, 0.0);

    private static final Map<Direction, Quaternionf> ROTATIONS = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.values()) {
            ROTATIONS.put(facing, computeRotation(facing));
        }
    }

    private MercuryFluxTransporterGeometry() {
    }

    private static Quaternionf computeRotation(Direction facing) {
        if (facing == Direction.UP) {
            return new Quaternionf();
        }
        if (facing == Direction.DOWN) {
            return new Quaternionf().rotationX((float) Math.PI);
        }
        //Horizontal facing: map model +Y (emit direction) to facing and model +Z to world up, so the wire knob on
        //the -Z side points down and the base sits on top of the support.
        Vector3f y = new Vector3f(facing.getStepX(), facing.getStepY(), facing.getStepZ());
        Vector3f z = new Vector3f(0.0F, 1.0F, 0.0F);
        Vector3f x = new Vector3f(y).cross(z);
        Matrix3f basis = new Matrix3f().set(x, y, z);
        return new Quaternionf().setFromNormalized(basis);
    }

    /**
     * Rotation from the authored upwards-facing model to the given facing, about the block centre.
     */
    public static Quaternionf rotationFor(Direction facing) {
        return new Quaternionf(ROTATIONS.get(facing));
    }

    /**
     * Converts a model-space point in pixels to block-local coordinates (relative to the block's min corner).
     */
    public static Vec3 toBlockLocal(Direction facing, Vec3 modelPx) {
        Vector3f point = new Vector3f(
                (float) (modelPx.x / 16.0),
                (float) ((modelPx.y - MODEL_PIVOT_PX.y) / 16.0),
                (float) (modelPx.z / 16.0)
        );
        ROTATIONS.get(facing).transform(point);
        point.add(0.5F, 0.5F, 0.5F);
        return new Vec3(point.x, point.y, point.z);
    }

    public static Vec3 toBlockLocal(Direction facing, double modelX, double modelY, double modelZ) {
        return toBlockLocal(facing, new Vec3(modelX, modelY, modelZ));
    }

    public static Vec3 wireTerminalLocal(Direction facing) {
        return toBlockLocal(facing, WIRE_TERMINAL_MODEL_PX);
    }

    public static Vec3 wireTerminalWorld(BlockPos pos, BlockState state) {
        return Vec3.atLowerCornerOf(pos).add(wireTerminalLocal(facingOf(state)));
    }

    public static Direction facingOf(BlockState state) {
        return state.hasProperty(DirectionalBlock.FACING)
                ? state.getValue(DirectionalBlock.FACING)
                : Direction.UP;
    }

    /**
     * @return the fixed block pivot used for stable server-side line of sight (the block centre).
     */
    public static Vec3 pivotWorld(BlockPos pos) {
        return Vec3.atCenterOf(pos);
    }

    /**
     * Builds a block-space outline for an axis-aligned box given in model pixels, rotated with the facing.
     */
    public static VoxelShape shapeFor(Direction facing, double minX, double minY, double minZ,
                                      double maxX, double maxY, double maxZ) {
        double shapeMinX = Double.POSITIVE_INFINITY;
        double shapeMinY = Double.POSITIVE_INFINITY;
        double shapeMinZ = Double.POSITIVE_INFINITY;
        double shapeMaxX = Double.NEGATIVE_INFINITY;
        double shapeMaxY = Double.NEGATIVE_INFINITY;
        double shapeMaxZ = Double.NEGATIVE_INFINITY;
        double[] xs = {minX, maxX};
        double[] ys = {minY, maxY};
        double[] zs = {minZ, maxZ};
        for (double x : xs) {
            for (double y : ys) {
                for (double z : zs) {
                    Vec3 point = toBlockLocal(facing, x, y, z);
                    shapeMinX = Math.min(shapeMinX, point.x);
                    shapeMinY = Math.min(shapeMinY, point.y);
                    shapeMinZ = Math.min(shapeMinZ, point.z);
                    shapeMaxX = Math.max(shapeMaxX, point.x);
                    shapeMaxY = Math.max(shapeMaxY, point.y);
                    shapeMaxZ = Math.max(shapeMaxZ, point.z);
                }
            }
        }
        return Block.box(shapeMinX * 16.0, shapeMinY * 16.0, shapeMinZ * 16.0,
                shapeMaxX * 16.0, shapeMaxY * 16.0, shapeMaxZ * 16.0);
    }
}
