// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.AludelBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.AludelBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.ExaltationConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.recipe.MercuryExaltationRecipe;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;
import java.util.Optional;

/**
 * Game tests for the Exaltation multiblock apparatus (aludel).
 */
public final class ExaltationGameTests {

    private static final BlockPos HEATER_POS = new BlockPos(2, 1, 2);
    private static final BlockPos ALUDEL_POS = new BlockPos(2, 2, 2);
    private static final BlockPos PIPE_EAST_POS = new BlockPos(3, 2, 2);
    private static final BlockPos HUB_PIPE_POS = new BlockPos(4, 2, 2);
    private static final BlockPos PIPE_BELOW_HUB_POS = new BlockPos(4, 1, 2);
    private static final BlockPos MOTOR_POS = new BlockPos(5, 1, 2);
    private static final BlockPos CHAMBER_POS = new BlockPos(5, 2, 2);
    private static final BlockPos CAP_POS = new BlockPos(5, 3, 2);
    private static final BlockPos PIPE_SOUTH_POS = new BlockPos(4, 2, 3);
    private static final BlockPos COLLECTOR_POS = new BlockPos(5, 2, 3);
    private static final BlockPos FLUX_COIL_POS = new BlockPos(1, 2, 2);
    private static final BlockPos BELLOWS_POS = new BlockPos(3, 1, 2);

    private static final BlockPos TOWER2_HEATER_POS = new BlockPos(2, 1, 4);
    private static final BlockPos TOWER2_ALUDEL_POS = new BlockPos(2, 2, 4);
    private static final BlockPos TOWER2_PIPE_EAST_POS = new BlockPos(3, 2, 4);
    private static final BlockPos TOWER2_HUB_PIPE_POS = new BlockPos(4, 2, 4);

    private static final BlockPos ENGINE_PEDESTAL_POS = new BlockPos(8, 1, 4);
    private static final BlockPos ENGINE_POS = new BlockPos(8, 2, 4);

    private ExaltationGameTests() {
    }

    private record Rig(BlockPos heater, BlockPos aludel, BlockPos motor, BlockPos collector, BlockPos coil) {
    }

