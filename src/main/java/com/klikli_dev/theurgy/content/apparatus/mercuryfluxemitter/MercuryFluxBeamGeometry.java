// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Client-free extruded geometry for the mercury flux beam.
 * <p>
 * The beam is built from a bright core tube, a soft outer sheath, three twisting helix ribbons around it, bright core
 * end caps for an end-on view, travelling pulses along the beam and camera-facing impact glow quads at the target.
 * The geometry is deterministic for a given source, target, time, intensity and camera position, so it can be
 * unit-tested without a renderer.
 * <p>
 * All positions are in the same coordinate space as {@code source} and {@code target}; the renderer passes
 * block-relative positions. Quads are emitted single-sided because the entity translucent render type used by the
 * beam renderers has face culling disabled, which keeps the vertex count of the helix ribbons low.
 */
public final class MercuryFluxBeamGeometry {

    public static final double CORE_RADIUS = 0.036;
    public static final double SHEATH_RADIUS = 0.078;
    public static final double HELIX_RADIUS = 0.11;
    public static final double HELIX_WIDTH = 0.026;

    private static final int CYAN = 0x78E8FF;
    private static final int WHITE_CYAN = 0xE8FCFF;
    private static final int VIOLET = 0xB88CFF;

    private static final double HELIX_TURNS_PER_BLOCK = 0.33;
    private static final double HELIX_MAX_TURNS = 6.0;
    private static final double HELIX_SEGMENTS_PER_TURN = 14.0;
    private static final int HELIX_MIN_SEGMENTS = 16;
    private static final int HELIX_MAX_SEGMENTS = 84;
    private static final double CORE_SEGMENTS_PER_BLOCK = 1.2;
    private static final int CORE_MIN_SEGMENTS = 8;
    private static final int CORE_MAX_SEGMENTS = 48;

    private MercuryFluxBeamGeometry() {
    }

    public record Vertex(Vec3 pos, int argb, float u, float v, Vec3 normal) {
    }

    public record Quad(Vertex a, Vertex b, Vertex c, Vertex d) {
    }

    /**
     * @param beam the core, sheath, helix and cap quads, drawn with the streak texture
     * @param glow camera-facing impact and source halo quads, drawn with the radial glow texture
     */
    public record BeamMesh(List<Quad> beam, List<Quad> glow) {
    }

    public static BeamMesh build(Vec3 source, Vec3 target, float time, float intensity, Vec3 cameraPos) {
        float clampedIntensity = Mth.clamp(intensity, 0.0F, 1.0F);
        if (clampedIntensity <= 0.001F || source.distanceToSqr(target) < 1.0e-6) {
            return new BeamMesh(List.of(), List.of());
        }

        List<Quad> beam = new ArrayList<>(512);
        List<Quad> glow = new ArrayList<>(16);
        double length = source.distanceTo(target);
        int coreSegments = Mth.clamp((int) Math.ceil(length * CORE_SEGMENTS_PER_BLOCK), CORE_MIN_SEGMENTS, CORE_MAX_SEGMENTS);
        double turns = Mth.clamp(length * HELIX_TURNS_PER_BLOCK, 1.0, HELIX_MAX_TURNS);
        int helixSegments = Mth.clamp((int) Math.ceil(turns * HELIX_SEGMENTS_PER_TURN), HELIX_MIN_SEGMENTS, HELIX_MAX_SEGMENTS);

        addCore(beam, source, target, time, clampedIntensity, coreSegments);
        addSheath(beam, source, target, time, clampedIntensity, Math.max(4, coreSegments / 2));
        addHelices(beam, source, target, time, clampedIntensity, cameraPos, helixSegments, length, turns);
        addCoreEndCaps(glow, source, target, time, clampedIntensity);
        addImpactGlow(glow, source, target, time, clampedIntensity, cameraPos);
        return new BeamMesh(Collections.unmodifiableList(beam), Collections.unmodifiableList(glow));
    }

