// SPDX-FileCopyrightText: 2022 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy;

import com.klikli_dev.theurgy.config.ClientConfig;
import com.klikli_dev.theurgy.config.CommonConfig;
import com.klikli_dev.theurgy.config.ServerConfig;
import com.klikli_dev.theurgy.content.apparatus.calcinationoven.render.CalcinationOvenRenderer;
import com.klikli_dev.theurgy.content.apparatus.logistics.legacy.LegacyLogisticsRegistry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerGaugeLayer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crucible.CrucibleBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crucible.CrucibleBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel.DigestionVesselRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.divination.DivinationCradleRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.AludelRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.fermenter.FermenterRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.macerationvessel.MacerationVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.macerationvessel.MacerationVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.distillationchamber.DistillationChamberBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.distillationchamber.DistillationChamberBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHud;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanSiphonRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.CoagulationMoldBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.CoagulationMoldBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationChamberRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationPedestalRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercuryVesselRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurVesselRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltVesselRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SulfurRegulatorRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.SaltSelectorRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.MercurySelectorRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.RegulatorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.render.BrassPipeRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationStillRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.PolyMeshGeoLoader;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacAccumulatorRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacCondenserRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankRenderer;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.klikli_dev.theurgy.content.apparatus.digestionvat.DigestionVatRenderer;
import com.klikli_dev.theurgy.content.apparatus.distiller.render.DistillerRenderer;
import com.klikli_dev.theurgy.content.apparatus.incubator.render.IncubatorMercuryVesselRenderer;
import com.klikli_dev.theurgy.content.apparatus.incubator.render.IncubatorSaltVesselRenderer;
import com.klikli_dev.theurgy.content.apparatus.incubator.render.IncubatorSulfurVesselRenderer;
import com.klikli_dev.theurgy.content.apparatus.liquefactioncauldron.render.LiquefactionCauldronRenderer;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logistics.render.LogisticsConnectorRenderer;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.render.LogisticsConnectionNodeRenderer;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.render.LogisticsMercuryFluxConnectorRenderer;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsnexus.render.LogisticsNexusRenderer;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.MercuryCapacitorBlock;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.render.MercuryCapacitorRenderer;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.render.MercuryFluxBatteryConnectionsModel;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.render.MercuryFluxBatteryRenderer;
import com.klikli_dev.theurgy.content.apparatus.mercurycatalyst.MercuryCatalystBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.render.MercuryFluxTransmitterRenderer;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxClientAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.render.MercuryFluxRelayRenderer;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverClientAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.render.MercuryFluxReceiverRenderer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalRenderer;
import com.klikli_dev.theurgy.content.apparatus.pyromanticbrazier.PyromanticBrazierBlock;
import com.klikli_dev.theurgy.content.item.derivative.AlchemicalDerivativeItem;
import com.klikli_dev.theurgy.content.item.filter.FilterStyles;
import com.klikli_dev.theurgy.content.item.renderer.DivinationDistanceProperty;
import com.klikli_dev.theurgy.content.item.salt.AlchemicalSaltItem;
import com.klikli_dev.theurgy.content.item.mercurialwand.MercurialWandItem;
import com.klikli_dev.theurgy.content.item.wire.WireItem;
import com.klikli_dev.theurgy.content.render.*;
import com.klikli_dev.theurgy.content.render.inworldhud.ClientItemStacksTooltip;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUD;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDRegistry;
import com.klikli_dev.theurgy.content.render.inworldhud.ItemStacksTooltip;
import com.klikli_dev.theurgy.content.render.itemhud.ItemHUD;
import com.klikli_dev.theurgy.content.render.outliner.Outliner;
import com.klikli_dev.theurgy.datagen.TheurgyDataGenerators;
import com.klikli_dev.theurgy.gametest.GameTestRegistry;
import com.klikli_dev.theurgy.integration.modonomicon.PageRenderers;
import com.klikli_dev.theurgy.integration.modonomicon.TheurgyModonomiconPageTypeRegistry;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.LogisticsConnectorTintSources;
import com.klikli_dev.theurgy.logistics.LogisticsTransferManager;
import com.klikli_dev.theurgy.logistics.LogisticsTransferSync;
import com.klikli_dev.theurgy.logistics.MercuryFluxWirePulseSync;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltClientCache;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltSync;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import com.klikli_dev.theurgy.logistics.WireRenderer;
import com.klikli_dev.theurgy.logistics.WireSync;
import com.klikli_dev.theurgy.logistics.Wires;
import com.klikli_dev.theurgy.network.Networking;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManagerClient;
import com.klikli_dev.theurgy.registry.*;
import com.klikli_dev.theurgy.tooltips.TooltipHandler;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLDedicatedServerSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.fluid.FluidTintSources;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.slf4j.Logger;

