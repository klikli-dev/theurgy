// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.reformation;

import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

/**
 * Persisted in-flight reformation job held by one {@link ReformationStillBlockEntity} tower.
 * The consumed ingredient, result, source and target aspect, duration and total flux are fixed when the job starts.
 */
public final class ReformationJob {

    public static final Codec<ReformationJob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("ingredient").forGetter(job -> job.ingredient),
            ItemStack.CODEC.fieldOf("result").forGetter(job -> job.result),
            SulfurAspect.CODEC.fieldOf("source").forGetter(job -> job.source),
            SulfurAspect.CODEC.fieldOf("target").forGetter(job -> job.target),
            Codec.INT.fieldOf("total_ticks").forGetter(job -> job.totalTicks),
            Codec.INT.fieldOf("total_flux").forGetter(job -> job.totalFlux),
            Codec.DOUBLE.fieldOf("progress").forGetter(job -> job.progress)
    ).apply(instance, ReformationJob::new));

    public final ItemStack ingredient;
    public final ItemStack result;
    public final SulfurAspect source;
    public final SulfurAspect target;
    public final int totalTicks;
    public final int totalFlux;
    public double progress;

    public ReformationJob(ItemStack ingredient, ItemStack result, SulfurAspect source, SulfurAspect target,
                          int totalTicks, int totalFlux, double progress) {
        this.ingredient = ingredient.copy();
        this.result = result.copy();
        this.source = source;
        this.target = target;
        this.totalTicks = Math.max(1, totalTicks);
        this.totalFlux = Math.max(0, totalFlux);
        this.progress = progress;
    }

    public static ReformationJob create(ItemStack ingredient, ItemStack result, SulfurAspect source, SulfurAspect target,
                                        int totalTicks, int totalFlux) {
        return new ReformationJob(ingredient, result, source, target, totalTicks, totalFlux, 0.0);
    }

    public boolean isDone() {
        return this.progress >= this.totalTicks;
    }

    public float overallProgress() {
        return Math.max(0.0F, Math.min(1.0F, (float) (this.progress / this.totalTicks)));
    }

    public int fluxPerTick() {
        return Math.max(1, this.totalFlux / this.totalTicks);
    }

    public int steps() {
        return ReformationConstants.wheelSteps(this.source, this.target);
    }
}
