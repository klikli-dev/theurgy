// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logistics;

import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

/**
 * Client-free geometry of the connector energy effects. Mirrors {@code EFFECT_SPEC.md}: item connectors draw four
 * jagged amber arcs from terminal to crystal tip (or back) with sparks, fluid connectors a sea-green strand with
 * bulges and droplets, and the flux connector a neutral cyan/violet beam with mirrored pulses and two ribbons.
 * <p>
 * All authored coordinates are in model pixels for the {@code facing=up} orientation and are rotated around the block
 * centre like the block state model. The output is written into a reusable {@link Mesh} with one vertex array per
 * effect texture, avoiding per-frame object allocations in the renderer. The geometry is deterministic for a given
 * time/phase/seed/camera input and can be unit-tested without a renderer.
 */
public final class LogisticsConnectorEffectGeometry {

    public static final int LAYER_STREAK = 0;
    public static final int LAYER_STRAND = 1;
    public static final int LAYER_DROPLET = 2;
    public static final int LAYER_GLOW = 3;
    public static final int LAYER_COUNT = 4;

    /**
     * x, y, z, u, v, r, g, b, a, nx, ny, nz
     */
    public static final int FLOATS_PER_VERTEX = 12;
    public static final int VERTICES_PER_QUAD = 4;

    public static final int EDGE_ITEM = 0xFF9A2E;
    public static final int CORE_ITEM = 0xFFF1C9;
    public static final int EDGE_FLUID = 0x46E8B4;
    public static final int CORE_FLUID = 0xDDFFF2;
    public static final int EDGE_FLUX = 0x78E8FF;
    public static final int CORE_FLUX = 0xE8FCFF;
    public static final int VIOLET_FLUX = 0xB88CFF;

    private static final double TERMINAL_Y = 13.6;
    private static final double CLAW_TERMINAL_Y = 10.2;
    private static final double[] YAWS = {45, 135, -135, -45};
    private static final double[][] CREEP = {{0.9, 8.75}, {3.45, 6.95}, {4.25, 4.9}, {3.2, 2.95}};

    public enum EffectKind {
        ITEM_IN,
        ITEM_OUT,
        FLUID_IN,
        FLUID_OUT,
        FLUX
    }

    private LogisticsConnectorEffectGeometry() {
    }

    public static EffectKind effectKind(LogisticsConnectorKind kind, LogisticsConnectorDirection direction) {
        return switch (kind) {
            case ITEM -> direction == LogisticsConnectorDirection.TAKES_OUT ? EffectKind.ITEM_OUT : EffectKind.ITEM_IN;
            case FLUID -> direction == LogisticsConnectorDirection.TAKES_OUT ? EffectKind.FLUID_OUT : EffectKind.FLUID_IN;
            case FLUX -> EffectKind.FLUX;
        };
    }

    public static float terminalRotationDegreesPerTick(float transferBlend) {
        return lerp(2.25F, 4.5F, transferBlend);
    }

    public static float flowPhaseSpeed(EffectKind kind, float transferBlend) {
        float period = lerp(40.0F, 16.0F, transferBlend);
        if (kind == EffectKind.ITEM_IN || kind == EffectKind.ITEM_OUT) {
            period = lerp(40.0F, 10.0F, transferBlend);
            if (kind == EffectKind.ITEM_IN) {
                return (1.0F - 0.5F * transferBlend) / period;
            }
        }
        return 1.0F / period;
    }

    public static float shapeCycleSpeed(EffectKind kind, float transferBlend) {
        if (kind != EffectKind.ITEM_IN && kind != EffectKind.ITEM_OUT) {
            return 0.0F;
        }
        return 1.0F / lerp(4.0F, 2.0F, transferBlend);
    }

    public static float fluxSpinRadiansPerTick(float transferBlend) {
        return (float) Math.toRadians(lerp(4.5F, 13.5F, transferBlend));
    }

