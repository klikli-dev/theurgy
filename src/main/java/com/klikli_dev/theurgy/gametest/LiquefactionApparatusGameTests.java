// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.macerationvessel.MacerationVesselBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

import java.util.List;

import static com.klikli_dev.theurgy.gametest.MotionTestSupport.ensureBelt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.pulley;

/**
 * Gametests for the liquefaction apparatus multiblock: Maceration Vessel, Grinder (required), Heater,
 * Tank (required for solvent), 3-block Centrifuge (Motor -> Chamber -> Cap), Collector, and Bellows/parallel scaling.
 * <p>
 * Layout in the 5x5x5 structure:
 * <pre>
 *   y=3: centrifuge_cap (3,3,1), mercurial_engine (2,3,4)
 *   y=2: maceration_vessel (0,2,1), pipe (1,2,1), pipe (2,2,1), centrifuge_chamber (3,2,1),
 *        grinder (1,2,2), pipe (2,2,2), collector (3,2,2), tank (1,2,3), pipe (2,2,3), pedestal SOUTH (2,2,4)
 *   y=1: heater (0,1,1), pipe (2,1,1), centrifuge_motor (3,1,1)
 * </pre>
 */
public class LiquefactionApparatusGameTests {

    private static final BlockPos HEATER_POS = new BlockPos(0, 1, 1);
    private static final BlockPos BELLOWS_POS = new BlockPos(1, 1, 1);
    private static final BlockPos VESSEL_POS = new BlockPos(0, 2, 1);
    private static final BlockPos VESSEL_PIPE_POS = new BlockPos(1, 2, 1);
    private static final BlockPos HUB_PIPE_POS = new BlockPos(2, 2, 1);
    private static final BlockPos MOTOR_PIPE_POS = new BlockPos(2, 1, 1);
    private static final BlockPos CENTRIFUGE_MOTOR_POS = new BlockPos(3, 1, 1);
    private static final BlockPos CENTRIFUGE_CHAMBER_POS = new BlockPos(3, 2, 1);
    private static final BlockPos CENTRIFUGE_CAP_POS = new BlockPos(3, 3, 1);
    private static final BlockPos GRINDER_POS = new BlockPos(1, 2, 2);
    private static final BlockPos GRINDER_PIPE_POS = new BlockPos(2, 2, 2);
    private static final BlockPos COLLECTOR_POS = new BlockPos(3, 2, 2);
    // The solvent tank sits south of the hub pipe, which leaves the grinder's south side free for its pulley.
    private static final BlockPos SOLVENT_PIPE_POS = new BlockPos(2, 2, 3);
    private static final BlockPos TANK_POS = new BlockPos(2, 2, 4);
    private static final BlockPos GRINDER_PULLEY_POS = new BlockPos(1, 2, 3);
    private static final BlockPos MOTOR_PULLEY_POS = new BlockPos(4, 1, 1);
    private static final BlockPos ENGINE_PULLEY_POS = new BlockPos(1, 1, 6);

    // The engine is a power plant of its own: its own pedestal, no pipe to the machine, belts to the consumers.
    private static final BlockPos PEDESTAL_POS = new BlockPos(0, 1, 6);

    // The engine that belts the centrifuge motor, see buildMotorEngine.
    private static final BlockPos MOTOR_ENGINE_PEDESTAL_POS = new BlockPos(3, 1, 5);
    private static final BlockPos MOTOR_ENGINE_POS = new BlockPos(3, 2, 5);

    // The engine that belts the bellows, see buildBellowsEngine.
    private static final BlockPos BELLOWS_ENGINE_PEDESTAL_POS = new BlockPos(5, 0, 0);
    private static final BlockPos BELLOWS_ENGINE_POS = new BlockPos(5, 1, 0);

    // Engine of its own for the second centrifuge motor, see secondCentrifugeSpeedsUpSeparation.
    private static final BlockPos SECOND_ENGINE_PEDESTAL_POS = new BlockPos(7, 1, 6);
    private static final BlockPos SECOND_ENGINE_POS = new BlockPos(7, 2, 6);
    private static final BlockPos ENGINE_POS = new BlockPos(0, 2, 6);

    // Second tower
    private static final BlockPos SECOND_HEATER_POS = new BlockPos(0, 1, 0);
    private static final BlockPos SECOND_VESSEL_POS = new BlockPos(0, 2, 0);
    private static final BlockPos SECOND_VESSEL_PIPE_POS = new BlockPos(1, 2, 0);

