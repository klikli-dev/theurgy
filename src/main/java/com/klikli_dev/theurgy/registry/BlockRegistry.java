// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.calcinationoven.CalcinationOvenBlock;
import com.klikli_dev.theurgy.content.apparatus.caloricfluxemitter.CaloricFluxEmitterBlock;
import com.klikli_dev.theurgy.content.apparatus.digestionvat.DigestionVatBlock;
import com.klikli_dev.theurgy.content.apparatus.distiller.DistillerBlock;
import com.klikli_dev.theurgy.content.apparatus.fermentationvat.FermentationVatBlock;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorBlock;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorMercuryVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorSaltVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorSulfurVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.liquefactioncauldron.LiquefactionCauldronBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticscapabilityprobe.LogisticsCapabilityProbeBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticscapabilityproxy.LogisticsCapabilityProxyBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsnexus.LogisticsNexusBlock;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.MercuryCapacitorBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlock;
import com.klikli_dev.theurgy.content.apparatus.mercurycatalyst.MercuryCatalystBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeCapBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeChamberBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel.DigestionVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter.FermenterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.macerationvessel.MacerationVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.distillationchamber.DistillationChamberBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.AludelBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.CoagulationMoldBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationChamberBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationPedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercuryVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurRegulatorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanSiphonBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationStillBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacAccumulatorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacCondenserBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeBlock;
import com.klikli_dev.theurgy.content.apparatus.pyromanticbrazier.PyromanticBrazierBlock;
import com.klikli_dev.theurgy.content.apparatus.reformationarray.ReformationResultPedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.reformationarray.ReformationSourcePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.reformationarray.ReformationTargetPedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.reformationarray.SulfuricFluxEmitterBlock;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class BlockRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Theurgy.MODID);

    public static final DeferredBlock<CalcinationOvenBlock> CALCINATION_OVEN =
            BLOCKS.registerBlock("calcination_oven", CalcinationOvenBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.COPPER)
                    .strength(1.0f));

    public static final DeferredBlock<PyromanticBrazierBlock> PYROMANTIC_BRAZIER =
            BLOCKS.registerBlock("pyromantic_brazier", PyromanticBrazierBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.COPPER)
                    .strength(1.0f)
                    .lightLevel((state) -> state.getValue(BlockStateProperties.LIT) ? 14 : 0));

    public static final DeferredBlock<LiquefactionCauldronBlock> LIQUEFACTION_CAULDRON =
            BLOCKS.registerBlock("liquefaction_cauldron", LiquefactionCauldronBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.COPPER)
                    .strength(1.0f));

    public static final DeferredBlock<DistillerBlock> DISTILLER =
            BLOCKS.registerBlock("distiller", DistillerBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.COPPER)
                    .strength(1.0f));

    public static final DeferredBlock<IncubatorBlock> INCUBATOR =
            BLOCKS.registerBlock("incubator", IncubatorBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.WOOD)
                    .strength(1.0f));

    public static final DeferredBlock<IncubatorMercuryVesselBlock> INCUBATOR_MERCURY_VESSEL =
            BLOCKS.registerBlock("incubator_mercury_vessel", IncubatorMercuryVesselBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.WOOD)
                    .strength(1.0f));

    public static final DeferredBlock<IncubatorSaltVesselBlock> INCUBATOR_SALT_VESSEL =
            BLOCKS.registerBlock("incubator_salt_vessel", IncubatorSaltVesselBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.WOOD)
                    .strength(1.0f));

    public static final DeferredBlock<IncubatorSulfurVesselBlock> INCUBATOR_SULFUR_VESSEL =
            BLOCKS.registerBlock("incubator_sulfur_vessel", IncubatorSulfurVesselBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.WOOD)
                    .strength(1.0f));

    public static final DeferredBlock<LogisticsNexusBlock> LOGISTICS_NEXUS =
            BLOCKS.registerBlock("logistics_nexus", LogisticsNexusBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.COPPER)
                    .strength(1.0f));

    public static final DeferredBlock<MercuryCatalystBlock> MERCURY_CATALYST =
            BLOCKS.registerBlock("mercury_catalyst", MercuryCatalystBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.METAL)
                    .strength(1.0f));

    public static final DeferredBlock<MercuryCapacitorBlock> MERCURY_CAPACITOR =
            BLOCKS.registerBlock("mercury_capacitor", MercuryCapacitorBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.METAL)
                    .strength(1.0f));

    public static final DeferredBlock<MercuryFluxBatteryBlock> MERCURY_FLUX_BATTERY =
            BLOCKS.registerBlock("mercury_flux_battery", MercuryFluxBatteryBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.METAL)
                    .strength(1.0f)
                    .lightLevel(state -> state.getValue(MercuryFluxBatteryBlock.LIGHT_LEVEL) * 5));

    public static final DeferredBlock<CaloricFluxEmitterBlock> CALORIC_FLUX_EMITTER =
            BLOCKS.registerBlock("caloric_flux_emitter", CaloricFluxEmitterBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.METAL)
                    .strength(1.0f));

    public static final DeferredBlock<SulfuricFluxEmitterBlock> SULFURIC_FLUX_EMITTER =
            BLOCKS.registerBlock("sulfuric_flux_emitter", SulfuricFluxEmitterBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.METAL)
                    .strength(1.0f));

    public static final DeferredBlock<MercuryFluxEmitterBlock> MERCURY_FLUX_EMITTER =
            BLOCKS.registerBlock("mercury_flux_emitter", MercuryFluxEmitterBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.METAL)
                    .strength(1.0f)
                    .lightLevel(state -> state.getValue(MercuryFluxEmitterBlock.ENABLED) ? 7 : 0));

    public static final DeferredBlock<MercuryFluxRelayBlock> MERCURY_FLUX_RELAY =
            BLOCKS.registerBlock("mercury_flux_relay", MercuryFluxRelayBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.METAL)
                    .strength(1.0f)
                    .lightLevel(state -> state.getValue(MercuryFluxRelayBlock.ENABLED) ? 7 : 0));

    public static final DeferredBlock<ReformationSourcePedestalBlock> REFORMATION_SOURCE_PEDESTAL =
            BLOCKS.registerBlock("reformation_source_pedestal", ReformationSourcePedestalBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.STONE)
                    .strength(1.0f));

    public static final DeferredBlock<ReformationTargetPedestalBlock> REFORMATION_TARGET_PEDESTAL =
            BLOCKS.registerBlock("reformation_target_pedestal", ReformationTargetPedestalBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.STONE)
                    .strength(1.0f));

    public static final DeferredBlock<ReformationResultPedestalBlock> REFORMATION_RESULT_PEDESTAL =
            BLOCKS.registerBlock("reformation_result_pedestal", ReformationResultPedestalBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .sound(SoundType.STONE)
                    .strength(1.0f));

    public static final DeferredBlock<FermentationVatBlock> FERMENTATION_VAT =
            BLOCKS.registerBlock("fermentation_vat", FermentationVatBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .sound(SoundType.METAL)
                    .strength(1.0f)
                    //The vat only outputs redstone on its front (see VatRedstoneHasOutputBehaviour).
                    //As a full cube it would otherwise conduct that signal to all sides
                    //(SignalGetter.getSignal returns max(own signal, conducted direct signals)
                    //for conductors), lighting dust and locking hoppers on every side.
                    .isRedstoneConductor((state, level, pos) -> false));

    public static final DeferredBlock<DigestionVatBlock> DIGESTION_VAT =
            BLOCKS.registerBlock("digestion_vat", DigestionVatBlock::new, () -> BlockBehaviour.Properties.of()
                    .noOcclusion()
                    .mapColor(MapColor.CLAY)
                    .sound(SoundType.DECORATED_POT)
                    .strength(1.0f)
                    //Same as fermentation vat: only output redstone on the front,
                    //never conduct it to other sides.
                    .isRedstoneConductor((state, level, pos) -> false));

    public static final DeferredBlock<LogisticsConnectionNodeBlock> LOGISTICS_CONNECTION_NODE =
            BLOCKS.registerBlock("logistics_connector_node", LogisticsConnectionNodeBlock::new, () -> BlockBehaviour.Properties.of()
                    .strength(0.1f)
                    .noOcclusion()
                    .forceSolidOff());

    public static final DeferredBlock<LogisticsItemConnectorBlock> LOGISTICS_ITEM_CONNECTOR =
            BLOCKS.registerBlock("logistics_item_connector", LogisticsItemConnectorBlock::new, () -> BlockBehaviour.Properties.of()
                    .strength(0.1f)
                    .noOcclusion()
                    .forceSolidOff());

    public static final DeferredBlock<LogisticsFluidConnectorBlock> LOGISTICS_FLUID_CONNECTOR =
            BLOCKS.registerBlock("logistics_fluid_connector", LogisticsFluidConnectorBlock::new, () -> BlockBehaviour.Properties.of()
                    .strength(0.1f)
                    .noOcclusion()
                    .forceSolidOff());

    public static final DeferredBlock<LogisticsMercuryFluxConnectorBlock> LOGISTICS_MERCURY_FLUX_CONNECTOR =
            BLOCKS.registerBlock("logistics_mercury_flux_connector", LogisticsMercuryFluxConnectorBlock::new, () -> BlockBehaviour.Properties.of()
                    .strength(0.1f)
                    .noOcclusion()
                    .forceSolidOff()
                    .lightLevel(state -> state.getValue(LogisticsMercuryFluxConnectorBlock.ACTIVE) ? 5 : 0));

    public static final DeferredBlock<LogisticsCapabilityProbeBlock> LOGISTICS_CAPABILITY_PROBE =
            BLOCKS.registerBlock("logistics_capability_probe", LogisticsCapabilityProbeBlock::new, () -> BlockBehaviour.Properties.of()
                    .strength(0.1f)
                    .noOcclusion()
                    .forceSolidOff());

    public static final DeferredBlock<LogisticsCapabilityProxyBlock> LOGISTICS_CAPABILITY_PROXY =
            BLOCKS.registerBlock("logistics_capability_proxy", LogisticsCapabilityProxyBlock::new, () -> BlockBehaviour.Properties.of()
                    .strength(0.1f)
                    .noOcclusion()
                    .forceSolidOff());

    public static final DeferredBlock<LiquidBlock> SAL_AMMONIAC_FLUID =
            BLOCKS.registerBlock("sal_ammoniac", p -> new LiquidBlock(FluidRegistry.SAL_AMMONIAC.get(), p),
                    () -> BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WATER)
                            .replaceable()
                            .noCollision()
                            .strength(100.0F)
                            .pushReaction(PushReaction.DESTROY)
                            .noLootTable()
                            .liquid()
                            .sound(SoundType.EMPTY));

    public static final DeferredBlock<Block> SAL_AMMONIAC_ORE =
            BLOCKS.registerBlock("sal_ammoniac_ore", p -> new DropExperienceBlock(
                            UniformInt.of(2, 5), p),
                    () -> BlockBehaviour.Properties.of()
                            .requiresCorrectToolForDrops()
                            .strength(3.0F, 3.0F));

    public static final DeferredBlock<Block> DEEPSLATE_SAL_AMMONIAC_ORE =
            BLOCKS.registerBlock("deepslate_sal_ammoniac_ore", (p) -> new DropExperienceBlock(
                            UniformInt.of(2, 5), p),
                    () -> BlockBehaviour.Properties.of()
                            .mapColor(MapColor.DEEPSLATE)
                            .strength(4.5f, 3.0f)
                            .sound(SoundType.DEEPSLATE));

    public static final DeferredBlock<Block> ZINC_ORE =
            BLOCKS.registerBlock("zinc_ore", Block::new, () -> BlockBehaviour.Properties.of()
                    .requiresCorrectToolForDrops()
                    .strength(3.0f, 3.0f));

    public static final DeferredBlock<Block> DEEPSLATE_ZINC_ORE =
            BLOCKS.registerBlock("deepslate_zinc_ore", Block::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .requiresCorrectToolForDrops()
                    .strength(4.5f, 3.0f)
                    .sound(SoundType.DEEPSLATE));

    public static final DeferredBlock<Block> ZINC_BLOCK =
            BLOCKS.registerBlock("zinc_block", Block::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(5.0f, 6.0f)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<Block> RAW_ZINC_BLOCK =
            BLOCKS.registerBlock("raw_zinc_block", Block::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.RAW_IRON)
                    .requiresCorrectToolForDrops()
                    .strength(5.0f, 6.0f)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<BrassPipeBlock> BRASS_PIPE =
            BLOCKS.registerBlock("brass_pipe", BrassPipeBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .noOcclusion()
                    .forceSolidOn()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<Block> BRASS_BLOCK =
            BLOCKS.registerBlock("brass_block", Block::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .requiresCorrectToolForDrops()
                    .strength(5.0f, 6.0f)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<HeaterBlock> HEATER =
            BLOCKS.registerBlock("heater", HeaterBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<MercurialHeaterBlock> MERCURIAL_HEATER =
            BLOCKS.registerBlock("mercurial_heater", MercurialHeaterBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<CalcinationKilnBlock> CALCINATION_KILN =
            BLOCKS.registerBlock("calcination_kiln", CalcinationKilnBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.STONE));

    public static final DeferredBlock<TankBlock> TANK =
            BLOCKS.registerBlock("tank", TankBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.GLASS));

    public static final DeferredBlock<CollectorBlock> COLLECTOR =
            BLOCKS.registerBlock("collector", CollectorBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<CrystallizerBlock> CRYSTALLIZER =
            BLOCKS.registerBlock("crystallizer", CrystallizerBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<SteamEngineBlock> STEAM_ENGINE =
            BLOCKS.registerBlock("steam_engine", SteamEngineBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<MercurialEngineBlock> MERCURIAL_ENGINE =
            BLOCKS.registerBlock("mercurial_engine", MercurialEngineBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<MercurialEnginePedestalBlock> MERCURIAL_ENGINE_PEDESTAL =
            BLOCKS.registerBlock("mercurial_engine_pedestal", MercurialEnginePedestalBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<BellowsBlock> BELLOWS =
            BLOCKS.registerBlock("bellows", BellowsBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.WOOD));

    public static final DeferredBlock<GrinderBlock> GRINDER =
            BLOCKS.registerBlock("grinder", GrinderBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.STONE));

    public static final DeferredBlock<PumpBlock> PUMP =
            BLOCKS.registerBlock("pump", PumpBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<PulleyBlock> PULLEY =
            BLOCKS.registerBlock("pulley", PulleyBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<GearboxBlock> GEARBOX =
            BLOCKS.registerBlock("gearbox", GearboxBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<BoilerBlock> BOILER =
            BLOCKS.registerBlock("boiler", BoilerBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<DistillationChamberBlock> DISTILLATION_CHAMBER =
            BLOCKS.registerBlock("distillation_chamber", DistillationChamberBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<CentrifugeMotorBlock> CENTRIFUGE_MOTOR =
            BLOCKS.registerBlock("centrifuge_motor", CentrifugeMotorBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.METAL));

    public static final DeferredBlock<CentrifugeChamberBlock> CENTRIFUGE_CHAMBER =
            BLOCKS.registerBlock("centrifuge_chamber", CentrifugeChamberBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<CentrifugeCapBlock> CENTRIFUGE_CAP =
            BLOCKS.registerBlock("centrifuge_cap", CentrifugeCapBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<MacerationVesselBlock> MACERATION_VESSEL =
            BLOCKS.registerBlock("maceration_vessel", MacerationVesselBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<PelicanVesselBlock> PELICAN_VESSEL =
            BLOCKS.registerBlock("pelican_vessel", PelicanVesselBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<PelicanSiphonBlock> PELICAN_SIPHON =
            BLOCKS.registerBlock("pelican_siphon", PelicanSiphonBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<SalAmmoniacAccumulatorBlock> SAL_AMMONIAC_ACCUMULATOR =
            BLOCKS.registerBlock("sal_ammoniac_accumulator", SalAmmoniacAccumulatorBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<SalAmmoniacCondenserBlock> SAL_AMMONIAC_CONDENSER =
            BLOCKS.registerBlock("sal_ammoniac_condenser", SalAmmoniacCondenserBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.GLASS));

    public static final DeferredBlock<IncubationPedestalBlock> INCUBATION_PEDESTAL =
            BLOCKS.registerBlock("incubation_pedestal", IncubationPedestalBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<IncubationChamberBlock> INCUBATION_CHAMBER =
            BLOCKS.registerBlock("incubation_chamber", IncubationChamberBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.GLASS));

    public static final DeferredBlock<DigestionVesselBlock> DIGESTION_VESSEL =
            BLOCKS.registerBlock("digestion_vessel", DigestionVesselBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<FermenterBlock> FERMENTER =
            BLOCKS.registerBlock("fermenter", FermenterBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<AludelBlock> ALUDEL =
            BLOCKS.registerBlock("aludel", AludelBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<ReformationStillBlock> REFORMATION_STILL =
            BLOCKS.registerBlock("reformation_still", ReformationStillBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<SaltVesselBlock> SALT_VESSEL =
            BLOCKS.registerBlock("salt_vessel", SaltVesselBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.GLASS));

    public static final DeferredBlock<MercuryVesselBlock> MERCURY_VESSEL =
            BLOCKS.registerBlock("mercury_vessel", MercuryVesselBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.GLASS));

    public static final DeferredBlock<SulfurVesselBlock> SULFUR_VESSEL =
            BLOCKS.registerBlock("sulfur_vessel", SulfurVesselBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.GLASS));

    public static final DeferredBlock<SulfurRegulatorBlock> SULFUR_REGULATOR =
            BLOCKS.registerBlock("sulfur_regulator", SulfurRegulatorBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<CoagulationMoldBlock> COAGULATION_MOLD =
            BLOCKS.registerBlock("coagulation_mold", CoagulationMoldBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<FluxCoilBlock> FLUX_COIL =
            BLOCKS.registerBlock("flux_coil", FluxCoilBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER));

    public static final DeferredBlock<ExcitationCoilBlock> EXCITATION_COIL =
            BLOCKS.registerBlock("excitation_coil", ExcitationCoilBlock::new, () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()
                    .strength(1.0f, 6.0f)
                    .sound(SoundType.COPPER)
                    .lightLevel(state -> state.getValue(ExcitationCoilBlock.ACTIVE) ? 7 : 0));
}
