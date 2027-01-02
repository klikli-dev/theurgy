// SPDX-FileCopyrightText: 2022 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.lang;

import com.klikli_dev.modonomicon.api.datagen.AbstractModonomiconLanguageProvider;
import com.klikli_dev.modonomicon.api.datagen.LanguageProviderCache;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.logistics.legacy.LegacyLogisticsRegistry;
import com.klikli_dev.theurgy.content.behaviour.filter.attribute.*;
import com.klikli_dev.theurgy.content.item.derivative.AlchemicalDerivativeTier;
import com.klikli_dev.theurgy.content.item.niter.AlchemicalNiterItem;
import com.klikli_dev.theurgy.content.item.salt.AlchemicalSaltItem;
import com.klikli_dev.theurgy.content.item.sulfur.AlchemicalSulfurItem;
import com.klikli_dev.theurgy.content.item.sulfur.AlchemicalSulfurType;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.registry.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.text.MessageFormat;
import java.util.function.Supplier;

@SuppressWarnings({"deprecation", "removal"})
public class ENUSProvider extends AbstractModonomiconLanguageProvider implements TooltipLanguageProvider {
    public ENUSProvider(PackOutput packOutput, LanguageProviderCache langCache) {
        super(packOutput, Theurgy.MODID, "en_us", langCache);
    }

    protected String f(String pattern, Object... arguments) {
        return MessageFormat.format(pattern, arguments);
    }

    protected String green(String text) {
        return ChatFormatting.GREEN + text + ChatFormatting.RESET + ChatFormatting.GRAY;
    }

    protected String darkRed(String text) {
        return ChatFormatting.DARK_RED + text + ChatFormatting.RESET + ChatFormatting.GRAY;
    }

    private void addKeys() {
        this.add(TheurgyConstants.I18n.Key.CATEGORY, "Theurgy");
        this.add(TheurgyConstants.I18n.Key.SHOW_HELD_STACK_FIT_OUTLINE, "Show Held Stack Fit Outline");
    }

    private void addItemTag(Identifier resourceLocation, String string) {
        this.add("tag.item." + resourceLocation.getNamespace() + "." + resourceLocation.getPath().replace("/", "."), string);
    }

    private void addItemTag(TagKey<Item> item, String string) {
        this.addItemTag(item.location(), string);
    }

    private void addFluidTag(Identifier resourceLocation, String string) {
        this.add("tag.fluid." + resourceLocation.getNamespace() + "." + resourceLocation.getPath().replace("/", "."), string);
    }

    private void addFluidTag(TagKey<Fluid> fluid, String string) {
        this.addFluidTag(fluid.location(), string);
    }

    private void addMisc() {
        this.add(TheurgyConstants.I18n.Tooltip.SHOW_EXTENDED, ChatFormatting.GOLD + "[" +
                ChatFormatting.LIGHT_PURPLE + "shift " +
                ChatFormatting.GRAY + "show more" +
                ChatFormatting.GOLD + "]");
        this.add(TheurgyConstants.I18n.Tooltip.EXTENDED_HEADING, ChatFormatting.GOLD + "[" +
                ChatFormatting.GRAY + "more" +
                ChatFormatting.GOLD + "]");

        this.add(TheurgyConstants.I18n.Tooltip.SHOW_USAGE, ChatFormatting.GOLD + "[" +
                ChatFormatting.LIGHT_PURPLE + "ctrl " +
                ChatFormatting.GRAY + "show usage" +
                ChatFormatting.GOLD + "]");
        this.add(TheurgyConstants.I18n.Tooltip.USAGE_HEADING, ChatFormatting.GOLD + "[" +
                ChatFormatting.GRAY + "usage" +
                ChatFormatting.GOLD + "]");

        this.add(TheurgyConstants.I18n.Misc.AMOUNT_CAPACITY_MILLIBUCKETS, "%1$s / %2$smB");
        this.add(TheurgyConstants.I18n.Misc.CRAFTING_PROGRESS, "Crafting: %1$s %2$s%%");
        this.add(TheurgyConstants.I18n.Misc.EMPTY, "Empty");
        this.add(TheurgyConstants.I18n.Misc.UNIT_MILLIBUCKETS, "%smB");
    }

    private void addGui() {
        this.add(TheurgyConstants.I18n.Gui.FILTER_RESET_BUTTON_TOOLTIP, "Reset Filter Settings");
        this.add(TheurgyConstants.I18n.Gui.FILTER_CONFIRM_BUTTON_TOOLTIP, "Save Filter Settings");

        this.add(TheurgyConstants.I18n.Gui.LIST_FILTER_ACCEPT_LIST_BUTTON_TOOLTIP, "Allow-List");
        this.add(TheurgyConstants.I18n.Gui.LIST_FILTER_ACCEPT_LIST_BUTTON_TOOLTIP_SHIFT, "Items pass if they match any of the above. An empty Allow-List rejects everything.");

        this.add(TheurgyConstants.I18n.Gui.LIST_FILTER_DENY_LIST_BUTTON_TOOLTIP, "Deny-List");
        this.add(TheurgyConstants.I18n.Gui.LIST_FILTER_DENY_LIST_BUTTON_TOOLTIP_SHIFT, "Items pass if they DO NOT match any of the above. An empty Deny-List accepts everything.");

        this.add(TheurgyConstants.I18n.Gui.FILTER_RESPECT_DATA_COMPONENTS_BUTTON_TOOLTIP, "Respect Data");
        this.add(TheurgyConstants.I18n.Gui.FILTER_RESPECT_DATA_COMPONENTS_BUTTON_TOOLTIP_SHIFT, "Items pass if they match the data components of the filter item (durability, enchantments and others).");

        this.add(TheurgyConstants.I18n.Gui.FILTER_IGNORE_DATA_COMPONENTS_BUTTON_TOOLTIP, "Ignore Data");
        this.add(TheurgyConstants.I18n.Gui.FILTER_IGNORE_DATA_COMPONENTS_BUTTON_TOOLTIP_SHIFT, "Items pass regardless of their data components (durability, enchantments and others).");

        this.add(TheurgyConstants.I18n.Gui.SCROLL_DEFAULT_TITLE, "Choose an Option:");
        this.add(TheurgyConstants.I18n.Gui.SCROLL_TO_MODIFY, "Scroll to Modify");
        this.add(TheurgyConstants.I18n.Gui.SCROLL_TO_SELECT, "Scroll to Select");
        this.add(TheurgyConstants.I18n.Gui.SCROLL_SHIFT_SCROLLS_FASTER, "Shift to Scroll Faster");

        this.add(TheurgyConstants.I18n.Gui.ATTRIBUTE_FILTER_ACCEPT_LIST_OR_BUTTON_TOOLTIP, "Allow-List (Any)");
        this.add(TheurgyConstants.I18n.Gui.ATTRIBUTE_FILTER_ACCEPT_LIST_OR_BUTTON_TOOLTIP_SHIFT, "Items pass if they have ANY of the selected attributes.");

        this.add(TheurgyConstants.I18n.Gui.ATTRIBUTE_FILTER_ACCEPT_LIST_AND_BUTTON_TOOLTIP, "Allow-List (All)");
        this.add(TheurgyConstants.I18n.Gui.ATTRIBUTE_FILTER_ACCEPT_LIST_AND_BUTTON_TOOLTIP_SHIFT, "Items pass if they have ALL of the selected attributes.");

        this.add(TheurgyConstants.I18n.Gui.ATTRIBUTE_FILTER_DENY_LIST_BUTTON_TOOLTIP, "Deny-List");
        this.add(TheurgyConstants.I18n.Gui.ATTRIBUTE_FILTER_DENY_LIST_BUTTON_TOOLTIP_SHIFT, "Items pass if they do NOT have any of the selected attributes.");

        this.add(TheurgyConstants.I18n.Gui.ATTRIBUTE_FILTER_ADD_BUTTON_TOOLTIP, "Add attribute to list");
        this.add(TheurgyConstants.I18n.Gui.ATTRIBUTE_FILTER_ADD_INVERTED_BUTTON_TOOLTIP, "Add opposite attribute to list");

        this.add(TheurgyConstants.I18n.Gui.ATTRIBUTE_FILTER_ADD_REFERENCE_ITEM, "Add Reference Item");
        this.add(TheurgyConstants.I18n.Gui.ATTRIBUTE_FILTER_NO_SELECTED_ATTRIBUTES, "No attributes selected");
        this.add(TheurgyConstants.I18n.Gui.ATTRIBUTE_FILTER_SELECTED_ATTRIBUTES, "Selected attributes:");
    }

