// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorBlock;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorSaltVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.incubator.IncubatorVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.recipe.IncubationRecipe;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.SaltRegistry;
import com.klikli_dev.theurgy.registry.SulfurRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;
import java.util.Optional;

import static com.klikli_dev.theurgy.gametest.MotionTestSupport.ensureBelt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.pulley;

/**
 * Tests for the incubator apparatus, its vessels and the heater below its towers.
 * <p>
 * The layout fits in a 4x4x4 area. Towers are an incubator on a heater. The vessels and the collector connect through
 * brass pipes around a hub pipe:
 * <pre>
 *   y=3: upper halves of the incubators at (0,3,0) and (0,3,2)
 *   y=2: incubator (0,2,2), pipe (0,2,1), incubator (0,2,0)
 *        hub pipe (1,2,2), salt vessel (1,2,1), sulfur vessel (1,2,3)
 *        mercury vessel (2,2,2), pipe (2,2,1), sulfur vessel (2,2,0), collector (3,2,1)
 *   y=1: heaters (0,1,2) and (0,1,0), bellows (1,1,2)
 * </pre>
 * The bellows test adds an engine branch: pipe (3,2,2), mercurial engine pedestal (3,2,3) facing south, engine (3,3,3).
 * The bellows join the network through their heater, the pedestal through its pipe.
 */
public class IncubatorGameTests {

    private static final BlockPos HEATER_POS = new BlockPos(0, 1, 2);
    private static final BlockPos INCUBATOR_POS = new BlockPos(0, 2, 2);
    private static final BlockPos INCUBATOR_UPPER_POS = new BlockPos(0, 3, 2);
    private static final BlockPos HUB_POS = new BlockPos(1, 2, 2);
    private static final BlockPos SALT_POS = new BlockPos(1, 2, 1);
    private static final BlockPos SULFUR_POS = new BlockPos(1, 2, 3);
    private static final BlockPos MERCURY_POS = new BlockPos(2, 2, 2);
    private static final BlockPos PIPE_TO_COLLECTOR_POS = new BlockPos(2, 2, 1);
    private static final BlockPos COLLECTOR_POS = new BlockPos(3, 2, 1);
    /**
     * A second sulfur vessel. It sorts first by position, so it is the first sulfur the machine looks at.
     */
    private static final BlockPos SECOND_SULFUR_POS = new BlockPos(2, 2, 0);

    private static final BlockPos SECOND_HEATER_POS = new BlockPos(0, 1, 0);
    private static final BlockPos SECOND_INCUBATOR_POS = new BlockPos(0, 2, 0);
    private static final BlockPos PIPE_TO_SECOND_INCUBATOR_POS = new BlockPos(0, 2, 1);

    private static final BlockPos BELLOWS_POS = new BlockPos(1, 1, 2);

    /**
     * The engine is a power plant of its own, away from the machine: its pedestal, the engine above it and a pulley on top.
     * It belts to the bellows' pulley on the bellows' underside.
     */
    private static final BlockPos PEDESTAL_POS = new BlockPos(7, 0, 1);
    private static final BlockPos ENGINE_POS = new BlockPos(7, 1, 1);
    private static final BlockPos ENGINE_PULLEY_POS = new BlockPos(6, 0, 1);
    private static final BlockPos BELLOWS_PULLEY_POS = new BlockPos(1, 1, 1);

    private static final String MISSING_ROLE = "theurgy.apparatus.diagnostic.missing_role";
    private static final String NO_FUEL_HUD = "theurgy.apparatus.hud.error.heater.no_fuel";
    private static final String NO_FUEL_DIAGNOSTIC = "theurgy.apparatus.kiln.blocked.no_fuel";
    private static final String VESSEL_EMPTY = "theurgy.apparatus.incubator.blocked.vessel_empty";
    private static final String NO_RECIPE = "theurgy.apparatus.incubator.blocked.no_recipe";
    private static final String COLLECTOR_FULL = "theurgy.apparatus.incubator.blocked.collector_full";
    private static final String NEEDS_PIPE = "theurgy.apparatus.hud.error.needs_pipe";

