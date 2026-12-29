// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

/**
 * Persisted in-flight catalysation batch held by one excitation coil. The consumed ingredient, total flux, base rate
 * and whether the ingredient was pre-ground are fixed when the batch starts, so pausing and reloading cannot change
 * or duplicate the result.
 */
public final class CatalysationJob {

    public static final Codec<CatalysationJob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("ingredient").forGetter(job -> job.ingredient),
            Codec.INT.fieldOf("total_flux").forGetter(job -> job.totalFlux),
            Codec.INT.fieldOf("emitted_flux").forGetter(job -> job.emittedFlux),
            Codec.INT.fieldOf("flux_per_tick").forGetter(job -> job.fluxPerTick),
            Codec.BOOL.fieldOf("ground").forGetter(job -> job.ground)
    ).apply(instance, CatalysationJob::new));

    public final ItemStack ingredient;
    public final int totalFlux;
    public final int fluxPerTick;
    public final boolean ground;
    public int emittedFlux;

    public CatalysationJob(ItemStack ingredient, int totalFlux, int emittedFlux, int fluxPerTick, boolean ground) {
        this.ingredient = ingredient.copy();
        this.totalFlux = Math.max(0, totalFlux);
        this.emittedFlux = Math.clamp(emittedFlux, 0, this.totalFlux);
        this.fluxPerTick = Math.max(1, fluxPerTick);
        this.ground = ground;
    }

    public static CatalysationJob create(ItemStack ingredient, int totalFlux, int fluxPerTick, boolean ground) {
        return new CatalysationJob(ingredient, totalFlux, 0, fluxPerTick, ground);
    }

    public int remainingFlux() {
        return Math.max(0, this.totalFlux - this.emittedFlux);
    }

    public boolean isDone() {
        return this.emittedFlux >= this.totalFlux;
    }

    public float overallProgress() {
        return this.totalFlux <= 0 ? 1.0F : Math.clamp(this.emittedFlux / (float) this.totalFlux, 0.0F, 1.0F);
    }
}
