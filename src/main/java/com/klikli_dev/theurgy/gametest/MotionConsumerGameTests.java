// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

import static com.klikli_dev.theurgy.gametest.MotionTestSupport.ensureBelt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.clearBelts;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.fillSteam;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.fuelHeater;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.giveWork;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.hasLine;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.pulley;

/**
 * Tests for the motion consumers: bellows, grinder and pump, and their effect on the calcination machine.
 * <p>
 * Consumers are linked to power plants by drive belts. A consumer is never part of its plant's pipe network with another
 * machine, so every machine stands in its own plant. The kiln network in the structure:
 * <pre>
 *   y=3: tank (1,3,1), pipe (2,3,1) in the lower lane, crystallizer (3,3,1)
 *   y=2: kiln (0,2,1), pipe (1,2,1), collector (2,2,1), pipe (1,2,2), grinder (2,2,2) with its pulley (2,2,3) on the south
 *   y=1: heater (0,1,1), bellows (1,1,1) with its nozzle pointing at the heater
 * </pre>
 * The steam engine of the kiln's grinder is a separate plant at (6,2,8) with its tank at (4,2,8), and its pulley at
 * (6,3,8) belts to the grinder. The pump tests use a plant with a steam engine in the pump's own pipe network, because
 * pumps are not machines.
 */
public class MotionConsumerGameTests {

    private static final BlockPos HEATER_POS = new BlockPos(0, 1, 1);
    private static final BlockPos BELLOWS_POS = new BlockPos(1, 1, 1);
    private static final BlockPos KILN_POS = new BlockPos(0, 2, 1);
    private static final BlockPos KILN_PIPE_POS = new BlockPos(1, 2, 1);
    private static final BlockPos COLLECTOR_POS = new BlockPos(2, 2, 1);
    private static final BlockPos GRINDER_PIPE_POS = new BlockPos(1, 2, 2);
    private static final BlockPos GRINDER_POS = new BlockPos(2, 2, 2);
    private static final BlockPos GRINDER_PULLEY_POS = new BlockPos(2, 2, 3);
    private static final BlockPos TANK_POS = new BlockPos(1, 3, 1);
    private static final BlockPos PIPE_POS = new BlockPos(2, 3, 1);
    private static final BlockPos CRYSTALLIZER_POS = new BlockPos(3, 3, 1);

    private static final BlockPos ENGINE_PIPE_POS = new BlockPos(5, 2, 8);
    private static final BlockPos ENGINE_POS = new BlockPos(6, 2, 8);
    private static final BlockPos ENGINE_PULLEY_POS = new BlockPos(6, 2, 7);
    private static final BlockPos STEAM_TANK_POS = new BlockPos(4, 2, 8);

    private static final BlockPos WATER_POS = new BlockPos(1, 1, 1);
    private static final BlockPos PUMP_POS = new BlockPos(1, 2, 1);
    private static final BlockPos PUMP_PIPE_POS = new BlockPos(2, 2, 1);
    private static final BlockPos PUMP_TANK_POS = new BlockPos(3, 2, 1);
    private static final BlockPos PUMP_PULLEY_POS = new BlockPos(1, 2, 2);
    private static final BlockPos PUMP_ENGINE_PIPE_POS = new BlockPos(2, 2, 3);
    private static final BlockPos PUMP_ENGINE_POS = new BlockPos(3, 2, 3);
    private static final BlockPos PUMP_ENGINE_PULLEY_POS = new BlockPos(3, 2, 2);
    private static final BlockPos PUMP_STEAM_TANK_POS = new BlockPos(2, 2, 4);

    /**
     * Ticks given to motion and fluids to settle.
     */
    private static final int SETTLE_TICKS = 6;

    /**
     * Ticks over which grinding progress is measured. Shorter than one item takes to grind.
     */
    private static final int MEASURE_TICKS = 5;

    /**
     * A second grinder in the kiln's network, with its pipes on its north and south faces.
     */
    private static final BlockPos SECOND_GRINDER_POS = new BlockPos(1, 2, 3);
    private static final BlockPos SECOND_PULLEY_POS = new BlockPos(0, 2, 3);

