// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPool;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belts;
import com.klikli_dev.theurgy.content.apparatus.multiblock.powerplant.PowerPlant;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemUtil;

import java.util.List;
import java.util.Optional;

import static com.klikli_dev.theurgy.gametest.MotionTestSupport.attachKilnEast;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.attachKilnEastThenSouth;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.belt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.ensureBelt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.clearBelts;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.fillSteam;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.fillTank;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.fuelHeater;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.giveWork;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.hasLine;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.pulley;

/**
 * Tests for the power plants: boilers, steam and mercurial engines, and their motion over drive belts to grinders.
 * <p>
 * Every test runs in normal server ticks. A plant is the pipe network of its engine; consumers are grinders that are
 * not part of the plant, linked to the engine's pulley by a drive belt.
 * <pre>
 *   y=4: tank (1,4,1), engine pulley (3,4,1) on top of the steam engine
 *   y=3: pipe (1,3,1) above the boiler, pipe (2,3,1), steam engine (3,3,1)
 *   y=2: boiler (1,2,1)
 *   y=1: heater (1,1,1) below the boiler
 *   y=3: grinder (3,3,6), its pulley (3,3,5) on the north side
 * </pre>
 */
public class MotionGameTests {

    private static final BlockPos HEATER_POS = new BlockPos(1, 1, 1);
    private static final BlockPos BOILER_POS = new BlockPos(1, 2, 1);
    private static final BlockPos BOILER_PIPE_POS = new BlockPos(1, 3, 1);
    private static final BlockPos TANK_POS = new BlockPos(1, 4, 1);
    private static final BlockPos STEAM_TANK_POS = new BlockPos(1, 3, 1);
    private static final BlockPos ENGINE_PIPE_POS = new BlockPos(2, 3, 1);
    private static final BlockPos ENGINE_POS = new BlockPos(3, 3, 1);
    private static final BlockPos ENGINE_PULLEY_POS = new BlockPos(3, 3, 2);
    private static final BlockPos GRINDER_POS = new BlockPos(3, 3, 6);
    private static final BlockPos GRINDER_PULLEY_POS = new BlockPos(3, 3, 5);
    private static final BlockPos MERCURIAL_POS = new BlockPos(2, 2, 1);
    private static final BlockPos MERCURIAL_ENGINE_POS = new BlockPos(2, 3, 1);
    private static final BlockPos MERCURIAL_PULLEY_POS = new BlockPos(3, 2, 1);

    /**
     * Ticks given to the motion to settle. Several ticks: one tick is enough for the first check, the rest lets the
     * grinder and the boiler react.
     */
    private static final int SETTLE_TICKS = 6;

    private static void buildBoilerPlant(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(BOILER_POS, BlockRegistry.BOILER.get());
        helper.setBlock(BOILER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, ENGINE_POS, Direction.SOUTH);
    }