    /**
     * Convenience overload deriving all accumulated phases from a single time, for tests and previews.
     */
    public static void build(Mesh mesh, EffectKind kind, Direction facing, float timeTicks, float transferBlend,
                             float fade, int seed, Vec3 cameraLocal) {
        float flowPhase = timeTicks * flowPhaseSpeed(kind, transferBlend);
        float shapeCycle = timeTicks * shapeCycleSpeed(kind, transferBlend);
        float spin = timeTicks * fluxSpinRadiansPerTick(transferBlend);
        build(mesh, kind, facing, transferBlend, fade, timeTicks, flowPhase, shapeCycle, spin, seed, cameraLocal);
    }

    /**
     * Builds the effect into {@code mesh}. {@code timeTicks} drives motions with fixed periods (fluid sway and droplet
     * orbit); {@code flowPhase}, {@code shapeCycle} and {@code spinRadians} are accumulated by the renderer so
     * changing speed does not jump.
     */
    public static void build(Mesh mesh, EffectKind kind, Direction facing, float transferBlend, float fade,
                             float timeTicks, float flowPhase, float shapeCycle, float spinRadians,
                             int seed, Vec3 cameraLocal) {
        mesh.reset();
        if (fade <= 0.0001F) {
            return;
        }
        mesh.alphaMultiplier = clamp01(fade);
        mesh.timeTicks = timeTicks;
        float t = clamp01(transferBlend);
        var basis = LogisticsConnectorGeometry.basis(facing);
        Vec3 camera = basis.toBasePixels(cameraLocal);
        int cycle = Math.floorMod((int) Math.floor(shapeCycle), 20);

        switch (kind) {
            case ITEM_IN -> buildItem(mesh, basis, camera, t, timeTicks, flowPhase, cycle, seed, true, TERMINAL_Y, 10.1);
            case ITEM_OUT -> buildItem(mesh, basis, camera, t, timeTicks, flowPhase, cycle, seed, false, CLAW_TERMINAL_Y, 9.75);
            case FLUID_IN -> buildFluid(mesh, basis, camera, t, flowPhase, TERMINAL_Y, 9.8, true);
            case FLUID_OUT -> buildFluid(mesh, basis, camera, t, flowPhase, TERMINAL_Y, 10.2, false);
            case FLUX -> buildFlux(mesh, basis, camera, t, timeTicks, flowPhase, spinRadians, 13.6);
        }
    }

    // ------------------------------------------------------------------ item