    /**
     * Builds the machine. With {@code secondTower}, a second incubator on its own heater joins the network.
     */
    private static void buildMachine(GameTestHelper helper, boolean secondTower) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        placeIncubator(helper, INCUBATOR_POS);
        helper.setBlock(HUB_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(SALT_POS, BlockRegistry.INCUBATOR_SALT_VESSEL.get());
        helper.setBlock(SULFUR_POS, BlockRegistry.INCUBATOR_SULFUR_VESSEL.get());
        helper.setBlock(MERCURY_POS, BlockRegistry.INCUBATOR_MERCURY_VESSEL.get());
        helper.setBlock(PIPE_TO_COLLECTOR_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(COLLECTOR_POS, BlockRegistry.COLLECTOR.get());
        helper.setBlock(SECOND_SULFUR_POS, BlockRegistry.INCUBATOR_SULFUR_VESSEL.get());
        if (secondTower) {
            helper.setBlock(SECOND_HEATER_POS, BlockRegistry.HEATER.get());
            placeIncubator(helper, SECOND_INCUBATOR_POS);
            helper.setBlock(PIPE_TO_SECOND_INCUBATOR_POS, BlockRegistry.BRASS_PIPE.get());
        }
    }

    /**
     * Places both halves of an incubator, as placement would. The lower half is the controller.
     */
    private static void placeIncubator(GameTestHelper helper, BlockPos lowerPos) {
        helper.setBlock(lowerPos, BlockRegistry.INCUBATOR.get().defaultBlockState());
        helper.setBlock(lowerPos.above(), BlockRegistry.INCUBATOR.get().defaultBlockState()
                .setValue(IncubatorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private static void buildEngine(GameTestHelper helper) {
        helper.setBlock(PEDESTAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
        pulley(helper, ENGINE_POS, Direction.WEST);
    }

    /**
     * Sets the engine's flux and belts it to the bellows, if the bellows are placed. Belts are only added once.
     */
    private static void fillEngineFlux(GameTestHelper helper, int flux) {
        helper.getBlockEntity(PEDESTAL_POS, MercurialEnginePedestalBlockEntity.class).mercuryFlux.set(flux);
        if (helper.getBlockState(BELLOWS_POS).is(BlockRegistry.BELLOWS.get())) {
            ensureBelt(helper, ENGINE_PULLEY_POS, BELLOWS_PULLEY_POS);
        }
    }

    private static void fuelHeater(GameTestHelper helper, BlockPos pos, int coal) {
        HeaterBlockEntity heater = helper.getBlockEntity(pos, HeaterBlockEntity.class);
        heater.fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, coal)), coal);
    }

    private static void setVessel(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        IncubatorVesselBlockEntity vessel = helper.getBlockEntity(pos, IncubatorVesselBlockEntity.class);
        vessel.inputInventory.set(0, ItemResource.of(stack), stack.getCount());
    }

    /**
     * Fills the mercury, salt and sulfur vessels with the ingredients of the bone recipe.
     */
    private static void fillBoneRecipe(GameTestHelper helper, int count) {
        setVessel(helper, MERCURY_POS, new ItemStack(ItemRegistry.MERCURY_SHARD.get(), count));
        setVessel(helper, SALT_POS, new ItemStack(SaltRegistry.CREATURE.get(), count));
        setVessel(helper, SULFUR_POS, new ItemStack(SulfurRegistry.BONE.get(), count));
    }

    private static void rescan(GameTestHelper helper, BlockPos pos) {
        helper.getBlockEntity(pos, IncubatorBlockEntity.class).rescan();
    }

    private static int recipeTime(GameTestHelper helper) {
        return IncubatorBlockEntity.findRecipe(helper.getLevel(),
                        new ItemStack(ItemRegistry.MERCURY_SHARD.get()),
                        new ItemStack(SaltRegistry.CREATURE.get()),
                        new ItemStack(SulfurRegistry.BONE.get()))
                .map(holder -> holder.value().time())
                .orElse(IncubationRecipe.DEFAULT_TIME);
    }

    private static int resultCount(GameTestHelper helper) {
        return IncubatorBlockEntity.findRecipe(helper.getLevel(),
                        new ItemStack(ItemRegistry.MERCURY_SHARD.get()),
                        new ItemStack(SaltRegistry.CREATURE.get()),
                        new ItemStack(SulfurRegistry.BONE.get()))
                .map(holder -> holder.value().getResultItem(helper.getLevel().registryAccess()).getCount())
                .orElse(1);
    }

    private static int collectedCount(GameTestHelper helper) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        int total = 0;
        for (int i = 0; i < collector.output.size(); i++) {
            total += ItemUtil.getStack(collector.output, i).getCount();
        }
        return total;
    }

    private static int collectedCount(GameTestHelper helper, Item item) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        int total = 0;
        for (int i = 0; i < collector.output.size(); i++) {
            ItemStack stack = ItemUtil.getStack(collector.output, i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static int vesselCount(GameTestHelper helper, BlockPos pos) {
        return ItemUtil.getStack(helper.getBlockEntity(pos, IncubatorVesselBlockEntity.class).inputInventory, 0).getCount();
    }

    private static boolean hasLine(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    /**
     * @return true if a missing-role problem names the given role
     */
    private static boolean hasMissingRole(List<Component> problems, ApparatusRole role) {
        return problems.stream().anyMatch(problem -> problem.getContents() instanceof TranslatableContents contents
                && contents.getKey().equals(MISSING_ROLE)
                && contents.getArgs().length > 0
                && contents.getArgs()[0] instanceof Component name
                && name.getString().equals(role.displayName().getString()));
    }

    /**
     * @return the translation key of the blocker the HUD shows when looking at the position, if any
     */
    private static Optional<String> hudBlockerKey(GameTestHelper helper, BlockPos pos) {
        return ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(pos)).blocker()
                .map(Component::getContents)
                .filter(TranslatableContents.class::isInstance)
                .map(contents -> ((TranslatableContents) contents).getKey());
    }

    private static void assertHud(GameTestHelper helper, BlockPos pos, String expectedKey) {
        Optional<String> key = hudBlockerKey(helper, pos);
        helper.assertTrue(key.isPresent() && key.get().equals(expectedKey),
                "HUD at " + pos + " should show " + expectedKey + ", got " + key);
    }

    // --- Assembly ---

    public static void fullMachineIsValid(GameTestHelper helper) {
        buildMachine(helper, false);
        helper.runAfterDelay(2, () -> {
            IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class);
            incubator.rescan();
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(INCUBATOR_POS));
            helper.assertTrue(scan.isComplete(), "Network should be complete, status=" + scan.getStatus());
            helper.assertTrue(incubator.evaluate(scan).valid(),
                    "Full incubator machine should be valid, problems=" + incubator.evaluate(scan).problems());
            helper.succeed();
        });
    }

    public static void missingSulfurVesselNamesItsRole(GameTestHelper helper) {
        buildMachine(helper, false);
        helper.setBlock(SULFUR_POS, Blocks.AIR);
        helper.setBlock(SECOND_SULFUR_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class);
            incubator.rescan();
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(INCUBATOR_POS));
            var status = incubator.evaluate(scan);
            helper.assertTrue(!status.valid(), "Machine without sulfur vessel must be invalid");
            helper.assertTrue(hasMissingRole(status.problems(), ApparatusRole.INCUBATOR_SULFUR_VESSEL),
                    "The problem should name the sulfur vessel, problems=" + status.problems());
            helper.succeed();
        });
    }

    public static void missingSaltVesselNamesItsRole(GameTestHelper helper) {
        buildMachine(helper, false);
        assertMissingRoleAfterRemoving(helper, SALT_POS, ApparatusRole.INCUBATOR_SALT_VESSEL);
    }

    public static void missingMercuryVesselNamesItsRole(GameTestHelper helper) {
        buildMachine(helper, false);
        assertMissingRoleAfterRemoving(helper, MERCURY_POS, ApparatusRole.INCUBATOR_MERCURY_VESSEL);
    }

    public static void missingCollectorNamesItsRole(GameTestHelper helper) {
        buildMachine(helper, false);
        assertMissingRoleAfterRemoving(helper, COLLECTOR_POS, ApparatusRole.COLLECTOR);
    }

    public static void missingHeaterNamesItsRole(GameTestHelper helper) {
        buildMachine(helper, false);
        assertMissingRoleAfterRemoving(helper, HEATER_POS, ApparatusRole.HEATER);
    }

    private static void assertMissingRoleAfterRemoving(GameTestHelper helper, BlockPos removed, ApparatusRole role) {
        helper.setBlock(removed, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class);
            incubator.rescan();
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(INCUBATOR_POS));
            var status = incubator.evaluate(scan);
            helper.assertTrue(!status.valid(), "Machine without " + role.displayName().getString() + " must be invalid");
            helper.assertTrue(hasMissingRole(status.problems(), role),
                    "The problem should name " + role.displayName().getString() + ", problems=" + status.problems());
            helper.succeed();
        });
    }

    public static void vesselWithoutPipeIsNotConnected(GameTestHelper helper) {
        //the salt vessel touches the incubator at the hub position, but there is no pipe
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        placeIncubator(helper, INCUBATOR_POS);
        helper.setBlock(HUB_POS, BlockRegistry.INCUBATOR_SALT_VESSEL.get());
        helper.runAfterDelay(2, () -> {
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(INCUBATOR_POS));
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.INCUBATOR_SALT_VESSEL).isEmpty(),
                    "Vessels adjacent to the incubator must not connect without a brass pipe");
            helper.succeed();
        });
    }

    public static void vesselWithoutPipeReportsNeedsPipe(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        placeIncubator(helper, INCUBATOR_POS);
        helper.setBlock(HUB_POS, BlockRegistry.INCUBATOR_SALT_VESSEL.get());
        helper.runAfterDelay(2, () -> {
            assertHud(helper, HUB_POS, NEEDS_PIPE);
            helper.succeed();
        });
    }

    public static void upperHalfResolvesToLowerAndIsNoNode(GameTestHelper helper) {
        buildMachine(helper, false);
        helper.runAfterDelay(2, () -> {
            BlockPos lower = helper.absolutePos(INCUBATOR_POS);
            BlockPos upper = helper.absolutePos(INCUBATOR_UPPER_POS);
            helper.assertTrue(ApparatusNetwork.resolveNodePos(helper.getLevel(), upper).equals(lower),
                    "The upper half must resolve to the lower half for interactions and the HUD");
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), lower);
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.INCUBATOR).contains(lower),
                    "The lower half must be the incubator part of the network");
            helper.assertTrue(!scan.getPartsWithRole(ApparatusRole.INCUBATOR).contains(upper),
                    "The upper half must not be a part of the network");
            helper.assertTrue(helper.getBlockState(INCUBATOR_UPPER_POS).getValue(IncubatorBlock.HALF) == DoubleBlockHalf.UPPER,
                    "The upper block must be the upper half");
            helper.succeed();
        });
    }

    public static void placementCreatesTwoBlockStructure(GameTestHelper helper) {
        placeIncubator(helper, INCUBATOR_POS);
        helper.runAfterDelay(1, () -> {
            helper.assertBlockPresent(BlockRegistry.INCUBATOR.get(), INCUBATOR_POS);
            helper.assertBlockPresent(BlockRegistry.INCUBATOR.get(), INCUBATOR_UPPER_POS);
            helper.assertBlockProperty(INCUBATOR_POS, IncubatorBlock.HALF, DoubleBlockHalf.LOWER);
            helper.assertBlockProperty(INCUBATOR_UPPER_POS, IncubatorBlock.HALF, DoubleBlockHalf.UPPER);
            helper.succeed();
        });
    }

    /**
     * Tests that breaking the lower half destroys the upper half.
     */
    public static void breakingLowerDestroysUpper(GameTestHelper helper) {
        placeIncubator(helper, INCUBATOR_POS);
        helper.runAfterDelay(1, () -> helper.destroyBlock(INCUBATOR_POS));
        helper.runAfterDelay(3, () -> {
            helper.assertBlockNotPresent(BlockRegistry.INCUBATOR.get(), INCUBATOR_UPPER_POS);
            helper.succeed();
        });
    }

    /**
     * Tests that breaking the upper half destroys the lower half.
     */
    public static void breakingUpperDestroysLower(GameTestHelper helper) {
        placeIncubator(helper, INCUBATOR_POS);
        helper.runAfterDelay(1, () -> helper.destroyBlock(INCUBATOR_UPPER_POS));
        helper.runAfterDelay(3, () -> {
            helper.assertBlockNotPresent(BlockRegistry.INCUBATOR.get(), INCUBATOR_POS);
            helper.succeed();
        });
    }

    public static void vesselsAcceptOnlyMatchingItemsAndInsertOnly(GameTestHelper helper) {
        buildMachine(helper, false);
        helper.runAfterDelay(2, () -> {
            IncubatorSaltVesselBlockEntity salt = helper.getBlockEntity(SALT_POS, IncubatorSaltVesselBlockEntity.class);
            helper.assertTrue(!salt.inputInventory.isValid(0, ItemResource.of(new ItemStack(Items.COBBLESTONE))),
                    "Salt vessel must reject non-salt items");
            helper.assertTrue(salt.inputInventory.isValid(0, ItemResource.of(new ItemStack(SaltRegistry.CREATURE.get()))),
                    "Salt vessel must accept salts");
            salt.inputInventory.set(0, ItemResource.of(new ItemStack(SaltRegistry.CREATURE.get(), 1)), 1);
            try (var tx = Transaction.openRoot()) {
                int extracted = salt.inputInsertOnly.extract(0, ItemResource.of(new ItemStack(SaltRegistry.CREATURE.get())), 1, tx);
                helper.assertTrue(extracted == 0, "Automation must not extract from vessels, extracted " + extracted);
            }
            helper.succeed();
        });
    }

    // --- Processing ---

    public static void happyPathWithFuelProducesResult(GameTestHelper helper) {
        buildMachine(helper, false);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 2, () -> {
            helper.assertTrue(collectedCount(helper) >= resultCount(helper),
                    "The job should finish and deliver its result, collected " + collectedCount(helper));
            helper.assertTrue(vesselCount(helper, MERCURY_POS) == 0 && vesselCount(helper, SALT_POS) == 0 && vesselCount(helper, SULFUR_POS) == 0,
                    "The vessel ingredients should be consumed by the job");
            helper.assertTrue(!helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class).hasJob(),
                    "The tower should be idle after delivering the result");
            helper.succeed();
        });
    }

    /**
     * Without heat a tower does not start a job, so nothing leaves the vessels.
     */
    public static void noHeatMeansNoJobAndNoIngredientsUsed(GameTestHelper helper) {
        buildMachine(helper, false);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(recipeTime(helper) + 20, () -> {
            IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class);
            helper.assertTrue(!incubator.hasJob(), "A cold tower must not start a job");
            helper.assertTrue(vesselCount(helper, MERCURY_POS) == 1 && vesselCount(helper, SALT_POS) == 1 && vesselCount(helper, SULFUR_POS) == 1,
                    "Without heat the ingredients must stay in the vessels");
            helper.assertTrue(collectedCount(helper) == 0, "Without heat nothing should be delivered");
            helper.assertTrue(!helper.getBlockState(HEATER_POS).getValue(BlockStateProperties.LIT),
                    "The heater should not be lit without fuel");
            helper.succeed();
        });
    }

    /**
     * A cold tower sorts first by position, but must not claim the single ingredient set. The hot tower makes it.
     */
    public static void coldTowerDoesNotClaimIngredients(GameTestHelper helper) {
        buildMachine(helper, true);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            rescan(helper, SECOND_INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 2, () -> {
            helper.assertTrue(!helper.getBlockEntity(SECOND_INCUBATOR_POS, IncubatorBlockEntity.class).hasJob(),
                    "The cold tower must not claim the ingredients");
            helper.assertTrue(collectedCount(helper) == resultCount(helper),
                    "The hot tower should make the one result, collected " + collectedCount(helper));
            helper.assertTrue(vesselCount(helper, MERCURY_POS) == 0 && vesselCount(helper, SALT_POS) == 0 && vesselCount(helper, SULFUR_POS) == 0,
                    "The single ingredient set should be consumed by the hot tower");
            helper.succeed();
        });
    }

    public static void heaterBurnsFuelOnlyWhileTowerProgresses(GameTestHelper helper) {
        buildMachine(helper, false);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(40, () -> {
            HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);
            helper.assertTrue(ItemUtil.getStack(heater.fuel, 0).getCount() == 8,
                    "Fuel must not be burned while no tower progresses");
            helper.succeed();
        });
    }

    public static void twoTowersRunInParallelWithoutDuplication(GameTestHelper helper) {
        buildMachine(helper, true);
        fuelHeater(helper, HEATER_POS, 8);
        fuelHeater(helper, SECOND_HEATER_POS, 8);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            rescan(helper, SECOND_INCUBATOR_POS);
            fillBoneRecipe(helper, 2);
        });
        helper.runAfterDelay(recipeTime(helper) * 2, () -> {
            helper.assertTrue(collectedCount(helper) == 2 * resultCount(helper),
                    "Two towers should deliver exactly two results, got " + collectedCount(helper));
            helper.assertTrue(vesselCount(helper, MERCURY_POS) == 0 && vesselCount(helper, SALT_POS) == 0 && vesselCount(helper, SULFUR_POS) == 0,
                    "Both sets of ingredients should be consumed exactly once");
            helper.succeed();
        });
    }

    /**
     * Two hot towers and a single ingredient set: exactly one result, the set is used once.
     */
    public static void twoTowersWithOneIngredientSetMakeExactlyOneResult(GameTestHelper helper) {
        buildMachine(helper, true);
        fuelHeater(helper, HEATER_POS, 8);
        fuelHeater(helper, SECOND_HEATER_POS, 8);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            rescan(helper, SECOND_INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 2, () -> {
            helper.assertTrue(collectedCount(helper) == resultCount(helper),
                    "One ingredient set must make exactly one result, collected " + collectedCount(helper));
            helper.succeed();
        });
    }

    /**
     * The sulfur of the second vessel has only a plant salt recipe, so with the creature salt and mercury it matches
     * nothing. It sorts first by position, and must not block the bone sulfur.
     */
    public static void unusableSulfurVesselDoesNotBlockTheMatchingOne(GameTestHelper helper) {
        buildMachine(helper, false);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            ItemStack wheat = new ItemStack(SulfurRegistry.WHEAT.get());
            helper.assertTrue(IncubatorBlockEntity.findRecipe(helper.getLevel(),
                            new ItemStack(ItemRegistry.MERCURY_SHARD.get()),
                            new ItemStack(SaltRegistry.CREATURE.get()),
                            wheat).isEmpty(),
                    "Wheat sulfur must have no recipe with creature salt and mercury");
            helper.assertTrue(helper.absolutePos(SECOND_SULFUR_POS).compareTo(helper.absolutePos(SULFUR_POS)) < 0,
                    "The unusable sulfur vessel must sort first by position");
            setVessel(helper, SECOND_SULFUR_POS, wheat);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 2, () -> {
            helper.assertTrue(collectedCount(helper, Items.BONE) == 1,
                    "The bone recipe's result should be delivered, collected " + collectedCount(helper));
            helper.assertTrue(collectedCount(helper) == 1, "Only the bone result should be delivered, collected " + collectedCount(helper));
            helper.assertTrue(vesselCount(helper, SECOND_SULFUR_POS) == 1,
                    "The unusable wheat sulfur must be untouched, has " + vesselCount(helper, SECOND_SULFUR_POS));
            helper.assertTrue(vesselCount(helper, SULFUR_POS) == 0,
                    "The bone sulfur must be consumed, has " + vesselCount(helper, SULFUR_POS));
            helper.succeed();
        });
    }

    /**
     * The mercurial heater provides heat from flux, and the job runs and delivers like with fuel.
     */
    public static void mercurialHeaterHappyPath(GameTestHelper helper) {
        buildMachine(helper, false);
        helper.setBlock(HEATER_POS, BlockRegistry.MERCURIAL_HEATER.get());
        helper.getBlockEntity(HEATER_POS, MercurialHeaterBlockEntity.class).mercuryFlux.set(MercurialHeaterBlockEntity.FLUX_CAPACITY);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 2, () -> {
            helper.assertTrue(collectedCount(helper) == resultCount(helper),
                    "The mercurial heater should drive the job to one result, collected " + collectedCount(helper));
            helper.assertTrue(helper.getBlockEntity(HEATER_POS, MercurialHeaterBlockEntity.class).mercuryFlux.getAmountAsInt()
                            < MercurialHeaterBlockEntity.FLUX_CAPACITY,
                    "The mercurial heater should have burned flux");
            helper.succeed();
        });
    }

    public static void fullCollectorStallsFinishedJob(GameTestHelper helper) {
        buildMachine(helper, false);
        fuelHeater(helper, HEATER_POS, 8);
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        for (int i = 0; i < collector.output.size(); i++) {
            collector.output.set(i, ItemResource.of(new ItemStack(Items.STONE, 64)), 64);
        }
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 2, () -> {
            IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class);
            helper.assertTrue(incubator.hasJob(), "A finished job should wait in the tower while the collector is full");
            helper.assertTrue(collectedCount(helper) == 9 * 64, "The full collector should keep its contents");
            List<Component> lines = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(INCUBATOR_POS));
            helper.assertTrue(hasLine(lines, COLLECTOR_FULL), "Diagnostics should report the full collector");
            assertHud(helper, INCUBATOR_POS, COLLECTOR_FULL);
            for (int i = 0; i < collector.output.size(); i++) {
                collector.output.set(i, ItemResource.of(ItemStack.EMPTY), 0);
            }
        });
        helper.runAfterDelay(recipeTime(helper) * 2 + 10, () -> {
            helper.assertTrue(!helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class).hasJob(),
                    "The waiting job should be delivered once the collector has space");
            helper.assertTrue(collectedCount(helper) >= resultCount(helper),
                    "The waiting result should reach the collector");
            helper.succeed();
        });
    }

    /**
     * End to end: a mercurial engine on the network, fed with flux, powers the bellows through the motion pool,
     * the bellows raise the heat of the tower and the job progresses faster. Nothing is ticked or set by hand.
     * A fully powered bellows gives the speed factor 1.6, so a job of recipeTime ticks finishes in about
     * recipeTime / 1.6 ticks, while without bellows it needs the full recipeTime.
     */
    public static void bellowsSpeedUpIncubation(GameTestHelper helper) {
        buildMachine(helper, false);
        helper.setBlock(BELLOWS_POS, BlockRegistry.BELLOWS.get().defaultBlockState()
                .setValue(BellowsBlock.FACING, Direction.WEST));
        pulley(helper, BELLOWS_POS, Direction.NORTH);
        buildEngine(helper);
        fuelHeater(helper, HEATER_POS, 8);
        int time = recipeTime(helper);
        helper.runAfterDelay(3, () -> {
            fillEngineFlux(helper, 20000);
            rescan(helper, INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        //without bellows the job needs the full recipe time, so it can not be delivered this early
        helper.runAfterDelay(3 + time / 2, () -> {
            helper.assertTrue(helper.getBlockEntity(BELLOWS_POS, BellowsBlockEntity.class).getEffectivePower() > 0,
                    "The engine should power the bellows while the job runs");
            helper.assertTrue(collectedCount(helper) == 0,
                    "The job should not finish this early, the bellows speed up is at most 1.6x");
        });
        helper.runAfterDelay(3 + time * 3 / 4, () -> {
            helper.assertTrue(collectedCount(helper) >= resultCount(helper),
                    "The bellows-boosted job should finish within three quarters of the recipe time, collected "
                            + collectedCount(helper));
            helper.succeed();
        });
    }

    /**
     * Saves a running job, checks that the progress is kept on a fresh and on the live tower, and that the live tower
     * completes the job with the saved ingredients.
     */
    public static void jobSurvivesSaveAndLoad(GameTestHelper helper) {
        buildMachine(helper, false);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(30, () -> {
            IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class);
            helper.assertTrue(incubator.hasJob(), "The job should have started before saving");
            double progress = incubator.getJobProgress();
            helper.assertTrue(progress > 0, "The job should have progressed before saving, progress " + progress);

            CompoundTag tag = incubator.saveWithoutMetadata(helper.getLevel().registryAccess());
            IncubatorBlockEntity restored = new IncubatorBlockEntity(helper.absolutePos(INCUBATOR_POS),
                    helper.getBlockState(INCUBATOR_POS));
            restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
            helper.assertTrue(restored.hasJob(), "The job must survive save and load");
            helper.assertTrue(Math.abs(restored.getJobProgress() - progress) < 1e-9,
                    "The progress must survive save and load, saved " + progress + ", loaded " + restored.getJobProgress());

            //the live tower reloads the same data and must keep its progress
            incubator.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
            helper.assertTrue(Math.abs(incubator.getJobProgress() - progress) < 1e-9,
                    "A reload of the live tower must keep the progress, got " + incubator.getJobProgress());
        });
        helper.runAfterDelay(recipeTime(helper) * 2, () -> {
            helper.assertTrue(collectedCount(helper) >= resultCount(helper),
                    "The reloaded job should finish and deliver its result, collected " + collectedCount(helper));
            helper.assertTrue(vesselCount(helper, MERCURY_POS) == 0 && vesselCount(helper, SALT_POS) == 0 && vesselCount(helper, SULFUR_POS) == 0,
                    "The saved ingredients should be consumed once");
            helper.succeed();
        });
    }

    /**
     * Legacy output that is saved before its first tick must survive save and load, twice over.
     */
    public static void legacyOutputSurvivesSaveAndLoad(GameTestHelper helper) {
        placeIncubator(helper, INCUBATOR_POS);
        helper.runAfterDelay(1, () -> {
            IncubatorBlockEntity incubator = helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class);
            incubator.legacyOutput.set(0, ItemResource.of(new ItemStack(Items.IRON_INGOT, 3)), 3);
            CompoundTag first = incubator.saveWithoutMetadata(helper.getLevel().registryAccess());

            IncubatorBlockEntity loaded = new IncubatorBlockEntity(helper.absolutePos(INCUBATOR_POS), helper.getBlockState(INCUBATOR_POS));
            loaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), first));
            CompoundTag second = loaded.saveWithoutMetadata(helper.getLevel().registryAccess());

            IncubatorBlockEntity reloaded = new IncubatorBlockEntity(helper.absolutePos(INCUBATOR_POS), helper.getBlockState(INCUBATOR_POS));
            reloaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), second));
            ItemStack stack = ItemUtil.getStack(reloaded.legacyOutput, 0);
            helper.assertTrue(stack.is(Items.IRON_INGOT) && stack.getCount() == 3,
                    "Legacy output must survive load, save and load, got " + stack);
            helper.succeed();
        });
    }

    /**
     * Breaking the upper half in the middle of a job drops the ingredients exactly once.
     */
    public static void breakingUpperHalfMidJobDropsContentsOnce(GameTestHelper helper) {
        buildMachine(helper, false);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class).hasJob(),
                    "The job should be running before the upper half is broken");
            helper.destroyBlock(INCUBATOR_UPPER_POS);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertItemEntityCountIs(ItemRegistry.MERCURY_SHARD.get(), INCUBATOR_POS, 2.0, 1);
            helper.assertItemEntityCountIs(SaltRegistry.CREATURE.get(), INCUBATOR_POS, 2.0, 1);
            helper.assertItemEntityCountIs(SulfurRegistry.BONE.get(), INCUBATOR_POS, 2.0, 1);
            helper.succeed();
        });
    }

    /**
     * A finished job waiting for space drops its result when the tower breaks, and not its ingredients.
     */
    public static void breakingFinishedTowerDropsResultNotIngredients(GameTestHelper helper) {
        buildMachine(helper, false);
        fuelHeater(helper, HEATER_POS, 8);
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        for (int i = 0; i < collector.output.size(); i++) {
            collector.output.set(i, ItemResource.of(new ItemStack(Items.STONE, 64)), 64);
        }
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 2, () -> {
            helper.assertTrue(helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class).hasFinishedJob(),
                    "The job should be finished and waiting for the full collector");
            helper.destroyBlock(INCUBATOR_POS);
        });
        helper.runAfterDelay(recipeTime(helper) * 2 + 5, () -> {
            helper.assertItemEntityCountIs(Items.BONE, INCUBATOR_POS, 2.0, 1);
            helper.assertItemEntityCountIs(ItemRegistry.MERCURY_SHARD.get(), INCUBATOR_POS, 2.0, 0);
            helper.assertItemEntityCountIs(SaltRegistry.CREATURE.get(), INCUBATOR_POS, 2.0, 0);
            helper.assertItemEntityCountIs(SulfurRegistry.BONE.get(), INCUBATOR_POS, 2.0, 0);
            helper.succeed();
        });
    }

    /**
     * Breaking a vessel drops what it holds.
     */
    public static void breakingVesselDropsContents(GameTestHelper helper) {
        buildMachine(helper, false);
        helper.runAfterDelay(3, () -> {
            setVessel(helper, SALT_POS, new ItemStack(SaltRegistry.CREATURE.get(), 1));
            helper.destroyBlock(SALT_POS);
        });
        helper.runAfterDelay(8, () -> {
            helper.assertItemEntityCountIs(SaltRegistry.CREATURE.get(), SALT_POS, 2.0, 1);
            helper.succeed();
        });
    }

    public static void breakingTowerDropsIngredients(GameTestHelper helper) {
        buildMachine(helper, false);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class).hasJob(),
                    "The job should be running before the tower is broken");
            helper.destroyBlock(INCUBATOR_POS);
        });
        helper.succeedWhen(() -> {
            helper.assertItemEntityCountIs(ItemRegistry.MERCURY_SHARD.get(), INCUBATOR_POS, 2.0, 1);
            helper.assertItemEntityCountIs(SaltRegistry.CREATURE.get(), INCUBATOR_POS, 2.0, 1);
            helper.assertItemEntityCountIs(SulfurRegistry.BONE.get(), INCUBATOR_POS, 2.0, 1);
        });
    }

    // --- Diagnostics and HUD ---

    public static void diagnosticsReportEmptyVessels(GameTestHelper helper) {
        buildMachine(helper, false);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(10, () -> {
            List<Component> lines = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(INCUBATOR_POS));
            helper.assertTrue(hasLine(lines, VESSEL_EMPTY),
                    "Diagnostics should report the empty vessels");
            helper.succeed();
        });
    }

    /**
     * Ingredients wait, the heater is cold: diagnostics and the HUD report the missing heat, although no job exists.
     */
    public static void missingHeatIsReportedWhenIngredientsWait(GameTestHelper helper) {
        buildMachine(helper, false);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(!helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class).hasJob(),
                    "A cold tower must not hold a job");
            List<Component> lines = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(INCUBATOR_POS));
            helper.assertTrue(hasLine(lines, NO_FUEL_DIAGNOSTIC), "Diagnostics should report the missing fuel, lines=" + lines);
            helper.succeed();
        });
    }

    /**
     * Cold tower with waiting ingredients: the HUD reports missing fuel on the incubator, both halves and the heater.
     */
    public static void hudReportsMissingFuelWithWaitingIngredients(GameTestHelper helper) {
        buildMachine(helper, false);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            fillBoneRecipe(helper, 1);
        });
        helper.runAfterDelay(6, () -> {
            assertHud(helper, INCUBATOR_POS, NO_FUEL_HUD);
            assertHud(helper, INCUBATOR_UPPER_POS, NO_FUEL_HUD);
            assertHud(helper, HEATER_POS, NO_FUEL_HUD);
            helper.succeed();
        });
    }

    /**
     * Fuelled tower, ingredients that match no recipe: the HUD reports that no recipe matches.
     */
    public static void hudReportsNoRecipeWithFuel(GameTestHelper helper) {
        buildMachine(helper, false);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            setVessel(helper, MERCURY_POS, new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1));
            setVessel(helper, SALT_POS, new ItemStack(SaltRegistry.CREATURE.get(), 1));
            setVessel(helper, SULFUR_POS, new ItemStack(SulfurRegistry.WHEAT.get(), 1));
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(!helper.getBlockEntity(INCUBATOR_POS, IncubatorBlockEntity.class).hasJob(),
                    "No job should start without a matching recipe");
            assertHud(helper, INCUBATOR_POS, NO_RECIPE);
            helper.succeed();
        });
    }

    /**
     * A vessel kind with no items at all: its empty vessel and the incubator name it.
     */
    public static void hudReportsEmptyVesselKind(GameTestHelper helper) {
        buildMachine(helper, false);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(3, () -> {
            rescan(helper, INCUBATOR_POS);
            setVessel(helper, MERCURY_POS, new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1));
            setVessel(helper, SULFUR_POS, new ItemStack(SulfurRegistry.BONE.get(), 1));
        });
        helper.runAfterDelay(6, () -> {
            assertHud(helper, SALT_POS, VESSEL_EMPTY);
            assertHud(helper, INCUBATOR_POS, VESSEL_EMPTY);
            helper.assertTrue(hudBlockerKey(helper, MERCURY_POS).isEmpty(),
                    "A filled vessel should show no blocker");
            helper.succeed();
        });
    }
}