    private void addBehaviours() {
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_MODE, "%1$s %2$s"); //First is the mode message text, the second the block name
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_MODE_CALORIC_FLUX_EMITTER, "Send caloric flux to");
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_OUTSIDE_RANGE, "%1$s selected blocks removed for being out of range.");
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_CALORIC_FLUX_EMITTER, "Caloric Flux Emitter targets %1$s.");
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_CALORIC_FLUX_EMITTER_NO_SELECTION, "Caloric Flux Emitter has no target.");

        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_MODE_SULFURIC_FLUX_EMITTER, "Add to reformation array: ");
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_SULFURIC_FLUX_EMITTER, "Sulfuric Flux Emitter is linked to %1$s source, %2$s target and %3$s result pedestals.");
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_SULFURIC_FLUX_EMITTER_NO_SELECTION, "Sulfuric Flux Emitter has no linked pedestals.");
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_SULFURIC_FLUX_EMITTER_NO_TARGET, "Sulfuric Flux Emitter has no linked target pedestal.");
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_SULFURIC_FLUX_EMITTER_NO_SOURCES, "Sulfuric Flux Emitter has no linked source pedestals.");
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_SULFURIC_FLUX_EMITTER_NO_RESULT, "Sulfuric Flux Emitter has no linked result pedestal.");

        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_MODE_MERCURY_FLUX_TRANSMITTER, "Transfer mercury flux to: ");
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_MODE_MERCURY_FLUX_EMITTER, "Transfer mercury flux to: ");
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_MERCURY_FLUX_EMITTER, "Mercury Flux Emitter targets %1$s.");
        this.add(TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_MERCURY_FLUX_EMITTER_NO_SELECTION, "Mercury Flux Emitter has no target.");
        this.add(TheurgyConstants.I18n.Behaviour.INTERACTION_FERMENTATION_VAT_NO_RECIPE, "Cannot close vat, the items in it do not form a valid fermentation recipe.");
        this.add(TheurgyConstants.I18n.Behaviour.INTERACTION_FERMENTATION_VAT_CLOSED, "Cannot add or remove items or fluids from the vat while it is closed. Sneak+Click to open.");

        this.add(TheurgyConstants.I18n.Behaviour.INTERACTION_DIGESTION_VAT_NO_RECIPE, "Cannot close vat, the items in it do not form a valid digestion recipe.");
        this.add(TheurgyConstants.I18n.Behaviour.INTERACTION_DIGESTION_VAT_CLOSED, "Cannot add or remove items or fluids from the vat while it is closed. Sneak+Click to open.");
    }

    private void addIntegrations() {
        this.add(TheurgyConstants.I18n.JEI.CALCINATION_CATEGORY, "Calcination");
        this.add(TheurgyConstants.I18n.JEI.SALT_EXTRACTION_CATEGORY, "Salt Extraction");
        this.add(TheurgyConstants.I18n.JEI.SALT_DIGESTION_CATEGORY, "Salt Digestion");
        this.add(TheurgyConstants.I18n.JEI.MATTER_FERMENTATION_CATEGORY, "Matter Fermentation");
        this.add(TheurgyConstants.I18n.JEI.MERCURY_EXALTATION_CATEGORY, "Mercury Exaltation");
        this.add(TheurgyConstants.I18n.JEI.CATALYSATION_CATEGORY, "Mercury Catalysation");
        this.add(TheurgyConstants.I18n.JEI.CATALYSATION_TOTAL, "Total: %s mercury flux");
        this.add(TheurgyConstants.I18n.JEI.CATALYSATION_RATE, "Coil: %s flux/t, Legacy: %s flux/t");
        this.add(TheurgyConstants.I18n.JEI.CATALYSATION_GROUND, "Ground: +%s%% yield (%s -> %s flux)");
        this.add(TheurgyConstants.I18n.JEI.LIQUEFACTION_CATEGORY, "Liquefaction");
        this.add(TheurgyConstants.I18n.JEI.SULFUR_EXTRACTION_CATEGORY, "Sulfur Extraction");
        this.add(TheurgyConstants.I18n.JEI.DISTILLATION_CATEGORY, "Alchemical Distillation");
        this.add(TheurgyConstants.I18n.JEI.MERCURY_EXTRACTION_CATEGORY, "Mercury Extraction");
        this.add(TheurgyConstants.I18n.JEI.INCUBATION_CATEGORY, "Incubation (Legacy)");
        this.add(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_CATEGORY, "Incubation");
        this.add(TheurgyConstants.I18n.JEI.ACCUMULATION_CATEGORY, "Accumulation");
        this.add(TheurgyConstants.I18n.JEI.REFORMATION_CATEGORY, "Reformation");
        this.add(TheurgyConstants.I18n.JEI.FERMENTATION_CATEGORY, "Alchemical Fermentation");
        this.add(TheurgyConstants.I18n.JEI.DIGESTION_CATEGORY, "Digestion");
        this.add(TheurgyConstants.I18n.JEI.MERCURY_FLUX, "Mercury Flux: %s");
        this.add(TheurgyConstants.I18n.JEI.SOURCE_PEDESTAL_COUNT, "%sx");
        this.add(TheurgyConstants.I18n.JEI.TARGET_SULFUR_TOOLTIP, "The Target Sulfur will not be consumed!\nYou can retrieve it after crafting is complete.");
        this.add(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_DIAL, "Dial %s");
        this.add(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_HEAT_CRUDE, "Heat: any heater");
        this.add(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_HEAT_REFINED, "Heat: bellows or Mercurial Heater");
        this.add(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_HEAT_SUBLIMATED, "Heat: Mercurial Heater + Flux Coil");
        this.add(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_YIELD, "%s%% base, +%s%% Pelican, +%s%% Mold with REFINED heat (half on crude)");
        this.add(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_SLOT_SALT, "Salt Vessel");
        this.add(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_SLOT_MERCURY, "Mercury Vessel");
        this.add(TheurgyConstants.I18n.JEI.SIGNATURE_INCUBATION_SLOT_REGULATOR, "Regulator: %s, dial %s (sulfur goes in a Sulfur Vessel)");
        this.add(TheurgyConstants.I18n.JEI.MERCURY_EXALTATION_HEAT_REFINED, "Heat: bellows or Mercurial Heater");
        this.add(TheurgyConstants.I18n.JEI.MERCURY_EXALTATION_HEAT_SUBLIMATED, "Heat: Mercurial Heater + Flux Coil");
        this.add(TheurgyConstants.I18n.JEI.SULFUR_REFORMATION_CATEGORY, "Sulfur Reformation");
        this.add(TheurgyConstants.I18n.JEI.SULFUR_REFORMATION_STEPS, "Steps: %s");
        this.add(TheurgyConstants.I18n.JEI.SULFUR_REFORMATION_TIME, "Time: %ss");
        this.add(TheurgyConstants.I18n.JEI.SULFUR_REFORMATION_FLUX, "Flux: %s");
        this.add(TheurgyConstants.I18n.JEI.CRUCIBLE_CATEGORY, "Crucible");
        this.add(TheurgyConstants.I18n.JEI.CRUCIBLE_HEAT_HEADER, "Yield by heat (unground):");
        this.add(TheurgyConstants.I18n.JEI.CRUCIBLE_HEAT_FIRE_LAVA, "Fire/Campfire %s%% \u00b7 Lava %s%%");
        this.add(TheurgyConstants.I18n.JEI.CRUCIBLE_HEAT_HEATER_REFINED, "Heater %s%% \u00b7 Refined %s%%");
        this.add(TheurgyConstants.I18n.JEI.CRUCIBLE_HEAT_SUBLIMATED, "Sublimated %s%%");
        this.add(TheurgyConstants.I18n.JEI.CRUCIBLE_GRINDER_BONUS, "Grinder (ground ore only): +%s%%");
        this.add(TheurgyConstants.I18n.JEI.CRUCIBLE_AIDS, "Aids (ground ore only): +%s%% Salt, +%s%% Crude Mercury");
        this.add(TheurgyConstants.I18n.JEI.CRUCIBLE_CAP, "Hard cap: %s%%");
        this.add(TheurgyConstants.I18n.JEI.CRUCIBLE_FIXED_YIELD, "Fixed yield: %s%% (unaffected by heat, Grinder or aids)");

        this.add("config.jade.plugin_theurgy.mercury_flux", "Theurgy Mercury Flux");

        //Apparatus multiblock roles and diagnostics
        this.add("theurgy.apparatus.role.heater", "Heater");
        this.add("theurgy.apparatus.role.tank", "Tank");
        this.add("theurgy.apparatus.role.calcination_kiln", "Calcination Kiln");
        this.add("theurgy.apparatus.role.crucible", "Crucible");
        this.add("theurgy.apparatus.role.crystallizer", "Crystallizer");
        this.add("theurgy.apparatus.role.steam_engine", "Steam Engine");
        this.add("theurgy.apparatus.role.mercurial_engine", "Mercurial Engine");
        this.add("theurgy.apparatus.role.mercurial_engine_pedestal", "Mercurial Engine Pedestal");
        this.add("theurgy.apparatus.motion.mercurial_engine.no_pedestal", "Mercurial Engine at (%s) has no pedestal below it.");
        this.add("theurgy.apparatus.diagnostic.mercurial_engine_pedestal.no_engine", "Mercurial Engine Pedestal at (%s) has no mercurial engine above it.");
        this.add("theurgy.apparatus.role.boiler", "Boiler");
        this.add("theurgy.apparatus.motion.idle", "Motion: running idle, nothing needs power.");
        this.add("theurgy.apparatus.motion.summary", "Motion: %s of %s units supplied (%s%%).");
        this.add("theurgy.apparatus.motion.starved.steam", "Steam Engine at (%s) has no fuel: no steam in the network.");
        this.add("theurgy.apparatus.motion.starved.flux", "Mercurial Engine at (%s) has no fuel: no mercury flux.");
        this.add("theurgy.apparatus.motion.hand_crank.unwound", "Hand Crank at (%s) is unwound. Hold right-click to wind it.");
        this.add("theurgy.apparatus.motion.hand_crank_unwound", "Consumer at (%s) has an unwound Hand Crank.");
        this.add("theurgy.apparatus.motion.no_pulley", "Machine at (%s) has no pulley. Place a pulley on one of its free sides.");
        this.add("theurgy.apparatus.motion.no_belt", "Pulley of the machine at (%s) has no drive belt.");
        this.add("theurgy.apparatus.motion.no_engine", "Drive belt of the machine at (%s) does not reach an engine.");
        this.add("theurgy.apparatus.motion.switched_off", "Engine driving the machine at (%s) is switched off by redstone.");
        this.add("theurgy.apparatus.motion.boiler.no_heater", "Boiler at (%s) has no heater below it.");
        this.add("theurgy.apparatus.motion.boiler.no_water", "Boiler at (%s) has no water.");
        this.add("theurgy.apparatus.motion.boiler.no_heat", "Boiler at (%s) has no heat.");
        this.add("theurgy.apparatus.motion.boiler.full", "Boiler at (%s) has a full steam buffer.");
        this.add("theurgy.apparatus.motion.boiler.running", "Boiler at (%s) is producing steam.");
        this.add("theurgy.apparatus.motion.engine.switched_off", "Engine at (%s) is switched off by redstone.");
        this.add("theurgy.apparatus.motion.engine.no_load", "Engine at (%s) is running idle: nothing needs power.");
        this.add("theurgy.apparatus.role.bellows", "Bellows");
        this.add("theurgy.apparatus.motion.bellows.no_motion", "Bellows at (%s) has no motion (needs a Steam Engine, Mercurial Engine or wound Hand Crank).");
        this.add("theurgy.apparatus.motion.bellows.no_heater", "Bellows at (%s) is not pointing at a heater.");
        this.add("theurgy.apparatus.role.grinder", "Grinder");
        this.add("theurgy.apparatus.role.hand_crank", "Wind-Up Hand Crank");
        this.add("theurgy.apparatus.role.pump", "Pump");
        this.add("theurgy.apparatus.motion.pump.no_source", "Pump at (%s) has no water source below it.");
        this.add("theurgy.apparatus.motion.pump.full", "Pump at (%s) has no room in the network tanks.");
        this.add("theurgy.apparatus.motion.pump.running", "Pump at (%s) is pumping water into the tanks.");
        this.add("theurgy.apparatus.motion.pump.idle", "Pump at (%s) is idle.");
        this.add("theurgy.apparatus.kiln.stage_grinding", "Grinding: %s ticks per item, %s grinder(s)");
        this.add("theurgy.apparatus.kiln.stage.grinding", "grinding");
        this.add("theurgy.apparatus.role.collector", "Collector");
        this.add("theurgy.apparatus.role.distillation_chamber", "Distillation Chamber");
        this.add("theurgy.apparatus.role.centrifuge_motor", "Centrifuge Motor");
        this.add("theurgy.apparatus.role.centrifuge_chamber", "Centrifuge Chamber");
        this.add("theurgy.apparatus.role.centrifuge_cap", "Centrifuge Cap");
        this.add("theurgy.apparatus.machine.distillation_chamber", "Distillation Apparatus");
        this.add("theurgy.apparatus.distillation.stage_grinding", "Grinding: %s ticks per item, %s grinder(s)");
        this.add("theurgy.apparatus.distillation.stage_distillation", "Distillation: %s ticks per item, %s tower(s)");
        this.add("theurgy.apparatus.distillation.stage_separation", "Separation: %s ticks per item, %s centrifuge(s)");
        this.add("theurgy.apparatus.distillation.bottleneck", "Bottleneck: %s");
        this.add("theurgy.apparatus.distillation.stage.grinding", "grinding");
        this.add("theurgy.apparatus.distillation.stage.distillation", "distillation");
        this.add("theurgy.apparatus.distillation.stage.separation", "separation");
        this.add("theurgy.apparatus.distillation.blocked.not_running", "Not running: needs a complete network with a heater below a distillation chamber, a grinder, a 3-block centrifuge, and a collector.");
        this.add("theurgy.apparatus.distillation.blocked.no_motion", "Centrifuge has no motion (needs a Steam Engine, Mercurial Engine or wound Hand Crank).");
        this.add("theurgy.apparatus.distillation.blocked.collector_full", "Separation is done, but the collectors are full.");
        this.add("theurgy.apparatus.role.maceration_vessel", "Maceration Vessel");
        this.add("theurgy.apparatus.machine.maceration_vessel", "Liquefaction Apparatus");
        this.add("theurgy.apparatus.liquefaction.stage_grinding", "Grinding: %s ticks per item, %s grinder(s)");
        this.add("theurgy.apparatus.liquefaction.stage_maceration", "Maceration: %s ticks per item, %s vessel(s)");
        this.add("theurgy.apparatus.liquefaction.stage_separation", "Separation: %s ticks per item, %s centrifuge(s)");
        this.add("theurgy.apparatus.liquefaction.bottleneck", "Bottleneck: %s");
        this.add("theurgy.apparatus.liquefaction.stage.grinding", "grinding");
        this.add("theurgy.apparatus.liquefaction.stage.maceration", "maceration");
        this.add("theurgy.apparatus.liquefaction.stage.separation", "separation");
        this.add("theurgy.apparatus.liquefaction.blocked.not_running", "Not running: needs a complete network with a heater below a maceration vessel, a grinder, a tank, a 3-block centrifuge, and a collector.");
        this.add("theurgy.apparatus.liquefaction.blocked.no_solvent", "Waiting for %s mB of %s in the tanks.");
        this.add("theurgy.apparatus.liquefaction.blocked.not_enough_input", "Need %s input item (%s present).");
        this.add("theurgy.apparatus.liquefaction.blocked.no_motion", "Centrifuge has no motion (needs a Steam Engine, Mercurial Engine or wound Hand Crank).");
        this.add("theurgy.apparatus.liquefaction.blocked.collector_full", "Separation is done, but the collectors are full.");
        this.add("theurgy.apparatus.liquefaction.solvent_fallback", "solvent");
        this.add("theurgy.apparatus.role.pelican_vessel", "Pelican Vessel");
        this.add("theurgy.apparatus.role.pelican_siphon", "Pelican Siphon");
        this.add("theurgy.apparatus.role.sal_ammoniac_accumulator", "Sal Ammoniac Accumulator");
        this.add("theurgy.apparatus.role.sal_ammoniac_condenser", "Sal Ammoniac Condenser");
        this.add("theurgy.apparatus.role.incubation_chamber", "Incubation Chamber");
        this.add("theurgy.apparatus.role.incubation_pedestal", "Incubation Pedestal");
        this.add("theurgy.apparatus.role.divination_cradle", "Divination Cradle");
        this.add("theurgy.apparatus.role.digestion_vessel", "Digestion Vessel");
        this.add("theurgy.apparatus.role.fermenter", "Fermenter");
        this.add("theurgy.apparatus.role.aludel", "Aludel");
        this.add("theurgy.apparatus.role.reformation_still", "Reformation Still");
        this.add("theurgy.apparatus.role.salt_vessel", "Salt Vessel");
        this.add("theurgy.apparatus.role.mercury_vessel", "Mercury Vessel");
        this.add("theurgy.apparatus.role.sulfur_vessel", "Sulfur Vessel");
        this.add("theurgy.apparatus.role.sulfur_regulator", "Sulfur Regulator");
        this.add("theurgy.apparatus.role.salt_selector", "Salt Selector");
        this.add("theurgy.apparatus.role.mercury_selector", "Mercury Selector");
        this.add("theurgy.apparatus.role.coagulation_mold", "Coagulation Mold");
        this.add("theurgy.apparatus.role.flux_coil", "Flux Coil");
        this.add("theurgy.apparatus.role.mercury_flux_battery", "Mercury Flux Battery");
        this.add("theurgy.apparatus.role.excitation_coil", "Excitation Coil");
        this.add("theurgy.apparatus.machine.catalysation", "Mercury Catalyst");
        this.add("theurgy.apparatus.catalysation.status.parts", "Excitation Coils: %s, Grinders: %s, Linked Coils: %s, Active Jobs: %s");
        this.add("theurgy.apparatus.catalysation.status.rate", "Output: %s");
        this.add("theurgy.apparatus.catalysation.hud.status", "%s flux/t, %s active job(s), %s linked coil(s)");
        this.add("theurgy.apparatus.catalysation.blocked.bank_full", "The linked receiver is full. Generation resumes once space is free.");
        this.add("theurgy.apparatus.catalysation.blocked.no_target", "No linked receiver. Use a Mercurial Wand to link to a Mercury Flux Receiver.");
        this.add("theurgy.apparatus.catalysation.blocked.redstone", "Redstone signal pauses all excitation coils.");
        this.add("theurgy.apparatus.catalysation.blocked.unknown_item", "This item cannot be catalysed.");
        this.add("theurgy.apparatus.catalysation.diagnostic.shared_bank", "This battery bank is shared with another machine (%s). Give each machine its own separate battery bank.");
        this.add("theurgy.apparatus.catalysation.hint.ground_bonus", "A powered grinder pre-grinds items for more speed and +%s%% mercury flux.");
        this.add("theurgy.apparatus.machine.sal_ammoniac_accumulator", "Sal Ammoniac Apparatus");
        this.add("theurgy.apparatus.machine.incubation_chamber", "Incubation Apparatus");
        this.add("theurgy.apparatus.machine.divination_cradle", "Divination Cradle");
        this.add("theurgy.apparatus.divination_cradle.status.no_rod", "Insert a divination rod.");
        this.add("theurgy.apparatus.divination_cradle.status.unknown_signature", "No recipe has this signature.");
        this.add("theurgy.apparatus.divination_cradle.status.nothing_to_find", "Nothing to find for this signature.");
        this.add("theurgy.apparatus.divination_cradle.status.tier_too_low", "The rod tier is too low to attune to %s.");
        this.add("theurgy.apparatus.divination_cradle.status.not_allowed", "The rod cannot be attuned to %s.");
        this.add("theurgy.apparatus.divination_cradle.status.attuning", "Attuning to %s (%s%%)");
        this.add("theurgy.apparatus.divination_cradle.status.attuned", "Attuned to %s");
        this.add("theurgy.apparatus.machine.digestion_vessel", "Digestion Apparatus");
        this.add("theurgy.apparatus.digestion.jei.crystallizer", "Needs Crystallizer");
        this.add("theurgy.apparatus.digestion.status.target", "Target salt: %s");
        this.add("theurgy.apparatus.digestion.status.none", "No target salt set");
        this.add("theurgy.apparatus.digestion.target_cleared", "Target salt cleared.");
        this.add("theurgy.apparatus.digestion.status.parts", "Towers: %s, Pelicans: %s, Crystallizers: %s");
        this.add("theurgy.apparatus.digestion.blocked.no_target", "No target salt selected. Right-click the front with an empty hand.");
        this.add("theurgy.apparatus.digestion.blocked.not_a_salt", "Input must be a principle salt.");
        this.add("theurgy.apparatus.digestion.blocked.same_domain", "Input is already %s salt.");
        this.add("theurgy.apparatus.digestion.blocked.multi_hop", "Cannot jump directly from %s to %s (one hop max).");
        this.add("theurgy.apparatus.digestion.blocked.needs_crystallizer", "Conversions involving tier 3-4 salts need a Crystallizer.");
        this.add("theurgy.apparatus.digestion.blocked.not_enough_input", "Need %s input salt (%s present).");
        this.add("theurgy.apparatus.digestion.blocked.collector_full", "Collector is full.");
        this.add("theurgy.apparatus.digestion.blocked.no_water", "Water bath has no water.");
        this.add("theurgy.apparatus.digestion.blocked.no_heat", "Heater below the boiler has no heat.");
        this.add("theurgy.apparatus.machine.fermentation", "Fermentation Apparatus");
        this.add("theurgy.apparatus.fermentation.jei.motion", "Needs Motion");
        this.add("theurgy.apparatus.fermentation.status.parts", "Fermenters: %s, Grinders: %s, Active: %s");
        this.add("theurgy.apparatus.fermentation.blocked.no_motion", "Grinder has no motion. Connect a drive belt to a running engine or mount a wound Hand Crank.");
        this.add("theurgy.apparatus.fermentation.blocked.no_water", "Not enough water in the tank.");
        this.add("theurgy.apparatus.fermentation.blocked.collector_full", "Collector is full.");
        this.add("theurgy.apparatus.fermentation.blocked.unknown_item", "This item cannot be fermented.");
        this.add("theurgy.apparatus.fermentation.blocked.not_enough_input", "Need %s input item (%s present).");
        this.add("theurgy.apparatus.machine.exaltation", "Exaltation Apparatus");
        this.add("theurgy.apparatus.exaltation.status.parts", "Aludels: %s, Centrifuges: %s, Active: %s");
        this.add("theurgy.apparatus.exaltation.blocked.unknown_item", "This item cannot be exalted.");
        this.add("theurgy.apparatus.exaltation.blocked.not_enough_input", "Need %s input mercury (%s present).");
        this.add("theurgy.apparatus.exaltation.blocked.collector_full", "Collector is full.");
        this.add("theurgy.apparatus.exaltation.blocked.no_motion", "Centrifuge has no motion (needs a Steam Engine, Mercurial Engine or wound Hand Crank).");
        this.add("theurgy.apparatus.machine.reformation", "Reformation Apparatus");
        this.add("theurgy.apparatus.reformation.status.target", "Target aspect: %s");
        this.add("theurgy.apparatus.reformation.status.no_target", "No target aspect selected.");
        this.add("theurgy.apparatus.reformation.target_cleared", "Target aspect cleared.");
        this.add("theurgy.apparatus.reformation.status.parts", "Stills: %s, Crystallizers: %s, Active: %s");
        this.add("theurgy.apparatus.reformation.blocked.no_target", "No target aspect selected. Right-click the Crystallizer front with an empty hand.");
        this.add("theurgy.apparatus.reformation.blocked.same_aspect", "Input is already %s sulfur.");
        this.add("theurgy.apparatus.reformation.blocked.unknown_item", "This item cannot be reformed.");
        this.add("theurgy.apparatus.reformation.blocked.collector_full", "Collector is full.");
        this.add("theurgy.apparatus.reformation.blocked.needs_flux_coil", "Needs a flux coil below the Reformation Still.");
        this.add("theurgy.apparatus.reformation.blocked.needs_flux", "The flux coil below the Reformation Still is out of mercury flux.");
        this.add("theurgy.apparatus.reformation.hint.crystallizer", "Crystallizer front: cycle target; sneak-click: clear; sulfur click: set target.");
        this.add("theurgy.apparatus.incubation.hud.unset", "Unset");
        this.add("theurgy.apparatus.incubation.hud.regulator_unset", "No sulfur type set");
        this.add("theurgy.apparatus.incubation.hud.vessel", "%s, %s stored");
        this.add("theurgy.apparatus.incubation.hud.regulator", "%s × %s");
        this.add("theurgy.apparatus.incubation.hud.regulator_hint.set", "Right-click centre frame: cycle sulfur");
        this.add("theurgy.apparatus.incubation.hud.regulator_hint.dial", "Right-click elsewhere: change parts");
        this.add("theurgy.apparatus.incubation.hud.regulator_hint.clear", "Sneak + right-click: clear sulfur");
        this.add("theurgy.apparatus.incubation.hud.regulator_hint.debug", "Sneak + right-click while unset: debug");
        this.add("theurgy.apparatus.incubation.hud.salt_selector_unset", "No salt type set");
        this.add("theurgy.apparatus.incubation.hud.salt_selector", "%s");
        this.add("theurgy.apparatus.incubation.hud.salt_selector_hint.cycle", "Right-click: cycle salt");
        this.add("theurgy.apparatus.incubation.hud.salt_selector_hint.clear", "Sneak + right-click: clear salt");
        this.add("theurgy.apparatus.incubation.hud.salt_selector_hint.debug", "Sneak + right-click while unset: debug");
        this.add("theurgy.apparatus.incubation.hud.mercury_selector_unset", "No mercury type set");
        this.add("theurgy.apparatus.incubation.hud.mercury_selector", "%s");
        this.add("theurgy.apparatus.incubation.hud.mercury_selector_hint.cycle", "Right-click: cycle mercury");
        this.add("theurgy.apparatus.incubation.hud.mercury_selector_hint.clear", "Sneak + right-click: clear mercury");
        this.add("theurgy.apparatus.incubation.hud.mercury_selector_hint.debug", "Sneak + right-click while unset: debug");
        this.add("theurgy.apparatus.incubation.diagnostic.target", "Target: %s (%s%% yield)");
        this.add("theurgy.apparatus.incubation.diagnostic.no_recipe_yield", "Nothing has this signature (%s%% yield)");
        this.add("theurgy.apparatus.incubation.hint.pelican", "Tip: Add a pelican pair for +%s%% yield.");
        this.add("theurgy.apparatus.incubation.hint.mold", "Tip: Add a coagulation mold for +%s%% yield.");
        this.add("theurgy.apparatus.incubation.hint.hotter_heat", "Tip: Hotter heat (Mercurial Heater or powered bellows) gives more mold yield.");
        this.add("theurgy.apparatus.incubation.blocked.too_many_regulators", "Too many sulfur regulators (%s, max %s).");
        this.add("theurgy.apparatus.incubation.blocked.too_many_salt_selectors", "Too many salt selectors (%s, expected 1).");
        this.add("theurgy.apparatus.incubation.blocked.too_many_mercury_selectors", "Too many mercury selectors (%s, expected 1).");
        this.add("theurgy.apparatus.incubation.blocked.missing_salt_selector", "Missing salt selector.");
        this.add("theurgy.apparatus.incubation.blocked.missing_mercury_selector", "Missing mercury selector.");
        this.add("theurgy.apparatus.incubation.blocked.salt_selector_unset", "Salt selector is unset.");
        this.add("theurgy.apparatus.incubation.blocked.mercury_selector_unset", "Mercury selector is unset.");
        this.add("theurgy.apparatus.incubation.blocked.no_regulators", "Missing sulfur regulator.");
        this.add("theurgy.apparatus.incubation.blocked.no_salt_vessel", "No salt vessel for %s.");
        this.add("theurgy.apparatus.incubation.blocked.no_mercury_vessel", "No mercury vessel for %s.");
        this.add("theurgy.apparatus.incubation.blocked.no_sulfur_vessel", "No sulfur vessel for %s.");
        this.add("theurgy.apparatus.incubation.blocked.regulator_unset", "A sulfur regulator is unset.");
        this.add("theurgy.apparatus.incubation.blocked.duplicate_aspect", "Duplicate sulfur aspect: %s.");
        this.add("theurgy.apparatus.incubation.blocked.no_recipe", "Nothing has this signature.");
        this.add("theurgy.apparatus.incubation.blocked.collector_full", "Collector is full.");
        this.add("theurgy.apparatus.incubation.blocked.not_enough", "Not enough %s.");
        this.add("theurgy.apparatus.incubation.blocked.cold", "Heater is cold.");
        this.add("theurgy.apparatus.incubation.blocked.no_glass", "Place the Incubation Chamber glass on top of the pedestal. Work pauses without it.");
        this.add("theurgy.apparatus.incubation.blocked.needs_heat_tier", "Needs higher heat for %s mercury.");
        this.add("theurgy.apparatus.incubation.blocked.needs_flux_coil", "Needs an adjacent flux coil.");
        this.add("theurgy.apparatus.incubation.blocked.needs_flux", "Flux coil is out of mercury flux.");
        this.add("theurgy.apparatus.machine.power_plant", "Power Plant");
        this.add("theurgy.apparatus.sal_ammoniac.stage_circulation", "Circulation: %s ticks per item, %s pelican(s)");
        this.add("theurgy.apparatus.sal_ammoniac.stage_separation", "Separation: %s ticks per item, %s centrifuge(s)");
        this.add("theurgy.apparatus.sal_ammoniac.bottleneck", "Bottleneck: %s");
        this.add("theurgy.apparatus.sal_ammoniac.stage.circulation", "circulation");
        this.add("theurgy.apparatus.sal_ammoniac.stage.separation", "separation");
        this.add("theurgy.apparatus.sal_ammoniac.blocked.not_running", "Not running: needs a complete network with a side-by-side pelican, a 3-block centrifuge, and a sal ammoniac condenser above a sal ammoniac accumulator.");
        this.add("theurgy.apparatus.sal_ammoniac.blocked.no_evaporant", "Waiting for %s mB of %s in the tanks.");
        this.add("theurgy.apparatus.sal_ammoniac.blocked.no_motion", "Centrifuge has no motion (needs a Steam Engine, Mercurial Engine or wound Hand Crank).");
        this.add("theurgy.apparatus.sal_ammoniac.blocked.tank_full", "Separation is done, but the sal ammoniac accumulators are full.");
        this.add("theurgy.apparatus.sal_ammoniac.evaporant_fallback", "evaporant");
        this.add("theurgy.apparatus.pelican.rejected.no_recipe", "%s cannot be circulated in the Pelican.");
        this.add("theurgy.apparatus.tank.rejected.wrong_fluid", "The Tank already holds a different fluid.");
        this.add("theurgy.apparatus.tank.rejected.no_room", "The Tank does not have enough room for that.");
        this.add("theurgy.apparatus.motion.centrifuge_motor.no_motion", "Centrifuge Motor at (%s) has no motion (needs a Steam Engine, Mercurial Engine or wound Hand Crank).");
        this.add("theurgy.apparatus.machine.calcination_kiln", "Calcination Kiln Apparatus");
        this.add("theurgy.apparatus.machine.crucible", "Crucible Apparatus");
        this.add("theurgy.apparatus.crucible.blocked.not_running", "Not running: the network contains another machine type. Give the Crucible its own brass pipes.");
        this.add("theurgy.apparatus.kiln.stage_calcination", "Calcination: %s ticks per item, %s tower(s)");
        this.add("theurgy.apparatus.kiln.stage_crystallization", "Crystallization: %s ticks per item, %s crystallizer(s)");
        this.add("theurgy.apparatus.kiln.bottleneck", "Bottleneck: %s");
        this.add("theurgy.apparatus.kiln.stage.calcination", "calcination");
        this.add("theurgy.apparatus.kiln.stage.crystallization", "crystallization");
        this.add("theurgy.apparatus.kiln.blocked.not_running", "Not running: needs a complete network with a heater below a kiln.");
        this.add("theurgy.apparatus.kiln.blocked.no_fuel", "Heater at (%s) has no fuel.");
        this.add("theurgy.apparatus.kiln.blocked.no_flux", "Mercurial Heater at (%s) has no mercury flux.");
        this.add("theurgy.apparatus.kiln.blocked.not_enough_input", "Need %s input item (%s present).");
        this.add("theurgy.apparatus.kiln.blocked.collector_full", "Crystallization is done, but the collectors are full.");
        this.add("theurgy.apparatus.kiln.blocked.no_water", "Waiting for %s mB of water in the tanks.");
        this.add("theurgy.apparatus.diagnostic.no_controller", "No machine controller found in this network.");
        this.add("theurgy.apparatus.diagnostic.header", "%s - %s");
        this.add("theurgy.apparatus.diagnostic.badge.valid", "[Valid]");
        this.add("theurgy.apparatus.diagnostic.badge.invalid", "[Invalid]");
        this.add("theurgy.apparatus.diagnostic.parts_summary", "Parts: %s");
        this.add("theurgy.apparatus.hud.title_with_block", "%s (%s)");
        this.add("theurgy.apparatus.hud.not_connected", "Not connected to a machine");
        this.add("theurgy.apparatus.hud.valid", "Valid");
        this.add("theurgy.apparatus.hud.invalid", "Invalid");
        this.add("theurgy.apparatus.hud.debug_hint", "Right-click with empty hand to debug");
        this.add("theurgy.apparatus.hud.progress", "Progress: %s%%");
        this.add("theurgy.apparatus.hud.fluid", "%s: %s / %s mB");
        this.add("theurgy.apparatus.hud.fluid_empty", "Empty: 0 / %s mB");
        this.add("theurgy.apparatus.hud.mercury_flux", "Mercury Flux: %s / %s MF");
        this.add("theurgy.apparatus.hud.mercury_flux_bank", "Mercury Flux: %s / %s MF (%s blocks)");
        this.add("theurgy.apparatus.hud.mercury_flux_flow", "Flux Flow: %s MF/t");
        this.add("theurgy.apparatus.hud.mercury_flux_colour", "Colour: %s");
        this.add("theurgy.logistics.colour.uncoloured", "Uncoloured");
        this.add(TheurgyConstants.I18n.Message.LOGISTICS_CONNECTOR_PUTS_IN, "Connector now puts in");
        this.add(TheurgyConstants.I18n.Message.LOGISTICS_CONNECTOR_TAKES_OUT, "Connector now takes out");
        this.add(TheurgyConstants.I18n.Message.LOGISTICS_COLOUR_SET, "Colour set to %s");
        this.add(TheurgyConstants.I18n.Message.LOGISTICS_COLOUR_RESET, "Colour reset (uncoloured)");
        this.add("theurgy.apparatus.hud.mercury_flux_transmitter.no_target", "Target: none");
        this.add("theurgy.apparatus.hud.mercury_flux_transmitter.target", "Target: %s (%s, %s, %s)");
        this.add("theurgy.apparatus.hud.mercury_flux_relay.receiving", "Receiving from: %s (%s, %s, %s)");
        this.add("theurgy.apparatus.hud.mercury_flux_receiver.connected", "Feeding: %s (%s, %s, %s)");
        this.add("theurgy.apparatus.hud.mercury_flux_receiver.not_connected", "Not connected to a machine");
        this.add("theurgy.apparatus.hud.mercury_flux_receiver.receiving", "Receiving from: %s (%s, %s, %s)");
        this.add("theurgy.apparatus.hud.mercury_flux_connector.targets", "Targets: %s");
        this.add("theurgy.apparatus.mercury_flux_transmitter.status.active", "Transferring mercury flux");
        this.add("theurgy.apparatus.mercury_flux_transmitter.status.disabled", "Switched off by redstone");
        this.add("theurgy.apparatus.mercury_flux_transmitter.status.no_target", "No target selected");
        this.add("theurgy.apparatus.mercury_flux_transmitter.status.out_of_range", "Target is out of range (maximum 16 blocks)");
        this.add("theurgy.apparatus.mercury_flux_transmitter.status.blocked", "Line of sight to the target is blocked");
        this.add("theurgy.apparatus.mercury_flux_transmitter.status.loop", "Target would create a relay loop");
        this.add("theurgy.apparatus.mercury_flux_transmitter.status.no_flux", "No mercury flux in the buffer");
        this.add("theurgy.apparatus.mercury_flux_transmitter.status.target_full", "Target cannot accept mercury flux right now");
        this.add("theurgy.apparatus.mercury_flux_transmitter.status.needs_receiver", "Place a Mercury Flux Receiver on the target block");
        this.add("theurgy.apparatus.mercury_flux_transmitter.status.target_invalid", "Target cannot receive mercury flux");
        this.add("theurgy.apparatus.mercury_flux_receiver.status.active", "Transferring mercury flux");
        this.add("theurgy.apparatus.mercury_flux_receiver.status.disabled", "Switched off by redstone");
        this.add("theurgy.apparatus.mercury_flux_receiver.status.no_machine", "Not attached to a machine");
        this.add("theurgy.apparatus.mercury_flux_receiver.status.unsuitable_side", "This side cannot accept a flux receiver");
        this.add("theurgy.apparatus.mercury_flux_receiver.status.no_flux", "No mercury flux in the buffer");
        this.add("theurgy.apparatus.mercury_flux_receiver.status.target_full", "Machine cannot accept mercury flux right now");
        this.add("theurgy.apparatus.mercury_flux_connector.status.disabled", "Switched off by redstone");
        this.add("theurgy.apparatus.mercury_flux_connector.status.legacy_disabled", "Still switched off from before the update - pulse it with redstone to switch it back on");
        this.add("theurgy.apparatus.mercury_flux_connector.status.no_targets", "No flux targets in this colour network");
        this.add("theurgy.apparatus.mercury_flux_connector.status.no_flux", "No mercury flux in the buffer");
        this.add("theurgy.apparatus.mercury_flux_connector.status.targets_full", "Targets cannot accept mercury flux right now");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + "transferring", "Transferring");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + "waiting", "Waiting to transfer");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + "redstone_disabled", "Switched off by redstone");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + "legacy_disabled", "Still switched off from before the update - pulse it with redstone to switch it back on");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + "no_wire", "No wire connected");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + "no_inventory", "Target has no inventory");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + "no_tank", "Target has no tank");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + "no_matching_connector", "No matching connector of this colour");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + "nothing_to_move", "Nothing to move");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + "filter_blocked", "Filter lets nothing through");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_STATUS_PREFIX + "destinations_full", "Destinations full");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_HUD_DIRECTION, "Direction: %s");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_HUD_PUTS_IN, "Puts in");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_HUD_TAKES_OUT, "Takes out");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_HUD_TARGET, "Target: %s (%s, %s, %s)");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_HUD_SIDE, "Side: %s");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_HUD_FILTER, "Filter: %s");
        this.add(TheurgyConstants.I18n.Message.CONNECTOR_HUD_FILTER_NONE, "None");
        this.add(TheurgyConstants.I18n.Message.LOGISTICS_NODE_WIRES, "Wires: %s");
        this.add(TheurgyConstants.I18n.Message.LOGISTICS_NODE_CONNECTORS, "Connectors: %s");
        this.add("theurgy.jade.mercury_flux_bank_blocks", "Bank: %s blocks");
        this.add("theurgy.apparatus.hud.item_count", "%s x%s");
        this.add("theurgy.apparatus.hud.error.needs_pipe", "Requires a brass pipe connection.");
        this.add("theurgy.apparatus.hud.error.adjacency", "Needs a %s directly %s of it.");
        this.add("theurgy.apparatus.hud.error.bellows.no_heater", "Not pointing at a heater.");
        this.add("theurgy.apparatus.hud.error.bellows.no_motion", "No motion (needs a Steam Engine, Mercurial Engine or wound Hand Crank).");
        this.add("theurgy.apparatus.hud.error.motion.no_pulley", "No pulley or mounted Hand Crank.");
        this.add("theurgy.apparatus.hud.error.motion.no_belt", "No drive belt.");
        this.add("theurgy.apparatus.hud.error.motion.no_engine", "Drive belt does not reach an engine.");
        this.add("theurgy.apparatus.hud.error.motion.switched_off", "Engine is switched off by redstone.");
        this.add("theurgy.apparatus.pulley.load", "Load: %s%%.");
        this.add("theurgy.apparatus.pulley.belts", "Drive belts: %s of %s.");
        this.add("theurgy.apparatus.pulley.group", "Connected machines: %s of %s motion units supplied (%s%%).");
        this.add("theurgy.apparatus.motion.engine_group", "Engine at (%s) drives connected machines: %s of %s motion units supplied (%s%%).");
        this.add("theurgy.apparatus.hud.error.motion.no_fuel", "Engine has no fuel.");
        this.add("theurgy.apparatus.hud.error.motion.hand_crank_unwound", "Hand Crank is unwound.");
        this.add("theurgy.apparatus.hud.part.powered", "Powered");
        this.add("theurgy.apparatus.hud.boiler.water_bath", "Water Bath");
        this.add("theurgy.apparatus.hud.part.idle", "Running idle: nothing needs power.");
        this.add("theurgy.apparatus.hud.part.no_belt", "No drive belt.");
        this.add("theurgy.apparatus.hud.part.no_engine", "Drive belt does not reach an engine.");
        this.add("theurgy.apparatus.hud.part.switched_off", "Engine is switched off by redstone.");
        this.add("theurgy.apparatus.hud.part.no_fuel", "Engine has no fuel.");
        this.add("theurgy.apparatus.hud.part.overloaded", "Engine is overloaded.");
        this.add("theurgy.apparatus.hud.pump.full", "Full");
        this.add("theurgy.apparatus.hud.pump.running", "Pumping");
        this.add("theurgy.apparatus.hud.pump.idle", "Idle");
        this.add("theurgy.apparatus.hud.error.pump.no_source", "No fluid source below.");
        this.add("theurgy.apparatus.hud.error.boiler.no_heater", "No heater below.");
        this.add("theurgy.apparatus.hud.error.boiler.no_water", "No water.");
        this.add("theurgy.apparatus.hud.error.boiler.no_heat", "No heat.");
        this.add("theurgy.apparatus.hud.error.engine.switched_off", "Switched off by redstone.");
        this.add("theurgy.apparatus.hud.error.steam_engine.no_steam", "No steam in network.");
        this.add("theurgy.apparatus.hud.error.mercurial_engine.no_pedestal", "No pedestal below.");
        this.add("theurgy.apparatus.hud.error.mercurial_engine_pedestal.no_engine", "No mercurial engine above.");
        this.add("theurgy.apparatus.hud.error.mercurial_engine.no_flux", "No mercury flux.");
        this.add("theurgy.apparatus.hud.error.grinder.no_motion", "No motion (needs a Steam Engine, Mercurial Engine or wound Hand Crank).");
        this.add("theurgy.apparatus.grinder.rejected.linked_machine", "Grinder is linked to %s \u2014 cannot grind %s.");
        this.add("theurgy.apparatus.grinder.rejected.no_recipe", "%s cannot be ground.");
        this.add("theurgy.apparatus.grinder.rejected.crucible", "%s cannot be ground for the Crucible.");
        this.add("theurgy.apparatus.crucible.rejected.no_recipe", "%s cannot be refined or alloyed in the Crucible.");
        this.add("theurgy.apparatus.crucible.heat.fire", "Fire/Campfire");
        this.add("theurgy.apparatus.crucible.heat.lava", "Lava");
        this.add("theurgy.apparatus.crucible.heat.crude", "Heater (Crude)");
        this.add("theurgy.apparatus.crucible.heat.refined", "Refined");
        this.add("theurgy.apparatus.crucible.heat.sublimated", "Sublimated");
        this.add("theurgy.apparatus.crucible.status.no_heat", "No heat below (needs fire, lit campfire, lava, or a Heater).");
        this.add("theurgy.apparatus.crucible.status.heater_no_fuel", "Heater below has no fuel.");
        this.add("theurgy.apparatus.crucible.status.output_full", "Output is full.");
        this.add("theurgy.apparatus.crucible.status.working", "Refining %s (%s%% yield, %s%%).");
        this.add("theurgy.apparatus.crucible.status.idle", "Idle.");
        this.add("theurgy.apparatus.crucible.status.waiting_grind", "Waiting for the Grinder to grind raw ore.");
        this.add("theurgy.apparatus.crucible.status.waiting_grind_no_power", "Waiting for the Grinder to grind raw ore: no power.");
        this.add("theurgy.apparatus.crucible.status.waiting_grind_busy", "Waiting for the Grinder to grind raw ore: the Grinder is busy.");
        this.add("theurgy.apparatus.hud.crucible.waiting_grind", "Waiting for Grinder.");
        this.add("theurgy.apparatus.hud.crucible.waiting_grind_no_power", "Waiting for Grinder (no power).");
        this.add("theurgy.apparatus.hud.crucible.waiting_grind_busy", "Waiting for Grinder (busy).");
        this.add("theurgy.apparatus.hud.crucible.no_heat", "No heat source below.");
        this.add("theurgy.apparatus.hud.crucible.heater_no_fuel", "Heater below has no fuel.");
        this.add("theurgy.apparatus.hud.crucible.output_full", "Output full.");
        this.add("theurgy.apparatus.hud.crucible.working", "Refining.");
        this.add("theurgy.apparatus.hud.crucible.working_ground", "Refining ground ore.");
        this.add("theurgy.apparatus.hud.crucible.idle", "Idle.");
        this.add("theurgy.apparatus.hud.crucible.heat", "Heat: %s");
        this.add("theurgy.apparatus.hud.crucible.heat.none", "none");
        this.add("theurgy.apparatus.hud.crucible.yield", "Yield: %s%%");
        this.add("theurgy.apparatus.hud.crucible.yield_none", "Yield: \u2014");
        this.add("theurgy.apparatus.hud.crucible.aids", "Aids: %s, %s");
        this.add("theurgy.apparatus.hud.crucible.aid.name.salt", "Salt");
        this.add("theurgy.apparatus.hud.crucible.aid.name.mercury", "Crude Mercury");
        this.add("theurgy.apparatus.hud.crucible.aid.ready_helps", "%s ready (+%s%%)");
        this.add("theurgy.apparatus.hud.crucible.aid.ready_idle", "%s ready (no effect)");
        this.add("theurgy.apparatus.hud.crucible.aid.missing_helps", "%s missing (would help)");
        this.add("theurgy.apparatus.hud.crucible.aid.missing_idle", "%s missing");
        this.add("theurgy.hand_crank.needs_socket", "The Wind-Up Hand Crank attaches to a horizontal drive socket of a machine, gearbox or engine.");
        this.add("theurgy.apparatus.hand_crank.status.unwound", "Unwound \u2014 hold right-click to wind.");
        this.add("theurgy.apparatus.hand_crank.status.driving", "Driving: %ss / %ss remaining.");
        this.add("theurgy.apparatus.hand_crank.status.idle", "Wound: %ss / %ss (weight holds while idle).");
        this.add("theurgy.apparatus.hud.hand_crank.unwound", "Unwound \u2014 hold right-click to wind.");
        this.add("theurgy.apparatus.hud.hand_crank.driving", "Driving (%ss / %ss).");
        this.add("theurgy.apparatus.hud.hand_crank.idle", "Idle (%ss / %ss).");
        this.add("theurgy.apparatus.diagnostic.grinder.incompatible_item", "Grinder at %3$s holds %1$s, which cannot be ground for %2$s (right-click with empty hand to remove).");
        this.add("theurgy.apparatus.hud.error.grinder.incompatible_item", "%s cannot be ground for %s (right-click empty-handed to remove).");
        this.add("theurgy.apparatus.hud.error.centrifuge_motor.no_motion", "No motion (needs a Steam Engine, Mercurial Engine or wound Hand Crank).");
        this.add("theurgy.apparatus.hud.error.heater.no_fuel", "No fuel.");
        this.add("theurgy.apparatus.hud.error.heater.no_flux", "No mercury flux.");
        this.add("theurgy.subtitle.apparatus.collector_deposit", "Collector stores item");
        this.add("theurgy.apparatus.diagnostic.machine", "Machine: %s");
        this.add("theurgy.apparatus.diagnostic.valid", "Status: valid");
        this.add("theurgy.apparatus.diagnostic.invalid", "Status: invalid");
        this.add("theurgy.apparatus.diagnostic.not_loaded", "Network is incomplete: part of it is in an unloaded chunk.");
        this.add("theurgy.apparatus.diagnostic.too_large", "Network is too large (more than %s blocks).");
        this.add("theurgy.apparatus.diagnostic.mixed_machines", "Network contains more than one machine type: %s.");
        this.add("theurgy.apparatus.diagnostic.engines_separate", "Engines must be separate, use a belt: an engine cannot share a pipe network with another machine.");
        this.add("theurgy.apparatus.diagnostic.power_plant.no_steam_source", "Steam engine needs a boiler or a steam tank in its pipe network.");
        this.add("theurgy.apparatus.diagnostic.missing_role", "Missing %s: %s of %s required.");
        this.add("theurgy.apparatus.diagnostic.adjacency", "%s at (%s) needs a %s directly %s of it.");
        this.add("theurgy.apparatus.diagnostic.needs_pipe", "%s at (%s) requires a brass pipe connection.");
        this.add("theurgy.apparatus.diagnostic.secondary", "Not the master of this machine; the master controller is at (%s).");
        this.add("theurgy.apparatus.diagnostic.role_count", "%s parts: %s");
        this.add("theurgy.apparatus.diagnostic.pipe_count", "Brass pipes: %s");

        this.addItemTag(ItemTagRegistry.GEMS_SAL_AMMONIAC, "Sal Ammoniac Gems");
        this.addItemTag(ItemTagRegistry.ORES_SAL_AMMONIAC, "Sal Ammoniac Ores");
        this.addItemTag(ItemTagRegistry.SUGARS, "Sugars");
        this.addItemTag(ItemTagRegistry.FERMENTATION_STARTERS, "Fermentation Starters");

        this.addItemTag(ItemTagRegistry.ALCHEMICAL_MERCURIES, "Alchemical Mercuries");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_NITERS, "Alchemical Niters");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SALTS, "Alchemical Salts");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_AND_NITERS, "Alchemical Sulfurs and Niters");

        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS, "Alchemical Sulfurs");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_ABUNDANT, "Alchemical Sulfurs: Abundant");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_COMMON, "Alchemical Sulfurs: Common");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_RARE, "Alchemical Sulfurs: Rare");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_PRECIOUS, "Alchemical Sulfurs: Precious");

        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_EARTHEN_MATTERS, "Alchemical Sulfurs: Earthen Matters");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_EARTHEN_MATTERS_ABUNDANT, "Alchemical Sulfurs: Abundant Earthen Matters");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_EARTHEN_MATTERS_COMMON, "Alchemical Sulfurs: Common Earthen Matters");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_EARTHEN_MATTERS_RARE, "Alchemical Sulfurs: Rare Earthen Matters");

        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_GEMS, "Alchemical Sulfurs: Gems");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_GEMS_ABUNDANT, "Alchemical Sulfurs: Abundant Gems");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_GEMS_COMMON, "Alchemical Sulfurs: Common Gems");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_GEMS_PRECIOUS, "Alchemical Sulfurs: Precious Gems");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_GEMS_RARE, "Alchemical Sulfurs: Rare Gems");

        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_METALS, "Alchemical Sulfurs: Metals");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_METALS_ABUNDANT, "Alchemical Sulfurs: Abundant Metals");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_METALS_COMMON, "Alchemical Sulfurs: Common Metals");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_METALS_PRECIOUS, "Alchemical Sulfurs: Precious Metals");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_METALS_RARE, "Alchemical Sulfurs: Rare Metals");

        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_OTHER_MINERALS, "Alchemical Sulfurs: Other Minerals");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_OTHER_MINERALS_ABUNDANT, "Alchemical Sulfurs: Abundant Other Minerals");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_OTHER_MINERALS_COMMON, "Alchemical Sulfurs: Common Other Minerals");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_OTHER_MINERALS_RARE, "Alchemical Sulfurs: Rare Other Minerals");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_OTHER_MINERALS_PRECIOUS, "Alchemical Sulfurs: Precious Other Minerals");

        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_LOGS, "Alchemical Sulfurs: Logs");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_LOGS_ABUNDANT, "Alchemical Sulfurs: Abundant Logs");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_LOGS_COMMON, "Alchemical Sulfurs: Common Logs");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_LOGS_RARE, "Alchemical Sulfurs: Rare Logs");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_LOGS_PRECIOUS, "Alchemical Sulfurs: Precious Logs");

        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_CROPS, "Alchemical Sulfurs: Crops");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_CROPS_ABUNDANT, "Alchemical Sulfurs: Abundant Crops");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_CROPS_COMMON, "Alchemical Sulfurs: Common Crops");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_CROPS_RARE, "Alchemical Sulfurs: Rare Crops");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_CROPS_PRECIOUS, "Alchemical Sulfurs: Precious Crops");

        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_HERBS, "Alchemical Sulfurs: Herbs");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_HERBS_ABUNDANT, "Alchemical Sulfurs: Abundant Herbs");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_HERBS_COMMON, "Alchemical Sulfurs: Common Herbs");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_HERBS_RARE, "Alchemical Sulfurs: Rare Herbs");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_HERBS_PRECIOUS, "Alchemical Sulfurs: Precious Herbs");

        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_ANIMALS, "Alchemical Sulfurs: Animal Parts");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_ANIMALS_ABUNDANT, "Alchemical Sulfurs: Abundant Animal Parts");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_ANIMALS_COMMON, "Alchemical Sulfurs: Common Animal Parts");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_ANIMALS_RARE, "Alchemical Sulfurs: Rare Animal Parts");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_ANIMALS_PRECIOUS, "Alchemical Sulfurs: Precious Animal Parts");

        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_MOBS, "Alchemical Sulfurs: Mob Drops");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_MOBS_ABUNDANT, "Alchemical Sulfurs: Abundant Mob Drops");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_MOBS_COMMON, "Alchemical Sulfurs: Common Mob Drops");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_MOBS_COMMON_FOR_AUTOMATIC_RECIPES, "Alchemical Sulfurs: Common Mob Drops");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_MOBS_RARE, "Alchemical Sulfurs: Rare Mob Drops");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_MOBS_RARE_FOR_AUTOMATIC_RECIPES, "Alchemical Sulfurs: Rare Mob Drops");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_MOBS_PRECIOUS, "Alchemical Sulfurs: Precious Mob Drops");
        this.addItemTag(ItemTagRegistry.ALCHEMICAL_SULFURS_MOBS_PRECIOUS_FOR_AUTOMATIC_RECIPES, "Alchemical Sulfurs: Precious Mob Drops");

        this.addItemTag(ItemTagRegistry.HIGH_MERCURY_GEMS, "High Mercury Gems");
        this.addItemTag(ItemTagRegistry.LOW_MERCURY_GEMS, "Low Mercury Gems");
        this.addItemTag(ItemTagRegistry.MEDIUM_MERCURY_GEMS, "Medium Mercury Gems");
        this.addItemTag(ItemTagRegistry.HIGH_MERCURY_METALS, "High Mercury Metals");
        this.addItemTag(ItemTagRegistry.LOW_MERCURY_METALS, "Low Mercury Metals");
        this.addItemTag(ItemTagRegistry.MEDIUM_MERCURY_METALS, "Medium Mercury Metals");
        this.addItemTag(ItemTagRegistry.HIGH_MERCURY_ORES, "High Mercury Ores");
        this.addItemTag(ItemTagRegistry.LOW_MERCURY_ORES, "Low Mercury Ores");
        this.addItemTag(ItemTagRegistry.MEDIUM_MERCURY_ORES, "Medium Mercury Ores");
        this.addItemTag(ItemTagRegistry.OTHER_MINERALS, "Other Minerals");
        this.addItemTag(ItemTagRegistry.LOW_MERCURY_OTHER_MINERALS, "Low Mercury Other Minerals");
        this.addItemTag(ItemTagRegistry.MEDIUM_MERCURY_OTHER_MINERALS, "Medium Mercury Other Minerals");
        this.addItemTag(ItemTagRegistry.HIGH_MERCURY_OTHER_MINERALS, "High Mercury Other Minerals");
        this.addItemTag(ItemTagRegistry.LOW_MERCURY_RAW_MATERIALS, "Low Mercury Raw Materials");
        this.addItemTag(ItemTagRegistry.MEDIUM_MERCURY_RAW_MATERIALS, "Medium Mercury Raw Materials");
        this.addItemTag(ItemTagRegistry.HIGH_MERCURY_RAW_MATERIALS, "High Mercury Raw Materials");

        this.addFluidTag(FluidTagRegistry.SAL_AMMONIAC, "Sal Ammoniac");
        this.addFluidTag(FluidTagRegistry.STEAM, "Steam");
        this.add("fluid_type.theurgy.steam", "Steam");
        this.addFluidTag(FluidTagRegistry.SOLVENT, "Solvent");

        this.add("emi.category.theurgy.calcination", "Calcination");
        this.add("emi.category.theurgy.salt_extraction", "Salt Extraction");
        this.add("emi.category.theurgy.accumulation", "Accumulation");
        this.add("emi.category.theurgy.digestion", "Digestion");
        this.add("emi.category.theurgy.distillation", "Distillation");
        this.add("emi.category.theurgy.mercury_extraction", "Mercury Extraction");
        this.add("emi.category.theurgy.fermentation", "Fermentation");
        this.add("emi.category.theurgy.incubation", "Incubation (Legacy)");
        this.add("emi.category.theurgy.signature_incubation", "Incubation");
        this.add("emi.category.theurgy.liquefaction", "Liquefaction");
        this.add("emi.category.theurgy.sulfur_extraction", "Sulfur Extraction");
        this.add("emi.category.theurgy.reformation", "Reformation");

        this.add(TheurgyConstants.I18n.EMI.HEADER, "Theurgy");
        this.add(TheurgyConstants.I18n.EMI.INFO_LAVA_BUCKET, "In Theurgy, Lava Buckets can be obtained by inserting Crystallized Lava into a Sal Ammoniac Accumulator placed on top of a Sal Ammoniac Tank. The tank fills with Lava slowly, which can then be extracted by clicking it with an Empty Bucket.");
        this.add(TheurgyConstants.I18n.EMI.INFO_WATER_BUCKET, "In Theurgy, Water Buckets can be obtained by inserting Crystallized Water into a Sal Ammoniac Accumulator placed on top of a Sal Ammoniac Tank. The tank fills with Water slowly, which can then be extracted by clicking it with an Empty Bucket.");
        this.add(TheurgyConstants.I18n.EMI.INFO_SAL_AMMONIAC_BUCKET, "In Theurgy, Sal Ammoniac Buckets can be obtained by inserting either just Water or Water and Sal Ammoniac Crystals into a Sal Ammoniac Accumulator placed on top of a Sal Ammoniac Tank. The tank fills with Sal Ammoniac slowly, which can then be extracted by clicking it with an Empty Bucket.");

        this.add(TheurgyConstants.I18n.Gui.SMELTING_TIME_SECONDS, "%ss");
    }

    private void addSubtitles() {
        this.add(Theurgy.MODID + ".subtitle.tuning_fork", "Using Divination Rod");
        this.add(Theurgy.MODID + ".subtitle.divination_cradle_resonate", "Divination Cradle Resonates");
    }

    private void addMessages() {
        this.add(TheurgyConstants.I18n.Message.DIVINATION_ROD_LINKED, this.f("{0}: The divination rod is now attuned to %s.", this.green("Success")));

        this.add(TheurgyConstants.I18n.Message.DIVINATION_ROD_TIER_TOO_LOW, this.f("{0}: You need a higher tier divination rod to attune to %s.", this.darkRed("Warning")));
        this.add(TheurgyConstants.I18n.Message.DIVINATION_ROD_BLOCK_NOT_ALLOWED, this.f("{0}: The divination rod cannot be attuned to this type of block: %s.", this.darkRed("Warning")));
        this.add(TheurgyConstants.I18n.Message.DIVINATION_ROD_BLOCK_DISALLOWED, this.f("{0}: The divination rod cannot be attuned to this type of block: %s.", this.darkRed("Warning")));
        this.add(TheurgyConstants.I18n.Message.DIVINATION_ROD_NO_LINK, "The divination rod is not attuned to any material.");
        this.add(TheurgyConstants.I18n.Message.DIVINATION_ROD_ATTUNING_NOT_ALLOWED, this.f("{0}: This type of divination rod cannot be manually attuned.", this.darkRed("Warning")));
    }

    private void addFluids() {
        this.add("fluid_type.theurgy.sal_ammoniac", "Sal Ammoniac");
    }

    private void addBlocks() {
        this.addBlock(BlockRegistry.CALCINATION_OVEN, "Calcination Oven");
        this.addTooltip(BlockRegistry.CALCINATION_OVEN.get()::asItem,
                "A device to extract Alchemical Salt from Items.",
                "Salt represents the \"body\" or \"physical matter\" of an object.",
                this.f(
                        """
                                Place this on top of a heating device such as a Pyromantic Brazier.
                                {0} with ingredients to place them in the oven for processing.
                                """,
                        this.green("Right-Click")));

        this.addBlock(BlockRegistry.PYROMANTIC_BRAZIER, "Pyromantic Brazier");
        this.addTooltip(BlockRegistry.PYROMANTIC_BRAZIER.get()::asItem,
                "A simple device to heat alchemical apparati.",
                "Place this below other alchemical apparati to heat them up",
                this.f("{0} with a fuel item to insert the whole stack, or {1} to insert a single item (or using a hopper)", this.green("Right-Click"), this.green("Sneak-Right-Click")));

        this.addBlock(BlockRegistry.LIQUEFACTION_CAULDRON, "Liquefaction Cauldron");
        this.addTooltip(BlockRegistry.LIQUEFACTION_CAULDRON.get()::asItem,
                "A device to extract Alchemical Sulfur from Items using a Solvent.",
                "Sulfur represents the \"idea\" or \"soul\" of an object and is the key to replication and transmutation.",
                this.f(
                        """
                                Place this on top of a heating device such as a Pyromantic Brazier.
                                {0} with ingredients to add them to the cauldron for processing.
                                """,
                        this.green("Right-Click")));

        this.addBlock(BlockRegistry.DISTILLER, "Mercury Distiller");
        this.addTooltip(BlockRegistry.DISTILLER.get()::asItem,
                "A legacy device formerly used to extract Alchemical Mercury from Items.",
                "It no longer has any recipes. Use the Distillation Chamber to extract Crude Mercury from matter.");

        this.addBlock(BlockRegistry.INCUBATOR, "Incubator");
        this.addTooltip(BlockRegistry.INCUBATOR.get()::asItem,
                "A device to recombine Alchemical Sulfur, Salt and Mercury into items.",
                null,
                """
                        Place this on top of a heating device such as a Pyromantic Brazier.
                        Needs Incubator Vessels for all three ingredient types adjacent horizontally to the incubator.
                        """);

        this.addBlock(BlockRegistry.INCUBATOR_MERCURY_VESSEL, "Incubator Mercury Vessel");
        this.addTooltip(BlockRegistry.INCUBATOR_MERCURY_VESSEL.get()::asItem,
                "A vessel to hold Mercury for the Incubator.",
                null,
                this.f("""
                                Place horizontally next to the incubator.
                                {0} with Alchemical Mercury to fill the vessel to allow the Incubator to process it.
                                """,
                        this.green("Right-Click")));
        this.addBlock(BlockRegistry.INCUBATOR_SALT_VESSEL, "Incubator Salt Vessel");
        this.addTooltip(BlockRegistry.INCUBATOR_SALT_VESSEL.get()::asItem,
                "A vessel to hold Salt for the Incubator.",
                null,
                this.f("""
                                Place horizontally next to the incubator.
                                {0} with Alchemical Salt to fill the vessel to allow the Incubator to process it.
                                """,
                        this.green("Right-Click")));
        this.addBlock(BlockRegistry.INCUBATOR_SULFUR_VESSEL, "Incubator Sulfur Vessel");
        this.addTooltip(BlockRegistry.INCUBATOR_SULFUR_VESSEL.get()::asItem,
                "A vessel to hold Sulfur for the Incubator.",
                null,
                this.f("""
                                Place horizontally next to the incubator.
                                {0} with Alchemical Sulfur to fill the vessel to allow the Incubator to process it.
                                """,
                        this.green("Right-Click")));

        this.addBlock(BlockRegistry.SAL_AMMONIAC_ACCUMULATOR, "Sal Ammoniac Accumulator");
        this.addTooltip(BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get()::asItem,
                "Controller and 4-ampoule output bank of the Sal Ammoniac apparatus.",
                "Each glass ampoule holds 1,000 mB (4,000 mB total).",
                this.f("""
                                Place a Sal Ammoniac Condenser directly on top and connect Brass Pipes to a Pelican, Centrifuge, and Tank.
                                {0} with an empty bucket to extract produced Sal Ammoniac.
                                """,
                        this.green("Right-Click")));

        this.addBlock(BlockRegistry.SAL_AMMONIAC_CONDENSER, "Sal Ammoniac Condenser");
        this.addBlock(BlockRegistry.INCUBATION_PEDESTAL, "Incubation Pedestal");
        this.addBlock(BlockRegistry.INCUBATION_CHAMBER, "Incubation Chamber");
        this.addBlock(BlockRegistry.DIVINATION_CRADLE, "Divination Cradle");
        this.addBlock(BlockRegistry.SALT_VESSEL, "Salt Vessel");
        this.addBlock(BlockRegistry.MERCURY_VESSEL, "Mercury Vessel");
        this.addBlock(BlockRegistry.SULFUR_VESSEL, "Sulfur Vessel");
        this.addBlock(BlockRegistry.SULFUR_REGULATOR, "Sulfur Regulator");
        this.addBlock(BlockRegistry.SALT_SELECTOR, "Salt Selector");
        this.addBlock(BlockRegistry.MERCURY_SELECTOR, "Mercury Selector");
        this.addBlock(BlockRegistry.COAGULATION_MOLD, "Coagulation Mold");
        this.addBlock(BlockRegistry.FLUX_COIL, "Flux Coil");
        this.addTooltip(BlockRegistry.SAL_AMMONIAC_CONDENSER.get()::asItem,
                "Upper condensing dome of the Sal Ammoniac Accumulator.",
                null,
                "Place directly on top of a Sal Ammoniac Accumulator.");

        this.addBlock(BlockRegistry.LOGISTICS_NEXUS, "Logistics Nexus");
        this.addTooltip(BlockRegistry.LOGISTICS_NEXUS.get()::asItem,
                "Allows to connect Mercurial Logistics Networks over large distances and dimensions without wires.",
                "Placed Nexuses with matching IDs connect their attached Mercurial Logistics Networks across any distance.",
                """
                        Craft a pair of Nexuses, then place them where you want the network to link.
                        Attach Mercurial Connection Nodes on each nexus and connect the Nodes with other network parts using a mercurial copper wire.
                        """
        );

        this.addBlock(BlockRegistry.MERCURY_CATALYST, "Legacy Mercury Catalyst");
        this.addTooltip(BlockRegistry.MERCURY_CATALYST.get()::asItem,
                "The legacy single-block catalyst. Converts Crude, Refined or Sublimated Mercury into its flux form at 20 flux/tick.",
                "Mercury in flux form is pure energy and may be used as an energy source for certain processes.",
                this.f("""
                                {0} with Crude, Refined or Sublimated Mercury to add it to the catalyst.
                                It will be slowly consumed to fill the internal energy storage of the catalyst with mercury flux.
                                For a faster multiblock generator, build the Mercury Catalyst with Excitation Coils and Mercury Flux Batteries.
                                """,
                        this.green("Right-Click")));

        this.addBlock(BlockRegistry.EXCITATION_COIL, "Excitation Coil");
        this.addTooltip(BlockRegistry.EXCITATION_COIL.get()::asItem,
                "Converts Crude Mercury into 800 flux (Refined 3200, Sublimated 12800) at 40 flux/tick, twice the legacy catalyst, and beams it to a linked Mercury Flux Receiver.",
                "Works standalone or piped to more coils and an optional powered Grinder (+25% flux and faster conversion).",
                this.f("""
                                {0} with a Mercurial Wand to link the coil to a Mercury Flux Receiver (for example on a battery).
                                {1} with Crude, Refined or Sublimated Mercury (or use hoppers) to insert it; {2} the front with an empty hand to take waiting input out.
                                """, this.green("Right-Click"), this.green("Right-Click"), this.green("Right-Click")));

        this.addBlock(BlockRegistry.MERCURY_CAPACITOR, "Mercury Capacitor");
        this.addTooltip(BlockRegistry.MERCURY_CAPACITOR.get()::asItem,
                "A large mercury flux storage unit.",
                "Stores up to 10x the mercury flux of a Mercury Catalyst.",
                "Can receive and send mercury flux to adjacent blocks.");

        this.addBlock(BlockRegistry.MERCURY_FLUX_BATTERY, "Mercury Flux Battery");
        this.addTooltip(BlockRegistry.MERCURY_FLUX_BATTERY.get()::asItem,
                "A tall mercury flux storage tank that stores 500,000 mercury flux per block.",
                "Face-adjacent batteries merge into one bank of any shape (up to 256 blocks), sharing storage and capacity. Faces touching the legacy Mercury Capacitor are inert; route flux through a transmitter, relay or connector.",
                "Outer faces can be input, output, both or none; a redstone signal disables that block's own faces. A Mercury Flux Receiver, a mounted transmitter, relay or flux connector, or a brass pipe show the standard pipe port on that face.");

        this.addBlock(BlockRegistry.CALORIC_FLUX_EMITTER, "Caloric Flux Emitter");
        this.addTooltip(BlockRegistry.CALORIC_FLUX_EMITTER.get()::asItem,
                "Remotely heats an Apparatus by emitting Caloric Flux at it.",
                "Caloric Flux is energy in the form of raw heat, and as such a derivative of Mercury Flux.",
                this.f("""
                                {0} an apparatus block to set it as the target for the emitter.
                                Then place the emitter on a Mercury Flux source, such as a Mercury Catalyst.
                                It will "shoot" Caloric Flux at the apparatus, heating it up.
                                """,
                        this.green("Sneak-Right-Click")));

        this.addBlock(BlockRegistry.SULFURIC_FLUX_EMITTER, "Sulfuric Flux Emitter");
        this.addTooltip(BlockRegistry.SULFURIC_FLUX_EMITTER.get()::asItem,
                "Used to power a sulfur reformation array to replicate Alchemical Sulfur.",
                "Sulfuric Flux allows to transfer, merge and manipulate Alchemical Sulfur.",
                this.f("""
                                {0} on Source, Target and Reformation pedestals to set them as the targets for the emitter to form a reformation array.
                                Then place the emitter on a Mercury Flux source, such as a Mercury Catalyst.
                                View The Hermetica for more information.
                                """,
                        this.green("Right-Click"))
        );

        this.addBlock(BlockRegistry.MERCURY_FLUX_TRANSMITTER, "Mercury Flux Transmitter");
        this.addTooltip(BlockRegistry.MERCURY_FLUX_TRANSMITTER.get()::asItem,
                "Starts a crystal beam that transfers 40 mercury flux per tick to a target within 16 blocks.",
                "Beams only target Mercury Flux Receivers, relays and transmitters; place a receiver on a machine to feed it. Needs line of sight; a redstone signal switches it off. Only the transmitter is a wire flux sink.",
                this.f("""
                                Place the transmitter on a Mercury Flux source block, then link or retarget it to a receiver, relay or transmitter by {0} both blocks with a Mercurial Wand.
                                It keeps its separate NeoForge Energy / FE channel. View The Hermetica for more information.
                                """,
                        this.green("Right-Clicking"))
        );

        this.addBlock(BlockRegistry.MERCURY_FLUX_EMITTER, "Mercury Flux Emitter");
        this.addTooltip(BlockRegistry.MERCURY_FLUX_EMITTER.get()::asItem,
                "Transfers Mercury Flux from the attached block to a target block.",
                "Used to move Mercury Flux between blocks.",
                this.f("""
                                {0} on a target block to link it to the emitter.
                                Then place the emitter on a Mercury Flux source block.
                                View The Hermetica for more information.
                                """,
                        this.green("Right-Click"))
        );
        this.add(BlockRegistry.MERCURY_FLUX_EMITTER.get().getDescriptionId() + ".tooltip.deprecated",
                "Deprecated and will be removed in a future version. Use the Mercury Flux Transmitter with a Flux Receiver instead.");

        this.addBlock(BlockRegistry.MERCURY_FLUX_RELAY, "Mercury Flux Relay");
        this.addTooltip(BlockRegistry.MERCURY_FLUX_RELAY.get()::asItem,
                "Aiming relay that passes a beam on, transferring 40 mercury flux per tick to a target within 16 blocks.",
                "Beams only target Mercury Flux Receivers, relays and transmitters. Its head points at its target and its receiver points at the transmitter or relay feeding it. Needs line of sight; a redstone signal switches it off. Beam-only: not a wire endpoint and has no colour.",
                this.f("""
                                Place the relay, then link or retarget it to a receiver, relay or transmitter by {0} both blocks with a Mercurial Wand. Use relays in chains instead of bare transmitters so the beam visibly aims and the receiver shows where the flux comes from.
                                It keeps its separate NeoForge Energy / FE channel. View The Hermetica for more information.
                                """,
                        this.green("Right-Clicking"))
        );

        this.addBlock(BlockRegistry.MERCURY_FLUX_RECEIVER, "Mercury Flux Receiver");
        this.addTooltip(BlockRegistry.MERCURY_FLUX_RECEIVER.get()::asItem,
                "A small receiver placed on a suitable machine face. Beams target it, and it pushes the buffered flux and FE into the machine.",
                "Buffers 200 mercury flux and pushes 80 every 2 ticks (40 per tick). It respects redstone, back-pressures when the machine is full, and never accepts flux back from the attached machine.",
                this.f("""
                                Place it against the side of a machine you want to feed, then link a transmitter, relay or excitation coil to it using a Mercurial Wand.
                                Suitable sides: mercurial heater and flux coil flanges, any horizontal pedestal side, battery input faces not linked to another battery, or any side whose capability accepts flux.
                                """,
                        this.green("Right-Click"))
        );


        this.addBlock(BlockRegistry.REFORMATION_SOURCE_PEDESTAL, "Reformation Source Pedestal");
        this.addTooltip(BlockRegistry.REFORMATION_SOURCE_PEDESTAL.get()::asItem,
                "Holds the source Alchemical Sulfur to be reformed into the target Alchemical Sulfur.");

        this.addBlock(BlockRegistry.REFORMATION_TARGET_PEDESTAL, "Reformation Target Pedestal");
        this.addTooltip(BlockRegistry.REFORMATION_TARGET_PEDESTAL.get()::asItem,
                "Holds the target Alchemical Sulfur that the source Alchemical Sulfur should be reformed into.");

        this.addBlock(BlockRegistry.REFORMATION_RESULT_PEDESTAL, "Reformation Result Pedestal");
        this.addTooltip(BlockRegistry.REFORMATION_RESULT_PEDESTAL.get()::asItem,
                "The reformation result will appear in this pedestal.");

        this.addBlock(BlockRegistry.FERMENTATION_VAT, "Fermentation Vat");
        this.addTooltip(BlockRegistry.FERMENTATION_VAT.get()::asItem,
                "A vat for alchemical fermentation, required for transmutation.",
                "Fermentation is fundamental the conversion between types of matter (such as between metals and gems).",
                this.f(
                        """
                                {0} with ingredients to place them in the vat for processing.
                                {1} with an empty hand to close or open the vat to start or stop processing.
                                """,
                        this.green("Right-Click"),
                        this.green("Sneak-right-Click")
                )
        );

        this.addBlock(BlockRegistry.DIGESTION_VAT, "Digestion Vat");
        this.addTooltip(BlockRegistry.DIGESTION_VAT.get()::asItem,
                "A vat for alchemical digestion, required for exaltation.",
                "Digestion is fundamental the conversion between tiers of matter (such as between common and rare [e.g. iron and gold]).",
                this.f(
                        """
                                {0} with ingredients to place them in the vat for processing.
                                {1} with an empty hand to close or open the vat to start or stop processing.
                                """,
                        this.green("Right-Click"),
                        this.green("Sneak-right-Click")
                )
        );

        this.addBlock(BlockRegistry.SAL_AMMONIAC_ORE, "Sal Ammoniac Ore");
        this.addExtendedTooltip(BlockRegistry.SAL_AMMONIAC_ORE.get()::asItem,
                "Ore that yields Sal Ammoniac Crystals for use in a Sal Ammoniac Accumulator.");

        this.addBlock(BlockRegistry.DEEPSLATE_SAL_AMMONIAC_ORE, "Deepslate Sal Ammoniac Ore");
        this.addExtendedTooltip(BlockRegistry.DEEPSLATE_SAL_AMMONIAC_ORE.get()::asItem,
                "Ore that yields Sal Ammoniac Crystals for use in a Sal Ammoniac Accumulator.");

        this.addBlock(BlockRegistry.ZINC_ORE, "Zinc Ore");
        this.addBlock(BlockRegistry.DEEPSLATE_ZINC_ORE, "Deepslate Zinc Ore");
        this.addBlock(BlockRegistry.ZINC_BLOCK, "Block of Zinc");
        this.addBlock(BlockRegistry.RAW_ZINC_BLOCK, "Block of Raw Zinc");
        this.addBlock(BlockRegistry.BRASS_BLOCK, "Block of Alchemical Brass");
        this.addBlock(BlockRegistry.BRASS_PIPE, "Brass Pipe");
        this.addBlock(BlockRegistry.HEATER, "Heater");
        this.addBlock(BlockRegistry.MERCURIAL_HEATER, "Mercurial Heater");
        this.addBlock(BlockRegistry.CALCINATION_KILN, "Calcination Kiln");
        this.addBlock(BlockRegistry.CRUCIBLE, "Crucible");
        this.addTooltip(BlockRegistry.CRUCIBLE.get()::asItem,
                "Performs the whole Work crudely in one pot: impurities burn off and the principles reunite unseen.",
                "Heat it from below: fire or campfire gives 125% ore yield, lava 140%, a Heater 150%, refined heat 175% and sublimated heat 200% (all at the same slow speed). A connected Grinder grounds ore first for +50%; smelting aids from connected Salt and Mercury Vessels add +25% each on ground ore, up to 250%. Aids are taken automatically when a ground ore job starts. Alloys such as copper and zinc keep their fixed yield whatever the heat.",
                this.f("""
                                {0} with raw ore, copper or zinc to insert it.
                                {1} with an empty hand to retrieve finished ingots or waiting inputs.
                                {2} or pipes insert through the top or sides and extract finished ingots from below.
                                """, this.green("Right-Click"), this.green("Right-Click"), this.green("Hoppers")));
        this.addBlock(BlockRegistry.CRYSTALLIZER, "Crystallizer");
        this.addBlock(BlockRegistry.TANK, "Tank");
        this.addTooltip(BlockRegistry.TANK.get()::asItem,
                "Stores fluid for an apparatus. Right-click with Crystallized Water or Crystallized Lava, or insert them with automation from any side, to liquefy each into a bucket of fluid.");
        this.addBlock(BlockRegistry.STEAM_ENGINE, "Steam Engine");
        this.addBlock(BlockRegistry.MERCURIAL_ENGINE, "Mercurial Engine");
        this.addBlock(BlockRegistry.MERCURIAL_ENGINE_PEDESTAL, "Mercurial Engine Pedestal");
        this.addBlock(BlockRegistry.BOILER, "Boiler");
        this.addBlock(BlockRegistry.BELLOWS, "Bellows");
        this.addBlock(BlockRegistry.GRINDER, "Grinder");
        this.addTooltip(BlockRegistry.GRINDER.get()::asItem,
                "Grinds raw ore for an apparatus.",
                "Connect it with a Brass Pipe to the side of a Crucible to grind its ore first for +50% ore yield (up to the 250% cap with heat and smelting aids from connected vessels), or to the other machines that use a Grinder. Feed items through the top or a hopper, and drive it with a pulley and belt or a Hand Crank mounted directly on its drive socket.",
                this.f("""
                                {0} with an item to insert it.
                                {1} with an empty hand to take items back.
                                {2} or pipes insert through the top or sides.
                                """, this.green("Right-Click"), this.green("Right-Click"), this.green("Hoppers")));
        this.addBlock(BlockRegistry.HAND_CRANK, "Wind-Up Hand Crank");
        this.addTooltip(BlockRegistry.HAND_CRANK.get()::asItem,
                "A weighted hand crank that works as a motion source without fuel.",
                "Attach it to a horizontal drive socket to drive that machine directly, or attach a pulley to its back face to drive belts and gearboxes. Holding right-click for about 3 seconds winds 60 seconds for one Grinder (4 motion units); the weight only drops for the motion actually delivered.",
                this.f("""
                                {0} and hold to raise the counterweight.
                                {1} to inspect remaining wind time.
                                """, this.green("Right-Click"), this.green("Shift + Right-Click")));
        this.addBlock(BlockRegistry.PULLEY, "Pulley");
        this.addBlock(BlockRegistry.AXLE, "Axle");
        this.addBlock(BlockRegistry.GEARBOX, "Gearbox");
        this.addBlock(BlockRegistry.PUMP, "Pump");
        this.addBlock(BlockRegistry.COLLECTOR, "Collector");
        this.addBlock(BlockRegistry.DISTILLATION_CHAMBER, "Distillation Chamber");
        this.addBlock(BlockRegistry.MACERATION_VESSEL, "Maceration Vessel");
        this.addBlock(BlockRegistry.DIGESTION_VESSEL, "Digestion Vessel");
        this.addBlock(BlockRegistry.FERMENTER, "Fermenter");
        this.addBlock(BlockRegistry.ALUDEL, "Aludel");
        this.addTooltip(BlockRegistry.ALUDEL.get()::asItem,
                "The alchemists' sublimation vessel. Exalts mercury up its purity tiers.",
                "Place it on a heater and connect a centrifuge, collector and brass pipes. Refined mercury needs bellows or a Mercurial Heater; sublimated mercury needs a Mercurial Heater and a charged Flux Coil.",
                this.f("""
                                {0} with Crude or Refined Mercury to insert it.
                                {1} the front with an empty hand to take waiting mercury out.
                                {2} or pipes can insert mercury automatically; finished mercury goes to the collector.
                                """, this.green("Right-Click"), this.green("Right-Click"), this.green("Hoppers")));
        this.addBlock(BlockRegistry.REFORMATION_STILL, "Reformation Still");
        this.addTooltip(BlockRegistry.REFORMATION_STILL.get()::asItem,
                "The reformation still shifts one sulfur aspect into another along the wheel.",
                "Place it on a Flux Coil and connect a Crystallizer, Collector and brass pipes. Select the target aspect on the Crystallizer front.",
                this.f("""
                                {0} any face with sulfur to insert it.
                                {1} the still front with an empty hand to take waiting sulfur out.
                                {2} the Crystallizer front to cycle the target aspect; sneak-click clears it, clicking with sulfur sets it without consuming it.
                                """, this.green("Right-Click"), this.green("Right-Click"), this.green("Right-Click")));
        this.addItem(ItemRegistry.FERMENTED_MATTER, "Fermented Matter");
        this.addBlock(BlockRegistry.PELICAN_VESSEL, "Pelican Vessel");
        this.addBlock(BlockRegistry.PELICAN_SIPHON, "Pelican Siphon");
        this.addBlock(BlockRegistry.CENTRIFUGE_MOTOR, "Centrifuge Motor");
        this.addBlock(BlockRegistry.CENTRIFUGE_CHAMBER, "Centrifuge Chamber");
        this.addBlock(BlockRegistry.CENTRIFUGE_CAP, "Centrifuge Cap");

        this.addBlock(BlockRegistry.LOGISTICS_ITEM_CONNECTOR, "Mercurial Item Connector");
        this.addTooltip(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get()::asItem,
                "Moves items between a block and a Mercurial Logistics Network, either putting items in or taking them out.",
                "Click with an empty hand to switch between puts in and takes out. Click with a dye to set or reset its colour. A redstone signal switches it off.",
                this.f(
                        """
                                {0} the target block with the connector to place it.
                                Then {0} the connector with a copper wire to connect it to the network.
                                """,
                        this.green("Right-Click")
                )
        );

        this.addBlock(LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_INSERTER, "Mercurial Item Inserter (Legacy)");
        this.addBlock(LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_EXTRACTOR, "Mercurial Item Extractor (Legacy)");

        this.addBlock(BlockRegistry.LOGISTICS_CONNECTION_NODE, "Mercurial Connection Node");
        this.addTooltip(BlockRegistry.LOGISTICS_CONNECTION_NODE.get()::asItem,
                "Allows to connect multiple wires in a Mercurial Logistics Network",
                null,
                this.f(
                        """
                                Place the connection node, then use wires to connect it with other connection nodes, or other mercurial logistics blocks.
                                """,
                        this.green("Right-Click")
                )
        );

        this.addBlock(BlockRegistry.LOGISTICS_FLUID_CONNECTOR, "Mercurial Fluid Connector");
        this.addTooltip(BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get()::asItem,
                "Moves fluids between a block and a Mercurial Logistics Network, either putting fluids in or taking them out.",
                "Click with an empty hand to switch between puts in and takes out. Click with a dye to set or reset its colour. A redstone signal switches it off.",
                this.f(
                        """
                                {0} the target block with the connector to place it.
                                Then {0} the connector with a copper wire to connect it to the network.
                                """,
                        this.green("Right-Click")
                )
        );

        this.addBlock(LegacyLogisticsRegistry.LEGACY_LOGISTICS_FLUID_INSERTER, "Mercurial Fluid Inserter (Legacy)");
        this.addBlock(LegacyLogisticsRegistry.LEGACY_LOGISTICS_FLUID_EXTRACTOR, "Mercurial Fluid Extractor (Legacy)");

        this.addBlock(BlockRegistry.LOGISTICS_CAPABILITY_PROBE, "Logistics Capability Probe");
        this.addTooltip(BlockRegistry.LOGISTICS_CAPABILITY_PROBE.get()::asItem,
                "Marks the attached block as a capability target for a linked proxy.",
                null,
                this.f(
                        """
                                {0} a block face to attach the probe to its target.
                                Wires can connect to the placed probe like other logistics endpoints.
                                """,
                        this.green("Right-Click")
                )
        );

        this.addBlock(BlockRegistry.LOGISTICS_CAPABILITY_PROXY, "Logistics Capability Proxy");
        this.addTooltip(BlockRegistry.LOGISTICS_CAPABILITY_PROXY.get()::asItem,
                "Proxies the capabilities of connected probes' target blocks.",
                null,
                this.f(
                        """
                                Place the proxy, then connect it to one or more capability probes with Mercurial Wires.
                                The proxy forwards capability access to the connected probes' targets in round-robin order.
                                """,
                        this.green("Right-Click")
                )
        );

        this.addBlock(BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR, "Mercurial Flux Connector");
        this.addTooltip(BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()::asItem,
                "Transfers Mercury Flux at about 40 flux per tick per target, or NeoForge Energy / FE, via a Mercurial Logistics Network",
                "Distributes fairly across targets of the same colour and can feed cabled Mercury Flux Transmitters.",
                this.f(
                        """
                                {0} the target block with the connector to place it.
                                Then {0} the connector with a copper wire to connect it to the network. Glowing pulses travel along the wires while flux flows.
                                Click with a dye to set or reset its colour. A redstone signal switches it off. NeoForge Energy / FE uses a separate transfer channel and is not converted to Mercury Flux.
                                """,
                        this.green("Right-Click")
                )
        );
    }

    private void addNiter(AlchemicalNiterItem niter) {
        this.addItem(() -> niter, "Alchemical Niter %s");
        this.addTooltip(() -> niter,
                "Alchemical Niter crafted from Alchemical Sulfur of any %s.",
                "Niter represents the abstract category and value of an object, thus it is a further abstraction of the \"idea\" or \"soul\" represented by Sulfur.",
                "Niter extraction is a required intermediate step to transform one type of Sulfur into another type.");
    }

    private void addSulfurs() {
        this.add(TheurgyConstants.I18n.Item.ALCHEMICAL_DERIVATIVE_UNKNOWN_SOURCE, "Unknown Source");

        this.add(AlchemicalDerivativeTier.ABUNDANT.descriptionId(), "Abundant");
        this.add(AlchemicalDerivativeTier.COMMON.descriptionId(), "Common");
        this.add(AlchemicalDerivativeTier.RARE.descriptionId(), "Rare");
        this.add(AlchemicalDerivativeTier.PRECIOUS.descriptionId(), "Precious");

        this.add(AlchemicalSulfurType.MISC.descriptionId(), "Misc");
        this.add(AlchemicalSulfurType.EARTHEN_MATTERS.descriptionId(), "Earthen Matters");
        this.add(AlchemicalSulfurType.METALS.descriptionId(), "Metals");
        this.add(AlchemicalSulfurType.GEMS.descriptionId(), "Gems");
        this.add(AlchemicalSulfurType.OTHER_MINERALS.descriptionId(), "Other Minerals");
        this.add(AlchemicalSulfurType.LOGS.descriptionId(), "Logs");
        this.add(AlchemicalSulfurType.CROPS.descriptionId(), "Crops");
        this.add(AlchemicalSulfurType.ANIMALS.descriptionId(), "Animal Parts");
        this.add(AlchemicalSulfurType.MOBS.descriptionId(), "Mob Drops");
        this.add(TheurgyConstants.I18n.Item.ALCHEMICAL_DERIVATIVE_TYPE_NITER, "Niter");

        //Automatic sulfur name rendering
        SulfurRegistry.SULFURS.getEntries().stream().map(DeferredHolder::get).map(AlchemicalSulfurItem.class::cast).forEach(sulfur -> {
            if (sulfur.useAutomaticNameLangGeneration) {
                this.addItem(() -> sulfur, "Alchemical Sulfur %s");
            }
            if (sulfur.useAutomaticTooltipLangGeneration) {
                this.addTooltip(() -> sulfur,
                        "Alchemical Sulfur crafted from %s %s %s.",
                        "Sulfur represents the \"idea\" or \"soul\" of an object",
                        "Sulfur is the central element used in Spagyrics processes." +
                                "\n\n" + ChatFormatting.ITALIC + "Hint: Sulfurs crafted from different states of the same material (such as from Ore or Ingots) are interchangeable." + ChatFormatting.RESET);
            }
        });

        NiterRegistry.NITERS.getEntries().stream().map(DeferredHolder::get).map(AlchemicalNiterItem.class::cast).forEach(this::addNiter);

        //Sources for Niters
        this.addDerivativeSource(NiterRegistry.EARTHEN_MATTERS_ABUNDANT, "Abundant Earthen Matters");
        this.addDerivativeSource(NiterRegistry.EARTHEN_MATTERS_COMMON, "Common Earthen Matters");

        this.addDerivativeSource(NiterRegistry.GEMS_ABUNDANT, "Abundant Gems");
        this.addDerivativeSource(NiterRegistry.GEMS_COMMON, "Common Gems");
        this.addDerivativeSource(NiterRegistry.GEMS_RARE, "Rare Gems");
        this.addDerivativeSource(NiterRegistry.GEMS_PRECIOUS, "Precious Gems");

        this.addDerivativeSource(NiterRegistry.METALS_ABUNDANT, "Abundant Metals");
        this.addDerivativeSource(NiterRegistry.METALS_COMMON, "Common Metals");
        this.addDerivativeSource(NiterRegistry.METALS_RARE, "Rare Metals");
        this.addDerivativeSource(NiterRegistry.METALS_PRECIOUS, "Precious Metals");

        this.addDerivativeSource(NiterRegistry.OTHER_MINERALS_ABUNDANT, "Abundant Other Minerals");
        this.addDerivativeSource(NiterRegistry.OTHER_MINERALS_COMMON, "Common Other Minerals");
        this.addDerivativeSource(NiterRegistry.OTHER_MINERALS_RARE, "Rare Other Minerals");
        this.addDerivativeSource(NiterRegistry.OTHER_MINERALS_PRECIOUS, "Precious Other Minerals");

        this.addDerivativeSource(NiterRegistry.LOGS_ABUNDANT, "Abundant Logs");
        this.addDerivativeSource(NiterRegistry.CROPS_ABUNDANT, "Abundant Crops");

        this.addDerivativeSource(NiterRegistry.ANIMALS_ABUNDANT, "Abundant Animal Parts");
        this.addDerivativeSource(NiterRegistry.ANIMALS_COMMON, "Common Animal Parts");
        this.addDerivativeSource(NiterRegistry.ANIMALS_RARE, "Rare Animal Parts");


        this.addDerivativeSource(NiterRegistry.MOBS_ABUNDANT, "Abundant Mob Drops");
        this.addDerivativeSource(NiterRegistry.MOBS_COMMON, "Common Mob Drops");
        this.addDerivativeSource(NiterRegistry.MOBS_RARE, "Rare Mob Drops");
        this.addDerivativeSource(NiterRegistry.MOBS_PRECIOUS, "Precious Mob Drops");

        //Sources for Sulfurs with {@link AlchemicalDerivativeItem#useCustomSourceName}
        this.addDerivativeSource(SulfurRegistry.OAK_LOG, "Oak");
        this.addDerivativeSource(SulfurRegistry.SPRUCE_LOG, "Spruce");
        this.addDerivativeSource(SulfurRegistry.BIRCH_LOG, "Birch");
        this.addDerivativeSource(SulfurRegistry.JUNGLE_LOG, "Jungle");
        this.addDerivativeSource(SulfurRegistry.ACACIA_LOG, "Acacia");
        this.addDerivativeSource(SulfurRegistry.CHERRY_LOG, "Cherry");
        this.addDerivativeSource(SulfurRegistry.DARK_OAK_LOG, "Dark Oak");
        this.addDerivativeSource(SulfurRegistry.MANGROVE_LOG, "Mangrove");
        this.addDerivativeSource(SulfurRegistry.CRIMSON_STEM, "Crimson");
        this.addDerivativeSource(SulfurRegistry.WARPED_STEM, "Warped");

        this.addDerivativeSource(SulfurRegistry.ROWAN_LOG, "Rowan");
        this.addDerivativeSource(SulfurRegistry.FIR_LOG, "Fir");
        this.addDerivativeSource(SulfurRegistry.REDWOOD_LOG, "Redwood");
        this.addDerivativeSource(SulfurRegistry.MAHOGANY_LOG, "Mahogany");
        this.addDerivativeSource(SulfurRegistry.JACARANDA_LOG, "Jacaranda");
        this.addDerivativeSource(SulfurRegistry.PALM_LOG, "Palm");
        this.addDerivativeSource(SulfurRegistry.WILLOW_LOG, "Willow");
        this.addDerivativeSource(SulfurRegistry.DEAD_LOG, "Dead");
        this.addDerivativeSource(SulfurRegistry.MAGIC_LOG, "Magic");
        this.addDerivativeSource(SulfurRegistry.UMBRAN_LOG, "Umbran");
        this.addDerivativeSource(SulfurRegistry.HELLBARK_LOG, "Hellbark");
        this.addDerivativeSource(SulfurRegistry.CINNAMON_LOG, "Cinnamon");
        this.addDerivativeSource(SulfurRegistry.GLACIAN_LOG, "Glacian");
        this.addDerivativeSource(SulfurRegistry.ARCHWOOD_LOG, "Archwood");
        this.addDerivativeSource(SulfurRegistry.BLUEBRIGHT_LOG, "Bluebright");
        this.addDerivativeSource(SulfurRegistry.STARLIT_LOG, "Starlit");
        this.addDerivativeSource(SulfurRegistry.FROSTBRIGHT_LOG, "Frostbright");
        this.addDerivativeSource(SulfurRegistry.COMET_LOG, "Comet");
        this.addDerivativeSource(SulfurRegistry.LUNAR_LOG, "Lunar");
        this.addDerivativeSource(SulfurRegistry.DUSK_LOG, "Dusk");
        this.addDerivativeSource(SulfurRegistry.MAPLE_LOG, "Maple");
        this.addDerivativeSource(SulfurRegistry.CRYSTALLIZED_LOG, "Crystallized");
        this.addDerivativeSource(SulfurRegistry.LIVINGWOOD_LOG, "Livingwood");
        this.addDerivativeSource(SulfurRegistry.GLIMMERING_LIVINGWOOD_LOG, "Glimmering Livingwood");
        this.addDerivativeSource(SulfurRegistry.DREAMWOOD_LOG, "Dreamwood");
        this.addDerivativeSource(SulfurRegistry.GLIMMERING_DREAMWOOD_LOG, "Glimmering Dreamwood");
        this.addDerivativeSource(SulfurRegistry.WALNUT_LOG, "Walnut");
        this.addDerivativeSource(SulfurRegistry.FIG_LOG, "Fig");
        this.addDerivativeSource(SulfurRegistry.WOLFBERRY_LOG, "Wolfberry");
        this.addDerivativeSource(SulfurRegistry.ECHO_LOG, "Echo");
        this.addDerivativeSource(SulfurRegistry.ILLWOOD_LOG, "Illwood");
        this.addDerivativeSource(SulfurRegistry.UNDEAD_LOG, "Undead");
        this.addDerivativeSource(SulfurRegistry.AURUM_LOG, "Aurum");
        this.addDerivativeSource(SulfurRegistry.MENRIL_LOG, "Menril");
        this.addDerivativeSource(SulfurRegistry.ASHEN_LOG, "Ashen");
        this.addDerivativeSource(SulfurRegistry.AZALEA_LOG, "Azalea");
        this.addDerivativeSource(SulfurRegistry.TRUMPET_LOG, "Trumpet");
        this.addDerivativeSource(SulfurRegistry.NETHERWOOD_LOG, "Netherwood");
        this.addDerivativeSource(SulfurRegistry.SKYROOT_LOG, "Skyroot");
        this.addDerivativeSource(SulfurRegistry.GOLDEN_OAK_LOG, "Golden Oak");
        this.addDerivativeSource(SulfurRegistry.TWILIGHT_OAK_LOG, "Twilight Oak");
        this.addDerivativeSource(SulfurRegistry.CANOPY_TREE_LOG, "Canopy Tree");
        this.addDerivativeSource(SulfurRegistry.DARKWOOD_LOG, "Darkwood");
        this.addDerivativeSource(SulfurRegistry.TIMEWOOD_LOG, "Timewood");
        this.addDerivativeSource(SulfurRegistry.TRANSWOOD_LOG, "Transwood");
        this.addDerivativeSource(SulfurRegistry.SORTINGWOOD_LOG, "Sortingwood");
        this.addDerivativeSource(SulfurRegistry.MINEWOOD_LOG, "Minewood");
        this.addDerivativeSource(SulfurRegistry.SMOGSTEM_LOG, "Smogstem");
        this.addDerivativeSource(SulfurRegistry.WIGGLEWOOD_LOG, "Wigglewood");
        this.addDerivativeSource(SulfurRegistry.GRONGLE_LOG, "Grongle");
        this.addDerivativeSource(SulfurRegistry.RUBBERWOOD_LOG, "Rubberwood");
        this.addDerivativeSource(SulfurRegistry.OTHERWORLD_LOG, "Otherworld");

        //Add source names for crop sulfurs:
        this.addDerivativeSource(SulfurRegistry.BEETROOT, "Beetroot");
        this.addDerivativeSource(SulfurRegistry.CARROT, "Carrot");
        this.addDerivativeSource(SulfurRegistry.POTATO, "Potato");
        this.addDerivativeSource(SulfurRegistry.WHEAT, "Wheat");
        this.addDerivativeSource(SulfurRegistry.APPLE, "Apple");
        this.addDerivativeSource(SulfurRegistry.COCOA, "Cocoa");
        this.addDerivativeSource(SulfurRegistry.NETHER_WART, "Nether Wart");
        this.addDerivativeSource(SulfurRegistry.ARTICHOKE, "Artichoke");
        this.addDerivativeSource(SulfurRegistry.ASPARAGUS, "Asparagus");
        this.addDerivativeSource(SulfurRegistry.BARLEY, "Barley");
        this.addDerivativeSource(SulfurRegistry.BASIL, "Basil");
        this.addDerivativeSource(SulfurRegistry.BELLPEPPER, "Bell Pepper");
        this.addDerivativeSource(SulfurRegistry.BLACKBEAN, "Black Bean");
        this.addDerivativeSource(SulfurRegistry.BLACKBERRY, "Blackberry");
        this.addDerivativeSource(SulfurRegistry.BLUEBERRY, "Blueberry");
        this.addDerivativeSource(SulfurRegistry.BROCCOLI, "Broccoli");
        this.addDerivativeSource(SulfurRegistry.CABBAGE, "Cabbage");
        this.addDerivativeSource(SulfurRegistry.CANTALOUPE, "Cantaloupe");
        this.addDerivativeSource(SulfurRegistry.CAULIFLOWER, "Cauliflower");
        this.addDerivativeSource(SulfurRegistry.CELERY, "Celery");
        this.addDerivativeSource(SulfurRegistry.CHILE_PEPPER, "Chile Pepper");
        this.addDerivativeSource(SulfurRegistry.COFFEE_BEANS, "Coffee Beans");
        this.addDerivativeSource(SulfurRegistry.CORN, "Corn");
        this.addDerivativeSource(SulfurRegistry.CRANBERRY, "Cranberry");
        this.addDerivativeSource(SulfurRegistry.CUCUMBER, "Cucumber");
        this.addDerivativeSource(SulfurRegistry.CURRANT, "Currant");
        this.addDerivativeSource(SulfurRegistry.EGGPLANT, "Eggplant");
        this.addDerivativeSource(SulfurRegistry.ELDERBERRY, "Elderberry");
        this.addDerivativeSource(SulfurRegistry.GARLIC, "Garlic");
        this.addDerivativeSource(SulfurRegistry.GINGER, "Ginger");
        this.addDerivativeSource(SulfurRegistry.GRAPE, "Grape");
        this.addDerivativeSource(SulfurRegistry.GREENBEAN, "Green Bean");
        this.addDerivativeSource(SulfurRegistry.GREENONION, "Green Onion");
        this.addDerivativeSource(SulfurRegistry.HONEYDEW, "Honeydew");
        this.addDerivativeSource(SulfurRegistry.HOPS, "Hops");
        this.addDerivativeSource(SulfurRegistry.KALE, "Kale");
        this.addDerivativeSource(SulfurRegistry.KIWI, "Kiwi");
        this.addDerivativeSource(SulfurRegistry.LEEK, "Leek");
        this.addDerivativeSource(SulfurRegistry.LETTUCE, "Lettuce");
        this.addDerivativeSource(SulfurRegistry.MUSTARD, "Mustard");
        this.addDerivativeSource(SulfurRegistry.OAT, "Oat");
        this.addDerivativeSource(SulfurRegistry.OLIVE, "Olive");
        this.addDerivativeSource(SulfurRegistry.ONION, "Onion");
        this.addDerivativeSource(SulfurRegistry.PEANUT, "Peanut");
        this.addDerivativeSource(SulfurRegistry.PEPPER, "Pepper");
        this.addDerivativeSource(SulfurRegistry.PINEAPPLE, "Pineapple");
        this.addDerivativeSource(SulfurRegistry.RADISH, "Radish");
        this.addDerivativeSource(SulfurRegistry.RASPBERRY, "Raspberry");
        this.addDerivativeSource(SulfurRegistry.RHUBARB, "Rhubarb");
        this.addDerivativeSource(SulfurRegistry.RICE, "Rice");
        this.addDerivativeSource(SulfurRegistry.RUTABAGA, "Rutabaga");
        this.addDerivativeSource(SulfurRegistry.SAGUARO, "Saguaro");
        this.addDerivativeSource(SulfurRegistry.SOYBEAN, "Soybean");
        this.addDerivativeSource(SulfurRegistry.SPINACH, "Spinach");
        this.addDerivativeSource(SulfurRegistry.SQUASH, "Squash");
        this.addDerivativeSource(SulfurRegistry.STRAWBERRY, "Strawberry");
        this.addDerivativeSource(SulfurRegistry.SWEETPOTATO, "Sweet Potato");
        this.addDerivativeSource(SulfurRegistry.TEA_LEAVES, "Tea Leaves");
        this.addDerivativeSource(SulfurRegistry.TOMATILLO, "Tomatillo");
        this.addDerivativeSource(SulfurRegistry.TOMATO, "Tomato");
        this.addDerivativeSource(SulfurRegistry.TURMERIC, "Turmeric");
        this.addDerivativeSource(SulfurRegistry.TURNIP, "Turnip");
        this.addDerivativeSource(SulfurRegistry.VANILLA, "Vanilla");
        this.addDerivativeSource(SulfurRegistry.YAM, "Yam");
        this.addDerivativeSource(SulfurRegistry.ZUCCHINI, "Zucchini");
        this.addDerivativeSource(SulfurRegistry.FLAX, "Flax");
        this.addDerivativeSource(SulfurRegistry.JUNIPERBERRY, "Juniperberry");
        this.addDerivativeSource(SulfurRegistry.ALMOND, "Almond");
        this.addDerivativeSource(SulfurRegistry.APRICOT, "Apricot");
        this.addDerivativeSource(SulfurRegistry.AVOCADO, "Avocado");
        this.addDerivativeSource(SulfurRegistry.BANANA, "Banana");
        this.addDerivativeSource(SulfurRegistry.CASHEW, "Cashew");
        this.addDerivativeSource(SulfurRegistry.CHERRY, "Cherry");
        this.addDerivativeSource(SulfurRegistry.COCONUT, "Coconut");
        this.addDerivativeSource(SulfurRegistry.DATE, "Date");
        this.addDerivativeSource(SulfurRegistry.DRAGONFRUIT, "Dragonfruit");
        this.addDerivativeSource(SulfurRegistry.FIG, "Fig");
        this.addDerivativeSource(SulfurRegistry.GRAPEFRUIT, "Grapefruit");
        this.addDerivativeSource(SulfurRegistry.KUMQUAT, "Kumquat");
        this.addDerivativeSource(SulfurRegistry.LEMON, "Lemon");
        this.addDerivativeSource(SulfurRegistry.LIME, "Lime");
        this.addDerivativeSource(SulfurRegistry.MANDARIN, "Mandarin");
        this.addDerivativeSource(SulfurRegistry.MANGO, "Mango");
        this.addDerivativeSource(SulfurRegistry.NECTARINE, "Nectarine");
        this.addDerivativeSource(SulfurRegistry.NUTMEG, "Nutmeg");
        this.addDerivativeSource(SulfurRegistry.ORANGE, "Orange");
        this.addDerivativeSource(SulfurRegistry.PEACH, "Peach");
        this.addDerivativeSource(SulfurRegistry.PEAR, "Pear");
        this.addDerivativeSource(SulfurRegistry.PECAN, "Pecan");
        this.addDerivativeSource(SulfurRegistry.PERSIMMON, "Persimmon");
        this.addDerivativeSource(SulfurRegistry.PLUM, "Plum");

        //Creature Parts
        this.addDerivativeSource(SulfurRegistry.PORKCHOP, "Porkchop");
        this.addDerivativeSource(SulfurRegistry.BEEF, "Beef");
        this.addDerivativeSource(SulfurRegistry.MUTTON, "Mutton");
        this.addDerivativeSource(SulfurRegistry.CHICKEN, "Chicken");
        this.addDerivativeSource(SulfurRegistry.EGG, "Egg");
        this.addDerivativeSource(SulfurRegistry.INK_SAC, "Ink Sac");
        this.addDerivativeSource(SulfurRegistry.GLOW_INK_SAC, "Glow Ink Sac");
        this.addDerivativeSource(SulfurRegistry.RABBIT, "Rabbit");
        this.addDerivativeSource(SulfurRegistry.RABBIT_HIDE, "Rabbit Hide");
        this.addDerivativeSource(SulfurRegistry.RABBIT_FOOT, "Rabbit Foot");
        this.addDerivativeSource(SulfurRegistry.LEATHER, "Leather");
        this.addDerivativeSource(SulfurRegistry.FEATHER, "Feather");
        this.addDerivativeSource(SulfurRegistry.WOOL, "Wool");
        this.addDerivativeSource(SulfurRegistry.COD, "Cod");
        this.addDerivativeSource(SulfurRegistry.SALMON, "Salmon");
        this.addDerivativeSource(SulfurRegistry.TROPICAL_FISH, "Tropical Fish");
        this.addDerivativeSource(SulfurRegistry.PUFFERFISH, "Pufferfish");
        this.addDerivativeSource(SulfurRegistry.TURTLE_SCUTE, "Turtle Scute");
        this.addDerivativeSource(SulfurRegistry.ARMADILLO_SCUTE, "Armadillo Scute");

        //Earthly Matters
        this.addDerivativeSource(SulfurRegistry.DIRT, "Dirt");
        this.addDerivativeSource(SulfurRegistry.COARSE_DIRT, "Coarse Dirt");
        this.addDerivativeSource(SulfurRegistry.PODZOL, "Podzol");
        this.addDerivativeSource(SulfurRegistry.GRASS_BLOCK, "Grass Block");
        this.addDerivativeSource(SulfurRegistry.ROOTED_DIRT, "Rooted Dirt");
        this.addDerivativeSource(SulfurRegistry.MOSS_BLOCK, "Moss Block");
        this.addDerivativeSource(SulfurRegistry.MUD, "Mud");
        this.addDerivativeSource(SulfurRegistry.MUDDY_MANGROVE_ROOTS, "Muddy Mangrove Roots");

        this.addDerivativeSource(SulfurRegistry.SAND, "Sand");
        this.addDerivativeSource(SulfurRegistry.RED_SAND, "Red Sand");
        this.addDerivativeSource(SulfurRegistry.GRAVEL, "Gravel");
        this.addDerivativeSource(SulfurRegistry.NETHERRACK, "Netherrack");
        this.addDerivativeSource(SulfurRegistry.SOUL_SAND, "Soul Sand");
        this.addDerivativeSource(SulfurRegistry.SOUL_SOIL, "Soul Soil");

        this.addDerivativeSource(SulfurRegistry.STONE, "Stone");
        this.addDerivativeSource(SulfurRegistry.INFESTED_STONE, "Infested Stone");
        this.addDerivativeSource(SulfurRegistry.COBBLESTONE, "Cobblestone");
        this.addDerivativeSource(SulfurRegistry.COBBLESTONE_MOSSY, "Mossy Cobblestone");
        this.addDerivativeSource(SulfurRegistry.COBBLESTONES_INFESTED, "Infested Cobblestone");

        this.addDerivativeSource(SulfurRegistry.DEEPSLATE, "Deepslate");
        this.addDerivativeSource(SulfurRegistry.COBBLESTONE_DEEPSLATE, "Deepslate Cobblestone");

        this.addDerivativeSource(SulfurRegistry.GRANITE, "Granite");
        this.addDerivativeSource(SulfurRegistry.DIORITE, "Diorite");
        this.addDerivativeSource(SulfurRegistry.ANDESITE, "Andesite");
        this.addDerivativeSource(SulfurRegistry.BLACKSTONE, "Blackstone");
        this.addDerivativeSource(SulfurRegistry.BASALT, "Basalt");

        this.addDerivativeSource(SulfurRegistry.SANDSTONE, "Sandstone");
        this.addDerivativeSource(SulfurRegistry.RED_SANDSTONE, "Red Sandstone");

        this.addDerivativeSource(SulfurRegistry.CLAY, "Clay");
        this.addDerivativeSource(SulfurRegistry.TERRACOTTA, "Terracotta");
        this.addDerivativeSource(SulfurRegistry.CRIMSON_NYLIUM, "Crimson Nylium");
        this.addDerivativeSource(SulfurRegistry.WARPED_NYLIUM, "Warped Nylium");
        this.addDerivativeSource(SulfurRegistry.END_STONE, "End Stone");
        this.addDerivativeSource(SulfurRegistry.PURPUR_BLOCK, "Purpur Block");
        this.addDerivativeSource(SulfurRegistry.MYCELIUM, "Mycelium");
        this.addDerivativeSource(SulfurRegistry.OBSIDIAN, "Obsidian");
        this.addDerivativeSource(SulfurRegistry.CRYING_OBSIDIAN, "Crying Obsidian");

        this.addDerivativeSource(SulfurRegistry.SNOW, "Snow");
        this.addDerivativeSource(SulfurRegistry.ICE, "Ice");
        this.addDerivativeSource(SulfurRegistry.MAGMA, "Magma");
        this.addDerivativeSource(SulfurRegistry.WATER, "Water");
        this.addDerivativeSource(SulfurRegistry.LAVA, "Lava");


        //Common Metals
        this.addDerivativeSource(SulfurRegistry.IRON, "Iron");
        this.addDerivativeSource(SulfurRegistry.COPPER, "Copper");
        this.addDerivativeSource(SulfurRegistry.SILVER, "Silver");
        this.addDerivativeSource(SulfurRegistry.GOLD, "Gold");
        this.addDerivativeSource(SulfurRegistry.NETHERITE, "Netherite");
        this.addDerivativeSource(SulfurRegistry.URANIUM, "Uranium");
        this.addDerivativeSource(SulfurRegistry.URANINITE, "Uraninite");
        this.addDerivativeSource(SulfurRegistry.AZURE_SILVER, "Azure Silver");
        this.addDerivativeSource(SulfurRegistry.ZINC, "Zinc");
        this.addDerivativeSource(SulfurRegistry.OSMIUM, "Osmium");
        this.addDerivativeSource(SulfurRegistry.NICKEL, "Nickel");
        this.addDerivativeSource(SulfurRegistry.LEAD, "Lead");
        this.addDerivativeSource(SulfurRegistry.ALLTHEMODIUM, "Allthemodium");
        this.addDerivativeSource(SulfurRegistry.UNOBTAINIUM, "Unobtainium");
        this.addDerivativeSource(SulfurRegistry.IRIDIUM, "Iridium");
        this.addDerivativeSource(SulfurRegistry.TIN, "Tin");
        this.addDerivativeSource(SulfurRegistry.ALUMINUM, "Aluminum");
        this.addDerivativeSource(SulfurRegistry.CINNABAR, "Cinnabar");
        this.addDerivativeSource(SulfurRegistry.CRIMSON_IRON, "Crimson Iron");
        this.addDerivativeSource(SulfurRegistry.PLATINUM, "Platinum");
        this.addDerivativeSource(SulfurRegistry.VIBRANIUM, "Vibranium");
        this.addDerivativeSource(SulfurRegistry.DESH, "Desh");
        this.addDerivativeSource(SulfurRegistry.OSTRUM, "Ostrum");
        this.addDerivativeSource(SulfurRegistry.CALORITE, "Calorite");
        this.addDerivativeSource(SulfurRegistry.IESNIUM, "Iesnium");
        this.addDerivativeSource(SulfurRegistry.ANTIMONY, "Antimony");
        this.addDerivativeSource(SulfurRegistry.TITANIUM, "Titanium");
        this.addDerivativeSource(SulfurRegistry.TUNGSTEN, "Tungsten");
        this.addDerivativeSource(SulfurRegistry.MITHRIL, "Mithril");
        this.addDerivativeSource(SulfurRegistry.STELLARITE, "Stellarite");

        //Common Gems
        this.addDerivativeSource(SulfurRegistry.DIAMOND, "Diamond");
        this.addDerivativeSource(SulfurRegistry.EMERALD, "Emerald");
        this.addDerivativeSource(SulfurRegistry.LAPIS, "Lapis");
        this.addDerivativeSource(SulfurRegistry.QUARTZ, "Quartz");
        this.addDerivativeSource(SulfurRegistry.AMETHYST, "Amethyst");
        this.addDerivativeSource(SulfurRegistry.PRISMARINE, "Prismarine");
        this.addDerivativeSource(SulfurRegistry.RUBY, "Ruby");
        this.addDerivativeSource(SulfurRegistry.APATITE, "Apatite");
        this.addDerivativeSource(SulfurRegistry.PERIDOT, "Peridot");
        this.addDerivativeSource(SulfurRegistry.FLUORITE, "Fluorite");
        this.addDerivativeSource(SulfurRegistry.SAPPHIRE, "Sapphire");
        this.addDerivativeSource(SulfurRegistry.DARK_GEM, "Dark Gem");
        this.addDerivativeSource(SulfurRegistry.SAL_AMMONIAC, "Sal Ammoniac");
        this.addDerivativeSource(SulfurRegistry.CERTUS_QUARTZ, "Certus Quartz");
        this.addDerivativeSource(SulfurRegistry.FLUIX, "Fluix");
        this.addDerivativeSource(SulfurRegistry.NITER, "Niter");
        this.addDerivativeSource(SulfurRegistry.CHIMERITE, "Chimerite");
        this.addDerivativeSource(SulfurRegistry.DEMONITE, "Demonite");

        //Other Common Minerals
        this.addDerivativeSource(SulfurRegistry.REDSTONE, "Redstone");
        this.addDerivativeSource(SulfurRegistry.COAL, "Coal");
        this.addDerivativeSource(SulfurRegistry.SULFUR, "Sulfur");
        this.addDerivativeSource(SulfurRegistry.GLOWSTONE, "Glowstone");
        this.addDerivativeSource(SulfurRegistry.LIGNITE_COAL, "Lignite Coal");
        this.addDerivativeSource(SulfurRegistry.MONAZITE, "Monazite");
        this.addDerivativeSource(SulfurRegistry.BAUXITE, "Bauxite");


    }

    private void addSalts() {
        //Salt source names used in automatic name rendering
        this.addDerivativeSource(SaltRegistry.MINERAL, "Minerals");
        this.addDerivativeSource(SaltRegistry.PLANT, "Plants");
        this.addDerivativeSource(SaltRegistry.STRATA, "Strata");
        this.addExtendedTooltip(SaltRegistry.STRATA.get()::asItem,
                "Salt extracted from the strata, that is, sedimentary rock, soil, clay and so on.");
        this.addDerivativeSource(SaltRegistry.CREATURE, "Creatures");

        //Automatic salt name rendering
        SaltRegistry.SALTS.getEntries().stream().map(DeferredHolder::get).map(AlchemicalSaltItem.class::cast).forEach(salt -> {

            this.addItem(() -> salt, "Alchemical Salt %s");

            this.addTooltip(() -> salt,
                    "Alchemical Salt calcinated from %s.",
                    null,
                    "Salt represents the \"body\" or \"physical matter\" of an object.");
        });

    }

    public void addDerivativeSource(Supplier<? extends Item> key, String name) {
        this.add(key.get().getDescriptionId() + TheurgyConstants.I18n.Item.ALCHEMICAL_DERIVATIVE_SOURCE_SUFFIX, name);
    }

    public void addIngredientInfo(Supplier<Item> ingredient, String info) {
        this.add("jei." + Theurgy.MODID + ".ingredient." +
                BuiltInRegistries.ITEM.getKey(ingredient.get()).getPath() + ".description", info);
    }

    private void addDivinationRods() {
        this.add(TheurgyConstants.I18n.Tooltip.DIVINATION_ROD_NO_LINK, "The divination rod is " + ChatFormatting.RED + "not attuned" + ChatFormatting.RESET + " to any material.");
        this.add(TheurgyConstants.I18n.Tooltip.DIVINATION_ROD_LINKED_TO, "The divination rod is attuned to %s");
        this.add(TheurgyConstants.I18n.Tooltip.DIVINATION_ROD_LAST_RESULT, "Found %s at %s.");

        this.add(TheurgyConstants.I18n.Item.DIVINATION_ROD_UNKNOWN_LINKED_BLOCK, "Unknown Block (something went wrong)");


        var divinationRodUsage = this.f("""
                        {0} a block to attune the rod to it.
                        {1} to let the rod search for blocks.
                        {2} after a successful search to let the rod show the last found block without consuming durability.
                        """,
                this.green("Crouch-Click"),
                this.green("Right-Click and hold"),
                this.green("Right-Click without holding")
        );

        var sulfurAttunedDivinationRodUsage = this.f("""
                        {0} and hold to let the rod search for blocks.
                        {1} after a successful search to let the rod show the last found block without consuming durability.
                        """,
                this.green("Right-Click"),
                this.green("Right-Click without holding")
        );

        var amethystDivinationRodUsage = this.f("""
                        {0} the rod, it is automatically attuned to Amethyst.
                        {1} to let the rod search for blocks.
                        {2} after a successful search to let the rod show the last found block without consuming durability.
                        """,
                this.green("Craft"),
                this.green("Right-Click and hold"),
                this.green("Right-Click without holding")
        );

        this.addItem(ItemRegistry.DIVINATION_ROD_T1, "Glass Divination Rod");
        this.add(ItemRegistry.DIVINATION_ROD_T1.get().getDescriptionId() + ".linked", "Glass Divination Rod %s");
        //tooltip is handled by rod itself
        this.addExtendedTooltip(ItemRegistry.DIVINATION_ROD_T1,
                "Divination rods can be attuned to a block and are then used to find other blocks of the same type.",
                divinationRodUsage);

        this.addItem(ItemRegistry.DIVINATION_ROD_T2, "Iron Divination Rod");
        this.add(ItemRegistry.DIVINATION_ROD_T2.get().getDescriptionId() + ".linked", "Iron Divination Rod %s");
        //tooltip is handled by rod itself
        this.addExtendedTooltip(ItemRegistry.DIVINATION_ROD_T2,
                "Divination rods can be attuned to a block and are then used to find other blocks of the same type.",
                divinationRodUsage);

        this.addItem(ItemRegistry.DIVINATION_ROD_T3, "Diamond Divination Rod");
        this.add(ItemRegistry.DIVINATION_ROD_T3.get().getDescriptionId() + ".linked", "Diamond Divination Rod %s");
        //tooltip is handled by rod itself
        this.addExtendedTooltip(ItemRegistry.DIVINATION_ROD_T3,
                "Divination rods can be attuned to a block and are then used to find other blocks of the same type.",
                divinationRodUsage);

        this.addItem(ItemRegistry.DIVINATION_ROD_T4, "Netherite Divination Rod");
        this.add(ItemRegistry.DIVINATION_ROD_T4.get().getDescriptionId() + ".linked", "Netherite Divination Rod %s");
        //tooltip is handled by rod itself
        this.addExtendedTooltip(ItemRegistry.DIVINATION_ROD_T4,
                "Divination rods can be attuned to a block and are then used to find other blocks of the same type.",
                divinationRodUsage);

        this.addItem(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT, "Divination Rod: Abundant Materials");
        this.add(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT.get().getDescriptionId() + ".linked", "Divination Rod: Abundant Materials %s");
        this.addTooltip(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_ABUNDANT,
                "A legacy divination rod pre-attuned to find abundant materials.",
                "It can no longer be crafted; existing rods keep working.",
                sulfurAttunedDivinationRodUsage);

        this.addItem(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_COMMON, "Divination Rod: Common Materials");
        this.add(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_COMMON.get().getDescriptionId() + ".linked", "Divination Rod: Common Materials %s");
        this.addTooltip(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_COMMON,
                "A legacy divination rod pre-attuned to find common materials.",
                "It can no longer be crafted; existing rods keep working.",
                sulfurAttunedDivinationRodUsage);

        this.addItem(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_RARE, "Divination Rod: Rare Materials");
        this.add(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_RARE.get().getDescriptionId() + ".linked", "Divination Rod: Rare Materials %s");
        this.addTooltip(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_RARE,
                "A legacy divination rod pre-attuned to find rare materials.",
                "It can no longer be crafted; existing rods keep working.",
                sulfurAttunedDivinationRodUsage);

        this.addItem(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_PRECIOUS, "Divination Rod: Precious Materials");
        this.add(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_PRECIOUS.get().getDescriptionId() + ".linked", "Divination Rod: Precious Materials %s");
        this.addTooltip(ItemRegistry.SULFUR_ATTUNED_DIVINATION_ROD_PRECIOUS,
                "A legacy divination rod pre-attuned to find precious materials.",
                "It can no longer be crafted; existing rods keep working.",
                sulfurAttunedDivinationRodUsage);

        this.addItem(ItemRegistry.AMETHYST_DIVINATION_ROD, "Divination Rod: Amethyst");
        this.add(ItemRegistry.AMETHYST_DIVINATION_ROD.get().getDescriptionId() + ".linked", "Divination Rod: %s");
        this.addTooltip(ItemRegistry.AMETHYST_DIVINATION_ROD,
                "A divination rod attuned to find amethyst.",
                "This type of divination rod is crafted pre-attuned to find amethysts.",
                amethystDivinationRodUsage);
    }

    private void addItems() {
        this.add(TheurgyConstants.I18n.ITEM_GROUP, "Theurgy");

        this.addSalts();
        this.addSulfurs();
        this.addDivinationRods();
        this.addItem(ItemRegistry.EMPTY_JAR_ICON, "Empty Jar Icon");
        this.addTooltip(ItemRegistry.EMPTY_JAR_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.EMPTY_JAR_IRON_BAND_ICON, "Empty Jar with Iron Band Icon");
        this.addTooltip(ItemRegistry.EMPTY_JAR_IRON_BAND_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.EMPTY_CERAMIC_JAR_ICON, "Empty Ceramic Jar Icon");
        this.addTooltip(ItemRegistry.EMPTY_CERAMIC_JAR_ICON, "Dummy item for rendering.");

        this.addItem(ItemRegistry.EMPTY_JAR_LABELED_ICON, "Labeled Empty Jar Icon");
        this.addTooltip(ItemRegistry.EMPTY_JAR_LABELED_ICON, "Dummy item for rendering.");

        this.addItem(ItemRegistry.EMPTY_CERAMIC_JAR_LABELED_ICON, "Labeled Empty Ceramic Jar Icon");
        this.addTooltip(ItemRegistry.EMPTY_CERAMIC_JAR_LABELED_ICON, "Dummy item for rendering.");

        this.addItem(ItemRegistry.JAR_LABEL_ICON, "Jar Label Icon");
        this.addTooltip(ItemRegistry.JAR_LABEL_ICON, "Dummy item for rendering.");

        this.addItem(ItemRegistry.JAR_LABEL_FRAME_ABUNDANT_ICON, "Jar Label Frame Abundant Icon");
        this.addTooltip(ItemRegistry.JAR_LABEL_FRAME_ABUNDANT_ICON, "Dummy item for rendering.");

        this.addItem(ItemRegistry.JAR_LABEL_FRAME_COMMON_ICON, "Jar Label Frame Common Icon");
        this.addTooltip(ItemRegistry.JAR_LABEL_FRAME_COMMON_ICON, "Dummy item for rendering.");

        this.addItem(ItemRegistry.JAR_LABEL_FRAME_RARE_ICON, "Jar Label Frame Rare Icon");
        this.addTooltip(ItemRegistry.JAR_LABEL_FRAME_RARE_ICON, "Dummy item for rendering.");

        this.addItem(ItemRegistry.JAR_LABEL_FRAME_PRECIOUS_ICON, "Jar Label Frame Precious Icon");
        this.addTooltip(ItemRegistry.JAR_LABEL_FRAME_PRECIOUS_ICON, "Dummy item for rendering.");

        this.addItem(ItemRegistry.THE_HERMETICA_ICON, "The Hermetica Icon");
        this.addTooltip(ItemRegistry.THE_HERMETICA_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.THE_HERMETICA, "The Hermetica");

        this.addItem(ItemRegistry.GEMS_ABUNDANT_ICON, "Abundant Gems Icon");
        this.addTooltip(ItemRegistry.GEMS_ABUNDANT_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.GEMS_COMMON_ICON, "Common Gems Icon");
        this.addTooltip(ItemRegistry.GEMS_COMMON_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.GEMS_RARE_ICON, "Rare Gems Icon");
        this.addTooltip(ItemRegistry.GEMS_RARE_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.GEMS_PRECIOUS_ICON, "Precious Gems Icon");
        this.addTooltip(ItemRegistry.GEMS_PRECIOUS_ICON, "Dummy item for rendering.");

        this.addItem(ItemRegistry.METALS_ABUNDANT_ICON, "Abundant Metals Icon");
        this.addTooltip(ItemRegistry.METALS_ABUNDANT_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.METALS_COMMON_ICON, "Common Metals Icon");
        this.addTooltip(ItemRegistry.METALS_COMMON_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.METALS_RARE_ICON, "Rare Metals Icon");
        this.addTooltip(ItemRegistry.METALS_RARE_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.METALS_PRECIOUS_ICON, "Precious Metals Icon");
        this.addTooltip(ItemRegistry.METALS_PRECIOUS_ICON, "Dummy item for rendering.");

        this.addItem(ItemRegistry.OTHER_MINERALS_ABUNDANT_ICON, "Abundant Other Minerals Icon");
        this.addTooltip(ItemRegistry.OTHER_MINERALS_ABUNDANT_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.OTHER_MINERALS_COMMON_ICON, "Common Other Minerals Icon");
        this.addTooltip(ItemRegistry.OTHER_MINERALS_COMMON_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.OTHER_MINERALS_RARE_ICON, "Rare Other Minerals Icon");
        this.addTooltip(ItemRegistry.OTHER_MINERALS_RARE_ICON, "Dummy item for rendering.");
        this.addItem(ItemRegistry.OTHER_MINERALS_PRECIOUS_ICON, "Precious Other Minerals Icon");
        this.addTooltip(ItemRegistry.OTHER_MINERALS_PRECIOUS_ICON, "Dummy item for rendering.");

        this.addItem(ItemRegistry.SAL_AMMONIAC_BUCKET, "Sal Ammoniac Bucket");
        this.addItem(ItemRegistry.COPPER_WIRE, "Mercurial Copper Wire");
        this.addItem(ItemRegistry.DRIVE_BELT, "Drive Belt");
        this.addTooltip(ItemRegistry.DRIVE_BELT, "Links two pulleys for motion. A belt reaches at most 16 blocks and breaks when a block stands in its line. Click one end, then the other.");
        this.addTooltip(BlockRegistry.PULLEY.get()::asItem, "Turns a drive belt around a wheel. Place it on a drive socket of an engine, a machine or any side of a gearbox. Takes one drive belt.");
        this.addTooltip(BlockRegistry.AXLE.get()::asItem, "Joins two pulleys on one shaft, so motion passes from one belt to another without a gearbox. Attach pulleys to its ends; right-click with an empty hand to turn it.");
        this.addTooltip(BlockRegistry.GEARBOX.get()::asItem, "Passes motion between the pulleys on its sides. Gearboxes that touch face to face act as one.");
        this.add("theurgy.belt.rejected.too_far", "Too far: a drive belt reaches at most 16 blocks.");
        this.add("theurgy.belt.rejected.leans_back", "The belt leans back into its host. Attach the pulley to another side of the block.");
        this.add("theurgy.belt.hint_gearbox", "Attach a pulley to the gearbox first, then link the belt to the pulley.");
        this.add("theurgy.pulley.needs_socket", "A pulley can only be placed on a drive socket.");
        this.add("theurgy.apparatus.gearbox.pulleys", "Pulleys with a drive belt: %s of %s");
        this.add("theurgy.apparatus.axle.pulleys", "Pulleys with a drive belt: %s of %s");
        this.add("theurgy.axle.pulley_attached", "Remove the pulley before turning the axle.");
        this.add("theurgy.belt.hint_axle", "Attach a pulley to an end of the axle first, then link the belt to the pulley.");
        this.add("theurgy.belt.rejected.blocked", "Blocked: something stands in the line between the two pulleys.");
        this.add("theurgy.belt.rejected.full", "Full: this pulley cannot take another drive belt.");
        this.add("theurgy.belt.rejected.same_endpoint", "A pulley cannot be linked to itself.");
        this.add("theurgy.belt.rejected.invalid_target", "Drive belts link pulleys. A pulley cannot link to another pulley of the same host.");
        this.add("theurgy.belt.rejected.consumer_to_consumer", "Two machine pulleys cannot be linked, no motion would flow between them.");
        this.add("theurgy.belt.first_endpoint", "Drive belt started. Click another pulley to link it.");
        this.add("theurgy.belt.linked", "Drive belt linked.");
        this.add("theurgy.belt.removed", "Drive belt removed.");
        this.add("theurgy.belt.cleared", "Drive belt start cleared.");
        this.addTooltip(ItemRegistry.COPPER_WIRE,
                "A piece of copper wire capable of transferring matter in its mercurial form.",
                "Can be used to connect different parts of Mercurial Logistics Networks.",
                """
                        Right-click one connector, then right-click another connector to connect them with the wire.
                        Repeat the process to disconnect them.
                        """
        );
        this.addDynamicTooltip(ItemRegistry.COPPER_WIRE,
                this.f("""
                                Start point: %1$s (Highlighted in yellow in the world).
                                
                                {0} another connector block to connect the wire (range: 32 blocks).
                                {1} to cancel the start point.
                                {0} a connector already wired to %1$s to remove the wire.
                                """,
                        this.green("Right-Click"),
                        this.green("Sneak-Right-Click")
                )
        );
        this.add(TheurgyConstants.I18n.Message.WIRE_START_CHOSEN, "Start point set to (%s, %s, %s). Right-click another connector to connect, sneak-click to cancel.");
        this.add(TheurgyConstants.I18n.Message.WIRE_CANCELLED, "Wire start point cancelled");
        this.add(TheurgyConstants.I18n.Message.WIRE_CONNECTED, "Wire connected (%s blocks)");
        this.add(TheurgyConstants.I18n.Message.WIRE_REMOVED, "Wire removed");
        this.add(TheurgyConstants.I18n.Message.WIRE_TOO_FAR, "Too far: %s blocks away (maximum %s blocks)");
        this.add(TheurgyConstants.I18n.Message.WIRE_WRONG_DIMENSION, "Cannot connect wires across dimensions");
        this.add(TheurgyConstants.I18n.Message.WIRE_SAME_BLOCK, "Cannot connect a connector to itself");
        this.add(TheurgyConstants.I18n.Message.WIRE_DISTANCE, "Distance: %s / %s blocks");

        this.addItem(ItemRegistry.MERCURIAL_WAND, "Mercurial Wand");
        var wandUsage = this.f("""
                        {0} a connector to cycle the side of the target block it uses.
                        {0} a mercury capacitor or battery face to cycle its input/output mode.
                        {0} a mercury flux transmitter, relay, excitation coil, or receiver to link beams.
                        """,
                this.green("Right-Click")
        );
        this.addTooltip(ItemRegistry.MERCURIAL_WAND,
                "Definitely not just a wrench.",
                "Allows configuring alchemical apparatuses and mercurial logistics networks.",
                wandUsage
        );


        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_SIDE, "Side: %s (next: %s)");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_SIDE_ONLY, "Only %s works here");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_SIDE_NO_CAPABILITY, "This block has no %s");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_CAPACITOR_SIDE, "Set %s from %s to %s");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_CAPACITOR_SIDE_SUCCESS, "%s set to %s");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_TARGET_INVENTORY, "inventory");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_TARGET_TANK, "tank");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_TARGET_FLUX, "mercury flux storage");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_START, "Selected %s — right-click a target or sender to link (sneak-click to cancel).");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_SUCCESS, "Linked %s -> %s");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_CANCELLED, "Mercury flux link cancelled.");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_WRONG_DIMENSION, "Both endpoints must be in the same dimension.");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_OUT_OF_RANGE, "Target is out of range (max %s blocks).");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_INVALID_PAIR, "Cannot link these two blocks.");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_HUD_PROMPT, "Right-click to link mercury flux");
        this.add(TheurgyConstants.I18n.Message.MERCURIAL_WAND_LINK_HUD_PENDING, "Linking from %s");
        this.add("theurgy.side_mode.none", "None");
        this.add("theurgy.side_mode.input", "Input");
        this.add("theurgy.side_mode.output", "Output");
        this.add("theurgy.side_mode.both", "Both");
        this.add("theurgy.side.north", "North");
        this.add("theurgy.side.south", "South");
        this.add("theurgy.side.east", "East");
        this.add("theurgy.side.west", "West");
        this.add("theurgy.side.up", "Up");
        this.add("theurgy.side.down", "Down");

        this.addItem(ItemRegistry.LIST_FILTER, "Mercurial List Filter");
        this.addUsageTooltip(ItemRegistry.LIST_FILTER,
                this.f("""
                                {0} the air to open the filter GUI and add items.
                                {0} a logistics connector to apply the filter.
                                {1} a filtered connector with an empty hand to remove the filter.
                                """,
                        this.green("Right-Click"),
                        this.green("Sneak-Right-Click")
                )
        );
        this.addItem(ItemRegistry.ATTRIBUTE_FILTER, "Mercurial Attribute Filter");
        this.addUsageTooltip(ItemRegistry.ATTRIBUTE_FILTER,
                this.f("""
                                {0} the air to open the filter GUI and add items.
                                {0} an item connector to apply the filter.
                                {1} a filtered connector with an empty hand to remove the filter.
                                """,
                        this.green("Right-Click"),
                        this.green("Sneak-Right-Click")
                )
        );

        this.addItem(ItemRegistry.RAW_ZINC, "Raw Zinc");
        this.addItem(ItemRegistry.ZINC_INGOT, "Zinc Ingot");
        this.addItem(ItemRegistry.ZINC_NUGGET, "Zinc Nugget");
        this.addItem(ItemRegistry.BRASS_INGOT, "Alchemical Brass Ingot");
        this.addItem(ItemRegistry.BRASS_NUGGET, "Alchemical Brass Nugget");

        this.addItem(ItemRegistry.MERCURY_SHARD, "Mercury Shard");
        this.addExtendedTooltip(ItemRegistry.MERCURY_SHARD,
                "Legacy mercury item from the old Distiller. It can still be consumed by legacy Incubation recipes.");

        this.addItem(ItemRegistry.MERCURY_CRYSTAL, "Mercury Crystal");
        this.addExtendedTooltip(ItemRegistry.MERCURY_CRYSTAL,
                "Legacy mercury item from the old Distiller, kept for existing worlds.");

        this.addItem(ItemRegistry.SAL_AMMONIAC_CRYSTAL, "Sal Ammoniac Crystal");
        this.addExtendedTooltip(ItemRegistry.SAL_AMMONIAC_CRYSTAL,
                """
                        Obtained by mining Sal Ammoniac Ore, or by crafting a Sal Ammoniac Bucket in a crafting grid.
                        """);
        this.addUsageTooltip(ItemRegistry.SAL_AMMONIAC_CRYSTAL,
                """
                        Can be used in a Sal Ammoniac Accumulator to rapidly create Sal Ammoniac to be used as a solvent.
                        """);
        this.addIngredientInfo(ItemRegistry.SAL_AMMONIAC_CRYSTAL, "Obtained by mining Sal Ammoniac Ore.");

        this.addItem(ItemRegistry.PURIFIED_GOLD, "Purified Gold");
        this.addTooltip(ItemRegistry.PURIFIED_GOLD,
                "Alchemically pure gold.",
                """
                        Gold that has been purified by alchemical Digestion. This further improves the property of Gold not to react with other elements, allowing it to be used in alchemical processes without adding impurities to the result.
                        """,
                "Acts as a catalysator, enabling various alchemical processes."
        );

        this.addItem(ItemRegistry.FERMENTATION_STARTER, "Fermentation Starter");
        this.addTooltip(ItemRegistry.FERMENTATION_STARTER,
                "Fermentation aid for recipes in the Fermentation Vat.",
                """
                        An extract of sugar and plant material that exhibits a high fermentation potential. Can be used as a more efficient alternative to raw sugar or crops in the Fermentation Vat.
                        """
        );

        this.addItem(ItemRegistry.CRYSTALLIZED_WATER, "Crystallized Water");
        this.addTooltip(ItemRegistry.CRYSTALLIZED_WATER, "Water in solid form for easy transportation, and alchemical processing. Right-click a Tank or insert it with a hopper or pipe to liquefy it into a bucket of Water.");
        this.addItem(ItemRegistry.CRYSTALLIZED_LAVA, "Crystallized Lava");
        this.addTooltip(ItemRegistry.CRYSTALLIZED_LAVA, "Lava in solid form for easy transportation, and alchemical processing. Right-click a Tank or insert it with a hopper or pipe to liquefy it into a bucket of Lava.");
    }

    protected void addItemAttributes() {
        this.addItemAttribute(ItemAttribute.addedBy, false, "was added by %1$s");
        this.addItemAttribute(ItemAttribute.addedBy, true, "was not added by %1$s");
        this.addItemAttribute(StandardAttributes.BADLY_DAMAGED, false, "is heavily damaged");
        this.addItemAttribute(StandardAttributes.BADLY_DAMAGED, true, "is not heavily damaged");
        this.addItemAttribute(StandardAttributes.BLASTABLE, false, "can be Smelted in a Blast Furnace");
        this.addItemAttribute(StandardAttributes.BLASTABLE, true, "cannot be Smelted in a Blast Furnace");
        this.addItemAttribute(StandardAttributes.COMPOSTABLE, false, "can be composted");
        this.addItemAttribute(StandardAttributes.COMPOSTABLE, true, "cannot be composted");
        this.addItemAttribute(StandardAttributes.CONSUMABLE, false, "can be eaten");
        this.addItemAttribute(StandardAttributes.CONSUMABLE, true, "cannot be eaten");
        this.addItemAttribute(StandardAttributes.DAMAGED, false, "is damaged");
        this.addItemAttribute(StandardAttributes.DAMAGED, true, "is not damaged");
        this.addItemAttribute(StandardAttributes.ENCHANTED, false, "is enchanted");
        this.addItemAttribute(StandardAttributes.ENCHANTED, true, "is unenchanted");
        this.addItemAttribute(StandardAttributes.EQUIPABLE, false, "can be equipped");
        this.addItemAttribute(StandardAttributes.EQUIPABLE, true, "cannot be equipped");
        this.addItemAttribute(StandardAttributes.FLUID_CONTAINER, false, "can store fluids");
        this.addItemAttribute(StandardAttributes.FLUID_CONTAINER, true, "cannot store fluids");
        this.addItemAttribute(StandardAttributes.FURNACE_FUEL, false, "is furnace fuel");
        this.addItemAttribute(StandardAttributes.FURNACE_FUEL, true, "is not furnace fuel");
        this.addItemAttribute(EnchantAttribute.EMPTY, false, "is enchanted with %1$s");
        this.addItemAttribute(EnchantAttribute.EMPTY, true, "is not enchanted with %1$s");
        this.addItemAttribute(FluidContentsAttribute.EMPTY, false, "contains %1$s");
        this.addItemAttribute(FluidContentsAttribute.EMPTY, true, "does not contain %1$s");
        this.addItemAttribute(ItemNameAttribute.DUMMY, false, "has the custom name %1$s");
        this.addItemAttribute(ItemNameAttribute.DUMMY, true, "does not have the custom name %1$s");
        this.addItemAttribute(InTagAttribute.DUMMY, false, "is tagged %1$s");
        this.addItemAttribute(InTagAttribute.DUMMY, true, "is not tagged %1$s");
        this.addItemAttribute(StandardAttributes.MAX_ENCHANTED, false, "is enchanted at max level");
        this.addItemAttribute(StandardAttributes.MAX_ENCHANTED, true, "is not enchanted at max level");
        this.addItemAttribute(StandardAttributes.NOT_STACKABLE, false, "cannot be stacked");
        this.addItemAttribute(StandardAttributes.NOT_STACKABLE, true, "can be stacked");
        this.addItemAttribute(StandardAttributes.PLACEABLE, false, "is placeable");
        this.addItemAttribute(StandardAttributes.PLACEABLE, true, "is not placeable");
        this.addItemAttribute(StandardAttributes.RENAMED, false, "has a custom name");
        this.addItemAttribute(StandardAttributes.RENAMED, true, "does not have a custom name");
        this.addItemAttribute(StandardAttributes.SMELTABLE, false, "can be Smelted");
        this.addItemAttribute(StandardAttributes.SMELTABLE, true, "cannot be Smelted");
        this.addItemAttribute(StandardAttributes.SMOKABLE, false, "can be Smoked");
        this.addItemAttribute(StandardAttributes.SMOKABLE, true, "cannot be Smoked");
    }

    protected void addItemAttribute(ItemAttribute attribute, boolean inverted, String text) {
        this.add("item_attributes." + attribute.getTranslationKey() + (inverted ? ".inverted" : ""), text);
    }

    private void addConfigurationTranslations() {
        this.addConfig("tooltipHandler", "Tooltip Handler Settings");
        this.addConfig("additionalTooltipHandlerNamespaces", "Additional Tooltip Handler Namespaces");

        this.addConfig("rendering", "Rendering Settings");
        this.addConfig("renderSulfurSourceItem", "Render Sulfur Source Items");
        this.addConfig("enableItemHUD", "Enable Item HUD");
        this.addConfig("enableInWorldHUD", "Enable In-World HUD");
        this.addConfig("enableHeldStackFitOutline", "Enable Held Stack Fit Outline");
        this.addConfig("heldStackFitOutlineRenderMode", "Held Stack Fit Outline Render Mode");
        this.addConfig("enableConnectorEffects", "Enable Connector Effects");
        this.addConfig("enableWireFluxPulses", "Enable Wire Flux Pulses");
        this.addConfig("batteryLightQuality", "Battery Light Quality");
        this.addConfig("batteryLightNearDistance", "Battery Light Near Distance");
        this.addConfig("batteryLightMidDistance", "Battery Light Mid Distance");
        this.addConfig("batteryLightMaxDistance", "Battery Light Max Distance");
        this.addConfig("hudScale", "HUD Scale");

        this.addConfig("misc", "Misc Settings");
    }

    private void addConfig(String key, String name) {
        this.add(Theurgy.MODID + ".configuration." + key, name);
    }


    private void addPrinciples() {
        this.add(SaltDomain.VEGETAL.translationKey(), "Vegetal");
        this.add(SaltDomain.ANIMUS.translationKey(), "Animus");
        this.add(SaltDomain.STRATA.translationKey(), "Strata");
        this.add(SaltDomain.METALLIC.translationKey(), "Metallic");
        this.add(SaltDomain.CRYSTALLINE.translationKey(), "Crystalline");
        this.add(SaltDomain.AETHERIC.translationKey(), "Aetheric");

        this.add(SulfurAspect.FERMENTATIVE.translationKey(), "Fermentative");
        this.add(SulfurAspect.CALORIC.translationKey(), "Caloric");
        this.add(SulfurAspect.SOLAR.translationKey(), "Solar");
        this.add(SulfurAspect.FIXATIVE.translationKey(), "Fixative");
        this.add(SulfurAspect.VITREOUS.translationKey(), "Vitreous");
        this.add(SulfurAspect.UMBRAL.translationKey(), "Umbral");

        this.add(MercuryTier.CRUDE.translationKey(), "Crude");
        this.add(MercuryTier.REFINED.translationKey(), "Refined");
        this.add(MercuryTier.SUBLIMATED.translationKey(), "Sublimated");

        this.addItemTag(ItemTagRegistry.PRINCIPLE_SALTS, "Principle Salts");
        this.addItemTag(ItemTagRegistry.PRINCIPLE_SULFURS, "Principle Sulfurs");
        this.addItemTag(ItemTagRegistry.PRINCIPLE_MERCURIES, "Principle Mercuries");

        this.addItem(ItemRegistry.VEGETAL_SALT, "Vegetal Salt");
        this.addTooltip(ItemRegistry.VEGETAL_SALT, "Tier 1 salt domain of wood, crops, and living flora.");
        this.addItem(ItemRegistry.ANIMUS_SALT, "Animus Salt");
        this.addTooltip(ItemRegistry.ANIMUS_SALT, "Tier 1 salt domain of creatures, flesh, and dropped relics.");
        this.addItem(ItemRegistry.STRATA_SALT, "Strata Salt");
        this.addTooltip(ItemRegistry.STRATA_SALT, "Tier 2 salt domain of stone, earth, and mineral dust.");
        this.addItem(ItemRegistry.METALLIC_SALT, "Metallic Salt");
        this.addTooltip(ItemRegistry.METALLIC_SALT, "Tier 3 salt domain of forged ores and base metals.");
        this.addItem(ItemRegistry.CRYSTALLINE_SALT, "Crystalline Salt");
        this.addTooltip(ItemRegistry.CRYSTALLINE_SALT, "Tier 3 salt domain of gems, shards, and ordered lattices.");
        this.addItem(ItemRegistry.AETHERIC_SALT, "Aetheric Salt");
        this.addTooltip(ItemRegistry.AETHERIC_SALT, "Tier 4 salt domain of netherite and transcendent matter.");

        this.addItem(ItemRegistry.FERMENTATIVE_SULFUR, "Fermentative Sulfur");
        this.addTooltip(ItemRegistry.FERMENTATIVE_SULFUR, "Sulfur aspect of life, growth, crops, wood, and food.");
        this.addItem(ItemRegistry.CALORIC_SULFUR, "Caloric Sulfur");
        this.addTooltip(ItemRegistry.CALORIC_SULFUR, "Sulfur aspect of fuel, heat, redstone, and blaze.");
        this.addItem(ItemRegistry.SOLAR_SULFUR, "Solar Sulfur");
        this.addTooltip(ItemRegistry.SOLAR_SULFUR, "Sulfur aspect of gold, glowstone, honey, and radiance.");
        this.addItem(ItemRegistry.FIXATIVE_SULFUR, "Fixative Sulfur");
        this.addTooltip(ItemRegistry.FIXATIVE_SULFUR, "Sulfur aspect of iron, copper, zinc, stone, and obsidian.");
        this.addItem(ItemRegistry.VITREOUS_SULFUR, "Vitreous Sulfur");
        this.addTooltip(ItemRegistry.VITREOUS_SULFUR, "Sulfur aspect of gems, quartz, lapis, glass, and ice.");
        this.addItem(ItemRegistry.UMBRAL_SULFUR, "Umbral Sulfur");
        this.addTooltip(ItemRegistry.UMBRAL_SULFUR, "Sulfur aspect of void, decay, bones, ender, and netherite.");

        this.addItem(ItemRegistry.CRUDE_MERCURY, "Crude Mercury");
        this.addTooltip(ItemRegistry.CRUDE_MERCURY, "Tier 1 mercury purity for common matter.");
        this.addItem(ItemRegistry.REFINED_MERCURY, "Refined Mercury");
        this.addTooltip(ItemRegistry.REFINED_MERCURY, "Tier 2 mercury purity for noble and volatile matter.");
        this.addItem(ItemRegistry.SUBLIMATED_MERCURY, "Sublimated Mercury");
        this.addTooltip(ItemRegistry.SUBLIMATED_MERCURY, "Tier 3 mercury purity for precious and aetheric matter.");
    }

    @Override
    protected void addTranslations() {
        this.addMisc();
        this.addKeys();
        this.addSubtitles();
        this.addMessages();
        this.addItems();
        this.addPrinciples();
        this.addBlocks();
        this.addFluids();
        this.addIntegrations();
        this.addBehaviours();
        this.addGui();

        this.addItemAttributes();
        this.addConfigurationTranslations();
    }


    @Override
    public void add(String key, String name) {
        super.add(key, name);
    }
}