    private static void buildItem(Mesh mesh, LogisticsConnectorGeometry.Basis basis, Vec3 camera, float t,
                                  float timeTicks, float flowPhase, int cycle, int seed, boolean putsIn,
                                  double terminalY, double endY) {
        float fringe = lerp(0.70F, 1.25F, t);
        float coreWidth = lerp(0.24F, 0.42F, t);
        float fa = lerp(0.34F, 0.75F, t);
        float ca = lerp(0.50F, 1.0F, t);
        float jitter = lerp(0.22F, 0.50F, t);
        float sparkSize = lerp(0.50F, 1.00F, t);
        float sparkAlpha = lerp(0.55F, 1.0F, t);
        float haloTerminal = lerp(1.9F, 2.3F, t);
        float haloConnector = lerp(1.2F, 2.1F, t);
        float haloAlpha = lerp(0.20F, 0.75F, t);

        double tipX = 8, tipY = endY, tipZ = 8;
        double terminalX = 8, terminalYpx = terminalY, terminalZ = 8;
        disc(mesh, LAYER_GLOW, basis, camera, terminalX, terminalYpx, terminalZ, haloTerminal, EDGE_ITEM, haloAlpha);
        if (!putsIn) {
            for (double yaw : YAWS) {
                double[] p = polar(yaw, 3.6, 9.75);
                disc(mesh, LAYER_GLOW, basis, camera, p[0], p[1], p[2], haloConnector * 0.6F, EDGE_ITEM, haloAlpha);
            }
        } else {
            disc(mesh, LAYER_GLOW, basis, camera, tipX, tipY, tipZ, haloConnector, EDGE_ITEM, haloAlpha);
        }

        boolean claws = putsIn && t > 0.0001F;
        for (int i = 0; i < YAWS.length; i++) {
            double yaw = YAWS[i];
            int sd = (seed * 97 + i) * 1000 + cycle;
            mesh.random.setSeed(sd + 7L * 0x9E3779B97F4A7C15L);
            float brightness = 0.65F + 0.35F * mesh.random.nextFloat();
            int arcCount;
            if (!putsIn) {
                fillPath(mesh, 0, polar(yaw, 3.6, 9.8));
                fillPath(mesh, 1, polar(yaw, 2.4, 10.25));
                fillPath(mesh, 2, polar(yaw, 1.1, terminalY));
                arcCount = jagged(mesh, 3, sd, jitter, mesh.arcX, mesh.arcY, mesh.arcZ);
            } else {
                fillPath(mesh, 0, polar(yaw, 1.15, terminalY - 0.75));
                fillPath(mesh, 1, polar(yaw, 0.95, 11.7));
                fillPath(mesh, 2, tipX, tipY, tipZ);
                arcCount = jagged(mesh, 3, sd, jitter, mesh.arcX, mesh.arcY, mesh.arcZ);
            }
            float edgeAlpha = fa * brightness;
            float coreAlpha = ca * brightness;
            ribbon(mesh, LAYER_STREAK, basis, camera, mesh.arcX, mesh.arcY, mesh.arcZ, arcCount,
                    null, fringe, null, edgeAlpha, EDGE_ITEM);
            ribbon(mesh, LAYER_STREAK, basis, camera, mesh.arcX, mesh.arcY, mesh.arcZ, arcCount,
                    null, coreWidth, null, coreAlpha, CORE_ITEM);

            int clawCount = 0;
            if (claws) {
                fillPath(mesh, 0, tipX, tipY, tipZ);
                for (int c = 0; c < CREEP.length; c++) {
                    fillPath(mesh, 1 + c, polar(yaw, CREEP[c][0], CREEP[c][1]));
                }
                clawCount = jagged(mesh, 1 + CREEP.length, sd + 3, 0.16F, mesh.clawX, mesh.clawY, mesh.clawZ);
                int k = clawCount;
                for (int j = 0; j < k; j++) {
                    float fade = (0.95F - 0.5F * j / k) * t;
                    mesh.paramAlpha[j] = fade * 0.8F * brightness;
                }
                ribbon(mesh, LAYER_STREAK, basis, camera, mesh.clawX, mesh.clawY, mesh.clawZ, k,
                        null, 0.90F, mesh.paramAlpha, 1.0F, EDGE_ITEM);
                for (int j = 0; j < k; j++) {
                    float fade = (0.95F - 0.5F * j / k) * t;
                    mesh.paramAlpha[j] = fade * brightness;
                }
                ribbon(mesh, LAYER_STREAK, basis, camera, mesh.clawX, mesh.clawY, mesh.clawZ, k,
                        null, 0.32F, mesh.paramAlpha, 1.0F, CORE_ITEM);
            }

            float s = (flowPhase + i * 0.25F) % 1.0F;
            if (s < 0) {
                s += 1.0F;
            }
            int totalArcCount = arcCount;
            if (claws) {
                // Arc followed by claw path (the shared tip point is kept, as in the reference).
                double px;
                double py;
                double pz;
                int totalPoints = arcCount + clawCount;
                float x = Math.min(s, 0.9999F) * (totalPoints - 1);
                int index = (int) x;
                float frac = x - index;
                if (index < arcCount) {
                    double ax = mesh.arcX[index];
                    double ay = mesh.arcY[index];
                    double az = mesh.arcZ[index];
                    if (index + 1 < arcCount) {
                        px = ax + (mesh.arcX[index + 1] - ax) * frac;
                        py = ay + (mesh.arcY[index + 1] - ay) * frac;
                        pz = az + (mesh.arcZ[index + 1] - az) * frac;
                    } else {
                        px = ax + (mesh.clawX[0] - ax) * frac;
                        py = ay + (mesh.clawY[0] - ay) * frac;
                        pz = az + (mesh.clawZ[0] - az) * frac;
                    }
                } else {
                    int clawIndex = index - arcCount;
                    double ax = mesh.clawX[clawIndex];
                    double ay = mesh.clawY[clawIndex];
                    double az = mesh.clawZ[clawIndex];
                    int next = Math.min(clawIndex + 1, clawCount - 1);
                    px = ax + (mesh.clawX[next] - ax) * frac;
                    py = ay + (mesh.clawY[next] - ay) * frac;
                    pz = az + (mesh.clawZ[next] - az) * frac;
                }
                // Spark uses the smaller period for the combined path, matching the reference's 0.5 factor.
                disc(mesh, LAYER_GLOW, basis, camera, px, py, pz, sparkSize, CORE_ITEM, sparkAlpha);
            } else {
                double px;
                double py;
                double pz;
                float x = Math.min(s, 0.9999F) * (totalArcCount - 1);
                int index = (int) x;
                float frac = x - index;
                int next = Math.min(index + 1, totalArcCount - 1);
                px = mesh.arcX[index] + (mesh.arcX[next] - mesh.arcX[index]) * frac;
                py = mesh.arcY[index] + (mesh.arcY[next] - mesh.arcY[index]) * frac;
                pz = mesh.arcZ[index] + (mesh.arcZ[next] - mesh.arcZ[index]) * frac;
                disc(mesh, LAYER_GLOW, basis, camera, px, py, pz, sparkSize, CORE_ITEM, sparkAlpha);
            }
        }

        disc(mesh, LAYER_GLOW, basis, camera, terminalX, terminalYpx, terminalZ,
                haloTerminal * 0.5F, CORE_ITEM, haloAlpha * 0.6F);
    }

