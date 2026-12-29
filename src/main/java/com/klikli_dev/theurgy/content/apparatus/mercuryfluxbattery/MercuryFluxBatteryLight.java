// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery;

import java.util.Arrays;

/**
 * Geometry of the light inside the mercury flux battery: a glowing core, light streaks that chase each other around it,
 * the glow on the dark back wall, the bulbs on the lid, and pulses running through the links between jars.
 * <p>
 * This class knows nothing about the client, so it can be tested and previewed without one. All quads are meant to be
 * drawn additively and without face culling.
 * <p>
 * The light is a pure function of the {@link View}. Paths are defined for a whole column of batteries and every block only
 * draws the part inside its own height slice, so stacked batteries join without a seam. The fill only decides how many
 * streaks are awake, never how fast they move, so a changing fill never makes them jump.
 * <p>
 * Input and output are in block units, time is in seconds. An instance reuses its working memory and is not thread safe.
 */
public final class MercuryFluxBatteryLight {

    /**
     * Receives the vertices of the light, four per quad, relative to the lower corner of the block.
     */
    @FunctionalInterface
    public interface VertexSink {
        /**
         * @param argb opaque colour, already scaled by the brightness
         */
        void vertex(double x, double y, double z, float u, float v, int argb);
    }

    /**
     * Receives already rounded vertices, like the cached streak buffers hold them.
     */
    @FunctionalInterface
    public interface FloatVertexSink {
        void vertex(float x, float y, float z, float u, float v, int argb);
    }

    /**
     * How finely the light is drawn, by distance to the camera.
     */
    public enum Detail {
        NEAR(8, 4), MID(4, 2), FAR(0, 1);

        /** Quads per streak. */
        final int streakSegments;
        /** Quads per block for the core. */
        final int coreSegments;

        Detail(int streakSegments, int coreSegments) {
            this.streakSegments = streakSegments;
            this.coreSegments = coreSegments;
        }

        public static Detail forDistance(double distance) {
            return forDistance(distance, NEAR_DISTANCE, MID_DISTANCE);
        }

        public static Detail forDistance(double distance, double nearDistance, double midDistance) {
            return distance < nearDistance ? NEAR : distance < midDistance ? MID : FAR;
        }
    }

    /**
     * Everything the light of one block depends on.
     */
    public static final class View {
        /** Number of blocks in the vertical column, and the index of this block in it, counted from the bottom. */
        public int columnHeight = 1;
        public int columnIndex;
        /** Fill of the bank, 0..1. */
        public double fill;
        /** Seconds. A double, so the motion stays smooth in worlds that have been running for years. */
        public double time;
        /** Camera relative to the lower corner of the block. */
        public double cameraX;
        public double cameraY;
        public double cameraZ;
        /** Position of the block in the world. */
        public int worldX;
        public int worldY;
        public int worldZ;
        public boolean linkEast;
        public boolean linkWest;
        public boolean linkSouth;
        public boolean linkNorth;
        public Detail detail = Detail.NEAR;
        /** Brightness of the streaks, to fade them out before the far detail level drops them. */
        public double streakStrength = 1.0;
        /** Draw only every stride-th streak. */
        public int streakStride = 1;
        /** Draw the trails of the streaks. */
        public boolean streaks = true;
        /** Draw the glowing heads of the streaks. */
        public boolean streakHeads = true;
        /** Draw the pulses that run through the links between jars. */
        public boolean linkPulses = true;

        /**
         * Sets the detail from the distance between the camera and the column. All blocks of a column get the same
         * result, so they never disagree about the shape of a streak that crosses them.
         */
        public void detailFromCamera() {
            this.detailFromCamera(NEAR_DISTANCE, MID_DISTANCE);
        }

        public void detailFromCamera(double nearDistance, double midDistance) {
            double dx = this.cameraX - 0.5;
            double dz = this.cameraZ - 0.5;
            double y = this.cameraY + this.columnIndex;
            double dy = y < 0.0 ? -y : Math.max(0.0, y - this.columnHeight);
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            this.detail = Detail.forDistance(distance, nearDistance, midDistance);
            double fadeStart = Math.min(STREAK_FADE_START, midDistance * 0.8);
            this.streakStrength = 1.0 - smoothstep(fadeStart, midDistance, distance);
        }
    }

    public static final double NEAR_DISTANCE = 16.0;
    public static final double MID_DISTANCE = 40.0;
    public static final double STREAK_FADE_START = 32.0;

    /** Largest distance of a streak's centre line from the axis of the jar. */
    public static final double STREAK_RADIUS = 0.245;

    private static final int STREAKS_PER_BLOCK = 14;
    private static final double TAU = Math.PI * 2.0;

    /** The light on the back wall floats this far from the axis, just in front of the wall at 4.7 px. */
    private static final double WALL_APOTHEM = 4.66 / 16.0;
    private static final double TAN_30 = Math.tan(Math.PI / 6.0);
    private static final double[] WALL_X = new double[6];
    private static final double[] WALL_Z = new double[6];

    private static final double BULB_X = (4.0 * Math.sin(Math.PI / 3.0) + 1.18) / 16.0;
    private static final double BULB_Y = 14.85 / 16.0;
    private static final double BULB_Z = 2.68 / 16.0;

    /** Where the coiled link leaves the jar, measured from its axis. */
    private static final double LINK_START = 5.9 / 16.0;
    private static final int LINK_SEGMENTS = 2;

