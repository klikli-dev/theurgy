// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * Client-free geometry anchors of the excitation coil model. The model faces north; horizontal facing rotates it
 * clockwise around the block centre by quarter turns, matching the blockstate/GeckoLib rotation.
 */
public final class ExcitationCoilGeometry {

    /**
     * Shard centre in model pixels (shard bone pivot 0,3.6,-6.65).
     */
    public static final Vec3 SHARD_MODEL_PX = new Vec3(0.0, 5.6, -6.65);

    /**
     * Crystal tip in model pixels (crystal pivot 0,9.5,0, tip up to y 15.25).
     */
    public static final Vec3 CRYSTAL_TIP_MODEL_PX = new Vec3(0.0, 15.1, 0.0);

    private ExcitationCoilGeometry() {
    }

    /**
     * Converts a model pixel point to block-local coordinates relative to the block min corner.
     */
    public static Vec3 toBlockLocal(Direction facing, Vec3 modelPx) {
        double x = 0.5 + modelPx.x / 16.0;
        double y = modelPx.y / 16.0;
        double z = 0.5 + modelPx.z / 16.0;
        int turns = switch (facing) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
        double dx = x - 0.5;
        double dz = z - 0.5;
        for (int i = 0; i < turns; i++) {
            // Minecraft y rotation: north (-Z) turns clockwise (viewed from above) to east (+X).
            double nextDx = -dz;
            double nextDz = dx;
            dx = nextDx;
            dz = nextDz;
        }
        return new Vec3(0.5 + dx, y, 0.5 + dz);
    }

    public static Vec3 shardLocal(Direction facing) {
        return toBlockLocal(facing, SHARD_MODEL_PX);
    }

    public static Vec3 crystalTipLocal(Direction facing) {
        return toBlockLocal(facing, CRYSTAL_TIP_MODEL_PX);
    }

    public static Vec3 targetLocal(Vec3 blockOrigin, BlockPos targetPos) {
        return Vec3.atCenterOf(targetPos).subtract(blockOrigin);
    }
}