    /**
     * Centerline point at normalised arc position t in [0, 1]. The beam is almost straight with a slight, slowly
     * swaying bend so it does not look like a rigid rod.
     */
    public static Vec3 centerline(Vec3 source, Vec3 target, double t, float time) {
        Vec3 baseline = source.lerp(target, t);
        Vec3 dir = target.subtract(source);
        double length = dir.length();
        if (length < 1.0e-6) {
            return baseline;
        }
        dir = dir.scale(1.0 / length);
        Vec3 up = Math.abs(dir.y) < 0.95 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
        Vec3 side = dir.cross(up).normalize();
        Vec3 upPerp = side.cross(dir).normalize();
        double amplitude = Math.min(0.24, 0.025 * length + 0.015);
        double sway = time * 0.08;
        double envelope = Math.sin(Math.PI * t);
        double offsetSide = Math.cos(sway) * envelope;
        double offsetUp = 0.35 * Math.sin(sway * 1.3 + t * Math.PI) * envelope;
        return baseline.add(side.scale(amplitude * offsetSide)).add(upPerp.scale(amplitude * offsetUp));
    }

    private record Frame(Vec3 tangent, Vec3 side, Vec3 normal) {
    }

    /**
     * Samples centerline and frame at {@code segments + 1} positions. Frames are derived from neighbouring samples
     * instead of re-evaluating the centerline per vertex, avoiding most per-frame vector allocations.
     */
    private static Vec3[] sampleCenters(Vec3 source, Vec3 target, float time, int segments) {
        Vec3[] centers = new Vec3[segments + 1];
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            centers[i] = centerline(source, target, t, time);
        }
        return centers;
    }

    private static Frame[] frames(Vec3[] centers) {
        int last = centers.length - 1;
        Frame[] frames = new Frame[centers.length];
        for (int i = 0; i <= last; i++) {
            Vec3 tangent;
            if (i == 0) {
                tangent = centers[1].subtract(centers[0]);
            } else if (i == last) {
                tangent = centers[last].subtract(centers[last - 1]);
            } else {
                tangent = centers[i + 1].subtract(centers[i - 1]);
            }
            double lengthSqr = tangent.lengthSqr();
            if (lengthSqr < 1.0e-10) {
                tangent = new Vec3(0.0, 0.0, 1.0);
            } else {
                tangent = tangent.scale(1.0 / Math.sqrt(lengthSqr));
            }
            Vec3 reference = Math.abs(tangent.y) < 0.95 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            Vec3 side = tangent.cross(reference).normalize();
            Vec3 normal = side.cross(tangent).normalize();
            frames[i] = new Frame(tangent, side, normal);
        }
        return frames;
    }

    private static Frame frameAt(Vec3 source, Vec3 target, double t, float time) {
        double e = 0.006;
        double t0 = Math.max(0.0, t - e);
        double t1 = Math.min(1.0, t + e);
        Vec3 tangent = centerline(source, target, t1, time).subtract(centerline(source, target, t0, time)).normalize();
        Vec3 reference = Math.abs(tangent.y) < 0.95 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
        Vec3 side = tangent.cross(reference).normalize();
        Vec3 normal = side.cross(tangent).normalize();
        return new Frame(tangent, side, normal);
    }

    private static float pulse(double t, float time) {
        double wave = Math.sin(2.0 * Math.PI * (t * 2.0 - time * 0.11));
        double p = 0.5 + 0.5 * wave;
        return (float) (p * p);
    }

    private static int tint(int rgb, int alpha, float brightness) {
        int r = Mth.clamp(Math.round(((rgb >> 16) & 0xFF) * brightness), 0, 255);
        int g = Mth.clamp(Math.round(((rgb >> 8) & 0xFF) * brightness), 0, 255);
        int b = Mth.clamp(Math.round((rgb & 0xFF) * brightness), 0, 255);
        return (Mth.clamp(alpha, 0, 255) << 24) | (r << 16) | (g << 8) | b;
    }

    private static int mixRgb(int from, int to, float t) {
        float f = Mth.clamp(t, 0.0F, 1.0F);
        int fr = (from >> 16) & 0xFF;
        int fg = (from >> 8) & 0xFF;
        int fb = from & 0xFF;
        int tr = (to >> 16) & 0xFF;
        int tg = (to >> 8) & 0xFF;
        int tb = to & 0xFF;
        return (Math.round(Mth.lerp(f, fr, tr)) << 16)
                | (Math.round(Mth.lerp(f, fg, tg)) << 8)
                | Math.round(Mth.lerp(f, fb, tb));
    }

    private static int coreColor(float p, float intensity) {
        int rgb = mixRgb(CYAN, WHITE_CYAN, Mth.clamp((p - 0.25F) / 0.55F, 0.0F, 1.0F));
        int alpha = Math.round((150.0F + 105.0F * p) * intensity);
        return tint(rgb, alpha, 0.76F + 0.34F * p);
    }

    private static void addCore(List<Quad> out, Vec3 source, Vec3 target, float time, float intensity, int segments) {
        int sides = 4;
        Vec3[] centers = sampleCenters(source, target, time, segments);
        Frame[] frames = frames(centers);
        for (int segment = 0; segment < segments; segment++) {
            double t0 = (double) segment / segments;
            double t1 = (double) (segment + 1) / segments;
            Frame f0 = frames[segment];
            Frame f1 = frames[segment + 1];
            Vec3 c0 = centers[segment];
            Vec3 c1 = centers[segment + 1];
            float p0 = pulse(t0, time);
            float p1 = pulse(t1, time);
            float r0 = (float) CORE_RADIUS * (0.72F + 0.68F * p0);
            float r1 = (float) CORE_RADIUS * (0.72F + 0.68F * p1);
            int color0 = coreColor(p0, intensity);
            int color1 = coreColor(p1, intensity);
            for (int side = 0; side < sides; side++) {
                double a = 2.0 * Math.PI * side / sides;
                double b = 2.0 * Math.PI * (side + 1) / sides;
                Vec3 off0a = f0.side.scale(Math.cos(a) * r0).add(f0.normal.scale(Math.sin(a) * r0));
                Vec3 off0b = f0.side.scale(Math.cos(b) * r0).add(f0.normal.scale(Math.sin(b) * r0));
                Vec3 off1a = f1.side.scale(Math.cos(a) * r1).add(f1.normal.scale(Math.sin(a) * r1));
                Vec3 off1b = f1.side.scale(Math.cos(b) * r1).add(f1.normal.scale(Math.sin(b) * r1));
                Vec3 n0 = f0.side.scale(Math.cos(a)).add(f0.normal.scale(Math.sin(a))).normalize();
                Vec3 n0b = f0.side.scale(Math.cos(b)).add(f0.normal.scale(Math.sin(b))).normalize();
                Vec3 n1 = f1.side.scale(Math.cos(a)).add(f1.normal.scale(Math.sin(a))).normalize();
                Vec3 n1b = f1.side.scale(Math.cos(b)).add(f1.normal.scale(Math.sin(b))).normalize();
                out.add(new Quad(
                        new Vertex(c0.add(off0a), color0, 0.0F, (float) t0, n0),
                        new Vertex(c0.add(off0b), color0, 1.0F, (float) t0, n0b),
                        new Vertex(c1.add(off1b), color1, 1.0F, (float) t1, n1b),
                        new Vertex(c1.add(off1a), color1, 0.0F, (float) t1, n1)));
            }
        }
    }

    private static void addSheath(List<Quad> out, Vec3 source, Vec3 target, float time, float intensity, int segments) {
        int sides = 4;
        Vec3[] centers = sampleCenters(source, target, time, segments);
        Frame[] frames = frames(centers);
        for (int segment = 0; segment < segments; segment++) {
            double t0 = (double) segment / segments;
            double t1 = (double) (segment + 1) / segments;
            Frame f0 = frames[segment];
            Frame f1 = frames[segment + 1];
            Vec3 c0 = centers[segment];
            Vec3 c1 = centers[segment + 1];
            double radius = SHEATH_RADIUS * Math.sqrt(Math.max(0.0, Math.sin(Math.PI * t0)));
            double radius1 = SHEATH_RADIUS * Math.sqrt(Math.max(0.0, Math.sin(Math.PI * t1)));
            float p0 = pulse(t0, time);
            float p1 = pulse(t1, time);
            int color0 = tint(mixRgb(VIOLET, CYAN, 0.35F * p0), Math.round((12.0F + 34.0F * p0) * intensity), 0.9F + 0.15F * p0);
            int color1 = tint(mixRgb(VIOLET, CYAN, 0.35F * p1), Math.round((12.0F + 34.0F * p1) * intensity), 0.9F + 0.15F * p1);
            for (int side = 0; side < sides; side++) {
                double a = 2.0 * Math.PI * side / sides + time * 0.03;
                double b = 2.0 * Math.PI * (side + 1) / sides + time * 0.03;
                Vec3 o0a = f0.side.scale(Math.cos(a) * radius).add(f0.normal.scale(Math.sin(a) * radius));
                Vec3 o0b = f0.side.scale(Math.cos(b) * radius).add(f0.normal.scale(Math.sin(b) * radius));
                Vec3 o1a = f1.side.scale(Math.cos(a) * radius1).add(f1.normal.scale(Math.sin(a) * radius1));
                Vec3 o1b = f1.side.scale(Math.cos(b) * radius1).add(f1.normal.scale(Math.sin(b) * radius1));
                Vec3 n = f0.side.scale(Math.cos(a)).add(f0.normal.scale(Math.sin(a))).normalize();
                out.add(new Quad(
                        new Vertex(c0.add(o0a), color0, 0.0F, (float) t0, n),
                        new Vertex(c0.add(o0b), color0, 1.0F, (float) t0, n),
                        new Vertex(c1.add(o1b), color1, 1.0F, (float) t1, n),
                        new Vertex(c1.add(o1a), color1, 0.0F, (float) t1, n)));
            }
        }
    }

    private static void addHelices(List<Quad> out, Vec3 source, Vec3 target, float time, float intensity,
                                   Vec3 cameraPos, int segments, double length, double turns) {
        Vec3[] centers = sampleCenters(source, target, time, segments);
        Frame[] frames = frames(centers);
        double[] envelope = new double[segments + 1];
        double[] pulses = new double[segments + 1];
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            envelope[i] = Math.sqrt(Math.max(0.0, Math.sin(Math.PI * t)));
            pulses[i] = pulse(t, time);
        }
        int strands = 3;
        for (int strand = 0; strand < strands; strand++) {
            int strandColor = switch (strand) {
                case 0 -> CYAN;
                case 1 -> VIOLET;
                default -> WHITE_CYAN;
            };
            double phase = 2.0 * Math.PI * strand / strands;
            Vec3[] points = new Vec3[segments + 1];
            Vec3[] rights = new Vec3[segments + 1];
            int[] colors = new int[segments + 1];
            float[] vs = new float[segments + 1];
            for (int i = 0; i <= segments; i++) {
                double t = (double) i / segments;
                Frame frame = frames[i];
                double angle = t * turns * 2.0 * Math.PI + time * 0.16 + phase;
                double radius = HELIX_RADIUS * envelope[i];
                Vec3 offset = frame.side.scale(Math.cos(angle) * radius).add(frame.normal.scale(Math.sin(angle) * radius));
                Vec3 point = centers[i].add(offset);
                Vec3 viewDir = cameraPos.subtract(point);
                double viewLength = viewDir.length();
                viewDir = viewLength < 1.0e-5 ? frame.side : viewDir.scale(1.0 / viewLength);
                Vec3 right = frame.tangent.cross(viewDir);
                if (right.lengthSqr() < 1.0e-8) {
                    right = frame.side;
                } else {
                    right = right.normalize();
                }
                double p = pulses[i];
                double width = HELIX_WIDTH * (0.75 + 0.35 * envelope[i]) * (0.85 + 0.3 * p);
                points[i] = point;
                rights[i] = right.scale(width);
                int alpha = Math.round((30.0F + 150.0F * (float) p) * intensity);
                colors[i] = tint(strandColor, alpha, 0.68F + 0.44F * (float) p);
                vs[i] = (float) (t * Math.max(1.0, length) * 0.7 - time * 0.25);
            }
            for (int segment = 0; segment < segments; segment++) {
                int i0 = segment;
                int i1 = segment + 1;
                Vec3 n = frames[i0].tangent.cross(points[i0].subtract(cameraPos)).normalize();
                out.add(new Quad(
                        new Vertex(points[i0].subtract(rights[i0]), colors[i0], 0.0F, vs[i0], n),
                        new Vertex(points[i0].add(rights[i0]), colors[i0], 1.0F, vs[i0], n),
                        new Vertex(points[i1].add(rights[i1]), colors[i1], 1.0F, vs[i1], n),
                        new Vertex(points[i1].subtract(rights[i1]), colors[i1], 0.0F, vs[i1], n)));
            }
        }
    }

    private static void addCoreEndCaps(List<Quad> out, Vec3 source, Vec3 target, float time, float intensity) {
        addCap(out, source, target, 0.0, time, intensity, 0.9F);
        addCap(out, source, target, 1.0, time, intensity, 1.0F);
    }

    private static void addCap(List<Quad> out, Vec3 source, Vec3 target, double t, float time, float intensity, float size) {
        Frame frame = frameAt(source, target, t, time);
        Vec3 center = centerline(source, target, t, time);
        double radius = CORE_RADIUS * 1.6 * size;
        Vec3 a = center.add(frame.side.scale(radius));
        Vec3 b = center.add(frame.normal.scale(radius));
        Vec3 c = center.subtract(frame.side.scale(radius));
        Vec3 d = center.subtract(frame.normal.scale(radius));
        int color = tint(WHITE_CYAN, Math.round(200 * intensity), 1.0F);
        Vec3 normal = frame.tangent.scale(t < 0.5 ? -1.0 : 1.0);
        out.add(new Quad(
                new Vertex(a, color, 0.5F, 0.0F, normal),
                new Vertex(b, color, 1.0F, 0.5F, normal),
                new Vertex(c, color, 0.5F, 1.0F, normal),
                new Vertex(d, color, 0.0F, 0.5F, normal)));
    }

    private static void addImpactGlow(List<Quad> out, Vec3 source, Vec3 target, float time, float intensity, Vec3 cameraPos) {
        Vec3 forward = cameraPos.subtract(target);
        if (forward.lengthSqr() < 1.0e-8) {
            forward = new Vec3(0.0, 1.0, 0.0);
        } else {
            forward = forward.normalize();
        }
        Vec3 up = Math.abs(forward.y) < 0.95 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
        Vec3 right = forward.cross(up).normalize();
        Vec3 trueUp = right.cross(forward).normalize();

        float pulse = 0.5F + 0.5F * Mth.sin(time * 0.35F);
        double size = 0.28 + 0.05 * pulse;
        addBillboard(out, target, right, trueUp, size, tint(VIOLET, Math.round(90 * intensity), 0.95F), forward);
        addBillboard(out, target, right, trueUp, size * 0.7, tint(CYAN, Math.round(160 * intensity), 1.0F), forward);
        addBillboard(out, target, right, trueUp, size * 0.38, tint(WHITE_CYAN, Math.round(210 * intensity), 1.0F), forward);

        // Small halo at the crystal tip so the beam visibly starts at the emitter.
        Vec3 sourceForward = cameraPos.subtract(source);
        if (sourceForward.lengthSqr() > 1.0e-8) {
            sourceForward = sourceForward.normalize();
            Vec3 sourceUp = Math.abs(sourceForward.y) < 0.95 ? new Vec3(0.0, 1.0, 0.0) : new Vec3(1.0, 0.0, 0.0);
            Vec3 sourceRight = sourceForward.cross(sourceUp).normalize();
            Vec3 sourceTrueUp = sourceRight.cross(sourceForward).normalize();
            addBillboard(out, source, sourceRight, sourceTrueUp, 0.16 + 0.02 * pulse,
                    tint(CYAN, Math.round(130 * intensity), 1.0F), sourceForward);
        }
    }

    private static void addBillboard(List<Quad> out, Vec3 center, Vec3 right, Vec3 up, double size, int color, Vec3 normal) {
        Vec3 a = center.add(right.scale(-size)).add(up.scale(-size));
        Vec3 b = center.add(right.scale(size)).add(up.scale(-size));
        Vec3 c = center.add(right.scale(size)).add(up.scale(size));
        Vec3 d = center.add(right.scale(-size)).add(up.scale(size));
        out.add(new Quad(
                new Vertex(a, color, 0.0F, 1.0F, normal),
                new Vertex(b, color, 1.0F, 1.0F, normal),
                new Vertex(c, color, 1.0F, 0.0F, normal),
                new Vertex(d, color, 0.0F, 0.0F, normal)));
    }
}
