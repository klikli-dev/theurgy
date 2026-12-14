// SPDX-FileCopyrightText: 2022 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen;

import com.klikli_dev.modonomicon.api.datagen.LanguageProviderCache;
import com.klikli_dev.modonomicon.api.datagen.NeoBookProvider;
import com.klikli_dev.modonomicon.api.datagen.NeoResearchProvider;
import com.klikli_dev.modonomicon.api.datagen.research.ResearchCache;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.datagen.book.TheurgyBookProvider;
import com.klikli_dev.theurgy.datagen.lang.ENUSProvider;
import com.klikli_dev.theurgy.datagen.model.TheurgyModelProvider;
import com.klikli_dev.theurgy.datagen.multiblock.TheurgyMultiblockProvider;
import com.klikli_dev.theurgy.datagen.recipe.*;
import com.klikli_dev.theurgy.datagen.tag.TheurgyBlockTagsProvider;
import com.klikli_dev.theurgy.datagen.tag.TheurgyFluidTagsProvider;
import com.klikli_dev.theurgy.datagen.tag.TheurgyItemTagsProvider;
import com.klikli_dev.theurgy.datagen.advancement.TheurgyAdvancementSubProvider;
import com.klikli_dev.theurgy.datagen.loot.TheurgyBlockLootSubProvider;
import com.klikli_dev.theurgy.datagen.worldgen.BiomeModifiers;
import com.klikli_dev.theurgy.datagen.worldgen.ConfiguredFeatures;
import com.klikli_dev.theurgy.datagen.worldgen.PlacedFeatures;
import com.klikli_dev.theurgy.datagen.worldgen.TheurgyRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class TheurgyDataGenerators {

    public static void onGatherDataRegistryEntries(GatherDataRegistryEntriesEvent event) {
        // World (non-reloadable) layer - layer routing is handled internally, all calls are chainable.
        // Entries mirror TheurgyRegistries.WORLD_BUILDER.
        // Note: vanilla bootstraps (e.g. LootPredicates) are already registered globally by
        // NeoForge, re-adding them causes duplicate registration errors.
        event.add(Registries.FEATURE, ConfiguredFeatures::bootstrap)
                .add(Registries.PLACED_FEATURE, PlacedFeatures::bootstrap)
                .add(Registries.BIOME, TheurgyRegistries::bootstrapBiomes)
                .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, BiomeModifiers::bootstrap);

        // Reloadable layer - entries mirror TheurgyRegistries.RELOADABLE_BUILDER.
        event.lootTable(
                new LootTableProvider.SubProviderEntry(TheurgyBlockLootSubProvider::new, LootContextParamSets.BLOCK)
        );

        event.advancement(TheurgyAdvancementSubProvider::new);
    }

    public static void onGatherData(GatherDataEvent.Client event) {
        var lookup = event.registries();

        event.addProvider(output -> new TheurgyBlockTagsProvider(output, lookup));
        event.addProvider(output -> new TheurgyFluidTagsProvider(output, lookup));
        event.addProvider(output -> new TheurgyItemTagsProvider(output, lookup));

        event.addProvider(TheurgyModelProvider::new);
        event.addProvider(output -> new ShapedRecipeProvider(output, lookup));
        event.addProvider(output -> new ShapelessRecipeProvider(output, lookup));
        event.addProvider(output -> new SmeltingRecipeProvider(output, lookup));
        event.addProvider(output -> new CalcinationRecipeProvider(output, lookup));
        event.addProvider(output -> new LiquefactionRecipeProvider(output, lookup));
        event.addProvider(output -> new DistillationRecipeProvider(output, lookup));
        event.addProvider(output -> new IncubationRecipeProvider(output, lookup));
        event.addProvider(output -> new AccumulationRecipeProvider(output, lookup));
        event.addProvider(output -> new CatalysationRecipeProvider(output, lookup));
        event.addProvider(output -> new ReformationRecipeProvider(output, lookup));
        event.addProvider(output -> new FermentationRecipeProvider(output, lookup));
        event.addProvider(output -> new DigestionRecipeProvider(output, lookup));

        event.addProvider(TheurgyMultiblockProvider::new);

        var langCache = new LanguageProviderCache("en_us");
        var researchCache = new ResearchCache();

        event.addProvider(NeoBookProvider.of(event, langCache, researchCache,
                new TheurgyBookProvider()
        ));
        event.addProvider(NeoResearchProvider.of(event, langCache, researchCache,
                new TheurgyResearch()
        ));

        //Important: Lang provider (in this case enus) needs to be added after the book provider to process the texts added by the book provider
        event.addProvider(output -> new ENUSProvider(output, langCache));

    }
}