    private static final double[] CYAN = rgb(0x78E8FF);
    private static final double[] WHITE = rgb(0xE8FCFF);
    private static final double[] VIOLET = rgb(0xB88CFF);
    private static final double[] DEEP = rgb(0x247CE0);
    /** The three streak tints, in the order used by {@link Column#tintIndex(int)}. */
    private static final double[][] STREAK_TINTS = {CYAN, WHITE, VIOLET};

    /** Keeps the waves of the triangle-like height oscillation just short of a hard corner. */
    private static final double TRIANGLE_SHARPNESS = 0.94;
    private static final double TRIANGLE_SCALE = Math.asin(TRIANGLE_SHARPNESS);

    static {
        for (int i = 0; i < 6; i++) {
            WALL_X[i] = -Math.sin(Math.PI / 3.0 * i);
            WALL_Z[i] = -Math.cos(Math.PI / 3.0 * i);
        }
    }

    private static final int CACHED_COLUMNS = 512;
    private final Column[] columns = new Column[CACHED_COLUMNS];

    // Working memory for one ribbon.
    private static final int MAX_POINTS = 9;
    private final double[] pointX = new double[MAX_POINTS];
    private final double[] pointY = new double[MAX_POINTS];
    private final double[] pointZ = new double[MAX_POINTS];
    private final double[] sideX = new double[MAX_POINTS];
    private final double[] sideY = new double[MAX_POINTS];
    private final double[] sideZ = new double[MAX_POINTS];
    private final double[] width = new double[MAX_POINTS];
    private final int[] color = new int[MAX_POINTS];

    /** Trail fade along the points of a streak, by segment count. */
    private static final double[] FADE_NEAR = new double[Detail.NEAR.streakSegments + 1];
    private static final double[] FADE_MID = new double[Detail.MID.streakSegments + 1];
    /** Width factors of the streak points, by detail index (0 near, 1 mid). */
    private static final double[][] WIDTH_FACTOR = new double[2][];
    /** Mixed streak colours before brightness, by detail index, tint index and point, three values per point. */
    private static final double[][][] BASE_COLOR = new double[2][3][];

    /** One period of the height oscillation of a streak, sampled for interpolation. */
    private static final int WAVE_TABLE_SIZE = 8192;
    private static final double WAVE_TABLE_SCALE = WAVE_TABLE_SIZE / TAU;
    private static final double[] WAVE_TABLE = new double[WAVE_TABLE_SIZE + 1];
    /** Sine and cosine sampled for interpolation, to avoid trigonometric calls per streak point. */
    private static final int TRIG_TABLE_SIZE = 4096;
    private static final double TRIG_TABLE_SCALE = TRIG_TABLE_SIZE / TAU;
    private static final double[] SIN_TABLE = new double[TRIG_TABLE_SIZE + 1];
    private static final double[] COS_TABLE = new double[TRIG_TABLE_SIZE + 1];
    /** Texture v coordinate of the streak points, by detail index. */
    private static final float[][] STREAK_V = new float[2][];

    static {
        for (int i = 0; i < FADE_NEAR.length; i++) {
            FADE_NEAR[i] = Math.pow(1.0 - (double) i / Detail.NEAR.streakSegments, 1.25);
        }
        for (int i = 0; i < FADE_MID.length; i++) {
            FADE_MID[i] = Math.pow(1.0 - (double) i / Detail.MID.streakSegments, 1.25);
        }
        initStreakColors(0, FADE_NEAR, Detail.NEAR.streakSegments);
        initStreakColors(1, FADE_MID, Detail.MID.streakSegments);
        for (int i = 0; i <= WAVE_TABLE_SIZE; i++) {
            WAVE_TABLE[i] = Math.asin(TRIANGLE_SHARPNESS * Math.sin(TAU * i / WAVE_TABLE_SIZE)) / TRIANGLE_SCALE;
        }
        for (int i = 0; i <= TRIG_TABLE_SIZE; i++) {
            double angle = TAU * i / TRIG_TABLE_SIZE;
            SIN_TABLE[i] = Math.sin(angle);
            COS_TABLE[i] = Math.cos(angle);
        }
    }

    private static void initStreakColors(int detailIndex, double[] fades, int segments) {
        int points = segments + 1;
        double[] width = new double[points];
        float[] vCoordinates = new float[points];
        for (int i = 0; i < points; i++) {
            width[i] = (0.4 + 1.1 * fades[i]) * (i == 0 ? 0.35 : 1.0);
            vCoordinates[i] = (float) i / segments;
        }
        WIDTH_FACTOR[detailIndex] = width;
        STREAK_V[detailIndex] = vCoordinates;
        for (int tint = 0; tint < STREAK_TINTS.length; tint++) {
            double[] from = STREAK_TINTS[tint];
            double[] colors = new double[points * 3];
            for (int i = 0; i < points; i++) {
                double amount = Math.max(0.0, 1.0 - 3.0 * i / segments);
                colors[i * 3] = from[0] + (WHITE[0] - from[0]) * amount;
                colors[i * 3 + 1] = from[1] + (WHITE[1] - from[1]) * amount;
                colors[i * 3 + 2] = from[2] + (WHITE[2] - from[2]) * amount;
            }
            BASE_COLOR[detailIndex][tint] = colors;
        }
    }

    // ---------------------------------------------------------------------
    // Soft light: back wall, core and links
    // ---------------------------------------------------------------------

