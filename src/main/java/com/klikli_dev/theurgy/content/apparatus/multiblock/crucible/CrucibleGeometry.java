// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.crucible;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * Client-free geometry anchors of the Crucible model. The model faces north; horizontal facing rotates it
 * clockwise around the block centre by quarter turns, matching the blockstate/GeckoLib rotation.
 */
public final class CrucibleGeometry {

    /**
     * Bottom of the fully swollen spout bead in model pixels (origin at block centre, floor), facing north.
     */
    public static final Vec3 DRIP_MODEL_PX = new Vec3(0.0, 11.79, -7.35);

    private CrucibleGeometry() {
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

    /**
     * @return block-local origin of a drop leaving the spout for the given horizontal facing
     */
    public static Vec3 dripLocal(Direction facing) {
        return toBlockLocal(facing, DRIP_MODEL_PX);
    }
}
