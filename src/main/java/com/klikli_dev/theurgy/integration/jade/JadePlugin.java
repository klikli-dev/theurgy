// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jade;

import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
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
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltSelectorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercurySelectorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticscapabilityprobe.LogisticsCapabilityProbeBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticscapabilityproxy.LogisticsCapabilityProxyBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlock;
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
            SaltSelectorBlock.class,
            MercurySelectorBlock.class,
            CoagulationMoldBlock.class,
            FluxCoilBlock.class,
            //wire endpoints and flux infrastructure are crosshair HUD targets now
            LogisticsConnectionNodeBlock.class,
            LogisticsItemConnectorBlock.class,
            LogisticsFluidConnectorBlock.class,
            LogisticsCapabilityProbeBlock.class,
            LogisticsCapabilityProxyBlock.class,
            MercuryFluxTransmitterBlock.class,
            MercuryFluxRelayBlock.class,
            MercuryFluxReceiverBlock.class
    );

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(MercuryFluxEnergyProvider.BLOCK, Block.class);
        registration.registerEnergyStorage(MercuryFluxEnergyProvider.Extension.INSTANCE, BlockEntity.class);
        for (Class<? extends Block> blockClass : APPARATUS_BLOCKS) {
            registration.registerFluidStorage(HiddenApparatusFluidStorage.INSTANCE, blockClass);
            registration.registerItemStorage(HiddenApparatusItemStorage.INSTANCE, blockClass);
        }
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        MercuryFluxEnergyClientProvider.register(registration);
        //ApparatusJadeProvider checks ApparatusHud.isApparatusTarget, covering apparatus and wire endpoints in one rule
        registration.registerBlockComponent(ApparatusJadeProvider.INSTANCE, Block.class);
        registration.registerFluidStorageClient(HiddenApparatusFluidStorage.INSTANCE);
        registration.registerItemStorageClient(HiddenApparatusItemStorage.INSTANCE);
    }
}
