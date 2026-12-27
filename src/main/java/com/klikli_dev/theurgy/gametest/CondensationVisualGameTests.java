// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.CondensationVisual;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Checks of the pure condensation-cycle maths the condenser renderer uses. They run on the
 * server, so they check progress, phase, colour and pool fractions, not pixels.
 */
public class CondensationVisualGameTests {

    private static final double EPS = 1e-6;
    private static final int SOURCE = 0xFF3366CC; // blue-ish evaporant
    private static final int RESULT = 0xFFCC33CC; // magenta-ish result

    public static void cycleCountIsWholeAndAtLeastOne(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(CondensationVisual.cycleCountForSeparationTicks(0) == 1, "A zero-length job still gets one cycle");
            helper.assertTrue(CondensationVisual.cycleCountForSeparationTicks(10) == 1, "A short job gets one cycle");
            helper.assertTrue(CondensationVisual.cycleCountForSeparationTicks(200) == 2, "A 200-tick job gets two cycles");
            helper.assertTrue(CondensationVisual.cycleCountForSeparationTicks(1000) == 11, "A 1000-tick job gets eleven cycles");
            for (int ticks : new int[]{1, 45, 89, 90, 91, 135, 180, 500, 2000}) {
                int count = CondensationVisual.cycleCountForSeparationTicks(ticks);
                helper.assertTrue(count >= 1, "Cycle count is at least one for " + ticks + " ticks");
                helper.assertTrue(Math.abs(count * CondensationVisual.cycleDuration(ticks, count) - ticks) < EPS,
                        "Cycles tile the job exactly for " + ticks + " ticks");
            }
            helper.succeed();
        });
    }

    public static void lastCycleEndsWithJob(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            for (int ticks : new int[]{1, 40, 90, 200, 450, 1000}) {
                int count = CondensationVisual.cycleCountForSeparationTicks(ticks);
                helper.assertTrue(CondensationVisual.cycleIndex(ticks, ticks, count) == count - 1,
                        "The last progress belongs to the last cycle for " + ticks + " ticks");
                helper.assertTrue(Math.abs(CondensationVisual.cyclePhase(ticks, ticks, count) - 1.0F) < 1e-6F,
                        "The last cycle reaches phase 1 at job end for " + ticks + " ticks");
                helper.assertTrue(CondensationVisual.cyclePhase(ticks - 0.001, ticks, count) < 1.0F,
                        "Phase stays below 1 just before the end for " + ticks + " ticks");
                helper.assertTrue(CondensationVisual.cyclePhase(0, ticks, count) == 0.0F,
                        "The first cycle starts at phase 0 for " + ticks + " ticks");
            }
            helper.succeed();
        });
    }

    public static void cycleBoundariesAreContinuous(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            int ticks = 200;
            int count = CondensationVisual.cycleCountForSeparationTicks(ticks);
            double duration = CondensationVisual.cycleDuration(ticks, count);
            for (int cycle = 1; cycle < count; cycle++) {
                double boundary = cycle * duration;
                helper.assertTrue(CondensationVisual.cycleIndex(boundary - 0.001, ticks, count) == cycle - 1,
                        "Just before a boundary the previous cycle runs");
                helper.assertTrue(CondensationVisual.cycleIndex(boundary, ticks, count) == cycle,
                        "At a boundary the next cycle starts");
                helper.assertTrue(CondensationVisual.cyclePhase(boundary - 0.001, ticks, count) < 1.0F
                                && CondensationVisual.cyclePhase(boundary, ticks, count) == 0.0F,
                        "Phase wraps to 0 at a boundary without skipping");
                helper.assertTrue(Math.abs(CondensationVisual.poolFraction(boundary - 0.001, ticks, count)
                                - CondensationVisual.poolFraction(boundary, ticks, count)) < 0.01F,
                        "The pool does not jump at a cycle boundary");
            }
            helper.succeed();
        });
    }

    public static void gasFillsShiftsAndThins(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(CondensationVisual.gasDensity(0.0F) == 0.0F, "No gas at cycle start");
            helper.assertTrue(CondensationVisual.gasDensity(CondensationVisual.FILL_END) == 1.0F, "Gas is full when filling ends");
            helper.assertTrue(CondensationVisual.gasDensity(CondensationVisual.SHIFT_END) == 1.0F, "Gas stays full through the colour shift");
            helper.assertTrue(CondensationVisual.gasDensity(1.0F) == 0.0F, "Gas is gone when the cycle ends");
            helper.assertTrue(CondensationVisual.gasShift(0.0F) == 0.0F, "Source colour at cycle start");
            helper.assertTrue(CondensationVisual.gasShift(1.0F) == 1.0F, "Result colour at cycle end");
            helper.assertTrue(CondensationVisual.gasShift((CondensationVisual.FILL_END + CondensationVisual.SHIFT_END) / 2.0F) > 0.0F
                            && CondensationVisual.gasShift((CondensationVisual.FILL_END + CondensationVisual.SHIFT_END) / 2.0F) < 1.0F,
                    "Colour shifts gradually between fill and shift ends");
            helper.succeed();
        });
    }

    public static void gasColourInterpolatesSourceToResult(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            int start = CondensationVisual.gasColor(SOURCE, RESULT, 0.0F);
            int end = CondensationVisual.gasColor(SOURCE, RESULT, 1.0F);
            int mid = CondensationVisual.gasColor(SOURCE, RESULT, (CondensationVisual.FILL_END + CondensationVisual.SHIFT_END) / 2.0F);
            helper.assertTrue((start & 0xFF000000) == 0xFF000000 && (end & 0xFF000000) == 0xFF000000,
                    "Gas colours are opaque; density carries the transparency");
            helper.assertTrue(start != end, "Source and result gas colours differ");
            helper.assertTrue(channel(mid, 16) > channel(start, 16) && channel(mid, 16) < channel(end, 16),
                    "The red channel moves from source towards result, got " + Integer.toHexString(mid));
            helper.assertTrue(channel(mid, 8) < channel(start, 8) && channel(mid, 8) > channel(end, 8),
                    "The green channel moves from source towards result, got " + Integer.toHexString(mid));
            // No evaporant: caller passes a neutral steam colour; the same interpolation applies.
            int steam = 0xFFDDE3E8;
            int fromSteam = CondensationVisual.gasColor(steam, RESULT, 0.0F);
            helper.assertTrue(fromSteam != end && channel(fromSteam, 16) > channel(end, 16),
                    "A no-evaporant job starts from the neutral steam colour, got " + Integer.toHexString(fromSteam));
            helper.succeed();
        });
    }

    public static void poolRisesMonotonicallyAndEndsFull(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            for (int ticks : new int[]{40, 200, 1000}) {
                int count = CondensationVisual.cycleCountForSeparationTicks(ticks);
                helper.assertTrue(CondensationVisual.poolFraction(0, ticks, count) == 0.0F, "Pool starts empty");
                helper.assertTrue(CondensationVisual.poolFraction(ticks, ticks, count) == 1.0F, "Pool is full at job end");
                float previous = 0.0F;
                for (double progress = 0; progress <= ticks; progress += 0.5) {
                    float fraction = CondensationVisual.poolFraction(progress, ticks, count);
                    helper.assertTrue(fraction >= previous - 1e-6F,
                            "Pool never drops for " + ticks + " ticks at " + progress + ": " + previous + " -> " + fraction);
                    previous = fraction;
                }
                // Rises only during each condensing part: flat while filling and shifting.
                double firstDuration = CondensationVisual.cycleDuration(ticks, count);
                helper.assertTrue(CondensationVisual.poolFraction(firstDuration * CondensationVisual.SHIFT_END, ticks, count) == 0.0F,
                        "Pool is still empty at the end of the first shift");
                helper.assertTrue(CondensationVisual.poolFraction(firstDuration, ticks, count) > 0.0F,
                        "Pool has risen by the end of the first cycle");
                // The glass frame is opaque up to y 3.34, which is (3.34 - 2.45) / (4.85 - 2.45)
                // = 0.3708 of the pool rise; the pool must clear it early in the first
                // condensing part whatever the job length, so the first cycle takes half
                // the rise and is more than 80% through it by phase 0.8.
                helper.assertTrue(CondensationVisual.poolFraction(firstDuration * 0.8, ticks, count) > 0.3708F,
                        "Pool clears the glass frame early in the first condensing part for " + ticks + " ticks");
                if (count > 1) {
                    helper.assertTrue(Math.abs(CondensationVisual.poolFraction(firstDuration, ticks, count) - 0.5F) < 1e-6F,
                            "First cycle takes half the rise for " + ticks + " ticks");
                }
            }
            helper.succeed();
        });
    }

    public static void pausedAndInterpolatedProgressFreeze(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(CondensationVisual.interpolatedProgress(42.0, 0.0, 100) == 42.0,
                    "Zero speed freezes interpolation");
            helper.assertTrue(CondensationVisual.interpolatedProgress(42.0, 1.5, 0) == 42.0,
                    "No elapsed ticks keeps the synced progress");
            helper.assertTrue(Math.abs(CondensationVisual.interpolatedProgress(42.0, 1.5, 10) - 57.0) < EPS,
                    "Progress advances by speed times elapsed ticks");
            helper.assertTrue(Math.abs(CondensationVisual.interpolatedProgress(42.0, 2.0, 0.5) - 43.0) < EPS,
                    "Fractional elapsed ticks (partial tick) interpolate smoothly");
            helper.assertTrue(Math.abs(CondensationVisual.interpolatedProgress(42.0, 1.5, 100.0)
                            - (42.0 + 1.5 * CondensationVisual.MAX_INTERPOLATION_TICKS)) < EPS,
                    "Interpolation is bounded when a sync is missed");
            helper.assertTrue(CondensationVisual.clampProgress(-5, 200) == 0.0 && CondensationVisual.clampProgress(999, 200) == 200.0,
                    "Progress clamps to the job");
            helper.assertTrue(CondensationVisual.poolFractionDraining(1.0) == 1.0F && CondensationVisual.poolFractionDraining(0.0) == 0.0F,
                    "Drain fade spans the full pool");
            helper.succeed();
        });
    }

    public static void coreLiftRangeShapeAndContinuity(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(CondensationVisual.CORE_TRAVEL_PX <= 1.4F && CondensationVisual.CORE_TRAVEL_PX > 0.0F,
                    "Core travel stays within the safe maximum of 1.4 px");
            helper.assertTrue(CondensationVisual.coreLiftPx(0.0F) == 0.0F, "Core starts at rest");
            helper.assertTrue(Math.abs(CondensationVisual.coreLiftPx(CondensationVisual.FILL_END) - CondensationVisual.CORE_TRAVEL_PX) < 1e-6F,
                    "Core reaches the top when fill ends");
            helper.assertTrue(Math.abs(CondensationVisual.coreLiftPx(CondensationVisual.SHIFT_END) - CondensationVisual.CORE_TRAVEL_PX) < 1e-6F,
                    "Core holds at the top through the colour shift");
            helper.assertTrue(CondensationVisual.coreLiftPx(1.0F) == 0.0F, "Core returns to rest at cycle end");

            // Range and smoothness across the whole cycle.
            float previous = 0.0F;
            for (int i = 0; i <= 1000; i++) {
                float phase = i / 1000.0F;
                float lift = CondensationVisual.coreLiftPx(phase);
                helper.assertTrue(lift >= 0.0F && lift <= CondensationVisual.CORE_TRAVEL_PX,
                        "Core lift stays in [0, CORE_TRAVEL_PX] at phase " + phase + ": " + lift);
                helper.assertTrue(Math.abs(lift - previous) < 0.01F,
                        "Core lift changes smoothly at phase " + phase);
                if (phase >= CondensationVisual.FILL_END && phase <= CondensationVisual.SHIFT_END) {
                    helper.assertTrue(lift > 0.25F, "Core never holds between 0.2 and 0.25 px during colour shift");
                }
                previous = lift;
            }

            // Continuity across multi-cycle boundaries.
            int ticks = 270;
            int count = CondensationVisual.cycleCountForSeparationTicks(ticks);
            double duration = CondensationVisual.cycleDuration(ticks, count);
            for (int cycle = 1; cycle < count; cycle++) {
                double boundary = cycle * duration;
                float before = CondensationVisual.coreLiftPx(CondensationVisual.cyclePhase(boundary - 0.001, ticks, count));
                float at = CondensationVisual.coreLiftPx(CondensationVisual.cyclePhase(boundary, ticks, count));
                helper.assertTrue(Math.abs(before - at) < 0.01F,
                        "Core lift is continuous across cycle boundary " + cycle + ": " + before + " -> " + at);
            }
            helper.succeed();
        });
    }

    public static void frostRangePeakAndContinuity(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            int ticks = 270;
            int count = CondensationVisual.cycleCountForSeparationTicks(ticks);
            double duration = CondensationVisual.cycleDuration(ticks, count);

            // No frost at the very start of a job.
            helper.assertTrue(CondensationVisual.frostStrength(0.0, ticks, count) == 0.0F,
                    "No frost at the very start of a job");
            helper.assertTrue(CondensationVisual.frostStrength(CondensationVisual.FILL_END * 0.5F, true) == 0.0F,
                    "No frost during the first cycle fill");

            // Builds during shift, peaks while gas is thinning (0.8-0.9).
            float midShift = CondensationVisual.frostStrength((CondensationVisual.FILL_END + CondensationVisual.SHIFT_END) * 0.5F, true);
            helper.assertTrue(midShift > 0.0F && midShift < 1.0F,
                    "Frost builds up during the colour shift: " + midShift);
            helper.assertTrue(CondensationVisual.frostStrength(CondensationVisual.FROST_PEAK_START, true) == 1.0F,
                    "Frost reaches peak at peak start");
            helper.assertTrue(CondensationVisual.frostStrength(CondensationVisual.FROST_PEAK_END, true) == 1.0F,
                    "Frost holds peak through peak end");
            helper.assertTrue(CondensationVisual.frostStrength(CondensationVisual.FROST_FADE_END, false) == 0.0F,
                    "Carry-over frost fades out early in the next cycle fill");

            // Range check over the entire job.
            for (double progress = 0.0; progress <= ticks; progress += 0.5) {
                float strength = CondensationVisual.frostStrength(progress, ticks, count);
                helper.assertTrue(strength >= 0.0F && strength <= 1.0F,
                        "Frost strength stays in [0, 1] at progress " + progress + ": " + strength);
            }

            // Continuity across multi-cycle boundaries.
            for (int cycle = 1; cycle < count; cycle++) {
                double boundary = cycle * duration;
                float before = CondensationVisual.frostStrength(boundary - 0.001, ticks, count);
                float at = CondensationVisual.frostStrength(boundary, ticks, count);
                helper.assertTrue(before > 0.0F && at > 0.0F,
                        "Carry-over frost spans cycle boundary " + cycle);
                helper.assertTrue(Math.abs(before - at) < 0.01F,
                        "Frost strength is continuous across cycle boundary " + cycle + ": " + before + " -> " + at);
            }
            helper.succeed();
        });
    }

    public static void coreLiftAndFrostFreezeWhenPausedAndEaseAtEnd(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            int ticks = 270;
            int count = CondensationVisual.cycleCountForSeparationTicks(ticks);
            double pausedNow = CondensationVisual.interpolatedProgress(120.0, 0.0, 0);
            double pausedLater = CondensationVisual.interpolatedProgress(120.0, 0.0, 200);
            helper.assertTrue(CondensationVisual.coreLiftPx(CondensationVisual.cyclePhase(pausedNow, ticks, count))
                            == CondensationVisual.coreLiftPx(CondensationVisual.cyclePhase(pausedLater, ticks, count)),
                    "Core lift freezes when paused");
            helper.assertTrue(CondensationVisual.frostStrength(pausedNow, ticks, count)
                            == CondensationVisual.frostStrength(pausedLater, ticks, count),
                    "Frost strength freezes when paused");

            // Easing back to rest takes roughly REST_EASE_TICKS (~0.5 s) without snapping or overshooting.
            float liftAfterOneTick = CondensationVisual.easeToward(CondensationVisual.CORE_TRAVEL_PX, 0.0F, 1.0F);
            helper.assertTrue(liftAfterOneTick > 0.0F && liftAfterOneTick < CondensationVisual.CORE_TRAVEL_PX,
                    "Lift eases instead of snapping after one tick: " + liftAfterOneTick);
            float liftAfterRest = CondensationVisual.easeToward(CondensationVisual.CORE_TRAVEL_PX, 0.0F, CondensationVisual.REST_EASE_TICKS);
            helper.assertTrue(liftAfterRest >= 0.0F && liftAfterRest < 0.05F,
                    "Lift reaches near-rest within REST_EASE_TICKS: " + liftAfterRest);
            float frostAfterRest = CondensationVisual.easeToward(1.0F, 0.0F, CondensationVisual.REST_EASE_TICKS);
            helper.assertTrue(frostAfterRest >= 0.0F && frostAfterRest < 0.05F,
                    "Frost reaches near-rest within REST_EASE_TICKS: " + frostAfterRest);
            helper.assertTrue(CondensationVisual.easeToward(0.5F, 0.0F, 0.0F) == 0.5F,
                    "Zero delta ticks leaves value unchanged");
            helper.succeed();
        });
    }

    private static int channel(int color, int shift) {
        return color >> shift & 0xFF;
    }
}
