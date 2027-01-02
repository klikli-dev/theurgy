// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.calcinationoven.CalcinationOvenBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.caloricfluxemitter.CaloricFluxEmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.digestionvat.DigestionVatBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.distiller.DistillerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.fermentationvat.FermentationVatBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorMercuryVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorSaltVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorSulfurVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.liquefactioncauldron.LiquefactionCauldronBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crucible.CrucibleBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.divination.DivinationCradleBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeCapBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeChamberBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel.DigestionVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter.FermenterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.macerationvessel.MacerationVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.distillationchamber.DistillationChamberBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.AludelBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.CoagulationMoldBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationChamberBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationPedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercuryVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurRegulatorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltSelectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercurySelectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanSiphonBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationStillBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacAccumulatorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacCondenserBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticscapabilityproxy.LogisticsCapabilityProxyBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsnexus.LogisticsNexusBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.MercuryCapacitorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycatalyst.MercuryCatalystBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.pyromanticbrazier.PyromanticBrazierBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.reformationarray.ReformationResultPedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.reformationarray.ReformationSourcePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.reformationarray.ReformationTargetPedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.reformationarray.SulfuricFluxEmitterBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;
import java.util.function.Supplier;

public class BlockEntityRegistry {
    public static final DeferredRegister<BlockEntityType<?>> BLOCKS = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Theurgy.MODID);

    public static final Supplier<BlockEntityType<CalcinationOvenBlockEntity>> CALCINATION_OVEN =
            BLOCKS.register("calcination_oven", () ->
                    new BlockEntityType<>(CalcinationOvenBlockEntity::new, Set.of(BlockRegistry.CALCINATION_OVEN.get())));

    public static final Supplier<BlockEntityType<PyromanticBrazierBlockEntity>> PYROMANTIC_BRAZIER =
            BLOCKS.register("pyromantic_brazier", () ->
                    new BlockEntityType<>(PyromanticBrazierBlockEntity::new, Set.of(BlockRegistry.PYROMANTIC_BRAZIER.get())));

    public static final Supplier<BlockEntityType<LiquefactionCauldronBlockEntity>> LIQUEFACTION_CAULDRON =
            BLOCKS.register("liquefaction_cauldron", () ->
                    new BlockEntityType<>(LiquefactionCauldronBlockEntity::new, Set.of(BlockRegistry.LIQUEFACTION_CAULDRON.get())));

    public static final Supplier<BlockEntityType<DistillerBlockEntity>> DISTILLER =
            BLOCKS.register("distiller", () ->
                    new BlockEntityType<>(DistillerBlockEntity::new, Set.of(BlockRegistry.DISTILLER.get())));

    public static final Supplier<BlockEntityType<IncubatorBlockEntity>> INCUBATOR =
            BLOCKS.register("incubator", () ->
                    new BlockEntityType<>(IncubatorBlockEntity::new, Set.of(BlockRegistry.INCUBATOR.get())));

    public static final Supplier<BlockEntityType<IncubatorMercuryVesselBlockEntity>> INCUBATOR_MERCURY_VESSEL =
            BLOCKS.register("incubator_mercury_vessel", () ->
                    new BlockEntityType<>(IncubatorMercuryVesselBlockEntity::new, Set.of(BlockRegistry.INCUBATOR_MERCURY_VESSEL.get())));

    public static final Supplier<BlockEntityType<IncubatorSaltVesselBlockEntity>> INCUBATOR_SALT_VESSEL =
            BLOCKS.register("incubator_salt_vessel", () ->
                    new BlockEntityType<>(IncubatorSaltVesselBlockEntity::new, Set.of(BlockRegistry.INCUBATOR_SALT_VESSEL.get())));

    public static final Supplier<BlockEntityType<IncubatorSulfurVesselBlockEntity>> INCUBATOR_SULFUR_VESSEL =
            BLOCKS.register("incubator_sulfur_vessel", () ->
                    new BlockEntityType<>(IncubatorSulfurVesselBlockEntity::new, Set.of(BlockRegistry.INCUBATOR_SULFUR_VESSEL.get())));

    public static final Supplier<BlockEntityType<LogisticsNexusBlockEntity>> LOGISTICS_NEXUS =
            BLOCKS.register("logistics_nexus", () ->
                    new BlockEntityType<>(LogisticsNexusBlockEntity::new, Set.of(BlockRegistry.LOGISTICS_NEXUS.get())));

    public static final Supplier<BlockEntityType<MercuryCatalystBlockEntity>> MERCURY_CATALYST =
            BLOCKS.register("mercury_catalyst", () ->
                    new BlockEntityType<>(MercuryCatalystBlockEntity::new, Set.of(BlockRegistry.MERCURY_CATALYST.get())));

    public static final Supplier<BlockEntityType<MercuryCapacitorBlockEntity>> MERCURY_CAPACITOR =
            BLOCKS.register("mercury_capacitor", () ->
                    new BlockEntityType<>(MercuryCapacitorBlockEntity::new, Set.of(BlockRegistry.MERCURY_CAPACITOR.get())));

    public static final Supplier<BlockEntityType<MercuryFluxBatteryBlockEntity>> MERCURY_FLUX_BATTERY =
            BLOCKS.register("mercury_flux_battery", () ->
                    new BlockEntityType<>(MercuryFluxBatteryBlockEntity::new, Set.of(BlockRegistry.MERCURY_FLUX_BATTERY.get())));

    public static final Supplier<BlockEntityType<CaloricFluxEmitterBlockEntity>> CALORIC_FLUX_EMITTER =
            BLOCKS.register("caloric_flux_emitter", () ->
                    new BlockEntityType<>(CaloricFluxEmitterBlockEntity::new, Set.of(BlockRegistry.CALORIC_FLUX_EMITTER.get())));

    public static final Supplier<BlockEntityType<ReformationSourcePedestalBlockEntity>> REFORMATION_SOURCE_PEDESTAL =
            BLOCKS.register("reformation_source_pedestal", () ->
                    new BlockEntityType<>(ReformationSourcePedestalBlockEntity::new, Set.of(BlockRegistry.REFORMATION_SOURCE_PEDESTAL.get())));

    public static final Supplier<BlockEntityType<ReformationTargetPedestalBlockEntity>> REFORMATION_TARGET_PEDESTAL =
            BLOCKS.register("reformation_target_pedestal", () ->
                    new BlockEntityType<>(ReformationTargetPedestalBlockEntity::new, Set.of(BlockRegistry.REFORMATION_TARGET_PEDESTAL.get())));

    public static final Supplier<BlockEntityType<ReformationResultPedestalBlockEntity>> REFORMATION_RESULT_PEDESTAL =
            BLOCKS.register("reformation_result_pedestal", () ->
                    new BlockEntityType<>(ReformationResultPedestalBlockEntity::new, Set.of(BlockRegistry.REFORMATION_RESULT_PEDESTAL.get())));

    public static final Supplier<BlockEntityType<SulfuricFluxEmitterBlockEntity>> SULFURIC_FLUX_EMITTER =
            BLOCKS.register("sulfuric_flux_emitter", () ->
                    new BlockEntityType<>(SulfuricFluxEmitterBlockEntity::new, Set.of(BlockRegistry.SULFURIC_FLUX_EMITTER.get())));

    public static final Supplier<BlockEntityType<MercuryFluxTransmitterBlockEntity>> MERCURY_FLUX_TRANSMITTER =
            BLOCKS.register("mercury_flux_transmitter", () ->
                    new BlockEntityType<>(MercuryFluxTransmitterBlockEntity::new, Set.of(BlockRegistry.MERCURY_FLUX_TRANSMITTER.get())));

    public static final Supplier<BlockEntityType<MercuryFluxRelayBlockEntity>> MERCURY_FLUX_RELAY =
            BLOCKS.register("mercury_flux_relay", () ->
                    new BlockEntityType<>(MercuryFluxRelayBlockEntity::new, Set.of(BlockRegistry.MERCURY_FLUX_RELAY.get())));

    public static final Supplier<BlockEntityType<MercuryFluxReceiverBlockEntity>> MERCURY_FLUX_RECEIVER =
            BLOCKS.register("mercury_flux_receiver", () ->
                    new BlockEntityType<>(MercuryFluxReceiverBlockEntity::new, Set.of(BlockRegistry.MERCURY_FLUX_RECEIVER.get())));

    /**
     * Legacy mercury flux emitter block entity kept so existing worlds keep their stored flux and links.
     *
     * @deprecated Use {@link MercuryFluxTransmitterBlockEntity} with a Mercury Flux Receiver instead. Will be removed
     * in a future version.
     */
    @Deprecated(forRemoval = true)
    public static final Supplier<BlockEntityType<MercuryFluxEmitterBlockEntity>> MERCURY_FLUX_EMITTER =
            BLOCKS.register("mercury_flux_emitter", () ->
                    new BlockEntityType<>(MercuryFluxEmitterBlockEntity::new, Set.of(BlockRegistry.MERCURY_FLUX_EMITTER.get())));

    public static final Supplier<BlockEntityType<FermentationVatBlockEntity>> FERMENTATION_VAT =
            BLOCKS.register("fermentation_vat", () ->
                    new BlockEntityType<>(FermentationVatBlockEntity::new, Set.of(BlockRegistry.FERMENTATION_VAT.get())));

    public static final Supplier<BlockEntityType<DigestionVatBlockEntity>> DIGESTION_VAT =
            BLOCKS.register("digestion_vat", () ->
                    new BlockEntityType<>(DigestionVatBlockEntity::new, Set.of(BlockRegistry.DIGESTION_VAT.get())));

    public static final Supplier<BlockEntityType<LogisticsItemConnectorBlockEntity>> LOGISTICS_ITEM_CONNECTOR =
            BLOCKS.register(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.getId().getPath(), () ->
                    new BlockEntityType<>(LogisticsItemConnectorBlockEntity::new, Set.of(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get())));

    public static final Supplier<BlockEntityType<LogisticsFluidConnectorBlockEntity>> LOGISTICS_FLUID_CONNECTOR =
            BLOCKS.register(BlockRegistry.LOGISTICS_FLUID_CONNECTOR.getId().getPath(), () ->
                    new BlockEntityType<>(LogisticsFluidConnectorBlockEntity::new, Set.of(BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get())));

    public static final Supplier<BlockEntityType<LogisticsCapabilityProxyBlockEntity>> LOGISTICS_CAPABILITY_PROXY =
            BLOCKS.register(BlockRegistry.LOGISTICS_CAPABILITY_PROXY.getId().getPath(), () ->
                    new BlockEntityType<>(LogisticsCapabilityProxyBlockEntity::new, Set.of(BlockRegistry.LOGISTICS_CAPABILITY_PROXY.get())));

    public static final Supplier<BlockEntityType<LogisticsConnectionNodeBlockEntity>> LOGISTICS_CONNECTION_NODE =
            BLOCKS.register(BlockRegistry.LOGISTICS_CONNECTION_NODE.getId().getPath(), () ->
                    new BlockEntityType<>(LogisticsConnectionNodeBlockEntity::new, Set.of(BlockRegistry.LOGISTICS_CONNECTION_NODE.get())));

    public static final Supplier<BlockEntityType<LogisticsMercuryFluxConnectorBlockEntity>> LOGISTICS_MERCURY_FLUX_CONNECTOR =
            BLOCKS.register("logistics_mercury_flux_connector", () ->
                    new BlockEntityType<>(LogisticsMercuryFluxConnectorBlockEntity::new, Set.of(BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get())));

    public static final Supplier<BlockEntityType<HeaterBlockEntity>> HEATER =
            BLOCKS.register("heater", () ->
                    new BlockEntityType<>(HeaterBlockEntity::new, Set.of(BlockRegistry.HEATER.get())));

    public static final Supplier<BlockEntityType<MercurialHeaterBlockEntity>> MERCURIAL_HEATER =
            BLOCKS.register("mercurial_heater", () ->
                    new BlockEntityType<>(MercurialHeaterBlockEntity::new, Set.of(BlockRegistry.MERCURIAL_HEATER.get())));

    public static final Supplier<BlockEntityType<CalcinationKilnBlockEntity>> CALCINATION_KILN =
            BLOCKS.register("calcination_kiln", () ->
                    new BlockEntityType<>(CalcinationKilnBlockEntity::new, Set.of(BlockRegistry.CALCINATION_KILN.get())));

    public static final Supplier<BlockEntityType<CrucibleBlockEntity>> CRUCIBLE =
            BLOCKS.register("crucible", () ->
                    new BlockEntityType<>(CrucibleBlockEntity::new, Set.of(BlockRegistry.CRUCIBLE.get())));

    public static final Supplier<BlockEntityType<TankBlockEntity>> TANK =
            BLOCKS.register("tank", () ->
                    new BlockEntityType<>(TankBlockEntity::new, Set.of(BlockRegistry.TANK.get())));

    public static final Supplier<BlockEntityType<CollectorBlockEntity>> COLLECTOR =
            BLOCKS.register("collector", () ->
                    new BlockEntityType<>(CollectorBlockEntity::new, Set.of(BlockRegistry.COLLECTOR.get())));

    public static final Supplier<BlockEntityType<CrystallizerBlockEntity>> CRYSTALLIZER =
            BLOCKS.register("crystallizer", () ->
                    new BlockEntityType<>(CrystallizerBlockEntity::new, Set.of(BlockRegistry.CRYSTALLIZER.get())));

    public static final Supplier<BlockEntityType<SteamEngineBlockEntity>> STEAM_ENGINE =
            BLOCKS.register("steam_engine", () ->
                    new BlockEntityType<>(SteamEngineBlockEntity::new, Set.of(BlockRegistry.STEAM_ENGINE.get())));

    public static final Supplier<BlockEntityType<MercurialEngineBlockEntity>> MERCURIAL_ENGINE =
            BLOCKS.register("mercurial_engine", () ->
                    new BlockEntityType<>(MercurialEngineBlockEntity::new, Set.of(BlockRegistry.MERCURIAL_ENGINE.get())));

    public static final Supplier<BlockEntityType<MercurialEnginePedestalBlockEntity>> MERCURIAL_ENGINE_PEDESTAL =
            BLOCKS.register("mercurial_engine_pedestal", () ->
                    new BlockEntityType<>(MercurialEnginePedestalBlockEntity::new, Set.of(BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get())));

    public static final Supplier<BlockEntityType<BellowsBlockEntity>> BELLOWS =
            BLOCKS.register("bellows", () ->
                    new BlockEntityType<>(BellowsBlockEntity::new, Set.of(BlockRegistry.BELLOWS.get())));

    public static final Supplier<BlockEntityType<GrinderBlockEntity>> GRINDER =
            BLOCKS.register("grinder", () ->
                    new BlockEntityType<>(GrinderBlockEntity::new, Set.of(BlockRegistry.GRINDER.get())));

    public static final Supplier<BlockEntityType<HandCrankBlockEntity>> HAND_CRANK =
            BLOCKS.register("hand_crank", () ->
                    new BlockEntityType<>(HandCrankBlockEntity::new, Set.of(BlockRegistry.HAND_CRANK.get())));

    public static final Supplier<BlockEntityType<PumpBlockEntity>> PUMP =
            BLOCKS.register("pump", () ->
                    new BlockEntityType<>(PumpBlockEntity::new, Set.of(BlockRegistry.PUMP.get())));

    public static final Supplier<BlockEntityType<PulleyBlockEntity>> PULLEY =
            BLOCKS.register("pulley", () ->
                    new BlockEntityType<>(PulleyBlockEntity::new, Set.of(BlockRegistry.PULLEY.get())));

    public static final Supplier<BlockEntityType<AxleBlockEntity>> AXLE =
            BLOCKS.register("axle", () ->
                    new BlockEntityType<>(AxleBlockEntity::new, Set.of(BlockRegistry.AXLE.get())));

    public static final Supplier<BlockEntityType<GearboxBlockEntity>> GEARBOX =
            BLOCKS.register("gearbox", () ->
                    new BlockEntityType<>(GearboxBlockEntity::new, Set.of(BlockRegistry.GEARBOX.get())));

    public static final Supplier<BlockEntityType<BoilerBlockEntity>> BOILER =
            BLOCKS.register("boiler", () ->
                    new BlockEntityType<>(BoilerBlockEntity::new, Set.of(BlockRegistry.BOILER.get())));

    public static final Supplier<BlockEntityType<DistillationChamberBlockEntity>> DISTILLATION_CHAMBER =
            BLOCKS.register("distillation_chamber", () ->
                    new BlockEntityType<>(DistillationChamberBlockEntity::new, Set.of(BlockRegistry.DISTILLATION_CHAMBER.get())));

    public static final Supplier<BlockEntityType<CentrifugeMotorBlockEntity>> CENTRIFUGE_MOTOR =
            BLOCKS.register("centrifuge_motor", () ->
                    new BlockEntityType<>(CentrifugeMotorBlockEntity::new, Set.of(BlockRegistry.CENTRIFUGE_MOTOR.get())));

    public static final Supplier<BlockEntityType<CentrifugeChamberBlockEntity>> CENTRIFUGE_CHAMBER =
            BLOCKS.register("centrifuge_chamber", () ->
                    new BlockEntityType<>(CentrifugeChamberBlockEntity::new, Set.of(BlockRegistry.CENTRIFUGE_CHAMBER.get())));

    public static final Supplier<BlockEntityType<CentrifugeCapBlockEntity>> CENTRIFUGE_CAP =
            BLOCKS.register("centrifuge_cap", () ->
                    new BlockEntityType<>(CentrifugeCapBlockEntity::new, Set.of(BlockRegistry.CENTRIFUGE_CAP.get())));

    public static final Supplier<BlockEntityType<MacerationVesselBlockEntity>> MACERATION_VESSEL =
            BLOCKS.register("maceration_vessel", () ->
                    new BlockEntityType<>(MacerationVesselBlockEntity::new, Set.of(BlockRegistry.MACERATION_VESSEL.get())));

    public static final Supplier<BlockEntityType<PelicanVesselBlockEntity>> PELICAN_VESSEL =
            BLOCKS.register("pelican_vessel", () ->
                    new BlockEntityType<>(PelicanVesselBlockEntity::new, Set.of(BlockRegistry.PELICAN_VESSEL.get())));

    public static final Supplier<BlockEntityType<PelicanSiphonBlockEntity>> PELICAN_SIPHON =
            BLOCKS.register("pelican_siphon", () ->
                    new BlockEntityType<>(PelicanSiphonBlockEntity::new, Set.of(BlockRegistry.PELICAN_SIPHON.get())));

    public static final Supplier<BlockEntityType<SalAmmoniacAccumulatorBlockEntity>> SAL_AMMONIAC_ACCUMULATOR =
            BLOCKS.register("sal_ammoniac_accumulator", () ->
                    new BlockEntityType<>(SalAmmoniacAccumulatorBlockEntity::new, Set.of(BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get())));

    public static final Supplier<BlockEntityType<SalAmmoniacCondenserBlockEntity>> SAL_AMMONIAC_CONDENSER =
            BLOCKS.register("sal_ammoniac_condenser", () ->
                    new BlockEntityType<>(SalAmmoniacCondenserBlockEntity::new, Set.of(BlockRegistry.SAL_AMMONIAC_CONDENSER.get())));

    public static final Supplier<BlockEntityType<IncubationPedestalBlockEntity>> INCUBATION_PEDESTAL =
            BLOCKS.register("incubation_pedestal", () ->
                    new BlockEntityType<>(IncubationPedestalBlockEntity::new, Set.of(BlockRegistry.INCUBATION_PEDESTAL.get())));

    public static final Supplier<BlockEntityType<IncubationChamberBlockEntity>> INCUBATION_CHAMBER =
            BLOCKS.register("incubation_chamber", () ->
                    new BlockEntityType<>(IncubationChamberBlockEntity::new, Set.of(BlockRegistry.INCUBATION_CHAMBER.get())));

    public static final Supplier<BlockEntityType<DivinationCradleBlockEntity>> DIVINATION_CRADLE =
            BLOCKS.register("divination_cradle", () ->
                    new BlockEntityType<>(DivinationCradleBlockEntity::new, Set.of(BlockRegistry.DIVINATION_CRADLE.get())));

    public static final Supplier<BlockEntityType<DigestionVesselBlockEntity>> DIGESTION_VESSEL =
            BLOCKS.register("digestion_vessel", () ->
                    new BlockEntityType<>(DigestionVesselBlockEntity::new, Set.of(BlockRegistry.DIGESTION_VESSEL.get())));

    public static final Supplier<BlockEntityType<FermenterBlockEntity>> FERMENTER =
            BLOCKS.register("fermenter", () ->
                    new BlockEntityType<>(FermenterBlockEntity::new, Set.of(BlockRegistry.FERMENTER.get())));

    public static final Supplier<BlockEntityType<AludelBlockEntity>> ALUDEL =
            BLOCKS.register("aludel", () ->
                    new BlockEntityType<>(AludelBlockEntity::new, Set.of(BlockRegistry.ALUDEL.get())));

    public static final Supplier<BlockEntityType<ExcitationCoilBlockEntity>> EXCITATION_COIL =
            BLOCKS.register("excitation_coil", () ->
                    new BlockEntityType<>(ExcitationCoilBlockEntity::new, Set.of(BlockRegistry.EXCITATION_COIL.get())));

    public static final Supplier<BlockEntityType<ReformationStillBlockEntity>> REFORMATION_STILL =
            BLOCKS.register("reformation_still", () ->
                    new BlockEntityType<>(ReformationStillBlockEntity::new, Set.of(BlockRegistry.REFORMATION_STILL.get())));

    public static final Supplier<BlockEntityType<SaltVesselBlockEntity>> SALT_VESSEL =
            BLOCKS.register("salt_vessel", () ->
                    new BlockEntityType<>(SaltVesselBlockEntity::new, Set.of(BlockRegistry.SALT_VESSEL.get())));

    public static final Supplier<BlockEntityType<MercuryVesselBlockEntity>> MERCURY_VESSEL =
            BLOCKS.register("mercury_vessel", () ->
                    new BlockEntityType<>(MercuryVesselBlockEntity::new, Set.of(BlockRegistry.MERCURY_VESSEL.get())));

    public static final Supplier<BlockEntityType<SulfurVesselBlockEntity>> SULFUR_VESSEL =
            BLOCKS.register("sulfur_vessel", () ->
                    new BlockEntityType<>(SulfurVesselBlockEntity::new, Set.of(BlockRegistry.SULFUR_VESSEL.get())));

    public static final Supplier<BlockEntityType<SulfurRegulatorBlockEntity>> SULFUR_REGULATOR =
            BLOCKS.register("sulfur_regulator", () ->
                    new BlockEntityType<>(SulfurRegulatorBlockEntity::new, Set.of(BlockRegistry.SULFUR_REGULATOR.get())));

    public static final Supplier<BlockEntityType<SaltSelectorBlockEntity>> SALT_SELECTOR =
            BLOCKS.register("salt_selector", () ->
                    new BlockEntityType<>(SaltSelectorBlockEntity::new, Set.of(BlockRegistry.SALT_SELECTOR.get())));

    public static final Supplier<BlockEntityType<MercurySelectorBlockEntity>> MERCURY_SELECTOR =
            BLOCKS.register("mercury_selector", () ->
                    new BlockEntityType<>(MercurySelectorBlockEntity::new, Set.of(BlockRegistry.MERCURY_SELECTOR.get())));

    public static final Supplier<BlockEntityType<CoagulationMoldBlockEntity>> COAGULATION_MOLD =
            BLOCKS.register("coagulation_mold", () ->
                    new BlockEntityType<>(CoagulationMoldBlockEntity::new, Set.of(BlockRegistry.COAGULATION_MOLD.get())));

    public static final Supplier<BlockEntityType<FluxCoilBlockEntity>> FLUX_COIL =
            BLOCKS.register("flux_coil", () ->
                    new BlockEntityType<>(FluxCoilBlockEntity::new, Set.of(BlockRegistry.FLUX_COIL.get())));

    public static final Supplier<BlockEntityType<BrassPipeBlockEntity>> BRASS_PIPE =
            BLOCKS.register("brass_pipe", () ->
                    new BlockEntityType<>(BrassPipeBlockEntity::new, Set.of(BlockRegistry.BRASS_PIPE.get())));

}
