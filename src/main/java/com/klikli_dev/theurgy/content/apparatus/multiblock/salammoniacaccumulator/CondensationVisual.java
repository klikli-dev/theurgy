// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator;

/**
 * Pure maths for the Sal Ammoniac condenser visual: a repeating condensation cycle driven by the
 * real separation progress.
 * <p>
 * One cycle, in cycle phase {@code [0, 1)}: gas fills in with the source colour, the gas colour
 * shifts gradually to the result colour, then the gas thins out as the result condenses into the
 * tray. The number of cycles is fixed at job start (aiming at about 4.5 seconds per cycle at speed
 * 1) and every position is derived from progress, so a speed change never jumps the visual and a
 * pause (progress frozen) freezes the cycle instead of resetting it. The tray pool rises over the
 * whole job, stepping up only during each cycle's condensing part, and never drops between cycles.
 * <p>
 * No Minecraft types: callers resolve fluid colours (tint combined with texture) and pass plain
 * ARGB ints. A job without an evaporant simply starts from a neutral steam colour supplied by the
 * caller.
 */
public final class CondensationVisual {

    /** Target cycle length in progress ticks at speed 1: 90 ticks = 4.5 seconds. */
    public static final int TARGET_CYCLE_TICKS = 90;

    /** Cycle phase at which the gas has filled in and starts shifting colour. */
    public static final float FILL_END = 0.35F;

    /** Cycle phase at which the colour shift is complete and condensation starts. */
    public static final float SHIFT_END = 0.65F;

    /** Maximum upward travel of the vapor core in model pixels (safe max is 1.4 px). */
    public static final float CORE_TRAVEL_PX = 1.2F;

    /** Cycle phase at which carry-over frost from the previous cycle finishes fading out. */
    public static final float FROST_FADE_END = 0.22F;

    /** Cycle phase at which frost reaches full strength while the gas is thinning. */
    public static final float FROST_PEAK_START = 0.80F;

    /** Cycle phase at which frost starts easing towards its cycle-boundary carry-over value. */
    public static final float FROST_PEAK_END = 0.90F;

    /** Frost strength carried across a cycle boundary into the start of the next cycle. */
    private static final float FROST_BOUNDARY = 0.65F;

    /** Ticks over which lift and frost ease back to rest once a job ends (~0.5 s). */
    public static final int REST_EASE_TICKS = 10;

    /** Gas colours are lightened towards white so the vapour reads as gas, not as the fluid. */
    private static final float LIGHTEN = 0.35F;

    /**
     * Share of the full pool reached by the end of the first cycle (multi-cycle jobs only).
     * The glass frame is opaque up to y 3.34, which is 37% of the way from the tray floor to
     * the full level, so the first cycle must do most of the rising: an equal share per cycle
     * would leave long jobs hidden behind the frame for many cycles.
     */
    private static final float FIRST_CYCLE_FRACTION = 0.5F;

    private CondensationVisual() {
    }

    /** Whole number of cycles for a job, at least one, aiming at {@link #TARGET_CYCLE_TICKS} each. */
    public static int cycleCountForSeparationTicks(int separationTicks) {
        if (separationTicks <= 0) {
            return 1;
        }
        return Math.max(1, (int) Math.round(separationTicks / (double) TARGET_CYCLE_TICKS));
    }

    /** Progress length of one cycle; {@code cycleCount * cycleDuration == separationTicks}. */
    public static double cycleDuration(int separationTicks, int cycleCount) {
        return separationTicks / (double) Math.max(1, cycleCount);
    }

    public static double clampProgress(double progress, int separationTicks) {
        return Math.max(0.0, Math.min(progress, Math.max(1, separationTicks)));
    }

    /** Index of the cycle containing {@code progress}, in {@code [0, cycleCount)}. */
    public static int cycleIndex(double progress, int separationTicks, int cycleCount) {
        int count = Math.max(1, cycleCount);
        double clamped = clampProgress(progress, separationTicks);
        if (clamped >= Math.max(1, separationTicks)) {
            return count - 1;
        }
        return Math.min(count - 1, Math.max(0, (int) (clamped / cycleDuration(separationTicks, count))));
    }

