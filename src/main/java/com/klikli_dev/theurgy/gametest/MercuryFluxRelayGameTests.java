// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxClientAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterSelectedPoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterStatus;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxrelay.MercuryFluxRelayGeometry;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlockEntity;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasLeafNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsColourSetter;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.Wire;
import com.klikli_dev.theurgy.logistics.WireEndPoint;
import com.klikli_dev.theurgy.logistics.Wires;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class MercuryFluxRelayGameTests {

    private static final BlockPos RELAY_POS = new BlockPos(2, 2, 2);
    private static final BlockPos BATTERY_POS = new BlockPos(8, 1, 2);

    // --- Placement & Facing ---

    public static void placementWithFacing(GameTestHelper helper) {
        helper.setBlock(RELAY_POS, BlockRegistry.MERCURY_FLUX_RELAY.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));

        helper.assertBlockPresent(BlockRegistry.MERCURY_FLUX_RELAY.get(), RELAY_POS);
        helper.assertBlockProperty(RELAY_POS, BlockStateProperties.FACING, Direction.UP);
        var relay = helper.getBlockEntity(RELAY_POS, MercuryFluxRelayBlockEntity.class);
        helper.assertTrue(relay != null, "Relay block entity should exist");
        helper.assertTrue(BlockRegistry.MERCURY_FLUX_EMITTER.get() instanceof HasWireEndPoint,
                "Emitter must remain a wire endpoint");
        helper.assertTrue(!(BlockRegistry.MERCURY_FLUX_RELAY.get() instanceof HasWireEndPoint),
                "Relay must not be a wire endpoint");
        helper.assertTrue(!HasLeafNodeBehaviour.class.isInstance(relay),
                "Relay must not be a logistics leaf node");
        helper.assertTrue(!LogisticsColourSetter.class.isInstance(relay),
                "Relay must not have a dye colour");

        int index = 0;
        for (Direction facing : Direction.values()) {
            BlockPos pos = new BlockPos(2 + index * 2, 2, 8);
            index++;
            helper.setBlock(pos.relative(facing.getOpposite()), Blocks.STONE);
            helper.setBlock(pos, BlockRegistry.MERCURY_FLUX_RELAY.get()
                    .defaultBlockState().setValue(BlockStateProperties.FACING, facing));
            helper.assertBlockProperty(pos, BlockStateProperties.FACING, facing);
            VoxelShape shape = MercuryFluxRelayGeometry.shapeFor(facing);
            helper.assertTrue(!shape.isEmpty(), "Relay shape must not be empty for " + facing);
            Vec3 base = MercuryFluxTransporterGeometry.toBlockLocal(facing, new Vec3(0, 0, 0));
            Vec3 centre = MercuryFluxTransporterGeometry.toBlockLocal(facing, new Vec3(0, 8, 0));
            helper.assertTrue(containsWithTolerance(shape, base), "Relay shape must cover the base for " + facing);
            helper.assertTrue(containsWithTolerance(shape, centre), "Relay shape must cover the centre for " + facing);
            Vec3 terminal = MercuryFluxTransporterGeometry.wireTerminalLocal(facing);
            assertInsideBlock(helper, terminal, "wire terminal " + facing);
            Vec3 tip = MercuryFluxAim.tipLocal(facing, new Quaternionf(), MercuryFluxRelayGeometry.HEAD_TIP_DISTANCE_PX);
            Vec3 lens = MercuryFluxAim.tipLocal(facing, new Quaternionf(), MercuryFluxRelayGeometry.RECEIVER_LENS_DISTANCE_PX);
            assertInsideBlock(helper, tip, "rest beam tip " + facing);
            assertInsideBlock(helper, lens, "rest receiver lens " + facing);
        }
        helper.succeed();
    }

    // --- Transfer, rate and conservation ---

    public static void transferAndRate(GameTestHelper helper) {
        BlockPos relayPos = new BlockPos(2, 2, 4);
        BlockPos batteryPos = new BlockPos(10, 1, 4);
        BlockPos receiverPos = new BlockPos(9, 1, 4);
        helper.setBlock(relayPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var relay = helper.getBlockEntity(relayPos, MercuryFluxRelayBlockEntity.class);
            relay.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            relay.mercuryFluxHandler.set(1000);
            long start = helper.getLevel().getGameTime();
            helper.runAfterDelay(20, () -> {
                var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
                long elapsed = Math.max(1, helper.getLevel().getGameTime() - start);
                double moved = battery.getBankStoredFlux();
                helper.assertTrue(moved > 0, "Relay must move flux, moved=" + moved);
                double rate = moved / (double) elapsed;
                helper.assertTrue(rate >= 32.0 && rate <= 48.0, "Relay rate should be about 40 flux/t, got " + rate);
                int remaining = relay.mercuryFluxHandler.getAmountAsInt();
                int buffered = receiver.fluxHandler.getAmountAsInt();
                helper.assertTrue(moved + buffered + remaining == 1000,
                        "No flux may be lost or created: " + moved + " + " + buffered + " + " + remaining);
                helper.assertTrue(relay.getFlowRatePerTick() == 40, "Active flow display should be 40 flux/t, got " + relay.getFlowRatePerTick());
                helper.assertTrue(relay.getStatus() == MercuryFluxTransporterStatus.ACTIVE, "Relay should be active, got " + relay.getStatus());
                helper.succeed();
            });
        });
    }

    // --- Mixed emitter/relay chain ---

    public static void emitterToRelayToRelayToBatteryBank(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 2);
        BlockPos relay1Pos = new BlockPos(7, 2, 5);
        BlockPos relay2Pos = new BlockPos(10, 2, 9);
        BlockPos bankA = new BlockPos(13, 1, 12);
        BlockPos bankB = new BlockPos(14, 1, 12);
        BlockPos receiverPos = new BlockPos(12, 1, 12);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(relay1Pos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(relay2Pos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(bankA, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(bankB, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            var relay1 = helper.getBlockEntity(relay1Pos, MercuryFluxRelayBlockEntity.class);
            var relay2 = helper.getBlockEntity(relay2Pos, MercuryFluxRelayBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relay1Pos))));
            relay1.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relay2Pos))));
            relay2.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            emitter.mercuryFluxHandler.set(1000);
        });

        helper.succeedWhen(() -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            var relay1 = helper.getBlockEntity(relay1Pos, MercuryFluxRelayBlockEntity.class);
            var relay2 = helper.getBlockEntity(relay2Pos, MercuryFluxRelayBlockEntity.class);
            var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
            var battery = helper.getBlockEntity(bankA, MercuryFluxBatteryBlockEntity.class);
            long total = battery.getBankStoredFlux() + receiver.fluxHandler.getAmountAsInt()
                    + emitter.mercuryFluxHandler.getAmountAsInt()
                    + relay1.mercuryFluxHandler.getAmountAsInt() + relay2.mercuryFluxHandler.getAmountAsInt();
            helper.assertTrue(battery.getBankStoredFlux() > 0, "Flux should relay emitter -> relay -> relay -> battery bank");
            helper.assertTrue(battery.getBankBlockCount() == 2, "Battery bank should have both blocks");
            helper.assertTrue(total == 1000, "Mixed chain must conserve flux, total=" + total);
            helper.assertTrue(relay1.getReceivingSenderPos() != null
                            && relay1.getReceivingSenderPos().equals(helper.absolutePos(emitterPos)),
                    "First relay should receive from the emitter");
            helper.assertTrue(relay2.getReceivingSenderPos() != null
                            && relay2.getReceivingSenderPos().equals(helper.absolutePos(relay1Pos)),
                    "Second relay should receive from the first relay");
        });
    }

    // --- Mixed loops ---

    public static void mixedLoopsRejected(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 2);
        BlockPos relayA = new BlockPos(10, 2, 6);
        BlockPos relayB = new BlockPos(6, 2, 12);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(relayA, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(relayB, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            var a = helper.getBlockEntity(relayA, MercuryFluxRelayBlockEntity.class);
            var b = helper.getBlockEntity(relayB, MercuryFluxRelayBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relayA))));
            a.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterPos))));
            emitter.mercuryFluxHandler.set(1000);
            helper.runAfterDelay(12, () -> {
                helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.LOOP,
                        "Emitter <-> relay loop must be neutralised, got " + emitter.getStatus());
                helper.assertTrue(a.getStatus() == MercuryFluxTransporterStatus.LOOP,
                        "Relay <-> emitter loop must be neutralised, got " + a.getStatus());
                helper.assertTrue(emitter.mercuryFluxHandler.getAmountAsInt() == 1000, "Loop must not move flux");
                helper.assertTrue(a.mercuryFluxHandler.getAmountAsInt() == 0, "Loop must not move flux");
                // Longer mixed loop emitter -> relay A -> relay B -> emitter.
                emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relayA))));
                a.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relayB))));
                b.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(emitterPos))));
                helper.runAfterDelay(12, () -> {
                    helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.LOOP,
                            "Longer mixed loop must be neutralised, got " + emitter.getStatus());
                    helper.assertTrue(a.getStatus() == MercuryFluxTransporterStatus.LOOP,
                            "Longer mixed loop must be neutralised, got " + a.getStatus());
                    helper.assertTrue(b.getStatus() == MercuryFluxTransporterStatus.LOOP,
                            "Longer mixed loop must be neutralised, got " + b.getStatus());
                    helper.assertTrue(emitter.mercuryFluxHandler.getAmountAsInt() == 1000, "Longer loop must not move flux");
                    helper.assertTrue(a.mercuryFluxHandler.getAmountAsInt() == 0 && b.mercuryFluxHandler.getAmountAsInt() == 0,
                            "Longer loop must not move flux between transporters");
                    helper.succeed();
                });
            });
        });
    }

    // --- Receiving source selection ---

    public static void receivingSourceChosenKeptSwitchedAndExpired(GameTestHelper helper) {
        BlockPos relayPos = new BlockPos(8, 2, 6);
        BlockPos senderA = new BlockPos(2, 2, 6);
        BlockPos senderB = new BlockPos(8, 2, 12);
        BlockPos batteryPos = new BlockPos(13, 1, 6);
        BlockPos receiverPos = new BlockPos(12, 1, 6);
        BlockPos redstoneA = new BlockPos(1, 2, 6);
        BlockPos redstoneB = new BlockPos(7, 2, 12);
        helper.setBlock(senderA, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(senderB, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(relayPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var a = helper.getBlockEntity(senderA, MercuryFluxEmitterBlockEntity.class);
            var b = helper.getBlockEntity(senderB, MercuryFluxEmitterBlockEntity.class);
            var relay = helper.getBlockEntity(relayPos, MercuryFluxRelayBlockEntity.class);
            a.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relayPos))));
            b.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relayPos))));
            relay.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            a.mercuryFluxHandler.set(1000);
            helper.runAfterDelay(8, () -> {
                helper.assertTrue(helper.absolutePos(senderA).equals(relay.getReceivingSenderPos()),
                        "Relay should initially receive from sender A, got " + relay.getReceivingSenderPos());
                //Second sender feeds too; the current one stays while it is active.
                b.mercuryFluxHandler.set(1000);
                helper.runAfterDelay(10, () -> {
                    helper.assertTrue(helper.absolutePos(senderA).equals(relay.getReceivingSenderPos()),
                            "Current sender must be kept while active, got " + relay.getReceivingSenderPos());
                    //Stop A with redstone; B keeps feeding and should take over after the grace period.
                    helper.setBlock(redstoneA, Blocks.REDSTONE_BLOCK);
                    helper.runAfterDelay(MercuryFluxRelayBlockEntity.RECEIVER_GRACE_TICKS + 10, () -> {
                        helper.assertTrue(helper.absolutePos(senderB).equals(relay.getReceivingSenderPos()),
                                "Receiver should switch to active sender B, got " + relay.getReceivingSenderPos());
                        //Stop B as well; with no active sender the receiver expires.
                        helper.setBlock(redstoneB, Blocks.REDSTONE_BLOCK);
                        helper.runAfterDelay(MercuryFluxRelayBlockEntity.RECEIVER_GRACE_TICKS + 10, () -> {
                            helper.assertTrue(relay.getReceivingSenderPos() == null,
                                    "Receiver source should expire when all senders stop, got " + relay.getReceivingSenderPos());
                            helper.succeed();
                        });
                    });
                });
            });
        });
    }

    public static void receivingSourceExpiresOnUnlinkRemovedAndUnload(GameTestHelper helper) {
        BlockPos relayPos = new BlockPos(8, 2, 6);
        BlockPos senderPos = new BlockPos(2, 2, 6);
        BlockPos batteryPos = new BlockPos(13, 1, 6);
        BlockPos receiverPos = new BlockPos(12, 1, 6);
        helper.setBlock(senderPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(relayPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var sender = helper.getBlockEntity(senderPos, MercuryFluxRelayBlockEntity.class);
            var relay = helper.getBlockEntity(relayPos, MercuryFluxRelayBlockEntity.class);
            sender.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relayPos))));
            relay.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            sender.mercuryFluxHandler.set(1000);
            helper.runAfterDelay(8, () -> {
                helper.assertTrue(helper.absolutePos(senderPos).equals(relay.getReceivingSenderPos()),
                        "Relay should receive from the relay sender");
                //Unlink the sender.
                sender.setSelectedPoints(List.of());
                helper.runAfterDelay(2, () -> {
                    helper.assertTrue(relay.getReceivingSenderPos() == null,
                            "Unlinked sender must expire, got " + relay.getReceivingSenderPos());
                    //Re-link and feed, then remove the sender block.
                    sender.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relayPos))));
                    sender.mercuryFluxHandler.set(1000);
                    helper.runAfterDelay(8, () -> {
                        helper.assertTrue(helper.absolutePos(senderPos).equals(relay.getReceivingSenderPos()),
                                "Relay should receive again after re-link");
                        helper.setBlock(senderPos, Blocks.AIR);
                        helper.runAfterDelay(2, () -> {
                            helper.assertTrue(relay.getReceivingSenderPos() == null,
                                    "Removed sender must expire, got " + relay.getReceivingSenderPos());
                            //Reload the relay with a sender in an unloaded chunk.
                            BlockPos unloadedSender = helper.absolutePos(relayPos).offset(100000, 0, 0);
                            var registries = helper.getLevel().registryAccess();
                            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
                            output.putLong("receivingSender", unloadedSender.asLong());
                            relay.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
                            helper.runAfterDelay(2, () -> {
                                helper.assertTrue(relay.getReceivingSenderPos() == null,
                                        "Unloaded sender must expire, got " + relay.getReceivingSenderPos());
                                helper.succeed();
                            });
                        });
                    });
                });
            });
        });
    }

    // --- Redstone ---

    public static void redstoneDisablesAndResumes(GameTestHelper helper) {
        BlockPos relayPos = new BlockPos(2, 2, 4);
        BlockPos batteryPos = new BlockPos(8, 1, 4);
        BlockPos receiverPos = new BlockPos(7, 1, 4);
        BlockPos redstonePos = new BlockPos(1, 2, 4);
        helper.setBlock(new BlockPos(2, 1, 4), Blocks.STONE);
        helper.setBlock(relayPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(redstonePos, Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(1, () -> {
            var relay = helper.getBlockEntity(relayPos, MercuryFluxRelayBlockEntity.class);
            relay.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            relay.mercuryFluxHandler.set(1000);
            helper.runAfterDelay(10, () -> {
                var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(battery.getBankStoredFlux() == 0, "Redstone signal must switch the relay off");
                helper.assertTrue(relay.getStatus() == MercuryFluxTransporterStatus.DISABLED,
                        "Status should be DISABLED, got " + relay.getStatus());
                helper.destroyBlock(redstonePos);
                helper.succeedWhen(() -> helper.assertTrue(battery.getBankStoredFlux() > 0,
                        "Removing redstone must resume relay transfer"));
            });
        });
    }

    // --- Relay is beam-only: no wire endpoint ---

    public static void wireCannotAttachAndLegacyWireRemoved(GameTestHelper helper) {
        BlockPos connectorPos = new BlockPos(2, 2, 4);
        BlockPos relayPos = new BlockPos(8, 2, 4);
        BlockPos legacyNodePos = new BlockPos(4, 2, 4);
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(legacyNodePos, BlockRegistry.LOGISTICS_CONNECTION_NODE.get());

        var level = helper.getLevel();
        BlockPos connectorAbs = helper.absolutePos(connectorPos);
        BlockPos relayAbs = helper.absolutePos(relayPos);
        BlockPos nodeAbs = helper.absolutePos(legacyNodePos);

        // Simulate an existing world where a wire was attached to the relay before it became beam-only.
        Wires.get(level).addWire(new Wire(nodeAbs, relayAbs));
        Logistics.get().add(GlobalPos.of(level.dimension(), nodeAbs), GlobalPos.of(level.dimension(), relayAbs));

        helper.setBlock(relayPos, BlockRegistry.MERCURY_FLUX_RELAY.get());

        helper.runAfterDelay(1, () -> {
            helper.assertTrue(Wires.get(level).getWires(relayAbs).isEmpty(),
                    "Legacy wire attached to a relay must be removed on load");
            helper.assertTrue(Logistics.get().getNetwork(GlobalPos.of(level.dimension(), relayAbs)) == null,
                    "Old relay node must be removed from the logistics graph");
            boolean droppedWire = false;
            for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class,
                    new AABB(relayAbs).inflate(2.0))) {
                if (entity.getItem().is(ItemRegistry.COPPER_WIRE.get()) && entity.getItem().getCount() >= 1) {
                    droppedWire = true;
                    break;
                }
            }
            helper.assertTrue(droppedWire, "Removed legacy relay wire must drop as a copper wire item");

            // A wire cannot be started on a relay and cannot be connected to one either.
            var player = helper.makeMockPlayer(GameType.CREATIVE);
            player.getAbilities().instabuild = true;
            var stack = new ItemStack(ItemRegistry.COPPER_WIRE.get(), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            helper.useBlock(relayPos, player, centeredHitResult(helper, relayPos));
            helper.assertTrue(WireEndPoint.load(player.getMainHandItem()) == null,
                    "Clicking a relay with a wire must not store a wire start point");
            helper.assertTrue(player.getMainHandItem().getCount() == 2,
                    "Failed wire click on a relay must not consume the wire");

            helper.useBlock(connectorPos, player, centeredHitResult(helper, connectorPos));
            helper.assertTrue(WireEndPoint.load(player.getMainHandItem()) != null,
                    "Clicking a connector with a wire must still store a start point");
            helper.useBlock(relayPos, player, centeredHitResult(helper, relayPos));
            helper.assertTrue(Wires.get(level).getWire(connectorAbs, relayAbs) == null,
                    "A wire must not connect to a relay");
            helper.assertTrue(Wires.get(level).getWire(relayAbs, connectorAbs) == null,
                    "A wire must not connect to a relay in either order");
            helper.succeed();
        });
    }

    public static void oldRelayDataLoadsAndBeamStillWorks(GameTestHelper helper) {
        BlockPos relayPos = new BlockPos(2, 2, 4);
        BlockPos batteryPos = new BlockPos(8, 1, 4);
        BlockPos receiverPos = new BlockPos(7, 1, 4);
        helper.setBlock(relayPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        var relay = helper.getBlockEntity(relayPos, MercuryFluxRelayBlockEntity.class);
        var registries = helper.getLevel().registryAccess();

        // Old relay save with former wire leaf node fields and a wand-disabled flag.
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        ValueOutput fluxOutput = output.child("mercuryFluxHandler");
        fluxOutput.putInt("energy", 1000);
        output.store("selectedPoints", MercuryFluxTransporterSelectedPoint.LIST_CODEC,
                List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
        output.putBoolean("enabled", false);
        output.putBoolean("legacyDisabled", true);
        output.putInt("frequency", 5);
        output.storeNullable("colour", DyeColor.CODEC, DyeColor.RED);
        output.store("targets", Codec.LONG.listOf(), List.of(helper.absolutePos(receiverPos).asLong()));
        output.putInt("directionOverride", Direction.UP.get3DDataValue());

        relay.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
        helper.assertTrue(relay.mercuryFluxHandler.getAmountAsInt() == 1000, "Old relay data must load its flux");
        helper.assertTrue(relay.getSelectedPoints().size() == 1, "Old relay data must load its target");
        helper.assertTrue(!MercuryFluxTransporterStatus.DISABLED.equals(relay.validateConfiguration()),
                "Old wand-disabled relay must not be stuck off");

        helper.succeedWhen(() -> {
            var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(battery.getBankStoredFlux() > 0,
                    "Relay loaded from old data must still transfer flux by beam");
            helper.assertTrue(relay.getStatus() == MercuryFluxTransporterStatus.ACTIVE,
                    "Old-data relay should become active once the beam transfers");
        });
    }

    // --- Persistence ---

    public static void saveLoadPreservesReceivingSender(GameTestHelper helper) {
        BlockPos senderPos = new BlockPos(2, 2, 4);
        BlockPos relayPos = new BlockPos(8, 2, 4);
        BlockPos targetPos = new BlockPos(13, 1, 4);
        BlockPos receiverPos = new BlockPos(12, 1, 4);
        helper.setBlock(senderPos, BlockRegistry.MERCURY_FLUX_EMITTER.get());
        helper.setBlock(relayPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        helper.setBlock(targetPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var sender = helper.getBlockEntity(senderPos, MercuryFluxEmitterBlockEntity.class);
            var relay = helper.getBlockEntity(relayPos, MercuryFluxRelayBlockEntity.class);
            sender.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(relayPos))));
            relay.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            sender.mercuryFluxHandler.set(1000);
            relay.mercuryFluxHandler.set(321);
            helper.runAfterDelay(8, () -> {
                helper.assertTrue(relay.getReceivingSenderPos() != null, "Relay should be receiving before save");
                var registries = helper.getLevel().registryAccess();
                CompoundTag saved = relay.saveWithoutMetadata(registries);
                helper.assertTrue(!saved.contains("colour") && !saved.contains("targets")
                                && !saved.contains("legacyDisabled") && !saved.contains("enabled"),
                        "Relay saves must not write wire leaf node fields");
                var detached = new MercuryFluxRelayBlockEntity(helper.absolutePos(relayPos), relay.getBlockState());
                detached.setLevel(helper.getLevel());
                detached.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
                helper.assertTrue(detached.mercuryFluxHandler.getAmountAsInt() >= 321, "Save/load must preserve flux buffer");
                helper.assertTrue(detached.getSelectedPoints().size() == 1
                                && detached.getSelectedPoints().getFirst().getBlockPos().equals(helper.absolutePos(receiverPos)),
                        "Save/load must preserve selected target");
                helper.assertTrue(helper.absolutePos(senderPos).equals(detached.getReceivingSenderPos()),
                        "Save/load must preserve receiving sender, got " + detached.getReceivingSenderPos());
                helper.succeed();
            });
        });
    }

    // --- Aiming maths ---

    public static void aimingMath(GameTestHelper helper) {
        List<Vec3> directions = aimingDirections();
        Vec3 blockCentre = new Vec3(0.5, 0.5, 0.5);
        Vector3f modelUp = new Vector3f(0.0F, 1.0F, 0.0F);
        Vector3f modelPosX = new Vector3f(1.0F, 0.0F, 0.0F);

        for (Direction facing : Direction.values()) {
            for (Vec3 targetDirection : directions) {
                Vec3 normalized = targetDirection.normalize();
                Quaternionf head = MercuryFluxAim.headOrientation(facing, targetDirection);
                Vec3 tip = MercuryFluxAim.tipLocal(facing, head, MercuryFluxRelayGeometry.HEAD_TIP_DISTANCE_PX);
                Vec3 expectedTip = blockCentre.add(normalized.scale(MercuryFluxRelayGeometry.HEAD_TIP_DISTANCE_PX / 16.0));
                helper.assertTrue(tip.distanceTo(expectedTip) < 1.0e-4,
                        "Head tip must point at target for facing " + facing + " direction " + targetDirection
                                + ": expected " + expectedTip + " got " + tip);

                Vector3f euler = MercuryFluxAim.toGeckoLibEuler(head);
                Quaternionf rebuilt = MercuryFluxAim.fromGeckoLibEuler(euler.x, euler.y, euler.z);
                Vec3 rebuiltTip = MercuryFluxAim.tipLocal(facing, rebuilt, MercuryFluxRelayGeometry.HEAD_TIP_DISTANCE_PX);
                helper.assertTrue(rebuiltTip.distanceTo(expectedTip) < 1.0e-3,
                        "GeckoLib Euler decomposition must preserve head aim for " + facing + " direction " + targetDirection);

                for (Vec3 targetForReceiver : directions) {
                    Quaternionf receiver = MercuryFluxAim.receiverOrientation(facing, targetDirection, targetForReceiver);
                    Vec3 lens = MercuryFluxAim.tipLocal(facing, receiver, MercuryFluxRelayGeometry.RECEIVER_LENS_DISTANCE_PX);
                    Vec3 expectedLens = blockCentre.add(normalized.scale(MercuryFluxRelayGeometry.RECEIVER_LENS_DISTANCE_PX / 16.0));
                    helper.assertTrue(lens.distanceTo(expectedLens) < 1.0e-4,
                            "Receiver lens must point at sender for facing " + facing + " sender " + targetDirection);

                    Vector3f r = MercuryFluxAim.toModelDirection(facing, targetDirection);
                    Vector3f h = MercuryFluxAim.toModelDirection(facing, targetForReceiver);
                    Vector3f expectedAxis = new Vector3f(r).cross(h);
                    if (expectedAxis.lengthSquared() < 1.0e-6F) {
                        expectedAxis.set(r).cross(modelUp);
                    }
                    if (expectedAxis.lengthSquared() < 1.0e-6F) {
                        expectedAxis.set(modelPosX);
                    }
                    expectedAxis.normalize();
                    if (expectedAxis.y < 0.0F) {
                        expectedAxis.negate();
                    }
                    Vector3f expectedZ = new Vector3f(expectedAxis).cross(r).normalize();
                    Vector3f localX = receiver.transform(new Vector3f(1.0F, 0.0F, 0.0F)).normalize();
                    Vector3f localY = receiver.transform(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
                    Vector3f localZ = receiver.transform(new Vector3f(0.0F, 0.0F, 1.0F)).normalize();
                    helper.assertTrue(localX.dot(expectedAxis) > 0.999F,
                            "Receiver local +x must be the arc axis a for facing " + facing
                                    + " sender " + targetDirection + " target " + targetForReceiver);
                    helper.assertTrue(localY.dot(r) > 0.999F,
                            "Receiver local +y must point at sender (r) for facing " + facing);
                    helper.assertTrue(localZ.dot(expectedZ) > 0.999F,
                            "Receiver local +z must be cross(a,r) for facing " + facing);

                    Vector3f receiverEuler = MercuryFluxAim.toGeckoLibEuler(receiver);
                    Quaternionf receiverRebuilt = MercuryFluxAim.fromGeckoLibEuler(
                            receiverEuler.x, receiverEuler.y, receiverEuler.z);
                    Vec3 rebuiltLens = MercuryFluxAim.tipLocal(facing, receiverRebuilt,
                            MercuryFluxRelayGeometry.RECEIVER_LENS_DISTANCE_PX);
                    helper.assertTrue(rebuiltLens.distanceTo(expectedLens) < 1.0e-3,
                            "GeckoLib Euler decomposition must preserve receiver roll/aim for facing " + facing);
                }
            }
        }
        helper.succeed();
    }

    public static void aimingAnimation(GameTestHelper helper) {
        BlockPos posA = new BlockPos(4, 2, 4);
        BlockPos posB = new BlockPos(8, 2, 8);
        BlockPos target1 = new BlockPos(10, 2, 4);
        BlockPos target2 = new BlockPos(4, 2, 10);
        BlockState state = BlockRegistry.MERCURY_FLUX_RELAY.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.UP);
        var relayA = new MercuryFluxRelayBlockEntity(helper.absolutePos(posA), state);
        relayA.setLevel(helper.getLevel());
        relayA.setSelectedPointsClient(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(target1))));
        var relayB = new MercuryFluxRelayBlockEntity(helper.absolutePos(posA), state);
        relayB.setLevel(helper.getLevel());
        relayB.setSelectedPointsClient(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(target1))));

        //First update after loading snaps straight to the target.
        MercuryFluxClientAim.forget(relayA);
        MercuryFluxClientAim.forget(relayB);
        var snapped = MercuryFluxClientAim.update(relayA, 0.0);
        MercuryFluxClientAim.update(relayB, 0.0);
        helper.assertTrue(!snapped.receiverVisible(), "Receiver must be hidden without a sender");
        Quaternionf expectedHead = MercuryFluxAim.headOrientation(Direction.UP,
                Vec3.atCenterOf(helper.absolutePos(target1)).subtract(Vec3.atCenterOf(helper.absolutePos(posA))));
        helper.assertTrue(quaternionAngle(snapped.headOrientation(), expectedHead) < 1.0e-4F,
                "First update after loading must snap head to target");

        //Time-based turning: two half steps and one full step reach the same orientation.
        for (var relay : List.of(relayA, relayB)) {
            relay.setSelectedPointsClient(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(target2))));
        }
        Quaternionf oneStep = MercuryFluxClientAim.update(relayA, 0.1).headOrientation();
        MercuryFluxClientAim.update(relayB, 0.05);
        Quaternionf twoSteps = MercuryFluxClientAim.update(relayB, 0.1).headOrientation();
        helper.assertTrue(quaternionAngle(oneStep, twoSteps) < 0.05F,
                "Frame-rate split must produce a close orientation, one=" + oneStep + " two=" + twoSteps);
        Quaternionf desired = MercuryFluxAim.headOrientation(Direction.UP,
                Vec3.atCenterOf(helper.absolutePos(target2)).subtract(Vec3.atCenterOf(helper.absolutePos(posA))));
        helper.assertTrue(quaternionAngle(oneStep, desired) > 1.0e-3F, "Head should turn smoothly, not snap on target change");

        //Receiver snaps to the sender on first update after loading, and swings out otherwise.
        relayB.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
                writeSender(helper, helper.absolutePos(posB)).buildResult()));
        MercuryFluxClientAim.forget(relayB);
        var withSender = MercuryFluxClientAim.update(relayB, 6.0);
        helper.assertTrue(withSender.receiverVisible(), "Receiver must be visible with a sender");
        Vec3 pivot = Vec3.atCenterOf(helper.absolutePos(posA));
        Vec3 expectedLens = pivot.add(Vec3.atCenterOf(helper.absolutePos(posB)).subtract(pivot).normalize()
                .scale(MercuryFluxRelayGeometry.RECEIVER_LENS_DISTANCE_PX / 16.0));
        Vec3 lens = MercuryFluxAim.tipWorld(helper.absolutePos(posA), Direction.UP,
                withSender.receiverOrientation(), MercuryFluxRelayGeometry.RECEIVER_LENS_DISTANCE_PX);
        helper.assertTrue(lens.distanceTo(expectedLens) < 1.0e-3,
                "First update after loading must snap receiver lens toward sender");
        MercuryFluxClientAim.clear();
        helper.succeed();
    }

    // --- Drops and recipe ---

    public static void dropsWithComponents(GameTestHelper helper) {
        BlockPos relayPos = new BlockPos(4, 2, 4);
        helper.setBlock(relayPos, BlockRegistry.MERCURY_FLUX_RELAY.get());
        var relay = helper.getBlockEntity(relayPos, MercuryFluxRelayBlockEntity.class);
        relay.mercuryFluxHandler.set(321);
        helper.getLevel().destroyBlock(helper.absolutePos(relayPos), true, null);
        helper.succeedWhen(() -> {
            boolean found = false;
            for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(helper.absolutePos(relayPos)).inflate(2.0))) {
                ItemStack stack = entity.getItem();
                if (stack.is(ItemRegistry.MERCURY_FLUX_RELAY.get())) {
                    int stored = stack.getOrDefault(DataComponentRegistry.MERCURY_FLUX_STORAGE.get(), -1);
                    helper.assertTrue(stored == 321, "Dropped relay should keep its flux component, got " + stored);
                    found = true;
                }
            }
            helper.assertTrue(found, "Breaking the relay must drop a relay item");
        });
    }

    public static void recipeCraftable(GameTestHelper helper) {
        List<ItemStack> ingredients = new ArrayList<>();
        ingredients.add(ItemStack.EMPTY);
        ingredients.add(new ItemStack(ItemRegistry.BRASS_INGOT.get()));
        ingredients.add(ItemStack.EMPTY);
        ingredients.add(new ItemStack(ItemRegistry.BRASS_INGOT.get()));
        ingredients.add(new ItemStack(ItemRegistry.MERCURY_FLUX_EMITTER.get()));
        ingredients.add(new ItemStack(ItemRegistry.BRASS_INGOT.get()));
        ingredients.add(ItemStack.EMPTY);
        ingredients.add(new ItemStack(ItemRegistry.BRASS_INGOT.get()));
        ingredients.add(ItemStack.EMPTY);
        var input = CraftingInput.of(3, 3, ingredients);
        var recipe = helper.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent(), "Expected a crafting recipe for the Mercury Flux Relay");
        var output = recipe.get().value().assemble(input);
        helper.assertTrue(output.is(ItemRegistry.MERCURY_FLUX_RELAY.get()) && output.getCount() == 1,
                "Relay recipe must produce one Mercury Flux Relay, got " + output);
        helper.succeed();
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

    private static TagValueOutput writeSender(GameTestHelper helper, BlockPos sender) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                helper.getLevel().registryAccess());
        output.putLong("receivingSender", sender.asLong());
        return output;
    }

    private static boolean containsWithTolerance(VoxelShape shape, Vec3 point) {
        AABB bounds = shape.bounds();
        double tolerance = 1.0e-4;
        return point.x >= bounds.minX - tolerance && point.x <= bounds.maxX + tolerance
                && point.y >= bounds.minY - tolerance && point.y <= bounds.maxY + tolerance
                && point.z >= bounds.minZ - tolerance && point.z <= bounds.maxZ + tolerance;
    }

    private static void assertInsideBlock(GameTestHelper helper, Vec3 point, String label) {
        helper.assertTrue(point.x >= -0.01 && point.x <= 1.01 && point.y >= -0.01 && point.y <= 1.01
                && point.z >= -0.01 && point.z <= 1.01, label + " must stay inside block bounds, got " + point);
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
