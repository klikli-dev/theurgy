// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.item.divinationrod.DivinationRodItem;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.ItemTagRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public class ShapedRecipeProvider extends JsonRecipeProvider {

    public ShapedRecipeProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider, Theurgy.MODID, "crafting/shaped");
    }

    @Override
    public void buildRecipes(BiConsumer<Identifier, JsonObject> recipeConsumer) {
        //Zinc and brass storage blocks and nugget compression
        this.makeRecipe("zinc_block", new ShapedRecipeBuilder(
                ItemRegistry.ZINC_BLOCK.get(), 1)
                .pattern("CCC")
                .pattern("CCC")
                .pattern("CCC")
                .define('C', ItemTagRegistry.INGOTS_ZINC)
        );
        this.makeRecipe("raw_zinc_block", new ShapedRecipeBuilder(
                ItemRegistry.RAW_ZINC_BLOCK.get(), 1)
                .pattern("CCC")
                .pattern("CCC")
                .pattern("CCC")
                .define('C', ItemTagRegistry.RAW_MATERIALS_ZINC)
        );
        this.makeRecipe("brass_block", new ShapedRecipeBuilder(
                ItemRegistry.BRASS_BLOCK.get(), 1)
                .pattern("CCC")
                .pattern("CCC")
                .pattern("CCC")
                .define('C', ItemRegistry.BRASS_INGOT.get())
        );
        this.makeRecipe("zinc_ingot_from_nuggets", new ShapedRecipeBuilder(
                ItemRegistry.ZINC_INGOT.get(), 1)
                .pattern("NNN")
                .pattern("NNN")
                .pattern("NNN")
                .define('N', ItemTagRegistry.NUGGETS_ZINC)
        );
        this.makeRecipe("brass_ingot_from_nuggets", new ShapedRecipeBuilder(
                ItemRegistry.BRASS_INGOT.get(), 1)
                .pattern("NNN")
                .pattern("NNN")
                .pattern("NNN")
                .define('N', ItemRegistry.BRASS_NUGGET.get())
        );

        //Brass pipes: three brass ingots in a row make eight pipes
        this.makeRecipe("brass_pipe", new ShapedRecipeBuilder(
                ItemRegistry.BRASS_PIPE.get(), 8)
                .pattern("CCC")
                .define('C', ItemRegistry.BRASS_INGOT.get())
        );

        //Calcination apparatus parts: early game, brass, bricks, glass, iron and copper
        this.makeRecipe("heater", new ShapedRecipeBuilder(
                ItemRegistry.HEATER.get(), 1)
                .pattern("IBI")
                .pattern("BFB")
                .pattern("IBI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('F', Items.FURNACE)
        );
        this.makeRecipe("mercurial_heater", new ShapedRecipeBuilder(
                ItemRegistry.MERCURIAL_HEATER.get(), 1)
                .pattern("IBI")
                .pattern("CMC")
                .pattern("IBI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('M', ItemRegistry.MERCURY_CRYSTAL.get())
        );
        this.makeRecipe("calcination_kiln", new ShapedRecipeBuilder(
                ItemRegistry.CALCINATION_KILN.get(), 1)
                .pattern("BBB")
                .pattern("BAB")
                .pattern("BBB")
                .define('B', Items.BRICK)
                .define('A', ItemRegistry.BRASS_INGOT.get())
        );
        this.makeRecipe("crystallizer", new ShapedRecipeBuilder(
                ItemRegistry.CRYSTALLIZER.get(), 1)
                .pattern("CGC")
                .pattern("GBG")
                .pattern("CGC")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('B', ItemRegistry.BRASS_INGOT.get())
        );
        this.makeRecipe("tank", new ShapedRecipeBuilder(
                ItemRegistry.TANK.get(), 1)
                .pattern("GBG")
                .pattern("G G")
                .pattern("GBG")
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('B', ItemRegistry.BRASS_INGOT.get())
        );
        this.makeRecipe("steam_engine", new ShapedRecipeBuilder(
                ItemRegistry.STEAM_ENGINE.get(), 1)
                .pattern("IBI")
                .pattern("CBC")
                .pattern("IBI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
        );
        this.makeRecipe("mercurial_engine", new ShapedRecipeBuilder(
                ItemRegistry.MERCURIAL_ENGINE.get(), 1)
                .pattern("GMG")
                .pattern("BCB")
                .pattern("GBG")
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('M', ItemRegistry.MERCURY_CRYSTAL.get())
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
        );
        this.makeRecipe("mercurial_engine_pedestal", new ShapedRecipeBuilder(
                ItemRegistry.MERCURIAL_ENGINE_PEDESTAL.get(), 1)
                .pattern("BCB")
                .pattern("IBI")
                .pattern("SSS")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Items.STONE)
        );
        this.makeRecipe("boiler", new ShapedRecipeBuilder(
                ItemRegistry.BOILER.get(), 1)
                .pattern("CBC")
                .pattern("BFB")
                .pattern("CBC")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('F', Items.FURNACE)
        );
        this.makeRecipe("bellows", new ShapedRecipeBuilder(
                ItemRegistry.BELLOWS.get(), 1)
                .pattern("LLL")
                .pattern("WIW")
                .pattern("LLL")
                .define('L', Items.LEATHER)
                .define('W', ItemTags.PLANKS)
                .define('I', Tags.Items.INGOTS_IRON)
        );
        this.makeRecipe("grinder", new ShapedRecipeBuilder(
                ItemRegistry.GRINDER.get(), 1)
                .pattern("SIS")
                .pattern("IPI")
                .pattern("SSS")
                .define('S', Items.STONE)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', Items.PISTON)
        );
        //Early-tier Crucible and Wind-Up Hand Crank: intentionally require no brass.
        this.makeRecipe("crucible", new ShapedRecipeBuilder(
                ItemRegistry.CRUCIBLE.get(), 1)
                .pattern("S S")
                .pattern("SIS")
                .pattern("SSS")
                .define('S', Tags.Items.STONES)
                .define('I', Tags.Items.INGOTS_IRON)
        );
        this.makeRecipe("hand_crank", new ShapedRecipeBuilder(
                ItemRegistry.HAND_CRANK.get(), 1)
                .pattern("  R")
                .pattern("PI ")
                .pattern("TC ")
                .define('R', Tags.Items.RODS_WOODEN)
                .define('P', ItemTags.PLANKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('T', Items.STRING)
                .define('C', Tags.Items.COBBLESTONES)
        );
        this.makeRecipe("pulley", new ShapedRecipeBuilder(
                ItemRegistry.PULLEY.get(), 1)
                .pattern(" I ")
                .pattern("IPI")
                .pattern(" I ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', ItemTags.PLANKS)
        );
        this.makeRecipe("gearbox", new ShapedRecipeBuilder(
                ItemRegistry.GEARBOX.get(), 1)
                .pattern("SIS")
                .define('S', Items.STONE)
                .define('I', Tags.Items.INGOTS_IRON)
        );
        this.makeRecipe("pump", new ShapedRecipeBuilder(
                ItemRegistry.PUMP.get(), 1)
                .pattern("BUB")
                .pattern("IPI")
                .pattern("BBB")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('U', Items.BUCKET)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('P', Items.PISTON)
        );
        this.makeRecipe("collector", new ShapedRecipeBuilder(
                ItemRegistry.COLLECTOR.get(), 1)
                .pattern("IBI")
                .pattern("ICI")
                .pattern("IBI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Items.CHEST)
        );
        this.makeRecipe("distillation_chamber", new ShapedRecipeBuilder(
                ItemRegistry.DISTILLATION_CHAMBER.get(), 1)
                .pattern("BCB")
                .pattern("CGC")
                .pattern("IBI")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('I', Tags.Items.INGOTS_IRON)
        );
        this.makeRecipe("maceration_vessel", new ShapedRecipeBuilder(
                ItemRegistry.MACERATION_VESSEL.get(), 1)
                .pattern("BGB")
                .pattern("CUC")
                .pattern("IBI")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('U', Items.CAULDRON)
                .define('I', Tags.Items.INGOTS_IRON)
        );
        this.makeRecipe("pelican_vessel", new ShapedRecipeBuilder(
                ItemRegistry.PELICAN_VESSEL.get(), 1)
                .pattern("CBC")
                .pattern("BGB")
                .pattern("ICI")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('I', Tags.Items.INGOTS_IRON)
        );
        this.makeRecipe("pelican_siphon", new ShapedRecipeBuilder(
                ItemRegistry.PELICAN_SIPHON.get(), 1)
                .pattern(" BG")
                .pattern("CGC")
                .pattern("ISI")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.STONES)
        );
        this.makeRecipe("sal_ammoniac_condenser", new ShapedRecipeBuilder(
                ItemRegistry.SAL_AMMONIAC_CONDENSER.get(), 1)
                .pattern(" B ")
                .pattern("CGC")
                .pattern("BGB")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.GLASS_BLOCKS)
        );
        this.makeRecipe("centrifuge_motor", new ShapedRecipeBuilder(
                ItemRegistry.CENTRIFUGE_MOTOR.get(), 1)
                .pattern("IBI")
                .pattern("BRB")
                .pattern("ISI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('R', Items.REDSTONE)
                .define('S', Items.STONE)
        );
        this.makeRecipe("centrifuge_chamber", new ShapedRecipeBuilder(
                ItemRegistry.CENTRIFUGE_CHAMBER.get(), 1)
                .pattern("GBG")
                .pattern("BCB")
                .pattern("GBG")
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
        );
        this.makeRecipe("centrifuge_cap", new ShapedRecipeBuilder(
                ItemRegistry.CENTRIFUGE_CAP.get(), 1)
                .pattern(" B ")
                .pattern("BCB")
                .pattern("ISI")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Items.STONE)
        );
        this.makeRecipe("digestion_vessel", new ShapedRecipeBuilder(
                ItemRegistry.DIGESTION_VESSEL.get(), 1)
                .pattern("BGB")
                .pattern("GCG")
                .pattern("ISI")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.STONES)
        );
        this.makeRecipe("fermenter", new ShapedRecipeBuilder(
                ItemRegistry.FERMENTER.get(), 1)
                .pattern("PBP")
                .pattern("GCG")
                .pattern("PIP")
                .define('P', ItemTags.PLANKS)
                .define('B', Items.BARREL)
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
        );
        this.makeRecipe("aludel", new ShapedRecipeBuilder(
                ItemRegistry.ALUDEL.get(), 1)
                .pattern("BGB")
                .pattern("GCG")
                .pattern("BIB")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
        );
        this.makeRecipe("reformation_still", new ShapedRecipeBuilder(
                ItemRegistry.REFORMATION_STILL.get(), 1)
                .pattern("BGB")
                .pattern("GMG")
                .pattern("BIB")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('M', ItemRegistry.MERCURY_CRYSTAL.get())
                .define('I', Tags.Items.INGOTS_IRON)
        );

        //Divination Rods
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.DIVINATION_ROD_T1.get(), 1, this.makeDivinationRodSettings(ItemRegistry.DIVINATION_ROD_T1.get()).build())
                .pattern(" GR")
                .pattern(" RG")
                .pattern("R  ")
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('R', Tags.Items.RODS_WOODEN)
        );

        var amethystDivinationRodSettings = this.makeDivinationRodSettings(ItemRegistry.AMETHYST_DIVINATION_ROD.get());
        amethystDivinationRodSettings.set(DataComponentRegistry.DIVINATION_LINKED_BLOCK.get(), BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.BUDDING_AMETHYST));

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.AMETHYST_DIVINATION_ROD.get(), 1, amethystDivinationRodSettings.build())
                .pattern(" GP")
                .pattern(" RG")
                .pattern("R  ")
                .define('P', Tags.Items.DYES_PURPLE)
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('R', Tags.Items.RODS_WOODEN)
        );

        this.makeRecipe(new ShapedRecipeBuilder("theurgy:divination_rod",
                ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT.get(), 1, this.makeDivinationRodSettings(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT.get()).build())
                .pattern(" GS")
                .pattern(" RG")
                .pattern("R  ")
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('R', Tags.Items.RODS_WOODEN)
                .define('S', ItemTagRegistry.ALCHEMICAL_SULFURS_ABUNDANT)
        );
        this.makeRecipe(new ShapedRecipeBuilder("theurgy:divination_rod",
                ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_COMMON.get(), 1, this.makeDivinationRodSettings(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_COMMON.get()).build())
                .pattern(" GS")
                .pattern(" RG")
                .pattern("R  ")
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('R', Tags.Items.RODS_WOODEN)
                .define('S', ItemTagRegistry.ALCHEMICAL_SULFURS_COMMON)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.DIVINATION_ROD_T2.get(), 1, this.makeDivinationRodSettings(ItemRegistry.DIVINATION_ROD_T2.get()).build())
                .pattern(" GM")
                .pattern(" AG")
                .pattern("R  ")
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('R', Tags.Items.RODS_WOODEN)
                .define('A', Tags.Items.GEMS_AMETHYST)
                .define('M', Tags.Items.NUGGETS_GOLD)
        );
        this.makeRecipe(new ShapedRecipeBuilder(
                "theurgy:divination_rod", ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_RARE.get(), 1, this.makeDivinationRodSettings(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_RARE.get()).build())
                .pattern(" GS")
                .pattern(" AG")
                .pattern("R  ")
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('R', Tags.Items.RODS_WOODEN)
                .define('A', Tags.Items.GEMS_AMETHYST)
                .define('S', ItemTagRegistry.ALCHEMICAL_SULFURS_RARE)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.DIVINATION_ROD_T3.get(), 1, this.makeDivinationRodSettings(ItemRegistry.DIVINATION_ROD_T3.get()).build())
                .pattern(" GD")
                .pattern(" QG")
                .pattern("A  ")
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('Q', Tags.Items.GEMS_QUARTZ)
                .define('D', Tags.Items.GEMS_DIAMOND)
                .define('A', Tags.Items.GEMS_AMETHYST)
        );
        this.makeRecipe(new ShapedRecipeBuilder("theurgy:divination_rod",
                ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_PRECIOUS.get(), 1, this.makeDivinationRodSettings(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_PRECIOUS.get()).build())
                .pattern(" GS")
                .pattern(" DG")
                .pattern("A  ")
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('D', Tags.Items.GEMS_DIAMOND)
                .define('A', Tags.Items.GEMS_AMETHYST)
                .define('S', ItemTagRegistry.ALCHEMICAL_SULFURS_PRECIOUS)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.DIVINATION_ROD_T4.get(), 1, this.makeDivinationRodSettings(ItemRegistry.DIVINATION_ROD_T4.get()).build())
                .pattern(" GM")
                .pattern(" RG")
                .pattern("A  ")
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('R', Tags.Items.RODS_BLAZE)
                .define('M', Tags.Items.ORES_NETHERITE_SCRAP)
                .define('A', Tags.Items.GEMS_AMETHYST)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.PYROMANTIC_BRAZIER.get(), 1)
                .pattern("CCC")
                .pattern("CSC")
                .pattern("SSS")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('S', Tags.Items.STONES)
        );


        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.CALCINATION_OVEN.get(), 1)
                .pattern(" I ")
                .pattern("ICI")
                .pattern(" I ")
                .define('C', Tags.Items.STORAGE_BLOCKS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
        );


        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.DISTILLER.get(), 1)
                .pattern(" I ")
                .pattern("ICI")
                .pattern("SSS")
                .define('C', Tags.Items.STORAGE_BLOCKS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.STONES)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.LIQUEFACTION_CAULDRON.get(), 1)
                .pattern("CCC")
                .pattern("CBC")
                .pattern("SSS")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('B', Items.CAULDRON)
                .define('S', Tags.Items.STONES)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.SAL_AMMONIAC_ACCUMULATOR.get(), 1)
                .pattern("GBG")
                .pattern("BCB")
                .pattern("ISI")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.STONES)
        );

        // Incubation multiblock (minimal set is affordable early: no gold, nether, or mercurial materials).
        // Pedestal and glass together cost the same materials as the former single chamber.
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.INCUBATION_PEDESTAL.get(), 1)
                .pattern("ISI")
                .pattern("BCB")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.STONES)
        );
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.INCUBATION_CHAMBER.get(), 1)
                .pattern(" G ")
                .pattern("GCG")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.GLASS_BLOCKS)
        );
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.SALT_VESSEL.get(), 1)
                .pattern("CGC")
                .pattern("IGI")
                .pattern("SSS")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.STONES)
        );
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.MERCURY_VESSEL.get(), 1)
                .pattern("BGB")
                .pattern("IGI")
                .pattern("SSS")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.STONES)
        );
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.SULFUR_VESSEL.get(), 1)
                .pattern("CGC")
                .pattern("SGS")
                .pattern("III")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.GLASS_BLOCKS)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.STONES)
        );
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.SULFUR_REGULATOR.get(), 1)
                .pattern("BRB")
                .pattern("CPC")
                .pattern("IRI")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('P', ItemRegistry.BRASS_PIPE.get())
                .define('I', Tags.Items.INGOTS_IRON)
                .define('R', Tags.Items.DUSTS_REDSTONE)
        );
        // Mid-tier optional stage
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.COAGULATION_MOLD.get(), 1)
                .pattern("BGB")
                .pattern("IGI")
                .pattern("SSS")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('G', Tags.Items.INGOTS_GOLD)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.STONES)
        );
        // Late-tier flux coil for sublimated mercury recipes
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.FLUX_COIL.get(), 1)
                .pattern("BMB")
                .pattern("CMC")
                .pattern("BRB")
                .define('B', ItemRegistry.BRASS_INGOT.get())
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('M', ItemRegistry.MERCURY_CRYSTAL.get())
                .define('R', Tags.Items.DUSTS_REDSTONE)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.INCUBATOR.get(), 1)
                .pattern("PSP")
                .pattern("GGG")
                .pattern("SCS")
                .define('P', ItemTags.PLANKS)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('G', Tags.Items.INGOTS_GOLD)
                .define('S', Tags.Items.STONES)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.INCUBATOR_MERCURY_VESSEL.get(), 1)
                .pattern("cMc")
                .pattern("c c")
                .pattern("SSS")
                .define('c', Tags.Items.INGOTS_COPPER)
                .define('M', ItemTagRegistry.ALCHEMICAL_MERCURIES)
                .define('S', Tags.Items.STONES)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.INCUBATOR_SALT_VESSEL.get(), 1)
                .pattern("csc")
                .pattern("c c")
                .pattern("SSS")
                .define('c', Tags.Items.INGOTS_COPPER)
                .define('s', ItemTagRegistry.ALCHEMICAL_SALTS)
                .define('S', Tags.Items.STONES)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.INCUBATOR_SULFUR_VESSEL.get(), 1)
                .pattern("csc")
                .pattern("c c")
                .pattern("SSS")
                .define('c', Tags.Items.INGOTS_COPPER)
                .define('s', ItemTagRegistry.ALCHEMICAL_SULFURS)
                .define('S', Tags.Items.STONES)
        );


        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.MERCURY_CATALYST.get(), 1)
                .pattern("imi")
                .pattern("gQg")
                .pattern("igi")
                .define('Q', Items.QUARTZ_BLOCK)
                .define('g', Tags.Items.INGOTS_GOLD)
                .define('i', Tags.Items.INGOTS_IRON)
                .define('m', ItemTagRegistry.ALCHEMICAL_MERCURIES)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.MERCURY_CAPACITOR.get(), 1)
                .pattern("gmg")
                .pattern("QcQ")
                .pattern("gmg")
                .define('Q', Items.QUARTZ_BLOCK)
                .define('c', ItemRegistry.MERCURY_CATALYST.get())
                .define('g', Tags.Items.INGOTS_GOLD)
                .define('m', ItemTagRegistry.ALCHEMICAL_MERCURIES)
        );

        //The battery is an early mercury-flux store: glass, copper and brass only, no flux or legacy blocks.
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.MERCURY_FLUX_BATTERY.get(), 1)
                .pattern("gcg")
                .pattern("bBb")
                .pattern("gcg")
                .define('g', Tags.Items.GLASS_BLOCKS)
                .define('c', Tags.Items.INGOTS_COPPER)
                .define('b', ItemRegistry.BRASS_INGOT.get())
                .define('B', ItemRegistry.BRASS_BLOCK.get())
        );

        //The excitation coil must be reachable before any mercury flux exists: no mercury items in its recipe.
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.EXCITATION_COIL.get(), 1)
                .pattern("bRb")
                .pattern("GCG")
                .pattern("bIb")
                .define('b', ItemRegistry.BRASS_INGOT.get())
                .define('R', Tags.Items.DUSTS_REDSTONE)
                .define('G', Tags.Items.INGOTS_GOLD)
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('I', Tags.Items.INGOTS_IRON)
        );

        this.makeRecipe(this.name(ItemRegistry.CALORIC_FLUX_EMITTER.get()) + "_from_campfire", new ShapedRecipeBuilder(
                ItemRegistry.CALORIC_FLUX_EMITTER.get(), 1)
                .pattern(" h ")
                .pattern("gmg")
                .pattern("sss")
                .define('h', Items.CAMPFIRE)
                .define('g', Tags.Items.INGOTS_GOLD)
                .define('s', Tags.Items.STONES)
                .define('m', ItemTagRegistry.ALCHEMICAL_MERCURIES)
        );

        this.makeRecipe(this.name(ItemRegistry.CALORIC_FLUX_EMITTER.get()) + "_from_lava_bucket", new ShapedRecipeBuilder(
                ItemRegistry.CALORIC_FLUX_EMITTER.get(), 1)
                .pattern(" h ")
                .pattern("gmg")
                .pattern("sss")
                .define('h', Items.LAVA_BUCKET)
                .define('g', Tags.Items.INGOTS_GOLD)
                .define('s', Tags.Items.STONES)
                .define('m', ItemTagRegistry.ALCHEMICAL_MERCURIES)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.MERCURY_FLUX_TRANSMITTER.get(), 1)
                .pattern(" m ")
                .pattern("gmg")
                .pattern("sss")
                .define('g', Tags.Items.INGOTS_GOLD)
                .define('s', Tags.Items.STONES)
                .define('m', ItemTagRegistry.ALCHEMICAL_MERCURIES)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.MERCURY_FLUX_RELAY.get(), 1)
                .pattern(" b ")
                .pattern("bEb")
                .pattern(" b ")
                .define('b', ItemRegistry.BRASS_INGOT.get())
                .define('E', ItemRegistry.MERCURY_FLUX_TRANSMITTER.get())
        );

        //Cheaper than the emitter: same style, one fewer alchemical mercury.
        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.MERCURY_FLUX_RECEIVER.get(), 1)
                .pattern(" m ")
                .pattern("g g")
                .pattern("sss")
                .define('g', Tags.Items.INGOTS_GOLD)
                .define('s', Tags.Items.STONES)
                .define('m', ItemTagRegistry.ALCHEMICAL_MERCURIES)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.SULFURIC_FLUX_EMITTER.get(), 1)
                .pattern(" a ")
                .pattern("gSg")
                .pattern("sss")
                .define('a', ItemTagRegistry.GEMS_SAL_AMMONIAC)
                .define('g', Tags.Items.INGOTS_GOLD)
                .define('s', Tags.Items.STONES)
                .define('S', ItemTagRegistry.ALCHEMICAL_SULFURS)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.REFORMATION_TARGET_PEDESTAL.get(), 1)
                .pattern("cSc")
                .pattern("cdc")
                .pattern("sss")
                .define('S', ItemTagRegistry.ALCHEMICAL_SULFURS)
                .define('c', Tags.Items.INGOTS_COPPER)
                .define('s', Items.BLACKSTONE)
                .define('d', Tags.Items.GEMS_DIAMOND)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.REFORMATION_SOURCE_PEDESTAL.get(), 1)
                .pattern("sSs")
                .pattern("iii")
                .pattern("sss")
                .define('S', ItemTagRegistry.ALCHEMICAL_SULFURS)
                .define('i', Tags.Items.INGOTS_IRON)
                .define('s', Items.BLACKSTONE)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.REFORMATION_RESULT_PEDESTAL.get(), 1)
                .pattern("ggg")
                .pattern("gSg")
                .pattern("sss")
                .define('S', ItemTagRegistry.ALCHEMICAL_SULFURS)
                .define('g', Tags.Items.INGOTS_GOLD)
                .define('s', Items.BLACKSTONE)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.FERMENTATION_VAT.get(), 1)
                .pattern("csc")
                .pattern("cbc")
                .pattern("cCc")
                .define('s', ItemTagRegistry.ALCHEMICAL_SULFURS)
                .define('b', Tags.Items.BARRELS_WOODEN)
                .define('C', Tags.Items.STORAGE_BLOCKS_COPPER)
                .define('c', Tags.Items.INGOTS_COPPER)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.DIGESTION_VAT.get(), 1)
                .pattern(" s ")
                .pattern("gpg")
                .pattern("SSS")
                .define('s', ItemTagRegistry.GEMS_SAL_AMMONIAC)
                .define('p', Items.DECORATED_POT)
                .define('g', Tags.Items.INGOTS_GOLD)
                .define('S', Tags.Items.SANDSTONE_BLOCKS)
        );


        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.COPPER_WIRE.get(), 10)
                .pattern("cmc")
                .define('m', ItemRegistry.MERCURY_SHARD)
                .define('c', Tags.Items.INGOTS_COPPER)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.MERCURIAL_WAND.get(), 1)
                .pattern(" sm")
                .pattern(" cs")
                .pattern("s  ")
                .define('m', ItemRegistry.MERCURY_SHARD)
                .define('s', Tags.Items.RODS_WOODEN)
                .define('c', Tags.Items.INGOTS_COPPER)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get(), 1)
                .pattern("m")
                .pattern("c")
                .define('m', ItemRegistry.MERCURY_SHARD)
                .define('c', Tags.Items.INGOTS_COPPER)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.LOGISTICS_FLUID_CONNECTOR.get(), 1)
                .pattern("d")
                .pattern("m")
                .pattern("c")
                .define('d', Tags.Items.DYES_BLUE)
                .define('m', ItemRegistry.MERCURY_SHARD)
                .define('c', Tags.Items.INGOTS_COPPER)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.LOGISTICS_CONNECTION_NODE.get(), 3)
                .pattern(" m ")
                .pattern(" i ")
                .pattern("bbb")
                .define('m', ItemRegistry.MERCURY_SHARD)
                .define('i', Tags.Items.INGOTS_IRON)
                .define('b', Tags.Items.BRICKS_NORMAL)
        );

        this.makeRecipe(this.name(ItemRegistry.LOGISTICS_NEXUS.get()), new ShapedRecipeBuilder(
                "theurgy:logistics_nexus", ItemRegistry.LOGISTICS_NEXUS.get(), 2, DataComponentPatch.EMPTY)
                .pattern(" m ")
                .pattern("ici")
                .pattern("bbb")
                .define('m', ItemRegistry.MERCURY_SHARD)
                .define('i', Tags.Items.INGOTS_IRON)
                .define('c', ItemRegistry.LOGISTICS_CONNECTION_NODE.get())
                .define('b', Tags.Items.BRICKS_NORMAL)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.LOGISTICS_CAPABILITY_PROBE.get(), 1)
                .pattern(" q ")
                .pattern(" m ")
                .pattern(" c ")
                .define('q', Tags.Items.GEMS_QUARTZ)
                .define('m', ItemRegistry.MERCURY_SHARD)
                .define('c', Tags.Items.INGOTS_COPPER)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.LOGISTICS_CAPABILITY_PROXY.get(), 1)
                .pattern(" m ")
                .pattern("cqc")
                .pattern(" m ")
                .define('q', Tags.Items.GEMS_QUARTZ)
                .define('m', ItemRegistry.MERCURY_SHARD)
                .define('c', Tags.Items.INGOTS_COPPER)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get(), 1)
                .pattern("d")
                .pattern("m")
                .define('d', Tags.Items.DYES_BLUE)
                .define('m', ItemRegistry.MERCURY_SHARD)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.LIST_FILTER.get(), 9)
                .pattern("ppp")
                .pattern("pmp")
                .pattern("ppp")
                .define('p', Items.PAPER)
                .define('m', ItemRegistry.MERCURY_SHARD)
        );

        this.makeRecipe(new ShapedRecipeBuilder(
                ItemRegistry.ATTRIBUTE_FILTER.get(), 9)
                .pattern("pfp")
                .pattern("pmp")
                .pattern("ppp")
                .define('f', Items.FEATHER)
                .define('p', Items.PAPER)
                .define('m', ItemRegistry.MERCURY_SHARD)
        );
    }

    public DataComponentPatch.Builder makeDivinationRodSettings(DivinationRodItem rodItem) {
        return this.makeDivinationRodSettings(rodItem.defaultTier, rodItem.defaultAllowedBlocksTag, rodItem.defaultDisallowedBlocksTag, rodItem.defaultRange, rodItem.defaultDuration, rodItem.defaultDurability);
    }

    public DataComponentPatch.Builder makeDivinationRodSettings(ToolMaterial defaultTier, TagKey<Block> defaultAllowedBlocksTag, TagKey<Block> defaultDisallowedBlocksTag, int defaultRange, int defaultDuration, int defaultDurability) {
        return DataComponentPatch.builder()
                .set(DataComponentRegistry.DIVINATION_SETTINGS_TIER.get(), defaultTier)
                .set(DataComponentRegistry.DIVINATION_SETTINGS_ALLOWED_BLOCKS_TAG.get(), defaultAllowedBlocksTag)
                .set(DataComponentRegistry.DIVINATION_SETTINGS_DISALLOWED_BLOCKS_TAG.get(), defaultDisallowedBlocksTag)
                .set(DataComponentRegistry.DIVINATION_SETTINGS_RANGE.get(), defaultRange)
                .set(DataComponentRegistry.DIVINATION_SETTINGS_DURATION.get(), defaultDuration)
                .set(DataComponentRegistry.DIVINATION_SETTINGS_MAX_DAMAGE.get(), defaultDurability);
    }

    protected void makeRecipe(ShapedRecipeBuilder recipe) {
        this.makeRecipe(this.name(recipe.result()), recipe);
    }

    protected void makeRecipe(ItemLike result, ShapedRecipeBuilder recipe) {
        this.makeRecipe(this.name(result), recipe);
    }

    protected void makeRecipe(String name, ShapedRecipeBuilder recipe) {
        this.recipeConsumer.accept(this.modLoc(name), recipe.build());
    }

    @Override
    public @NotNull String getName() {
        return "Shaped Crafting Recipes";
    }

    protected class ShapedRecipeBuilder {

        private final JsonObject recipe;
        private final ItemStackTemplate result;

        public ShapedRecipeBuilder(ItemLike result) {
            this(result, 1);
        }

        public ShapedRecipeBuilder(ItemLike result, int count) {
            this(result, count, DataComponentPatch.EMPTY);
        }

        public ShapedRecipeBuilder(ItemLike result, int count, DataComponentPatch patch) {
            this("minecraft:crafting_shaped", ShapedRecipeProvider.this.createItemStack(result, count, patch));
        }

        public ShapedRecipeBuilder(String recipeType, ItemLike result, int count, DataComponentPatch patch) {
            this(recipeType, ShapedRecipeProvider.this.createItemStack(result, count, patch));
        }

        public ShapedRecipeBuilder(Holder<Item> result) {
            this(result, 1);
        }

        public ShapedRecipeBuilder(Holder<Item> result, int count) {
            this(result, count, DataComponentPatch.EMPTY);
        }

        public ShapedRecipeBuilder(Holder<Item> result, int count, DataComponentPatch patch) {
            //noinspection DataFlowIssue
            this("minecraft:crafting_shaped", result, count, patch);
        }

        public ShapedRecipeBuilder(String recipeType, Holder<Item> result, int count, DataComponentPatch patch) {
            this(recipeType, new ItemStackTemplate(result, count, patch));
        }

        public ShapedRecipeBuilder(String recipeType, ItemStackTemplate result) {
            this.result = result;
            this.recipe = new JsonObject();
            this.recipe.addProperty("type", recipeType);
            this.recipe.add("result", ItemStackTemplate.CODEC.encodeStart(ShapedRecipeProvider.this.registryOps, result).getOrThrow());
            this.recipe.add("key", new JsonObject());
            this.recipe.add("pattern", new JsonArray());
        }

        private JsonElement ingredient(TagKey<Item> tag) {
            return Ingredient.CODEC.encodeStart(ShapedRecipeProvider.this.registryOps, Ingredient.of(ShapedRecipeProvider.this.items.getOrThrow(tag))).getOrThrow();
        }

        public ShapedRecipeBuilder define(char key, TagKey<Item> tag) {
            return this.define(key, this.ingredient(tag));
        }

        private JsonElement ingredient(ItemLike item) {
            return Ingredient.CODEC.encodeStart(ShapedRecipeProvider.this.registryOps, Ingredient.of(item)).getOrThrow();
        }

        public ShapedRecipeBuilder define(char key, ItemLike item) {
            return this.define(key, this.ingredient(item));
        }

        public ShapedRecipeBuilder define(char key, JsonElement ingredient) {
            var keyString = String.valueOf(key);
            var keys = this.recipe.getAsJsonObject("key");
            if (keys.has(keyString))
                throw new IllegalArgumentException("Key " + keyString + " already defined");

            keys.add(keyString, ingredient);
            return this;
        }

        public ShapedRecipeBuilder pattern(String pattern) {
            this.recipe.getAsJsonArray("pattern").add(pattern);
            return this;
        }

        public JsonObject build() {
            if (!this.recipe.has("category"))
                this.recipe.addProperty("category", CraftingBookCategory.MISC.getSerializedName());
            return this.recipe;
        }

        public ItemStackTemplate result() {
            return this.result;
        }
    }
}
