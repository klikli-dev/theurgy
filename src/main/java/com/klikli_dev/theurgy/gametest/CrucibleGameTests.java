// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crucible.CrucibleBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.IncubationConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.content.recipe.CrucibleRecipe;
import com.klikli_dev.theurgy.content.recipe.SignatureIncubationRecipe;
import com.klikli_dev.theurgy.content.recipe.SulfurExtractionRecipe;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.klikli_dev.theurgy.gametest.MotionTestSupport.belt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.clearBelts;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.ensureBelt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.pulley;

/**
 * Game tests for THEURGY-35: Crucible, standalone Grinder, Wind-Up Hand Crank, brass gating, and yield rebalance.
 */
public final class CrucibleGameTests {

    private static final BlockPos CRUCIBLE_POS = new BlockPos(1, 2, 2);
    private static final BlockPos PIPE_POS = new BlockPos(2, 2, 2);
    private static final BlockPos GRINDER_POS = new BlockPos(3, 2, 2);
    private static final BlockPos CRANK_POS = new BlockPos(3, 2, 3);

    private CrucibleGameTests() {
    }

    private static void buildHeatedCrucible(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE_POS.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(CRUCIBLE_POS, BlockRegistry.CRUCIBLE.get());
    }

    private static void buildPipedGrinder(GameTestHelper helper, boolean withCrank) {
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.NORTH));
        if (withCrank) {
            helper.setBlock(CRANK_POS, BlockRegistry.HAND_CRANK.get().defaultBlockState()
                    .setValue(HandCrankBlock.FACING, Direction.NORTH));
        }
        helper.setBlock(PIPE_POS, BlockRegistry.BRASS_PIPE.get());
    }

    private static void buildSharedGrinderSetup(GameTestHelper helper) {
        BlockPos secondCrucible = new BlockPos(5, 2, 2);
        BlockPos secondPipe = new BlockPos(4, 2, 2);
        buildHeatedCrucible(helper);
        helper.setBlock(secondCrucible.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(secondCrucible, BlockRegistry.CRUCIBLE.get());
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.NORTH));
        helper.setBlock(CRANK_POS, BlockRegistry.HAND_CRANK.get().defaultBlockState()
                .setValue(HandCrankBlock.FACING, Direction.NORTH));
        helper.setBlock(PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(secondPipe, BlockRegistry.BRASS_PIPE.get());
    }

    public static void crucibleRefinesRawOreAt150Yield(GameTestHelper helper) {
        BlockPos heatPos = new BlockPos(2, 1, 2);
        BlockPos cruciblePos = new BlockPos(2, 2, 2);
        helper.setBlock(heatPos, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(cruciblePos, BlockRegistry.CRUCIBLE.get());

        CrucibleBlockEntity crucible = helper.getBlockEntity(cruciblePos, CrucibleBlockEntity.class);
        crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 2);

        // Slow speed: after 200 ticks (vanilla furnace duration) the first raw iron must NOT be done yet.
        for (int i = 0; i < 200; i++) {
            crucible.tickServer();
        }
        helper.assertTrue(crucible.hasActiveJob(), "Crucible must still be refining at tick 200");
        helper.assertTrue(ItemUtil.getStack(crucible.output, 0).isEmpty(), "Crucible must not finish before 400 ticks");

        // Complete the first raw iron (ticks 201..400): 150% -> 1 ingot out, 50% remainder.
        for (int i = 0; i < 200; i++) {
            crucible.tickServer();
        }
        ItemStack afterFirst = ItemUtil.getStack(crucible.output, 0);
        Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
        helper.assertTrue(afterFirst.is(Items.IRON_INGOT) && afterFirst.getCount() == 1,
                "First raw iron at 150% yield should produce 1 ingot, got " + afterFirst);
        helper.assertTrue(crucible.getYieldRemainder(ironId) == 50,
                "Expected 50% yield remainder after first raw iron, got " + crucible.getYieldRemainder(ironId));

        // Complete the second raw iron (ticks 401..800): 50% + 150% -> 2 more ingots = 3 total.
        for (int i = 0; i < 400; i++) {
            crucible.tickServer();
        }
        ItemStack afterSecond = ItemUtil.getStack(crucible.output, 0);
        helper.assertTrue(afterSecond.is(Items.IRON_INGOT) && afterSecond.getCount() == 3,
                "Two raw iron at 150% yield should produce 3 ingots total, got " + afterSecond);
        helper.assertTrue(crucible.getYieldRemainder(ironId) == 0,
                "Expected 0% remainder after two raw iron, got " + crucible.getYieldRemainder(ironId));
        helper.succeed();
    }

    public static void crucibleAllHeatSourcesSameSpeed(GameTestHelper helper) {
        BlockPos fireCrucible = new BlockPos(0, 2, 0);
        BlockPos campfireCrucible = new BlockPos(2, 2, 0);
        BlockPos lavaCrucible = new BlockPos(4, 2, 0);
        BlockPos heaterCrucible = new BlockPos(0, 2, 3);
        BlockPos unlitCrucible = new BlockPos(2, 2, 3);
        BlockPos unfueledCrucible = new BlockPos(4, 2, 3);

        helper.setBlock(fireCrucible.below(2), Blocks.NETHERRACK);
        helper.setBlock(fireCrucible.below(), Blocks.FIRE);
        helper.setBlock(campfireCrucible.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(lavaCrucible.below(), Blocks.LAVA);
        helper.setBlock(heaterCrucible.below(), BlockRegistry.HEATER.get());
        helper.setBlock(heaterCrucible.below().east(), BlockRegistry.BELLOWS.get().defaultBlockState()
                .setValue(BellowsBlock.FACING, Direction.WEST));
        helper.setBlock(unlitCrucible.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        helper.setBlock(unfueledCrucible.below(), BlockRegistry.HEATER.get());

        for (BlockPos pos : List.of(fireCrucible, campfireCrucible, lavaCrucible, heaterCrucible, unlitCrucible, unfueledCrucible)) {
            helper.setBlock(pos, BlockRegistry.CRUCIBLE.get());
            CrucibleBlockEntity be = helper.getBlockEntity(pos, CrucibleBlockEntity.class);
            be.input.set(0, ItemResource.of(new ItemStack(Items.RAW_COPPER)), 1);
        }

        HeaterBlockEntity heater = helper.getBlockEntity(heaterCrucible.below(), HeaterBlockEntity.class);
        heater.fuel.set(0, ItemResource.of(new ItemStack(Items.COAL)), 1);

        int ticks = 100;
        for (int i = 0; i < ticks; i++) {
            for (BlockPos pos : List.of(fireCrucible, campfireCrucible, lavaCrucible, heaterCrucible, unlitCrucible, unfueledCrucible)) {
                helper.getBlockEntity(pos, CrucibleBlockEntity.class).tickServer();
            }
            heater.tickServer();
        }

        double fireProg = helper.getBlockEntity(fireCrucible, CrucibleBlockEntity.class).getProgress();
        double campfireProg = helper.getBlockEntity(campfireCrucible, CrucibleBlockEntity.class).getProgress();
        double lavaProg = helper.getBlockEntity(lavaCrucible, CrucibleBlockEntity.class).getProgress();
        double heaterProg = helper.getBlockEntity(heaterCrucible, CrucibleBlockEntity.class).getProgress();

        helper.assertTrue(fireProg == ticks && campfireProg == ticks && lavaProg == ticks && heaterProg == ticks,
                "All valid heat sources (even Heater with bellows) must advance at exact rate 1.0/tick; got fire="
                        + fireProg + " campfire=" + campfireProg + " lava=" + lavaProg + " heater=" + heaterProg);
        helper.assertTrue(helper.getBlockEntity(unlitCrucible, CrucibleBlockEntity.class).getProgress() == 0.0,
                "Unlit campfire must not heat Crucible");
        helper.assertTrue(helper.getBlockEntity(unfueledCrucible, CrucibleBlockEntity.class).getProgress() == 0.0,
                "Unfueled Heater must not heat Crucible");

        // Idle crucible must not keep burning fuel from the Heater below it.
        CrucibleBlockEntity heaterBe = helper.getBlockEntity(heaterCrucible, CrucibleBlockEntity.class);
        for (int i = 0; i < 310; i++) {
            heaterBe.tickServer();
            heater.tickServer();
        }
        double burnBefore = heater.saveWithoutMetadata(helper.getLevel().registryAccess()).getDoubleOr("remainingBurn", 0);
        for (int i = 0; i < 20; i++) {
            heaterBe.tickServer();
            heater.tickServer();
        }
        double burnAfter = heater.saveWithoutMetadata(helper.getLevel().registryAccess()).getDoubleOr("remainingBurn", 0);
        helper.assertTrue(burnAfter == burnBefore,
                "Heater below idle Crucible must stop burning fuel; before=" + burnBefore + " after=" + burnAfter);
        helper.succeed();
    }

    public static void crucibleAlloysBrassAndNoCraftingRecipe(GameTestHelper helper) {
        Level level = helper.getLevel();
        CraftingInput craftInput = CraftingInput.of(2, 1, List.of(
                new ItemStack(Items.COPPER_INGOT),
                new ItemStack(ItemRegistry.ZINC_INGOT.get())
        ));
        var craftMatch = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, craftInput, level);
        helper.assertTrue(craftMatch.isEmpty() || !craftMatch.get().value().assemble(craftInput).is(ItemRegistry.BRASS_INGOT.get()),
                "Crafting table must no longer have a copper + zinc -> brass recipe");

        BlockPos cruciblePos = new BlockPos(2, 2, 2);
        helper.setBlock(cruciblePos.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(cruciblePos, BlockRegistry.CRUCIBLE.get());
        CrucibleBlockEntity crucible = helper.getBlockEntity(cruciblePos, CrucibleBlockEntity.class);
        crucible.input.set(0, ItemResource.of(new ItemStack(Items.COPPER_INGOT)), 1);
        crucible.input.set(1, ItemResource.of(new ItemStack(ItemRegistry.ZINC_INGOT.get())), 1);

        for (int i = 0; i < 200; i++) {
            crucible.tickServer();
        }
        ItemStack out = ItemUtil.getStack(crucible.output, 0);
        helper.assertTrue(out.is(ItemRegistry.BRASS_INGOT.get()) && out.getCount() == 2,
                "Expected copper + zinc in Crucible to produce 2 brass ingots, got " + out);
        helper.succeed();
    }

    public static void crucibleRejectsStone(GameTestHelper helper) {
        BlockPos cruciblePos = new BlockPos(2, 2, 2);
        helper.setBlock(cruciblePos.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(cruciblePos, BlockRegistry.CRUCIBLE.get());
        CrucibleBlockEntity crucible = helper.getBlockEntity(cruciblePos, CrucibleBlockEntity.class);

        helper.assertTrue(!crucible.acceptsAnyInput(new ItemStack(Items.STONE)), "Crucible must reject stone");
        helper.assertTrue(!crucible.acceptsAnyInput(new ItemStack(Items.COBBLESTONE)), "Crucible must reject cobblestone");
        helper.assertTrue(!crucible.input.isValid(0, ItemResource.of(new ItemStack(Items.STONE))),
                "Crucible input slot must reject stone");
        helper.assertTrue(!crucible.input.isValid(0, ItemResource.of(new ItemStack(Items.COBBLESTONE))),
                "Crucible input slot must reject cobblestone");
        helper.succeed();
    }

    public static void cruciblePlusGrinderAndHandCrankYields200(GameTestHelper helper) {
        buildHeatedCrucible(helper);
        buildPipedGrinder(helper, true);

        HandCrankBlockEntity crank = helper.getBlockEntity(CRANK_POS, HandCrankBlockEntity.class);
        // Proportional winding: 1 pulse = 80 ticks (4s), 15 pulses spaced 4 ticks (3s) = 1200 ticks (60s).
        int first = crank.wind(0L, null);
        helper.assertTrue(first == HandCrankBlockEntity.WIND_GAIN_PER_PULSE && crank.getWindTicks() == 80,
                "First wind pulse must add 80 ticks, got added=" + first + " total=" + crank.getWindTicks());
        for (int p = 1; p < 15; p++) {
            crank.wind(p * 4L, null);
        }
        helper.assertTrue(crank.getWindTicks() == HandCrankBlockEntity.MAX_WIND_TICKS,
                "15 wind pulses spaced 4 ticks must reach max wind (1200 ticks), got " + crank.getWindTicks());

        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        crucible.rescan();
        helper.assertTrue(grinder.isInMachine(), "Pipe-connected Grinder must be part of the Crucible machine");
        crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        helper.succeedWhen(() -> {
            ItemStack out = ItemUtil.getStack(crucible.output, 0);
            helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 2,
                    "Crucible + piped Grinder + Hand Crank should grind direct Crucible input first and yield 2 iron ingots, got " + out);
            Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
            helper.assertTrue(crucible.getYieldRemainder(ironId) == 0,
                    "200% yield from ground ore should leave no remainder, got " + crucible.getYieldRemainder(ironId));
        });
    }

    public static void handCrankWeightOnlyDropsWhileGrinding(GameTestHelper helper) {
        buildHeatedCrucible(helper);
        buildPipedGrinder(helper, true);

        HandCrankBlockEntity crank = helper.getBlockEntity(CRANK_POS, HandCrankBlockEntity.class);
        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        crank.wind(0L, null);
        crank.wind(4L, null);
        int startWind = crank.getWindTicks();
        helper.assertTrue(startWind == 160, "Expected 160 wind ticks after 2 pulses, got " + startWind);

        helper.runAfterDelay(40, () -> {
            helper.assertTrue(crank.getWindTicks() == startWind,
                    "Hand crank must not lose wind while Grinder is empty; before=" + startWind + " after=" + crank.getWindTicks());
            crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        });
        helper.runAfterDelay(60, () -> {
            int afterGrind = crank.getWindTicks();
            helper.assertTrue(Math.abs((startWind - afterGrind) - 20) <= 2,
                    "Expected wind to drop about 20 during 20 ticks of one grinder work; got " + (startWind - afterGrind));
            crucible.input.set(0, ItemResource.of(ItemStack.EMPTY), 0);
        });
        helper.runAfterDelay(80, () -> {
            int expectedAfter = startWind - 20;
            helper.assertTrue(Math.abs(crank.getWindTicks() - expectedAfter) <= 2,
                    "Hand crank must stop losing wind once work is gone; expected about " + expectedAfter + " got=" + crank.getWindTicks());
            helper.succeed();
        });
    }

    public static void cruciblePlusGrinderWorksWithBeltEngine(GameTestHelper helper) {
        BlockPos cruciblePos = CRUCIBLE_POS;
        BlockPos grinderPos = GRINDER_POS;
        BlockPos enginePos = new BlockPos(3, 2, 6);
        BlockPos pipePos = new BlockPos(2, 2, 6);
        BlockPos tankPos = new BlockPos(1, 2, 6);

        helper.setBlock(cruciblePos.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(cruciblePos, BlockRegistry.CRUCIBLE.get());
        helper.setBlock(grinderPos, BlockRegistry.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.NORTH));
        helper.setBlock(PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(enginePos, BlockRegistry.STEAM_ENGINE.get());
        helper.setBlock(pipePos, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(tankPos, BlockRegistry.TANK.get());

        BlockPos grinderPulley = pulley(helper, grinderPos, Direction.SOUTH);
        BlockPos enginePulley = pulley(helper, enginePos, Direction.NORTH);

        helper.runAfterDelay(2, () -> {
            helper.getBlockEntity(tankPos, TankBlockEntity.class).tank
                    .setFluid(new FluidStack(FluidRegistry.STEAM.get(), 4000));
            ensureBelt(helper, enginePulley, grinderPulley);
            helper.getBlockEntity(cruciblePos, CrucibleBlockEntity.class).input
                    .set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        });
        helper.succeedWhen(() -> {
            CrucibleBlockEntity crucible = helper.getBlockEntity(cruciblePos, CrucibleBlockEntity.class);
            GrinderBlockEntity grinder = helper.getBlockEntity(grinderPos, GrinderBlockEntity.class);
            ItemStack out = ItemUtil.getStack(crucible.output, 0);
            helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 2,
                    "Belt-driven Grinder connected to Crucible should yield 2 iron ingots from 1 raw iron, got " + out
                            + " waiting=" + crucible.isWaitingForGrind() + " input=" + ItemUtil.getStack(crucible.input, 0)
                            + " buffer=" + ItemUtil.getStack(crucible.groundInput, 0)
                            + " grinderRatio=" + grinder.getMotionRatio() + " grinderGround=" + grinder.getGround()
                            + " grinderState=" + grinder.getController());
        });
    }

    public static void crucibleAndCrankSaveLoad(GameTestHelper helper) {
        buildHeatedCrucible(helper);

        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        // Standalone first, so one unground raw iron leaves the 50% remainder this test saves.
        crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        for (int i = 0; i < 400; i++) {
            crucible.tickServer();
        }
        Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
        buildPipedGrinder(helper, true);
        crucible.groundInput.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        for (int i = 0; i < 50; i++) {
            crucible.tickServer();
        }
        CompoundTag crucibleTag = crucible.saveWithoutMetadata(helper.getLevel().registryAccess());

        CrucibleBlockEntity reloadedCrucible = new CrucibleBlockEntity(helper.absolutePos(CRUCIBLE_POS),
                BlockRegistry.CRUCIBLE.get().defaultBlockState());
        reloadedCrucible.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,
                helper.getLevel().registryAccess(), crucibleTag));
        helper.assertTrue(reloadedCrucible.getYieldRemainder(ironId) == 50,
                "yieldRemainders must survive save/load");
        helper.assertTrue(reloadedCrucible.hasActiveJob() && reloadedCrucible.isActiveFromGround()
                        && reloadedCrucible.getProgress() == 50.0,
                "Active job state must survive save/load");

        HandCrankBlockEntity crank = helper.getBlockEntity(CRANK_POS, HandCrankBlockEntity.class);
        crank.wind(0L, null);
        crank.wind(4L, null);
        crank.wind(8L, null);
        CompoundTag crankTag = crank.saveWithoutMetadata(helper.getLevel().registryAccess());
        HandCrankBlockEntity reloadedCrank = new HandCrankBlockEntity(helper.absolutePos(CRANK_POS),
                BlockRegistry.HAND_CRANK.get().defaultBlockState());
        reloadedCrank.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,
                helper.getLevel().registryAccess(), crankTag));
        helper.assertTrue(reloadedCrank.getWindTicks() == 240,
                "Hand crank windTicks must survive save/load, got " + reloadedCrank.getWindTicks());
        helper.succeed();
    }

    public static void crucibleAndCrankHudSnapshots(GameTestHelper helper) {
        helper.setBlock(CRUCIBLE_POS, BlockRegistry.CRUCIBLE.get());
        buildPipedGrinder(helper, true);

        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        crucible.rescan();
        grinder.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);

        helper.runAfterDelay(2, () -> {
            ApparatusHudSnapshot crucibleHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(CRUCIBLE_POS));
            helper.assertTrue(crucibleHud.hasController() && crucibleHud.valid() && !crucibleHud.standalone(),
                    "Crucible HUD snapshot must report a valid machine controller");
            helper.assertTrue(crucibleHud.blocker().isPresent()
                            && crucibleHud.blocker().get().getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.hud.crucible.no_heat"),
                    "Unheated Crucible HUD must report no_heat");

            ApparatusHudSnapshot crankHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(CRANK_POS));
            helper.assertTrue(crankHud.standalone(), "Hand Crank HUD snapshot must be standalone");
            helper.assertTrue(crankHud.blocker().isPresent()
                            && crankHud.blocker().get().getContents() instanceof TranslatableContents tc2
                            && tc2.getKey().equals("theurgy.apparatus.hud.hand_crank.unwound"),
                    "Unwound Hand Crank HUD must report unwound");

            ApparatusHudSnapshot grinderHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(GRINDER_POS));
            helper.assertTrue(grinderHud.hasController() && grinderHud.valid() && !grinderHud.standalone(),
                    "Piped Grinder HUD snapshot must report the Crucible machine");
            helper.assertTrue(grinderHud.blocker().isPresent()
                            && grinderHud.blocker().get().getContents() instanceof TranslatableContents tc3
                            && tc3.getKey().equals("theurgy.apparatus.hud.error.motion.hand_crank_unwound"),
                    "Grinder with work and an unwound crank must report the hand crank blocker, got "
                            + grinderHud.blocker().map(Component::getString));
            helper.succeed();
        });
    }

    public static void crucibleWorksStandaloneWithoutPipe(GameTestHelper helper) {
        BlockPos cruciblePos = new BlockPos(2, 2, 2);
        helper.setBlock(cruciblePos.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(cruciblePos, BlockRegistry.CRUCIBLE.get());
        CrucibleBlockEntity crucible = helper.getBlockEntity(cruciblePos, CrucibleBlockEntity.class);
        crucible.tickServer();

        ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(cruciblePos));
        helper.assertTrue(scan.isComplete(), "Standalone Crucible network must be complete");
        helper.assertTrue(scan.getPipes().isEmpty(), "Standalone Crucible network must have no pipes");
        helper.assertTrue(scan.getPartsWithRole(ApparatusRole.CRUCIBLE).size() == 1,
                "Standalone Crucible must be its own controller");
        helper.assertTrue(scan.getPartsWithRole(ApparatusRole.GRINDER).isEmpty(),
                "Standalone Crucible network must have no grinder");
        helper.assertTrue(crucible.evaluate(scan).valid(),
                "Standalone Crucible must be valid, problems=" + crucible.evaluate(scan).problems());

        crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        for (int i = 0; i < 400; i++) {
            crucible.tickServer();
        }
        ItemStack out = ItemUtil.getStack(crucible.output, 0);
        Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
        helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 1,
                "Standalone Crucible should yield 1 iron ingot from 1 raw iron at 150%, got " + out);
        helper.assertTrue(crucible.getYieldRemainder(ironId) == 50,
                "Standalone Crucible should leave 50% yield remainder, got " + crucible.getYieldRemainder(ironId));
        helper.succeed();
    }

    public static void grinderOnTopWithoutPipeGivesNoBonus(GameTestHelper helper) {
        BlockPos cruciblePos = new BlockPos(2, 2, 2);
        BlockPos grinderPos = cruciblePos.above();
        BlockPos crankPos = grinderPos.south();

        helper.setBlock(cruciblePos.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(cruciblePos, BlockRegistry.CRUCIBLE.get());
        helper.setBlock(grinderPos, BlockRegistry.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.NORTH));
        helper.setBlock(crankPos, BlockRegistry.HAND_CRANK.get().defaultBlockState()
                .setValue(HandCrankBlock.FACING, Direction.NORTH));

        CrucibleBlockEntity crucible = helper.getBlockEntity(cruciblePos, CrucibleBlockEntity.class);
        GrinderBlockEntity grinder = helper.getBlockEntity(grinderPos, GrinderBlockEntity.class);
        HandCrankBlockEntity crank = helper.getBlockEntity(crankPos, HandCrankBlockEntity.class);
        crank.wind(0L, null);
        int windBefore = crank.getWindTicks();
        crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        grinder.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);

        for (int i = 0; i < 400; i++) {
            grinder.tickServer();
            crank.tickServer();
            crucible.tickServer();
        }

        helper.assertTrue(!grinder.isInMachine() && !grinder.hasWork(),
                "Grinder on top of Crucible without a pipe must not be part of the machine");
        helper.assertTrue(ItemUtil.getStack(grinder.input, 0).getCount() == 1,
                "Grinder on top of Crucible without a pipe must keep its item");
        helper.assertTrue(grinder.getGround().isEmpty(),
                "Grinder on top of Crucible without a pipe must not grind");
        helper.assertTrue(crank.getWindTicks() == windBefore,
                "Hand crank must not lose wind while its disconnected Grinder cannot grind");
        ItemStack out = ItemUtil.getStack(crucible.output, 0);
        Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
        helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 1,
                "Crucible with a Grinder on top but no pipe must still only yield 1 ingot at 150%, got " + out);
        helper.assertTrue(crucible.getYieldRemainder(ironId) == 50,
                "Crucible with a Grinder on top but no pipe must use 150% yield, remainder=" + crucible.getYieldRemainder(ironId));
        helper.succeed();
    }

    public static void cruciblePipedGrinderWithoutPowerWaitsAndKeepsItems(GameTestHelper helper) {
        buildHeatedCrucible(helper);
        buildPipedGrinder(helper, false);

        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);

        crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        grinder.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        for (int i = 0; i < 10; i++) {
            crucible.tickServer();
        }
        helper.assertTrue(crucible.isWaitingForGrind(),
                "Direct input must wait for the connected unpowered Grinder instead of refining at 150%");
        helper.assertTrue(crucible.getGrindWaitReason() == CrucibleBlockEntity.GrindWaitReason.NO_POWER,
                "Waiting for an unpowered Grinder must report NO_POWER, got " + crucible.getGrindWaitReason());
        helper.assertTrue(componentKey(crucible.hudStatus().orElseThrow()).equals(
                        "theurgy.apparatus.hud.crucible.waiting_grind_no_power"),
                "HUD must name the Grinder wait reason no power");
        helper.assertTrue(crucible.describeStatus().stream().anyMatch(line -> componentKey(line).equals(
                        "theurgy.apparatus.crucible.status.waiting_grind_no_power")),
                "Diagnostics must name the Grinder wait reason no power");
        helper.assertTrue(ItemUtil.getStack(crucible.output, 0).isEmpty(), "No ingot may be produced while waiting");
        helper.assertTrue(ItemUtil.getStack(crucible.groundInput, 0).isEmpty(), "No ground ore may appear while waiting");
        helper.assertTrue(crucible.getYieldRemainder(ironId) == 0, "Waiting ore must not consume yield");
        helper.assertTrue(ItemUtil.getStack(crucible.input, 0).getCount() == 1, "Waiting raw ore must stay in the Crucible");
        helper.assertTrue(ItemUtil.getStack(grinder.input, 0).getCount() == 1 && grinder.getGround().isEmpty(),
                "Unpowered grinder must keep its own raw ore waiting");

        // Ground ore already in the grinder is still consumed at 200% without motion while direct ore waits.
        grinder.ground.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        for (int i = 0; i < 400; i++) {
            crucible.tickServer();
        }
        ItemStack afterGround = ItemUtil.getStack(crucible.output, 0);
        helper.assertTrue(afterGround.is(Items.IRON_INGOT) && afterGround.getCount() == 2,
                "Ground ore in the Grinder must still yield 2 ingots at 200% while direct ore waits, got " + afterGround);
        helper.assertTrue(crucible.getYieldRemainder(ironId) == 0,
                "Ground ore must use 200% yield, got remainder " + crucible.getYieldRemainder(ironId));
        helper.assertTrue(grinder.getGround().isEmpty(), "Ground ore should have been taken by the Crucible");
        helper.assertTrue(ItemUtil.getStack(grinder.input, 0).getCount() == 1,
                "Unpowered grinder must still keep its raw input");
        helper.assertTrue(crucible.isWaitingForGrind() && ItemUtil.getStack(crucible.input, 0).getCount() == 1,
                "Direct ore must still wait after the buffered ground ore was processed");
        helper.succeed();
    }

    public static void breakingPipeReturnsCrucibleToStandaloneWithoutItemLoss(GameTestHelper helper) {
        buildHeatedCrucible(helper);
        buildPipedGrinder(helper, false);

        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        grinder.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        grinder.ground.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        crucible.rescan();
        helper.assertTrue(grinder.isInMachine(), "Grinder must be part of the machine before the pipe breaks");

        helper.setBlock(PIPE_POS, Blocks.AIR);
        crucible.rescan();
        ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(CRUCIBLE_POS));
        helper.assertTrue(scan.isComplete() && scan.getPipes().isEmpty(),
                "After breaking the pipe the Crucible must be a standalone network");
        helper.assertTrue(scan.getPartsWithRole(ApparatusRole.GRINDER).isEmpty(),
                "Grinder must no longer be in the Crucible network");
        helper.assertTrue(crucible.evaluate(scan).valid(),
                "Crucible must be valid standalone after breaking the pipe, problems=" + crucible.evaluate(scan).problems());
        helper.assertTrue(!grinder.isInMachine() && !grinder.hasWork(),
                "Grinder must be disconnected after breaking the pipe");
        helper.assertTrue(ItemUtil.getStack(crucible.input, 0).getCount() == 1
                        && ItemUtil.getStack(grinder.input, 0).getCount() == 1
                        && grinder.getGround().getCount() == 1,
                "Breaking the pipe must not lose items in the Crucible or the Grinder");

        for (int i = 0; i < 400; i++) {
            grinder.tickServer();
            crucible.tickServer();
        }
        ItemStack out = ItemUtil.getStack(crucible.output, 0);
        Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
        helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 1,
                "Standalone Crucible after pipe break should yield 1 ingot at 150%, got " + out);
        helper.assertTrue(crucible.getYieldRemainder(ironId) == 50,
                "Standalone Crucible after pipe break should use 150% yield, got remainder " + crucible.getYieldRemainder(ironId));
        helper.assertTrue(ItemUtil.getStack(grinder.input, 0).getCount() == 1 && grinder.getGround().getCount() == 1,
                "Disconnected Grinder must keep its items after the pipe breaks");
        helper.succeed();
    }

    public static void crucibleDirectInputWaitsForUnpoweredGrinderThenYields200(GameTestHelper helper) {
        buildHeatedCrucible(helper);
        buildPipedGrinder(helper, true);
        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        HandCrankBlockEntity crank = helper.getBlockEntity(CRANK_POS, HandCrankBlockEntity.class);
        Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
        helper.runAfterDelay(2, () -> crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1));
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(crucible.isWaitingForGrind(),
                    "Direct ore must wait for the unwound Grinder crank");
            helper.assertTrue(crucible.getGrindWaitReason() == CrucibleBlockEntity.GrindWaitReason.NO_POWER,
                    "Unwound crank must report NO_POWER, got " + crucible.getGrindWaitReason());
            helper.assertTrue(componentKey(crucible.hudStatus().orElseThrow()).equals(
                            "theurgy.apparatus.hud.crucible.waiting_grind_no_power"),
                    "Waiting HUD must say no power");
            helper.assertTrue(ItemUtil.getStack(crucible.input, 0).getCount() == 1
                            && ItemUtil.getStack(crucible.groundInput, 0).isEmpty()
                            && ItemUtil.getStack(crucible.output, 0).isEmpty(),
                    "Waiting for power must keep the raw ore in the input slot and produce nothing");
            crank.setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(crucible.isWaitingForGrind(),
                    "Ore must stay committed to the Grinder while it is being ground");
            helper.assertTrue(crucible.getGrindWaitReason() == CrucibleBlockEntity.GrindWaitReason.BUSY,
                    "Powered Grinder working on the ore must report BUSY, got " + crucible.getGrindWaitReason());
            helper.assertTrue(componentKey(crucible.hudStatus().orElseThrow()).equals(
                            "theurgy.apparatus.hud.crucible.waiting_grind_busy"),
                    "Waiting HUD must say busy while the Grinder is grinding");
            helper.assertTrue(crucible.describeStatus().stream().anyMatch(line -> componentKey(line).equals(
                            "theurgy.apparatus.crucible.status.waiting_grind_busy")),
                    "Diagnostics must say busy while the Grinder is grinding");
        });
        helper.succeedWhen(() -> {
            ItemStack out = ItemUtil.getStack(crucible.output, 0);
            helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 2,
                    "Winding the crank on a waiting Crucible must grind the ore for 200% yield and give 2 ingots, got " + out);
            helper.assertTrue(crucible.getYieldRemainder(ironId) == 0,
                    "200% yield from ground ore must leave no remainder, got " + crucible.getYieldRemainder(ironId));
            helper.assertTrue(ItemUtil.getStack(crucible.input, 0).isEmpty(), "Raw ore must be consumed exactly once");
            helper.assertTrue(ItemUtil.getStack(crucible.groundInput, 0).isEmpty(), "Ground buffer must end empty");
            helper.assertTrue(!crucible.isWaitingForGrind(), "Crucible must stop waiting once ore is consumed");
        });
    }

    public static void crucibleCrankRunsOutMidGrindNoLossOrDuplication(GameTestHelper helper) {
        buildHeatedCrucible(helper);
        buildPipedGrinder(helper, true);
        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        HandCrankBlockEntity crank = helper.getBlockEntity(CRANK_POS, HandCrankBlockEntity.class);
        helper.runAfterDelay(2, () -> {
            // Enough work for 20 ticks of grinding; one raw ore needs 80 ticks.
            crank.setStoredWork(20 * GrinderBlockEntity.DEMAND);
            crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(crank.getStoredWork() <= 1e-9, "Crank should be empty mid-grind, work=" + crank.getStoredWork());
            helper.assertTrue(crucible.isWaitingForGrind(), "Input must stay committed to the Grinder path mid-grind");
            helper.assertTrue(ItemUtil.getStack(crucible.input, 0).getCount() == 1,
                    "Raw ore must still be in the Crucible input when the crank runs out");
            helper.assertTrue(ItemUtil.getStack(crucible.groundInput, 0).isEmpty(),
                    "No ground ore may appear before the grind finishes");
            helper.assertTrue(ItemUtil.getStack(crucible.output, 0).isEmpty() && !crucible.hasActiveJob(),
                    "No result may appear while the crank is empty");
            crank.setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
            helper.succeedWhen(() -> {
                Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
                ItemStack out = ItemUtil.getStack(crucible.output, 0);
                helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 2,
                        "Rewinding and resuming mid-grind must yield exactly 2 ingots, got " + out);
                helper.assertTrue(crucible.getYieldRemainder(ironId) == 0,
                        "Resumed grind must use 200% yield with no remainder, got " + crucible.getYieldRemainder(ironId));
                helper.assertTrue(ItemUtil.getStack(crucible.input, 0).isEmpty(), "Raw ore must be consumed exactly once");
                helper.assertTrue(ItemUtil.getStack(crucible.groundInput, 0).isEmpty(), "Ground buffer must end empty");
            });
        });
    }

    public static void crucibleAlloyAndBufferedGroundProceedWhileOreWaits(GameTestHelper helper) {
        buildSharedGrinderSetup(helper);
        BlockPos secondCruciblePos = new BlockPos(5, 2, 2);
        CrucibleBlockEntity first = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        CrucibleBlockEntity second = helper.getBlockEntity(secondCruciblePos, CrucibleBlockEntity.class);

        first.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        for (int i = 0; i < 5; i++) {
            first.tickServer();
        }
        helper.assertTrue(first.isWaitingForGrind(),
                "The first Crucible must commit its raw iron to the connected Grinder");
        helper.assertTrue(first.getGrindWaitReason() == CrucibleBlockEntity.GrindWaitReason.NO_POWER,
                "Without crank work the waiting Crucible must report NO_POWER");

        // Put buffered ground ore in the waiting Crucible and a ready alloy into the second Crucible.
        first.groundInput.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        second.input.set(0, ItemResource.of(new ItemStack(Items.COPPER_INGOT)), 1);
        second.input.set(1, ItemResource.of(new ItemStack(ItemRegistry.ZINC_INGOT.get())), 1);

        for (int i = 0; i < 410; i++) {
            first.tickServer();
            second.tickServer();
        }
        ItemStack firstOut = ItemUtil.getStack(first.output, 0);
        helper.assertTrue(firstOut.is(Items.IRON_INGOT) && firstOut.getCount() == 2,
                "Buffered ground ore must process at 200% while direct ore waits for the Grinder, got " + firstOut);
        helper.assertTrue(first.isWaitingForGrind() && ItemUtil.getStack(first.input, 0).getCount() == 1,
                "The direct raw iron must still be waiting for the Grinder after the buffered ground ore was refined");
        helper.assertTrue(first.getYieldRemainder(BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT)) == 0,
                "Buffered ground ore must use 200% yield without remainder");

        ItemStack secondOut = ItemUtil.getStack(second.output, 0);
        helper.assertTrue(secondOut.is(ItemRegistry.BRASS_INGOT.get()) && secondOut.getCount() == 2,
                "Copper and zinc alloying must never wait for the Grinder, got " + secondOut);
        helper.assertTrue(!second.isWaitingForGrind(), "Alloying copper and zinc must not commit to the Grinder");
        helper.succeed();
    }

    public static void crucibleWaitingDoesNotDrainCrankWhenGroundBufferFull(GameTestHelper helper) {
        buildHeatedCrucible(helper);
        buildPipedGrinder(helper, true);
        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        HandCrankBlockEntity crank = helper.getBlockEntity(CRANK_POS, HandCrankBlockEntity.class);

        helper.runAfterDelay(2, () -> crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1));
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(crucible.isWaitingForGrind(), "Raw ore must commit to the connected Grinder");
            crucible.groundInput.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 64);
            crucible.output.set(0, ItemResource.of(new ItemStack(Items.IRON_INGOT)), 64);
            crank.setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(crucible.isWaitingForGrind(), "The Crucible must still be waiting for its Grinder");
            helper.assertTrue(crucible.getGrindWaitReason() == CrucibleBlockEntity.GrindWaitReason.BUSY,
                    "Waiting without ground buffer room must report BUSY, got " + crucible.getGrindWaitReason());
            helper.assertTrue(componentKey(crucible.hudStatus().orElseThrow()).equals(
                            "theurgy.apparatus.hud.crucible.waiting_grind_busy"),
                    "HUD must report the busy wait reason");
            helper.assertTrue(crank.getStoredWork() == MotionConstants.HAND_CRANK_MAX_WORK,
                    "A waiting Crucible that cannot accept ground ore must not drain the Hand Crank, work=" + crank.getStoredWork());

            // Free the buffer again: the waiting Crucible must request motion and start grinding.
            crucible.groundInput.set(0, ItemResource.of(ItemStack.EMPTY), 0);
            crucible.output.set(0, ItemResource.of(ItemStack.EMPTY), 0);
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(crank.getStoredWork() < MotionConstants.HAND_CRANK_MAX_WORK,
                        "Once ground buffer room is available the waiting Crucible must request and use motion");
                helper.assertTrue(ItemUtil.getStack(crucible.input, 0).getCount() == 1
                                || ItemUtil.getStack(crucible.groundInput, 0).getCount() == 1,
                        "The waiting raw ore must stay present while motion starts");
                helper.succeed();
            });
        });
    }

    public static void crucibleRemovingNetworkWhileWaitingFallsBackTo150(GameTestHelper helper) {
        BlockPos firstCruciblePos = new BlockPos(1, 2, 2);
        BlockPos firstPipePos = new BlockPos(2, 2, 2);
        BlockPos firstGrinderPos = new BlockPos(3, 2, 2);
        buildHeatedPipedGrinder(helper, firstCruciblePos, firstPipePos, firstGrinderPos);
        CrucibleBlockEntity firstCrucible = helper.getBlockEntity(firstCruciblePos, CrucibleBlockEntity.class);
        firstCrucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        for (int i = 0; i < 5; i++) {
            firstCrucible.tickServer();
        }
        helper.assertTrue(firstCrucible.isWaitingForGrind(), "First Crucible must be waiting before the pipe is removed");
        helper.setBlock(firstPipePos, Blocks.AIR);
        for (int i = 0; i < 400; i++) {
            firstCrucible.tickServer();
        }
        assertDirectRefinedAt150(helper, firstCrucible, "Removing the pipe while waiting");

        BlockPos secondCruciblePos = new BlockPos(1, 2, 8);
        BlockPos secondPipePos = new BlockPos(2, 2, 8);
        BlockPos secondGrinderPos = new BlockPos(3, 2, 8);
        buildHeatedPipedGrinder(helper, secondCruciblePos, secondPipePos, secondGrinderPos);
        CrucibleBlockEntity secondCrucible = helper.getBlockEntity(secondCruciblePos, CrucibleBlockEntity.class);
        secondCrucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        for (int i = 0; i < 5; i++) {
            secondCrucible.tickServer();
        }
        helper.assertTrue(secondCrucible.isWaitingForGrind(), "Second Crucible must be waiting before the Grinder is removed");
        helper.setBlock(secondGrinderPos, Blocks.AIR);
        for (int i = 0; i < 400; i++) {
            secondCrucible.tickServer();
        }
        assertDirectRefinedAt150(helper, secondCrucible, "Removing the Grinder while waiting");
        helper.succeed();
    }

    public static void crucibleRemovingNetworkMidGrindFallsBackTo150(GameTestHelper helper) {
        BlockPos firstCruciblePos = new BlockPos(1, 2, 2);
        BlockPos firstPipePos = new BlockPos(2, 2, 2);
        BlockPos firstGrinderPos = new BlockPos(3, 2, 2);
        buildHeatedPipedGrinder(helper, firstCruciblePos, firstPipePos, firstGrinderPos);
        CrucibleBlockEntity firstCrucible = helper.getBlockEntity(firstCruciblePos, CrucibleBlockEntity.class);
        GrinderBlockEntity firstGrinder = helper.getBlockEntity(firstGrinderPos, GrinderBlockEntity.class);
        firstCrucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        for (int i = 0; i < 5; i++) {
            firstCrucible.tickServer();
        }
        helper.assertTrue(firstCrucible.isWaitingForGrind(), "First Crucible must be waiting before partial grinding");
        ApparatusNetwork firstScan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(firstCruciblePos));
        for (int i = 0; i < 20; i++) {
            firstGrinder.serveCrucibles(firstScan, 1.0);
        }
        helper.assertTrue(firstCrucible.isWaitingForGrind() && ItemUtil.getStack(firstCrucible.input, 0).getCount() == 1,
                "Partial grinding must keep the raw ore in the Crucible input");
        helper.assertTrue(ItemUtil.getStack(firstCrucible.groundInput, 0).isEmpty(),
                "Partial grinding must not create ground ore yet");
        helper.setBlock(firstPipePos, Blocks.AIR);
        for (int i = 0; i < 400; i++) {
            firstCrucible.tickServer();
        }
        assertDirectRefinedAt150(helper, firstCrucible, "Removing the pipe mid-grind");

        BlockPos secondCruciblePos = new BlockPos(1, 2, 8);
        BlockPos secondPipePos = new BlockPos(2, 2, 8);
        BlockPos secondGrinderPos = new BlockPos(3, 2, 8);
        buildHeatedPipedGrinder(helper, secondCruciblePos, secondPipePos, secondGrinderPos);
        CrucibleBlockEntity secondCrucible = helper.getBlockEntity(secondCruciblePos, CrucibleBlockEntity.class);
        GrinderBlockEntity secondGrinder = helper.getBlockEntity(secondGrinderPos, GrinderBlockEntity.class);
        secondCrucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        for (int i = 0; i < 5; i++) {
            secondCrucible.tickServer();
        }
        helper.assertTrue(secondCrucible.isWaitingForGrind(), "Second Crucible must be waiting before partial grinding");
        ApparatusNetwork secondScan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(secondCruciblePos));
        for (int i = 0; i < 20; i++) {
            secondGrinder.serveCrucibles(secondScan, 1.0);
        }
        helper.assertTrue(secondCrucible.isWaitingForGrind() && ItemUtil.getStack(secondCrucible.input, 0).getCount() == 1,
                "Second partial grinding must keep the raw ore in the Crucible input");
        helper.setBlock(secondGrinderPos, Blocks.AIR);
        for (int i = 0; i < 400; i++) {
            secondCrucible.tickServer();
        }
        assertDirectRefinedAt150(helper, secondCrucible, "Removing the Grinder mid-grind");
        helper.succeed();
    }

    public static void crucibleNotLoadedScanKeepsWaitingForGrinder(GameTestHelper helper) {
        buildHeatedCrucible(helper);
        buildPipedGrinder(helper, false);
        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 1);
        for (int i = 0; i < 5; i++) {
            crucible.tickServer();
        }
        helper.assertTrue(crucible.isWaitingForGrind(), "Raw ore must wait for the connected Grinder");
        crucible.rescan();
        ApparatusNetwork notLoaded = ApparatusNetwork.scan(helper.getLevel(), new BlockPos(1_000_000, 2, 1_000_000));
        helper.assertTrue(notLoaded.getStatus() == ApparatusNetwork.Status.NOT_LOADED,
                "Far unloaded position must produce a NOT_LOADED scan");
        setLastScan(crucible, notLoaded);
        for (int i = 0; i < 3; i++) {
            crucible.tickServer();
        }
        helper.assertTrue(crucible.isWaitingForGrind(),
                "A NOT_LOADED network scan must not be treated as no Grinder connected");
        helper.assertTrue(ItemUtil.getStack(crucible.input, 0).getCount() == 1
                        && ItemUtil.getStack(crucible.groundInput, 0).isEmpty()
                        && ItemUtil.getStack(crucible.output, 0).isEmpty(),
                "A NOT_LOADED scan must keep the waiting ore untouched and not fall back to 150%");
        helper.succeed();
    }

    public static void crucibleWaitingCruciblesGetTurnWithHopperFeedingGrinder(GameTestHelper helper) {
        buildSharedGrinderSetup(helper);
        BlockPos secondCruciblePos = new BlockPos(5, 2, 2);
        CrucibleBlockEntity first = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        CrucibleBlockEntity second = helper.getBlockEntity(secondCruciblePos, CrucibleBlockEntity.class);
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        HandCrankBlockEntity crank = helper.getBlockEntity(CRANK_POS, HandCrankBlockEntity.class);
        BlockPos hopperPos = GRINDER_POS.above();
        helper.setBlock(hopperPos, Blocks.HOPPER.defaultBlockState());

        helper.runAfterDelay(2, () -> {
            HopperBlockEntity hopper = helper.getBlockEntity(hopperPos, HopperBlockEntity.class);
            for (int slot = 0; slot < hopper.getContainerSize(); slot++) {
                hopper.setItem(slot, new ItemStack(Items.RAW_IRON, 64));
            }
            // Keep the Grinder's own slots completely full/busy while the hopper keeps trying to feed it.
            grinder.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 64);
            grinder.ground.set(0, ItemResource.of(new ItemStack(Items.STONE)), 1);
            first.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 2);
            second.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 2);
            crank.setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
        });
        helper.runAfterDelay(4, () -> helper.succeedWhen(() -> {
            Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
            ItemStack firstOut = ItemUtil.getStack(first.output, 0);
            ItemStack secondOut = ItemUtil.getStack(second.output, 0);
            helper.assertTrue(ItemUtil.getStack(first.input, 0).isEmpty() && ItemUtil.getStack(second.input, 0).isEmpty(),
                    "Both Crucibles must eventually get their turn on the Grinder even with the hopper constantly feeding it");
            helper.assertTrue(firstOut.is(Items.IRON_INGOT) && firstOut.getCount() == 4,
                    "First Crucible must receive 4 ingots from its 2 waiting raw iron at 200%, got " + firstOut);
            helper.assertTrue(secondOut.is(Items.IRON_INGOT) && secondOut.getCount() == 4,
                    "Second Crucible must receive 4 ingots from its 2 waiting raw iron at 200%, got " + secondOut);
            helper.assertTrue(first.getYieldRemainder(ironId) == 0 && second.getYieldRemainder(ironId) == 0,
                    "Both Crucibles must get the 200% ground yield");
            helper.assertTrue(ItemUtil.getStack(first.groundInput, 0).isEmpty()
                            && ItemUtil.getStack(second.groundInput, 0).isEmpty(),
                    "Both Crucibles must finish their buffered ground ore");
        }));
    }

    private static void buildHeatedPipedGrinder(GameTestHelper helper, BlockPos cruciblePos, BlockPos pipePos, BlockPos grinderPos) {
        helper.setBlock(cruciblePos.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(cruciblePos, BlockRegistry.CRUCIBLE.get());
        helper.setBlock(grinderPos, BlockRegistry.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.NORTH));
        helper.setBlock(pipePos, BlockRegistry.BRASS_PIPE.get());
    }

    private static void assertDirectRefinedAt150(GameTestHelper helper, CrucibleBlockEntity crucible, String context) {
        Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
        ItemStack out = ItemUtil.getStack(crucible.output, 0);
        helper.assertTrue(out.is(Items.IRON_INGOT) && out.getCount() == 1,
                context + " must refine the ore directly into exactly 1 ingot at 150%, got " + out);
        helper.assertTrue(crucible.getYieldRemainder(ironId) == 50,
                context + " must use the 150% yield and leave 50% remainder, got " + crucible.getYieldRemainder(ironId));
        helper.assertTrue(ItemUtil.getStack(crucible.input, 0).isEmpty()
                        && ItemUtil.getStack(crucible.groundInput, 0).isEmpty(),
                context + " must consume the raw ore exactly once without leaving ground ore behind");
        helper.assertTrue(!crucible.isWaitingForGrind(), context + " must clear the waiting Grinder state");
    }

    private static void setLastScan(CrucibleBlockEntity crucible, ApparatusNetwork network) {
        try {
            Field field = ApparatusControllerBlockEntity.class.getDeclaredField("lastScan");
            field.setAccessible(true);
            field.set(crucible, network);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("Could not inject lastScan for the NOT_LOADED test", e);
        }
    }

    private static String componentKey(Component component) {
        return component.getContents() instanceof TranslatableContents tc ? tc.getKey() : component.getString();
    }

    public static void handCrankDrivesPumpDirectly(GameTestHelper helper) {
        BlockPos pumpPos = new BlockPos(10, 2, 6);
        BlockPos crankPos = pumpPos.east();
        helper.setBlock(pumpPos.below(), Blocks.WATER.defaultBlockState());
        helper.setBlock(pumpPos, BlockRegistry.PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.NORTH));
        helper.setBlock(crankPos, BlockRegistry.HAND_CRANK.get().defaultBlockState().setValue(HandCrankBlock.FACING, Direction.WEST));

        PumpBlockEntity pump = helper.getBlockEntity(pumpPos, PumpBlockEntity.class);
        HandCrankBlockEntity crank = helper.getBlockEntity(crankPos, HandCrankBlockEntity.class);
        helper.runAfterDelay(2, () -> {
            crank.setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
            pump.resetCycle();
            pump.tank.setFluid(FluidStack.EMPTY);
        });
        helper.runAfterDelay(22, () -> {
            double workUsed = MotionConstants.HAND_CRANK_MAX_WORK - crank.getStoredWork();
            helper.assertTrue(pump.getMotionRatio() == 1,
                    "A pump with a mounted Hand Crank must run at full ratio, got " + pump.getMotionRatio());
            helper.assertTrue(pump.tank.getFluidAmount() > 20 * PumpBlockEntity.PASSIVE_PUMP_PER_TICK * 4,
                    "A crank-driven pump must pump faster than passive, got " + pump.tank.getFluidAmount());
            helper.assertTrue(Math.abs(workUsed - 20 * PumpBlockEntity.DEMAND) <= 2,
                    "Crank work must drain with the pump's delivered 2 units per tick, used " + workUsed);
            helper.succeed();
        });
    }

    public static void handCrankDrivesPumpThroughPulleyAndBelt(GameTestHelper helper) {
        BlockPos pumpPos = new BlockPos(4, 2, 6);
        BlockPos pumpPulleyPos = pumpPos.east();
        BlockPos crankPulleyPos = new BlockPos(8, 2, 6);
        BlockPos crankPos = new BlockPos(9, 2, 6);
        BlockPos gearboxPos = new BlockPos(10, 2, 6);

        helper.setBlock(pumpPos.below(), Blocks.WATER.defaultBlockState());
        helper.setBlock(pumpPos, BlockRegistry.PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.NORTH));
        helper.setBlock(pumpPulleyPos, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.WEST));
        helper.setBlock(gearboxPos, BlockRegistry.GEARBOX.get());
        helper.setBlock(crankPos, BlockRegistry.HAND_CRANK.get().defaultBlockState().setValue(HandCrankBlock.FACING, Direction.EAST));
        helper.setBlock(crankPulleyPos, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.EAST));

        PumpBlockEntity pump = helper.getBlockEntity(pumpPos, PumpBlockEntity.class);
        HandCrankBlockEntity crank = helper.getBlockEntity(crankPos, HandCrankBlockEntity.class);
        helper.runAfterDelay(1, () -> {
            clearBelts(helper);
            belt(helper, pumpPulleyPos, crankPulleyPos);
        });
        helper.runAfterDelay(2, () -> {
            crank.setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
            pump.resetCycle();
            pump.tank.setFluid(FluidStack.EMPTY);
        });
        helper.runAfterDelay(22, () -> {
            double workUsed = MotionConstants.HAND_CRANK_MAX_WORK - crank.getStoredWork();
            helper.assertTrue(pump.getMotionRatio() == 1,
                    "A pump belted to a Hand Crank pulley must run at full ratio, got " + pump.getMotionRatio());
            helper.assertTrue(pump.tank.getFluidAmount() > 20 * PumpBlockEntity.PASSIVE_PUMP_PER_TICK * 4,
                    "A crank-belted pump must pump faster than passive, got " + pump.tank.getFluidAmount());
            helper.assertTrue(Math.abs(workUsed - 20 * PumpBlockEntity.DEMAND) <= 4,
                    "Crank work must drain with the pump's delivered motion, used " + workUsed + " demand="
                            + pump.getMotionDemand(new MotionContext(helper.getLevel(),
                            ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(pumpPos)))));
            helper.succeed();
        });
    }

    public static void handCrankIsUsedAfterFuelEngineInSameGroup(GameTestHelper helper) {
        BlockPos crankPos = new BlockPos(3, 2, 1);
        BlockPos enginePos = new BlockPos(3, 2, 6);
        BlockPos enginePipe = new BlockPos(2, 2, 6);
        BlockPos tankPos = new BlockPos(1, 2, 6);
        buildHeatedCrucible(helper);
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get().defaultBlockState().setValue(GrinderBlock.FACING, Direction.NORTH));
        helper.setBlock(PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(crankPos, BlockRegistry.HAND_CRANK.get().defaultBlockState().setValue(HandCrankBlock.FACING, Direction.SOUTH));
        helper.setBlock(enginePos, BlockRegistry.STEAM_ENGINE.get());
        helper.setBlock(enginePipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(tankPos, BlockRegistry.TANK.get());
        BlockPos grinderPulley = pulley(helper, GRINDER_POS, Direction.SOUTH);
        BlockPos enginePulley = pulley(helper, enginePos, Direction.NORTH);

        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        HandCrankBlockEntity crank = helper.getBlockEntity(crankPos, HandCrankBlockEntity.class);
        TankBlockEntity tank = helper.getBlockEntity(tankPos, TankBlockEntity.class);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            tank.tank.setFluid(new FluidStack(FluidRegistry.STEAM.get(), 4000));
            belt(helper, grinderPulley, enginePulley);
            crank.setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
            crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 64);
        });
        helper.runAfterDelay(32, () -> {
            helper.assertTrue(crank.getStoredWork() == MotionConstants.HAND_CRANK_MAX_WORK,
                    "A steam engine must cover the demand before the Hand Crank drains, used "
                            + (MotionConstants.HAND_CRANK_MAX_WORK - crank.getStoredWork()));
            tank.tank.setFluid(FluidStack.EMPTY);
            helper.runAfterDelay(40, () -> {
                helper.assertTrue(crank.getStoredWork() < MotionConstants.HAND_CRANK_MAX_WORK,
                        "Once the steam engine is empty the Hand Crank must take over, left " + crank.getStoredWork());
                helper.succeed();
            });
        });
    }

    public static void handCrankLastsSixtySecondsForOneGrinder(GameTestHelper helper) {
        buildHeatedCrucible(helper);
        buildPipedGrinder(helper, true);
        CrucibleBlockEntity crucible = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        HandCrankBlockEntity crank = helper.getBlockEntity(CRANK_POS, HandCrankBlockEntity.class);
        helper.runAfterDelay(2, () -> {
            crucible.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 64);
            crank.setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
        });
        helper.runAfterDelay(2 + 1190, () -> helper.assertTrue(crank.getStoredWork() > 1e-9,
                "A full Hand Crank must still have work after 1190 ticks, left " + crank.getStoredWork()));
        helper.runAfterDelay(2 + 1210, () -> {
            helper.assertTrue(crank.getStoredWork() <= 1e-9,
                    "A full Hand Crank must be empty after 1210 ticks for one Grinder at 4 units, left " + crank.getStoredWork());
            helper.succeed();
        });
    }

    public static void handCrankLastsAboutHalfForTwoCrucibles(GameTestHelper helper) {
        buildSharedGrinderSetup(helper);
        BlockPos secondCruciblePos = new BlockPos(5, 2, 2);
        CrucibleBlockEntity first = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        CrucibleBlockEntity second = helper.getBlockEntity(secondCruciblePos, CrucibleBlockEntity.class);
        HandCrankBlockEntity crank = helper.getBlockEntity(CRANK_POS, HandCrankBlockEntity.class);
        helper.runAfterDelay(2, () -> {
            first.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 64);
            second.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 64);
            crank.setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
        });
        helper.runAfterDelay(2 + 590, () -> helper.assertTrue(crank.getStoredWork() > 1e-9,
                "Two working Crucibles must still use a full crank after 590 ticks, left " + crank.getStoredWork()));
        helper.runAfterDelay(2 + 610, () -> {
            helper.assertTrue(crank.getStoredWork() <= 1e-9,
                    "Two working Crucibles demand 8 units, so a full Hand Crank must be empty by 610 ticks, left " + crank.getStoredWork());
            helper.succeed();
        });
    }

    public static void twoCruciblesShareOneGrinderFairly(GameTestHelper helper) {
        buildSharedGrinderSetup(helper);
        BlockPos secondCruciblePos = new BlockPos(5, 2, 2);
        CrucibleBlockEntity first = helper.getBlockEntity(CRUCIBLE_POS, CrucibleBlockEntity.class);
        CrucibleBlockEntity second = helper.getBlockEntity(secondCruciblePos, CrucibleBlockEntity.class);
        HandCrankBlockEntity crank = helper.getBlockEntity(CRANK_POS, HandCrankBlockEntity.class);
        helper.runAfterDelay(2, () -> {
            first.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 2);
            second.input.set(0, ItemResource.of(new ItemStack(Items.RAW_IRON)), 2);
            crank.setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
        });
        helper.runAfterDelay(4, () -> helper.succeedWhen(() -> {
            Identifier ironId = BuiltInRegistries.ITEM.getKey(Items.IRON_INGOT);
            ItemStack firstOut = ItemUtil.getStack(first.output, 0);
            ItemStack secondOut = ItemUtil.getStack(second.output, 0);
            helper.assertTrue(firstOut.is(Items.IRON_INGOT) && firstOut.getCount() == 4,
                    "First Crucible should get its fair share (4 ingots from 2 raw iron at 200%), got " + firstOut);
            helper.assertTrue(secondOut.is(Items.IRON_INGOT) && secondOut.getCount() == 4,
                    "Second Crucible should get its fair share (4 ingots from 2 raw iron at 200%), got " + secondOut);
            helper.assertTrue(first.getYieldRemainder(ironId) == 0 && second.getYieldRemainder(ironId) == 0,
                    "Ground ore from the shared Grinder must use 200% yield for both Crucibles");
            helper.assertTrue(ItemUtil.getStack(first.input, 0).isEmpty() && ItemUtil.getStack(second.input, 0).isEmpty(),
                    "Both Crucibles' raw ore should be consumed");
        }));
    }

    public static void properSetupYieldTableAndCheapSulfur(GameTestHelper helper) {
        Level level = helper.getLevel();
        var access = level.registryAccess();
        var sulfurRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SULFUR_EXTRACTION.get(), level);
        var sigRecipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.SIGNATURE_INCUBATION.get(), level);

        // Verify raw ore sulfur yields equal 4x the corresponding ingot's incubation signature sulfur cost.
        assertRawYieldFourTimes(helper, sulfurRecipes, sigRecipes, Items.RAW_COPPER, Items.COPPER_INGOT);
        assertRawYieldFourTimes(helper, sulfurRecipes, sigRecipes, Items.RAW_IRON, Items.IRON_INGOT);
        assertRawYieldFourTimes(helper, sulfurRecipes, sigRecipes, Items.RAW_GOLD, Items.GOLD_INGOT);
        assertRawYieldFourTimes(helper, sulfurRecipes, sigRecipes, ItemRegistry.RAW_ZINC.get(), ItemRegistry.ZINC_INGOT.get());

        // Verify incubation yield tiers: 50% (2 ingots), 75% (3 ingots), 100% (4 ingots).
        helper.assertTrue(IncubationConstants.computeYieldPercent(false, false) == 50, "Basic incubation must be 50%");
        helper.assertTrue(IncubationConstants.computeYieldPercent(true, false) == 75, "+Pelican incubation must be 75%");
        helper.assertTrue(IncubationConstants.computeYieldPercent(true, true) == 100, "+Pelican+Mold incubation must be 100%");

        // Verify cheap sulfur sources are quartered.
        assertCheapSulfur(helper, sulfurRecipes, new ItemStack(Items.STONE), 4, ItemRegistry.FIXATIVE_SULFUR.get(), 1);
        assertCheapSulfur(helper, sulfurRecipes, new ItemStack(Items.COBBLESTONE), 4, ItemRegistry.FIXATIVE_SULFUR.get(), 1);
        assertCheapSulfur(helper, sulfurRecipes, new ItemStack(Items.SAND), 4, ItemRegistry.VITREOUS_SULFUR.get(), 1);
        assertCheapSulfur(helper, sulfurRecipes, new ItemStack(Items.CLAY), 1, ItemRegistry.FIXATIVE_SULFUR.get(), 1);
        assertCheapSulfur(helper, sulfurRecipes, new ItemStack(Items.GLASS), 4, ItemRegistry.VITREOUS_SULFUR.get(), 1);
        assertCheapSulfur(helper, sulfurRecipes, new ItemStack(Items.GLOWSTONE), 1, ItemRegistry.SOLAR_SULFUR.get(), 1);

        helper.succeed();
    }

    public static void machineRecipesRequireTheurgyAlchemicalBrass(GameTestHelper helper) {
        ItemStack brassIngot = new ItemStack(ItemRegistry.BRASS_INGOT.get());
        ItemStack brassNugget = new ItemStack(ItemRegistry.BRASS_NUGGET.get());
        ItemStack brassBlock = new ItemStack(ItemRegistry.BRASS_BLOCK.get());
        Ingredient exactIngot = Ingredient.of(ItemRegistry.BRASS_INGOT.get());
        Ingredient exactNugget = Ingredient.of(ItemRegistry.BRASS_NUGGET.get());
        Ingredient exactBlock = Ingredient.of(ItemRegistry.BRASS_BLOCK.get());

        Set<String> ingotRecipes = new HashSet<>();
        Set<String> nuggetRecipes = new HashSet<>();
        Set<String> blockRecipes = new HashSet<>();

        for (var holder : helper.getLevel().getServer().getRecipeManager().recipeMap().byType(RecipeType.CRAFTING)) {
            if (!holder.id().identifier().getNamespace().equals(Theurgy.MODID)) {
                continue;
            }
            String path = holder.id().identifier().getPath();
            for (Ingredient ingredient : holder.value().placementInfo().ingredients()) {
                if (ingredient.test(brassIngot)) {
                    helper.assertTrue(ingredient.equals(exactIngot)
                                    && !(ingredient.display() instanceof SlotDisplay.TagSlotDisplay),
                            "Recipe " + path + " must require theurgy:brass_ingot directly, not a tag");
                    ingotRecipes.add(path);
                }
                if (ingredient.test(brassNugget)) {
                    helper.assertTrue(ingredient.equals(exactNugget)
                                    && !(ingredient.display() instanceof SlotDisplay.TagSlotDisplay),
                            "Recipe " + path + " must require theurgy:brass_nugget directly, not a tag");
                    nuggetRecipes.add(path);
                }
                if (ingredient.test(brassBlock)) {
                    helper.assertTrue(ingredient.equals(exactBlock)
                                    && !(ingredient.display() instanceof SlotDisplay.TagSlotDisplay),
                            "Recipe " + path + " must require theurgy:brass_block directly, not a tag");
                    blockRecipes.add(path);
                }
            }
        }

        helper.assertTrue(ingotRecipes.size() >= 30,
                "Expected at least 30 crafting recipes using Alchemical Brass ingots, got " + ingotRecipes.size());
        helper.assertTrue(nuggetRecipes.size() >= 1,
                "Expected at least 1 crafting recipe using Alchemical Brass nuggets, got " + nuggetRecipes.size());
        helper.assertTrue(blockRecipes.size() >= 2,
                "Expected at least 2 crafting recipes using Alchemical Brass blocks, got " + blockRecipes.size());

        for (String expected : List.of(
                "crafting/shaped/heater",
                "crafting/shaped/brass_pipe",
                "crafting/shaped/calcination_kiln",
                "crafting/shaped/mercury_flux_battery",
                "crafting/shaped/brass_block",
                "crafting/shapeless/brass_nugget_from_brass_ingot"
        )) {
            helper.assertTrue(ingotRecipes.contains(expected),
                    "Expected recipe " + expected + " to require theurgy:brass_ingot");
        }
        helper.assertTrue(nuggetRecipes.contains("crafting/shaped/brass_ingot_from_nuggets"),
                "Expected crafting/shaped/brass_ingot_from_nuggets to require theurgy:brass_nugget");
        for (String expected : List.of(
                "crafting/shaped/mercury_flux_battery",
                "crafting/shapeless/brass_ingot_from_brass_block"
        )) {
            helper.assertTrue(blockRecipes.contains(expected),
                    "Expected recipe " + expected + " to require theurgy:brass_block");
        }
        helper.succeed();
    }

    private static void assertRawYieldFourTimes(GameTestHelper helper,
                                                Collection<RecipeHolder<SulfurExtractionRecipe>> sulfurRecipes,
                                                Collection<RecipeHolder<SignatureIncubationRecipe>> sigRecipes,
                                                Item raw, Item ingot) {
        var access = helper.getLevel().registryAccess();
        ItemStack rawStack = new ItemStack(raw);
        SulfurExtractionRecipe ext = sulfurRecipes.stream()
                .filter(h -> h.value().getIngredient().test(rawStack))
                .findFirst().orElseThrow(() -> new AssertionError("No sulfur extraction for " + raw))
                .value();
        SignatureIncubationRecipe sig = sigRecipes.stream()
                .filter(h -> h.value().getResultItem(access).is(ingot))
                .findFirst().orElseThrow(() -> new AssertionError("No signature incubation for " + ingot))
                .value();

        for (var entry : sig.signature().aspects().entrySet()) {
            SulfurAspect aspect = entry.getKey();
            int expected = entry.getValue() * 4;
            int actual = ext.getResultItems(access).stream()
                    .filter(s -> s.is(PrincipleLookup.itemFor(aspect)))
                    .mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(actual == expected,
                    "Expected " + raw + " to yield " + expected + " " + aspect + " sulfur (4x " + ingot + "), got " + actual);
        }
    }

    private static void assertCheapSulfur(GameTestHelper helper,
                                          Collection<RecipeHolder<SulfurExtractionRecipe>> sulfurRecipes,
                                          ItemStack input, int expectedInputCount, Item expectedOut, int expectedOutCount) {
        var access = helper.getLevel().registryAccess();
        SulfurExtractionRecipe ext = sulfurRecipes.stream()
                .filter(h -> h.value().getIngredient().test(input))
                .findFirst().orElseThrow(() -> new AssertionError("No sulfur extraction for " + input))
                .value();
        helper.assertTrue(ext.getIngredientCount() == expectedInputCount,
                "Expected input count " + expectedInputCount + " for " + input + ", got " + ext.getIngredientCount());
        List<ItemStack> outs = ext.getResultItems(access);
        helper.assertTrue(outs.size() == 1 && outs.getFirst().is(expectedOut) && outs.getFirst().getCount() == expectedOutCount,
                "Expected " + expectedOutCount + "x " + expectedOut + " for " + input + ", got " + outs);
    }
}