    /**
     * Emits everything drawn with the soft profile: the light on the back wall, the core, and the link pulses.
     */
    public void emitSoft(View view, VertexSink sink) {
        double fill = clamp01(view.fill);
        double bottom = view.columnIndex == 0 ? 0.2 : view.columnIndex;
        double top = view.columnIndex == view.columnHeight - 1 ? view.columnHeight - 0.25 : view.columnIndex + 1;
        if (fill > 0.01) {
            this.emitWalls(view, sink, fill, bottom, top);
            this.emitCore(view, sink, fill, bottom, top);
        }
        if (fill > 0.02 && view.linkPulses) {
            if (view.linkEast) {
                this.emitLink(view, sink, fill, 1, 0);
            }
            if (view.linkWest) {
                this.emitLink(view, sink, fill, -1, 0);
            }
            if (view.linkSouth) {
                this.emitLink(view, sink, fill, 0, 1);
            }
            if (view.linkNorth) {
                this.emitLink(view, sink, fill, 0, -1);
            }
        }
    }

    private void emitWalls(View view, VertexSink sink, double fill, double bottom, double top) {
        double cameraX = view.cameraX - 0.5;
        double cameraY = view.cameraY - 0.5;
        double cameraZ = view.cameraZ - 0.5;
        // The wall is only 0.04 px behind this light. Further away that is less than the depth buffer can tell apart.
        double distance = Math.sqrt(cameraX * cameraX + cameraY * cameraY + cameraZ * cameraZ);
        double apothem = WALL_APOTHEM - Math.min(0.04, Math.max(0.0, distance - 8.0) * 0.0008);
        double half = apothem * TAN_30;
        double strength = Math.pow(fill, 0.9);
        for (int i = 0; i < 6; i++) {
            double nx = WALL_X[i];
            double nz = WALL_Z[i];
            if (nx * cameraX + nz * cameraZ > apothem) {
                continue; // seen from outside, where the glass is
            }
            double side = i % 2 == 0 ? 1.0 : 0.8;
            int topColor = mixed(DEEP, CYAN, 0.45 * fill, strength * wallWave(top, view.time) * side);
            int bottomColor = mixed(DEEP, CYAN, 0.45 * fill, strength * wallWave(bottom, view.time) * side);
            double x = nx * apothem;
            double z = nz * apothem;
            double sx = nz * half;
            double sz = -nx * half;
            put(view, sink, x - sx, top, z - sz, 0.5F, 0.0F, topColor);
            put(view, sink, x + sx, top, z + sz, 0.5F, 0.0F, topColor);
            put(view, sink, x + sx, bottom, z + sz, 0.5F, 1.0F, bottomColor);
            put(view, sink, x - sx, bottom, z - sz, 0.5F, 1.0F, bottomColor);
        }
    }

    private static double wallWave(double y, double time) {
        return 0.62 + 0.10 * Math.sin(TAU * (y * 0.5 - time * 0.35));
    }

    private void emitCore(View view, VertexSink sink, double fill, double bottom, double top) {
        int segments = view.detail.coreSegments;
        int points = segments + 1;
        for (int i = 0; i < points; i++) {
            this.pointX[i] = 0.0;
            this.pointY[i] = bottom + (top - bottom) * i / segments;
            this.pointZ[i] = 0.0;
        }

        double haze = Math.pow(fill, 0.8);
        for (int i = 0; i < points; i++) {
            this.width[i] = 0.30;
            this.color[i] = mixed(DEEP, CYAN, 0.3 * fill, (0.14 + 0.3 * haze) * haze * columnEnd(view, this.pointY[i]));
        }
        this.emitRibbon(view, sink, points, false);

        double body = 0.62 * Math.pow(fill, 1.1);
        for (int i = 0; i < points; i++) {
            this.width[i] = 0.04 + 0.07 * fill;
            this.color[i] = mixed(DEEP, CYAN, fill, body * coreWave(this.pointY[i], view.time) * columnEnd(view, this.pointY[i]));
        }
        this.emitRibbon(view, sink, points, false);

        if (fill > 0.45) {
            double heart = 0.85 * smoothstep(0.45, 1.0, fill);
            for (int i = 0; i < points; i++) {
                this.width[i] = 0.012 + 0.03 * fill;
                this.color[i] = mixed(WHITE, WHITE, 0.0, heart * coreWave(this.pointY[i] + 0.3, view.time) * columnEnd(view, this.pointY[i]));
            }
            this.emitRibbon(view, sink, points, false);
        }
    }

    private static double coreWave(double y, double time) {
        return 0.82 + 0.18 * Math.sin(TAU * (y * 0.8 - time * 0.9));
    }

    /**
     * The core gets darker where it touches the bottom and the lid of the column.
     */
    private static double columnEnd(View view, double y) {
        return y > 0.3 && y < view.columnHeight - 0.35 ? 1.0 : 0.55;
    }

