// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pulley;

import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltGeometry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.function.Function;

/**
 * The render bounding box of a pulley, in world space: its unit cube plus every belt starting at it. Common code, so
 * the server can test it; the client renderer calls it directly.
 * <p>
 * The frustum test that consumes this box works in world space, so the wheel centres must be world space too. A
 * relative centre would put the belt box near the world origin instead of at the belt.
 */
public final class PulleyBounds {

    private PulleyBounds() {
    }

    /**
     * Centre of the wheel in a pulley's block, in world space.
     */
    public static Vec3 worldCentre(BlockPos pos) {
        return Vec3.atLowerCornerOf(pos).add(0.5, 0.5, 0.5);
    }

    /**
     * @return the unit cube at {@code pos} unioned with, for every belt in {@code belts}, the belt box around its
     * world-space wheel centres about the axis {@code axisOf} gives for it and both of its endpoint cubes: a belt's
     * strands stop a strand radius short of the far pulley's block edge, so the far block needs its own cube
     */
    public static AABB renderBounds(BlockPos pos, Collection<Belt> belts, Function<Belt, Vec3> axisOf) {
        AABB box = new AABB(pos);
        for (Belt belt : belts) {
            Vec3 centreA = worldCentre(belt.first());
            Vec3 centreB = worldCentre(belt.second());
            AABB beltBox = BeltGeometry.bounds(centreA, centreB, axisOf.apply(belt));
            box = union(box, new AABB(belt.first()));
            box = union(box, new AABB(belt.second()));
            box = union(box, beltBox);
        }
        return box;
    }

    /**
     * Extends a pulley's render box by the host block one block towards its host. The crank and pulley axle parts reach
     * into the host's block, so culling must keep them when the host is near the screen edge.
     */
    public static AABB extendTowardsHost(AABB box, BlockPos pos, Direction facing) {
        return union(box, new AABB(pos.relative(facing)));
    }

    private static AABB union(AABB a, AABB b) {
        return new AABB(
                Math.min(a.minX, b.minX), Math.min(a.minY, b.minY), Math.min(a.minZ, b.minZ),
                Math.max(a.maxX, b.maxX), Math.max(a.maxY, b.maxY), Math.max(a.maxZ, b.maxZ));
    }
}
