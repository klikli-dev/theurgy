// SPDX-FileCopyrightText: 2022 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Consumer;

public class GameTestRegistry {

    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(BuiltInRegistries.TEST_FUNCTION, Theurgy.MODID);

    // --- Mercury Catalyst ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PLACEMENT_AND_DEFAULT_STATE =
            TEST_FUNCTIONS.register("mercury_catalyst_placement", () -> MercuryCatalystGameTests::placementAndDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MERCURY_SHARD_GENERATES_FLUX =
            TEST_FUNCTIONS.register("mercury_catalyst_shard_generates_flux", () -> MercuryCatalystGameTests::mercuryShardGeneratesFlux);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MERCURY_SHARD_IS_CONSUMED =
            TEST_FUNCTIONS.register("mercury_catalyst_shard_is_consumed", () -> MercuryCatalystGameTests::mercuryShardIsConsumed);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MERCURY_CATALYST_REJECTED_PLACEABLE_DONT_DUPLICATE =
            TEST_FUNCTIONS.register("mercury_catalyst_rejected_placeable_dont_duplicate", () -> MercuryCatalystGameTests::rejectedPlaceableBlockDoesNotDuplicate);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISABLED_CATALYST_STILL_GENERATES_FLUX =
            TEST_FUNCTIONS.register("mercury_catalyst_disabled_still_generates_flux", () -> MercuryCatalystGameTests::disabledCatalystStillGeneratesFlux);

    // --- Mercury Capacitor ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CAPACITOR_PLACEMENT =
            TEST_FUNCTIONS.register("mercury_capacitor_placement", () -> MercuryCapacitorGameTests::placementAndDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CAPACITOR_STARTS_EMPTY =
            TEST_FUNCTIONS.register("mercury_capacitor_starts_empty", () -> MercuryCapacitorGameTests::startsEmpty);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CAPACITOR_RECEIVES_FLUX =
            TEST_FUNCTIONS.register("mercury_capacitor_receives_flux", () -> MercuryCapacitorGameTests::receivesFluxFromCatalyst);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CAPACITOR_HAS_CORRECT_CAPACITY =
            TEST_FUNCTIONS.register("mercury_capacitor_has_correct_capacity", () -> MercuryCapacitorGameTests::hasCorrectCapacity);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CAPACITOR_DISABLED_DOES_NOT_RECEIVE_FLUX =
            TEST_FUNCTIONS.register("mercury_capacitor_disabled_does_not_receive_flux", () -> MercuryCapacitorGameTests::disabledCapacitorDoesNotReceiveFlux);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CAPACITOR_NO_PING_PONG =
            TEST_FUNCTIONS.register("mercury_capacitor_no_ping_pong", () -> MercuryCapacitorGameTests::unconfiguredCapacitorsDoNotPingPong);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CAPACITOR_SIDE_MODES =
            TEST_FUNCTIONS.register("mercury_capacitor_side_modes", () -> MercuryCapacitorGameTests::sideModesCanBeConfigured);

    // --- Liquefaction Cauldron ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_PLACEMENT_CREATES_TWO_BLOCK_STRUCTURE =
            TEST_FUNCTIONS.register("lc_placement_creates_two_block_structure", () -> LiquefactionCauldronGameTests::placementCreatesTwoBlockStructure);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_BLOCK_ENTITY_ONLY_ON_LOWER_HALF =
            TEST_FUNCTIONS.register("lc_block_entity_only_on_lower_half", () -> LiquefactionCauldronGameTests::blockEntityOnlyOnLowerHalf);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_BREAKING_LOWER_DESTROYS_UPPER =
            TEST_FUNCTIONS.register("lc_breaking_lower_destroys_upper", () -> LiquefactionCauldronGameTests::breakingLowerDestroysUpper);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_BREAKING_UPPER_DESTROYS_LOWER =
            TEST_FUNCTIONS.register("lc_breaking_upper_destroys_lower", () -> LiquefactionCauldronGameTests::breakingUpperDestroysLower);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_INSERT_INPUT_ITEM =
            TEST_FUNCTIONS.register("lc_insert_input_item", () -> LiquefactionCauldronGameTests::insertInputItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_INSERT_SOLVENT_FLUID =
            TEST_FUNCTIONS.register("lc_insert_solvent_fluid", () -> LiquefactionCauldronGameTests::insertSolventFluid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_EXTRACT_OUTPUT_ITEM =
            TEST_FUNCTIONS.register("lc_extract_output_item", () -> LiquefactionCauldronGameTests::extractOutputItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_PROCESSING_STARTS =
            TEST_FUNCTIONS.register("lc_processing_starts", () -> LiquefactionCauldronGameTests::processingStartsWithHeatInputAndSolvent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_LIT_STATE_TRUE_DURING_PROCESSING =
            TEST_FUNCTIONS.register("lc_lit_state_true_during_processing", () -> LiquefactionCauldronGameTests::litStateTrueDuringProcessing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_INPUT_CONSUMED_OUTPUT_PRODUCED =
            TEST_FUNCTIONS.register("lc_input_consumed_output_produced", () -> LiquefactionCauldronGameTests::inputConsumedSolventDrainedOutputProduced);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_PROCESSING_STOPS_WHEN_HEAT_REMOVED =
            TEST_FUNCTIONS.register("lc_processing_stops_when_heat_removed", () -> LiquefactionCauldronGameTests::processingStopsWhenHeatRemoved);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_PROCESSING_REQUIRES_INPUT =
            TEST_FUNCTIONS.register("lc_processing_requires_input", () -> LiquefactionCauldronGameTests::processingRequiresInput);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_PROCESSING_REQUIRES_SOLVENT =
            TEST_FUNCTIONS.register("lc_processing_requires_solvent", () -> LiquefactionCauldronGameTests::processingRequiresSolvent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_DROPS_ITEMS_WHEN_BROKEN =
            TEST_FUNCTIONS.register("lc_drops_items_when_broken", () -> LiquefactionCauldronGameTests::dropsItemsWhenBroken);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LC_EXTRACT_SOLVENT_FLUID =
            TEST_FUNCTIONS.register("lc_extract_solvent_fluid", () -> LiquefactionCauldronGameTests::extractSolventFluid);

    // --- Calcination Oven ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_PLACEMENT =
            TEST_FUNCTIONS.register("calcination_oven_placement", () -> CalcinationOvenGameTests::placementCreatesTwoBlockStructure);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_BE_ONLY_LOWER =
            TEST_FUNCTIONS.register("calcination_oven_be_only_lower", () -> CalcinationOvenGameTests::blockEntityOnlyOnLowerHalf);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_BREAK_LOWER_DESTROYS_UPPER =
            TEST_FUNCTIONS.register("calcination_oven_break_lower_destroys_upper", () -> CalcinationOvenGameTests::breakingLowerDestroysUpper);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_BREAK_UPPER_DESTROYS_LOWER =
            TEST_FUNCTIONS.register("calcination_oven_break_upper_destroys_lower", () -> CalcinationOvenGameTests::breakingUpperDestroysLower);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_INSERT_INPUT =
            TEST_FUNCTIONS.register("calcination_oven_insert_input", () -> CalcinationOvenGameTests::insertInputItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_EXTRACT_OUTPUT =
            TEST_FUNCTIONS.register("calcination_oven_extract_output", () -> CalcinationOvenGameTests::extractOutputItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_PROCESSING_STARTS =
            TEST_FUNCTIONS.register("calcination_oven_processing_starts", () -> CalcinationOvenGameTests::processingStartsWithHeatAndInput);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_LIT_DURING_PROCESSING =
            TEST_FUNCTIONS.register("calcination_oven_lit_during_processing", () -> CalcinationOvenGameTests::litStateTrueDuringProcessing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_INPUT_CONSUMED_OUTPUT_PRODUCED =
            TEST_FUNCTIONS.register("calcination_oven_input_consumed_output_produced", () -> CalcinationOvenGameTests::inputConsumedAndOutputProduced);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_BLOCKED_OUTPUT_DOES_NOT_CONSUME_INPUT =
            TEST_FUNCTIONS.register("calcination_oven_blocked_output_does_not_consume_input", () -> CalcinationOvenGameTests::blockedOutputDoesNotConsumeInput);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_STOPS_WITHOUT_HEAT =
            TEST_FUNCTIONS.register("calcination_oven_stops_without_heat", () -> CalcinationOvenGameTests::processingStopsWhenHeatRemoved);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_STOPS_WITHOUT_INPUT =
            TEST_FUNCTIONS.register("calcination_oven_stops_without_input", () -> CalcinationOvenGameTests::processingStopsWhenInputEmpty);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> OVEN_DROPS_ITEMS_WHEN_BROKEN =
            TEST_FUNCTIONS.register("calcination_oven_drops_items_when_broken", () -> CalcinationOvenGameTests::dropsItemsWhenBroken);

    // --- Pyromantic Brazier ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_PLACEMENT =
            TEST_FUNCTIONS.register("pyromantic_brazier_placement", () -> PyromanticBrazierGameTests::placementAndDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_LIT_STATE_UPDATES =
            TEST_FUNCTIONS.register("pyromantic_brazier_lit_state_updates", () -> PyromanticBrazierGameTests::litStateUpdatesWhenFuelInserted);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_INSERT_FUEL =
            TEST_FUNCTIONS.register("pyromantic_brazier_insert_fuel", () -> PyromanticBrazierGameTests::insertFuelItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_REJECTS_NON_BURNABLE =
            TEST_FUNCTIONS.register("pyromantic_brazier_rejects_non_burnable", () -> PyromanticBrazierGameTests::rejectsNonBurnableItems);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_FUEL_CONSUMED =
            TEST_FUNCTIONS.register("pyromantic_brazier_fuel_consumed", () -> PyromanticBrazierGameTests::fuelIsConsumedOverTime);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_STACKED_FUEL_SHRINKS =
            TEST_FUNCTIONS.register("pyromantic_brazier_stacked_fuel_shrinks", () -> PyromanticBrazierGameTests::stackedFuelShrinksWhenConsumed);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_FUEL_LEAVES_REMAINDER =
            TEST_FUNCTIONS.register("pyromantic_brazier_fuel_leaves_remainder", () -> PyromanticBrazierGameTests::fuelLeavesCraftingRemainder);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_HEAT_CALCINATION_OVEN =
            TEST_FUNCTIONS.register("pyromantic_brazier_heat_calcination_oven", () -> PyromanticBrazierGameTests::providesHeatToCalcinationOven);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_HEAT_LIQUEFACTION_CAULDRON =
            TEST_FUNCTIONS.register("pyromantic_brazier_heat_liquefaction_cauldron", () -> PyromanticBrazierGameTests::providesHeatToLiquefactionCauldron);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_HEAT_DISTILLER =
            TEST_FUNCTIONS.register("pyromantic_brazier_heat_distiller", () -> PyromanticBrazierGameTests::providesHeatToDistiller);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_STOPS_HEAT_NO_FUEL =
            TEST_FUNCTIONS.register("pyromantic_brazier_stops_heat_no_fuel", () -> PyromanticBrazierGameTests::stopsProvidingHeatWhenFuelRunsOut);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_REMOVE_FUEL =
            TEST_FUNCTIONS.register("pyromantic_brazier_remove_fuel", () -> PyromanticBrazierGameTests::removeFuelViaEmptyHand);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_REJECTED_PLACEABLE_DONT_DUPLICATE =
            TEST_FUNCTIONS.register("pyromantic_brazier_rejected_placeable_dont_duplicate", () -> PyromanticBrazierGameTests::rejectedPlaceableBlockDoesNotDuplicate);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BRAZIER_DROPS_ITEMS_WHEN_BROKEN =
            TEST_FUNCTIONS.register("pyromantic_brazier_drops_items_when_broken", () -> PyromanticBrazierGameTests::dropsItemsWhenBroken);

    // --- Distiller ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_PLACEMENT =
            TEST_FUNCTIONS.register("distiller_placement", () -> DistillerGameTests::placementCreatesTwoBlockStructure);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_BE_ONLY_LOWER =
            TEST_FUNCTIONS.register("distiller_be_only_lower", () -> DistillerGameTests::blockEntityOnlyOnLowerHalf);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_BREAK_LOWER_DESTROYS_UPPER =
            TEST_FUNCTIONS.register("distiller_break_lower_destroys_upper", () -> DistillerGameTests::breakingLowerDestroysUpper);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_BREAK_UPPER_DESTROYS_LOWER =
            TEST_FUNCTIONS.register("distiller_break_upper_destroys_lower", () -> DistillerGameTests::breakingUpperDestroysLower);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_INSERT_INPUT =
            TEST_FUNCTIONS.register("distiller_insert_input", () -> DistillerGameTests::insertInputItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_EXTRACT_OUTPUT =
            TEST_FUNCTIONS.register("distiller_extract_output", () -> DistillerGameTests::extractOutputItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_PROCESSING_STARTS =
            TEST_FUNCTIONS.register("distiller_processing_starts", () -> DistillerGameTests::processingStartsWithHeatAndInput);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_LIT_DURING_PROCESSING =
            TEST_FUNCTIONS.register("distiller_lit_during_processing", () -> DistillerGameTests::litStateTrueDuringProcessing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_INPUT_CONSUMED_OUTPUT_PRODUCED =
            TEST_FUNCTIONS.register("distiller_input_consumed_output_produced", () -> DistillerGameTests::inputConsumedAndOutputProduced);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_STOPS_WITHOUT_HEAT =
            TEST_FUNCTIONS.register("distiller_stops_without_heat", () -> DistillerGameTests::processingStopsWhenHeatRemoved);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_DROPS_ITEMS_WHEN_BROKEN =
            TEST_FUNCTIONS.register("distiller_drops_items_when_broken", () -> DistillerGameTests::dropsItemsWhenBroken);

    // --- Incubator ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_FULL_MACHINE_VALID =
            TEST_FUNCTIONS.register("incubator_full_machine_valid", () -> IncubatorGameTests::fullMachineIsValid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_MISSING_SULFUR_VESSEL_INVALID =
            TEST_FUNCTIONS.register("incubator_missing_sulfur_vessel_invalid", () -> IncubatorGameTests::missingSulfurVesselNamesItsRole);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_MISSING_HEATER_INVALID =
            TEST_FUNCTIONS.register("incubator_missing_heater_invalid", () -> IncubatorGameTests::missingHeaterNamesItsRole);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_VESSEL_NEEDS_PIPE =
            TEST_FUNCTIONS.register("incubator_vessel_needs_pipe", () -> IncubatorGameTests::vesselWithoutPipeIsNotConnected);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_UPPER_HALF_RESOLVES_TO_LOWER =
            TEST_FUNCTIONS.register("incubator_upper_half_resolves_to_lower", () -> IncubatorGameTests::upperHalfResolvesToLowerAndIsNoNode);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_VESSELS_ACCEPT_MATCHING_INSERT_ONLY =
            TEST_FUNCTIONS.register("incubator_vessels_accept_matching_insert_only", () -> IncubatorGameTests::vesselsAcceptOnlyMatchingItemsAndInsertOnly);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_HAPPY_PATH =
            TEST_FUNCTIONS.register("incubator_happy_path_with_fuel", () -> IncubatorGameTests::happyPathWithFuelProducesResult);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_NO_HEAT_NO_PROGRESS =
            TEST_FUNCTIONS.register("incubator_no_heat_no_job", () -> IncubatorGameTests::noHeatMeansNoJobAndNoIngredientsUsed);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_FUEL_ONLY_WHILE_PROGRESSING =
            TEST_FUNCTIONS.register("incubator_fuel_only_while_progressing", () -> IncubatorGameTests::heaterBurnsFuelOnlyWhileTowerProgresses);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_TWO_TOWERS_PARALLEL =
            TEST_FUNCTIONS.register("incubator_two_towers_parallel", () -> IncubatorGameTests::twoTowersRunInParallelWithoutDuplication);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_UNUSABLE_SULFUR_DOES_NOT_BLOCK =
            TEST_FUNCTIONS.register("incubator_unusable_sulfur_does_not_block", () -> IncubatorGameTests::unusableSulfurVesselDoesNotBlockTheMatchingOne);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_FULL_COLLECTOR_STALLS =
            TEST_FUNCTIONS.register("incubator_full_collector_stalls", () -> IncubatorGameTests::fullCollectorStallsFinishedJob);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_BELLOWS_SPEED_UP =
            TEST_FUNCTIONS.register("incubator_bellows_speed_up", () -> IncubatorGameTests::bellowsSpeedUpIncubation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_JOB_SURVIVES_SAVE_LOAD =
            TEST_FUNCTIONS.register("incubator_job_survives_save_load", () -> IncubatorGameTests::jobSurvivesSaveAndLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_BREAKING_TOWER_DROPS =
            TEST_FUNCTIONS.register("incubator_breaking_tower_drops_ingredients", () -> IncubatorGameTests::breakingTowerDropsIngredients);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_DIAGNOSTICS_EMPTY_VESSELS =
            TEST_FUNCTIONS.register("incubator_diagnostics_empty_vessels", () -> IncubatorGameTests::diagnosticsReportEmptyVessels);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_MISSING_SALT_VESSEL_INVALID =
            TEST_FUNCTIONS.register("incubator_missing_salt_vessel_invalid", () -> IncubatorGameTests::missingSaltVesselNamesItsRole);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_MISSING_MERCURY_VESSEL_INVALID =
            TEST_FUNCTIONS.register("incubator_missing_mercury_vessel_invalid", () -> IncubatorGameTests::missingMercuryVesselNamesItsRole);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_MISSING_COLLECTOR_INVALID =
            TEST_FUNCTIONS.register("incubator_missing_collector_invalid", () -> IncubatorGameTests::missingCollectorNamesItsRole);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_VESSEL_HUD_NEEDS_PIPE =
            TEST_FUNCTIONS.register("incubator_vessel_hud_needs_pipe", () -> IncubatorGameTests::vesselWithoutPipeReportsNeedsPipe);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_PLACEMENT =
            TEST_FUNCTIONS.register("incubator_placement", () -> IncubatorGameTests::placementCreatesTwoBlockStructure);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_BREAK_LOWER_DESTROYS_UPPER =
            TEST_FUNCTIONS.register("incubator_break_lower_destroys_upper", () -> IncubatorGameTests::breakingLowerDestroysUpper);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_BREAK_UPPER_DESTROYS_LOWER =
            TEST_FUNCTIONS.register("incubator_break_upper_destroys_lower", () -> IncubatorGameTests::breakingUpperDestroysLower);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_COLD_TOWER_DOES_NOT_CLAIM =
            TEST_FUNCTIONS.register("incubator_cold_tower_does_not_claim", () -> IncubatorGameTests::coldTowerDoesNotClaimIngredients);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_TWO_TOWERS_ONE_SET =
            TEST_FUNCTIONS.register("incubator_two_towers_one_set", () -> IncubatorGameTests::twoTowersWithOneIngredientSetMakeExactlyOneResult);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_MERCURIAL_HEATER_HAPPY_PATH =
            TEST_FUNCTIONS.register("incubator_mercurial_heater_happy_path", () -> IncubatorGameTests::mercurialHeaterHappyPath);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_LEGACY_OUTPUT_SURVIVES =
            TEST_FUNCTIONS.register("incubator_legacy_output_survives", () -> IncubatorGameTests::legacyOutputSurvivesSaveAndLoad);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_BREAK_UPPER_MID_JOB_DROPS_ONCE =
            TEST_FUNCTIONS.register("incubator_break_upper_mid_job_drops_once", () -> IncubatorGameTests::breakingUpperHalfMidJobDropsContentsOnce);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_BREAK_FINISHED_DROPS_RESULT =
            TEST_FUNCTIONS.register("incubator_break_finished_drops_result", () -> IncubatorGameTests::breakingFinishedTowerDropsResultNotIngredients);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_BREAK_VESSEL_DROPS =
            TEST_FUNCTIONS.register("incubator_break_vessel_drops", () -> IncubatorGameTests::breakingVesselDropsContents);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_DIAGNOSTICS_MISSING_HEAT =
            TEST_FUNCTIONS.register("incubator_diagnostics_missing_heat", () -> IncubatorGameTests::missingHeatIsReportedWhenIngredientsWait);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_HUD_MISSING_FUEL =
            TEST_FUNCTIONS.register("incubator_hud_missing_fuel", () -> IncubatorGameTests::hudReportsMissingFuelWithWaitingIngredients);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_HUD_NO_RECIPE =
            TEST_FUNCTIONS.register("incubator_hud_no_recipe", () -> IncubatorGameTests::hudReportsNoRecipeWithFuel);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_HUD_EMPTY_VESSEL_KIND =
            TEST_FUNCTIONS.register("incubator_hud_empty_vessel_kind", () -> IncubatorGameTests::hudReportsEmptyVesselKind);

    // --- Fermentation Vat ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FV_PLACEMENT =
            TEST_FUNCTIONS.register("fermentation_vat_placement", () -> FermentationVatGameTests::placementAndDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FV_FACING =
            TEST_FUNCTIONS.register("fermentation_vat_facing", () -> FermentationVatGameTests::placementWithFacing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FV_INSERT_INPUT =
            TEST_FUNCTIONS.register("fermentation_vat_insert_input", () -> FermentationVatGameTests::insertInputItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FV_INSERT_FLUID =
            TEST_FUNCTIONS.register("fermentation_vat_insert_fluid", () -> FermentationVatGameTests::insertFluid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FV_EXTRACT_OUTPUT =
            TEST_FUNCTIONS.register("fermentation_vat_extract_output", () -> FermentationVatGameTests::extractOutputItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FV_LID_CLOSES =
            TEST_FUNCTIONS.register("fermentation_vat_lid_closes", () -> FermentationVatGameTests::vatCanBeClosed);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FV_HAS_OUTPUT_TRUE =
            TEST_FUNCTIONS.register("fermentation_vat_has_output_true", () -> FermentationVatGameTests::hasOutputBecomesTrue);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FV_HAS_OUTPUT_FALSE =
            TEST_FUNCTIONS.register("fermentation_vat_has_output_false", () -> FermentationVatGameTests::hasOutputBecomesFalseWhenExtracted);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FV_BLOCKED_OUTPUT_DOES_NOT_CONSUME_INPUTS =
            TEST_FUNCTIONS.register("fermentation_vat_blocked_output_does_not_consume_inputs", () -> FermentationVatGameTests::blockedOutputDoesNotConsumeInputsOrFluid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FV_DROPS_ITEMS =
            TEST_FUNCTIONS.register("fermentation_vat_drops_items", () -> FermentationVatGameTests::dropsItemsWhenBroken);

    // --- Digestion Vat ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DV_PLACEMENT =
            TEST_FUNCTIONS.register("digestion_vat_placement", () -> DigestionVatGameTests::placementAndDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DV_FACING =
            TEST_FUNCTIONS.register("digestion_vat_facing", () -> DigestionVatGameTests::placementWithFacing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DV_INSERT_INPUT =
            TEST_FUNCTIONS.register("digestion_vat_insert_input", () -> DigestionVatGameTests::insertInputItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DV_INSERT_FLUID =
            TEST_FUNCTIONS.register("digestion_vat_insert_fluid", () -> DigestionVatGameTests::insertFluid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DV_EXTRACT_OUTPUT =
            TEST_FUNCTIONS.register("digestion_vat_extract_output", () -> DigestionVatGameTests::extractOutputItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DV_LID_CLOSES =
            TEST_FUNCTIONS.register("digestion_vat_lid_closes", () -> DigestionVatGameTests::vatCanBeClosed);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DV_DROPS_ITEMS =
            TEST_FUNCTIONS.register("digestion_vat_drops_items", () -> DigestionVatGameTests::dropsItemsWhenBroken);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DV_BLOCKED_OUTPUT_DOES_NOT_CONSUME_INPUTS =
            TEST_FUNCTIONS.register("digestion_vat_blocked_output_does_not_consume_inputs", () -> DigestionVatGameTests::blockedOutputDoesNotConsumeInputsOrFluid);

    // --- Motion ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_RATIO_MATH =
            TEST_FUNCTIONS.register("motion_ratio_math", () -> MotionGameTests::ratioMath);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_BOILER_HEATS_ONLY_WITH_DEMAND =
            TEST_FUNCTIONS.register("motion_boiler_heats_only_with_demand", () -> MotionGameTests::boilerHeatsOnlyWithDemand);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_BOILER_WITHOUT_HEATER =
            TEST_FUNCTIONS.register("motion_boiler_without_heater", () -> MotionGameTests::boilerWithoutHeaterReportsNoHeater);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_STEAM_ENGINE_BOILER_STEAM =
            TEST_FUNCTIONS.register("motion_steam_engine_boiler_steam", () -> MotionGameTests::steamEngineUsesBoilerSteam);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_STEAM_ENGINE_TANK_STEAM =
            TEST_FUNCTIONS.register("motion_steam_engine_tank_steam", () -> MotionGameTests::steamEngineUsesSteamTank);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_STEAM_ENGINE_IDLE =
            TEST_FUNCTIONS.register("motion_steam_engine_idle_without_demand", () -> MotionGameTests::steamEngineIdleWithoutDemand);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_STEAM_ENGINE_STARVED =
            TEST_FUNCTIONS.register("motion_steam_engine_starved", () -> MotionGameTests::steamEngineStarvedWithoutSteam);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_UNDER_SUPPLY_RATIO =
            TEST_FUNCTIONS.register("motion_under_supply_limits_ratio", () -> MotionGameTests::underSupplyLimitsRatio);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_MERCURIAL_ENGINE_FLUX =
            TEST_FUNCTIONS.register("motion_mercurial_engine_flux", () -> MotionGameTests::mercurialEngineUsesFlux);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_MERCURIAL_ENGINE_STARVED =
            TEST_FUNCTIONS.register("motion_mercurial_engine_starved", () -> MotionGameTests::mercurialEngineStarvedWithoutFlux);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_MERCURIAL_ENGINE_NO_PEDESTAL =
            TEST_FUNCTIONS.register("motion_mercurial_engine_no_pedestal", () -> MotionGameTests::mercurialEngineWithoutPedestalReportsNoPedestal);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_MERCURIAL_ENGINE_INDEPENDENT =
            TEST_FUNCTIONS.register("motion_mercurial_engine_independent", () -> MotionGameTests::mercurialEngineAndPedestalBreakIndependently);

    // --- Motion consumers ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_BELLOWS_UNPOWERED =
            TEST_FUNCTIONS.register("motion_consumers_bellows_unpowered", () -> MotionConsumerGameTests::unpoweredBellowsDoesNothing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_BELLOWS_HEAT =
            TEST_FUNCTIONS.register("motion_consumers_bellows_heat", () -> MotionConsumerGameTests::bellowsRaiseHeatMultiplier);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_GRINDER_DEMAND =
            TEST_FUNCTIONS.register("motion_consumers_grinder_demand", () -> MotionConsumerGameTests::grinderDemandsMotionWhileWorking);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_GRINDER_FEEDS =
            TEST_FUNCTIONS.register("motion_consumers_grinder_feeds_calcination", () -> MotionConsumerGameTests::grinderFeedsCalcination);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_GRINDER_BOILER =
            TEST_FUNCTIONS.register("motion_consumers_grinder_boiler_power", () -> MotionConsumerGameTests::boilerPowersGrinderCalcination);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_GRINDER_IDLE =
            TEST_FUNCTIONS.register("motion_consumers_grinder_without_motion", () -> MotionConsumerGameTests::grinderWithoutMotionStaysIdle);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_PUMP_FILLS =
            TEST_FUNCTIONS.register("motion_consumers_pump_fills_tank", () -> MotionConsumerGameTests::pumpFillsTankFromSource);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_PUMP_FULL =
            TEST_FUNCTIONS.register("motion_consumers_pump_stops_when_full", () -> MotionConsumerGameTests::pumpStopsWhenTankFull);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_PUMP_NO_SOURCE =
            TEST_FUNCTIONS.register("motion_consumers_pump_no_source", () -> MotionConsumerGameTests::pumpWithoutSourceReportsNoSource);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_PUMP_EVEN_TANKS =
            TEST_FUNCTIONS.register("motion_consumers_pump_even_tanks", () -> MotionConsumerGameTests::pumpEvenlyFillsMultipleTanks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_PUMP_STANDALONE =
            TEST_FUNCTIONS.register("motion_consumers_pump_standalone", () -> MotionConsumerGameTests::standalonePumpFillsOwnBufferAndConnectedTank);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_PUMP_LAVA =
            TEST_FUNCTIONS.register("motion_consumers_pump_lava", () -> MotionConsumerGameTests::pumpConsumesLavaSourceBlock);

    // --- Brass Pipe ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_PLACEMENT_DEFAULT_STATE =
            TEST_FUNCTIONS.register("brass_pipe_placement_default_state", () -> BrassPipeGameTests::placementDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_ARM_SHAPE =
            TEST_FUNCTIONS.register("brass_pipe_arm_shape_reaches_boundary", () -> BrassPipeGameTests::armShapeReachesBlockBoundary);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_SNAP_GRID =
            TEST_FUNCTIONS.register("brass_pipe_snaps_to_three_by_three_grid", () -> BrassPipeGameTests::snapsToThreeByThreeGrid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_LANE_ROTATION =
            TEST_FUNCTIONS.register("brass_pipe_lane_rotates_clockwise", () -> BrassPipeGameTests::laneRotatesClockwise);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_EQUAL_LANES_CONNECT =
            TEST_FUNCTIONS.register("brass_pipe_equal_lanes_connect", () -> BrassPipeGameTests::equalLanesConnect);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_LOWER_TO_CENTER =
            TEST_FUNCTIONS.register("brass_pipe_lower_port_connects_to_center_port", () -> BrassPipeGameTests::lowerPortPipeConnectsToCenterPortPipe);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_ROUTED_JOG_SHAPE =
            TEST_FUNCTIONS.register("brass_pipe_routed_jog_shape", () -> BrassPipeGameTests::offCenterPortGeneratesRoutedJogShape);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_SCAN_CHAIN =
            TEST_FUNCTIONS.register("brass_pipe_scan_follows_chain", () -> BrassPipeGameTests::scanFollowsConnectedChain);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_BREAK_SPLITS =
            TEST_FUNCTIONS.register("brass_pipe_breaking_pipe_splits_network", () -> BrassPipeGameTests::breakingPipeSplitsNetwork);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_SCAN_CAP =
            TEST_FUNCTIONS.register("brass_pipe_scan_respects_size_cap", () -> BrassPipeGameTests::scanRespectsSizeCap);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_PLACEMENT_CONNECTS_PORTS =
            TEST_FUNCTIONS.register("brass_pipe_placement_connects_ports", () -> BrassPipeGameTests::placementConnectsToAllApparatusPorts);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_FLOWING_WATER_DOES_NOT_BREAK_PIPE =
            TEST_FUNCTIONS.register("brass_pipe_flowing_water_does_not_break_pipe", () -> BrassPipeGameTests::flowingWaterDoesNotBreakPipe);

    // --- Apparatus pipe alignment ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AP_FLANGES_MATCH_ANCHORS =
            TEST_FUNCTIONS.register("apparatus_pipe_flanges_match_anchors", () -> ApparatusPipeAlignmentGameTests::flangesMatchDeclaredAnchors);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AP_ON_FACE_CONVENTION =
            TEST_FUNCTIONS.register("apparatus_pipe_on_face_follows_art_convention", () -> ApparatusPipeAlignmentGameTests::onFaceFollowsArtConvention);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AP_BLOCKSTATE_ROTATION =
            TEST_FUNCTIONS.register("apparatus_pipe_flanges_rotate_with_blockstate", () -> ApparatusPipeAlignmentGameTests::flangesRotateWithBlockState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AP_BRASS_MODELS =
            TEST_FUNCTIONS.register("apparatus_pipe_brass_models_match_geometry", () -> ApparatusPipeAlignmentGameTests::brassPipeModelsMatchGeometry);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AP_HUD_AND_TRANSLATION =
            TEST_FUNCTIONS.register("apparatus_hud_and_translation", () -> ApparatusPipeAlignmentGameTests::allApparatusBlocksHaveHudTitleAndTranslation);

    // --- Calcination Kiln and Heater ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_FULL_MACHINE_VALID =
            TEST_FUNCTIONS.register("calcination_kiln_full_machine_valid", () -> CalcinationKilnGameTests::fullMachineIsValid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_MISSING_HEATER =
            TEST_FUNCTIONS.register("calcination_kiln_missing_heater_invalid", () -> CalcinationKilnGameTests::missingHeaterIsInvalid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_REQUIRES_PIPES =
            TEST_FUNCTIONS.register("calcination_kiln_requires_pipes", () -> CalcinationKilnGameTests::adjacentNonCoupledApparatusDoNotConnect);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_NEEDS_DIRECT_PIPE =
            TEST_FUNCTIONS.register("calcination_kiln_needs_direct_pipe", () -> CalcinationKilnGameTests::unpipedKilnAbovePipedHeaterReportsNeedsPipe);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_MISMATCHED_PIPE =
            TEST_FUNCTIONS.register("calcination_kiln_anchorless_face", () -> CalcinationKilnGameTests::anchorlessFaceLeavesCrystallizerOut);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_MATCHING_PIPE =
            TEST_FUNCTIONS.register("calcination_kiln_matching_pipe_lane", () -> CalcinationKilnGameTests::matchingPipeLaneConnectsCrystallizer);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_ROTATED_ANCHORS =
            TEST_FUNCTIONS.register("calcination_kiln_rotated_anchors", () -> CalcinationKilnGameTests::rotatedApparatusAnchorsRotate);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_NON_MASTER_DELEGATES =
            TEST_FUNCTIONS.register("calcination_kiln_non_master_delegates", () -> CalcinationKilnGameTests::nonMasterKilnDelegatesInput);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_PRODUCES_ITEM =
            TEST_FUNCTIONS.register("calcination_kiln_produces_item", () -> CalcinationKilnGameTests::calcinationProducesItemInCollector);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_NO_WATER =
            TEST_FUNCTIONS.register("calcination_kiln_no_water_stalls", () -> CalcinationKilnGameTests::noWaterStallsCrystallization);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_FULL_COLLECTOR =
            TEST_FUNCTIONS.register("calcination_kiln_full_collector_stalls", () -> CalcinationKilnGameTests::fullCollectorStallsCrystallization);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_TWO_TOWERS =
            TEST_FUNCTIONS.register("calcination_kiln_two_towers_faster", () -> CalcinationKilnGameTests::twoTowersFinishFasterThanOne);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_DIAGNOSTICS_NO_FUEL =
            TEST_FUNCTIONS.register("calcination_kiln_diagnostics_no_fuel", () -> CalcinationKilnGameTests::diagnosticsReportMissingFuel);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> HEATER_FUEL_ON_DEMAND =
            TEST_FUNCTIONS.register("heater_burns_fuel_only_on_demand", () -> CalcinationKilnGameTests::heaterBurnsFuelOnlyOnDemand);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> HEATER_BURNS_ON_REQUEST =
            TEST_FUNCTIONS.register("heater_burns_on_request", () -> CalcinationKilnGameTests::heaterStartsBurningOnRequest);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> HEATER_FLUX_WITHOUT_FUEL =
            TEST_FUNCTIONS.register("heater_mercury_flux_without_fuel", () -> CalcinationKilnGameTests::heaterUsesMercuryFluxWithoutFuel);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MERCURIAL_HEATER_POWERS_KILN =
            TEST_FUNCTIONS.register("mercurial_heater_powers_kiln", () -> CalcinationKilnGameTests::mercurialHeaterPowersKiln);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> HEATER_NO_HEAT =
            TEST_FUNCTIONS.register("heater_no_heat_without_fuel_or_flux", () -> CalcinationKilnGameTests::heaterWithoutFuelOrFluxProvidesNoHeat);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_COLD_LEAVES_ITEM =
            TEST_FUNCTIONS.register("calcination_kiln_cold_leaves_item", () -> CalcinationKilnGameTests::coldKilnLeavesItemInInput);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_COLD_LEAVES_GROUND =
            TEST_FUNCTIONS.register("calcination_kiln_cold_leaves_ground_item", () -> CalcinationKilnGameTests::coldTowerLeavesGroundItemInGrinder);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_COLD_AND_HOT =
            TEST_FUNCTIONS.register("calcination_kiln_cold_and_hot_one_result", () -> CalcinationKilnGameTests::coldTowerDoesNotBlockHotTowerWithSingleItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_MISSING_HEAT_WAITING =
            TEST_FUNCTIONS.register("calcination_kiln_missing_heat_while_item_waits", () -> CalcinationKilnGameTests::missingHeatIsReportedOnlyWhileItemWaits);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_PAUSE_RESUME =
            TEST_FUNCTIONS.register("calcination_kiln_pauses_without_heat_and_resumes", () -> CalcinationKilnGameTests::calcinationPausesWithoutHeatAndResumes);

    // --- Distillation Apparatus ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_FULL_VALID =
            TEST_FUNCTIONS.register("distillation_apparatus_full_valid", () -> DistillationApparatusGameTests::fullMachineIsValid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_MISSING_GRINDER =
            TEST_FUNCTIONS.register("distillation_apparatus_missing_grinder", () -> DistillationApparatusGameTests::missingGrinderIsInvalid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_MISSING_HEATER =
            TEST_FUNCTIONS.register("distillation_apparatus_missing_heater", () -> DistillationApparatusGameTests::missingHeaterIsInvalid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_INCOMPLETE_CENTRIFUGE =
            TEST_FUNCTIONS.register("distillation_apparatus_incomplete_centrifuge", () -> DistillationApparatusGameTests::incompleteCentrifugeStackIsInvalid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_UNPIPED_MOTOR =
            TEST_FUNCTIONS.register("distillation_apparatus_unpiped_motor", () -> DistillationApparatusGameTests::unpipedCentrifugeMotorReportsNeedsPipe);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_PRODUCES_SHARD =
            TEST_FUNCTIONS.register("distillation_apparatus_produces_shard", () -> DistillationApparatusGameTests::distillationProducesMercuryShardInCollector);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_GRINDER_MERGES =
            TEST_FUNCTIONS.register("distillation_apparatus_grinder_merges", () -> DistillationApparatusGameTests::grinderMergesIncrementalDistillationInputs);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_DISTILLATION_ONLY =
            TEST_FUNCTIONS.register("distillation_apparatus_distillation_only", () -> DistillationApparatusGameTests::grinderAcceptsDistillationOnlyIngredient);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_NO_MOTION =
            TEST_FUNCTIONS.register("distillation_apparatus_no_motion", () -> DistillationApparatusGameTests::noMotionStallsGrinderAndCentrifuge);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_FULL_COLLECTOR =
            TEST_FUNCTIONS.register("distillation_apparatus_full_collector", () -> DistillationApparatusGameTests::fullCollectorStallsSeparation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_TWO_TOWERS =
            TEST_FUNCTIONS.register("distillation_apparatus_two_towers", () -> DistillationApparatusGameTests::twoTowersFinishFasterThanOne);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_TWO_CENTRIFUGES =
            TEST_FUNCTIONS.register("distillation_apparatus_two_centrifuges", () -> DistillationApparatusGameTests::secondCentrifugeSpeedsUpSeparation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_BELLOWS =
            TEST_FUNCTIONS.register("distillation_apparatus_bellows", () -> DistillationApparatusGameTests::bellowsSpeedsUpDistillation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_DROPS_ON_BREAK =
            TEST_FUNCTIONS.register("distillation_apparatus_drops_on_break", () -> DistillationApparatusGameTests::breakingChamberDropsInProgressIngredients);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_GRINDER_BATCHING =
            TEST_FUNCTIONS.register("distillation_apparatus_grinder_batching", () -> DistillationApparatusGameTests::grinderGrindsOneBatchAtATime);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_GRINDER_EXTRACT =
            TEST_FUNCTIONS.register("distillation_apparatus_grinder_extract", () -> DistillationApparatusGameTests::grinderContentsCanBeExtractedByPlayer);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_GRINDER_INCOMPATIBLE =
            TEST_FUNCTIONS.register("distillation_apparatus_grinder_incompatible", () -> DistillationApparatusGameTests::grinderReportsIncompatibleItemInDiagnosticsAndHud);

    // --- Liquefaction Apparatus ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_FULL_VALID =
            TEST_FUNCTIONS.register("liquefaction_apparatus_full_valid", () -> LiquefactionApparatusGameTests::fullMachineIsValid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_MISSING_GRINDER =
            TEST_FUNCTIONS.register("liquefaction_apparatus_missing_grinder", () -> LiquefactionApparatusGameTests::missingGrinderIsInvalid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_MISSING_HEATER =
            TEST_FUNCTIONS.register("liquefaction_apparatus_missing_heater", () -> LiquefactionApparatusGameTests::missingHeaterIsInvalid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_MISSING_TANK =
            TEST_FUNCTIONS.register("liquefaction_apparatus_missing_tank", () -> LiquefactionApparatusGameTests::missingTankIsInvalid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_INCOMPLETE_CENTRIFUGE =
            TEST_FUNCTIONS.register("liquefaction_apparatus_incomplete_centrifuge", () -> LiquefactionApparatusGameTests::incompleteCentrifugeStackIsInvalid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_UNPIPED_VESSEL =
            TEST_FUNCTIONS.register("liquefaction_apparatus_unpiped_vessel", () -> LiquefactionApparatusGameTests::unpipedVesselReportsNeedsPipe);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_PRODUCES_SULFUR =
            TEST_FUNCTIONS.register("liquefaction_apparatus_produces_sulfur", () -> LiquefactionApparatusGameTests::liquefactionProducesSulfurAndConsumesSolvent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_MISSING_SOLVENT =
            TEST_FUNCTIONS.register("liquefaction_apparatus_missing_solvent", () -> LiquefactionApparatusGameTests::missingSolventStallsMacerationAndReportsDiagnosticsAndHud);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_WRONG_FLUID =
            TEST_FUNCTIONS.register("liquefaction_apparatus_wrong_fluid", () -> LiquefactionApparatusGameTests::wrongFluidInTankStallsMaceration);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_SPLIT_SOLVENT =
            TEST_FUNCTIONS.register("liquefaction_apparatus_split_solvent", () -> LiquefactionApparatusGameTests::solventSplitAcrossTwoTanksIsDrainedCleanly);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_NO_MOTION =
            TEST_FUNCTIONS.register("liquefaction_apparatus_no_motion", () -> LiquefactionApparatusGameTests::noMotionStallsGrinderAndCentrifuge);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_FULL_COLLECTOR =
            TEST_FUNCTIONS.register("liquefaction_apparatus_full_collector", () -> LiquefactionApparatusGameTests::fullCollectorStallsSeparation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_TWO_TOWERS =
            TEST_FUNCTIONS.register("liquefaction_apparatus_two_towers", () -> LiquefactionApparatusGameTests::twoTowersFinishFasterThanOne);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_TWO_CENTRIFUGES =
            TEST_FUNCTIONS.register("liquefaction_apparatus_two_centrifuges", () -> LiquefactionApparatusGameTests::secondCentrifugeSpeedsUpSeparation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_BELLOWS =
            TEST_FUNCTIONS.register("liquefaction_apparatus_bellows", () -> LiquefactionApparatusGameTests::bellowsSpeedsUpMaceration);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_DROPS_ON_BREAK =
            TEST_FUNCTIONS.register("liquefaction_apparatus_drops_on_break", () -> LiquefactionApparatusGameTests::breakingVesselDropsInProgressIngredients);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_GRINDER_INCOMPATIBLE =
            TEST_FUNCTIONS.register("liquefaction_apparatus_grinder_incompatible", () -> LiquefactionApparatusGameTests::grinderAcceptsLiquefactionAndRejectsIncompatibleItems);

    // --- Sal Ammoniac Apparatus ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_FULL_VALID =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_full_valid", () -> SalAmmoniacApparatusGameTests::fullMachineIsValid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_MISSING_PELICAN_SIPHON =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_missing_pelican_siphon", () -> SalAmmoniacApparatusGameTests::missingPelicanSiphonIsInvalid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_MISSING_CONDENSER =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_missing_condenser", () -> SalAmmoniacApparatusGameTests::missingCondenserIsInvalid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_INCOMPLETE_CENTRIFUGE =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_incomplete_centrifuge", () -> SalAmmoniacApparatusGameTests::incompleteCentrifugeStackIsInvalid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_UNPIPED_PELICAN =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_unpiped_pelican", () -> SalAmmoniacApparatusGameTests::unpipedPelicanReportsNeedsPipe);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_WATER_ONLY =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_water_only", () -> SalAmmoniacApparatusGameTests::waterOnlyProducesSalAmmoniac);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_WATER_AND_CRYSTAL =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_water_and_crystal", () -> SalAmmoniacApparatusGameTests::waterAndCrystalProducesFullBucketSalAmmoniac);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_CRYSTALLIZED_WATER_NO_TANK =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_crystallized_water_no_tank", () -> SalAmmoniacApparatusGameTests::crystallizedWaterWorksWithoutTank);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_MISSING_WATER =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_missing_water", () -> SalAmmoniacApparatusGameTests::missingWaterStallsSoluteAndReportsDiagnosticsAndHud);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_NO_MOTION =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_no_motion", () -> SalAmmoniacApparatusGameTests::noMotionStallsCentrifugeSeparation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_FULL_TANK =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_full_tank", () -> SalAmmoniacApparatusGameTests::fullAccumulatorStallsSeparation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_TWO_PELICANS =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_two_pelicans", () -> SalAmmoniacApparatusGameTests::twoPelicansProcessInParallel);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_TWO_CENTRIFUGES =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_two_centrifuges", () -> SalAmmoniacApparatusGameTests::secondCentrifugeSpeedsUpSeparation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PUMP_SUPPLIES_WATER =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pump_supplies_water", () -> SalAmmoniacApparatusGameTests::pumpSuppliesWaterForSalAmmoniac);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_DROPS_ON_BREAK =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_drops_on_break", () -> SalAmmoniacApparatusGameTests::breakingPelicanDropsInputAndInProgressSolute);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_REJECT_AND_EXTRACT =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_reject_and_extract", () -> SalAmmoniacApparatusGameTests::pelicanRejectsInvalidItemAndEmptyHandExtracts);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_PLACEMENT_ROTATES_SIPHON =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_placement_rotates_siphon", () -> SalAmmoniacApparatusGameTests::pelicanPlacementRotatesLoneSiphon);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_PLACEMENT_ROTATES_VESSEL =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_placement_rotates_vessel", () -> SalAmmoniacApparatusGameTests::pelicanPlacementRotatesLoneVessel);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_PLACEMENT_PAIRED_UNTOUCHED =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_placement_leaves_paired_partner_alone", () -> SalAmmoniacApparatusGameTests::pelicanPlacementLeavesPairedPartnerAlone);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_PLACEMENT_MULTIPLE_CANDIDATES =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_placement_multiple_candidates", () -> SalAmmoniacApparatusGameTests::pelicanPlacementMultipleCandidatesDeterministic);

    // --- Caloric Flux Emitter ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CFE_PLACEMENT =
            TEST_FUNCTIONS.register("caloric_flux_emitter_placement", () -> CaloricFluxEmitterGameTests::placementWithFacing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CFE_ENABLED =
            TEST_FUNCTIONS.register("caloric_flux_emitter_enabled", () -> CaloricFluxEmitterGameTests::defaultEnabledState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CFE_REDSTONE =
            TEST_FUNCTIONS.register("caloric_flux_emitter_redstone", () -> CaloricFluxEmitterGameTests::redstoneDisablesEmitter);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CFE_ENERGY =
            TEST_FUNCTIONS.register("caloric_flux_emitter_energy", () -> CaloricFluxEmitterGameTests::hasEnergyStorage);

    // --- Sulfuric Flux Emitter ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SFE_PLACEMENT =
            TEST_FUNCTIONS.register("sulfuric_flux_emitter_placement", () -> SulfuricFluxEmitterGameTests::placementWithFacing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SFE_ENERGY =
            TEST_FUNCTIONS.register("sulfuric_flux_emitter_energy", () -> SulfuricFluxEmitterGameTests::hasEnergyStorage);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SFE_LINKING =
            TEST_FUNCTIONS.register("sulfuric_flux_emitter_linking", () -> SulfuricFluxEmitterGameTests::linkPedestals);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SFE_PROCESSING =
            TEST_FUNCTIONS.register("sulfuric_flux_emitter_processing", () -> SulfuricFluxEmitterGameTests::reformationProcessing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SFE_INSUFFICIENT_MERCURY_FLUX =
            TEST_FUNCTIONS.register("sulfuric_flux_emitter_insufficient_mercury_flux", () -> SulfuricFluxEmitterGameTests::insufficientMercuryFluxDoesNotConsumeInputsOrProduceOutput);

    // --- Mercury Flux Emitter ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_PLACEMENT =
            TEST_FUNCTIONS.register("mercury_flux_emitter_placement", () -> MercuryFluxEmitterGameTests::placementWithFacing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_ENERGY =
            TEST_FUNCTIONS.register("mercury_flux_emitter_energy", () -> MercuryFluxEmitterGameTests::hasEnergyStorage);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_LINKING =
            TEST_FUNCTIONS.register("mercury_flux_emitter_linking", () -> MercuryFluxEmitterGameTests::linkTarget);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_FLUX_TRANSFER =
            TEST_FUNCTIONS.register("mercury_flux_emitter_flux_transfer", () -> MercuryFluxEmitterGameTests::transferFluxFromCatalystToCapacitor);

    // --- Reformation Pedestals ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> RP_SOURCE_PLACEMENT =
            TEST_FUNCTIONS.register("reformation_source_placement", () -> ReformationPedestalGameTests::sourcePlacementAndDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> RP_SOURCE_INSERT =
            TEST_FUNCTIONS.register("reformation_source_insert", () -> ReformationPedestalGameTests::sourceInsertItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> RP_SOURCE_REJECTS_INVALID_HELD_ITEM =
            TEST_FUNCTIONS.register("reformation_source_rejects_invalid_held_item", () -> ReformationPedestalGameTests::sourceRejectsInvalidHeldItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> RP_SOURCE_EXTRACT =
            TEST_FUNCTIONS.register("reformation_source_extract", () -> ReformationPedestalGameTests::sourceExtractItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> RP_TARGET_PLACEMENT =
            TEST_FUNCTIONS.register("reformation_target_placement", () -> ReformationPedestalGameTests::targetPlacementAndDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> RP_TARGET_INSERT =
            TEST_FUNCTIONS.register("reformation_target_insert", () -> ReformationPedestalGameTests::targetInsertItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> RP_RESULT_PLACEMENT =
            TEST_FUNCTIONS.register("reformation_result_placement", () -> ReformationPedestalGameTests::resultPlacementAndDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> RP_RESULT_EXTRACT =
            TEST_FUNCTIONS.register("reformation_result_extract", () -> ReformationPedestalGameTests::resultExtractItem);

    // --- Logistics ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_PLACEMENT =
            TEST_FUNCTIONS.register("logistics_node_placement", () -> LogisticsGameTests::connectionNodePlacement);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_INSERTER_PLACEMENT =
            TEST_FUNCTIONS.register("logistics_inserter_placement", () -> LogisticsGameTests::itemInserterPlacement);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_EXTRACTOR_PLACEMENT =
            TEST_FUNCTIONS.register("logistics_extractor_placement", () -> LogisticsGameTests::itemExtractorPlacement);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_FLUID_EXTRACTS_WORLD_SOURCE =
            TEST_FUNCTIONS.register("logistics_fluid_extracts_world_source", () -> LogisticsGameTests::fluidExtractorPullsFromWorldSource);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_ITEM_EXTRACTOR_TARGETS_IN_ANY_REGISTRATION_ORDER =
            TEST_FUNCTIONS.register("logistics_item_extractor_targets_in_any_registration_order", () -> LogisticsGameTests::itemExtractorFindsInserterTargetRegardlessOfRegistrationOrder);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_ITEM_EXTRACTOR_TARGETS_IN_ANY_REGISTRATION_ORDER_REVERSED =
            TEST_FUNCTIONS.register("logistics_item_extractor_targets_in_any_registration_order_reversed", () -> LogisticsGameTests::itemExtractorFindsInserterTargetRegardlessOfRegistrationOrderReversed);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_ITEM_CONNECTOR_RESTORES_ATTACHED_TARGET_ON_LOAD =
            TEST_FUNCTIONS.register("logistics_item_connector_restores_attached_target_on_load", () -> LogisticsGameTests::itemConnectorRestoresAttachedTargetOnLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_FLUID_CONNECTOR_RESTORES_ATTACHED_TARGET_ON_LOAD =
            TEST_FUNCTIONS.register("logistics_fluid_connector_restores_attached_target_on_load", () -> LogisticsGameTests::fluidConnectorRestoresAttachedTargetOnLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NEXUS_PAIRS_ACROSS_PLACEMENT =
            TEST_FUNCTIONS.register("logistics_nexus_pairs_across_placement", () -> LogisticsGameTests::logisticsNexusPairsAcrossPlacement);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_ONLY_CONNECTS_WHEN_ATTACHED_TO_NEXUS =
            TEST_FUNCTIONS.register("logistics_node_only_connects_when_attached_to_nexus", () -> LogisticsGameTests::logisticsConnectionNodeOnlyConnectsWhenAttachedToNexus);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NEXUS_BE_ACCEPTS_ITEM_UUID =
            TEST_FUNCTIONS.register("logistics_nexus_be_accepts_item_uuid", () -> LogisticsGameTests::logisticsNexusBlockEntityAcceptsItemUuid);

    // --- Logistics Capability Proxy ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LCP_PLACEMENT =
            TEST_FUNCTIONS.register("logistics_capability_proxy_placement", () -> LogisticsCapabilityProxyGameTests::placementAndDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LCP_FLUID_FORWARDING =
            TEST_FUNCTIONS.register("logistics_capability_proxy_fluid_forwarding", () -> LogisticsCapabilityProxyGameTests::fluidCapabilityForwarding);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LCP_FLUID_ROUND_ROBIN =
            TEST_FUNCTIONS.register("logistics_capability_proxy_fluid_round_robin", () -> LogisticsCapabilityProxyGameTests::fluidCapabilityRoundRobin);

    // --- Mercury Flux Connector ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_PLACEMENT =
            TEST_FUNCTIONS.register("mercury_flux_connector_placement", () -> MercuryFluxConnectorGameTests::placementAndDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_BUFFER_EMPTY =
            TEST_FUNCTIONS.register("mercury_flux_connector_buffer_empty", () -> MercuryFluxConnectorGameTests::bufferStartsEmpty);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_EXPOSES_CAPABILITY =
            TEST_FUNCTIONS.register("mercury_flux_connector_exposes_capability", () -> MercuryFluxConnectorGameTests::exposesFluxCapability);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_FORWARDS_FLUX =
            TEST_FUNCTIONS.register("mercury_flux_connector_forwards_flux", () -> MercuryFluxConnectorGameTests::forwardsFluxFromCatalystToCapacitor);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_FORWARDS_TO_MULTIPLE =
            TEST_FUNCTIONS.register("mercury_flux_connector_forwards_to_multiple", () -> MercuryFluxConnectorGameTests::forwardsFluxToMultipleCapacitors);

    // --- Divination Rods ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DR_CRAFT_T1 =
            TEST_FUNCTIONS.register("divination_rod_craft_t1", () -> DivinationRodGameTests::craftNormalT1Rod);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DR_CRAFT_ABUNDANT_DIRT_SULFUR =
            TEST_FUNCTIONS.register("divination_rod_craft_abundant_dirt_sulfur", () -> DivinationRodGameTests::craftSulfurAttunedAbundantRodWithDirt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DR_CRAFT_ABUNDANT_COPPER_SULFUR =
            TEST_FUNCTIONS.register("divination_rod_craft_abundant_copper_sulfur", () -> DivinationRodGameTests::craftSulfurAttunedAbundantRodWithCopper);

    public static void onRegisterGameTests(RegisterGameTestsEvent event) {
        registerMercuryCatalystTests(event);
        registerMercuryCapacitorTests(event);
        registerCalcinationOvenTests(event);
        registerPyromanticBrazierTests(event);
        registerLiquefactionCauldronTests(event);
        registerDistillerTests(event);
        registerIncubatorTests(event);
        registerFermentationVatTests(event);
        registerDigestionVatTests(event);
        registerBrassPipeTests(event);
        registerApparatusPipeAlignmentTests(event);
        registerCalcinationKilnTests(event);
        registerDistillationApparatusTests(event);
        registerLiquefactionApparatusTests(event);
        registerSalAmmoniacApparatusTests(event);
        registerMotionTests(event);
        registerMotionConsumerTests(event);
        registerCaloricFluxEmitterTests(event);
        registerSulfuricFluxEmitterTests(event);
        registerMercuryFluxEmitterTests(event);
        registerReformationPedestalTests(event);
        registerLogisticsTests(event);
        registerMercuryFluxConnectorTests(event);
        registerDivinationRodTests(event);
    }

    private static void registerMercuryCatalystTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mercury_catalyst"));
        var structure = Theurgy.loc("mercury_catalyst_test");

        registerTest(event, PLACEMENT_AND_DEFAULT_STATE, environment, structure, 40, 0);
        registerTest(event, MERCURY_SHARD_GENERATES_FLUX, environment, structure, 200, 0);
        registerTest(event, MERCURY_SHARD_IS_CONSUMED, environment, structure, 200, 0);
        registerTest(event, MERCURY_CATALYST_REJECTED_PLACEABLE_DONT_DUPLICATE, environment, structure, 40, 0);
        registerTest(event, DISABLED_CATALYST_STILL_GENERATES_FLUX, environment, structure, 100, 0);
    }

    private static void registerMercuryCapacitorTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mercury_capacitor"));
        var structure = Theurgy.loc("mercury_capacitor_test");

        registerTest(event, CAPACITOR_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, CAPACITOR_STARTS_EMPTY, environment, structure, 40, 0);
        registerTest(event, CAPACITOR_RECEIVES_FLUX, environment, structure, 200, 0);
        registerTest(event, CAPACITOR_HAS_CORRECT_CAPACITY, environment, structure, 40, 0);
        registerTest(event, CAPACITOR_DISABLED_DOES_NOT_RECEIVE_FLUX, environment, structure, 100, 0);
    }

    private static void registerLiquefactionCauldronTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("liquefaction_cauldron"));
        var structure = Theurgy.loc("liquefaction_cauldron_test");

        registerTest(event, LC_PLACEMENT_CREATES_TWO_BLOCK_STRUCTURE, environment, structure, 40, 0);
        registerTest(event, LC_BLOCK_ENTITY_ONLY_ON_LOWER_HALF, environment, structure, 40, 0);
        registerTest(event, LC_BREAKING_LOWER_DESTROYS_UPPER, environment, structure, 40, 0);
        registerTest(event, LC_BREAKING_UPPER_DESTROYS_LOWER, environment, structure, 40, 0);
        registerTest(event, LC_INSERT_INPUT_ITEM, environment, structure, 40, 0);
        registerTest(event, LC_INSERT_SOLVENT_FLUID, environment, structure, 40, 0);
        registerTest(event, LC_EXTRACT_OUTPUT_ITEM, environment, structure, 40, 0);
        registerTest(event, LC_PROCESSING_STARTS, environment, structure, 200, 0);
        registerTest(event, LC_LIT_STATE_TRUE_DURING_PROCESSING, environment, structure, 200, 0);
        registerTest(event, LC_INPUT_CONSUMED_OUTPUT_PRODUCED, environment, structure, 300, 0);
        registerTest(event, LC_PROCESSING_STOPS_WHEN_HEAT_REMOVED, environment, structure, 300, 0);
        registerTest(event, LC_PROCESSING_REQUIRES_INPUT, environment, structure, 100, 0);
        registerTest(event, LC_PROCESSING_REQUIRES_SOLVENT, environment, structure, 100, 0);
        registerTest(event, LC_DROPS_ITEMS_WHEN_BROKEN, environment, structure, 40, 0);
        registerTest(event, LC_EXTRACT_SOLVENT_FLUID, environment, structure, 40, 0);
    }

    private static void registerCalcinationOvenTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("calcination_oven"));
        var structure = Theurgy.loc("calcination_oven_test");

        registerTest(event, OVEN_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, OVEN_BE_ONLY_LOWER, environment, structure, 40, 0);
        registerTest(event, OVEN_BREAK_LOWER_DESTROYS_UPPER, environment, structure, 40, 0);
        registerTest(event, OVEN_BREAK_UPPER_DESTROYS_LOWER, environment, structure, 40, 0);
        registerTest(event, OVEN_INSERT_INPUT, environment, structure, 100, 0);
        registerTest(event, OVEN_EXTRACT_OUTPUT, environment, structure, 100, 0);
        registerTest(event, OVEN_PROCESSING_STARTS, environment, structure, 200, 0);
        registerTest(event, OVEN_LIT_DURING_PROCESSING, environment, structure, 200, 0);
        registerTest(event, OVEN_INPUT_CONSUMED_OUTPUT_PRODUCED, environment, structure, 300, 0);
        registerTest(event, OVEN_BLOCKED_OUTPUT_DOES_NOT_CONSUME_INPUT, environment, structure, 100, 0);
        registerTest(event, OVEN_STOPS_WITHOUT_HEAT, environment, structure, 400, 0);
        registerTest(event, OVEN_STOPS_WITHOUT_INPUT, environment, structure, 300, 0);
        registerTest(event, OVEN_DROPS_ITEMS_WHEN_BROKEN, environment, structure, 40, 0);
    }

    private static void registerPyromanticBrazierTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("pyromantic_brazier"));
        var structure = Theurgy.loc("pyromantic_brazier_test");

        registerTest(event, BRAZIER_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, BRAZIER_LIT_STATE_UPDATES, environment, structure, 100, 0);
        registerTest(event, BRAZIER_INSERT_FUEL, environment, structure, 40, 0);
        registerTest(event, BRAZIER_REJECTS_NON_BURNABLE, environment, structure, 40, 0);
        registerTest(event, BRAZIER_FUEL_CONSUMED, environment, structure, 200, 0);
        registerTest(event, BRAZIER_HEAT_CALCINATION_OVEN, environment, structure, 100, 0);
        registerTest(event, BRAZIER_HEAT_LIQUEFACTION_CAULDRON, environment, structure, 100, 0);
        registerTest(event, BRAZIER_HEAT_DISTILLER, environment, structure, 100, 0);
        registerTest(event, BRAZIER_STOPS_HEAT_NO_FUEL, environment, structure, 300, 0);
        registerTest(event, BRAZIER_REMOVE_FUEL, environment, structure, 40, 0);
        registerTest(event, BRAZIER_REJECTED_PLACEABLE_DONT_DUPLICATE, environment, structure, 40, 0);
        registerTest(event, BRAZIER_DROPS_ITEMS_WHEN_BROKEN, environment, structure, 40, 0);
    }

    private static void registerDistillerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("distiller"));
        var structure = Theurgy.loc("distiller_test");

        registerTest(event, DISTILLER_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, DISTILLER_BE_ONLY_LOWER, environment, structure, 40, 0);
        registerTest(event, DISTILLER_BREAK_LOWER_DESTROYS_UPPER, environment, structure, 40, 0);
        registerTest(event, DISTILLER_BREAK_UPPER_DESTROYS_LOWER, environment, structure, 40, 0);
        registerTest(event, DISTILLER_INSERT_INPUT, environment, structure, 100, 0);
        registerTest(event, DISTILLER_EXTRACT_OUTPUT, environment, structure, 100, 0);
        registerTest(event, DISTILLER_PROCESSING_STARTS, environment, structure, 200, 0);
        registerTest(event, DISTILLER_LIT_DURING_PROCESSING, environment, structure, 200, 0);
        registerTest(event, DISTILLER_INPUT_CONSUMED_OUTPUT_PRODUCED, environment, structure, 300, 0);
        registerTest(event, DISTILLER_STOPS_WITHOUT_HEAT, environment, structure, 400, 0);
        registerTest(event, DISTILLER_DROPS_ITEMS_WHEN_BROKEN, environment, structure, 40, 0);
    }

    private static void registerIncubatorTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("incubator"));
        var structure = Theurgy.loc("incubator_test");

        registerTest(event, INCUBATOR_FULL_MACHINE_VALID, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_MISSING_SULFUR_VESSEL_INVALID, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_MISSING_SALT_VESSEL_INVALID, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_MISSING_MERCURY_VESSEL_INVALID, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_MISSING_COLLECTOR_INVALID, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_MISSING_HEATER_INVALID, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_VESSEL_NEEDS_PIPE, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_VESSEL_HUD_NEEDS_PIPE, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_UPPER_HALF_RESOLVES_TO_LOWER, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_BREAK_LOWER_DESTROYS_UPPER, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_BREAK_UPPER_DESTROYS_LOWER, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_VESSELS_ACCEPT_MATCHING_INSERT_ONLY, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_HAPPY_PATH, environment, structure, 400, 0);
        registerTest(event, INCUBATOR_NO_HEAT_NO_PROGRESS, environment, structure, 300, 0);
        registerTest(event, INCUBATOR_COLD_TOWER_DOES_NOT_CLAIM, environment, structure, 400, 0);
        registerTest(event, INCUBATOR_FUEL_ONLY_WHILE_PROGRESSING, environment, structure, 80, 0);
        registerTest(event, INCUBATOR_TWO_TOWERS_PARALLEL, environment, structure, 400, 0);
        registerTest(event, INCUBATOR_TWO_TOWERS_ONE_SET, environment, structure, 400, 0);
        registerTest(event, INCUBATOR_UNUSABLE_SULFUR_DOES_NOT_BLOCK, environment, structure, 400, 0);
        registerTest(event, INCUBATOR_MERCURIAL_HEATER_HAPPY_PATH, environment, structure, 400, 0);
        registerTest(event, INCUBATOR_FULL_COLLECTOR_STALLS, environment, structure, 600, 0);
        registerTest(event, INCUBATOR_BELLOWS_SPEED_UP, environment, structure, 300, 0);
        registerTest(event, INCUBATOR_JOB_SURVIVES_SAVE_LOAD, environment, structure, 400, 0);
        registerTest(event, INCUBATOR_LEGACY_OUTPUT_SURVIVES, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_BREAK_UPPER_MID_JOB_DROPS_ONCE, environment, structure, 200, 0);
        registerTest(event, INCUBATOR_BREAK_FINISHED_DROPS_RESULT, environment, structure, 300, 0);
        registerTest(event, INCUBATOR_BREAKING_TOWER_DROPS, environment, structure, 300, 0);
        registerTest(event, INCUBATOR_BREAK_VESSEL_DROPS, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_DIAGNOSTICS_EMPTY_VESSELS, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_DIAGNOSTICS_MISSING_HEAT, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_HUD_MISSING_FUEL, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_HUD_NO_RECIPE, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_HUD_EMPTY_VESSEL_KIND, environment, structure, 40, 0);
    }

    private static void registerFermentationVatTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("fermentation_vat"));
        var structure = Theurgy.loc("fermentation_vat_test");

        registerTest(event, FV_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, FV_FACING, environment, structure, 40, 0);
        registerTest(event, FV_INSERT_INPUT, environment, structure, 40, 0);
        registerTest(event, FV_INSERT_FLUID, environment, structure, 40, 0);
        registerTest(event, FV_EXTRACT_OUTPUT, environment, structure, 40, 0);
        registerTest(event, FV_LID_CLOSES, environment, structure, 40, 0);
        registerTest(event, FV_HAS_OUTPUT_TRUE, environment, structure, 40, 0);
        registerTest(event, FV_HAS_OUTPUT_FALSE, environment, structure, 40, 0);
        registerTest(event, FV_BLOCKED_OUTPUT_DOES_NOT_CONSUME_INPUTS, environment, structure, 100, 0);
        registerTest(event, FV_DROPS_ITEMS, environment, structure, 40, 0);
    }

    private static void registerDigestionVatTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("digestion_vat"));
        var structure = Theurgy.loc("digestion_vat_test");

        registerTest(event, DV_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, DV_FACING, environment, structure, 40, 0);
        registerTest(event, DV_INSERT_INPUT, environment, structure, 40, 0);
        registerTest(event, DV_INSERT_FLUID, environment, structure, 40, 0);
        registerTest(event, DV_EXTRACT_OUTPUT, environment, structure, 40, 0);
        registerTest(event, DV_LID_CLOSES, environment, structure, 40, 0);
        registerTest(event, DV_DROPS_ITEMS, environment, structure, 40, 0);
        registerTest(event, DV_BLOCKED_OUTPUT_DOES_NOT_CONSUME_INPUTS, environment, structure, 100, 0);
    }

    private static void registerCalcinationKilnTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("calcination_kiln"));
        var structure = Theurgy.loc("sal_ammoniac_tank_test");

        registerTest(event, CK_FULL_MACHINE_VALID, environment, structure, 40, 0);
        registerTest(event, CK_MISSING_HEATER, environment, structure, 40, 0);
        registerTest(event, CK_REQUIRES_PIPES, environment, structure, 40, 0);
        registerTest(event, CK_NEEDS_DIRECT_PIPE, environment, structure, 40, 0);
        registerTest(event, CK_MISMATCHED_PIPE, environment, structure, 40, 0);
        registerTest(event, CK_MATCHING_PIPE, environment, structure, 40, 0);
        registerTest(event, CK_ROTATED_ANCHORS, environment, structure, 40, 0);
        registerTest(event, CK_NON_MASTER_DELEGATES, environment, structure, 40, 0);
        registerTest(event, CK_PRODUCES_ITEM, environment, structure, 500, 0);
        registerTest(event, CK_NO_WATER, environment, structure, 500, 0);
        registerTest(event, CK_FULL_COLLECTOR, environment, structure, 500, 0);
        registerTest(event, CK_TWO_TOWERS, environment, structure, 500, 0);
        registerTest(event, CK_DIAGNOSTICS_NO_FUEL, environment, structure, 40, 0);
        registerTest(event, HEATER_FUEL_ON_DEMAND, environment, structure, 60, 0);
        registerTest(event, HEATER_BURNS_ON_REQUEST, environment, structure, 40, 0);
        registerTest(event, HEATER_FLUX_WITHOUT_FUEL, environment, structure, 40, 0);
        registerTest(event, MERCURIAL_HEATER_POWERS_KILN, environment, structure, 500, 0);
        registerTest(event, HEATER_NO_HEAT, environment, structure, 40, 0);
        registerTest(event, CK_COLD_LEAVES_ITEM, environment, structure, 500, 0);
        registerTest(event, CK_COLD_LEAVES_GROUND, environment, structure, 400, 0);
        registerTest(event, CK_COLD_AND_HOT, environment, structure, 500, 0);
        registerTest(event, CK_MISSING_HEAT_WAITING, environment, structure, 40, 0);
        registerTest(event, CK_PAUSE_RESUME, environment, structure, 100, 0);
    }

    private static void registerDistillationApparatusTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("distillation_apparatus"));
        var structure = Theurgy.loc("sal_ammoniac_tank_test");

        registerTest(event, DA_FULL_VALID, environment, structure, 40, 0);
        registerTest(event, DA_MISSING_GRINDER, environment, structure, 40, 0);
        registerTest(event, DA_MISSING_HEATER, environment, structure, 40, 0);
        registerTest(event, DA_INCOMPLETE_CENTRIFUGE, environment, structure, 40, 0);
        registerTest(event, DA_UNPIPED_MOTOR, environment, structure, 40, 0);
        registerTest(event, DA_PRODUCES_SHARD, environment, structure, 500, 0);
        registerTest(event, DA_GRINDER_MERGES, environment, structure, 500, 0);
        registerTest(event, DA_DISTILLATION_ONLY, environment, structure, 500, 0);
        registerTest(event, DA_NO_MOTION, environment, structure, 100, 0);
        registerTest(event, DA_FULL_COLLECTOR, environment, structure, 300, 0);
        registerTest(event, DA_TWO_TOWERS, environment, structure, 500, 0);
        registerTest(event, DA_TWO_CENTRIFUGES, environment, structure, 500, 0);
        registerTest(event, DA_BELLOWS, environment, structure, 500, 0);
        registerTest(event, DA_DROPS_ON_BREAK, environment, structure, 100, 0);
        registerTest(event, DA_GRINDER_BATCHING, environment, structure, 100, 0);
        registerTest(event, DA_GRINDER_EXTRACT, environment, structure, 40, 0);
        registerTest(event, DA_GRINDER_INCOMPATIBLE, environment, structure, 40, 0);
    }

    private static void registerLiquefactionApparatusTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("liquefaction_apparatus"));
        var structure = Theurgy.loc("sal_ammoniac_tank_test");

        registerTest(event, LA_FULL_VALID, environment, structure, 40, 0);
        registerTest(event, LA_MISSING_GRINDER, environment, structure, 40, 0);
        registerTest(event, LA_MISSING_HEATER, environment, structure, 40, 0);
        registerTest(event, LA_MISSING_TANK, environment, structure, 40, 0);
        registerTest(event, LA_INCOMPLETE_CENTRIFUGE, environment, structure, 40, 0);
        registerTest(event, LA_UNPIPED_VESSEL, environment, structure, 40, 0);
        registerTest(event, LA_PRODUCES_SULFUR, environment, structure, 500, 0);
        registerTest(event, LA_MISSING_SOLVENT, environment, structure, 100, 0);
        registerTest(event, LA_WRONG_FLUID, environment, structure, 100, 0);
        registerTest(event, LA_SPLIT_SOLVENT, environment, structure, 500, 0);
        registerTest(event, LA_NO_MOTION, environment, structure, 100, 0);
        registerTest(event, LA_FULL_COLLECTOR, environment, structure, 300, 0);
        registerTest(event, LA_TWO_TOWERS, environment, structure, 500, 0);
        registerTest(event, LA_TWO_CENTRIFUGES, environment, structure, 500, 0);
        registerTest(event, LA_BELLOWS, environment, structure, 500, 0);
        registerTest(event, LA_DROPS_ON_BREAK, environment, structure, 100, 0);
        registerTest(event, LA_GRINDER_INCOMPATIBLE, environment, structure, 40, 0);
    }

    private static void registerSalAmmoniacApparatusTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("sal_ammoniac_apparatus"));
        var structure = Theurgy.loc("sal_ammoniac_tank_test");

        registerTest(event, SAA_FULL_VALID, environment, structure, 40, 0);
        registerTest(event, SAA_MISSING_PELICAN_SIPHON, environment, structure, 40, 0);
        registerTest(event, SAA_MISSING_CONDENSER, environment, structure, 40, 0);
        registerTest(event, SAA_INCOMPLETE_CENTRIFUGE, environment, structure, 40, 0);
        registerTest(event, SAA_UNPIPED_PELICAN, environment, structure, 40, 0);
        registerTest(event, SAA_WATER_ONLY, environment, structure, 300, 0);
        registerTest(event, SAA_WATER_AND_CRYSTAL, environment, structure, 300, 0);
        registerTest(event, SAA_CRYSTALLIZED_WATER_NO_TANK, environment, structure, 300, 0);
        registerTest(event, SAA_MISSING_WATER, environment, structure, 60, 0);
        registerTest(event, SAA_NO_MOTION, environment, structure, 120, 0);
        registerTest(event, SAA_FULL_TANK, environment, structure, 200, 0);
        registerTest(event, SAA_TWO_PELICANS, environment, structure, 400, 0);
        registerTest(event, SAA_TWO_CENTRIFUGES, environment, structure, 300, 0);
        registerTest(event, SAA_PUMP_SUPPLIES_WATER, environment, structure, 300, 0);
        registerTest(event, SAA_DROPS_ON_BREAK, environment, structure, 60, 0);
        registerTest(event, SAA_REJECT_AND_EXTRACT, environment, structure, 40, 0);
        registerTest(event, SAA_PELICAN_PLACEMENT_ROTATES_SIPHON, environment, structure, 40, 0);
        registerTest(event, SAA_PELICAN_PLACEMENT_ROTATES_VESSEL, environment, structure, 40, 0);
        registerTest(event, SAA_PELICAN_PLACEMENT_PAIRED_UNTOUCHED, environment, structure, 40, 0);
        registerTest(event, SAA_PELICAN_PLACEMENT_MULTIPLE_CANDIDATES, environment, structure, 40, 0);
    }

    private static void registerMotionTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("motion"));
        var structure = Theurgy.loc("sal_ammoniac_tank_test");

        registerTest(event, MOTION_RATIO_MATH, environment, structure, 40, 0);
        registerTest(event, MOTION_BOILER_HEATS_ONLY_WITH_DEMAND, environment, structure, 40, 0);
        registerTest(event, MOTION_BOILER_WITHOUT_HEATER, environment, structure, 40, 0);
        registerTest(event, MOTION_STEAM_ENGINE_BOILER_STEAM, environment, structure, 60, 0);
        registerTest(event, MOTION_STEAM_ENGINE_TANK_STEAM, environment, structure, 40, 0);
        registerTest(event, MOTION_STEAM_ENGINE_IDLE, environment, structure, 40, 0);
        registerTest(event, MOTION_STEAM_ENGINE_STARVED, environment, structure, 40, 0);
        registerTest(event, MOTION_UNDER_SUPPLY_RATIO, environment, structure, 40, 0);
        registerTest(event, MOTION_MERCURIAL_ENGINE_FLUX, environment, structure, 40, 0);
        registerTest(event, MOTION_MERCURIAL_ENGINE_STARVED, environment, structure, 40, 0);
        registerTest(event, MOTION_MERCURIAL_ENGINE_NO_PEDESTAL, environment, structure, 40, 0);
        registerTest(event, MOTION_MERCURIAL_ENGINE_INDEPENDENT, environment, structure, 40, 0);
    }

    private static void registerMotionConsumerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("motion_consumers"));
        var structure = Theurgy.loc("sal_ammoniac_tank_test");

        registerTest(event, MC_BELLOWS_UNPOWERED, environment, structure, 40, 0);
        registerTest(event, MC_BELLOWS_HEAT, environment, structure, 60, 0);
        registerTest(event, MC_GRINDER_DEMAND, environment, structure, 40, 0);
        registerTest(event, MC_GRINDER_FEEDS, environment, structure, 400, 0);
        registerTest(event, MC_GRINDER_BOILER, environment, structure, 400, 0);
        registerTest(event, MC_GRINDER_IDLE, environment, structure, 300, 0);
        registerTest(event, MC_PUMP_FILLS, environment, structure, 40, 0);
        registerTest(event, MC_PUMP_FULL, environment, structure, 40, 0);
        registerTest(event, MC_PUMP_NO_SOURCE, environment, structure, 40, 0);
        registerTest(event, MC_PUMP_EVEN_TANKS, environment, structure, 40, 0);
        registerTest(event, MC_PUMP_STANDALONE, environment, structure, 80, 0);
        registerTest(event, MC_PUMP_LAVA, environment, structure, 40, 0);
    }

    private static void registerBrassPipeTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("brass_pipe"));
        var structure = Theurgy.loc("sal_ammoniac_tank_test");

        registerTest(event, BP_PLACEMENT_DEFAULT_STATE, environment, structure, 40, 0);
        registerTest(event, BP_ARM_SHAPE, environment, structure, 40, 0);
        registerTest(event, BP_SNAP_GRID, environment, structure, 40, 0);
        registerTest(event, BP_LANE_ROTATION, environment, structure, 40, 0);
        registerTest(event, BP_EQUAL_LANES_CONNECT, environment, structure, 40, 0);
        registerTest(event, BP_LOWER_TO_CENTER, environment, structure, 40, 0);
        registerTest(event, BP_ROUTED_JOG_SHAPE, environment, structure, 40, 0);
        registerTest(event, BP_SCAN_CHAIN, environment, structure, 40, 0);
        registerTest(event, BP_BREAK_SPLITS, environment, structure, 40, 0);
        registerTest(event, BP_SCAN_CAP, environment, structure, 40, 0);
        registerTest(event, BP_PLACEMENT_CONNECTS_PORTS, environment, structure, 40, 0);
        registerTest(event, BP_FLOWING_WATER_DOES_NOT_BREAK_PIPE, environment, structure, 40, 0);
    }

    private static void registerApparatusPipeAlignmentTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("apparatus_pipe_alignment"));
        var structure = Theurgy.loc("sal_ammoniac_tank_test");

        registerTest(event, AP_FLANGES_MATCH_ANCHORS, environment, structure, 40, 0);
        registerTest(event, AP_ON_FACE_CONVENTION, environment, structure, 40, 0);
        registerTest(event, AP_BLOCKSTATE_ROTATION, environment, structure, 40, 0);
        registerTest(event, AP_BRASS_MODELS, environment, structure, 40, 0);
        registerTest(event, AP_HUD_AND_TRANSLATION, environment, structure, 40, 0);
    }

    private static void registerCaloricFluxEmitterTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("caloric_flux_emitter"));
        var structure = Theurgy.loc("caloric_flux_emitter_test");

        registerTest(event, CFE_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, CFE_ENABLED, environment, structure, 40, 0);
        registerTest(event, CFE_REDSTONE, environment, structure, 40, 0);
        registerTest(event, CFE_ENERGY, environment, structure, 40, 0);
    }

    private static void registerSulfuricFluxEmitterTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("sulfuric_flux_emitter"));
        var structure = Theurgy.loc("sulfuric_flux_emitter_test");

        registerTest(event, SFE_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, SFE_ENERGY, environment, structure, 40, 0);
        registerTest(event, SFE_LINKING, environment, structure, 40, 0);
        registerTest(event, SFE_PROCESSING, environment, structure, 200, 0);
        registerTest(event, SFE_INSUFFICIENT_MERCURY_FLUX, environment, structure, 200, 0);
    }

    private static void registerMercuryFluxEmitterTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mercury_flux_emitter"));
        var structure = Theurgy.loc("mercury_flux_emitter_test");

        registerTest(event, MFE_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, MFE_ENERGY, environment, structure, 40, 0);
        registerTest(event, MFE_LINKING, environment, structure, 40, 0);
        registerTest(event, MFE_FLUX_TRANSFER, environment, structure, 200, 0);
    }

    private static void registerReformationPedestalTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("reformation_pedestal"));
        var structure = Theurgy.loc("reformation_pedestal_test");

        registerTest(event, RP_SOURCE_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, RP_SOURCE_INSERT, environment, structure, 40, 0);
        registerTest(event, RP_SOURCE_REJECTS_INVALID_HELD_ITEM, environment, structure, 40, 0);
        registerTest(event, RP_SOURCE_EXTRACT, environment, structure, 40, 0);
        registerTest(event, RP_TARGET_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, RP_TARGET_INSERT, environment, structure, 40, 0);
        registerTest(event, RP_RESULT_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, RP_RESULT_EXTRACT, environment, structure, 40, 0);
    }

    private static void registerLogisticsTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("logistics"));
        var structure = Theurgy.loc("logistics_test");

        registerTest(event, LOG_NODE_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, LOG_INSERTER_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, LOG_EXTRACTOR_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, LOG_FLUID_EXTRACTS_WORLD_SOURCE, environment, structure, 80, 0);
        registerTest(event, LOG_ITEM_EXTRACTOR_TARGETS_IN_ANY_REGISTRATION_ORDER, environment, structure, 40, 0);
        registerTest(event, LOG_ITEM_EXTRACTOR_TARGETS_IN_ANY_REGISTRATION_ORDER_REVERSED, environment, structure, 40, 0);
        registerTest(event, LOG_ITEM_CONNECTOR_RESTORES_ATTACHED_TARGET_ON_LOAD, environment, structure, 40, 0);
        registerTest(event, LOG_FLUID_CONNECTOR_RESTORES_ATTACHED_TARGET_ON_LOAD, environment, structure, 40, 0);
        registerTest(event, LOG_NEXUS_PAIRS_ACROSS_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, LOG_NODE_ONLY_CONNECTS_WHEN_ATTACHED_TO_NEXUS, environment, structure, 40, 0);
        registerTest(event, LOG_NEXUS_BE_ACCEPTS_ITEM_UUID, environment, structure, 40, 0);
        registerTest(event, LCP_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, LCP_FLUID_FORWARDING, environment, structure, 100, 0);
        registerTest(event, LCP_FLUID_ROUND_ROBIN, environment, structure, 100, 0);
    }

    private static void registerMercuryFluxConnectorTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mercury_flux_connector"));
        var structure = Theurgy.loc("mercury_capacitor_test");

        registerTest(event, MFC_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, MFC_BUFFER_EMPTY, environment, structure, 40, 0);
        registerTest(event, MFC_EXPOSES_CAPABILITY, environment, structure, 40, 0);
        registerTest(event, MFC_FORWARDS_FLUX, environment, structure, 400, 0);
        registerTest(event, MFC_FORWARDS_TO_MULTIPLE, environment, structure, 400, 0);
    }

    private static void registerDivinationRodTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("divination_rod"));
        var structure = Theurgy.loc("reformation_pedestal_test");

        registerTest(event, DR_CRAFT_T1, environment, structure, 40, 0);
        registerTest(event, DR_CRAFT_ABUNDANT_DIRT_SULFUR, environment, structure, 40, 0);
        registerTest(event, DR_CRAFT_ABUNDANT_COPPER_SULFUR, environment, structure, 40, 0);
    }

    private static void registerTest(
            RegisterGameTestsEvent event,
            DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> test,
            Holder<TestEnvironmentDefinition<?>> environment,
            Identifier structure,
            int maxTicks,
            int setupTicks
    ) {
        var testData = new TestData<>(environment, structure, maxTicks, setupTicks, true);
        event.registerTest(test.getId(), new FunctionGameTestInstance(test.getKey(), testData));
    }
}