    private static Rig buildRig(GameTestHelper helper, boolean mercurialHeater, boolean withCoil) {
        MotionTestSupport.clearBelts(helper);
        helper.setBlock(HEATER_POS, mercurialHeater ? BlockRegistry.MERCURIAL_HEATER.get() : BlockRegistry.HEATER.get());
        helper.setBlock(ALUDEL_POS, BlockRegistry.ALUDEL.get().defaultBlockState().setValue(AludelBlock.FACING, Direction.NORTH));
        helper.setBlock(PIPE_EAST_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(HUB_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(PIPE_BELOW_HUB_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(MOTOR_POS, BlockRegistry.CENTRIFUGE_MOTOR.get().defaultBlockState().setValue(CentrifugeMotorBlock.FACING, Direction.EAST));
        helper.setBlock(CHAMBER_POS, BlockRegistry.CENTRIFUGE_CHAMBER.get());
        helper.setBlock(CAP_POS, BlockRegistry.CENTRIFUGE_CAP.get());
        helper.setBlock(PIPE_SOUTH_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(COLLECTOR_POS, BlockRegistry.COLLECTOR.get());
        if (withCoil) {
            helper.setBlock(FLUX_COIL_POS, BlockRegistry.FLUX_COIL.get().defaultBlockState().setValue(FluxCoilBlock.FACING, Direction.EAST));
        }
        helper.setBlock(ENGINE_PEDESTAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
        setEngineFlux(helper, 20000);
        MotionTestSupport.connectHosts(helper, ENGINE_POS, MOTOR_POS);
        setHeaterFuel(helper, HEATER_POS, mercurialHeater ? 0 : 64);
        rescan(helper);
        return new Rig(HEATER_POS, ALUDEL_POS, MOTOR_POS, COLLECTOR_POS, FLUX_COIL_POS);
    }

    private static void addSecondTower(GameTestHelper helper, boolean mercurialHeater) {
        helper.setBlock(TOWER2_HEATER_POS, mercurialHeater ? BlockRegistry.MERCURIAL_HEATER.get() : BlockRegistry.HEATER.get());
        helper.setBlock(TOWER2_ALUDEL_POS, BlockRegistry.ALUDEL.get().defaultBlockState().setValue(AludelBlock.FACING, Direction.NORTH));
        helper.setBlock(TOWER2_PIPE_EAST_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(TOWER2_HUB_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        setHeaterFuel(helper, TOWER2_HEATER_POS, mercurialHeater ? 0 : 64);
        rescan(helper);
    }

    private static void setHeaterFuel(GameTestHelper helper, BlockPos pos, int coal) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof HeaterBlockEntity heater) {
            if (coal > 0) {
                heater.fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, coal)), coal);
            } else {
                heater.fuel.set(0, ItemResource.EMPTY, 0);
            }
        } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof MercurialHeaterBlockEntity heater) {
            heater.mercuryFlux.set(coal > 0 ? coal : 0);
        }
    }

    private static void setMercurialFlux(GameTestHelper helper, BlockPos pos, int flux) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof MercurialHeaterBlockEntity heater) {
            heater.mercuryFlux.set(flux);
        }
    }

    private static void setEngineFlux(GameTestHelper helper, int flux) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(ENGINE_PEDESTAL_POS)) instanceof MercurialEnginePedestalBlockEntity pedestal) {
            pedestal.mercuryFlux.set(flux);
        }
    }

    private static void setMotionAvailable(GameTestHelper helper, boolean available) {
        if (available) {
            MotionTestSupport.connectHosts(helper, ENGINE_POS, MOTOR_POS);
        } else {
            MotionTestSupport.clearBelts(helper);
        }
        MotionGroups.tick(helper.getLevel());
    }

    private static AludelBlockEntity aludel(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, AludelBlockEntity.class);
    }

    private static AludelBlockEntity master(GameTestHelper helper, BlockPos pos) {
        AludelBlockEntity aludel = aludel(helper, pos);
        AludelBlockEntity master = aludel.getMasterAludel();
        return master != null ? master : aludel;
    }

    private static void rescan(GameTestHelper helper) {
        for (BlockPos pos : List.of(ALUDEL_POS, TOWER2_ALUDEL_POS)) {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof AludelBlockEntity tower) {
                tower.rescan();
            }
        }
    }

    private static void tickRig(GameTestHelper helper, int ticks) {
        for (int i = 0; i < ticks; i++) {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(ENGINE_POS)) instanceof MercurialEngineBlockEntity engine) {
                ApparatusControllerBlockEntity.tickServer(helper.getLevel(), engine.getBlockPos(), engine.getBlockState(), engine);
            }
            for (BlockPos pos : List.of(ALUDEL_POS, TOWER2_ALUDEL_POS)) {
                if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof AludelBlockEntity tower) {
                    tower.tickServer();
                }
            }
            for (BlockPos pos : List.of(HEATER_POS, TOWER2_HEATER_POS)) {
                if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof HeaterBlockEntity heater) {
                    heater.tickServer();
                } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof MercurialHeaterBlockEntity heater) {
                    heater.tickServer();
                }
            }
            MotionGroups.tick(helper.getLevel());
        }
    }

    private static void insertInput(GameTestHelper helper, BlockPos aludelPos, Item item, int count) {
        master(helper, aludelPos).input.set(0, ItemResource.of(new ItemStack(item, count)), count);
    }

    private static int collected(GameTestHelper helper, BlockPos collectorPos, Item item) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(collectorPos)) instanceof CollectorBlockEntity collector)) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < collector.output.size(); i++) {
            ItemStack stack = ItemUtil.getStack(collector.output, i);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static int collectedTotal(GameTestHelper helper, BlockPos collectorPos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(collectorPos)) instanceof CollectorBlockEntity collector)) {
            return 0;
        }
        int total = 0;
        for (int i = 0; i < collector.output.size(); i++) {
            total += ItemUtil.getStack(collector.output, i).getCount();
        }
        return total;
    }

    private static void fillCollector(GameTestHelper helper, BlockPos collectorPos, Item filler) {
        CollectorBlockEntity collector = helper.getBlockEntity(collectorPos, CollectorBlockEntity.class);
        for (int i = 0; i < collector.output.size(); i++) {
            ItemStack stack = new ItemStack(filler, filler.getDefaultMaxStackSize());
            collector.output.set(i, ItemResource.of(stack), stack.getCount());
        }
    }

    private static String blockerKey(Optional<Component> blocker) {
        if (blocker.isEmpty()) {
            return "";
        }
        if (blocker.get().getContents() instanceof TranslatableContents contents) {
            return contents.getKey();
        }
        return blocker.get().getString();
    }

    private static String blockerKey(AludelBlockEntity aludel) {
        ApparatusNetwork scan = aludel.getLastScan();
        if (scan == null) {
            return "";
        }
        return blockerKey(aludel.computeBlocker(scan, null));
    }

    private static String translationKey(Component component) {
        return component != null && component.getContents() instanceof TranslatableContents contents ? contents.getKey() : "";
    }

    private static int droppedCount(GameTestHelper helper, BlockPos around, Item item) {
        BlockPos abs = helper.absolutePos(around);
        AABB box = new AABB(abs).inflate(3.0);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream()
                .filter(entity -> entity.getItem().is(item))
                .mapToInt(entity -> entity.getItem().getCount())
                .sum();
    }

    // 1. Both data-driven recipes exist with exact ratios/times/heat tiers and only move mercury up a tier.
    public static void recipesAreMonotonic(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.MERCURY_EXALTATION.get(), level);
        helper.assertTrue(recipes.size() == 2, "Expected 2 mercury_exaltation recipes, found " + recipes.size());

        int refineCount = 0;
        int sublimateCount = 0;
        for (var holder : recipes) {
            MercuryExaltationRecipe recipe = holder.value();
            var inputTier = recipe.inputMercuryTier();
            var outputTier = recipe.outputMercuryTier();
            helper.assertTrue(inputTier.isPresent() && outputTier.isPresent(),
                    "Recipe " + holder.id().identifier() + " must use principle mercury on both sides");
            helper.assertTrue(outputTier.get().tier() == inputTier.get().tier() + 1,
                    "Recipe " + holder.id().identifier() + " must raise mercury by exactly one tier, got "
                            + inputTier.get() + " -> " + outputTier.get());
            helper.assertTrue(recipe.requiredHeatTier() == outputTier.get(),
                    "Recipe " + holder.id().identifier() + " heat tier must match output tier");
            helper.assertTrue(recipe.getIngredientCount() >= recipe.getResultItem(level.registryAccess()).getCount(),
                    "Recipe " + holder.id().identifier() + " must never multiply mercury");
            ItemStack result = recipe.getResultItem(level.registryAccess());
            if (inputTier.get() == MercuryTier.CRUDE && outputTier.get() == MercuryTier.REFINED) {
                helper.assertTrue(recipe.getIngredientCount() == ExaltationConstants.REFINE_INPUT_COUNT
                                && result.getCount() == ExaltationConstants.REFINE_OUTPUT_COUNT
                                && recipe.getTime() == ExaltationConstants.REFINE_TIME_TICKS
                                && recipe.requiredHeatTier() == MercuryTier.REFINED,
                        "Crude -> Refined recipe must be 4:1, 200 ticks, refined heat tier");
                refineCount++;
            } else if (inputTier.get() == MercuryTier.REFINED && outputTier.get() == MercuryTier.SUBLIMATED) {
                helper.assertTrue(recipe.getIngredientCount() == ExaltationConstants.SUBLIMATE_INPUT_COUNT
                                && result.getCount() == ExaltationConstants.SUBLIMATE_OUTPUT_COUNT
                                && recipe.getTime() == ExaltationConstants.SUBLIMATE_TIME_TICKS
                                && recipe.requiredHeatTier() == MercuryTier.SUBLIMATED,
                        "Refined -> Sublimated recipe must be 4:1, 400 ticks, sublimated heat tier");
                sublimateCount++;
            } else {
                helper.fail("Unexpected mercury exaltation tier step: " + inputTier.get() + " -> " + outputTier.get());
            }
        }
        helper.assertTrue(refineCount == 1 && sublimateCount == 1,
                "Expected one recipe per tier step, got refine=" + refineCount + " sublimate=" + sublimateCount);

        // Progression: the aludel crafting recipe must not depend on refined or sublimated mercury.
        var craftingRecipes = level.getServer().getRecipeManager().recipeMap().byType(RecipeType.CRAFTING);
        boolean foundAludelRecipe = false;
        for (var holder : craftingRecipes) {
            if (holder.value() instanceof ShapedRecipe shaped
                    && shaped.assemble(CraftingInput.EMPTY).is(ItemRegistry.ALUDEL.get())) {
                foundAludelRecipe = true;
                for (var optionalIngredient : shaped.getIngredients()) {
                    if (optionalIngredient.isPresent()) {
                        var ingredient = optionalIngredient.get();
                        helper.assertTrue(!ingredient.test(new ItemStack(ItemRegistry.REFINED_MERCURY.get()))
                                        && !ingredient.test(new ItemStack(ItemRegistry.SUBLIMATED_MERCURY.get())),
                                "Aludel crafting recipe must not require refined or sublimated mercury");
                    }
                }
            }
        }
        helper.assertTrue(foundAludelRecipe, "Expected a crafting recipe for the aludel");
        helper.succeed();
    }

    // 2. Assembly and every missing required part invalidates the machine.
    public static void assemblyAndMissingParts(GameTestHelper helper) {
        Rig rig = buildRig(helper, true, false);
        AludelBlockEntity controller = aludel(helper, rig.aludel);
        ApparatusNetwork scan = controller.getLastScan();
        helper.assertTrue(scan != null && controller.evaluate(scan).valid(),
                "Minimal aludel rig should be valid, problems: " + (scan == null ? "null scan" : controller.evaluate(scan).problems()));

        for (BlockPos missing : List.of(rig.heater, rig.motor, CHAMBER_POS, CAP_POS, rig.collector)) {
            BlockState saved = helper.getBlockState(missing);
            helper.setBlock(missing, Blocks.AIR);
            controller.rescan();
            ApparatusNetwork brokenScan = controller.getLastScan();
            helper.assertTrue(brokenScan == null || !controller.evaluate(brokenScan).valid(),
                    "Rig missing " + missing + " should be invalid");
            helper.setBlock(missing, saved);
        }
        // Breaking the pipe network also disconnects required parts.
        BlockState savedPipe = helper.getBlockState(HUB_PIPE_POS);
        helper.setBlock(HUB_PIPE_POS, Blocks.AIR);
        controller.rescan();
        helper.assertTrue(!controller.evaluate(controller.getLastScan()).valid(), "Rig missing pipe network should be invalid");
        helper.setBlock(HUB_PIPE_POS, savedPipe);
        controller.rescan();
        helper.assertTrue(controller.evaluate(controller.getLastScan()).valid(), "Restored rig should be valid again");
        helper.succeed();
    }

    // 3. Both recipes with exact amounts and timings; partial input and unknown item are refused without consumption.
    public static void bothRecipesExactAmounts(GameTestHelper helper) {
        Rig rig = buildRig(helper, true, true);
        setMercurialFlux(helper, rig.heater, 1000);
        FluxCoilBlockEntity coil = helper.getBlockEntity(rig.coil, FluxCoilBlockEntity.class);
        coil.mercuryFlux.set(1000);

        // 8 crude -> 2 refined (two exact 4:1 batches, 200 ticks each)
        insertInput(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get(), 8);
        tickRig(helper, 410);
        helper.assertTrue(collected(helper, rig.collector, ItemRegistry.REFINED_MERCURY.get()) == 2,
                "Expected 2 refined mercury from 8 crude, got " + collected(helper, rig.collector, ItemRegistry.REFINED_MERCURY.get()));
        helper.assertTrue(ItemUtil.getStack(aludel(helper, rig.aludel).input, 0).isEmpty(), "All 8 crude should be consumed");
        helper.assertTrue(aludel(helper, rig.aludel).getJob() == null, "No job should remain after two batches");

        // 4 refined -> 1 sublimated (400 ticks), consuming 2 flux per working tick
        insertInput(helper, rig.aludel, ItemRegistry.REFINED_MERCURY.get(), 4);
        tickRig(helper, 410);
        helper.assertTrue(collected(helper, rig.collector, ItemRegistry.SUBLIMATED_MERCURY.get()) == 1,
                "Expected 1 sublimated mercury from 4 refined, got " + collected(helper, rig.collector, ItemRegistry.SUBLIMATED_MERCURY.get()));
        helper.assertTrue(ItemUtil.getStack(aludel(helper, rig.aludel).input, 0).isEmpty(), "All 4 refined should be consumed");
        helper.assertTrue(coil.mercuryFlux.getAmountAsInt() == 1000 - 2 * ExaltationConstants.SUBLIMATE_TIME_TICKS,
                "Expected exactly 2 flux per working tick, left " + coil.mercuryFlux.getAmountAsInt());

        // Partial batch stays in input and reports not_enough_input
        insertInput(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get(), 3);
        tickRig(helper, 10);
        helper.assertTrue(aludel(helper, rig.aludel).getJob() == null, "3 crude must not start a batch");
        helper.assertTrue(ItemUtil.getStack(aludel(helper, rig.aludel).input, 0).getCount() == 3, "3 crude must stay in input");
        helper.assertTrue("theurgy.apparatus.exaltation.blocked.not_enough_input".equals(
                        blockerKey(aludel(helper, rig.aludel))),
                "Expected not_enough_input blocker, got " + blockerKey(aludel(helper, rig.aludel)));
        helper.succeed();
    }

    // 4. Refined gate: plain heater blocked, powered bellows or mercurial heater satisfy it.
    public static void refinedHeatGate(GameTestHelper helper) {
        Rig rig = buildRig(helper, false, false);
        insertInput(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get(), 4);
        tickRig(helper, 5);
        helper.assertTrue(aludel(helper, rig.aludel).getJob() == null, "Plain heater without bellows must not start refined batch");
        helper.assertTrue(ItemUtil.getStack(aludel(helper, rig.aludel).input, 0).getCount() == 4,
                "Input must not be consumed while heat tier gate blocks");
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_heat_tier".equals(
                        blockerKey(aludel(helper, rig.aludel))),
                "Expected needs_heat_tier blocker, got " + blockerKey(aludel(helper, rig.aludel)));

        // Add bellows pointing at the heater, but without motion: still blocked.
        helper.setBlock(BELLOWS_POS, BlockRegistry.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, Direction.WEST));
        rescan(helper);
        tickRig(helper, 5);
        helper.assertTrue(aludel(helper, rig.aludel).getJob() == null, "Unpowered bellows must not satisfy refined gate");
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_heat_tier".equals(
                        blockerKey(aludel(helper, rig.aludel))),
                "Expected needs_heat_tier with unpowered bellows, got " + blockerKey(aludel(helper, rig.aludel)));

        // Give the bellows motion: now the refined gate opens and the batch finishes.
        BellowsBlockEntity bellows = helper.getBlockEntity(BELLOWS_POS, BellowsBlockEntity.class);
        bellows.setMotionRatio(1.0);
        tickRig(helper, 5);
        helper.assertTrue(aludel(helper, rig.aludel).getJob() != null, "Powered bellows must satisfy refined gate");
        tickRig(helper, 220);
        helper.assertTrue(collected(helper, rig.collector, ItemRegistry.REFINED_MERCURY.get()) == 1,
                "Bellows-heated aludel must produce refined mercury");

        // Mercurial heater also satisfies the refined gate without bellows.
        helper.setBlock(BELLOWS_POS, Blocks.AIR);
        helper.setBlock(rig.heater, BlockRegistry.MERCURIAL_HEATER.get());
        setMercurialFlux(helper, rig.heater, 1000);
        rescan(helper);
        insertInput(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get(), 4);
        tickRig(helper, 5);
        helper.assertTrue(aludel(helper, rig.aludel).getJob() != null, "Mercurial heater must satisfy refined gate");
        helper.succeed();
    }

    // 5. Sublimated gate: plain heater, missing coil, misaligned coil, empty flux, then enough flux.
    public static void sublimatedHeatGate(GameTestHelper helper) {
        Rig rig = buildRig(helper, false, false);
        insertInput(helper, rig.aludel, ItemRegistry.REFINED_MERCURY.get(), 4);
        tickRig(helper, 5);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_heat_tier".equals(
                        blockerKey(aludel(helper, rig.aludel))),
                "Sublimated on plain heater must report needs_heat_tier, got " + blockerKey(aludel(helper, rig.aludel)));
        helper.assertTrue(ItemUtil.getStack(aludel(helper, rig.aludel).input, 0).getCount() == 4,
                "Input must not be consumed without required heat tier");

        helper.setBlock(rig.heater, BlockRegistry.MERCURIAL_HEATER.get());
        setMercurialFlux(helper, rig.heater, 1000);
        rescan(helper);
        tickRig(helper, 5);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_flux_coil".equals(
                        blockerKey(aludel(helper, rig.aludel))),
                "Sublimated without coil must report needs_flux_coil, got " + blockerKey(aludel(helper, rig.aludel)));
        helper.assertTrue(ItemUtil.getStack(aludel(helper, rig.aludel).input, 0).getCount() == 4,
                "Input must not be consumed without a flux coil");

        helper.setBlock(rig.coil, BlockRegistry.FLUX_COIL.get().defaultBlockState().setValue(FluxCoilBlock.FACING, Direction.WEST));
        FluxCoilBlockEntity coil = helper.getBlockEntity(rig.coil, FluxCoilBlockEntity.class);
        coil.mercuryFlux.set(1000);
        rescan(helper);
        tickRig(helper, 5);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_flux_coil".equals(
                        blockerKey(aludel(helper, rig.aludel))),
                "Misaligned coil must report needs_flux_coil, got " + blockerKey(aludel(helper, rig.aludel)));

        helper.setBlock(rig.coil, BlockRegistry.FLUX_COIL.get().defaultBlockState().setValue(FluxCoilBlock.FACING, Direction.EAST));
        coil = helper.getBlockEntity(rig.coil, FluxCoilBlockEntity.class);
        coil.mercuryFlux.set(0);
        rescan(helper);
        tickRig(helper, 5);
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_flux".equals(
                        blockerKey(aludel(helper, rig.aludel))),
                "Empty coil must report needs_flux, got " + blockerKey(aludel(helper, rig.aludel)));
        helper.assertTrue(ItemUtil.getStack(aludel(helper, rig.aludel).input, 0).getCount() == 4,
                "Input must not be consumed without flux");

        coil.mercuryFlux.set(1000);
        tickRig(helper, 5);
        helper.assertTrue(aludel(helper, rig.aludel).getJob() != null,
                "Charged aligned coil must let the sublimated batch start");
        helper.succeed();
    }

    // 6. Cold heater and missing motion each block start without consuming input, and resume when fixed.
    public static void coldHeaterAndMissingMotion(GameTestHelper helper) {
        Rig rig = buildRig(helper, true, false);
        setMercurialFlux(helper, rig.heater, 0);
        insertInput(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get(), 4);
        tickRig(helper, 5);
        helper.assertTrue(aludel(helper, rig.aludel).getJob() == null, "Cold heater must not start a batch");
        helper.assertTrue(ItemUtil.getStack(aludel(helper, rig.aludel).input, 0).getCount() == 4,
                "Input must not be consumed while heater is cold");
        helper.assertTrue("theurgy.apparatus.incubation.blocked.cold".equals(
                        blockerKey(aludel(helper, rig.aludel))),
                "Expected cold blocker, got " + blockerKey(aludel(helper, rig.aludel)));

        setMercurialFlux(helper, rig.heater, 1000);
        setMotionAvailable(helper, false);
        tickRig(helper, 5);
        helper.assertTrue(aludel(helper, rig.aludel).getJob() == null, "Centrifuge without motion must not start a batch");
        helper.assertTrue(ItemUtil.getStack(aludel(helper, rig.aludel).input, 0).getCount() == 4,
                "Input must not be consumed without motion");
        helper.assertTrue("theurgy.apparatus.exaltation.blocked.no_motion".equals(
                        blockerKey(aludel(helper, rig.aludel))),
                "Expected no_motion blocker, got " + blockerKey(aludel(helper, rig.aludel)));

        setMotionAvailable(helper, true);
        tickRig(helper, 5);
        helper.assertTrue(aludel(helper, rig.aludel).getJob() != null, "Restored heat and motion must start the batch");
        helper.succeed();
    }

    // 7. Losing motion, heat or flux mid-job pauses without loss, and resuming finishes exactly once.
    public static void pauseAndResume(GameTestHelper helper) {
        Rig rig = buildRig(helper, true, true);
        setMercurialFlux(helper, rig.heater, 1000);
        FluxCoilBlockEntity coil = helper.getBlockEntity(rig.coil, FluxCoilBlockEntity.class);
        coil.mercuryFlux.set(1000);

        insertInput(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get(), 4);
        tickRig(helper, 20);
        AludelBlockEntity aludel = aludel(helper, rig.aludel);
        helper.assertTrue(aludel.getJob() != null && aludel.getJob().progress > 0, "Expected a running refined job");
        double progress = aludel.getJob().progress;

        setMotionAvailable(helper, false);
        tickRig(helper, 20);
        helper.assertTrue(Math.abs(aludel.getJob().progress - progress) < 1e-6, "Job must pause without motion");
        helper.assertTrue(!aludel.getBlockState().getValue(AludelBlock.ACTIVE), "Paused aludel must not be active");
        helper.assertTrue("theurgy.apparatus.exaltation.blocked.no_motion".equals(blockerKey(aludel)),
                "Expected no_motion blocker while paused, got " + blockerKey(aludel));

        setMotionAvailable(helper, true);
        tickRig(helper, 10);
        helper.assertTrue(aludel.getJob().progress > progress, "Job must resume when motion returns");
        progress = aludel.getJob().progress;

        setMercurialFlux(helper, rig.heater, 0);
        tickRig(helper, 20);
        helper.assertTrue(Math.abs(aludel.getJob().progress - progress) < 1e-6, "Job must pause without heat");
        helper.assertTrue("theurgy.apparatus.incubation.blocked.cold".equals(blockerKey(aludel)),
                "Expected cold blocker while paused, got " + blockerKey(aludel));

        setMercurialFlux(helper, rig.heater, 1000);
        tickRig(helper, 220);
        helper.assertTrue(collected(helper, rig.collector, ItemRegistry.REFINED_MERCURY.get()) == 1,
                "Resumed refined job must produce exactly 1 refined mercury");

        // Sublimated job pauses when the flux coil runs dry.
        insertInput(helper, rig.aludel, ItemRegistry.REFINED_MERCURY.get(), 4);
        tickRig(helper, 20);
        helper.assertTrue(aludel.getJob() != null && aludel.getJob().progress > 0, "Expected a running sublimated job");
        progress = aludel.getJob().progress;
        coil.mercuryFlux.set(0);
        tickRig(helper, 20);
        helper.assertTrue(Math.abs(aludel.getJob().progress - progress) < 1e-6, "Sublimated job must pause without flux");
        helper.assertTrue("theurgy.apparatus.incubation.blocked.needs_flux".equals(blockerKey(aludel)),
                "Expected needs_flux blocker while paused, got " + blockerKey(aludel));

        coil.mercuryFlux.set(2000);
        tickRig(helper, 410);
        helper.assertTrue(collected(helper, rig.collector, ItemRegistry.SUBLIMATED_MERCURY.get()) == 1,
                "Resumed sublimated job must produce exactly 1 sublimated mercury");
        helper.succeed();
    }

    // 8. Full collector blocks start; filling it mid-job stalls the finished batch until space frees up.
    public static void fullCollectorStalls(GameTestHelper helper) {
        Rig rig = buildRig(helper, true, false);
        setMercurialFlux(helper, rig.heater, 1000);
        fillCollector(helper, rig.collector, Items.COBBLESTONE);
        insertInput(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get(), 4);
        tickRig(helper, 10);
        AludelBlockEntity aludel = aludel(helper, rig.aludel);
        helper.assertTrue(aludel.getJob() == null, "Full collector must block starting a batch");
        helper.assertTrue(ItemUtil.getStack(aludel.input, 0).getCount() == 4, "Full collector must not consume input");
        helper.assertTrue("theurgy.apparatus.exaltation.blocked.collector_full".equals(blockerKey(aludel)),
                "Expected collector_full blocker, got " + blockerKey(aludel));

        // Empty collector, start job, then fill it before the job completes.
        CollectorBlockEntity collector = helper.getBlockEntity(rig.collector, CollectorBlockEntity.class);
        for (int i = 0; i < collector.output.size(); i++) {
            collector.output.set(i, ItemResource.EMPTY, 0);
        }
        tickRig(helper, 100);
        helper.assertTrue(aludel.getJob() != null && aludel.getJob().progress > 0 && !aludel.getJob().isDone(),
                "Expected running job before filling collector");
        fillCollector(helper, rig.collector, Items.COBBLESTONE);
        tickRig(helper, 150);
        helper.assertTrue(aludel.getJob() != null && aludel.getJob().isDone(),
                "Finished batch must wait in the aludel while collector is full");
        helper.assertTrue(collected(helper, rig.collector, ItemRegistry.REFINED_MERCURY.get()) == 0,
                "No refined mercury should be inserted into a full collector");
        helper.assertTrue("theurgy.apparatus.exaltation.blocked.collector_full".equals(blockerKey(aludel)),
                "Expected collector_full blocker while finished batch waits");

        for (int i = 0; i < collector.output.size(); i++) {
            collector.output.set(i, ItemResource.EMPTY, 0);
        }
        tickRig(helper, 2);
        helper.assertTrue(collected(helper, rig.collector, ItemRegistry.REFINED_MERCURY.get()) == 1,
                "Freed collector must receive the waiting refined mercury exactly once");
        helper.assertTrue(aludel.getJob() == null, "Job must clear after output");
        helper.succeed();
    }

    // 9. Breaking mid-job drops consumed and waiting ingredients exactly once.
    public static void breakMidJobDropsOnce(GameTestHelper helper) {
        Rig rig = buildRig(helper, true, false);
        setMercurialFlux(helper, rig.heater, 1000);
        insertInput(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get(), 8);
        tickRig(helper, 20);
        AludelBlockEntity aludel = aludel(helper, rig.aludel);
        helper.assertTrue(aludel.getJob() != null, "Expected in-flight job before breaking");
        helper.assertTrue(ItemUtil.getStack(aludel.input, 0).getCount() == 4, "Expected 4 crude waiting after batch start");

        BlockPos absPos = helper.absolutePos(rig.aludel);
        BlockState state = helper.getBlockState(rig.aludel);
        helper.getLevel().setBlock(absPos, Blocks.AIR.defaultBlockState(), 3);
        // Calling preRemoveSideEffects again must not duplicate the drop.
        aludel.preRemoveSideEffects(absPos, state);
        tickRig(helper, 5);

        int droppedCrude = droppedCount(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get());
        helper.assertTrue(droppedCrude == 8, "Expected exactly 8 crude mercury dropped (4 in-flight + 4 waiting), got " + droppedCrude);
        helper.assertTrue(droppedCount(helper, rig.aludel, ItemRegistry.REFINED_MERCURY.get()) == 0,
                "No refined mercury should drop from an unfinished batch");
        helper.assertTrue(helper.getLevel().getBlockEntity(absPos) == null, "Aludel block entity should be removed");
        helper.succeed();
    }

    // 10. Save/load keeps job progress, consumed ingredient, waiting input and heat tier; resumes without loss.
    public static void saveReloadMidJob(GameTestHelper helper) {
        Rig rig = buildRig(helper, true, false);
        setMercurialFlux(helper, rig.heater, 1000);
        insertInput(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get(), 8);
        tickRig(helper, 30);
        AludelBlockEntity aludel = aludel(helper, rig.aludel);
        helper.assertTrue(aludel.getJob() != null && aludel.getJob().progress > 0, "Expected running job before save");
        double savedProgress = aludel.getJob().progress;

        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = aludel.saveWithoutMetadata(registries);

        AludelBlockEntity detached = new AludelBlockEntity(helper.absolutePos(rig.aludel), aludel.getBlockState());
        detached.setLevel(helper.getLevel());
        detached.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
        helper.assertTrue(detached.getJob() != null, "Job must reload from saved tag");
        helper.assertTrue(Math.abs(detached.getJob().progress - savedProgress) < 1e-6, "Job progress must survive save/load");
        helper.assertTrue(detached.getJob().ingredient.is(ItemRegistry.CRUDE_MERCURY.get())
                        && detached.getJob().ingredient.getCount() == 4,
                "Job ingredient must survive save/load");
        helper.assertTrue(detached.getJob().result.is(ItemRegistry.REFINED_MERCURY.get())
                        && detached.getJob().result.getCount() == 1,
                "Job result must survive save/load");
        helper.assertTrue(detached.getJob().requiredHeat == MercuryTier.REFINED, "Job heat tier must survive save/load");
        helper.assertTrue(ItemUtil.getStack(detached.input, 0).getCount() == 4, "Waiting input must survive save/load");

        // Simulate a chunk unload/reload on the live block entity, then finish the job.
        aludel.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
        aludel.rescan();
        helper.assertTrue(aludel.getJob() != null && Math.abs(aludel.getJob().progress - savedProgress) < 1e-6,
                "Live reload must keep the job");
        for (int i = 0; i < 250 && collected(helper, rig.collector, ItemRegistry.REFINED_MERCURY.get()) == 0; i++) {
            tickRig(helper, 1);
        }
        helper.assertTrue(collected(helper, rig.collector, ItemRegistry.REFINED_MERCURY.get()) == 1,
                "Reloaded job must finish and output exactly once");
        helper.assertTrue(ItemUtil.getStack(aludel.input, 0).getCount() == 4,
                "The waiting batch must still be in input after the first finishes");
        helper.succeed();
    }

    // 11. Two aludel towers in one network run batches in parallel.
    public static void parallelTowers(GameTestHelper helper) {
        Rig rig = buildRig(helper, true, false);
        setMercurialFlux(helper, rig.heater, 1000);
        addSecondTower(helper, true);
        setMercurialFlux(helper, TOWER2_HEATER_POS, 1000);

        AludelBlockEntity tower1 = aludel(helper, rig.aludel);
        AludelBlockEntity tower2 = aludel(helper, TOWER2_ALUDEL_POS);
        insertInput(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get(), 8);
        tickRig(helper, 5);
        helper.assertTrue(tower1.getJob() != null, "First tower should hold a job");
        helper.assertTrue(tower2.getJob() != null, "Second tower should hold a parallel job");
        helper.assertTrue(ItemUtil.getStack(master(helper, rig.aludel).input, 0).isEmpty(),
                "All 8 crude should be claimed across both towers");
        tickRig(helper, 210);
        helper.assertTrue(collected(helper, rig.collector, ItemRegistry.REFINED_MERCURY.get()) == 2,
                "Both parallel towers should output 1 refined mercury each, got "
                        + collected(helper, rig.collector, ItemRegistry.REFINED_MERCURY.get()));
        helper.succeed();
    }

    // 12. Non-master ACTIVE state stays stable while the master drives both towers.
    public static void nonMasterActiveStable(GameTestHelper helper) {
        Rig rig = buildRig(helper, true, false);
        setMercurialFlux(helper, rig.heater, 1000);
        addSecondTower(helper, true);
        setMercurialFlux(helper, TOWER2_HEATER_POS, 1000);
        AludelBlockEntity tower1 = aludel(helper, rig.aludel);
        AludelBlockEntity tower2 = aludel(helper, TOWER2_ALUDEL_POS);
        insertInput(helper, rig.aludel, ItemRegistry.CRUDE_MERCURY.get(), 8);
        tickRig(helper, 5);
        helper.assertTrue(tower1.isMaster() && !tower2.isMaster(), "Lower tower should be master and second tower non-master");
        helper.assertTrue(tower2.getBlockState().getValue(AludelBlock.ACTIVE), "Non-master tower should start active");

        int flips = 0;
        boolean prev = tower2.getBlockState().getValue(AludelBlock.ACTIVE);
        for (int i = 0; i < 20; i++) {
            tower2.tickServer();
            boolean afterNonMaster = tower2.getBlockState().getValue(AludelBlock.ACTIVE);
            if (afterNonMaster != prev) {
                flips++;
                prev = afterNonMaster;
            }
            tower1.tickServer();
            boolean afterMaster = tower2.getBlockState().getValue(AludelBlock.ACTIVE);
            if (afterMaster != prev) {
                flips++;
                prev = afterMaster;
            }
        }
        helper.assertTrue(flips == 0, "Expected 0 ACTIVE flips on running non-master aludel, got " + flips);
        helper.succeed();
    }

    // 13. Both Hermetica placement preview layouts form valid machines.
    public static void previewLayouts(GameTestHelper helper) {
        // Minimal preview: heater on (1,1,1), aludel on it, centrifuge and collector to the east.
        helper.setBlock(new BlockPos(1, 1, 1), BlockRegistry.HEATER.get());
        helper.setBlock(new BlockPos(1, 2, 1), BlockRegistry.ALUDEL.get().defaultBlockState().setValue(AludelBlock.FACING, Direction.NORTH));
        helper.setBlock(new BlockPos(2, 2, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(3, 2, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(3, 1, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(4, 1, 1), BlockRegistry.CENTRIFUGE_MOTOR.get().defaultBlockState().setValue(CentrifugeMotorBlock.FACING, Direction.EAST));
        helper.setBlock(new BlockPos(4, 2, 1), BlockRegistry.CENTRIFUGE_CHAMBER.get());
        helper.setBlock(new BlockPos(4, 3, 1), BlockRegistry.CENTRIFUGE_CAP.get());
        helper.setBlock(new BlockPos(3, 2, 2), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(4, 2, 2), BlockRegistry.COLLECTOR.get());
        AludelBlockEntity minimal = aludel(helper, new BlockPos(1, 2, 1));
        minimal.rescan();
        helper.assertTrue(minimal.evaluate(minimal.getLastScan()).valid(),
                "Exaltation minimal preview layout must be valid, problems: " + minimal.evaluate(minimal.getLastScan()).problems());

        // Full preview in an offset region: mercurial heater, bellows, flux coil, centrifuge, collector.
        BlockPos h = new BlockPos(2, 1, 11);
        helper.setBlock(h, BlockRegistry.MERCURIAL_HEATER.get());
        helper.setBlock(new BlockPos(3, 1, 11), BlockRegistry.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, Direction.WEST));
        helper.setBlock(new BlockPos(4, 1, 11), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(5, 1, 11), BlockRegistry.CENTRIFUGE_MOTOR.get().defaultBlockState().setValue(CentrifugeMotorBlock.FACING, Direction.EAST));
        helper.setBlock(new BlockPos(1, 2, 11), BlockRegistry.FLUX_COIL.get().defaultBlockState().setValue(FluxCoilBlock.FACING, Direction.EAST));
        helper.setBlock(new BlockPos(2, 2, 11), BlockRegistry.ALUDEL.get().defaultBlockState().setValue(AludelBlock.FACING, Direction.NORTH));
        helper.setBlock(new BlockPos(3, 2, 11), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(4, 2, 11), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(5, 2, 11), BlockRegistry.CENTRIFUGE_CHAMBER.get());
        helper.setBlock(new BlockPos(5, 3, 11), BlockRegistry.CENTRIFUGE_CAP.get());
        helper.setBlock(new BlockPos(4, 2, 12), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(5, 2, 12), BlockRegistry.COLLECTOR.get());
        AludelBlockEntity full = aludel(helper, new BlockPos(2, 2, 11));
        full.rescan();
        helper.assertTrue(full.evaluate(full.getLastScan()).valid(),
                "Exaltation full preview layout must be valid, problems: " + full.evaluate(full.getLastScan()).problems());
        helper.assertTrue(full.getLastScan().getPartsWithRole(ApparatusRole.FLUX_COIL).size() == 1,
                "Full preview must include the flux coil in the network");
        helper.succeed();
    }

    // 14. Hand interactions: any-face insert, front empty-hand retrieval, capability insert, unknown item refused.
    public static void interactionsAndCapability(GameTestHelper helper) {
        Rig rig = buildRig(helper, true, false);
        AludelBlockEntity aludel = aludel(helper, rig.aludel);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos abs = helper.absolutePos(rig.aludel);
        BlockState state = helper.getLevel().getBlockState(abs);

        // Insert from the back face (any side works).
        BlockHitResult backHit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.SOUTH, abs, false);
        ItemStack crude = new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, crude);
        state.useItemOn(crude, helper.getLevel(), player, InteractionHand.MAIN_HAND, backHit);
        helper.assertTrue(ItemUtil.getStack(aludel.input, 0).is(ItemRegistry.CRUDE_MERCURY.get())
                        && ItemUtil.getStack(aludel.input, 0).getCount() == 4,
                "Right-click should insert 4 crude mercury");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "Inserted crude mercury should leave the hand");

        // Unknown item is refused and does not replace input.
        ItemStack stone = new ItemStack(Items.STONE, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, stone);
        state.useItemOn(stone, helper.getLevel(), player, InteractionHand.MAIN_HAND, backHit);
        helper.assertTrue(ItemUtil.getStack(aludel.input, 0).getCount() == 4
                        && ItemUtil.getStack(aludel.input, 0).is(ItemRegistry.CRUDE_MERCURY.get()),
                "Unknown item must not alter aludel input");
        helper.assertTrue(player.getMainHandItem().is(Items.STONE), "Unknown item must stay in hand");

        // Empty hand on non-front face does not take waiting input out.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        state.useWithoutItem(helper.getLevel(), player, backHit);
        helper.assertTrue(ItemUtil.getStack(aludel.input, 0).getCount() == 4,
                "Empty hand on non-front face must not remove waiting input");

        // Empty hand on front face takes waiting input out.
        BlockHitResult frontHit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        state.useWithoutItem(helper.getLevel(), player, frontHit);
        helper.assertTrue(ItemUtil.getStack(aludel.input, 0).isEmpty(), "Front empty-hand click must take waiting input out");
        helper.assertTrue(player.getInventory().countItem(ItemRegistry.CRUDE_MERCURY.get()) == 4,
                "Player must receive the 4 waiting crude mercury back");

        // Item capability (hopper/logistics) inserts through the master's insert-only input wrapper.
        var capability = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER, abs, state, aludel, null);
        helper.assertTrue(capability != null, "Aludel must expose an item handler capability");
        try (var tx = Transaction.openRoot()) {
            ItemStack remainder = ItemUtil.insertItemReturnRemaining(capability, 0,
                    new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 4), false, tx);
            helper.assertTrue(remainder.isEmpty(), "Item capability must accept valid crude mercury");
            tx.commit();
        }
        helper.assertTrue(ItemUtil.getStack(aludel.input, 0).getCount() == 4, "Capability insert must fill aludel input");
        helper.succeed();
    }
}
