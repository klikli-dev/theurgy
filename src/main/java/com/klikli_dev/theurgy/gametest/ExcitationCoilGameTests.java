// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBank;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterSelectedPoint;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.StageSpeed;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.CatalysationConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.CatalysationJob;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.apparatus.multiblock.exaltation.AludelBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;
import java.util.Optional;

/**
 * Game tests for the Mercury Catalyst (catalysation) multiblock: excitation coils, battery banks, grinder support,
 * pausing, conservation, previews, HUD/diagnostics and end-to-end transport to an engine pedestal.
 */
public final class ExcitationCoilGameTests {

    private static final BlockPos COIL_POS = new BlockPos(2, 1, 2);
    private static final BlockPos CAP_POS = new BlockPos(3, 1, 2);

    private static final BlockPos GRINDER_COIL_POS = new BlockPos(2, 1, 6);
    private static final BlockPos GRINDER_CAP_POS = new BlockPos(1, 1, 6);
    private static final BlockPos GRINDER_PIPE_POS = new BlockPos(3, 1, 6);
    private static final BlockPos GRINDER_POS = new BlockPos(4, 1, 6);
    private static final BlockPos ENGINE_PEDESTAL_POS = new BlockPos(4, 1, 10);
    private static final BlockPos ENGINE_POS = new BlockPos(4, 2, 10);

    private ExcitationCoilGameTests() {
    }

    private static ExcitationCoilBlockEntity coil(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockEntity(pos, ExcitationCoilBlockEntity.class);
    }

    private static ExcitationCoilBlockEntity master(GameTestHelper helper, BlockPos pos) {
        ExcitationCoilBlockEntity coil = coil(helper, pos);
        ExcitationCoilBlockEntity master = coil.getMasterCoil();
        return master != null ? master : coil;
    }

