// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConsumer;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPool;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import net.minecraft.core.BlockPos;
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

/**
 * Tests for the motion system: the pool's ratio math, boilers, steam and mercurial engines, and the diagnostics.
 * <p>
 * The tests use a minimal {@link TestConsumer} as the motion consumer, because the real consumers come later.
 * <p>
 * Layout in the 5x5x5 structure:
 * <pre>
 *   y=4: tank (1,4,1)
 *   y=3: pipe (1,3,1) above the boiler, pipe (2,3,1), steam engine (3,3,1)
 *   y=2: boiler (1,2,1)
 *   y=1: heater (1,1,1) below the boiler
 * </pre>
 * Stacked parts (boiler on heater, engine on pedestal) connect directly; all other apparatus parts connect via brass pipes.
 */
public class MotionGameTests {

    private static final BlockPos HEATER_POS = new BlockPos(1, 1, 1);
    private static final BlockPos BOILER_POS = new BlockPos(1, 2, 1);
    private static final BlockPos BOILER_PIPE_POS = new BlockPos(1, 3, 1);
    private static final BlockPos TANK_POS = new BlockPos(1, 4, 1);
    private static final BlockPos ENGINE_PIPE_POS = new BlockPos(2, 3, 1);
    private static final BlockPos ENGINE_POS = new BlockPos(3, 3, 1);
    private static final BlockPos TANK_BESIDE_ENGINE_POS = new BlockPos(1, 3, 1);
    private static final BlockPos MERCURIAL_POS = new BlockPos(2, 2, 1);

    /**
     * Minimal motion consumer that asks for a fixed demand and remembers the ratio it was given.
     */
    public static class TestConsumer implements MotionConsumer {
        private final double demand;
        public double ratio = Double.NaN;

        public TestConsumer(double demand) {
            this.demand = demand;
        }

        @Override
        public double getMotionDemand(MotionContext context) {
            return this.demand;
        }

        @Override
        public void setMotionRatio(double ratio) {
            this.ratio = ratio;
        }
    }