    /**
     * One half of a link. The pulse leaves the joint in the middle of the shared face and runs to both jars.
     */
    private void emitLink(View view, VertexSink sink, double fill, int stepX, int stepZ) {
        int points = LINK_SEGMENTS + 1;
        // The two halves belong to different blocks, so the phase comes from the face they share.
        double joint = (double) view.worldX + view.worldY + view.worldZ + (stepX + stepZ > 0 ? 1 : 0);
        double height = view.columnIndex + 0.5;
        double cameraX = view.cameraX - 0.5;
        double cameraY = view.cameraY + view.columnIndex;
        double cameraZ = view.cameraZ - 0.5;
        for (int layer = 0; layer < 2; layer++) {
            double lift = layer == 0 ? 0.078 : 0.13;
            for (int i = 0; i < points; i++) {
                double along = LINK_START + (0.5 - LINK_START) * i / LINK_SEGMENTS;
                double x = stepX * along;
                double z = stepZ * along;
                double dx = cameraX - x;
                double dy = cameraY - height;
                double dz = cameraZ - z;
                double scale = lift / (Math.sqrt(dx * dx + dy * dy + dz * dz) + 1.0e-9);
                this.pointX[i] = x + dx * scale;
                this.pointY[i] = height + dy * scale;
                this.pointZ[i] = z + dz * scale;

                double fromJoint = (0.5 - along) * 2.0;
                double wave = Math.max(0.0, Math.sin(TAU * (fromJoint * 0.9 + view.time * 0.8 + 0.37 * joint)));
                double glow = 0.22 + 0.78 * wave * wave;
                if (layer == 0) {
                    this.width[i] = 0.075;
                    this.color[i] = mixed(CYAN, WHITE, glow, glow * (0.45 + 0.55 * fill));
                } else {
                    this.width[i] = 0.19;
                    this.color[i] = mixed(CYAN, CYAN, 0.0, glow * glow * (0.25 + 0.6 * fill));
                }
            }
            this.emitRibbon(view, sink, points, false);
        }
    }

    // ---------------------------------------------------------------------
    // Streaks
    // ---------------------------------------------------------------------

    /**
     * Emits the trails of the light streaks, drawn with the mercury flux beam texture.
     */
    public void emitStreaks(View view, VertexSink sink) {
        int segments = view.detail.streakSegments;
        if (!view.streaks || segments == 0 || view.streakStrength <= 0.0) {
            return;
        }
        double fill = clamp01(view.fill);
        Column column = this.column(view);
        column.prepareStreaks(view, fill, segments, this);
        column.emitStreakSlice(view.columnIndex, sink);
    }

    /**
     * Same as {@link #emitStreaks(View, VertexSink)}, but passes the cached float vertices on unchanged.
     */
    public void emitStreaksPrimitive(View view, FloatVertexSink sink) {
        int segments = view.detail.streakSegments;
        if (!view.streaks || segments == 0 || view.streakStrength <= 0.0) {
            return;
        }
        double fill = clamp01(view.fill);
        Column column = this.column(view);
        column.prepareStreaks(view, fill, segments, this);
        column.emitStreakSlicePrimitive(view.columnIndex, sink);
    }

    /**
     * Computes the trails of all awake streaks of the column once and buckets their segments by the block they fall
     * into, so every block of the column only replays its share and the trigonometry is not repeated per block.
     */
    private void buildStreakCache(Column column, View view, double fill, int segments) {
        double camX = view.cameraX - 0.5;
        double camY = view.cameraY + view.columnIndex;
        double camZ = view.cameraZ - 0.5;
        column.cacheTime = view.time;
        column.cacheFill = fill;
        column.cacheDetail = view.detail;
        column.cacheCameraX = camX;
        column.cacheCameraY = camY;
        column.cacheCameraZ = camZ;
        column.cacheStrength = view.streakStrength;
        int stride = Math.max(1, view.streakStride);
        column.cacheStride = stride;
        for (int i = 0; i < column.slices.length; i++) {
            Slice slice = column.slices[i];
            if (slice != null) {
                slice.vertices = 0;
            }
        }
        int points = segments + 1;
        int detailIndex = segments == Detail.NEAR.streakSegments ? 0 : 1;
        double[] fades = segments == Detail.NEAR.streakSegments ? FADE_NEAR : FADE_MID;
        float[] vCoordinates = STREAK_V[detailIndex];
        double trailScale = 0.8 + 0.35 * fill;
        double widthScale = 1.0 + 0.35 * fill;
        for (int k = 0; k < column.count; k += stride) {
            double strength = column.strength(k, fill) * view.streakStrength;
            if (strength < 0.01) {
                continue;
            }
            double length = column.trail[k] * trailScale;
            column.trail(k, view.time, length, segments, fades, strength, widthScale, this);
            column.headX[k] = this.pointX[0];
            column.headY[k] = this.pointY[0];
            column.headZ[k] = this.pointZ[0];
            this.computeSides(camX, camY, camZ, points);
            for (int i = 0; i < points - 1; i++) {
                int j = i + 1;
                double middle = (this.pointY[i] + this.pointY[j]) * 0.5;
                int sliceIndex = (int) middle;
                if (sliceIndex < 0 || sliceIndex >= column.height) {
                    continue;
                }
                Slice slice = column.slices[sliceIndex];
                if (slice == null) {
                    slice = new Slice();
                    column.slices[sliceIndex] = slice;
                }
                float v0 = vCoordinates[i];
                float v1 = vCoordinates[j];
                slice.ensureCapacity(slice.vertices + 4);
                slice.add4(
                        this.pointX[i] - this.sideX[i] + 0.5, this.pointY[i] - this.sideY[i] - sliceIndex, this.pointZ[i] - this.sideZ[i] + 0.5, 0.0F, v0, this.color[i],
                        this.pointX[i] + this.sideX[i] + 0.5, this.pointY[i] + this.sideY[i] - sliceIndex, this.pointZ[i] + this.sideZ[i] + 0.5, 1.0F, v0, this.color[i],
                        this.pointX[j] + this.sideX[j] + 0.5, this.pointY[j] + this.sideY[j] - sliceIndex, this.pointZ[j] + this.sideZ[j] + 0.5, 1.0F, v1, this.color[j],
                        this.pointX[j] - this.sideX[j] + 0.5, this.pointY[j] - this.sideY[j] - sliceIndex, this.pointZ[j] - this.sideZ[j] + 0.5, 0.0F, v1, this.color[j]);
            }
        }
        column.headTime = view.time;
        column.headFill = fill;
        column.headStrength = view.streakStrength;
        column.headComplete = false;
    }

