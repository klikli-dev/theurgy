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
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.salammoniacaccumulator.SalAmmoniacAccumulatorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;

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
    private static final BlockPos ENGINE_PIPE_POS = new BlockPos(2, 1, 3);
    private static final BlockPos PEDESTAL_POS = new BlockPos(2, 1, 4);
    private static final BlockPos ENGINE_POS = new BlockPos(2, 2, 4);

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
            helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
            helper.setBlock(PEDESTAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                    .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
            helper.setBlock(ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
        }
    }

    private static void fillEngineFlux(GameTestHelper helper, int flux) {
        MercurialEnginePedestalBlockEntity pedestal = helper.getBlockEntity(PEDESTAL_POS, MercurialEnginePedestalBlockEntity.class);
        pedestal.mercuryFlux.set(flux);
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
        helper.runAfterDelay(1, () -> {
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            insertIntoPelican(helper, PELICAN_VESSEL_POS, new ItemStack(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), 1));
        });
        helper.runAfterDelay(90, () -> {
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
        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 20000);
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            outputAcc.tank.setFluid(new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), outputAcc.tank.getCapacity()));
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            insertIntoPelican(helper, PELICAN_VESSEL_POS, new ItemStack(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get(), 1));
        });
        helper.runAfterDelay(130, () -> {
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
        helper.setBlock(SECOND_CENTRIFUGE_CHAMBER_POS, BlockRegistry.CENTRIFUGE_CHAMBER.get());
        helper.setBlock(SECOND_CENTRIFUGE_CAP_POS, BlockRegistry.CENTRIFUGE_CAP.get());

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

        helper.runAfterDelay(1, () -> {
            fillEngineFlux(helper, 40000);
        });
        helper.succeedWhen(() -> {
            SalAmmoniacAccumulatorBlockEntity outputAcc = helper.getBlockEntity(ACCUMULATOR_POS, SalAmmoniacAccumulatorBlockEntity.class);
            helper.assertTrue(outputAcc.tank.getFluid().is(FluidRegistry.SAL_AMMONIAC.get())
                            && outputAcc.tank.getFluidAmount() >= 100,
                    "Pump should supply water to Tank so Pelican + Centrifuge produce sal ammoniac into Accumulator");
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
}
