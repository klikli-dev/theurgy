// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterSelectedPoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterStatus;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBank;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterBlockEntity;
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
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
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
import net.minecraft.world.item.crafting.RecipeType;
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
 * Game tests for the Mercury Catalyst (catalysation) apparatus: standalone and piped excitation coils beaming to
 * mercury flux receivers, grinder support, pausing, conservation, previews, HUD/diagnostics and end-to-end transport.
 */
public final class ExcitationCoilGameTests {

    private static final BlockPos COIL_POS = new BlockPos(2, 1, 2);
    private static final BlockPos RECEIVER_POS = new BlockPos(4, 1, 2);
    private static final BlockPos CAP_POS = new BlockPos(5, 1, 2);

    private static final BlockPos GRINDER_COIL_POS = new BlockPos(2, 1, 6);
    private static final BlockPos GRINDER_RECEIVER_POS = new BlockPos(2, 1, 8);
    private static final BlockPos GRINDER_CAP_POS = new BlockPos(2, 1, 9);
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

    private static void flushReceiver(GameTestHelper helper, BlockPos receiverPos) {
        BlockPos absPos = helper.absolutePos(receiverPos);
        if (!(helper.getLevel().getBlockEntity(absPos) instanceof MercuryFluxReceiverBlockEntity receiver)) {
            return;
        }
        if (!receiver.isEnabledByRedstone() || !receiver.isConnected()) {
            return;
        }
        int stored = receiver.fluxHandler.getAmountAsInt();
        if (stored <= 0) {
            return;
        }
        BlockPos machinePos = receiver.attachedPos();
        var target = helper.getLevel().getCapability(
                CapabilityRegistry.MERCURY_FLUX_HANDLER,
                machinePos,
                helper.getLevel().getBlockState(machinePos),
                null,
                receiver.machineSide()
        );
        if (target == null) {
            return;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = receiver.fluxHandler.extract(Math.min(stored, MercuryFluxReceiverBlockEntity.FLUX_PER_PUSH), tx);
            if (extracted > 0) {
                int inserted = target.insert(extracted, tx);
                int remainder = extracted - inserted;
                if (remainder > 0) {
                    receiver.fluxHandler.insert(remainder, tx);
                }
                if (inserted > 0) {
                    tx.commit();
                }
            }
        }
    }

    private static void tickCoils(GameTestHelper helper, int ticks, BlockPos[] receivers, BlockPos... positions) {
        for (int i = 0; i < ticks; i++) {
            tickCoilsOnce(helper, receivers, positions);
        }
    }

    private static void tickCoils(GameTestHelper helper, int ticks, BlockPos... positions) {
        tickCoils(helper, ticks, new BlockPos[]{RECEIVER_POS, GRINDER_RECEIVER_POS}, positions);
    }

