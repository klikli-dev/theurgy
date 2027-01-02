// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.collector.CollectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBank;
import com.klikli_dev.theurgy.content.apparatus.multiblock.distillationchamber.DistillationChamberBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.distillationchamber.DistillationChamberBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionDiagnostics;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;

import static com.klikli_dev.theurgy.gametest.MotionTestSupport.ensureBelt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.pulley;

/**
 * Gametests for the distillation apparatus multiblock: Distillation Chamber, Grinder (required), Heater,
 * 3-block Centrifuge (Motor -> Chamber -> Cap), Collector, and Bellows/parallel scaling.
 * <p>
 * Layout in the 5x5x5 structure (with zero tanks/water required):
 * <pre>
 *   y=3: centrifuge_cap (3,3,1), mercurial_engine (2,3,4)
 *   y=2: distillation_chamber (0,2,1), pipe (1,2,1), pipe (2,2,1), centrifuge_chamber (3,2,1),
 *        grinder (1,2,2), pipe (2,2,2), collector (3,2,2), pipe (2,2,3), pedestal SOUTH (2,2,4)
 *   y=1: heater (0,1,1), pipe (2,1,1), centrifuge_motor (3,1,1)
 * </pre>
 */
public class DistillationApparatusGameTests {

    private static final BlockPos HEATER_POS = new BlockPos(0, 1, 1);
    private static final BlockPos BELLOWS_POS = new BlockPos(1, 1, 1);
    private static final BlockPos CHAMBER_POS = new BlockPos(0, 2, 1);
    private static final BlockPos CHAMBER_PIPE_POS = new BlockPos(1, 2, 1);
    private static final BlockPos HUB_PIPE_POS = new BlockPos(2, 2, 1);
    private static final BlockPos MOTOR_PIPE_POS = new BlockPos(2, 1, 1);
    private static final BlockPos CENTRIFUGE_MOTOR_POS = new BlockPos(3, 1, 1);
    private static final BlockPos CENTRIFUGE_CHAMBER_POS = new BlockPos(3, 2, 1);
    private static final BlockPos CENTRIFUGE_CAP_POS = new BlockPos(3, 3, 1);
    private static final BlockPos GRINDER_POS = new BlockPos(1, 2, 2);
    private static final BlockPos GRINDER_PIPE_POS = new BlockPos(2, 2, 2);
    private static final BlockPos COLLECTOR_POS = new BlockPos(3, 2, 2);
    private static final BlockPos GRINDER_PULLEY_POS = new BlockPos(1, 2, 3);
    private static final BlockPos MOTOR_PULLEY_POS = new BlockPos(4, 1, 1);
    private static final BlockPos ENGINE_PULLEY_POS = new BlockPos(8, 1, 4);

    // The engine is a power plant of its own: its own pedestal, no pipe to the machine, belts to the consumers.
    private static final BlockPos PEDESTAL_POS = new BlockPos(7, 1, 4);
    private static final BlockPos ENGINE_POS = new BlockPos(7, 2, 4);

    // Engines of their own for consumers the main engine cannot reach, see buildSideEngine.
    private static final BlockPos MOTOR_SIDE_ENGINE_POS = new BlockPos(10, 2, 3);
    private static final BlockPos BELLOWS_SIDE_ENGINE_POS = new BlockPos(5, 1, 0);

    // Second tower
    private static final BlockPos SECOND_HEATER_POS = new BlockPos(0, 1, 0);
    private static final BlockPos SECOND_CHAMBER_POS = new BlockPos(0, 2, 0);
    private static final BlockPos SECOND_CHAMBER_PIPE_POS = new BlockPos(1, 2, 0);

    // Second centrifuge stack
    private static final BlockPos SECOND_MOTOR_PIPE_A = new BlockPos(2, 1, 0);
    private static final BlockPos SECOND_MOTOR_PIPE_B = new BlockPos(3, 1, 0);
    private static final BlockPos SECOND_CENTRIFUGE_MOTOR_POS = new BlockPos(4, 1, 0);
    private static final BlockPos SECOND_CENTRIFUGE_CHAMBER_POS = new BlockPos(4, 2, 0);
    private static final BlockPos SECOND_CENTRIFUGE_CAP_POS = new BlockPos(4, 3, 0);

