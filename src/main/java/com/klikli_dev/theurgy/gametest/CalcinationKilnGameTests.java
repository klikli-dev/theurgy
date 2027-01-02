// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.recipe.SaltExtractionRecipe;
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
import net.minecraft.world.level.GameType;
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
import java.util.Optional;

import static com.klikli_dev.theurgy.gametest.MotionTestSupport.ensureBelt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.pulley;

/**
 * Tests for the calcination kiln apparatus, its heater, and the pipe anchors of the apparatus parts.
 * <p>
 * The test structure is 5x5x5. The full machine is laid out as:
 * <pre>
 *   y=3: tank (1,3,1), pipe (2,3,1) in the lower lane, crystallizer (3,3,1)
 *   y=2: kiln (0,2,1), pipe (1,2,1), collector (2,2,1)
 *   y=1: heater (0,1,1)
 * </pre>
 * Stacked/nozzle-coupled parts (kiln on heater) connect directly; all other apparatus parts connect through brass pipes.
 */
public class CalcinationKilnGameTests {

    private static final BlockPos HEATER_POS = new BlockPos(0, 1, 1);
    private static final BlockPos KILN_POS = new BlockPos(0, 2, 1);
    private static final BlockPos KILN_PIPE_POS = new BlockPos(1, 2, 1);
    private static final BlockPos TANK_POS = new BlockPos(1, 3, 1);
    private static final BlockPos PIPE_POS = new BlockPos(2, 3, 1);
    private static final BlockPos CRYSTALLIZER_POS = new BlockPos(3, 3, 1);
    private static final BlockPos COLLECTOR_POS = new BlockPos(2, 2, 1);

    /**
     * A second tower beside the first kiln, with its own heater and a pipe joining the network.
     */
    private static final BlockPos SECOND_HEATER_POS = new BlockPos(0, 1, 2);
    private static final BlockPos SECOND_KILN_POS = new BlockPos(0, 2, 2);
    private static final BlockPos SECOND_PIPE_POS = new BlockPos(1, 2, 2);

    /**
     * An optional grinder beside the kiln, powered by a steam engine on the steam tank (same layout as in the motion tests).
     */
    private static final BlockPos GRINDER_PIPE_POS = new BlockPos(1, 2, 2);
    private static final BlockPos GRINDER_POS = new BlockPos(2, 2, 2);
    private static final BlockPos GRINDER_PULLEY_POS = new BlockPos(2, 2, 3);

    // The steam engine is a power plant of its own, not part of the kiln's pipe network.
    private static final BlockPos STEAM_TANK_POS = new BlockPos(4, 2, 8);
    private static final BlockPos ENGINE_PIPE_POS = new BlockPos(5, 2, 8);
    private static final BlockPos ENGINE_POS = new BlockPos(6, 2, 8);
    private static final BlockPos ENGINE_PULLEY_POS = new BlockPos(6, 2, 7);

    private static final String NO_FUEL = "theurgy.apparatus.kiln.blocked.no_fuel";
    private static final String NO_FLUX = "theurgy.apparatus.kiln.blocked.no_flux";
    private static final String NO_FUEL_HUD = "theurgy.apparatus.hud.error.heater.no_fuel";