    private static void tickCoilsOnce(GameTestHelper helper, BlockPos[] receivers, BlockPos... positions) {
        if (helper.getLevel().getBlockEntity(helper.absolutePos(ENGINE_POS)) instanceof MercurialEngineBlockEntity engine) {
            ApparatusControllerBlockEntity.tickServer(helper.getLevel(), engine.getBlockPos(), engine.getBlockState(), engine);
        }
        for (BlockPos pos : positions) {
            if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ExcitationCoilBlockEntity coil) {
                coil.tickServer();
            }
        }
        for (BlockPos receiverPos : receivers) {
            flushReceiver(helper, receiverPos);
        }
        MotionGroups.tick(helper.getLevel());
    }

    private static void tickCoilsOnce(GameTestHelper helper, BlockPos... positions) {
        tickCoilsOnce(helper, new BlockPos[]{RECEIVER_POS, GRINDER_RECEIVER_POS}, positions);
    }

    private static void buildMinimal(GameTestHelper helper) {
        helper.setBlock(COIL_POS, BlockRegistry.EXCITATION_COIL.get().defaultBlockState()
                .setValue(ExcitationCoilBlock.FACING, Direction.NORTH));
        helper.setBlock(CAP_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(RECEIVER_POS, BlockRegistry.MERCURY_FLUX_RECEIVER.get().defaultBlockState()
                .setValue(MercuryFluxReceiverBlock.FACING, Direction.WEST));
        rescan(helper, COIL_POS);
        coil(helper, COIL_POS).setBeamTarget(helper.absolutePos(RECEIVER_POS));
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
        helper.setBlock(GRINDER_RECEIVER_POS, BlockRegistry.MERCURY_FLUX_RECEIVER.get().defaultBlockState()
                .setValue(MercuryFluxReceiverBlock.FACING, Direction.NORTH));
        helper.setBlock(GRINDER_PIPE_POS, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(GRINDER_POS, BlockRegistry.GRINDER.get());
        helper.setBlock(ENGINE_PEDESTAL_POS, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get()
                .defaultBlockState().setValue(MercurialEnginePedestalBlock.FACING, Direction.EAST));
        helper.setBlock(ENGINE_POS, BlockRegistry.MERCURIAL_ENGINE.get());
        setEngineFlux(helper, ENGINE_PEDESTAL_POS, engineFlux);
        if (withBelt) {
            MotionTestSupport.clearBelts(helper);
            MotionTestSupport.connectHosts(helper, ENGINE_POS, GRINDER_POS);
        }
        rescan(helper, GRINDER_COIL_POS);
        coil(helper, GRINDER_COIL_POS).setBeamTarget(helper.absolutePos(GRINDER_RECEIVER_POS));
    }

    // 1. Standalone coil is valid without a battery; unlinked coil reports no_target; direct battery target reports needs_receiver.
    public static void minimalBuildAndMissingBattery(GameTestHelper helper) {
        helper.setBlock(COIL_POS, BlockRegistry.EXCITATION_COIL.get().defaultBlockState()
                .setValue(ExcitationCoilBlock.FACING, Direction.NORTH));
        rescan(helper, COIL_POS);
        ExcitationCoilBlockEntity coil = coil(helper, COIL_POS);
        ApparatusNetwork scan = coil.getLastScan();
        helper.assertTrue(scan != null && scan.isComplete(), "Standalone coil scan must be complete");
        helper.assertTrue(coil.evaluate(scan).valid(),
                "Standalone excitation coil must be valid without a battery: " + coil.evaluate(scan).problems());
        helper.assertTrue(scan.getPartsWithRole(ApparatusRole.EXCITATION_COIL).size() == 1,
                "Standalone machine must contain one excitation coil");

        BlockState coilState = helper.getBlockState(COIL_POS);
        helper.assertTrue(BlockRegistry.EXCITATION_COIL.get().getPipeAnchors(coilState, Direction.EAST).contains(PipeLane.CENTER)
                        && BlockRegistry.EXCITATION_COIL.get().getPipeAnchors(coilState, Direction.WEST).contains(PipeLane.CENTER)
                        && BlockRegistry.EXCITATION_COIL.get().getPipeAnchors(coilState, Direction.SOUTH).contains(PipeLane.CENTER)
                        && BlockRegistry.EXCITATION_COIL.get().getPipeAnchors(coilState, Direction.NORTH).isEmpty(),
                "Excitation coil must expose pipe sockets on east, west and south only");

        // Without a linked receiver, waiting input is untouched and no_target blocker is reported.
        setInput(helper, COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 1);
        tickCoils(helper, 10, COIL_POS);
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).getCount() == 1,
                "Unlinked coil must keep waiting input untouched");
        helper.assertTrue(!coil.hasJob(), "Unlinked coil must not start a job");
        helper.assertTrue(blockerKey(coil.computeBlocker(scan)).equals("theurgy.apparatus.catalysation.blocked.no_target"),
                "Unlinked coil must report no_target blocker, got " + blockerKey(coil.computeBlocker(scan)));

        // Targeting a battery directly (without a receiver) reports NEEDS_RECEIVER and does not start.
        helper.setBlock(CAP_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        coil.setBeamTarget(helper.absolutePos(CAP_POS));
        helper.assertTrue(coil.validateBeamTarget() == MercuryFluxTransporterStatus.NEEDS_RECEIVER,
                "Targeting a battery directly must report NEEDS_RECEIVER, got " + coil.validateBeamTarget());
        tickCoils(helper, 5, COIL_POS);
        helper.assertTrue(!coil.hasJob(), "Coil targeting a raw battery must not start a job");

        // Placing a receiver on the battery and linking to it allows generation and notifies the receiver.
        helper.setBlock(RECEIVER_POS, BlockRegistry.MERCURY_FLUX_RECEIVER.get().defaultBlockState()
                .setValue(MercuryFluxReceiverBlock.FACING, Direction.WEST));
        coil.setBeamTarget(helper.absolutePos(RECEIVER_POS));
        helper.assertTrue(coil.validateBeamTarget() == MercuryFluxTransporterStatus.ACTIVE,
                "Linked receiver must validate as ACTIVE, got " + coil.validateBeamTarget());
        tickCoils(helper, 1, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 40,
                "Linked coil must emit 40 flux through receiver into battery, got " + bankFlux(helper, CAP_POS));
        var receiver = helper.getBlockEntity(RECEIVER_POS, MercuryFluxReceiverBlockEntity.class);
        helper.assertTrue(helper.absolutePos(COIL_POS).equals(receiver.getReceivingSenderPos()),
                "Receiver must track the excitation coil as its receiving sender");
        helper.succeed();
    }

    // 2. Crude Mercury -> flux in the Excitation Coil (the entry point of the new mercury family).
    public static void crudeMercuryProducesFlux(GameTestHelper helper) {
        buildMinimal(helper);
        setInput(helper, COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 1);
        tickCoils(helper, 20, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 800,
                "One Crude Mercury must yield 800 flux in the Excitation Coil, got " + bankFlux(helper, CAP_POS));
        ExcitationCoilBlockEntity coil = master(helper, COIL_POS);
        helper.assertTrue(!coil.hasJob(), "Crude Mercury job must finish after 20 ticks");
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).isEmpty(), "Consumed Crude Mercury must be gone from input");
        helper.succeed();
    }

    // 3. Base rate 40/t, total 800 crude / 3200 refined / 12800 sublimated, conservation through receiver.
    public static void baseRateAndConservation(GameTestHelper helper) {
        buildMinimal(helper);
        setInput(helper, COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 1);
        tickCoils(helper, 19, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 19L * 40L,
                "19 ticks of a crude mercury job must emit 760 flux at 40/t, got " + bankFlux(helper, CAP_POS));
        tickCoils(helper, 1, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 800, "One crude mercury must yield exactly 800 flux, got " + bankFlux(helper, CAP_POS));
        ExcitationCoilBlockEntity coil = master(helper, COIL_POS);
        helper.assertTrue(!coil.hasJob(), "Job must finish after 20 ticks");
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).isEmpty(), "Consumed crude mercury must be gone from input");

        // Refined recipe: 3200 total, 80 ticks at 40/t.
        setInput(helper, COIL_POS, ItemRegistry.REFINED_MERCURY.get(), 1);
        tickCoils(helper, 79, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 800L + 79L * 40L,
                "79 ticks of a refined mercury job must add 3160 flux, got " + bankFlux(helper, CAP_POS));
        tickCoils(helper, 1, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 4000, "One refined mercury must yield exactly 3200 flux on top of 800");
        helper.assertTrue(!master(helper, COIL_POS).hasJob(), "Refined mercury job must finish after 80 ticks");

        // Sublimated recipe: 12800 total, 320 ticks at 40/t (also exercises larger job totals and progress).
        setInput(helper, COIL_POS, ItemRegistry.SUBLIMATED_MERCURY.get(), 1);
        tickCoils(helper, 319, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 4000L + 319L * 40L,
                "319 ticks of a sublimated mercury job must add 12760 flux, got " + bankFlux(helper, CAP_POS));
        tickCoils(helper, 1, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 16800, "One sublimated mercury must yield exactly 12800 flux on top of 4000");
        helper.assertTrue(!master(helper, COIL_POS).hasJob(), "Sublimated mercury job must finish after 320 ticks");
        helper.succeed();
    }

    // 3b. No crafting recipe may consume a legacy Mercury Shard or Mercury Crystal.
    public static void noCraftingRecipeNeedsLegacyMercury(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager().recipeMap().byType(RecipeType.CRAFTING);
        int checked = 0;
        for (var holder : recipes) {
            for (var ingredient : holder.value().placementInfo().ingredients()) {
                if (ingredient.isEmpty()) {
                    continue;
                }
                helper.assertTrue(!ingredient.test(new ItemStack(ItemRegistry.MERCURY_SHARD.get())),
                        "Crafting recipe " + holder.id().identifier() + " must not accept Mercury Shard");
                helper.assertTrue(!ingredient.test(new ItemStack(ItemRegistry.MERCURY_CRYSTAL.get())),
                        "Crafting recipe " + holder.id().identifier() + " must not accept Mercury Crystal");
            }
            checked++;
        }
        helper.assertTrue(checked > 0, "Expected crafting recipes to check");
        helper.succeed();
    }

    // 3. Grinder without motion does not block raw conversion; powered grinder grinds, raises rate and yields +25%.
    public static void grinderMotionRateAndBonus(GameTestHelper helper) {
        buildGrinderRig(helper, true, 0);
        setInput(helper, GRINDER_COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 1);
        GrinderBlockEntity grinder = helper.getBlockEntity(GRINDER_POS, GrinderBlockEntity.class);
        grinder.input.set(0, ItemResource.of(new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1)), 1);
        tickCoils(helper, 25, GRINDER_COIL_POS);
        helper.assertTrue(bankFlux(helper, GRINDER_CAP_POS) == 800,
                "Unpowered grinder must not block raw conversion, expected 800 flux, got " + bankFlux(helper, GRINDER_CAP_POS));
        helper.assertTrue(grinder.getGround().isEmpty(), "Unpowered grinder must not grind");
        helper.assertTrue(!grinder.isEmpty(), "Unpowered grinder input must stay waiting");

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
                "Ground crude mercury must yield +25% = 1000 flux, got " + coil.getJob().totalFlux);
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
                "Ground crude mercury must add exactly 1000 flux, got " + (bankFlux(helper, GRINDER_CAP_POS) - before));

        // Feeding multiple crude mercury into the excitation coil must grind continuously (not pre-grind everything and stop)
        // and keep the side shard visual continuously loaded without flickering between consecutive jobs.
        long beforeMulti = bankFlux(helper, GRINDER_CAP_POS);
        setInput(helper, GRINDER_COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 4);
        boolean sawLoaded = false;
        boolean flickeredOff = false;
        int jobsStarted = 0;
        boolean wasRunning = false;
        int grindingTicksWhileWaiting = 0;
        int waitingTicks = 0;
        for (int t = 0; t < 200; t++) {
            tickCoilsOnce(helper, GRINDER_COIL_POS);
            boolean hasJob = coil.hasJob();
            if (hasJob && !wasRunning) {
                jobsStarted++;
            }
            wasRunning = hasJob;
            helper.assertTrue(grinder.getGround().getCount() <= 1,
                    "Grinder must buffer at most 1 pre-ground crude mercury per coil, got " + grinder.getGround().getCount());
            boolean hasWaitingToGrind = !ItemUtil.getStack(coil.input, 0).isEmpty()
                    || !ItemUtil.getStack(grinder.input, 0).isEmpty();
            if (jobsStarted > 0 && hasWaitingToGrind) {
                waitingTicks++;
                if (grinder.getLoad() > 0) {
                    grindingTicksWhileWaiting++;
                }
            }
            boolean hasMoreWork = coil.hasJob() || !ItemUtil.getStack(coil.input, 0).isEmpty()
                    || !grinder.getGround().isEmpty() || !ItemUtil.getStack(grinder.input, 0).isEmpty();
            if (coil.isLoadedVisual()) {
                sawLoaded = true;
            } else if (sawLoaded && hasMoreWork) {
                flickeredOff = true;
            }
            if (!hasMoreWork) {
                break;
            }
        }
        helper.assertTrue(waitingTicks > 0 && grindingTicksWhileWaiting == waitingTicks,
                "Grinder paced to coil cadence must keep grinding continuously while crude mercury waits ("
                        + grindingTicksWhileWaiting + "/" + waitingTicks + " ticks active)");
        helper.assertTrue(jobsStarted == 4, "All 4 coil-fed crude mercury must run as ground jobs, got " + jobsStarted);
        helper.assertTrue(bankFlux(helper, GRINDER_CAP_POS) == beforeMulti + 4000,
                "4 coil-fed ground crude mercury must add 4000 flux, got " + (bankFlux(helper, GRINDER_CAP_POS) - beforeMulti));
        helper.assertTrue(sawLoaded && !flickeredOff,
                "Side shard visual must stay continuously loaded between consecutive jobs without flickering");
        helper.assertTrue(!coil.isLoadedVisual(),
                "Side shard visual must hide once the final job finishes and no next job will start");

        helper.assertTrue(CatalysationConstants.GROUND_YIELD_BONUS_PERCENT == 25, "Yield bonus contract");
        helper.assertTrue(StageSpeed.speedFactor(1) == 1.0
                        && Math.abs(StageSpeed.speedFactor(2) - 1.6) < 1e-9,
                "Grinder stage speed must use StageSpeed diminishing returns");
        helper.succeed();
    }

    // 4. More coils piped into one network share input and work in parallel.
    public static void parallelCoils(GameTestHelper helper) {
        BlockPos pipe = new BlockPos(3, 1, 2);
        BlockPos coil2 = new BlockPos(4, 1, 2);
        BlockPos receiverPos = new BlockPos(3, 1, 5);
        BlockPos capPos = new BlockPos(3, 1, 6);
        helper.setBlock(COIL_POS, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(pipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(coil2, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(capPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get().defaultBlockState()
                .setValue(MercuryFluxReceiverBlock.FACING, Direction.NORTH));
        rescan(helper, COIL_POS, coil2);
        coil(helper, COIL_POS).setBeamTarget(helper.absolutePos(receiverPos));
        coil(helper, coil2).setBeamTarget(helper.absolutePos(receiverPos));

        setInput(helper, COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 2);
        tickCoils(helper, 1, new BlockPos[]{receiverPos}, COIL_POS, coil2);
        helper.assertTrue(bankFlux(helper, capPos) == 80,
                "Two parallel coils must each emit 40 flux in the first tick, got " + bankFlux(helper, capPos));
        helper.assertTrue(coil(helper, COIL_POS).hasJob() && coil(helper, coil2).hasJob(),
                "Both coils must hold a job in parallel");
        tickCoils(helper, 19, new BlockPos[]{receiverPos}, COIL_POS, coil2);
        helper.assertTrue(bankFlux(helper, capPos) == 1600,
                "Two parallel coils must convert two crude mercury to 1600 flux in 20 ticks, got " + bankFlux(helper, capPos));
        helper.assertTrue(!coil(helper, COIL_POS).hasJob() && !coil(helper, coil2).hasJob(),
                "Both parallel jobs must be done");
        helper.assertTrue(ItemUtil.getStack(master(helper, COIL_POS).input, 0).isEmpty(), "All input must be consumed");
        helper.succeed();
    }

    // 5. Full battery + full receiver pauses generation without losing input or progress, and resumes once space opens.
    public static void bankFullPauseAndResume(GameTestHelper helper) {
        buildMinimal(helper);
        int capacity = MercuryFluxBatteryBlockEntity.CAPACITY;
        helper.assertTrue(insertBank(helper, CAP_POS, capacity) == capacity, "Test setup must fill the bank");
        var receiver = helper.getBlockEntity(RECEIVER_POS, MercuryFluxReceiverBlockEntity.class);
        receiver.fluxHandler.set(MercuryFluxReceiverBlockEntity.FLUX_CAPACITY);

        setInput(helper, COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 2);
        tickCoils(helper, 5, COIL_POS);
        ExcitationCoilBlockEntity coil = master(helper, COIL_POS);
        helper.assertTrue(coil.isPausedFull(), "A full receiver/battery must enter the paused full state");
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).getCount() == 2 && !coil.hasJob(),
                "A full target must leave waiting input in the input slot and not start a job");
        helper.assertTrue(!helper.getBlockState(COIL_POS).getValue(ExcitationCoilBlock.ACTIVE),
                "Paused full coil must not be active");
        helper.assertTrue(blockerKey(coil.computeBlocker(coil.getLastScan()))
                        .equals("theurgy.apparatus.catalysation.blocked.bank_full"),
                "Paused full state must report the bank_full blocker");

        // Free space in the battery: receiver flushes and coil resumes cleanly.
        helper.assertTrue(extractBank(helper, CAP_POS, 2000) == 2000, "Setup extract must succeed");
        flushReceiver(helper, RECEIVER_POS);
        tickCoils(helper, 1, COIL_POS);
        helper.assertTrue(!coil.isPausedFull(), "Free space must resume generation");
        helper.assertTrue(coil.hasJob() && coil.getJob().emittedFlux == 40,
                "Resumed coil must start and emit one tick");
        helper.assertTrue(helper.getBlockState(COIL_POS).getValue(ExcitationCoilBlock.ACTIVE),
                "Resumed coil must be active");

        // Filling battery and receiver again pauses the in-flight job without losing its progress.
        int missing = (int) (capacity - bankFlux(helper, CAP_POS));
        helper.assertTrue(insertBank(helper, CAP_POS, missing) == missing, "Refill must succeed");
        receiver.fluxHandler.set(MercuryFluxReceiverBlockEntity.FLUX_CAPACITY);
        tickCoils(helper, 5, COIL_POS);
        helper.assertTrue(coil.isPausedFull(), "Full receiver/battery must pause generation again");
        helper.assertTrue(coil.hasJob() && coil.getJob().emittedFlux == 40 && coil.getJob().remainingFlux() == 760,
                "Paused job must preserve its exact progress");
        helper.assertTrue(!helper.getBlockState(COIL_POS).getValue(ExcitationCoilBlock.ACTIVE),
                "Paused job must deactivate the coil");

        // Free space again: finishes both crude mercury cleanly.
        helper.assertTrue(extractBank(helper, CAP_POS, 3000) == 3000, "Second extract must succeed");
        flushReceiver(helper, RECEIVER_POS);
        tickCoils(helper, 39, COIL_POS);
        helper.assertTrue(!coil.isPausedFull() && !coil.hasJob(), "Job must resume and finish");
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).isEmpty(), "Consumed input must be empty");
        helper.assertTrue(bankFlux(helper, CAP_POS) == capacity - 3000 + MercuryFluxReceiverBlockEntity.FLUX_CAPACITY + 1560,
                "Exact conservation after resume failed, bank=" + bankFlux(helper, CAP_POS));
        helper.succeed();
    }

    // 8. Breaking coil after flux was delivered must not return the source item; breaking receiver pauses without loss.
    public static void breakPartsMidProcess(GameTestHelper helper) {
        buildMinimal(helper);
        setInput(helper, COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 1);
        tickCoils(helper, 5, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 200, "Setup job must emit 200 flux");
        BlockPos absCoil = helper.absolutePos(COIL_POS);
        helper.getLevel().destroyBlock(absCoil, true, null);
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absCoil).inflate(2.0));
        int shards = 0;
        int coils = 0;
        for (ItemEntity item : items) {
            if (item.getItem().is(ItemRegistry.CRUDE_MERCURY.get())) {
                shards += item.getItem().getCount();
            } else if (item.getItem().is(ItemRegistry.EXCITATION_COIL.get())) {
                coils += item.getItem().getCount();
            }
        }
        helper.assertTrue(shards == 0,
                "Broken coil whose job already delivered flux must not drop the source crude mercury, got " + shards);
        helper.assertTrue(coils == 1, "Broken coil must drop itself once, got " + coils);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 200, "Bank keeps flux already delivered");

        // Breaking the receiver mid-job pauses the job until a receiver is placed back.
        BlockPos coil2 = new BlockPos(2, 1, 10);
        BlockPos rec2 = new BlockPos(4, 1, 10);
        BlockPos cap2 = new BlockPos(5, 1, 10);
        helper.setBlock(coil2, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(cap2, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(rec2, BlockRegistry.MERCURY_FLUX_RECEIVER.get().defaultBlockState()
                .setValue(MercuryFluxReceiverBlock.FACING, Direction.WEST));
        rescan(helper, coil2);
        coil(helper, coil2).setBeamTarget(helper.absolutePos(rec2));
        setInput(helper, coil2, ItemRegistry.CRUDE_MERCURY.get(), 1);
        tickCoils(helper, 5, new BlockPos[]{rec2}, coil2);
        helper.assertTrue(bankFlux(helper, cap2) == 200, "Second job must emit 200 flux before receiver breaks");

        helper.getLevel().destroyBlock(helper.absolutePos(rec2), true, null);
        ExcitationCoilBlockEntity secondCoil = master(helper, coil2);
        tickCoils(helper, 5, new BlockPos[]{rec2}, coil2);
        helper.assertTrue(secondCoil.hasJob() && secondCoil.getJob().emittedFlux == 200,
                "Paused job must not progress without a receiver");

        helper.setBlock(rec2, BlockRegistry.MERCURY_FLUX_RECEIVER.get().defaultBlockState()
                .setValue(MercuryFluxReceiverBlock.FACING, Direction.WEST));
        tickCoils(helper, 20, new BlockPos[]{rec2}, coil2);
        helper.assertTrue(!secondCoil.hasJob(), "Job must resume and finish after the receiver is replaced");
        helper.assertTrue(bankFlux(helper, cap2) == 800,
                "Battery must receive all 800 flux, got " + bankFlux(helper, cap2));
        helper.succeed();
    }

    public static void breakBeforeAnyFluxReturnsSourceItem(GameTestHelper helper) {
        buildMinimal(helper);
        loadJob(helper, COIL_POS, false, 0);
        assertBreakDropsOnlyCoilAndShards(helper, COIL_POS, 1,
                "plain job with zero emitted flux must return its source item");

        BlockPos groundCoil = new BlockPos(2, 1, 6);
        helper.setBlock(groundCoil, BlockRegistry.EXCITATION_COIL.get());
        rescan(helper, groundCoil);
        loadJob(helper, groundCoil, true, 0);
        assertBreakDropsOnlyCoilAndShards(helper, groundCoil, 1,
                "ground job with zero emitted flux must return its source item once");

        BlockPos deliveredGroundCoil = new BlockPos(2, 1, 10);
        helper.setBlock(deliveredGroundCoil, BlockRegistry.EXCITATION_COIL.get());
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
                new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1),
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
            if (item.getItem().is(ItemRegistry.CRUDE_MERCURY.get())) {
                shards += item.getItem().getCount();
            } else if (item.getItem().is(ItemRegistry.EXCITATION_COIL.get())) {
                coils += item.getItem().getCount();
            }
        }
        helper.assertTrue(shards == expectedShards, message + ", got " + shards + " shard(s)");
        helper.assertTrue(coils == 1, message + ", coil must drop once, got " + coils);
    }

    // 9. Redstone-disabled receiver pauses generation without loss, and re-enabling resumes cleanly.
    public static void disabledBatteriesPauseWithoutLoss(GameTestHelper helper) {
        buildMinimal(helper);
        setInput(helper, COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 1);
        tickCoils(helper, 5, COIL_POS);
        helper.assertTrue(bankFlux(helper, CAP_POS) == 200, "Setup job must emit 200 flux");

        BlockPos redstone = new BlockPos(4, 1, 3);
        helper.setBlock(redstone, Blocks.REDSTONE_BLOCK);
        tickCoils(helper, 5, COIL_POS);
        ExcitationCoilBlockEntity coil = master(helper, COIL_POS);
        helper.assertTrue(coil.hasJob() && coil.getJob().emittedFlux == 200,
                "Disabled receiver must pause generation without losing progress, emitted="
                        + (coil.getJob() == null ? -1 : coil.getJob().emittedFlux));

        helper.setBlock(redstone, Blocks.AIR);
        tickCoils(helper, 20, COIL_POS);
        helper.assertTrue(!coil.hasJob(), "Job must finish after re-enabling receiver");
        helper.assertTrue(bankFlux(helper, CAP_POS) == 800,
                "Exactly 800 flux must be generated in total, got " + bankFlux(helper, CAP_POS));
        helper.succeed();
    }

    // 10. Save/load mid-job preserves input, job progress, beamTarget and loaded visual.
    public static void saveLoadMidJob(GameTestHelper helper) {
        buildMinimal(helper);
        setInput(helper, COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 2);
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
                "Save/load must preserve exact job values");
        helper.assertTrue(helper.absolutePos(RECEIVER_POS).equals(detached.getBeamTargetPos()),
                "Save/load must preserve the linked beam target");
        helper.assertTrue(ItemUtil.getStack(detached.input, 0).getCount() == 1,
                "Save/load must preserve remaining waiting input");
        helper.assertTrue(detached.isLoadedVisual(), "A loaded coil with job/input must show the loaded visual after load");

        var legacy = new ExcitationCoilBlockEntity(coil.getBlockPos(), coil.getBlockState());
        legacy.setLevel(helper.getLevel());
        legacy.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, new CompoundTag()));
        helper.assertTrue(!legacy.hasJob() && ItemUtil.getStack(legacy.input, 0).isEmpty()
                        && legacy.getBeamTargetPos() == null,
                "Empty old data must load with no job, empty input and null beam target");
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
                    new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 2), false, tx);
            helper.assertTrue(remainder.isEmpty(), "Item capability must accept crude mercury");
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
        ItemStack heldMercury = new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, heldMercury);
        state.useItemOn(heldMercury, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).is(ItemRegistry.CRUDE_MERCURY.get())
                        && ItemUtil.getStack(coil.input, 0).getCount() == 1,
                "Right-click with valid Crude Mercury must insert it");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "Inserted Crude Mercury must leave the hand");

        ItemStack stone = new ItemStack(Items.STONE, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, stone);
        state.useItemOn(stone, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(player.getMainHandItem().is(Items.STONE), "Unknown item must stay in hand");
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).is(ItemRegistry.CRUDE_MERCURY.get()),
                "Unknown item must not alter input");

        BlockHitResult front = new BlockHitResult(Vec3.atCenterOf(abs), Direction.NORTH, abs, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        state.useWithoutItem(helper.getLevel(), player, front);
        helper.assertTrue(ItemUtil.getStack(coil.input, 0).isEmpty(), "Front empty-hand click must retrieve waiting input");
        helper.assertTrue(player.getInventory().countItem(ItemRegistry.CRUDE_MERCURY.get()) == 1,
                "Player must receive the waiting Crude Mercury");

        // Second piped coil forwards its item capability into the master's input.
        BlockPos pipe = new BlockPos(3, 1, 2);
        BlockPos coil2 = new BlockPos(4, 1, 2);
        helper.setBlock(pipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(coil2, BlockRegistry.EXCITATION_COIL.get());
        rescan(helper, COIL_POS, coil2);
        ExcitationCoilBlockEntity second = coil(helper, coil2);
        var secondCapability = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER,
                helper.absolutePos(coil2), helper.getBlockState(coil2), second, null);
        helper.assertTrue(secondCapability != null, "Non-master coil must expose an item handler capability");
        try (var tx = Transaction.openRoot()) {
            ItemStack remainder = ItemUtil.insertItemReturnRemaining(secondCapability, 0,
                    new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1), false, tx);
            helper.assertTrue(remainder.isEmpty(), "Non-master capability must accept crude mercury");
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
            setInput(helper, COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 1);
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
        buildMinimal(helper);
        ExcitationCoilBlockEntity minimal = coil(helper, COIL_POS);
        helper.assertTrue(minimal.evaluate(minimal.getLastScan()).valid(),
                "Minimal layout must be valid: " + minimal.evaluate(minimal.getLastScan()).problems());

        // Full layout: coil-pipe-grinder-pipe-coil.
        BlockPos c0 = new BlockPos(1, 1, 8);
        BlockPos pipe1 = new BlockPos(2, 1, 8);
        BlockPos grinder = new BlockPos(3, 1, 8);
        BlockPos pipe2 = new BlockPos(4, 1, 8);
        BlockPos c2 = new BlockPos(5, 1, 8);
        helper.setBlock(c0, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(pipe1, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(grinder, BlockRegistry.GRINDER.get());
        helper.setBlock(pipe2, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(c2, BlockRegistry.EXCITATION_COIL.get());
        rescan(helper, c0, c2);
        ExcitationCoilBlockEntity full = coil(helper, c0);
        ApparatusNetwork fullScan = full.getLastScan();
        helper.assertTrue(full.evaluate(fullScan).valid(),
                "Full layout must be valid: " + full.evaluate(fullScan).problems());
        helper.assertTrue(fullScan.getPartsWithRole(ApparatusRole.EXCITATION_COIL).size() == 2
                        && fullScan.getPartsWithRole(ApparatusRole.GRINDER).size() == 1,
                "Full layout must contain two coils and one grinder");

        setInput(helper, COIL_POS, ItemRegistry.CRUDE_MERCURY.get(), 1);
        tickCoils(helper, 2, COIL_POS);
        ApparatusHudSnapshot hud = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(COIL_POS));
        helper.assertTrue(hud.valid(), "HUD snapshot for valid machine must be valid");
        helper.assertTrue(hud.part().status().isPresent()
                        && translationKey(hud.part().status().get()).equals("theurgy.apparatus.catalysation.hud.status"),
                "HUD must show the catalysation status row, got " + hud.part().status());
        helper.assertTrue(hud.progress() > 0.0F, "HUD must show job progress");
        List<Component> lines = ApparatusDiagnostics.describe(helper.getLevel(), helper.absolutePos(COIL_POS));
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

    // 15. End-to-end: crude mercury -> coil -> receiver -> bank -> connector -> wire -> transmitter -> receiver -> engine pedestal.
    public static void endToEndToEnginePedestal(GameTestHelper helper) {
        BlockPos coilPos = new BlockPos(1, 1, 8);
        BlockPos bankReceiverPos = new BlockPos(3, 1, 8);
        BlockPos capPos = new BlockPos(4, 1, 8);
        BlockPos connectorPos = new BlockPos(4, 2, 8);
        BlockPos emitterSupport = new BlockPos(8, 1, 8);
        BlockPos emitterPos = new BlockPos(8, 2, 8);
        BlockPos pedestalPos = new BlockPos(12, 1, 8);
        BlockPos receiverPos = new BlockPos(11, 1, 8);

        helper.setBlock(coilPos, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(capPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(bankReceiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get().defaultBlockState()
                .setValue(MercuryFluxReceiverBlock.FACING, Direction.WEST));
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(emitterSupport, Blocks.STONE);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(pedestalPos, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        rescan(helper, coilPos);
        coil(helper, coilPos).setBeamTarget(helper.absolutePos(bankReceiverPos));
        setInput(helper, coilPos, ItemRegistry.CRUDE_MERCURY.get(), 1);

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
                    "Engine pedestal must receive flux via coil -> receiver -> bank -> connector -> wire -> transmitter -> receiver");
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
}