    private static void fillPath(Mesh mesh, int index, double[] polar) {
        fillPath(mesh, index, polar[0], polar[1], polar[2]);
    }

    private static void fillPath(Mesh mesh, int index, double x, double y, double z) {
        mesh.pathInX[index] = x;
        mesh.pathInY[index] = y;
        mesh.pathInZ[index] = z;
    }

    private static double[] polar(double yawDegrees, double radius, double y) {
        double yaw = Math.toRadians(yawDegrees);
        return new double[]{8 - radius * Math.sin(yaw), y, 8 - radius * Math.cos(yaw)};
    }

    /**
     * Subdivides the first {@code mesh.pathInCount} points and pushes inner points sideways. Ends stay fixed.
     */
    private static int jagged(Mesh mesh, int inputCount, long seed, float amplitude, double[] outX, double[] outY, double[] outZ) {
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
        int n = Math.max(6, (int) Math.round(total / 0.55));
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
            outX[i] = bx + ox * scale;
            outY[i] = by + oy * scale;
            outZ[i] = bz + oz * scale;
        }
        return n + 1;
    }

    // ------------------------------------------------------------------ fluid

    private static void buildFluid(Mesh mesh, LogisticsConnectorGeometry.Basis basis, Vec3 camera, float t,
                                   float flowPhase, double terminalY, double endY, boolean putsIn) {
        float strandWidth = lerp(0.70F, 1.35F, t);
        float strandAlpha = lerp(0.45F, 0.92F, t);
        float sway = lerp(0.18F, 0.30F, t);
        float dropSize = lerp(0.36F, 0.55F, t);
        float dropAlpha = lerp(0.60F, 1.0F, t);
        float haloTerminal = lerp(1.9F, 2.3F, t);
        float haloConnector = lerp(1.2F, 2.1F, t);
        float haloAlpha = lerp(0.20F, 0.75F, t);

        double tipX = 8, tipY = endY, tipZ = 8;
        disc(mesh, LAYER_GLOW, basis, camera, 8, terminalY, 8, haloTerminal, EDGE_FLUID, haloAlpha);
        disc(mesh, LAYER_GLOW, basis, camera, tipX, tipY, tipZ, haloConnector, EDGE_FLUID, haloAlpha);

        double ax, ay, az, bx, by, bz;
        if (putsIn) {
            ax = 8; ay = terminalY - 1.3; az = 8;
            bx = 8; by = endY; bz = 8;
        } else {
            ax = 8; ay = endY - 0.35; az = 8;
            bx = 8; by = terminalY - 1.3; bz = 8;
        }

        int n = 14;
        // time in ticks for the fixed 40 tick sway/orbit phases; recover it from flowPhase? We pass time separately
        // through the fixed timeTicks parameter via mesh.timeTicks set by build.
        float timeTicks = mesh.timeTicks;
        for (int i = 0; i <= n; i++) {
            float s = (float) i / n;
            float e = (float) Math.sin(Math.PI * s) * sway;
            float w = (float) (2.0 * Math.PI * (s * 0.8 - timeTicks / 40.0));
            mesh.pathX[i] = ax + (bx - ax) * s + Math.cos(w) * e;
            mesh.pathY[i] = ay + (by - ay) * s;
            mesh.pathZ[i] = az + (bz - az) * s + Math.sin(w) * e;
            float width = strandWidth * (1.25F - 0.55F * (float) Math.sin(Math.PI * s)
                    + 0.32F * (float) Math.sin(2.0 * Math.PI * (1.5 * s - flowPhase)));
            mesh.paramWidth[i] = width;
            mesh.paramWidth2[i] = width * 0.34F;
        }
        ribbon(mesh, LAYER_STRAND, basis, camera, mesh.pathX, mesh.pathY, mesh.pathZ, n + 1,
                mesh.paramWidth, 0, null, strandAlpha, EDGE_FLUID);
        ribbon(mesh, LAYER_STREAK, basis, camera, mesh.pathX, mesh.pathY, mesh.pathZ, n + 1,
                mesh.paramWidth2, 0, null, strandAlpha, CORE_FLUID);

        int drops = t >= 0.5F ? 3 : 2;
        for (int k = 0; k < drops; k++) {
            float s = (flowPhase + (float) k / drops) % 1.0F;
            if (s < 0) {
                s += 1.0F;
            }
            double g = Math.toRadians(137.0 * k) + timeTicks * Math.PI / 40.0;
            float sin = (float) Math.max(0, Math.sin(Math.PI * s));
            double orbit = (0.45 + dropSize * 0.9) * Math.sqrt(sin);
            float e = (float) Math.sin(Math.PI * s) * sway;
            float w = (float) (2.0 * Math.PI * (s * 0.8 - timeTicks / 40.0));
            double cx = ax + (bx - ax) * s + Math.cos(w) * e + Math.cos(g) * orbit;
            double cy = ay + (by - ay) * s;
            double cz = az + (bz - az) * s + Math.sin(w) * e + Math.sin(g) * orbit;
            float size = dropSize * (0.6F + 0.4F * (float) Math.sin(Math.PI * s));
            disc(mesh, LAYER_DROPLET, basis, camera, cx, cy, cz, size, EDGE_FLUID, dropAlpha);
            disc(mesh, LAYER_GLOW, basis, camera, cx, cy, cz, size * 0.45F, CORE_FLUID, dropAlpha);
        }

        disc(mesh, LAYER_GLOW, basis, camera, 8, terminalY, 8, haloTerminal * 0.5F, CORE_FLUID, haloAlpha * 0.6F);
    }

    // ------------------------------------------------------------------ flux

    private static void buildFlux(Mesh mesh, LogisticsConnectorGeometry.Basis basis, Vec3 camera, float t,
                                  float timeTicks, float flowPhase, float spinRadians, double terminalY) {
        float coreWidth = lerp(1.0F, 1.9F, t);
        float coreAlpha = lerp(0.5F, 1.0F, t);
        float helixRadius = lerp(0.6F, 1.0F, t);
        float ribbonWidth = lerp(0.34F, 0.5F, t);
        float ribbonAlpha = lerp(0.40F, 0.80F, t);
        float haloTerminal = lerp(1.9F, 2.3F, t);
        float haloConnector = lerp(1.2F, 2.1F, t);
        float haloAlpha = lerp(0.20F, 0.75F, t);

        double tipX = 8, tipY = 10.1, tipZ = 8;
        disc(mesh, LAYER_GLOW, basis, camera, 8, terminalY, 8, haloTerminal, VIOLET_FLUX, haloAlpha);
        disc(mesh, LAYER_GLOW, basis, camera, tipX, tipY, tipZ, haloConnector, EDGE_FLUX, haloAlpha);

        double ax = 8, ay = 9.9, az = 8;
        double bx = 8, by = terminalY - 1.0, bz = 8;
        int n = 32;
        float[] pulses = mesh.pulse;
        for (int i = 0; i <= n; i++) {
            float s = (float) i / n;
            float d = 1.0F - Math.abs(2.0F * s - 1.0F);
            float c = (float) Math.cos(2.0 * Math.PI * (d * 0.9F - flowPhase));
            pulses[i] = (0.5F + 0.5F * c) * (0.5F + 0.5F * c);
            mesh.pathX[i] = ax + (bx - ax) * s;
            mesh.pathY[i] = ay + (by - ay) * s;
            mesh.pathZ[i] = az + (bz - az) * s;
        }

        ribbonLayer(mesh, basis, camera, n + 1, flowPhase, pulses, coreWidth, coreAlpha, VIOLET_FLUX, 2.2F, 0.3F);
        ribbonLayer(mesh, basis, camera, n + 1, flowPhase, pulses, coreWidth, coreAlpha, EDGE_FLUX, 1.0F, 1.0F);
        ribbonLayer(mesh, basis, camera, n + 1, flowPhase, pulses, coreWidth, coreAlpha, CORE_FLUX, 0.45F, 1.0F);

        for (int k = 0; k < 2; k++) {
            int color = k == 0 ? EDGE_FLUX : VIOLET_FLUX;
            for (int i = 0; i <= n; i++) {
                float s = (float) i / n;
                float g = (float) (2.0 * Math.PI * (1.25 * s + k / 2.0) + spinRadians);
                float r = (float) (helixRadius * Math.sqrt(s > 0 && s < 1 ? Math.sin(Math.PI * s) : 0));
                mesh.helixX[i] = ax + (bx - ax) * s + Math.cos(g) * r;
                mesh.helixY[i] = ay + (by - ay) * s;
                mesh.helixZ[i] = az + (bz - az) * s + Math.sin(g) * r;
                mesh.paramAlpha[i] = ribbonAlpha * (0.45F + 0.55F * pulses[i]);
            }
            ribbon(mesh, LAYER_STREAK, basis, camera, mesh.helixX, mesh.helixY, mesh.helixZ, n + 1,
                    null, ribbonWidth, mesh.paramAlpha, 1.0F, color);
        }

        disc(mesh, LAYER_GLOW, basis, camera, tipX, tipY, tipZ, haloConnector * 0.55F, CORE_FLUX, coreAlpha * 0.7F);
        disc(mesh, LAYER_GLOW, basis, camera, 8, terminalY, 8, haloTerminal * 0.5F, CORE_FLUX, haloAlpha * 0.6F);
    }

    private static void ribbonLayer(Mesh mesh, LogisticsConnectorGeometry.Basis basis, Vec3 camera, int count, float flowPhase,
                                    float[] pulses, float coreWidth, float coreAlpha, int color, float widthFactor, float alphaFactor) {
        for (int i = 0; i < count; i++) {
            float p = pulses[i];
            mesh.paramWidth[i] = coreWidth * widthFactor * (0.75F + 0.5F * p);
            mesh.paramAlpha[i] = coreAlpha * alphaFactor * (0.6F + 0.4F * p);
        }
        ribbon(mesh, LAYER_STREAK, basis, camera, mesh.pathX, mesh.pathY, mesh.pathZ, count,
                mesh.paramWidth, 0, mesh.paramAlpha, 1.0F, color);
    }

    // ------------------------------------------------------------------ primitives

    private static void ribbon(Mesh mesh, int layer, LogisticsConnectorGeometry.Basis basis, Vec3 camera,
                               double[] px, double[] py, double[] pz, int count,
                               double[] widths, double constantWidth, float[] alphas, float constantAlpha, int color) {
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
            double width = widths != null ? widths[i] : constantWidth;
            mesh.sideX[i] = sx * width * 0.5;
            mesh.sideY[i] = sy * width * 0.5;
            mesh.sideZ[i] = sz * width * 0.5;
            mesh.pointAlpha[i] = alphas != null ? alphas[i] : constantAlpha;
        }
        for (int i = 0; i < count - 1; i++) {
            int j = i + 1;
            float v0 = i * 0.3F;
            float v1 = j * 0.3F;
            float a0 = mesh.pointAlpha[i];
            float a1 = mesh.pointAlpha[j];
            // P[i] - S[i], P[i] + S[i], P[i+1] + S[i+1], P[i+1] - S[i+1]. The side vector is tangent x view,
            // so this order is counter-clockwise seen from the camera and survives back-face culling.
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
            setColor(mesh, 0, r, g, b, a0);
            setColor(mesh, 1, r, g, b, a0);
            setColor(mesh, 2, r, g, b, a1);
            setColor(mesh, 3, r, g, b, a1);
            emitQuad(mesh, layer, basis);
        }
    }

    private static void disc(Mesh mesh, int layer, LogisticsConnectorGeometry.Basis basis, Vec3 camera,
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
        // right = up x view, trueUp = view x right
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
        // corners: -r+u, -r-u, +r-u, +r+u with uv (0,0),(0,1),(1,1),(1,0)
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
        emitQuad(mesh, layer, basis);
    }

    private static void setColor(Mesh mesh, int vertex, float r, float g, float b, float a) {
        int offset = vertex * 4;
        mesh.qc[offset] = r;
        mesh.qc[offset + 1] = g;
        mesh.qc[offset + 2] = b;
        mesh.qc[offset + 3] = a;
    }

    private static void emitQuad(Mesh mesh, int layer, LogisticsConnectorGeometry.Basis basis) {
        // Normal from the un-transformed quad.
        double ax = mesh.qp[3] - mesh.qp[0];
        double ay = mesh.qp[4] - mesh.qp[1];
        double az = mesh.qp[5] - mesh.qp[2];
        double bx = mesh.qp[6] - mesh.qp[0];
        double by = mesh.qp[7] - mesh.qp[1];
        double bz = mesh.qp[8] - mesh.qp[2];
        double nx = ay * bz - az * by;
        double ny = az * bx - ax * bz;
        double nz = ax * by - ay * bx;
        double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl < 1.0e-9) {
            nx = 0;
            ny = 1;
            nz = 0;
        } else {
            nx /= nl;
            ny /= nl;
            nz /= nl;
        }
        Vec3 normal = basis.directionToLocal(nx * 16.0, ny * 16.0, nz * 16.0);
        int base = mesh.ensureCapacity(layer, VERTICES_PER_QUAD);
        float[] out = mesh.data[layer];
        int index = base;
        for (int i = 0; i < 4; i++) {
            int p = i * 3;
            int uv = i * 2;
            int c = i * 4;
            double xPx = mesh.qp[p];
            double yPx = mesh.qp[p + 1];
            double zPx = mesh.qp[p + 2];
            out[index++] = (float) basis.localX(xPx, yPx, zPx);
            out[index++] = (float) basis.localY(xPx, yPx, zPx);
            out[index++] = (float) basis.localZ(xPx, yPx, zPx);
            out[index++] = mesh.quv[uv];
            out[index++] = mesh.quv[uv + 1];
            out[index++] = mesh.qc[c];
            out[index++] = mesh.qc[c + 1];
            out[index++] = mesh.qc[c + 2];
            out[index++] = mesh.qc[c + 3] * mesh.alphaMultiplier;
            out[index++] = (float) normal.x;
            out[index++] = (float) normal.y;
            out[index++] = (float) normal.z;
        }
        mesh.vertexCounts[layer] = base + FLOATS_PER_VERTEX * VERTICES_PER_QUAD;
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }

    private static float clamp01(float value) {
        return value < 0 ? 0 : Math.min(value, 1);
    }

    /**
     * Reusable output buffers for one effect mesh, reused by a renderer across frames and connectors.
     */
    public static final class Mesh {
        public static final int INITIAL_VERTICES = 64;
        private static final int SCRATCH_POINTS = 512;

        private final float[][] data = new float[LAYER_COUNT][];
        private final int[] vertexCounts = new int[LAYER_COUNT];
        private float alphaMultiplier = 1.0F;
        private float timeTicks;
        private final Random random = new Random();
        private final double[] pathInX = new double[SCRATCH_POINTS];
        private final double[] pathInY = new double[SCRATCH_POINTS];
        private final double[] pathInZ = new double[SCRATCH_POINTS];
        private final double[] segmentLengths = new double[SCRATCH_POINTS];
        private final double[] arcX = new double[SCRATCH_POINTS];
        private final double[] arcY = new double[SCRATCH_POINTS];
        private final double[] arcZ = new double[SCRATCH_POINTS];
        private final double[] clawX = new double[SCRATCH_POINTS];
        private final double[] clawY = new double[SCRATCH_POINTS];
        private final double[] clawZ = new double[SCRATCH_POINTS];
        private final double[] helixX = new double[SCRATCH_POINTS];
        private final double[] helixY = new double[SCRATCH_POINTS];
        private final double[] helixZ = new double[SCRATCH_POINTS];
        private final double[] pathX = new double[SCRATCH_POINTS];
        private final double[] pathY = new double[SCRATCH_POINTS];
        private final double[] pathZ = new double[SCRATCH_POINTS];
        private final double[] sideX = new double[SCRATCH_POINTS];
        private final double[] sideY = new double[SCRATCH_POINTS];
        private final double[] sideZ = new double[SCRATCH_POINTS];
        private final double[] paramWidth = new double[SCRATCH_POINTS];
        private final double[] paramWidth2 = new double[SCRATCH_POINTS];
        private final float[] paramAlpha = new float[SCRATCH_POINTS];
        private final float[] pointAlpha = new float[SCRATCH_POINTS];
        private final float[] pulse = new float[SCRATCH_POINTS];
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

        public int totalQuads() {
            int total = 0;
            for (int layer = 0; layer < LAYER_COUNT; layer++) {
                total += this.quadCount(layer);
            }
            return total;
        }

        public float alpha(int layer, int vertexIndex) {
            return this.data[layer][vertexIndex * FLOATS_PER_VERTEX + 8];
        }

        public float x(int layer, int vertexIndex) {
            return this.data[layer][vertexIndex * FLOATS_PER_VERTEX];
        }

        public float y(int layer, int vertexIndex) {
            return this.data[layer][vertexIndex * FLOATS_PER_VERTEX + 1];
        }

        public float z(int layer, int vertexIndex) {
            return this.data[layer][vertexIndex * FLOATS_PER_VERTEX + 2];
        }
    }
}