    /** Position inside the current cycle, in {@code [0, 1)} (1 only at the very end of the job). */
    public static float cyclePhase(double progress, int separationTicks, int cycleCount) {
        int count = Math.max(1, cycleCount);
        double clamped = clampProgress(progress, separationTicks);
        double start = cycleIndex(clamped, separationTicks, count) * cycleDuration(separationTicks, count);
        double phase = (clamped - start) / cycleDuration(separationTicks, count);
        return (float) Math.max(0.0, Math.min(1.0, phase));
    }

    private static float smoothstep(float t) {
        float clamped = Math.max(0.0F, Math.min(1.0F, t));
        return clamped * clamped * (3.0F - 2.0F * clamped);
    }

    /**
     * Gas density in {@code [0, 1]}: fills in during phase A, holds through the colour shift,
     * thins out during condensation.
     */
    public static float gasDensity(float cyclePhase) {
        if (cyclePhase < FILL_END) {
            return smoothstep(cyclePhase / FILL_END);
        }
        if (cyclePhase < SHIFT_END) {
            return 1.0F;
        }
        return 1.0F - smoothstep((cyclePhase - SHIFT_END) / (1.0F - SHIFT_END));
    }

    /** Colour shift amount: 0 for the source gas, 1 for the result gas. */
    public static float gasShift(float cyclePhase) {
        if (cyclePhase <= FILL_END) {
            return 0.0F;
        }
        if (cyclePhase >= SHIFT_END) {
            return 1.0F;
        }
        return smoothstep((cyclePhase - FILL_END) / (SHIFT_END - FILL_END));
    }

    private static int channel(int color, int shift) {
        return color >> shift & 0xFF;
    }

    private static int mixChannel(int from, int to, float t) {
        return Math.round(from + (to - from) * t);
    }

