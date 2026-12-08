// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.crystallizer.CrystallizerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.recipe.CalcinationRecipe;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;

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
                .orElse(CalcinationRecipe.DEFAULT_TIME);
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
        //Heater at (0,1,1) connects via pipe (1,1,1) -> (1,2,1) -> tank/collector/crystallizer, while kiln at (0,2,1) has no pipe touching it.
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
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
                    "Kiln stacked on piped heater must still be counted in the network");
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
}