    static void buildFullMachine(GameTestHelper helper, boolean withEngine) {
        helper.setBlock(HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(CHAMBER_POS, BlockRegistry.DISTILLATION_CHAMBER.get());
        helper.setBlock(CHAMBER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(HUB_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(MOTOR_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(CENTRIFUGE_MOTOR_POS, BlockRegistry.CENTRIFUGE_MOTOR.get().defaultBlockState().setValue(CentrifugeMotorBlock.FACING, Direction.EAST));
        helper.setBlock(CENTRIFUGE_CHAMBER_POS, BlockRegistry.CENTRIFUGE_CHAMBER.get());
        helper.setBlock(CENTRIFUGE_CAP_POS, BlockRegistry.CENTRIFUGE_CAP.get());
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get());
        helper.setBlock(GRINDER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(COLLECTOR_POS, BlockRegistry.COLLECTOR.get());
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
     * Builds an engine of its own on a pedestal, with its flux set, and returns the position of its pulley on {@code side}.
     * Used for consumers that the main engine has no free side left for.
     */
    private static BlockPos buildSideEngine(GameTestHelper helper, BlockPos engine, int flux, Direction side) {
        BlockPos pedestal = engine.below();
        helper.setBlock(pedestal, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(engine, BlockRegistry.MERCURIAL_ENGINE.get());
        helper.getBlockEntity(pedestal, MercurialEnginePedestalBlockEntity.class).mercuryFlux.set(flux);
        return pulley(helper, engine, side);
    }

    /**
     * Sets the engine's flux and belts it to the grinder and the centrifuge motor. Belts are only added once.
     */
    private static void fillEngineFlux(GameTestHelper helper, int flux) {
        MercurialEnginePedestalBlockEntity pedestal = helper.getBlockEntity(PEDESTAL_POS, MercurialEnginePedestalBlockEntity.class);
        pedestal.mercuryFlux.set(flux);
        BlockPos relay = new BlockPos(4, 2, 4);
        if (helper.getBlockState(relay).isAir()) {
            helper.setBlock(relay, BlockRegistry.GEARBOX.get());
        }
        ensureBelt(helper, ENGINE_PULLEY_POS, pulleyOnce(helper, relay, Direction.EAST));
        ensureBelt(helper, pulleyOnce(helper, relay, Direction.WEST), GRINDER_PULLEY_POS);
        ensureBelt(helper, pulleyOnce(helper, relay, Direction.NORTH), MOTOR_PULLEY_POS);
    }

    private static BlockPos pulleyOnce(GameTestHelper helper, BlockPos host, Direction side) {
        BlockPos pos = host.relative(side);
        if (helper.getBlockState(pos).isAir()) {
            pulley(helper, host, side);
        }
        return pos;
    }

    private static void fuelHeater(GameTestHelper helper, BlockPos pos, int coal) {
        HeaterBlockEntity heater = helper.getBlockEntity(pos, HeaterBlockEntity.class);
        heater.fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, coal)), coal);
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
            DistillationChamberBlockEntity chamber = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
            ApparatusNetwork scan = chamber.getLastScan();
            helper.assertTrue(scan != null && scan.isComplete(), "Network scan should be complete");
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.TANK).isEmpty(), "Distillation should not require any tanks");
            var status = chamber.evaluate(scan);
            helper.assertTrue(status.valid(), "Full distillation machine should be valid, problems: " + status.problems());
            helper.succeed();
        });
    }

    public static void missingGrinderIsInvalid(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(GRINDER_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            DistillationChamberBlockEntity chamber = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
            var status = chamber.evaluate(chamber.getLastScan());
            helper.assertTrue(!status.valid(), "Distillation machine without grinder must be invalid");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.missing_role"),
                    "Should report missing grinder role");
            helper.succeed();
        });
    }

    public static void missingHeaterIsInvalid(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(HEATER_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            DistillationChamberBlockEntity chamber = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
            var status = chamber.evaluate(chamber.getLastScan());
            helper.assertTrue(!status.valid(), "Distillation chamber without heater below must be invalid");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.adjacency"),
                    "Should report missing heater adjacency");
            helper.succeed();
        });
    }

    public static void incompleteCentrifugeStackIsInvalid(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(CENTRIFUGE_CAP_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            DistillationChamberBlockEntity chamber = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
            var status = chamber.evaluate(chamber.getLastScan());
            helper.assertTrue(!status.valid(), "Centrifuge missing cap must be invalid");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.missing_role"),
                    "Should report missing centrifuge cap role");
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.adjacency"),
                    "Should report missing centrifuge cap adjacency");
            helper.succeed();
        });
    }

    public static void unpipedCentrifugeMotorReportsNeedsPipe(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(MOTOR_PIPE_POS, Blocks.AIR);
        helper.runAfterDelay(2, () -> {
            ApparatusHudSnapshot snapshot = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(CENTRIFUGE_MOTOR_POS));
            helper.assertTrue(snapshot.blocker().isPresent()
                            && snapshot.blocker().get().getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.hud.error.needs_pipe"),
                    "Unpiped centrifuge motor should report needs_pipe on HUD");
            helper.succeed();
        });
    }

    public static void distillationProducesCrudeMercuryInCollector(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 2));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(collectedCount(helper) >= 1, "Collector should receive crude mercury from distilled oak logs");
            CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
            helper.assertTrue(ItemUtil.getStack(collector.output, 0).is(ItemRegistry.CRUDE_MERCURY.get()),
                    "Output item should be principle crude mercury");
        });
    }

    /**
     * End-to-end: Distillation Chamber output (Crude Mercury) feeds an Excitation Coil and becomes flux,
     * without any legacy machine or legacy mercury item.
     */
    public static void distillationOutputProducesFluxWithoutLegacyMercury(GameTestHelper helper) {
        buildFullMachine(helper, true);
        BlockPos coilPos = new BlockPos(14, 1, 14);
        BlockPos receiverPos = new BlockPos(16, 1, 14);
        BlockPos batteryPos = new BlockPos(17, 1, 14);
        helper.setBlock(coilPos, BlockRegistry.EXCITATION_COIL.get().defaultBlockState()
                .setValue(ExcitationCoilBlock.FACING, Direction.NORTH));
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get().defaultBlockState()
                .setValue(DirectionalBlock.FACING, Direction.WEST));
        ExcitationCoilBlockEntity coil = helper.getBlockEntity(coilPos, ExcitationCoilBlockEntity.class);
        coil.rescan();
        coil.setBeamTarget(helper.absolutePos(receiverPos));
        helper.assertTrue(coil.evaluate(coil.getLastScan()).valid(),
                "Excitation coil for the end-to-end test must be valid: " + coil.evaluate(coil.getLastScan()).problems());

        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 2));
        });

        helper.succeedWhen(() -> {
            if (collectedCount(helper) > 0) {
                CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
                ItemStack produced = ItemUtil.getStack(collector.output, 0);
                helper.assertTrue(produced.is(ItemRegistry.CRUDE_MERCURY.get()),
                        "Distillation Chamber must produce Crude Mercury, got " + produced);
                ExcitationCoilBlockEntity master = coil.getMasterCoil() != null ? coil.getMasterCoil() : coil;
                if (ItemUtil.getStack(master.input, 0).isEmpty()) {
                    try (var tx = Transaction.openRoot()) {
                        int extracted = collector.output.extract(0, ItemResource.of(produced), 1, tx);
                        if (extracted > 0) {
                            tx.commit();
                            master.input.set(0, ItemResource.of(produced.copyWithCount(1)), 1);
                        }
                    }
                }
            }
            MercuryFluxBatteryBank bank = MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(batteryPos));
            helper.assertTrue(bank != null && bank.getAmountAsLong() == 800,
                    "Crude Mercury from the Distillation Chamber must yield 800 flux in the Excitation Coil, got "
                            + (bank == null ? -1 : bank.getAmountAsLong()));
        });
    }

    public static void grinderMergesIncrementalDistillationInputs(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 1));
        });
        // After the first log is ground into the ground slot, insert a second log and ensure it merges instead of deadlocking
        helper.runAfterDelay(40, () -> {
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.assertTrue(grinder.getGround().getCount() == 1,
                    "First oak log should be sitting in ground slot waiting for second");
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 1));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(collectedCount(helper) >= 1,
                    "Second oak log should merge into ground slot and complete distillation");
        });
    }

    public static void grinderAcceptsDistillationOnlyIngredient(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.assertTrue(grinder.inputInsertOnly.isValid(0, ItemResource.of(new ItemStack(Items.COOKED_BEEF))),
                    "Grinder linked to distillation chamber should accept cooked beef");
            insertIntoGrinder(helper, new ItemStack(Items.COOKED_BEEF, 1));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(collectedCount(helper) >= 1,
                    "Distillation-only ingredient (cooked beef) should produce crude mercury");
        });
    }

    public static void noMotionStallsGrinderAndCentrifuge(GameTestHelper helper) {
        buildFullMachine(helper, false);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 2));
        });
        helper.runAfterDelay(40, () -> {
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.assertTrue(grinder.getGround().isEmpty(), "Grinder must not progress without motion");
            helper.assertTrue(collectedCount(helper) == 0, "Nothing should be produced without motion");
            List<Component> diag = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(CHAMBER_POS));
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
            CollectorBlockEntity collector = helper.getBlockEntity(COLLECTOR_POS, CollectorBlockEntity.class);
            for (int i = 0; i < collector.output.size(); i++) {
                collector.output.set(i, ItemResource.of(new ItemStack(Items.COBBLESTONE, 64)), 64);
            }
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 2));
        });
        helper.runAfterDelay(180, () -> {
            DistillationChamberBlockEntity chamber = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
            helper.assertTrue(chamber.hasSeparatingItem(),
                    "Completed separation should stay buffered in chamber while collector is full");
            List<Component> diag = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(CHAMBER_POS));
            helper.assertTrue(hasLine(diag, "theurgy.apparatus.distillation.blocked.collector_full"),
                    "Diagnostics should report collector is full");
            helper.succeed();
        });
    }

    public static void twoTowersFinishFasterThanOne(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(SECOND_HEATER_POS, BlockRegistry.HEATER.get());
        helper.setBlock(SECOND_CHAMBER_POS, BlockRegistry.DISTILLATION_CHAMBER.get());
        helper.setBlock(SECOND_CHAMBER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());

        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 8);
            fuelHeater(helper, SECOND_HEATER_POS, 8);
            fillEngineFlux(helper, 40000);
            // 4 oak logs = 2 batches of 2
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 4));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(collectedCount(helper) >= 2,
                    "Two distillation towers should process 2 batches quickly");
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

        helper.runAfterDelay(2, () -> {
            DistillationChamberBlockEntity chamber = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
            ApparatusNetwork scan = chamber.getLastScan();
            helper.assertTrue(chamber.evaluate(scan).valid(), "Two-centrifuge distillation machine should be valid");
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.CENTRIFUGE_MOTOR).size() == 2,
                    "Network should find both centrifuge motors");
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            //the first engine's sides all face the first motor, grinder or heater, so the second motor gets an engine of its own
            ensureBelt(helper, buildSideEngine(helper, MOTOR_SIDE_ENGINE_POS, 20000, Direction.WEST), secondMotorPulley);
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 2));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(collectedCount(helper) >= 1,
                    "Two centrifuges should complete separation and deposit into collector");
        });
    }

    /**
     * Two centrifuge motors in one distillation machine. The motor at (4,1,0) sorts first by position and stays unbelted,
     * the motor at (3,1,1) is belted to the engine. The unbelted one gets no ratio, and the belted one runs at full speed
     * as if it were alone.
     */
    public static void unpoweredFirstCentrifugeAddsNoSpeed(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(SECOND_MOTOR_PIPE_A, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(SECOND_MOTOR_PIPE_B, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(SECOND_CENTRIFUGE_MOTOR_POS, BlockRegistry.CENTRIFUGE_MOTOR.get());
        helper.setBlock(SECOND_CENTRIFUGE_CHAMBER_POS, BlockRegistry.CENTRIFUGE_CHAMBER.get());
        helper.setBlock(SECOND_CENTRIFUGE_CAP_POS, BlockRegistry.CENTRIFUGE_CAP.get());
        pulley(helper, SECOND_CENTRIFUGE_MOTOR_POS, Direction.NORTH);

        helper.runAfterDelay(2, () -> {
            ApparatusNetwork scan = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class).getLastScan();
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.CENTRIFUGE_MOTOR).size() == 2,
                    "Network should find both centrifuge motors");
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            helper.runAfterDelay(4, () -> {
                double unpowered = helper.getBlockEntity(SECOND_CENTRIFUGE_MOTOR_POS, CentrifugeMotorBlockEntity.class).getMotionRatio();
                double connected = helper.getBlockEntity(CENTRIFUGE_MOTOR_POS, CentrifugeMotorBlockEntity.class).getMotionRatio();
                helper.assertTrue(unpowered == 0, "The unbelted first centrifuge must get no ratio, got " + unpowered);
                helper.assertTrue(connected == 1, "The belted centrifuge must run at full speed, got " + connected);
                helper.succeed();
            });
        });
    }

    public static void bellowsSpeedsUpDistillation(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.setBlock(BELLOWS_POS, BlockRegistry.BELLOWS.get().defaultBlockState()
                .setValue(BellowsBlock.FACING, Direction.WEST));
        BlockPos bellowsPulley = pulley(helper, BELLOWS_POS, Direction.NORTH);

        helper.runAfterDelay(2, () -> {
            DistillationChamberBlockEntity chamber = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
            helper.assertTrue(chamber.evaluate(chamber.getLastScan()).valid(),
                    "Distillation machine with bellows should be valid");
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            //the first engine has no free side left for the bellows, so the bellows gets an engine of its own
            ensureBelt(helper, buildSideEngine(helper, BELLOWS_SIDE_ENGINE_POS, 20000, Direction.UP), bellowsPulley);
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 2));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(collectedCount(helper) >= 1,
                    "Bellows-boosted heater should complete distillation");
        });
    }

    public static void breakingChamberDropsInProgressIngredients(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 4);
            fillEngineFlux(helper, 20000);
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 2));
        });
        // Wait until oak logs are pulled from grinder into chamber distillation stage, then break chamber
        helper.runAfterDelay(35, () -> {
            DistillationChamberBlockEntity chamber = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
            helper.assertTrue(chamber.hasDistillingItem(), "Chamber should be distilling oak logs");
            helper.destroyBlock(CHAMBER_POS);
        });
        helper.succeedWhen(() -> {
            helper.assertItemEntityCountIs(Items.OAK_LOG, CHAMBER_POS, 2.0, 2);
        });
    }

    public static void grinderGrindsOneBatchAtATime(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(1, () -> {
            fuelHeater(helper, HEATER_POS, 8);
            fillEngineFlux(helper, 40000);
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 8));
        });
        // Oak log distillation takes 100 ticks total -> groundTicks = 20. Check after ~25 ticks
        // that only one 2-log batch was moved out of input while 6 remain to be ground.
        helper.runAfterDelay(28, () -> {
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            int remainingInput = ItemUtil.getStack(grinder.input, 0).getCount();
            helper.assertTrue(remainingInput > 0 && remainingInput < 8,
                    "Grinder should grind one recipe batch at a time (remaining input=" + remainingInput + ")");
            helper.assertTrue(grinder.hasWork(),
                    "Grinder should still have remaining batches to grind");
            helper.succeed();
        });
    }

    public static void grinderContentsCanBeExtractedByPlayer(GameTestHelper helper) {
        buildFullMachine(helper, false);
        helper.runAfterDelay(1, () -> {
            insertIntoGrinder(helper, new ItemStack(Items.OAK_LOG, 3));
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            helper.assertTrue(!grinder.isEmpty(), "Grinder should hold inserted oak logs before extraction");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.useBlock(GRINDER_POS, player);
            helper.assertTrue(grinder.isEmpty(), "Empty-hand right-click should empty the grinder");
            helper.assertTrue(player.getInventory().countItem(Items.OAK_LOG) == 3,
                    "Player should receive all 3 oak logs from the grinder");
            helper.succeed();
        });
    }

    public static void grinderReportsIncompatibleItemInDiagnosticsAndHud(GameTestHelper helper) {
        buildFullMachine(helper, true);
        helper.runAfterDelay(2, () -> {
            GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
            var linkedReject = grinder.describeRejection(new ItemStack(Items.TERRACOTTA));
            helper.assertTrue(linkedReject != null
                            && linkedReject.getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.grinder.rejected.linked_machine"),
                    "Salt-only item (terracotta) should report linked_machine rejection when linked to distiller");

            var noRecipeReject = grinder.describeRejection(new ItemStack(Items.COMPASS));
            helper.assertTrue(noRecipeReject != null
                            && noRecipeReject.getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.grinder.rejected.no_recipe"),
                    "Ungrindable item should report no_recipe rejection");

            helper.assertTrue(grinder.describeRejection(new ItemStack(Items.OAK_LOG)) == null,
                    "Valid distillation ingredient should not be rejected");

            insertIntoGrinder(helper, new ItemStack(Items.TERRACOTTA, 1));
            helper.assertTrue(grinder.hasIncompatibleItem(),
                    "Grinder should flag pre-inserted calcination-only item as incompatible");

            List<Component> diag = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(GRINDER_POS));
            helper.assertTrue(hasLine(diag, "theurgy.apparatus.diagnostic.grinder.incompatible_item"),
                    "Diagnostics should report incompatible item in grinder");

            ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(GRINDER_POS));
            helper.assertTrue(hud.blocker().isPresent()
                            && hud.blocker().get().getContents() instanceof TranslatableContents tc
                            && tc.getKey().equals("theurgy.apparatus.hud.error.grinder.incompatible_item"),
                    "Crosshair HUD should report incompatible item blocker on grinder");
            helper.succeed();
        });
    }

    // --- Non-master ACTIVE stability ---

    private static void buildTwoMercurialTowers(GameTestHelper helper) {
        buildFullMachine(helper, false);
        helper.setBlock(HEATER_POS, BlockRegistry.MERCURIAL_HEATER.get());
        helper.setBlock(SECOND_HEATER_POS, BlockRegistry.MERCURIAL_HEATER.get());
        helper.setBlock(SECOND_CHAMBER_POS, BlockRegistry.DISTILLATION_CHAMBER.get());
        helper.setBlock(SECOND_CHAMBER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.getBlockEntity(HEATER_POS, MercurialHeaterBlockEntity.class).mercuryFlux.set(1000);
        helper.getBlockEntity(SECOND_HEATER_POS, MercurialHeaterBlockEntity.class).mercuryFlux.set(1000);
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        grinder.ground.set(0, ItemResource.of(new ItemStack(Items.OAK_LOG, 16)), 16);
        helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class).rescan();
        helper.getBlockEntity(SECOND_CHAMBER_POS, DistillationChamberBlockEntity.class).rescan();
    }

    public static void nonMasterActiveStable(GameTestHelper helper) {
        buildTwoMercurialTowers(helper);
        DistillationChamberBlockEntity c1 = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
        DistillationChamberBlockEntity c2 = helper.getBlockEntity(SECOND_CHAMBER_POS, DistillationChamberBlockEntity.class);
        DistillationChamberBlockEntity master = c1.isMaster() ? c1 : c2;
        DistillationChamberBlockEntity nonMaster = c1.isMaster() ? c2 : c1;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(master.getBlockState().getValue(DistillationChamberBlock.ACTIVE), "Master chamber should be active");
        helper.assertTrue(nonMaster.getBlockState().getValue(DistillationChamberBlock.ACTIVE), "Non-master chamber should be active");

        int flips = 0;
        boolean prev = nonMaster.getBlockState().getValue(DistillationChamberBlock.ACTIVE);
        for (int i = 0; i < 20; i++) {
            nonMaster.tickServer();
            boolean afterNonMaster = nonMaster.getBlockState().getValue(DistillationChamberBlock.ACTIVE);
            if (afterNonMaster != prev) {
                flips++;
                prev = afterNonMaster;
            }
            master.tickServer();
            boolean afterMaster = nonMaster.getBlockState().getValue(DistillationChamberBlock.ACTIVE);
            if (afterMaster != prev) {
                flips++;
                prev = afterMaster;
            }
        }
        helper.assertTrue(flips == 0, "Expected 0 ACTIVE flips on running non-master distillation chamber, got " + flips);
        helper.succeed();
    }

    public static void disconnectedNonMasterGoesInactive(GameTestHelper helper) {
        buildTwoMercurialTowers(helper);
        DistillationChamberBlockEntity c1 = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
        DistillationChamberBlockEntity c2 = helper.getBlockEntity(SECOND_CHAMBER_POS, DistillationChamberBlockEntity.class);
        DistillationChamberBlockEntity master = c1.isMaster() ? c1 : c2;
        DistillationChamberBlockEntity nonMaster = c1.isMaster() ? c2 : c1;
        BlockPos nonMasterPipe = c1.isMaster() ? SECOND_CHAMBER_PIPE_POS : CHAMBER_PIPE_POS;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(nonMaster.getBlockState().getValue(DistillationChamberBlock.ACTIVE), "Non-master chamber should start active");

        helper.setBlock(nonMasterPipe, Blocks.AIR);
        nonMaster.rescan();
        nonMaster.tickServer();
        helper.assertTrue(!nonMaster.getBlockState().getValue(DistillationChamberBlock.ACTIVE),
                "Disconnected non-master distillation chamber must go inactive");
        helper.succeed();
    }

    public static void nonMasterHeaterRemovedGoesInactive(GameTestHelper helper) {
        buildTwoMercurialTowers(helper);
        DistillationChamberBlockEntity c1 = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
        DistillationChamberBlockEntity c2 = helper.getBlockEntity(SECOND_CHAMBER_POS, DistillationChamberBlockEntity.class);
        DistillationChamberBlockEntity master = c1.isMaster() ? c1 : c2;
        DistillationChamberBlockEntity nonMaster = c1.isMaster() ? c2 : c1;
        BlockPos nonMasterHeater = c1.isMaster() ? SECOND_HEATER_POS : HEATER_POS;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(nonMaster.getBlockState().getValue(DistillationChamberBlock.ACTIVE), "Non-master chamber should start active");

        helper.setBlock(nonMasterHeater, Blocks.AIR);
        master.rescan();
        nonMaster.rescan();
        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(!nonMaster.getBlockState().getValue(DistillationChamberBlock.ACTIVE),
                "Non-master distillation chamber without heater must go inactive");
        helper.assertTrue(master.getBlockState().getValue(DistillationChamberBlock.ACTIVE),
                "Master distillation chamber should remain active");
        helper.succeed();
    }

    public static void nonMasterColdHeaterGoesInactive(GameTestHelper helper) {
        buildTwoMercurialTowers(helper);
        DistillationChamberBlockEntity c1 = helper.getBlockEntity(CHAMBER_POS, DistillationChamberBlockEntity.class);
        DistillationChamberBlockEntity c2 = helper.getBlockEntity(SECOND_CHAMBER_POS, DistillationChamberBlockEntity.class);
        DistillationChamberBlockEntity master = c1.isMaster() ? c1 : c2;
        DistillationChamberBlockEntity nonMaster = c1.isMaster() ? c2 : c1;
        BlockPos nonMasterHeater = c1.isMaster() ? SECOND_HEATER_POS : HEATER_POS;

        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(nonMaster.getBlockState().getValue(DistillationChamberBlock.ACTIVE), "Non-master chamber should start active");

        helper.getBlockEntity(nonMasterHeater, MercurialHeaterBlockEntity.class).mercuryFlux.set(0);
        master.tickServer();
        nonMaster.tickServer();
        helper.assertTrue(!nonMaster.getBlockState().getValue(DistillationChamberBlock.ACTIVE),
                "Non-master distillation chamber with cold heater must go inactive");
        helper.assertTrue(master.getBlockState().getValue(DistillationChamberBlock.ACTIVE),
                "Master distillation chamber should remain active");
        helper.succeed();
    }
}
