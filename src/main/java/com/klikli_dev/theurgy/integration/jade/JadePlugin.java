// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jade;

import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeCapBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeChamberBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel.DigestionVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter.FermenterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.macerationvessel.MacerationVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.distillationchamber.DistillationChamberBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.AludelBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.CoagulationMoldBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationChamberBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationPedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercuryVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurRegulatorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanSiphonBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacAccumulatorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacCondenserBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

import java.util.List;

@WailaPlugin
public class JadePlugin implements IWailaPlugin {

    private static final List<Class<? extends Block>> APPARATUS_BLOCKS = List.of(
            BrassPipeBlock.class,
            HeaterBlock.class,
            MercurialHeaterBlock.class,
            CalcinationKilnBlock.class,
            CrystallizerBlock.class,
            CollectorBlock.class,
            TankBlock.class,
            BoilerBlock.class,
            SteamEngineBlock.class,
            MercurialEngineBlock.class,
            MercurialEnginePedestalBlock.class,
            BellowsBlock.class,
            PulleyBlock.class,
            GrinderBlock.class,
            PumpBlock.class,
            DistillationChamberBlock.class,
            MacerationVesselBlock.class,
            CentrifugeMotorBlock.class,
            CentrifugeChamberBlock.class,
            CentrifugeCapBlock.class,
            PelicanVesselBlock.class,
            PelicanSiphonBlock.class,
            SalAmmoniacAccumulatorBlock.class,
            SalAmmoniacCondenserBlock.class,
            IncubationPedestalBlock.class,
            IncubationChamberBlock.class,
            DigestionVesselBlock.class,
            FermenterBlock.class,
            AludelBlock.class,
            ExcitationCoilBlock.class,
            SaltVesselBlock.class,
            MercuryVesselBlock.class,
            SulfurRegulatorBlock.class,
            CoagulationMoldBlock.class,
            FluxCoilBlock.class
    );

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(MercuryFluxEnergyProvider.BLOCK, Block.class);
        registration.registerEnergyStorage(MercuryFluxEnergyProvider.Extension.INSTANCE, BlockEntity.class);
        registration.registerBlockDataProvider(MercuryFluxInfrastructureJadeProvider.INSTANCE, MercuryFluxEmitterBlock.class);
        registration.registerBlockDataProvider(MercuryFluxInfrastructureJadeProvider.INSTANCE, MercuryFluxRelayBlock.class);
        registration.registerBlockDataProvider(MercuryFluxInfrastructureJadeProvider.INSTANCE, LogisticsMercuryFluxConnectorBlock.class);
        registration.registerBlockDataProvider(LogisticsConnectorJadeProvider.INSTANCE, LogisticsItemConnectorBlock.class);
        registration.registerBlockDataProvider(LogisticsConnectorJadeProvider.INSTANCE, LogisticsFluidConnectorBlock.class);
        registration.registerBlockDataProvider(LogisticsConnectorJadeProvider.INSTANCE, LogisticsConnectionNodeBlock.class);
        for (Class<? extends Block> blockClass : APPARATUS_BLOCKS) {
            registration.registerFluidStorage(HiddenApparatusFluidStorage.INSTANCE, blockClass);
            registration.registerItemStorage(HiddenApparatusItemStorage.INSTANCE, blockClass);
        }
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        MercuryFluxEnergyClientProvider.register(registration);
        registration.registerBlockComponent(MercuryFluxInfrastructureJadeProvider.INSTANCE, MercuryFluxEmitterBlock.class);
        registration.registerBlockComponent(MercuryFluxInfrastructureJadeProvider.INSTANCE, MercuryFluxRelayBlock.class);
        registration.registerBlockComponent(MercuryFluxInfrastructureJadeProvider.INSTANCE, LogisticsMercuryFluxConnectorBlock.class);
        registration.registerBlockComponent(LogisticsConnectorJadeProvider.INSTANCE, LogisticsItemConnectorBlock.class);
        registration.registerBlockComponent(LogisticsConnectorJadeProvider.INSTANCE, LogisticsFluidConnectorBlock.class);
        registration.registerBlockComponent(LogisticsConnectorJadeProvider.INSTANCE, LogisticsConnectionNodeBlock.class);
        for (Class<? extends Block> blockClass : APPARATUS_BLOCKS) {
            registration.registerBlockComponent(ApparatusJadeProvider.INSTANCE, blockClass);
        }
        //a gearbox has no fluid or item storage, but its relay status is shown like a pulley's
        registration.registerBlockComponent(ApparatusJadeProvider.INSTANCE, GearboxBlock.class);
        registration.registerFluidStorageClient(HiddenApparatusFluidStorage.INSTANCE);
        registration.registerItemStorageClient(HiddenApparatusItemStorage.INSTANCE);
    }
}
