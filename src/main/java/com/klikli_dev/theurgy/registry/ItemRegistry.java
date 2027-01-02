// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.codedefinedgui.premade.filter.attribute.AttributeFilterItem;
import com.klikli_dev.codedefinedgui.premade.filter.list.ListFilterItem;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.calcinationoven.CalcinationOvenBlockItem;
import com.klikli_dev.theurgy.content.apparatus.caloricfluxemitter.CaloricFluxEmitterBlockItem;
import com.klikli_dev.theurgy.content.apparatus.distiller.DistillerBlockItem;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorMercuryVesselBlockItem;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorSaltVesselBlockItem;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorSulfurVesselBlockItem;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlockItem;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlockItem;
import com.klikli_dev.theurgy.content.apparatus.logisticsnexus.LogisticsNexusBlockItem;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.MercuryCapacitorBlockItem;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockItem;
import com.klikli_dev.theurgy.content.apparatus.mercurycatalyst.MercuryCatalystBlockItem;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterBlockItem;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlockItem;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlockItem;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlockItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerGaugeLayer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleBlockItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlockItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlockItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockItem;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.render.LogisticsConnectorBandTintLayer;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.render.LogisticsConnectorInactiveCrystalLayer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import java.util.Set;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import com.klikli_dev.theurgy.content.apparatus.reformationarray.SulfuricFluxEmitterBlockItem;
import com.klikli_dev.theurgy.content.item.book.TheHermeticaItem;
import com.klikli_dev.theurgy.content.item.divinationrod.DivinationRodItem;
import com.klikli_dev.theurgy.content.item.filter.FilterUiStyles;
import com.klikli_dev.theurgy.content.item.mercurialwand.MercurialWandItem;
import com.klikli_dev.theurgy.content.item.belt.DriveBeltItem;
import com.klikli_dev.theurgy.content.item.principle.PrincipleMercuryItem;
import com.klikli_dev.theurgy.content.item.principle.PrincipleSaltItem;
import java.util.Set;
import com.klikli_dev.theurgy.content.item.principle.PrincipleSulfurItem;
import com.klikli_dev.theurgy.content.item.wire.WireItem;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ItemRegistry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Theurgy.MODID);

    //Helper items for rendering
    public static final DeferredItem<Item> EMPTY_JAR_ICON =
            ITEMS.registerItem("empty_jar_icon", Item::new);
    public static final DeferredItem<Item> EMPTY_JAR_IRON_BAND_ICON =
            ITEMS.registerItem("empty_jar_iron_band_icon", Item::new);

    public static final DeferredItem<Item> EMPTY_JAR_LABELED_ICON =
            ITEMS.registerItem("empty_jar_labeled_icon", Item::new);
    public static final DeferredItem<Item> EMPTY_CERAMIC_JAR_ICON =
            ITEMS.registerItem("empty_ceramic_jar_icon", Item::new);
    public static final DeferredItem<Item> EMPTY_CERAMIC_JAR_LABELED_ICON =
            ITEMS.registerItem("empty_ceramic_jar_labeled_icon", Item::new);

    public static final DeferredItem<Item> JAR_LABEL_ICON =
            ITEMS.registerItem("jar_label_icon", Item::new);

    public static final DeferredItem<Item> JAR_LABEL_FRAME_ABUNDANT_ICON =
            ITEMS.registerItem("jar_label_frame_abundant_icon", Item::new);
    public static final DeferredItem<Item> JAR_LABEL_FRAME_COMMON_ICON =
            ITEMS.registerItem("jar_label_frame_common_icon", Item::new);
    public static final DeferredItem<Item> JAR_LABEL_FRAME_RARE_ICON =
            ITEMS.registerItem("jar_label_frame_rare_icon", Item::new);
    public static final DeferredItem<Item> JAR_LABEL_FRAME_PRECIOUS_ICON =
            ITEMS.registerItem("jar_label_frame_precious_icon", Item::new);
    public static final DeferredItem<Item> THE_HERMETICA_ICON =
            ITEMS.registerItem("the_hermetica_icon", Item::new);

    public static final DeferredItem<Item> SALT_ICON =
            ITEMS.registerItem("salt_icon", Item::new);


    public static final DeferredItem<Item> GEMS_ABUNDANT_ICON = ITEMS.registerItem("gems_abundant_icon", Item::new);
    public static final DeferredItem<Item> GEMS_COMMON_ICON = ITEMS.registerItem("gems_common_icon", Item::new);
    public static final DeferredItem<Item> GEMS_RARE_ICON = ITEMS.registerItem("gems_rare_icon", Item::new);
    public static final DeferredItem<Item> GEMS_PRECIOUS_ICON = ITEMS.registerItem("gems_precious_icon", Item::new);

    public static final DeferredItem<Item> METALS_ABUNDANT_ICON = ITEMS.registerItem("metals_abundant_icon", Item::new);
    public static final DeferredItem<Item> METALS_COMMON_ICON = ITEMS.registerItem("metals_common_icon", Item::new);
    public static final DeferredItem<Item> METALS_RARE_ICON = ITEMS.registerItem("metals_rare_icon", Item::new);
    public static final DeferredItem<Item> METALS_PRECIOUS_ICON = ITEMS.registerItem("metals_precious_icon", Item::new);

    public static final DeferredItem<Item> OTHER_MINERALS_ABUNDANT_ICON = ITEMS.registerItem("other_minerals_abundant_icon", Item::new);
    public static final DeferredItem<Item> OTHER_MINERALS_COMMON_ICON = ITEMS.registerItem("other_minerals_common_icon", Item::new);
    public static final DeferredItem<Item> OTHER_MINERALS_RARE_ICON = ITEMS.registerItem("other_minerals_rare_icon", Item::new);
    public static final DeferredItem<Item> OTHER_MINERALS_PRECIOUS_ICON = ITEMS.registerItem("other_minerals_precious_icon", Item::new);
    //Divination rods
    public static final DeferredItem<DivinationRodItem> DIVINATION_ROD_T1 =
            ITEMS.registerItem("divination_rod_t1", p -> new DivinationRodItem(
                    p.stacksTo(1).durability(1),
                    ToolMaterial.STONE, BlockTagRegistry.DIVINATION_ROD_T1_ALLOWED_BLOCKS, BlockTagRegistry.DIVINATION_ROD_T1_DISALLOWED_BLOCKS,
                    96, 40, 8, true));

    public static final DeferredItem<DivinationRodItem> DIVINATION_ROD_T2 =
            ITEMS.registerItem("divination_rod_t2", p -> new DivinationRodItem(
                    p.stacksTo(1).durability(1),
                    ToolMaterial.IRON, BlockTagRegistry.DIVINATION_ROD_T2_ALLOWED_BLOCKS, BlockTagRegistry.DIVINATION_ROD_T2_DISALLOWED_BLOCKS,
                    96, 40, 16, true));
    public static final DeferredItem<DivinationRodItem> DIVINATION_ROD_T3 =
            ITEMS.registerItem("divination_rod_t3", p -> new DivinationRodItem(
                    p.stacksTo(1).durability(1),
                    ToolMaterial.DIAMOND, BlockTagRegistry.DIVINATION_ROD_T3_ALLOWED_BLOCKS, BlockTagRegistry.DIVINATION_ROD_T3_DISALLOWED_BLOCKS,
                    96, 40, 32, true));
    public static final DeferredItem<DivinationRodItem> DIVINATION_ROD_T4 =

            ITEMS.registerItem("divination_rod_t4", p -> new DivinationRodItem(
                    p.stacksTo(1).durability(1),
                    ToolMaterial.NETHERITE, BlockTagRegistry.DIVINATION_ROD_T4_ALLOWED_BLOCKS, BlockTagRegistry.DIVINATION_ROD_T4_DISALLOWED_BLOCKS,
                    96, 40, 128, true));

    public static final DeferredItem<DivinationRodItem> SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT =
            ITEMS.registerItem("sulfur_attuned_divination_rod_abundant", p -> new DivinationRodItem(
                    p.stacksTo(1).durability(1),
                    ToolMaterial.STONE, BlockTagRegistry.DIVINATION_ROD_T1_ALLOWED_BLOCKS, BlockTagRegistry.DIVINATION_ROD_T1_DISALLOWED_BLOCKS,
                    96, 40, 16, false));

    public static final DeferredItem<DivinationRodItem> SULFUR_ATTUNED_DIVINATION_ROD_COMMON =
            ITEMS.registerItem("sulfur_attuned_divination_rod_common", p -> new DivinationRodItem(
                    p.stacksTo(1).durability(1),
                    ToolMaterial.STONE, BlockTagRegistry.DIVINATION_ROD_T1_ALLOWED_BLOCKS, BlockTagRegistry.DIVINATION_ROD_T1_DISALLOWED_BLOCKS,
                    96, 40, 16, false));

    public static final DeferredItem<DivinationRodItem> SULFUR_ATTUNED_DIVINATION_ROD_RARE =
            ITEMS.registerItem("sulfur_attuned_divination_rod_rare", p -> new DivinationRodItem(
                    p.stacksTo(1).durability(1),
                    ToolMaterial.STONE, BlockTagRegistry.DIVINATION_ROD_T2_ALLOWED_BLOCKS, BlockTagRegistry.DIVINATION_ROD_T2_DISALLOWED_BLOCKS,
                    96, 40, 32, false));

    public static final DeferredItem<DivinationRodItem> SULFUR_ATTUNED_DIVINATION_ROD_PRECIOUS =
            ITEMS.registerItem("sulfur_attuned_divination_rod_precious", p -> new DivinationRodItem(
                    p.stacksTo(1).durability(1),
                    ToolMaterial.STONE, BlockTagRegistry.DIVINATION_ROD_T3_ALLOWED_BLOCKS, BlockTagRegistry.DIVINATION_ROD_T3_DISALLOWED_BLOCKS,
                    96, 40, 32, false));

    public static final DeferredItem<DivinationRodItem> AMETHYST_DIVINATION_ROD =
            ITEMS.registerItem("amethyst_divination_rod", p -> new DivinationRodItem(
                    p.stacksTo(1).durability(1),
                    ToolMaterial.STONE, BlockTagRegistry.DIVINATION_ROD_T1_ALLOWED_BLOCKS, BlockTagRegistry.DIVINATION_ROD_T1_DISALLOWED_BLOCKS,
                    96, 40, 16, false));

    //Other Tools
    public static final DeferredItem<TheHermeticaItem> THE_HERMETICA =
            ITEMS.registerItem("the_hermetica", TheHermeticaItem::new);

    public static final DeferredItem<BlockItem> PULLEY =
            ITEMS.registerItem("pulley", p -> new PulleyBlockItem(BlockRegistry.PULLEY.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> AXLE =
            ITEMS.registerItem("axle", p -> new AxleBlockItem(BlockRegistry.AXLE.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> GEARBOX =
            ITEMS.registerItem("gearbox", p -> new BlockItem(BlockRegistry.GEARBOX.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<Item> DRIVE_BELT =
            ITEMS.registerItem("drive_belt", DriveBeltItem::new);

    public static final DeferredItem<Item> COPPER_WIRE =
            ITEMS.registerItem("copper_wire", p -> new WireItem(p, 32));

    public static final DeferredItem<MercurialWandItem> MERCURIAL_WAND =
            ITEMS.registerItem("mercurial_wand", MercurialWandItem::new);

    public static final DeferredItem<Item> LIST_FILTER = ITEMS.registerItem("list_filter", p -> new ListFilterItem(p, FilterUiStyles.THEURGY_LIST));
    public static final DeferredItem<Item> ATTRIBUTE_FILTER = ITEMS.registerItem("attribute_filter", p -> new AttributeFilterItem(p, FilterUiStyles.THEURGY_ATTRIBUTE));

    //Buckets
    public static final DeferredItem<Item> SAL_AMMONIAC_BUCKET =
            ITEMS.registerItem("sal_ammoniac_bucket", p -> new BucketItem(
                    FluidRegistry.SAL_AMMONIAC.get(), p.craftRemainder(Items.BUCKET).stacksTo(1))
            );

    //Ingredients
    public static final DeferredItem<Item> MERCURY_SHARD =
            ITEMS.registerItem("mercury_shard", Item::new);
    public static final DeferredItem<Item> MERCURY_CRYSTAL =
            ITEMS.registerItem("mercury_crystal", Item::new);
    public static final DeferredItem<Item> SAL_AMMONIAC_CRYSTAL =
            ITEMS.registerItem("sal_ammoniac_crystal", Item::new);
    public static final DeferredItem<Item> PURIFIED_GOLD =
            ITEMS.registerItem("purified_gold", Item::new);
    public static final DeferredItem<Item> FERMENTATION_STARTER =
            ITEMS.registerItem("fermentation_starter", Item::new);

    public static final DeferredItem<Item> CRYSTALLIZED_WATER =
            ITEMS.registerItem("crystallized_water", Item::new);
    public static final DeferredItem<Item> CRYSTALLIZED_LAVA =
            ITEMS.registerItem("crystallized_lava", Item::new);

    //Metals
    public static final DeferredItem<Item> RAW_ZINC =
            ITEMS.registerItem("raw_zinc", Item::new);
    public static final DeferredItem<Item> ZINC_INGOT =
            ITEMS.registerItem("zinc_ingot", Item::new);
    public static final DeferredItem<Item> ZINC_NUGGET =
            ITEMS.registerItem("zinc_nugget", Item::new);
    public static final DeferredItem<Item> BRASS_INGOT =
            ITEMS.registerItem("brass_ingot", Item::new);
    public static final DeferredItem<Item> BRASS_NUGGET =
            ITEMS.registerItem("brass_nugget", Item::new);

    //Blocks
    public static final DeferredItem<BlockItem> ZINC_ORE =
            ITEMS.registerItem("zinc_ore", p -> new BlockItem(BlockRegistry.ZINC_ORE.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> DEEPSLATE_ZINC_ORE =
            ITEMS.registerItem("deepslate_zinc_ore", p -> new BlockItem(BlockRegistry.DEEPSLATE_ZINC_ORE.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> ZINC_BLOCK =
            ITEMS.registerItem("zinc_block", p -> new BlockItem(BlockRegistry.ZINC_BLOCK.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> RAW_ZINC_BLOCK =
            ITEMS.registerItem("raw_zinc_block", p -> new BlockItem(BlockRegistry.RAW_ZINC_BLOCK.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> BRASS_BLOCK =
            ITEMS.registerItem("brass_block", p -> new BlockItem(BlockRegistry.BRASS_BLOCK.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> BRASS_PIPE =
            ITEMS.registerItem("brass_pipe", p -> new BlockItem(BlockRegistry.BRASS_PIPE.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> HEATER =
            ITEMS.registerItem("heater", p -> ApparatusGeoBlockItem.simple(BlockRegistry.HEATER.get(), p.useBlockDescriptionPrefix(), "heater"));
    public static final DeferredItem<BlockItem> MERCURIAL_HEATER =
            ITEMS.registerItem("mercurial_heater", p -> ApparatusGeoBlockItem.simple(BlockRegistry.MERCURIAL_HEATER.get(), p.useBlockDescriptionPrefix(), "mercurial_heater"));
    public static final DeferredItem<BlockItem> CALCINATION_KILN =
            ITEMS.registerItem("calcination_kiln", p -> ApparatusGeoBlockItem.simple(BlockRegistry.CALCINATION_KILN.get(), p.useBlockDescriptionPrefix(), "calcination_kiln"));
    public static final DeferredItem<BlockItem> CRUCIBLE =
            ITEMS.registerItem("crucible", p -> ApparatusGeoBlockItem.simple(BlockRegistry.CRUCIBLE.get(), p.useBlockDescriptionPrefix(), "crucible"));
    public static final DeferredItem<BlockItem> TANK =
            ITEMS.registerItem("tank", p -> ApparatusGeoBlockItem.withGlass(BlockRegistry.TANK.get(), p.useBlockDescriptionPrefix(), "tank"));
    public static final DeferredItem<BlockItem> COLLECTOR =
            ITEMS.registerItem("collector", p -> ApparatusGeoBlockItem.simple(BlockRegistry.COLLECTOR.get(), p.useBlockDescriptionPrefix(), "collector"));
    public static final DeferredItem<BlockItem> CRYSTALLIZER =
            ITEMS.registerItem("crystallizer", p -> new ApparatusGeoBlockItem(
                    BlockRegistry.CRYSTALLIZER.get(),
                    p.useBlockDescriptionPrefix(),
                    () -> ApparatusGeoModel.staticModel("crystallizer"),
                    false,
                    false));
    public static final DeferredItem<BlockItem> STEAM_ENGINE =
            ITEMS.registerItem("steam_engine", p -> ApparatusGeoBlockItem.simple(BlockRegistry.STEAM_ENGINE.get(), p.useBlockDescriptionPrefix(), "steam_engine"));
    public static final DeferredItem<BlockItem> MERCURIAL_ENGINE =
            ITEMS.registerItem("mercurial_engine", p -> ApparatusGeoBlockItem.glowing(BlockRegistry.MERCURIAL_ENGINE.get(), p.useBlockDescriptionPrefix(), "mercurial_engine"));
    public static final DeferredItem<BlockItem> MERCURIAL_ENGINE_PEDESTAL =
            ITEMS.registerItem("mercurial_engine_pedestal", p -> new ApparatusGeoBlockItem(
                    BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get(),
                    p.useBlockDescriptionPrefix(),
                    () -> ApparatusGeoModel.staticModel("mercurial_engine_pedestal"),
                    false,
                    false,
                    1.0F,
                    Set.of("flux_port_east", "flux_port_west"),
                    null));
    public static final DeferredItem<BlockItem> BELLOWS =
            ITEMS.registerItem("bellows", p -> ApparatusGeoBlockItem.simple(BlockRegistry.BELLOWS.get(), p.useBlockDescriptionPrefix(), "bellows"));
    public static final DeferredItem<BlockItem> GRINDER =
            ITEMS.registerItem("grinder", p -> ApparatusGeoBlockItem.simple(BlockRegistry.GRINDER.get(), p.useBlockDescriptionPrefix(), "grinder"));
    public static final DeferredItem<BlockItem> HAND_CRANK =
            ITEMS.registerItem("hand_crank", p -> new HandCrankBlockItem(BlockRegistry.HAND_CRANK.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> PUMP =
            ITEMS.registerItem("pump", p -> new PumpBlockItem(BlockRegistry.PUMP.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> BOILER =
            ITEMS.registerItem("boiler", p -> new ApparatusGeoBlockItem(
                    BlockRegistry.BOILER.get(),
                    p.useBlockDescriptionPrefix(),
                    () -> ApparatusGeoModel.single("boiler"),
                    false,
                    false,
                    1.0F,
                    r -> r.withRenderLayer(new BoilerGaugeLayer<>(r))
            ));
    public static final DeferredItem<BlockItem> DISTILLATION_CHAMBER =
            ITEMS.registerItem("distillation_chamber", p -> ApparatusGeoBlockItem.simple(BlockRegistry.DISTILLATION_CHAMBER.get(), p.useBlockDescriptionPrefix(), "distillation_chamber"));
    public static final DeferredItem<BlockItem> CENTRIFUGE_MOTOR =
            ITEMS.registerItem("centrifuge_motor", p -> ApparatusGeoBlockItem.simple(BlockRegistry.CENTRIFUGE_MOTOR.get(), p.useBlockDescriptionPrefix(), "centrifuge_motor"));
    public static final DeferredItem<BlockItem> CENTRIFUGE_CHAMBER =
            ITEMS.registerItem("centrifuge_chamber", p -> ApparatusGeoBlockItem.simple(BlockRegistry.CENTRIFUGE_CHAMBER.get(), p.useBlockDescriptionPrefix(), "centrifuge_chamber"));
    public static final DeferredItem<BlockItem> CENTRIFUGE_CAP =
            ITEMS.registerItem("centrifuge_cap", p -> ApparatusGeoBlockItem.simple(BlockRegistry.CENTRIFUGE_CAP.get(), p.useBlockDescriptionPrefix(), "centrifuge_cap"));
    public static final DeferredItem<BlockItem> MACERATION_VESSEL =
            ITEMS.registerItem("maceration_vessel", p -> ApparatusGeoBlockItem.simple(BlockRegistry.MACERATION_VESSEL.get(), p.useBlockDescriptionPrefix(), "maceration_vessel"));
    public static final DeferredItem<BlockItem> PELICAN_VESSEL =
            ITEMS.registerItem("pelican_vessel", p -> ApparatusGeoBlockItem.withGlass(
                    BlockRegistry.PELICAN_VESSEL.get(), p.useBlockDescriptionPrefix(), "pelican_vessel"));
    public static final DeferredItem<BlockItem> PELICAN_SIPHON =
            ITEMS.registerItem("pelican_siphon", p -> ApparatusGeoBlockItem.withGlass(
                    BlockRegistry.PELICAN_SIPHON.get(), p.useBlockDescriptionPrefix(), "pelican_siphon"));
    public static final DeferredItem<BlockItem> SAL_AMMONIAC_ACCUMULATOR =
            ITEMS.registerItem("sal_ammoniac_accumulator", p -> ApparatusGeoBlockItem.withGlass(
                    BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get(), p.useBlockDescriptionPrefix(), "sal_ammoniac_accumulator"));
    public static final DeferredItem<BlockItem> SAL_AMMONIAC_CONDENSER =
            ITEMS.registerItem("sal_ammoniac_condenser", p -> ApparatusGeoBlockItem.withGlass(
                    BlockRegistry.SAL_AMMONIAC_CONDENSER.get(), p.useBlockDescriptionPrefix(), "sal_ammoniac_condenser"));
    public static final DeferredItem<BlockItem> INCUBATION_PEDESTAL =
            ITEMS.registerItem("incubation_pedestal", p -> ApparatusGeoBlockItem.withGlassSharedTexture(
                    BlockRegistry.INCUBATION_PEDESTAL.get(), p.useBlockDescriptionPrefix(), "incubation_pedestal",
                    "incubation_chamber", "incubation_chamber_active", Theurgy.loc("textures/block/incubation_chamber_glass.png")));
    public static final DeferredItem<BlockItem> INCUBATION_CHAMBER =
            ITEMS.registerItem("incubation_chamber", p -> ApparatusGeoBlockItem.withGlass(
                    BlockRegistry.INCUBATION_CHAMBER.get(), p.useBlockDescriptionPrefix(), "incubation_chamber"));
    public static final DeferredItem<BlockItem> DIVINATION_CRADLE =
            ITEMS.registerItem("divination_cradle", p -> ApparatusGeoBlockItem.withGlass(
                    BlockRegistry.DIVINATION_CRADLE.get(), p.useBlockDescriptionPrefix(), "divination_cradle"));
    public static final DeferredItem<BlockItem> DIGESTION_VESSEL =
            ITEMS.registerItem("digestion_vessel", p -> ApparatusGeoBlockItem.withGlass(
                    BlockRegistry.DIGESTION_VESSEL.get(), p.useBlockDescriptionPrefix(), "digestion_vessel"));
    public static final DeferredItem<BlockItem> FERMENTER =
            ITEMS.registerItem("fermenter", p -> ApparatusGeoBlockItem.withGlassAndHiddenBones(
                    BlockRegistry.FERMENTER.get(), p.useBlockDescriptionPrefix(), "fermenter", Set.of("bubbles")));
    public static final DeferredItem<BlockItem> ALUDEL =
            ITEMS.registerItem("aludel", p -> ApparatusGeoBlockItem.withGlassAndHiddenBones(
                    BlockRegistry.ALUDEL.get(), p.useBlockDescriptionPrefix(), "aludel",
                    Set.of("mercury", "vapour_1", "vapour_2", "vapour_3", "vapour_4", "vapour_5", "vapour_6")));
    public static final DeferredItem<BlockItem> EXCITATION_COIL =
            ITEMS.registerItem("excitation_coil", p -> new ApparatusGeoBlockItem(
                    BlockRegistry.EXCITATION_COIL.get(), p.useBlockDescriptionPrefix(),
                    () -> ApparatusGeoModel.single("excitation_coil"), false, false, 1.0F,
                    Set.of("shard", "pipe_flange_east", "pipe_flange_west", "pipe_flange_south"), null));
    public static final DeferredItem<BlockItem> REFORMATION_STILL =
            ITEMS.registerItem("reformation_still", p -> ApparatusGeoBlockItem.withGlassAndHiddenBones(
                    BlockRegistry.REFORMATION_STILL.get(), p.useBlockDescriptionPrefix(), "reformation_still",
                    Set.of("liquid")));
    public static final DeferredItem<Item> FERMENTED_MATTER =
            ITEMS.registerItem("fermented_matter", Item::new);
    public static final DeferredItem<BlockItem> SALT_VESSEL =
            ITEMS.registerItem("salt_vessel", p -> ApparatusGeoBlockItem.withGlass(
                    BlockRegistry.SALT_VESSEL.get(), p.useBlockDescriptionPrefix(), "salt_vessel"));
    public static final DeferredItem<BlockItem> MERCURY_VESSEL =
            ITEMS.registerItem("mercury_vessel", p -> ApparatusGeoBlockItem.withGlass(
                    BlockRegistry.MERCURY_VESSEL.get(), p.useBlockDescriptionPrefix(), "mercury_vessel"));
    public static final DeferredItem<BlockItem> SULFUR_VESSEL =
            ITEMS.registerItem("sulfur_vessel", p -> ApparatusGeoBlockItem.withGlass(
                    BlockRegistry.SULFUR_VESSEL.get(), p.useBlockDescriptionPrefix(), "sulfur_vessel"));
    public static final DeferredItem<BlockItem> SULFUR_REGULATOR =
            ITEMS.registerItem("sulfur_regulator", p -> ApparatusGeoBlockItem.simple(
                    BlockRegistry.SULFUR_REGULATOR.get(), p.useBlockDescriptionPrefix(), "sulfur_regulator"));
    public static final DeferredItem<BlockItem> COAGULATION_MOLD =
            ITEMS.registerItem("coagulation_mold", p -> ApparatusGeoBlockItem.simple(
                    BlockRegistry.COAGULATION_MOLD.get(), p.useBlockDescriptionPrefix(), "coagulation_mold"));
    public static final DeferredItem<BlockItem> FLUX_COIL =
            ITEMS.registerItem("flux_coil", p -> ApparatusGeoBlockItem.simple(
                    BlockRegistry.FLUX_COIL.get(), p.useBlockDescriptionPrefix(), "flux_coil"));

    public static final DeferredItem<BlockItem> SAL_AMMONIAC_ORE =
            ITEMS.registerItem("sal_ammoniac_ore", p -> new BlockItem(BlockRegistry.SAL_AMMONIAC_ORE.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> DEEPSLATE_SAL_AMMONIAC_ORE =
            ITEMS.registerItem("deepslate_sal_ammoniac_ore", p -> new BlockItem(BlockRegistry.DEEPSLATE_SAL_AMMONIAC_ORE.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> CALCINATION_OVEN =
            ITEMS.registerItem("calcination_oven", p -> new CalcinationOvenBlockItem(BlockRegistry.CALCINATION_OVEN.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> PYROMANTIC_BRAZIER =
            ITEMS.registerItem("pyromantic_brazier", p -> new BlockItem(BlockRegistry.PYROMANTIC_BRAZIER.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> LIQUEFACTION_CAULDRON =
            ITEMS.registerItem("liquefaction_cauldron", p -> new BlockItem(BlockRegistry.LIQUEFACTION_CAULDRON.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> DISTILLER =
            ITEMS.registerItem("distiller", p -> new DistillerBlockItem(BlockRegistry.DISTILLER.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> INCUBATOR =
            ITEMS.registerItem("incubator", p -> new BlockItem(BlockRegistry.INCUBATOR.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> INCUBATOR_MERCURY_VESSEL =
            ITEMS.registerItem("incubator_mercury_vessel", p -> new IncubatorMercuryVesselBlockItem(BlockRegistry.INCUBATOR_MERCURY_VESSEL.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> INCUBATOR_SALT_VESSEL =
            ITEMS.registerItem("incubator_salt_vessel", p -> new IncubatorSaltVesselBlockItem(BlockRegistry.INCUBATOR_SALT_VESSEL.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> INCUBATOR_SULFUR_VESSEL =
            ITEMS.registerItem("incubator_sulfur_vessel", p -> new IncubatorSulfurVesselBlockItem(BlockRegistry.INCUBATOR_SULFUR_VESSEL.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> LOGISTICS_NEXUS =
            ITEMS.registerItem("logistics_nexus", p -> new LogisticsNexusBlockItem(BlockRegistry.LOGISTICS_NEXUS.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<MercuryCatalystBlockItem> MERCURY_CATALYST =
            ITEMS.registerItem("mercury_catalyst", p -> new MercuryCatalystBlockItem(BlockRegistry.MERCURY_CATALYST.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<MercuryCapacitorBlockItem> MERCURY_CAPACITOR =
            ITEMS.registerItem("mercury_capacitor", p -> new MercuryCapacitorBlockItem(BlockRegistry.MERCURY_CAPACITOR.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<MercuryFluxBatteryBlockItem> MERCURY_FLUX_BATTERY =
            ITEMS.registerItem("mercury_flux_battery", p -> new MercuryFluxBatteryBlockItem(BlockRegistry.MERCURY_FLUX_BATTERY.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<CaloricFluxEmitterBlockItem> CALORIC_FLUX_EMITTER =
            ITEMS.registerItem("caloric_flux_emitter", p -> new CaloricFluxEmitterBlockItem(BlockRegistry.CALORIC_FLUX_EMITTER.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<SulfuricFluxEmitterBlockItem> SULFURIC_FLUX_EMITTER =
            ITEMS.registerItem("sulfuric_flux_emitter", p -> new SulfuricFluxEmitterBlockItem(BlockRegistry.SULFURIC_FLUX_EMITTER.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<MercuryFluxTransmitterBlockItem> MERCURY_FLUX_TRANSMITTER =
            ITEMS.registerItem("mercury_flux_transmitter", p -> new MercuryFluxTransmitterBlockItem(BlockRegistry.MERCURY_FLUX_TRANSMITTER.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<MercuryFluxRelayBlockItem> MERCURY_FLUX_RELAY =
            ITEMS.registerItem("mercury_flux_relay", p -> new MercuryFluxRelayBlockItem(BlockRegistry.MERCURY_FLUX_RELAY.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<MercuryFluxReceiverBlockItem> MERCURY_FLUX_RECEIVER =
            ITEMS.registerItem("mercury_flux_receiver", p -> new MercuryFluxReceiverBlockItem(BlockRegistry.MERCURY_FLUX_RECEIVER.get(), p.useBlockDescriptionPrefix()));

    /**
     * Legacy mercury flux emitter item kept for existing worlds and the creative tab.
     *
     * @deprecated Use {@link MercuryFluxTransmitterBlockItem} with a Mercury Flux Receiver instead. Will be removed in
     * a future version.
     */
    @Deprecated(forRemoval = true)
    public static final DeferredItem<MercuryFluxEmitterBlockItem> MERCURY_FLUX_EMITTER =
            ITEMS.registerItem("mercury_flux_emitter", p -> new MercuryFluxEmitterBlockItem(BlockRegistry.MERCURY_FLUX_EMITTER.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> REFORMATION_SOURCE_PEDESTAL =
            ITEMS.registerItem("reformation_source_pedestal", p -> new BlockItem(BlockRegistry.REFORMATION_SOURCE_PEDESTAL.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> REFORMATION_TARGET_PEDESTAL =
            ITEMS.registerItem("reformation_target_pedestal", p -> new BlockItem(BlockRegistry.REFORMATION_TARGET_PEDESTAL.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> REFORMATION_RESULT_PEDESTAL =
            ITEMS.registerItem("reformation_result_pedestal", p -> new BlockItem(BlockRegistry.REFORMATION_RESULT_PEDESTAL.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> FERMENTATION_VAT =
            ITEMS.registerItem("fermentation_vat", p -> new BlockItem(BlockRegistry.FERMENTATION_VAT.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> DIGESTION_VAT =
            ITEMS.registerItem("digestion_vat", p -> new BlockItem(BlockRegistry.DIGESTION_VAT.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> LOGISTICS_CONNECTION_NODE =
            ITEMS.registerItem(BlockRegistry.LOGISTICS_CONNECTION_NODE.getId().getPath(),
                    p -> ApparatusGeoBlockItem.simple(BlockRegistry.LOGISTICS_CONNECTION_NODE.get(),
                            p.useBlockDescriptionPrefix(), "logistics_connector_node"));

    public static final DeferredItem<BlockItem> LOGISTICS_ITEM_CONNECTOR =
            ITEMS.registerItem(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.getId().getPath(), p -> new LogisticsItemConnectorBlockItem(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> LOGISTICS_FLUID_CONNECTOR =
            ITEMS.registerItem(BlockRegistry.LOGISTICS_FLUID_CONNECTOR.getId().getPath(), p -> new LogisticsFluidConnectorBlockItem(BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> LOGISTICS_MERCURY_FLUX_CONNECTOR =
            ITEMS.registerItem(BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.getId().getPath(),
                    p -> new ApparatusGeoBlockItem(
                            BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get(),
                            p.useBlockDescriptionPrefix(),
                            () -> ApparatusGeoModel.activeTexture("logistics_mercury_flux_connector", "logistics_mercury_flux_connector_active"),
                            false, false, 1.0F,
                            Set.of(LogisticsConnectorBandTintLayer.BAND_BONE),
                            renderer -> {
                                renderer.withRenderLayer(new LogisticsConnectorBandTintLayer<>(renderer,
                                        state -> LogisticsColours.UNCOLOURED_TINT));
                                renderer.withRenderLayer(new LogisticsConnectorInactiveCrystalLayer<>(renderer));
                            }));

    public static final DeferredItem<BlockItem> LOGISTICS_CAPABILITY_PROBE =
            ITEMS.registerItem(BlockRegistry.LOGISTICS_CAPABILITY_PROBE.getId().getPath(), p -> new BlockItem(BlockRegistry.LOGISTICS_CAPABILITY_PROBE.get(), p.useBlockDescriptionPrefix()));

    public static final DeferredItem<BlockItem> LOGISTICS_CAPABILITY_PROXY =
            ITEMS.registerItem(BlockRegistry.LOGISTICS_CAPABILITY_PROXY.getId().getPath(), p -> new BlockItem(BlockRegistry.LOGISTICS_CAPABILITY_PROXY.get(), p.useBlockDescriptionPrefix()));

    //Principle salts (multiblock alchemy)
    public static final DeferredItem<PrincipleSaltItem> VEGETAL_SALT =
            ITEMS.registerItem("vegetal_salt", p -> new PrincipleSaltItem(p, SaltDomain.VEGETAL));
    public static final DeferredItem<PrincipleSaltItem> ANIMUS_SALT =
            ITEMS.registerItem("animus_salt", p -> new PrincipleSaltItem(p, SaltDomain.ANIMUS));
    public static final DeferredItem<PrincipleSaltItem> STRATA_SALT =
            ITEMS.registerItem("strata_salt", p -> new PrincipleSaltItem(p, SaltDomain.STRATA));
    public static final DeferredItem<PrincipleSaltItem> METALLIC_SALT =
            ITEMS.registerItem("metallic_salt", p -> new PrincipleSaltItem(p, SaltDomain.METALLIC));
    public static final DeferredItem<PrincipleSaltItem> CRYSTALLINE_SALT =
            ITEMS.registerItem("crystalline_salt", p -> new PrincipleSaltItem(p, SaltDomain.CRYSTALLINE));
    public static final DeferredItem<PrincipleSaltItem> AETHERIC_SALT =
            ITEMS.registerItem("aetheric_salt", p -> new PrincipleSaltItem(p, SaltDomain.AETHERIC));

    //Principle sulfurs (wheel order)
    public static final DeferredItem<PrincipleSulfurItem> FERMENTATIVE_SULFUR =
            ITEMS.registerItem("fermentative_sulfur", p -> new PrincipleSulfurItem(p, SulfurAspect.FERMENTATIVE));
    public static final DeferredItem<PrincipleSulfurItem> CALORIC_SULFUR =
            ITEMS.registerItem("caloric_sulfur", p -> new PrincipleSulfurItem(p, SulfurAspect.CALORIC));
    public static final DeferredItem<PrincipleSulfurItem> SOLAR_SULFUR =
            ITEMS.registerItem("solar_sulfur", p -> new PrincipleSulfurItem(p, SulfurAspect.SOLAR));
    public static final DeferredItem<PrincipleSulfurItem> FIXATIVE_SULFUR =
            ITEMS.registerItem("fixative_sulfur", p -> new PrincipleSulfurItem(p, SulfurAspect.FIXATIVE));
    public static final DeferredItem<PrincipleSulfurItem> VITREOUS_SULFUR =
            ITEMS.registerItem("vitreous_sulfur", p -> new PrincipleSulfurItem(p, SulfurAspect.VITREOUS));
    public static final DeferredItem<PrincipleSulfurItem> UMBRAL_SULFUR =
            ITEMS.registerItem("umbral_sulfur", p -> new PrincipleSulfurItem(p, SulfurAspect.UMBRAL));

    //Principle mercuries (ordered purity tiers)
    public static final DeferredItem<PrincipleMercuryItem> CRUDE_MERCURY =
            ITEMS.registerItem("crude_mercury", p -> new PrincipleMercuryItem(p, MercuryTier.CRUDE));
    public static final DeferredItem<PrincipleMercuryItem> REFINED_MERCURY =
            ITEMS.registerItem("refined_mercury", p -> new PrincipleMercuryItem(p, MercuryTier.REFINED));
    public static final DeferredItem<PrincipleMercuryItem> SUBLIMATED_MERCURY =
            ITEMS.registerItem("sublimated_mercury", p -> new PrincipleMercuryItem(p, MercuryTier.SUBLIMATED));

    // Principle selectors (inventory items show a sample salt/mercury icon on their panel)
    public static final DeferredItem<BlockItem> SALT_SELECTOR =
            ITEMS.registerItem("salt_selector", p -> ApparatusGeoBlockItem.selector(
                    BlockRegistry.SALT_SELECTOR.get(), p.useBlockDescriptionPrefix(), "selector", VEGETAL_SALT.get()));
    public static final DeferredItem<BlockItem> MERCURY_SELECTOR =
            ITEMS.registerItem("mercury_selector", p -> ApparatusGeoBlockItem.selector(
                    BlockRegistry.MERCURY_SELECTOR.get(), p.useBlockDescriptionPrefix(), "selector", CRUDE_MERCURY.get()));
}
