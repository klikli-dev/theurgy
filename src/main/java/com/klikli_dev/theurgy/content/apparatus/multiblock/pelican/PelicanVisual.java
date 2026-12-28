// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pelican;

import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.CondensationVisual;

/**
 * Pure maths for the Pelican vessel and siphon contents visual: the fluid level in the glass belly,
 * the evaporant-to-result colour shift, and the gas density in the dipping retort.
 * <p>
 * The belly never tilts, so its surface stays flat. Every job flows in from the floor over
 * {@link #FILL_IN_TICKS} ticks, so contents never pop in at full level (and after a hand-over the
 * surface dips with the drain before rising again). Once flowing in, a job with an evaporant sinks
 * slightly from {@link #START_LEVEL_PX} to {@link #END_LEVEL_PX} as gas rises into the siphon; the
 * surface stays above the mid bands (7.5-8.5 px) that hide levels from straight on. A job without
 * an evaporant only shows the result, filling up from the lowest clearly visible level
 * ({@link #FILL_START_PX}) to {@link #START_LEVEL_PX}. Once a job has circulated, its level and
 * colour stay put until the job is handed over, when the contents drain away over
 * {@link #DRAIN_TICKS} ticks.
 * <p>
 * No Minecraft types: callers resolve fluid colours and pass plain ARGB ints, and reuse
 * {@link CondensationVisual#interpolatedProgress} for client-side interpolation. Every value is a pure
 * function of progress, so a pause (progress frozen) freezes the visual instead of resetting it.
 */
public final class PelicanVisual {

    /** Floor of the glass belly in model pixels. */
    public static final float FLOOR_PX = 4.9F;

    /** Full level of the glass belly in model pixels. */
    public static final float FULL_PX = 10.1F;

    /** Lowest level clearly visible through the glass from straight on. */
    public static final float FILL_START_PX = 5.9F;

    /** Vessel surface level at the start of a circulation job, in model pixels. */
    public static final float START_LEVEL_PX = 9.8F;

    /** Vessel surface level at the end of a circulation job with an evaporant, in model pixels. */
    public static final float END_LEVEL_PX = 8.8F;

    /** Fraction of the job after which the siphon gas has built up fully. */
    public static final float GAS_FILL_END = 0.15F;

    /** Ticks over which handed-over contents drain away (~0.5 s). */
    public static final int DRAIN_TICKS = 10;

    /** Ticks over which a new job flows in from the floor before settling into its steady level. */
    public static final int FILL_IN_TICKS = 10;

    private PelicanVisual() {
    }

    private static float smoothstep(float t) {
        float clamped = Math.max(0.0F, Math.min(1.0F, t));
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }

    private static float easeOutCubic(float t) {
        float clamped = Math.max(0.0F, Math.min(1.0F, t));
        return 1.0F - (float) Math.pow(1.0F - clamped, 3);
    }

    /** Job progress as a fraction of {@code circulationTicks}, clamped to {@code [0, 1]}. */
    public static float normalizedProgress(double progress, int circulationTicks) {
        if (circulationTicks <= 0) {
            return 0.0F;
        }
        return (float) Math.max(0.0, Math.min(1.0, progress / (double) circulationTicks));
    }

    /**
     * Vessel surface level in model pixels. The first {@link #FILL_IN_TICKS} ticks flow in from the
     * floor ({@link #FLOOR_PX}) to the steady level at that progress, so the level never pops in at
     * full height; afterwards the steady level applies: with an evaporant it sinks from
     * {@link #START_LEVEL_PX} to {@link #END_LEVEL_PX} over the job, without one it fills up from
     * {@link #FILL_START_PX} to {@link #START_LEVEL_PX}, easing out so it rises quickly at first.
     * The fill-in joins the steady curve at its value at the fill-in end, so the level is continuous
     * there; for jobs shorter than {@link #FILL_IN_TICKS} the whole job is fill-in and still ends
     * at the steady end level.
     */
    public static float vesselLevelPx(double progress, int circulationTicks, boolean hasEvaporant) {
        int fillTicks = Math.min(FILL_IN_TICKS, Math.max(1, circulationTicks));
        if (progress <= fillTicks) {
            float join = steadyLevelPx(fillTicks, circulationTicks, hasEvaporant);
            return FLOOR_PX + (join - FLOOR_PX) * easeOutCubic((float) Math.max(0.0, progress) / fillTicks);
        }
        return steadyLevelPx(progress, circulationTicks, hasEvaporant);
    }

