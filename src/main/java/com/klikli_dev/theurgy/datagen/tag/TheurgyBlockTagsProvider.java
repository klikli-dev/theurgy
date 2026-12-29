// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.tag;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.BlockTagRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;

import java.util.concurrent.CompletableFuture;

public class TheurgyBlockTagsProvider extends BlockTagsProvider {
    public TheurgyBlockTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider, Theurgy.MODID);
    }

    @Override
    protected void addTags(HolderLookup.Provider pProvider) {
        this.tag(BlockTagRegistry.DIVINATION_ROD_T1_ALLOWED_BLOCKS)
                .add(Blocks.SUGAR_CANE)
                .addTag(Tags.Blocks.ORES)
                .addTag(Tags.Blocks.SANDSTONE_BLOCKS)
                .addTag(Tags.Blocks.STONES)
                .addTag(BlockTags.LOGS);
        this.tag(BlockTagRegistry.DIVINATION_ROD_T1_DISALLOWED_BLOCKS);

        this.tag(BlockTagRegistry.DIVINATION_ROD_T2_ALLOWED_BLOCKS)
                .addTag(BlockTagRegistry.DIVINATION_ROD_T1_ALLOWED_BLOCKS)
                .addTag(Tags.Blocks.OBSIDIANS);
        this.tag(BlockTagRegistry.DIVINATION_ROD_T2_DISALLOWED_BLOCKS);

        this.tag(BlockTagRegistry.DIVINATION_ROD_T3_ALLOWED_BLOCKS)
                .addTag(BlockTagRegistry.DIVINATION_ROD_T2_ALLOWED_BLOCKS);
        this.tag(BlockTagRegistry.DIVINATION_ROD_T3_DISALLOWED_BLOCKS);

        this.tag(BlockTagRegistry.DIVINATION_ROD_T4_ALLOWED_BLOCKS)
                .addTag(BlockTagRegistry.DIVINATION_ROD_T3_ALLOWED_BLOCKS);
        this.tag(BlockTagRegistry.DIVINATION_ROD_T4_DISALLOWED_BLOCKS);

        this.tag(BlockTagRegistry.INCUBATOR_VESSELS)
                .add(BlockRegistry.INCUBATOR_MERCURY_VESSEL.get())
                .add(BlockRegistry.INCUBATOR_SALT_VESSEL.get())
                .add(BlockRegistry.INCUBATOR_SULFUR_VESSEL.get());

        this.tag(BlockTagRegistry.REFORMATION_SOURCE_PEDESTALS)
                .add(BlockRegistry.REFORMATION_SOURCE_PEDESTAL.get());

        this.tag(BlockTagRegistry.REFORMATION_TARGET_PEDESTALS)
                .add(BlockRegistry.REFORMATION_TARGET_PEDESTAL.get());

        this.tag(BlockTagRegistry.REFORMATION_RESULT_PEDESTALS)
                .add(BlockRegistry.REFORMATION_RESULT_PEDESTAL.get());

        this.tag(BlockTagRegistry.REFORMATION_PEDESTALS)
                .addTag(BlockTagRegistry.REFORMATION_SOURCE_PEDESTALS)
                .addTag(BlockTagRegistry.REFORMATION_TARGET_PEDESTALS)
                .addTag(BlockTagRegistry.REFORMATION_RESULT_PEDESTALS);


        this.tag(BlockTagRegistry.SAL_AMMONIAC_ORES)
                .add(BlockRegistry.SAL_AMMONIAC_ORE.get())
                .add(BlockRegistry.DEEPSLATE_SAL_AMMONIAC_ORE.get());

        this.tag(Tags.Blocks.ORES).addTag(BlockTagRegistry.SAL_AMMONIAC_ORES);

        this.tag(Tags.Blocks.ORES_IN_GROUND_STONE).add(BlockRegistry.SAL_AMMONIAC_ORE.get());
        this.tag(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE).add(BlockRegistry.DEEPSLATE_SAL_AMMONIAC_ORE.get());

        this.tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .addTag(BlockTagRegistry.SAL_AMMONIAC_ORES)
                //apparatus blocks
                .add(BlockRegistry.CALCINATION_OVEN.get())
                .add(BlockRegistry.PYROMANTIC_BRAZIER.get())
                .add(BlockRegistry.LIQUEFACTION_CAULDRON.get())
                .add(BlockRegistry.DISTILLER.get())
                .add(BlockRegistry.INCUBATOR.get())
                .add(BlockRegistry.INCUBATOR_MERCURY_VESSEL.get())
                .add(BlockRegistry.INCUBATOR_SALT_VESSEL.get())
                .add(BlockRegistry.INCUBATOR_SULFUR_VESSEL.get())
                .add(BlockRegistry.LOGISTICS_NEXUS.get())
                .add(BlockRegistry.MERCURY_CATALYST.get())
                .add(BlockRegistry.EXCITATION_COIL.get())
                .add(BlockRegistry.MERCURY_FLUX_BATTERY.get())
                .add(BlockRegistry.CALORIC_FLUX_EMITTER.get())
                .add(BlockRegistry.SULFURIC_FLUX_EMITTER.get())
                .add(BlockRegistry.MERCURY_FLUX_RELAY.get())
                .add(BlockRegistry.REFORMATION_SOURCE_PEDESTAL.get())
                .add(BlockRegistry.REFORMATION_TARGET_PEDESTAL.get())
                .add(BlockRegistry.REFORMATION_RESULT_PEDESTAL.get())
                .add(BlockRegistry.FERMENTATION_VAT.get())
                .add(BlockRegistry.DIGESTION_VAT.get())
                //logistics blocks
                .add(BlockRegistry.LOGISTICS_CONNECTION_NODE.get())
                .add(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get())
                .add(BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get())
                .add(BlockRegistry.LOGISTICS_CAPABILITY_PROBE.get())
                .add(BlockRegistry.LOGISTICS_CAPABILITY_PROXY.get())
                .add(BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get());
        this.tag(BlockTags.NEEDS_STONE_TOOL).addTag(BlockTagRegistry.SAL_AMMONIAC_ORES);

        this.tag(BlockTagRegistry.ZINC_ORES)
                .add(BlockRegistry.ZINC_ORE.get())
                .add(BlockRegistry.DEEPSLATE_ZINC_ORE.get());
        this.tag(Tags.Blocks.ORES).addTag(BlockTagRegistry.ZINC_ORES);
        this.tag(Tags.Blocks.ORES_IN_GROUND_STONE).add(BlockRegistry.ZINC_ORE.get());
        this.tag(Tags.Blocks.ORES_IN_GROUND_DEEPSLATE).add(BlockRegistry.DEEPSLATE_ZINC_ORE.get());

        this.tag(BlockTagRegistry.STORAGE_BLOCKS_ZINC).add(BlockRegistry.ZINC_BLOCK.get());
        this.tag(BlockTagRegistry.STORAGE_BLOCKS_RAW_ZINC).add(BlockRegistry.RAW_ZINC_BLOCK.get());
        this.tag(BlockTagRegistry.STORAGE_BLOCKS_BRASS).add(BlockRegistry.BRASS_BLOCK.get());
        this.tag(Tags.Blocks.STORAGE_BLOCKS)
                .addTag(BlockTagRegistry.STORAGE_BLOCKS_ZINC)
                .addTag(BlockTagRegistry.STORAGE_BLOCKS_RAW_ZINC)
                .addTag(BlockTagRegistry.STORAGE_BLOCKS_BRASS);

        this.tag(BlockTags.MINEABLE_WITH_AXE)
                .add(BlockRegistry.BELLOWS.get());

        this.tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .addTag(BlockTagRegistry.ZINC_ORES)
                .add(BlockRegistry.ZINC_BLOCK.get())
                .add(BlockRegistry.RAW_ZINC_BLOCK.get())
                .add(BlockRegistry.BRASS_BLOCK.get())
                .add(BlockRegistry.BRASS_PIPE.get())
                .add(BlockRegistry.HEATER.get())
                .add(BlockRegistry.MERCURIAL_HEATER.get())
                .add(BlockRegistry.CALCINATION_KILN.get())
                .add(BlockRegistry.CRYSTALLIZER.get())
                .add(BlockRegistry.TANK.get())
                .add(BlockRegistry.COLLECTOR.get())
                .add(BlockRegistry.STEAM_ENGINE.get())
                .add(BlockRegistry.MERCURIAL_ENGINE.get())
                .add(BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get())
                .add(BlockRegistry.BOILER.get())
                .add(BlockRegistry.BELLOWS.get())
                .add(BlockRegistry.GRINDER.get())
                .add(BlockRegistry.PULLEY.get())
                .add(BlockRegistry.GEARBOX.get())
                .add(BlockRegistry.PUMP.get())
                .add(BlockRegistry.DISTILLATION_CHAMBER.get())
                .add(BlockRegistry.MACERATION_VESSEL.get())
                .add(BlockRegistry.PELICAN_VESSEL.get())
                .add(BlockRegistry.PELICAN_SIPHON.get())
                .add(BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get())
                .add(BlockRegistry.SAL_AMMONIAC_CONDENSER.get())
                .add(BlockRegistry.INCUBATION_PEDESTAL.get())
                .add(BlockRegistry.INCUBATION_CHAMBER.get())
                .add(BlockRegistry.DIGESTION_VESSEL.get())
                .add(BlockRegistry.FERMENTER.get())
                .add(BlockRegistry.ALUDEL.get())
                .add(BlockRegistry.REFORMATION_STILL.get())
                .add(BlockRegistry.SALT_VESSEL.get())
                .add(BlockRegistry.MERCURY_VESSEL.get())
                .add(BlockRegistry.SULFUR_VESSEL.get())
                .add(BlockRegistry.SULFUR_REGULATOR.get())
                .add(BlockRegistry.COAGULATION_MOLD.get())
                .add(BlockRegistry.FLUX_COIL.get())
                .add(BlockRegistry.CENTRIFUGE_MOTOR.get())
                .add(BlockRegistry.CENTRIFUGE_CHAMBER.get())
                .add(BlockRegistry.CENTRIFUGE_CAP.get());
        this.tag(BlockTags.NEEDS_STONE_TOOL)
                .addTag(BlockTagRegistry.ZINC_ORES)
                .add(BlockRegistry.ZINC_BLOCK.get())
                .add(BlockRegistry.RAW_ZINC_BLOCK.get())
                .add(BlockRegistry.BRASS_BLOCK.get())
                .add(BlockRegistry.BRASS_PIPE.get())
                .add(BlockRegistry.HEATER.get())
                .add(BlockRegistry.MERCURIAL_HEATER.get())
                .add(BlockRegistry.CALCINATION_KILN.get())
                .add(BlockRegistry.CRYSTALLIZER.get())
                .add(BlockRegistry.TANK.get())
                .add(BlockRegistry.COLLECTOR.get())
                .add(BlockRegistry.STEAM_ENGINE.get())
                .add(BlockRegistry.MERCURIAL_ENGINE.get())
                .add(BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get())
                .add(BlockRegistry.BOILER.get())
                .add(BlockRegistry.BELLOWS.get())
                .add(BlockRegistry.GRINDER.get())
                .add(BlockRegistry.PULLEY.get())
                .add(BlockRegistry.GEARBOX.get())
                .add(BlockRegistry.PUMP.get())
                .add(BlockRegistry.DISTILLATION_CHAMBER.get())
                .add(BlockRegistry.MACERATION_VESSEL.get())
                .add(BlockRegistry.PELICAN_VESSEL.get())
                .add(BlockRegistry.PELICAN_SIPHON.get())
                .add(BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get())
                .add(BlockRegistry.SAL_AMMONIAC_CONDENSER.get())
                .add(BlockRegistry.INCUBATION_PEDESTAL.get())
                .add(BlockRegistry.INCUBATION_CHAMBER.get())
                .add(BlockRegistry.DIGESTION_VESSEL.get())
                .add(BlockRegistry.FERMENTER.get())
                .add(BlockRegistry.ALUDEL.get())
                .add(BlockRegistry.REFORMATION_STILL.get())
                .add(BlockRegistry.SALT_VESSEL.get())
                .add(BlockRegistry.MERCURY_VESSEL.get())
                .add(BlockRegistry.SULFUR_VESSEL.get())
                .add(BlockRegistry.SULFUR_REGULATOR.get())
                .add(BlockRegistry.COAGULATION_MOLD.get())
                .add(BlockRegistry.FLUX_COIL.get())
                .add(BlockRegistry.CENTRIFUGE_MOTOR.get())
                .add(BlockRegistry.CENTRIFUGE_CHAMBER.get())
                .add(BlockRegistry.CENTRIFUGE_CAP.get())
                .add(BlockRegistry.EXCITATION_COIL.get())
                .add(BlockRegistry.MERCURY_FLUX_BATTERY.get())
                .add(BlockRegistry.MERCURY_FLUX_RELAY.get());
    }
}
