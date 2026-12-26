// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPool;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

import java.util.List;

/**
 * Tests for the motion consumers: bellows, grinder and pump, and their effect on the calcination machine.
 * <p>
 * Layout of the kiln network in the 5x5x5 structure:
 * <pre>
 *   y=3: tank (1,3,1), pipe (2,3,1) in the lower lane, crystallizer (3,3,1)
 *   y=2: kiln (0,2,1), pipe (1,2,1), collector (2,2,1), pipe (1,2,2), grinder (2,2,2), pipe (1,2,3), steam engine (2,2,3), steam tank (1,2,4)
 *   y=1: heater (0,1,1), bellows (2,1,1) with its nozzle pointing at the heater
 * </pre>
 * The pump tests use their own layout with a water source at (1,1,1) and a pump at (1,2,1) connected via pipes.
 */
public class MotionConsumerGameTests {

    private static final BlockPos HEATER_POS = new BlockPos(0, 1, 1);
    private static final BlockPos BELLOWS_POS = new BlockPos(1, 1, 1);
    private static final BlockPos KILN_POS = new BlockPos(0, 2, 1);
    private static final BlockPos KILN_PIPE_POS = new BlockPos(1, 2, 1);
    private static final BlockPos COLLECTOR_POS = new BlockPos(2, 2, 1);
    private static final BlockPos GRINDER_PIPE_POS = new BlockPos(1, 2, 2);
    private static final BlockPos GRINDER_POS = new BlockPos(2, 2, 2);
    private static final BlockPos ENGINE_PIPE_POS = new BlockPos(1, 2, 3);
    private static final BlockPos ENGINE_POS = new BlockPos(2, 2, 3);
    private static final BlockPos STEAM_TANK_POS = new BlockPos(1, 2, 4);
    private static final BlockPos TANK_POS = new BlockPos(1, 3, 1);
    private static final BlockPos PIPE_POS = new BlockPos(2, 3, 1);
    private static final BlockPos CRYSTALLIZER_POS = new BlockPos(3, 3, 1);

    private static final BlockPos WATER_POS = new BlockPos(1, 1, 1);
    private static final BlockPos PUMP_POS = new BlockPos(1, 2, 1);
    private static final BlockPos PUMP_PIPE_POS = new BlockPos(2, 2, 1);
    private static final BlockPos PUMP_TANK_POS = new BlockPos(3, 2, 1);
    private static final BlockPos PUMP_ENGINE_PIPE_POS = new BlockPos(2, 2, 2);
    private static final BlockPos PUMP_ENGINE_POS = new BlockPos(3, 2, 2);
    private static final BlockPos PUMP_STEAM_TANK_POS = new BlockPos(2, 2, 3);

