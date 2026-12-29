// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logistics;

import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * Client-free geometry of the logistics connectors and their floating terminals.
 * <p>
 * Models are authored for {@code facing=up} in model pixels with the block centre at (8, 8, 8). For any other facing
 * they are rotated around the block centre with the same rotation as the block state model, so on-axis points reduce
 * to {@code blockCentre + facingNormal * (y - 8) / 16}.
 */
public final class LogisticsConnectorGeometry {

    /**
     * Terminal centre in model pixels for the standard terminal position.
     */
    public static final double TERMINAL_Y_FAR = 13.6;
    /**
     * Terminal centre in model pixels for item connectors in {@code takes_out} direction (between the claws).
     */
    public static final double TERMINAL_Y_CLAWS = 10.2;

    private static final Basis UP = new Basis(1, 0, 0, 0, 1, 0, 0, 0, 1);
    private static final Basis DOWN = new Basis(1, 0, 0, 0, -1, 0, 0, 0, -1);
    private static final Basis NORTH = horizontalBasis(Direction.NORTH);
    private static final Basis SOUTH = horizontalBasis(Direction.SOUTH);
    private static final Basis WEST = horizontalBasis(Direction.WEST);
    private static final Basis EAST = horizontalBasis(Direction.EAST);

    private LogisticsConnectorGeometry() {
    }

    private static Basis horizontalBasis(Direction facing) {
        // Model +Y maps to the facing normal, model +Z maps to world up, model +X completes the basis.
        double yx = facing.getStepX();
        double yy = facing.getStepY();
        double yz = facing.getStepZ();
        double zx = 0;
        double zy = 1;
        double zz = 0;
        // x = y cross z
        double xx = yy * zz - yz * zy;
        double xy = yz * zx - yx * zz;
        double xz = yx * zy - yy * zx;
        return new Basis(xx, xy, xz, yx, yy, yz, zx, zy, zz);
    }

    public static Basis basis(Direction facing) {
        return switch (facing) {
            case UP -> UP;
            case DOWN -> DOWN;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }

    /**
     * Terminal centre in model pixels along the connector axis.
     */
    public static double terminalY(LogisticsConnectorKind kind, LogisticsConnectorDirection direction) {
        return kind == LogisticsConnectorKind.ITEM && direction == LogisticsConnectorDirection.TAKES_OUT
                ? TERMINAL_Y_CLAWS
                : TERMINAL_Y_FAR;
    }

    /**
     * Converts a point in model pixels (base orientation, facing up) to block-local coordinates relative to the min
     * corner, rotated to the given facing.
     */
    public static Vec3 toBlockLocal(Direction facing, double xPx, double yPx, double zPx) {
        Basis b = basis(facing);
        return b.toBlockLocal(xPx, yPx, zPx);
    }

    public static Vec3 terminalCenterLocal(Direction facing, LogisticsConnectorKind kind, LogisticsConnectorDirection direction) {
        return toBlockLocal(facing, 8.0, terminalY(kind, direction), 8.0);
    }

    public static Vec3 wireAttachmentLocal(Direction facing, LogisticsConnectorKind kind, LogisticsConnectorDirection direction) {
        return terminalCenterLocal(facing, kind, direction);
    }

    /**
     * Orthonormal basis mapping base-orientation coordinates around the block centre to block-local coordinates.
     */
    public static final class Basis {
        private final double xx, xy, xz;
        private final double yx, yy, yz;
        private final double zx, zy, zz;

        private Basis(double xx, double xy, double xz, double yx, double yy, double yz, double zx, double zy, double zz) {
            this.xx = xx;
            this.xy = xy;
            this.xz = xz;
            this.yx = yx;
            this.yy = yy;
            this.yz = yz;
            this.zx = zx;
            this.zy = zy;
            this.zz = zz;
        }

        public double localX(double xPx, double yPx, double zPx) {
            double rx = (xPx - 8.0) / 16.0;
            double ry = (yPx - 8.0) / 16.0;
            double rz = (zPx - 8.0) / 16.0;
            return 0.5 + rx * this.xx + ry * this.yx + rz * this.zx;
        }

        public double localY(double xPx, double yPx, double zPx) {
            double rx = (xPx - 8.0) / 16.0;
            double ry = (yPx - 8.0) / 16.0;
            double rz = (zPx - 8.0) / 16.0;
            return 0.5 + rx * this.xy + ry * this.yy + rz * this.zy;
        }

        public double localZ(double xPx, double yPx, double zPx) {
            double rx = (xPx - 8.0) / 16.0;
            double ry = (yPx - 8.0) / 16.0;
            double rz = (zPx - 8.0) / 16.0;
            return 0.5 + rx * this.xz + ry * this.yz + rz * this.zz;
        }

        public Vec3 toBlockLocal(double xPx, double yPx, double zPx) {
            return new Vec3(this.localX(xPx, yPx, zPx), this.localY(xPx, yPx, zPx), this.localZ(xPx, yPx, zPx));
        }

        /**
         * Inverse of {@link #toBlockLocal(double, double, double)}, returning base-orientation model pixels.
         */
        public Vec3 toBasePixels(Vec3 blockLocal) {
            double lx = (blockLocal.x - 0.5) * 16.0;
            double ly = (blockLocal.y - 0.5) * 16.0;
            double lz = (blockLocal.z - 0.5) * 16.0;
            double bx = lx * this.xx + ly * this.xy + lz * this.xz;
            double by = lx * this.yx + ly * this.yy + lz * this.yz;
            double bz = lx * this.zx + ly * this.zy + lz * this.zz;
            return new Vec3(8.0 + bx, 8.0 + by, 8.0 + bz);
        }

        /**
         * Transforms a direction vector in base orientation model pixels to block-local blocks.
         */
        public Vec3 directionToLocal(double dxPx, double dyPx, double dzPx) {
            double x = dxPx / 16.0;
            double y = dyPx / 16.0;
            double z = dzPx / 16.0;
            return new Vec3(
                    x * this.xx + y * this.yx + z * this.zx,
                    x * this.xy + y * this.yy + z * this.zy,
                    x * this.xz + y * this.yz + z * this.zz);
        }
    }
}