    /**
     * Emits the glowing heads of the streaks and the halos of the bulbs, drawn with the mercury flux glow texture.
     */
    public void emitGlows(View view, VertexSink sink) {
        double fill = clamp01(view.fill);
        if (view.streakHeads && view.detail.streakSegments > 0 && view.streakStrength > 0.0) {
            Column column = this.column(view);
            if (!column.hasHeads(view.time, fill, view.streakStrength)) {
                column.prepareHeads(view.time);
            }
            int stride = Math.max(1, view.streakStride);
            for (int k = 0; k < column.count; k += stride) {
                double strength = column.strength(k, fill) * view.streakStrength;
                if (strength < 0.01) {
                    continue;
                }
                double y = column.headY[k];
                if (y < view.columnIndex || y >= view.columnIndex + 1) {
                    continue;
                }
                this.emitBillboard(view, sink, column.headX[k], y, column.headZ[k], 0.036 + 0.016 * fill, 0.0,
                        mixed(column.tint(k), WHITE, 0.4, strength * 0.9));
            }
        }
        if (view.columnIndex == view.columnHeight - 1 && fill > 0.02) {
            for (int i = 0; i < 4; i++) {
                double flicker = 0.92 + 0.08 * Math.sin(view.time * 9.0 + i * 1.7);
                this.emitBillboard(view, sink,
                        i < 2 ? -BULB_X : BULB_X, view.columnIndex + BULB_Y, i % 2 == 0 ? -BULB_Z : BULB_Z,
                        0.13 + 0.05 * fill, 0.09,
                        mixed(CYAN, WHITE, fill, (0.12 + 0.88 * fill) * flicker));
            }
        }
    }

    private Column column(View view) {
        int seed = view.worldX * 0x2545F491 ^ view.worldZ * 0x5851F42D;
        int hash = seed * 0x9E3779B1 + view.columnHeight * 0x85EBCA77;
        int initialSlot = (hash ^ hash >>> 16) & CACHED_COLUMNS - 1;
        int slot = initialSlot;
        for (int probe = 0; probe < CACHED_COLUMNS; probe++) {
            Column column = this.columns[slot];
            if (column == null) {
                column = new Column(seed, view.columnHeight);
                this.columns[slot] = column;
                return column;
            }
            if (column.seed == seed && column.height == view.columnHeight) {
                return column;
            }
            slot = (slot + 1) & CACHED_COLUMNS - 1;
        }
        // More distinct columns than slots: reuse the home slot instead of growing without bound.
        Column column = new Column(seed, view.columnHeight);
        this.columns[initialSlot] = column;
        return column;
    }

    /**
     * Vertex buffer of one block slice of a column, in block-local coordinates.
     */
    private static final class Slice {
        float[] data = new float[0];
        int[] colors = new int[0];
        int vertices;

        void ensureCapacity(int capacity) {
            if (capacity <= this.colors.length) {
                return;
            }
            int grown = Math.max(capacity, Math.max(64, this.colors.length * 2));
            float[] oldData = this.data;
            this.data = new float[grown * 5];
            System.arraycopy(oldData, 0, this.data, 0, this.vertices * 5);
            this.colors = Arrays.copyOf(this.colors, grown);
        }

        void add4(double x0, double y0, double z0, float u0, float v0, int c0,
                  double x1, double y1, double z1, float u1, float v1, int c1,
                  double x2, double y2, double z2, float u2, float v2, int c2,
                  double x3, double y3, double z3, float u3, float v3, int c3) {
            int index = this.vertices;
            int offset = index * 5;
            float[] d = this.data;
            d[offset] = (float) x0;
            d[offset + 1] = (float) y0;
            d[offset + 2] = (float) z0;
            d[offset + 3] = u0;
            d[offset + 4] = v0;
            d[offset + 5] = (float) x1;
            d[offset + 6] = (float) y1;
            d[offset + 7] = (float) z1;
            d[offset + 8] = u1;
            d[offset + 9] = v1;
            d[offset + 10] = (float) x2;
            d[offset + 11] = (float) y2;
            d[offset + 12] = (float) z2;
            d[offset + 13] = u2;
            d[offset + 14] = v2;
            d[offset + 15] = (float) x3;
            d[offset + 16] = (float) y3;
            d[offset + 17] = (float) z3;
            d[offset + 18] = u3;
            d[offset + 19] = v3;
            int[] cs = this.colors;
            cs[index] = c0;
            cs[index + 1] = c1;
            cs[index + 2] = c2;
            cs[index + 3] = c3;
            this.vertices = index + 4;
        }
    }

    /**
     * The streaks of one column of batteries, the parameters of their paths and the last computed geometry, shared by
     * all blocks of the column.
     */
    private static final class Column {
        final int seed;
        final int height;
        final int count;
        final double middle;
        /** Order in which the streaks wake up as the bank fills, 0..1. */
        final double[] rank;
        final double[] spin;
        final double[] spinPhase;
        final double[] amplitude;
        final double[] climb;
        final double[] climbPhase;
        final double[] radius;
        final double[] breath;
        final double[] breathPhase;
        final double[] trail;
        final double[] width;
        final double[] headX;
        final double[] headY;
        final double[] headZ;
        double headTime = Double.NaN;
        double headFill;
        double headStrength;
        boolean headComplete;

        final Slice[] slices;
        double cacheTime = Double.NaN;
        double cacheFill;
        Detail cacheDetail = Detail.FAR;
        double cacheCameraX;
        double cacheCameraY;
        double cacheCameraZ;
        double cacheStrength;
        int cacheStride = 1;