    /** Steady level (without fill-in) at the given progress, clamped to the job's progress range. */
    private static float steadyLevelPx(double progress, int circulationTicks, boolean hasEvaporant) {
        float fraction = normalizedProgress(progress, circulationTicks);
        if (hasEvaporant) {
            return START_LEVEL_PX + (END_LEVEL_PX - START_LEVEL_PX) * fraction;
        }
        return FILL_START_PX + (START_LEVEL_PX - FILL_START_PX) * easeOutCubic(fraction);
    }

    /**
     * Colour shift from evaporant to result, in {@code [0, 1]}: 0 is the evaporant, 1 the result.
     * Always 1 when the job has no evaporant, so the result alone is shown.
     */
    public static float colourShift(double progress, int circulationTicks, boolean hasEvaporant) {
        if (!hasEvaporant) {
            return 1.0F;
        }
        return smoothstep(normalizedProgress(progress, circulationTicks));
    }

    /**
     * Siphon gas density in {@code [0, 1]}: builds up over the first {@link #GAS_FILL_END} of the job,
     * then stays full while circulating and once circulated. Callers fade it with the drain alpha when
     * a handed-over job drains away.
     */
    public static float gasDensity(double progress, int circulationTicks, boolean circulated) {
        if (circulated) {
            return 1.0F;
        }
        return smoothstep(normalizedProgress(progress, circulationTicks) / GAS_FILL_END);
    }

    /**
     * Opaque gas colour at the given shift, interpolating from the evaporant's representative colour
     * to the result's and lightening towards white (as in {@link CondensationVisual#gasColor}).
     * Without an evaporant the gas takes the result colour directly.
     */
    public static int gasColor(int evaporantColor, int resultColor, float shift, boolean hasEvaporant) {
        if (!hasEvaporant) {
            return CondensationVisual.gasColor(resultColor, resultColor, 0.0F);
        }
        return CondensationVisual.gasColor(evaporantColor, resultColor, shift);
    }

    /**
     * Alpha fraction of the evaporant layer in the vessel crossfade: 1 at shift 0 fading to 0 at
     * shift 1. The renderer draws the result layer first at full opacity and the evaporant layer
     * on top with this alpha, so the total stays opaque at every shift (unlike blending two
     * half-alpha layers, which would peak at 75% opacity halfway through).
     */
    public static float crossfadeEvaporantAlpha(float shift) {
        return 1.0F - Math.max(0.0F, Math.min(1.0F, shift));
    }

