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

@SuppressWarnings({"deprecation", "removal"})
public class GameTestRegistry {

    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(BuiltInRegistries.TEST_FUNCTION, Theurgy.MODID);

    // --- Mercury Catalyst ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PLACEMENT_AND_DEFAULT_STATE =
            TEST_FUNCTIONS.register("mercury_catalyst_placement", () -> MercuryCatalystGameTests::placementAndDefaultState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MERCURY_CRUDE_GENERATES_FLUX =
            TEST_FUNCTIONS.register("mercury_catalyst_crude_mercury_generates_flux", () -> MercuryCatalystGameTests::crudeMercuryGeneratesFlux);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MERCURY_CRUDE_IS_CONSUMED =
            TEST_FUNCTIONS.register("mercury_catalyst_crude_mercury_is_consumed", () -> MercuryCatalystGameTests::crudeMercuryIsConsumed);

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
    // --- Mercury Flux Battery ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_PLACEMENT =
            TEST_FUNCTIONS.register("mercury_flux_battery_placement", () -> MercuryFluxBatteryGameTests::placementDefaultStateAndShape);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_CONNECTIONS =
            TEST_FUNCTIONS.register("mercury_flux_battery_connections", () -> MercuryFluxBatteryGameTests::connectionPropertiesPlaceRemoveAndRotate);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_MERGE =
            TEST_FUNCTIONS.register("mercury_flux_battery_merge", () -> MercuryFluxBatteryGameTests::bankMergeSplitAndConservation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_NO_MERGE =
            TEST_FUNCTIONS.register("mercury_flux_battery_no_merge", () -> MercuryFluxBatteryGameTests::doesNotMergeWithCapacitorsAndNoPingPong);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_SIDE_MODES =
            TEST_FUNCTIONS.register("mercury_flux_battery_side_modes", () -> MercuryFluxBatteryGameTests::sideModesAndRedstone);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_SAVE_LOAD =
            TEST_FUNCTIONS.register("mercury_flux_battery_save_load", () -> MercuryFluxBatteryGameTests::saveLoadPreservesSharesAndSideModes);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_COLUMN =
            TEST_FUNCTIONS.register("mercury_flux_battery_column_connections", () -> MercuryFluxBatteryGameTests::columnIndexAndConnectionsAreCachedAndInvalidated);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_SYNC =
            TEST_FUNCTIONS.register("mercury_flux_battery_sync", () -> MercuryFluxBatteryGameTests::syncedFillFractionAndLight);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_APPARATUS =
            TEST_FUNCTIONS.register("mercury_flux_battery_apparatus", () -> MercuryFluxBatteryGameTests::apparatusRolePipesAndDirectLinks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_GENERATOR =
            TEST_FUNCTIONS.register("mercury_flux_battery_generator", () -> MercuryFluxBatteryGameTests::generatorFillsBatteryBank);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_SIZE_LIMIT =
            TEST_FUNCTIONS.register("mercury_flux_battery_size_limit", () -> MercuryFluxBatteryGameTests::bankSizeLimitAndLongTotals);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_RECIPE =
            TEST_FUNCTIONS.register("mercury_flux_battery_recipe", () -> MercuryFluxBatteryGameTests::recipeUsesGlassCopperBrassWithoutFluxOrLegacy);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_TRANSACTIONS =
            TEST_FUNCTIONS.register("mercury_flux_battery_transactions", () -> MercuryFluxBatteryGameTests::nestedTransactionsConserveShares);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_COMPONENTS =
            TEST_FUNCTIONS.register("mercury_flux_battery_components", () -> MercuryFluxBatteryGameTests::itemComponentsAndCreativePick);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_POWERED_PLACEMENT =
            TEST_FUNCTIONS.register("mercury_flux_battery_powered_placement", () -> MercuryFluxBatteryGameTests::placingIntoPoweredBankKeepsDisabled);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_LIGHT_QUIET =
            TEST_FUNCTIONS.register("mercury_flux_battery_light_quiet", () -> MercuryFluxBatteryGameTests::lightChangeDoesNotUpdateNeighbours);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_PISTON =
            TEST_FUNCTIONS.register("mercury_flux_battery_piston", () -> MercuryFluxBatteryGameTests::pistonCannotMoveOrLoseFlux);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_LEADER_HANDOFF =
            TEST_FUNCTIONS.register("mercury_flux_battery_leader_handoff", () -> MercuryFluxBatteryGameTests::leaderLossKeepsRemainingBankSynced);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_INDIRECT_ROUTE =
            TEST_FUNCTIONS.register("mercury_flux_battery_indirect_route", () -> MercuryFluxBatteryGameTests::indirectRouteBetweenCapacitorAndBattery);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_LIGHT_SEAMS =
            TEST_FUNCTIONS.register("mercury_flux_battery_light_seams", () -> MercuryFluxBatteryVisualGameTests::lightIsContinuousAcrossStackedBlocks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_LIGHT_LINKS =
            TEST_FUNCTIONS.register("mercury_flux_battery_light_links", () -> MercuryFluxBatteryVisualGameTests::linkPulsesMeetInTheMiddle);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_LIGHT_MOTION =
            TEST_FUNCTIONS.register("mercury_flux_battery_light_motion", () -> MercuryFluxBatteryVisualGameTests::lightIsDeterministicAndSmooth);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_LIGHT_BOUNDS =
            TEST_FUNCTIONS.register("mercury_flux_battery_light_bounds", () -> MercuryFluxBatteryVisualGameTests::lightStaysInsideTheJar);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_LIGHT_BUDGET =
            TEST_FUNCTIONS.register("mercury_flux_battery_light_budget", () -> MercuryFluxBatteryVisualGameTests::lightStaysInsideItsVertexBudget);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_MODEL_PARTS =
            TEST_FUNCTIONS.register("mercury_flux_battery_model_parts", () -> MercuryFluxBatteryVisualGameTests::everyStateHasItsParts);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_PIPE_FIT =
            TEST_FUNCTIONS.register("mercury_flux_battery_pipe_fit", () -> MercuryFluxBatteryVisualGameTests::pipesMeetTheJar);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_CONNECTION_TYPES =
            TEST_FUNCTIONS.register("mercury_flux_battery_connection_types", () -> MercuryFluxBatteryGameTests::connectionTypesPerFace);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BATTERY_LIGHT_QUALITY =
            TEST_FUNCTIONS.register("mercury_flux_battery_light_quality", () -> MercuryFluxBatteryVisualGameTests::lightConfigDefaultsAndQualityOptions);

    // --- Excitation Coil (Mercury Catalyst multiblock) ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_MINIMAL =
            TEST_FUNCTIONS.register("excitation_coil_minimal", () -> ExcitationCoilGameTests::minimalBuildAndMissingBattery);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_CRUDE =
            TEST_FUNCTIONS.register("excitation_coil_crude_mercury", () -> ExcitationCoilGameTests::crudeMercuryProducesFlux);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_RATE =
            TEST_FUNCTIONS.register("excitation_coil_rate", () -> ExcitationCoilGameTests::baseRateAndConservation);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_NO_LEGACY_CRAFTING =
            TEST_FUNCTIONS.register("excitation_coil_no_legacy_mercury_crafting", () -> ExcitationCoilGameTests::noCraftingRecipeNeedsLegacyMercury);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_GRINDER =
            TEST_FUNCTIONS.register("excitation_coil_grinder", () -> ExcitationCoilGameTests::grinderMotionRateAndBonus);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_PARALLEL =
            TEST_FUNCTIONS.register("excitation_coil_parallel", () -> ExcitationCoilGameTests::parallelCoils);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_BANK_FULL =
            TEST_FUNCTIONS.register("excitation_coil_bank_full", () -> ExcitationCoilGameTests::bankFullPauseAndResume);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_BREAK =
            TEST_FUNCTIONS.register("excitation_coil_break", () -> ExcitationCoilGameTests::breakPartsMidProcess);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_BREAK_BEFORE_FLUX =
            TEST_FUNCTIONS.register("excitation_coil_break_before_flux", () -> ExcitationCoilGameTests::breakBeforeAnyFluxReturnsSourceItem);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_DISABLED =
            TEST_FUNCTIONS.register("excitation_coil_disabled_battery", () -> ExcitationCoilGameTests::disabledBatteriesPauseWithoutLoss);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_SAVE_LOAD =
            TEST_FUNCTIONS.register("excitation_coil_save_load", () -> ExcitationCoilGameTests::saveLoadMidJob);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_HOPPER =
            TEST_FUNCTIONS.register("excitation_coil_hopper", () -> ExcitationCoilGameTests::hopperAndHandInput);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_REDSTONE =
            TEST_FUNCTIONS.register("excitation_coil_redstone", () -> ExcitationCoilGameTests::redstonePausesAndResumes);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_PREVIEW =
            TEST_FUNCTIONS.register("excitation_coil_preview", () -> ExcitationCoilGameTests::previewLayoutsAndHudDiagnostics);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_GEOMETRY =
            TEST_FUNCTIONS.register("excitation_coil_geometry", () -> ExcitationCoilGameTests::geometryAnchors);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EC_END_TO_END =
            TEST_FUNCTIONS.register("excitation_coil_end_to_end", () -> ExcitationCoilGameTests::endToEndToEnginePedestal);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_NO_RECIPES =
            TEST_FUNCTIONS.register("distiller_no_recipes", () -> DistillerGameTests::hasNoRecipes);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_EXTRACT_OUTPUT =
            TEST_FUNCTIONS.register("distiller_extract_output", () -> DistillerGameTests::extractOutputItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DISTILLER_DROPS_ITEMS_WHEN_BROKEN =
            TEST_FUNCTIONS.register("distiller_drops_items_when_broken", () -> DistillerGameTests::dropsItemsWhenBroken);

    // --- Incubator ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_PLACEMENT =
            TEST_FUNCTIONS.register("incubator_placement", () -> IncubatorGameTests::placementCreatesTwoBlockStructure);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_CONNECTION_STATES_DEFAULT_FALSE =
            TEST_FUNCTIONS.register("incubator_connection_states_default_false", () -> IncubatorGameTests::connectionStatesDefaultFalse);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_BREAK_LOWER_DESTROYS_UPPER =
            TEST_FUNCTIONS.register("incubator_break_lower_destroys_upper", () -> IncubatorGameTests::breakingLowerDestroysUpper);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_BREAK_UPPER_DESTROYS_LOWER =
            TEST_FUNCTIONS.register("incubator_break_upper_destroys_lower", () -> IncubatorGameTests::breakingUpperDestroysLower);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_MERCURY_VESSEL_CONNECTION =
            TEST_FUNCTIONS.register("incubator_mercury_vessel_connection", () -> IncubatorGameTests::placingMercuryVesselUpdatesConnection);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_SALT_VESSEL_CONNECTION =
            TEST_FUNCTIONS.register("incubator_salt_vessel_connection", () -> IncubatorGameTests::placingSaltVesselUpdatesConnection);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_SULFUR_VESSEL_CONNECTION =
            TEST_FUNCTIONS.register("incubator_sulfur_vessel_connection", () -> IncubatorGameTests::placingSulfurVesselUpdatesConnection);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_REMOVING_VESSEL_CONNECTION =
            TEST_FUNCTIONS.register("incubator_removing_vessel_connection", () -> IncubatorGameTests::removingVesselUpdatesConnection);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_VALID_MULTIBLOCK =
            TEST_FUNCTIONS.register("incubator_valid_multiblock", () -> IncubatorGameTests::allThreeVesselsCreateValidMultiblock);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_INSERT_MERCURY =
            TEST_FUNCTIONS.register("incubator_insert_mercury", () -> IncubatorGameTests::insertMercuryItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_INSERT_SALT =
            TEST_FUNCTIONS.register("incubator_insert_salt", () -> IncubatorGameTests::insertSaltItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_INSERT_SULFUR =
            TEST_FUNCTIONS.register("incubator_insert_sulfur", () -> IncubatorGameTests::insertSulfurItem);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_EXTRACT_ITEMS =
            TEST_FUNCTIONS.register("incubator_extract_items", () -> IncubatorGameTests::extractItemsFromVessels);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_PROCESSING_STARTS =
            TEST_FUNCTIONS.register("incubator_processing_starts", () -> IncubatorGameTests::processingStartsWithHeatAndAllInputs);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_INPUTS_CONSUMED_OUTPUT_PRODUCED =
            TEST_FUNCTIONS.register("incubator_inputs_consumed_output_produced", () -> IncubatorGameTests::inputsConsumedAndOutputProduced);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_BLOCKED_OUTPUT_DOES_NOT_CONSUME_VESSEL_INPUTS =
            TEST_FUNCTIONS.register("incubator_blocked_output_does_not_consume_vessel_inputs", () -> IncubatorGameTests::blockedOutputDoesNotConsumeVesselInputs);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_EXTRACT_OUTPUT =
            TEST_FUNCTIONS.register("incubator_extract_output", () -> IncubatorGameTests::extractOutputFromIncubator);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INCUBATOR_STOPS_WITHOUT_HEAT =
            TEST_FUNCTIONS.register("incubator_stops_without_heat", () -> IncubatorGameTests::processingStopsWhenHeatRemoved);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_MERCURIAL_ENGINE_NO_PIPE =
            TEST_FUNCTIONS.register("motion_mercurial_engine_needs_no_pipe", () -> MotionGameTests::barePedestalAndEngineNeedsNoPipe);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_MERCURIAL_ENGINE_PLACED_AFTER =
            TEST_FUNCTIONS.register("motion_mercurial_engine_placed_after_pulley_and_belt", () -> MotionGameTests::pulleyAndBeltOnPedestalFirstEngineAfterwardsDrivesGrinder);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_MERCURIAL_ENGINE_REMOVED =
            TEST_FUNCTIONS.register("motion_mercurial_engine_removed_stops_and_return_resumes", () -> MotionGameTests::engineRemovedStopsMotionAndPutBackResumes);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_MERCURIAL_PEDESTAL_REMOVED =
            TEST_FUNCTIONS.register("motion_mercurial_pedestal_removed_drops_pulley", () -> MotionGameTests::pedestalRemovedDropsPulley);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_MERCURIAL_OLD_PULLEY_ON_ENGINE =
            TEST_FUNCTIONS.register("motion_mercurial_old_pulley_on_engine_drops_once", () -> MotionGameTests::oldPulleyOnEngineBlockDropsOnce);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MOTION_MERCURIAL_PEDESTAL_NO_ENGINE =
            TEST_FUNCTIONS.register("motion_mercurial_pedestal_without_engine_reports_no_engine", () -> MotionGameTests::pedestalWithoutEngineReportsNoEngine);

    // --- Motion consumers ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_BELLOWS_UNPOWERED =
            TEST_FUNCTIONS.register("motion_consumers_bellows_unpowered", () -> MotionConsumerGameTests::unpoweredBellowsDoesNothing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_BELLOWS_HEAT =
            TEST_FUNCTIONS.register("motion_consumers_bellows_heat", () -> MotionConsumerGameTests::bellowsRaiseHeatMultiplier);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_GRINDER_DEMAND =
            TEST_FUNCTIONS.register("motion_consumers_grinder_without_belt_demands_nothing", () -> MotionConsumerGameTests::grinderWithoutBeltDemandsNothing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_GRINDER_SPEED_CONNECTED =
            TEST_FUNCTIONS.register("motion_consumers_grinder_speed_counts_connected_only", () -> MotionConsumerGameTests::grinderSpeedCountsConnectedGrindersOnly);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_PUMP_PASSIVE =
            TEST_FUNCTIONS.register("motion_consumers_pump_passive_without_belt", () -> MotionConsumerGameTests::pumpPassiveWithoutBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_GRINDER_UNPOWERED_SECOND =
            TEST_FUNCTIONS.register("motion_consumers_unpowered_second_grinder", () -> MotionConsumerGameTests::unpoweredSecondGrinderAddsNoSpeed);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MC_GRINDER_UNPOWERED_FIRST =
            TEST_FUNCTIONS.register("motion_consumers_unpowered_first_grinder", () -> MotionConsumerGameTests::unpoweredFirstGrinderAddsNoSpeed);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_HEATER_NO_PORTS =
            TEST_FUNCTIONS.register("brass_pipe_heater_has_no_connections", () -> BrassPipeGameTests::heaterHasNoPipeConnections);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BP_OLD_HEATER_CONNECTION =
            TEST_FUNCTIONS.register("brass_pipe_old_connection_to_heater_drops", () -> BrassPipeGameTests::oldPipeConnectionToHeaterDrops);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_NON_MASTER_ACTIVE_STABLE =
            TEST_FUNCTIONS.register("calcination_kiln_non_master_active_stable", () -> CalcinationKilnGameTests::nonMasterActiveStable);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_DISCONNECTED_INACTIVE =
            TEST_FUNCTIONS.register("calcination_kiln_disconnected_non_master_inactive", () -> CalcinationKilnGameTests::disconnectedNonMasterGoesInactive);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_HEATER_REMOVED_INACTIVE =
            TEST_FUNCTIONS.register("calcination_kiln_non_master_heater_removed_inactive", () -> CalcinationKilnGameTests::nonMasterHeaterRemovedGoesInactive);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_COLD_HEATER_INACTIVE =
            TEST_FUNCTIONS.register("calcination_kiln_non_master_cold_heater_inactive", () -> CalcinationKilnGameTests::nonMasterColdHeaterGoesInactive);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_EIGHT_COOKIES =
            TEST_FUNCTIONS.register("calcination_kiln_eight_cookies_three_salt", () -> CalcinationKilnGameTests::eightCookiesEndToEndGivesThreeSalt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CK_INCOMPLETE_BATCH =
            TEST_FUNCTIONS.register("calcination_kiln_incomplete_batch_blocked_and_retrievable", () -> CalcinationKilnGameTests::incompleteBatchHandledAndRetrievable);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_PRODUCES_CRUDE_MERCURY =
            TEST_FUNCTIONS.register("distillation_apparatus_produces_crude_mercury", () -> DistillationApparatusGameTests::distillationProducesCrudeMercuryInCollector);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_END_TO_END_FLUX =
            TEST_FUNCTIONS.register("distillation_apparatus_to_flux", () -> DistillationApparatusGameTests::distillationOutputProducesFluxWithoutLegacyMercury);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_UNPOWERED_FIRST_CENTRIFUGE =
            TEST_FUNCTIONS.register("distillation_apparatus_unpowered_first_centrifuge_adds_no_speed", () -> DistillationApparatusGameTests::unpoweredFirstCentrifugeAddsNoSpeed);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_NON_MASTER_ACTIVE_STABLE =
            TEST_FUNCTIONS.register("distillation_apparatus_non_master_active_stable", () -> DistillationApparatusGameTests::nonMasterActiveStable);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_DISCONNECTED_INACTIVE =
            TEST_FUNCTIONS.register("distillation_apparatus_disconnected_non_master_inactive", () -> DistillationApparatusGameTests::disconnectedNonMasterGoesInactive);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_HEATER_REMOVED_INACTIVE =
            TEST_FUNCTIONS.register("distillation_apparatus_non_master_heater_removed_inactive", () -> DistillationApparatusGameTests::nonMasterHeaterRemovedGoesInactive);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DA_COLD_HEATER_INACTIVE =
            TEST_FUNCTIONS.register("distillation_apparatus_non_master_cold_heater_inactive", () -> DistillationApparatusGameTests::nonMasterColdHeaterGoesInactive);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_MULTI_OUTPUT_STALL =
            TEST_FUNCTIONS.register("liquefaction_apparatus_multi_output_stall", () -> LiquefactionApparatusGameTests::multiOutputPartialCollectorStallsAtomically);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_MULTI_OUTPUT_SAVE_LOAD =
            TEST_FUNCTIONS.register("liquefaction_apparatus_multi_output_save_load", () -> LiquefactionApparatusGameTests::multiOutputSaveLoadAndLegacyFormat);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_NON_MASTER_ACTIVE_STABLE =
            TEST_FUNCTIONS.register("liquefaction_apparatus_non_master_active_stable", () -> LiquefactionApparatusGameTests::nonMasterActiveStable);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_DISCONNECTED_INACTIVE =
            TEST_FUNCTIONS.register("liquefaction_apparatus_disconnected_non_master_inactive", () -> LiquefactionApparatusGameTests::disconnectedNonMasterGoesInactive);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_HEATER_REMOVED_INACTIVE =
            TEST_FUNCTIONS.register("liquefaction_apparatus_non_master_heater_removed_inactive", () -> LiquefactionApparatusGameTests::nonMasterHeaterRemovedGoesInactive);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_COLD_HEATER_INACTIVE =
            TEST_FUNCTIONS.register("liquefaction_apparatus_non_master_cold_heater_inactive", () -> LiquefactionApparatusGameTests::nonMasterColdHeaterGoesInactive);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_BATCHED_PLANKS =
            TEST_FUNCTIONS.register("liquefaction_apparatus_batched_planks", () -> LiquefactionApparatusGameTests::batchedPlanksEndToEnd);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_BATCHED_COOKIES =
            TEST_FUNCTIONS.register("liquefaction_apparatus_batched_cookies", () -> LiquefactionApparatusGameTests::batchedCookiesEndToEnd);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_PARTIAL_PLANKS =
            TEST_FUNCTIONS.register("liquefaction_apparatus_partial_planks_blocked", () -> LiquefactionApparatusGameTests::partialPlanksBlockedAndRetrievable);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LA_BATCHED_BREAK_HANDOVER =
            TEST_FUNCTIONS.register("liquefaction_apparatus_batched_break_handover", () -> LiquefactionApparatusGameTests::batchedBreakSaveLoadHandoverAndLegacyJson);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_CONDENSER_JOB_DURING_DRAIN =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_condenser_job_during_drain", () -> SalAmmoniacApparatusGameTests::condenserJobStartingDuringDrain);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_CONDENSER_ACCUMULATOR_REMOVED =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_condenser_accumulator_removed", () -> SalAmmoniacApparatusGameTests::condenserClearsWhenAccumulatorRemoved);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_CONDENSER_NETWORK_BROKEN =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_condenser_network_broken", () -> SalAmmoniacApparatusGameTests::condenserFreezesWhenNetworkBroken);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_CONDENSER_SAVE_LOAD =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_condenser_save_load", () -> SalAmmoniacApparatusGameTests::condenserSaveLoadMidJobAndLegacy);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_CONDENSER_FULL_TANK_POOL =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_condenser_full_tank_keeps_pool", () -> SalAmmoniacApparatusGameTests::fullAccumulatorKeepsCondenserPool);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_JOB_DURING_DRAIN =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_job_during_drain", () -> SalAmmoniacApparatusGameTests::pelicanJobStartingDuringDrain);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_CLEAR_LEAVES_DRAIN =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_clear_leaves_drain", () -> SalAmmoniacApparatusGameTests::pelicanClearCirculationLeavesDrain);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_NETWORK_BROKEN =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_network_broken", () -> SalAmmoniacApparatusGameTests::pelicanFreezesWhenNetworkBroken);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_SAVE_LOAD =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_save_load", () -> SalAmmoniacApparatusGameTests::pelicanSaveLoadMidJobAndDrain);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_VISUAL_SYNC =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_visual_sync", () -> SalAmmoniacApparatusGameTests::pelicanVisualSyncsFromMasterJob);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_DRAINS_AFTER_HANDOVER =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_drains_after_handover", () -> SalAmmoniacApparatusGameTests::pelicanDrainsAfterHandOver);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_FREEZE_STORES_PROGRESS =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_freeze_stores_progress", () -> SalAmmoniacApparatusGameTests::pelicanFreezeStoresCurrentJobProgress);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> SAA_PELICAN_RESUME_SYNC =
            TEST_FUNCTIONS.register("sal_ammoniac_apparatus_pelican_resume_sync", () -> SalAmmoniacApparatusGameTests::pelicanResumeSyncsAtOnceAfterFreeze);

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

    // --- Mercury Flux Transmitter ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_PLACEMENT =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_placement", () -> MercuryFluxTransmitterGameTests::placementWithFacing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_ENERGY =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_energy", () -> MercuryFluxTransmitterGameTests::hasEnergyStorage);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_LINKING =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_linking", () -> MercuryFluxTransmitterGameTests::linkTarget);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_FLUX_TRANSFER =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_flux_transfer", () -> MercuryFluxTransmitterGameTests::transferFluxFromCatalystToBattery);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_RATE_CONSERVATION =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_rate_conservation", () -> MercuryFluxTransmitterGameTests::rateAndConservation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_LINE_OF_SIGHT =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_line_of_sight", () -> MercuryFluxTransmitterGameTests::lineOfSightBlockedAndResumes);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_REDSTONE =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_redstone", () -> MercuryFluxTransmitterGameTests::redstoneDisablesAndResumes);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_RELAY =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_relay", () -> MercuryFluxTransmitterGameTests::relayThroughEmitters);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_LOOP_PREVENTION =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_loop_prevention", () -> MercuryFluxTransmitterGameTests::loopPrevention);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_WIRE_TO_BANK =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_wire_to_battery_bank", () -> MercuryFluxTransmitterGameTests::wireToEmitterToBatteryBank);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_COLOUR_SEPARATION =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_colour_separation", () -> MercuryFluxTransmitterGameTests::colourSeparation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_FE_CHANNEL =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_fe_channel", () -> MercuryFluxTransmitterGameTests::feChannelStillWorks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_SAVE_LOAD =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_save_load", () -> MercuryFluxTransmitterGameTests::saveLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_BEAM_GEOMETRY =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_beam_geometry", () -> MercuryFluxTransmitterGameTests::beamGeometry);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_INCLUSIVE_RANGE =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_inclusive_range", () -> MercuryFluxTransmitterGameTests::inclusiveRangeBoundary);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_AIMING =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_aiming", () -> MercuryFluxTransmitterGameTests::aimingMath);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_AIM_ANIMATION =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_aim_animation", () -> MercuryFluxTransmitterGameTests::aimingAnimation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFE_WAND_LINKING =
            TEST_FUNCTIONS.register("mercury_flux_transmitter_wand_linking", () -> MercuryFluxTransmitterGameTests::mercurialWandLinking);

    // --- Legacy Mercury Flux Emitter ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LMFE_PLACEMENT =
            TEST_FUNCTIONS.register("mercury_flux_emitter_placement", () -> MercuryFluxEmitterGameTests::placementWithFacing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LMFE_ENERGY =
            TEST_FUNCTIONS.register("mercury_flux_emitter_energy", () -> MercuryFluxEmitterGameTests::hasEnergyStorage);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LMFE_LINKING =
            TEST_FUNCTIONS.register("mercury_flux_emitter_linking", () -> MercuryFluxEmitterGameTests::linkTarget);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LMFE_FLUX_TRANSFER =
            TEST_FUNCTIONS.register("mercury_flux_emitter_flux_transfer", () -> MercuryFluxEmitterGameTests::transferFluxFromCatalystToCapacitor);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LMFE_DIRECT_TRANSFER =
            TEST_FUNCTIONS.register("mercury_flux_emitter_direct_transfer", () -> MercuryFluxEmitterGameTests::directFluxAndFeTransfer);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LMFE_REDSTONE =
            TEST_FUNCTIONS.register("mercury_flux_emitter_redstone", () -> MercuryFluxEmitterGameTests::redstoneDisabledState);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LMFE_SAVE_LOAD =
            TEST_FUNCTIONS.register("mercury_flux_emitter_save_load", () -> MercuryFluxEmitterGameTests::loadReleasedSavedData);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LMFE_NOT_BEAM_TARGET =
            TEST_FUNCTIONS.register("mercury_flux_emitter_not_beam_target", () -> MercuryFluxEmitterGameTests::notBeamTarget);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LMFE_DROPS =
            TEST_FUNCTIONS.register("mercury_flux_emitter_drops", () -> MercuryFluxEmitterGameTests::dropsWithComponents);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LMFE_NO_RECIPE =
            TEST_FUNCTIONS.register("mercury_flux_emitter_no_recipe", () -> MercuryFluxEmitterGameTests::noRecipe);

    // --- Mercury Flux Relay ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_PLACEMENT =
            TEST_FUNCTIONS.register("mercury_flux_relay_placement", () -> MercuryFluxRelayGameTests::placementWithFacing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_TRANSFER =
            TEST_FUNCTIONS.register("mercury_flux_relay_transfer", () -> MercuryFluxRelayGameTests::transferAndRate);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_CHAIN =
            TEST_FUNCTIONS.register("mercury_flux_relay_chain", () -> MercuryFluxRelayGameTests::emitterToRelayToRelayToBatteryBank);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_LOOPS =
            TEST_FUNCTIONS.register("mercury_flux_relay_loops", () -> MercuryFluxRelayGameTests::mixedLoopsRejected);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_RECEIVING =
            TEST_FUNCTIONS.register("mercury_flux_relay_receiving", () -> MercuryFluxRelayGameTests::receivingSourceChosenKeptSwitchedAndExpired);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_RECEIVING_EXPIRE =
            TEST_FUNCTIONS.register("mercury_flux_relay_receiving_expire", () -> MercuryFluxRelayGameTests::receivingSourceExpiresOnUnlinkRemovedAndUnload);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_REDSTONE =
            TEST_FUNCTIONS.register("mercury_flux_relay_redstone", () -> MercuryFluxRelayGameTests::redstoneDisablesAndResumes);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_WIRE_ENDPOINT =
            TEST_FUNCTIONS.register("mercury_flux_relay_rejects_wire_and_removes_legacy_wire",
                    () -> MercuryFluxRelayGameTests::wireCannotAttachAndLegacyWireRemoved);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_OLD_DATA =
            TEST_FUNCTIONS.register("mercury_flux_relay_old_data_beam",
                    () -> MercuryFluxRelayGameTests::oldRelayDataLoadsAndBeamStillWorks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_SAVE_LOAD =
            TEST_FUNCTIONS.register("mercury_flux_relay_save_load", () -> MercuryFluxRelayGameTests::saveLoadPreservesReceivingSender);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_AIMING =
            TEST_FUNCTIONS.register("mercury_flux_relay_aiming", () -> MercuryFluxRelayGameTests::aimingMath);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_AIM_ANIMATION =
            TEST_FUNCTIONS.register("mercury_flux_relay_aim_animation", () -> MercuryFluxRelayGameTests::aimingAnimation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_DROPS =
            TEST_FUNCTIONS.register("mercury_flux_relay_drops", () -> MercuryFluxRelayGameTests::dropsWithComponents);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFR_RECIPE =
            TEST_FUNCTIONS.register("mercury_flux_relay_recipe", () -> MercuryFluxRelayGameTests::recipeCraftable);

    // --- Mercury Flux Receiver ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_PLACEMENT =
            TEST_FUNCTIONS.register("mercury_flux_receiver_placement", () -> MercuryFluxReceiverGameTests::placementAndShape);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_LINK_RULES =
            TEST_FUNCTIONS.register("mercury_flux_receiver_link_rules", () -> MercuryFluxReceiverGameTests::linkRulesAndSelection);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_BEAM_TO_BATTERY =
            TEST_FUNCTIONS.register("mercury_flux_receiver_beam_to_battery", () -> MercuryFluxReceiverGameTests::transferFromBeamIntoBattery);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_MACHINES =
            TEST_FUNCTIONS.register("mercury_flux_receiver_machine_types", () -> MercuryFluxReceiverGameTests::transferIntoEachMachineType);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_BACK_PRESSURE =
            TEST_FUNCTIONS.register("mercury_flux_receiver_back_pressure", () -> MercuryFluxReceiverGameTests::fullMachineBackPressureAndConservation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_UNSUITABLE_SIDE =
            TEST_FUNCTIONS.register("mercury_flux_receiver_unsuitable_side", () -> MercuryFluxReceiverGameTests::unsuitableSide);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_NORMAL_HEATER_REJECTED =
            TEST_FUNCTIONS.register("mercury_flux_receiver_normal_heater_rejected", () -> MercuryFluxReceiverGameTests::normalHeaterRejectsReceiver);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_SIDE_MODES =
            TEST_FUNCTIONS.register("mercury_flux_receiver_side_modes", () -> MercuryFluxReceiverGameTests::sideModes);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_NO_BACKFLOW =
            TEST_FUNCTIONS.register("mercury_flux_receiver_no_backflow", () -> MercuryFluxReceiverGameTests::noBackflowFromBattery);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_REDSTONE =
            TEST_FUNCTIONS.register("mercury_flux_receiver_redstone", () -> MercuryFluxReceiverGameTests::redstoneDisablesAndResumes);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_ACTIVE_DECAY =
            TEST_FUNCTIONS.register("mercury_flux_receiver_active_decay", () -> MercuryFluxReceiverGameTests::activeStateDecays);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_FE_CHANNEL =
            TEST_FUNCTIONS.register("mercury_flux_receiver_fe_channel", () -> MercuryFluxReceiverGameTests::feChannel);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_SAVE_LOAD =
            TEST_FUNCTIONS.register("mercury_flux_receiver_save_load", () -> MercuryFluxReceiverGameTests::saveLoadAndComponents);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_OLD_LINK =
            TEST_FUNCTIONS.register("mercury_flux_receiver_old_link_inert", () -> MercuryFluxReceiverGameTests::oldSavedLinkToMachineIsInert);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_DROPS =
            TEST_FUNCTIONS.register("mercury_flux_receiver_drops", () -> MercuryFluxReceiverGameTests::dropsWithComponents);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_RECIPE =
            TEST_FUNCTIONS.register("mercury_flux_receiver_recipe", () -> MercuryFluxReceiverGameTests::recipeCraftableAndCheaper);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_BATTERY_PORT =
            TEST_FUNCTIONS.register("mercury_flux_receiver_battery_port", () -> MercuryFluxReceiverGameTests::batteryPortShown);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_PEDESTAL_CONNECTOR =
            TEST_FUNCTIONS.register("mercury_flux_receiver_pedestal_connector", () -> MercuryFluxReceiverGameTests::pedestalConnectorChoice);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFREC_AIMING =
            TEST_FUNCTIONS.register("mercury_flux_receiver_aiming", () -> MercuryFluxReceiverGameTests::aimingLensAndClamp);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_LIGHT_AND_ORB =
            TEST_FUNCTIONS.register("logistics_node_light_and_orb", () -> LogisticsGameTests::connectionNodeLightLevelAndOrbCenter);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_WIRE_CONNECT_DISCONNECT =
            TEST_FUNCTIONS.register("logistics_node_wire_connect_disconnect", () -> LogisticsGameTests::connectionNodeWireConnectAndDisconnect);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_BREAK_END_DARKENS_OTHER =
            TEST_FUNCTIONS.register("logistics_node_break_end_darkens_other", () -> LogisticsGameTests::connectionNodeBreakOneEndDarkensOther);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_TWO_WIRES_STAYS_LIT =
            TEST_FUNCTIONS.register("logistics_node_two_wires_stays_lit", () -> LogisticsGameTests::connectionNodeTwoWiresStaysLitWhenOneRemoved);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_NEXUS_ATTACH_AND_REMOVE =
            TEST_FUNCTIONS.register("logistics_node_nexus_attach_and_remove", () -> LogisticsGameTests::connectionNodeNexusAttachAndRemove);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_RECONCILE_STALE_STATES =
            TEST_FUNCTIONS.register("logistics_node_reconcile_stale_states", () -> LogisticsGameTests::connectionNodeReconcileUpdatesStaleStates);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_STATE_CHANGE_PRESERVES =
            TEST_FUNCTIONS.register("logistics_node_state_change_preserves", () -> LogisticsGameTests::connectionNodeStateChangePreservesWiresAndNetwork);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_HAS_BLOCK_ENTITY =
            TEST_FUNCTIONS.register("logistics_node_has_block_entity", () -> LogisticsGameTests::connectionNodeHasBlockEntityAfterPlacement);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_RECONCILE_CREATES_MISSING_BE =
            TEST_FUNCTIONS.register("logistics_node_reconcile_creates_missing_be", () -> LogisticsGameTests::connectionNodeReconcileCreatesMissingBlockEntity);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_ITEM_CONNECTOR_PLACEMENT =
            TEST_FUNCTIONS.register("logistics_item_connector_placement", () -> LogisticsGameTests::itemConnectorPlacement);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_ITEM_CONNECTOR_TAKES_OUT_PLACEMENT =
            TEST_FUNCTIONS.register("logistics_item_connector_takes_out_placement", () -> LogisticsGameTests::itemConnectorPlacementTakesOut);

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

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_ITEM_CONNECTOR_FLIPS_AND_MOVES =
            TEST_FUNCTIONS.register("logistics_item_connector_flips_and_moves_both_ways", () -> LogisticsGameTests::itemConnectorFlipsDirectionAndMovesItemsBothWays);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_FLUID_CONNECTOR_FLIPS_AND_MOVES =
            TEST_FUNCTIONS.register("logistics_fluid_connector_flips_and_moves_both_ways", () -> LogisticsGameTests::fluidConnectorFlipsDirectionAndMovesFluidsBothWays);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_CONNECTOR_FLIP_KEEPS_STATE =
            TEST_FUNCTIONS.register("logistics_connector_flip_keeps_filter_colour_targets_wires", () -> LogisticsGameTests::connectorFlipKeepsFilterColourTargetsAndWires);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_CONNECTOR_DYE_SET_RESET =
            TEST_FUNCTIONS.register("logistics_connector_dye_set_reset_not_consumed", () -> LogisticsGameTests::connectorDyeSetResetAndNotConsumed);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_ITEM_CONNECTOR_EMPTY_LIST_FILTER =
            TEST_FUNCTIONS.register("logistics_item_connector_empty_list_filter_attach_remove_drop_save",
                    () -> LogisticsGameTests::itemConnectorEmptyListFilterAttachRemoveDropAndSave);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_FLUID_CONNECTOR_EMPTY_LIST_FILTER =
            TEST_FUNCTIONS.register("logistics_fluid_connector_empty_list_filter_attach_remove_drop_save",
                    () -> LogisticsGameTests::fluidConnectorEmptyListFilterAttachRemoveDropAndSave);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_ITEM_CONNECTOR_COLOUR_SEPARATION =
            TEST_FUNCTIONS.register("logistics_item_connector_colour_separation", () -> LogisticsGameTests::itemConnectorColourSeparation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_FLUID_CONNECTOR_COLOUR_SEPARATION =
            TEST_FUNCTIONS.register("logistics_fluid_connector_colour_separation", () -> LogisticsGameTests::fluidConnectorColourSeparation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_ITEM_CONNECTOR_REDSTONE =
            TEST_FUNCTIONS.register("logistics_item_connector_redstone_off_both_directions", () -> LogisticsGameTests::itemConnectorRedstoneOffBothDirections);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_FLUID_CONNECTOR_REDSTONE =
            TEST_FUNCTIONS.register("logistics_fluid_connector_redstone_off_both_directions", () -> LogisticsGameTests::fluidConnectorRedstoneOffBothDirections);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_LEGACY_CONVERSION =
            TEST_FUNCTIONS.register("logistics_legacy_connectors_convert_on_load", () -> LogisticsGameTests::legacyConnectorsConvertOnLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_LEGACY_ITEMS_AND_WIRES =
            TEST_FUNCTIONS.register("logistics_legacy_items_and_wires_survive_conversion", () -> LogisticsGameTests::legacyItemsAndWiresSurviveConversion);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_LEGACY_ITEM_STACKS =
            TEST_FUNCTIONS.register("logistics_legacy_item_stacks_convert_on_load", () -> LogisticsGameTests::legacyItemStacksConvertOnLoadFromContainers);

    // --- Logistics Wand, Status, Wire Linking and Pulses ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_WAND_SIDES_DEFAULT =
            TEST_FUNCTIONS.register("logistics_wand_side_cycle_default_order", () -> LogisticsSimplifyGameTests::wandCyclesConnectorSidesOnlyValidDefaultFirst);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_WAND_SIDES_SINGLE =
            TEST_FUNCTIONS.register("logistics_wand_side_cycle_single_valid", () -> LogisticsSimplifyGameTests::wandCyclesOnlyValidFluxSidesAndReportsOneSide);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_WAND_CAPACITOR =
            TEST_FUNCTIONS.register("logistics_wand_capacitor_and_unrelated", () -> LogisticsSimplifyGameTests::wandCyclesCapacitorAndLeavesOtherBlocksAlone);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_WAND_LEGACY =
            TEST_FUNCTIONS.register("logistics_wand_legacy_stacks_load", () -> LogisticsSimplifyGameTests::oldWandStacksWithLegacyComponentsLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_STATUS_DISABLED =
            TEST_FUNCTIONS.register("logistics_connector_status_disabled_reasons", () -> LogisticsSimplifyGameTests::connectorStatusRedstoneAndLegacyDisabled);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_STATUS_NO_WIRE =
            TEST_FUNCTIONS.register("logistics_connector_status_no_wire_no_target_no_matching", () -> LogisticsSimplifyGameTests::connectorStatusNoWireNoTargetAndNoMatching);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_STATUS_MOVE =
            TEST_FUNCTIONS.register("logistics_connector_status_move_filter_full", () -> LogisticsSimplifyGameTests::connectorStatusNothingToMoveFilterBlockedAndFull);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_STATUS_FLUID =
            TEST_FUNCTIONS.register("logistics_connector_status_fluid_reasons", () -> LogisticsSimplifyGameTests::fluidConnectorStatusReasons);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_TARGET_POS_FALLBACK =
            TEST_FUNCTIONS.register("logistics_connector_target_pos_without_synced_targets",
                    () -> LogisticsSimplifyGameTests::connectorTargetPosFallsBackToFacingWithoutSyncedTargets);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_NODE_COUNTS =
            TEST_FUNCTIONS.register("logistics_node_counts_wires_and_connectors", () -> LogisticsSimplifyGameTests::connectionNodeCountsWiresAndConnectors);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_WIRE_LINK_BASIC =
            TEST_FUNCTIONS.register("logistics_wire_link_connect_remove_refund", () -> LogisticsSimplifyGameTests::wireLinkingConnectsRemovesAndRefunds);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_WIRE_LINK_INVALID =
            TEST_FUNCTIONS.register("logistics_wire_link_too_far_same_block_wrong_dimension_cancel", () -> LogisticsSimplifyGameTests::wireLinkingTooFarSameBlockWrongDimensionAndCancel);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_WIRE_CURVE =
            TEST_FUNCTIONS.register("logistics_wire_curve_matches_pulses_both_orders_and_vertical",
                    () -> LogisticsSimplifyGameTests::wireCurveSharedByWiresAndPulsesInBothDirections);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_WIRE_PULSE_ITEM =
            TEST_FUNCTIONS.register("logistics_wire_pulse_item_path_direction", () -> LogisticsSimplifyGameTests::itemTransferReportsPulsePathInDirection);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_WIRE_PULSE_FLUID =
            TEST_FUNCTIONS.register("logistics_wire_pulse_fluid_path_direction", () -> LogisticsSimplifyGameTests::fluidTransferReportsPulsePathInDirection);

    // --- Logistics Connector Visuals ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_VISUAL_ATTACHMENTS =
            TEST_FUNCTIONS.register("logistics_connector_visual_attachments", () -> LogisticsConnectorVisualGameTests::attachmentPointsPerFacingAndDirection);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_VISUAL_FLIP_WIRE =
            TEST_FUNCTIONS.register("logistics_connector_visual_flip_moves_wire", () -> LogisticsConnectorVisualGameTests::flipMovesWireAttachmentImmediately);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_VISUAL_EFFECT_GEOMETRY =
            TEST_FUNCTIONS.register("logistics_connector_visual_effect_geometry", () -> LogisticsConnectorVisualGameTests::effectGeometryFollowsSpec);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_VISUAL_TRANSFER_MANAGER =
            TEST_FUNCTIONS.register("logistics_connector_visual_transfer_manager", () -> LogisticsConnectorVisualGameTests::transferSignalClientManagerBothEnds);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_VISUAL_TRANSFER_SERVER =
            TEST_FUNCTIONS.register("logistics_connector_visual_transfer_server", () -> LogisticsConnectorVisualGameTests::transferSignalServerSetHeldExpiresBothEnds);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_VISUAL_TRANSFER_INTEGRATION =
            TEST_FUNCTIONS.register("logistics_connector_visual_transfer_integration", () -> LogisticsConnectorVisualGameTests::itemExtractorReportsTransferBothEnds);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> LOG_VISUAL_WIRE_INDEX =
            TEST_FUNCTIONS.register("logistics_connector_visual_wire_index", () -> LogisticsConnectorVisualGameTests::wireIndexAndState);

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
            TEST_FUNCTIONS.register("mercury_flux_connector_forwards_flux", () -> MercuryFluxConnectorGameTests::forwardsFluxFromCatalystToBattery);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_FORWARDS_TO_MULTIPLE =
            TEST_FUNCTIONS.register("mercury_flux_connector_forwards_to_multiple", () -> MercuryFluxConnectorGameTests::forwardsFluxToMultipleBatteries);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_RATE_FAIR_CONSERVATION =
            TEST_FUNCTIONS.register("mercury_flux_connector_rate_fair_conservation", () -> MercuryFluxConnectorGameTests::rateFairDistributionAndConservation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_NO_RETURN_TO_SOURCE =
            TEST_FUNCTIONS.register("mercury_flux_connector_no_return_to_source", () -> MercuryFluxConnectorGameTests::doesNotReturnFluxToSourceBlock);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_CACHED_TARGETS =
            TEST_FUNCTIONS.register("mercury_flux_connector_cached_targets", () -> MercuryFluxConnectorGameTests::cachedTargetsInvalidatedAfterWireRemovalAndBlockRemoval);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_FE_CHANNEL =
            TEST_FUNCTIONS.register("mercury_flux_connector_fe_channel", () -> MercuryFluxConnectorGameTests::feChannelStillWorks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_STATUS =
            TEST_FUNCTIONS.register("mercury_flux_connector_status_active_sinks", () -> MercuryFluxConnectorGameTests::statusCountsOnlyActiveSinksAndDistinguishesReasons);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_SAVE_LOAD =
            TEST_FUNCTIONS.register("mercury_flux_connector_save_load", () -> MercuryFluxConnectorGameTests::saveLoadAndOldData);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_REDSTONE =
            TEST_FUNCTIONS.register("mercury_flux_connector_redstone", () -> MercuryFluxConnectorGameTests::redstoneDisablesFlux);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_COLOUR_SEPARATION =
            TEST_FUNCTIONS.register("mercury_flux_connector_colour_separation", () -> MercuryFluxConnectorGameTests::colourSeparation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MFC_DYE =
            TEST_FUNCTIONS.register("mercury_flux_connector_dye_set_reset", () -> MercuryFluxConnectorGameTests::dyeSetsResetsColourAndEmitterWireColour);

    // --- Divination Rods ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DR_CRAFT_T1 =
            TEST_FUNCTIONS.register("divination_rod_craft_t1", () -> DivinationRodGameTests::craftNormalT1Rod);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DR_SULFUR_ATTUNED_RECIPES_REMOVED =
            TEST_FUNCTIONS.register("divination_rod_sulfur_attuned_recipes_removed", () -> DivinationRodGameTests::sulfurAttunedRodRecipesRemoved);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_ATTUNES_TAG =
            TEST_FUNCTIONS.register("divination_cradle_attunes_to_tag_target", () -> DivinationCradleGameTests::attunesToTagTarget);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_ATTUNES_BLOCK =
            TEST_FUNCTIONS.register("divination_cradle_attunes_to_block_target", () -> DivinationCradleGameTests::attunesToBlockTarget);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_CONSUMES_NOTHING =
            TEST_FUNCTIONS.register("divination_cradle_attunement_consumes_nothing", () -> DivinationCradleGameTests::attunementConsumesNothing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_MISSING_MATERIAL =
            TEST_FUNCTIONS.register("divination_cradle_empty_vessels", () -> DivinationCradleGameTests::missingMaterialBlocksAttunement);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_NOTHING_TO_FIND =
            TEST_FUNCTIONS.register("divination_cradle_nothing_to_find", () -> DivinationCradleGameTests::nothingToFindMessage);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_UNKNOWN_SIGNATURE =
            TEST_FUNCTIONS.register("divination_cradle_unknown_signature", () -> DivinationCradleGameTests::unknownSignatureMessage);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_TIER_GATE =
            TEST_FUNCTIONS.register("divination_cradle_tier_gate_per_rod", () -> DivinationCradleGameTests::tierGatePerRod);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_NON_ATTUNABLE_ROD =
            TEST_FUNCTIONS.register("divination_cradle_non_attunable_rod_rejected", () -> DivinationCradleGameTests::nonAttunableRodRejected);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_SIGNATURE_CHANGE =
            TEST_FUNCTIONS.register("divination_cradle_signature_change_reattunes", () -> DivinationCradleGameTests::signatureChangeReattunesAndDoesNotLoop);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_CANCEL_DURING_RESONANCE =
            TEST_FUNCTIONS.register("divination_cradle_cancel_during_resonance", () -> DivinationCradleGameTests::cancelDuringResonanceAndAutomationExtract);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_CANCEL_RESTARTS =
            TEST_FUNCTIONS.register("divination_cradle_cancel_restarts_progress", () -> DivinationCradleGameTests::cancelRestartsProgressOnSignatureChange);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_BREAK_DROPS_ROD =
            TEST_FUNCTIONS.register("divination_cradle_break_drops_rod", () -> DivinationCradleGameTests::breakDropsRod);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_SAVE_LOAD_RESONANCE =
            TEST_FUNCTIONS.register("divination_cradle_save_load_during_resonance", () -> DivinationCradleGameTests::saveLoadDuringResonance);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_LAMPS_AND_KNOBS =
            TEST_FUNCTIONS.register("divination_cradle_lamps_and_knobs", () -> DivinationCradleGameTests::lampsAndKnobsPerPrinciple);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_HAND_INSERT_EXTRACT =
            TEST_FUNCTIONS.register("divination_cradle_hand_insert_extract", () -> DivinationCradleGameTests::handInsertExtract);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_MIXED_MACHINES =
            TEST_FUNCTIONS.register("divination_cradle_mixed_machines_rejected", () -> DivinationCradleGameTests::mixedMachinesRejected);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_SHARED_PARTS_INCUBATOR =
            TEST_FUNCTIONS.register("divination_cradle_shared_parts_incubator", () -> DivinationCradleGameTests::vesselsAndRegulatorsWorkWithIncubator);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DC_ATTUNED_ROD_SCANS =
            TEST_FUNCTIONS.register("divination_cradle_attuned_rod_scans", () -> DivinationCradleGameTests::attunedRodScansForTarget);

    private static GameTestFilter gameTestFilter = GameTestFilter.inactive();

    public static void onRegisterGameTests(RegisterGameTestsEvent event) {
        gameTestFilter = GameTestFilter.fromSystemProperty();
        registerPrinciplesTests(event);
        registerIncubationApparatusTests(event);
        registerDigestionVesselTests(event);
        registerFermenterTests(event);
        registerExaltationTests(event);
        registerReformationStillTests(event);
        registerMercuryCatalystTests(event);
        registerMercuryCapacitorTests(event);
        registerMercuryFluxBatteryTests(event);
        registerMeshGeometryTests(event);
        registerExcitationCoilTests(event);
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
        registerMotionBeltTests(event);
        registerAxleTests(event);
        registerCaloricFluxEmitterTests(event);
        registerSulfuricFluxEmitterTests(event);
        registerMercuryFluxTransmitterTests(event);
        registerMercuryFluxEmitterTests(event);
        registerMercuryFluxRelayTests(event);
        registerMercuryFluxReceiverTests(event);
        registerReformationPedestalTests(event);
        registerLogisticsTests(event);
        registerMercuryFluxConnectorTests(event);
        registerDivinationRodTests(event);
        registerDivinationCradleTests(event);
        registerBlockBreakPropertiesTests(event);
        registerCrucibleTests(event);
        registerTankTests(event);
        gameTestFilter.finish();
    }

    private static void registerMercuryCatalystTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mercury_catalyst"));
        var structure = Theurgy.loc("mercury_catalyst_test");

        registerTest(event, PLACEMENT_AND_DEFAULT_STATE, environment, structure, 40, 0);
        registerTest(event, MERCURY_CRUDE_GENERATES_FLUX, environment, structure, 200, 0);
        registerTest(event, MERCURY_CRUDE_IS_CONSUMED, environment, structure, 200, 0);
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
    private static void registerMercuryFluxBatteryTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mercury_flux_battery"));
        var structure = Theurgy.loc("mercury_flux_battery_test");

        registerTest(event, BATTERY_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, BATTERY_CONNECTIONS, environment, structure, 80, 0);
        registerTest(event, BATTERY_MERGE, environment, structure, 80, 0);
        registerTest(event, BATTERY_NO_MERGE, environment, structure, 120, 0);
        registerTest(event, BATTERY_SIDE_MODES, environment, structure, 80, 0);
        registerTest(event, BATTERY_SAVE_LOAD, environment, structure, 60, 0);
        registerTest(event, BATTERY_COLUMN, environment, structure, 80, 0);
        registerTest(event, BATTERY_SYNC, environment, structure, 60, 0);
        registerTest(event, BATTERY_APPARATUS, environment, structure, 40, 0);
        registerTest(event, BATTERY_GENERATOR, environment, structure, 100, 0);
        registerTest(event, BATTERY_SIZE_LIMIT, environment, structure, 160, 0);
        registerTest(event, BATTERY_RECIPE, environment, structure, 40, 0);
        registerTest(event, BATTERY_TRANSACTIONS, environment, structure, 40, 0);
        registerTest(event, BATTERY_COMPONENTS, environment, structure, 40, 0);
        registerTest(event, BATTERY_POWERED_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, BATTERY_LIGHT_QUIET, environment, structure, 80, 0);
        registerTest(event, BATTERY_PISTON, environment, structure, 60, 0);
        registerTest(event, BATTERY_LEADER_HANDOFF, environment, structure, 80, 0);
        registerTest(event, BATTERY_INDIRECT_ROUTE, environment, structure, 120, 0);
        registerTest(event, BATTERY_LIGHT_SEAMS, environment, structure, 40, 0);
        registerTest(event, BATTERY_LIGHT_LINKS, environment, structure, 40, 0);
        registerTest(event, BATTERY_LIGHT_MOTION, environment, structure, 40, 0);
        registerTest(event, BATTERY_LIGHT_BOUNDS, environment, structure, 40, 0);
        registerTest(event, BATTERY_LIGHT_BUDGET, environment, structure, 40, 0);
        registerTest(event, BATTERY_MODEL_PARTS, environment, structure, 40, 0);
        registerTest(event, BATTERY_PIPE_FIT, environment, structure, 40, 0);
        registerTest(event, BATTERY_CONNECTION_TYPES, environment, structure, 40, 0);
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
        registerTest(event, DISTILLER_NO_RECIPES, environment, structure, 40, 0);
        registerTest(event, DISTILLER_EXTRACT_OUTPUT, environment, structure, 100, 0);
        registerTest(event, DISTILLER_DROPS_ITEMS_WHEN_BROKEN, environment, structure, 40, 0);
    }

    private static void registerIncubatorTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("incubator"));
        var structure = Theurgy.loc("incubator_test");

        registerTest(event, INCUBATOR_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_CONNECTION_STATES_DEFAULT_FALSE, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_BREAK_LOWER_DESTROYS_UPPER, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_BREAK_UPPER_DESTROYS_LOWER, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_MERCURY_VESSEL_CONNECTION, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_SALT_VESSEL_CONNECTION, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_SULFUR_VESSEL_CONNECTION, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_REMOVING_VESSEL_CONNECTION, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_VALID_MULTIBLOCK, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_INSERT_MERCURY, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_INSERT_SALT, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_INSERT_SULFUR, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_EXTRACT_ITEMS, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_PROCESSING_STARTS, environment, structure, 200, 0);
        registerTest(event, INCUBATOR_INPUTS_CONSUMED_OUTPUT_PRODUCED, environment, structure, 300, 0);
        registerTest(event, INCUBATOR_BLOCKED_OUTPUT_DOES_NOT_CONSUME_VESSEL_INPUTS, environment, structure, 100, 0);
        registerTest(event, INCUBATOR_EXTRACT_OUTPUT, environment, structure, 40, 0);
        registerTest(event, INCUBATOR_STOPS_WITHOUT_HEAT, environment, structure, 400, 0);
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
        var structure = MotionTestSupport.MOTION_STRUCTURE;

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
        registerTest(event, CK_NON_MASTER_ACTIVE_STABLE, environment, structure, 40, 0);
        registerTest(event, CK_DISCONNECTED_INACTIVE, environment, structure, 40, 0);
        registerTest(event, CK_HEATER_REMOVED_INACTIVE, environment, structure, 40, 0);
        registerTest(event, CK_COLD_HEATER_INACTIVE, environment, structure, 40, 0);
        registerTest(event, CK_EIGHT_COOKIES, environment, structure, 400, 0);
        registerTest(event, CK_INCOMPLETE_BATCH, environment, structure, 40, 0);
    }

    private static void registerDistillationApparatusTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("distillation_apparatus"));
        var structure = MotionTestSupport.MOTION_STRUCTURE;

        registerTest(event, DA_FULL_VALID, environment, structure, 40, 0);
        registerTest(event, DA_MISSING_GRINDER, environment, structure, 40, 0);
        registerTest(event, DA_MISSING_HEATER, environment, structure, 40, 0);
        registerTest(event, DA_INCOMPLETE_CENTRIFUGE, environment, structure, 40, 0);
        registerTest(event, DA_UNPIPED_MOTOR, environment, structure, 40, 0);
        registerTest(event, DA_PRODUCES_CRUDE_MERCURY, environment, structure, 500, 0);
        registerTest(event, DA_END_TO_END_FLUX, environment, structure, 700, 0);
        registerTest(event, DA_GRINDER_MERGES, environment, structure, 500, 0);
        registerTest(event, DA_DISTILLATION_ONLY, environment, structure, 500, 0);
        registerTest(event, DA_NO_MOTION, environment, structure, 100, 0);
        registerTest(event, DA_FULL_COLLECTOR, environment, structure, 300, 0);
        registerTest(event, DA_TWO_TOWERS, environment, structure, 500, 0);
        registerTest(event, DA_TWO_CENTRIFUGES, environment, structure, 500, 0);
        registerTest(event, DA_UNPOWERED_FIRST_CENTRIFUGE, environment, structure, 120, 0);
        registerTest(event, DA_BELLOWS, environment, structure, 500, 0);
        registerTest(event, DA_DROPS_ON_BREAK, environment, structure, 100, 0);
        registerTest(event, DA_GRINDER_BATCHING, environment, structure, 100, 0);
        registerTest(event, DA_GRINDER_EXTRACT, environment, structure, 40, 0);
        registerTest(event, DA_GRINDER_INCOMPATIBLE, environment, structure, 40, 0);
        registerTest(event, DA_NON_MASTER_ACTIVE_STABLE, environment, structure, 40, 0);
        registerTest(event, DA_DISCONNECTED_INACTIVE, environment, structure, 40, 0);
        registerTest(event, DA_HEATER_REMOVED_INACTIVE, environment, structure, 40, 0);
        registerTest(event, DA_COLD_HEATER_INACTIVE, environment, structure, 40, 0);
    }

    private static void registerLiquefactionApparatusTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("liquefaction_apparatus"));
        var structure = MotionTestSupport.MOTION_STRUCTURE;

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
        registerTest(event, LA_MULTI_OUTPUT_STALL, environment, structure, 500, 0);
        registerTest(event, LA_MULTI_OUTPUT_SAVE_LOAD, environment, structure, 40, 0);
        registerTest(event, LA_NON_MASTER_ACTIVE_STABLE, environment, structure, 40, 0);
        registerTest(event, LA_DISCONNECTED_INACTIVE, environment, structure, 40, 0);
        registerTest(event, LA_HEATER_REMOVED_INACTIVE, environment, structure, 40, 0);
        registerTest(event, LA_COLD_HEATER_INACTIVE, environment, structure, 40, 0);
        registerTest(event, LA_BATCHED_PLANKS, environment, structure, 300, 0);
        registerTest(event, LA_BATCHED_COOKIES, environment, structure, 300, 0);
        registerTest(event, LA_PARTIAL_PLANKS, environment, structure, 80, 0);
        registerTest(event, LA_BATCHED_BREAK_HANDOVER, environment, structure, 60, 0);
    }

    private static void registerSalAmmoniacApparatusTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("sal_ammoniac_apparatus"));
        var structure = MotionTestSupport.MOTION_STRUCTURE;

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
        registerTest(event, SAA_CONDENSER_JOB_DURING_DRAIN, environment, structure, 40, 0);
        registerTest(event, SAA_CONDENSER_ACCUMULATOR_REMOVED, environment, structure, 40, 0);
        registerTest(event, SAA_CONDENSER_NETWORK_BROKEN, environment, structure, 40, 0);
        registerTest(event, SAA_CONDENSER_SAVE_LOAD, environment, structure, 40, 0);
        registerTest(event, SAA_CONDENSER_FULL_TANK_POOL, environment, structure, 200, 0);
        registerTest(event, SAA_PELICAN_JOB_DURING_DRAIN, environment, structure, 40, 0);
        registerTest(event, SAA_PELICAN_CLEAR_LEAVES_DRAIN, environment, structure, 40, 0);
        registerTest(event, SAA_PELICAN_NETWORK_BROKEN, environment, structure, 40, 0);
        registerTest(event, SAA_PELICAN_SAVE_LOAD, environment, structure, 40, 0);
        registerTest(event, SAA_PELICAN_VISUAL_SYNC, environment, structure, 300, 0);
        registerTest(event, SAA_PELICAN_DRAINS_AFTER_HANDOVER, environment, structure, 300, 0);
        registerTest(event, SAA_PELICAN_FREEZE_STORES_PROGRESS, environment, structure, 40, 0);
        registerTest(event, SAA_PELICAN_RESUME_SYNC, environment, structure, 300, 0);
    }

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_ONE_PLANT_TWO_MACHINES =
            TEST_FUNCTIONS.register("motion_belt_one_plant_drives_two_machines", () -> MotionBeltGameTests::onePlantDrivesTwoMachines);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_NO_PASS_THROUGH =
            TEST_FUNCTIONS.register("motion_belt_no_pass_through_at_consumer", () -> MotionBeltGameTests::noPassThroughAtConsumer);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_ENGINE_PULLEY_FOUR =
            TEST_FUNCTIONS.register("motion_belt_engine_pulley_refuses_second_belt", () -> MotionBeltGameTests::enginePulleyRefusesSecondBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_CONSUMER_PULLEY_ONE =
            TEST_FUNCTIONS.register("motion_belt_consumer_pulley_refuses_second_belt", () -> MotionBeltGameTests::consumerPulleyRefusesSecondBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_POST_FOUR =
            TEST_FUNCTIONS.register("motion_belt_gearbox_pulley_refuses_second_belt", () -> MotionBeltGameTests::gearboxPulleyRefusesSecondBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_RANGE =
            TEST_FUNCTIONS.register("motion_belt_range_sixteen_ok_seventeen_rejected", () -> MotionBeltGameTests::rangeSixteenOkSeventeenRejected);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_BLOCKED_LINE_OF_SIGHT =
            TEST_FUNCTIONS.register("motion_belt_blocked_line_of_sight", () -> MotionBeltGameTests::blockedLineOfSightRejects);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PLACED_BLOCK_BREAKS =
            TEST_FUNCTIONS.register("motion_belt_placed_block_breaks_with_single_drop", () -> MotionBeltGameTests::placedBlockBreaksBeltWithSingleDrop);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_UNLOADED_NEVER_OBSTRUCT =
            TEST_FUNCTIONS.register("motion_belt_unloaded_cells_never_obstruct", () -> MotionBeltGameTests::unloadedCellsNeverObstruct);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_POST_CHAIN =
            TEST_FUNCTIONS.register("motion_belt_gearbox_chain_carries_motion", () -> MotionBeltGameTests::gearboxChainCarriesMotion);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_POST_BRANCH =
            TEST_FUNCTIONS.register("motion_belt_gearbox_branch_feeds_two_machines", () -> MotionBeltGameTests::gearboxBranchFeedsTwoMachines);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_TWO_PLANTS =
            TEST_FUNCTIONS.register("motion_belt_two_plants_one_group_own_fuel", () -> MotionBeltGameTests::twoPlantsOneGroupOwnFuel);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_STEAM_AND_MERCURIAL =
            TEST_FUNCTIONS.register("motion_belt_steam_and_mercurial_share_plant", () -> MotionBeltGameTests::steamAndMercurialShareOnePlant);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_CUT_RATIO_ZERO =
            TEST_FUNCTIONS.register("motion_belt_cut_belt_gives_ratio_zero", () -> MotionBeltGameTests::cutBeltGivesRatioZero);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_SAVE_LOAD =
            TEST_FUNCTIONS.register("motion_belt_survives_save_and_load", () -> MotionBeltGameTests::beltsSurviveSaveAndLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_WIRES_UNAFFECTED =
            TEST_FUNCTIONS.register("motion_belt_logistics_wires_unaffected", () -> MotionBeltGameTests::logisticsWiresUnaffected);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_BELLOWS_NO_PULLEY =
            TEST_FUNCTIONS.register("motion_belt_bellows_without_pulley", () -> MotionBeltGameTests::bellowsWithoutPulleyHasNoMotion);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PIPED_ENGINE_MIXED =
            TEST_FUNCTIONS.register("motion_belt_piped_engine_gives_mixed_message", () -> MotionBeltGameTests::pipedEngineGivesMixedMessage);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PLANT_MATE =
            TEST_FUNCTIONS.register("motion_belt_plant_mate_engine_supplies", () -> MotionBeltGameTests::plantMateEngineSupplies);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_STEAM_MERCURY_BOTH =
            TEST_FUNCTIONS.register("motion_belt_steam_and_mercurial_both_supply_one_grinder", () -> MotionBeltGameTests::steamAndMercurialBothSupplyOneGrinder);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_ONE_ENGINE_TWO_PULLEYS =
            TEST_FUNCTIONS.register("motion_belt_one_engine_two_pulleys_share_supply", () -> MotionBeltGameTests::oneEngineTwoPulleysShareSupply);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_NO_ENGINE_ZERO =
            TEST_FUNCTIONS.register("motion_belt_group_without_engine_has_ratio_zero", () -> MotionBeltGameTests::groupWithoutEngineHasRatioZero);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_FOUR_GRINDERS_HALF =
            TEST_FUNCTIONS.register("motion_belt_one_engine_two_pulleys_four_grinders_half_supply", () -> MotionBeltGameTests::oneEngineTwoPulleysFourGrindersHalfSupply);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_BOILER_CUT =
            TEST_FUNCTIONS.register("motion_belt_boiler_engine_cut_belt_resets", () -> MotionBeltGameTests::boilerEngineCutBeltResets);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_STEAM_CUT =
            TEST_FUNCTIONS.register("motion_belt_steam_engine_cut_belt_resets", () -> MotionBeltGameTests::steamEngineCutBeltResets);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_MERCURIAL_CUT =
            TEST_FUNCTIONS.register("motion_belt_mercurial_engine_cut_belt_resets", () -> MotionBeltGameTests::mercurialEngineCutBeltResets);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_MIXED_RESET =
            TEST_FUNCTIONS.register("motion_belt_mixed_plant_resets_running_engine", () -> MotionBeltGameTests::mixedPlantResetsRunningEngine);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_CLIENT_CACHE_INDEX =
            TEST_FUNCTIONS.register("motion_belt_client_cache_index_follows_updates", () -> MotionBeltGameTests::beltClientCacheIndexFollowsUpdates);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_SAVED_LOAD =
            TEST_FUNCTIONS.register("motion_belt_saved_load_without_belt_returns_to_zero", () -> MotionBeltGameTests::savedLoadWithoutBeltReturnsToZero);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_TANK_ONLY =
            TEST_FUNCTIONS.register("motion_belt_steam_engine_with_tank_only_is_valid", () -> MotionBeltGameTests::steamEngineWithTankOnlyIsValid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HUD_POWERED =
            TEST_FUNCTIONS.register("motion_hud_powered_grinder_shows_no_error", () -> MotionBeltGameTests::poweredGrinderShowsNoError);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HUD_CAUSES =
            TEST_FUNCTIONS.register("motion_hud_names_the_motion_cause", () -> MotionBeltGameTests::hudNamesTheMotionCause);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HUD_PULLEY =
            TEST_FUNCTIONS.register("motion_hud_pulley_names_missing_belt", () -> MotionBeltGameTests::hudOfPulleyNamesMissingBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_DESCRIBES =
            TEST_FUNCTIONS.register("motion_diagnostics_pulley_describes_its_group", () -> MotionBeltGameTests::pulleyDescribesItsGroup);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_BELT_GIVE_BACK =
            TEST_FUNCTIONS.register("motion_belt_give_back_without_overflow", () -> MotionBeltGameTests::driveBeltGivesBackWithoutOverflow);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_SHAPE =
            TEST_FUNCTIONS.register("motion_pulley_shape_is_not_a_full_cube", () -> MotionBeltGameTests::pulleyShapeIsNotAFullCube);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HOST_BROKEN =
            TEST_FUNCTIONS.register("motion_belt_host_broken_drops_pulley_and_belt_once", () -> MotionBeltGameTests::hostBrokenDropsPulleyAndBeltOnce);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_BOTH_ENDS_SAME_TICK =
            TEST_FUNCTIONS.register("motion_belt_both_ends_broken_same_tick", () -> MotionBeltGameTests::bothEndsBrokenSameTickDropOneBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_FALLING_BLOCK =
            TEST_FUNCTIONS.register("motion_belt_falling_block_breaks_belt", () -> MotionBeltGameTests::fallingBlockBreaksBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PISTON_HEAD =
            TEST_FUNCTIONS.register("motion_belt_piston_head_breaks_belt", () -> MotionBeltGameTests::pistonHeadBreaksBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_WIDTH_FOLLOWS_AXIS =
            TEST_FUNCTIONS.register("belt_geometry_width_follows_axis", () -> BeltGeometryGameTests::widthFollowsAxis);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_COMMON_AXIS_FINITE =
            TEST_FUNCTIONS.register("belt_geometry_common_axis_perpendicular_and_finite", () -> BeltGeometryGameTests::commonAxisPerpendicularAndFinite);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_COMMON_AXIS_ORDER =
            TEST_FUNCTIONS.register("belt_geometry_common_axis_independent_of_end_order", () -> BeltGeometryGameTests::commonAxisIndependentOfEndOrder);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_COMMON_AXIS_VERTICAL =
            TEST_FUNCTIONS.register("belt_geometry_common_axis_vertical_and_degenerate", () -> BeltGeometryGameTests::commonAxisForVerticalAndDegenerateBelts);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_POSE_AXIS =
            TEST_FUNCTIONS.register("belt_geometry_pose_matches_shared_axis_all_facings", () -> BeltGeometryGameTests::poseMatchesSharedAxisForAllFacings);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_RIM_SPEED =
            TEST_FUNCTIONS.register("belt_geometry_rim_speed_equals_belt_speed_both_ends", () -> BeltGeometryGameTests::rimSpeedEqualsBeltSpeedBothEndsTurnSameWay);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_STRANDS =
            TEST_FUNCTIONS.register("belt_geometry_strands_sit_four_pixels", () -> BeltGeometryGameTests::strandsSitFourPixelsFromCentres);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_OPPOSITE_WAYS =
            TEST_FUNCTIONS.register("belt_geometry_strands_move_opposite_ways", () -> BeltGeometryGameTests::strandsMoveOppositeWays);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_PHASE =
            TEST_FUNCTIONS.register("belt_geometry_phase_accumulates_partial_ticks", () -> BeltGeometryGameTests::phaseAccumulatesPartialTicks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_PULLEY_TURN =
            TEST_FUNCTIONS.register("belt_geometry_pulley_turns_about_block_centre", () -> BeltGeometryGameTests::pulleyTurnsAboutBlockCentre);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_BOUNDS =
            TEST_FUNCTIONS.register("belt_geometry_bounds_contain_every_loop_sample", () -> BeltGeometryGameTests::boundsContainEveryLoopSample);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_RENDER_BOUNDS =
            TEST_FUNCTIONS.register("belt_geometry_render_bounds_far_from_origin", () -> BeltGeometryGameTests::renderBoundsFarFromOriginContainEverySample);

    // --- Condensation Visual ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CV_CYCLE_COUNT =
            TEST_FUNCTIONS.register("condensation_cycle_count", () -> CondensationVisualGameTests::cycleCountIsWholeAndAtLeastOne);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CV_LAST_CYCLE =
            TEST_FUNCTIONS.register("condensation_last_cycle_ends_with_job", () -> CondensationVisualGameTests::lastCycleEndsWithJob);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CV_BOUNDARIES =
            TEST_FUNCTIONS.register("condensation_cycle_boundaries_continuous", () -> CondensationVisualGameTests::cycleBoundariesAreContinuous);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CV_GAS_PHASES =
            TEST_FUNCTIONS.register("condensation_gas_fills_shifts_and_thins", () -> CondensationVisualGameTests::gasFillsShiftsAndThins);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CV_GAS_COLOUR =
            TEST_FUNCTIONS.register("condensation_gas_colour_interpolates", () -> CondensationVisualGameTests::gasColourInterpolatesSourceToResult);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CV_POOL_MONOTONIC =
            TEST_FUNCTIONS.register("condensation_pool_rises_monotonically", () -> CondensationVisualGameTests::poolRisesMonotonicallyAndEndsFull);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CV_PAUSED =
            TEST_FUNCTIONS.register("condensation_paused_and_interpolated_freeze", () -> CondensationVisualGameTests::pausedAndInterpolatedProgressFreeze);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CV_CORE_LIFT =
            TEST_FUNCTIONS.register("condensation_core_lift_range_and_continuity", () -> CondensationVisualGameTests::coreLiftRangeShapeAndContinuity);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CV_FROST =
            TEST_FUNCTIONS.register("condensation_frost_range_peak_and_continuity", () -> CondensationVisualGameTests::frostRangePeakAndContinuity);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CV_CORE_PAUSE_AND_EASE =
            TEST_FUNCTIONS.register("condensation_core_pause_and_ease_at_end", () -> CondensationVisualGameTests::coreLiftAndFrostFreezeWhenPausedAndEaseAtEnd);

    // --- Pelican Visual ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PV_LEVEL_EVAPORANT =
            TEST_FUNCTIONS.register("pelican_visual_level_with_evaporant", () -> PelicanVisualGameTests::vesselLevelWithEvaporantSinksWithinVisibleRange);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PV_LEVEL_NO_EVAPORANT =
            TEST_FUNCTIONS.register("pelican_visual_level_without_evaporant", () -> PelicanVisualGameTests::vesselLevelWithoutEvaporantFillsUp);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PV_LEVEL_SHORT_JOB =
            TEST_FUNCTIONS.register("pelican_visual_level_short_job", () -> PelicanVisualGameTests::vesselLevelForShortJobsFlowsInAndEndsAtSteadyLevel);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PV_COLOUR_SHIFT =
            TEST_FUNCTIONS.register("pelican_visual_colour_shift", () -> PelicanVisualGameTests::colourShiftRunsEvaporantToResult);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PV_CROSSFADE =
            TEST_FUNCTIONS.register("pelican_visual_crossfade", () -> PelicanVisualGameTests::crossfadeFadesEvaporantOverOpaqueResult);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PV_GAS_DENSITY =
            TEST_FUNCTIONS.register("pelican_visual_gas_density", () -> PelicanVisualGameTests::gasDensityBuildsStaysAndHoldsWhenCirculated);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PV_GAS_COLOUR =
            TEST_FUNCTIONS.register("pelican_visual_gas_colour", () -> PelicanVisualGameTests::gasColourFollowsVesselAndNoEvaporantUsesResult);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PV_GAS_COMBINED =
            TEST_FUNCTIONS.register("pelican_visual_gas_combined", () -> PelicanVisualGameTests::combinedGasKeepsHigherDensityWithItsColour);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PV_PAUSED =
            TEST_FUNCTIONS.register("pelican_visual_paused_freeze", () -> PelicanVisualGameTests::pausedProgressFreezesLevelAndGas);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PV_DRAIN =
            TEST_FUNCTIONS.register("pelican_visual_drain_fade", () -> PelicanVisualGameTests::drainFadesFromEndLevelToFloor);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HUD_CENTRIFUGE =
            TEST_FUNCTIONS.register("motion_hud_powered_centrifuge_shows_no_error", () -> MotionBeltGameTests::poweredCentrifugeShowsNoError);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HUD_BELLOWS =
            TEST_FUNCTIONS.register("motion_hud_powered_bellows_shows_no_error", () -> MotionBeltGameTests::poweredBellowsShowsNoError);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HUD_PUMP =
            TEST_FUNCTIONS.register("motion_hud_powered_pump_shows_no_error", () -> MotionBeltGameTests::poweredPumpShowsNoError);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PLAYER_PLACE =
            TEST_FUNCTIONS.register("motion_belt_player_placement_breaks", () -> MotionBeltGameTests::playerPlacementBreaksBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_DOOR_UPPER =
            TEST_FUNCTIONS.register("motion_belt_door_upper_half_breaks", () -> MotionBeltGameTests::doorUpperHalfBreaksBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_SETBLOCK =
            TEST_FUNCTIONS.register("motion_belt_setblock_breaks", () -> MotionBeltGameTests::setblockCommandBreaksBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_FLAG_TWO_SWEEP =
            TEST_FUNCTIONS.register("motion_belt_flag_two_write_caught_by_sweep", () -> MotionBeltGameTests::flagTwoWriteCaughtBySweep);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_NON_OBSTRUCTING =
            TEST_FUNCTIONS.register("motion_belt_non_obstructing_leaves_belt", () -> MotionBeltGameTests::nonObstructingBlocksLeaveBeltAlone);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_CANCELLED =
            TEST_FUNCTIONS.register("motion_belt_cancelled_notification_breaks", () -> MotionBeltGameTests::cancelledNotificationStillBreaksBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_INDEX_ADD_REMOVE =
            TEST_FUNCTIONS.register("motion_belt_cell_index_follows_add_remove", () -> MotionBeltGameTests::cellIndexFollowsAddAndRemove);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_INDEX_LOAD =
            TEST_FUNCTIONS.register("motion_belt_cell_index_rebuilt_after_load", () -> MotionBeltGameTests::cellIndexRebuiltAfterLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_VERTICAL_LINKS =
            TEST_FUNCTIONS.register("motion_belt_vertical_links", () -> MotionBeltGameTests::verticalBeltLinks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_STEEP_LINKS =
            TEST_FUNCTIONS.register("motion_belt_steep_links", () -> MotionBeltGameTests::steepBeltLinks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_THREE_AXIS_DIAGONAL_LINKS =
            TEST_FUNCTIONS.register("motion_belt_three_axis_diagonal_links", () -> MotionBeltGameTests::threeAxisDiagonalBeltLinks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_LOAD_WITHOUT_HOST =
            TEST_FUNCTIONS.register("motion_belt_load_without_saved_host_is_skipped", () -> MotionBeltGameTests::beltWithoutSavedHostIsSkippedOnLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_INDEX_AXIS =
            TEST_FUNCTIONS.register("motion_belt_cell_index_follows_axis_of_relinked_belt", () -> MotionBeltGameTests::cellIndexFollowsAxisOfRelinkedBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_SWEEP =
            TEST_FUNCTIONS.register("motion_belt_gearboxes_learned_and_forgotten_by_sweep", () -> MotionBeltGameTests::gearboxesLearnedAndForgottenBySweep);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_TEXTURE_RIM =
            TEST_FUNCTIONS.register("belt_geometry_texture_and_rim_move_together", () -> MotionBeltGameTests::textureAndRimMoveTogetherAtBothContacts);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_TEXTURE_SEAM =
            TEST_FUNCTIONS.register("belt_geometry_texture_has_no_seam", () -> MotionBeltGameTests::textureHasNoSeamAtLoopClose);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BG_TEXTURE_WRAP =
            TEST_FUNCTIONS.register("belt_geometry_texture_phase_wrap_whole_repeat", () -> MotionBeltGameTests::texturePhaseWrapIsWholeRepeat);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_COMPACT =
            TEST_FUNCTIONS.register("motion_pulley_shape_is_compact", () -> MotionBeltGameTests::pulleyShapeIsCompactAroundWheel);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_FULL =
            TEST_FUNCTIONS.register("motion_gearbox_is_full_block_immovable", () -> MotionBeltGameTests::gearboxIsFullBlockAndImmovable);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_UNLOADED_LOOKUP =
            TEST_FUNCTIONS.register("motion_unloaded_lookups_load_nothing", () -> MotionBeltGameTests::unloadedLookupsFindNothingAndLoadNothing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_RELAY_SAVED =
            TEST_FUNCTIONS.register("motion_belt_relay_from_saved_topology", () -> MotionBeltGameTests::relayFromSavedTopologyWithoutLoadedBlocks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_GAP =
            TEST_FUNCTIONS.register("motion_belt_gearboxes_with_gap_do_not_connect", () -> MotionBeltGameTests::gearboxesWithGapDoNotConnect);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_SPLIT =
            TEST_FUNCTIONS.register("motion_belt_removing_middle_gearbox_splits_relay", () -> MotionBeltGameTests::removingMiddleGearboxSplitsRelay);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_BESIDE_ENGINE =
            TEST_FUNCTIONS.register("motion_belt_gearbox_beside_engine_transfers_nothing", () -> MotionBeltGameTests::gearboxBesideEngineWithoutPulleyTransfersNothing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_PIPES =
            TEST_FUNCTIONS.register("motion_belt_gearbox_between_pipes_does_not_merge", () -> MotionBeltGameTests::gearboxBetweenPipeNetworksDoesNotMerge);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_STRAND_ONLY_OBSTRUCTS =
            TEST_FUNCTIONS.register("motion_belt_block_in_strand_only_cell_obstructs", () -> MotionBeltGameTests::blockInStrandOnlyCellObstructsBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_STRAND_MISSES =
            TEST_FUNCTIONS.register("motion_belt_block_in_cell_strand_does_not_touch_leaves_belt", () -> MotionBeltGameTests::blockInCellStrandDoesNotTouchLeavesBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_BREAK_DROPS =
            TEST_FUNCTIONS.register("motion_belt_breaking_gearbox_drops_each_once", () -> MotionBeltGameTests::breakingGearboxDropsEachPulleyAndBeltOnce);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_CLICK =
            TEST_FUNCTIONS.register("motion_belt_clicking_gearbox_with_belt_uses_nothing", () -> MotionBeltGameTests::clickingGearboxWithDriveBeltUsesNothing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_HUD =
            TEST_FUNCTIONS.register("motion_belt_gearbox_hud_names_no_engine", () -> MotionBeltGameTests::gearboxHudNamesNoEngineOfItsRelay);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_DESCRIBE =
            TEST_FUNCTIONS.register("motion_belt_gearbox_describes_group", () -> MotionBeltGameTests::gearboxDescribesGroupOfItsEngine);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_LEAN_BACK =
            TEST_FUNCTIONS.register("motion_belt_lean_back_refused_at_either_end", () -> MotionBeltGameTests::leanBackRefusedAtEitherEnd);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_SIDEWAYS_AXLE =
            TEST_FUNCTIONS.register("motion_belt_sideways_pulley_toward_post_links", () -> MotionBeltGameTests::sidewaysPulleyTowardPostLinks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_STACKED_SIDEWAYS =
            TEST_FUNCTIONS.register("motion_belt_stacked_sideways_pulleys_link", () -> MotionBeltGameTests::stackedSidewaysPulleysLink);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_DIAGONAL_POSTS =
            TEST_FUNCTIONS.register("motion_belt_diagonal_links", () -> MotionBeltGameTests::diagonalBeltLinks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_ENGINE_DESCRIBES =
            TEST_FUNCTIONS.register("motion_diagnostics_engine_describes_its_group", () -> MotionBeltGameTests::engineDescribesItsGroup);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_FACINGS =
            TEST_FUNCTIONS.register("motion_pulley_shape_touches_host_on_every_facing", () -> MotionBeltGameTests::pulleyShapeTouchesHostOnEveryFacing);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_TWO_ENGINES_ONE_PULLEY =
            TEST_FUNCTIONS.register("motion_belt_two_engines_one_pulley_supply_capacity", () -> MotionBeltGameTests::twoEnginesOnePulleySupplyCapacity);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_FUEL_MATH =
            TEST_FUNCTIONS.register("motion_fuel_math", () -> MotionBeltGameTests::motionFuelMath);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_FLOW =
            TEST_FUNCTIONS.register("motion_gearbox_flow_follows_group", () -> MotionBeltGameTests::gearboxFlowFollowsGroup);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_LOOSE_GRINDER =
            TEST_FUNCTIONS.register("motion_loose_grinder_does_not_work", () -> MotionBeltGameTests::looseGrinderDoesNotWork);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_BOILER_NO_HEAT =
            TEST_FUNCTIONS.register("motion_boiler_no_heat_status", () -> MotionBeltGameTests::boilerNoHeatStatus);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_STEAM_REDSTONE =
            TEST_FUNCTIONS.register("motion_steam_engine_redstone_switches_off", () -> MotionBeltGameTests::steamEngineRedstoneSwitchesOff);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_MERCURIAL_REDSTONE =
            TEST_FUNCTIONS.register("motion_mercurial_engine_redstone_switches_off", () -> MotionBeltGameTests::mercurialEngineRedstoneSwitchesOff);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_SHARED_LOW_STEAM =
            TEST_FUNCTIONS.register("motion_shared_low_steam_pool_runs_both_engines", () -> MotionBeltGameTests::sharedLowSteamPoolRunsBothEngines);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_STANDALONE_HUD =
            TEST_FUNCTIONS.register("motion_standalone_hud_flags", () -> MotionBeltGameTests::standaloneHudFlags);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_IDLE_SPEED_FULL =
            TEST_FUNCTIONS.register("motion_idle_speed_is_full", () -> MotionBeltGameTests::idleSpeedIsFull);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_BOILER_PARTIAL_FUEL =
            TEST_FUNCTIONS.register("motion_boiler_partial_buffer_scales_fuel_and_water", () -> MotionBeltGameTests::boilerPartialBufferScalesFuelAndWater);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_IDLE_STARVED_CAUSE =
            TEST_FUNCTIONS.register("motion_idle_starved_pulley_and_consumer_not_powered", () -> MotionBeltGameTests::idleStarvedPulleyAndConsumerNotPowered);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_STEAM_BY_LOAD =
            TEST_FUNCTIONS.register("motion_steam_drawn_by_load", () -> MotionBeltGameTests::steamDrawnByLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_FLUX_BY_LOAD =
            TEST_FUNCTIONS.register("motion_flux_drawn_by_load_and_scarce_flux", () -> MotionBeltGameTests::fluxDrawnByLoadAndScarceFlux);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_MIXED_TAKEOVER =
            TEST_FUNCTIONS.register("motion_mixed_engines_spread_and_takeover", () -> MotionBeltGameTests::mixedEnginesSpreadAndTakeover);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_SWITCHED_OFF_NBT =
            TEST_FUNCTIONS.register("motion_switched_off_survives_save_load", () -> MotionBeltGameTests::switchedOffSurvivesSaveLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_BOILER_NO_ENGINE_FULL =
            TEST_FUNCTIONS.register("motion_boiler_no_engine_and_full_burns_no_fuel", () -> MotionBeltGameTests::boilerNoEngineAndFullBurnsNoFuel);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GRINDER_KILN_DEMAND =
            TEST_FUNCTIONS.register("motion_grinder_in_complete_kiln_demands_motion", () -> MotionBeltGameTests::grinderInCompleteKilnDemandsMotion);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_GEARBOX_RELAY_THREE =
            TEST_FUNCTIONS.register("motion_gearbox_relay_of_three_flow", () -> MotionBeltGameTests::gearboxRelayOfThreeFlow);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HUD_BUILD_ROWS =
            TEST_FUNCTIONS.register("motion_hud_build_rows_exact_keys", () -> MotionBeltGameTests::hudBuildRowsExactKeys);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_SOCKETS =
            TEST_FUNCTIONS.register("motion_pulley_sockets_all_facings", () -> MotionBeltGameTests::pulleySocketsAllFacings);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HAND_CRANK_PLACEMENT_HOSTS =
            TEST_FUNCTIONS.register("motion_hand_crank_placement_survives_on_hosts", () -> MotionBeltGameTests::handCrankPlacementSurvivesOnEveryHost);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HAND_CRANK_GRINDER_BACK_PULLEY =
            TEST_FUNCTIONS.register("motion_hand_crank_on_grinder_with_back_pulley_drives_consumer", () -> MotionBeltGameTests::handCrankOnGrinderWithBackPulleyDrivesSecondConsumer);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_REAL_PLACEMENT_HOSTS =
            TEST_FUNCTIONS.register("motion_pulley_real_placement_works_on_hosts", () -> MotionBeltGameTests::pulleyRealPlacementWorksOnEveryHost);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_CRANK_SOCKET_EXCLUSIVE =
            TEST_FUNCTIONS.register("motion_pulley_and_hand_crank_cannot_share_socket", () -> MotionBeltGameTests::pulleyAndHandCrankCannotShareSocket);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_STACK_MOTION =
            TEST_FUNCTIONS.register("motion_pulley_stack_transfers_motion_on_both_belts", () -> MotionBeltGameTests::pulleyStackTransfersMotionOnBothBelts);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_STACK_LIMIT =
            TEST_FUNCTIONS.register("motion_pulley_stack_placement_limit", () -> MotionBeltGameTests::pulleyStackPlacementLimit);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_STACK_BREAK_FRONT =
            TEST_FUNCTIONS.register("motion_pulley_stack_breaking_front_drops_rear_and_belts", () -> MotionBeltGameTests::pulleyStackBreakingFrontDropsRearAndBelts);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_STACK_BREAK_REAR =
            TEST_FUNCTIONS.register("motion_pulley_stack_breaking_rear_keeps_front_and_front_belt", () -> MotionBeltGameTests::pulleyStackBreakingRearKeepsFrontAndFrontBelt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_STACK_SAVE_LOAD =
            TEST_FUNCTIONS.register("motion_pulley_stack_survives_save_and_load", () -> MotionBeltGameTests::pulleyStackSurvivesSaveAndLoad);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_STACK_RULES =
            TEST_FUNCTIONS.register("motion_pulley_stack_rules_not_bypassed", () -> MotionBeltGameTests::pulleyStackRulesNotBypassed);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HAND_CRANK_BACK_STACK =
            TEST_FUNCTIONS.register("motion_hand_crank_back_pulley_stack_drives_consumer", () -> MotionBeltGameTests::handCrankBackPulleyStackDrivesConsumer);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_HAND_CRANK_NO_CONSUMER =
            TEST_FUNCTIONS.register("motion_hand_crank_pulley_without_consumer", () -> MotionBeltGameTests::handCrankPulleyStaysStillWithoutConsumer);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_BOUNDS_HOST_EXTENSION =
            TEST_FUNCTIONS.register("motion_pulley_render_bounds_extend_towards_axle_host", () -> MotionBeltGameTests::pulleyRenderBoundsExtendTowardsAxleHost);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_PULLEY_REFUSAL =
            TEST_FUNCTIONS.register("motion_pulley_refusal_message", () -> MotionBeltGameTests::pulleyRefusalMessage);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_OLD_PULLEY_DROP =
            TEST_FUNCTIONS.register("motion_old_pulley_on_disallowed_side_drops_once", () -> MotionBeltGameTests::oldPulleyOnDisallowedSideDropsOnce);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_OLD_BELT_BOTH_INVALID =
            TEST_FUNCTIONS.register("motion_old_belt_both_ends_invalid_drops_once", () -> MotionBeltGameTests::oldBeltBothEndsInvalidDropsOnce);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_IDLE_PULLEY_GEARBOX_ROWS =
            TEST_FUNCTIONS.register("motion_idle_pulley_and_gearbox_rows", () -> MotionBeltGameTests::idlePulleyAndGearboxRows);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_IDLE_ENGINE_ROWS =
            TEST_FUNCTIONS.register("motion_idle_engine_rows", () -> MotionBeltGameTests::idleEngineRows);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_FLOW_GRAPH_CASES =
            TEST_FUNCTIONS.register("motion_flow_graph_cases", () -> MotionBeltGameTests::motionFlowGraphCases);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_BRANCH_FLOW_ACTIVE_IDLE =
            TEST_FUNCTIONS.register("motion_pulley_branch_flow_active_vs_idle", () -> MotionBeltGameTests::pulleyBranchFlowActiveVsIdle);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_SHARED_PLANT_BRANCHES =
            TEST_FUNCTIONS.register("motion_pulley_shared_plant_consumers_branch_independently", () -> MotionBeltGameTests::sharedPlantConsumersBranchIndependently);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_STARVED_ENGINE_BRANCH =
            TEST_FUNCTIONS.register("motion_pulley_starved_second_engine_branch_stops", () -> MotionBeltGameTests::starvedSecondEngineBranchStops);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MB_NON_MOTION_STAGE_BRANCH =
            TEST_FUNCTIONS.register("motion_pulley_stays_running_during_non_motion_stage", () -> MotionBeltGameTests::pulleyStaysRunningDuringNonMotionStage);

    private static void registerMotionBeltTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("motion_belt"));
        var structure = MotionTestSupport.MOTION_STRUCTURE;

        registerTest(event, MB_ONE_PLANT_TWO_MACHINES, environment, structure, 120, 0);
        registerTest(event, MB_NO_PASS_THROUGH, environment, structure, 120, 0);
        registerTest(event, MB_ENGINE_PULLEY_FOUR, environment, structure, 40, 0);
        registerTest(event, MB_CONSUMER_PULLEY_ONE, environment, structure, 40, 0);
        registerTest(event, MB_POST_FOUR, environment, structure, 40, 0);
        registerTest(event, MB_RANGE, environment, structure, 40, 0);
        registerTest(event, MB_BLOCKED_LINE_OF_SIGHT, environment, structure, 40, 0);
        registerTest(event, MB_PLACED_BLOCK_BREAKS, environment, structure, 80, 0);
        registerTest(event, MB_UNLOADED_NEVER_OBSTRUCT, environment, structure, 40, 0);
        registerTest(event, MB_POST_CHAIN, environment, structure, 120, 0);
        registerTest(event, MB_FOUR_GRINDERS_HALF, environment, structure, 120, 0);
        registerTest(event, MB_BOILER_CUT, environment, structure, 200, 0);
        registerTest(event, MB_STEAM_CUT, environment, structure, 200, 0);
        registerTest(event, MB_MERCURIAL_CUT, environment, structure, 200, 0);
        registerTest(event, MB_MIXED_RESET, environment, structure, 200, 0);
        registerTest(event, MB_SAVED_LOAD, environment, structure, 120, 0);
        registerTest(event, MB_CLIENT_CACHE_INDEX, environment, structure, 40, 0);
        registerTest(event, MB_POST_BRANCH, environment, structure, 120, 0);
        registerTest(event, MB_TWO_PLANTS, environment, structure, 120, 0);
        registerTest(event, MB_STEAM_AND_MERCURIAL, environment, structure, 120, 0);
        registerTest(event, MB_CUT_RATIO_ZERO, environment, structure, 120, 0);
        registerTest(event, MB_SAVE_LOAD, environment, structure, 40, 0);
        registerTest(event, MB_WIRES_UNAFFECTED, environment, structure, 40, 0);
        registerTest(event, MB_BELLOWS_NO_PULLEY, environment, structure, 120, 0);
        registerTest(event, MB_PIPED_ENGINE_MIXED, environment, structure, 40, 0);
        registerTest(event, MB_PLANT_MATE, environment, structure, 40, 0);
        registerTest(event, MB_STEAM_MERCURY_BOTH, environment, structure, 40, 0);
        registerTest(event, MB_ONE_ENGINE_TWO_PULLEYS, environment, structure, 40, 0);
        registerTest(event, MB_NO_ENGINE_ZERO, environment, structure, 40, 0);
        registerTest(event, MB_TANK_ONLY, environment, structure, 40, 0);
        registerTest(event, MB_HUD_POWERED, environment, structure, 120, 0);
        registerTest(event, MB_HUD_CAUSES, environment, structure, 120, 0);
        registerTest(event, MB_HUD_PULLEY, environment, structure, 40, 0);
        registerTest(event, MB_PULLEY_DESCRIBES, environment, structure, 120, 0);
        registerTest(event, MB_BELT_GIVE_BACK, environment, structure, 40, 0);
        registerTest(event, MB_HOST_BROKEN, environment, structure, 120, 0);
        registerTest(event, MB_BOTH_ENDS_SAME_TICK, environment, structure, 120, 0);
        registerTest(event, MB_FALLING_BLOCK, environment, structure, 120, 0);
        registerTest(event, MB_PISTON_HEAD, environment, structure, 120, 0);
        registerTest(event, MB_PLAYER_PLACE, environment, structure, 40, 0);
        registerTest(event, MB_DOOR_UPPER, environment, structure, 40, 0);
        registerTest(event, MB_SETBLOCK, environment, structure, 40, 0);
        registerTest(event, MB_FLAG_TWO_SWEEP, environment, structure, 160, 0);
        registerTest(event, MB_NON_OBSTRUCTING, environment, structure, 40, 0);
        registerTest(event, MB_CANCELLED, environment, structure, 40, 0);
        registerTest(event, MB_INDEX_ADD_REMOVE, environment, structure, 40, 0);
        registerTest(event, MB_INDEX_LOAD, environment, structure, 40, 0);
        registerTest(event, MB_VERTICAL_LINKS, environment, structure, 40, 0);
        registerTest(event, MB_STEEP_LINKS, environment, structure, 40, 0);
        registerTest(event, MB_THREE_AXIS_DIAGONAL_LINKS, environment, structure, 40, 0);
        registerTest(event, MB_LOAD_WITHOUT_HOST, environment, structure, 40, 0);
        registerTest(event, MB_INDEX_AXIS, environment, structure, 40, 0);
        registerTest(event, MB_GEARBOX_SWEEP, environment, structure, 500, 0);
        registerTest(event, BG_TEXTURE_RIM, environment, structure, 40, 0);
        registerTest(event, BG_TEXTURE_SEAM, environment, structure, 40, 0);
        registerTest(event, BG_TEXTURE_WRAP, environment, structure, 40, 0);
        registerTest(event, MB_PULLEY_COMPACT, environment, structure, 40, 0);
        registerTest(event, MB_GEARBOX_FULL, environment, structure, 40, 0);
        registerTest(event, MB_UNLOADED_LOOKUP, environment, structure, 40, 0);
        registerTest(event, MB_RELAY_SAVED, environment, structure, 60, 0);
        registerTest(event, MB_GEARBOX_GAP, environment, structure, 60, 0);
        registerTest(event, MB_GEARBOX_SPLIT, environment, structure, 60, 0);
        registerTest(event, MB_GEARBOX_BESIDE_ENGINE, environment, structure, 60, 0);
        registerTest(event, MB_GEARBOX_PIPES, environment, structure, 60, 0);
        registerTest(event, MB_STRAND_ONLY_OBSTRUCTS, environment, structure, 60, 0);
        registerTest(event, MB_STRAND_MISSES, environment, structure, 60, 0);
        registerTest(event, MB_GEARBOX_BREAK_DROPS, environment, structure, 60, 0);
        registerTest(event, MB_GEARBOX_CLICK, environment, structure, 60, 0);
        registerTest(event, MB_GEARBOX_HUD, environment, structure, 60, 0);
        registerTest(event, MB_GEARBOX_DESCRIBE, environment, structure, 60, 0);
        registerTest(event, MB_LEAN_BACK, environment, structure, 40, 0);
        registerTest(event, MB_SIDEWAYS_AXLE, environment, structure, 40, 0);
        registerTest(event, MB_STACKED_SIDEWAYS, environment, structure, 40, 0);
        registerTest(event, MB_DIAGONAL_POSTS, environment, structure, 40, 0);
        registerTest(event, MB_TWO_ENGINES_ONE_PULLEY, environment, structure, 120, 0);
        registerTest(event, MB_FUEL_MATH, environment, structure, 40, 0);
        registerTest(event, MB_GEARBOX_FLOW, environment, structure, 120, 0);
        registerTest(event, MB_LOOSE_GRINDER, environment, structure, 120, 0);
        registerTest(event, MB_BOILER_NO_HEAT, environment, structure, 120, 0);
        registerTest(event, MB_STEAM_REDSTONE, environment, structure, 200, 0);
        registerTest(event, MB_MERCURIAL_REDSTONE, environment, structure, 200, 0);
        registerTest(event, MB_SHARED_LOW_STEAM, environment, structure, 80, 0);
        registerTest(event, MB_STANDALONE_HUD, environment, structure, 80, 0);
        registerTest(event, MB_IDLE_SPEED_FULL, environment, structure, 80, 0);
        registerTest(event, MB_BOILER_PARTIAL_FUEL, environment, structure, 120, 0);
        registerTest(event, MB_IDLE_STARVED_CAUSE, environment, structure, 120, 0);
        registerTest(event, MB_STEAM_BY_LOAD, environment, structure, 200, 0);
        registerTest(event, MB_FLUX_BY_LOAD, environment, structure, 200, 0);
        registerTest(event, MB_MIXED_TAKEOVER, environment, structure, 160, 0);
        registerTest(event, MB_SWITCHED_OFF_NBT, environment, structure, 80, 0);
        registerTest(event, MB_BOILER_NO_ENGINE_FULL, environment, structure, 120, 0);
        registerTest(event, MB_GRINDER_KILN_DEMAND, environment, structure, 80, 0);
        registerTest(event, MB_GEARBOX_RELAY_THREE, environment, structure, 120, 0);
        registerTest(event, MB_HUD_BUILD_ROWS, environment, structure, 120, 0);
        registerTest(event, MB_PULLEY_SOCKETS, environment, structure, 40, 0);
        registerTest(event, MB_HAND_CRANK_PLACEMENT_HOSTS, environment, structure, 60, 0);
        registerTest(event, MB_HAND_CRANK_GRINDER_BACK_PULLEY, environment, structure, 60, 0);
        registerTest(event, MB_PULLEY_REAL_PLACEMENT_HOSTS, environment, structure, 60, 0);
        registerTest(event, MB_PULLEY_CRANK_SOCKET_EXCLUSIVE, environment, structure, 60, 0);
        registerTest(event, MB_PULLEY_STACK_MOTION, environment, structure, 120, 0);
        registerTest(event, MB_PULLEY_STACK_LIMIT, environment, structure, 60, 0);
        registerTest(event, MB_PULLEY_STACK_BREAK_FRONT, environment, structure, 60, 0);
        registerTest(event, MB_PULLEY_STACK_BREAK_REAR, environment, structure, 60, 0);
        registerTest(event, MB_PULLEY_STACK_SAVE_LOAD, environment, structure, 60, 0);
        registerTest(event, MB_PULLEY_STACK_RULES, environment, structure, 60, 0);
        registerTest(event, MB_HAND_CRANK_BACK_STACK, environment, structure, 120, 0);
        registerTest(event, MB_HAND_CRANK_NO_CONSUMER, environment, structure, 120, 0);
        registerTest(event, MB_PULLEY_BOUNDS_HOST_EXTENSION, environment, structure, 40, 0);
        registerTest(event, MB_PULLEY_REFUSAL, environment, structure, 40, 0);
        registerTest(event, MB_OLD_PULLEY_DROP, environment, structure, 60, 0);
        registerTest(event, MB_OLD_BELT_BOTH_INVALID, environment, structure, 60, 0);
        registerTest(event, MB_IDLE_PULLEY_GEARBOX_ROWS, environment, structure, 200, 0);
        registerTest(event, MB_IDLE_ENGINE_ROWS, environment, structure, 120, 0);
        registerTest(event, MB_FLOW_GRAPH_CASES, environment, structure, 40, 0);
        registerTest(event, MB_BRANCH_FLOW_ACTIVE_IDLE, environment, structure, 240, 0);
        registerTest(event, MB_SHARED_PLANT_BRANCHES, environment, structure, 120, 0);
        registerTest(event, MB_STARVED_ENGINE_BRANCH, environment, structure, 160, 0);
        registerTest(event, MB_NON_MOTION_STAGE_BRANCH, environment, structure, 220, 0);
        registerTest(event, MB_PULLEY_FACINGS, environment, structure, 40, 0);
        registerTest(event, MB_ENGINE_DESCRIBES, environment, structure, 120, 0);
        registerTest(event, BG_WIDTH_FOLLOWS_AXIS, environment, structure, 40, 0);
        registerTest(event, BG_COMMON_AXIS_FINITE, environment, structure, 40, 0);
        registerTest(event, BG_COMMON_AXIS_ORDER, environment, structure, 40, 0);
        registerTest(event, BG_COMMON_AXIS_VERTICAL, environment, structure, 40, 0);
        registerTest(event, BG_POSE_AXIS, environment, structure, 40, 0);
        registerTest(event, BG_RIM_SPEED, environment, structure, 40, 0);
        registerTest(event, BG_STRANDS, environment, structure, 40, 0);
        registerTest(event, BG_OPPOSITE_WAYS, environment, structure, 40, 0);
        registerTest(event, BG_PHASE, environment, structure, 40, 0);
        registerTest(event, BG_PULLEY_TURN, environment, structure, 40, 0);
        registerTest(event, BG_BOUNDS, environment, structure, 40, 0);
        registerTest(event, BG_RENDER_BOUNDS, environment, structure, 40, 0);
        registerTest(event, CV_CYCLE_COUNT, environment, structure, 40, 0);
        registerTest(event, CV_LAST_CYCLE, environment, structure, 40, 0);
        registerTest(event, CV_BOUNDARIES, environment, structure, 40, 0);
        registerTest(event, CV_GAS_PHASES, environment, structure, 40, 0);
        registerTest(event, CV_GAS_COLOUR, environment, structure, 40, 0);
        registerTest(event, CV_POOL_MONOTONIC, environment, structure, 40, 0);
        registerTest(event, CV_PAUSED, environment, structure, 40, 0);
        registerTest(event, CV_CORE_LIFT, environment, structure, 40, 0);
        registerTest(event, CV_FROST, environment, structure, 40, 0);
        registerTest(event, CV_CORE_PAUSE_AND_EASE, environment, structure, 40, 0);
        registerTest(event, PV_LEVEL_EVAPORANT, environment, structure, 40, 0);
        registerTest(event, PV_LEVEL_NO_EVAPORANT, environment, structure, 40, 0);
        registerTest(event, PV_LEVEL_SHORT_JOB, environment, structure, 40, 0);
        registerTest(event, PV_COLOUR_SHIFT, environment, structure, 40, 0);
        registerTest(event, PV_CROSSFADE, environment, structure, 40, 0);
        registerTest(event, PV_GAS_DENSITY, environment, structure, 40, 0);
        registerTest(event, PV_GAS_COLOUR, environment, structure, 40, 0);
        registerTest(event, PV_GAS_COMBINED, environment, structure, 40, 0);
        registerTest(event, PV_PAUSED, environment, structure, 40, 0);
        registerTest(event, PV_DRAIN, environment, structure, 40, 0);
        registerTest(event, MB_HUD_CENTRIFUGE, environment, structure, 120, 0);
        registerTest(event, MB_HUD_BELLOWS, environment, structure, 120, 0);
        registerTest(event, MB_HUD_PUMP, environment, structure, 120, 0);
        registerTest(event, MB_PULLEY_SHAPE, environment, structure, 40, 0);
    }

    private static void registerMotionTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("motion"));
        var structure = Theurgy.loc("motion_belt_test");

        registerTest(event, MOTION_RATIO_MATH, environment, structure, 40, 0);
        registerTest(event, MOTION_BOILER_HEATS_ONLY_WITH_DEMAND, environment, structure, 120, 0);
        registerTest(event, MOTION_BOILER_WITHOUT_HEATER, environment, structure, 120, 0);
        registerTest(event, MOTION_STEAM_ENGINE_BOILER_STEAM, environment, structure, 120, 0);
        registerTest(event, MOTION_STEAM_ENGINE_TANK_STEAM, environment, structure, 120, 0);
        registerTest(event, MOTION_STEAM_ENGINE_IDLE, environment, structure, 120, 0);
        registerTest(event, MOTION_STEAM_ENGINE_STARVED, environment, structure, 120, 0);
        registerTest(event, MOTION_UNDER_SUPPLY_RATIO, environment, structure, 120, 0);
        registerTest(event, MOTION_MERCURIAL_ENGINE_FLUX, environment, structure, 120, 0);
        registerTest(event, MOTION_MERCURIAL_ENGINE_STARVED, environment, structure, 120, 0);
        registerTest(event, MOTION_MERCURIAL_ENGINE_NO_PEDESTAL, environment, structure, 120, 0);
        registerTest(event, MOTION_MERCURIAL_ENGINE_INDEPENDENT, environment, structure, 40, 0);
        registerTest(event, MOTION_MERCURIAL_ENGINE_NO_PIPE, environment, structure, 40, 0);
        registerTest(event, MOTION_MERCURIAL_ENGINE_PLACED_AFTER, environment, structure, 120, 0);
        registerTest(event, MOTION_MERCURIAL_ENGINE_REMOVED, environment, structure, 120, 0);
        registerTest(event, MOTION_MERCURIAL_PEDESTAL_REMOVED, environment, structure, 120, 0);
        registerTest(event, MOTION_MERCURIAL_OLD_PULLEY_ON_ENGINE, environment, structure, 60, 0);
        registerTest(event, MOTION_MERCURIAL_PEDESTAL_NO_ENGINE, environment, structure, 40, 0);
    }

    private static void registerMotionConsumerTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("motion_consumers"));
        var structure = Theurgy.loc("motion_belt_test");

        registerTest(event, MC_BELLOWS_UNPOWERED, environment, structure, 60, 0);
        registerTest(event, MC_BELLOWS_HEAT, environment, structure, 120, 0);
        registerTest(event, MC_GRINDER_DEMAND, environment, structure, 40, 0);
        registerTest(event, MC_GRINDER_SPEED_CONNECTED, environment, structure, 120, 0);
        registerTest(event, MC_GRINDER_FEEDS, environment, structure, 400, 0);
        registerTest(event, MC_GRINDER_BOILER, environment, structure, 400, 0);
        registerTest(event, MC_GRINDER_IDLE, environment, structure, 300, 0);
        registerTest(event, MC_GRINDER_UNPOWERED_SECOND, environment, structure, 120, 0);
        registerTest(event, MC_GRINDER_UNPOWERED_FIRST, environment, structure, 120, 0);
        registerTest(event, MC_PUMP_FILLS, environment, structure, 200, 0);
        registerTest(event, MC_PUMP_FULL, environment, structure, 120, 0);
        registerTest(event, MC_PUMP_NO_SOURCE, environment, structure, 60, 0);
        registerTest(event, MC_PUMP_EVEN_TANKS, environment, structure, 200, 0);
        registerTest(event, MC_PUMP_STANDALONE, environment, structure, 120, 0);
        registerTest(event, MC_PUMP_LAVA, environment, structure, 440, 0);
        registerTest(event, MC_PUMP_PASSIVE, environment, structure, 120, 0);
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
        registerTest(event, BP_HEATER_NO_PORTS, environment, structure, 40, 0);
        registerTest(event, BP_OLD_HEATER_CONNECTION, environment, structure, 40, 0);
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

    private static void registerMercuryFluxTransmitterTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mercury_flux_transmitter"));
        var structure = Theurgy.loc("mercury_flux_battery_test");

        registerTest(event, MFE_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, MFE_ENERGY, environment, structure, 40, 0);
        registerTest(event, MFE_LINKING, environment, structure, 40, 0);
        registerTest(event, MFE_FLUX_TRANSFER, environment, structure, 200, 0);
        registerTest(event, MFE_RATE_CONSERVATION, environment, structure, 120, 0);
        registerTest(event, MFE_LINE_OF_SIGHT, environment, structure, 240, 0);
        registerTest(event, MFE_REDSTONE, environment, structure, 120, 0);
        registerTest(event, MFE_RELAY, environment, structure, 320, 0);
        registerTest(event, MFE_LOOP_PREVENTION, environment, structure, 200, 0);
        registerTest(event, MFE_WIRE_TO_BANK, environment, structure, 320, 0);
        registerTest(event, MFE_COLOUR_SEPARATION, environment, structure, 320, 0);
        registerTest(event, MFE_FE_CHANNEL, environment, structure, 140, 0);
        registerTest(event, MFE_SAVE_LOAD, environment, structure, 80, 0);
        registerTest(event, MFE_BEAM_GEOMETRY, environment, structure, 40, 0);
        registerTest(event, MFE_INCLUSIVE_RANGE, environment, structure, 140, 0);
        registerTest(event, MFE_AIMING, environment, structure, 80, 0);
        registerTest(event, MFE_AIM_ANIMATION, environment, structure, 80, 0);
        registerTest(event, MFE_WAND_LINKING, environment, structure, 80, 0);
    }

    private static void registerMercuryFluxEmitterTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mercury_flux_emitter"));
        var structure = Theurgy.loc("mercury_flux_battery_test");

        registerTest(event, LMFE_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, LMFE_ENERGY, environment, structure, 40, 0);
        registerTest(event, LMFE_LINKING, environment, structure, 40, 0);
        registerTest(event, LMFE_FLUX_TRANSFER, environment, structure, 200, 0);
        registerTest(event, LMFE_DIRECT_TRANSFER, environment, structure, 160, 0);
        registerTest(event, LMFE_REDSTONE, environment, structure, 160, 0);
        registerTest(event, LMFE_SAVE_LOAD, environment, structure, 200, 0);
        registerTest(event, LMFE_NOT_BEAM_TARGET, environment, structure, 40, 0);
        registerTest(event, LMFE_DROPS, environment, structure, 80, 0);
        registerTest(event, LMFE_NO_RECIPE, environment, structure, 40, 0);
    }

    private static void registerMercuryFluxRelayTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mercury_flux_relay"));
        var structure = Theurgy.loc("mercury_flux_battery_test");

        registerTest(event, MFR_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, MFR_TRANSFER, environment, structure, 140, 0);
        registerTest(event, MFR_CHAIN, environment, structure, 400, 0);
        registerTest(event, MFR_LOOPS, environment, structure, 220, 0);
        registerTest(event, MFR_RECEIVING, environment, structure, 260, 0);
        registerTest(event, MFR_RECEIVING_EXPIRE, environment, structure, 220, 0);
        registerTest(event, MFR_REDSTONE, environment, structure, 120, 0);
        registerTest(event, MFR_WIRE_ENDPOINT, environment, structure, 120, 0);
        registerTest(event, MFR_OLD_DATA, environment, structure, 200, 0);
        registerTest(event, MFR_SAVE_LOAD, environment, structure, 120, 0);
        registerTest(event, MFR_AIMING, environment, structure, 80, 0);
        registerTest(event, MFR_AIM_ANIMATION, environment, structure, 80, 0);
        registerTest(event, MFR_DROPS, environment, structure, 80, 0);
        registerTest(event, MFR_RECIPE, environment, structure, 40, 0);
    }

    private static void registerMercuryFluxReceiverTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mercury_flux_receiver"));
        var structure = Theurgy.loc("mercury_flux_battery_test");

        registerTest(event, MFREC_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, MFREC_LINK_RULES, environment, structure, 120, 0);
        registerTest(event, MFREC_BEAM_TO_BATTERY, environment, structure, 120, 0);
        registerTest(event, MFREC_MACHINES, environment, structure, 80, 0);
        registerTest(event, MFREC_BACK_PRESSURE, environment, structure, 120, 0);
        registerTest(event, MFREC_UNSUITABLE_SIDE, environment, structure, 80, 0);
        registerTest(event, MFREC_NORMAL_HEATER_REJECTED, environment, structure, 60, 0);
        registerTest(event, MFREC_SIDE_MODES, environment, structure, 100, 0);
        registerTest(event, MFREC_NO_BACKFLOW, environment, structure, 140, 0);
        registerTest(event, MFREC_REDSTONE, environment, structure, 160, 0);
        registerTest(event, MFREC_ACTIVE_DECAY, environment, structure, 100, 0);
        registerTest(event, MFREC_FE_CHANNEL, environment, structure, 180, 0);
        registerTest(event, MFREC_SAVE_LOAD, environment, structure, 60, 0);
        registerTest(event, MFREC_OLD_LINK, environment, structure, 160, 0);
        registerTest(event, MFREC_DROPS, environment, structure, 80, 0);
        registerTest(event, MFREC_RECIPE, environment, structure, 40, 0);
        registerTest(event, MFREC_BATTERY_PORT, environment, structure, 60, 0);
        registerTest(event, MFREC_PEDESTAL_CONNECTOR, environment, structure, 60, 0);
        registerTest(event, MFREC_AIMING, environment, structure, 40, 0);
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
        registerTest(event, LOG_NODE_LIGHT_AND_ORB, environment, structure, 40, 0);
        registerTest(event, LOG_NODE_WIRE_CONNECT_DISCONNECT, environment, structure, 40, 0);
        registerTest(event, LOG_NODE_BREAK_END_DARKENS_OTHER, environment, structure, 40, 0);
        registerTest(event, LOG_NODE_TWO_WIRES_STAYS_LIT, environment, structure, 40, 0);
        registerTest(event, LOG_NODE_NEXUS_ATTACH_AND_REMOVE, environment, structure, 40, 0);
        registerTest(event, LOG_NODE_RECONCILE_STALE_STATES, environment, structure, 40, 0);
        registerTest(event, LOG_NODE_STATE_CHANGE_PRESERVES, environment, structure, 40, 0);
        registerTest(event, LOG_NODE_HAS_BLOCK_ENTITY, environment, structure, 40, 0);
        registerTest(event, LOG_NODE_RECONCILE_CREATES_MISSING_BE, environment, structure, 40, 0);
        registerTest(event, LOG_ITEM_CONNECTOR_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, LOG_ITEM_CONNECTOR_TAKES_OUT_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, LOG_FLUID_EXTRACTS_WORLD_SOURCE, environment, structure, 100, 0);
        registerTest(event, LOG_ITEM_EXTRACTOR_TARGETS_IN_ANY_REGISTRATION_ORDER, environment, structure, 40, 0);
        registerTest(event, LOG_ITEM_EXTRACTOR_TARGETS_IN_ANY_REGISTRATION_ORDER_REVERSED, environment, structure, 40, 0);
        registerTest(event, LOG_ITEM_CONNECTOR_RESTORES_ATTACHED_TARGET_ON_LOAD, environment, structure, 40, 0);
        registerTest(event, LOG_FLUID_CONNECTOR_RESTORES_ATTACHED_TARGET_ON_LOAD, environment, structure, 40, 0);
        registerTest(event, LOG_NEXUS_PAIRS_ACROSS_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, LOG_NODE_ONLY_CONNECTS_WHEN_ATTACHED_TO_NEXUS, environment, structure, 40, 0);
        registerTest(event, LOG_NEXUS_BE_ACCEPTS_ITEM_UUID, environment, structure, 40, 0);
        registerTest(event, LOG_ITEM_CONNECTOR_FLIPS_AND_MOVES, environment, structure, 200, 0);
        registerTest(event, LOG_FLUID_CONNECTOR_FLIPS_AND_MOVES, environment, structure, 240, 0);
        registerTest(event, LOG_CONNECTOR_FLIP_KEEPS_STATE, environment, structure, 60, 0);
        registerTest(event, LOG_CONNECTOR_DYE_SET_RESET, environment, structure, 40, 0);
        registerTest(event, LOG_ITEM_CONNECTOR_EMPTY_LIST_FILTER, environment, structure, 60, 0);
        registerTest(event, LOG_FLUID_CONNECTOR_EMPTY_LIST_FILTER, environment, structure, 60, 0);
        registerTest(event, LOG_ITEM_CONNECTOR_COLOUR_SEPARATION, environment, structure, 120, 0);
        registerTest(event, LOG_FLUID_CONNECTOR_COLOUR_SEPARATION, environment, structure, 200, 0);
        registerTest(event, LOG_ITEM_CONNECTOR_REDSTONE, environment, structure, 240, 0);
        registerTest(event, LOG_FLUID_CONNECTOR_REDSTONE, environment, structure, 280, 0);
        registerTest(event, LOG_LEGACY_CONVERSION, environment, structure, 100, 0);
        registerTest(event, LOG_LEGACY_ITEMS_AND_WIRES, environment, structure, 100, 0);
        registerTest(event, LOG_LEGACY_ITEM_STACKS, environment, structure, 60, 0);
        registerTest(event, LOG_WAND_SIDES_DEFAULT, environment, structure, 60, 0);
        registerTest(event, LOG_WAND_SIDES_SINGLE, environment, structure, 60, 0);
        registerTest(event, LOG_WAND_CAPACITOR, environment, structure, 60, 0);
        registerTest(event, LOG_WAND_LEGACY, environment, structure, 40, 0);
        registerTest(event, LOG_STATUS_DISABLED, environment, structure, 60, 0);
        registerTest(event, LOG_STATUS_NO_WIRE, environment, structure, 80, 0);
        registerTest(event, LOG_STATUS_MOVE, environment, structure, 80, 0);
        registerTest(event, LOG_STATUS_FLUID, environment, structure, 80, 0);
        registerTest(event, LOG_TARGET_POS_FALLBACK, environment, structure, 40, 0);
        registerTest(event, LOG_NODE_COUNTS, environment, structure, 80, 0);
        registerTest(event, LOG_WIRE_LINK_BASIC, environment, structure, 60, 0);
        registerTest(event, LOG_WIRE_LINK_INVALID, environment, structure, 60, 0);
        registerTest(event, LOG_WIRE_CURVE, environment, structure, 40, 0);
        registerTest(event, LOG_WIRE_PULSE_ITEM, environment, structure, 120, 0);
        registerTest(event, LOG_WIRE_PULSE_FLUID, environment, structure, 120, 0);
        registerTest(event, LOG_VISUAL_ATTACHMENTS, environment, structure, 40, 0);
        registerTest(event, LOG_VISUAL_FLIP_WIRE, environment, structure, 40, 0);
        registerTest(event, LOG_VISUAL_EFFECT_GEOMETRY, environment, structure, 40, 0);
        registerTest(event, LOG_VISUAL_TRANSFER_MANAGER, environment, structure, 40, 0);
        registerTest(event, LOG_VISUAL_TRANSFER_SERVER, environment, structure, 80, 0);
        registerTest(event, LOG_VISUAL_TRANSFER_INTEGRATION, environment, structure, 120, 0);
        registerTest(event, LOG_VISUAL_WIRE_INDEX, environment, structure, 40, 0);
        registerTest(event, LCP_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, LCP_FLUID_FORWARDING, environment, structure, 100, 0);
        registerTest(event, LCP_FLUID_ROUND_ROBIN, environment, structure, 100, 0);
    }

    private static void registerMercuryFluxConnectorTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mercury_flux_connector"));
        var structure = Theurgy.loc("mercury_flux_battery_test");

        registerTest(event, MFC_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, MFC_BUFFER_EMPTY, environment, structure, 40, 0);
        registerTest(event, MFC_EXPOSES_CAPABILITY, environment, structure, 40, 0);
        registerTest(event, MFC_FORWARDS_FLUX, environment, structure, 400, 0);
        registerTest(event, MFC_FORWARDS_TO_MULTIPLE, environment, structure, 400, 0);
        registerTest(event, MFC_RATE_FAIR_CONSERVATION, environment, structure, 240, 0);
        registerTest(event, MFC_NO_RETURN_TO_SOURCE, environment, structure, 140, 0);
        registerTest(event, MFC_CACHED_TARGETS, environment, structure, 260, 0);
        registerTest(event, MFC_FE_CHANNEL, environment, structure, 160, 0);
        registerTest(event, MFC_STATUS, environment, structure, 120, 0);
        registerTest(event, MFC_SAVE_LOAD, environment, structure, 80, 0);
        registerTest(event, MFC_REDSTONE, environment, structure, 200, 0);
        registerTest(event, MFC_COLOUR_SEPARATION, environment, structure, 200, 0);
        registerTest(event, MFC_DYE, environment, structure, 60, 0);
    }

    // --- Principles ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PR_SIGNATURE_EQUALITY =
            TEST_FUNCTIONS.register("principles_signature_equality", () -> PrinciplesGameTests::signatureEqualityOrderAndNoReduction);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PR_CODEC_ROUND_TRIP =
            TEST_FUNCTIONS.register("principles_codec_round_trip", () -> PrinciplesGameTests::signatureCodecRoundTripAndRejection);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PR_LOOKUP_HIT_MISS =
            TEST_FUNCTIONS.register("principles_lookup_hit_miss", () -> PrinciplesGameTests::signatureLookupHitMissAndDuplicateDeterminism);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PR_RECIPES_UNIQUE =
            TEST_FUNCTIONS.register("principles_recipes_unique", () -> PrinciplesGameTests::generatedRecipesUniqueAndComplete);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> PR_ITEM_LOOKUP =
            TEST_FUNCTIONS.register("principles_item_lookup", () -> PrinciplesGameTests::principleLookupFromItems);

    private static void registerPrinciplesTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("principles"));
        var structure = Theurgy.loc("reformation_pedestal_test");

        registerTest(event, PR_SIGNATURE_EQUALITY, environment, structure, 40, 0);
        registerTest(event, PR_CODEC_ROUND_TRIP, environment, structure, 40, 0);
        registerTest(event, PR_LOOKUP_HIT_MISS, environment, structure, 40, 0);
        registerTest(event, PR_RECIPES_UNIQUE, environment, structure, 40, 0);
        registerTest(event, PR_ITEM_LOOKUP, environment, structure, 40, 0);
    }

    // --- Incubation Apparatus ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_ASSEMBLY =
            TEST_FUNCTIONS.register("incubation_apparatus_assembly", () -> IncubationApparatusGameTests::assemblyAndMissingParts);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_MINIMAL_50 =
            TEST_FUNCTIONS.register("incubation_apparatus_minimal_50", () -> IncubationApparatusGameTests::minimalYield50Percent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_FULL_100 =
            TEST_FUNCTIONS.register("incubation_apparatus_full_100", () -> IncubationApparatusGameTests::fullYield100Percent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_MOLD_75 =
            TEST_FUNCTIONS.register("incubation_apparatus_mold_75", () -> IncubationApparatusGameTests::moldAloneYield75Percent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_DUPLICATE_ASPECT =
            TEST_FUNCTIONS.register("incubation_apparatus_duplicate_aspect", () -> IncubationApparatusGameTests::duplicateAspectBlocks);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_DIAL_HIT =
            TEST_FUNCTIONS.register("incubation_apparatus_dial_hit", () -> IncubationApparatusGameTests::dialHitAreaAllRotationsAndWraparound);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_LOCK_CAP =
            TEST_FUNCTIONS.register("incubation_apparatus_lock_cap", () -> IncubationApparatusGameTests::lockAndCapabilityFilter);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_SUBLIMATED =
            TEST_FUNCTIONS.register("incubation_apparatus_sublimated", () -> IncubationApparatusGameTests::sublimatedTierGateAndFluxPause);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_SAVE_LOAD =
            TEST_FUNCTIONS.register("incubation_apparatus_save_load", () -> IncubationApparatusGameTests::saveLoadMidBatchWithRemainder);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_HUD_DIAG =
            TEST_FUNCTIONS.register("incubation_apparatus_hud_diag", () -> IncubationApparatusGameTests::hudAndDiagnostics);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_REFINED_GATE =
            TEST_FUNCTIONS.register("incubation_apparatus_refined_gate", () -> IncubationApparatusGameTests::refinedTierGate);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_SUBLIMATED_REQS =
            TEST_FUNCTIONS.register("incubation_apparatus_sublimated_reqs", () -> IncubationApparatusGameTests::sublimatedGateRequirements);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_PELICAN_75 =
            TEST_FUNCTIONS.register("incubation_apparatus_pelican_75", () -> IncubationApparatusGameTests::pelicanAloneYield75Percent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_RATIOS_ORDER =
            TEST_FUNCTIONS.register("incubation_apparatus_ratios_order", () -> IncubationApparatusGameTests::ratiosNotReducedAndOrderIndependent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_MID_BATCH_CHANGE =
            TEST_FUNCTIONS.register("incubation_apparatus_mid_batch_change", () -> IncubationApparatusGameTests::settingChangeMidBatch);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_PARALLEL_TOWERS =
            TEST_FUNCTIONS.register("incubation_apparatus_parallel_towers", () -> IncubationApparatusGameTests::parallelTowersNoDuplication);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_STAGE_THROUGHPUT =
            TEST_FUNCTIONS.register("incubation_apparatus_stage_throughput", () -> IncubationApparatusGameTests::stageThroughputTwoPelicans);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_FULL_COLLECTOR =
            TEST_FUNCTIONS.register("incubation_apparatus_full_collector", () -> IncubationApparatusGameTests::fullCollectorStallAndResume);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_SAVE_LOAD_REAL =
            TEST_FUNCTIONS.register("incubation_apparatus_save_load_real", () -> IncubationApparatusGameTests::saveLoadRealSerialization);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_INVALID_CONFIGS =
            TEST_FUNCTIONS.register("incubation_apparatus_invalid_configs", () -> IncubationApparatusGameTests::invalidConfigurations);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_REAL_INTERACTIONS =
            TEST_FUNCTIONS.register("incubation_apparatus_real_interactions", () -> IncubationApparatusGameTests::realPlayerInteractions);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_BREAKING_DROPS =
            TEST_FUNCTIONS.register("incubation_apparatus_breaking_drops", () -> IncubationApparatusGameTests::breakingChamberDropsIngredients);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_GLASS_ONLY_ON_PEDESTAL =
            TEST_FUNCTIONS.register("incubation_apparatus_glass_only_on_pedestal", () -> IncubationApparatusGameTests::glassOnlyOnPedestal);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_PEDESTAL_BREAK_DROPS_GLASS =
            TEST_FUNCTIONS.register("incubation_apparatus_pedestal_break_drops_glass", () -> IncubationApparatusGameTests::pedestalBreakDropsGlass);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_NO_PROCESSING_WITHOUT_GLASS =
            TEST_FUNCTIONS.register("incubation_apparatus_no_processing_without_glass", () -> IncubationApparatusGameTests::noProcessingWithoutGlass);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_JOB_SURVIVES_GLASS_REMOVAL =
            TEST_FUNCTIONS.register("incubation_apparatus_job_survives_glass_removal", () -> IncubationApparatusGameTests::jobSurvivesGlassRemoval);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_SHAPES =
            TEST_FUNCTIONS.register("incubation_apparatus_shapes", () -> IncubationApparatusGameTests::pedestalAndChamberShapes);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_RELOAD_GLASS_CYCLE =
            TEST_FUNCTIONS.register("incubation_apparatus_reload_glass_cycle", () -> IncubationApparatusGameTests::jobSurvivesReloadAndGlassCycle);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_BELLOWS_SPEED =
            TEST_FUNCTIONS.register("incubation_apparatus_bellows_speed", () -> IncubationApparatusGameTests::bellowsSpeedsUpTower);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_BREAK_MOLD =
            TEST_FUNCTIONS.register("incubation_apparatus_break_mold", () -> IncubationApparatusGameTests::breakingMoldMidBatchDropsOnce);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_BREAK_PELICAN =
            TEST_FUNCTIONS.register("incubation_apparatus_break_pelican", () -> IncubationApparatusGameTests::breakingPelicanMidBatchDropsOnce);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_BREAK_VESSEL =
            TEST_FUNCTIONS.register("incubation_apparatus_break_vessel", () -> IncubationApparatusGameTests::breakingVesselMidBatchDropsOnce);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_BREAK_MASTER =
            TEST_FUNCTIONS.register("incubation_apparatus_break_master", () -> IncubationApparatusGameTests::breakingMasterHandsOverToSecondTower);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_TOO_MANY_REGULATORS =
            TEST_FUNCTIONS.register("incubation_apparatus_too_many_regulators", () -> IncubationApparatusGameTests::moreThanThreeRegulatorsRejected);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_REG_FIVE_SIDES =
            TEST_FUNCTIONS.register("incubation_apparatus_reg_five_sides", () -> IncubationApparatusGameTests::regulatorConnectsFiveSidesNotFront);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_REG_SOLE_LINK =
            TEST_FUNCTIONS.register("incubation_apparatus_reg_sole_link", () -> IncubationApparatusGameTests::regulatorAsSoleLinkAndPipeReplace);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_REG_ADJACENT =
            TEST_FUNCTIONS.register("incubation_apparatus_reg_adjacent", () -> IncubationApparatusGameTests::adjacentRegulatorsConnect);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_SULFUR_SPLIT =
            TEST_FUNCTIONS.register("incubation_apparatus_sulfur_split", () -> IncubationApparatusGameTests::sulfurSplitAcrossTwoVessels);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_SIX_VESSELS =
            TEST_FUNCTIONS.register("incubation_apparatus_six_vessels", () -> IncubationApparatusGameTests::sixVesselsSwitchByRegulator);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_MISSING_VESSEL =
            TEST_FUNCTIONS.register("incubation_apparatus_missing_vessel", () -> IncubationApparatusGameTests::missingSulfurVesselMessage);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_SALT_SELECTOR =
            TEST_FUNCTIONS.register("incubation_apparatus_salt_selector", () -> IncubationApparatusGameTests::saltSelectorInteractionsAndPersistence);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_MERCURY_SELECTOR =
            TEST_FUNCTIONS.register("incubation_apparatus_mercury_selector", () -> IncubationApparatusGameTests::mercurySelectorInteractionsAndPersistence);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_REGULATOR_MESSAGES =
            TEST_FUNCTIONS.register("incubation_apparatus_regulator_messages", () -> IncubationApparatusGameTests::missingUnsetDuplicateRegulatorMessages);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_MULTIPLE_VESSELS =
            TEST_FUNCTIONS.register("incubation_apparatus_multiple_vessels", () -> IncubationApparatusGameTests::multipleVesselsSelectedByRegulators);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_RECIPE_SWITCH =
            TEST_FUNCTIONS.register("incubation_apparatus_recipe_switch", () -> IncubationApparatusGameTests::switchingRecipeByRegulatorOnly);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_NO_SALT_VESSEL =
            TEST_FUNCTIONS.register("incubation_apparatus_no_salt_vessel", () -> IncubationApparatusGameTests::noSaltVesselOfChosenType);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_NO_MERCURY_VESSEL =
            TEST_FUNCTIONS.register("incubation_apparatus_no_mercury_vessel", () -> IncubationApparatusGameTests::noMercuryVesselOfChosenType);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_OKLAB_MIX =
            TEST_FUNCTIONS.register("incubation_apparatus_oklab_mix", () -> IncubationApparatusGameTests::oklabColorMixProperties);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_PELICAN_COLOR =
            TEST_FUNCTIONS.register("incubation_apparatus_pelican_color", () -> IncubationApparatusGameTests::pelicanColorVisualSaveLoadAndClear);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_LEGACY_NBT =
            TEST_FUNCTIONS.register("incubation_apparatus_legacy_nbt", () -> IncubationApparatusGameTests::oldRegulatorNbtLoadsSafely);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_BOOK_TEXT =
            TEST_FUNCTIONS.register("incubation_apparatus_book_text", () -> IncubationApparatusGameTests::hermeticaIncubationTextClean);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_PELICAN_CLIENT =
            TEST_FUNCTIONS.register("incubation_apparatus_pelican_client", () -> IncubationApparatusGameTests::pelicanClientProgressFollowsServer);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_PELICAN_CUT_OFF =
            TEST_FUNCTIONS.register("incubation_apparatus_pelican_cut_off", () -> IncubationApparatusGameTests::pelicanCutOffClearsLiquid);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_NON_MASTER_ACTIVE_STABLE =
            TEST_FUNCTIONS.register("incubation_apparatus_non_master_active_stable", () -> IncubationApparatusGameTests::nonMasterActiveStable);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_DISCONNECTED_INACTIVE =
            TEST_FUNCTIONS.register("incubation_apparatus_disconnected_non_master_inactive", () -> IncubationApparatusGameTests::disconnectedNonMasterGoesInactive);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_HEATER_REMOVED_INACTIVE =
            TEST_FUNCTIONS.register("incubation_apparatus_non_master_heater_removed_inactive", () -> IncubationApparatusGameTests::nonMasterHeaterRemovedGoesInactive);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_COLD_HEATER_INACTIVE =
            TEST_FUNCTIONS.register("incubation_apparatus_non_master_cold_heater_inactive", () -> IncubationApparatusGameTests::nonMasterColdHeaterGoesInactive);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_MOLD_CRUDE_87_5 =
            TEST_FUNCTIONS.register("incubation_apparatus_mold_crude_87_5", () -> IncubationApparatusGameTests::moldCrudeHeatYields87Point5Percent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_MOLD_REFINED_100 =
            TEST_FUNCTIONS.register("incubation_apparatus_mold_refined_100", () -> IncubationApparatusGameTests::moldRefinedHeatYields100Percent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_TOTALS_3X =
            TEST_FUNCTIONS.register("incubation_apparatus_totals_3x", () -> IncubationApparatusGameTests::exactTotalsThreeXIron);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_MOLD_CRUDE_NO_PELICAN =
            TEST_FUNCTIONS.register("incubation_apparatus_mold_crude_no_pelican", () -> IncubationApparatusGameTests::moldWithoutPelicanCrudeYields62Point5Percent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_TOTALS_GOLD_4X =
            TEST_FUNCTIONS.register("incubation_apparatus_totals_gold_4x", () -> IncubationApparatusGameTests::exactTotalsGoldFourXOnRefinedHeat);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_HEAT_DROP_DEGRADES =
            TEST_FUNCTIONS.register("incubation_apparatus_heat_drop_degrades", () -> IncubationApparatusGameTests::heatDropBelowRefinedDegradesBatch);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_HEAT_LATE_REFINED =
            TEST_FUNCTIONS.register("incubation_apparatus_heat_late_refined", () -> IncubationApparatusGameTests::heatBecomingRefinedMidBatchStillDegrades);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_HEAT_SAVE_CONVERSION =
            TEST_FUNCTIONS.register("incubation_apparatus_heat_save_conversion", () -> IncubationApparatusGameTests::heatStateSaveLoadAndOldSaveConversion);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_SIMPLE_PLANT_KILN =
            TEST_FUNCTIONS.register("incubation_apparatus_simple_plant_kiln", () -> IncubationApparatusGameTests::simplePlantIncubationFromKilnSalt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_SIMPLE_STONE_KILN =
            TEST_FUNCTIONS.register("incubation_apparatus_simple_stone_kiln", () -> IncubationApparatusGameTests::simpleStoneIncubationFromKilnSalt);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXTRACTION_ECONOMY =
            TEST_FUNCTIONS.register("extraction_economy_no_positive_loop", () -> ExtractionEconomyGameTests::economyNoPositiveLoop);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXTRACTION_RAW_IRON_E2E =
            TEST_FUNCTIONS.register("extraction_raw_iron_end_to_end", () -> ExtractionEconomyGameTests::rawIronEndToEndIncubation);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXTRACTION_NO_LEGACY_ONLY_RECIPES =
            TEST_FUNCTIONS.register("extraction_no_legacy_only_recipes", () -> ExtractionEconomyGameTests::noRecipeRequiresOnlyLegacyContent);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXTRACTION_CRYSTALLIZED_WATER_SALT =
            TEST_FUNCTIONS.register("extraction_crystallized_water_salt_not_above_crafting", () -> ExtractionEconomyGameTests::crystallizedWaterKilnSaltNotAboveCrafting);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXTRACTION_CRYSTALLIZED_LAVA_SALT =
            TEST_FUNCTIONS.register("extraction_crystallized_lava_salt_not_above_signature", () -> ExtractionEconomyGameTests::crystallizedLavaKilnSaltNotAboveSignature);

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> INC_CRYSTALLIZED_LAVA =
            TEST_FUNCTIONS.register("incubation_apparatus_crystallized_lava", () -> IncubationApparatusGameTests::crystallizedLavaSignatureResolvesAndProduces);

    private static void registerIncubationApparatusTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("incubation_apparatus"));
        // Large enough to enclose every block the incubation tests place (up to x=9, z=6), so all of them are
        // encased by barriers and their chunks are force-loaded and entity-accessible from the first tick.
        var structure = Theurgy.loc("incubation_apparatus_test");

        registerTest(event, INC_ASSEMBLY, environment, structure, 40, 0);
        registerTest(event, INC_MINIMAL_50, environment, structure, 100, 0);
        registerTest(event, INC_FULL_100, environment, structure, 100, 0);
        registerTest(event, INC_MOLD_75, environment, structure, 100, 0);
        registerTest(event, INC_DUPLICATE_ASPECT, environment, structure, 40, 0);
        registerTest(event, INC_DIAL_HIT, environment, structure, 40, 0);
        registerTest(event, INC_LOCK_CAP, environment, structure, 40, 0);
        registerTest(event, INC_SUBLIMATED, environment, structure, 40, 0);
        registerTest(event, INC_SAVE_LOAD, environment, structure, 40, 0);
        registerTest(event, INC_HUD_DIAG, environment, structure, 40, 0);
        registerTest(event, INC_REFINED_GATE, environment, structure, 40, 0);
        registerTest(event, INC_SUBLIMATED_REQS, environment, structure, 40, 0);
        registerTest(event, INC_PELICAN_75, environment, structure, 100, 0);
        registerTest(event, INC_RATIOS_ORDER, environment, structure, 40, 0);
        registerTest(event, INC_MID_BATCH_CHANGE, environment, structure, 40, 0);
        registerTest(event, INC_PARALLEL_TOWERS, environment, structure, 40, 0);
        registerTest(event, INC_STAGE_THROUGHPUT, environment, structure, 40, 0);
        registerTest(event, INC_FULL_COLLECTOR, environment, structure, 40, 0);
        registerTest(event, INC_SAVE_LOAD_REAL, environment, structure, 40, 0);
        registerTest(event, INC_INVALID_CONFIGS, environment, structure, 40, 0);
        registerTest(event, INC_REAL_INTERACTIONS, environment, structure, 40, 0);
        registerTest(event, INC_BREAKING_DROPS, environment, structure, 40, 0);
        registerTest(event, INC_GLASS_ONLY_ON_PEDESTAL, environment, structure, 40, 0);
        registerTest(event, INC_PEDESTAL_BREAK_DROPS_GLASS, environment, structure, 40, 0);
        registerTest(event, INC_NO_PROCESSING_WITHOUT_GLASS, environment, structure, 100, 0);
        registerTest(event, INC_JOB_SURVIVES_GLASS_REMOVAL, environment, structure, 100, 0);
        registerTest(event, INC_SHAPES, environment, structure, 40, 0);
        registerTest(event, INC_RELOAD_GLASS_CYCLE, environment, structure, 100, 0);
        registerTest(event, INC_BELLOWS_SPEED, environment, MotionTestSupport.MOTION_STRUCTURE, 100, 0);
        registerTest(event, INC_BREAK_MOLD, environment, structure, 40, 0);
        registerTest(event, INC_BREAK_PELICAN, environment, structure, 40, 0);
        registerTest(event, INC_BREAK_VESSEL, environment, structure, 40, 0);
        registerTest(event, INC_BREAK_MASTER, environment, structure, 100, 0);
        registerTest(event, INC_TOO_MANY_REGULATORS, environment, structure, 40, 0);
        registerTest(event, INC_REG_FIVE_SIDES, environment, structure, 40, 0);
        registerTest(event, INC_REG_SOLE_LINK, environment, structure, 40, 0);
        registerTest(event, INC_REG_ADJACENT, environment, structure, 40, 0);
        registerTest(event, INC_SULFUR_SPLIT, environment, structure, 40, 0);
        registerTest(event, INC_SIX_VESSELS, environment, structure, 40, 0);
        registerTest(event, INC_MISSING_VESSEL, environment, structure, 40, 0);
        registerTest(event, INC_SALT_SELECTOR, environment, structure, 40, 0);
        registerTest(event, INC_MERCURY_SELECTOR, environment, structure, 40, 0);
        registerTest(event, INC_REGULATOR_MESSAGES, environment, structure, 40, 0);
        registerTest(event, INC_MULTIPLE_VESSELS, environment, structure, 40, 0);
        registerTest(event, INC_RECIPE_SWITCH, environment, structure, 40, 0);
        registerTest(event, INC_NO_SALT_VESSEL, environment, structure, 40, 0);
        registerTest(event, INC_NO_MERCURY_VESSEL, environment, structure, 40, 0);
        registerTest(event, INC_OKLAB_MIX, environment, structure, 40, 0);
        registerTest(event, INC_PELICAN_COLOR, environment, structure, 40, 0);
        registerTest(event, INC_LEGACY_NBT, environment, structure, 40, 0);
        registerTest(event, INC_BOOK_TEXT, environment, structure, 40, 0);
        registerTest(event, INC_PELICAN_CLIENT, environment, structure, 260, 0);
        registerTest(event, INC_PELICAN_CUT_OFF, environment, structure, 40, 0);
        registerTest(event, INC_NON_MASTER_ACTIVE_STABLE, environment, structure, 40, 0);
        registerTest(event, INC_DISCONNECTED_INACTIVE, environment, structure, 40, 0);
        registerTest(event, INC_HEATER_REMOVED_INACTIVE, environment, structure, 40, 0);
        registerTest(event, INC_COLD_HEATER_INACTIVE, environment, structure, 40, 0);
        registerTest(event, INC_MOLD_CRUDE_87_5, environment, structure, 40, 0);
        registerTest(event, INC_MOLD_REFINED_100, environment, structure, 40, 0);
        registerTest(event, INC_TOTALS_3X, environment, structure, 40, 0);
        registerTest(event, INC_MOLD_CRUDE_NO_PELICAN, environment, structure, 40, 0);
        registerTest(event, INC_TOTALS_GOLD_4X, environment, structure, 40, 0);
        registerTest(event, INC_HEAT_DROP_DEGRADES, environment, structure, 40, 0);
        registerTest(event, INC_HEAT_LATE_REFINED, environment, structure, 40, 0);
        registerTest(event, INC_HEAT_SAVE_CONVERSION, environment, structure, 40, 0);
        registerTest(event, INC_SIMPLE_PLANT_KILN, environment, structure, 40, 0);
        registerTest(event, INC_SIMPLE_STONE_KILN, environment, structure, 40, 0);
        registerTest(event, EXTRACTION_ECONOMY, environment, structure, 40, 0);
        registerTest(event, EXTRACTION_RAW_IRON_E2E, environment, structure, 100, 0);
        registerTest(event, EXTRACTION_NO_LEGACY_ONLY_RECIPES, environment, structure, 100, 0);
        registerTest(event, EXTRACTION_CRYSTALLIZED_WATER_SALT, environment, structure, 40, 0);
        registerTest(event, EXTRACTION_CRYSTALLIZED_LAVA_SALT, environment, structure, 40, 0);
        registerTest(event, INC_CRYSTALLIZED_LAVA, environment, structure, 40, 0);
    }

    // --- Digestion Vessel ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_ALL_SIXTEEN_RATIOS =
            TEST_FUNCTIONS.register("digestion_vessel_all_sixteen_ratios", () -> DigestionVesselGameTests::allSixteenRatios);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_MULTI_HOP_REFUSED =
            TEST_FUNCTIONS.register("digestion_vessel_multi_hop_refused", () -> DigestionVesselGameTests::multiHopRefused);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_NO_TARGET =
            TEST_FUNCTIONS.register("digestion_vessel_no_target", () -> DigestionVesselGameTests::noTargetBlocks);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_COLD =
            TEST_FUNCTIONS.register("digestion_vessel_cold", () -> DigestionVesselGameTests::coldDoesNotStart);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_DRY =
            TEST_FUNCTIONS.register("digestion_vessel_dry", () -> DigestionVesselGameTests::dryDoesNotStart);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_MISSING_CRYSTALLIZER =
            TEST_FUNCTIONS.register("digestion_vessel_missing_crystallizer", () -> DigestionVesselGameTests::missingCrystallizerBlocksTier34);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_FULL_COLLECTOR =
            TEST_FUNCTIONS.register("digestion_vessel_full_collector", () -> DigestionVesselGameTests::fullCollectorBlocksStart);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_PAUSE_RESUME =
            TEST_FUNCTIONS.register("digestion_vessel_pause_resume", () -> DigestionVesselGameTests::pauseAndResumeOnHeatLoss);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_BREAK_DROPS =
            TEST_FUNCTIONS.register("digestion_vessel_break_drops", () -> DigestionVesselGameTests::breakDropsContents);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_SAVE_LOAD =
            TEST_FUNCTIONS.register("digestion_vessel_save_load", () -> DigestionVesselGameTests::saveLoadMidJob);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_PARALLEL_TOWERS =
            TEST_FUNCTIONS.register("digestion_vessel_parallel_towers", () -> DigestionVesselGameTests::parallelTowers);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_BOILER_UNCHANGED =
            TEST_FUNCTIONS.register("digestion_vessel_boiler_unchanged", () -> DigestionVesselGameTests::boilerElsewhereUnchanged);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_LOWER_TOWER_TARGET =
            TEST_FUNCTIONS.register("digestion_vessel_lower_tower_target", () -> DigestionVesselGameTests::lowerTowerKeepsTargetAndClear);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_E2E_CONVERSIONS =
            TEST_FUNCTIONS.register("digestion_vessel_e2e_conversions", () -> DigestionVesselGameTests::endToEndConversions);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_TIER12_SKIPS_CRYST =
            TEST_FUNCTIONS.register("digestion_vessel_tier12_skips_crystallizer", () -> DigestionVesselGameTests::tier12SkipsCrystallizer);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_BREAK_VESSEL_CIRC =
            TEST_FUNCTIONS.register("digestion_vessel_break_vessel_circ", () -> DigestionVesselGameTests::breakVesselDuringCirculation);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_BREAK_PELICAN_CIRC =
            TEST_FUNCTIONS.register("digestion_vessel_break_pelican_circ", () -> DigestionVesselGameTests::breakPelicanDuringCirculation);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_SAVE_LOAD_CIRC_CRYST =
            TEST_FUNCTIONS.register("digestion_vessel_save_load_circ_cryst", () -> DigestionVesselGameTests::saveLoadCircAndCryst);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_TWO_FINISHED_BACKPRESSURE =
            TEST_FUNCTIONS.register("digestion_vessel_two_finished_backpressure", () -> DigestionVesselGameTests::twoFinishedJobsCollectorBackpressure);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_NON_MASTER_ACTIVE_STABLE =
            TEST_FUNCTIONS.register("digestion_vessel_non_master_active_stable", () -> DigestionVesselGameTests::nonMasterActiveStable);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_DISCONNECTED_INACTIVE =
            TEST_FUNCTIONS.register("digestion_vessel_disconnected_non_master_inactive", () -> DigestionVesselGameTests::disconnectedNonMasterGoesInactive);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_PREVIEW_VALID =
            TEST_FUNCTIONS.register("digestion_vessel_preview_layout_valid", () -> DigestionVesselGameTests::previewLayoutValidAndWaterBathHud);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_TARGET_CYCLING =
            TEST_FUNCTIONS.register("digestion_vessel_target_cycling", () -> DigestionVesselGameTests::targetCyclingAndFrontSaltInsert);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> DIG_TARGET_HUD =
            TEST_FUNCTIONS.register("digestion_vessel_target_hud", () -> DigestionVesselGameTests::targetSaltAlwaysInHud);

    private static void registerDigestionVesselTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("digestion_vessel"));
        var structure = Theurgy.loc("sal_ammoniac_tank_test");

        registerTest(event, DIG_ALL_SIXTEEN_RATIOS, environment, structure, 40, 0);
        registerTest(event, DIG_MULTI_HOP_REFUSED, environment, structure, 40, 0);
        registerTest(event, DIG_NO_TARGET, environment, structure, 40, 0);
        registerTest(event, DIG_COLD, environment, structure, 40, 0);
        registerTest(event, DIG_DRY, environment, structure, 40, 0);
        registerTest(event, DIG_MISSING_CRYSTALLIZER, environment, structure, 40, 0);
        registerTest(event, DIG_FULL_COLLECTOR, environment, structure, 40, 0);
        registerTest(event, DIG_PAUSE_RESUME, environment, structure, 100, 0);
        registerTest(event, DIG_BREAK_DROPS, environment, structure, 40, 0);
        registerTest(event, DIG_SAVE_LOAD, environment, structure, 40, 0);
        registerTest(event, DIG_PARALLEL_TOWERS, environment, structure, 40, 0);
        registerTest(event, DIG_BOILER_UNCHANGED, environment, structure, 40, 0);
        registerTest(event, DIG_LOWER_TOWER_TARGET, environment, structure, 40, 0);
        registerTest(event, DIG_E2E_CONVERSIONS, environment, structure, 40, 0);
        registerTest(event, DIG_TIER12_SKIPS_CRYST, environment, structure, 40, 0);
        registerTest(event, DIG_BREAK_VESSEL_CIRC, environment, structure, 40, 0);
        registerTest(event, DIG_BREAK_PELICAN_CIRC, environment, structure, 40, 0);
        registerTest(event, DIG_SAVE_LOAD_CIRC_CRYST, environment, structure, 40, 0);
        registerTest(event, DIG_TWO_FINISHED_BACKPRESSURE, environment, structure, 40, 0);
        registerTest(event, DIG_NON_MASTER_ACTIVE_STABLE, environment, structure, 40, 0);
        registerTest(event, DIG_DISCONNECTED_INACTIVE, environment, structure, 40, 0);
        registerTest(event, DIG_PREVIEW_VALID, environment, structure, 40, 0);
        registerTest(event, DIG_TARGET_CYCLING, environment, structure, 40, 0);
        registerTest(event, DIG_TARGET_HUD, environment, structure, 40, 0);
    }

    // --- Fermenter ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_ALL_RECIPES_RESOLVE =
            TEST_FUNCTIONS.register("fermenter_all_recipes_resolve", () -> FermenterGameTests::allRecipesResolve);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_END_TO_END =
            TEST_FUNCTIONS.register("fermenter_end_to_end", () -> FermenterGameTests::endToEndRun);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_YIELD_COMPARISON =
            TEST_FUNCTIONS.register("fermenter_yield_comparison", () -> FermenterGameTests::yieldComparisonAgainstDirect);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_NO_SELF_MULT =
            TEST_FUNCTIONS.register("fermenter_no_self_multiplication", () -> FermenterGameTests::noSelfMultiplication);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_NO_MOTION =
            TEST_FUNCTIONS.register("fermenter_no_motion", () -> FermenterGameTests::noMotionBlocked);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_MOTION_LOST_GRIND =
            TEST_FUNCTIONS.register("fermenter_motion_lost_grinding", () -> FermenterGameTests::motionLostDuringGrinding);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_MOTION_LOST_FERMENT =
            TEST_FUNCTIONS.register("fermenter_motion_lost_fermenting", () -> FermenterGameTests::motionLostDuringFermenting);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_DRY =
            TEST_FUNCTIONS.register("fermenter_dry", () -> FermenterGameTests::dryBlocked);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_FULL_COLLECTOR =
            TEST_FUNCTIONS.register("fermenter_full_collector", () -> FermenterGameTests::fullCollectorBlocked);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_TWO_FINISHED =
            TEST_FUNCTIONS.register("fermenter_two_finished_space_for_one", () -> FermenterGameTests::twoFinishedJobsSpaceForOne);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_BREAK_FERMENTER =
            TEST_FUNCTIONS.register("fermenter_break_fermenter_mid_job", () -> FermenterGameTests::breakFermenterMidJob);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_BREAK_GRINDER =
            TEST_FUNCTIONS.register("fermenter_break_grinder_mid_job", () -> FermenterGameTests::breakGrinderMidJob);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_SAVE_LOAD =
            TEST_FUNCTIONS.register("fermenter_save_load_each_stage", () -> FermenterGameTests::saveLoadEachStage);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_PARALLEL =
            TEST_FUNCTIONS.register("fermenter_parallel_fermenters", () -> FermenterGameTests::parallelFermenters);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_LOWER_MASTER =
            TEST_FUNCTIONS.register("fermenter_lower_master_handover", () -> FermenterGameTests::lowerPositionMasterHandover);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_UNKNOWN_REFUSED =
            TEST_FUNCTIONS.register("fermenter_unknown_item_refused", () -> FermenterGameTests::unknownItemRefused);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_RIGHT_CLICK =
            TEST_FUNCTIONS.register("fermenter_right_click_insert_retrieve", () -> FermenterGameTests::rightClickInsertAndRetrieve);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_NON_MASTER_ACTIVE_STABLE =
            TEST_FUNCTIONS.register("fermenter_non_master_active_stable", () -> FermenterGameTests::nonMasterActiveStable);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_DISCONNECTED_INACTIVE =
            TEST_FUNCTIONS.register("fermenter_disconnected_non_master_inactive", () -> FermenterGameTests::disconnectedNonMasterGoesInactive);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_CRAFTED_RATIOS =
            TEST_FUNCTIONS.register("fermenter_crafted_ratios_no_gain", () -> FermenterGameTests::craftedRatiosNoGain);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_BATCHED_E2E =
            TEST_FUNCTIONS.register("fermenter_batched_planks_cookies", () -> FermenterGameTests::batchedPlanksAndCookiesEndToEnd);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_PARTIAL_PLANKS =
            TEST_FUNCTIONS.register("fermenter_partial_planks_blocked", () -> FermenterGameTests::partialPlanksBlockedAndRetrievable);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> FERM_PREVIEW_VALID =
            TEST_FUNCTIONS.register("fermenter_preview_layout_valid", () -> FermenterGameTests::previewLayoutValid);

    private static void registerFermenterTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("fermenter"));
        var structure = Theurgy.loc("motion_belt_test");

        registerTest(event, FERM_ALL_RECIPES_RESOLVE, environment, structure, 40, 0);
        registerTest(event, FERM_END_TO_END, environment, structure, 40, 0);
        registerTest(event, FERM_YIELD_COMPARISON, environment, structure, 40, 0);
        registerTest(event, FERM_NO_SELF_MULT, environment, structure, 40, 0);
        registerTest(event, FERM_NO_MOTION, environment, structure, 40, 0);
        registerTest(event, FERM_MOTION_LOST_GRIND, environment, structure, 40, 0);
        registerTest(event, FERM_MOTION_LOST_FERMENT, environment, structure, 40, 0);
        registerTest(event, FERM_DRY, environment, structure, 40, 0);
        registerTest(event, FERM_FULL_COLLECTOR, environment, structure, 40, 0);
        registerTest(event, FERM_TWO_FINISHED, environment, structure, 40, 0);
        registerTest(event, FERM_BREAK_FERMENTER, environment, structure, 40, 0);
        registerTest(event, FERM_BREAK_GRINDER, environment, structure, 40, 0);
        registerTest(event, FERM_SAVE_LOAD, environment, structure, 40, 0);
        registerTest(event, FERM_PARALLEL, environment, structure, 40, 0);
        registerTest(event, FERM_LOWER_MASTER, environment, structure, 40, 0);
        registerTest(event, FERM_UNKNOWN_REFUSED, environment, structure, 40, 0);
        registerTest(event, FERM_RIGHT_CLICK, environment, structure, 40, 0);
        registerTest(event, FERM_NON_MASTER_ACTIVE_STABLE, environment, structure, 40, 0);
        registerTest(event, FERM_DISCONNECTED_INACTIVE, environment, structure, 40, 0);
        registerTest(event, FERM_CRAFTED_RATIOS, environment, structure, 40, 0);
        registerTest(event, FERM_BATCHED_E2E, environment, structure, 40, 0);
        registerTest(event, FERM_PARTIAL_PLANKS, environment, structure, 40, 0);
        registerTest(event, FERM_PREVIEW_VALID, environment, structure, 40, 0);
    }

    // --- Poly mesh geometry ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> MESH_GEOMETRY_CLOSED_OUTWARD =
            TEST_FUNCTIONS.register("mesh_geometry_closed_outward", () -> PolyMeshGameTests::closedWoundOutwardAndBaked);

    private static void registerMeshGeometryTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("mesh_geometry"));
        var structure = Theurgy.loc("reformation_pedestal_test");
        registerTest(event, MESH_GEOMETRY_CLOSED_OUTWARD, environment, structure, 20, 0);
    }

    private static void registerExcitationCoilTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("excitation_coil"));
        var structure = Theurgy.loc("motion_belt_test");

        registerTest(event, EC_MINIMAL, environment, structure, 60, 0);
        registerTest(event, EC_CRUDE, environment, structure, 100, 0);
        registerTest(event, EC_RATE, environment, structure, 500, 0);
        registerTest(event, EC_NO_LEGACY_CRAFTING, environment, structure, 40, 0);
        registerTest(event, EC_GRINDER, environment, structure, 200, 0);
        registerTest(event, EC_PARALLEL, environment, structure, 80, 0);
        registerTest(event, EC_BANK_FULL, environment, structure, 120, 0);
        registerTest(event, EC_BREAK, environment, structure, 120, 0);
        registerTest(event, EC_BREAK_BEFORE_FLUX, environment, structure, 80, 0);
        registerTest(event, EC_DISABLED, environment, structure, 120, 0);
        registerTest(event, EC_SAVE_LOAD, environment, structure, 80, 0);
        registerTest(event, EC_HOPPER, environment, structure, 80, 0);
        registerTest(event, EC_REDSTONE, environment, structure, 120, 0);
        registerTest(event, EC_PREVIEW, environment, structure, 80, 0);
        registerTest(event, EC_GEOMETRY, environment, structure, 40, 0);
        registerTest(event, EC_END_TO_END, environment, structure, 500, 0);
    }

    // --- Exaltation Apparatus ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_RECIPES =
            TEST_FUNCTIONS.register("exaltation_recipes", () -> ExaltationGameTests::recipesAreMonotonic);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_ASSEMBLY =
            TEST_FUNCTIONS.register("exaltation_assembly", () -> ExaltationGameTests::assemblyAndMissingParts);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_RECIPES_EXACT =
            TEST_FUNCTIONS.register("exaltation_recipes_exact", () -> ExaltationGameTests::bothRecipesExactAmounts);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_REFINED_GATE =
            TEST_FUNCTIONS.register("exaltation_refined_gate", () -> ExaltationGameTests::refinedHeatGate);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_SUBLIMATED_GATE =
            TEST_FUNCTIONS.register("exaltation_sublimated_gate", () -> ExaltationGameTests::sublimatedHeatGate);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_COLD_MOTION =
            TEST_FUNCTIONS.register("exaltation_cold_and_motion", () -> ExaltationGameTests::coldHeaterAndMissingMotion);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_PAUSE_RESUME =
            TEST_FUNCTIONS.register("exaltation_pause_resume", () -> ExaltationGameTests::pauseAndResume);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_FULL_COLLECTOR =
            TEST_FUNCTIONS.register("exaltation_full_collector", () -> ExaltationGameTests::fullCollectorStalls);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_BREAK_DROPS =
            TEST_FUNCTIONS.register("exaltation_break_drops", () -> ExaltationGameTests::breakMidJobDropsOnce);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_SAVE_LOAD =
            TEST_FUNCTIONS.register("exaltation_save_load", () -> ExaltationGameTests::saveReloadMidJob);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_PARALLEL =
            TEST_FUNCTIONS.register("exaltation_parallel_towers", () -> ExaltationGameTests::parallelTowers);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_NON_MASTER_ACTIVE =
            TEST_FUNCTIONS.register("exaltation_non_master_active_stable", () -> ExaltationGameTests::nonMasterActiveStable);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_PREVIEW =
            TEST_FUNCTIONS.register("exaltation_preview_layouts", () -> ExaltationGameTests::previewLayouts);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> EXALT_INTERACTIONS =
            TEST_FUNCTIONS.register("exaltation_interactions", () -> ExaltationGameTests::interactionsAndCapability);

    private static void registerExaltationTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("exaltation"));
        var structure = Theurgy.loc("motion_belt_test");

        registerTest(event, EXALT_RECIPES, environment, structure, 40, 0);
        registerTest(event, EXALT_ASSEMBLY, environment, structure, 40, 0);
        registerTest(event, EXALT_RECIPES_EXACT, environment, structure, 40, 0);
        registerTest(event, EXALT_REFINED_GATE, environment, structure, 40, 0);
        registerTest(event, EXALT_SUBLIMATED_GATE, environment, structure, 40, 0);
        registerTest(event, EXALT_COLD_MOTION, environment, structure, 40, 0);
        registerTest(event, EXALT_PAUSE_RESUME, environment, structure, 40, 0);
        registerTest(event, EXALT_FULL_COLLECTOR, environment, structure, 40, 0);
        registerTest(event, EXALT_BREAK_DROPS, environment, structure, 40, 0);
        registerTest(event, EXALT_SAVE_LOAD, environment, structure, 40, 0);
        registerTest(event, EXALT_PARALLEL, environment, structure, 40, 0);
        registerTest(event, EXALT_NON_MASTER_ACTIVE, environment, structure, 40, 0);
        registerTest(event, EXALT_PREVIEW, environment, structure, 40, 0);
        registerTest(event, EXALT_INTERACTIONS, environment, structure, 40, 0);
    }

    // --- Reformation Still Apparatus ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_RECIPES =
            TEST_FUNCTIONS.register("reformation_still_recipes", () -> ReformationStillGameTests::recipesCoverAllPairs);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_ASSEMBLY =
            TEST_FUNCTIONS.register("reformation_still_assembly", () -> ReformationStillGameTests::assemblyAndMissingParts);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_PLACEMENT =
            TEST_FUNCTIONS.register("reformation_still_placement", () -> ReformationStillGameTests::placementOnlyOnCoil);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_ALL_PAIRS =
            TEST_FUNCTIONS.register("reformation_still_all_pairs", () -> ReformationStillGameTests::allThirtyPairsAndRatios);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_SAME_ASPECT =
            TEST_FUNCTIONS.register("reformation_still_same_aspect", () -> ReformationStillGameTests::sameAspectRefused);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_NO_TARGET =
            TEST_FUNCTIONS.register("reformation_still_no_target", () -> ReformationStillGameTests::noTargetBlocks);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_FLUX_PAUSE =
            TEST_FUNCTIONS.register("reformation_still_flux_pause", () -> ReformationStillGameTests::noFluxPausesAndResumes);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_TARGET_FIXED =
            TEST_FUNCTIONS.register("reformation_still_target_fixed", () -> ReformationStillGameTests::targetFixedWhenChangedMidJob);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_COLLECTOR =
            TEST_FUNCTIONS.register("reformation_still_collector", () -> ReformationStillGameTests::collectorFullStalls);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_BREAK_STILL =
            TEST_FUNCTIONS.register("reformation_still_break_still", () -> ReformationStillGameTests::breakStillDropsOnce);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_BREAK_COIL =
            TEST_FUNCTIONS.register("reformation_still_break_coil", () -> ReformationStillGameTests::breakCoilDropsOnce);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_SAVE_LOAD =
            TEST_FUNCTIONS.register("reformation_still_save_load", () -> ReformationStillGameTests::saveReloadKeepsTargetAndJob);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_PARALLEL =
            TEST_FUNCTIONS.register("reformation_still_parallel", () -> ReformationStillGameTests::parallelStills);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_NON_MASTER =
            TEST_FUNCTIONS.register("reformation_still_non_master", () -> ReformationStillGameTests::nonMasterActiveStable);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_UNCHANGED =
            TEST_FUNCTIONS.register("reformation_still_unchanged", () -> ReformationStillGameTests::crystallizerAndCoilUnchangedElsewhere);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_INTERACTIONS =
            TEST_FUNCTIONS.register("reformation_still_interactions", () -> ReformationStillGameTests::crystallizerTargetAndStillInteractions);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> REFORM_STILL_PREVIEW =
            TEST_FUNCTIONS.register("reformation_still_preview", () -> ReformationStillGameTests::previewLayoutAndHudDiagnostics);

    private static void registerReformationStillTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("reformation_still"));
        var structure = Theurgy.loc("incubation_apparatus_test");

        registerTest(event, REFORM_STILL_RECIPES, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_ASSEMBLY, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_PLACEMENT, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_ALL_PAIRS, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_SAME_ASPECT, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_NO_TARGET, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_FLUX_PAUSE, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_TARGET_FIXED, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_COLLECTOR, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_BREAK_STILL, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_BREAK_COIL, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_SAVE_LOAD, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_PARALLEL, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_NON_MASTER, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_UNCHANGED, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_INTERACTIONS, environment, structure, 40, 0);
        registerTest(event, REFORM_STILL_PREVIEW, environment, structure, 40, 0);
    }

    private static void registerDivinationRodTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("divination_rod"));
        var structure = Theurgy.loc("reformation_pedestal_test");

        registerTest(event, DR_CRAFT_T1, environment, structure, 40, 0);
        registerTest(event, DR_SULFUR_ATTUNED_RECIPES_REMOVED, environment, structure, 40, 0);
    }

    private static void registerDivinationCradleTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("divination_cradle"));
        var structure = Theurgy.loc("incubation_apparatus_test");

        registerTest(event, DC_ATTUNES_TAG, environment, structure, 40, 0);
        registerTest(event, DC_ATTUNES_BLOCK, environment, structure, 40, 0);
        registerTest(event, DC_CONSUMES_NOTHING, environment, structure, 40, 0);
        registerTest(event, DC_MISSING_MATERIAL, environment, structure, 40, 0);
        registerTest(event, DC_NOTHING_TO_FIND, environment, structure, 40, 0);
        registerTest(event, DC_UNKNOWN_SIGNATURE, environment, structure, 40, 0);
        registerTest(event, DC_TIER_GATE, environment, structure, 40, 0);
        registerTest(event, DC_NON_ATTUNABLE_ROD, environment, structure, 40, 0);
        registerTest(event, DC_SIGNATURE_CHANGE, environment, structure, 40, 0);
        registerTest(event, DC_CANCEL_DURING_RESONANCE, environment, structure, 40, 0);
        registerTest(event, DC_CANCEL_RESTARTS, environment, structure, 40, 0);
        registerTest(event, DC_BREAK_DROPS_ROD, environment, structure, 40, 0);
        registerTest(event, DC_SAVE_LOAD_RESONANCE, environment, structure, 40, 0);
        registerTest(event, DC_LAMPS_AND_KNOBS, environment, structure, 40, 0);
        registerTest(event, DC_HAND_INSERT_EXTRACT, environment, structure, 40, 0);
        registerTest(event, DC_MIXED_MACHINES, environment, structure, 40, 0);
        registerTest(event, DC_SHARED_PARTS_INCUBATOR, environment, structure, 40, 0);
        registerTest(event, DC_ATTUNED_ROD_SCANS, environment, structure, 40, 0);
    }

    // --- Block Break Properties ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BLOCK_BREAK_PROPERTIES =
            TEST_FUNCTIONS.register("block_break_properties_functional_blocks",
                    () -> BlockBreakPropertiesGameTests::functionalBlocksUseSharedBreakProperties);

    private static void registerBlockBreakPropertiesTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("block_break_properties"));
        var structure = Theurgy.loc("reformation_pedestal_test");

        registerTest(event, BLOCK_BREAK_PROPERTIES, environment, structure, 20, 0);
    }

    // --- Tank ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TANK_BY_HAND_WATER_LAVA =
            TEST_FUNCTIONS.register("tank_by_hand_water_and_lava", () -> TankGameTests::byHandLiquefiesWaterAndLava);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TANK_CREATIVE =
            TEST_FUNCTIONS.register("tank_creative_does_not_consume_item", () -> TankGameTests::creativeDoesNotConsumeItem);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TANK_NOT_ENOUGH_ROOM =
            TEST_FUNCTIONS.register("tank_rejects_not_enough_room", () -> TankGameTests::rejectsWhenNotEnoughRoom);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TANK_OTHER_FLUID =
            TEST_FUNCTIONS.register("tank_rejects_other_fluid_and_accepts_same", () -> TankGameTests::rejectsOtherFluidAndAcceptsSameFluid);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TANK_HOPPER =
            TEST_FUNCTIONS.register("tank_hopper_insertion_and_any_side", () -> TankGameTests::hopperInsertionAndAnySide);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TANK_TRANSACTIONS =
            TEST_FUNCTIONS.register("tank_simulated_and_aborted_inserts", () -> TankGameTests::simulatedAndAbortedInsertsChangeNothing);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TANK_FLUID_EXTRACTION =
            TEST_FUNCTIONS.register("tank_fluid_extraction_and_no_item_extraction", () -> TankGameTests::fluidCapabilityExtractionAndNoItemExtraction);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TANK_ROUND_TRIP =
            TEST_FUNCTIONS.register("tank_round_trip_bucket_crystal_bucket", () -> TankGameTests::roundTripBucketToCrystalToBucket);

    private static void registerTankTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("tank"));
        var structure = Theurgy.loc("motion_belt_test");

        registerTest(event, TANK_BY_HAND_WATER_LAVA, environment, structure, 40, 0);
        registerTest(event, TANK_CREATIVE, environment, structure, 40, 0);
        registerTest(event, TANK_NOT_ENOUGH_ROOM, environment, structure, 40, 0);
        registerTest(event, TANK_OTHER_FLUID, environment, structure, 40, 0);
        registerTest(event, TANK_HOPPER, environment, structure, 80, 0);
        registerTest(event, TANK_TRANSACTIONS, environment, structure, 40, 0);
        registerTest(event, TANK_FLUID_EXTRACTION, environment, structure, 40, 0);
        registerTest(event, TANK_ROUND_TRIP, environment, structure, 40, 0);
    }

    // --- Crucible & Hand Crank ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_RAW_ORE_150 =
            TEST_FUNCTIONS.register("crucible_raw_ore_150_yield",
                    () -> CrucibleGameTests::crucibleRefinesRawOreAt150Yield);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_HEAT_SOURCES =
            TEST_FUNCTIONS.register("crucible_all_heat_sources_same_speed",
                    () -> CrucibleGameTests::crucibleAllHeatSourcesSameSpeed);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_BRASS_ALLOY =
            TEST_FUNCTIONS.register("crucible_alloys_brass_no_crafting",
                    () -> CrucibleGameTests::crucibleAlloysBrassAndNoCraftingRecipe);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_REJECTS_STONE =
            TEST_FUNCTIONS.register("crucible_rejects_stone",
                    () -> CrucibleGameTests::crucibleRejectsStone);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_GRINDER_CRANK_200 =
            TEST_FUNCTIONS.register("crucible_grinder_hand_crank_200_yield",
                    () -> CrucibleGameTests::cruciblePlusGrinderAndHandCrankYields200);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRANK_WEIGHT_ONLY_WHILE_GRINDING =
            TEST_FUNCTIONS.register("hand_crank_weight_only_drops_while_grinding",
                    () -> CrucibleGameTests::handCrankWeightOnlyDropsWhileGrinding);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_GRINDER_BELT_ENGINE =
            TEST_FUNCTIONS.register("crucible_grinder_works_with_belt_engine",
                    () -> CrucibleGameTests::cruciblePlusGrinderWorksWithBeltEngine);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_CRANK_SAVE_LOAD =
            TEST_FUNCTIONS.register("crucible_and_crank_save_load",
                    () -> CrucibleGameTests::crucibleAndCrankSaveLoad);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_CRANK_HUD =
            TEST_FUNCTIONS.register("crucible_and_crank_hud_snapshots",
                    () -> CrucibleGameTests::crucibleAndCrankHudSnapshots);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_STANDALONE_WITHOUT_PIPE =
            TEST_FUNCTIONS.register("crucible_standalone_without_pipe",
                    () -> CrucibleGameTests::crucibleWorksStandaloneWithoutPipe);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> GRINDER_ON_TOP_WITHOUT_PIPE_NO_BONUS =
            TEST_FUNCTIONS.register("grinder_on_top_without_pipe_no_bonus",
                    () -> CrucibleGameTests::grinderOnTopWithoutPipeGivesNoBonus);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_UNPOWERED_GRINDER_WAITS =
            TEST_FUNCTIONS.register("crucible_piped_grinder_without_power_waits",
                    () -> CrucibleGameTests::cruciblePipedGrinderWithoutPowerWaitsAndKeepsItems);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> BREAKING_PIPE_RETURNS_STANDALONE =
            TEST_FUNCTIONS.register("breaking_pipe_returns_crucible_to_standalone",
                    () -> CrucibleGameTests::breakingPipeReturnsCrucibleToStandaloneWithoutItemLoss);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_DIRECT_WAITS_FOR_POWER_200 =
            TEST_FUNCTIONS.register("crucible_direct_input_waits_for_unpowered_grinder_200",
                    () -> CrucibleGameTests::crucibleDirectInputWaitsForUnpoweredGrinderThenYields200);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_ALLOY_AND_BUFFER_WHILE_ORE_WAITS =
            TEST_FUNCTIONS.register("crucible_alloy_and_buffer_while_ore_waits",
                    () -> CrucibleGameTests::crucibleAlloyAndBufferedGroundProceedWhileOreWaits);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_WAIT_NO_DRAIN_WHEN_BUFFER_FULL =
            TEST_FUNCTIONS.register("crucible_waiting_buffer_full_does_not_drain_crank",
                    () -> CrucibleGameTests::crucibleWaitingDoesNotDrainCrankWhenGroundBufferFull);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_REMOVE_NETWORK_WHILE_WAITING_150 =
            TEST_FUNCTIONS.register("crucible_remove_network_while_waiting_150",
                    () -> CrucibleGameTests::crucibleRemovingNetworkWhileWaitingFallsBackTo150);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_REMOVE_NETWORK_MID_GRIND_150 =
            TEST_FUNCTIONS.register("crucible_remove_network_mid_grind_150",
                    () -> CrucibleGameTests::crucibleRemovingNetworkMidGrindFallsBackTo150);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_NOT_LOADED_KEEPS_WAITING =
            TEST_FUNCTIONS.register("crucible_not_loaded_scan_keeps_waiting_grinder",
                    () -> CrucibleGameTests::crucibleNotLoadedScanKeepsWaitingForGrinder);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_HOPPER_FEED_FAIRNESS =
            TEST_FUNCTIONS.register("crucible_waiting_get_turn_with_hopper_feeding_grinder",
                    () -> CrucibleGameTests::crucibleWaitingCruciblesGetTurnWithHopperFeedingGrinder);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_CRANK_RUNS_OUT_MID_GRIND =
            TEST_FUNCTIONS.register("crucible_crank_runs_out_mid_grind_no_loss",
                    () -> CrucibleGameTests::crucibleCrankRunsOutMidGrindNoLossOrDuplication);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> HAND_CRANK_DRIVES_PUMP_DIRECTLY =
            TEST_FUNCTIONS.register("hand_crank_drives_pump_directly",
                    () -> CrucibleGameTests::handCrankDrivesPumpDirectly);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> HAND_CRANK_DRIVES_PUMP_BELT =
            TEST_FUNCTIONS.register("hand_crank_drives_pump_through_pulley_and_belt",
                    () -> CrucibleGameTests::handCrankDrivesPumpThroughPulleyAndBelt);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> HAND_CRANK_AFTER_ENGINE =
            TEST_FUNCTIONS.register("hand_crank_used_after_fuel_engine",
                    () -> CrucibleGameTests::handCrankIsUsedAfterFuelEngineInSameGroup);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> HAND_CRANK_SIXTY_SECONDS_ONE_GRINDER =
            TEST_FUNCTIONS.register("hand_crank_lasts_sixty_seconds_one_grinder",
                    () -> CrucibleGameTests::handCrankLastsSixtySecondsForOneGrinder);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> HAND_CRANK_HALF_TWO_CRUCIBLES =
            TEST_FUNCTIONS.register("hand_crank_lasts_about_half_two_crucibles",
                    () -> CrucibleGameTests::handCrankLastsAboutHalfForTwoCrucibles);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> TWO_CRUCIBLES_SHARE_GRINDER_FAIRLY =
            TEST_FUNCTIONS.register("two_crucibles_share_one_grinder_fairly",
                    () -> CrucibleGameTests::twoCruciblesShareOneGrinderFairly);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_YIELD_TABLE_AND_CHEAP_SULFUR =
            TEST_FUNCTIONS.register("crucible_proper_setup_yield_and_cheap_sulfur",
                    () -> CrucibleGameTests::properSetupYieldTableAndCheapSulfur);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_MACHINES_REQUIRE_ALCHEMICAL_BRASS =
            TEST_FUNCTIONS.register("crucible_machines_require_alchemical_brass",
                    () -> CrucibleGameTests::machineRecipesRequireTheurgyAlchemicalBrass);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_AID_YIELDS =
            TEST_FUNCTIONS.register("crucible_aid_yields_stack",
                    () -> CrucibleGameTests::crucibleAidYieldsStackOnGroundOre);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_AIDS_UNGROUND_AND_BRASS =
            TEST_FUNCTIONS.register("crucible_aids_do_not_affect_unground_or_brass",
                    () -> CrucibleGameTests::crucibleAidsDoNotAffectUngroundOreOrBrass);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_AID_RUNS_OUT =
            TEST_FUNCTIONS.register("crucible_aid_runs_out_mid_series",
                    () -> CrucibleGameTests::crucibleAidRunsOutMidSeries);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_AID_STORAGE =
            TEST_FUNCTIONS.register("crucible_aid_storage_hand_and_automation",
                    () -> CrucibleGameTests::crucibleAidStorageHandAndAutomation);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_AIDS_SHARED_GRINDER =
            TEST_FUNCTIONS.register("crucible_aids_shared_grinder_two_crucibles",
                    () -> CrucibleGameTests::crucibleAidsSharedGrinderTwoCrucibles);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_LEFTOVERS =
            TEST_FUNCTIONS.register("crucible_leftovers_survive_break_and_place",
                    () -> CrucibleGameTests::crucibleLeftoversSurviveBreakAndPlace);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_AIDS_DROP =
            TEST_FUNCTIONS.register("crucible_aids_drop_on_break",
                    () -> CrucibleGameTests::crucibleAidsDropOnBreak);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_AIDS_SAVE_LOAD =
            TEST_FUNCTIONS.register("crucible_aids_save_load",
                    () -> CrucibleGameTests::crucibleAidsSaveLoad);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_AID_HUD =
            TEST_FUNCTIONS.register("crucible_aid_hud_stored_aids_and_yield",
                    () -> CrucibleGameTests::crucibleAidHudShowsStoredAidsAndYield);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_HEAT_LEVELS_ALONE =
            TEST_FUNCTIONS.register("crucible_heat_levels_alone",
                    () -> CrucibleGameTests::crucibleHeatLevelsAlone);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_GRINDER_BONUS_HEAT =
            TEST_FUNCTIONS.register("crucible_grinder_bonus_every_heat_level",
                    () -> CrucibleGameTests::crucibleGrinderBonusEveryHeatLevel);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_AID_YIELDS_HEAT =
            TEST_FUNCTIONS.register("crucible_aid_yields_by_heat_level",
                    () -> CrucibleGameTests::crucibleAidYieldsByHeatLevel);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_AIDS_USELESS =
            TEST_FUNCTIONS.register("crucible_aids_not_used_when_useless",
                    () -> CrucibleGameTests::crucibleAidsNotUsedWhenUseless);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_EXACT_TOTALS =
            TEST_FUNCTIONS.register("crucible_exact_totals_125_140_175",
                    () -> CrucibleGameTests::crucibleExactTotalsForHeat125_140_175);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_HEAT_DROP_GAIN =
            TEST_FUNCTIONS.register("crucible_heat_drop_and_gain_mid_smelt",
                    () -> CrucibleGameTests::crucibleHeatDropAndGainMidSmelt);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_FLUX_RUNS_OUT =
            TEST_FUNCTIONS.register("crucible_flux_runs_out_and_stops_spending",
                    () -> CrucibleGameTests::crucibleFluxRunsOutAndStopsSpending);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_ALLOY_UNAFFECTED =
            TEST_FUNCTIONS.register("crucible_alloy_unaffected_by_heat_and_flux",
                    () -> CrucibleGameTests::crucibleAlloyUnaffectedByHeatAndFlux);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_REFINED_MERCURY_IGNORED =
            TEST_FUNCTIONS.register("crucible_refined_mercury_vessel_ignored",
                    () -> CrucibleGameTests::crucibleRefinedMercuryVesselIgnored);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_OLD_SAVE =
            TEST_FUNCTIONS.register("crucible_old_save_stored_aids_and_running_job",
                    () -> CrucibleGameTests::crucibleOldSaveStoredAidsAndRunningJob);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> CRUCIBLE_HEATER_MULTIBLOCK =
            TEST_FUNCTIONS.register("crucible_heater_joins_multiblock",
                    () -> CrucibleGameTests::crucibleHeaterJoinsMultiblock);

    private static void registerCrucibleTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("crucible"));
        var structure = Theurgy.loc("motion_belt_test");

        registerTest(event, CRUCIBLE_RAW_ORE_150, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_HEAT_SOURCES, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_BRASS_ALLOY, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_REJECTS_STONE, environment, structure, 40, 0);
        registerTest(event, CRUCIBLE_GRINDER_CRANK_200, environment, structure, 700, 0);
        registerTest(event, CRANK_WEIGHT_ONLY_WHILE_GRINDING, environment, structure, 150, 0);
        registerTest(event, CRUCIBLE_GRINDER_BELT_ENGINE, environment, structure, 700, 0);
        registerTest(event, CRUCIBLE_CRANK_SAVE_LOAD, environment, structure, 60, 0);
        registerTest(event, CRUCIBLE_CRANK_HUD, environment, structure, 40, 0);
        registerTest(event, CRUCIBLE_STANDALONE_WITHOUT_PIPE, environment, structure, 100, 0);
        registerTest(event, GRINDER_ON_TOP_WITHOUT_PIPE_NO_BONUS, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_UNPOWERED_GRINDER_WAITS, environment, structure, 100, 0);
        registerTest(event, BREAKING_PIPE_RETURNS_STANDALONE, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_DIRECT_WAITS_FOR_POWER_200, environment, structure, 700, 0);
        registerTest(event, CRUCIBLE_ALLOY_AND_BUFFER_WHILE_ORE_WAITS, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_WAIT_NO_DRAIN_WHEN_BUFFER_FULL, environment, structure, 150, 0);
        registerTest(event, CRUCIBLE_REMOVE_NETWORK_WHILE_WAITING_150, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_REMOVE_NETWORK_MID_GRIND_150, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_NOT_LOADED_KEEPS_WAITING, environment, structure, 60, 0);
        registerTest(event, CRUCIBLE_HOPPER_FEED_FAIRNESS, environment, structure, 1200, 0);
        registerTest(event, CRUCIBLE_CRANK_RUNS_OUT_MID_GRIND, environment, structure, 800, 0);
        registerTest(event, HAND_CRANK_DRIVES_PUMP_DIRECTLY, environment, structure, 100, 0);
        registerTest(event, HAND_CRANK_DRIVES_PUMP_BELT, environment, structure, 100, 0);
        registerTest(event, HAND_CRANK_AFTER_ENGINE, environment, structure, 120, 0);
        registerTest(event, HAND_CRANK_SIXTY_SECONDS_ONE_GRINDER, environment, structure, 1300, 0);
        registerTest(event, HAND_CRANK_HALF_TWO_CRUCIBLES, environment, structure, 700, 0);
        registerTest(event, TWO_CRUCIBLES_SHARE_GRINDER_FAIRLY, environment, structure, 1000, 0);
        registerTest(event, CRUCIBLE_YIELD_TABLE_AND_CHEAP_SULFUR, environment, structure, 40, 0);
        registerTest(event, CRUCIBLE_MACHINES_REQUIRE_ALCHEMICAL_BRASS, environment, structure, 40, 0);
        registerTest(event, CRUCIBLE_AID_YIELDS, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_AIDS_UNGROUND_AND_BRASS, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_AID_RUNS_OUT, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_AID_STORAGE, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_AIDS_SHARED_GRINDER, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_LEFTOVERS, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_AIDS_DROP, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_AIDS_SAVE_LOAD, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_AID_HUD, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_HEAT_LEVELS_ALONE, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_GRINDER_BONUS_HEAT, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_AID_YIELDS_HEAT, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_AIDS_USELESS, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_EXACT_TOTALS, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_HEAT_DROP_GAIN, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_FLUX_RUNS_OUT, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_ALLOY_UNAFFECTED, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_REFINED_MERCURY_IGNORED, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_OLD_SAVE, environment, structure, 100, 0);
        registerTest(event, CRUCIBLE_HEATER_MULTIBLOCK, environment, structure, 100, 0);
    }

    // --- Axle ---

    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_BELT_BELT_X =
            TEST_FUNCTIONS.register("axle_belt_to_belt_one_x", () -> AxleGameTests::beltToBeltOneAxleX);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_BELT_BELT_Y =
            TEST_FUNCTIONS.register("axle_belt_to_belt_one_y", () -> AxleGameTests::beltToBeltOneAxleY);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_BELT_BELT_Z =
            TEST_FUNCTIONS.register("axle_belt_to_belt_one_z", () -> AxleGameTests::beltToBeltOneAxleZ);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_BELT_BELT_THREE_X =
            TEST_FUNCTIONS.register("axle_belt_to_belt_three_x", () -> AxleGameTests::beltToBeltThreeAxlesX);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_BELT_BELT_THREE_Y =
            TEST_FUNCTIONS.register("axle_belt_to_belt_three_y", () -> AxleGameTests::beltToBeltThreeAxlesY);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_BELT_BELT_THREE_Z =
            TEST_FUNCTIONS.register("axle_belt_to_belt_three_z", () -> AxleGameTests::beltToBeltThreeAxlesZ);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_REMOVE_MIDDLE =
            TEST_FUNCTIONS.register("axle_remove_middle_splits", () -> AxleGameTests::removingMiddleAxleSplitsLine);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_RIGHT_ANGLE =
            TEST_FUNCTIONS.register("axle_right_angle_no_connect", () -> AxleGameTests::rightAngleAxlesDoNotConnect);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_SIDE_BY_SIDE =
            TEST_FUNCTIONS.register("axle_side_by_side_no_connect", () -> AxleGameTests::sideBySideAxlesDoNotConnect);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_MACHINE_END =
            TEST_FUNCTIONS.register("axle_machine_at_end_no_connect", () -> AxleGameTests::machineAtEndWithoutPulleyDoesNotConnect);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_MACHINE_SUPPORT =
            TEST_FUNCTIONS.register("axle_machine_behind_holder_no_connect", () -> AxleGameTests::machineBehindHolderDoesNotConnect);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_GEARBOX =
            TEST_FUNCTIONS.register("axle_connects_through_gearbox", () -> AxleGameTests::connectsThroughGearbox);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_NO_CONSUMER =
            TEST_FUNCTIONS.register("axle_no_flow_without_consumer", () -> AxleGameTests::noFlowWithoutConsumer);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_TURN =
            TEST_FUNCTIONS.register("axle_turning_and_refusal", () -> AxleGameTests::turningTogglesAxisAndRefusesWithPulley);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_PULLEY_ENDS =
            TEST_FUNCTIONS.register("axle_pulley_only_at_ends_one_per_end", () -> AxleGameTests::pulleyOnlyAtEndsAndOnePerEnd);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_SAME_AXLE_BELT =
            TEST_FUNCTIONS.register("axle_belt_same_axle_refused", () -> AxleGameTests::beltBetweenPulleysOfSameAxleRefused);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_DROP_SUPPORT =
            TEST_FUNCTIONS.register("axle_break_support_drops_once", () -> AxleGameTests::breakingSupportDropsAxlePulleysAndBeltsOnce);
    public static final DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> AXLE_SAVE_LOAD =
            TEST_FUNCTIONS.register("axle_save_load_and_old_gearbox_saves", () -> AxleGameTests::saveLoadKeepsRelaysAndOldGearboxSavesLoad);

    private static void registerAxleTests(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(Theurgy.loc("axle"));
        var structure = MotionTestSupport.MOTION_STRUCTURE;

        registerTest(event, AXLE_BELT_BELT_X, environment, structure, 120, 0);
        registerTest(event, AXLE_BELT_BELT_Y, environment, structure, 120, 0);
        registerTest(event, AXLE_BELT_BELT_Z, environment, structure, 120, 0);
        registerTest(event, AXLE_BELT_BELT_THREE_X, environment, structure, 120, 0);
        registerTest(event, AXLE_BELT_BELT_THREE_Y, environment, structure, 120, 0);
        registerTest(event, AXLE_BELT_BELT_THREE_Z, environment, structure, 120, 0);
        registerTest(event, AXLE_REMOVE_MIDDLE, environment, structure, 160, 0);
        registerTest(event, AXLE_RIGHT_ANGLE, environment, structure, 120, 0);
        registerTest(event, AXLE_SIDE_BY_SIDE, environment, structure, 120, 0);
        registerTest(event, AXLE_MACHINE_END, environment, structure, 120, 0);
        registerTest(event, AXLE_MACHINE_SUPPORT, environment, structure, 120, 0);
        registerTest(event, AXLE_GEARBOX, environment, structure, 120, 0);
        registerTest(event, AXLE_NO_CONSUMER, environment, structure, 80, 0);
        registerTest(event, AXLE_TURN, environment, structure, 80, 0);
        registerTest(event, AXLE_PULLEY_ENDS, environment, structure, 80, 0);
        registerTest(event, AXLE_SAME_AXLE_BELT, environment, structure, 80, 0);
        registerTest(event, AXLE_DROP_SUPPORT, environment, structure, 100, 0);
        registerTest(event, AXLE_SAVE_LOAD, environment, structure, 80, 0);
    }

    private static void registerTest(
            RegisterGameTestsEvent event,
            DeferredHolder<Consumer<GameTestHelper>, Consumer<GameTestHelper>> test,
            Holder<TestEnvironmentDefinition<?>> environment,
            Identifier structure,
            int maxTicks,
            int setupTicks
    ) {
        var subject = environment.unwrapKey()
                .map(key -> key.identifier().getPath())
                .orElse("");
        if (!gameTestFilter.register(test.getId(), subject)) {
            return;
        }

        var testData = new TestData<>(environment, structure, maxTicks, setupTicks, true);
        event.registerTest(test.getId(), new FunctionGameTestInstance(test.getKey(), testData));
    }
}
