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
 * The signature, target result, yield percent, stage durations, and consumed principle stacks are all fixed
 * at batch start so changing regulator dials or vessel contents never affects a running batch.
 */
public final class IncubationJob {

    public final IncubationSignature signature;
    public final ItemStack result;
    public final int yieldPercent;
    public final int conjunctionTicks;
    public final int incubationTicks;
    public final int coagulationTicks;
    public final List<ItemStack> consumed;

    public double progress;
    public boolean done;

    public IncubationJob(
            IncubationSignature signature,
            ItemStack result,
            int yieldPercent,
            int conjunctionTicks,
            int incubationTicks,
            int coagulationTicks,
            List<ItemStack> consumed
    ) {
        this.signature = signature;
        this.result = result.copy();
        this.yieldPercent = yieldPercent;
        this.conjunctionTicks = conjunctionTicks;
        this.incubationTicks = incubationTicks;
        this.coagulationTicks = coagulationTicks;
        this.consumed = new ArrayList<>(consumed.size());
        for (ItemStack stack : consumed) {
            if (!stack.isEmpty()) {
                this.consumed.add(stack.copy());
            }
        }
    }

    public void save(ValueOutput output) {
        output.store("signature", IncubationSignature.CODEC, this.signature);
        output.store("result", ItemStack.CODEC, this.result);
        output.putInt("yieldPercent", this.yieldPercent);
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
        int yieldPercent = input.getIntOr("yieldPercent", IncubationConstants.BASE_YIELD_PERCENT);
        int conjunctionTicks = input.getIntOr("conjunctionTicks", 0);
        int incubationTicks = input.getIntOr("incubationTicks", 1);
        int coagulationTicks = input.getIntOr("coagulationTicks", 0);
        List<ItemStack> consumed = input.read("consumed", ItemStack.CODEC.listOf()).orElse(List.of());
        IncubationJob job = new IncubationJob(
                signature.get(),
                result.get(),
                yieldPercent,
                conjunctionTicks,
                incubationTicks,
                coagulationTicks,
                consumed
        );
        job.progress = input.getDoubleOr("progress", 0.0);
        job.done = input.getBooleanOr("done", false);
        return job;
    }
}
