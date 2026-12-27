// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVisual;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.CondensationVisual;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Gametests for the pure Pelican vessel/siphon visual maths in {@link PelicanVisual}: level ranges,
 * continuity, the no-evaporant fill, gas density, and the drain fade.
 */
public class PelicanVisualGameTests {

    private static final double EPS = 1e-6;
    private static final int EVAPORANT = 0xFF3366CC;
    private static final int RESULT = 0xFFCC33CC;

    public static void vesselLevelWithEvaporantSinksWithinVisibleRange(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            int ticks = 300;
            helper.assertTrue(Math.abs(PelicanVisual.vesselLevelPx(0, ticks, true) - PelicanVisual.FLOOR_PX) < EPS,
                    "Evaporant job flows in from the floor");
            helper.assertTrue(Math.abs(PelicanVisual.vesselLevelPx(ticks, ticks, true) - PelicanVisual.END_LEVEL_PX) < EPS,
                    "Evaporant job ends at the sunk level");
            helper.assertTrue(PelicanVisual.START_LEVEL_PX < PelicanVisual.FULL_PX,
                    "Start level stays below the full level");
            helper.assertTrue(PelicanVisual.END_LEVEL_PX > 8.5F,
                    "End level stays above the mid bands that hide levels from straight on");
            float previous = PelicanVisual.FLOOR_PX;
            for (double progress = 0.0; progress <= ticks; progress += 0.5) {
                float level = PelicanVisual.vesselLevelPx(progress, ticks, true);
                helper.assertTrue(level >= PelicanVisual.FLOOR_PX - 1e-6F && level <= PelicanVisual.START_LEVEL_PX + 1e-6F,
                        "Level stays in [FLOOR, START] at progress " + progress + ": " + level);
                if (progress <= PelicanVisual.FILL_IN_TICKS) {
                    helper.assertTrue(level >= previous - 1e-6F, "Level rises while flowing in at " + progress);
                } else {
                    helper.assertTrue(level <= previous + 1e-6F, "Level never rises after fill-in at " + progress);
                    helper.assertTrue(level >= PelicanVisual.END_LEVEL_PX - 1e-6F,
                            "Level stays above the sunk level after fill-in at " + progress);
                }
                previous = level;
            }
            helper.assertTrue(Math.abs(PelicanVisual.vesselLevelPx(PelicanVisual.FILL_IN_TICKS, ticks, true)
                            - PelicanVisual.vesselLevelPx(PelicanVisual.FILL_IN_TICKS - 0.25, ticks, true)) < 0.1F,
                    "Fill-in joins the sinking phase continuously");
            helper.assertTrue(PelicanVisual.vesselLevelPx(-10, ticks, true) == PelicanVisual.FLOOR_PX,
                    "Negative progress clamps to the floor");
            helper.assertTrue(PelicanVisual.vesselLevelPx(ticks + 10, ticks, true) == PelicanVisual.END_LEVEL_PX,
                    "Progress past the end clamps to the sunk level");
            helper.succeed();
        });
    }

    public static void vesselLevelWithoutEvaporantFillsUp(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            int ticks = 300;
            helper.assertTrue(Math.abs(PelicanVisual.vesselLevelPx(0, ticks, false) - PelicanVisual.FLOOR_PX) < EPS,
                    "Job without evaporant flows in from the floor");
            helper.assertTrue(Math.abs(PelicanVisual.vesselLevelPx(ticks, ticks, false) - PelicanVisual.START_LEVEL_PX) < EPS,
                    "Job without evaporant fills up to the full visible level");
            float previous = PelicanVisual.FLOOR_PX;
            for (double progress = 0.0; progress <= ticks; progress += 0.5) {
                float level = PelicanVisual.vesselLevelPx(progress, ticks, false);
                helper.assertTrue(level >= PelicanVisual.FLOOR_PX - 1e-6F && level <= PelicanVisual.START_LEVEL_PX + 1e-6F,
                        "Level stays in [FLOOR, START] at progress " + progress + ": " + level);
                helper.assertTrue(level >= previous - 1e-6F, "Level never sinks for a job without evaporant at " + progress);
                previous = level;
            }
            helper.assertTrue(PelicanVisual.vesselLevelPx(ticks * 0.25, ticks, false)
                            > PelicanVisual.vesselLevelPx(ticks * 0.1, ticks, false),
                    "Level rises noticeably early in the fill");
            helper.succeed();
        });
    }

    public static void vesselLevelForShortJobsFlowsInAndEndsAtSteadyLevel(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            int ticks = 5; // Shorter than FILL_IN_TICKS: the whole job is fill-in.
            helper.assertTrue(Math.abs(PelicanVisual.vesselLevelPx(0, ticks, true) - PelicanVisual.FLOOR_PX) < EPS,
                    "Short evaporant job flows in from the floor");
            helper.assertTrue(Math.abs(PelicanVisual.vesselLevelPx(ticks, ticks, true) - PelicanVisual.END_LEVEL_PX) < EPS,
                    "Short evaporant job still ends at the sunk level");
            helper.assertTrue(Math.abs(PelicanVisual.vesselLevelPx(0, ticks, false) - PelicanVisual.FLOOR_PX) < EPS,
                    "Short no-evaporant job flows in from the floor");
            helper.assertTrue(Math.abs(PelicanVisual.vesselLevelPx(ticks, ticks, false) - PelicanVisual.START_LEVEL_PX) < EPS,
                    "Short no-evaporant job still ends at the full level");
            for (boolean hasEvaporant : new boolean[]{true, false}) {
                float previous = PelicanVisual.FLOOR_PX;
                // Ease-out rises steeply at first (~0.56 px per 0.25 ticks here), so continuity is
                // checked on a finer step: a pop-in would jump several px in one small step.
                for (double progress = 0.0; progress <= ticks; progress += 0.05) {
                    float level = PelicanVisual.vesselLevelPx(progress, ticks, hasEvaporant);
                    helper.assertTrue(Math.abs(level - previous) < 0.5F,
                            "Short job level is continuous at progress " + progress + " (hasEvaporant=" + hasEvaporant + ")");
                    helper.assertTrue(level >= previous - 1e-6F,
                            "Short job level never sinks at progress " + progress + " (hasEvaporant=" + hasEvaporant + ")");
                    previous = level;
                }
            }
            helper.succeed();
        });
    }

    public static void colourShiftRunsEvaporantToResult(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            int ticks = 300;
            helper.assertTrue(PelicanVisual.colourShift(0, ticks, true) == 0.0F, "Shift starts at the evaporant");
            helper.assertTrue(PelicanVisual.colourShift(ticks, ticks, true) == 1.0F, "Shift ends at the result");
            helper.assertTrue(PelicanVisual.colourShift(0, ticks, false) == 1.0F,
                    "A job without evaporant always shows the result colour");
            float previous = 0.0F;
            for (double progress = 0.0; progress <= ticks; progress += ticks / 1000.0) {
                float shift = PelicanVisual.colourShift(progress, ticks, true);
                helper.assertTrue(shift >= 0.0F && shift <= 1.0F, "Shift stays in [0, 1] at progress " + progress);
                helper.assertTrue(shift >= previous - 1e-6F, "Shift never runs backwards at progress " + progress);
                helper.assertTrue(shift - previous < 0.02F, "Shift changes smoothly at progress " + progress);
                previous = shift;
            }
            helper.succeed();
        });
    }

    public static void crossfadeFadesEvaporantOverOpaqueResult(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(PelicanVisual.crossfadeEvaporantAlpha(0.0F) == 1.0F,
                    "Evaporant layer is full opacity at shift 0");
            helper.assertTrue(PelicanVisual.crossfadeEvaporantAlpha(1.0F) == 0.0F,
                    "Evaporant layer is transparent at shift 1");
            helper.assertTrue(PelicanVisual.crossfadeEvaporantAlpha(-1.0F) == 1.0F,
                    "Evaporant alpha clamps above 1 for negative shifts");
            helper.assertTrue(PelicanVisual.crossfadeEvaporantAlpha(2.0F) == 0.0F,
                    "Evaporant alpha clamps below 0 for shifts past 1");
            float previous = 1.0F;
            for (double shift = 0.0; shift <= 1.0; shift += 0.05) {
                float alpha = PelicanVisual.crossfadeEvaporantAlpha((float) shift);
                helper.assertTrue(alpha >= 0.0F && alpha <= 1.0F, "Evaporant alpha stays in [0, 1] at shift " + shift);
                helper.assertTrue(alpha <= previous + 1e-6F, "Evaporant alpha never rises at shift " + shift);
                previous = alpha;
            }
            int half = PelicanVisual.layerColor(EVAPORANT, 0.5F);
            helper.assertTrue((half >> 24 & 0xFF) == 128 && (half & 0x00FFFFFF) == (EVAPORANT & 0x00FFFFFF),
                    "layerColor sets alpha and preserves RGB");
            // The result layer is always drawn at full opacity, so the total never becomes
            // more transparent halfway through the crossfade.
            helper.assertTrue((PelicanVisual.layerColor(RESULT, 1.0F) >> 24 & 0xFF) == 255,
                    "Result layer is fully opaque at every shift");
            helper.succeed();
        });
    }

    public static void gasDensityBuildsStaysAndHoldsWhenCirculated(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            int ticks = 300;
            helper.assertTrue(PelicanVisual.gasDensity(0, ticks, false) == 0.0F, "Gas starts empty");
            helper.assertTrue(PelicanVisual.gasDensity(ticks * PelicanVisual.GAS_FILL_END, ticks, false) == 1.0F,
                    "Gas is full once the fill phase ends");
            helper.assertTrue(PelicanVisual.gasDensity(ticks, ticks, false) == 1.0F, "Gas stays full at the end");
            helper.assertTrue(PelicanVisual.gasDensity(0, ticks, true) == 1.0F,
                    "A circulated job keeps full gas while waiting for the condenser");
            float previous = 0.0F;
            for (double progress = 0.0; progress <= ticks; progress += 0.5) {
                float density = PelicanVisual.gasDensity(progress, ticks, false);
                helper.assertTrue(density >= 0.0F && density <= 1.0F, "Gas density stays in [0, 1] at progress " + progress);
                helper.assertTrue(density >= previous - 1e-6F, "Gas density never drops while circulating at " + progress);
                previous = density;
            }
            helper.succeed();
        });
    }

    public static void gasColourFollowsVesselAndNoEvaporantUsesResult(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(PelicanVisual.gasColor(EVAPORANT, RESULT, 0.0F, true)
                            == CondensationVisual.gasColor(EVAPORANT, RESULT, 0.0F),
                    "Gas starts as lightened evaporant colour");
            helper.assertTrue(PelicanVisual.gasColor(EVAPORANT, RESULT, 1.0F, true)
                            == CondensationVisual.gasColor(EVAPORANT, RESULT, 1.0F),
                    "Gas ends as lightened result colour");
            helper.assertTrue(PelicanVisual.gasColor(EVAPORANT, RESULT, 0.5F, false)
                            == CondensationVisual.gasColor(RESULT, RESULT, 0.0F),
                    "Gas without an evaporant takes the lightened result colour at any shift");
            helper.assertTrue(PelicanVisual.gasColor(EVAPORANT, RESULT, 0.5F, false)
                            != PelicanVisual.gasColor(EVAPORANT, RESULT, 0.5F, true),
                    "No-evaporant gas does not depend on the evaporant colour");
            helper.succeed();
        });
    }

    public static void combinedGasKeepsHigherDensityWithItsColour(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            // Fresh job with empty gas must not drop the draining gas.
            helper.assertTrue(PelicanVisual.combinedGasDensity(0.0F, 0.8F) == 0.8F,
                    "Draining density wins over an empty fresh job");
            helper.assertTrue(PelicanVisual.combinedGasColor(0.0F, RESULT, 0.8F, EVAPORANT) == EVAPORANT,
                    "Winning drain density carries the drain colour");
            // Built-up job gas wins over a fading drain.
            helper.assertTrue(PelicanVisual.combinedGasDensity(1.0F, 0.3F) == 1.0F,
                    "Full job density wins over a fading drain");
            helper.assertTrue(PelicanVisual.combinedGasColor(1.0F, RESULT, 0.3F, EVAPORANT) == RESULT,
                    "Winning job density carries the job colour");
            // Ties prefer the job.
            helper.assertTrue(PelicanVisual.combinedGasColor(0.5F, RESULT, 0.5F, EVAPORANT) == RESULT,
                    "Tied densities prefer the job colour");
            helper.assertTrue(PelicanVisual.combinedGasDensity(0.0F, 0.0F) == 0.0F,
                    "No gas from either source stays empty");
            helper.succeed();
        });
    }

    public static void pausedProgressFreezesLevelAndGas(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            int ticks = 300;
            double pausedNow = CondensationVisual.interpolatedProgress(150.0, 0.0, 0);
            double pausedLater = CondensationVisual.interpolatedProgress(150.0, 0.0, 200);
            helper.assertTrue(PelicanVisual.vesselLevelPx(pausedNow, ticks, true)
                            == PelicanVisual.vesselLevelPx(pausedLater, ticks, true),
                    "Level freezes when the progress rate is zero");
            helper.assertTrue(PelicanVisual.gasDensity(pausedNow, ticks, false)
                            == PelicanVisual.gasDensity(pausedLater, ticks, false),
                    "Gas density freezes when the progress rate is zero");
            helper.assertTrue(PelicanVisual.colourShift(pausedNow, ticks, true)
                            == PelicanVisual.colourShift(pausedLater, ticks, true),
                    "Colour shift freezes when the progress rate is zero");
            helper.succeed();
        });
    }

    public static void drainFadesFromEndLevelToFloor(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(PelicanVisual.drainAlpha(0) == 1.0F, "Drain starts full");
            helper.assertTrue(PelicanVisual.drainAlpha(PelicanVisual.DRAIN_TICKS) == 0.0F,
                    "Drain finishes after DRAIN_TICKS");
            helper.assertTrue(PelicanVisual.drainAlpha(PelicanVisual.DRAIN_TICKS + 10) == 0.0F,
                    "Drain alpha stays at zero past the end");
            float previous = 1.0F;
            for (double elapsed = 0.0; elapsed <= PelicanVisual.DRAIN_TICKS; elapsed += 0.25) {
                float alpha = PelicanVisual.drainAlpha(elapsed);
                helper.assertTrue(alpha >= 0.0F && alpha <= 1.0F, "Drain alpha stays in [0, 1] at " + elapsed);
                helper.assertTrue(alpha <= previous + 1e-6F, "Drain alpha never rises at " + elapsed);
                previous = alpha;
            }
            helper.assertTrue(Math.abs(PelicanVisual.drainLevelPx(PelicanVisual.END_LEVEL_PX, 1.0F)
                            - PelicanVisual.END_LEVEL_PX) < EPS, "Drain starts at the level the job ended at");
            helper.assertTrue(Math.abs(PelicanVisual.drainLevelPx(PelicanVisual.END_LEVEL_PX, 0.0F)
                            - PelicanVisual.FLOOR_PX) < EPS, "Drain sinks to the floor");
            float previousLevel = PelicanVisual.END_LEVEL_PX;
            for (float alpha = 1.0F; alpha >= 0.0F; alpha -= 0.1F) {
                float level = PelicanVisual.drainLevelPx(PelicanVisual.END_LEVEL_PX, alpha);
                helper.assertTrue(level >= PelicanVisual.FLOOR_PX - 1e-6F && level <= PelicanVisual.END_LEVEL_PX + 1e-6F,
                        "Drain level stays in [FLOOR, END] at alpha " + alpha);
                helper.assertTrue(level <= previousLevel + 1e-6F, "Drain level never rises at alpha " + alpha);
                previousLevel = level;
            }
            helper.succeed();
        });
    }
}
