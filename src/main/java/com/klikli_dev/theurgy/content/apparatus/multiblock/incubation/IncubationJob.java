// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.principle.IncubationSignature;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Snapshot of a single in-flight incubation batch.
 * <p>
 * The signature, target result, yield units, stage durations, and consumed principle stacks are all fixed
 * at batch start so changing regulator dials or vessel contents never affects a running batch.
 * <p>
 * A batch with a coagulation mold starts with the full mold bonus and tracks whether REFINED heat held on every
 * working tick of its incubation stage. One working tick below REFINED heat drops the batch to the crude mold bonus
 * (half the mold bonus) permanently. Ticks in which the batch does not progress are not counted.
 */
public final class IncubationJob {

    public final IncubationSignature signature;
    public final ItemStack result;
    /** Current yield in fine units (1/8 percent). May drop once when a heat-tracked batch loses REFINED heat. */
    public int yieldUnits;
    public final int conjunctionTicks;
    public final int incubationTicks;
    public final int coagulationTicks;
    public final List<ItemStack> consumed;
    /** True if this batch's mold bonus depends on keeping REFINED heat (new batches started with a mold). */
    public final boolean heatTracked;
    /** True while no working tick below REFINED heat has occurred for a heat-tracked batch. */
    public boolean refinedHeatHeld;

    public double progress;
    public boolean done;

    public IncubationJob(
            IncubationSignature signature,
            ItemStack result,
            int yieldUnits,
            int conjunctionTicks,
            int incubationTicks,
            int coagulationTicks,
            List<ItemStack> consumed
    ) {
        this(signature, result, yieldUnits, conjunctionTicks, incubationTicks, coagulationTicks, consumed, false, true);
    }

    public IncubationJob(
            IncubationSignature signature,
            ItemStack result,
            int yieldUnits,
            int conjunctionTicks,
            int incubationTicks,
            int coagulationTicks,
            List<ItemStack> consumed,
            boolean heatTracked,
            boolean refinedHeatHeld
    ) {
        this.signature = signature;
        this.result = result.copy();
        this.yieldUnits = yieldUnits;
        this.conjunctionTicks = conjunctionTicks;
        this.incubationTicks = incubationTicks;
        this.coagulationTicks = coagulationTicks;
        this.consumed = new ArrayList<>(consumed.size());
        for (ItemStack stack : consumed) {
            if (!stack.isEmpty()) {
                this.consumed.add(stack.copy());
            }
        }
        this.heatTracked = heatTracked;
        this.refinedHeatHeld = refinedHeatHeld;
    }

    /**
     * Records one working tick of the incubation stage and degrades the yield once if the heat was below REFINED.
     *
     * @return true if the yield changed
     */
    public boolean applyHeatTick(boolean refinedHeat) {
        if (!this.heatTracked || !this.refinedHeatHeld || refinedHeat) {
            return false;
        }
        this.refinedHeatHeld = false;
        this.yieldUnits = Math.max(IncubationConstants.BASE_YIELD_UNITS,
                this.yieldUnits - IncubationConstants.MOLD_HEAT_LOSS_UNITS);
        return true;
    }

    public void save(ValueOutput output) {
        output.store("signature", IncubationSignature.CODEC, this.signature);
        output.store("result", ItemStack.CODEC, this.result);
        output.putInt("yieldUnits", this.yieldUnits);
        output.putBoolean("heatTracked", this.heatTracked);
        output.putBoolean("refinedHeatHeld", this.refinedHeatHeld);
        output.putInt("conjunctionTicks", this.conjunctionTicks);
        output.putInt("incubationTicks", this.incubationTicks);
        output.putInt("coagulationTicks", this.coagulationTicks);
        output.putDouble("progress", this.progress);
        output.putBoolean("done", this.done);
        output.store("consumed", ItemStack.CODEC.listOf(), this.consumed);
    }

    public static @Nullable IncubationJob load(ValueInput input) {
        var signature = input.read("signature", IncubationSignature.CODEC);
        var result = input.read("result", ItemStack.CODEC);
        if (signature.isEmpty() || result.isEmpty()) {
            return null;
        }
        int savedYieldUnits = input.getIntOr("yieldUnits", -1);
        int yieldUnits;
        boolean heatTracked;
        boolean refinedHeatHeld;
        if (savedYieldUnits >= 0) {
            yieldUnits = savedYieldUnits;
            heatTracked = input.getBooleanOr("heatTracked", false);
            refinedHeatHeld = input.getBooleanOr("refinedHeatHeld", true);
        } else {
            // Old save: yieldPercent was whole percent and already the promised final yield. Keep it fixed and
            // convert to fine units, so running batches from old saves keep their promised yield.
            yieldUnits = Math.max(0, input.getIntOr("yieldPercent", IncubationConstants.BASE_YIELD_PERCENT))
                    * IncubationConstants.YIELD_UNITS_PER_PERCENT;
            heatTracked = false;
            refinedHeatHeld = true;
        }
        int conjunctionTicks = input.getIntOr("conjunctionTicks", 0);
        int incubationTicks = input.getIntOr("incubationTicks", 1);
        int coagulationTicks = input.getIntOr("coagulationTicks", 0);
        List<ItemStack> consumed = input.read("consumed", ItemStack.CODEC.listOf()).orElse(List.of());
        IncubationJob job = new IncubationJob(
                signature.get(),
                result.get(),
                yieldUnits,
                conjunctionTicks,
                incubationTicks,
                coagulationTicks,
                consumed,
                heatTracked,
                refinedHeatHeld
        );
        job.progress = input.getDoubleOr("progress", 0.0);
        job.done = input.getBooleanOr("done", false);
        return job;
    }
}
