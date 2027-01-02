// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideMode;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycatalyst.MercuryCatalystBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamGeometry;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamLineOfSight;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterGeometry;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxClientAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterRange;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterSelectedPoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterStatus;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlockEntity;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.content.item.mercurialwand.MercurialWandItem;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class MercuryFluxTransmitterGameTests {

    private static final BlockPos CATALYST_POS = new BlockPos(2, 1, 2);
    private static final BlockPos EMITTER_POS = new BlockPos(2, 2, 2);  // Above the catalyst
    private static final BlockPos BATTERY_POS = new BlockPos(5, 1, 2); // A few blocks away

    // --- Placement & State ---

    public static void placementWithFacing(GameTestHelper helper) {
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));

        helper.assertBlockPresent(BlockRegistry.MERCURY_FLUX_TRANSMITTER.get(), EMITTER_POS);
        helper.assertBlockProperty(EMITTER_POS, BlockStateProperties.FACING, Direction.UP);
        helper.succeed();
    }

    // --- Energy ---

    public static void hasEnergyStorage(GameTestHelper helper) {
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());

        helper.succeedWhen(() -> {
            var blockEntity = helper.getBlockEntity(EMITTER_POS, MercuryFluxTransmitterBlockEntity.class);
            helper.assertTrue(blockEntity != null, "Block entity should exist");
            helper.assertTrue(blockEntity.mercuryFluxHandler.getCapacityAsInt() == MercuryFluxTransmitterBlockEntity.CAPACITY, "Should have correct energy capacity (" + MercuryFluxTransmitterBlockEntity.CAPACITY + ")");
        });
    }

    // --- Target Selection (Linking) ---

    public static void linkTarget(GameTestHelper helper) {
        // Setup: Catalyst generates flux, Emitter on top, Receiver feeding a Battery a few blocks away
        BlockPos receiverPos = new BlockPos(4, 1, 2);
        helper.setBlock(CATALYST_POS, BlockRegistry.MERCURY_CATALYST.get());
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(BATTERY_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));

        helper.runAtTickTime(1, () -> {
            var emitter = helper.getBlockEntity(EMITTER_POS, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(
                    List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos)))
            );
        });

        helper.succeedWhen(() -> {
            var emitter = helper.getBlockEntity(EMITTER_POS, MercuryFluxTransmitterBlockEntity.class);
            helper.assertTrue(emitter.getSelectedPoints().size() == 1, "Should have one target linked");
        });
    }

    // --- Flux Transfer Test ---

    public static void transferFluxFromCatalystToBattery(GameTestHelper helper) {
        BlockPos receiverPos = new BlockPos(4, 1, 2);
        helper.setBlock(CATALYST_POS, BlockRegistry.MERCURY_CATALYST.get());
        helper.setBlock(EMITTER_POS, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(BATTERY_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));

        helper.runAtTickTime(1, () -> {
            var emitter = helper.getBlockEntity(EMITTER_POS, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(
                    List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos)))
            );
        });

        helper.runAtTickTime(2, () -> {
            var catalyst = helper.getBlockEntity(CATALYST_POS, MercuryCatalystBlockEntity.class);
            catalyst.inventory.set(0, ItemResource.of(new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1)), new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1).getCount());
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
        BlockPos receiverPos = new BlockPos(9, 1, 4);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            emitter.mercuryFluxHandler.set(1000);
            long start = helper.getLevel().getGameTime();
            helper.runAfterDelay(20, () -> {
                var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
                long elapsed = Math.max(1, helper.getLevel().getGameTime() - start);
                int moved = battery.getBankStoredFlux() > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) battery.getBankStoredFlux();
                helper.assertTrue(moved > 0, "Emitter must move flux, moved=" + moved);
                double rate = moved / (double) elapsed;
                helper.assertTrue(rate >= 32.0 && rate <= 48.0, "Emitter rate should be about 40 flux/t, got " + rate);
                int remaining = emitter.mercuryFluxHandler.getAmountAsInt();
                int buffered = receiver.fluxHandler.getAmountAsInt();
                helper.assertTrue(moved + buffered + remaining == 1000,
                        "No flux may be lost or created: " + moved + " + " + buffered + " + " + remaining);
                helper.assertTrue(emitter.getFlowRatePerTick() == 40, "Active flow display should be 40 flux/t, got " + emitter.getFlowRatePerTick());
                helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.ACTIVE, "Emitter should be active, got " + emitter.getStatus());
                helper.succeed();
            });
        });
    }

    public static void lineOfSightBlockedAndResumes(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 8);
        BlockPos batteryPos = new BlockPos(10, 1, 8);
        BlockPos receiverPos = new BlockPos(9, 1, 8);
        BlockPos blockerPos = new BlockPos(5, 2, 8);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(blockerPos, Blocks.STONE);
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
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
        BlockPos receiverPos = new BlockPos(7, 1, 4);
        BlockPos redstonePos = new BlockPos(1, 2, 4);
        helper.setBlock(new BlockPos(2, 1, 4), Blocks.STONE);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(redstonePos, Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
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
        BlockPos receiverPos = new BlockPos(13, 1, 12);
        helper.setBlock(emitterA, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(emitterB, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var a = helper.getBlockEntity(emitterA, MercuryFluxTransmitterBlockEntity.class);
            var b = helper.getBlockEntity(emitterB, MercuryFluxTransmitterBlockEntity.class);
            a.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterB))));
            b.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            a.mercuryFluxHandler.set(1000);
        });

        helper.succeedWhen(() -> {
            var a = helper.getBlockEntity(emitterA, MercuryFluxTransmitterBlockEntity.class);
            var b = helper.getBlockEntity(emitterB, MercuryFluxTransmitterBlockEntity.class);
            var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
            var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
            long total = battery.getBankStoredFlux() + receiver.fluxHandler.getAmountAsInt()
                    + a.mercuryFluxHandler.getAmountAsInt() + b.mercuryFluxHandler.getAmountAsInt();
            helper.assertTrue(battery.getBankStoredFlux() > 0, "Flux should relay through emitter B to the battery");
            helper.assertTrue(total == 1000, "Relay must conserve flux, total=" + total);
        });
    }

    public static void loopPrevention(GameTestHelper helper) {
        BlockPos emitterA = new BlockPos(2, 2, 2);
        BlockPos emitterB = new BlockPos(10, 2, 6);
        BlockPos emitterC = new BlockPos(6, 2, 12);
        helper.setBlock(emitterA, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(emitterB, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(emitterC, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.runAfterDelay(1, () -> {
            var a = helper.getBlockEntity(emitterA, MercuryFluxTransmitterBlockEntity.class);
            var b = helper.getBlockEntity(emitterB, MercuryFluxTransmitterBlockEntity.class);
            var c = helper.getBlockEntity(emitterC, MercuryFluxTransmitterBlockEntity.class);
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
        BlockPos receiverPos = new BlockPos(12, 2, 4);
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(bankA, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(bankB, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, connectorPos, emitterPos);
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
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
        BlockPos receiverPos = new BlockPos(12, 1, 4);
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, connectorPos, emitterPos);
            var connector = helper.getBlockEntity(connectorPos, LogisticsMercuryFluxConnectorBlockEntity.class);
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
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
        helper.setBlock(emitterA, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(emitterB, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.runAfterDelay(1, () -> {
            var a = helper.getBlockEntity(emitterA, MercuryFluxTransmitterBlockEntity.class);
            var b = helper.getBlockEntity(emitterB, MercuryFluxTransmitterBlockEntity.class);
            a.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterB))));
            a.energyStorage.set(1000);
        });

        helper.succeedWhen(() -> {
            var a = helper.getBlockEntity(emitterA, MercuryFluxTransmitterBlockEntity.class);
            var b = helper.getBlockEntity(emitterB, MercuryFluxTransmitterBlockEntity.class);
            helper.assertTrue(b.energyStorage.getAmountAsInt() > 0, "FE channel must still transfer energy between emitters");
            helper.assertTrue(a.energyStorage.getAmountAsInt() + b.energyStorage.getAmountAsInt() == 1000,
                    "FE channel must conserve energy");
        });
    }

    // --- Persistence ---

    public static void saveLoad(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 4);
        BlockPos targetPos = new BlockPos(8, 1, 4);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(targetPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
        emitter.mercuryFluxHandler.set(321);
        emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(targetPos))));
        emitter.colour(DyeColor.RED);

        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = emitter.saveWithoutMetadata(registries);
        var detached = new MercuryFluxTransmitterBlockEntity(helper.absolutePos(emitterPos), emitter.getBlockState());
        detached.setLevel(helper.getLevel());
        detached.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
        helper.assertTrue(detached.mercuryFluxHandler.getAmountAsInt() == 321, "Save/load must preserve buffer");
        helper.assertTrue(detached.getSelectedPoints().size() == 1
                        && detached.getSelectedPoints().getFirst().getBlockPos().equals(helper.absolutePos(targetPos)),
                "Save/load must preserve selected target");
        helper.assertTrue(detached.colour() == DyeColor.RED, "Save/load must preserve wire colour");
        helper.assertTrue(detached.isWireEnabled(), "Save/load must preserve wire enabled state");
        helper.succeed();
    }

    // --- Beam and model geometry ---

    public static void beamGeometry(GameTestHelper helper) {
        //Model geometry for all six facings.
        for (Direction facing : Direction.values()) {
            Vec3 beamOrigin = MercuryFluxTransmitterGeometry.beamOriginLocal(facing);
            Vec3 terminal = MercuryFluxTransmitterGeometry.wireTerminalLocal(facing);
            assertInsideBlock(helper, beamOrigin, "beam origin " + facing);
            assertInsideBlock(helper, terminal, "wire terminal " + facing);
            VoxelShape shape = MercuryFluxTransmitterGeometry.shapeFor(facing);
            helper.assertTrue(!shape.isEmpty(), "Shape must not be empty for " + facing);
        }
        Vec3 upOrigin = MercuryFluxTransmitterGeometry.beamOriginLocal(Direction.UP);
        helper.assertTrue(Math.abs(upOrigin.x - 0.5) < 1e-4 && Math.abs(upOrigin.z - 0.5) < 1e-4, "UP beam origin must be centred");
        helper.assertTrue(Math.abs(upOrigin.y - 11.7 / 16.0) < 1e-4, "UP beam origin y must be 11.7 px");
        Vec3 upTerminal = MercuryFluxTransmitterGeometry.wireTerminalLocal(Direction.UP);
        helper.assertTrue(Math.abs(upTerminal.y - 4.35 / 16.0) < 1e-4 && Math.abs(upTerminal.z - (0.5 - 3.25 / 16.0)) < 1e-4,
                "UP wire terminal must be the top of the knob");
        helper.assertTrue(MercuryFluxTransmitterGeometry.shapeFor(Direction.UP).max(Direction.Axis.Y) > 11.0 / 16.0,
                "UP outline must contain the crystal tip");

        Vec3 source = new Vec3(0.5, 0.7, 0.5);
        Vec3 target = new Vec3(8.5, 1.5, 4.5);
        Vec3 camera = new Vec3(2.0, 3.0, 10.0);
        var mesh = MercuryFluxBeamGeometry.build(source, target, 10.0F, 1.0F, camera);
        helper.assertTrue(!mesh.core().isEmpty(), "Beam geometry must contain continuous core quads");
        helper.assertTrue(!mesh.beam().isEmpty(), "Beam geometry must contain helix beam quads");
        helper.assertTrue(!mesh.glow().isEmpty(), "Beam geometry must contain impact glow quads");
        for (var quad : mesh.core()) {
            for (var vertex : List.of(quad.a(), quad.b(), quad.c(), quad.d())) {
                helper.assertTrue(Double.isFinite(vertex.pos().x) && Double.isFinite(vertex.pos().y) && Double.isFinite(vertex.pos().z),
                        "Core vertices must be finite");
                int alpha = (vertex.argb() >>> 24) & 0xFF;
                helper.assertTrue(alpha > 0, "Core vertices must have visible alpha");
            }
        }
        // Consecutive segments of the inner core ribbon must share edges with zero gaps.
        int coreRibbonSegments = mesh.core().size() / 2;
        for (int i = 0; i < coreRibbonSegments - 1; i++) {
            var current = mesh.core().get(i);
            var next = mesh.core().get(i + 1);
            helper.assertTrue(current.d().pos().distanceTo(next.a().pos()) < 1e-6
                            && current.c().pos().distanceTo(next.b().pos()) < 1e-6,
                    "Inner core ribbon segments must stay continuously connected");
        }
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
        int shortTotal = mesh.core().size() + mesh.beam().size();
        int longTotal = longMesh.core().size() + longMesh.beam().size();
        helper.assertTrue(longTotal > shortTotal,
                "Longer beam should use more segments than a shorter beam");
        helper.assertTrue(shortTotal >= 140,
                "Short 8-block beam should have enough segments for smooth core and helix ribbons, got " + shortTotal);
        helper.assertTrue(longTotal <= 360,
                "16-block beam should keep a modest quad budget, got " + longTotal);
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
        BlockPos receiverPos = new BlockPos(17, 1, 2);
        BlockPos batteryPos = new BlockPos(17, 2, 2);
        BlockPos outOfRangeEmitterPos = new BlockPos(0, 1, 4);
        BlockPos outOfRangeReceiverPos = new BlockPos(17, 1, 4);
        BlockPos outOfRangeBatteryPos = new BlockPos(17, 2, 4);
        BlockPos feSourcePos = new BlockPos(1, 1, 6);
        BlockPos feTargetPos = new BlockPos(17, 1, 6);
        BlockPos relayPos = new BlockPos(1, 1, 8);
        BlockPos relayReceiverPos = new BlockPos(17, 1, 8);
        BlockPos relayBatteryPos = new BlockPos(17, 2, 8);

        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(outOfRangeEmitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(outOfRangeReceiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        helper.setBlock(outOfRangeBatteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(feSourcePos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(feTargetPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(relayPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(relayReceiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.DOWN));
        helper.setBlock(relayBatteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        helper.runAfterDelay(1, () -> {
            helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class).setSideMode(Direction.DOWN, SideMode.INPUT);
            helper.getBlockEntity(outOfRangeBatteryPos, MercuryFluxBatteryBlockEntity.class).setSideMode(Direction.DOWN, SideMode.INPUT);
            helper.getBlockEntity(relayBatteryPos, MercuryFluxBatteryBlockEntity.class).setSideMode(Direction.DOWN, SideMode.INPUT);

            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            helper.assertTrue(emitter.getSelectedPoints().size() == 1, "Emitter must keep a target at exactly 16 blocks");
            emitter.mercuryFluxHandler.set(1000);

            var outOfRange = helper.getBlockEntity(outOfRangeEmitterPos, MercuryFluxTransmitterBlockEntity.class);
            outOfRange.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(outOfRangeReceiverPos))));
            helper.assertTrue(outOfRange.getSelectedPoints().isEmpty(), "Emitter must drop a target at 17 blocks");

            var feSource = helper.getBlockEntity(feSourcePos, MercuryFluxTransmitterBlockEntity.class);
            feSource.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(feTargetPos))));
            helper.assertTrue(feSource.getSelectedPoints().size() == 1, "Emitter must keep an FE target at exactly 16 blocks");
            feSource.energyStorage.set(1000);

            var relay = helper.getBlockEntity(relayPos, MercuryFluxRelayBlockEntity.class);
            relay.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relayReceiverPos))));
            helper.assertTrue(relay.getSelectedPoints().size() == 1, "Relay must keep a target at exactly 16 blocks");
            relay.mercuryFluxHandler.set(1000);

            helper.runAfterDelay(6, () -> {
                helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.ACTIVE,
                        "Emitter at 16 blocks must be active, got " + emitter.getStatus());
                helper.assertTrue(relay.getStatus() == MercuryFluxTransporterStatus.ACTIVE,
                        "Relay at 16 blocks must be active, got " + relay.getStatus());
            });

            helper.runAfterDelay(30, () -> {
                var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
                var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(battery.getBankStoredFlux() > 0, "Emitter must transfer flux at exactly 16 blocks");
                helper.assertTrue(battery.getBankStoredFlux() + receiver.fluxHandler.getAmountAsInt()
                                + emitter.mercuryFluxHandler.getAmountAsInt() == 1000,
                        "Emitter at 16 blocks must conserve flux");

                var outOfRangeBattery = helper.getBlockEntity(outOfRangeBatteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(outOfRangeBattery.getBankStoredFlux() == 0, "Out of range target must not receive flux");

                var feTarget = helper.getBlockEntity(feTargetPos, MercuryFluxTransmitterBlockEntity.class);
                helper.assertTrue(feTarget.energyStorage.getAmountAsInt() > 0, "FE channel must work at exactly 16 blocks");
                helper.assertTrue(feSource.energyStorage.getAmountAsInt() + feTarget.energyStorage.getAmountAsInt() == 1000,
                        "FE channel at 16 blocks must conserve energy");

                var relayReceiver = helper.getBlockEntity(relayReceiverPos, MercuryFluxReceiverBlockEntity.class);
                var relayBattery = helper.getBlockEntity(relayBatteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(relayBattery.getBankStoredFlux() > 0, "Relay must transfer flux at exactly 16 blocks");
                helper.assertTrue(relayBattery.getBankStoredFlux() + relayReceiver.fluxHandler.getAmountAsInt()
                                + relay.mercuryFluxHandler.getAmountAsInt() == 1000,
                        "Relay at 16 blocks must conserve flux");
                helper.succeed();
            });
        });
    }

    // --- Aiming ---

    public static void aimingMath(GameTestHelper helper) {
        List<Vec3> directions = aimingDirections();
        Vec3 blockCentre = new Vec3(0.5, 0.5, 0.5);
        double tipDistance = MercuryFluxTransmitterGeometry.AIMED_TIP_DISTANCE_PX;

        for (Direction facing : Direction.values()) {
            //Without a target the head rests along FACING at the authored crystal tip.
            Quaternionf rest = new Quaternionf();
            Vec3 restTip = MercuryFluxAim.tipLocal(facing, rest, tipDistance);
            Vec3 restOrigin = MercuryFluxTransmitterGeometry.beamOriginLocal(facing);
            helper.assertTrue(restTip.distanceTo(restOrigin) < 1.0e-4,
                    "Rest beam origin must stay at the crystal tip for facing " + facing
                            + ": expected " + restOrigin + " got " + restTip);
            Vec3 restDirection = restTip.subtract(blockCentre).normalize();
            Vec3 facingDirection = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
            helper.assertTrue(restDirection.dot(facingDirection) > 0.9999,
                    "No-target head must rest along FACING " + facing + ", got direction " + restDirection);

            for (Vec3 targetDirection : directions) {
                Vec3 normalized = targetDirection.normalize();
                Quaternionf head = MercuryFluxAim.headOrientation(facing, targetDirection);
                Vec3 tip = MercuryFluxAim.tipLocal(facing, head, tipDistance);
                Vec3 expectedTip = blockCentre.add(normalized.scale(tipDistance / 16.0));
                helper.assertTrue(tip.distanceTo(expectedTip) < 1.0e-4,
                        "Emitter crystal tip must point at target for facing " + facing + " direction " + targetDirection
                                + ": expected " + expectedTip + " got " + tip);
                Vec3 aimedDirection = tip.subtract(blockCentre).normalize();
                helper.assertTrue(aimedDirection.dot(normalized) > 0.9999,
                        "Emitter aimed tip direction must match target for facing " + facing + " direction " + targetDirection);

                Vector3f euler = MercuryFluxAim.toGeckoLibEuler(head);
                Quaternionf rebuilt = MercuryFluxAim.fromGeckoLibEuler(euler.x, euler.y, euler.z);
                Vec3 rebuiltTip = MercuryFluxAim.tipLocal(facing, rebuilt, tipDistance);
                helper.assertTrue(rebuiltTip.distanceTo(expectedTip) < 1.0e-3,
                        "GeckoLib Euler decomposition must preserve emitter aim for facing " + facing
                                + " direction " + targetDirection);
            }
        }

        //Server side line of sight uses the fixed block-centre pivot, not the animated crystal tip.
        BlockPos emitterPos = new BlockPos(2, 2, 2);
        BlockState upState = BlockRegistry.MERCURY_FLUX_TRANSMITTER.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP);
        var detached = new MercuryFluxTransmitterBlockEntity(helper.absolutePos(emitterPos), upState);
        helper.assertTrue(detached.getLineOfSightStartWorld().distanceTo(Vec3.atCenterOf(helper.absolutePos(emitterPos))) < 1.0e-6,
                "Emitter line of sight must start at the fixed block pivot");
        helper.assertTrue(detached.getHeadTipDistancePx() == tipDistance,
                "Emitter head tip distance must match the aimed crystal tip");

        //A support block under the emitter must not block a beam that leaves through another face.
        emitterPos = new BlockPos(2, 2, 8);
        BlockPos supportPos = new BlockPos(2, 1, 8);
        BlockPos targetPos = new BlockPos(10, 1, 8);
        helper.setBlock(supportPos, Blocks.STONE);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(targetPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
        var level = helper.getLevel();
        BlockPos emitterAbs = helper.absolutePos(emitterPos);
        BlockPos targetAbs = helper.absolutePos(targetPos);
        helper.assertTrue(MercuryFluxBeamLineOfSight.isClear(level, emitterAbs, targetAbs,
                        emitter.getLineOfSightStartWorld(), Vec3.atCenterOf(targetAbs)),
                "Emitter's own block and the block it is mounted on must not obstruct the beam");
        helper.succeed();
    }

    public static void aimingAnimation(GameTestHelper helper) {
        BlockPos posA = new BlockPos(4, 2, 4);
        BlockPos target1 = new BlockPos(10, 2, 4);
        BlockPos target2 = new BlockPos(4, 2, 10);
        BlockState state = BlockRegistry.MERCURY_FLUX_TRANSMITTER.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP);
        double tipDistance = MercuryFluxTransmitterGeometry.AIMED_TIP_DISTANCE_PX;

        //No target: the first update snaps to rest along FACING.
        var resting = new MercuryFluxTransmitterBlockEntity(helper.absolutePos(posA), state);
        resting.setLevel(helper.getLevel());
        MercuryFluxClientAim.forget(resting);
        var restState = MercuryFluxClientAim.update(resting, 0.0);
        helper.assertTrue(quaternionAngle(restState.headOrientation(), new Quaternionf()) < 1.0e-4F,
                "Emitter without target must rest along FACING");
        Vec3 restTip = MercuryFluxClientAim.beamOriginWorld(resting, 0.0);
        Vec3 expectedRestTip = Vec3.atLowerCornerOf(helper.absolutePos(posA))
                .add(MercuryFluxTransmitterGeometry.beamOriginLocal(Direction.UP));
        helper.assertTrue(restTip.distanceTo(expectedRestTip) < 1.0e-4,
                "Resting emitter beam must leave from the authored crystal tip");
        helper.runAfterDelay(1, () -> {
            var emitterA = new MercuryFluxTransmitterBlockEntity(helper.absolutePos(posA), state);
            emitterA.setLevel(helper.getLevel());
            emitterA.setSelectedPointsClient(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(target1))));
            var emitterB = new MercuryFluxTransmitterBlockEntity(helper.absolutePos(posA), state);
            emitterB.setLevel(helper.getLevel());
            emitterB.setSelectedPointsClient(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(target1))));

            //First update after loading snaps straight to the target.
            MercuryFluxClientAim.forget(emitterA);
            MercuryFluxClientAim.forget(emitterB);
            var snapped = MercuryFluxClientAim.update(emitterA, 0.0);
            MercuryFluxClientAim.update(emitterB, 0.0);
            Vec3 pivot = Vec3.atCenterOf(helper.absolutePos(posA));
            Vec3 target1Direction = Vec3.atCenterOf(helper.absolutePos(target1)).subtract(pivot);
            Quaternionf expectedHead = MercuryFluxAim.headOrientation(Direction.UP, target1Direction);
            helper.assertTrue(quaternionAngle(snapped.headOrientation(), expectedHead) < 1.0e-4F,
                    "First update after loading must snap emitter head to target");
            Vec3 aimedTip = MercuryFluxClientAim.beamOriginWorld(emitterA, 0.0);
            Vec3 expectedAimedTip = pivot.add(target1Direction.normalize().scale(tipDistance / 16.0));
            helper.assertTrue(aimedTip.distanceTo(expectedAimedTip) < 1.0e-3,
                    "Aimed beam must leave from the turned crystal tip");
            helper.assertTrue(aimedTip.subtract(pivot).normalize().dot(target1Direction.normalize()) > 0.9999,
                    "Aimed crystal tip must point at the target");

            //Time-based turning: two half steps and one full step reach the same orientation.
            for (var emitter : List.of(emitterA, emitterB)) {
                emitter.setSelectedPointsClient(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(target2))));
            }
            Quaternionf oneStep = MercuryFluxClientAim.update(emitterA, 0.1).headOrientation();
            MercuryFluxClientAim.update(emitterB, 0.05);
            Quaternionf twoSteps = MercuryFluxClientAim.update(emitterB, 0.1).headOrientation();
            helper.assertTrue(quaternionAngle(oneStep, twoSteps) < 0.05F,
                    "Frame-rate split must produce a close orientation, one=" + oneStep + " two=" + twoSteps);
            Vec3 target2Direction = Vec3.atCenterOf(helper.absolutePos(target2)).subtract(pivot);
            Quaternionf desired = MercuryFluxAim.headOrientation(Direction.UP, target2Direction);
            helper.assertTrue(quaternionAngle(oneStep, desired) > 1.0e-3F,
                    "Emitter head should turn smoothly, not snap on target change");

            //Removing the target turns the head back to rest along FACING.
            emitterA.setSelectedPointsClient(List.of());
            double time = 0.1;
            for (int i = 0; i < 40; i++) {
                time += 0.5;
                MercuryFluxClientAim.update(emitterA, time);
            }
            Quaternionf restAgain = MercuryFluxClientAim.headOrientation(emitterA, time);
            helper.assertTrue(quaternionAngle(restAgain, new Quaternionf()) < 1.0e-2F,
                    "Emitter without target must settle back along FACING, got " + restAgain);
            MercuryFluxClientAim.clear();
            helper.succeed();
        });
    }

    // --- Mercurial Wand Linking ---

    public static void mercurialWandLinking(GameTestHelper helper) {
        BlockPos transmitterPos = new BlockPos(1, 1, 2);
        BlockPos relayAPos = new BlockPos(4, 1, 2);
        BlockPos relayBPos = new BlockPos(7, 1, 2);
        BlockPos batteryPos = new BlockPos(10, 1, 2);
        BlockPos receiverPos = new BlockPos(9, 1, 2);
        BlockPos coilPos = new BlockPos(6, 1, 5);

        helper.setBlock(transmitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(relayAPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(relayBPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(coilPos, BlockRegistry.EXCITATION_COIL.get());

        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack wand = new ItemStack(ItemRegistry.MERCURIAL_WAND.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);

        // 1. Transmitter -> Relay A (sender first, target second).
        useWandOn(helper, player, wand, transmitterPos);
        helper.assertTrue(MercurialWandItem.getPendingLink(wand) != null, "First click must store pending link");
        useWandOn(helper, player, wand, relayAPos);
        helper.assertTrue(MercurialWandItem.getPendingLink(wand) == null, "Second click must clear pending link");
        var transmitter = helper.getBlockEntity(transmitterPos, MercuryFluxTransmitterBlockEntity.class);
        helper.assertTrue(helper.absolutePos(relayAPos).equals(transmitter.getBeamTargetPos()),
                "Transmitter must be linked to relay A");

        // 2. Relay A -> Relay B (directional: first clicked sends to second clicked).
        useWandOn(helper, player, wand, relayAPos);
        useWandOn(helper, player, wand, relayBPos);
        var relayA = helper.getBlockEntity(relayAPos, MercuryFluxRelayBlockEntity.class);
        var relayB = helper.getBlockEntity(relayBPos, MercuryFluxRelayBlockEntity.class);
        helper.assertTrue(helper.absolutePos(relayBPos).equals(relayA.getBeamTargetPos()),
                "Relay A must be linked to relay B");
        helper.assertTrue(relayB.getBeamTargetPos() == null, "Relay B must not be linked back to relay A");

        // 3. Loop prevention: Relay B -> Relay A must be rejected.
        useWandOn(helper, player, wand, relayBPos);
        useWandOn(helper, player, wand, relayAPos);
        helper.assertTrue(relayB.getBeamTargetPos() == null, "Loop link from relay B to relay A must be rejected");
        // Cancel pending link with sneak-click.
        player.setShiftKeyDown(true);
        useWandOn(helper, player, wand, relayBPos);
        player.setShiftKeyDown(false);
        helper.assertTrue(MercurialWandItem.getPendingLink(wand) == null, "Sneak-click must cancel pending link");

        // 4. Receiver -> Relay B (reverse order: target first, sender second).
        useWandOn(helper, player, wand, receiverPos);
        useWandOn(helper, player, wand, relayBPos);
        helper.assertTrue(helper.absolutePos(receiverPos).equals(relayB.getBeamTargetPos()),
                "Clicking receiver then relay B must link relay B -> receiver");

        // 5. Excitation coil -> Receiver (both orders work).
        useWandOn(helper, player, wand, coilPos);
        useWandOn(helper, player, wand, receiverPos);
        var coil = helper.getBlockEntity(coilPos, ExcitationCoilBlockEntity.class);
        helper.assertTrue(helper.absolutePos(receiverPos).equals(coil.getBeamTargetPos()),
                "Clicking excitation coil then receiver must link coil -> receiver");

        // Retarget coil by clicking relay A then coil (target first, sender second).
        useWandOn(helper, player, wand, relayAPos);
        useWandOn(helper, player, wand, coilPos);
        helper.assertTrue(helper.absolutePos(relayAPos).equals(coil.getBeamTargetPos()),
                "Clicking relay A then excitation coil must link coil -> relay A");

        // 6. Retargeting an already-linked transmitter and relay via the wand.
        useWandOn(helper, player, wand, transmitterPos);
        useWandOn(helper, player, wand, relayBPos);
        helper.assertTrue(helper.absolutePos(relayBPos).equals(transmitter.getBeamTargetPos()),
                "Wand must retarget transmitter from relay A to relay B");
        useWandOn(helper, player, wand, relayAPos);
        useWandOn(helper, player, wand, receiverPos);
        helper.assertTrue(helper.absolutePos(receiverPos).equals(relayA.getBeamTargetPos()),
                "Wand must retarget relay A from relay B to receiver");

        // 7. Transmitter and relay block items no longer intercept attacks for click-before-place targeting.
        BlockPos absReceiver = helper.absolutePos(receiverPos);
        BlockState receiverState = helper.getBlockState(receiverPos);
        ItemStack transmitterStack = new ItemStack(ItemRegistry.MERCURY_FLUX_TRANSMITTER.get());
        ItemStack relayStack = new ItemStack(ItemRegistry.MERCURY_FLUX_RELAY.get());
        helper.assertTrue(transmitterStack.getItem().canDestroyBlock(transmitterStack, receiverState, helper.getLevel(), absReceiver, player),
                "Transmitter item must not block attacking a receiver");
        helper.assertTrue(relayStack.getItem().canDestroyBlock(relayStack, receiverState, helper.getLevel(), absReceiver, player),
                "Relay item must not block attacking a receiver");

        helper.succeed();
    }

    private static void useWandOn(GameTestHelper helper, Player player,
                                  ItemStack wand, BlockPos relPos) {
        BlockPos absPos = helper.absolutePos(relPos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        wand.getItem().onItemUseFirst(wand, new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    // --- Helpers ---

    private static List<Vec3> aimingDirections() {
        List<Vec3> directions = new ArrayList<>();
        directions.add(new Vec3(0, 1, 0));
        directions.add(new Vec3(0, -1, 0));
        directions.add(new Vec3(1, 0, 0));
        directions.add(new Vec3(-1, 0, 0));
        directions.add(new Vec3(0, 0, 1));
        directions.add(new Vec3(0, 0, -1));
        for (int elevation = -60; elevation <= 60; elevation += 30) {
            double cosElevation = Math.cos(Math.toRadians(elevation));
            double sinElevation = Math.sin(Math.toRadians(elevation));
            for (int azimuth = 0; azimuth < 360; azimuth += 45) {
                double radians = Math.toRadians(azimuth);
                directions.add(new Vec3(cosElevation * Math.cos(radians), sinElevation, cosElevation * Math.sin(radians)));
            }
        }
        directions.add(new Vec3(1, 0.001, 0));
        directions.add(new Vec3(0.3, 0.3, 0.3));
        return directions;
    }

    private static float quaternionAngle(Quaternionf first, Quaternionf second) {
        float dot = Math.abs(first.x * second.x + first.y * second.y + first.z * second.z + first.w * second.w);
        dot = Math.max(-1.0F, Math.min(1.0F, dot));
        return 2.0F * (float) Math.acos(dot);
    }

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

}