        Column(int seed, int height) {
            this.seed = seed;
            this.height = height;
            this.count = STREAKS_PER_BLOCK * height;
            this.rank = new double[this.count];
            this.spin = new double[this.count];
            this.spinPhase = new double[this.count];
            this.amplitude = new double[this.count];
            this.climb = new double[this.count];
            this.climbPhase = new double[this.count];
            this.radius = new double[this.count];
            this.breath = new double[this.count];
            this.breathPhase = new double[this.count];
            this.trail = new double[this.count];
            this.width = new double[this.count];
            this.headX = new double[this.count];
            this.headY = new double[this.count];
            this.headZ = new double[this.count];
            this.slices = new Slice[height];

            double low = 0.225;
            double high = height - 0.285;
            this.middle = (low + high) / 2.0;
            // Any step that shares no divisor with the count visits every rank once.
            int step = this.count % 5 != 0 ? 5 : this.count % 11 != 0 ? 11 : 13;
            for (int k = 0; k < this.count; k++) {
                double order = (double) ((long) k * step % this.count) / this.count;
                this.rank[k] = order;
                // Lazy streaks wake first, fast ones last.
                this.spin[k] = (isCounter(k) ? -1.0 : 1.0) * (1.5 + 4.6 * order + 0.8 * random(seed, k, 0));
                this.spinPhase[k] = random(seed, k, 1) * TAU;
                this.amplitude[k] = (high - low) / 2.0 * (1.0 - 0.12 * random(seed, k, 2));
                this.climb[k] = (0.42 + 0.75 * order + 0.25 * random(seed, k, 3)) / Math.max(0.2, this.amplitude[k]);
                this.climbPhase[k] = random(seed, k, 4) * TAU;
                this.radius[k] = STREAK_RADIUS * (0.60 + 0.16 * random(seed, k, 5));
                this.breath[k] = 0.9 + 1.3 * random(seed, k, 6);
                this.breathPhase[k] = random(seed, k, 7) * TAU;
                this.trail[k] = 0.85 - 0.38 * order;
                this.width[k] = 0.012 + 0.006 * random(seed, k, 8);
            }
        }

        /**
         * One in five flies against the vortex, in violet.
         */
        private static boolean isCounter(int k) {
            return k % 5 == 3;
        }

        int tintIndex(int k) {
            return isCounter(k) ? 2 : k % 5 == 1 ? 1 : 0;
        }

        double[] tint(int k) {
            return STREAK_TINTS[this.tintIndex(k)];
        }

        /**
         * Brightness of a streak. Every streak fades in over a short range of fill; the first one never sleeps completely.
         */
        double strength(int k, double fill) {
            if (k == 0) {
                return 0.38 + 0.62 * smoothstep(0.0, 0.12, fill);
            }
            double start = this.rank[k] * 0.93;
            return smoothstep(start, start + 0.07, fill) * (0.7 + 0.3 * fill);
        }

        void prepareStreaks(View view, double fill, int segments, MercuryFluxBatteryLight light) {
            double camX = view.cameraX - 0.5;
            double camY = view.cameraY + view.columnIndex;
            double camZ = view.cameraZ - 0.5;
            // Blocks of one column differ by integer offsets, so their camera coordinates can differ in the last bit.
            if (this.cacheDetail == view.detail
                    && this.cacheStride == Math.max(1, view.streakStride)
                    && near(this.cacheTime, view.time)
                    && near(this.cacheFill, fill)
                    && near(this.cacheCameraX, camX)
                    && near(this.cacheCameraY, camY)
                    && near(this.cacheCameraZ, camZ)
                    && near(this.cacheStrength, view.streakStrength)) {
                return;
            }
            light.buildStreakCache(this, view, fill, segments);
        }

        boolean hasHeads(double time, double fill, double strength) {
            return near(this.headTime, time)
                    && (this.headComplete || (fill <= this.headFill && strength <= this.headStrength));
        }

        void prepareHeads(double time) {
            if (this.headComplete && near(this.headTime, time)) {
                return;
            }
            this.headTime = time;
            this.headComplete = true;
            this.headFill = 1.0;
            this.headStrength = Double.POSITIVE_INFINITY;
            for (int k = 0; k < this.count; k++) {
                double angleNorm = trigNorm(this.spinPhase[k] + this.spin[k] * time);
                double breathNorm = trigNorm(this.breathPhase[k] + this.breath[k] * time);
                double distance = this.radius[k] + STREAK_RADIUS * 0.24 * trigLookup(SIN_TABLE, breathNorm);
                this.headX[k] = trigLookup(COS_TABLE, angleNorm) * distance;
                this.headY[k] = this.middle + this.amplitude[k] * wave(this.climbPhase[k] + this.climb[k] * time);
                this.headZ[k] = trigLookup(SIN_TABLE, angleNorm) * distance;
            }
        }