    /** Sets the alpha of an RGB colour to {@code alphaFraction} of full opacity, preserving RGB. */
    public static int layerColor(int rgbColor, float alphaFraction) {
        int alpha = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alphaFraction)));
        return (alpha << 24) | (rgbColor & 0x00FFFFFF);
    }

    /**
     * Gas density when a fresh job and a draining handed-over job overlap: the higher density
     * wins, so a new job starting with empty gas does not drop the draining gas at once.
     */
    public static float combinedGasDensity(float jobDensity, float drainDensity) {
        return Math.max(jobDensity, drainDensity);
    }

    /** Gas colour matching {@link #combinedGasDensity}: the colour of the winning density source. */
    public static int combinedGasColor(float jobDensity, int jobColor, float drainDensity, int drainColor) {
        return jobDensity >= drainDensity ? jobColor : drainColor;
    }

    /** Drain fade for a handed-over job: 1 at the hand-over, 0 after {@link #DRAIN_TICKS} ticks. */
    public static float drainAlpha(double elapsedTicks) {
        return (float) Math.max(0.0, Math.min(1.0, 1.0 - elapsedTicks / (double) DRAIN_TICKS));
    }

    /**
     * Surface level of a draining handed-over job, sinking from {@code startLevelPx} (the level the
     * job ended at) to the floor as {@code drainAlpha} falls to 0.
     */
    public static float drainLevelPx(float startLevelPx, float drainAlpha) {
        return FLOOR_PX + (startLevelPx - FLOOR_PX) * smoothstep(drainAlpha);
    }

    /** Fraction of the circulation stage spent stepping through the aspect colours before settling to the mix. */
    public static final float DRIFT_END = 0.70F;

    /** Fraction of the circulation stage at which the colour finishes settling onto the weighted mix. */
    public static final float SETTLE_END = 0.90F;

    /**
     * Weighted average of RGB colours in OKLab space, lifting chroma (and lightness for very dark
     * mixes such as umbral-heavy ones) moderately towards the weighted average of the ingredients
     * so complementary mixes stay vibrant rather than muddy grey. Order-independent: permuting
     * {@code colors} and {@code weights} together yields the same result. For a single colour,
     * returns that colour unchanged.
     */
    public static int mixOklabWeighted(int[] colors, int[] weights) {
        if (colors.length == 0) {
            return 0xFFFFFF;
        }
        if (colors.length == 1) {
            return colors[0] & 0x00FFFFFF;
        }
        double totalWeight = 0.0;
        double sumL = 0.0;
        double sumA = 0.0;
        double sumB = 0.0;
        double sumChroma = 0.0;
        for (int i = 0; i < colors.length; i++) {
            int w = i < weights.length ? Math.max(0, weights[i]) : 1;
            if (w <= 0) {
                continue;
            }
            double[] lab = rgbToOklab(colors[i]);
            sumL += lab[0] * w;
            sumA += lab[1] * w;
            sumB += lab[2] * w;
            sumChroma += Math.hypot(lab[1], lab[2]) * w;
            totalWeight += w;
        }
        if (totalWeight <= 0.0) {
            return colors[0] & 0x00FFFFFF;
        }
        double meanL = sumL / totalWeight;
        double meanA = sumA / totalWeight;
        double meanB = sumB / totalWeight;
        double meanChroma = sumChroma / totalWeight;
        double mixChroma = Math.hypot(meanA, meanB);
        // Preserve hue and proportions while restoring moderate chroma lost to cancellation.
        if (mixChroma > 1e-4 && meanChroma > mixChroma) {
            double liftedChroma = mixChroma + (meanChroma - mixChroma) * 0.55;
            double scale = liftedChroma / mixChroma;
            meanA *= scale;
            meanB *= scale;
        }
        // Gently lift very dark mixes (e.g. umbral-heavy recipes) so they read clearly inside glass.
        if (meanL < 0.52) {
            meanL = meanL + (0.52 - meanL) * 0.45;
        }
        return oklabToRgb(meanL, meanA, meanB);
    }

    /**
     * Colour of a multi-aspect colour-only liquid in the Pelican at {@code normalizedProgress} in {@code [0, 1]}:
     * over {@code [0, DRIFT_END]} each aspect gets one weight-proportional window at pure colour with
     * soft OKLab transitions between neighbours; over {@code [DRIFT_END, SETTLE_END]} it settles smoothly
     * onto {@link #mixOklabWeighted(int[], int[])} and holds it to the end. Continuous everywhere.
     * With one aspect, returns that aspect's colour directly.
     */
    public static int aspectLiquidColor(int[] colors, int[] weights, float normalizedProgress) {
        if (colors.length == 0) {
            return 0xFFFFFF;
        }
        if (colors.length == 1) {
            return colors[0] & 0x00FFFFFF;
        }
        float p = Math.max(0.0F, Math.min(1.0F, normalizedProgress));
        int n = colors.length;
        double totalWeight = 0.0;
        double[] ws = new double[n];
        for (int i = 0; i < n; i++) {
            ws[i] = i < weights.length ? Math.max(0, weights[i]) : 1.0;
            totalWeight += ws[i];
        }
        if (totalWeight <= 0.0) {
            return colors[0] & 0x00FFFFFF;
        }

        float[] starts = new float[n];
        float[] ends = new float[n];
        float cursor = 0.0F;
        for (int i = 0; i < n; i++) {
            starts[i] = cursor;
            cursor += (float) ((ws[i] / totalWeight) * DRIFT_END);
            ends[i] = cursor;
        }
        ends[n - 1] = DRIFT_END;

        int drifted = colors[n - 1] & 0x00FFFFFF;
        if (p < DRIFT_END) {
            for (int i = 0; i < n; i++) {
                float len = ends[i] - starts[i];
                if (len <= 0.0F) {
                    continue;
                }
                if (i > 0) {
                    float prevLen = ends[i - 1] - starts[i - 1];
                    float half = 0.20F * Math.min(prevLen, len);
                    if (half > 0.0F && p >= starts[i] - half && p < starts[i] + half) {
                        float t = smoothstep((p - (starts[i] - half)) / (2.0F * half));
                        drifted = lerpOklab(colors[i - 1], colors[i], t);
                        break;
                    }
                }
                if (i < n - 1) {
                    float nextLen = ends[i + 1] - starts[i + 1];
                    float half = 0.20F * Math.min(len, nextLen);
                    if (half > 0.0F && p >= ends[i] - half && p < ends[i] + half) {
                        float t = smoothstep((p - (ends[i] - half)) / (2.0F * half));
                        drifted = lerpOklab(colors[i], colors[i + 1], t);
                        break;
                    }
                }
                if (p >= starts[i] && p <= ends[i]) {
                    drifted = colors[i] & 0x00FFFFFF;
                    break;
                }
            }
        }

        if (p <= DRIFT_END) {
            return drifted;
        }
        int mixed = mixOklabWeighted(colors, weights);
        if (p >= SETTLE_END) {
            return mixed;
        }
        float settle = smoothstep((p - DRIFT_END) / (SETTLE_END - DRIFT_END));
        return lerpOklab(drifted, mixed, settle);
    }

    private static int lerpOklab(int rgbA, int rgbB, float t) {
        double[] a = rgbToOklab(rgbA);
        double[] b = rgbToOklab(rgbB);
        double f = Math.max(0.0, Math.min(1.0, t));
        return oklabToRgb(
                a[0] + (b[0] - a[0]) * f,
                a[1] + (b[1] - a[1]) * f,
                a[2] + (b[2] - a[2]) * f
        );
    }

    private static double[] rgbToOklab(int rgb) {
        double r = srgbToLinear(((rgb >> 16) & 0xFF) / 255.0);
        double g = srgbToLinear(((rgb >> 8) & 0xFF) / 255.0);
        double b = srgbToLinear((rgb & 0xFF) / 255.0);

        double l = 0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b;
        double m = 0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b;
        double s = 0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b;

        double l_ = Math.cbrt(l);
        double m_ = Math.cbrt(m);
        double s_ = Math.cbrt(s);

        return new double[]{
                0.2104542553 * l_ + 0.7936177850 * m_ - 0.0040720468 * s_,
                1.9779984951 * l_ - 2.4285922050 * m_ + 0.4505937099 * s_,
                0.0259040371 * l_ + 0.7827717662 * m_ - 0.8086757660 * s_
        };
    }

    private static int oklabToRgb(double L, double a, double b) {
        double l_ = L + 0.3963377774 * a + 0.2158037573 * b;
        double m_ = L - 0.1055613458 * a - 0.0638541728 * b;
        double s_ = L - 0.0894841775 * a - 1.2914855480 * b;

        double l = l_ * l_ * l_;
        double m = m_ * m_ * m_;
        double s = s_ * s_ * s_;

        double r = +4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s;
        double g = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s;
        double bl = -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s;

        int ri = clampByte(linearToSrgb(r));
        int gi = clampByte(linearToSrgb(g));
        int bi = clampByte(linearToSrgb(bl));
        return (ri << 16) | (gi << 8) | bi;
    }

    private static double srgbToLinear(double c) {
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double linearToSrgb(double c) {
        double clamped = Math.max(0.0, Math.min(1.0, c));
        return clamped <= 0.0031308 ? 12.92 * clamped : 1.055 * Math.pow(clamped, 1.0 / 2.4) - 0.055;
    }

    private static int clampByte(double v) {
        return (int) Math.round(Math.max(0.0, Math.min(1.0, v)) * 255.0);
    }
}
