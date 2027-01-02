// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.loot;

import com.klikli_dev.theurgy.content.apparatus.logistics.legacy.LegacyLogisticsRegistry;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.Set;
import java.util.function.BiConsumer;

@SuppressWarnings({"deprecation", "removal"})
public class TheurgyBlockLootSubProvider extends BlockLootSubProvider {
    public TheurgyBlockLootSubProvider(HolderLookup.Provider pRegistries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), pRegistries);
    }

    @Override
    public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> pGenerator) {
        this.generate();
        this.map.forEach(pGenerator);
    }

    @Override
    protected void generate() {
        this.dropSelf(BlockRegistry.PYROMANTIC_BRAZIER.get());
        this.dropDoubleBlockOnce(BlockRegistry.CALCINATION_OVEN.get());
        this.dropDoubleBlockOnce(BlockRegistry.LIQUEFACTION_CAULDRON.get());
        this.dropDoubleBlockOnce(BlockRegistry.DISTILLER.get());
        this.dropDoubleBlockOnce(BlockRegistry.INCUBATOR.get());
        this.dropSelf(BlockRegistry.INCUBATOR_MERCURY_VESSEL.get());
        this.dropSelf(BlockRegistry.INCUBATOR_SULFUR_VESSEL.get());
        this.dropSelf(BlockRegistry.INCUBATOR_SALT_VESSEL.get());
        this.dropSelfWithComponents(BlockRegistry.LOGISTICS_NEXUS.get(), DataComponentRegistry.LOGISTICS_NEXUS_ID.get());
        this.dropSelfWithComponents(BlockRegistry.MERCURY_CATALYST.get(),
                DataComponentRegistry.MERCURY_FLUX_STORAGE.get(),
                DataComponentRegistry.MERCURY_FLUX_TO_CONVERT.get(),
                DataComponentRegistry.CURRENT_MERCURY_FLUX_PER_TICK.get(),
                DataComponentRegistry.MERCURY_CATALYST_INVENTORY.get()
        );
        this.dropSelfWithComponents(BlockRegistry.CALORIC_FLUX_EMITTER.get(),
                DataComponentRegistry.MERCURY_FLUX_STORAGE.get()
        );

        this.dropSelfWithComponents(BlockRegistry.SULFURIC_FLUX_EMITTER.get(),
                DataComponentRegistry.MERCURY_FLUX_STORAGE.get()
        );
        this.dropSelfWithComponents(BlockRegistry.MERCURY_FLUX_TRANSMITTER.get(),
                DataComponentRegistry.MERCURY_FLUX_STORAGE.get()
        );
        this.dropSelfWithComponents(BlockRegistry.MERCURY_FLUX_EMITTER.get(),
                DataComponentRegistry.MERCURY_FLUX_STORAGE.get()
        );
        this.dropSelfWithComponents(BlockRegistry.MERCURY_FLUX_RELAY.get(),
                DataComponentRegistry.MERCURY_FLUX_STORAGE.get()
        );
        this.dropSelfWithComponents(BlockRegistry.MERCURY_FLUX_RECEIVER.get(),
                DataComponentRegistry.MERCURY_FLUX_STORAGE.get()
        );
        this.dropSelfWithComponents(BlockRegistry.MERCURY_CAPACITOR.get(),
                DataComponentRegistry.MERCURY_FLUX_STORAGE.get()
        );
        this.dropSelfWithComponents(BlockRegistry.MERCURY_FLUX_BATTERY.get(),
                DataComponentRegistry.MERCURY_FLUX_STORAGE.get()
        );
        this.dropSelf(BlockRegistry.REFORMATION_SOURCE_PEDESTAL.get());
        this.dropSelf(BlockRegistry.REFORMATION_TARGET_PEDESTAL.get());
        this.dropSelf(BlockRegistry.REFORMATION_RESULT_PEDESTAL.get());

        this.dropSelf(BlockRegistry.FERMENTATION_VAT.get());
        this.dropSelf(BlockRegistry.DIGESTION_VAT.get());

        this.dropSelf(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get());
        this.dropSelf(BlockRegistry.LOGISTICS_CONNECTION_NODE.get());
        this.dropSelf(BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get());
        this.dropOther(LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_INSERTER.get(), ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get());
        this.dropOther(LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_EXTRACTOR.get(), ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get());
        this.dropOther(LegacyLogisticsRegistry.LEGACY_LOGISTICS_FLUID_INSERTER.get(), ItemRegistry.LOGISTICS_FLUID_CONNECTOR.get());
        this.dropOther(LegacyLogisticsRegistry.LEGACY_LOGISTICS_FLUID_EXTRACTOR.get(), ItemRegistry.LOGISTICS_FLUID_CONNECTOR.get());
        this.dropSelf(BlockRegistry.LOGISTICS_CAPABILITY_PROBE.get());
        this.dropSelf(BlockRegistry.LOGISTICS_CAPABILITY_PROXY.get());
        this.dropSelf(BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get());

        this.add(BlockRegistry.SAL_AMMONIAC_ORE.get(), (block) -> {
            return this.createOreDrop(block, ItemRegistry.SAL_AMMONIAC_CRYSTAL.get());
        });
        this.add(BlockRegistry.DEEPSLATE_SAL_AMMONIAC_ORE.get(), (block) -> {
            return this.createOreDrop(block, ItemRegistry.SAL_AMMONIAC_CRYSTAL.get());
        });

        this.dropSelf(BlockRegistry.ZINC_BLOCK.get());
        this.dropSelf(BlockRegistry.RAW_ZINC_BLOCK.get());
        this.dropSelf(BlockRegistry.BRASS_BLOCK.get());
        this.dropSelf(BlockRegistry.BRASS_PIPE.get());
        this.dropSelf(BlockRegistry.HEATER.get());
        this.dropSelf(BlockRegistry.MERCURIAL_HEATER.get());
        this.dropSelf(BlockRegistry.CALCINATION_KILN.get());
        this.dropSelfWithComponents(BlockRegistry.CRUCIBLE.get(),
                DataComponentRegistry.CRUCIBLE_YIELD_REMAINDERS.get()
        );
        this.dropSelf(BlockRegistry.CRYSTALLIZER.get());
        this.dropSelf(BlockRegistry.TANK.get());
        this.dropSelf(BlockRegistry.STEAM_ENGINE.get());
        this.dropSelf(BlockRegistry.MERCURIAL_ENGINE.get());
        this.dropSelf(BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        this.dropSelf(BlockRegistry.BOILER.get());
        this.dropSelf(BlockRegistry.BELLOWS.get());
        this.dropSelf(BlockRegistry.GRINDER.get());
        this.dropSelf(BlockRegistry.HAND_CRANK.get());
        this.dropSelf(BlockRegistry.PULLEY.get());
        this.dropSelf(BlockRegistry.AXLE.get());
        this.dropSelf(BlockRegistry.GEARBOX.get());
        this.dropSelf(BlockRegistry.PUMP.get());
        this.dropSelf(BlockRegistry.COLLECTOR.get());
        this.dropSelf(BlockRegistry.DISTILLATION_CHAMBER.get());
        this.dropSelf(BlockRegistry.MACERATION_VESSEL.get());
        this.dropSelf(BlockRegistry.PELICAN_VESSEL.get());
        this.dropSelf(BlockRegistry.PELICAN_SIPHON.get());
        this.dropSelf(BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get());
        this.dropSelf(BlockRegistry.SAL_AMMONIAC_CONDENSER.get());
        this.dropSelf(BlockRegistry.INCUBATION_PEDESTAL.get());
        this.dropSelf(BlockRegistry.INCUBATION_CHAMBER.get());
        this.dropSelf(BlockRegistry.DIVINATION_CRADLE.get());
        this.dropSelf(BlockRegistry.DIGESTION_VESSEL.get());
        this.dropSelf(BlockRegistry.FERMENTER.get());
        this.dropSelf(BlockRegistry.ALUDEL.get());
        this.dropSelf(BlockRegistry.EXCITATION_COIL.get());
        this.dropSelf(BlockRegistry.REFORMATION_STILL.get());
        this.dropSelf(BlockRegistry.SALT_VESSEL.get());
        this.dropSelf(BlockRegistry.MERCURY_VESSEL.get());
        this.dropSelf(BlockRegistry.SULFUR_VESSEL.get());
        this.dropSelf(BlockRegistry.SULFUR_REGULATOR.get());
        this.dropSelf(BlockRegistry.SALT_SELECTOR.get());
        this.dropSelf(BlockRegistry.MERCURY_SELECTOR.get());
        this.dropSelf(BlockRegistry.COAGULATION_MOLD.get());
        this.dropSelf(BlockRegistry.FLUX_COIL.get());
        this.dropSelf(BlockRegistry.CENTRIFUGE_MOTOR.get());
        this.dropSelf(BlockRegistry.CENTRIFUGE_CHAMBER.get());
        this.dropSelf(BlockRegistry.CENTRIFUGE_CAP.get());
        this.add(BlockRegistry.ZINC_ORE.get(), (block) -> {
            return this.createOreDrop(block, ItemRegistry.RAW_ZINC.get());
        });
        this.add(BlockRegistry.DEEPSLATE_ZINC_ORE.get(), (block) -> {
            return this.createOreDrop(block, ItemRegistry.RAW_ZINC.get());
        });
    }

    protected void dropDoubleBlockOnce(Block pBlock) {
        this.add(pBlock, this.createSinglePropConditionTable(pBlock, BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
    }

    protected final void dropSelfWithComponents(Block pBlock, DataComponentType<?>... pIncludes) {
        this.add(pBlock, this.createSelfWithComponentsDrop(pBlock, this.copyComponents(pIncludes)));
    }

    protected void dropSelfWithComponents(Block pBlock, CopyComponentsFunction.Builder data) {
        this.add(pBlock, this.createSelfWithComponentsDrop(pBlock, data));
    }

    protected LootTable.Builder createSelfWithComponentsDrop(Block pBlock, CopyComponentsFunction.Builder data) {
        return LootTable.lootTable()
                .withPool(
                        this.applyExplosionCondition(pBlock,
                                LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F)).add(
                                        LootItem.lootTableItem(pBlock)
                                                .apply(
                                                        data
                                                )
                                )
                        )
                );
    }

    protected CopyComponentsFunction.Builder copyComponents(DataComponentType<?>... pIncludes) {
        var builder = CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY);
        for (var include : pIncludes) {
            builder.include(include);
        }
        return builder;
    }
}



