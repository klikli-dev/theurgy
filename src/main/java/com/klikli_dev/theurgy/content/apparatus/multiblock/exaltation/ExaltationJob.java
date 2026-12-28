// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation;

import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

/**
 * Persisted in-flight exaltation batch held by one {@link AludelBlockEntity} tower.
 * The consumed ingredient, result, heat tier and duration are fixed when the batch starts.
 */
public final class ExaltationJob {

    public static final Codec<ExaltationJob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("ingredient").forGetter(job -> job.ingredient),
            ItemStack.CODEC.fieldOf("result").forGetter(job -> job.result),
            MercuryTier.CODEC.fieldOf("required_heat").forGetter(job -> job.requiredHeat),
            Codec.DOUBLE.fieldOf("progress").forGetter(job -> job.progress),
            Codec.INT.fieldOf("total_ticks").forGetter(job -> job.totalTicks)
    ).apply(instance, ExaltationJob::new));

    public final ItemStack ingredient;
    public final ItemStack result;
    public final MercuryTier requiredHeat;
    public final int totalTicks;
    public double progress;

    public ExaltationJob(ItemStack ingredient, ItemStack result, MercuryTier requiredHeat, double progress, int totalTicks) {
        this.ingredient = ingredient.copy();
        this.result = result.copy();
        this.requiredHeat = requiredHeat;
        this.progress = progress;
        this.totalTicks = Math.max(1, totalTicks);
    }

    public static ExaltationJob create(ItemStack ingredient, ItemStack result, MercuryTier requiredHeat, int totalTicks) {
        return new ExaltationJob(ingredient, result, requiredHeat, 0.0, totalTicks);
    }

    public boolean isDone() {
        return this.progress >= this.totalTicks;
    }

    public float overallProgress() {
        return Math.max(0.0F, Math.min(1.0F, (float) (this.progress / this.totalTicks)));
    }

    public MercuryTier sourceTier() {
        return PrincipleLookup.mercuryOf(this.ingredient).orElse(MercuryTier.CRUDE);
    }
}
