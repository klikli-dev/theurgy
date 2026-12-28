// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/**
 * Persisted in-flight fermentation job held by a {@link FermenterBlockEntity}.
 * Grinding happens on the network's {@code GrinderBlockEntity}; once ground and watered,
 * the job enters {@link Stage#FERMENTING} and then {@link Stage#DONE} until deposited into a collector.
 */
public class FermentationJob {

    public enum Stage implements StringRepresentable {
        FERMENTING("fermenting"),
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

    public static final Codec<FermentationJob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("ingredient").forGetter(j -> j.ingredient),
            ItemStack.CODEC.fieldOf("result").forGetter(j -> j.result),
            Stage.CODEC.fieldOf("stage").forGetter(j -> j.stage),
            Codec.INT.fieldOf("progress").forGetter(j -> j.progress),
            Codec.INT.fieldOf("totalTicks").forGetter(j -> j.totalTicks)
    ).apply(instance, FermentationJob::new));

    public final ItemStack ingredient;
    public final ItemStack result;
    public Stage stage;
    public int progress;
    public final int totalTicks;

    public FermentationJob(ItemStack ingredient, ItemStack result, Stage stage, int progress, int totalTicks) {
        this.ingredient = ingredient;
        this.result = result;
        this.stage = stage;
        this.progress = progress;
        this.totalTicks = Math.max(1, totalTicks);
    }

    public static FermentationJob create(ItemStack ingredient, ItemStack result, int fermentationTicks) {
        return new FermentationJob(
                ingredient.copy(),
                result.copy(),
                Stage.FERMENTING,
                0,
                Math.max(1, fermentationTicks)
        );
    }

    public float overallProgress() {
        return Math.max(0.0F, Math.min(1.0F, (float) this.progress / this.totalTicks));
    }
}