    private static MotionPool.Result tick(GameTestHelper helper, BlockPos pos, TestConsumer... consumers) {
        ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(pos));
        return MotionPool.tick(helper.getLevel(), network, List.of(consumers));
    }

    private static void fuelHeater(GameTestHelper helper, BlockPos pos, int coal) {
        HeaterBlockEntity heater = helper.getBlockEntity(pos, HeaterBlockEntity.class);
        heater.fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, coal)), coal);
    }

    private static void fillTank(GameTestHelper helper, BlockPos pos, FluidStack stack) {
        TankBlockEntity tank = helper.getBlockEntity(pos, TankBlockEntity.class);
        tank.tank.setFluid(stack);
    }

    private static boolean hasLine(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    private static void buildBoilerSetup(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(BOILER_POS, BlockRegistry.BOILER.get());
        helper.setBlock(BOILER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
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
        buildBoilerSetup(helper);
        helper.runAfterDelay(2, () -> {
            fuelHeater(helper, HEATER_POS, 1);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            BoilerBlockEntity boiler = helper.getBlockEntity(BOILER_POS, BoilerBlockEntity.class);
            HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);

            tick(helper, BOILER_POS);
            helper.assertTrue(boiler.getSteamAmount() == 0, "Boiler must not heat without demand");
            helper.assertTrue(ItemUtil.getStack(heater.fuel, 0).getCount() == 1, "Heater must not burn fuel for an idle boiler");

            tick(helper, BOILER_POS, new TestConsumer(1));
            helper.assertTrue(boiler.getSteamAmount() == MotionConstants.BOILER_STEAM_PER_TICK,
                    "Boiler should produce " + MotionConstants.BOILER_STEAM_PER_TICK + " mB steam with demand, got " + boiler.getSteamAmount());
            TankBlockEntity tank = helper.getBlockEntity(TANK_POS, TankBlockEntity.class);
            helper.assertTrue(tank.tank.getFluidAmount() == 1000 - MotionConstants.BOILER_WATER_PER_TICK,
                    "Boiler should consume " + MotionConstants.BOILER_WATER_PER_TICK + " mB water per tick from the tank, tank has " + tank.tank.getFluidAmount());
            helper.assertTrue(ItemUtil.getStack(heater.fuel, 0).isEmpty(), "Heater should burn the coal for the boiler");
            helper.succeed();
        });
    }

    public static void boilerWithoutHeaterReportsNoHeater(GameTestHelper helper) {
        helper.setBlock(BOILER_POS, BlockRegistry.BOILER.get());
        helper.setBlock(BOILER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        helper.runAfterDelay(2, () -> {
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            BoilerBlockEntity boiler = helper.getBlockEntity(BOILER_POS, BoilerBlockEntity.class);
            MotionPool.Result result = tick(helper, BOILER_POS, new TestConsumer(1));
            helper.assertTrue(boiler.getSteamAmount() == 0, "Boiler without heater must not produce steam");
            helper.assertTrue(result.supply() == 0, "Without steam there is no supply");
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(BOILER_POS));
            helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, result), "theurgy.apparatus.motion.boiler.no_heater"),
                    "Diagnostics should report the boiler without heater");
            helper.succeed();
        });
    }

    // --- Steam engine ---

    public static void steamEngineUsesBoilerSteam(GameTestHelper helper) {
        buildBoilerSetup(helper);
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            fuelHeater(helper, HEATER_POS, 8);
            fillTank(helper, TANK_POS, new FluidStack(Fluids.WATER, 1000));
            BoilerBlockEntity boiler = helper.getBlockEntity(BOILER_POS, BoilerBlockEntity.class);
            SteamEngineBlockEntity engine = helper.getBlockEntity(ENGINE_POS, SteamEngineBlockEntity.class);
            TestConsumer consumer = new TestConsumer(MotionConstants.STEAM_ENGINE_CAPACITY);

            MotionPool.Result result = tick(helper, BOILER_POS, consumer);
            helper.assertTrue(Math.abs(result.supply() - MotionConstants.STEAM_ENGINE_CAPACITY) < 1e-6,
                    "Steam engine should supply its full capacity, supplied " + result.supply());
            helper.assertTrue(consumer.ratio == 1, "A fully supplied consumer should run at ratio one, got " + consumer.ratio);
            helper.assertTrue(boiler.getSteamAmount() == MotionConstants.BOILER_STEAM_PER_TICK - (int) (MotionConstants.STEAM_ENGINE_CAPACITY * 2.5),
                    "Engine should draw 20 mB steam at full load, boiler has " + boiler.getSteamAmount());
            helper.assertTrue(engine.isApparatusActive(), "Engine should be active while it provides motion");
            helper.succeed();
        });
    }

    public static void steamEngineUsesSteamTank(GameTestHelper helper) {
        helper.setBlock(TANK_BESIDE_ENGINE_POS, BlockRegistry.TANK.get());
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            fillTank(helper, TANK_BESIDE_ENGINE_POS, new FluidStack(FluidRegistry.STEAM.get(), 1000));
            TankBlockEntity tank = helper.getBlockEntity(TANK_BESIDE_ENGINE_POS, TankBlockEntity.class);
            TestConsumer consumer = new TestConsumer(MotionConstants.STEAM_ENGINE_CAPACITY);

            MotionPool.Result result = tick(helper, ENGINE_POS, consumer);
            helper.assertTrue(Math.abs(result.supply() - MotionConstants.STEAM_ENGINE_CAPACITY) < 1e-6,
                    "Steam engine should draw steam from a steam tank, supplied " + result.supply());
            helper.assertTrue(tank.tank.getFluidAmount() == 1000 - 20,
                    "Steam tank should lose 20 mB at full load, has " + tank.tank.getFluidAmount());
            helper.succeed();
        });
    }

    public static void steamEngineIdleWithoutDemand(GameTestHelper helper) {
        helper.setBlock(TANK_BESIDE_ENGINE_POS, BlockRegistry.TANK.get());
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            fillTank(helper, TANK_BESIDE_ENGINE_POS, new FluidStack(FluidRegistry.STEAM.get(), 1000));
            TankBlockEntity tank = helper.getBlockEntity(TANK_BESIDE_ENGINE_POS, TankBlockEntity.class);
            MotionPool.Result result = tick(helper, ENGINE_POS);
            helper.assertTrue(result.supply() == 0, "Idle engine must not supply motion");
            helper.assertTrue(tank.tank.getFluidAmount() == 1000, "Idle engine must not consume steam, tank has " + tank.tank.getFluidAmount());
            helper.assertTrue(result.ratio() == 1, "Without demand the ratio is one");
            helper.succeed();
        });
    }

    public static void steamEngineStarvedWithoutSteam(GameTestHelper helper) {
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            TestConsumer consumer = new TestConsumer(MotionConstants.STEAM_ENGINE_CAPACITY);
            MotionPool.Result result = tick(helper, ENGINE_POS, consumer);
            helper.assertTrue(result.supply() == 0, "Engine without steam must not supply motion");
            helper.assertTrue(consumer.ratio == 0, "Starved consumer should run at ratio zero, got " + consumer.ratio);
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(ENGINE_POS));
            helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, result), "theurgy.apparatus.motion.starved.steam"),
                    "Diagnostics should report the starved steam engine");
            helper.succeed();
        });
    }

    public static void underSupplyLimitsRatio(GameTestHelper helper) {
        helper.setBlock(TANK_BESIDE_ENGINE_POS, BlockRegistry.TANK.get());
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            fillTank(helper, TANK_BESIDE_ENGINE_POS, new FluidStack(FluidRegistry.STEAM.get(), 1000));
            TestConsumer first = new TestConsumer(MotionConstants.STEAM_ENGINE_CAPACITY);
            TestConsumer second = new TestConsumer(MotionConstants.STEAM_ENGINE_CAPACITY);
            MotionPool.Result result = tick(helper, ENGINE_POS, first, second);
            helper.assertTrue(Math.abs(result.demand() - 16) < 1e-6, "Demand should be the sum of the consumers, was " + result.demand());
            helper.assertTrue(Math.abs(result.ratio() - 0.5) < 1e-6, "One engine of eight for demand sixteen gives ratio one half, got " + result.ratio());
            helper.assertTrue(Math.abs(first.ratio - 0.5) < 1e-6 && Math.abs(second.ratio - 0.5) < 1e-6,
                    "Both consumers should receive the ratio one half");
            helper.succeed();
        });
    }

    // --- Mercurial engine ---

    public static void mercurialEngineUsesFlux(GameTestHelper helper) {
        helper.setBlock(MERCURIAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        helper.setBlock(MERCURIAL_POS.above(), BlockRegistry.MERCURIAL_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            MercurialEnginePedestalBlockEntity pedestal = helper.getBlockEntity(MERCURIAL_POS, MercurialEnginePedestalBlockEntity.class);
            pedestal.mercuryFlux.set(100);
            TestConsumer consumer = new TestConsumer(MotionConstants.MERCURIAL_ENGINE_CAPACITY);

            MotionPool.Result result = tick(helper, MERCURIAL_POS, consumer);
            helper.assertTrue(Math.abs(result.supply() - MotionConstants.MERCURIAL_ENGINE_CAPACITY) < 1e-6,
                    "Mercurial engine should supply its full capacity, supplied " + result.supply());
            helper.assertTrue(consumer.ratio == 1, "A fully supplied consumer should run at ratio one, got " + consumer.ratio);
            helper.assertTrue(pedestal.mercuryFlux.getAmountAsInt() == 98, "Mercurial engine should draw 2 flux at full load, has " + pedestal.mercuryFlux.getAmountAsInt());
            helper.succeed();
        });
    }

    public static void mercurialEngineStarvedWithoutFlux(GameTestHelper helper) {
        helper.setBlock(MERCURIAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        helper.setBlock(MERCURIAL_POS.above(), BlockRegistry.MERCURIAL_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            MotionPool.Result result = tick(helper, MERCURIAL_POS, new TestConsumer(MotionConstants.MERCURIAL_ENGINE_CAPACITY));
            helper.assertTrue(result.supply() == 0, "Mercurial engine without flux must not supply motion");
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(MERCURIAL_POS));
            helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, result), "theurgy.apparatus.motion.starved.flux"),
                    "Diagnostics should report the starved mercurial engine");
            helper.succeed();
        });
    }

    public static void mercurialEngineWithoutPedestalReportsNoPedestal(GameTestHelper helper) {
        helper.setBlock(MERCURIAL_POS.above(), BlockRegistry.MERCURIAL_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            MotionPool.Result result = tick(helper, MERCURIAL_POS.above(), new TestConsumer(MotionConstants.MERCURIAL_ENGINE_CAPACITY));
            helper.assertTrue(result.supply() == 0, "Mercurial engine without pedestal must not supply motion");
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(MERCURIAL_POS.above()));
            helper.assertTrue(hasLine(MotionDiagnostics.describe(helper.getLevel(), network, result), "theurgy.apparatus.motion.mercurial_engine.no_pedestal"),
                    "Diagnostics should report the mercurial engine without pedestal");
            helper.succeed();
        });
    }

    public static void mercurialEngineAndPedestalBreakIndependently(GameTestHelper helper) {
        helper.setBlock(MERCURIAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        helper.setBlock(MERCURIAL_POS.above(), BlockRegistry.MERCURIAL_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            helper.setBlock(MERCURIAL_POS, Blocks.AIR);
            helper.assertBlockPresent(BlockRegistry.MERCURIAL_ENGINE.get(), MERCURIAL_POS.above());

            helper.setBlock(MERCURIAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
            helper.setBlock(MERCURIAL_POS.above(), Blocks.AIR);
            helper.assertBlockPresent(BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get(), MERCURIAL_POS);
            helper.succeed();
        });
    }
}