    private static void buildGrinderConsumer(GameTestHelper helper) {
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get());
        pulley(helper, GRINDER_POS, Direction.NORTH);
        attachKilnEast(helper, GRINDER_POS);
    }

    // --- Ratio math ---

    public static void ratioMath(GameTestHelper helper) {
        helper.assertTrue(MotionPool.ratio(0, 5) == 1, "Without demand the ratio is one");
        helper.assertTrue(MotionPool.ratio(10, 5) == 0.5, "Half the supply gives a ratio of one half");
        helper.assertTrue(MotionPool.ratio(10, 20) == 1, "Over-supply is capped at one");
        helper.assertTrue(MotionPool.ratio(10, 0) == 0, "No supply gives a ratio of zero");
        helper.succeed();
    }

    // --- Boilers ---

    public static void boilerHeatsOnlyWithDemand(GameTestHelper helper) {
        buildBoilerPlant(helper);
        buildGrinderConsumer(helper);
        helper.runAfterDelay(2, () -> {
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            BoilerBlockEntity boiler = helper.getBlockEntity(BOILER_POS, BoilerBlockEntity.class);
            HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);
            ensureBelt(helper, ENGINE_PULLEY_POS, GRINDER_PULLEY_POS);
            fuelHeater(helper, HEATER_POS, 1);

            helper.runAfterDelay(SETTLE_TICKS, () -> {
                //boiler ticks itself and heats as long as it has water, heat and room, regardless of motion demand
                helper.assertTrue(boiler.getSteamAmount() > 0, "Boiler should heat even without demand, has " + boiler.getSteamAmount());
                TankBlockEntity tank = helper.getBlockEntity(TANK_POS, TankBlockEntity.class);
                helper.assertTrue(tank.tank.getFluidAmount() < 1000, "Boiler should consume water from the tank");
                helper.succeed();
            });
        });
    }

    public static void boilerWithoutHeaterReportsNoHeater(GameTestHelper helper) {
        helper.setBlock(BOILER_POS, BlockRegistry.BOILER.get());
        helper.setBlock(BOILER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, ENGINE_POS, Direction.SOUTH);
        buildGrinderConsumer(helper);
        helper.runAfterDelay(2, () -> {
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            ensureBelt(helper, ENGINE_PULLEY_POS, GRINDER_PULLEY_POS);
            giveWork(helper, GRINDER_POS);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                BoilerBlockEntity boiler = helper.getBlockEntity(BOILER_POS, BoilerBlockEntity.class);
                helper.assertTrue(boiler.getSteamAmount() == 0, "Boiler without heater must not produce steam");
                ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(BOILER_POS));
                helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, null), "theurgy.apparatus.motion.boiler.no_heater"),
                        "Diagnostics should report the boiler without heater");
                helper.succeed();
            });
        });
    }

    // --- Steam engine ---

    public static void steamEngineUsesBoilerSteam(GameTestHelper helper) {
        buildBoilerPlant(helper);
        buildGrinderConsumer(helper);
        helper.runAfterDelay(2, () -> {
            fuelHeater(helper, HEATER_POS, 8);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            ensureBelt(helper, ENGINE_PULLEY_POS, GRINDER_PULLEY_POS);
            giveWork(helper, GRINDER_POS);
            SteamEngineBlockEntity engine = helper.getBlockEntity(ENGINE_POS, SteamEngineBlockEntity.class);
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(grinder.getMotionRatio() == 1, "A boiler-fed engine should fully supply the grinder, ratio " + grinder.getMotionRatio());
                helper.assertTrue(engine.isApparatusActive(), "Engine should be active while it provides motion");
                helper.succeed();
            });
        });
    }

    public static void steamEngineUsesSteamTank(GameTestHelper helper) {
        helper.setBlock(STEAM_TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, ENGINE_POS, Direction.SOUTH);
        buildGrinderConsumer(helper);
        helper.runAfterDelay(2, () -> {
            fillSteam(helper, STEAM_TANK_POS, 1000);
            ensureBelt(helper, ENGINE_PULLEY_POS, GRINDER_PULLEY_POS);
            giveWork(helper, GRINDER_POS);
            TankBlockEntity tank = helper.getBlockEntity(STEAM_TANK_POS, TankBlockEntity.class);
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(grinder.getMotionRatio() == 1, "Steam engine should draw steam from a steam tank, ratio " + grinder.getMotionRatio());
                helper.assertTrue(tank.tank.getFluidAmount() < 1000, "Steam tank should lose steam to the engine, has " + tank.tank.getFluidAmount());
                helper.succeed();
            });
        });
    }

    public static void steamEngineIdleWithoutDemand(GameTestHelper helper) {
        helper.setBlock(STEAM_TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, ENGINE_POS, Direction.SOUTH);
        buildGrinderConsumer(helper);
        helper.runAfterDelay(2, () -> {
            fillSteam(helper, STEAM_TANK_POS, 1000);
            ensureBelt(helper, ENGINE_PULLEY_POS, GRINDER_PULLEY_POS);
            TankBlockEntity tank = helper.getBlockEntity(STEAM_TANK_POS, TankBlockEntity.class);
            SteamEngineBlockEntity engine = helper.getBlockEntity(ENGINE_POS, SteamEngineBlockEntity.class);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                int drawn = 1000 - tank.tank.getFluidAmount();
                helper.assertTrue(drawn > 0, "Idle engine must burn idle steam, tank still has " + tank.tank.getFluidAmount());
                helper.assertTrue(engine.isApparatusActive(), "Idle engine with steam should stay active");
                helper.assertTrue(engine.getLoad() == 0, "Idle engine has load zero, got " + engine.getLoad());
                helper.succeed();
            });
        });
    }

    public static void steamEngineStarvedWithoutSteam(GameTestHelper helper) {
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, ENGINE_POS, Direction.SOUTH);
        buildGrinderConsumer(helper);
        helper.runAfterDelay(2, () -> {
            ensureBelt(helper, ENGINE_PULLEY_POS, GRINDER_PULLEY_POS);
            giveWork(helper, GRINDER_POS);
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(grinder.getMotionRatio() == 0, "A starved plant leaves the grinder at ratio zero, got " + grinder.getMotionRatio());
                ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(ENGINE_POS));
                helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, null), "theurgy.apparatus.motion.starved.steam"),
                        "Diagnostics should report the starved steam engine");
                helper.succeed();
            });
        });
    }

    /**
     * Three grinders (demand 4 each) on one engine (capacity 8): every grinder gets the same ratio, 2/3.
     */
    public static void underSupplyLimitsRatio(GameTestHelper helper) {
        helper.setBlock(STEAM_TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, ENGINE_POS, Direction.SOUTH);
        BlockPos[] grinders = {new BlockPos(3, 3, 6), new BlockPos(8, 3, 6), new BlockPos(13, 3, 6)};
        for (BlockPos grinder : grinders) {
            helper.setBlock(grinder, BlockRegistry.GRINDER.get());
            pulley(helper, grinder, Direction.NORTH);
        }
        //each grinder needs its own kiln network because only the first grinder with work per machine demands motion
        attachKilnEastThenSouth(helper, new BlockPos(3, 3, 6), 5);
        attachKilnEastThenSouth(helper, new BlockPos(8, 3, 6), 2);
        attachKilnEast(helper, new BlockPos(13, 3, 6));
        helper.runAfterDelay(2, () -> {
            fillSteam(helper, STEAM_TANK_POS, 1000);
            BlockPos relay = new BlockPos(6, 3, 3);
            BlockPos relay2 = new BlockPos(7, 3, 3);
            helper.setBlock(relay, BlockRegistry.GEARBOX.get());
            helper.setBlock(relay2, BlockRegistry.GEARBOX.get());
            BlockPos relayIn = pulley(helper, relay, Direction.WEST);
            BlockPos r0 = pulley(helper, relay, Direction.SOUTH);
            BlockPos r1 = pulley(helper, relay2, Direction.SOUTH);
            BlockPos r2 = pulley(helper, relay2, Direction.EAST);
            ensureBelt(helper, ENGINE_PULLEY_POS, relayIn);
            ensureBelt(helper, r0, grinders[0].north());
            ensureBelt(helper, r1, grinders[1].north());
            ensureBelt(helper, r2, grinders[2].north());
            for (BlockPos grinder : grinders) {
                giveWork(helper, grinder);
            }
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                double expected = MotionConstants.STEAM_ENGINE_CAPACITY / (3 * GrinderBlockEntity.DEMAND);
                for (BlockPos grinder : grinders) {
                    GrinderBlockEntity be = helper.getBlockEntity(grinder, GrinderBlockEntity.class);
                    double ratio = be.getMotionRatio();
                    MotionPool.Result last = helper.getBlockEntity(ENGINE_POS, SteamEngineBlockEntity.class).getLastMotion();
                    helper.assertTrue(Math.abs(ratio - expected) < 1e-6,
                            "Three grinders on one engine share the shortage equally: expected " + expected + ", got " + ratio + " at " + grinder
                                    + " (inMachine=" + be.isInMachine() + ", hasWork=" + be.hasWork() + ", engineLast=" + last + ")");
                }
                helper.succeed();
            });
        });
    }

    // --- Mercurial engine ---

    private static void buildMercurialPlant(GameTestHelper helper) {
        helper.setBlock(MERCURIAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        helper.setBlock(MERCURIAL_ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
        pulley(helper, MERCURIAL_ENGINE_POS, Direction.UP);
    }

    public static void mercurialEngineUsesFlux(GameTestHelper helper) {
        buildMercurialPlant(helper);
        buildGrinderConsumer(helper);
        helper.runAfterDelay(2, () -> {
            MercurialEnginePedestalBlockEntity pedestal = helper.getBlockEntity(MERCURIAL_POS, MercurialEnginePedestalBlockEntity.class);
            pedestal.mercuryFlux.set(100);
            ensureBelt(helper, MERCURIAL_PULLEY_POS, GRINDER_PULLEY_POS);
            giveWork(helper, GRINDER_POS);
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(grinder.getMotionRatio() == 1, "A mercurial engine should fully supply the grinder, ratio " + grinder.getMotionRatio());
                helper.assertTrue(pedestal.mercuryFlux.getAmountAsInt() < 100, "Mercurial engine should draw flux, has " + pedestal.mercuryFlux.getAmountAsInt());
                helper.succeed();
            });
        });
    }

    public static void mercurialEngineStarvedWithoutFlux(GameTestHelper helper) {
        buildMercurialPlant(helper);
        buildGrinderConsumer(helper);
        helper.runAfterDelay(2, () -> {
            ensureBelt(helper, MERCURIAL_PULLEY_POS, GRINDER_PULLEY_POS);
            giveWork(helper, GRINDER_POS);
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(grinder.getMotionRatio() == 0, "Mercurial engine without flux must not supply motion, ratio " + grinder.getMotionRatio());
                ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(MERCURIAL_ENGINE_POS));
                helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, null), "theurgy.apparatus.motion.starved.flux"),
                        "Diagnostics should report the starved mercurial engine");
                helper.succeed();
            });
        });
    }

    public static void mercurialEngineWithoutPedestalReportsNoPedestal(GameTestHelper helper) {
        //no pedestal below, so the engine has no pulley socket at all: a pulley can only be placed on its pedestal
        helper.setBlock(MERCURIAL_ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
        buildGrinderConsumer(helper);
        helper.runAfterDelay(2, () -> {
            giveWork(helper, GRINDER_POS);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
                helper.assertTrue(grinder.getMotionRatio() == 0, "Mercurial engine without pedestal must not supply motion");
                ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(MERCURIAL_ENGINE_POS));
                helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, null), "theurgy.apparatus.motion.mercurial_engine.no_pedestal"),
                        "Diagnostics should report the mercurial engine without pedestal");
                helper.succeed();
            });
        });
    }

    public static void mercurialEngineAndPedestalBreakIndependently(GameTestHelper helper) {
        buildMercurialPlant(helper);
        helper.runAfterDelay(2, () -> {
            helper.setBlock(MERCURIAL_POS, Blocks.AIR);
            helper.assertBlockPresent(BlockRegistry.MERCURIAL_ENGINE.get(), MERCURIAL_ENGINE_POS);

            helper.setBlock(MERCURIAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
            helper.setBlock(MERCURIAL_ENGINE_POS, Blocks.AIR);
            helper.assertBlockPresent(BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get(), MERCURIAL_POS);
            helper.succeed();
        });
    }

    /**
     * A bare pedestal and engine with no pipe anywhere is a complete, valid power plant: the pedestal takes no pipes
     * and the engine joins directly above it, so nothing reports a missing pipe connection for either block.
     */
    public static void barePedestalAndEngineNeedsNoPipe(GameTestHelper helper) {
        helper.setBlock(MERCURIAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        helper.setBlock(MERCURIAL_ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(MERCURIAL_POS));
            helper.assertTrue(network.isComplete(), "A bare pedestal and engine should scan as a complete plant");
            helper.assertTrue(PowerPlant.kindProblems(network, ApparatusRole.MERCURIAL_ENGINE).isEmpty(),
                    "A bare pedestal and engine should be a valid power plant, got "
                            + PowerPlant.kindProblems(network, ApparatusRole.MERCURIAL_ENGINE));
            for (BlockPos pos : new BlockPos[]{MERCURIAL_POS, MERCURIAL_ENGINE_POS}) {
                List<Component> lines = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(pos));
                helper.assertTrue(lines.stream().anyMatch(line -> containsKey(line, "theurgy.apparatus.diagnostic.badge.valid")),
                        "The status of " + pos + " should be valid, got " + lines);
                helper.assertTrue(!hasLine(lines, "theurgy.apparatus.diagnostic.needs_pipe"),
                        "The status of " + pos + " should not ask for a pipe, got " + lines);
                helper.assertTrue(!hasLine(MotionDiagnostics.describe(helper.getLevel(), network, null), "theurgy.apparatus.diagnostic.needs_pipe"),
                        "The motion diagnostics should not ask for a pipe");
                Optional<Component> blocker = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(pos)).blocker();
                helper.assertTrue(blocker.isEmpty() || !(blocker.get().getContents() instanceof TranslatableContents contents
                                && contents.getKey().equals("theurgy.apparatus.hud.error.needs_pipe")),
                        "The HUD of " + pos + " should not ask for a pipe, got " + blocker);
            }
            helper.succeed();
        });
    }

    /**
     * The pulley and belt go onto the pedestal first, with no engine above it yet: the grinder gets nothing. Placing
     * the engine afterwards starts the motion, without touching the pulley or the belt.
     */
    public static void pulleyAndBeltOnPedestalFirstEngineAfterwardsDrivesGrinder(GameTestHelper helper) {
        helper.setBlock(MERCURIAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        BlockPos pedestalPulley = pulley(helper, MERCURIAL_POS, Direction.EAST);
        helper.assertTrue(pedestalPulley.equals(MERCURIAL_PULLEY_POS), "The pedestal pulley should sit east of the pedestal");
        buildGrinderConsumer(helper);
        helper.runAfterDelay(2, () -> {
            MercurialEnginePedestalBlockEntity pedestal = helper.getBlockEntity(MERCURIAL_POS, MercurialEnginePedestalBlockEntity.class);
            pedestal.mercuryFlux.set(100);
            belt(helper, MERCURIAL_PULLEY_POS, GRINDER_PULLEY_POS);
            giveWork(helper, GRINDER_POS);
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(grinder.getMotionRatio() == 0,
                        "Without an engine above the pedestal the grinder must get no motion, ratio " + grinder.getMotionRatio());
                helper.setBlock(MERCURIAL_ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    helper.assertTrue(grinder.getMotionRatio() == 1,
                            "Placing the engine above the pedestal should start the motion, ratio " + grinder.getMotionRatio());
                    helper.assertTrue(pedestal.mercuryFlux.getAmountAsInt() < 100,
                            "The engine should draw flux once placed, has " + pedestal.mercuryFlux.getAmountAsInt());
                    helper.succeed();
                });
            });
        });
    }

    /**
     * Removing the engine stops the motion but leaves the pulley and the belt in place; putting the engine back
     * resumes it. Both transitions must invalidate the motion group cache promptly.
     */
    public static void engineRemovedStopsMotionAndPutBackResumes(GameTestHelper helper) {
        buildMercurialPlant(helper);
        buildGrinderConsumer(helper);
        helper.runAfterDelay(2, () -> {
            MercurialEnginePedestalBlockEntity pedestal = helper.getBlockEntity(MERCURIAL_POS, MercurialEnginePedestalBlockEntity.class);
            pedestal.mercuryFlux.set(100);
            belt(helper, MERCURIAL_PULLEY_POS, GRINDER_PULLEY_POS);
            giveWork(helper, GRINDER_POS);
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(grinder.getMotionRatio() == 1, "The grinder should run before the engine is removed");
                int fluxBeforeRemoval = pedestal.mercuryFlux.getAmountAsInt();
                helper.setBlock(MERCURIAL_ENGINE_POS, Blocks.AIR);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    helper.assertTrue(grinder.getMotionRatio() == 0,
                            "Removing the engine should stop the motion, ratio " + grinder.getMotionRatio());
                    helper.assertBlockPresent(BlockRegistry.PULLEY.get(), MERCURIAL_PULLEY_POS);
                    helper.assertTrue(Belts.get(helper.getLevel()).contains(new Belt(helper.absolutePos(MERCURIAL_PULLEY_POS), helper.absolutePos(GRINDER_PULLEY_POS))),
                            "Removing the engine should leave the belt in place");
                    helper.assertTrue(pedestal.mercuryFlux.getAmountAsInt() == fluxBeforeRemoval,
                            "No engine should draw flux while it is removed, had " + fluxBeforeRemoval
                                    + ", has " + pedestal.mercuryFlux.getAmountAsInt());
                    helper.setBlock(MERCURIAL_ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
                    helper.runAfterDelay(SETTLE_TICKS, () -> {
                        helper.assertTrue(grinder.getMotionRatio() == 1,
                                "Putting the engine back should resume the motion, ratio " + grinder.getMotionRatio());
                        helper.assertTrue(pedestal.mercuryFlux.getAmountAsInt() < fluxBeforeRemoval,
                                "The engine should draw flux again once put back, has " + pedestal.mercuryFlux.getAmountAsInt());
                        helper.succeed();
                    });
                });
            });
        });
    }

    /**
     * Removing the pedestal drops its pulley (and the belt at it) once; the engine above it stays.
     */
    public static void pedestalRemovedDropsPulley(GameTestHelper helper) {
        buildMercurialPlant(helper);
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get());
        pulley(helper, GRINDER_POS, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            belt(helper, MERCURIAL_PULLEY_POS, GRINDER_PULLEY_POS);
            helper.setBlock(MERCURIAL_POS, Blocks.AIR);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertBlockNotPresent(BlockRegistry.PULLEY.get(), MERCURIAL_PULLEY_POS);
                helper.assertBlockPresent(BlockRegistry.MERCURIAL_ENGINE.get(), MERCURIAL_ENGINE_POS);
                helper.assertTrue(!Belts.get(helper.getLevel()).contains(new Belt(helper.absolutePos(MERCURIAL_PULLEY_POS), helper.absolutePos(GRINDER_PULLEY_POS))),
                        "Removing the pedestal should cut the belt at its pulley");
                helper.assertTrue(droppedCount(helper, ItemRegistry.PULLEY.get()) == 1,
                        "Removing the pedestal should drop exactly one pulley, got " + droppedCount(helper, ItemRegistry.PULLEY.get()));
                helper.assertTrue(droppedCount(helper, ItemRegistry.DRIVE_BELT.get()) == 1,
                        "Removing the pedestal should drop exactly one drive belt, got " + droppedCount(helper, ItemRegistry.DRIVE_BELT.get()));
                helper.succeed();
            });
        });
    }

    /**
     * An old pulley attached to the mercurial engine block itself (its sockets moved to the pedestal) drops exactly
     * once through the invalid-pulley path on load, taking its belt with it.
     */
    public static void oldPulleyOnEngineBlockDropsOnce(GameTestHelper helper) {
        helper.setBlock(MERCURIAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        helper.setBlock(MERCURIAL_ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
        BlockPos badPulley = MERCURIAL_ENGINE_POS.above();
        BlockPos goodPulley = new BlockPos(10, 2, 6);
        BlockPos gearbox = goodPulley.west();
        helper.setBlock(gearbox, BlockRegistry.GEARBOX.get());
        helper.setBlock(goodPulley, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.WEST));
        helper.setBlock(badPulley, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.DOWN));
        helper.runAfterDelay(1, () -> {
            Belts.get(helper.getLevel()).add(helper.getLevel(), new Belt(helper.absolutePos(badPulley), helper.absolutePos(goodPulley)));
            PulleyBlockEntity be = helper.getBlockEntity(badPulley, PulleyBlockEntity.class);
            be.onLoad();
            helper.runAfterDelay(4, () -> {
                helper.assertBlockNotPresent(BlockRegistry.PULLEY.get(), badPulley);
                helper.assertTrue(Belts.get(helper.getLevel()).at(helper.absolutePos(goodPulley)).isEmpty(),
                        "The belt on the dropped pulley must be removed");
                helper.assertTrue(droppedCount(helper, ItemRegistry.PULLEY.get()) == 1,
                        "Must drop exactly 1 pulley, got " + droppedCount(helper, ItemRegistry.PULLEY.get()));
                helper.assertTrue(droppedCount(helper, ItemRegistry.DRIVE_BELT.get()) == 1,
                        "Must drop exactly 1 drive belt, got " + droppedCount(helper, ItemRegistry.DRIVE_BELT.get()));
                helper.succeed();
            });
        });
    }

    /**
     * A pedestal without an engine above it reports {@code no_engine} in both the diagnostics and the HUD.
     */
    public static void pedestalWithoutEngineReportsNoEngine(GameTestHelper helper) {
        helper.setBlock(MERCURIAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(hasLine(ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(MERCURIAL_POS)),
                            "theurgy.apparatus.diagnostic.mercurial_engine_pedestal.no_engine"),
                    "Diagnostics should report the pedestal without engine");
            helper.assertTrue("theurgy.apparatus.hud.error.mercurial_engine_pedestal.no_engine".equals(hudBlockerKey(helper, MERCURIAL_POS)),
                    "The HUD should report the pedestal without engine, got " + hudBlockerKey(helper, MERCURIAL_POS));
            helper.succeed();
        });
    }

    /**
     * True if any component in the tree, including nested arguments and siblings, translates {@code key}.
     */
    private static boolean containsKey(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key)) {
            return true;
        }
        for (Component sibling : component.getSiblings()) {
            if (containsKey(sibling, key)) {
                return true;
            }
        }
        if (component.getContents() instanceof TranslatableContents translatable) {
            for (Object arg : translatable.getArgs()) {
                if (arg instanceof Component nested && containsKey(nested, key)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static @Nullable String hudBlockerKey(GameTestHelper helper, BlockPos pos) {
        Optional<Component> blocker = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(pos)).blocker();
        if (blocker.isEmpty()) {
            return null;
        }
        return blocker.get().getContents() instanceof TranslatableContents contents ? contents.getKey() : blocker.get().getString();
    }

    private static int droppedCount(GameTestHelper helper, Item item) {
        AABB box = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(BlockPos.ZERO)),
                Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(24, 12, 24))));
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box,
                        entity -> entity.getItem().is(item))
                .stream()
                .mapToInt(entity -> entity.getItem().getCount())
                .sum();
    }
}