    private static void buildFullMachine(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(KILN_POS, BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(KILN_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(COLLECTOR_POS, BlockRegistry.COLLECTOR.get());
        helper.setBlock(CRYSTALLIZER_POS, BlockRegistry.CRYSTALLIZER.get());
        helper.setBlock(PIPE_POS, BlockRegistry.BRASS_PIPE.get());
    }

    private static void buildTwoTowers(GameTestHelper helper) {
        buildFullMachine(helper);
        helper.setBlock(SECOND_HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(SECOND_KILN_POS, BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(SECOND_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
    }

    private static void fuelHeater(GameTestHelper helper, BlockPos pos, int coal) {
        HeaterBlockEntity heater = helper.getBlockEntity(pos, HeaterBlockEntity.class);
        heater.fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, coal)), coal);
    }

    private static void fillTank(GameTestHelper helper, int amount) {
        TankBlockEntity tank = helper.getBlockEntity(TANK_POS, TankBlockEntity.class);
        tank.tank.setFluid(new FluidStack(Fluids.WATER, amount));
    }

    private static void insertStone(CalcinationKilnBlockEntity kiln, int count) {
        kiln.input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, count)), count);
    }

    private static int recipeTime(GameTestHelper helper) {
        return CalcinationKilnBlockEntity.findRecipe(helper.getLevel(), new ItemStack(Items.COBBLESTONE))
                .map(holder -> holder.value().getTime())
                .orElse(SaltExtractionRecipe.DEFAULT_TIME);
    }

    private static int resultCount(GameTestHelper helper) {
        return CalcinationKilnBlockEntity.findRecipe(helper.getLevel(), new ItemStack(Items.COBBLESTONE))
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

    private static boolean hasLine(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }

    // --- Validity and pipe anchors ---

    public static void fullMachineIsValid(GameTestHelper helper) {
        buildFullMachine(helper);
        helper.runAfterDelay(2, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(KILN_POS));
            helper.assertTrue(scan.isComplete(), "Network should be complete, status=" + scan.getStatus());
            helper.assertTrue(kiln.evaluate(scan).valid(), "Full machine should be valid, problems=" + kiln.evaluate(scan).problems());
            helper.succeed();
        });
    }

    public static void missingHeaterIsInvalid(GameTestHelper helper) {
        helper.setBlock(KILN_POS, BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(KILN_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        helper.setBlock(COLLECTOR_POS, BlockRegistry.COLLECTOR.get());
        helper.setBlock(CRYSTALLIZER_POS, BlockRegistry.CRYSTALLIZER.get());
        helper.setBlock(PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.runAfterDelay(2, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(KILN_POS));
            var status = kiln.evaluate(scan);
            helper.assertTrue(!status.valid(), "Machine without heater must be invalid");
            helper.assertTrue(!status.problems().isEmpty(), "Missing heater must be reported as problem");
            helper.succeed();
        });
    }

    public static void adjacentNonCoupledApparatusDoNotConnect(GameTestHelper helper) {
        helper.setBlock(KILN_POS, BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(KILN_POS.east(), BlockRegistry.COLLECTOR.get());
        helper.runAfterDelay(2, () -> {
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(KILN_POS));
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.COLLECTOR).isEmpty(),
                    "Non-coupled adjacent apparatus must not connect without a brass pipe");
            helper.succeed();
        });
    }

    public static void unpipedKilnAbovePipedHeaterReportsNeedsPipe(GameTestHelper helper) {
        //Mercurial Heater at (0,1,1) connects via pipe (1,1,1) -> (1,2,1) -> tank/collector/crystallizer, while kiln at (0,2,1) has no pipe touching it.
        helper.setBlock(HEATER_POS, BlockRegistry.MERCURIAL_HEATER.get());
        helper.setBlock(KILN_POS, BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(HEATER_POS.east(), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(2, 1, 1), BlockRegistry.TANK.get());
        helper.setBlock(new BlockPos(2, 1, 2), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(2, 2, 2), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(3, 2, 2), BlockRegistry.COLLECTOR.get());
        helper.setBlock(new BlockPos(1, 1, 2), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(new BlockPos(0, 1, 2), BlockRegistry.CRYSTALLIZER.get());
        helper.runAfterDelay(2, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(HEATER_POS));
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.CALCINATION_KILN).contains(helper.absolutePos(KILN_POS)),
                    "Kiln stacked on piped Mercurial Heater must still be counted in the network");
            var status = kiln.evaluate(scan);
            helper.assertTrue(!status.valid(), "Kiln without its own pipe connection must be invalid");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.needs_pipe"),
                    "Diagnostics must report that the kiln needs a brass pipe connection");
            helper.succeed();
        });
    }

    public static void anchorlessFaceLeavesCrystallizerOut(GameTestHelper helper) {
        buildFullMachine(helper);
        //Facing WEST turns the crystallizer's anchorless front (local NORTH) towards the pipe on its west side.
        helper.setBlock(CRYSTALLIZER_POS, BlockRegistry.CRYSTALLIZER.get().defaultBlockState()
                .setValue(CrystallizerBlock.FACING, Direction.WEST));
        helper.runAfterDelay(2, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(KILN_POS));
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.CRYSTALLIZER).isEmpty(),
                    "Crystallizer must not connect through an anchorless face");
            helper.assertTrue(!kiln.evaluate(scan).valid(), "Machine with unconnected crystallizer must be invalid");
            helper.succeed();
        });
    }

    public static void matchingPipeLaneConnectsCrystallizer(GameTestHelper helper) {
        buildFullMachine(helper);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(BrassPipeBlock.isConnected(helper.getBlockState(PIPE_POS), Direction.EAST),
                    "Pipe should connect east to the crystallizer in the lower lane");
            helper.assertTrue(BrassPipeBlock.isConnected(helper.getBlockState(PIPE_POS), Direction.WEST),
                    "Pipe should connect west to the tank in the lower lane");
            helper.succeed();
        });
    }

    public static void rotatedApparatusAnchorsRotate(GameTestHelper helper) {
        //crystallizers anchor on west, east and south (lower lane). Facing east turns the west anchor to the north face.
        BlockState facingEast = BlockRegistry.CRYSTALLIZER.get().defaultBlockState().setValue(CrystallizerBlock.FACING, Direction.EAST);
        PipeLane expected = PipeLane.onFace(Direction.WEST, 0, -4).rotateYQuarterTurns(1).inPlane(Direction.Axis.Z);
        helper.assertTrue(BlockRegistry.CRYSTALLIZER.get().getPipeAnchors(facingEast, Direction.NORTH).contains(expected),
                "Rotated crystallizer should anchor on the north face, got " + BlockRegistry.CRYSTALLIZER.get().getPipeAnchors(facingEast, Direction.NORTH));
        helper.assertTrue(BlockRegistry.CRYSTALLIZER.get().getPipeAnchors(facingEast, Direction.EAST).isEmpty(),
                "Rotated crystallizer must not anchor on the east face, which is the back of the crystallizer");
        helper.succeed();
    }

    // --- Master election and delegation ---

    public static void nonMasterKilnDelegatesInput(GameTestHelper helper) {
        buildTwoTowers(helper);
        helper.runAfterDelay(3, () -> {
            CalcinationKilnBlockEntity master = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            CalcinationKilnBlockEntity secondary = helper.getBlockEntity(SECOND_KILN_POS, CalcinationKilnBlockEntity.class);
            master.rescan();
            secondary.rescan();

            helper.assertTrue(master.isMaster(), "The lowest kiln should be the master");
            helper.assertTrue(!secondary.isMaster(), "The second kiln should not be the master");
            helper.assertTrue(secondary.getMaster() == master, "The second kiln should delegate to the master");

            var target = secondary.getItemCapability();
            helper.assertTrue(target != null, "The second kiln should expose the master's input");
            try (var tx = Transaction.openRoot()) {
                ItemUtil.insertItemReturnRemaining(target, 0, new ItemStack(Items.COBBLESTONE, 1), false, tx);
                tx.commit();
            }
            helper.assertTrue(ItemUtil.getStack(master.input, 0).getCount() == 1, "Items inserted into the second kiln should end up in the master");
            helper.succeed();
        });
    }

    // --- Processing ---

    public static void calcinationProducesItemInCollector(GameTestHelper helper) {
        buildFullMachine(helper);
        fuelHeater(helper, HEATER_POS, 8);
        fillTank(helper, 1000);
        helper.runAfterDelay(3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            insertStone(kiln, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 3, () -> {
            helper.assertTrue(collectedCount(helper) >= 1, "Stone should be calcined and crystallized into the collector");
            CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
            helper.assertTrue(ItemUtil.getStack(collector.output, 0).is(ItemRegistry.STRATA_SALT.get()),
                    "Output item should be strata principle salt");
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            helper.assertTrue(!kiln.hasCalcinatingItem() && !kiln.hasCrystallizingItem(), "The machine should be empty again");
            helper.succeed();
        });
    }

    public static void noWaterStallsCrystallization(GameTestHelper helper) {
        buildFullMachine(helper);
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            insertStone(kiln, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            helper.assertTrue(collectedCount(helper) == 0, "Without water nothing should reach the collector");
            helper.assertTrue(!kiln.hasCalcinatingItem(), "Without water, calcination should not start");
            helper.assertTrue(!kiln.hasCrystallizingItem(), "Crystallization should not start without water");
            ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(KILN_POS));
            helper.assertTrue(hud.progress() == 0.0F, "Waiting craft without water should show 0% progress, got " + hud.progress());
            helper.assertTrue(hud.blocker().isEmpty(), "Kiln HUD should not show another block's missing-water error");
            ApparatusHudSnapshot tankHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(TANK_POS));
            helper.assertTrue(tankHud.blocker().isPresent()
                    && tankHud.blocker().get().getContents() instanceof TranslatableContents tc
                    && tc.getKey().equals("theurgy.apparatus.kiln.blocked.no_water"),
                    "Tank HUD should report missing water blocker");
            ApparatusHudSnapshot crystallizerHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(CRYSTALLIZER_POS));
            helper.assertTrue(crystallizerHud.blocker().isPresent()
                    && crystallizerHud.blocker().get().getContents() instanceof TranslatableContents tc2
                    && tc2.getKey().equals("theurgy.apparatus.kiln.blocked.no_water"),
                    "Crystallizer HUD should report missing water blocker");
            helper.succeed();
        });
    }

    public static void fullCollectorStallsCrystallization(GameTestHelper helper) {
        buildFullMachine(helper);
        fuelHeater(helper, HEATER_POS, 8);
        fillTank(helper, 1000);
        CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
        for (int i = 0; i < collector.output.size(); i++) {
            collector.output.set(i, ItemResource.of(new ItemStack(Items.STONE, 64)), 64);
        }
        helper.runAfterDelay(3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            insertStone(kiln, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            helper.assertTrue(kiln.hasCrystallizingItem(), "A finished item should wait in the crystallizer while the collector is full");
            helper.assertTrue(collectedCount(helper) == 9 * 64, "The full collector should keep its contents");
            ApparatusHudSnapshot collectorHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(COLLECTOR_POS));
            helper.assertTrue(collectorHud.blocker().isPresent()
                    && collectorHud.blocker().get().getContents() instanceof TranslatableContents tc
                    && tc.getKey().equals("theurgy.apparatus.kiln.blocked.collector_full"),
                    "Collector HUD should report full collector blocker");
            ApparatusHudSnapshot tankHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(TANK_POS));
            helper.assertTrue(tankHud.blocker().isEmpty(), "Tank HUD should not show collector-full blocker");
            helper.succeed();
        });
    }

    public static void twoTowersFinishFasterThanOne(GameTestHelper helper) {
        buildTwoTowers(helper);
        fuelHeater(helper, HEATER_POS, 8);
        fuelHeater(helper, SECOND_HEATER_POS, 8);
        fillTank(helper, 1000);
        helper.runAfterDelay(3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            helper.getBlockEntity(SECOND_KILN_POS, CalcinationKilnBlockEntity.class).rescan();
            insertStone(kiln, 2);
        });
        //one tower needs calcination + 2 crystallizations; two towers need calcination + 2 crystallizations, but overlap
        //the calcinations. Halfway between both finishing times, two towers are done and one tower is not.
        int time = recipeTime(helper);
        int calcination = Math.max(1, (int) Math.round(time * CalcinationKilnBlockEntity.CALCINATION_SHARE));
        int crystallization = Math.max(1, time - calcination);
        int checkAt = (calcination + 2 * crystallization + (2 * calcination + crystallization)) / 2;
        helper.runAfterDelay(checkAt, () -> {
            helper.assertTrue(collectedCount(helper) == 2 * resultCount(helper),
                    "Two towers should have delivered two items after " + checkAt + " ticks, got " + collectedCount(helper));
            helper.succeed();
        });
    }

    public static void diagnosticsReportMissingFuel(GameTestHelper helper) {
        buildFullMachine(helper);
        fillTank(helper, 1000);
        helper.runAfterDelay(3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            insertStone(kiln, 1);
        });
        helper.runAfterDelay(10, () -> {
            List<Component> lines = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(KILN_POS));
            helper.assertTrue(hasLine(lines, "theurgy.apparatus.kiln.blocked.no_fuel"),
                    "Diagnostics should report the heater without fuel");
            helper.assertTrue(hasLine(lines, "theurgy.apparatus.kiln.bottleneck"),
                    "Diagnostics should name the bottleneck");
            helper.succeed();
        });
    }

    // --- Heat gate: a cold tower takes nothing ---

    public static void coldKilnLeavesItemInInput(GameTestHelper helper) {
        buildFullMachine(helper);
        fillTank(helper, 1000);
        helper.runAfterDelay(3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            insertStone(kiln, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            helper.assertTrue(ItemUtil.getStack(kiln.input, 0).getCount() == 1,
                    "A cold kiln must leave the item in its input slot, got " + ItemUtil.getStack(kiln.input, 0).getCount());
            helper.assertTrue(!kiln.hasCalcinatingItem(), "A cold kiln must not start a calcination job");
            helper.assertTrue(!kiln.hasCrystallizingItem(), "A cold kiln must not start crystallization");
            helper.assertTrue(collectedCount(helper) == 0, "A cold kiln must not produce anything");
            helper.succeed();
        });
    }

    public static void coldTowerLeavesGroundItemInGrinder(GameTestHelper helper) {
        buildFullMachine(helper);
        helper.setBlock(GRINDER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get());
        helper.setBlock(ENGINE_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(ENGINE_POS, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, ENGINE_POS, Direction.NORTH);
        pulley(helper, GRINDER_POS, Direction.SOUTH);
        helper.setBlock(STEAM_TANK_POS, BlockRegistry.TANK.get());
        fillTank(helper, 1000);
        helper.getBlockEntity(STEAM_TANK_POS, TankBlockEntity.class).tank.setFluid(new FluidStack(FluidRegistry.STEAM.get(), 1000));
        helper.runAfterDelay(2, () -> ensureBelt(helper, ENGINE_PULLEY_POS, GRINDER_PULLEY_POS));
        helper.runAfterDelay(3, () -> {
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            grinder.input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 1)), 1);
        });
        helper.runAfterDelay(300, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.assertTrue(!grinder.getGround().isEmpty(), "The grinder should have ground its item while the kiln is cold");
            helper.assertTrue(!kiln.hasCalcinatingItem(), "A cold tower must not claim the ground item");
            helper.assertTrue(collectedCount(helper) == 0, "A cold tower must not produce anything from the ground item");
            helper.succeed();
        });
    }

    public static void coldTowerDoesNotBlockHotTowerWithSingleItem(GameTestHelper helper) {
        buildTwoTowers(helper);
        //the first kiln (the master) has a cold heater, the second one is heated
        fuelHeater(helper, SECOND_HEATER_POS, 8);
        fillTank(helper, 1000);
        helper.runAfterDelay(3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            helper.getBlockEntity(SECOND_KILN_POS, CalcinationKilnBlockEntity.class).rescan();
            kiln.rescan();
            insertStone(kiln, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            helper.assertTrue(!kiln.hasCalcinatingItem(), "The cold tower must not hold a job");
            helper.assertTrue(ItemUtil.getStack(kiln.input, 0).isEmpty(), "The hot tower should have taken the single item");
            helper.assertTrue(collectedCount(helper) == resultCount(helper),
                    "One item should make exactly one result, got " + collectedCount(helper));
            helper.succeed();
        });
    }

    // --- Missing heat is reported while an item waits ---

    public static void missingHeatIsReportedOnlyWhileItemWaits(GameTestHelper helper) {
        buildFullMachine(helper);
        fillTank(helper, 1000);
        helper.runAfterDelay(3, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            List<Component> lines = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(KILN_POS));
            helper.assertTrue(!hasLine(lines, NO_FUEL), "A cold kiln with nothing to calcine must not report missing fuel");
            helper.assertTrue(gatherHeaterBlocker(helper).isEmpty(), "A cold heater with nothing to calcine must not show a HUD blocker");
            insertStone(kiln, 1);
        });
        helper.runAfterDelay(10, () -> {
            List<Component> lines = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(KILN_POS));
            long reports = lines.stream().filter(line -> line.getContents() instanceof TranslatableContents contents
                    && contents.getKey().equals(NO_FUEL)).count();
            helper.assertTrue(reports == 1, "Missing fuel should be reported exactly once, got " + reports);
            helper.assertTrue(gatherHeaterBlocker(helper).isPresent()
                    && gatherHeaterBlocker(helper).get().getContents() instanceof TranslatableContents tc
                    && tc.getKey().equals(NO_FUEL_HUD),
                    "Heater HUD should report missing fuel while the item waits");
            helper.succeed();
        });
    }

    private static Optional<Component> gatherHeaterBlocker(GameTestHelper helper) {
        return ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(HEATER_POS)).blocker();
    }

    // --- Pausing ---

    public static void calcinationPausesWithoutHeatAndResumes(GameTestHelper helper) {
        buildFullMachine(helper);
        helper.setBlock(HEATER_POS, BlockRegistry.MERCURIAL_HEATER.get());
        fillTank(helper, 1000);
        float[] pausedAt = new float[1];
        helper.runAfterDelay(3, () -> {
            helper.getBlockEntity(HEATER_POS, MercurialHeaterBlockEntity.class).mercuryFlux.set(1000);
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            insertStone(kiln, 1);
        });
        //the heat runs out mid-calcination: the job stops where it is
        helper.runAfterDelay(10, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            helper.assertTrue(kiln.hasCalcinatingItem(), "The item should be calcining before the heat runs out");
            pausedAt[0] = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(KILN_POS)).progress();
            helper.assertTrue(pausedAt[0] > 0, "The job should have progressed before the heat runs out");
            helper.getBlockEntity(HEATER_POS, MercurialHeaterBlockEntity.class).mercuryFlux.set(0);
        });
        helper.runAfterDelay(30, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            float progress = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(KILN_POS)).progress();
            helper.assertTrue(kiln.hasCalcinatingItem(), "The paused job should stay in the tower");
            helper.assertTrue(progress == pausedAt[0], "The job must not progress without heat, was " + pausedAt[0] + ", now " + progress);
            helper.assertTrue(hasLine(ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(KILN_POS)), NO_FLUX),
                    "The paused job should report the missing heat");
            helper.getBlockEntity(HEATER_POS, MercurialHeaterBlockEntity.class).mercuryFlux.set(1000);
        });
        helper.runAfterDelay(50, () -> {
            float progress = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(KILN_POS)).progress();
            helper.assertTrue(progress > pausedAt[0], "The job should resume once heat is back, was " + pausedAt[0] + ", now " + progress);
            helper.succeed();
        });
    }

    // --- Heater ---

    public static void heaterBurnsFuelOnlyOnDemand(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(40, () -> {
            HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);
            helper.assertTrue(ItemUtil.getStack(heater.fuel, 0).getCount() == 8, "Fuel must not be consumed without a heat request");
            helper.assertTrue(!helper.getBlockState(HEATER_POS).getValue(HeaterBlock.LIT), "Heater must not be lit without a heat request");
            helper.succeed();
        });
    }

    public static void heaterStartsBurningOnRequest(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        fuelHeater(helper, HEATER_POS, 8);
        helper.runAfterDelay(2, () -> {
            HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);
            helper.assertTrue(heater.tryProvideHeat(), "Heater with fuel should provide heat when requested");
            helper.assertTrue(ItemUtil.getStack(heater.fuel, 0).getCount() == 7, "One coal should be consumed when the burn starts");
            heater.tickServer();
            helper.assertTrue(helper.getBlockState(HEATER_POS).getValue(HeaterBlock.LIT), "Heater should be lit while it provides heat");
            helper.succeed();
        });
    }

    public static void heaterUsesMercuryFluxWithoutFuel(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.MERCURIAL_HEATER.get());
        helper.runAfterDelay(2, () -> {
            MercurialHeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, MercurialHeaterBlockEntity.class);
            heater.mercuryFlux.set(10);
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(heater.tryProvideHeat(), "Mercurial heater should provide heat from mercury flux");
            }
            helper.assertTrue(heater.mercuryFlux.getAmountAsInt() == 7, "One flux per heated tick should be consumed, left " + heater.mercuryFlux.getAmountAsInt());
            heater.tickServer();
            helper.assertTrue(helper.getBlockState(HEATER_POS).getValue(MercurialHeaterBlock.LIT), "Mercurial heater should be lit while heated by flux");
            helper.succeed();
        });
    }

    public static void mercurialHeaterPowersKiln(GameTestHelper helper) {
        buildFullMachine(helper);
        helper.setBlock(HEATER_POS, BlockRegistry.MERCURIAL_HEATER.get());
        fillTank(helper, 1000);
        helper.runAfterDelay(3, () -> {
            MercurialHeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, MercurialHeaterBlockEntity.class);
            heater.mercuryFlux.set(1000);
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
            kiln.rescan();
            insertStone(kiln, 1);
        });
        helper.runAfterDelay(recipeTime(helper) * 3, () -> {
            helper.assertTrue(collectedCount(helper) >= 1, "Mercurial heater should power kiln to produce item in collector");
            helper.succeed();
        });
    }

    public static void heaterWithoutFuelOrFluxProvidesNoHeat(GameTestHelper helper) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.runAfterDelay(2, () -> {
            HeaterBlockEntity heater = helper.getBlockEntity(HEATER_POS, HeaterBlockEntity.class);
            helper.assertTrue(!heater.tryProvideHeat(), "Heater without fuel or flux must not provide heat");
            helper.assertTrue(!heater.hasHeatSource(), "Heater without fuel or flux has no heat source");
            helper.succeed();
        });
    }

    // --- Non-master ACTIVE stability ---

    private static void buildTwoMercurialTowers(GameTestHelper helper) {
        buildTwoTowers(helper);
        helper.setBlock(HEATER_POS, BlockRegistry.MERCURIAL_HEATER.get());
        helper.setBlock(SECOND_HEATER_POS, BlockRegistry.MERCURIAL_HEATER.get());
        fillTank(helper, 2000);
        helper.getBlockEntity(HEATER_POS, MercurialHeaterBlockEntity.class).mercuryFlux.set(1000);
        helper.getBlockEntity(SECOND_HEATER_POS, MercurialHeaterBlockEntity.class).mercuryFlux.set(1000);
        CalcinationKilnBlockEntity k1 = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
        CalcinationKilnBlockEntity k2 = helper.getBlockEntity(SECOND_KILN_POS, CalcinationKilnBlockEntity.class);
        k1.rescan();
        k2.rescan();
        CalcinationKilnBlockEntity master = k1.isMaster() ? k1 : k2;
        insertStone(master, 8);
    }

    public static void nonMasterActiveStable(GameTestHelper helper) {
        buildTwoMercurialTowers(helper);
        CalcinationKilnBlockEntity k1 = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
        CalcinationKilnBlockEntity k2 = helper.getBlockEntity(SECOND_KILN_POS, CalcinationKilnBlockEntity.class);
        CalcinationKilnBlockEntity master = k1.isMaster() ? k1 : k2;
        CalcinationKilnBlockEntity nonMaster = k1.isMaster() ? k2 : k1;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(master.getBlockState().getValue(CalcinationKilnBlock.ACTIVE), "Master kiln should be active");
        helper.assertTrue(nonMaster.getBlockState().getValue(CalcinationKilnBlock.ACTIVE), "Non-master kiln should be active");

        int flips = 0;
        boolean prev = nonMaster.getBlockState().getValue(CalcinationKilnBlock.ACTIVE);
        for (int i = 0; i < 20; i++) {
            nonMaster.tickServer();
            boolean afterNonMaster = nonMaster.getBlockState().getValue(CalcinationKilnBlock.ACTIVE);
            if (afterNonMaster != prev) {
                flips++;
                prev = afterNonMaster;
            }
            master.tickServer();
            boolean afterMaster = nonMaster.getBlockState().getValue(CalcinationKilnBlock.ACTIVE);
            if (afterMaster != prev) {
                flips++;
                prev = afterMaster;
            }
        }
        helper.assertTrue(flips == 0, "Expected 0 ACTIVE flips on running non-master kiln, got " + flips);
        helper.succeed();
    }

    public static void disconnectedNonMasterGoesInactive(GameTestHelper helper) {
        buildTwoMercurialTowers(helper);
        CalcinationKilnBlockEntity k1 = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
        CalcinationKilnBlockEntity k2 = helper.getBlockEntity(SECOND_KILN_POS, CalcinationKilnBlockEntity.class);
        CalcinationKilnBlockEntity master = k1.isMaster() ? k1 : k2;
        CalcinationKilnBlockEntity nonMaster = k1.isMaster() ? k2 : k1;
        BlockPos nonMasterPipe = k1.isMaster() ? SECOND_PIPE_POS : KILN_PIPE_POS;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(nonMaster.getBlockState().getValue(CalcinationKilnBlock.ACTIVE), "Non-master kiln should start active");

        helper.setBlock(nonMasterPipe, Blocks.AIR);
        nonMaster.rescan();
        nonMaster.tickServer();
        helper.assertTrue(!nonMaster.getBlockState().getValue(CalcinationKilnBlock.ACTIVE),
                "Disconnected non-master kiln must go inactive");
        helper.succeed();
    }

    public static void nonMasterHeaterRemovedGoesInactive(GameTestHelper helper) {
        buildTwoMercurialTowers(helper);
        CalcinationKilnBlockEntity k1 = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
        CalcinationKilnBlockEntity k2 = helper.getBlockEntity(SECOND_KILN_POS, CalcinationKilnBlockEntity.class);
        CalcinationKilnBlockEntity master = k1.isMaster() ? k1 : k2;
        CalcinationKilnBlockEntity nonMaster = k1.isMaster() ? k2 : k1;
        BlockPos nonMasterHeater = k1.isMaster() ? SECOND_HEATER_POS : HEATER_POS;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(nonMaster.getBlockState().getValue(CalcinationKilnBlock.ACTIVE), "Non-master kiln should start active");

        helper.setBlock(nonMasterHeater, Blocks.AIR);
        master.rescan();
        nonMaster.rescan();
        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(!nonMaster.getBlockState().getValue(CalcinationKilnBlock.ACTIVE),
                "Non-master kiln without heater must go inactive");
        helper.assertTrue(master.getBlockState().getValue(CalcinationKilnBlock.ACTIVE),
                "Master kiln should remain active");
        helper.succeed();
    }

    public static void nonMasterColdHeaterGoesInactive(GameTestHelper helper) {
        buildTwoMercurialTowers(helper);
        CalcinationKilnBlockEntity k1 = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
        CalcinationKilnBlockEntity k2 = helper.getBlockEntity(SECOND_KILN_POS, CalcinationKilnBlockEntity.class);
        CalcinationKilnBlockEntity master = k1.isMaster() ? k1 : k2;
        CalcinationKilnBlockEntity nonMaster = k1.isMaster() ? k2 : k1;
        BlockPos nonMasterHeater = k1.isMaster() ? SECOND_HEATER_POS : HEATER_POS;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(nonMaster.getBlockState().getValue(CalcinationKilnBlock.ACTIVE), "Non-master kiln should start active");

        helper.getBlockEntity(nonMasterHeater, MercurialHeaterBlockEntity.class).mercuryFlux.set(0);
        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(!nonMaster.getBlockState().getValue(CalcinationKilnBlock.ACTIVE),
                "Non-master kiln with cold heater must go inactive");
        helper.assertTrue(master.getBlockState().getValue(CalcinationKilnBlock.ACTIVE),
                "Master kiln should remain active");
        helper.succeed();
    }

    public static void eightCookiesEndToEndGivesThreeSalt(GameTestHelper helper) {
        buildFullMachine(helper);
        fuelHeater(helper, HEATER_POS, 4);
        fillTank(helper, 1000);
        CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
        kiln.rescan();
        kiln.input.set(0, ItemResource.of(new ItemStack(Items.COOKIE, 8)), 8);

        helper.runAfterDelay(300, () -> {
            CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
            ItemStack out = ItemUtil.getStack(collector.output, 0);
            helper.assertTrue(out.is(ItemRegistry.VEGETAL_SALT.get()), "Expected vegetal_salt in collector, got " + out);
            helper.assertTrue(out.getCount() == 3, "Expected 3 vegetal_salt from 8 cookies, got " + out.getCount());
            helper.assertTrue(ItemUtil.getStack(kiln.input, 0).isEmpty(), "All 8 cookies should be consumed");
            helper.succeed();
        });
    }

    public static void incompleteBatchHandledAndRetrievable(GameTestHelper helper) {
        buildFullMachine(helper);
        fuelHeater(helper, HEATER_POS, 4);
        fillTank(helper, 1000);
        CalcinationKilnBlockEntity kiln = helper.getBlockEntity(KILN_POS, CalcinationKilnBlockEntity.class);
        kiln.rescan();
        kiln.input.set(0, ItemResource.of(new ItemStack(Items.OAK_PLANKS, 3)), 3);

        helper.runAfterDelay(20, () -> {
            helper.assertTrue(!kiln.hasCalcinatingItem(), "Kiln must not start calcining with only 3 planks");
            helper.assertTrue(collectedCount(helper) == 0, "Nothing should be produced from 3 planks");
            helper.assertTrue(ItemUtil.getStack(kiln.input, 0).getCount() == 3,
                    "All 3 planks must remain in kiln input");

            List<Component> diag = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(KILN_POS));
            helper.assertTrue(hasLine(diag, "theurgy.apparatus.kiln.blocked.not_enough_input"),
                    "Diagnostics should report not_enough_input");
            ApparatusHudSnapshot kilnHud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(KILN_POS));
            helper.assertTrue(kilnHud.blocker().isPresent()
                            && kilnHud.blocker().get().getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.kiln.blocked.not_enough_input"),
                    "Kiln HUD should report not_enough_input");

            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            var pos = helper.absolutePos(KILN_POS);
            var state = helper.getLevel().getBlockState(pos);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            state.useWithoutItem(helper.getLevel(), player, hit);
            helper.assertTrue(ItemUtil.getStack(kiln.input, 0).isEmpty(),
                    "Kiln input should be empty after retrieving partial batch");
            helper.assertTrue(player.getInventory().countItem(Items.OAK_PLANKS) == 3,
                    "Player must receive all 3 planks back");
            helper.succeed();
        });
    }
}