    private static void rescan(GameTestHelper helper, BlockPos... positions) {
        for (BlockPos pos : positions) {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ExcitationCoilBlockEntity coil) {
                coil.rescan();
            }
        }
    }

    private static void tickCoils(GameTestHelper helper, int ticks, BlockPos... positions) {
        for (int i = 0; i < ticks; i++) {
            tickCoilsOnce(helper, positions);
        }
    }

    private static void tickCoilsOnce(GameTestHelper helper, BlockPos... positions) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(ENGINE_POS)) instanceof MercurialEngineBlockEntity engine) {
            ApparatusControllerBlockEntity.tickServer(helper.getLevel(), engine.getBlockPos(), engine.getBlockState(), engine);
        }
        for (BlockPos pos : positions) {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ExcitationCoilBlockEntity coil) {
                coil.tickServer();
            }
        }
        MotionGroups.tick(helper.getLevel());
    }

    private static void buildMinimal(GameTestHelper helper) {
        helper.setBlock(COIL_POS, BlockRegistry.EXCITATION_COIL.get().defaultBlockState()
                .setValue(ExcitationCoilBlock.FACING, Direction.NORTH));
        helper.setBlock(CAP_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, COIL_POS);
    }

    private static void setInput(GameTestHelper helper, BlockPos coilPos, Item item, int count) {
        master(helper, coilPos).input.set(0, ItemResource.of(new ItemStack(item, count)), count);
    }

    private static long bankFlux(GameTestHelper helper, BlockPos pos) {
        MercuryFluxBatteryBank bank = MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(pos));
        return bank == null ? -1 : bank.getAmountAsLong();
    }

    private static int insertBank(GameTestHelper helper, BlockPos pos, int amount) {
        MercuryFluxBatteryBank bank = MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(pos));
        if (bank == null) {
            return 0;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = bank.insert(amount, tx);
            tx.commit();
            return inserted;
        }
    }

    private static int extractBank(GameTestHelper helper, BlockPos pos, int amount) {
        MercuryFluxBatteryBank bank = MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(pos));
        if (bank == null) {
            return 0;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = bank.extract(amount, tx);
            tx.commit();
            return extracted;
        }
    }

    private static String translationKey(Component component) {
        return component != null && component.getContents() instanceof TranslatableContents contents ? contents.getKey() : "";
    }

    private static String blockerKey(Optional<Component> blocker) {
        return blocker.map(ExcitationCoilGameTests::translationKey).orElse("");
    }

    private static boolean hasKey(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> translationKey(line).equals(key));
    }

    private static void setEngineFlux(GameTestHelper helper, BlockPos pedestalPos, int flux) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(pedestalPos)) instanceof MercurialEnginePedestalBlockEntity pedestal) {
            pedestal.mercuryFlux.set(flux);
        }
    }

    private static void buildGrinderRig(GameTestHelper helper, boolean withBelt, int engineFlux) {
        helper.setBlock(GRINDER_COIL_POS, BlockRegistry.EXCITATION_COIL.get().defaultBlockState()
                .setValue(ExcitationCoilBlock.FACING, Direction.NORTH));
        helper.setBlock(GRINDER_CAP_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(GRINDER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get());
        // Pedestal sockets are local east/west: facing east turns them to north/south to match the grinder sockets.
        helper.setBlock(ENGINE_PEDESTAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get()
                .defaultBlockState().setValue(MercurialEnginePedestalBlock.FACING, Direction.EAST));
        helper.setBlock(ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
        setEngineFlux(helper, ENGINE_PEDESTAL_POS, engineFlux);
        if (withBelt) {
            MotionTestSupport.clearBelts(helper);
            MotionTestSupport.connectHosts(helper, ENGINE_POS, GRINDER_POS);
        }
        rescan(helper, GRINDER_COIL_POS);
    }

    // 1. Minimal build touching and piped, missing battery invalid.
    public static void minimalBuildAndMissingBattery(GameTestHelper helper) {
        buildMinimal(helper);
        ExcitationCoilBlockEntity coil = coil(helper, COIL_POS);
        ApparatusNetwork scan = coil.getLastScan();
        helper.assertTrue(scan != null && scan.isComplete(), "Minimal network scan must be complete");
        helper.assertTrue(coil.evaluate(scan).valid(), "Touching coil and battery must form a valid Mercury Catalyst: " + coil.evaluate(scan).problems());
        helper.assertTrue(scan.getPartsWithRole(ApparatusRole.EXCITATION_COIL).size() == 1
                        && scan.getPartsWithRole(ApparatusRole.MERCURY_FLUX_BATTERY).size() == 1,
                "Minimal machine must contain one excitation coil and one mercury battery");

        BlockState coilState = helper.getBlockState(COIL_POS);
        helper.assertTrue(BlockRegistry.EXCITATION_COIL.get().getPipeAnchors(coilState, Direction.EAST).contains(PipeLane.CENTER)
                        && BlockRegistry.EXCITATION_COIL.get().getPipeAnchors(coilState, Direction.WEST).contains(PipeLane.CENTER)
                        && BlockRegistry.EXCITATION_COIL.get().getPipeAnchors(coilState, Direction.SOUTH).contains(PipeLane.CENTER)
                        && BlockRegistry.EXCITATION_COIL.get().getPipeAnchors(coilState, Direction.NORTH).isEmpty(),
                "Excitation coil must expose pipe sockets on east, west and south only");
        helper.assertTrue(BlockRegistry.MERCURY_FLUX_BATTERY.get().connectsDirectlyTo(
                        helper.getBlockState(CAP_POS), Direction.WEST, coilState),
                "Battery must connect directly to the excitation coil");

        // Pipe-connected layout in another part of the structure.
        BlockPos pipeCoil = new BlockPos(2, 1, 10);
        BlockPos pipe = new BlockPos(3, 1, 10);
        BlockPos battery = new BlockPos(4, 1, 10);
        helper.setBlock(pipeCoil, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(pipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(battery, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, pipeCoil);
        ExcitationCoilBlockEntity pipedCoil = coil(helper, pipeCoil);
        helper.assertTrue(pipedCoil.evaluate(pipedCoil.getLastScan()).valid(),
                "Piped coil-to-battery layout must be valid: " + pipedCoil.evaluate(pipedCoil.getLastScan()).problems());

        // Removing the only battery invalidates the minimal machine and leaves waiting input untouched.
        helper.setBlock(CAP_POS, Blocks.AIR);
        rescan(helper, COIL_POS);
        coil = coil(helper, COIL_POS);
        var status = coil.evaluate(coil.getLastScan());
        helper.assertTrue(!status.valid(), "Machine without battery must be invalid");
        helper.assertTrue(!status.problems().isEmpty(), "Missing battery must be reported");
        setInput(helper, COIL_POS, ItemRegistry.MERCURY_SHARD.get(), 1);
        tickCoils(helper, 10, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == -1, "No battery exists to receive flux");
        helper.assertTrue(ItemUtil.getStack(master(helper, COIL_POS).input, 0).getCount() == 1,
                "Invalid machine must keep waiting input untouched");
        helper.assertTrue(!master(helper, COIL_POS).hasJob(), "Invalid machine must not start a job");
        helper.succeed();
    }

    // 2. Base rate 40/t, total 800 shard / 3200 crystal, conservation.
    public static void baseRateAndConservation(GameTestHelper helper) {
        buildMinimal(helper);
        setInput(helper, COIL_POS, ItemRegistry.MERCURY_SHARD.get(), 1);
        tickCoils(helper, 19, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 19L * 40L,
                "19 ticks of a shard job must emit 760 flux at 40/t, got " + bankFlux(helper, CAP_POS));
        tickCoils(helper, 1, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 800, "One shard must yield exactly 800 flux, got " + bankFlux(helper, CAP_POS));
        ExcitationCoilBlockEntity coil = master(helper, COIL_POS);
        helper.assertTrue(!coil.hasJob(), "Job must finish after 20 ticks");
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).isEmpty(), "Consumed shard must be gone from input");

        // Crystal recipe, also twice the legacy rate (3200 total, 80 ticks at 40/t).
        setInput(helper, COIL_POS, ItemRegistry.MERCURY_CRYSTAL.get(), 1);
        tickCoils(helper, 79, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 800L + 79L * 40L,
                "79 ticks of a crystal job must add 3160 flux, got " + bankFlux(helper, CAP_POS));
        tickCoils(helper, 1, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 4000, "One crystal must yield exactly 3200 flux on top of 800");
        helper.assertTrue(!master(helper, COIL_POS).hasJob(), "Crystal job must finish after 80 ticks");
        helper.succeed();
    }

    // 3. Grinder without motion does not block raw conversion; powered grinder grinds, raises rate and yields +25%.
    public static void grinderMotionRateAndBonus(GameTestHelper helper) {
        buildGrinderRig(helper, true, 0);
        // Unpowered belt (engine has no flux): grinder cannot grind, raw input still converts normally.
        setInput(helper, GRINDER_COIL_POS, ItemRegistry.MERCURY_SHARD.get(), 1);
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        grinder.input.set(0, ItemResource.of(new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1)), 1);
        tickCoils(helper, 25, GRINDER_COIL_POS);
        helper.assertTrue(bankFlux(helper, GRINDER_CAP_POS) == 800,
                "Unpowered grinder must not block raw conversion, expected 800 flux, got " + bankFlux(helper, GRINDER_CAP_POS));
        helper.assertTrue(grinder.getGround().isEmpty(), "Unpowered grinder must not grind");
        helper.assertTrue(!grinder.isEmpty(), "Unpowered grinder input must stay waiting");

        // Power the engine: the waiting grinder shard is pre-ground, then converts at 60/t for 1000 total (+25%).
        setEngineFlux(helper, ENGINE_PEDESTAL_POS, 20000);
        MotionGroups.tick(helper.getLevel());
        long before = bankFlux(helper, GRINDER_CAP_POS);
        int firstGroundJobDelta = -1;
        int ticks = 0;
        while (!master(helper, GRINDER_COIL_POS).hasJob() && ticks < 60) {
            long startBank = bankFlux(helper, GRINDER_CAP_POS);
            tickCoilsOnce(helper, GRINDER_COIL_POS);
            long afterBank = bankFlux(helper, GRINDER_CAP_POS);
            if (afterBank > startBank) {
                firstGroundJobDelta = (int) (afterBank - startBank);
            }
            ticks++;
        }
        ExcitationCoilBlockEntity coil = master(helper, GRINDER_COIL_POS);
        helper.assertTrue(coil.hasJob(), "Powered grinder must eventually produce a ground job");
        helper.assertTrue(coil.getJob().ground, "Job from grinder ground slot must be marked ground");
        helper.assertTrue(coil.getJob().totalFlux == 1000,
                "Ground shard must yield +25% = 1000 flux, got " + coil.getJob().totalFlux);
        helper.assertTrue(grinder.getGround().isEmpty(), "Ground item must be consumed into the job");
        if (firstGroundJobDelta >= 0) {
            helper.assertTrue(firstGroundJobDelta == 60,
                    "Ground job must emit 60 flux/t with one powered grinder, got " + firstGroundJobDelta);
        }
        long tickGuard = 0;
        while (coil.hasJob() && tickGuard++ < 80) {
            tickCoilsOnce(helper, GRINDER_COIL_POS);
        }
        helper.assertTrue(!coil.hasJob(), "Ground job must finish");
        helper.assertTrue(bankFlux(helper, GRINDER_CAP_POS) == before + 1000,
                "Ground shard must add exactly 1000 flux, got " + (bankFlux(helper, GRINDER_CAP_POS) - before));

        // More than one grinder gives diminishing returns on the ground conversion rate.
        helper.assertTrue(CatalysationConstants.GROUND_YIELD_BONUS_PERCENT == 25, "Yield bonus contract");
        helper.assertTrue(StageSpeed.speedFactor(1) == 1.0
                        && Math.abs(StageSpeed.speedFactor(2) - 1.6) < 1e-9,
                "Grinder stage speed must use StageSpeed diminishing returns");
        helper.succeed();
    }

    // 4. More coils on one network work in parallel.
    public static void parallelCoils(GameTestHelper helper) {
        BlockPos coil2 = new BlockPos(3, 1, 3);
        helper.setBlock(COIL_POS, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(CAP_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(coil2, BlockRegistry.EXCITATION_COIL.get());
        rescan(helper, COIL_POS, coil2);
        setInput(helper, COIL_POS, ItemRegistry.MERCURY_SHARD.get(), 2);
        tickCoils(helper, 1, COIL_POS, coil2);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 80,
                "Two parallel coils must each emit 40 flux in the first tick, got " + bankFlux(helper, CAP_POS));
        helper.assertTrue(master(helper, COIL_POS).hasJob() && master(helper, coil2).hasJob(),
                "Both coils must hold a job in parallel");
        tickCoils(helper, 19, COIL_POS, coil2);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 1600,
                "Two parallel coils must convert two shards to 1600 flux in 20 ticks, got " + bankFlux(helper, CAP_POS));
        helper.assertTrue(!master(helper, COIL_POS).hasJob() && !master(helper, coil2).hasJob(),
                "Both parallel jobs must be done");
        helper.assertTrue(ItemUtil.getStack(master(helper, COIL_POS).input, 0).isEmpty(), "All input must be consumed");
        helper.succeed();
    }

    // 5. Bank full enters paused: full, consumes nothing while below the resume threshold, resumes at the threshold,
    // and pauses mid-job without loss when filled again.
    public static void bankFullPauseAndResume(GameTestHelper helper) {
        buildMinimal(helper);
        int capacity = MercuryFluxBatteryBlockEntity.CAPACITY;
        helper.assertTrue(insertBank(helper, CAP_POS, capacity) == capacity, "Test setup must fill the bank");
        setInput(helper, COIL_POS, ItemRegistry.MERCURY_SHARD.get(), 2);
        tickCoils(helper, 5, COIL_POS);
        ExcitationCoilBlockEntity coil = master(helper, COIL_POS);
        int threshold = (int) CatalysationConstants.resumeFreeFlux(capacity);
        helper.assertTrue(threshold == 25_000, "Single battery resume threshold must be 5% = 25,000, got " + threshold);
        helper.assertTrue(coil.isPausedFull(), "A full bank must enter the paused: full state");
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).getCount() == 2 && !coil.hasJob(),
                "A full bank must leave waiting input in the input slot and not start a job");
        helper.assertTrue(bankFlux(helper, CAP_POS) == capacity, "Full bank must stay at capacity");
        helper.assertTrue(!helper.getBlockState(COIL_POS).getValue(ExcitationCoilBlock.ACTIVE),
                "Paused full coil must not be active");
        helper.assertTrue(blockerKey(coil.computeBlocker(coil.getLastScan()))
                        .equals("theurgy.apparatus.catalysation.blocked.bank_full"),
                "Paused full state must report the bank_full blocker");
        Component hudStatus = coil.hudStatus(coil.getLastScan());
        helper.assertTrue(translationKey(hudStatus).equals("theurgy.apparatus.catalysation.hud.status")
                        && hudStatus.getContents() instanceof TranslatableContents contents
                        && contents.getArgs().length > 0
                        && contents.getArgs()[0] instanceof Integer rate && rate == 0,
                "HUD status must read the paused state and show 0 flux/t, got " + hudStatus);

        // Freeing less than the resume threshold keeps generation paused and consumes no input.
        helper.assertTrue(extractBank(helper, CAP_POS, threshold / 2) == threshold / 2, "Setup extract must succeed");
        tickCoils(helper, 10, COIL_POS);
        helper.assertTrue(coil.isPausedFull() && !coil.hasJob()
                        && ItemUtil.getStack(coil.input, 0).getCount() == 2,
                "Free space below the resume threshold must keep generation paused and input untouched");
        helper.assertTrue(bankFlux(helper, CAP_POS) == capacity - threshold / 2,
                "Paused machine must not add flux to the bank");

        // Free the rest up to the threshold: the job starts and only emits one tick's worth.
        helper.assertTrue(extractBank(helper, CAP_POS, threshold - threshold / 2) == threshold - threshold / 2,
                "Second extract must succeed");
        tickCoils(helper, 1, COIL_POS);
        helper.assertTrue(!coil.isPausedFull(), "Free space reaching the resume threshold must resume generation");
        helper.assertTrue(coil.hasJob() && coil.getJob().emittedFlux == 40,
                "Resumed coil must start and emit one tick, emitted="
                        + (coil.getJob() == null ? -1 : coil.getJob().emittedFlux));
        helper.assertTrue(helper.getBlockState(COIL_POS).getValue(ExcitationCoilBlock.ACTIVE),
                "Resumed coil must be active");

        // Filling the bank again pauses the in-flight job without losing its progress.
        int missing = (int) (capacity - bankFlux(helper, CAP_POS));
        helper.assertTrue(insertBank(helper, CAP_POS, missing) == missing, "Refill must succeed");
        tickCoils(helper, 10, COIL_POS);
        helper.assertTrue(coil.isPausedFull(), "A full bank must pause generation again");
        helper.assertTrue(coil.hasJob() && coil.getJob().emittedFlux == 40 && coil.getJob().remainingFlux() == 760,
                "Paused job must preserve its exact progress");
        helper.assertTrue(!helper.getBlockState(COIL_POS).getValue(ExcitationCoilBlock.ACTIVE),
                "Paused job must deactivate the coil");

        // Free the threshold again: progress resumes and finishes both shards, conserving all generated flux.
        helper.assertTrue(extractBank(helper, CAP_POS, threshold) == threshold, "Third extract must succeed");
        tickCoils(helper, 39, COIL_POS);
        helper.assertTrue(!coil.isPausedFull() && !coil.hasJob(), "Job must resume at the threshold and finish");
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).isEmpty(), "Consumed input must be empty");
        helper.assertTrue(bankFlux(helper, CAP_POS) == capacity - threshold + 1560,
                "Exact conservation after resume failed, bank=" + bankFlux(helper, CAP_POS));
        helper.succeed();
    }

    // 5b. Continuous 40/t drain toggles the full-bank pause state once and resumes exactly past the threshold;
    // a 400/t drain exceeding generation resumes once and keeps running.
    public static void fullBankDrainHysteresis(GameTestHelper helper) {
        buildMinimal(helper);
        int capacity = MercuryFluxBatteryBlockEntity.CAPACITY;
        int threshold = (int) CatalysationConstants.resumeFreeFlux(capacity);
        helper.assertTrue(insertBank(helper, CAP_POS, capacity) == capacity, "Test setup must fill the bank");
        setInput(helper, COIL_POS, ItemRegistry.MERCURY_SHARD.get(), 64);
        tickCoils(helper, 5, COIL_POS);
        ExcitationCoilBlockEntity coil = master(helper, COIL_POS);
        helper.assertTrue(coil.isPausedFull(), "Full bank must start paused");

        int drainPerTick = 40;
        int expectedResumeTick = threshold / drainPerTick;
        int transitions = 0;
        int activeTransitions = 0;
        int resumeTick = -1;
        boolean previousPaused = coil.isPausedFull();
        boolean previousActive = helper.getBlockState(COIL_POS).getValue(ExcitationCoilBlock.ACTIVE);
        int ticks = expectedResumeTick + 75;
        for (int tick = 1; tick <= ticks; tick++) {
            helper.assertTrue(extractBank(helper, CAP_POS, drainPerTick) == drainPerTick,
                    "Continuous drain must succeed at tick " + tick);
            tickCoilsOnce(helper, COIL_POS);
            boolean paused = coil.isPausedFull();
            boolean active = helper.getBlockState(COIL_POS).getValue(ExcitationCoilBlock.ACTIVE);
            if (paused != previousPaused) {
                transitions++;
            }
            if (active != previousActive) {
                activeTransitions++;
            }
            if (!paused && resumeTick < 0) {
                resumeTick = tick;
            }
            previousPaused = paused;
            previousActive = active;
        }
        helper.assertTrue(transitions == 1 && activeTransitions == 1,
                "Continuous 40/t drain must toggle paused and ACTIVE once, got paused=" + transitions
                        + ", active=" + activeTransitions);
        helper.assertTrue(resumeTick >= expectedResumeTick && resumeTick <= expectedResumeTick + 1,
                "Resume must happen at the threshold tick " + expectedResumeTick + ", got " + resumeTick);
        helper.assertTrue(!coil.isPausedFull() && coil.hasJob() && coil.getJob().emittedFlux > 0,
                "Drained bank past threshold must resume generation");
        helper.assertTrue(helper.getBlockState(COIL_POS).getValue(ExcitationCoilBlock.ACTIVE),
                "Resumed coil must be active");
        helper.assertTrue(blockerKey(coil.computeBlocker(coil.getLastScan())).isEmpty(),
                "No bank_full blocker after resume");

        // High drain exceeding generation: resumes once past the threshold, then keeps running.
        BlockPos highCoilPos = new BlockPos(6, 1, 6);
        BlockPos highCapPos = new BlockPos(7, 1, 6);
        helper.setBlock(highCoilPos, BlockRegistry.EXCITATION_COIL.get().defaultBlockState()
                .setValue(ExcitationCoilBlock.FACING, Direction.NORTH));
        helper.setBlock(highCapPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, highCoilPos);
        helper.assertTrue(insertBank(helper, highCapPos, capacity) == capacity, "Second rig must be full");
        setInput(helper, highCoilPos, ItemRegistry.MERCURY_SHARD.get(), 64);
        tickCoils(helper, 5, highCoilPos);
        ExcitationCoilBlockEntity highCoil = master(helper, highCoilPos);
        helper.assertTrue(highCoil.isPausedFull(), "Second rig must start paused");
        int highTransitions = 0;
        boolean highPreviousPaused = highCoil.isPausedFull();
        int highResumeTick = -1;
        for (int tick = 1; tick <= 300; tick++) {
            helper.assertTrue(extractBank(helper, highCapPos, 400) == 400,
                    "High drain must succeed at tick " + tick);
            tickCoilsOnce(helper, highCoilPos);
            boolean paused = highCoil.isPausedFull();
            if (paused != highPreviousPaused) {
                highTransitions++;
            }
            if (!paused && highResumeTick < 0) {
                highResumeTick = tick;
            }
            highPreviousPaused = paused;
        }
        helper.assertTrue(highTransitions == 1 && highResumeTick > 0
                        && highResumeTick <= threshold / 400 + 1,
                "400/t drain must resume at the threshold and then keep running, transitions=" + highTransitions
                        + ", resumeTick=" + highResumeTick);
        helper.assertTrue(!highCoil.isPausedFull() && highCoil.hasJob(),
                "Drain exceeding generation must keep the machine running");
        helper.succeed();
    }

    // 5c. Several banks pause only when all are full and a small drained bank resumes on its own threshold
    // even while a larger bank stays full (aggregate threshold not yet reached).
    public static void fullBankMultiBankNonStarvation(GameTestHelper helper) {
        BlockPos coilPos = new BlockPos(1, 1, 1);
        BlockPos smallCap = new BlockPos(2, 1, 1);
        BlockPos pipe = new BlockPos(2, 1, 2);
        BlockPos bigCap0 = new BlockPos(2, 1, 3);
        BlockPos bigCap1 = new BlockPos(3, 1, 3);
        BlockPos bigCap2 = new BlockPos(4, 1, 3);
        helper.setBlock(coilPos, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(smallCap, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(pipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(bigCap0, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(bigCap1, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(bigCap2, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, coilPos);
        ExcitationCoilBlockEntity coil = coil(helper, coilPos);
        helper.assertTrue(coil.evaluate(coil.getLastScan()).valid(),
                "Separate small and large banks must form a valid machine");
        MercuryFluxBatteryBank smallBank = MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(smallCap));
        MercuryFluxBatteryBank bigBank = MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(bigCap0));
        helper.assertTrue(smallBank != null && smallBank.getBlockCount() == 1,
                "Small bank must contain one battery");
        helper.assertTrue(bigBank != null && bigBank.getBlockCount() == 3,
                "Large bank must contain three batteries");

        MercuryFluxBatteryFill.fill(helper, smallCap);
        MercuryFluxBatteryFill.fill(helper, bigCap0);
        setInput(helper, coilPos, ItemRegistry.MERCURY_SHARD.get(), 64);
        tickCoils(helper, 5, coilPos);
        helper.assertTrue(coil.isPausedFull(), "All banks full must pause generation");

        long smallThreshold = CatalysationConstants.resumeFreeFlux(smallBank.getCapacityAsLong());
        long bigThreshold = CatalysationConstants.resumeFreeFlux(bigBank.getCapacityAsLong());
        long aggregateThreshold = CatalysationConstants.resumeFreeFlux(
                smallBank.getCapacityAsLong() + bigBank.getCapacityAsLong());
        helper.assertTrue(smallThreshold == 25_000 && bigThreshold == 75_000 && aggregateThreshold == 100_000,
                "Multi-bank thresholds must scale with each bank and aggregate capacity");

        // Drain both banks below their own thresholds and below the aggregate threshold: must stay paused.
        helper.assertTrue(extractBank(helper, smallCap, 10_000) == 10_000, "Small bank extract must succeed");
        helper.assertTrue(extractBank(helper, bigCap0, 20_000) == 20_000, "Large bank extract must succeed");
        tickCoils(helper, 5, coilPos);
        helper.assertTrue(coil.isPausedFull() && !coil.hasJob(),
                "Free space below every threshold must keep generation paused");
        helper.assertTrue(bankFlux(helper, smallCap) == MercuryFluxBatteryBlockEntity.CAPACITY - 10_000
                        && bankFlux(helper, bigCap0) == bigBank.getCapacityAsLong() - 20_000,
                "Paused multi-bank machine must not generate flux");

        // Drain only the small bank past its own threshold while the big bank is still full:
        // aggregate threshold is not reached, but the small bank must not starve.
        helper.assertTrue(extractBank(helper, smallCap, (int) (smallThreshold - 10_000))
                        == smallThreshold - 10_000, "Small bank threshold extract must succeed");
        long aggregateFreeBefore = (smallBank.getCapacityAsLong() - smallBank.getAmountAsLong())
                + (bigBank.getCapacityAsLong() - bigBank.getAmountAsLong());
        helper.assertTrue(aggregateFreeBefore < aggregateThreshold,
                "Aggregate free space must still be below the aggregate threshold");
        tickCoils(helper, 1, coilPos);
        helper.assertTrue(!coil.isPausedFull(), "Small bank passing its own threshold must resume generation");
        helper.assertTrue(coil.hasJob() && helper.getBlockState(coilPos).getValue(ExcitationCoilBlock.ACTIVE),
                "Resumed multi-bank machine must start and activate the coil");
        helper.succeed();
    }

    // 5d. Save/load preserves the paused: full state and stays paused below the threshold without flicker.
    public static void fullBankPauseSaveLoad(GameTestHelper helper) {
        buildMinimal(helper);
        int capacity = MercuryFluxBatteryBlockEntity.CAPACITY;
        int threshold = (int) CatalysationConstants.resumeFreeFlux(capacity);
        helper.assertTrue(insertBank(helper, CAP_POS, capacity) == capacity, "Test setup must fill the bank");
        setInput(helper, COIL_POS, ItemRegistry.MERCURY_SHARD.get(), 2);
        tickCoils(helper, 5, COIL_POS);
        ExcitationCoilBlockEntity coil = master(helper, COIL_POS);
        helper.assertTrue(coil.isPausedFull(), "Full bank must start paused");
        helper.assertTrue(extractBank(helper, CAP_POS, threshold / 2) == threshold / 2,
                "Setup extract must succeed");
        tickCoils(helper, 1, COIL_POS);
        helper.assertTrue(coil.isPausedFull(), "Still below threshold must remain paused before save");

        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = coil.saveWithoutMetadata(registries);
        var detached = new ExcitationCoilBlockEntity(coil.getBlockPos(), coil.getBlockState());
        detached.setLevel(helper.getLevel());
        detached.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
        helper.assertTrue(detached.isPausedFull(), "Save/load must preserve the paused: full state");
        helper.assertTrue(ItemUtil.getStack(detached.input, 0).getCount() == 2,
                "Save/load must preserve waiting input");

        // Simulate a reload of the live coil: below the threshold it must stay paused, consume nothing and stay
        // inactive (no full -> running -> full flicker after load).
        coil.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
        long bankBefore = bankFlux(helper, CAP_POS);
        tickCoils(helper, 10, COIL_POS);
        helper.assertTrue(coil.isPausedFull() && !coil.hasJob(),
                "Reloaded paused state must stay paused below the threshold");
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).getCount() == 2,
                "Reloaded paused machine must not consume input");
        helper.assertTrue(bankFlux(helper, CAP_POS) == bankBefore,
                "Reloaded paused machine must not generate flux");
        helper.assertTrue(!helper.getBlockState(COIL_POS).getValue(ExcitationCoilBlock.ACTIVE),
                "Reloaded paused machine must stay inactive");

        // Draining to the threshold after reload resumes deterministically.
        helper.assertTrue(extractBank(helper, CAP_POS, threshold - threshold / 2) == threshold - threshold / 2,
                "Resume extract must succeed");
        tickCoils(helper, 1, COIL_POS);
        helper.assertTrue(!coil.isPausedFull() && coil.hasJob()
                        && helper.getBlockState(COIL_POS).getValue(ExcitationCoilBlock.ACTIVE),
                "Reloaded paused machine must resume once the threshold is reached");

        // Old data without the pause field loads safely as not paused.
        var legacy = new ExcitationCoilBlockEntity(coil.getBlockPos(), coil.getBlockState());
        legacy.setLevel(helper.getLevel());
        legacy.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, new CompoundTag()));
        helper.assertTrue(!legacy.isPausedFull(), "Empty old data must load as not paused");
        helper.succeed();
    }

    // 6. Several separate banks in one network fill fairly; a full bank's share goes to the others.
    public static void twoBanksFillFairly(GameTestHelper helper) {
        BlockPos capA = new BlockPos(2, 1, 1);
        BlockPos capB = new BlockPos(2, 1, 3);
        BlockPos pipe = new BlockPos(2, 1, 2);
        BlockPos coilPos = new BlockPos(1, 1, 1);
        helper.setBlock(coilPos, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(capA, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(pipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(capB, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, coilPos);
        ExcitationCoilBlockEntity coil = coil(helper, coilPos);
        helper.assertTrue(coil.evaluate(coil.getLastScan()).valid(),
                "Two separate banks joined by pipe and touching coil must be valid: " + coil.evaluate(coil.getLastScan()).problems());
        helper.assertTrue(MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(capA)).getBlockCount() == 1
                        && MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(capB)).getBlockCount() == 1,
                "Banks must stay separate");
        setInput(helper, coilPos, ItemRegistry.MERCURY_SHARD.get(), 1);
        tickCoils(helper, 1, coilPos);
        helper.assertTrue(bankFlux(helper, capA) == 20 && bankFlux(helper, capB) == 20,
                "One tick must split 40 flux equally (20/20), got " + bankFlux(helper, capA) + "/" + bankFlux(helper, capB));
        tickCoils(helper, 19, coilPos);
        helper.assertTrue(bankFlux(helper, capA) == 400 && bankFlux(helper, capB) == 400,
                "One shard must fill both banks equally (400/400), got " + bankFlux(helper, capA) + "/" + bankFlux(helper, capB));

        // Fill bank A completely: the next shard's flux must all go to bank B.
        MercuryFluxBatteryFill.fill(helper, capA);
        setInput(helper, coilPos, ItemRegistry.MERCURY_SHARD.get(), 1);
        long beforeB = bankFlux(helper, capB);
        tickCoils(helper, 1, coilPos);
        helper.assertTrue(bankFlux(helper, capA) == MercuryFluxBatteryBlockEntity.CAPACITY, "Full bank A must stay full");
        helper.assertTrue(bankFlux(helper, capB) == beforeB + 40,
                "Full bank A's share must be redistributed to bank B, got " + (bankFlux(helper, capB) - beforeB));
        helper.succeed();
    }

    // 7. Bank shared with another machine gives a clear diagnostics/HUD hint.
    public static void sharedBankHint(GameTestHelper helper) {
        BlockPos capA = new BlockPos(3, 1, 2);
        BlockPos capB = new BlockPos(4, 1, 2);
        BlockPos pipe = new BlockPos(5, 1, 2);
        BlockPos aludelPos = new BlockPos(6, 1, 2);
        helper.setBlock(COIL_POS, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(capA, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(capB, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(pipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(aludelPos, BlockRegistry.ALUDEL.get().defaultBlockState().setValue(AludelBlock.FACING, Direction.NORTH));
        rescan(helper, COIL_POS);
        ExcitationCoilBlockEntity coil = coil(helper, COIL_POS);
        ApparatusNetwork scan = coil.getLastScan();
        helper.assertTrue(scan != null && scan.hasMixedMachines(),
                "Day-adjacent Batteries must merge their networks and expose both machine types");
        var status = coil.evaluate(scan);
        helper.assertTrue(!status.valid(), "Shared bank network must be invalid");
        helper.assertTrue(!status.problems().isEmpty()
                        && translationKey(status.problems().getFirst()).equals("theurgy.apparatus.catalysation.diagnostic.shared_bank"),
                "Shared bank hint must be the first problem, got " + status.problems());
        ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(COIL_POS));
        helper.assertTrue(!hud.valid(), "HUD must show invalid network");
        helper.assertTrue(blockerKey(hud.blocker()).equals("theurgy.apparatus.catalysation.diagnostic.shared_bank"),
                "HUD must show the shared bank hint, got " + blockerKey(hud.blocker()));
        List<Component> diagnostics = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(COIL_POS));
        helper.assertTrue(hasKey(diagnostics, "theurgy.apparatus.catalysation.diagnostic.shared_bank"),
                "Diagnostics must show the shared bank hint");

        // Removing the extra battery un-merges the network and the catalysation machine is valid again.
        helper.setBlock(capB, Blocks.AIR);
        rescan(helper, COIL_POS);
        coil = coil(helper, COIL_POS);
        helper.assertTrue(coil.evaluate(coil.getLastScan()).valid(),
                "Removing the bridging battery must leave a valid single-machine network");
        helper.succeed();
    }

    // 8. Breaking coil after flux was delivered must not return the source item; breaking the last battery pauses.
    public static void breakPartsMidProcess(GameTestHelper helper) {
        buildMinimal(helper);
        setInput(helper, COIL_POS, ItemRegistry.MERCURY_SHARD.get(), 1);
        tickCoils(helper, 5, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 200, "Setup job must emit 200 flux");
        BlockPos absCoil = helper.absolutePos(COIL_POS);
        helper.getLevel().destroyBlock(absCoil, true, null);
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absCoil).inflate(2.0));
        int shards = 0;
        int coils = 0;
        for (ItemEntity item : items) {
            if (item.getItem().is(ItemRegistry.MERCURY_SHARD.get())) {
                shards += item.getItem().getCount();
            } else if (item.getItem().is(ItemRegistry.EXCITATION_COIL.get())) {
                coils += item.getItem().getCount();
            }
        }
        helper.assertTrue(shards == 0,
                "Broken coil whose job already delivered flux must not drop the source shard, got " + shards);
        helper.assertTrue(coils == 1, "Broken coil must drop itself once, got " + coils);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 200, "Bank keeps flux already delivered");

        // Breaking the last battery mid-job drops its share and pauses the job until a new battery is placed.
        BlockPos coil2 = new BlockPos(2, 1, 10);
        BlockPos cap2 = new BlockPos(3, 1, 10);
        helper.setBlock(coil2, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(cap2, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, coil2);
        setInput(helper, coil2, ItemRegistry.MERCURY_SHARD.get(), 1);
        tickCoils(helper, 5, coil2);
        helper.assertTrue(bankFlux(helper, cap2) == 200, "Second job must emit 200 flux before battery breaks");
        BlockPos absCap = helper.absolutePos(cap2);
        helper.getLevel().destroyBlock(absCap, true, null);
        ExcitationCoilBlockEntity secondCoil = master(helper, coil2);
        helper.assertTrue(secondCoil.hasJob() && secondCoil.getJob().emittedFlux == 200,
                "Job must pause with progress after the last battery is broken");
        tickCoils(helper, 5, coil2);
        helper.assertTrue(secondCoil.hasJob() && secondCoil.getJob().emittedFlux == 200,
                "Paused job must not progress without a battery");
        int droppedShare = -1;
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absCap).inflate(2.0))) {
            if (item.getItem().is(ItemRegistry.MERCURY_FLUX_BATTERY.get())) {
                droppedShare = item.getItem().getOrDefault(DataComponentRegistry.MERCURY_FLUX_STORAGE.get(), -1);
            }
        }
        helper.assertTrue(droppedShare == 200, "Broken battery must drop its 200 flux share, got " + droppedShare);
        helper.setBlock(cap2, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, coil2);
        tickCoils(helper, 20, coil2);
        helper.assertTrue(!secondCoil.hasJob(), "Job must resume and finish after a new battery is placed");
        helper.assertTrue(bankFlux(helper, cap2) == 600,
                "New battery must receive the remaining 600 flux, got " + bankFlux(helper, cap2));
        helper.succeed();
    }

    /**
     * A job whose flux has all been returned on break only returns its source item while nothing was delivered yet.
     * This also covers restored save data with zero delivered flux and ground jobs (with and without delivered flux).
     */
    public static void breakBeforeAnyFluxReturnsSourceItem(GameTestHelper helper) {
        buildMinimal(helper);
        loadJob(helper, COIL_POS, false, 0);
        assertBreakDropsOnlyCoilAndShards(helper, COIL_POS, 1,
                "plain job with zero emitted flux must return its source item");

        BlockPos groundCoil = new BlockPos(2, 1, 6);
        BlockPos groundCap = new BlockPos(3, 1, 6);
        helper.setBlock(groundCoil, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(groundCap, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, groundCoil);
        loadJob(helper, groundCoil, true, 0);
        assertBreakDropsOnlyCoilAndShards(helper, groundCoil, 1,
                "ground job with zero emitted flux must return its source item once");

        BlockPos deliveredGroundCoil = new BlockPos(2, 1, 10);
        BlockPos deliveredGroundCap = new BlockPos(3, 1, 10);
        helper.setBlock(deliveredGroundCoil, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(deliveredGroundCap, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, deliveredGroundCoil);
        loadJob(helper, deliveredGroundCoil, true, 1);
        assertBreakDropsOnlyCoilAndShards(helper, deliveredGroundCoil, 0,
                "ground job with any delivered flux must not return its source item");
        helper.succeed();
    }

    private static void loadJob(GameTestHelper helper, BlockPos coilPos, boolean ground, int emittedFlux) {
        ExcitationCoilBlockEntity coil = coil(helper, coilPos);
        var registries = helper.getLevel().registryAccess();
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        CatalysationJob job = new CatalysationJob(
                new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1),
                ground ? CatalysationConstants.groundTotalFlux(800) : 800,
                emittedFlux,
                CatalysationConstants.BASE_RATE_MULTIPLIER * 20,
                ground
        );
        output.store("job", CatalysationJob.CODEC, job);
        coil.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
        helper.assertTrue(coil.hasJob() && coil.getJob().emittedFlux == emittedFlux,
                "Test setup must restore a job with emittedFlux=" + emittedFlux);
    }

    private static void assertBreakDropsOnlyCoilAndShards(GameTestHelper helper, BlockPos coilPos, int expectedShards,
                                                         String message) {
        BlockPos absCoil = helper.absolutePos(coilPos);
        helper.getLevel().destroyBlock(absCoil, true, null);
        int shards = 0;
        int coils = 0;
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absCoil).inflate(2.0))) {
            if (item.getItem().is(ItemRegistry.MERCURY_SHARD.get())) {
                shards += item.getItem().getCount();
            } else if (item.getItem().is(ItemRegistry.EXCITATION_COIL.get())) {
                coils += item.getItem().getCount();
            }
        }
        helper.assertTrue(shards == expectedShards, message + ", got " + shards + " shard(s)");
        helper.assertTrue(coils == 1, message + ", coil must drop once, got " + coils);
    }

    // 9. Disabled Batteries: one disabled member keeps working, all disabled pauses without loss.
    public static void disabledBatteriesPauseWithoutLoss(GameTestHelper helper) {
        BlockPos capB = new BlockPos(4, 1, 2);
        helper.setBlock(COIL_POS, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(CAP_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(capB, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, COIL_POS);
        setInput(helper, COIL_POS, ItemRegistry.MERCURY_SHARD.get(), 1);
        tickCoils(helper, 5, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 200, "Setup job must emit 200 flux");

        // Disable the battery touching the coil with redstone: the other bank member stays enabled and keeps the bank usable.
        BlockPos redstoneA = new BlockPos(3, 1, 3);
        BlockPos redstoneB = new BlockPos(4, 1, 3);
        helper.setBlock(redstoneA, Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(CAP_POS, BlockStateProperties.ENABLED, false);
        tickCoils(helper, 5, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 400,
                "Enabled member must keep the bank usable despite a disabled battery, got " + bankFlux(helper, CAP_POS));

        // Disable both members: the bank is unavailable and the job pauses without losing progress.
        helper.setBlock(redstoneB, Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(capB, BlockStateProperties.ENABLED, false);
        tickCoils(helper, 5, COIL_POS);
        ExcitationCoilBlockEntity coil = master(helper, COIL_POS);
        helper.assertTrue(coil.hasJob() && coil.getJob().emittedFlux == 400,
                "All-disabled bank must pause generation without losing progress, emitted="
                        + (coil.getJob() == null ? -1 : coil.getJob().emittedFlux));
        long pausedFlux = bankFlux(helper, CAP_POS);
        tickCoils(helper, 5, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == pausedFlux && coil.getJob().emittedFlux == 400,
                "Paused job must not change while all Batteries are disabled");

        // Re-enable one member: the job resumes and completes exactly.
        helper.setBlock(redstoneA, Blocks.AIR);
        helper.assertBlockProperty(CAP_POS, BlockStateProperties.ENABLED, true);
        tickCoils(helper, 20, COIL_POS);
        helper.assertTrue(!coil.hasJob(), "Job must finish after re-enabling a battery");
        helper.assertTrue(bankFlux(helper, CAP_POS) == 800,
                "Exactly 800 flux must be generated in total, got " + bankFlux(helper, CAP_POS));
        helper.succeed();
    }

    // 10. Save/load mid-job preserves input, job progress and loaded visual.
    public static void saveLoadMidJob(GameTestHelper helper) {
        buildMinimal(helper);
        setInput(helper, COIL_POS, ItemRegistry.MERCURY_SHARD.get(), 2);
        tickCoils(helper, 5, COIL_POS);
        ExcitationCoilBlockEntity coil = master(helper, COIL_POS);
        helper.assertTrue(coil.hasJob() && coil.getJob().emittedFlux == 200, "Setup job must have 200 flux emitted");
        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = coil.saveWithoutMetadata(registries);
        var detached = new ExcitationCoilBlockEntity(coil.getBlockPos(), coil.getBlockState());
        detached.setLevel(helper.getLevel());
        detached.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
        helper.assertTrue(detached.hasJob(), "Save/load must keep the in-flight job");
        helper.assertTrue(detached.getJob().emittedFlux == 200 && detached.getJob().totalFlux == 800
                        && detached.getJob().fluxPerTick == 40 && !detached.getJob().ground,
                "Save/load must preserve exact job vocabulary");
        helper.assertTrue(detached.getJob().ingredient.is(ItemRegistry.MERCURY_SHARD.get()),
                "Save/load must preserve the source ingredient");
        helper.assertTrue(ItemUtil.getStack(detached.input, 0).getCount() == 1,
                "Save/load must preserve remaining waiting input");
        helper.assertTrue(detached.isLoadedVisual(), "A loaded coil with job/input must show the shard after load");

        // Empty/old data loads safely with no job and empty input.
        var legacy = new ExcitationCoilBlockEntity(coil.getBlockPos(), coil.getBlockState());
        legacy.setLevel(helper.getLevel());
        legacy.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, new CompoundTag()));
        helper.assertTrue(!legacy.hasJob() && ItemUtil.getStack(legacy.input, 0).isEmpty(),
                "Empty old data must load with no job and empty input");
        helper.succeed();
    }

    // 11. Hand, hopper and logistics item input, retrieval and rejection.
    public static void hopperAndHandInput(GameTestHelper helper) {
        buildMinimal(helper);
        ExcitationCoilBlockEntity coil = coil(helper, COIL_POS);
        BlockState state = helper.getBlockState(COIL_POS);
        var capability = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER,
                helper.absolutePos(COIL_POS), state, coil, null);
        helper.assertTrue(capability != null, "Excitation coil must expose an item handler capability");
        try (var tx = Transaction.openRoot()) {
            ItemStack remainder = ItemUtil.insertItemReturnRemaining(capability, 0,
                    new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 2), false, tx);
            helper.assertTrue(remainder.isEmpty(), "Item capability must accept mercury shards");
            tx.commit();
        }
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).getCount() == 2, "Capability insert must fill master input");
        try (var tx = Transaction.openRoot()) {
            ItemStack remainder = ItemUtil.insertItemReturnRemaining(capability, 0, new ItemStack(Items.STONE, 1), false, tx);
            helper.assertTrue(remainder.getCount() == 1, "Item capability must reject non-catalysable items");
        }
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).getCount() == 2, "Rejected item must not change input");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos abs = helper.absolutePos(COIL_POS);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.SOUTH, abs, false);
        coil.input.set(0, ItemResource.EMPTY, 0);
        ItemStack heldCrystal = new ItemStack(ItemRegistry.MERCURY_CRYSTAL.get(), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, heldCrystal);
        state.useItemOn(heldCrystal, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).is(ItemRegistry.MERCURY_CRYSTAL.get())
                        && ItemUtil.getStack(coil.input, 0).getCount() == 1,
                "Right-click with a valid mercury crystal must insert it");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "Inserted crystal must leave the hand");

        ItemStack stone = new ItemStack(Items.STONE, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, stone);
        state.useItemOn(stone, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(player.getMainHandItem().is(Items.STONE), "Unknown item must stay in hand");
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).is(ItemRegistry.MERCURY_CRYSTAL.get()),
                "Unknown item must not alter input");

        // Front face with empty hand retrieves waiting input.
        BlockHitResult front = new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        state.useWithoutItem(helper.getLevel(), player, front);
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).isEmpty(), "Front empty-hand click must retrieve waiting input");
        helper.assertTrue(player.getInventory().countItem(ItemRegistry.MERCURY_CRYSTAL.get()) == 1,
                "Player must receive the waiting crystal");

        // Second coil is a non-master: its item capability forwards into the master's input.
        BlockPos coil2 = new BlockPos(3, 1, 3);
        helper.setBlock(coil2, BlockRegistry.EXCITATION_COIL.get());
        rescan(helper, COIL_POS, coil2);
        ExcitationCoilBlockEntity second = coil(helper, coil2);
        var secondCapability = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER,
                helper.absolutePos(coil2), helper.getBlockState(coil2), second, null);
        helper.assertTrue(secondCapability != null, "Non-master coil must expose an item handler capability");
        try (var tx = Transaction.openRoot()) {
            ItemStack remainder = ItemUtil.insertItemReturnRemaining(secondCapability, 0,
                    new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1), false, tx);
            helper.assertTrue(remainder.isEmpty(), "Non-master capability must accept shard");
            tx.commit();
        }
        helper.assertTrue(ItemUtil.getStack(master(helper, COIL_POS).input, 0).getCount() == 1,
                "Non-master capability must insert into master input");
        helper.assertTrue(ItemUtil.getStack(second.input, 0).isEmpty(), "Non-master own input must stay empty");
        helper.succeed();
    }

    // 12. Redstone pauses and resumes without loss.
    public static void redstonePausesAndResumes(GameTestHelper helper) {
        buildMinimal(helper);
        helper.setBlock(new BlockPos(1, 1, 2), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(1, () -> {
            helper.assertBlockProperty(COIL_POS, ExcitationCoilBlock.ENABLED, false);
            setInput(helper, COIL_POS, ItemRegistry.MERCURY_SHARD.get(), 1);
            tickCoils(helper, 5, COIL_POS);
            ExcitationCoilBlockEntity coil = master(helper, COIL_POS);
            helper.assertTrue(ItemUtil.getStack(coil.input, 0).getCount() == 1 && !coil.hasJob(),
                    "Redstone signal must leave waiting input and start no job");
            helper.assertTrue(bankFlux(helper, CAP_POS) == 0, "Redstone signal must pause generation");
            helper.setBlock(new BlockPos(1, 1, 2), Blocks.AIR);
            helper.runAfterDelay(1, () -> {
                helper.assertBlockProperty(COIL_POS, ExcitationCoilBlock.ENABLED, true);
                tickCoils(helper, 20, COIL_POS);
                helper.assertTrue(bankFlux(helper, CAP_POS) == 800,
                        "Removing redstone must resume and finish exactly 800 flux, got " + bankFlux(helper, CAP_POS));
                helper.succeed();
            });
        });
    }

    // 13. Preview layouts (minimal and full) form valid machines; HUD and diagnostics show runtime rows.
    public static void previewLayoutsAndHudDiagnostics(GameTestHelper helper) {
        // Minimal preview: coil and battery touching.
        BlockPos coilA = new BlockPos(1, 1, 1);
        BlockPos capA = new BlockPos(2, 1, 1);
        helper.setBlock(coilA, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(capA, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, coilA);
        ExcitationCoilBlockEntity minimal = coil(helper, coilA);
        helper.assertTrue(minimal.evaluate(minimal.getLastScan()).valid(),
                "Minimal preview layout must be valid: " + minimal.evaluate(minimal.getLastScan()).problems());

        // Full preview: coil-battery-pipe-grinder-pipe-coil-battery in one row.
        BlockPos c0 = new BlockPos(1, 1, 8);
        BlockPos c1 = new BlockPos(2, 1, 8);
        BlockPos pipe1 = new BlockPos(3, 1, 8);
        BlockPos grinder = new BlockPos(4, 1, 8);
        BlockPos pipe2 = new BlockPos(5, 1, 8);
        BlockPos c2 = new BlockPos(6, 1, 8);
        BlockPos c3 = new BlockPos(7, 1, 8);
        helper.setBlock(c0, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(c1, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(pipe1, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(grinder, BlockRegistry.GRINDER.get());
        helper.setBlock(pipe2, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(c2, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(c3, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        rescan(helper, c0, c2);
        ExcitationCoilBlockEntity full = coil(helper, c0);
        ApparatusNetwork fullScan = full.getLastScan();
        helper.assertTrue(full.evaluate(fullScan).valid(),
                "Full preview layout must be valid: " + full.evaluate(fullScan).problems());
        helper.assertTrue(fullScan.getPartsWithRole(ApparatusRole.EXCITATION_COIL).size() == 2
                        && fullScan.getPartsWithRole(ApparatusRole.MERCURY_FLUX_BATTERY).size() == 2
                        && fullScan.getPartsWithRole(ApparatusRole.GRINDER).size() == 1,
                "Full preview must contain two coils, two Batteries and one grinder");
        helper.assertTrue(MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(c1)).getBlockCount() == 1
                        && MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(c3)).getBlockCount() == 1,
                "Full preview must have two separate banks");

        // HUD and diagnostics on the minimal machine.
        setInput(helper, coilA, ItemRegistry.MERCURY_SHARD.get(), 1);
        tickCoils(helper, 2, coilA);
        ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(coilA));
        helper.assertTrue(hud.valid(), "HUD snapshot for valid machine must be valid");
        helper.assertTrue(hud.part().status().isPresent()
                        && translationKey(hud.part().status().get()).equals("theurgy.apparatus.catalysation.hud.status"),
                "HUD must show the catalysation status row, got " + hud.part().status());
        helper.assertTrue(hud.progress() > 0.0F, "HUD must show job progress");
        List<Component> lines = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(coilA));
        helper.assertTrue(hasKey(lines, "theurgy.apparatus.catalysation.status.parts"), "Diagnostics must show parts row");
        helper.assertTrue(hasKey(lines, "theurgy.apparatus.catalysation.status.rate"), "Diagnostics must show output row");
        helper.assertTrue(hasKey(lines, "theurgy.apparatus.catalysation.hint.ground_bonus"),
                "Diagnostics must explain the grinder ground bonus");
        helper.succeed();
    }

    // 14. Geometry anchors are defined for all horizontal facings.
    public static void geometryAnchors(GameTestHelper helper) {
        for (Direction facing : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            Vec3 shard = ExcitationCoilGeometry.shardLocal(facing);
            Vec3 crystal = ExcitationCoilGeometry.crystalTipLocal(facing);
            helper.assertTrue(shard.distanceTo(crystal) > 0.3, "Shard and crystal anchors must differ for " + facing);
            helper.assertTrue(Double.isFinite(shard.x) && Double.isFinite(crystal.z), "Anchors must be finite");
        }
        var north = ExcitationCoilGeometry.crystalTipLocal(Direction.NORTH);
        var east = ExcitationCoilGeometry.crystalTipLocal(Direction.EAST);
        helper.assertTrue(Math.abs(north.x - 0.5) < 1e-6 && Math.abs(north.z - 0.5) < 1e-6, "North crystal anchor at block centre");
        helper.assertTrue(Math.abs(east.x - 0.5) < 1e-6 && Math.abs(east.z - 0.5) < 1e-6, "East crystal anchor at block centre");
        helper.succeed();
    }

    // 15. End-to-end: shard -> coil -> bank -> connector -> wire -> emitter -> engine pedestal.
    public static void endToEndToEnginePedestal(GameTestHelper helper) {
        BlockPos coilPos = new BlockPos(2, 1, 8);
        BlockPos capPos = new BlockPos(3, 1, 8);
        BlockPos connectorPos = new BlockPos(3, 2, 8);
        BlockPos emitterSupport = new BlockPos(8, 1, 8);
        BlockPos emitterPos = new BlockPos(8, 2, 8);
        BlockPos pedestalPos = new BlockPos(12, 1, 8);
        BlockPos receiverPos = new BlockPos(11, 1, 8);

        helper.setBlock(coilPos, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(capPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(emitterSupport, Blocks.STONE);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(pedestalPos, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        rescan(helper, coilPos);
        setInput(helper, coilPos, ItemRegistry.MERCURY_SHARD.get(), 1);

        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            connectWithWire(helper, connectorPos, emitterPos);
            var connector = helper.getBlockEntity(connectorPos, LogisticsMercuryFluxConnectorBlockEntity.class);
            helper.assertTrue(connector.leafNode().cachedSinkTargets().contains(helper.absolutePos(emitterPos)),
                    "Emitter must be a cached wire sink for the connector");
        });

        helper.succeedWhen(() -> {
            var pedestal = helper.getBlockEntity(pedestalPos, MercurialEnginePedestalBlockEntity.class);
            helper.assertTrue(pedestal.mercuryFlux.getAmountAsInt() > 0,
                    "Engine pedestal must receive flux via bank -> connector -> wire -> emitter -> receiver");
            var cap = helper.getBlockEntity(capPos, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(cap.getBankStoredFlux() >= 0, "Bank must remain readable");
        });
    }

    private static void connectWithWire(GameTestHelper helper, BlockPos from, BlockPos to) {
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.COPPER_WIRE.get(), 1));
        helper.useBlock(from, player, centeredHitResult(helper, from));
        helper.useBlock(to, player, centeredHitResult(helper, to));
    }

    private static BlockHitResult centeredHitResult(GameTestHelper helper, BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(pos)), Direction.UP, helper.absolutePos(pos), false);
    }

    /**
     * Small helper to fill a real battery bank to capacity in tests.
     */
    private static final class MercuryFluxBatteryFill {
        private static void fill(GameTestHelper helper, BlockPos pos) {
            MercuryFluxBatteryBank bank = MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(pos));
            if (bank == null) {
                helper.fail("No battery bank at " + pos);
            }
            //noinspection DataFlowIssue
            int missing = (int) Math.min(Integer.MAX_VALUE, bank.getCapacityAsLong() - bank.getAmountAsLong());
            if (missing > 0) {
                int inserted = insertBank(helper, pos, missing);
                helper.assertTrue(inserted == missing, "Could not fill bank at " + pos);
            }
        }
    }
}