    /**
     * Opaque gas colour at {@code cyclePhase}, interpolating from the source colour to the result
     * colour and lightening towards white. Callers apply {@link #gasDensity} as the alpha.
     */
    public static int gasColor(int sourceColor, int resultColor, float cyclePhase) {
        float t = gasShift(cyclePhase);
        int r = mixChannel(channel(sourceColor, 16), channel(resultColor, 16), t);
        int g = mixChannel(channel(sourceColor, 8), channel(resultColor, 8), t);
        int b = mixChannel(channel(sourceColor, 0), channel(resultColor, 0), t);
        r = Math.round(r + (255 - r) * LIGHTEN);
        g = Math.round(g + (255 - g) * LIGHTEN);
        b = Math.round(b + (255 - b) * LIGHTEN);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /**
     * Tray pool height as a fraction of its maximum, in {@code [0, 1]}. Rises over the whole job,
     * only during each cycle's condensing part, and never drops between cycles: at the end of one
     * cycle it equals the start of the next. The first cycle takes
     * {@link #FIRST_CYCLE_FRACTION} of the rise (so the pool clears the glass frame's opaque
     * lower band early); the remaining cycles share the rest equally.
     */
    public static float poolFraction(double progress, int separationTicks, int cycleCount) {
        int count = Math.max(1, cycleCount);
        double clamped = clampProgress(progress, separationTicks);
        if (clamped >= Math.max(1, separationTicks)) {
            return 1.0F;
        }
        int index = cycleIndex(clamped, separationTicks, count);
        float phase = cyclePhase(clamped, separationTicks, count);
        // Ease out, not smoothstep: the pool must rise quickly at the start of each condensing
        // part, then level off as the cycle ends.
        float t = phase <= SHIFT_END ? 0.0F : (phase - SHIFT_END) / (1.0F - SHIFT_END);
        float condensed = 1.0F - (float) Math.pow(1.0F - t, 3);
        if (count == 1) {
            return condensed;
        }
        float restPerCycle = (1.0F - FIRST_CYCLE_FRACTION) / (count - 1);
        float start = index == 0 ? 0.0F : FIRST_CYCLE_FRACTION + (index - 1) * restPerCycle;
        float end = index == 0 ? FIRST_CYCLE_FRACTION : FIRST_CYCLE_FRACTION + index * restPerCycle;
        return start + (end - start) * condensed;
    }

    /** Pool fraction while draining into the accumulator below: the full pool fading out. */
    public static float poolFractionDraining(double drainAlpha) {
        return (float) Math.max(0.0, Math.min(1.0, drainAlpha));
    }

    /**
     * Normalized vapor-core lift in {@code [0, 1]}: rises smoothly from rest while gas fills in,
     * holds at the top through the colour shift, and presses smoothly back to rest while
     * condensing. Continuous across cycle boundaries (0 at both phase 0 and phase 1).
     */
    public static float coreLiftFraction(float cyclePhase) {
        if (cyclePhase <= 0.0F || cyclePhase >= 1.0F) {
            return 0.0F;
        }
        if (cyclePhase < FILL_END) {
            return smoothstep(cyclePhase / FILL_END);
        }
        if (cyclePhase < SHIFT_END) {
            return 1.0F;
        }
        return 1.0F - smoothstep((cyclePhase - SHIFT_END) / (1.0F - SHIFT_END));
    }

    /** Vapor-core upward offset in model pixels, in {@code [0, CORE_TRAVEL_PX]}. */
    public static float coreLiftPx(float cyclePhase) {
        return coreLiftFraction(cyclePhase) * CORE_TRAVEL_PX;
    }

    /**
     * Frost strength in {@code [0, 1]} for the given cycle phase. On the first cycle of a job
     * there is no carry-over frost at phase 0; on subsequent cycles carry-over frost from the
     * end of the previous cycle fades out early in the fill phase. Frost then builds up during
     * the colour shift, peaks while the gas is thinning ({@link #FROST_PEAK_START} to
     * {@link #FROST_PEAK_END}), and eases down to the carry-over value at phase 1 so cycle
     * boundaries are continuous.
     */
    public static float frostStrength(float cyclePhase, boolean firstCycle) {
        float phase = Math.max(0.0F, Math.min(1.0F, cyclePhase));
        if (phase <= FILL_END) {
            if (firstCycle || phase >= FROST_FADE_END) {
                return 0.0F;
            }
            return FROST_BOUNDARY * (1.0F - smoothstep(phase / FROST_FADE_END));
        }
        if (phase < FROST_PEAK_START) {
            return smoothstep((phase - FILL_END) / (FROST_PEAK_START - FILL_END));
        }
        if (phase <= FROST_PEAK_END) {
            return 1.0F;
        }
        return 1.0F - (1.0F - FROST_BOUNDARY) * smoothstep((phase - FROST_PEAK_END) / (1.0F - FROST_PEAK_END));
    }

    /** Frost strength in {@code [0, 1]} derived directly from job progress. */
    public static float frostStrength(double progress, int separationTicks, int cycleCount) {
        int count = Math.max(1, cycleCount);
        double clamped = clampProgress(progress, separationTicks);
        int index = cycleIndex(clamped, separationTicks, count);
        float phase = cyclePhase(clamped, separationTicks, count);
        return frostStrength(phase, index == 0);
    }

    /**
     * Eases {@code current} exponentially towards {@code target} over {@code deltaTicks},
     * settling within ~2% after {@link #REST_EASE_TICKS} (~0.5 s).
     */
    public static float easeToward(float current, float target, float deltaTicks) {
        if (deltaTicks <= 0.0F || current == target) {
            return current;
        }
        float alpha = 1.0F - (float) Math.exp(-4.0 * deltaTicks / REST_EASE_TICKS);
        float next = current + (target - current) * alpha;
        return Math.abs(target - next) < 1e-4F ? target : next;
    }

    /** Maximum ticks the client may extrapolate past the last sync if a packet is delayed or lost. */
    public static final double MAX_INTERPOLATION_TICKS = 25.0;

    /**
     * Client-side progress interpolation between coarse syncs; frozen when the speed is zero and
     * capped at {@link #MAX_INTERPOLATION_TICKS} ahead of the last sync so a missed packet cannot
     * run far ahead.
     */
    public static double interpolatedProgress(double syncedProgress, double progressPerTick, double elapsedTicks) {
        if (progressPerTick <= 0.0 || elapsedTicks <= 0.0) {
            return syncedProgress;
        }
        return syncedProgress + progressPerTick * Math.min(elapsedTicks, MAX_INTERPOLATION_TICKS);
    }
}
