// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.model;

import com.geckolib.renderer.internal.GeckolibItemSpecialRenderer;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.digestionvat.DigestionVatItemRenderer;
import com.klikli_dev.theurgy.content.apparatus.fermentationvat.FermentationVatBlock;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorBlock;
import com.klikli_dev.theurgy.content.apparatus.liquefactioncauldron.LiquefactionCauldronBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.logistics.legacy.LegacyLogisticsRegistry;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlock;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.logistics.LogisticsConnectorTintSources;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.MercuryCapacitorBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.render.MercuryFluxBatteryConnectionsModel;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.render.MercuryFluxBatteryItemRenderer;
import com.klikli_dev.theurgy.content.apparatus.mercurycatalyst.MercuryCatalystBlock;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.mojang.math.Quadrant;
import com.mojang.math.Transformation;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.block.dispatch.VariantMutator;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.properties.select.DisplayContext;
import net.neoforged.neoforge.client.model.generators.blockstate.CustomBlockStateModelBuilder;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;

public class TheurgyBlockModelSubProvider {

    private static JsonObject displayTransform(float rotX, float rotY, float rotZ, float transX, float transY, float transZ, float scale) {
        JsonObject obj = new JsonObject();
        obj.add("rotation", jsonArray(rotX, rotY, rotZ));
        obj.add("translation", jsonArray(transX, transY, transZ));
        obj.add("scale", jsonArray(scale, scale, scale));
        return obj;
    }

    private static JsonArray jsonArray(float x, float y, float z) {
        JsonArray arr = new JsonArray();
        arr.add(x);
        arr.add(y);
        arr.add(z);
        return arr;
    }

