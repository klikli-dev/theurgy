// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanSiphonBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pelican.PelicanVisual;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.CondensationVisual;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacAccumulatorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacCondenserBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacCondenserBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;

import static com.klikli_dev.theurgy.gametest.MotionTestSupport.ensureBelt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.pulley;

/**
 * Gametests for the Sal Ammoniac apparatus multiblock: side-by-side 2-block Pelican (Vessel + Siphon),
 * 3-block Centrifuge (Motor -> Chamber -> Cap), 2-block Sal Ammoniac Accumulator + Condenser (controller/output),
 * optional Tank/Pump, and no Heater requirement.
 */
public class SalAmmoniacApparatusGameTests {

    private static final BlockPos PELICAN_VESSEL_POS = new BlockPos(0, 1, 1);
    private static final BlockPos PELICAN_SIPHON_POS = new BlockPos(1, 1, 1);
    private static final BlockPos PELICAN_PIPE_POS = new BlockPos(0, 1, 2);
    private static final BlockPos HUB_PIPE_POS = new BlockPos(1, 1, 2);
    private static final BlockPos TANK_POS = new BlockPos(1, 1, 3);
    private static final BlockPos SOUTH_PIPE_POS = new BlockPos(2, 1, 2);
    private static final BlockPos ACCUMULATOR_POS = new BlockPos(2, 1, 1);
    private static final BlockPos CONDENSER_POS = new BlockPos(2, 2, 1);
    private static final BlockPos CENTRIFUGE_PIPE_POS = new BlockPos(3, 1, 2);
    private static final BlockPos CENTRIFUGE_MOTOR_POS = new BlockPos(3, 1, 1);
    private static final BlockPos CENTRIFUGE_CHAMBER_POS = new BlockPos(3, 2, 1);
    private static final BlockPos CENTRIFUGE_CAP_POS = new BlockPos(3, 3, 1);
    private static final BlockPos LINK_PIPE_POS = new BlockPos(2, 1, 3);

    // The first motor is belted from its north side: a belt from below would pass the second motor's pipe.
    private static final BlockPos MOTOR_PULLEY_POS = new BlockPos(3, 1, 0);
    private static final BlockPos SECOND_MOTOR_PULLEY_POS = new BlockPos(4, 1, 0);
    private static final BlockPos ENGINE_PULLEY_POS = new BlockPos(6, 1, 0);

    // The engine is a power plant of its own: its own pedestal, no pipe to the machine, belts to the consumers.
    // It stands on the north-east edge, so its belts to the motors pass no pipe of the machine.
    private static final BlockPos PEDESTAL_POS = new BlockPos(7, 1, 0);
    private static final BlockPos ENGINE_POS = new BlockPos(7, 2, 0);

    // Second pelican (rotated EAST: vessel at (0,1,3) connects NORTH via local WEST to PELICAN_PIPE_POS at (0,1,2), siphon at (0,1,4))
    private static final BlockPos SECOND_PELICAN_VESSEL_POS = new BlockPos(0, 1, 3);
    private static final BlockPos SECOND_PELICAN_SIPHON_POS = new BlockPos(0, 1, 4);

    // Second centrifuge stack
    private static final BlockPos SECOND_CENTRIFUGE_PIPE_POS = new BlockPos(4, 1, 2);
    private static final BlockPos SECOND_CENTRIFUGE_MOTOR_POS = new BlockPos(4, 1, 1);
    private static final BlockPos SECOND_CENTRIFUGE_CHAMBER_POS = new BlockPos(4, 2, 1);
    private static final BlockPos SECOND_CENTRIFUGE_CAP_POS = new BlockPos(4, 3, 1);

    // Pump supply
    private static final BlockPos WATER_SOURCE_POS = new BlockPos(0, 1, 4);
    private static final BlockPos PUMP_POS = new BlockPos(0, 2, 4);
    private static final BlockPos PUMP_PIPE_A_POS = new BlockPos(1, 2, 4);
    private static final BlockPos PUMP_PIPE_B_POS = new BlockPos(1, 2, 3);