        /**
         * Evaluates the trail of one streak at the requested points, stepping the angles by rotation so only a few
         * trigonometric functions are needed per streak.
         */
        void trail(int k, double time, double length, int segments, double[] fades, double strength, double widthScale,
                   MercuryFluxBatteryLight out) {
            double step = length / segments;
            double angle = this.spinPhase[k] + this.spin[k] * time;
            double breath = this.breathPhase[k] + this.breath[k] * time;
            double climb = this.climbPhase[k] + this.climb[k] * time;
            double stepAngle = -this.spin[k] * step;
            double stepBreath = -this.breath[k] * step;
            double stepClimb = -this.climb[k] * step * WAVE_TABLE_SCALE;
            double angleNorm = trigNorm(angle);
            double breathNorm = trigNorm(breath);
            double stepAngleNorm = trigNorm(stepAngle);
            double stepBreathNorm = trigNorm(stepBreath);
            double cosAngle = trigLookup(COS_TABLE, angleNorm);
            double sinAngle = trigLookup(SIN_TABLE, angleNorm);
            double cosBreath = trigLookup(COS_TABLE, breathNorm);
            double sinBreath = trigLookup(SIN_TABLE, breathNorm);
            double cosStepAngle = trigLookup(COS_TABLE, stepAngleNorm);
            double sinStepAngle = trigLookup(SIN_TABLE, stepAngleNorm);
            double cosStepBreath = trigLookup(COS_TABLE, stepBreathNorm);
            double sinStepBreath = trigLookup(SIN_TABLE, stepBreathNorm);
            double phase = climb * WAVE_TABLE_SCALE;
            phase -= Math.floor(phase / WAVE_TABLE_SIZE) * WAVE_TABLE_SIZE;
            int detailIndex = segments == Detail.NEAR.streakSegments ? 0 : 1;
            double[] widthFactor = WIDTH_FACTOR[detailIndex];
            float[] vCoordinates = STREAK_V[detailIndex];
            double[] baseColor = BASE_COLOR[detailIndex][this.tintIndex(k)];
            int points = segments + 1;
            for (int i = 0; i < points; i++) {
                double radius = this.radius[k] + STREAK_RADIUS * 0.24 * sinBreath;
                out.pointX[i] = cosAngle * radius;
                out.pointY[i] = this.middle + this.amplitude[k] * waveNormalised(phase);
                out.pointZ[i] = sinAngle * radius;
                double brightness = strength * fades[i];
                out.width[i] = this.width[k] * widthFactor[i] * widthScale;
                int colorOffset = i * 3;
                out.color[i] = 0xFF000000
                        | channel(baseColor[colorOffset] * brightness) << 16
                        | channel(baseColor[colorOffset + 1] * brightness) << 8
                        | channel(baseColor[colorOffset + 2] * brightness);
                double nextCosAngle = cosAngle * cosStepAngle - sinAngle * sinStepAngle;
                sinAngle = sinAngle * cosStepAngle + cosAngle * sinStepAngle;
                cosAngle = nextCosAngle;
                double nextCosBreath = cosBreath * cosStepBreath - sinBreath * sinStepBreath;
                sinBreath = sinBreath * cosStepBreath + cosBreath * sinStepBreath;
                cosBreath = nextCosBreath;
                phase += stepClimb;
                if (phase < 0.0) {
                    phase += WAVE_TABLE_SIZE;
                } else if (phase >= WAVE_TABLE_SIZE) {
                    phase -= WAVE_TABLE_SIZE;
                }
            }
        }

        void emitStreakSlice(int index, VertexSink sink) {
            if (index < 0 || index >= this.slices.length) {
                return;
            }
            Slice slice = this.slices[index];
            if (slice == null) {
                return;
            }
            int[] cs = slice.colors;
            float[] d = slice.data;
            int count = slice.vertices;
            for (int i = 0, offset = 0; i < count; i++, offset += 5) {
                sink.vertex(d[offset], d[offset + 1], d[offset + 2], d[offset + 3], d[offset + 4], cs[i]);
            }
        }

        void emitStreakSlicePrimitive(int index, FloatVertexSink sink) {
            if (index < 0 || index >= this.slices.length) {
                return;
            }
            Slice slice = this.slices[index];
            if (slice == null) {
                return;
            }
            int[] cs = slice.colors;
            float[] d = slice.data;
            int count = slice.vertices;
            for (int i = 0, offset = 0; i < count; i++, offset += 5) {
                sink.vertex(d[offset], d[offset + 1], d[offset + 2], d[offset + 3], d[offset + 4], cs[i]);
            }
        }

    }

    /**
     * Height oscillation of a streak at the given phase, in radians.
     */
    private static double wave(double phase) {
        double normalised = phase * WAVE_TABLE_SCALE;
        normalised -= Math.floor(normalised / WAVE_TABLE_SIZE) * WAVE_TABLE_SIZE;
        return waveNormalised(normalised);
    }

    private static double waveNormalised(double phase) {
        int index = (int) phase;
        if (index >= WAVE_TABLE_SIZE) {
            return WAVE_TABLE[WAVE_TABLE_SIZE];
        }
        double fraction = phase - index;
        double low = WAVE_TABLE[index];
        return low + (WAVE_TABLE[index + 1] - low) * fraction;
    }

    private static double trigNorm(double phase) {
        double normalised = phase * TRIG_TABLE_SCALE;
        return normalised - Math.floor(normalised / TRIG_TABLE_SIZE) * TRIG_TABLE_SIZE;
    }

    private static double trigLookup(double[] table, double normalised) {
        int index = (int) normalised;
        if (index >= TRIG_TABLE_SIZE) {
            return table[TRIG_TABLE_SIZE];
        }
        double fraction = normalised - index;
        double low = table[index];
        return low + (table[index + 1] - low) * fraction;
    }

    // ---------------------------------------------------------------------
    // Primitives
    // ---------------------------------------------------------------------

