// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * Client-free geometry and glow-pulse math for the active {@link FluxCoilBlock} visual effect:
 * a smoothly pulsing blue core glow intensity and jagged cyan electrical arcs dancing around the
 * outer copper windings, adapted from the mercurial item connector's arc style.
 * <p>
 * Authored coordinates are in north-facing model pixels (coil axis along Z, centre at {@code (0, 8, z)},
 * windings spanning {@code z in [-4.3, +4.1]} with outer radius ~5.0 px) and rotated to block-local space
 * to match {@link FluxCoilBlock#FACING}.
 */
public final class FluxCoilEffectGeometry {

    public static final int LAYER_STREAK = 0;
    public static final int LAYER_GLOW = 1;
    public static final int LAYER_COUNT = 2;

    /**
     * x, y, z, u, v, r, g, b, a, nx, ny, nz
     */
    public static final int FLOATS_PER_VERTEX = 12;
    public static final int VERTICES_PER_QUAD = 4;

    public static final int EDGE_ARC = 0x38D4FF;
    public static final int CORE_ARC = 0xEEFDFF;
    public static final int HALO_ARC = 0x5CE6FF;

    private static final int ARC_COUNT = 4;
    private static final double CENTER_Y = 8.0;
    private static final double COIL_MIN_Z = -4.4;
    private static final double COIL_MAX_Z = 4.4;
    private static final double CONTACT_RADIUS = 5.05;
    private static final double ARCH_RADIUS = 5.6;
    private static final double MIN_CLEARANCE_RADIUS = 5.02;

    private FluxCoilEffectGeometry() {
    }

    /**
     * Smooth pulsing glow intensity in {@code [0, 1]} for the blue core glowmask while working.
     */
    public static float glowIntensity(float timeTicks, float activeBlend) {
        float blend = clamp01(activeBlend);
        if (blend <= 0.0001F) {
            return 0.0F;
        }
        double primary = 0.5 + 0.5 * Math.sin(timeTicks * (2.0 * Math.PI / 44.0));
        double shimmer = 0.5 + 0.5 * Math.sin(timeTicks * (2.0 * Math.PI / 13.0) + 1.1);
        float pulse = (float) (0.22 + 0.66 * primary + 0.12 * shimmer);
        return clamp01(pulse * blend);
    }

    public static float flowPhaseSpeed() {
        return 1.0F / 12.0F;
    }

    public static float shapeCycleSpeed() {
        return 1.0F / 3.0F;
    }

    /**
     * Builds the dancing electrical arcs around the coils into {@code mesh}.
     */
    public static void build(Mesh mesh, Direction facing, float activeBlend, float timeTicks,
                             float flowPhase, float shapeCycle, int seed, Vec3 cameraLocal) {
        mesh.reset();
        float fade = clamp01(activeBlend);
        if (fade <= 0.0001F) {
            return;
        }
        mesh.alphaMultiplier = fade;

        int turns = quarterTurns(facing);
        Vec3 cameraModel = toNorthModelPixels(turns, cameraLocal);
        float pulse = glowIntensity(timeTicks, 1.0F);
        float pulseMod = 0.72F + 0.28F * pulse;

        float fringeWidth = 0.88F;
        float coreWidth = 0.28F;
        float fringeAlpha = 0.62F * pulseMod;
        float coreAlpha = 0.96F * pulseMod;
        float jitter = 0.46F;
        float haloSize = 0.85F;
        float haloAlpha = 0.45F * pulseMod;
        float sparkSize = 0.55F;
        float sparkAlpha = 0.90F * pulseMod;

        for (int i = 0; i < ARC_COUNT; i++) {
            int arcCycle = Math.floorMod((int) Math.floor(shapeCycle + i * 0.25F), 10000);
            int sd = (seed * 97 + i * 31) * 1000 + arcCycle;
            mesh.random.setSeed(sd + 7L * 0x9E3779B97F4A7C15L);

            float brightness = 0.65F + 0.35F * mesh.random.nextFloat();

            // Distribute arcs around the 4 quadrants with random jitter so the coils stay lively on all sides.
            double baseAngle = (i * (Math.PI * 0.5)) + (mesh.random.nextDouble() - 0.5) * 1.1;
            double sweepDir = mesh.random.nextBoolean() ? 1.0 : -1.0;
            double sweepAngle = sweepDir * Math.toRadians(55.0 + mesh.random.nextDouble() * 60.0);

            double z0 = COIL_MIN_Z + mesh.random.nextDouble() * (COIL_MAX_Z - COIL_MIN_Z);
            double zSpan = (mesh.random.nextDouble() * 2.0 - 1.0) * 4.2;
            if (Math.abs(zSpan) < 1.6) {
                zSpan = zSpan >= 0 ? 1.8 : -1.8;
            }
            double z1 = clamp(z0 + zSpan, COIL_MIN_Z, COIL_MAX_Z);

            double rMid = ARCH_RADIUS + mesh.random.nextDouble() * 0.35;
            fillCoilPoint(mesh, 0, baseAngle, CONTACT_RADIUS, z0);
            fillCoilPoint(mesh, 1, baseAngle + sweepAngle * 0.33, rMid, z0 + (z1 - z0) * 0.33);
            fillCoilPoint(mesh, 2, baseAngle + sweepAngle * 0.67, rMid, z0 + (z1 - z0) * 0.67);
            fillCoilPoint(mesh, 3, baseAngle + sweepAngle, CONTACT_RADIUS, z1);

            int arcCount = jaggedOutsideCoil(mesh, 4, sd, jitter, mesh.arcX, mesh.arcY, mesh.arcZ);

            ribbon(mesh, LAYER_STREAK, turns, cameraModel, mesh.arcX, mesh.arcY, mesh.arcZ, arcCount,
                    fringeWidth, fringeAlpha * brightness, EDGE_ARC);
            ribbon(mesh, LAYER_STREAK, turns, cameraModel, mesh.arcX, mesh.arcY, mesh.arcZ, arcCount,
                    coreWidth, coreAlpha * brightness, CORE_ARC);

            // Contact halos where the arc meets the windings.
            disc(mesh, LAYER_GLOW, turns, cameraModel,
                    mesh.arcX[0], mesh.arcY[0], mesh.arcZ[0], haloSize, HALO_ARC, haloAlpha * brightness);
            disc(mesh, LAYER_GLOW, turns, cameraModel,
                    mesh.arcX[arcCount - 1], mesh.arcY[arcCount - 1], mesh.arcZ[arcCount - 1],
                    haloSize, HALO_ARC, haloAlpha * brightness);

            // Traveling bright spark along the arc.
            float s = (flowPhase + i * 0.25F) % 1.0F;
            if (s < 0) {
                s += 1.0F;
            }
            float x = Math.min(s, 0.9999F) * (arcCount - 1);
            int index = (int) x;
            float frac = x - index;
            int next = Math.min(index + 1, arcCount - 1);
            double px = mesh.arcX[index] + (mesh.arcX[next] - mesh.arcX[index]) * frac;
            double py = mesh.arcY[index] + (mesh.arcY[next] - mesh.arcY[index]) * frac;
            double pz = mesh.arcZ[index] + (mesh.arcZ[next] - mesh.arcZ[index]) * frac;
            disc(mesh, LAYER_GLOW, turns, cameraModel, px, py, pz, sparkSize, CORE_ARC, sparkAlpha * brightness);
        }
    }

    private static void fillCoilPoint(Mesh mesh, int index, double angle, double radius, double z) {
        mesh.pathInX[index] = radius * Math.sin(angle);
        mesh.pathInY[index] = CENTER_Y + radius * Math.cos(angle);
        mesh.pathInZ[index] = z;
    }

    /**
     * Subdivides the control points into a jagged lightning path and pushes inner points outward if
     * random jitter would dip inside the coil windings.
     */
    private static int jaggedOutsideCoil(Mesh mesh, int inputCount, long seed, float amplitude,
                                         double[] outX, double[] outY, double[] outZ) {
        mesh.random.setSeed(seed);
        double[] px = mesh.pathInX;
        double[] py = mesh.pathInY;
        double[] pz = mesh.pathInZ;
        int segments = inputCount - 1;
        double[] lengths = mesh.segmentLengths;
        double total = 0;
        for (int i = 0; i < segments; i++) {
            double dx = px[i + 1] - px[i];
            double dy = py[i + 1] - py[i];
            double dz = pz[i + 1] - pz[i];
            lengths[i] = Math.sqrt(dx * dx + dy * dy + dz * dz);
            total += lengths[i];
        }
        int n = Math.max(8, (int) Math.round(total / 0.65));
        for (int i = 0; i <= n; i++) {
            double d = total * i / n;
            int k = 0;
            while (k < segments - 1 && d > lengths[k]) {
                d -= lengths[k];
                k++;
            }
            double l = lengths[k] <= 1.0e-9 ? 1.0e-9 : lengths[k];
            double tx = (px[k + 1] - px[k]) / l;
            double ty = (py[k + 1] - py[k]) / l;
            double tz = (pz[k + 1] - pz[k]) / l;
            double bx = px[k] + tx * d;
            double by = py[k] + ty * d;
            double bz = pz[k] + tz * d;

            double ox = mesh.random.nextDouble() * 2.0 - 1.0;
            double oy = mesh.random.nextDouble() * 2.0 - 1.0;
            double oz = mesh.random.nextDouble() * 2.0 - 1.0;
            double dot = ox * tx + oy * ty + oz * tz;
            ox -= tx * dot;
            oy -= ty * dot;
            oz -= tz * dot;

            double envelope = Math.min(1.0, 2.2 * Math.sin(Math.PI * i / n));
            double scale = amplitude * envelope;
            double rx = bx + ox * scale;
            double ry = by + oy * scale;
            double rz = bz + oz * scale;

            if (i > 0 && i < n) {
                double dyCenter = ry - CENTER_Y;
                double radial = Math.hypot(rx, dyCenter);
                if (radial < MIN_CLEARANCE_RADIUS && radial > 1.0e-6) {
                    double push = MIN_CLEARANCE_RADIUS / radial;
                    rx *= push;
                    ry = CENTER_Y + dyCenter * push;
                }
            }
            outX[i] = rx;
            outY[i] = ry;
            outZ[i] = rz;
        }
        return n + 1;
    }

    private static void ribbon(Mesh mesh, int layer, int turns, Vec3 camera,
                               double[] px, double[] py, double[] pz, int count,
                               double width, float alpha, int color) {
        if (count < 2) {
            return;
        }
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        for (int i = 0; i < count; i++) {
            int prev = Math.max(i - 1, 0);
            int next = Math.min(i + 1, count - 1);
            double tx = px[next] - px[prev];
            double ty = py[next] - py[prev];
            double tz = pz[next] - pz[prev];
            double vx = camera.x - px[i];
            double vy = camera.y - py[i];
            double vz = camera.z - pz[i];
            double sx = ty * vz - tz * vy;
            double sy = tz * vx - tx * vz;
            double sz = tx * vy - ty * vx;
            double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (sl < 1.0e-9) {
                sx = 1;
                sy = 0;
                sz = 0;
            } else {
                sx /= sl;
                sy /= sl;
                sz /= sl;
            }
            mesh.sideX[i] = sx * width * 0.5;
            mesh.sideY[i] = sy * width * 0.5;
            mesh.sideZ[i] = sz * width * 0.5;
        }
        for (int i = 0; i < count - 1; i++) {
            int j = i + 1;
            float v0 = i * 0.3F;
            float v1 = j * 0.3F;
            mesh.qp[0] = px[i] - mesh.sideX[i];
            mesh.qp[1] = py[i] - mesh.sideY[i];
            mesh.qp[2] = pz[i] - mesh.sideZ[i];
            mesh.qp[3] = px[i] + mesh.sideX[i];
            mesh.qp[4] = py[i] + mesh.sideY[i];
            mesh.qp[5] = pz[i] + mesh.sideZ[i];
            mesh.qp[6] = px[j] + mesh.sideX[j];
            mesh.qp[7] = py[j] + mesh.sideY[j];
            mesh.qp[8] = pz[j] + mesh.sideZ[j];
            mesh.qp[9] = px[j] - mesh.sideX[j];
            mesh.qp[10] = py[j] - mesh.sideY[j];
            mesh.qp[11] = pz[j] - mesh.sideZ[j];
            mesh.quv[0] = 0; mesh.quv[1] = v0;
            mesh.quv[2] = 1; mesh.quv[3] = v0;
            mesh.quv[4] = 1; mesh.quv[5] = v1;
            mesh.quv[6] = 0; mesh.quv[7] = v1;
            for (int c = 0; c < 4; c++) {
                setColor(mesh, c, r, g, b, alpha);
            }
            emitQuad(mesh, layer, turns);
        }
    }

    private static void disc(Mesh mesh, int layer, int turns, Vec3 camera,
                             double cx, double cy, double cz, float halfSize, int color, float alpha) {
        double vx = camera.x - cx;
        double vy = camera.y - cy;
        double vz = camera.z - cz;
        double vl = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (vl < 1.0e-9) {
            vx = 0;
            vy = 1;
            vz = 0;
        } else {
            vx /= vl;
            vy /= vl;
            vz /= vl;
        }
        double rx = vz;
        double ry = 0;
        double rz = -vx;
        double rl = Math.sqrt(rx * rx + ry * ry + rz * rz);
        if (rl < 1.0e-9) {
            rx = 0;
            ry = 0;
            rz = -1;
            rl = 1;
        }
        rx = rx / rl * halfSize;
        ry = ry / rl * halfSize;
        rz = rz / rl * halfSize;
        double ux = vy * rz - vz * ry;
        double uy = vz * rx - vx * rz;
        double uz = vx * ry - vy * rx;
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        mesh.qp[0] = cx - rx + ux; mesh.qp[1] = cy - ry + uy; mesh.qp[2] = cz - rz + uz;
        mesh.qp[3] = cx - rx - ux; mesh.qp[4] = cy - ry - uy; mesh.qp[5] = cz - rz - uz;
        mesh.qp[6] = cx + rx - ux; mesh.qp[7] = cy + ry - uy; mesh.qp[8] = cz + rz - uz;
        mesh.qp[9] = cx + rx + ux; mesh.qp[10] = cy + ry + uy; mesh.qp[11] = cz + rz + uz;
        mesh.quv[0] = 0; mesh.quv[1] = 0;
        mesh.quv[2] = 0; mesh.quv[3] = 1;
        mesh.quv[4] = 1; mesh.quv[5] = 1;
        mesh.quv[6] = 1; mesh.quv[7] = 0;
        for (int i = 0; i < 4; i++) {
            setColor(mesh, i, r, g, b, alpha);
        }
        emitQuad(mesh, layer, turns);
    }

    private static void setColor(Mesh mesh, int vertex, float r, float g, float b, float a) {
        int offset = vertex * 4;
        mesh.qc[offset] = r;
        mesh.qc[offset + 1] = g;
        mesh.qc[offset + 2] = b;
        mesh.qc[offset + 3] = a;
    }

    private static void emitQuad(Mesh mesh, int layer, int turns) {
        int base = mesh.ensureCapacity(layer, VERTICES_PER_QUAD);
        float[] out = mesh.data[layer];
        int index = base;
        for (int i = 0; i < 4; i++) {
            int p = i * 3;
            int uv = i * 2;
            int c = i * 4;
            double dx = mesh.qp[p] / 16.0;
            double y = mesh.qp[p + 1] / 16.0;
            double dz = mesh.qp[p + 2] / 16.0;
            for (int t = 0; t < turns; t++) {
                double nextDx = -dz;
                double nextDz = dx;
                dx = nextDx;
                dz = nextDz;
            }
            out[index++] = (float) (0.5 + dx);
            out[index++] = (float) y;
            out[index++] = (float) (0.5 + dz);
            out[index++] = mesh.quv[uv];
            out[index++] = mesh.quv[uv + 1];
            out[index++] = mesh.qc[c];
            out[index++] = mesh.qc[c + 1];
            out[index++] = mesh.qc[c + 2];
            out[index++] = mesh.qc[c + 3] * mesh.alphaMultiplier;
            out[index++] = 0.0F;
            out[index++] = 1.0F;
            out[index++] = 0.0F;
        }
        mesh.vertexCounts[layer] = base + FLOATS_PER_VERTEX * VERTICES_PER_QUAD;
    }

    private static int quarterTurns(Direction facing) {
        return switch (facing) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            case WEST -> 3;
            default -> 0;
        };
    }

    private static Vec3 toNorthModelPixels(int turns, Vec3 blockLocal) {
        double dx = blockLocal.x - 0.5;
        double dz = blockLocal.z - 0.5;
        int inverseTurns = (4 - turns) & 3;
        for (int t = 0; t < inverseTurns; t++) {
            double nextDx = -dz;
            double nextDz = dx;
            dx = nextDx;
            dz = nextDz;
        }
        return new Vec3(dx * 16.0, blockLocal.y * 16.0, dz * 16.0);
    }

    private static float clamp01(float value) {
        return value < 0 ? 0 : Math.min(value, 1);
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Reusable vertex buffers for one flux coil arc mesh.
     */
    public static final class Mesh {
        public static final int INITIAL_VERTICES = 64;
        private static final int SCRATCH_POINTS = 256;

        private final float[][] data = new float[LAYER_COUNT][];
        private final int[] vertexCounts = new int[LAYER_COUNT];
        private float alphaMultiplier = 1.0F;
        private final Random random = new Random();
        private final double[] pathInX = new double[SCRATCH_POINTS];
        private final double[] pathInY = new double[SCRATCH_POINTS];
        private final double[] pathInZ = new double[SCRATCH_POINTS];
        private final double[] segmentLengths = new double[SCRATCH_POINTS];
        private final double[] arcX = new double[SCRATCH_POINTS];
        private final double[] arcY = new double[SCRATCH_POINTS];
        private final double[] arcZ = new double[SCRATCH_POINTS];
        private final double[] sideX = new double[SCRATCH_POINTS];
        private final double[] sideY = new double[SCRATCH_POINTS];
        private final double[] sideZ = new double[SCRATCH_POINTS];
        private final double[] qp = new double[12];
        private final float[] quv = new float[8];
        private final float[] qc = new float[16];

        public Mesh() {
            for (int layer = 0; layer < LAYER_COUNT; layer++) {
                this.data[layer] = new float[INITIAL_VERTICES * FLOATS_PER_VERTEX];
            }
        }

        public void reset() {
            for (int layer = 0; layer < LAYER_COUNT; layer++) {
                this.vertexCounts[layer] = 0;
            }
            this.alphaMultiplier = 1.0F;
        }

        private int ensureCapacity(int layer, int verticesToAdd) {
            int floatCount = this.vertexCounts[layer];
            int needed = floatCount + verticesToAdd * FLOATS_PER_VERTEX;
            float[] layerData = this.data[layer];
            if (needed > layerData.length) {
                int newLength = Math.max(needed, layerData.length * 2);
                float[] grown = new float[newLength];
                System.arraycopy(layerData, 0, grown, 0, floatCount);
                this.data[layer] = grown;
            }
            return floatCount;
        }

        public int vertexCount(int layer) {
            return this.vertexCounts[layer] / FLOATS_PER_VERTEX;
        }

        public int quadCount(int layer) {
            return this.vertexCount(layer) / VERTICES_PER_QUAD;
        }

        public float[] vertices(int layer) {
            return this.data[layer];
        }
    }
}
