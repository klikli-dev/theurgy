// SPDX-FileCopyrightText: 2022 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen;

import com.klikli_dev.modonomicon.api.datagen.LanguageProviderCache;
import com.klikli_dev.modonomicon.api.datagen.NeoBookProvider;
import com.klikli_dev.modonomicon.api.datagen.NeoResearchProvider;
import com.klikli_dev.modonomicon.api.datagen.research.ResearchCache;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.datagen.advancement.TheurgyAdvancementSubProvider;
import com.klikli_dev.theurgy.datagen.book.TheurgyBookProvider;
import com.klikli_dev.theurgy.datagen.lang.ENUSProvider;
import com.klikli_dev.theurgy.datagen.loot.TheurgyBlockLootSubProvider;
import com.klikli_dev.theurgy.datagen.model.TheurgyModelProvider;
import com.klikli_dev.theurgy.datagen.multiblock.TheurgyMultiblockProvider;
import com.klikli_dev.theurgy.datagen.recipe.*;
import com.klikli_dev.theurgy.datagen.sound.TheurgySoundDefinitionsProvider;
import com.klikli_dev.theurgy.datagen.tag.TheurgyBlockTagsProvider;
import com.klikli_dev.theurgy.datagen.tag.TheurgyFluidTagsProvider;
import com.klikli_dev.theurgy.datagen.tag.TheurgyItemTagsProvider;
import com.klikli_dev.theurgy.datagen.worldgen.TheurgyRegistries;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.DataProvider;
import net.minecraft.data.advancements.AdvancementProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.List;
import java.util.Set;

public class TheurgyDataGenerators {

    public static void onGatherData(GatherDataEvent.Client event) {
        DataGenerator generator = event.getGenerator();

        var blockTagsProvider = new TheurgyBlockTagsProvider(generator.getPackOutput(), event.getLookupProvider());

        generator.addProvider(true, blockTagsProvider);
        generator.addProvider(true, new TheurgyFluidTagsProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new TheurgyItemTagsProvider(generator.getPackOutput(), event.getLookupProvider(), blockTagsProvider.contentsGetter()));

        generator.addProvider(true, new LootTableProvider(
                        generator.getPackOutput(),
                        Set.of(),
                        List.of(
                                new LootTableProvider.SubProviderEntry(TheurgyBlockLootSubProvider::new, LootContextParamSets.BLOCK)
                        ),
                        event.getLookupProvider()
                )
        );

        generator.addProvider(true,
                new AdvancementProvider(generator.getPackOutput(), event.getLookupProvider(), List.of(
                        new TheurgyAdvancementSubProvider()
                )));

        generator.addProvider(true, new TheurgyModelProvider(generator.getPackOutput()));
        generator.addProvider(true, new ShapedRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new ShapelessRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new SmeltingRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new CalcinationRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new SaltExtractionRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new LiquefactionRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new SulfurExtractionRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new DistillationRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new MercuryExtractionRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new IncubationRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new SignatureIncubationRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new AccumulationRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new CatalysationRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new ReformationRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new FermentationRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new MatterFermentationRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new DigestionRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new SaltDigestionRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new MercuryExaltationRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new SulfurReformationRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));
        generator.addProvider(true, new CrucibleRecipeProvider(generator.getPackOutput(), event.getLookupProvider()));

        generator.addProvider(true, new TheurgyMultiblockProvider(generator.getPackOutput()));
        generator.addProvider(true, new TheurgySoundDefinitionsProvider(generator.getPackOutput()));

        var langCache = new LanguageProviderCache("en_us");
        var researchCache = new ResearchCache();

        generator.addProvider(true, NeoBookProvider.of(event, langCache, researchCache,
                new TheurgyBookProvider()
        ));
        generator.addProvider(true, NeoResearchProvider.of(event, langCache, researchCache,
                new TheurgyResearch()
        ));

        //Important: Lang provider (in this case enus) needs to be added after the book provider to process the texts added by the book provider
        generator.addProvider(true, new ENUSProvider(generator.getPackOutput(), langCache));

        event.getGenerator().addProvider(true,
                (DataProvider.Factory<DatapackBuiltinEntriesProvider>) output ->
                        new DatapackBuiltinEntriesProvider(output, event.getLookupProvider(), TheurgyRegistries.BUILDER, Set.of(Theurgy.MODID)));

    }
}