import java.util.List;

@Mod(Theurgy.MODID)
public class Theurgy {
    public static final String MODID = "theurgy";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Theurgy(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.get().spec);
        modContainer.registerConfig(ModConfig.Type.COMMON, CommonConfig.get().spec);
        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.get().spec);

        ItemRegistry.ITEMS.register(modEventBus);
        CreativeModeTabRegistry.CREATIVE_MODE_TABS.register(modEventBus);
        SulfurRegistry.SULFURS.register(modEventBus);
        NiterRegistry.NITERS.register(modEventBus);
        SaltRegistry.SALTS.register(modEventBus);
        BlockRegistry.BLOCKS.register(modEventBus);
        BlockEntityRegistry.BLOCKS.register(modEventBus);
        LegacyLogisticsRegistry.register(modEventBus);
        FluidTypeRegistry.FLUID_TYPES.register(modEventBus);
        FluidRegistry.FLUIDS.register(modEventBus);
        ParticleRegistry.PARTICLES.register(modEventBus);
        SoundRegistry.SOUNDS.register(modEventBus);
        RecipeSerializerRegistry.RECIPE_SERIALIZERS.register(modEventBus);
        RecipeTypeRegistry.RECIPE_TYPES.register(modEventBus);
        ConditionRegistry.CONDITION_SERIALIZERS.register(modEventBus);
        RecipeResultRegistry.RECIPE_RESULT_TYPES.register(modEventBus);
        RecipeDisplayRegistry.RECIPE_DISPLAYS.register(modEventBus);
        DataComponentRegistry.DATA_COMPONENTS.register(modEventBus);
        GameTestRegistry.TEST_FUNCTIONS.register(modEventBus);

        modEventBus.addListener(this::onCommonSetup);
        modEventBus.addListener(this::onServerSetup);
        modEventBus.addListener(Networking::register);

        modEventBus.addListener(TheurgyDataGenerators::onGatherData);

        modEventBus.addListener(TheurgyRegistries::onRegisterRegistries);
        modEventBus.addListener(SulfurRegistry::onBuildCreativeModTabs);
        modEventBus.addListener(NiterRegistry::onBuildCreativeModTabs);
        modEventBus.addListener(SaltRegistry::onBuildCreativeModTabs);
        modEventBus.addListener(CapabilityRegistry::onRegisterCapabilities);
        modEventBus.addListener(GameTestRegistry::onRegisterGameTests);

        NeoForge.EVENT_BUS.addListener(TooltipHandler::onItemTooltipEvent);
        NeoForge.EVENT_BUS.addListener(Logistics::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(Wires::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(LogisticsConnectionNodeBlock::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(LogisticsConnectionNodeBlock::onServerTick);
        NeoForge.EVENT_BUS.addListener(LogisticsConnectionNodeBlock::onServerStopped);
        NeoForge.EVENT_BUS.addListener(WireSync.get()::onChunkWatch);
        NeoForge.EVENT_BUS.addListener(WireSync.get()::onChunkUnWatch);
        NeoForge.EVENT_BUS.addListener(WireSync.get()::onServerTick);
        NeoForge.EVENT_BUS.addListener(WireSync.get()::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(MercuryFluxWirePulseSync.get()::onServerTick);
        NeoForge.EVENT_BUS.addListener(MercuryFluxWirePulseSync.get()::onServerStopped);
        NeoForge.EVENT_BUS.addListener(LogisticsTransferSync.get()::onChunkWatch);
        NeoForge.EVENT_BUS.addListener(LogisticsTransferSync.get()::onServerTick);
        NeoForge.EVENT_BUS.addListener(LogisticsTransferSync.get()::onServerStopped);
        NeoForge.EVENT_BUS.addListener(BeltSync.get()::onChunkWatch);
        NeoForge.EVENT_BUS.addListener(BeltSync.get()::onChunkUnWatch);
        NeoForge.EVENT_BUS.addListener(BeltSync.get()::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(MotionGroups::onServerTick);
        NeoForge.EVENT_BUS.addListener(BeltRules::onServerTick);
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, true, BlockEvent.NeighborNotifyEvent.class, BeltRules::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(TheurgyRecipeManager.get()::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(PyromanticBrazierBlock::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(RegulatorBlock::onRightClickBlock);

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            PolyMeshGeoLoader.register();
            modEventBus.addListener(ParticleRegistry::registerFactories);
            modEventBus.addListener(Client::onClientSetup);
            modEventBus.addListener(Client::onRegisterEntityRendererLayerDefinitions);
            modEventBus.addListener(Client::onRegisterEntityRenderers);
            modEventBus.addListener(TheurgySpecialModelRenderers::onRegisterSpecialModelRenderers);
            modEventBus.addListener(Client::onRegisterBlockStateModels);
            modEventBus.addListener(Client::onRegisterFluidModels);
            modEventBus.addListener(Client::onRegisterItemColors);
            modEventBus.addListener(Client::onRegisterBlockColors);
            modEventBus.addListener(Client::onRegisterGuiOverlays);
            modEventBus.addListener(Client::onRegisterRenderPipelines);
            modEventBus.addListener(Client::onRegisterClientTooltipComponentFactories);
            modEventBus.addListener(BlockOverlays::onTextureAtlasStitched);
            modEventBus.addListener(ParticleSprites::onTextureAtlasStitched);
            modEventBus.addListener(KeyMappingsRegistry::onRegisterKeyMappings);
            modEventBus.addListener(Client::onRegisterItemProperties);
            NeoForge.EVENT_BUS.addListener(Client::onRenderLevelStage);
            NeoForge.EVENT_BUS.addListener(Client::onClientTick);
            NeoForge.EVENT_BUS.addListener(Client::onRightClick);
            NeoForge.EVENT_BUS.addListener(Client::onLeftClick);
            NeoForge.EVENT_BUS.addListener(BlockHighlightRenderer::onRenderBlockHighlight);
            NeoForge.EVENT_BUS.addListener(TheurgyRecipeManagerClient::onRecipesReceived);
            NeoForge.EVENT_BUS.addListener(TheurgyRecipeManagerClient::onClientLogout);
            //belts only exist while the client is in a level, so the cache is dropped on logout
            NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
                BeltClientCache.clear();
                ExcitationCoilRenderer.clearFadeCache();
                FluxCoilRenderer.clearStateCache();
                ReformationStillRenderer.clearVisualCache();
                MercuryFluxTransmitterRenderer.clearFadeCache();
                MercuryFluxClientAim.clear();
                MercuryFluxReceiverClientAim.clear();
                LogisticsTransferManager.get().clear();
                LogisticsConnectorRenderer.clearStateCache();
                HandCrankRenderer.clearStateCache();
            });

            Client.registerConfigScreen(modContainer);
        }
    }

    public static Identifier loc(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    public void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(InWorldHUDRegistry::registerDefaults);
        TheurgyModonomiconPageTypeRegistry.bootstrap();

        LOGGER.info("Common setup complete.");
    }

    public void onServerSetup(FMLDedicatedServerSetupEvent event) {
        LOGGER.info("Dedicated server setup complete.");
    }

    @SuppressWarnings({"deprecation", "removal"})
    public static class Client {
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(FilterStyles::register);

            registerTooltipDataProviders(event);
            PageRenderers.onClientSetup(event);

            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
                ClientTicks.endClientTick(Minecraft.getInstance());
            });
            NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> {
                ClientTicks.renderTickStart(e.getPartialTick().getGameTimeDeltaPartialTick(true));

            });
            NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> {
                ClientTicks.renderTickEnd();
            });

            LOGGER.info("Client setup complete.");
        }

        public static void registerConfigScreen(ModContainer modContainer) {
            modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        }

        public static void onRegisterBlockStateModels(RegisterBlockStateModels event) {
            event.registerModel(Theurgy.loc("battery_connections"), MercuryFluxBatteryConnectionsModel.Unbaked.MAP_CODEC);
        }

        public static void onClientTick(ClientTickEvent.Post event) {
            if (Minecraft.getInstance().level == null || Minecraft.getInstance().player == null)
                return;

            Player player = Minecraft.getInstance().player;

            InWorldHUD.get().tick(Minecraft.getInstance());
            ApparatusHud.get().tick(Minecraft.getInstance());
            Outliner.get().tick();
            BlockRegistry.CALORIC_FLUX_EMITTER.get().selectionBehaviour().tick(player);
            BlockRegistry.SULFURIC_FLUX_EMITTER.get().selectionBehaviour().tick(player);
            BlockRegistry.MERCURY_FLUX_EMITTER.get().selectionBehaviour().tick(player);


            WireItem.onClientTick(player);
            MercurialWandItem.onClientTick(player);

            HeldStackFitOutline.onClientTick(player);
        }

        public static void onRenderLevelStage(RenderLevelStageEvent.AfterTranslucentParticles event) {
            PoseStack ms = event.getPoseStack();
            ms.pushPose();

            var buffer = Minecraft.getInstance().renderBuffers().bufferSource();
            float partialTicks = ClientTicks.getPartialTicksHandlePause();
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera()
                    .position();

            Outliner.get().render(ms, buffer, camera, partialTicks);

            buffer.endBatch();
            ms.popPose();

            WireRenderer.get().onRenderLevelStage(event);
        }

        public static void registerTooltipDataProviders(FMLClientSetupEvent event) {
            TooltipHandler.registerNamespaceToListenTo(MODID);

            SulfurRegistry.SULFURS.getEntries().stream().map(DeferredHolder::get).map(AlchemicalDerivativeItem.class::cast).forEach(derivative -> {
                if (derivative.provideAutomaticTooltipData) {
                    TooltipHandler.registerTooltipDataProvider(derivative, derivative::getTooltipData);
                }
            });

            NiterRegistry.NITERS.getEntries().stream().map(DeferredHolder::get).map(AlchemicalDerivativeItem.class::cast).forEach(derivative -> {
                if (derivative.provideAutomaticTooltipData) {
                    TooltipHandler.registerTooltipDataProvider(derivative, derivative::getTooltipData);
                }
            });

            SaltRegistry.SALTS.getEntries().stream().map(DeferredHolder::get).map(AlchemicalSaltItem.class::cast).forEach(salt -> {
                TooltipHandler.registerTooltipDataProvider(salt, AlchemicalSaltItem::getTooltipData);
            });
        }

        public static void onRegisterEntityRendererLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(TheurgyModelLayers.DIGESTION_VAT_BASE, DigestionVatRenderer::createBaseLayer);
            event.registerLayerDefinition(TheurgyModelLayers.DIGESTION_VAT_SIDES, DigestionVatRenderer::createSidesLayer);
        }

        public static void onRegisterEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerBlockEntityRenderer(BlockEntityRegistry.LIQUEFACTION_CAULDRON.get(), LiquefactionCauldronRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.DISTILLER.get(), DistillerRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.CALCINATION_OVEN.get(), CalcinationOvenRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.HEATER.get(), ctx -> new ApparatusGeoBlockRenderer<HeaterBlockEntity>(
                    ctx, ApparatusGeoModel.litVariant("heater", "heater_lit"),
                    be -> be.getBlockState().getValue(BlockStateProperties.LIT), true, false, false));
            event.registerBlockEntityRenderer(BlockEntityRegistry.MERCURIAL_HEATER.get(), ctx -> new ApparatusGeoBlockRenderer<MercurialHeaterBlockEntity>(
                    ctx, ApparatusGeoModel.litVariant("mercurial_heater", "mercurial_heater_lit"),
                    be -> be.getBlockState().getValue(BlockStateProperties.LIT), true, false, false));
            event.registerBlockEntityRenderer(BlockEntityRegistry.CALCINATION_KILN.get(), ctx -> new ApparatusGeoBlockRenderer<CalcinationKilnBlockEntity>(
                    ctx, ApparatusGeoModel.litVariant("calcination_kiln", "calcination_kiln_active"),
                    be -> be.getBlockState().getValue(CalcinationKilnBlock.ACTIVE), true, false, false));
            event.registerBlockEntityRenderer(BlockEntityRegistry.CRYSTALLIZER.get(), CrystallizerRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.COLLECTOR.get(), ctx -> ApparatusGeoBlockRenderer.simple(ctx, "collector"));
            event.registerBlockEntityRenderer(BlockEntityRegistry.BOILER.get(), ctx -> {
                var renderer = new ApparatusGeoBlockRenderer<BoilerBlockEntity>(
                        ctx, ApparatusGeoModel.single("boiler"),
                        be -> false, false, false, false);
                renderer.withRenderLayer(new BoilerGaugeLayer<>(renderer));
                return renderer;
            });
            event.registerBlockEntityRenderer(BlockEntityRegistry.TANK.get(), TankRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.SAL_AMMONIAC_ACCUMULATOR.get(), SalAmmoniacAccumulatorRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.INCUBATOR_MERCURY_VESSEL.get(), IncubatorMercuryVesselRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.INCUBATOR_SULFUR_VESSEL.get(), IncubatorSulfurVesselRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.INCUBATOR_SALT_VESSEL.get(), IncubatorSaltVesselRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.LOGISTICS_NEXUS.get(), LogisticsNexusRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.LOGISTICS_ITEM_CONNECTOR.get(),
                    context -> new LogisticsConnectorRenderer<>(LogisticsConnectorKind.ITEM));
            event.registerBlockEntityRenderer(BlockEntityRegistry.LOGISTICS_FLUID_CONNECTOR.get(),
                    context -> new LogisticsConnectorRenderer<>(LogisticsConnectorKind.FLUID));
            event.registerBlockEntityRenderer(BlockEntityRegistry.LOGISTICS_CONNECTION_NODE.get(), LogisticsConnectionNodeRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get(), LogisticsMercuryFluxConnectorRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.DIGESTION_VAT.get(), DigestionVatRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.MERCURY_CAPACITOR.get(), MercuryCapacitorRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.MERCURY_FLUX_BATTERY.get(), MercuryFluxBatteryRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.MERCURY_FLUX_TRANSMITTER.get(), MercuryFluxTransmitterRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.MERCURY_FLUX_RELAY.get(), MercuryFluxRelayRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.MERCURY_FLUX_RECEIVER.get(), MercuryFluxReceiverRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.STEAM_ENGINE.get(), ctx -> ApparatusGeoBlockRenderer.simple(ctx, "steam_engine"));
            event.registerBlockEntityRenderer(BlockEntityRegistry.MERCURIAL_ENGINE.get(), ctx -> new ApparatusGeoBlockRenderer<>(
                    ctx, ApparatusGeoModel.single("mercurial_engine"), be -> false, false, true, false));
            event.registerBlockEntityRenderer(BlockEntityRegistry.MERCURIAL_ENGINE_PEDESTAL.get(), MercurialEnginePedestalRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.BELLOWS.get(), ctx -> ApparatusGeoBlockRenderer.simple(ctx, "bellows"));
            event.registerBlockEntityRenderer(BlockEntityRegistry.GRINDER.get(), ctx -> ApparatusGeoBlockRenderer.simple(ctx, "grinder"));
            event.registerBlockEntityRenderer(BlockEntityRegistry.HAND_CRANK.get(), HandCrankRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.CRUCIBLE.get(), ctx -> new ApparatusGeoBlockRenderer<CrucibleBlockEntity>(
                    ctx, ApparatusGeoModel.activeTexture("crucible", "crucible_active"),
                    be -> be.getBlockState().getValue(CrucibleBlock.ACTIVE), true, false, false));
            event.registerBlockEntityRenderer(BlockEntityRegistry.PUMP.get(), ctx -> ApparatusGeoBlockRenderer.simple(ctx, "pump"));
            event.registerBlockEntityRenderer(BlockEntityRegistry.DISTILLATION_CHAMBER.get(), ctx -> new ApparatusGeoBlockRenderer<DistillationChamberBlockEntity>(
                    ctx, ApparatusGeoModel.litVariant("distillation_chamber", "distillation_chamber_active"),
                    be -> be.getBlockState().getValue(DistillationChamberBlock.ACTIVE), true, false, false));
            event.registerBlockEntityRenderer(BlockEntityRegistry.MACERATION_VESSEL.get(), ctx -> new ApparatusGeoBlockRenderer<MacerationVesselBlockEntity>(
                    ctx, ApparatusGeoModel.litVariant("maceration_vessel", "maceration_vessel_active"),
                    be -> be.getBlockState().getValue(MacerationVesselBlock.ACTIVE), true, false, false));
            event.registerBlockEntityRenderer(BlockEntityRegistry.PELICAN_VESSEL.get(), PelicanVesselRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.PELICAN_SIPHON.get(), PelicanSiphonRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.SAL_AMMONIAC_CONDENSER.get(), SalAmmoniacCondenserRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.INCUBATION_PEDESTAL.get(), IncubationPedestalRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.INCUBATION_CHAMBER.get(), IncubationChamberRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.DIVINATION_CRADLE.get(), DivinationCradleRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.DIGESTION_VESSEL.get(), DigestionVesselRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.FERMENTER.get(), FermenterRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.ALUDEL.get(), AludelRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.EXCITATION_COIL.get(), ExcitationCoilRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.REFORMATION_STILL.get(), ReformationStillRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.SALT_VESSEL.get(), SaltVesselRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.MERCURY_VESSEL.get(), MercuryVesselRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.SULFUR_VESSEL.get(), SulfurVesselRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.SULFUR_REGULATOR.get(), SulfurRegulatorRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.SALT_SELECTOR.get(), SaltSelectorRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.MERCURY_SELECTOR.get(), MercurySelectorRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.COAGULATION_MOLD.get(), ctx -> new ApparatusGeoBlockRenderer<CoagulationMoldBlockEntity>(
                    ctx, ApparatusGeoModel.single("coagulation_mold"),
                    be -> be.getBlockState().getValue(CoagulationMoldBlock.ACTIVE), false, false, false));
            event.registerBlockEntityRenderer(BlockEntityRegistry.FLUX_COIL.get(), FluxCoilRenderer::new);
            event.registerBlockEntityRenderer(BlockEntityRegistry.CENTRIFUGE_MOTOR.get(), ctx -> ApparatusGeoBlockRenderer.simple(ctx, "centrifuge_motor"));
            event.registerBlockEntityRenderer(BlockEntityRegistry.CENTRIFUGE_CHAMBER.get(), ctx -> ApparatusGeoBlockRenderer.simple(ctx, "centrifuge_chamber"));
            event.registerBlockEntityRenderer(BlockEntityRegistry.CENTRIFUGE_CAP.get(), ctx -> ApparatusGeoBlockRenderer.simple(ctx, "centrifuge_cap"));
            event.registerBlockEntityRenderer(BlockEntityRegistry.PULLEY.get(), ctx -> new PulleyRenderer<>(ctx, "pulley", true));
        event.registerBlockEntityRenderer(BlockEntityRegistry.AXLE.get(), AxleRenderer::new);
        event.registerBlockEntityRenderer(BlockEntityRegistry.GEARBOX.get(), ctx -> ApparatusGeoBlockRenderer.simple(ctx, "gearbox_axles"));
                event.registerBlockEntityRenderer(BlockEntityRegistry.BRASS_PIPE.get(), BrassPipeRenderer::new);
        }

        public static void onRegisterItemProperties(RegisterRangeSelectItemModelPropertyEvent event) {
            event.register(Theurgy.loc("divination_distance"), DivinationDistanceProperty.MAP_CODEC);
        }

        public static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
            var salAmmoniac = FluidTypeRegistry.SAL_AMMONIAC.get();
            event.register(new FluidModel.Unbaked(
                    new Material(salAmmoniac.still),
                    new Material(salAmmoniac.flowing),
                    new Material(salAmmoniac.overlay),
                    FluidTintSources.constant(salAmmoniac.tint)
            ), FluidRegistry.SAL_AMMONIAC.get(), FluidRegistry.SAL_AMMONIAC_FLOWING.get());

            var steam = FluidTypeRegistry.STEAM.get();
            //translucent: the steam textures carry alpha, the material is forced translucent so it is drawn in the translucent pass
            event.register(new FluidModel.Unbaked(
                    new Material(steam.still, true),
                    new Material(steam.flowing, true),
                    new Material(steam.still, true),
                    FluidTintSources.constant(steam.tint)
            ), FluidRegistry.STEAM.get(), FluidRegistry.STEAM_FLOWING.get());
        }

        public static void onRegisterItemColors(RegisterColorHandlersEvent.ItemTintSources event) {
            //event.register(new DynamicFluidContainerModel.Colors(), ItemRegistry.SAL_AMMONIAC_BUCKET.get());
            event.register(Theurgy.loc("mercury_catalyst_tint"), MercuryCatalystBlock.ItemTintSource.MAP_CODEC);
            event.register(Theurgy.loc("mercury_capacitor_tint"), MercuryCapacitorBlock.ItemTintSource.MAP_CODEC);
            event.register(Theurgy.loc("logistics_connector_tint"), LogisticsConnectorTintSources.ItemTint.MAP_CODEC);
        }

        public static void onRegisterBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
            event.register(List.of(new MercuryCatalystBlock.BlockTintSource()), BlockRegistry.MERCURY_CATALYST.get());
            event.register(List.of(new MercuryCapacitorBlock.BlockTintSource()), BlockRegistry.MERCURY_CAPACITOR.get());
            event.register(List.of(new LogisticsConnectorTintSources.BlockTint()), BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get());
            event.register(List.of(new LogisticsConnectorTintSources.BlockTint()), BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get());
            event.register(List.of(new LogisticsConnectorTintSources.BlockTint()), BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get());
            event.register(List.of(new LogisticsConnectorTintSources.BlockTint()), LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_INSERTER.get());
            event.register(List.of(new LogisticsConnectorTintSources.BlockTint()), LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_EXTRACTOR.get());
            event.register(List.of(new LogisticsConnectorTintSources.BlockTint()), LegacyLogisticsRegistry.LEGACY_LOGISTICS_FLUID_INSERTER.get());
            event.register(List.of(new LogisticsConnectorTintSources.BlockTint()), LegacyLogisticsRegistry.LEGACY_LOGISTICS_FLUID_EXTRACTOR.get());
        }

        public static void onRegisterGuiOverlays(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.HOTBAR, Theurgy.loc("in_world_hud"), InWorldHUD.get());
            event.registerAbove(VanillaGuiLayers.HOTBAR, Theurgy.loc("item_hud"), ItemHUD.get());
            event.registerAboveAll(Theurgy.loc("apparatus_hud"), ApparatusHud.get());
        }

        public static void onRegisterRenderPipelines(RegisterRenderPipelinesEvent event) {
            event.registerPipeline(RenderTypes.DISTANCE_LINES_PIPELINE);
            event.registerPipeline(RenderTypes.APPARATUS_GLASS_PIPELINE);
            event.registerPipeline(RenderTypes.FLUX_LIGHT_PIPELINE);
            event.registerPipeline(RenderTypes.LOGISTICS_GLOW_PIPELINE);
        }

        public static void onRegisterClientTooltipComponentFactories(RegisterClientTooltipComponentFactoriesEvent event) {
            event.register(ItemStacksTooltip.class, ClientItemStacksTooltip::new);
        }

        public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
            var player = event.getEntity();

            // If player is holding shift, don't interfere with normal block placement
            if (player != null && player.isShiftKeyDown()) {
                return;
            }

            if (BlockRegistry.CALORIC_FLUX_EMITTER.get().selectionBehaviour().onRightClickBlock(event.getLevel(), event.getEntity(), event.getHand(), event.getPos(), event.getFace())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                return;
            }

            if (BlockRegistry.SULFURIC_FLUX_EMITTER.get().selectionBehaviour().onRightClickBlock(event.getLevel(), event.getEntity(), event.getHand(), event.getPos(), event.getFace())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                return;
            }

            if (BlockRegistry.MERCURY_FLUX_EMITTER.get().selectionBehaviour().onRightClickBlock(event.getLevel(), event.getEntity(), event.getHand(), event.getPos(), event.getFace())) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        }


        public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
            if (BlockRegistry.CALORIC_FLUX_EMITTER.get().selectionBehaviour().onLeftClickBlock(event.getLevel(), event.getEntity(), event.getHand(), event.getPos(), event.getFace())) {
                event.setCanceled(true);
                return;
            }

            if (BlockRegistry.SULFURIC_FLUX_EMITTER.get().selectionBehaviour().onLeftClickBlock(event.getLevel(), event.getEntity(), event.getHand(), event.getPos(), event.getFace())) {
                event.setCanceled(true);
                return;
            }

            if (BlockRegistry.MERCURY_FLUX_EMITTER.get().selectionBehaviour().onLeftClickBlock(event.getLevel(), event.getEntity(), event.getHand(), event.getPos(), event.getFace())) {
                event.setCanceled(true);
            }
        }
    }
}

