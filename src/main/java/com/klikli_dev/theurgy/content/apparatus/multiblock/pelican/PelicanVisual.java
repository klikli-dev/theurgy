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
}