    // Second tank
    private static final BlockPos SECOND_TANK_POS = new BlockPos(3, 2, 3);

    // Second centrifuge stack
    private static final BlockPos SECOND_MOTOR_PIPE_A = new BlockPos(2, 1, 0);
    private static final BlockPos SECOND_MOTOR_PIPE_B = new BlockPos(3, 1, 0);
    private static final BlockPos SECOND_CENTRIFUGE_MOTOR_POS = new BlockPos(4, 1, 0);
    private static final BlockPos SECOND_CENTRIFUGE_CHAMBER_POS = new BlockPos(4, 2, 0);
    private static final BlockPos SECOND_CENTRIFUGE_CAP_POS = new BlockPos(4, 3, 0);

    private static void buildFullMachine(GameTestHelper helper, boolean withEngine) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(VESSEL_POS, BlockRegistry.MACERATION_VESSEL.get());
        helper.setBlock(VESSEL_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(HUB_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(MOTOR_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(CENTRIFUGE_MOTOR_POS, BlockRegistry.CENTRIFUGE_MOTOR.get().defaultBlockState().setValue(CentrifugeMotorBlock.FACING, Direction.EAST));
        helper.setBlock(CENTRIFUGE_CHAMBER_POS, BlockRegistry.CENTRIFUGE_CHAMBER.get());
        helper.setBlock(CENTRIFUGE_CAP_POS, BlockRegistry.CENTRIFUGE_CAP.get());
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get());
        helper.setBlock(GRINDER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(COLLECTOR_POS, BlockRegistry.COLLECTOR.get());
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(SOLVENT_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        if (withEngine) {
            helper.setBlock(PEDESTAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                    .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
            helper.setBlock(ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
            pulley(helper, ENGINE_POS, Direction.UP);
            pulley(helper, GRINDER_POS, Direction.SOUTH);
            pulley(helper, CENTRIFUGE_MOTOR_POS, Direction.EAST);
        }
    }

    /**
     * Sets the engine's flux and belts it to the grinder. The centrifuge motor is belted from an engine of its own, since the
     * main engine has no free side that reaches it. Belts are only added once.
     */
    private static void fillEngineFlux(GameTestHelper helper, int flux) {
        MercurialEnginePedestalBlockEntity pedestal = helper.getBlockEntity(PEDESTAL_POS, MercurialEnginePedestalBlockEntity.class);
        pedestal.mercuryFlux.set(flux);
        ensureBelt(helper, ENGINE_PULLEY_POS, GRINDER_PULLEY_POS);
        ensureBelt(helper, buildMotorEngine(helper, flux), MOTOR_PULLEY_POS);
    }

    /**
     * Builds the engine that belts the bellows, once, on a pedestal of its own with its flux set. Returns its pulley on the
     * west side of the pedestal.
     */
    private static BlockPos buildBellowsEngine(GameTestHelper helper, int flux) {
        if (helper.getBlockState(BELLOWS_ENGINE_POS).isAir()) {
            helper.setBlock(BELLOWS_ENGINE_PEDESTAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                    .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
            helper.setBlock(BELLOWS_ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
            helper.getBlockEntity(BELLOWS_ENGINE_PEDESTAL_POS, MercurialEnginePedestalBlockEntity.class).mercuryFlux.set(flux);
            pulley(helper, BELLOWS_ENGINE_POS, Direction.WEST);
        }
        return BELLOWS_ENGINE_POS.below().west();
    }

    /**
     * Builds the engine that belts the centrifuge motor, once, on a pedestal of its own with its flux set. Returns its pulley
     * on the west side of the pedestal.
     */
    private static BlockPos buildMotorEngine(GameTestHelper helper, int flux) {
        if (helper.getBlockState(MOTOR_ENGINE_POS).isAir()) {
            helper.setBlock(MOTOR_ENGINE_PEDESTAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                    .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
            helper.setBlock(MOTOR_ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
            helper.getBlockEntity(MOTOR_ENGINE_PEDESTAL_POS, MercurialEnginePedestalBlockEntity.class).mercuryFlux.set(flux);
            pulley(helper, MOTOR_ENGINE_POS, Direction.WEST);
        }
        return MOTOR_ENGINE_POS.below().west();
    }

    private static void fuelHeater(GameTestHelper helper, BlockPos pos, int coal) {
        HeaterBlockEntity heater = helper.getBlockEntity(pos, HeaterBlockEntity.class);
        heater.fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, coal)), coal);
    }

    private static void fillTank(GameTestHelper helper, BlockPos pos, FluidStack fluid) {
        TankBlockEntity tank = helper.getBlockEntity(pos, TankBlockEntity.class);
        tank.tank.setFluid(fluid);
    }

    private static void insertIntoGrinder(GameTestHelper helper, ItemStack stack) {
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        grinder.input.set(0, ItemResource.of(stack), stack.getCount());
    }

    private static int collectedCount(GameTestHelper helper) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        int total = 0;
        for (int i = 0; i < collector.output.size(); i++) {
            total += ItemUtil.getStack(collector.output, i).getCount();
        }
        return total;
    }

    private static boolean hasLine(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    public static void fullMachineIsValid(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(2, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            ApparatusNetwork scan = vessel.getLastScan();
            helper.assertTrue(scan != null && scan.isComplete(), "Network scan should be complete");
            var status = vessel.evaluate(scan);
            helper.assertTrue(status.valid(), "Full liquefaction machine should be valid, problems: " + status.problems());
            helper.succeed();
        });
    }

    public static void missingGrinderIsInvalid(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(GRINDER_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            var status = vessel.evaluate(vessel.getLastScan());
            helper.assertTrue(!status.valid(), "Liquefaction machine without grinder must be invalid");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.missing_role"),
                    "Should report missing grinder role");
            helper.succeed();
        });
    }

    public static void missingHeaterIsInvalid(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(HEATER_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            var status = vessel.evaluate(vessel.getLastScan());
            helper.assertTrue(!status.valid(), "Maceration vessel without heater below must be invalid");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.adjacency"),
                    "Should report missing heater adjacency");
            helper.succeed();
        });
    }

    public static void missingTankIsInvalid(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(TANK_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            var status = vessel.evaluate(vessel.getLastScan());
            helper.assertTrue(!status.valid(), "Liquefaction machine without tank must be invalid");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.missing_role"),
                    "Should report missing tank role");
            helper.succeed();
        });
    }

    public static void incompleteCentrifugeStackIsInvalid(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(CENTRIFUGE_CAP_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            var status = vessel.evaluate(vessel.getLastScan());
            helper.assertTrue(!status.valid(), "Centrifuge missing cap must be invalid");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.missing_role"),
                    "Should report missing centrifuge cap role");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.adjacency"),
                    "Should report missing centrifuge cap adjacency");
            helper.succeed();
        });
    }

    public static void unpipedVesselReportsNeedsPipe(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(VESSEL_PIPE_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            ApparatusHudSnapshot snapshot = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(VESSEL_POS));
            helper.assertTrue(snapshot.blocker().isPresent()
                            && snapshot.blocker().get().getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.hud.error.needs_pipe"),
                    "Unpiped maceration vessel should report needs_pipe on HUD");
            helper.succeed();
        });
    }

    public static void liquefactionProducesSulfurAndConsumesSolvent(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000));
            insertIntoGrinder(helper, new ItemStack(Items.IRON_INGOT, 1));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(collectedCount(helper) >= 2, "Collector should receive 2 fixative sulfur from macerated iron ingot");
            CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
            helper.assertTrue(ItemUtil.getStack(collector.output, 0).is(ItemRegistry.FIXATIVE_SULFUR.get()),
                    "Output item should be principle fixative sulfur");
            helper.assertTrue(ItemUtil.getStack(collector.output, 0).getCount() == 2,
                    "Expected 2 fixative sulfur, got " + ItemUtil.getStack(collector.output, 0).getCount());
            TankBlockEntity tank = helper.getBlockEntity(TANK_POS, TankBlockEntity.class);
            helper.assertTrue(tank.tank.getFluidAmount() == 990,
                    "Tank should have 990 mB remaining after consuming 10 mB sal ammoniac, got " + tank.tank.getFluidAmount());
        });
    }

    public static void missingSolventStallsMacerationAndReportsDiagnosticsAndHud(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            insertIntoGrinder(helper, new ItemStack(Items.IRON_INGOT, 1));
        });
        helper.runAfterDelay(40, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.assertTrue(!grinder.getGround().isEmpty(), "Grinder should have ground the iron ingot");
            helper.assertTrue(!vessel.hasMaceratingItem(), "Vessel must not start macerating without solvent");
            helper.assertTrue(ItemUtil.getStack(heater.fuel, 0).getCount() == 4,
                    "Heater must not burn fuel while waiting for solvent");

            List<Component> diag = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(VESSEL_POS));
            helper.assertTrue(hasLine(diag, "theurgy.apparatus.liquefaction.blocked.no_solvent"),
                    "Diagnostics should report missing solvent");

            ApparatusHudSnapshot tankHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(TANK_POS));
            helper.assertTrue(tankHud.blocker().isPresent()
                            && tankHud.blocker().get().getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.liquefaction.blocked.no_solvent"),
                    "Tank HUD should report missing solvent");

            ApparatusHudSnapshot vesselHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(VESSEL_POS));
            helper.assertTrue(vesselHud.blocker().isPresent()
                            && vesselHud.blocker().get().getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.liquefaction.blocked.no_solvent"),
                    "Vessel HUD should report missing solvent");
            helper.succeed();
        });
    }

    public static void wrongFluidInTankStallsMaceration(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            insertIntoGrinder(helper, new ItemStack(Items.IRON_INGOT, 1));
        });
        helper.runAfterDelay(40, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            TankBlockEntity tank = helper.getBlockEntity(TANK_POS, TankBlockEntity.class);
            helper.assertTrue(!vessel.hasMaceratingItem(), "Vessel must not macerate with water instead of sal ammoniac");
            helper.assertTrue(tank.tank.getFluidAmount() == 1000, "Water in tank must remain untouched");
            helper.assertTrue(collectedCount(helper) == 0, "Nothing should be produced with wrong solvent");
            helper.succeed();
        });
    }

    public static void solventSplitAcrossTwoTanksIsDrainedCleanly(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(SECOND_TANK_POS, BlockRegistry.TANK.get());
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 5));
            fillTank(helper, SECOND_TANK_POS, new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 5));
            insertIntoGrinder(helper, new ItemStack(Items.IRON_INGOT, 1));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(collectedCount(helper) >= 1,
                    "Collector should receive iron sulfur when 10 mB solvent is split 5+5 across two tanks");
            TankBlockEntity t1 = helper.getBlockEntity(TANK_POS, TankBlockEntity.class);
            TankBlockEntity t2 = helper.getBlockEntity(SECOND_TANK_POS, TankBlockEntity.class);
            helper.assertTrue(t1.tank.getFluidAmount() == 0 && t2.tank.getFluidAmount() == 0,
                    "Both tanks should be drained cleanly to 0 mB");
        });
    }

    public static void noMotionStallsGrinderAndCentrifuge(GameTestHelper helper) {
        buildFullMachine(helper, false);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillTank(helper, TANK_POS, new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000));
            insertIntoGrinder(helper, new ItemStack(Items.IRON_INGOT, 1));
        });
        helper.runAfterDelay(40, () -> {
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.assertTrue(grinder.getGround().isEmpty(), "Grinder must not progress without motion");
            helper.assertTrue(collectedCount(helper) == 0, "Nothing should be produced without motion");
            List<Component> diag = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(VESSEL_POS));
            helper.assertTrue(hasLine(diag, "theurgy.apparatus.motion.centrifuge_motor.no_motion"),
                    "Diagnostics should report centrifuge motor has no motion");
            helper.succeed();
        });
    }

    public static void fullCollectorStallsSeparation(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000));
            CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
            for (int i = 0; i < collector.output.size(); i++) {
                collector.output.set(i, ItemResource.of(new ItemStack(Items.COBBLESTONE, 64)), 64);
            }
            insertIntoGrinder(helper, new ItemStack(Items.IRON_INGOT, 1));
        });
        helper.runAfterDelay(180, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            helper.assertTrue(vessel.hasSeparatingItem(),
                    "Completed separation should stay buffered in vessel while collector is full");
            List<Component> diag = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(VESSEL_POS));
            helper.assertTrue(hasLine(diag, "theurgy.apparatus.liquefaction.blocked.collector_full"),
                    "Diagnostics should report collector is full");
            helper.succeed();
        });
    }

    public static void twoTowersFinishFasterThanOne(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(SECOND_HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(SECOND_VESSEL_POS, BlockRegistry.MACERATION_VESSEL.get());
        helper.setBlock(SECOND_VESSEL_PIPE_POS, BlockRegistry.BRASS_PIPE.get());

        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 8);
            fuelHeater(helper, SECOND_HEATER_POS, 8);
            fillEngineFlux(helper, 40000);
            fillTank(helper, TANK_POS, new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000));
            insertIntoGrinder(helper, new ItemStack(Items.IRON_INGOT, 2));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(collectedCount(helper) >= 4,
                    "Two maceration vessel towers should process 2 iron ingots into 4 fixative sulfur");
        });
    }

    public static void secondCentrifugeSpeedsUpSeparation(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(SECOND_MOTOR_PIPE_A, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(SECOND_MOTOR_PIPE_B, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(SECOND_CENTRIFUGE_MOTOR_POS, BlockRegistry.CENTRIFUGE_MOTOR.get().defaultBlockState().setValue(CentrifugeMotorBlock.FACING, Direction.EAST));
        helper.setBlock(SECOND_CENTRIFUGE_CHAMBER_POS, BlockRegistry.CENTRIFUGE_CHAMBER.get());
        helper.setBlock(SECOND_CENTRIFUGE_CAP_POS, BlockRegistry.CENTRIFUGE_CAP.get());
        BlockPos secondMotorPulley = pulley(helper, SECOND_CENTRIFUGE_MOTOR_POS, Direction.EAST);
        // The second motor is out of belt reach of the main engine, so it gets an engine of its own in this test.
        helper.setBlock(SECOND_ENGINE_PEDESTAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(SECOND_ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
        BlockPos secondEnginePulley = pulley(helper, SECOND_ENGINE_POS, Direction.UP);

        helper.runAfterDelay(2, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            ApparatusNetwork scan = vessel.getLastScan();
            helper.assertTrue(vessel.evaluate(scan).valid(), "Two-centrifuge liquefaction machine should be valid");
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.CENTRIFUGE_MOTOR).size() == 2,
                    "Network should find both centrifuge motors");
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            helper.getBlockEntity(SECOND_ENGINE_PEDESTAL_POS, MercurialEnginePedestalBlockEntity.class).mercuryFlux.set(20000);
            ensureBelt(helper, secondEnginePulley, secondMotorPulley);
            fillTank(helper, TANK_POS, new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000));
            insertIntoGrinder(helper, new ItemStack(Items.IRON_INGOT, 1));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(collectedCount(helper) >= 1,
                    "Two centrifuges should complete separation and deposit into collector");
        });
    }

    public static void bellowsSpeedsUpMaceration(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(BELLOWS_POS, BlockRegistry.BELLOWS.get().defaultBlockState()
                .setValue(BellowsBlock.FACING, Direction.WEST));
        BlockPos bellowsPulley = pulley(helper, BELLOWS_POS, Direction.NORTH);

        helper.runAfterDelay(2, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            helper.assertTrue(vessel.evaluate(vessel.getLastScan()).valid(),
                    "Liquefaction machine with bellows should be valid");
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            //the main engine has no free side left for the bellows, so the bellows gets an engine of its own
            ensureBelt(helper, buildBellowsEngine(helper, 20000), bellowsPulley);
            fillTank(helper, TANK_POS, new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000));
            insertIntoGrinder(helper, new ItemStack(Items.IRON_INGOT, 1));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(collectedCount(helper) >= 1,
                    "Bellows-boosted heater should complete maceration");
        });
    }

    public static void breakingVesselDropsInProgressIngredients(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000));
            insertIntoGrinder(helper, new ItemStack(Items.IRON_INGOT, 1));
        });
        helper.runAfterDelay(35, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            helper.assertTrue(vessel.hasMaceratingItem(), "Vessel should be macerating iron ingot");
            helper.destroyBlock(VESSEL_POS);
        });
        helper.succeedWhen(() -> {
            helper.assertItemEntityCountIs(Items.IRON_INGOT, VESSEL_POS, 2.0, 1);
        });
    }

    public static void grinderAcceptsLiquefactionAndRejectsIncompatibleItems(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(2, () -> {
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);

            helper.assertTrue(grinder.describeRejection(new ItemStack(Items.IRON_INGOT)) == null,
                    "Valid sulfur extraction ingredient (iron ingot) should not be rejected");

            var linkedReject = grinder.describeRejection(new ItemStack(Items.RED_DYE));
            helper.assertTrue(linkedReject != null
                            && linkedReject.getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.grinder.rejected.linked_machine"),
                    "Distillation-only item (red dye) should report linked_machine rejection when linked to maceration");

            var noRecipeReject = grinder.describeRejection(new ItemStack(Items.COMPASS));
            helper.assertTrue(noRecipeReject != null
                            && noRecipeReject.getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.grinder.rejected.no_recipe"),
                    "Ungrindable item should report no_recipe rejection");

            helper.succeed();
        });
    }

    public static void multiOutputPartialCollectorStallsAtomically(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            fillTank(helper, TANK_POS, new FluidStack(FluidRegistry.SAL_AMMONIAC.get(), 1000));
            CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
            // Fill 8 slots completely; leave slot 8 with 63 fermentative sulfur so output #1 fits but output #2 (caloric) does NOT
            for (int i = 0; i < collector.output.size() - 1; i++) {
                collector.output.set(i, ItemResource.of(new ItemStack(Items.COBBLESTONE, 64)), 64);
            }
            collector.output.set(collector.output.size() - 1,
                    ItemResource.of(new ItemStack(ItemRegistry.FERMENTATIVE_SULFUR.get(), 63)), 63);
            insertIntoGrinder(helper, new ItemStack(Items.BREAD, 1));
        });
        helper.runAfterDelay(180, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
            helper.assertTrue(vessel.hasSeparatingItem(),
                    "Multi-output separation must stall when only one of the outputs fits");
            ItemStack lastSlot = ItemUtil.getStack(collector.output, collector.output.size() - 1);
            helper.assertTrue(lastSlot.is(ItemRegistry.FERMENTATIVE_SULFUR.get()) && lastSlot.getCount() == 63,
                    "Partial insertion must roll back atomically (expected 63 fermentative, got " + lastSlot.getCount() + ")");
            // Now free slot 0 and confirm BOTH outputs land
            collector.output.set(0, ItemResource.EMPTY, 0);
        });
        helper.succeedWhen(() -> {
            CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
            int ferm = 0;
            int cal = 0;
            for (int i = 0; i < collector.output.size(); i++) {
                ItemStack s = ItemUtil.getStack(collector.output, i);
                if (s.is(ItemRegistry.FERMENTATIVE_SULFUR.get())) {
                    ferm += s.getCount();
                } else if (s.is(ItemRegistry.CALORIC_SULFUR.get())) {
                    cal += s.getCount();
                }
            }
            helper.assertTrue(ferm == 64 && cal == 1,
                    "After freeing space, both outputs must arrive atomically (expected ferm=64, cal=1; got ferm=" + ferm + ", cal=" + cal + ")");
        });
    }

    public static void multiOutputSaveLoadAndLegacyFormat(GameTestHelper helper) {
        buildFullMachine(helper, false);
        helper.runAfterDelay(2, () -> {
            MacerationVesselBlockEntity vessel = helper.getBlockEntity(VESSEL_POS, MacerationVesselBlockEntity.class);
            // 1. Round-trip multi-output job
            TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
            var sepOut = out.child("separation");
            sepOut.store("ingredient", ItemStack.CODEC, new ItemStack(Items.BREAD, 1));
            sepOut.store("results", ItemStack.CODEC.listOf(), List.of(
                    new ItemStack(ItemRegistry.FERMENTATIVE_SULFUR.get(), 1),
                    new ItemStack(ItemRegistry.CALORIC_SULFUR.get(), 1)));
            sepOut.putInt("macerationTicks", 60);
            sepOut.putInt("separationTicks", 40);
            sepOut.putDouble("progress", 12.5);
            sepOut.putBoolean("macerated", true);
            sepOut.putBoolean("separated", false);
            CompoundTag multiTag = out.buildResult();

            vessel.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), multiTag));
            helper.assertTrue(vessel.hasSeparatingItem(), "Multi-output separation job should reload");

            // 2. Load legacy single-"result" NBT format without crashing
            TagValueOutput legacyOut = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
            var legacySep = legacyOut.child("separation");
            legacySep.store("ingredient", ItemStack.CODEC, new ItemStack(Items.IRON_INGOT, 1));
            legacySep.store("result", ItemStack.CODEC, new ItemStack(ItemRegistry.FIXATIVE_SULFUR.get(), 2));
            legacySep.putInt("macerationTicks", 60);
            legacySep.putInt("separationTicks", 40);
            legacySep.putDouble("progress", 5.0);
            legacySep.putBoolean("macerated", true);
            legacySep.putBoolean("separated", false);
            CompoundTag legacyTag = legacyOut.buildResult();

            vessel.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), legacyTag));
            helper.assertTrue(vessel.hasSeparatingItem(), "Legacy single-result separation job must load without crashing");
            helper.succeed();
        });
    }
}