    private static void buildFullMachine(GameTestHelper helper, boolean withTank, boolean withEngine) {
        helper.setBlock(PELICAN_VESSEL_POS, BlockRegistry.PELICAN_VESSEL.get());
        helper.setBlock(PELICAN_SIPHON_POS, BlockRegistry.PELICAN_SIPHON.get());
        helper.setBlock(PELICAN_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(HUB_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(SOUTH_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ACCUMULATOR_POS, BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get());
        helper.setBlock(CONDENSER_POS, BlockRegistry.SAL_AMMONIAC_CONDENSER.get());
        helper.setBlock(CENTRIFUGE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(CENTRIFUGE_MOTOR_POS, BlockRegistry.CENTRIFUGE_MOTOR.get());
        helper.setBlock(CENTRIFUGE_CHAMBER_POS, BlockRegistry.CENTRIFUGE_CHAMBER.get());
        helper.setBlock(CENTRIFUGE_CAP_POS, BlockRegistry.CENTRIFUGE_CAP.get());
        if (withTank) {
            helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        }
        if (withEngine) {
            helper.setBlock(PEDESTAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                    .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
            helper.setBlock(ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
            pulley(helper, ENGINE_POS, Direction.WEST);
            pulley(helper, CENTRIFUGE_MOTOR_POS, Direction.NORTH);
            // Joins the tank to the south pipe, which is the water path to the accumulator. It carries no engine.
            helper.setBlock(LINK_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        }
    }

    /**
     * Sets the engine's flux and belts it to the centrifuge motors. The second motor is only belted when it is placed.
     * Belts are only added once.
     */
    private static void fillEngineFlux(GameTestHelper helper, int flux) {
        MercurialEnginePedestalBlockEntity pedestal = helper.getBlockEntity(PEDESTAL_POS, MercurialEnginePedestalBlockEntity.class);
        pedestal.mercuryFlux.set(flux);
        if (helper.getBlockState(SECOND_CENTRIFUGE_MOTOR_POS).is(BlockRegistry.CENTRIFUGE_MOTOR.get())) {
            BlockPos relay = new BlockPos(5, 3, 0);
            if (helper.getBlockState(relay).isAir()) {
                helper.setBlock(relay, BlockRegistry.GEARBOX.get());
                ensureBelt(helper, pulley(helper, relay, Direction.EAST), pulley(helper, ENGINE_POS, Direction.UP));
                ensureBelt(helper, pulley(helper, relay, Direction.WEST), MOTOR_PULLEY_POS);
                ensureBelt(helper, pulley(helper, relay, Direction.DOWN), SECOND_MOTOR_PULLEY_POS);
            }
            return;
        }
        ensureBelt(helper, ENGINE_PULLEY_POS, MOTOR_PULLEY_POS);
    }

    private static void fillTank(GameTestHelper helper, BlockPos pos, FluidStack fluid) {
        TankBlockEntity tank = helper.getBlockEntity(pos, TankBlockEntity.class);
        tank.tank.setFluid(fluid);
    }

    private static void insertIntoPelican(GameTestHelper helper, BlockPos pos, ItemStack stack) {
        PelicanVesselBlockEntity pelican = helper.getBlockEntity(pos, PelicanVesselBlockEntity.class);
        pelican.input.set(0, ItemResource.of(stack), stack.getCount());
    }

    /**
     * Injects progress so a 500-tick recipe finishes inside the test timeout without weakening
     * assertions: each pelican circulation job is put one tick from circulated and the current
     * separation job one tick from separated, so the next real master tick completes each stage
     * through the normal code path. No-op while a stage has no job yet.
     */
    private static void fastForward(GameTestHelper helper, BlockPos... pelicanPositions) {
        for (BlockPos pos : pelicanPositions) {
            PelicanVesselBlockEntity.CirculationJob job =
                    helper.getBlockEntity(pos, PelicanVesselBlockEntity.class).getCirculationJob();
            if (job != null && !job.circulated) {
                job.progress = job.circulationTicks - 1;
            }
        }
        SalAmmoniacAccumulatorBlockEntity.SeparationJob separation =
                helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class).getSeparationJob();
        if (separation != null && !separation.separated) {
            separation.progress = separation.separationTicks - 1;
        }
    }

    /** Schedules {@link #fastForward} every three ticks so both stages finish quickly however late they start. */
    private static void scheduleFastForward(GameTestHelper helper, BlockPos... pelicanPositions) {
        scheduleFastForward(helper, 44, pelicanPositions);
    }

    private static void scheduleFastForward(GameTestHelper helper, int maxDelay, BlockPos... pelicanPositions) {
        // Must be called from the test method's top level, never from inside a runAfterDelay callback:
        // tickInternal iterates runAtTickTimeMap while running due callbacks, so adding entries from
        // inside a callback can rehash the map under the live iterator and crash or skip entries.
        // Top-level calls happen before the first iteration. Delays start at 3 so the tick-1/2 setup
        // callbacks always run first.
        for (int delay = 3; delay <= maxDelay; delay += 3) {
            helper.runAfterDelay(delay, () -> fastForward(helper, pelicanPositions));
        }
    }

    /**
     * Predicts the state a player (facing SOUTH, yaw 0) would place {@code block} at {@code relativePos}, so tests
     * can then place that exact state and exercise the server-side {@code onPlace} partner rotation.
     */
    private static BlockState pelicanPlacementState(GameTestHelper helper, Block block, BlockPos relativePos) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(0);
        player.setXRot(0);
        BlockPos absPos = helper.absolutePos(relativePos);
        var hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.EAST, absPos, false);
        var context = new BlockPlaceContext(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new ItemStack(block.asItem()), hit);
        return block.getStateForPlacement(context);
    }

    private static boolean hasLine(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    public static void fullMachineIsValid(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(2, () -> {
            SalAmmoniacAccumulatorBlockEntity controller = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            ApparatusNetwork scan = controller.getLastScan();
            helper.assertTrue(scan != null && scan.isComplete(), "Network scan should be complete");
            var status = controller.evaluate(scan);
            helper.assertTrue(status.valid(), "Full sal ammoniac machine should be valid, problems: " + status.problems());
            helper.succeed();
        });
    }

    public static void missingPelicanSiphonIsInvalid(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.setBlock(PELICAN_SIPHON_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            SalAmmoniacAccumulatorBlockEntity controller = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            var status = controller.evaluate(controller.getLastScan());
            helper.assertTrue(!status.valid(), "Machine without pelican siphon must be invalid");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.missing_role"),
                    "Should report missing pelican siphon role");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.adjacency"),
                    "Should report missing pelican siphon adjacency");
            helper.succeed();
        });
    }

    public static void missingCondenserIsInvalid(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.setBlock(CONDENSER_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            SalAmmoniacAccumulatorBlockEntity controller = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            var status = controller.evaluate(controller.getLastScan());
            helper.assertTrue(!status.valid(), "Accumulator without condenser must be invalid");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.missing_role"),
                    "Should report missing condenser role");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.adjacency"),
                    "Should report missing condenser adjacency");
            helper.succeed();
        });
    }

    public static void incompleteCentrifugeStackIsInvalid(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.setBlock(CENTRIFUGE_CAP_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            SalAmmoniacAccumulatorBlockEntity controller = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            var status = controller.evaluate(controller.getLastScan());
            helper.assertTrue(!status.valid(), "Centrifuge missing cap must be invalid");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.missing_role"),
                    "Should report missing centrifuge cap role");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.adjacency"),
                    "Should report missing centrifuge cap adjacency");
            helper.succeed();
        });
    }

    public static void unpipedPelicanReportsNeedsPipe(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.setBlock(PELICAN_PIPE_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            ApparatusHudSnapshot snapshot = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(PELICAN_VESSEL_POS));
            helper.assertTrue(snapshot.blocker().isPresent()
                            && snapshot.blocker().get().getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.hud.error.needs_pipe"),
                    "Unpiped pelican vessel should report needs_pipe on HUD");
            helper.succeed();
        });
    }

    public static void waterOnlyProducesSalAmmoniac(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        scheduleFastForward(helper, PELICAN_VESSEL_POS);
        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
        });
        helper.succeedWhen(() -> {
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            helper.assertTrue(outputAcc.tank.getFluid().is(FluidRegistry.SAL_AMMONIAC.get())
                            && outputAcc.tank.getFluidAmount() >= 100,
                    "Sal ammoniac accumulator should receive 100 mB sal ammoniac from 1000 mB water");
            TankBlockEntity inputTank = helper.getBlockEntity(TANK_POS, TankBlockEntity.class);
            helper.assertTrue(inputTank.tank.getFluidAmount() == 0,
                    "Input tank should be drained to 0 mB, got " + inputTank.tank.getFluidAmount());
        });
    }

    public static void waterAndCrystalProducesFullBucketSalAmmoniac(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        scheduleFastForward(helper, PELICAN_VESSEL_POS);
        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            insertIntoPelican(helper, PELICAN_VESSEL_POS, new ItemStack(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), 1));
        });
        helper.succeedWhen(() -> {
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            helper.assertTrue(outputAcc.tank.getFluid().is(FluidRegistry.SAL_AMMONIAC.get())
                            && outputAcc.tank.getFluidAmount() == 1000,
                    "Sal ammoniac accumulator should receive 1000 mB sal ammoniac when crystal solute is present, got "
                            + outputAcc.tank.getFluidAmount());
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            helper.assertTrue(pelican.getInputSolute().isEmpty(), "Crystal solute should be consumed");
        });
    }

    public static void crystallizedWaterWorksWithoutTank(GameTestHelper helper) {
        buildFullMachine(helper, false, true);
        scheduleFastForward(helper, PELICAN_VESSEL_POS);
        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 20000);
            insertIntoPelican(helper, PELICAN_VESSEL_POS, new ItemStack(ItemRegistry.CRYSTALLIZED_WATER.get(), 1));
        });
        helper.succeedWhen(() -> {
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            helper.assertTrue(outputAcc.tank.getFluid().is(Fluids.WATER)
                            && outputAcc.tank.getFluidAmount() == 1000,
                    "Sal ammoniac accumulator should receive 1000 mB water from crystallized water without a Tank block");
        });
    }

    public static void missingWaterStallsSoluteAndReportsDiagnosticsAndHud(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 20000);
            insertIntoPelican(helper, PELICAN_VESSEL_POS, new ItemStack(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), 1));
        });
        helper.runAfterDelay(20, () -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            helper.assertTrue(!pelican.hasCirculationJob(), "Pelican must not start circulating crystal without water");

            List<Component> diag = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(ACCUMULATOR_POS));
            helper.assertTrue(hasLine(diag, "theurgy.apparatus.sal_ammoniac.blocked.no_evaporant"),
                    "Diagnostics should report missing evaporant");

            ApparatusHudSnapshot pelicanHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(PELICAN_VESSEL_POS));
            helper.assertTrue(pelicanHud.blocker().isPresent()
                            && pelicanHud.blocker().get().getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.sal_ammoniac.blocked.no_evaporant"),
                    "Pelican HUD should report missing evaporant");
            helper.succeed();
        });
    }

    public static void noMotionStallsCentrifugeSeparation(GameTestHelper helper) {
        buildFullMachine(helper, true, false);
        scheduleFastForward(helper, PELICAN_VESSEL_POS);
        helper.runAfterDelay(1, () -> {
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            insertIntoPelican(helper, PELICAN_VESSEL_POS, new ItemStack(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), 1));
        });
        helper.runAfterDelay(30, () -> {
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            helper.assertTrue(outputAcc.tank.isEmpty(), "Output accumulator must remain empty without motion for centrifuge");
            helper.assertTrue(outputAcc.hasSeparatingFluid(), "Controller should hold fluid waiting in separation stage");

            List<Component> diag = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(ACCUMULATOR_POS));
            helper.assertTrue(hasLine(diag, "theurgy.apparatus.motion.centrifuge_motor.no_motion"),
                    "Diagnostics should report centrifuge motor has no motion");
            helper.succeed();
        });
    }

    public static void fullAccumulatorStallsSeparation(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        scheduleFastForward(helper, PELICAN_VESSEL_POS);
        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 20000);
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            outputAcc.tank.setFluid(new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), outputAcc.tank.getCapacity()));
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            insertIntoPelican(helper, PELICAN_VESSEL_POS, new ItemStack(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), 1));
        });
        helper.runAfterDelay(35, () -> {
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            helper.assertTrue(outputAcc.hasSeparatingFluid(),
                    "Completed separation should stay buffered in controller while accumulator is full");
            List<Component> diag = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(ACCUMULATOR_POS));
            helper.assertTrue(hasLine(diag, "theurgy.apparatus.sal_ammoniac.blocked.tank_full"),
                    "Diagnostics should report sal ammoniac accumulator is full");
            helper.succeed();
        });
    }

    public static void twoPelicansProcessInParallel(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.setBlock(SECOND_PELICAN_VESSEL_POS, BlockRegistry.PELICAN_VESSEL.get().defaultBlockState()
                .setValue(PelicanVesselBlock.FACING, Direction.EAST));
        helper.setBlock(SECOND_PELICAN_SIPHON_POS, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState()
                .setValue(PelicanSiphonBlock.FACING, Direction.EAST));
        scheduleFastForward(helper, PELICAN_VESSEL_POS, SECOND_PELICAN_VESSEL_POS);

        helper.runAfterDelay(2, () -> {
            SalAmmoniacAccumulatorBlockEntity controller = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            var status = controller.evaluate(controller.getLastScan());
            helper.assertTrue(status.valid(), "Machine with rotated second side-by-side pelican should be valid, problems: " + status.problems());
            fillEngineFlux(helper, 40000);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 2000));
            insertIntoPelican(helper, PELICAN_VESSEL_POS, new ItemStack(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), 2));
        });
        helper.succeedWhen(() -> {
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            helper.assertTrue(outputAcc.tank.getFluid().is(FluidRegistry.SAL_AMMONIAC.get())
                            && outputAcc.tank.getFluidAmount() == 2000,
                    "Two parallel pelicans should produce 2000 mB sal ammoniac from 2 crystals");
        });
    }

    public static void secondCentrifugeSpeedsUpSeparation(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.setBlock(SECOND_CENTRIFUGE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(SECOND_CENTRIFUGE_MOTOR_POS, BlockRegistry.CENTRIFUGE_MOTOR.get());
        pulley(helper, SECOND_CENTRIFUGE_MOTOR_POS, Direction.NORTH);
        helper.setBlock(SECOND_CENTRIFUGE_CHAMBER_POS, BlockRegistry.CENTRIFUGE_CHAMBER.get());
        helper.setBlock(SECOND_CENTRIFUGE_CAP_POS, BlockRegistry.CENTRIFUGE_CAP.get());
        scheduleFastForward(helper, PELICAN_VESSEL_POS);

        helper.runAfterDelay(2, () -> {
            SalAmmoniacAccumulatorBlockEntity controller = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            ApparatusNetwork scan = controller.getLastScan();
            helper.assertTrue(controller.evaluate(scan).valid(), "Two-centrifuge sal ammoniac machine should be valid");
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.CENTRIFUGE_MOTOR).size() == 2,
                    "Network should find both centrifuge motors");
            fillEngineFlux(helper, 40000);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            insertIntoPelican(helper, PELICAN_VESSEL_POS, new ItemStack(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), 1));
        });
        helper.succeedWhen(() -> {
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            helper.assertTrue(outputAcc.tank.getFluidAmount() == 1000,
                    "Two centrifuges should complete separation into sal ammoniac accumulator");
        });
    }

    public static void pumpSuppliesWaterForSalAmmoniac(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.setBlock(new BlockPos(0, 1, 3), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 1, 4), Blocks.STONE);
        helper.setBlock(WATER_SOURCE_POS, Blocks.WATER);
        helper.setBlock(PUMP_POS, BlockRegistry.PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
        helper.setBlock(PUMP_PIPE_A_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(PUMP_PIPE_B_POS, BlockRegistry.BRASS_PIPE.get());
        // Without a belt the pump runs at the passive rate (1 mB/tick), which cannot deliver the 1000 mB
        // the water-only recipe needs within the test timeout, so producing sal ammoniac proves the belt
        // drives it. Its south pulley is belted to the engine through a relay.
        BlockPos pumpPulley = pulley(helper, PUMP_POS, Direction.SOUTH);
        scheduleFastForward(helper, 200, PELICAN_VESSEL_POS);

        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 40000);
            //The relay stands east of the pedestal. The engine takes no pulleys itself, so the helper puts
            //Direction.UP on the pedestal's east socket below it (its west socket already belts the centrifuge
            //motor); the pump's belt comes from the relay's west pulley.
            BlockPos relay = new BlockPos(9, 3, 5);
            helper.setBlock(relay, BlockRegistry.GEARBOX.get());
            ensureBelt(helper, pulley(helper, relay, Direction.WEST), pulley(helper, ENGINE_POS, Direction.UP));
            ensureBelt(helper, pulley(helper, relay, Direction.WEST), pumpPulley);
        });
        helper.runAfterDelay(10, () -> {
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            helper.assertTrue(pump.getMotionRatio() > 0.0,
                    "Pump should be driven by motion through its belt, got ratio " + pump.getMotionRatio());
        });
        helper.succeedWhen(() -> {
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            helper.assertTrue(outputAcc.tank.getFluid().is(FluidRegistry.SAL_AMMONIAC.get())
                            && outputAcc.tank.getFluidAmount() >= 100,
                    "Pump should supply water to Tank so Pelican + Centrifuge produce sal ammoniac into Accumulator"
                            + " (pump=" + pump.tank.getFluidAmount()
                            + " tank=" + helper.getBlockEntity(TANK_POS, TankBlockEntity.class).tank.getFluidAmount()
                            + " accumulator=" + outputAcc.tank.getFluidAmount()
                            + " motionRatio=" + helper.getBlockEntity(CENTRIFUGE_MOTOR_POS, CentrifugeMotorBlockEntity.class).getMotionRatio() + ")");
        });
    }

    public static void breakingPelicanDropsInputAndInProgressSolute(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            insertIntoPelican(helper, PELICAN_VESSEL_POS, new ItemStack(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), 2));
        });
        helper.runAfterDelay(15, () -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            helper.assertTrue(pelican.hasCirculationJob(), "Pelican should be circulating crystal");
            helper.destroyBlock(PELICAN_VESSEL_POS);
        });
        helper.succeedWhen(() -> {
            helper.assertItemEntityCountIs(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), PELICAN_VESSEL_POS, 2.0, 2);
        });
    }

    public static void pelicanRejectsInvalidItemAndEmptyHandExtracts(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(2, () -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);

            try (var tx = Transaction.openRoot()) {
                var rejected = ItemUtil.insertItemReturnRemaining(pelican.inputInsertOnly, 0, new ItemStack(Items.COBBLESTONE, 1), false, tx);
                helper.assertTrue(rejected.getCount() == 1, "Pelican should reject non-solute items");
            }

            Component msg = pelican.describeRejection(new ItemStack(Items.COBBLESTONE));
            helper.assertTrue(msg != null
                            && msg.getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.pelican.rejected.no_recipe"),
                    "Pelican should provide no_recipe rejection message");

            pelican.input.set(0, ItemResource.of(new ItemStack(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), 1)), 1);
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            pelican.giveContentsTo(player);
            helper.assertTrue(pelican.isEmpty(), "Empty-hand extraction should clear pelican input");
            helper.assertTrue(player.getInventory().countItem(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get()) == 1,
                    "Player should receive extracted crystal");
            helper.succeed();
        });
    }

    public static void pelicanPlacementRotatesLoneSiphon(GameTestHelper helper) {
        BlockPos vesselPos = new BlockPos(2, 1, 2);
        BlockPos siphonPos = new BlockPos(3, 1, 2);
        helper.setBlock(siphonPos, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState()
                .setValue(PelicanSiphonBlock.FACING, Direction.SOUTH));

        BlockState placed = pelicanPlacementState(helper, BlockRegistry.PELICAN_VESSEL.get(), vesselPos);
        // Siphon is EAST of the vessel placement, so both parts must face NORTH to couple.
        helper.assertTrue(placed.getValue(PelicanVesselBlock.FACING) == Direction.NORTH,
                "Vessel placed west of a lone siphon should snap to NORTH, got " + placed.getValue(PelicanVesselBlock.FACING));

        helper.setBlock(vesselPos, placed);
        helper.assertTrue(helper.getBlockState(siphonPos).getValue(PelicanSiphonBlock.FACING) == Direction.NORTH,
                "Lone siphon should be rotated SOUTH -> NORTH to complete the pelican");
        PelicanVesselBlockEntity pelican = helper.getBlockEntity(vesselPos, PelicanVesselBlockEntity.class);
        helper.assertTrue(pelican.isPairComplete(), "Auto-rotated pelican should be complete");
        helper.succeed();
    }

    public static void pelicanPlacementRotatesLoneVessel(GameTestHelper helper) {
        BlockPos vesselPos = new BlockPos(2, 1, 2);
        BlockPos siphonPos = new BlockPos(3, 1, 2);
        helper.setBlock(vesselPos, BlockRegistry.PELICAN_VESSEL.get().defaultBlockState()
                .setValue(PelicanVesselBlock.FACING, Direction.EAST));

        BlockState placed = pelicanPlacementState(helper, BlockRegistry.PELICAN_SIPHON.get(), siphonPos);
        // Vessel is WEST of the siphon placement, so both parts must face NORTH to couple.
        helper.assertTrue(placed.getValue(PelicanSiphonBlock.FACING) == Direction.NORTH,
                "Siphon placed east of a lone vessel should snap to NORTH, got " + placed.getValue(PelicanSiphonBlock.FACING));

        helper.setBlock(siphonPos, placed);
        helper.assertTrue(helper.getBlockState(vesselPos).getValue(PelicanVesselBlock.FACING) == Direction.NORTH,
                "Lone vessel should be rotated EAST -> NORTH to complete the pelican");
        PelicanVesselBlockEntity pelican = helper.getBlockEntity(vesselPos, PelicanVesselBlockEntity.class);
        helper.assertTrue(pelican.isPairComplete(), "Auto-rotated pelican should be complete");
        helper.succeed();
    }

    public static void pelicanPlacementLeavesPairedPartnerAlone(GameTestHelper helper) {
        BlockPos vesselPos = new BlockPos(2, 1, 2);
        BlockPos siphonPos = new BlockPos(3, 1, 2);
        BlockPos extraVesselPos = new BlockPos(3, 1, 3);
        helper.setBlock(vesselPos, BlockRegistry.PELICAN_VESSEL.get().defaultBlockState()
                .setValue(PelicanVesselBlock.FACING, Direction.NORTH));
        helper.setBlock(siphonPos, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState()
                .setValue(PelicanSiphonBlock.FACING, Direction.NORTH));

        // The extra vessel is placed south of an already-coupled siphon; coupling there would require WEST.
        BlockState placed = pelicanPlacementState(helper, BlockRegistry.PELICAN_VESSEL.get(), extraVesselPos);
        helper.assertTrue(placed.getValue(PelicanVesselBlock.FACING) != Direction.WEST,
                "Vessel placed next to an already-coupled siphon must not turn to couple with it, got "
                        + placed.getValue(PelicanVesselBlock.FACING));

        helper.setBlock(extraVesselPos, placed);
        helper.assertTrue(helper.getBlockState(siphonPos).getValue(PelicanSiphonBlock.FACING) == Direction.NORTH,
                "Already-coupled siphon must not be rotated");
        helper.assertTrue(helper.getBlockState(vesselPos).getValue(PelicanVesselBlock.FACING) == Direction.NORTH,
                "Already-coupled vessel must not be rotated");
        helper.assertTrue(helper.getBlockState(extraVesselPos).getValue(PelicanVesselBlock.FACING)
                        == placed.getValue(PelicanVesselBlock.FACING),
                "Newly placed vessel facing must be left alone next to a coupled siphon");
        PelicanVesselBlockEntity pelican = helper.getBlockEntity(vesselPos, PelicanVesselBlockEntity.class);
        helper.assertTrue(pelican.isPairComplete(), "Original pelican should remain complete");
        helper.succeed();
    }

    public static void pelicanPlacementMultipleCandidatesDeterministic(GameTestHelper helper) {
        BlockPos vesselPos = new BlockPos(2, 1, 2);
        BlockPos northSiphonPos = new BlockPos(2, 1, 1);
        BlockPos eastSiphonPos = new BlockPos(3, 1, 2);

        // North siphon needs WEST (and a rotation); east siphon already faces its required NORTH.
        helper.setBlock(northSiphonPos, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState()
                .setValue(PelicanSiphonBlock.FACING, Direction.SOUTH));
        helper.setBlock(eastSiphonPos, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState()
                .setValue(PelicanSiphonBlock.FACING, Direction.NORTH));
        BlockState placed = pelicanPlacementState(helper, BlockRegistry.PELICAN_VESSEL.get(), vesselPos);
        helper.assertTrue(placed.getValue(PelicanVesselBlock.FACING) == Direction.NORTH,
                "Already-aligned east siphon should be preferred over the north siphon, got "
                        + placed.getValue(PelicanVesselBlock.FACING));
        helper.setBlock(vesselPos, placed);
        helper.assertTrue(helper.getBlockState(northSiphonPos).getValue(PelicanSiphonBlock.FACING) == Direction.SOUTH,
                "Unchosen north siphon must not be rotated");
        helper.assertTrue(helper.getBlockEntity(vesselPos, PelicanVesselBlockEntity.class).isPairComplete(),
                "Pelican coupled to the already-aligned east siphon should be complete");

        helper.setBlock(vesselPos, Blocks.AIR);
        helper.setBlock(northSiphonPos, Blocks.AIR);
        helper.setBlock(eastSiphonPos, Blocks.AIR);

        // Neither candidate is aligned: the first in NORTH, EAST, SOUTH, WEST order (north) wins and rotates.
        helper.setBlock(northSiphonPos, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState()
                .setValue(PelicanSiphonBlock.FACING, Direction.SOUTH));
        helper.setBlock(eastSiphonPos, BlockRegistry.PELICAN_SIPHON.get().defaultBlockState()
                .setValue(PelicanSiphonBlock.FACING, Direction.SOUTH));
        BlockState placedSecond = pelicanPlacementState(helper, BlockRegistry.PELICAN_VESSEL.get(), vesselPos);
        helper.assertTrue(placedSecond.getValue(PelicanVesselBlock.FACING) == Direction.WEST,
                "With no aligned candidate the north siphon's required WEST should win deterministically, got "
                        + placedSecond.getValue(PelicanVesselBlock.FACING));
        helper.setBlock(vesselPos, placedSecond);
        helper.assertTrue(helper.getBlockState(northSiphonPos).getValue(PelicanSiphonBlock.FACING) == Direction.WEST,
                "Chosen north siphon should be rotated SOUTH -> WEST");
        helper.assertTrue(helper.getBlockState(eastSiphonPos).getValue(PelicanSiphonBlock.FACING) == Direction.SOUTH,
                "Unchosen east siphon must not be rotated");
        helper.assertTrue(helper.getBlockEntity(vesselPos, PelicanVesselBlockEntity.class).isPairComplete(),
                "Pelican coupled to the chosen north siphon should be complete");
        helper.succeed();
    }

    public static void condenserJobStartingDuringDrain(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(2, () -> {
            SalAmmoniacCondenserBlockEntity condenser = helper.getBlockEntity(CONDENSER_POS, SalAmmoniacCondenserBlockEntity.class);
            FluidStack oldResult = new FluidStack(Fluids.WATER, 1000);
            FluidStack newEvaporant = new FluidStack(Fluids.WATER, 1000);
            FluidStack newResult = new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000);

            condenser.setDraining(oldResult, 100, 1, helper.getLevel().getGameTime());
            condenser.applySeparationSnapshot(newEvaporant, newResult, 5.0, 200, 2, 1.0, true, true);

            helper.assertTrue(condenser.isDraining(), "Old drain must stay active when a new job starts");
            helper.assertTrue(condenser.getDrainResult().is(Fluids.WATER), "Old drain fluid must remain separate from the new job");
            helper.assertTrue(condenser.isSeparating() && condenser.hasPool(), "New job must start immediately during drain");
            helper.assertTrue(condenser.getResult().is(FluidRegistry.SAL_AMMONIAC.get()), "New job result must be recorded immediately");
            helper.assertTrue(condenser.getSeparationTicks() == 200 && condenser.getCycleCount() == 2,
                    "New job duration and cycle count must be applied immediately");

            condenser.clearSeparationAfterDrain();
            helper.assertTrue(!condenser.isDraining() && condenser.getDrainResult().isEmpty(), "Drain must clear once faded out");
            helper.assertTrue(condenser.isSeparating() && condenser.getResult().is(FluidRegistry.SAL_AMMONIAC.get()),
                    "Ending the drain must leave the new job untouched");
            helper.succeed();
        });
    }

    public static void condenserClearsWhenAccumulatorRemoved(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(2, () -> {
            SalAmmoniacCondenserBlockEntity condenser = helper.getBlockEntity(CONDENSER_POS, SalAmmoniacCondenserBlockEntity.class);
            condenser.setDraining(new FluidStack(Fluids.WATER, 1000), 100, 1, helper.getLevel().getGameTime());
            condenser.applySeparationSnapshot(new FluidStack(Fluids.WATER, 1000),
                    new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000), 12.0, 200, 2, 1.5, true, true);
            helper.setBlock(CONDENSER_POS, helper.getBlockState(CONDENSER_POS).setValue(SalAmmoniacCondenserBlock.ACTIVE, true));
            helper.setBlock(ACCUMULATOR_POS, Blocks.AIR);
        });
        helper.runAfterDelay(5, () -> {
            SalAmmoniacCondenserBlockEntity condenser = helper.getBlockEntity(CONDENSER_POS, SalAmmoniacCondenserBlockEntity.class);
            helper.assertTrue(!condenser.isSeparating() && !condenser.hasPool() && !condenser.isDraining(),
                    "Removing the accumulator must clear job and drain flags");
            helper.assertTrue(condenser.getEvaporant().isEmpty() && condenser.getResult().isEmpty() && condenser.getDrainResult().isEmpty(),
                    "Removing the accumulator must clear stored fluids");
            helper.assertTrue(condenser.getProgressPerTick() == 0.0, "Removing the accumulator must clear progress speed");
            helper.assertTrue(!helper.getBlockState(CONDENSER_POS).getValue(SalAmmoniacCondenserBlock.ACTIVE),
                    "Removing the accumulator must turn off the condenser active state");
            helper.succeed();
        });
    }

    public static void condenserFreezesWhenNetworkBroken(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(2, () -> {
            SalAmmoniacCondenserBlockEntity condenser = helper.getBlockEntity(CONDENSER_POS, SalAmmoniacCondenserBlockEntity.class);
            condenser.applySeparationSnapshot(new FluidStack(Fluids.WATER, 1000),
                    new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000), 10.0, 200, 2, 1.5, true, true);
            helper.setBlock(SOUTH_PIPE_POS, Blocks.AIR);
        });
        helper.runAfterDelay(6, () -> {
            SalAmmoniacCondenserBlockEntity condenser = helper.getBlockEntity(CONDENSER_POS, SalAmmoniacCondenserBlockEntity.class);
            helper.assertTrue(condenser.getProgressPerTick() == 0.0,
                    "Breaking the network must freeze condenser interpolation, got " + condenser.getProgressPerTick());
            helper.assertTrue(condenser.isSeparating() && condenser.hasPool(),
                    "Breaking the network must freeze without clearing the visual state");
            helper.assertTrue(condenser.getResult().is(FluidRegistry.SAL_AMMONIAC.get()),
                    "Breaking the network must preserve the displayed result fluid");
            helper.succeed();
        });
    }

    public static void condenserSaveLoadMidJobAndLegacy(GameTestHelper helper) {
        helper.setBlock(ACCUMULATOR_POS, BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get());
        helper.setBlock(CONDENSER_POS, BlockRegistry.SAL_AMMONIAC_CONDENSER.get());
        helper.runAfterDelay(2, () -> {
            var registries = helper.getLevel().registryAccess();
            SalAmmoniacCondenserBlockEntity condenser = helper.getBlockEntity(CONDENSER_POS, SalAmmoniacCondenserBlockEntity.class);
            condenser.applySeparationSnapshot(new FluidStack(Fluids.WATER, 1000),
                    new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000), 42.5, 200, 2, 1.25, true, true);

            CompoundTag saved = condenser.saveWithoutMetadata(registries);
            SalAmmoniacCondenserBlockEntity restored = new SalAmmoniacCondenserBlockEntity(
                    helper.absolutePos(CONDENSER_POS), helper.getBlockState(CONDENSER_POS));
            restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));

            helper.assertTrue(restored.getEvaporant().is(Fluids.WATER), "Evaporant must survive save/load");
            helper.assertTrue(restored.getResult().is(FluidRegistry.SAL_AMMONIAC.get()), "Result must survive save/load");
            helper.assertTrue(restored.getSeparationTicks() == 200 && restored.getCycleCount() == 2,
                    "Separation ticks and cycle count must survive save/load");
            helper.assertTrue(Math.abs(restored.getProgressPerTick() - 1.25) < 1e-6, "Progress speed must survive save/load");
            helper.assertTrue(restored.isSeparating() && restored.hasPool(), "Active flags must survive save/load");

            // Legacy condenser save without evaporant, cycleCount, or drainResult.
            CompoundTag legacy = saved.copy();
            legacy.remove("evaporant");
            legacy.remove("cycleCount");
            legacy.remove("drainResult");
            SalAmmoniacCondenserBlockEntity fromLegacy = new SalAmmoniacCondenserBlockEntity(
                    helper.absolutePos(CONDENSER_POS), helper.getBlockState(CONDENSER_POS));
            fromLegacy.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, legacy));
            helper.assertTrue(fromLegacy.getEvaporant().isEmpty(), "Legacy save without evaporant must default to empty");
            helper.assertTrue(fromLegacy.getCycleCount() == CondensationVisual.cycleCountForSeparationTicks(200),
                    "Legacy save without cycleCount must derive it from separationTicks");
            helper.assertTrue(fromLegacy.getResult().is(FluidRegistry.SAL_AMMONIAC.get()),
                    "Legacy save must retain its result fluid");

            // Legacy draining condenser save stored the draining fluid in result.
            CompoundTag legacyDrain = legacy.copy();
            legacyDrain.putBoolean("draining", true);
            SalAmmoniacCondenserBlockEntity fromLegacyDrain = new SalAmmoniacCondenserBlockEntity(
                    helper.absolutePos(CONDENSER_POS), helper.getBlockState(CONDENSER_POS));
            fromLegacyDrain.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, legacyDrain));
            helper.assertTrue(fromLegacyDrain.isDraining() && fromLegacyDrain.getDrainResult().is(FluidRegistry.SAL_AMMONIAC.get()),
                    "Legacy draining save must move result into drainResult");
            helper.assertTrue(fromLegacyDrain.getResult().isEmpty() && !fromLegacyDrain.isSeparating() && !fromLegacyDrain.hasPool(),
                    "Legacy draining save must leave current job empty");

            // Legacy accumulator separation save without evaporant and cycleCount.
            CompoundTag accTag = new CompoundTag();
            CompoundTag sepTag = new CompoundTag();
            sepTag.put("result", saved.get("result").copy());
            sepTag.putInt("circulationTicks", 60);
            sepTag.putInt("separationTicks", 200);
            sepTag.putDouble("progress", 55.0);
            sepTag.putBoolean("separated", false);
            accTag.put("separation", sepTag);
            SalAmmoniacAccumulatorBlockEntity liveAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            liveAcc.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, accTag));
            helper.assertTrue(liveAcc.hasSeparatingFluid(), "Legacy accumulator separation save must load");
            helper.assertTrue(liveAcc.hasSeparationWork(), "Legacy accumulator separation save must retain unfinished work");
            helper.succeed();
        });
    }

    public static void fullAccumulatorKeepsCondenserPool(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        scheduleFastForward(helper, PELICAN_VESSEL_POS);
        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 20000);
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            outputAcc.tank.setFluid(new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), outputAcc.tank.getCapacity()));
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            insertIntoPelican(helper, PELICAN_VESSEL_POS, new ItemStack(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), 1));
        });
        helper.runAfterDelay(50, () -> {
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            SalAmmoniacCondenserBlockEntity condenser = helper.getBlockEntity(CONDENSER_POS, SalAmmoniacCondenserBlockEntity.class);
            helper.assertTrue(outputAcc.hasSeparatingFluid(),
                    "Completed separation should stay buffered in controller while accumulator is full");
            helper.assertTrue(condenser.hasPool() && !condenser.isSeparating() && !condenser.isDraining(),
                    "Condenser must keep its full pool without draining while the accumulator is full");
            helper.assertTrue(condenser.getProgressPerTick() == 0.0,
                    "Condenser interpolation must be frozen while waiting on full tanks");
            helper.assertTrue(condenser.getResult().is(FluidRegistry.SAL_AMMONIAC.get()),
                    "Condenser pool must keep the result fluid while blocked");
            helper.succeed();
        });
    }

    public static void pelicanJobStartingDuringDrain(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(2, () -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            FluidStack oldResult = new FluidStack(Fluids.WATER, 1000);
            FluidStack newEvaporant = new FluidStack(Fluids.WATER, 1000);
            FluidStack newResult = new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000);

            pelican.setDraining(oldResult, PelicanVisual.END_LEVEL_PX, helper.getLevel().getGameTime());
            pelican.applyCirculationSnapshot(newEvaporant, newResult, 5.0, 300, 1.0, true, false);

            helper.assertTrue(pelican.isDraining(), "Old drain must stay active when a new job starts");
            helper.assertTrue(pelican.getDrainResult().is(Fluids.WATER), "Old drain fluid must remain separate from the new job");
            helper.assertTrue(pelican.hasVisualJob() && pelican.isVisualCirculating(), "New job must start immediately during drain");
            helper.assertTrue(pelican.getVisualResult().is(FluidRegistry.SAL_AMMONIAC.get()), "New job result must be recorded immediately");
            helper.assertTrue(pelican.getVisualCirculationTicks() == 300 && pelican.getVisualProgress() == 5.0,
                    "New job duration and progress must be applied immediately");

            pelican.clearDrainAfterExpiry();
            helper.assertTrue(!pelican.isDraining() && pelican.getDrainResult().isEmpty(), "Drain must clear once faded out");
            helper.assertTrue(pelican.hasVisualJob() && pelican.getVisualResult().is(FluidRegistry.SAL_AMMONIAC.get()),
                    "Ending the drain must leave the new job untouched");
            helper.succeed();
        });
    }

    public static void pelicanClearCirculationLeavesDrain(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(2, () -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            pelican.setDraining(new FluidStack(Fluids.WATER, 1000), PelicanVisual.END_LEVEL_PX, helper.getLevel().getGameTime());
            pelican.applyCirculationSnapshot(new FluidStack(Fluids.WATER, 1000),
                    new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000), 12.0, 300, 1.0, true, false);

            pelican.clearCirculation();
            helper.assertTrue(!pelican.hasVisualJob() && pelican.getVisualResult().isEmpty(),
                    "Clearing circulation must clear the current job visual state");
            helper.assertTrue(pelican.isDraining() && pelican.getDrainResult().is(Fluids.WATER),
                    "Clearing circulation must leave an active drain intact");

            pelican.clearAll();
            helper.assertTrue(!pelican.isDraining() && pelican.getDrainResult().isEmpty(),
                    "Clearing all must clear the drain as well");
            helper.succeed();
        });
    }

    public static void pelicanFreezesWhenNetworkBroken(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(2, () -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            pelican.applyCirculationSnapshot(new FluidStack(Fluids.WATER, 1000),
                    new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000), 10.0, 300, 1.0, true, false);
            helper.setBlock(SOUTH_PIPE_POS, Blocks.AIR);
        });
        helper.runAfterDelay(6, () -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            helper.assertTrue(pelican.getVisualProgressPerTick() == 0.0,
                    "Breaking the network must freeze pelican interpolation, got " + pelican.getVisualProgressPerTick());
            helper.assertTrue(pelican.hasVisualJob() && pelican.isVisualCirculating(),
                    "Breaking the network must freeze without clearing the visual state");
            helper.assertTrue(pelican.getVisualResult().is(FluidRegistry.SAL_AMMONIAC.get()),
                    "Breaking the network must preserve the displayed result fluid");
            helper.succeed();
        });
    }

    public static void pelicanSaveLoadMidJobAndDrain(GameTestHelper helper) {
        helper.setBlock(PELICAN_VESSEL_POS, BlockRegistry.PELICAN_VESSEL.get());
        helper.runAfterDelay(2, () -> {
            var registries = helper.getLevel().registryAccess();
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            pelican.applyCirculationSnapshot(new FluidStack(Fluids.WATER, 1000),
                    new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000), 42.5, 300, 1.0, true, false);
            pelican.setDraining(new FluidStack(Fluids.LAVA, 1000), PelicanVisual.END_LEVEL_PX, helper.getLevel().getGameTime());
            // A new job starting during the drain must also survive.
            pelican.applyCirculationSnapshot(new FluidStack(Fluids.WATER, 1000),
                    new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000), 7.5, 300, 1.0, true, false);

            CompoundTag saved = pelican.saveWithoutMetadata(registries);
            PelicanVesselBlockEntity restored = new PelicanVesselBlockEntity(
                    helper.absolutePos(PELICAN_VESSEL_POS), helper.getBlockState(PELICAN_VESSEL_POS));
            restored.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));

            helper.assertTrue(restored.getVisualEvaporant().is(Fluids.WATER), "Visual evaporant must survive save/load");
            helper.assertTrue(restored.getVisualResult().is(FluidRegistry.SAL_AMMONIAC.get()), "Visual result must survive save/load");
            helper.assertTrue(restored.getVisualCirculationTicks() == 300, "Visual circulation ticks must survive save/load");
            helper.assertTrue(Math.abs(restored.getVisualProgress() - 7.5) < 1e-6, "Visual progress must survive save/load");
            helper.assertTrue(Math.abs(restored.getVisualProgressPerTick() - 1.0) < 1e-6, "Visual progress speed must survive save/load");
            helper.assertTrue(restored.hasVisualJob() && restored.isVisualCirculating(), "Visual job flags must survive save/load");
            helper.assertTrue(restored.isDraining() && restored.getDrainResult().is(Fluids.LAVA),
                    "Drain state must survive save/load separately from the job");
            helper.assertTrue(Math.abs(restored.getDrainLevelPx() - PelicanVisual.END_LEVEL_PX) < 1e-4,
                    "Drain level must survive save/load");

            // Legacy save without any visual state must default to no job and no drain.
            CompoundTag legacy = saved.copy();
            for (String key : List.of("visualEvaporant", "visualResult", "drainResult", "visualProgress",
                    "visualCirculationTicks", "visualProgressPerTick", "visualHasJob", "visualCirculated",
                    "draining", "drainStartTick", "drainLevelPx")) {
                legacy.remove(key);
            }
            PelicanVesselBlockEntity fromLegacy = new PelicanVesselBlockEntity(
                    helper.absolutePos(PELICAN_VESSEL_POS), helper.getBlockState(PELICAN_VESSEL_POS));
            fromLegacy.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, legacy));
            helper.assertTrue(!fromLegacy.hasVisualJob() && fromLegacy.getVisualResult().isEmpty(),
                    "Legacy save without visual state must default to no job");
            helper.assertTrue(!fromLegacy.isDraining() && fromLegacy.getDrainResult().isEmpty(),
                    "Legacy save without visual state must default to no drain");
            helper.succeed();
        });
    }

    public static void pelicanVisualSyncsFromMasterJob(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
        });
        helper.succeedWhen(() -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            helper.assertTrue(pelican.hasCirculationJob(), "Pelican must have a circulation job once water is supplied");
            helper.assertTrue(pelican.hasVisualJob() && pelican.isVisualCirculating(),
                    "Master must push the circulation job to the vessel visual state");
            helper.assertTrue(pelican.getVisualEvaporant().is(Fluids.WATER), "Synced evaporant must be water");
            helper.assertTrue(pelican.getVisualResult().is(FluidRegistry.SAL_AMMONIAC.get()), "Synced result must be sal ammoniac");
            helper.assertTrue(pelican.getVisualProgressPerTick() == 1.0,
                    "Circulating job must sync progress speed 1.0, got " + pelican.getVisualProgressPerTick());
            helper.assertTrue(!pelican.isDraining(), "A running job must not be draining");
        });
    }

    public static void pelicanDrainsAfterHandOver(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        scheduleFastForward(helper, PELICAN_VESSEL_POS);
        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
        });
        helper.succeedWhen(() -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            helper.assertTrue(!pelican.hasCirculationJob(), "Circulated job must have been handed over to separation");
            helper.assertTrue(pelican.isDraining(), "Handed-over job must start draining on the vessel");
            helper.assertTrue(pelican.getDrainResult().is(FluidRegistry.SAL_AMMONIAC.get()),
                    "Drain must carry the handed-over result fluid");
            helper.assertTrue(!pelican.hasVisualJob(), "Hand-over must clear the current job visual state");
        });
    }

    public static void pelicanFreezeStoresCurrentJobProgress(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(2, () -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            PelicanVesselBlockEntity.CirculationJob job = new PelicanVesselBlockEntity.CirculationJob(
                    ItemStack.EMPTY, new FluidStack(Fluids.WATER, 1000),
                    new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000), 300, 200);
            job.progress = 42.5;
            pelican.setCirculationJob(job);
            // Last synced snapshot lags the authoritative job (coarse resync interval).
            pelican.applyCirculationSnapshot(new FluidStack(Fluids.WATER, 1000),
                    new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000), 10.0, 300, 1.0, true, false);

            pelican.freeze();
            helper.assertTrue(pelican.getVisualProgressPerTick() == 0.0, "Freeze must stop interpolation");
            helper.assertTrue(Math.abs(pelican.getVisualProgress() - 42.5) < 1e-6,
                    "Freeze must store the job's current progress, got " + pelican.getVisualProgress());
            helper.assertTrue(pelican.hasVisualJob() && pelican.isVisualCirculating(),
                    "Freeze must keep the visual job state");
            helper.succeed();
        });
    }

    public static void pelicanResumeSyncsAtOnceAfterFreeze(GameTestHelper helper) {
        buildFullMachine(helper, true, true);
        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
        });
        helper.succeedWhen(() -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            helper.assertTrue(pelican.hasVisualJob() && pelican.getVisualProgressPerTick() == 1.0,
                    "Job must be syncing before the break");
            helper.setBlock(SOUTH_PIPE_POS, Blocks.AIR);
        });
        helper.runAfterDelay(6, () -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            helper.assertTrue(pelican.getVisualProgressPerTick() == 0.0,
                    "Broken network must freeze the vessel, got " + pelican.getVisualProgressPerTick());
            helper.assertTrue(pelican.hasVisualJob(), "Broken network must freeze without clearing the visual job");
            helper.setBlock(SOUTH_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        });
        helper.runAfterDelay(8, () -> {
            PelicanVesselBlockEntity pelican = helper.getBlockEntity(PELICAN_VESSEL_POS, PelicanVesselBlockEntity.class);
            helper.assertTrue(pelican.getVisualProgressPerTick() == 1.0,
                    "Restoring the network must resume sync at once, got " + pelican.getVisualProgressPerTick());
            helper.succeed();
        });
    }
}