    private static boolean hasLine(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    /**
     * Builds a calcination machine with a grinder. Fuel and water are optional, see the tests.
     */
    private static void buildKilnWithGrinder(GameTestHelper helper, boolean withSteam) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(KILN_POS, BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(KILN_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(COLLECTOR_POS, BlockRegistry.COLLECTOR.get());
        helper.setBlock(CRYSTALLIZER_POS, BlockRegistry.CRYSTALLIZER.get());
        helper.setBlock(PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(GRINDER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get());
        if (withSteam) {
            helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
            helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
            helper.setBlock(STEAM_TANK_POS, BlockRegistry.TANK.get());
        }
    }

    /**
     * Runs one motion tick for the network of the given position. The machines are only ticked by the game, so the
     * tests drive the pool themselves to be deterministic.
     */
    private static MotionPool.Result tickNetwork(GameTestHelper helper, BlockPos pos) {
        ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(pos));
        return MotionPool.tick(helper.getLevel(), network, List.of());
    }

    private static void fillSteam(GameTestHelper helper, BlockPos tankPos) {
        TankBlockEntity tank = helper.getBlockEntity(tankPos, TankBlockEntity.class);
        tank.tank.setFluid(new FluidStack(FluidRegistry.STEAM.get(), 1000));
    }

    private static void fuel(GameTestHelper helper, BlockPos pos, int coal) {
        HeaterBlockEntity heater = helper.getBlockEntity(pos, HeaterBlockEntity.class);
        heater.fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, coal)), coal);
    }

    // --- Bellows ---

    public static void unpoweredBellowsDoesNothing(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(BELLOWS_POS, BlockRegistry.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, Direction.WEST));
        helper.runAfterDelay(2, () -> {
            BellowsBlockEntity bellows = helper.getBlockEntity(BELLOWS_POS, BellowsBlockEntity.class);
            HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);
            bellows.setMotionRatio(1);
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(BELLOWS_POS));
            helper.assertTrue(bellows.getMotionDemand(new MotionContext(helper.getLevel(), network)) == 0,
                    "Bellows demands nothing while its heater is idle");
            helper.assertTrue(heater.getHeatMultiplier() == 1, "Heat is unchanged without blowing bellows");
            helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, null), "theurgy.apparatus.motion.bellows.no_motion"),
                    "Diagnostics should report bellows without motion");
            ApparatusHudSnapshot bellowsHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(BELLOWS_POS));
            helper.assertTrue(bellowsHud.blocker().isPresent()
                    && bellowsHud.blocker().get().getContents() instanceof TranslatableContents tc
                    && tc.getKey().equals("theurgy.apparatus.hud.error.bellows.no_motion"),
                    "Bellows HUD should report missing motion");
            ApparatusHudSnapshot heaterHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(HEATER_POS));
            helper.assertTrue(heaterHud.blocker().isEmpty(), "Heater HUD should not report bellows error");
            helper.succeed();
        });
    }

    public static void bellowsRaiseHeatMultiplier(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(BELLOWS_POS, BlockRegistry.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, Direction.WEST));
        helper.runAfterDelay(2, () -> {
            fuel(helper, HEATER_POS, 4);
            BellowsBlockEntity bellows = helper.getBlockEntity(BELLOWS_POS, BellowsBlockEntity.class);
            HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);
            bellows.setMotionRatio(1);

            helper.assertTrue(heater.tryProvideHeat(1), "Heater with fuel provides heat");
            heater.tickServer();
            helper.assertTrue(heater.isProvidingHeat(), "Heater reports that it provided heat");
            helper.assertTrue(Math.abs(heater.getBellowsPower() - 1) < 1e-6, "A fully powered bellows adds power 1, got " + heater.getBellowsPower());
            helper.assertTrue(Math.abs(heater.getHeatMultiplier() - 1.6) < 1e-6, "Power 1 gives the speed factor 1.6, got " + heater.getHeatMultiplier());
            helper.assertTrue(Math.abs(bellows.getMotionDemand(new MotionContext(helper.getLevel(),
                    ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(BELLOWS_POS)))) - BellowsBlockEntity.DEMAND) < 1e-6,
                    "A blowing bellows demands its motion");
            helper.succeed();
        });
    }

    // --- Grinder ---

    public static void grinderDemandsMotionWhileWorking(GameTestHelper helper) {
        buildKilnWithGrinder(helper, false);
        helper.runAfterDelay(2, () -> {
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            grinder.input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 1)), 1);
            MotionPool.Result result = tickNetwork(helper, GRINDER_POS);
            helper.assertTrue(Math.abs(result.demand() - GrinderBlockEntity.DEMAND) < 1e-6,
                    "A working grinder demands " + GrinderBlockEntity.DEMAND + " units, got " + result.demand());
            helper.succeed();
        });
    }

    public static void grinderFeedsCalcination(GameTestHelper helper) {
        buildKilnWithGrinder(helper, true);
        //the tower must be heated to take the ground item
        fuel(helper, HEATER_POS, 8);
        helper.runAfterDelay(2, () -> {
            fillSteam(helper, STEAM_TANK_POS);
            helper.getBlockEntity(TANK_POS, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            grinder.input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 1)), 1);
            helper.runAfterDelay(300, () -> {
                helper.assertTrue(ItemUtil.getStack(grinder.input, 0).isEmpty(), "The grinder should have ground its item");
                helper.assertTrue(grinder.getGround().isEmpty(), "The ground item should have moved on to a calcination tower");
                //the tower calcined and crystallized it, so it reached the collector
                helper.assertTrue(collectedCount(helper) >= 1, "The ground item should be calcined and crystallized into the collector, got " + collectedCount(helper));
                helper.succeed();
            });
        });
    }

    private static int collectedCount(GameTestHelper helper) {
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        int total = 0;
        for (int i = 0; i < collector.output.size(); i++) {
            total += ItemUtil.getStack(collector.output, i).getCount();
        }
        return total;
    }

    /**
     * The grinder network is powered by a boiler instead of a steam tank: the boiler sits on its own heater at (1,1,4)
     * and draws water from the tank at (2,2,4).
     */
    public static void boilerPowersGrinderCalcination(GameTestHelper helper) {
        buildKilnWithGrinder(helper, false);
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        helper.setBlock(new BlockPos(1, 1, 4), BlockRegistry.HEATER.get());
        helper.setBlock(STEAM_TANK_POS, BlockRegistry.BOILER.get().defaultBlockState().setValue(BoilerBlock.FACING, Direction.SOUTH));
        helper.setBlock(new BlockPos(2, 2, 4), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(3, 2, 4), BlockRegistry.TANK.get());
        //the kiln's own tower must be heated to take the ground item
        fuel(helper, HEATER_POS, 8);
        helper.runAfterDelay(2, () -> {
            helper.getBlockEntity(new BlockPos(1, 1, 4), HeaterBlockEntity.class).fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, 8)), 8);
            helper.getBlockEntity(new BlockPos(3, 2, 4), TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            helper.getBlockEntity(TANK_POS, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            grinder.input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 1)), 1);
            helper.runAfterDelay(300, () -> {
                helper.assertTrue(ItemUtil.getStack(grinder.input, 0).isEmpty(), "The boiler-powered grinder should have ground its item");
                //the heated tower calcined and crystallized the ground item, so it reached the collector
                helper.assertTrue(collectedCount(helper) >= 1, "The ground item should be calcined into the collector, got " + collectedCount(helper));
                helper.succeed();
            });
        });
    }

    public static void grinderWithoutMotionStaysIdle(GameTestHelper helper) {
        buildKilnWithGrinder(helper, false);
        helper.runAfterDelay(2, () -> {
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            grinder.input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 1)), 1);
            helper.runAfterDelay(200, () -> {
                helper.assertTrue(!ItemUtil.getStack(grinder.input, 0).isEmpty(), "A grinder without motion must not grind");
                helper.assertTrue(grinder.getGround().isEmpty(), "A grinder without motion has no ground item");
                helper.succeed();
            });
        });
    }

    // --- Pump ---

    private static void buildPumpNetwork(GameTestHelper helper, boolean withSteam) {
        helper.setBlock(WATER_POS, Blocks.WATER.defaultBlockState());
        helper.setBlock(PUMP_POS, BlockRegistry.PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
        helper.setBlock(PUMP_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(PUMP_TANK_POS, BlockRegistry.TANK.get());
        if (withSteam) {
            helper.setBlock(PUMP_ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
            helper.setBlock(PUMP_ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
            helper.setBlock(PUMP_STEAM_TANK_POS, BlockRegistry.TANK.get());
        }
    }

    public static void pumpFillsTankFromSource(GameTestHelper helper) {
        buildPumpNetwork(helper, true);
        helper.runAfterDelay(2, () -> {
            fillSteam(helper, PUMP_STEAM_TANK_POS);
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            TankBlockEntity tank = helper.getBlockEntity(PUMP_TANK_POS, TankBlockEntity.class);
            pump.resetCycle();
            pump.tank.setFluid(FluidStack.EMPTY);
            tank.tank.setFluid(FluidStack.EMPTY);

            tickNetwork(helper, PUMP_POS);
            helper.assertTrue(pump.tank.getFluidAmount() == PumpBlockEntity.PUMP_PER_TICK && tank.tank.isEmpty(),
                    "Pump should draw " + PumpBlockEntity.PUMP_PER_TICK + " mB into its internal chamber first, got pump="
                            + pump.tank.getFluidAmount() + ", tank=" + tank.tank.getFluidAmount());

            for (int i = 1; i < PumpBlockEntity.POWERED_STROKE_INTERVAL; i++) {
                tickNetwork(helper, PUMP_POS);
            }
            int expectedTotal = PumpBlockEntity.POWERED_STROKE_INTERVAL * PumpBlockEntity.PUMP_PER_TICK;
            helper.assertTrue(tank.tank.getFluidAmount() == expectedTotal && pump.tank.isEmpty(),
                    "After a powered stroke, tank should have " + expectedTotal + " mB and pump chamber should dip to 0, got tank="
                            + tank.tank.getFluidAmount() + ", pump=" + pump.tank.getFluidAmount());
            helper.assertTrue(tank.tank.getFluid().is(Tags.Fluids.WATER), "The tank should hold water");
            helper.assertTrue(helper.getBlockState(WATER_POS).getFluidState().isSource(), "The source must not be consumed");

            pump.resetCycle();
            pump.tank.setFluid(new FluidStack(Fluids.WATER, PumpBlockEntity.BUFFER_CAPACITY));
            tank.tank.setFluid(new FluidStack(Fluids.WATER, TankBlockEntity.CAPACITY - 500));
            for (int i = 0; i < PumpBlockEntity.POWERED_STROKE_INTERVAL; i++) {
                tickNetwork(helper, PUMP_POS);
            }
            helper.assertTrue(tank.tank.getFluidAmount() == TankBlockEntity.CAPACITY
                            && pump.tank.getFluidAmount() < PumpBlockEntity.BUFFER_CAPACITY,
                    "Pump buffer should dip below full when topping off a drained tank, got pump="
                            + pump.tank.getFluidAmount() + ", tank=" + tank.tank.getFluidAmount());
            helper.succeed();
        });
    }

    public static void pumpStopsWhenTankFull(GameTestHelper helper) {
        buildPumpNetwork(helper, true);
        helper.runAfterDelay(2, () -> {
            fillSteam(helper, PUMP_STEAM_TANK_POS);
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            TankBlockEntity tank = helper.getBlockEntity(PUMP_TANK_POS, TankBlockEntity.class);
            tank.tank.setFluid(new FluidStack(Fluids.WATER, TankBlockEntity.CAPACITY));
            pump.tank.setFluid(new FluidStack(Fluids.WATER, PumpBlockEntity.BUFFER_CAPACITY));
            MotionPool.Result result = tickNetwork(helper, PUMP_POS);
            helper.assertTrue(result.demand() == 0, "A full tank and buffer network should not demand motion for the pump, demand " + result.demand());
            helper.assertTrue(tank.tank.getFluidAmount() == TankBlockEntity.CAPACITY, "A full tank must not take more water");
            helper.succeed();
        });
    }

    public static void pumpWithoutSourceReportsNoSource(GameTestHelper helper) {
        helper.setBlock(PUMP_POS, BlockRegistry.PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
        helper.setBlock(PUMP_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(PUMP_TANK_POS, BlockRegistry.TANK.get());
        helper.runAfterDelay(2, () -> {
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(PUMP_POS));
            MotionContext context = new MotionContext(helper.getLevel(), network);
            helper.assertTrue(pump.getStatus(context) == PumpBlockEntity.Status.NO_SOURCE, "Pump without water below must report no source");
            MotionPool.Result result = tickNetwork(helper, PUMP_POS);
            helper.assertTrue(result.demand() == 0, "A pump without source demands nothing");
            helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, result), "theurgy.apparatus.motion.pump.no_source"),
                    "Diagnostics should report the pump without source");
            helper.succeed();
        });
    }

    public static void pumpEvenlyFillsMultipleTanks(GameTestHelper helper) {
        buildPumpNetwork(helper, true);
        BlockPos secondTankPos = PUMP_PIPE_POS.above();
        helper.setBlock(secondTankPos, BlockRegistry.TANK.get());
        helper.runAfterDelay(2, () -> {
            fillSteam(helper, PUMP_STEAM_TANK_POS);
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            TankBlockEntity firstTank = helper.getBlockEntity(PUMP_TANK_POS, TankBlockEntity.class);
            TankBlockEntity secondTank = helper.getBlockEntity(secondTankPos, TankBlockEntity.class);
            pump.resetCycle();
            pump.tank.setFluid(FluidStack.EMPTY);
            firstTank.tank.setFluid(FluidStack.EMPTY);
            secondTank.tank.setFluid(FluidStack.EMPTY);

            for (int i = 0; i < PumpBlockEntity.POWERED_STROKE_INTERVAL; i++) {
                tickNetwork(helper, PUMP_POS);
            }
            int expectedTotal = PumpBlockEntity.POWERED_STROKE_INTERVAL * PumpBlockEntity.PUMP_PER_TICK;
            int total = firstTank.tank.getFluidAmount() + secondTank.tank.getFluidAmount();
            helper.assertTrue(total == expectedTotal,
                    "Expected " + expectedTotal + " mB distributed across tanks after stroke, got " + total);
            helper.assertTrue(Math.abs(firstTank.tank.getFluidAmount() - secondTank.tank.getFluidAmount()) <= 1
                            && pump.tank.isEmpty(),
                    "Expected even distribution across both tanks after stroke, got "
                            + firstTank.tank.getFluidAmount() + ", " + secondTank.tank.getFluidAmount() + ", pump=" + pump.tank.getFluidAmount());
            helper.succeed();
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
            fillSteam(helper, PUMP_STEAM_TANK_POS);
            PumpBlockEntity pump = helper.getBlockEntity(PUMP_POS, PumpBlockEntity.class);
            TankBlockEntity tank = helper.getBlockEntity(PUMP_TANK_POS, TankBlockEntity.class);
            pump.resetCycle();
            pump.tank.setFluid(FluidStack.EMPTY);
            tank.tank.setFluid(FluidStack.EMPTY);
            for (int i = 0; i < 20; i++) {
                tickNetwork(helper, PUMP_POS);
            }
            int total = tank.tank.getFluidAmount() + pump.tank.getFluidAmount();
            helper.assertTrue(tank.tank.getFluid().is(Fluids.LAVA) && tank.tank.getFluidAmount() == 1000 && total == 1000,
                    "Pump should move 1000 mB of lava into connected tank after stroke, got " + tank.tank.getFluid() + " total=" + total);
            helper.assertTrue(!helper.getBlockState(WATER_POS).getFluidState().isSource(),
                    "Non-water lava source block should be consumed once 1000 mB is pumped");
            helper.succeed();
        });
    }
}