    /**
     * Computes the camera facing half-width vectors of the prepared points.
     */
    private void computeSides(double cameraX, double cameraY, double cameraZ, int points) {
        for (int i = 0; i < points; i++) {
            int next = Math.min(i + 1, points - 1);
            int previous = Math.max(i - 1, 0);
            double tx = this.pointX[next] - this.pointX[previous];
            double ty = this.pointY[next] - this.pointY[previous];
            double tz = this.pointZ[next] - this.pointZ[previous];
            double cx = cameraX - this.pointX[i];
            double cy = cameraY - this.pointY[i];
            double cz = cameraZ - this.pointZ[i];
            double x = ty * cz - tz * cy;
            double y = tz * cx - tx * cz;
            double z = tx * cy - ty * cx;
            double scale = this.width[i] / (Math.sqrt(x * x + y * y + z * z) + 1.0e-12);
            this.sideX[i] = x * scale;
            this.sideY[i] = y * scale;
            this.sideZ[i] = z * scale;
        }
    }

    /**
     * Emits a camera facing band through the prepared points.
     *
     * @param sliced only emit the segments whose middle is inside the height slice of the block
     */
    private void emitRibbon(View view, VertexSink sink, int points, boolean sliced) {
        double cameraX = view.cameraX - 0.5;
        double cameraY = view.cameraY + view.columnIndex;
        double cameraZ = view.cameraZ - 0.5;
        this.computeSides(cameraX, cameraY, cameraZ, points);
        for (int i = 0; i < points - 1; i++) {
            int j = i + 1;
            if (sliced) {
                double middle = (this.pointY[i] + this.pointY[j]) / 2.0;
                if (middle < view.columnIndex || middle >= view.columnIndex + 1) {
                    continue;
                }
            }
            float v0 = (float) i / (points - 1);
            float v1 = (float) j / (points - 1);
            put(view, sink, this.pointX[i] - this.sideX[i], this.pointY[i] - this.sideY[i], this.pointZ[i] - this.sideZ[i], 0.0F, v0, this.color[i]);
            put(view, sink, this.pointX[i] + this.sideX[i], this.pointY[i] + this.sideY[i], this.pointZ[i] + this.sideZ[i], 1.0F, v0, this.color[i]);
            put(view, sink, this.pointX[j] + this.sideX[j], this.pointY[j] + this.sideY[j], this.pointZ[j] + this.sideZ[j], 1.0F, v1, this.color[j]);
            put(view, sink, this.pointX[j] - this.sideX[j], this.pointY[j] - this.sideY[j], this.pointZ[j] - this.sideZ[j], 0.0F, v1, this.color[j]);
        }
    }

    /**
     * Emits a camera facing square, moved towards the camera by {@code lift}.
     */
    private void emitBillboard(View view, VertexSink sink, double x, double y, double z, double size, double lift, int color) {
        double fx = view.cameraX - 0.5 - x;
        double fy = view.cameraY + view.columnIndex - y;
        double fz = view.cameraZ - 0.5 - z;
        double length = Math.sqrt(fx * fx + fy * fy + fz * fz) + 1.0e-9;
        fx /= length;
        fy /= length;
        fz /= length;
        // right = forward x up, with a fallback when looking straight down
        double rx = -fz;
        double rz = fx;
        double flat = Math.sqrt(rx * rx + rz * rz);
        if (flat < 1.0e-4) {
            rx = 1.0;
            rz = 0.0;
        } else {
            rx /= flat;
            rz /= flat;
        }
        double ux = -rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy;
        x += fx * lift;
        y += fy * lift;
        z += fz * lift;
        rx *= size;
        rz *= size;
        ux *= size;
        uy *= size;
        uz *= size;
        put(view, sink, x - rx - ux, y - uy, z - rz - uz, 0.0F, 1.0F, color);
        put(view, sink, x + rx - ux, y - uy, z + rz - uz, 1.0F, 1.0F, color);
        put(view, sink, x + rx + ux, y + uy, z + rz + uz, 1.0F, 0.0F, color);
        put(view, sink, x - rx + ux, y + uy, z - rz + uz, 0.0F, 0.0F, color);
    }

    /**
     * Converts from the column (origin on its axis, at the bottom) to the block.
     */
    private static void put(View view, VertexSink sink, double x, double y, double z, float u, float v, int color) {
        sink.vertex(x + 0.5, y - view.columnIndex, z + 0.5, u, v, color);
    }

    // ---------------------------------------------------------------------
    // Math
    // ---------------------------------------------------------------------

    private static double random(int seed, int k, int j) {
        int h = seed * 0x9E3779B1 + k * 0x85EBCA77 + j * 0xC2B2AE3D;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return (h & 0xFFFFFFFFL) / 4294967296.0;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) <= 1.0e-9;
    }

    private static double clamp01(double value) {
        return Math.min(1.0, Math.max(0.0, value));
    }

    private static double smoothstep(double from, double to, double value) {
        double t = clamp01((value - from) / (to - from));
        return t * t * (3.0 - 2.0 * t);
    }

    private static double[] rgb(int color) {
        return new double[]{(color >> 16 & 0xFF) / 255.0, (color >> 8 & 0xFF) / 255.0, (color & 0xFF) / 255.0};
    }

    /**
     * @return the mix of two colours, scaled by the brightness, as an opaque ARGB colour
     */
    private static int mixed(double[] from, double[] to, double amount, double brightness) {
        int red = channel((from[0] + (to[0] - from[0]) * amount) * brightness);
        int green = channel((from[1] + (to[1] - from[1]) * amount) * brightness);
        int blue = channel((from[2] + (to[2] - from[2]) * amount) * brightness);
        return 0xFF000000 | red << 16 | green << 8 | blue;
    }

    private static int channel(double value) {
        return (int) (clamp01(value) * 255.0 + 0.5);
    }
}