    public void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.registerApparatusParts(blockModels, itemModels);
        this.registerCalcinationOven(blockModels, itemModels);
        this.registerPyromanticBrazier(blockModels, itemModels);
        this.registerLiquefactionCauldron(blockModels, itemModels);
        this.registerDistiller(blockModels, itemModels);
        this.registerIncubator(blockModels, itemModels);
        this.registerIncubatorVessels(blockModels, itemModels);
        this.registerLogisticsNexus(blockModels, itemModels);
        this.registerMercuryCatalyst(blockModels, itemModels);
        this.registerMercuryCapacitor(blockModels, itemModels);
        this.registerMercuryFluxBattery(blockModels, itemModels);
        this.registerCaloricFluxEmitter(blockModels, itemModels);
        this.registerSulfuricFluxEmitter(blockModels, itemModels);
        this.registerMercuryFluxTransmitter(blockModels, itemModels);
        this.registerLegacyMercuryFluxEmitter(blockModels, itemModels);
        this.registerMercuryFluxRelay(blockModels, itemModels);
        this.registerMercuryFluxReceiver(blockModels, itemModels);
        this.registerSimpleTemplateBlock(blockModels, itemModels, BlockRegistry.REFORMATION_SOURCE_PEDESTAL.get(), "block/reformation_source_pedestal_template", Map.of(
                "texture", Theurgy.loc("block/reformation_source_pedestal"),
                "particle", Identifier.withDefaultNamespace("block/copper_block")
        ));
        this.registerSimpleTemplateBlock(blockModels, itemModels, BlockRegistry.REFORMATION_TARGET_PEDESTAL.get(), "block/reformation_target_pedestal_template", Map.of(
                "texture", Theurgy.loc("block/reformation_target_pedestal"),
                "particle", Identifier.withDefaultNamespace("block/copper_block")
        ));
        this.registerSimpleTemplateBlock(blockModels, itemModels, BlockRegistry.REFORMATION_RESULT_PEDESTAL.get(), "block/reformation_result_pedestal_template", Map.of(
                "texture", Theurgy.loc("block/reformation_result_pedestal"),
                "particle", Identifier.withDefaultNamespace("block/copper_block")
        ));
        this.registerFermentationVat(blockModels, itemModels);
        this.registerDigestionVat(blockModels, itemModels);
        this.registerLogisticsConnectors(blockModels, itemModels);
        this.registerLogisticsProbe(blockModels, itemModels, BlockRegistry.LOGISTICS_CAPABILITY_PROBE.get(), Theurgy.loc("block/logistics_capability_probe"));
        this.registerLogisticsCapabilityProxy(blockModels, itemModels, BlockRegistry.LOGISTICS_CAPABILITY_PROXY.get(), Theurgy.loc("block/logistics_proxy"));
        this.registerLogisticsNode(blockModels, itemModels);
        this.registerCubeAll(blockModels, itemModels, BlockRegistry.SAL_AMMONIAC_ORE.get());
        this.registerCubeAll(blockModels, itemModels, BlockRegistry.DEEPSLATE_SAL_AMMONIAC_ORE.get());
        this.registerCubeAll(blockModels, itemModels, BlockRegistry.ZINC_ORE.get());
        this.registerCubeAll(blockModels, itemModels, BlockRegistry.DEEPSLATE_ZINC_ORE.get());
        this.registerCubeAll(blockModels, itemModels, BlockRegistry.ZINC_BLOCK.get());
        this.registerCubeAll(blockModels, itemModels, BlockRegistry.RAW_ZINC_BLOCK.get());
        this.registerCubeAll(blockModels, itemModels, BlockRegistry.BRASS_BLOCK.get());
        BrassPipeModels.register(blockModels, itemModels, BlockRegistry.BRASS_PIPE.get());
        this.registerSalAmmoniacFluid(blockModels);
    }

    /**
     * Blockstates and item models of the calcination apparatus parts. The block models are hand-made in main resources.
     * Models face north, the blockstates rotate them by facing.
     */
    private void registerApparatusParts(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        Identifier slateParticle = Identifier.withDefaultNamespace("block/deepslate_tiles");
        Identifier brassParticle = Theurgy.loc("block/brass_block");
        Identifier glassParticle = Identifier.withDefaultNamespace("block/glass");
        Identifier stoneParticle = Identifier.withDefaultNamespace("block/stone_bricks");
        Identifier woodParticle = Identifier.withDefaultNamespace("block/dark_oak_planks");

        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.HEATER.get(), slateParticle, this.heaterDisplay());
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.MERCURIAL_HEATER.get(), brassParticle, this.heaterDisplay());
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.CALCINATION_KILN.get(), slateParticle, this.northFacingGeoApparatusDisplay(0F, 0.90F, 0.72F));
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.CRUCIBLE.get(), stoneParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.CRYSTALLIZER.get(), brassParticle, this.heaterDisplay());
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.COLLECTOR.get(), slateParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.TANK.get(), glassParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.STEAM_ENGINE.get(), brassParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.MERCURIAL_ENGINE.get(), brassParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get(), brassParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.BOILER.get(), slateParticle, this.northFacingGeoApparatusDisplay(0F, 0.71F, 0.72F));
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.BELLOWS.get(), woodParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.GRINDER.get(), stoneParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.HAND_CRANK.get(), woodParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.PUMP.get(), brassParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.PULLEY.get(), brassParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.AXLE.get(), woodParticle, this.axleDisplay());
        this.registerSingleStateBlock(blockModels, BlockRegistry.GEARBOX.get(), Theurgy.loc("block/gearbox"));
        this.registerParentedItemModel(itemModels, BlockRegistry.GEARBOX.get(), Theurgy.loc("block/gearbox_item"));
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.DISTILLATION_CHAMBER.get(), slateParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.MACERATION_VESSEL.get(), slateParticle, this.northFacingGeoApparatusDisplay(0F, 0.72F, 0.72F));
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.PELICAN_VESSEL.get(), brassParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.PELICAN_SIPHON.get(), slateParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get(), slateParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.SAL_AMMONIAC_CONDENSER.get(), brassParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.INCUBATION_PEDESTAL.get(), brassParticle, this.incubationPedestalDisplay());
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.INCUBATION_CHAMBER.get(), brassParticle, this.incubationChamberDisplay());
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.DIVINATION_CRADLE.get(), brassParticle, this.heaterDisplay());
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.DIGESTION_VESSEL.get(), brassParticle, this.northFacingGeoApparatusDisplay(0F, 0.95F, 0.72F));
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.FERMENTER.get(), brassParticle, this.northFacingGeoApparatusDisplay(0F, 1.39F, 0.72F));
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.ALUDEL.get(), brassParticle, this.northFacingGeoApparatusDisplay(0F, 1.56F, 0.72F));
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.EXCITATION_COIL.get(), brassParticle, this.northFacingGeoApparatusDisplay(0F, 1.99F, 0.72F));
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.REFORMATION_STILL.get(), brassParticle, this.reformationStillDisplay());
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.SALT_VESSEL.get(), brassParticle, this.northFacingGeoApparatusDisplay(0F, 0.48F, 0.705F));
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.MERCURY_VESSEL.get(), brassParticle, this.northFacingGeoApparatusDisplay(0F, 0.79F, 0.705F));
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.SULFUR_VESSEL.get(), brassParticle, this.northFacingGeoApparatusDisplay(0F, 0.72F, 0.705F));
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.SULFUR_REGULATOR.get(), brassParticle, this.sulfurRegulatorDisplay(), true);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.SALT_SELECTOR.get(), brassParticle, this.selectorDisplay(), true);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.MERCURY_SELECTOR.get(), brassParticle, this.selectorDisplay(), true);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.COAGULATION_MOLD.get(), slateParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.FLUX_COIL.get(), brassParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.CENTRIFUGE_MOTOR.get(), brassParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.CENTRIFUGE_CHAMBER.get(), brassParticle);
        this.registerGeoApparatus(blockModels, itemModels, BlockRegistry.CENTRIFUGE_CAP.get(), brassParticle);
    }

    private void registerGeoApparatus(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block, Identifier particleTexture) {
        this.registerGeoApparatus(blockModels, itemModels, block, particleTexture, null);
    }

    private void registerGeoApparatus(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block, Identifier particleTexture, JsonObject display) {
        this.registerGeoApparatus(blockModels, itemModels, block, particleTexture, display, false);
    }

    private void registerGeoApparatus(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block, Identifier particleTexture, JsonObject display, boolean frontGuiLight) {
        this.emitParticleModel(blockModels.modelOutput, this.blockModel(block), particleTexture);
        this.registerSingleStateBlock(blockModels, block, this.blockModel(block));
        this.registerGeckolibItem(itemModels, block, particleTexture, display, frontGuiLight);
    }

    private void registerCalcinationOven(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.emitParticleModel(blockModels.modelOutput, this.blockModel(BlockRegistry.CALCINATION_OVEN.get()), Identifier.withDefaultNamespace("block/copper_block"));
        this.registerSingleStateBlock(blockModels, BlockRegistry.CALCINATION_OVEN.get(), this.blockModel(BlockRegistry.CALCINATION_OVEN.get()));
        this.registerGeckolibItem(itemModels, BlockRegistry.CALCINATION_OVEN.get(), Identifier.withDefaultNamespace("block/copper_block"));
    }

    private void registerPyromanticBrazier(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.emitParentModel(blockModels.modelOutput, this.blockModel(BlockRegistry.PYROMANTIC_BRAZIER.get()), Theurgy.loc("block/pyromantic_brazier_template"), Map.of(
                "texture", Theurgy.loc("block/pyromantic_brazier"),
                "particle", Identifier.withDefaultNamespace("block/copper_block")
        ));
        this.emitParentModel(blockModels.modelOutput, Theurgy.loc("block/pyromantic_brazier_lit"), Theurgy.loc("block/pyromantic_brazier_lit_template"), Map.of(
                "texture", Theurgy.loc("block/pyromantic_brazier_lit"),
                "particle", Identifier.withDefaultNamespace("block/copper_block"),
                "fire", Identifier.withDefaultNamespace("block/campfire_fire")
        ));

        MultiPartGenerator generator = MultiPartGenerator.multiPart(BlockRegistry.PYROMANTIC_BRAZIER.get());
        generator = generator.with(
                BlockModelGenerators.condition().term(BlockStateProperties.LIT, false),
                BlockModelGenerators.variant(new Variant(this.blockModel(BlockRegistry.PYROMANTIC_BRAZIER.get())))
        );
        generator = generator.with(
                BlockModelGenerators.condition().term(BlockStateProperties.LIT, true),
                BlockModelGenerators.variant(new Variant(Theurgy.loc("block/pyromantic_brazier_lit")))
        );
        blockModels.blockStateOutput.accept(generator);

        this.registerScaledParentedItemModel(itemModels, BlockRegistry.PYROMANTIC_BRAZIER.get(), this.blockModel(BlockRegistry.PYROMANTIC_BRAZIER.get()),
                new Transformation(
                        new Vector3f(1 / 16f * 1.6f, 1 / 16f * 1.6f, 1 / 16f * 1.6f), // compensate for scale shifting model towards origin
                        null,
                        new Vector3f(0.8f, 0.8f, 0.8f), // scale down to 80%
                        null
                ));
    }

    private void registerLiquefactionCauldron(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.emitParentModel(blockModels.modelOutput, Theurgy.loc("block/liquefaction_cauldron_lower"), Theurgy.loc("block/liquefaction_cauldron_template"), Map.of(
                "texture", Theurgy.loc("block/liquefaction_cauldron"),
                "particle", Identifier.withDefaultNamespace("block/copper_block")
        ));
        this.emitParticleModel(blockModels.modelOutput, Theurgy.loc("block/liquefaction_cauldron_upper"), Identifier.withDefaultNamespace("block/copper_block"));

        MultiPartGenerator generator = MultiPartGenerator.multiPart(BlockRegistry.LIQUEFACTION_CAULDRON.get());
        generator = generator.with(
                BlockModelGenerators.condition().term(LiquefactionCauldronBlock.HALF, DoubleBlockHalf.LOWER),
                BlockModelGenerators.variant(new Variant(Theurgy.loc("block/liquefaction_cauldron_lower")))
        );
        generator = generator.with(
                BlockModelGenerators.condition().term(LiquefactionCauldronBlock.HALF, DoubleBlockHalf.UPPER),
                BlockModelGenerators.variant(new Variant(Theurgy.loc("block/liquefaction_cauldron_upper")))
        );
        blockModels.blockStateOutput.accept(generator);

        this.registerLiquefactionCauldronItemModel(itemModels, BlockRegistry.LIQUEFACTION_CAULDRON.get());
    }

    private void registerLiquefactionCauldronItemModel(ItemModelGenerators itemModels, Block block) {
        this.registerScaledParentedItemModel(itemModels, block, Theurgy.loc("block/liquefaction_cauldron_lower"),
                new Transformation(
                        new Vector3f(1 / 16f * 6, 1 / 16f, 0), // nudge left and up to center the model
                        null,
                        new Vector3f(0.625f, 0.625f, 0.625f), // scale down to 62.5%
                        null
                ));
    }

    private void registerDistiller(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.emitParticleModel(blockModels.modelOutput, this.blockModel(BlockRegistry.DISTILLER.get()), Identifier.withDefaultNamespace("block/copper_block"));
        this.registerSingleStateBlock(blockModels, BlockRegistry.DISTILLER.get(), this.blockModel(BlockRegistry.DISTILLER.get()));
        this.registerGeckolibItem(itemModels, BlockRegistry.DISTILLER.get(), Identifier.withDefaultNamespace("block/copper_block"));
    }

    private void registerIncubator(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.emitParentModel(blockModels.modelOutput, this.blockModel(BlockRegistry.INCUBATOR.get()), Theurgy.loc("block/incubator_template"), Map.of(
                "texture", Theurgy.loc("block/incubator_gold"),
                "particle", Identifier.withDefaultNamespace("block/copper_block")
        ));
        this.emitParticleModel(blockModels.modelOutput, Theurgy.loc("block/incubator_upper"), Identifier.withDefaultNamespace("block/copper_block"));

        this.emitParentModel(blockModels.modelOutput, Theurgy.loc("block/incubator_pipe"), Theurgy.loc("block/incubator_pipe_template"), Map.of(
                "texture", Theurgy.loc("block/incubator_pipe"),
                "particle", Identifier.withDefaultNamespace("block/copper_block")
        ));

        MultiPartGenerator generator = MultiPartGenerator.multiPart(BlockRegistry.INCUBATOR.get());
        generator = generator.with(
                BlockModelGenerators.condition().term(IncubatorBlock.HALF, DoubleBlockHalf.LOWER),
                BlockModelGenerators.variant(new Variant(this.blockModel(BlockRegistry.INCUBATOR.get())))
        );
        generator = generator.with(
                BlockModelGenerators.condition().term(IncubatorBlock.HALF, DoubleBlockHalf.UPPER),
                BlockModelGenerators.variant(new Variant(Theurgy.loc("block/incubator_upper")))
        );
        generator = this.addIncubatorPipe(generator, Direction.NORTH, 0);
        generator = this.addIncubatorPipe(generator, Direction.EAST, 0);
        generator = this.addIncubatorPipe(generator, Direction.SOUTH, 180);
        generator = this.addIncubatorPipe(generator, Direction.WEST, 270);
        blockModels.blockStateOutput.accept(generator);

        this.registerScaledParentedItemModel(itemModels, BlockRegistry.INCUBATOR.get(), this.blockModel(BlockRegistry.INCUBATOR.get()),
                new Transformation(
                        new Vector3f(1 / 16f * 3f, 1 / 16f * -3f, 1 / 16f * 3f), // compensate for scale shifting the tall model towards origin
                        null,
                        new Vector3f(0.625f, 0.625f, 0.625f), // scale down to 62.5% (model extends to Y=30, nearly 2 blocks tall)
                        null
                ));
    }

    private MultiPartGenerator addIncubatorPipe(MultiPartGenerator generator, Direction direction, int yRotation) {
        return generator.with(
                BlockModelGenerators.condition()
                        .term(PipeBlock.PROPERTY_BY_DIRECTION.get(direction), true)
                        .term(IncubatorBlock.HALF, DoubleBlockHalf.LOWER),
                BlockModelGenerators.variant(this.variant(Theurgy.loc("block/incubator_pipe"), 0, yRotation, true))
        );
    }

    private void registerIncubatorVessels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        Identifier particleTexture = Identifier.withDefaultNamespace("block/copper_block");
        this.emitParticleModel(blockModels.modelOutput, this.blockModel(BlockRegistry.INCUBATOR_MERCURY_VESSEL.get()), particleTexture);
        this.emitParticleModel(blockModels.modelOutput, this.blockModel(BlockRegistry.INCUBATOR_SALT_VESSEL.get()), particleTexture);
        this.emitParticleModel(blockModels.modelOutput, this.blockModel(BlockRegistry.INCUBATOR_SULFUR_VESSEL.get()), particleTexture);
        this.registerSingleStateBlock(blockModels, BlockRegistry.INCUBATOR_MERCURY_VESSEL.get(), this.blockModel(BlockRegistry.INCUBATOR_MERCURY_VESSEL.get()));
        this.registerSingleStateBlock(blockModels, BlockRegistry.INCUBATOR_SALT_VESSEL.get(), this.blockModel(BlockRegistry.INCUBATOR_SALT_VESSEL.get()));
        this.registerSingleStateBlock(blockModels, BlockRegistry.INCUBATOR_SULFUR_VESSEL.get(), this.blockModel(BlockRegistry.INCUBATOR_SULFUR_VESSEL.get()));
        this.registerGeckolibItem(itemModels, BlockRegistry.INCUBATOR_MERCURY_VESSEL.get(), particleTexture);
        this.registerGeckolibItem(itemModels, BlockRegistry.INCUBATOR_SALT_VESSEL.get(), particleTexture);
        this.registerGeckolibItem(itemModels, BlockRegistry.INCUBATOR_SULFUR_VESSEL.get(), particleTexture);
    }

    private void registerLogisticsNexus(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.emitParticleModel(blockModels.modelOutput, this.blockModel(BlockRegistry.LOGISTICS_NEXUS.get()), Identifier.withDefaultNamespace("block/copper_block"));
        this.registerSingleStateBlock(blockModels, BlockRegistry.LOGISTICS_NEXUS.get(), this.blockModel(BlockRegistry.LOGISTICS_NEXUS.get()));
        this.registerGeckolibItem(itemModels, BlockRegistry.LOGISTICS_NEXUS.get(), Identifier.withDefaultNamespace("block/copper_block"));
    }

    private void registerMercuryCatalyst(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        var block = BlockRegistry.MERCURY_CATALYST.get();
        this.emitParentModel(blockModels.modelOutput, this.blockModel(block), Theurgy.loc("block/mercury_catalyst_template"), Map.of(
                "texture", Theurgy.loc("block/mercury_catalyst"),
                "particle", Identifier.withDefaultNamespace("block/iron_block")
        ));
        this.registerSingleStateBlock(blockModels, block, this.blockModel(block));
        this.emitParentModel(itemModels.modelOutput, this.itemModel(block), this.blockModel(block), Map.of());
        itemModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.tintedModel(this.itemModel(block), MercuryCatalystBlock.ItemTintSource.INSTANCE));
    }

    private void registerMercuryCapacitor(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        var block = BlockRegistry.MERCURY_CAPACITOR.get();
        this.emitParentModel(blockModels.modelOutput, this.blockModel(block), Theurgy.loc("block/mercury_capacitor_template"), Map.of(
                "texture", Theurgy.loc("block/mercury_capacitor"),
                "particle", Identifier.withDefaultNamespace("block/iron_block")
        ));
        this.registerSingleStateBlock(blockModels, block, this.blockModel(block));
        this.emitParentModel(itemModels.modelOutput, this.itemModel(block), this.blockModel(block), Map.of());
        itemModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.tintedModel(this.itemModel(block), MercuryCapacitorBlock.ItemTintSource.INSTANCE));
    }

    /**
     * The jar is put together from parts that are edited in Blockbench (theurgy-assets, multiblocks/mercury_flux_battery)
     * and exported to the block models used here. The light inside is drawn by the block entity and item renderers.
     * West and north use the parts of east and south, turned around.
     */
    private void registerMercuryFluxBattery(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        var block = BlockRegistry.MERCURY_FLUX_BATTERY.get();
        Identifier particle = Theurgy.loc("block/brass_block");
        Identifier body = this.batteryPart("body");
        Identifier base = this.batteryPart("base");
        Identifier lid = this.batteryPart("lid");
        Identifier linkEast = this.batteryPart("link_east");
        Identifier linkSouth = this.batteryPart("link_south");

        MercuryFluxBatteryConnectionsModel.Unbaked connections = new MercuryFluxBatteryConnectionsModel.Unbaked(
                new Variant(this.batteryPart("coil_east")),
                new Variant(this.batteryPart("pipe_up")),
                new Variant(this.batteryPart("pipe_down")),
                new Variant(this.batteryPart("pipe_east")),
                new Variant(this.batteryPart("pipe_south"))
        );

        // Has no shape. It comes first because the first part decides the particles, and the atlas of the jar has holes.
        this.emitParticleModel(blockModels.modelOutput, this.blockModel(block), particle);
        blockModels.blockStateOutput.accept(MultiPartGenerator.multiPart(block)
                .with(BlockModelGenerators.variant(new Variant(this.blockModel(block))))
                .with(BlockModelGenerators.variant(new Variant(body)))
                .with(BlockModelGenerators.condition().term(MercuryFluxBatteryBlock.UP, true), BlockModelGenerators.variant(new Variant(this.batteryPart("up"))))
                .with(BlockModelGenerators.condition().term(MercuryFluxBatteryBlock.UP, false), BlockModelGenerators.variant(new Variant(lid)))
                .with(BlockModelGenerators.condition().term(MercuryFluxBatteryBlock.DOWN, true), BlockModelGenerators.variant(new Variant(this.batteryPart("down"))))
                .with(BlockModelGenerators.condition().term(MercuryFluxBatteryBlock.DOWN, false), BlockModelGenerators.variant(new Variant(base)))
                .with(BlockModelGenerators.condition().term(MercuryFluxBatteryBlock.EAST, true), BlockModelGenerators.variant(new Variant(linkEast)))
                .with(BlockModelGenerators.condition().term(MercuryFluxBatteryBlock.WEST, true), BlockModelGenerators.variant(this.variant(linkEast, 0, 180, false)))
                .with(BlockModelGenerators.condition().term(MercuryFluxBatteryBlock.SOUTH, true), BlockModelGenerators.variant(new Variant(linkSouth)))
                .with(BlockModelGenerators.condition().term(MercuryFluxBatteryBlock.NORTH, true), BlockModelGenerators.variant(this.variant(linkSouth, 0, 180, false)))
                // The windings and pipe ports (brass pipes, receivers, mounted transmitters/relays/flux connectors and
                // excitation coils except below the battery) are chosen per face from the neighbours by this dynamic model.
                .with(MultiVariant.of(new CustomBlockStateModelBuilder.Simple(connections))));

        JsonObject display = this.mercuryFluxBatteryDisplay();
        this.emitBuiltinEntityModel(itemModels.modelOutput, this.itemModel(block), particle, display);
        Transformation turned = new Transformation(new Vector3f(1.0F, 0.0F, 1.0F), new Quaternionf().rotationY(Mth.PI), null, null);
        Identifier coilItem = this.batteryItemPart(itemModels, "coil_east", display);
        itemModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.composite(
                ItemModelUtils.plainModel(this.batteryItemPart(itemModels, "body", display)),
                ItemModelUtils.plainModel(this.batteryItemPart(itemModels, "base", display)),
                ItemModelUtils.plainModel(this.batteryItemPart(itemModels, "lid", display)),
                ItemModelUtils.plainModel(coilItem),
                new CuboidItemModelWrapper.Unbaked(coilItem, Optional.of(turned), List.of()),
                ItemModelUtils.select(new DisplayContext(),
                        ItemModelUtils.specialModel(this.itemModel(block), new MercuryFluxBatteryItemRenderer.Unbaked(false)),
                        ItemModelUtils.when(ItemDisplayContext.GUI,
                                ItemModelUtils.specialModel(this.itemModel(block), new MercuryFluxBatteryItemRenderer.Unbaked(true))))
        ));
    }

    private Identifier batteryPart(String part) {
        return Theurgy.loc("block/mercury_flux_battery_" + part);
    }

    /**
     * Item models take their display transforms from the model itself, so every part needs one that has them.
     */
    private Identifier batteryItemPart(ItemModelGenerators itemModels, String part, JsonObject display) {
        Identifier model = Theurgy.loc("item/mercury_flux_battery_" + part);
        this.emitParentModel(itemModels.modelOutput, model, this.batteryPart(part), Map.of(), display);
        return model;
    }

    /**
     * Like a block, but turned so that a glass pane faces the viewer with a winding on each side, instead of a rib.
     */
    private JsonObject mercuryFluxBatteryDisplay() {
        JsonObject display = new JsonObject();
        display.add("gui", displayTransform(24, 195, 0, 0, 0, 0, 0.75f));
        display.add("ground", displayTransform(0, 0, 0, 0, 3, 0, 0.3f));
        display.add("head", displayTransform(0, 180, 0, 0, 13.5f, 0, 0.8f));
        display.add("fixed", displayTransform(0, 0, 0, 0, 0, 0, 0.6f));
        display.add("thirdperson_righthand", displayTransform(75, 15, 0, 0, 2.5f, 0, 0.375f));
        display.add("thirdperson_lefthand", displayTransform(75, 15, 0, 0, 2.5f, 0, 0.375f));
        display.add("firstperson_righthand", displayTransform(0, 15, 0, 0, 0, 0, 0.4f));
        display.add("firstperson_lefthand", displayTransform(0, 15, 0, 0, 0, 0, 0.4f));
        return display;
    }

    private void registerCaloricFluxEmitter(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.registerEmitter(blockModels, itemModels, BlockRegistry.CALORIC_FLUX_EMITTER.get(), "block/caloric_flux_emitter_template", Theurgy.loc("block/caloric_flux_emitter"));
    }

    private void registerSulfuricFluxEmitter(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.registerEmitter(blockModels, itemModels, BlockRegistry.SULFURIC_FLUX_EMITTER.get(), "block/sulfuric_flux_emitter_template", Theurgy.loc("block/sulfuric_flux_emitter"));
    }

    private void registerMercuryFluxTransmitter(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.registerMercuryFluxTransporter(blockModels, itemModels, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get(), "mercury_flux_transmitter", 2.06f);
    }

    @SuppressWarnings({"deprecation", "removal"})
    private void registerLegacyMercuryFluxEmitter(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.registerEmitter(blockModels, itemModels, BlockRegistry.MERCURY_FLUX_EMITTER.get(), "block/mercury_flux_emitter_template", Theurgy.loc("block/mercury_flux_emitter"));
    }

    private void registerMercuryFluxRelay(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.registerMercuryFluxTransporter(blockModels, itemModels, BlockRegistry.MERCURY_FLUX_RELAY.get(), "mercury_flux_relay", 0.97f);
    }

    private void registerMercuryFluxReceiver(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.registerMercuryFluxTransporter(blockModels, itemModels, BlockRegistry.MERCURY_FLUX_RECEIVER.get(), "mercury_flux_receiver", 2.55f);
    }

    private void registerMercuryFluxTransporter(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block, String name, float guiTranslationY) {
        Identifier particle = Theurgy.loc("block/" + name);
        this.emitParticleModel(blockModels.modelOutput, this.blockModel(block), particle);
        this.registerSingleStateBlock(blockModels, block, this.blockModel(block));
        this.registerGeckolibItem(itemModels, block, particle, this.mercuryFluxTransporterDisplay(guiTranslationY));
    }

    private void registerEmitter(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block, String parentPath, Identifier emitterTexture) {
        this.emitParentModel(blockModels.modelOutput, this.blockModel(block), Theurgy.loc(parentPath), Map.of(
                "emitter", emitterTexture,
                "socket", Theurgy.loc("block/emitter_socket"),
                "particle", Theurgy.loc("block/emitter_socket")
        ));

        MultiPartGenerator generator = MultiPartGenerator.multiPart(block);
        for (Direction direction : Direction.values()) {
            Rotation rotation = this.connectorRotation(direction);
            generator = this.addFacingVariant(generator, BlockStateProperties.FACING, direction, this.blockModel(block), rotation.xDegrees, rotation.yDegrees, false);
        }
        blockModels.blockStateOutput.accept(generator);

        this.registerParentedItemModel(itemModels, block, this.blockModel(block));
    }

    private void registerSimpleTemplateBlock(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block, String parentPath, Map<String, Identifier> textures) {
        this.emitParentModel(blockModels.modelOutput, this.blockModel(block), Theurgy.loc(parentPath), textures);
        this.registerSingleStateBlock(blockModels, block, this.blockModel(block));
        this.registerParentedItemModel(itemModels, block, this.blockModel(block));
    }

    private void registerFermentationVat(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.emitParentModel(blockModels.modelOutput, this.blockModel(BlockRegistry.FERMENTATION_VAT.get()), Identifier.withDefaultNamespace("block/cube"), Map.of(
                "up", Theurgy.loc("block/fermentation_vat_top"),
                "down", Theurgy.loc("block/fermentation_vat_bottom"),
                "south", Theurgy.loc("block/fermentation_vat_side_front"),
                "north", Theurgy.loc("block/fermentation_vat_side"),
                "west", Theurgy.loc("block/fermentation_vat_side"),
                "east", Theurgy.loc("block/fermentation_vat_side"),
                "particle", Theurgy.loc("block/fermentation_vat_side")
        ));
        this.emitParentModel(blockModels.modelOutput, Theurgy.loc("block/fermentation_vat_open"), this.blockModel(BlockRegistry.FERMENTATION_VAT.get()), Map.of(
                "up", Theurgy.loc("block/fermentation_vat_top_open")
        ));
        this.emitParentModel(blockModels.modelOutput, Theurgy.loc("block/fermentation_vat_active"), this.blockModel(BlockRegistry.FERMENTATION_VAT.get()), Map.of(
                "south", Theurgy.loc("block/fermentation_vat_side_front_active")
        ));
        this.emitParentModel(blockModels.modelOutput, Theurgy.loc("block/fermentation_vat_open_active"), Theurgy.loc("block/fermentation_vat_open"), Map.of(
                "south", Theurgy.loc("block/fermentation_vat_side_front_active")
        ));

        MultiPartGenerator generator = MultiPartGenerator.multiPart(BlockRegistry.FERMENTATION_VAT.get());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            int yRotation = switch (direction) {
                case NORTH -> 180;
                case EAST -> 270;
                case SOUTH -> 0;
                case WEST -> 90;
                default -> throw new IllegalStateException("Unexpected horizontal direction: " + direction);
            };

            generator = this.addFermentationState(generator, direction, false, false, this.blockModel(BlockRegistry.FERMENTATION_VAT.get()), yRotation);
            generator = this.addFermentationState(generator, direction, true, false, Theurgy.loc("block/fermentation_vat_active"), yRotation);
            generator = this.addFermentationState(generator, direction, false, true, Theurgy.loc("block/fermentation_vat_open"), yRotation);
            generator = this.addFermentationState(generator, direction, true, true, Theurgy.loc("block/fermentation_vat_open_active"), yRotation);
        }
        blockModels.blockStateOutput.accept(generator);

        this.registerParentedItemModel(itemModels, BlockRegistry.FERMENTATION_VAT.get(), this.blockModel(BlockRegistry.FERMENTATION_VAT.get()));
    }

    private MultiPartGenerator addFermentationState(MultiPartGenerator generator, Direction direction, boolean hasOutput, boolean open, Identifier model, int yRotation) {
        return generator.with(
                BlockModelGenerators.condition()
                        .term(BlockStateProperties.HORIZONTAL_FACING, direction)
                        .term(FermentationVatBlock.HAS_OUTPUT, hasOutput)
                        .term(BlockStateProperties.OPEN, open),
                BlockModelGenerators.variant(this.variant(model, 0, yRotation, false))
        );
    }

    private void registerDigestionVat(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        this.emitParticleModel(blockModels.modelOutput, this.blockModel(BlockRegistry.DIGESTION_VAT.get()), Identifier.withDefaultNamespace("block/blue_terracotta"));
        this.registerSingleStateBlock(blockModels, BlockRegistry.DIGESTION_VAT.get(), this.blockModel(BlockRegistry.DIGESTION_VAT.get()));

        this.registerBuiltinEntityItem(itemModels, BlockRegistry.DIGESTION_VAT.get(), Identifier.withDefaultNamespace("block/blue_terracotta"));
        itemModels.itemModelOutput.accept(BlockRegistry.DIGESTION_VAT.get().asItem(), ItemModelUtils.specialModel(this.itemModel(BlockRegistry.DIGESTION_VAT.get()), new DigestionVatItemRenderer.Unbaked()));
    }

    private void registerLogisticsConnectors(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        Identifier itemPutsIn = Theurgy.loc("block/logistics_item_connector_puts_in");
        Identifier itemPutsInActive = Theurgy.loc("block/logistics_item_connector_puts_in_active");
        Identifier itemTakesOut = Theurgy.loc("block/logistics_item_connector_takes_out");
        Identifier itemTakesOutActive = Theurgy.loc("block/logistics_item_connector_takes_out_active");
        Identifier fluidPutsIn = Theurgy.loc("block/logistics_fluid_connector_puts_in");
        Identifier fluidPutsInActive = Theurgy.loc("block/logistics_fluid_connector_puts_in_active");
        Identifier fluidTakesOut = Theurgy.loc("block/logistics_fluid_connector_takes_out");
        Identifier fluidTakesOutActive = Theurgy.loc("block/logistics_fluid_connector_takes_out_active");

        this.registerLogisticsConnectorBlock(blockModels, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get(),
                itemPutsIn, itemPutsInActive, itemTakesOut, itemTakesOutActive);
        this.registerLogisticsConnectorBlock(blockModels, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get(),
                fluidPutsIn, fluidPutsInActive, fluidTakesOut, fluidTakesOutActive);

        this.registerLegacyLogisticsConnectorBlock(blockModels, LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_INSERTER.get(), itemPutsIn);
        this.registerLegacyLogisticsConnectorBlock(blockModels, LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_EXTRACTOR.get(), itemTakesOut);
        this.registerLegacyLogisticsConnectorBlock(blockModels, LegacyLogisticsRegistry.LEGACY_LOGISTICS_FLUID_INSERTER.get(), fluidPutsIn);
        this.registerLegacyLogisticsConnectorBlock(blockModels, LegacyLogisticsRegistry.LEGACY_LOGISTICS_FLUID_EXTRACTOR.get(), fluidTakesOut);

        Identifier fluxBlock = BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.getId().withPrefix("block/");
        Identifier logisticsParticle = Theurgy.loc("block/logistics_connector");
        this.emitParticleModel(blockModels.modelOutput, fluxBlock, logisticsParticle);
        this.registerSingleStateBlock(blockModels, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get(), fluxBlock);

        Identifier terminalPart = Theurgy.loc("item/logistics_connector_terminal_part");
        this.emitParentModel(itemModels.modelOutput, terminalPart, Theurgy.loc("block/logistics_connector_terminal_static_front"), Map.of(), this.logisticsConnectorDisplay());
        this.registerLogisticsCompositeItem(itemModels, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get(), "logistics_item_connector_part", itemPutsIn, terminalPart);
        this.registerLogisticsCompositeItem(itemModels, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get(), "logistics_fluid_connector_part", fluidPutsIn, terminalPart);

        Block fluxConnector = BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get();
        this.emitBuiltinEntityModel(itemModels.modelOutput, this.itemModel(fluxConnector), logisticsParticle, this.logisticsConnectorDisplay());
        itemModels.itemModelOutput.accept(fluxConnector.asItem(), ItemModelUtils.composite(
                ItemModelUtils.specialModel(this.itemModel(fluxConnector), new GeckolibItemSpecialRenderer.Unbaked()),
                ItemModelUtils.plainModel(terminalPart)
        ));
    }

    private void registerLogisticsConnectorBlock(BlockModelGenerators blockModels, Block block,
                                                 Identifier putsInModel, Identifier putsInActiveModel,
                                                 Identifier takesOutModel, Identifier takesOutActiveModel) {
        MultiPartGenerator generator = MultiPartGenerator.multiPart(block);
        for (Direction direction : Direction.values()) {
            Rotation rotation = this.connectorRotation(direction);
            generator = this.addDirectionalConnectorVariant(generator, block, direction, rotation,
                    LogisticsConnectorDirection.PUTS_IN, false, putsInModel);
            generator = this.addDirectionalConnectorVariant(generator, block, direction, rotation,
                    LogisticsConnectorDirection.PUTS_IN, true, putsInActiveModel);
            generator = this.addDirectionalConnectorVariant(generator, block, direction, rotation,
                    LogisticsConnectorDirection.TAKES_OUT, false, takesOutModel);
            generator = this.addDirectionalConnectorVariant(generator, block, direction, rotation,
                    LogisticsConnectorDirection.TAKES_OUT, true, takesOutActiveModel);
            generator = generator.with(
                    BlockModelGenerators.condition()
                            .term(BlockStateProperties.FACING, direction)
                            .term(LogisticsItemConnectorBlock.HAS_FILTER, true),
                    BlockModelGenerators.variant(this.variant(Theurgy.loc("block/logistics_connector_filter"), rotation.xDegrees, rotation.yDegrees, false))
            );
        }
        blockModels.blockStateOutput.accept(generator);
    }

    private MultiPartGenerator addDirectionalConnectorVariant(MultiPartGenerator generator, Block block, Direction facing, Rotation rotation,
                                                              LogisticsConnectorDirection direction, boolean active, Identifier model) {
        return generator.with(
                BlockModelGenerators.condition()
                        .term(BlockStateProperties.FACING, facing)
                        .term(LogisticsConnectorDirection.PROPERTY, direction)
                        .term(LogisticsItemConnectorBlock.ACTIVE, active),
                BlockModelGenerators.variant(this.variant(model, rotation.xDegrees, rotation.yDegrees, false))
        );
    }

    private void registerLegacyLogisticsConnectorBlock(BlockModelGenerators blockModels, Block block, Identifier model) {
        MultiPartGenerator generator = MultiPartGenerator.multiPart(block);
        for (Direction direction : Direction.values()) {
            Rotation rotation = this.connectorRotation(direction);
            generator = this.addFacingVariant(generator, BlockStateProperties.FACING, direction, model, rotation.xDegrees, rotation.yDegrees, false);
            generator = generator.with(
                    BlockModelGenerators.condition()
                            .term(BlockStateProperties.FACING, direction)
                            .term(LogisticsItemConnectorBlock.HAS_FILTER, true),
                    BlockModelGenerators.variant(this.variant(Theurgy.loc("block/logistics_connector_filter"), rotation.xDegrees, rotation.yDegrees, false))
            );
        }
        blockModels.blockStateOutput.accept(generator);
    }

    private void registerLogisticsCompositeItem(ItemModelGenerators itemModels, Block block, String partName, Identifier connectorModel, Identifier terminalPart) {
        Identifier part = Theurgy.loc("item/" + partName);
        this.emitParentModel(itemModels.modelOutput, part, connectorModel, Map.of(), this.logisticsConnectorDisplay());
        itemModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.composite(
                ItemModelUtils.tintedModel(part, LogisticsConnectorTintSources.ItemTint.INSTANCE),
                ItemModelUtils.plainModel(terminalPart)
        ));
    }

    private void registerLogisticsProbe(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block, Identifier texture) {
        this.emitParentModel(blockModels.modelOutput, this.blockModel(block), Theurgy.loc("block/logistics_connector_template"), Map.of(
                "texture", texture,
                "particle", Identifier.withDefaultNamespace("block/copper_block")
        ));

        MultiPartGenerator generator = MultiPartGenerator.multiPart(block);
        for (Direction direction : Direction.values()) {
            Rotation rotation = this.connectorRotation(direction);
            generator = this.addFacingVariant(generator, BlockStateProperties.FACING, direction, this.blockModel(block), rotation.xDegrees, rotation.yDegrees, false);
        }
        blockModels.blockStateOutput.accept(generator);

        this.registerParentedItemModel(itemModels, block, this.blockModel(block), this.logisticsConnectorDisplay(5.20f, 1.0f));
    }

    private void registerLogisticsCapabilityProxy(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block, Identifier texture) {
        this.emitParentModel(blockModels.modelOutput, this.blockModel(block), Theurgy.loc("block/logistics_proxy_template"), Map.of(
                "texture", texture,
                "particle", Identifier.withDefaultNamespace("block/copper_block")
        ));

        MultiPartGenerator generator = MultiPartGenerator.multiPart(block);
        for (Direction direction : Direction.values()) {
            Rotation rotation = this.connectorRotation(direction);
            generator = this.addFacingVariant(generator, BlockStateProperties.FACING, direction, this.blockModel(block), rotation.xDegrees, rotation.yDegrees, false);
        }
        blockModels.blockStateOutput.accept(generator);

        this.registerParentedItemModel(itemModels, block, this.blockModel(block), this.logisticsProxyDisplay());
    }

    private void registerLogisticsNode(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        Block node = BlockRegistry.LOGISTICS_CONNECTION_NODE.get();
        Identifier model = this.blockModel(node);
        Identifier particle = Theurgy.loc("block/logistics_connector");
        this.emitParticleModel(blockModels.modelOutput, model, particle);
        this.registerSingleStateBlock(blockModels, node, model);
        this.registerGeckolibItem(itemModels, node, particle, this.logisticsConnectorDisplay(3.60f, 1.0f));
    }

    private Rotation connectorRotation(Direction direction) {
        return switch (direction) {
            case DOWN -> new Rotation(180, 0);
            case UP -> new Rotation(0, 0);
            case NORTH -> new Rotation(90, 0);
            case SOUTH -> new Rotation(90, 180);
            case WEST -> new Rotation(90, 270);
            case EAST -> new Rotation(90, 90);
        };
    }

    private MultiPartGenerator addFacingVariant(MultiPartGenerator generator, Property<Direction> property, Direction facing, Identifier model, int xRotation, int yRotation, boolean uvLock) {
        return generator.with(
                BlockModelGenerators.condition().term(property, facing),
                BlockModelGenerators.variant(this.variant(model, xRotation, yRotation, uvLock))
        );
    }

    private void registerCubeAll(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block) {
        this.emitParentModel(blockModels.modelOutput, this.blockModel(block), Identifier.withDefaultNamespace("block/cube_all"), Map.of(
                "all", Theurgy.loc("block/" + this.name(block))
        ));
        this.registerSingleStateBlock(blockModels, block, this.blockModel(block));
        this.registerParentedItemModel(itemModels, block, this.blockModel(block));
    }

    private void registerSingleStateBlock(BlockModelGenerators blockModels, Block block, Identifier model) {
        blockModels.blockStateOutput.accept(MultiPartGenerator.multiPart(block).with(BlockModelGenerators.variant(new Variant(model))));
    }

    private void registerSalAmmoniacFluid(BlockModelGenerators blockModels) {
        Block block = BlockRegistry.SAL_AMMONIAC_FLUID.get();
        this.emitParticleModel(blockModels.modelOutput, this.blockModel(block), Theurgy.loc("block/sal_ammoniac/still"));
        this.registerSingleStateBlock(blockModels, block, this.blockModel(block));
    }

    private void registerParentedItemModel(ItemModelGenerators itemModels, Block block, Identifier parentModel) {
        this.emitParentModel(itemModels.modelOutput, this.itemModel(block), parentModel, Map.of());
        itemModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.plainModel(this.itemModel(block)));
    }

    private void registerParentedItemModel(ItemModelGenerators itemModels, Block block, Identifier parentModel, JsonObject display) {
        this.emitParentModel(itemModels.modelOutput, this.itemModel(block), parentModel, Map.of(), display);
        itemModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.plainModel(this.itemModel(block)));
    }

    private void registerScaledParentedItemModel(ItemModelGenerators itemModels, Block block, Identifier parentModel, Transformation transformation) {
        Identifier modelId = this.itemModel(block);
        this.emitParentModel(itemModels.modelOutput, modelId, parentModel, Map.of());
        itemModels.itemModelOutput.accept(
                block.asItem(),
                new CuboidItemModelWrapper.Unbaked(modelId, Optional.of(transformation), List.of())
        );
    }

    private void registerGeckolibItem(ItemModelGenerators itemModels, Block block, Identifier particleTexture) {
        this.registerGeckolibItem(itemModels, block, particleTexture, null);
    }

    private void registerGeckolibItem(ItemModelGenerators itemModels, Block block, Identifier particleTexture, JsonObject display) {
        this.registerGeckolibItem(itemModels, block, particleTexture, display, false);
    }

    private void registerGeckolibItem(ItemModelGenerators itemModels, Block block, Identifier particleTexture, JsonObject display, boolean frontGuiLight) {
        this.emitBuiltinEntityModel(itemModels.modelOutput, this.itemModel(block), particleTexture, display, frontGuiLight);
        itemModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.specialModel(this.itemModel(block), new GeckolibItemSpecialRenderer.Unbaked()));
    }

    private void registerBuiltinEntityItem(ItemModelGenerators itemModels, Block block, Identifier particleTexture) {
        this.emitBuiltinEntityModel(itemModels.modelOutput, this.itemModel(block), particleTexture);
    }

    private Variant variant(Identifier model, int xRotation, int yRotation, boolean uvLock) {
        Variant variant = new Variant(model);
        if (xRotation != 0) {
            variant = variant.with(VariantMutator.X_ROT.withValue(this.quadrant(xRotation)));
        }
        if (yRotation != 0) {
            variant = variant.with(VariantMutator.Y_ROT.withValue(this.quadrant(yRotation)));
        }
        if (uvLock) {
            variant = variant.with(VariantMutator.UV_LOCK.withValue(true));
        }
        return variant;
    }

    private Quadrant quadrant(int degrees) {
        return switch (Math.floorMod(degrees, 360)) {
            case 0 -> Quadrant.R0;
            case 90 -> Quadrant.R90;
            case 180 -> Quadrant.R180;
            case 270 -> Quadrant.R270;
            default -> throw new IllegalArgumentException("Unsupported rotation: " + degrees);
        };
    }

    private void emitParticleModel(BiConsumer<Identifier, ModelInstance> output, Identifier modelLocation, Identifier particleTexture) {
        this.emitParentModel(output, modelLocation, null, Map.of("particle", particleTexture));
    }

    private void emitParentModel(BiConsumer<Identifier, ModelInstance> output, Identifier modelLocation, Identifier parent, Map<String, Identifier> textures) {
        this.emitParentModel(output, modelLocation, parent, textures, null);
    }

    private void emitParentModel(BiConsumer<Identifier, ModelInstance> output, Identifier modelLocation, Identifier parent, Map<String, Identifier> textures, JsonObject display) {
        output.accept(modelLocation, () -> {
            JsonObject json = new JsonObject();
            if (parent != null) {
                json.addProperty("parent", parent.toString());
            }
            if (!textures.isEmpty()) {
                JsonObject textureJson = new JsonObject();
                textures.forEach((key, value) -> textureJson.addProperty(key, value.toString()));
                json.add("textures", textureJson);
            }
            if (display != null) {
                json.add("display", display.deepCopy());
            }
            return json;
        });
    }

    /**
     * Shared display for the logistics connector family. The complete connector composite (body plus terminal
     * bead) is 15.76 units tall in the GUI projection at scale 1 and centred 1.53 units below the slot centre,
     * so the family is scaled to 0.9 and shifted to fit the 16x16 slot with a ~0.9 unit margin and stay centred.
     */
    private JsonObject logisticsConnectorDisplay() {
        return this.logisticsConnectorDisplay(1.38f, 0.9f);
    }

    /**
     * Parameterised GUI transform of {@link #logisticsConnectorDisplay()}. The connector node and capability
     * probe are shorter and have different projected centres, so they need their own GUI translation to stay
     * centred while keeping the same icon size (scale 1.0).
     */
    private JsonObject logisticsConnectorDisplay(float guiTranslationY, float guiScale) {
        JsonObject display = new JsonObject();
        display.add("gui", displayTransform(30, 225, 0, 0, guiTranslationY, 0, guiScale));
        display.add("ground", displayTransform(0, 0, 0, 0, 5, 0, 0.5f));
        display.add("fixed", displayTransform(0, 0, 0, 0, 3, 0, 0.5f));
        display.add("thirdperson_righthand", displayTransform(0, 0, 0, 0, 6, 0, 0.7f));
        display.add("firstperson_righthand", displayTransform(0, 0, 0, 0, 6, 0, 0.7f));
        display.add("thirdperson_lefthand", displayTransform(0, 0, 0, 0, 6, 0, 0.7f));
        display.add("firstperson_lefthand", displayTransform(0, 225, 0, 0, 6, 0, 0.7f));
        return display;
    }

    private JsonObject logisticsProxyDisplay() {
        float scale = 2.0f / 3.0f;
        JsonObject display = new JsonObject();
        display.add("gui", displayTransform(30, 225, 0, 0, -0.25f, 0, scale));
        display.add("ground", displayTransform(0, 0, 0, 0, 5, 0, 0.5f * scale));
        display.add("fixed", displayTransform(0, 0, 0, 0, -0.25f, 0, 0.5f * scale));
        display.add("thirdperson_righthand", displayTransform(0, 0, 0, 0, -0.5f, 0, 0.7f * scale));
        display.add("firstperson_righthand", displayTransform(0, 0, 0, 0, -0.5f, 0, 0.7f * scale));
        display.add("thirdperson_lefthand", displayTransform(0, 0, 0, 0, -0.5f, 0, 0.7f * scale));
        display.add("firstperson_lefthand", displayTransform(0, 225, 0, 0, -0.5f, 0, 0.7f * scale));
        return display;
    }

    /**
     * Shared display for the north-facing GeckoLib apparatus. Only the GUI context is parameterised,
     * because models whose centre is offset or that are taller than the slot need their own GUI
     * translation (and scale) to fit centred in the 16x16 slot.
     */
    private JsonObject northFacingGeoApparatusDisplay(float guiTranslationX, float guiTranslationY, float guiScale) {
        JsonObject display = new JsonObject();
        display.add("gui", displayTransform(30, 225, 0, guiTranslationX, guiTranslationY, 0, guiScale));
        display.add("ground", displayTransform(0, 180, 0, 0, 3, 0, 0.25f));
        display.add("head", displayTransform(0, 180, 0, 0, 0, 0, 1.0f));
        display.add("fixed", displayTransform(0, 0, 0, 0, 0, 0, 0.5f));
        display.add("thirdperson_righthand", displayTransform(75, 315, 0, -1.25f, 2.5f, 0, 0.375f));
        display.add("thirdperson_lefthand", displayTransform(75, 315, 0, -1.25f, 2.5f, 0, 0.375f));
        display.add("firstperson_righthand", displayTransform(0, 135, 0, -1.1f, 4.5f, 0, 0.32f));
        display.add("firstperson_lefthand", displayTransform(0, 135, 0, -1.1f, 4.5f, 0, 0.32f));
        return display;
    }

    /**
     * Heaters fill their whole block, so they use the same scale and offset as the collector (the default
     * geo apparatus display). Their front (the hearth) faces north, so the yaw is turned by 180 degrees
     * compared to the collector, which has no front feature. The crystallizer uses it as well, to show its sign.
     */
    /**
     * Pulley display values, with a larger GUI scale because the axle model is slim.
     */
    private JsonObject axleDisplay() {
        JsonObject display = new JsonObject();
        display.add("gui", displayTransform(30, 45, 0, 0, 0, 0, 0.75f));
        display.add("ground", displayTransform(0, 0, 0, 0, 3, 0, 0.25f));
        display.add("head", displayTransform(0, 180, 0, 0, 0, 0, 1.0f));
        display.add("fixed", displayTransform(0, 180, 0, 0, 0, 0, 0.5f));
        display.add("thirdperson_righthand", displayTransform(75, 315, 0, 0, 2.5f, 0, 0.375f));
        display.add("firstperson_righthand", displayTransform(0, 315, 0, 0, 0, 0, 0.4f));
        return display;
    }

    private JsonObject heaterDisplay() {
        JsonObject display = new JsonObject();
        display.add("gui", displayTransform(30, 225, 0, 0, 0, 0, 0.625f));
        display.add("ground", displayTransform(0, 180, 0, 0, 3, 0, 0.25f));
        display.add("head", displayTransform(0, 0, 0, 0, 0, 0, 1.0f));
        display.add("fixed", displayTransform(0, 0, 0, 0, 0, 0, 0.5f));
        display.add("thirdperson_righthand", displayTransform(75, 315, 0, 0, 2.5f, 0, 0.375f));
        display.add("thirdperson_lefthand", displayTransform(75, 315, 0, 0, 2.5f, 0, 0.375f));
        display.add("firstperson_righthand", displayTransform(0, 135, 0, 0, 0, 0, 0.4f));
        display.add("firstperson_lefthand", displayTransform(0, 135, 0, 0, 0, 0, 0.4f));
        return display;
    }

    /**
     * The mercury flux emitter and relay are shorter than a heater and anchored at their base, so they sit
     * below the slot centre in the heater GUI display. They keep the heater display in all other contexts and
     * only shift the GUI view to centre their projected bounds.
     */
    private JsonObject mercuryFluxTransporterDisplay(float guiTranslationY) {
        JsonObject display = this.heaterDisplay();
        display.add("gui", displayTransform(30, 225, 0, 0, guiTranslationY, 0, 0.625f));
        return display;
    }

    /**
     * The reformation still is taller than the aludel and reaches 5 units below its block onto the flux coil
     * (model Y -4.98..15.9, 20.88 units high, centred at Y 5.46 instead of the aludel's 7.9). Its display keeps the
     * aludel's north-facing rotations so the front stays visible, scales every context down to the aludel's visual
     * height, and shifts the non-GUI contexts' translation so the model stays centred despite the lower centre.
     * The GUI context is centred directly through the shared display for its own projected bounds.
     */
    private JsonObject reformationStillDisplay() {
        float shrink = 15.8F / 20.88F;
        JsonObject base = this.northFacingGeoApparatusDisplay(0F, 2.25F, 0.72F * shrink);
        JsonObject display = new JsonObject();
        Vector3f oldCenter = new Vector3f(0.0F, 7.9F / 16.0F, 0.3F / 16.0F);
        Vector3f newCenter = new Vector3f(0.0F, 5.46F / 16.0F, 0.15F / 16.0F);
        for (String context : base.keySet()) {
            if (context.equals("gui")) {
                display.add(context, base.getAsJsonObject(context).deepCopy());
                continue;
            }
            JsonObject entry = base.getAsJsonObject(context);
            JsonArray rotationArray = entry.getAsJsonArray("rotation");
            JsonArray translationArray = entry.getAsJsonArray("translation");
            JsonArray scaleArray = entry.getAsJsonArray("scale");
            float rotX = rotationArray.get(0).getAsFloat();
            float rotY = rotationArray.get(1).getAsFloat();
            float rotZ = rotationArray.get(2).getAsFloat();
            float transX = translationArray.get(0).getAsFloat();
            float transY = translationArray.get(1).getAsFloat();
            float transZ = translationArray.get(2).getAsFloat();
            float oldScale = scaleArray.get(0).getAsFloat();
            float newScale = oldScale * shrink;
            Quaternionf rotation = new Quaternionf().rotationXYZ(
                    (float) Math.toRadians(rotX), (float) Math.toRadians(rotY), (float) Math.toRadians(rotZ));
            Vector3f oldOffset = new Vector3f(oldCenter).sub(0.5F, 0.5F, 0.5F).mul(oldScale);
            Vector3f newOffset = new Vector3f(newCenter).sub(0.5F, 0.5F, 0.5F).mul(newScale);
            Vector3f delta = rotation.transform(oldOffset.sub(newOffset)).mul(16.0F);
            float adjustedX = Math.max(-5.0F, Math.min(5.0F, transX + delta.x));
            float adjustedY = Math.max(-5.0F, Math.min(5.0F, transY + delta.y));
            float adjustedZ = Math.max(-5.0F, Math.min(5.0F, transZ + delta.z));
            display.add(context, displayTransform(rotX, rotY, rotZ, adjustedX, adjustedY, adjustedZ, newScale));
        }
        return display;
    }

    /**
     * The pedestal is only 11 units high, so its centre is lower than the collector's. Its third-person
     * translation is the collector's offset with that centre difference compensated, as for the regulator.
     */
    private JsonObject incubationPedestalDisplay() {
        JsonObject display = this.heaterDisplay();
        display.add("thirdperson_righthand", displayTransform(75, 315, 0, 0.07f, 2.77f, 0.76f, 0.375f));
        display.add("thirdperson_lefthand", displayTransform(75, 315, 0, 0.07f, 2.77f, 0.76f, 0.375f));
        return display;
    }

    /**
     * The glass chamber is about 17 by 20.8 units, centred at y 5.4 instead of 8. It is scaled down to the size
     * of the collector (16 units high) and lifted by the compensated offset (2.6 units, scaled), so it is centred.
     */
    private JsonObject incubationChamberDisplay() {
        float shrink = 16f / 20.8f;
        JsonObject display = new JsonObject();
        display.add("gui", displayTransform(30, 45, 0, 0, 1.25f, 0, 0.625f * shrink));
        display.add("ground", displayTransform(0, 0, 0, 0, 3.5f, 0, 0.25f * shrink));
        display.add("head", displayTransform(0, 180, 0, 0, 2.0f, 0, 1.0f * shrink));
        display.add("fixed", displayTransform(0, 180, 0, 0, 1.0f, 0, 0.5f * shrink));
        display.add("thirdperson_righthand", displayTransform(75, 315, 0, 0, 2.84f, 1.27f, 0.375f * shrink));
        display.add("thirdperson_lefthand", displayTransform(75, 315, 0, 0, 2.84f, 1.27f, 0.375f * shrink));
        display.add("firstperson_righthand", displayTransform(0, 315, 0, 0, 0.8f, 0, 0.4f * shrink));
        display.add("firstperson_lefthand", displayTransform(0, 315, 0, 0, 0.8f, 0, 0.4f * shrink));
        return display;
    }

    /**
     * Matches the vanilla item frame display: the regulator plate sits 5 units in front of the block centre
     * (towards -Z, the side it faces), and its GeckoLib renderer translates by 0.5/0/0.5. The values are the item frame
     * transforms composed with a 180 degree yaw and a -5 unit z shift (scaled per context). Left-hand
     * entries are omitted so vanilla mirrors the right-hand transform like the item frame.
     */
    private JsonObject sulfurRegulatorDisplay() {
        JsonObject display = new JsonObject();
        display.add("gui", displayTransform(0, 180, 0, 0, 0, -5, 1.0f));
        display.add("ground", displayTransform(0, 180, 0, 0, 2, -2.5f, 0.5f));
        display.add("head", displayTransform(0, 0, 0, 0, 13, 12, 1.0f));
        display.add("fixed", displayTransform(0, 0, 0, 0, 0, 5, 1.0f));
        display.add("thirdperson_righthand", displayTransform(0, 180, 0, 0, 3, -1.75f, 0.55f));
        display.add("firstperson_righthand", displayTransform(0, 90, -25, 4.53f, 3.2f, 1.13f, 0.68f));
        return display;
    }

    /**
     * Selector item display: the 8 px frame is centred, so gui/fixed use a larger scale (12 of 16 px, 2 px margin).
     * Head and hand keep the regulator display values as a starting point.
     */
    private JsonObject selectorDisplay() {
        JsonObject display = this.sulfurRegulatorDisplay();
        display.add("gui", displayTransform(0, 180, 0, 0, 0, -5.3f, 1.5f));
        display.add("ground", displayTransform(0, 180, 0, 0, 2, -2.7f, 0.75f));
        display.add("fixed", displayTransform(0, 0, 0, 0, 0, 5.3f, 1.5f));
        return display;
    }

    /**
     * Emits a special item model JSON with display transforms for special-rendered items
     * (GeckoLib, custom SpecialModelRenderer). Provides the correct isometric appearance
     * in inventory/GUI and proper transforms for all other display contexts.
     */
    private void emitBuiltinEntityModel(BiConsumer<Identifier, ModelInstance> output, Identifier modelLocation, Identifier particleTexture) {
        this.emitBuiltinEntityModel(output, modelLocation, particleTexture, null);
    }

    private void emitBuiltinEntityModel(BiConsumer<Identifier, ModelInstance> output, Identifier modelLocation, Identifier particleTexture, JsonObject customDisplay) {
        this.emitBuiltinEntityModel(output, modelLocation, particleTexture, customDisplay, false);
    }

    private void emitBuiltinEntityModel(BiConsumer<Identifier, ModelInstance> output, Identifier modelLocation, Identifier particleTexture, @Nullable JsonObject customDisplay, boolean frontGuiLight) {
        output.accept(modelLocation, () -> {
            JsonObject json = new JsonObject();
            if (frontGuiLight) {
                json.addProperty("gui_light", "front");
            }

            JsonObject textures = new JsonObject();
            textures.addProperty("particle", particleTexture.toString());
            json.add("textures", textures);

            JsonObject display;
            if (customDisplay != null) {
                display = customDisplay.deepCopy();
            } else {
                display = new JsonObject();
                display.add("gui", displayTransform(30, 45, 0, 0, 0, 0, 0.625f));
                display.add("ground", displayTransform(0, 0, 0, 0, 3, 0, 0.25f));
                display.add("head", displayTransform(0, 180, 0, 0, 0, 0, 1.0f));
                display.add("fixed", displayTransform(0, 180, 0, 0, 0, 0, 0.5f));
                display.add("thirdperson_righthand", displayTransform(75, 315, 0, 0, 2.5f, 0, 0.375f));
                display.add("firstperson_righthand", displayTransform(0, 315, 0, 0, 0, 0, 0.4f));
            }
            json.add("display", display);

            return json;
        });
    }

    private Identifier blockModel(Block block) {
        return Theurgy.loc("block/" + this.name(block));
    }

    private Identifier itemModel(Block block) {
        return Theurgy.loc("item/" + this.name(block));
    }

    private String name(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath();
    }

    private record Rotation(int xDegrees, int yDegrees) {
    }
}

