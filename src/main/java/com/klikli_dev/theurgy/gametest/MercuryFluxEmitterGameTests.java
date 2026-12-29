// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycatalyst.MercuryCatalystBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxBeamGeometry;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterGeometry;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterRange;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterSelectedPoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterStatus;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlockEntity;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;

public class MercuryFluxEmitterGameTests {

    private static final BlockPos CATALYST_POS = new BlockPos(2, 1, 2);
    private static final BlockPos EMITTER_POS = new BlockPos(2, 2, 2);  // Above the catalyst
    private static final BlockPos BATTERY_POS = new BlockPos(5, 1, 2); // A few blocks away

    // --- Placement & State ---

    public static void placementWithFacing(GameTestHelper helper) {
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_EMITTER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));

        helper.assertBlockPresent(BlockRegistry.MERCURY_FLUX_EMITTER.get(), EMITTER_POS);
        helper.assertBlockProperty(EMITTER_POS, BlockStateProperties.FACING, Direction.UP);
        helper.succeed();
    }

    // --- Energy ---

    public static void hasEnergyStorage(GameTestHelper helper) {
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_EMITTER.get());

        helper.succeedWhen(() -> {
            var blockEntity = helper.getBlockEntity(EMITTER_POS, MercuryFluxEmitterBlockEntity.class);
            helper.assertTrue(blockEntity != null, "Block entity should exist");
            helper.assertTrue(blockEntity.mercuryFluxHandler.getCapacityAsInt() == MercuryFluxEmitterBlockEntity.CAPACITY, "Should have correct energy capacity (" + MercuryFluxEmitterBlockEntity.CAPACITY + ")");
        });
    }

    // --- Target Selection (Linking) ---

    public static void linkTarget(GameTestHelper helper) {
        // Setup: Catalyst generates flux, Emitter on top, Battery a few blocks away
        helper.setBlock(CATALYST_POS, BlockRegistry.MERCURY_CATALYST.get());
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_EMITTER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(BATTERY_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        helper.runAtTickTime(1, () -> {
            var emitter = helper.getBlockEntity(EMITTER_POS, MercuryFluxEmitterBlockEntity.class);
            emitter.setSelectedPoints(
                    List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(BATTERY_POS)))
            );
        });

        helper.succeedWhen(() -> {
            var emitter = helper.getBlockEntity(EMITTER_POS, MercuryFluxEmitterBlockEntity.class);
            helper.assertTrue(emitter.getSelectedPoints().size() == 1, "Should have one target linked");
        });
    }

    // --- Flux Transfer Test ---

    public static void transferFluxFromCatalystToBattery(GameTestHelper helper) {
        helper.setBlock(CATALYST_POS, BlockRegistry.MERCURY_CATALYST.get());
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_EMITTER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(BATTERY_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        helper.runAtTickTime(1, () -> {
            var emitter = helper.getBlockEntity(EMITTER_POS, MercuryFluxEmitterBlockEntity.class);
            emitter.setSelectedPoints(
                    List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(BATTERY_POS)))
            );
        });

        helper.runAtTickTime(2, () -> {
            var catalyst = helper.getBlockEntity(CATALYST_POS, MercuryCatalystBlockEntity.class);
            catalyst.inventory.set(0, ItemResource.of(new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1)), new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1).getCount());
        });

        helper.succeedWhen(() -> {
            var battery = helper.getBlockEntity(BATTERY_POS, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(
                    battery.mercuryFluxHandler.getAmountAsInt() > 0,
                    "Mercury Battery should have received flux from Mercury Flux Emitter"
            );
        });
    }

    // --- Rate, conservation and status ---

    public static void rateAndConservation(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 4);
        BlockPos batteryPos = new BlockPos(10, 1, 4);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(batteryPos))));
            emitter.mercuryFluxHandler.set(1000);
            long start = helper.getLevel().getGameTime();
            helper.runAfterDelay(20, () -> {
                var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                long elapsed = Math.max(1, helper.getLevel().getGameTime() - start);
                int moved = battery.getBankStoredFlux() > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) battery.getBankStoredFlux();
                helper.assertTrue(moved > 0, "Emitter must move flux, moved=" + moved);
                double rate = moved / (double) elapsed;
                helper.assertTrue(rate >= 32.0 && rate <= 48.0, "Emitter rate should be about 40 flux/t, got " + rate);
                int remaining = emitter.mercuryFluxHandler.getAmountAsInt();
                helper.assertTrue(moved + remaining == 1000, "No flux may be lost or created: " + moved + " + " + remaining);
                helper.assertTrue(emitter.getFlowRatePerTick() == 40, "Active flow display should be 40 flux/t, got " + emitter.getFlowRatePerTick());
                helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.ACTIVE, "Emitter should be active, got " + emitter.getStatus());
                helper.succeed();
            });
        });
    }

    public static void lineOfSightBlockedAndResumes(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 8);
        BlockPos batteryPos = new BlockPos(10, 1, 8);
        BlockPos blockerPos = new BlockPos(5, 2, 8);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(blockerPos, Blocks.STONE);
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(batteryPos))));
            emitter.mercuryFluxHandler.set(1000);
            helper.runAfterDelay(20, () -> {
                var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(battery.getBankStoredFlux() == 0, "Blocked beam must not transfer flux");
                helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.BLOCKED, "Status should be BLOCKED, got " + emitter.getStatus());
                helper.assertTrue(!emitter.isBeaming(), "Blocked beam must not be beaming");
                helper.destroyBlock(blockerPos);
                helper.succeedWhen(() -> {
                    helper.assertTrue(battery.getBankStoredFlux() > 0, "Unblocked beam must resume");
                    helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.ACTIVE, "Status should be ACTIVE after unblocking");
                });
            });
        });
    }

    public static void redstoneDisablesAndResumes(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 4);
        BlockPos batteryPos = new BlockPos(8, 1, 4);
        BlockPos redstonePos = new BlockPos(1, 2, 4);
        helper.setBlock(new BlockPos(2, 1, 4), Blocks.STONE);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(redstonePos, Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(batteryPos))));
            emitter.mercuryFluxHandler.set(1000);
            helper.runAfterDelay(10, () -> {
                var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(battery.getBankStoredFlux() == 0, "Redstone signal must switch the emitter off");
                helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.DISABLED, "Status should be DISABLED, got " + emitter.getStatus());
                helper.destroyBlock(redstonePos);
                helper.succeedWhen(() -> helper.assertTrue(battery.getBankStoredFlux() > 0, "Removing redstone must resume transfer"));
            });
        });
    }

    // --- Relays and loops ---

    public static void relayThroughEmitters(GameTestHelper helper) {
        BlockPos emitterA = new BlockPos(2, 2, 2);
        BlockPos emitterB = new BlockPos(10, 2, 10);
        BlockPos batteryPos = new BlockPos(14, 1, 12);
        helper.setBlock(emitterA, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(emitterB, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.runAfterDelay(1, () -> {
            var a = helper.getBlockEntity(emitterA, MercuryFluxEmitterBlockEntity.class);
            var b = helper.getBlockEntity(emitterB, MercuryFluxEmitterBlockEntity.class);
            a.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterB))));
            b.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(batteryPos))));
            a.mercuryFluxHandler.set(1000);
        });

        helper.succeedWhen(() -> {
            var a = helper.getBlockEntity(emitterA, MercuryFluxEmitterBlockEntity.class);
            var b = helper.getBlockEntity(emitterB, MercuryFluxEmitterBlockEntity.class);
            var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
            long total = battery.getBankStoredFlux() + a.mercuryFluxHandler.getAmountAsInt() + b.mercuryFluxHandler.getAmountAsInt();
            helper.assertTrue(battery.getBankStoredFlux() > 0, "Flux should relay through emitter B to the battery");
            helper.assertTrue(total == 1000, "Relay must conserve flux, total=" + total);
        });
    }

    public static void loopPrevention(GameTestHelper helper) {
        BlockPos emitterA = new BlockPos(2, 2, 2);
        BlockPos emitterB = new BlockPos(10, 2, 6);
        BlockPos emitterC = new BlockPos(6, 2, 12);
        helper.setBlock(emitterA, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(emitterB, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(emitterC, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.runAfterDelay(1, () -> {
            var a = helper.getBlockEntity(emitterA, MercuryFluxEmitterBlockEntity.class);
            var b = helper.getBlockEntity(emitterB, MercuryFluxEmitterBlockEntity.class);
            var c = helper.getBlockEntity(emitterC, MercuryFluxEmitterBlockEntity.class);
            a.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterB))));
            b.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterA))));
            c.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterC))));
            a.mercuryFluxHandler.set(1000);
            helper.runAfterDelay(12, () -> {
                helper.assertTrue(a.getStatus() == MercuryFluxTransporterStatus.LOOP, "Two-emitter loop must be neutralised, got " + a.getStatus());
                helper.assertTrue(b.getStatus() == MercuryFluxTransporterStatus.LOOP, "Two-emitter loop must be neutralised, got " + b.getStatus());
                helper.assertTrue(a.mercuryFluxHandler.getAmountAsInt() == 1000, "Loop must not move flux");
                helper.assertTrue(b.mercuryFluxHandler.getAmountAsInt() == 0, "Loop must not move flux");
                // Longer loop A -> B -> C -> A.
                a.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterB))));
                b.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterC))));
                c.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterA))));
                helper.runAfterDelay(12, () -> {
                    helper.assertTrue(a.getStatus() == MercuryFluxTransporterStatus.LOOP, "Longer loop must be neutralised, got " + a.getStatus());
                    helper.assertTrue(b.getStatus() == MercuryFluxTransporterStatus.LOOP, "Longer loop must be neutralised, got " + b.getStatus());
                    helper.assertTrue(c.getStatus() == MercuryFluxTransporterStatus.LOOP, "Longer loop must be neutralised, got " + c.getStatus());
                    helper.assertTrue(a.mercuryFluxHandler.getAmountAsInt() == 1000, "Longer loop must not move flux");
                    helper.assertTrue(b.mercuryFluxHandler.getAmountAsInt() == 0 && c.mercuryFluxHandler.getAmountAsInt() == 0,
                            "Longer loop must not move flux between emitters");
                    helper.succeed();
                });
            });
        });
    }

    // --- Wire endpoint behaviour ---

    public static void wireToEmitterToBatteryBank(GameTestHelper helper) {
        BlockPos connectorPos = new BlockPos(2, 2, 4);
        BlockPos emitterPos = new BlockPos(8, 2, 4);
        BlockPos bankA = new BlockPos(13, 2, 4);
        BlockPos bankB = new BlockPos(14, 2, 4);
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(bankA, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(bankB, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, connectorPos, emitterPos);
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(bankA))));
            var connector = helper.getBlockEntity(connectorPos, LogisticsMercuryFluxConnectorBlockEntity.class);
            helper.assertTrue(connector.leafNode().cachedSinkTargets().contains(helper.absolutePos(emitterPos)),
                    "Emitter must be a cached wire sink at its colour");
            insertFlux(connector.leafNode().buffer(), 1000);
        });

        helper.succeedWhen(() -> {
            var battery = helper.getBlockEntity(bankA, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(battery.getBankStoredFlux() > 0, "Wire -> emitter -> battery bank must transfer flux");
            helper.assertTrue(battery.getBankBlockCount() == 2, "Battery bank should have both blocks");
        });
    }

    public static void colourSeparation(GameTestHelper helper) {
        BlockPos connectorPos = new BlockPos(2, 2, 4);
        BlockPos emitterPos = new BlockPos(8, 2, 4);
        BlockPos batteryPos = new BlockPos(13, 1, 4);
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, connectorPos, emitterPos);
            var connector = helper.getBlockEntity(connectorPos, LogisticsMercuryFluxConnectorBlockEntity.class);
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(batteryPos))));
            connector.colour(DyeColor.RED);
            emitter.colour(DyeColor.BLUE);
            insertFlux(connector.leafNode().buffer(), 1000);
            helper.runAfterDelay(20, () -> {
                helper.assertTrue(emitter.mercuryFluxHandler.getAmountAsInt() == 0,
                        "Different colours must not feed the emitter");
                helper.assertTrue(connector.leafNode().buffer().getAmountAsInt() == 1000,
                        "Connector buffer must keep its flux while colours do not match");
                emitter.colour(DyeColor.RED);
                helper.succeedWhen(() -> {
                    var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                    helper.assertTrue(battery.getBankStoredFlux() > 0, "Matching colours must allow wire -> emitter -> target flow");
                });
            });
        });
    }

    public static void feChannelStillWorks(GameTestHelper helper) {
        BlockPos emitterA = new BlockPos(2, 2, 4);
        BlockPos emitterB = new BlockPos(8, 2, 4);
        helper.setBlock(emitterA, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(emitterB, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.runAfterDelay(1, () -> {
            var a = helper.getBlockEntity(emitterA, MercuryFluxEmitterBlockEntity.class);
            var b = helper.getBlockEntity(emitterB, MercuryFluxEmitterBlockEntity.class);
            a.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterB))));
            a.energyStorage.set(1000);
        });

        helper.succeedWhen(() -> {
            var a = helper.getBlockEntity(emitterA, MercuryFluxEmitterBlockEntity.class);
            var b = helper.getBlockEntity(emitterB, MercuryFluxEmitterBlockEntity.class);
            helper.assertTrue(b.energyStorage.getAmountAsInt() > 0, "FE channel must still transfer energy between emitters");
            helper.assertTrue(a.energyStorage.getAmountAsInt() + b.energyStorage.getAmountAsInt() == 1000,
                    "FE channel must conserve energy");
        });
    }

    // --- Persistence and old data ---

    public static void saveLoadAndOldData(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 4);
        BlockPos targetPos = new BlockPos(8, 1, 4);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(targetPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
        emitter.mercuryFluxHandler.set(321);
        emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(targetPos))));
        emitter.colour(DyeColor.RED);

        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = emitter.saveWithoutMetadata(registries);
        var detached = new MercuryFluxEmitterBlockEntity(helper.absolutePos(emitterPos), emitter.getBlockState());
        detached.setLevel(helper.getLevel());
        detached.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
        helper.assertTrue(detached.mercuryFluxHandler.getAmountAsInt() == 321, "Save/load must preserve buffer");
        helper.assertTrue(detached.getSelectedPoints().size() == 1
                        && detached.getSelectedPoints().getFirst().getBlockPos().equals(helper.absolutePos(targetPos)),
                "Save/load must preserve selected target");
        helper.assertTrue(detached.colour() == DyeColor.RED, "Save/load must preserve wire colour");
        helper.assertTrue(detached.isWireEnabled(), "Save/load must preserve wire enabled state");

        //Old world data: only the historic buffer and selectedPoints keys, no leaf node fields.
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        ValueOutputHelper.putFluxAndLegacyTarget(output, helper.absolutePos(targetPos), 456);
        var legacy = new MercuryFluxEmitterBlockEntity(helper.absolutePos(emitterPos), emitter.getBlockState());
        legacy.setLevel(helper.getLevel());
        legacy.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
        helper.assertTrue(legacy.mercuryFluxHandler.getAmountAsInt() == 456, "Old data must load flux");
        helper.assertTrue(legacy.getSelectedPoints().size() == 1, "Old data must load selected target");
        helper.assertTrue(legacy.colour() == null && legacy.isWireEnabled(), "Old data must default to uncoloured and enabled");
        helper.succeed();
    }

    // --- Beam and model geometry ---

    public static void beamGeometry(GameTestHelper helper) {
        //Model geometry for all six facings.
        for (Direction facing : Direction.values()) {
            Vec3 beamOrigin = MercuryFluxEmitterGeometry.beamOriginLocal(facing);
            Vec3 terminal = MercuryFluxEmitterGeometry.wireTerminalLocal(facing);
            assertInsideBlock(helper, beamOrigin, "beam origin " + facing);
            assertInsideBlock(helper, terminal, "wire terminal " + facing);
            VoxelShape shape = MercuryFluxEmitterGeometry.shapeFor(facing);
            helper.assertTrue(!shape.isEmpty(), "Shape must not be empty for " + facing);
        }
        Vec3 upOrigin = MercuryFluxEmitterGeometry.beamOriginLocal(Direction.UP);
        helper.assertTrue(Math.abs(upOrigin.x - 0.5) < 1e-4 && Math.abs(upOrigin.z - 0.5) < 1e-4, "UP beam origin must be centred");
        helper.assertTrue(Math.abs(upOrigin.y - 11.7 / 16.0) < 1e-4, "UP beam origin y must be 11.7 px");
        Vec3 upTerminal = MercuryFluxEmitterGeometry.wireTerminalLocal(Direction.UP);
        helper.assertTrue(Math.abs(upTerminal.y - 2.9 / 16.0) < 1e-4 && Math.abs(upTerminal.z - (0.5 - 3.45 / 16.0)) < 1e-4,
                "UP wire terminal must be the top of the knob");
        helper.assertTrue(MercuryFluxEmitterGeometry.shapeFor(Direction.UP).max(Direction.Axis.Y) > 11.0 / 16.0,
                "UP outline must contain the crystal tip");

        Vec3 source = new Vec3(0.5, 0.7, 0.5);
        Vec3 target = new Vec3(8.5, 1.5, 4.5);
        Vec3 camera = new Vec3(2.0, 3.0, 10.0);
        var mesh = MercuryFluxBeamGeometry.build(source, target, 10.0F, 1.0F, camera);
        helper.assertTrue(!mesh.beam().isEmpty(), "Beam geometry must contain beam quads");
        helper.assertTrue(!mesh.glow().isEmpty(), "Beam geometry must contain impact glow quads");
        for (var quad : mesh.beam()) {
            for (var vertex : List.of(quad.a(), quad.b(), quad.c(), quad.d())) {
                helper.assertTrue(Double.isFinite(vertex.pos().x) && Double.isFinite(vertex.pos().y) && Double.isFinite(vertex.pos().z),
                        "Beam vertices must be finite");
                int alpha = (vertex.argb() >>> 24) & 0xFF;
                helper.assertTrue(alpha > 0, "Beam vertices must have visible alpha");
            }
        }
        helper.assertTrue(MercuryFluxBeamGeometry.centerline(source, target, 0.0, 10.0F).distanceTo(source) < 1e-6,
                "Beam must start at source");
        helper.assertTrue(MercuryFluxBeamGeometry.centerline(source, target, 1.0, 10.0F).distanceTo(target) < 1e-6,
                "Beam must end at target");
        Vec3 middle = MercuryFluxBeamGeometry.centerline(source, target, 0.5, 10.0F);
        Vec3 straightMid = source.lerp(target, 0.5);
        helper.assertTrue(middle.distanceTo(straightMid) < 0.3, "Beam curve must stay slight");
        var later = MercuryFluxBeamGeometry.build(source, target, 15.0F, 1.0F, camera);
        helper.assertTrue(!later.beam().isEmpty(), "Beam at later time must have geometry");
        boolean colorChanged = false;
        int count = Math.min(mesh.beam().size(), later.beam().size());
        for (int i = 0; i < count; i++) {
            if (mesh.beam().get(i).a().argb() != later.beam().get(i).a().argb()) {
                colorChanged = true;
                break;
            }
        }
        helper.assertTrue(colorChanged, "Pulses must travel along the beam over time");
        //Impact glow must contain quads centred on the target.
        boolean hasImpactGlow = false;
        for (var quad : mesh.glow()) {
            if (average(quad).distanceTo(target) < 0.35) {
                hasImpactGlow = true;
                break;
            }
        }
        helper.assertTrue(hasImpactGlow, "Impact glow must be at the target");

        // Helix segments scale with beam length so a 16-block beam twists smoothly but stays within a modest budget.
        Vec3 longSource = new Vec3(0.5, 0.95, 0.5);
        Vec3 longTarget = new Vec3(16.0, 2.0, 4.5);
        var longMesh = MercuryFluxBeamGeometry.build(longSource, longTarget, 10.0F, 1.0F, camera);
        helper.assertTrue(longMesh.beam().size() > mesh.beam().size(),
                "Longer beam should use more segments than a shorter beam");
        helper.assertTrue(mesh.beam().size() >= 140,
                "Short 8-block beam should have enough segments for smooth helix ribbons, got " + mesh.beam().size());
        helper.assertTrue(longMesh.beam().size() <= 360,
                "16-block beam should keep a modest quad budget, got " + longMesh.beam().size());
        helper.succeed();
    }

    // --- Inclusive range ---

    public static void inclusiveRangeBoundary(GameTestHelper helper) {
        BlockPos origin = new BlockPos(0, 0, 0);
        helper.assertTrue(MercuryFluxTransporterRange.isInRange(origin, new BlockPos(16, 0, 0)),
                "A target at exactly 16 blocks must be in range");
        helper.assertTrue(MercuryFluxTransporterRange.isInRange(origin, new BlockPos(0, 0, 16)),
                "A target at exactly 16 blocks along z must be in range");
        helper.assertTrue(!MercuryFluxTransporterRange.isInRange(origin, new BlockPos(17, 0, 0)),
                "A target at 17 blocks must be out of range");
        helper.assertTrue(!MercuryFluxTransporterRange.isInRange(origin, new BlockPos(16, 1, 0)),
                "A diagonal target beyond 16 blocks must be out of range");

        BlockPos emitterPos = new BlockPos(1, 1, 2);
        BlockPos batteryPos = new BlockPos(17, 1, 2);
        BlockPos outOfRangeEmitterPos = new BlockPos(0, 1, 4);
        BlockPos outOfRangeBatteryPos = new BlockPos(17, 1, 4);
        BlockPos feSourcePos = new BlockPos(1, 1, 6);
        BlockPos feTargetPos = new BlockPos(17, 1, 6);
        BlockPos relayPos = new BlockPos(1, 1, 8);
        BlockPos relayBatteryPos = new BlockPos(17, 1, 8);

        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(outOfRangeEmitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(outOfRangeBatteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(feSourcePos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(feTargetPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(relayPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(relayBatteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(batteryPos))));
            helper.assertTrue(emitter.getSelectedPoints().size() == 1, "Emitter must keep a target at exactly 16 blocks");
            emitter.mercuryFluxHandler.set(1000);

            var outOfRange = helper.getBlockEntity(outOfRangeEmitterPos, MercuryFluxEmitterBlockEntity.class);
            outOfRange.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(outOfRangeBatteryPos))));
            helper.assertTrue(outOfRange.getSelectedPoints().isEmpty(), "Emitter must drop a target at 17 blocks");

            var feSource = helper.getBlockEntity(feSourcePos, MercuryFluxEmitterBlockEntity.class);
            feSource.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(feTargetPos))));
            helper.assertTrue(feSource.getSelectedPoints().size() == 1, "Emitter must keep an FE target at exactly 16 blocks");
            feSource.energyStorage.set(1000);

            var relay = helper.getBlockEntity(relayPos, MercuryFluxRelayBlockEntity.class);
            relay.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relayBatteryPos))));
            helper.assertTrue(relay.getSelectedPoints().size() == 1, "Relay must keep a target at exactly 16 blocks");
            relay.mercuryFluxHandler.set(1000);

            helper.runAfterDelay(6, () -> {
                helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.ACTIVE,
                        "Emitter at 16 blocks must be active, got " + emitter.getStatus());
                helper.assertTrue(relay.getStatus() == MercuryFluxTransporterStatus.ACTIVE,
                        "Relay at 16 blocks must be active, got " + relay.getStatus());
            });

            helper.runAfterDelay(30, () -> {
                var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(battery.getBankStoredFlux() > 0, "Emitter must transfer flux at exactly 16 blocks");
                helper.assertTrue(battery.getBankStoredFlux() + emitter.mercuryFluxHandler.getAmountAsInt() == 1000,
                        "Emitter at 16 blocks must conserve flux");

                var outOfRangeBattery = helper.getBlockEntity(outOfRangeBatteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(outOfRangeBattery.getBankStoredFlux() == 0, "Out of range target must not receive flux");

                var feTarget = helper.getBlockEntity(feTargetPos, MercuryFluxEmitterBlockEntity.class);
                helper.assertTrue(feTarget.energyStorage.getAmountAsInt() > 0, "FE channel must work at exactly 16 blocks");
                helper.assertTrue(feSource.energyStorage.getAmountAsInt() + feTarget.energyStorage.getAmountAsInt() == 1000,
                        "FE channel at 16 blocks must conserve energy");

                var relayBattery = helper.getBlockEntity(relayBatteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(relayBattery.getBankStoredFlux() > 0, "Relay must transfer flux at exactly 16 blocks");
                helper.assertTrue(relayBattery.getBankStoredFlux() + relay.mercuryFluxHandler.getAmountAsInt() == 1000,
                        "Relay at 16 blocks must conserve flux");
                helper.succeed();
            });
        });
    }

    // --- Helpers ---

    private static void assertInsideBlock(GameTestHelper helper, Vec3 point, String label) {
        helper.assertTrue(point.x >= -0.01 && point.x <= 1.01 && point.y >= -0.01 && point.y <= 1.01
                && point.z >= -0.01 && point.z <= 1.01, label + " must stay inside block bounds, got " + point);
    }

    private static Vec3 average(MercuryFluxBeamGeometry.Quad quad) {
        return quad.a().pos().add(quad.b().pos()).add(quad.c().pos()).add(quad.d().pos()).scale(0.25);
    }

    private static void insertFlux(MercuryFluxHandler handler, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            handler.insert(amount, tx);
            tx.commit();
        }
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

    private static final class ValueOutputHelper {
        private static void putFluxAndLegacyTarget(TagValueOutput output, BlockPos target, int flux) {
            ValueOutput fluxOutput = output.child("mercuryFluxHandler");
            fluxOutput.putInt("energy", flux);
            output.store("selectedPoints", MercuryFluxTransporterSelectedPoint.LIST_CODEC,
                    List.of(new MercuryFluxTransporterSelectedPoint(target)));
        }
    }
}
