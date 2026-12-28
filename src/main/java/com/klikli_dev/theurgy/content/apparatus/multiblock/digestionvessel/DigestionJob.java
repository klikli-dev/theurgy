// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel;

import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/**
 * Persisted in-flight job for the digestion multiblock apparatus.
 * Moves through DIGESTION (tower water bath) -> CIRCULATION (pelican) -> CRYSTALLIZATION (optional unless tier 3-4) -> DONE.
 */
public class DigestionJob {

    public enum Stage implements StringRepresentable {
        DIGESTION("digestion"),
        CIRCULATION("circulation"),
        CRYSTALLIZATION("crystallization"),
        DONE("done");

        public static final Codec<Stage> CODEC = StringRepresentable.fromEnum(Stage::values);

        private final String serializedName;

        Stage(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public String getSerializedName() {
            return this.serializedName;
        }
    }

    public static final Codec<DigestionJob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("ingredient").forGetter(j -> j.ingredient),
            ItemStack.CODEC.fieldOf("result").forGetter(j -> j.result),
            SaltDomain.CODEC.fieldOf("source").forGetter(j -> j.sourceDomain),
            SaltDomain.CODEC.fieldOf("target").forGetter(j -> j.targetDomain),
            Stage.CODEC.fieldOf("stage").forGetter(j -> j.stage),
            Codec.DOUBLE.fieldOf("progress").forGetter(j -> j.progress),
            Codec.INT.fieldOf("digestionTicks").forGetter(j -> j.digestionTicks),
            Codec.INT.fieldOf("circulationTicks").forGetter(j -> j.circulationTicks),
            Codec.INT.fieldOf("crystallizationTicks").forGetter(j -> j.crystallizationTicks),
            Codec.BOOL.fieldOf("requiresCrystallizer").forGetter(j -> j.requiresCrystallizer)
    ).apply(instance, DigestionJob::new));

    public final ItemStack ingredient;
    public final ItemStack result;
    public final SaltDomain sourceDomain;
    public final SaltDomain targetDomain;
    public Stage stage;
    public double progress;
    public final int digestionTicks;
    public final int circulationTicks;
    public final int crystallizationTicks;
    public final boolean requiresCrystallizer;

    public DigestionJob(
            ItemStack ingredient,
            ItemStack result,
            SaltDomain sourceDomain,
            SaltDomain targetDomain,
            Stage stage,
            double progress,
            int digestionTicks,
            int circulationTicks,
            int crystallizationTicks,
            boolean requiresCrystallizer
    ) {
        this.ingredient = ingredient;
        this.result = result;
        this.sourceDomain = sourceDomain;
        this.targetDomain = targetDomain;
        this.stage = stage;
        this.progress = progress;
        this.digestionTicks = digestionTicks;
        this.circulationTicks = circulationTicks;
        this.crystallizationTicks = crystallizationTicks;
        this.requiresCrystallizer = requiresCrystallizer;
    }

    public static DigestionJob create(
            ItemStack ingredient,
            ItemStack result,
            SaltDomain sourceDomain,
            SaltDomain targetDomain,
            int totalTicks
    ) {
        boolean requiresCryst = DigestionConstants.requiresCrystallizer(sourceDomain, targetDomain);
        int circTicks = Math.max(1, (int) Math.round(totalTicks * DigestionConstants.CIRCULATION_SHARE));
        int crystTicks = requiresCryst ? Math.max(1, (int) Math.round(totalTicks * DigestionConstants.CRYSTALLIZATION_SHARE)) : 0;
        int digTicks = Math.max(1, totalTicks - circTicks - crystTicks);
        return new DigestionJob(
                ingredient.copy(),
                result.copy(),
                sourceDomain,
                targetDomain,
                Stage.DIGESTION,
                0.0,
                digTicks,
                circTicks,
                crystTicks,
                requiresCryst
        );
    }

    public int totalTicks() {
        return Math.max(1, this.digestionTicks + this.circulationTicks + this.crystallizationTicks);
    }

    public float overallProgress() {
        double completed = switch (this.stage) {
            case DIGESTION -> Math.min(this.progress, this.digestionTicks);
            case CIRCULATION -> this.digestionTicks + Math.min(this.progress, this.circulationTicks);
            case CRYSTALLIZATION -> this.digestionTicks + this.circulationTicks + Math.min(this.progress, this.crystallizationTicks);
            case DONE -> this.totalTicks();
        };
        return (float) Math.max(0.0, Math.min(1.0, completed / this.totalTicks()));
    }
}
