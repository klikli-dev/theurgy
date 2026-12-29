// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Cheap line-of-sight check for a mercury flux beam. It walks the block grid with a DDA, never loads chunks and
 * ignores the source and target blocks themselves. Unloaded intermediate chunks count as blocked, so an unloaded
 * emitter partner can never be forced to load by a beam.
 */
public final class MercuryFluxBeamLineOfSight {

    private MercuryFluxBeamLineOfSight() {
    }

    public static boolean isClear(Level level, BlockPos sourcePos, BlockPos targetPos, Vec3 start, Vec3 end) {
        Vec3 delta = end.subtract(start);
        double distance = delta.length();
        if (distance < 1.0e-6) {
            return true;
        }
        Vec3 dir = delta.scale(1.0 / distance);

        int x = (int) Math.floor(start.x);
        int y = (int) Math.floor(start.y);
        int z = (int) Math.floor(start.z);

        int stepX = dir.x > 0 ? 1 : (dir.x < 0 ? -1 : 0);
        int stepY = dir.y > 0 ? 1 : (dir.y < 0 ? -1 : 0);
        int stepZ = dir.z > 0 ? 1 : (dir.z < 0 ? -1 : 0);

        double tDeltaX = stepX == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dir.x);
        double tDeltaY = stepY == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dir.y);
        double tDeltaZ = stepZ == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dir.z);

        double tMaxX = stepX == 0 ? Double.POSITIVE_INFINITY : (stepX > 0 ? (x + 1 - start.x) : (start.x - x)) * tDeltaX;
        double tMaxY = stepY == 0 ? Double.POSITIVE_INFINITY : (stepY > 0 ? (y + 1 - start.y) : (start.y - y)) * tDeltaY;
        double tMaxZ = stepZ == 0 ? Double.POSITIVE_INFINITY : (stepZ > 0 ? (z + 1 - start.z) : (start.z - z)) * tDeltaZ;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        //Guard against numerical corner cases: at most distance / 1 block + a few boundary crossings.
        int maxSteps = (int) Math.ceil(distance * 3.0) + 6;
        for (int step = 0; step < maxSteps; step++) {
            double nextT = Math.min(tMaxX, Math.min(tMaxY, tMaxZ));
            if (nextT > distance) {
                return true;
            }
            if (tMaxX <= tMaxY && tMaxX <= tMaxZ) {
                x += stepX;
                tMaxX += tDeltaX;
            } else if (tMaxY <= tMaxZ) {
                y += stepY;
                tMaxY += tDeltaY;
            } else {
                z += stepZ;
                tMaxZ += tDeltaZ;
            }

            pos.set(x, y, z);
            if (pos.equals(sourcePos) || pos.equals(targetPos)) {
                continue;
            }
            if (!level.hasChunkAt(pos)) {
                return false;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            if (!state.getCollisionShape(level, pos).isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