    /**
     * Builds the kiln with its grinder. The grinder is not connected to any steam engine by pipes.
     */
    private static void buildKilnWithGrinder(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(KILN_POS, BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(KILN_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(COLLECTOR_POS, BlockRegistry.COLLECTOR.get());
        helper.setBlock(CRYSTALLIZER_POS, BlockRegistry.CRYSTALLIZER.get());
        helper.setBlock(PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(GRINDER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get());
        pulley(helper, GRINDER_POS, Direction.SOUTH);
    }

    /**
     * A steam engine plant of its own, with a steam tank, next to the kiln. Its pulley belts to the grinder.
     */
    private static void buildEnginePlant(GameTestHelper helper) {
        helper.setBlock(STEAM_TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, ENGINE_POS, Direction.NORTH);
    }

    private static int collectedCount(GameTestHelper helper) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        int total = 0;
        for (int i = 0; i < collector.output.size(); i++) {
            total += ItemUtil.getStack(collector.output, i).getCount();
        }
        return total;
    }

    // --- Grinders in one machine ---

    /**
     * A second grinder in the kiln's network, first by position. Without a belt it must not block or slow the belted one,
     * so the grinding over a window of ticks equals that of one connected grinder. With a belt for both, the kiln grinds
     * at the speed of two connected grinders.
     */
    public static void grinderSpeedCountsConnectedGrindersOnly(GameTestHelper helper) {
        buildKilnWithGrinder(helper);
        buildEnginePlant(helper);
        fuelHeater(helper, HEATER_POS, 8);
        helper.setBlock(SECOND_GRINDER_POS, BlockRegistry.GRINDER.get().defaultBlockState().setValue(GrinderBlock.FACING, Direction.EAST));
        pulley(helper, SECOND_GRINDER_POS, Direction.WEST);
        helper.runAfterDelay(2, () -> {
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(KILN_POS));
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.GRINDER).size() == 2,
                    "Both grinders must be in the kiln's network, got " + scan.getPartsWithRole(ApparatusRole.GRINDER));
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK_POS, 1000);
            helper.getBlockEntity(TANK_POS, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            giveWork(helper, GRINDER_POS);
            giveWork(helper, SECOND_GRINDER_POS);
            ensureBelt(helper, ENGINE_PULLEY_POS, GRINDER_PULLEY_POS);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                double start = totalProgress(helper);
                helper.runAfterDelay(MEASURE_TICKS, () -> {
                    double oneConnected = totalProgress(helper) - start;
                    helper.assertTrue(Math.abs(oneConnected - MEASURE_TICKS * StageSpeed.speedFactor(1)) < 1e-6,
                            "An unbelted grinder must not change the speed of the belted one: expected " + MEASURE_TICKS * StageSpeed.speedFactor(1)
                                    + " progress, got " + oneConnected);
                    BlockPos relay = new BlockPos(0, 2, 10);
                    helper.setBlock(relay, BlockRegistry.GEARBOX.get());
                    ensureBelt(helper, pulley(helper, relay, Direction.NORTH), SECOND_PULLEY_POS);
                    ensureBelt(helper, pulley(helper, ENGINE_POS, Direction.SOUTH), pulley(helper, relay, Direction.EAST));
                    helper.runAfterDelay(SETTLE_TICKS, () -> {
                        double start2 = totalProgress(helper);
                        helper.runAfterDelay(MEASURE_TICKS, () -> {
                            double twoConnected = totalProgress(helper) - start2;
                            helper.assertTrue(Math.abs(twoConnected - MEASURE_TICKS * StageSpeed.speedFactor(2)) < 1e-6 && twoConnected > oneConnected,
                                    "Two connected grinders should grind at the speed of two: expected " + MEASURE_TICKS * StageSpeed.speedFactor(2)
                                            + " progress, got " + twoConnected + " (one connected gave " + oneConnected + ")");
                            helper.succeed();
                        });
                    });
                });
            });
        });
    }

    private static double totalProgress(GameTestHelper helper) {
        return helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class).getProgress()
                + helper.getBlockEntity(SECOND_GRINDER_POS, GrinderBlockEntity.class).getProgress();
    }

    // --- Bellows ---

    public static void unpoweredBellowsDoesNothing(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(BELLOWS_POS, BlockRegistry.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, Direction.WEST));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            BellowsBlockEntity bellows = helper.getBlockEntity(BELLOWS_POS, BellowsBlockEntity.class);
            HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(BELLOWS_POS));
            helper.assertTrue(bellows.getMotionDemand(new MotionContext(helper.getLevel(), network)) == 0,
                    "Bellows demands nothing while its heater is idle");
            helper.assertTrue(heater.getHeatMultiplier() == 1, "Heat is unchanged without blowing bellows");
            helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, null), "theurgy.apparatus.motion.bellows.no_motion"),
                    "Diagnostics should report bellows without motion");
            ApparatusHudSnapshot bellowsHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(BELLOWS_POS));
            helper.assertTrue(bellowsHud.blocker().isPresent()
                            && bellowsHud.blocker().get().getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.hud.error.motion.no_pulley"),
                    "Bellows HUD should report its missing pulley, the cause of missing motion");
            ApparatusHudSnapshot heaterHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(HEATER_POS));
            helper.assertTrue(heaterHud.blocker().isEmpty(), "Heater HUD should not report bellows error");
            helper.succeed();
        });
    }

    /**
     * A bellows on its own pulley, belted to an engine of its own plant. The engine is fuelled by a steam tank.
     */
    public static void bellowsRaiseHeatMultiplier(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(BELLOWS_POS, BlockRegistry.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, Direction.WEST));
        BlockPos bellowsPulley = pulley(helper, BELLOWS_POS, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.setBlock(new BlockPos(3, 2, 1), BlockRegistry.TANK.get());
            helper.setBlock(new BlockPos(4, 2, 1), BlockRegistry.BRASS_PIPE.get());
            helper.setBlock(new BlockPos(5, 2, 1), BlockRegistry.STEAM_ENGINE.get());
            pulley(helper, new BlockPos(5, 2, 1), Direction.NORTH);
            helper.runAfterDelay(2, () -> {
                fillSteam(helper, new BlockPos(3, 2, 1), 1000);
                ensureBelt(helper, new BlockPos(5, 2, 0), bellowsPulley);
                fuelHeater(helper, HEATER_POS, 4);
                BellowsBlockEntity bellows = helper.getBlockEntity(BELLOWS_POS, BellowsBlockEntity.class);
                HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);
                //a consumer asks the heater for heat every tick. The bellows only blow while the heater provided heat in
                //the last tick, so the check is retried until the belted bellows has been supplied.
                helper.succeedWhen(() -> {
                    helper.assertTrue(heater.tryProvideHeat(1), "Heater with fuel provides heat");
                    helper.assertTrue(heater.isProvidingHeat(), "Heater reports that it provided heat");
                    ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(BELLOWS_POS));
                    helper.assertTrue(Math.abs(bellows.getMotionDemand(new MotionContext(helper.getLevel(), network)) - BellowsBlockEntity.DEMAND) < 1e-6,
                            "A blowing bellows demands its motion");
                    helper.assertTrue(heater.getBellowsPower() > 0, "The belted bellows should add power, got " + heater.getBellowsPower());
                    helper.assertTrue(heater.getHeatMultiplier() > 1, "Bellows power should raise the heat multiplier above one, got " + heater.getHeatMultiplier());
                });
            });
        });
    }

    // --- Grinder ---

    public static void grinderWithoutBeltDemandsNothing(GameTestHelper helper) {
        buildKilnWithGrinder(helper);
        helper.runAfterDelay(2, () -> {
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            giveWork(helper, GRINDER_POS);
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(GRINDER_POS));
            double demand = grinder.getMotionDemand(new MotionContext(helper.getLevel(), network));
            helper.assertTrue(demand == 0,
                    "A working grinder that no belt connects to an engine demands nothing, got " + demand);
            helper.succeed();
        });
    }

    /**
     * The kiln's grinder is belted to a steam engine of its own plant. The kiln's tower is heated, so it calcines.
     */
    public static void grinderFeedsCalcination(GameTestHelper helper) {
        buildKilnWithGrinder(helper);
        buildEnginePlant(helper);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK_POS, 1000);
            helper.getBlockEntity(TANK_POS, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            ensureBelt(helper, ENGINE_PULLEY_POS, GRINDER_PULLEY_POS);
            giveWork(helper, GRINDER_POS);
            helper.runAfterDelay(300, () -> {
                GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
                helper.assertTrue(ItemUtil.getStack(grinder.input, 0).isEmpty(), "The grinder should have ground its item");
                helper.assertTrue(grinder.getGround().isEmpty(), "The ground item should have moved on to a calcination tower");
                helper.assertTrue(collectedCount(helper) >= 1, "The ground item should be calcined and crystallized into the collector, got " + collectedCount(helper));
                helper.succeed();
            });
        });
    }

    /**
     * The grinder is powered by a boiler of its own plant, which is heated by its own heater and fed water from a tank.
     * The boiler plant sits at z=9, its pulley belts to the grinder's pulley.
     */
    public static void boilerPowersGrinderCalcination(GameTestHelper helper) {
        buildKilnWithGrinder(helper);
        fuelHeater(helper, HEATER_POS, 8);
        BlockPos heaterPos = new BlockPos(1, 1, 9);
        BlockPos boilerPos = new BlockPos(1, 2, 9);
        BlockPos boilerPipe = new BlockPos(1, 3, 9);
        BlockPos boilerTank = new BlockPos(1, 4, 9);
        BlockPos enginePipe = new BlockPos(2, 3, 9);
        BlockPos engine = new BlockPos(3, 3, 9);
        helper.setBlock(heaterPos, BlockRegistry.HEATER.get());
        helper.setBlock(boilerPos, BlockRegistry.BOILER.get().defaultBlockState().setValue(BoilerBlock.FACING, Direction.SOUTH));
        helper.setBlock(boilerPipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(boilerTank, BlockRegistry.TANK.get());
        helper.setBlock(enginePipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(engine, BlockRegistry.STEAM_ENGINE.get());
        BlockPos enginePulley = pulley(helper, engine, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.getBlockEntity(heaterPos, HeaterBlockEntity.class).fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, 8)), 8);
            helper.getBlockEntity(boilerTank, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            helper.getBlockEntity(TANK_POS, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            ensureBelt(helper, enginePulley, GRINDER_PULLEY_POS);
            giveWork(helper, GRINDER_POS);
            helper.runAfterDelay(300, () -> {
                helper.assertTrue(helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class).getMotionRatio() > 0,
                        "The boiler-powered grinder should receive motion");
                helper.assertTrue(collectedCount(helper) >= 1, "The ground item should be calcined into the collector, got " + collectedCount(helper));
                helper.succeed();
            });
        });
    }

    public static void grinderWithoutMotionStaysIdle(GameTestHelper helper) {
        buildKilnWithGrinder(helper);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            giveWork(helper, GRINDER_POS);
            helper.runAfterDelay(200, () -> {
                helper.assertTrue(!ItemUtil.getStack(grinder.input, 0).isEmpty(), "A grinder without motion must not grind");
                helper.assertTrue(grinder.getGround().isEmpty(), "A grinder without motion has no ground item");
                helper.succeed();
            });
        });
    }

    /**
     * Two grinders on one plant. The second one has no belt, so it adds no speed: it neither demands nor is supplied.
     */
    public static void unpoweredSecondGrinderAddsNoSpeed(GameTestHelper helper) {
        buildKilnWithGrinder(helper);
        buildEnginePlant(helper);
        BlockPos second = new BlockPos(8, 2, 8);
        helper.setBlock(second, BlockRegistry.GRINDER.get());
        pulley(helper, second, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK_POS, 1000);
            ensureBelt(helper, ENGINE_PULLEY_POS, GRINDER_PULLEY_POS);
            giveWork(helper, GRINDER_POS);
            giveWork(helper, second);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                GrinderBlockEntity belted = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
                GrinderBlockEntity unbelted = helper.getBlockEntity(second, GrinderBlockEntity.class);
                helper.assertTrue(belted.getMotionRatio() == 1, "The belted grinder keeps full speed, got " + belted.getMotionRatio());
                helper.assertTrue(unbelted.getMotionRatio() == 0, "The unbelted grinder must not receive speed, got " + unbelted.getMotionRatio());
                helper.assertTrue(!ItemUtil.getStack(unbelted.input, 0).isEmpty() && unbelted.getGround().isEmpty(),
                        "The unbelted grinder must neither grind its item nor produce ground items");
                helper.succeed();
            });
        });
    }

    /**
     * The unpowered grinder is first by position (its position sorts before the belted one), so the machine's shared speed
     * rule must skip it rather than take it as the first part. The belted grinder runs alone at one connected grinder's
     * speed, and the unpowered one gets no ratio and no progress.
     */
    public static void unpoweredFirstGrinderAddsNoSpeed(GameTestHelper helper) {
        buildKilnWithGrinder(helper);
        buildEnginePlant(helper);
        fuelHeater(helper, HEATER_POS, 8);
        helper.setBlock(SECOND_GRINDER_POS, BlockRegistry.GRINDER.get().defaultBlockState().setValue(GrinderBlock.FACING, Direction.EAST));
        pulley(helper, SECOND_GRINDER_POS, Direction.WEST);
        helper.runAfterDelay(2, () -> {
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(KILN_POS));
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.GRINDER).size() == 2,
                    "Both grinders must be in the kiln's network, got " + scan.getPartsWithRole(ApparatusRole.GRINDER));
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK_POS, 1000);
            helper.getBlockEntity(TANK_POS, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            giveWork(helper, GRINDER_POS);
            giveWork(helper, SECOND_GRINDER_POS);
            BlockPos relay = new BlockPos(0, 2, 6);
            helper.setBlock(relay, BlockRegistry.GEARBOX.get());
            ensureBelt(helper, pulley(helper, relay, Direction.NORTH), SECOND_PULLEY_POS);
            ensureBelt(helper, ENGINE_PULLEY_POS, pulley(helper, relay, Direction.EAST));
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                double start = totalProgress(helper);
                helper.runAfterDelay(MEASURE_TICKS, () -> {
                    double progress = totalProgress(helper) - start;
                    double unpowered = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class).getMotionRatio();
                    double belted = helper.getBlockEntity(SECOND_GRINDER_POS, GrinderBlockEntity.class).getMotionRatio();
                    helper.assertTrue(unpowered == 0, "The unpowered first grinder must get no ratio, got " + unpowered);
                    helper.assertTrue(belted == 1, "The belted second grinder runs at full speed, got " + belted);
                    helper.assertTrue(Math.abs(progress - MEASURE_TICKS * StageSpeed.speedFactor(1)) < 1e-6,
                            "The kiln must grind at one connected grinder's speed, expected " + MEASURE_TICKS * StageSpeed.speedFactor(1)
                                    + " progress, got " + progress);
                    helper.succeed();
                });
            });
        });
    }

    // --- Pump ---

    /**
     * Pump with its own steam engine in the same pipe network, belted from the engine's pulley to the pump's pulley.
     */
    private static void buildPumpNetwork(GameTestHelper helper, boolean withSteam) {
        helper.setBlock(WATER_POS, Blocks.WATER.defaultBlockState());
        helper.setBlock(PUMP_POS, BlockRegistry.PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
        pulley(helper, PUMP_POS, Direction.SOUTH);
        helper.setBlock(PUMP_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(PUMP_TANK_POS, BlockRegistry.TANK.get());
        if (withSteam) {
            helper.setBlock(PUMP_ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
            helper.setBlock(PUMP_ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
            pulley(helper, PUMP_ENGINE_POS, Direction.NORTH);
            helper.setBlock(PUMP_STEAM_TANK_POS, BlockRegistry.TANK.get());
        }
    }

    public static void pumpFillsTankFromSource(GameTestHelper helper) {
        buildPumpNetwork(helper, true);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, PUMP_STEAM_TANK_POS, 1000);
            ensureBelt(helper, PUMP_ENGINE_PULLEY_POS, PUMP_PULLEY_POS);
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            TankBlockEntity tank = helper.getBlockEntity(PUMP_TANK_POS, TankBlockEntity.class);
            pump.resetCycle();
            pump.tank.setFluid(FluidStack.EMPTY);
            tank.tank.setFluid(FluidStack.EMPTY);
            helper.runAfterDelay(PumpBlockEntity.POWERED_STROKE_INTERVAL + SETTLE_TICKS, () -> {
                helper.assertTrue(pump.getMotionRatio() == 1, "A belted pump runs at ratio one, got " + pump.getMotionRatio());
                helper.assertTrue(tank.tank.getFluidAmount() > 0, "Pump should fill the tank after a powered stroke, tank has " + tank.tank.getFluidAmount());
                helper.assertTrue(tank.tank.getFluid().is(Tags.Fluids.WATER), "The tank should hold water");
                helper.assertTrue(helper.getBlockState(WATER_POS).getFluidState().isSource(), "The source must not be consumed");
                helper.succeed();
            });
        });
    }

    /**
     * Without a belt the pump still moves fluid, but at its passive rate, which is slower than the powered rate.
     */
    public static void pumpPassiveWithoutBelt(GameTestHelper helper) {
        buildPumpNetwork(helper, false);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            TankBlockEntity tank = helper.getBlockEntity(PUMP_TANK_POS, TankBlockEntity.class);
            pump.tank.setFluid(FluidStack.EMPTY);
            tank.tank.setFluid(FluidStack.EMPTY);
            helper.runAfterDelay(PumpBlockEntity.PASSIVE_STROKE_INTERVAL + SETTLE_TICKS, () -> {
                helper.assertTrue(pump.getMotionRatio() == 0, "A pump without belt runs at ratio zero, got " + pump.getMotionRatio());
                helper.assertTrue(tank.tank.getFluidAmount() > 0, "A pump without motion still pumps passively into the tank, tank has " + tank.tank.getFluidAmount());
                helper.succeed();
            });
        });
    }

    public static void pumpStopsWhenTankFull(GameTestHelper helper) {
        buildPumpNetwork(helper, true);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, PUMP_STEAM_TANK_POS, 1000);
            TankBlockEntity tank = helper.getBlockEntity(PUMP_TANK_POS, TankBlockEntity.class);
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            tank.tank.setFluid(new FluidStack(Fluids.WATER, TankBlockEntity.CAPACITY));
            pump.tank.setFluid(new FluidStack(Fluids.WATER, PumpBlockEntity.BUFFER_CAPACITY));
            ensureBelt(helper, PUMP_ENGINE_PULLEY_POS, PUMP_PULLEY_POS);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(PUMP_POS));
                helper.assertTrue(pump.getMotionDemand(new MotionContext(helper.getLevel(), network)) == 0,
                        "A full tank and buffer should not demand motion for the pump");
                helper.assertTrue(tank.tank.getFluidAmount() == TankBlockEntity.CAPACITY, "A full tank must not take more water");
                helper.succeed();
            });
        });
    }

    public static void pumpWithoutSourceReportsNoSource(GameTestHelper helper) {
        helper.setBlock(PUMP_POS, BlockRegistry.PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
        helper.setBlock(PUMP_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(PUMP_TANK_POS, BlockRegistry.TANK.get());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(PUMP_POS));
            MotionContext context = new MotionContext(helper.getLevel(), network);
            helper.assertTrue(pump.getStatus(context) == PumpBlockEntity.Status.NO_SOURCE, "Pump without water below must report no source");
            helper.assertTrue(pump.getMotionDemand(context) == 0, "A pump without source demands nothing");
            helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, null), "theurgy.apparatus.motion.pump.no_source"),
                    "Diagnostics should report the pump without source");
            helper.succeed();
        });
    }

    public static void pumpEvenlyFillsMultipleTanks(GameTestHelper helper) {
        buildPumpNetwork(helper, true);
        BlockPos secondTankPos = PUMP_PIPE_POS.below();
        helper.setBlock(secondTankPos, BlockRegistry.TANK.get());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, PUMP_STEAM_TANK_POS, 1000);
            ensureBelt(helper, PUMP_ENGINE_PULLEY_POS, PUMP_PULLEY_POS);
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            TankBlockEntity firstTank = helper.getBlockEntity(PUMP_TANK_POS, TankBlockEntity.class);
            TankBlockEntity secondTank = helper.getBlockEntity(secondTankPos, TankBlockEntity.class);
            pump.resetCycle();
            pump.tank.setFluid(FluidStack.EMPTY);
            firstTank.tank.setFluid(FluidStack.EMPTY);
            secondTank.tank.setFluid(FluidStack.EMPTY);
            helper.runAfterDelay(PumpBlockEntity.POWERED_STROKE_INTERVAL * 2, () -> {
                int total = firstTank.tank.getFluidAmount() + secondTank.tank.getFluidAmount();
                helper.assertTrue(total > 0, "Pump should move water into the tanks, total " + total);
                helper.assertTrue(Math.abs(firstTank.tank.getFluidAmount() - secondTank.tank.getFluidAmount()) <= PumpBlockEntity.PUMP_PER_TICK * 2,
                        "Expected roughly even distribution across both tanks, got "
                                + firstTank.tank.getFluidAmount() + ", " + secondTank.tank.getFluidAmount());
                helper.succeed();
            });
        });
    }

    public static void standalonePumpFillsOwnBufferAndConnectedTank(GameTestHelper helper) {
        helper.setBlock(WATER_POS, Blocks.WATER.defaultBlockState());
        helper.setBlock(PUMP_POS, BlockRegistry.PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
        helper.runAfterDelay(6, () -> {
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            helper.assertTrue(pump.tank.getFluidAmount() >= PumpBlockEntity.PASSIVE_PUMP_PER_TICK,
                    "Standalone pump should passively fill its internal buffer, got " + pump.tank.getFluidAmount());
            helper.assertTrue(helper.getBlockState(WATER_POS).getFluidState().isSource(),
                    "Standalone pump must not consume 1x1 water source");

            helper.setBlock(PUMP_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
            helper.setBlock(PUMP_TANK_POS, BlockRegistry.TANK.get());
            helper.runAfterDelay(PumpBlockEntity.PASSIVE_STROKE_INTERVAL + 4, () -> {
                TankBlockEntity tank = helper.getBlockEntity(PUMP_TANK_POS, TankBlockEntity.class);
                helper.assertTrue(tank.tank.getFluidAmount() > 0,
                        "Standalone pump connected to a tank via pipe should fill the tank passively");
                helper.assertTrue(helper.getBlockState(WATER_POS).getFluidState().isSource(),
                        "Water source must remain intact");
                helper.succeed();
            });
        });
    }

    public static void pumpConsumesLavaSourceBlock(GameTestHelper helper) {
        buildPumpNetwork(helper, true);
        helper.setBlock(WATER_POS, Blocks.LAVA.defaultBlockState());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, PUMP_STEAM_TANK_POS, 1000);
            ensureBelt(helper, PUMP_ENGINE_PULLEY_POS, PUMP_PULLEY_POS);
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            TankBlockEntity tank = helper.getBlockEntity(PUMP_TANK_POS, TankBlockEntity.class);
            pump.resetCycle();
            pump.tank.setFluid(FluidStack.EMPTY);
            tank.tank.setFluid(FluidStack.EMPTY);
            helper.runAfterDelay(400, () -> {
                int total = tank.tank.getFluidAmount() + pump.tank.getFluidAmount();
                helper.assertTrue(tank.tank.getFluid().is(Fluids.LAVA) && total > 0,
                        "Pump should move lava into the connected tank, got " + tank.tank.getFluid() + " total=" + total);
                helper.assertTrue(!helper.getBlockState(WATER_POS).getFluidState().isSource(),
                        "The lava source block should be consumed once a bucket is pumped");
                helper.succeed();
            });
        });
    }
}
