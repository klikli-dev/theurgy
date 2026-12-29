// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.render.inworldhud.provider.MercuryFluxInfrastructureInWorldHUDProvider;
import com.klikli_dev.theurgy.content.apparatus.mercurycatalyst.MercuryCatalystBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter.MercuryFluxEmitterBlockEntity;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;

public class MercuryFluxConnectorGameTests {

    // Catalyst at (1,2,2), connectorA at (2,2,2) facing EAST so it targets the catalyst to its WEST
    private static final BlockPos CATALYST_POS = new BlockPos(1, 2, 2);
    private static final BlockPos CONNECTOR_A_POS = new BlockPos(2, 2, 2);

    // Battery1 at (5,2,2), connectorB at (4,2,2) facing WEST so it targets the battery to its EAST
    private static final BlockPos CONNECTOR_B_POS = new BlockPos(4, 2, 2);
    private static final BlockPos BATTERY_1_POS = new BlockPos(5, 2, 2);

    // Battery2 at (5,2,4), connectorC at (4,2,4) facing WEST so it targets the battery to its EAST
    private static final BlockPos CONNECTOR_C_POS = new BlockPos(4, 2, 4);
    private static final BlockPos BATTERY_2_POS = new BlockPos(5, 2, 4);

    public static void placementAndDefaultState(GameTestHelper helper) {
        helper.setBlock(CONNECTOR_A_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));

        helper.assertBlockPresent(BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get(), CONNECTOR_A_POS);
        helper.assertBlockProperty(CONNECTOR_A_POS, BlockStateProperties.FACING, Direction.WEST);
        helper.assertBlockProperty(CONNECTOR_A_POS, LogisticsMercuryFluxConnectorBlock.ACTIVE, false);
        helper.succeed();
    }

    public static void bufferStartsEmpty(GameTestHelper helper) {
        helper.setBlock(CONNECTOR_A_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));

        helper.runAfterDelay(1, () -> {
            var be = helper.getBlockEntity(CONNECTOR_A_POS, LogisticsMercuryFluxConnectorBlockEntity.class);
            helper.assertTrue(
                    be.leafNode().buffer().getAmountAsInt() == 0,
                    "Connector buffer should start empty"
            );
        });

        helper.succeedWhen(() -> {
            var be = helper.getBlockEntity(CONNECTOR_A_POS, LogisticsMercuryFluxConnectorBlockEntity.class);
            helper.assertTrue(
                    be.leafNode().buffer().getAmountAsInt() == 0,
                    "Connector buffer should still be empty"
            );
        });
    }

    public static void exposesFluxCapability(GameTestHelper helper) {
        helper.setBlock(CONNECTOR_A_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));

        helper.runAfterDelay(1, () -> {
            var fluxStorage = helper.getLevel().getCapability(
                    CapabilityRegistry.MERCURY_FLUX_HANDLER,
                    helper.absolutePos(CONNECTOR_A_POS),
                    null
            );
            helper.assertTrue(fluxStorage != null, "Connector should expose MERCURY_FLUX_HANDLER capability");

            try (var tx = Transaction.openRoot()) {
                int received = fluxStorage.insert(500, tx);
                tx.commit();
                helper.assertTrue(received == 500, "Should be able to push 500 flux into connector buffer, got " + received);
            }

            var be = helper.getBlockEntity(CONNECTOR_A_POS, LogisticsMercuryFluxConnectorBlockEntity.class);
            helper.assertTrue(
                    be.leafNode().buffer().getAmountAsInt() == 500,
                    "Connector buffer should have 500 flux after push"
            );

            helper.succeed();
        });
    }

    public static void forwardsFluxFromCatalystToBattery(GameTestHelper helper) {
        helper.setBlock(CATALYST_POS, BlockRegistry.MERCURY_CATALYST.get());
        helper.setBlock(CONNECTOR_A_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(CONNECTOR_B_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(BATTERY_1_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        helper.runAfterDelay(1, () -> {
            var catalystBE = helper.getBlockEntity(CATALYST_POS, MercuryCatalystBlockEntity.class);
            catalystBE.inventory.set(0, ItemResource.of(new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1)), new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1).getCount());

            connectWithWire(helper, CONNECTOR_A_POS, CONNECTOR_B_POS);
        });

        helper.succeedWhen(() -> {
            var batteryBE = helper.getBlockEntity(BATTERY_1_POS, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(
                    batteryBE.mercuryFluxHandler.getAmountAsInt() > 0,
                    "Battery should have received flux forwarded through the logistics network"
            );
        });
    }

    public static void forwardsFluxToMultipleBatteries(GameTestHelper helper) {
        helper.setBlock(CATALYST_POS, BlockRegistry.MERCURY_CATALYST.get());
        helper.setBlock(CONNECTOR_A_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(CONNECTOR_B_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(BATTERY_1_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(CONNECTOR_C_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(BATTERY_2_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        helper.runAfterDelay(1, () -> {
            var catalystBE = helper.getBlockEntity(CATALYST_POS, MercuryCatalystBlockEntity.class);
            catalystBE.inventory.set(0, ItemResource.of(new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1)), new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1).getCount());

            connectWithWire(helper, CONNECTOR_A_POS, CONNECTOR_B_POS);
            connectWithWire(helper, CONNECTOR_A_POS, CONNECTOR_C_POS);
        });

        helper.succeedWhen(() -> {
            var cap1BE = helper.getBlockEntity(BATTERY_1_POS, MercuryFluxBatteryBlockEntity.class);
            var cap2BE = helper.getBlockEntity(BATTERY_2_POS, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(cap1BE.mercuryFluxHandler.getAmountAsInt() > 0,
                    "Battery 1 should have received flux through the logistics network");
            helper.assertTrue(cap2BE.mercuryFluxHandler.getAmountAsInt() > 0,
                    "Battery 2 should have received flux through the logistics network");
        });
    }

    /**
     * Two sinks receive equal shares, the per-target rate is about 40 flux/t and no flux is lost or created.
     */
    public static void rateFairDistributionAndConservation(GameTestHelper helper) {
        PlaceSinks layout = placeTwoSinks(helper);
        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, layout.connectorB(), layout.connectorA());
            connectWithWire(helper, layout.connectorA(), layout.connectorC());
            var connectorA = helper.getBlockEntity(layout.connectorA(), LogisticsMercuryFluxConnectorBlockEntity.class);
            insertFlux(connectorA.leafNode().buffer(), 4000);
            long start = helper.getLevel().getGameTime();
            helper.runAfterDelay(20, () -> {
                var cap2 = helper.getBlockEntity(layout.batteryB(), MercuryFluxBatteryBlockEntity.class);
                var cap3 = helper.getBlockEntity(layout.batteryC(), MercuryFluxBatteryBlockEntity.class);
                long elapsed = Math.max(1, helper.getLevel().getGameTime() - start);
                long moved = cap2.getBankStoredFlux() + cap3.getBankStoredFlux();
                double rate = moved / (double) elapsed;
                helper.assertTrue(rate >= 60.0 && rate <= 100.0,
                        "Connector should forward about 40 flux/t per target (two targets), got " + rate);
                helper.assertTrue(connectorA.getFlowRatePerTick() > 0, "Active connector should report flow");
                helper.succeedWhen(() -> {
                    var connector = helper.getBlockEntity(layout.connectorA(), LogisticsMercuryFluxConnectorBlockEntity.class);
                    var c2 = helper.getBlockEntity(layout.batteryB(), MercuryFluxBatteryBlockEntity.class);
                    var c3 = helper.getBlockEntity(layout.batteryC(), MercuryFluxBatteryBlockEntity.class);
                    long total = c2.getBankStoredFlux() + c3.getBankStoredFlux() + connector.leafNode().buffer().getAmountAsInt();
                    helper.assertTrue(total == 4000, "Connector must conserve flux, total=" + total);
                    helper.assertTrue(c2.getBankStoredFlux() == 2000 && c3.getBankStoredFlux() == 2000,
                            "Targets must receive fair equal shares, got " + c2.getBankStoredFlux() + " and " + c3.getBankStoredFlux());
                    helper.assertTrue(connector.leafNode().buffer().getAmountAsInt() == 0, "Buffer must be drained");
                });
            });
        });
    }

    /**
     * Flux pushed into a connector by the block it is attached to must never be sent back to that same block.
     */
    public static void doesNotReturnFluxToSourceBlock(GameTestHelper helper) {
        //Connector A is attached to battery 1 (the source side), connector B to battery 2 (the remote sink).
        BlockPos connectorA = new BlockPos(4, 2, 2);
        BlockPos battery1 = new BlockPos(5, 2, 2);
        BlockPos connectorB = new BlockPos(4, 2, 4);
        BlockPos battery2 = new BlockPos(5, 2, 4);
        helper.setBlock(connectorA, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(battery1, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(connectorB, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(battery2, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, connectorB, connectorA);
            var connector = helper.getBlockEntity(connectorA, LogisticsMercuryFluxConnectorBlockEntity.class);
            insertFlux(connector.leafNode().buffer(), 800);
            helper.runAfterDelay(50, () -> {
                var cap1 = helper.getBlockEntity(battery1, MercuryFluxBatteryBlockEntity.class);
                var cap2 = helper.getBlockEntity(battery2, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(cap1.getBankStoredFlux() == 0, "Connector A must not return flux to its own attached source block");
                helper.assertTrue(cap2.getBankStoredFlux() == 800, "All flux must arrive at the remote sink, got " + cap2.getBankStoredFlux());
                helper.assertTrue(connector.leafNode().buffer().getAmountAsInt() == 0, "Buffer must be empty");
                helper.succeed();
            });
        });
    }

    /**
     * The cached target list is invalidated when a wire is removed and when a connector or its attached block is
     * removed, and the wire path used for pulses follows the actual wires.
     */
    public static void cachedTargetsInvalidatedAfterWireRemovalAndBlockRemoval(GameTestHelper helper) {
        PlaceSinks layout = placeTwoSinks(helper);
        //Place a wire endpoint between the two connectors that is not a flux node.
        BlockPos nodePos = new BlockPos(3, 2, 5);
        helper.setBlock(nodePos, BlockRegistry.LOGISTICS_CONNECTION_NODE.get());
        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, layout.connectorA(), layout.connectorB());
            connectWithWire(helper, layout.connectorA(), nodePos);
            connectWithWire(helper, nodePos, layout.connectorC());
            var connectorA = helper.getBlockEntity(layout.connectorA(), LogisticsMercuryFluxConnectorBlockEntity.class);
            helper.assertTrue(connectorA.leafNode().cachedSinkCount() == 2,
                    "Connector A should cache both remote sinks, got " + connectorA.leafNode().cachedSinkCount());
            var path = Logistics.get().findWirePath(helper.getLevel(), helper.absolutePos(layout.connectorA()), helper.absolutePos(layout.connectorC()));
            helper.assertTrue(path != null && path.size() == 3,
                    "Wire pulse path must follow the actual wires through the connection node, got " + path);

            //Remove the A-B wire: the cache must drop the B sink.
            disconnectWithWire(helper, layout.connectorA(), layout.connectorB());
            helper.assertTrue(connectorA.leafNode().cachedSinkCount() == 1,
                    "Removing a wire must invalidate the cached target list, got " + connectorA.leafNode().cachedSinkCount());
            helper.assertTrue(Logistics.get().findWirePath(helper.getLevel(), helper.absolutePos(layout.connectorA()), helper.absolutePos(layout.connectorB())) == null,
                    "Removed wire must not be part of a pulse path");

            //Remove the attached battery of the remaining remote connector: the cache must drop its sink.
            helper.destroyBlock(layout.batteryC());
            helper.runAfterDelay(5, () -> {
                var refreshed = helper.getBlockEntity(layout.connectorA(), LogisticsMercuryFluxConnectorBlockEntity.class);
                helper.assertTrue(refreshed.leafNode().cachedSinkCount() == 0,
                        "Removing the attached target block must invalidate the cached target list, got " + refreshed.leafNode().cachedSinkCount());
                //Remove the remote connector itself; cache stays empty and no exception occurs.
                helper.destroyBlock(layout.connectorC());
                helper.assertTrue(refreshed.leafNode().cachedSinkCount() == 0,
                        "Removing a connector must leave no cached target");
                //Reconnect B and verify the cache picks it up again and flow resumes.
                connectWithWire(helper, layout.connectorA(), layout.connectorB());
                helper.assertTrue(refreshed.leafNode().cachedSinkCount() == 1,
                        "Reconnecting a wire must rebuild the cached target list");
                insertFlux(refreshed.leafNode().buffer(), 160);
                helper.succeedWhen(() -> {
                    var capB = helper.getBlockEntity(layout.batteryB(), MercuryFluxBatteryBlockEntity.class);
                    helper.assertTrue(capB.getBankStoredFlux() > 0, "Flow must resume after reconnecting the wire");
                });
            });
        });
    }

    public static void statusCountsOnlyActiveSinksAndDistinguishesReasons(GameTestHelper helper) {
        PlaceSinks layout = placeTwoSinks(helper);
        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, layout.connectorB(), layout.connectorA());
            connectWithWire(helper, layout.connectorA(), layout.connectorC());
            var connectorA = helper.getBlockEntity(layout.connectorA(), LogisticsMercuryFluxConnectorBlockEntity.class);
            var connectorB = helper.getBlockEntity(layout.connectorB(), LogisticsMercuryFluxConnectorBlockEntity.class);
            var connectorC = helper.getBlockEntity(layout.connectorC(), LogisticsMercuryFluxConnectorBlockEntity.class);
            var batteryC = helper.getBlockEntity(layout.batteryC(), MercuryFluxBatteryBlockEntity.class);

            helper.assertTrue(connectorA.leafNode().cachedSinkCount() == 2,
                    "Two active sinks should be counted, got " + connectorA.leafNode().cachedSinkCount());

            // Switch off one sink connector; it must disappear from the target count.
            connectorB.leafNode().legacyDisabled(true);
            connectorB.leafNode().refreshEnabledState();
            helper.assertTrue(connectorA.leafNode().cachedSinkCount() == 1,
                    "Inactive sink must not be counted, got " + connectorA.leafNode().cachedSinkCount());

            // Empty buffer is "no flux", not "targets full".
            helper.assertTrue(
                    "theurgy.apparatus.mercury_flux_connector.status.no_flux".equals(
                            MercuryFluxInfrastructureInWorldHUDProvider.connectorIdleReasonKey(connectorA)),
                    "Empty buffer should report no flux");
            batteryC.setStoredFlux(MercuryFluxBatteryBlockEntity.CAPACITY);
            helper.runAfterDelay(5, () -> {
                filterFluxInto(connectorA, 100);
                helper.runAfterDelay(15, () -> {
                    var refreshedA = helper.getBlockEntity(layout.connectorA(), LogisticsMercuryFluxConnectorBlockEntity.class);
                    helper.assertTrue(
                            "theurgy.apparatus.mercury_flux_connector.status.targets_full".equals(
                                    MercuryFluxInfrastructureInWorldHUDProvider.connectorIdleReasonKey(refreshedA)),
                            "Non-empty buffer with only full targets should report targets full");

                    var refreshedC = helper.getBlockEntity(layout.connectorC(), LogisticsMercuryFluxConnectorBlockEntity.class);
                    refreshedC.leafNode().legacyDisabled(true);
                    refreshedC.leafNode().refreshEnabledState();
                    helper.assertTrue(refreshedA.leafNode().cachedSinkCount() == 0,
                            "No active sinks should leave a zero target count, got " + refreshedA.leafNode().cachedSinkCount());
                    helper.assertTrue(
                            "theurgy.apparatus.mercury_flux_connector.status.no_targets".equals(
                                    MercuryFluxInfrastructureInWorldHUDProvider.connectorIdleReasonKey(refreshedA)),
                            "Non-empty buffer without active sinks should report no targets");
                    helper.succeed();
                });
            });
        });
    }

    private static void filterFluxInto(LogisticsMercuryFluxConnectorBlockEntity connector, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            connector.leafNode().buffer().insert(amount, tx);
            tx.commit();
        }
    }

    public static void feChannelStillWorks(GameTestHelper helper) {
        helper.setBlock(CONNECTOR_A_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(CONNECTOR_B_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        //A connector attached to connector B exposes B's FE buffer as its target capability.
        helper.setBlock(BATTERY_1_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, CONNECTOR_A_POS, CONNECTOR_B_POS);
            var connectorA = helper.getBlockEntity(CONNECTOR_A_POS, LogisticsMercuryFluxConnectorBlockEntity.class);
            insertEnergy(connectorA.energyLeafNode().buffer(), 1000);
        });

        helper.succeedWhen(() -> {
            var connectorA = helper.getBlockEntity(CONNECTOR_A_POS, LogisticsMercuryFluxConnectorBlockEntity.class);
            var target = helper.getBlockEntity(BATTERY_1_POS, LogisticsMercuryFluxConnectorBlockEntity.class);
            helper.assertTrue(target.energyLeafNode().buffer().getAmountAsInt() > 0,
                    "FE channel must still forward energy to the attached FE sink");
            helper.assertTrue(connectorA.energyLeafNode().buffer().getAmountAsInt()
                            + target.energyLeafNode().buffer().getAmountAsInt() == 1000,
                    "FE channel must conserve energy");
        });
    }

    public static void redstoneDisablesFlux(GameTestHelper helper) {
        BlockPos connectorA = new BlockPos(4, 2, 2);
        BlockPos support = new BlockPos(3, 2, 2);
        BlockPos connectorB = new BlockPos(4, 2, 4);
        BlockPos batteryB = new BlockPos(5, 2, 4);
        BlockPos signalPos = new BlockPos(4, 2, 3);
        helper.setBlock(support, Blocks.STONE);
        helper.setBlock(connectorA, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(connectorB, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(batteryB, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, connectorA, connectorB);
            var a = helper.getBlockEntity(connectorA, LogisticsMercuryFluxConnectorBlockEntity.class);
            insertFlux(a.leafNode().buffer(), 800);
            helper.setBlock(signalPos, Blocks.REDSTONE_BLOCK);
        });

        helper.runAfterDelay(50, () -> {
            var a = helper.getBlockEntity(connectorA, LogisticsMercuryFluxConnectorBlockEntity.class);
            var cap = helper.getBlockEntity(batteryB, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(!a.isEnabled(), "Redstone signal should switch off the flux connector");
            helper.assertTrue(!a.leafNode().enabled() && !a.energyLeafNode().enabled(),
                    "Redstone signal must switch off both flux and FE channels");
            helper.assertTrue(cap.getBankStoredFlux() == 0, "Switched-off flux connector must not forward flux");
            helper.assertTrue(a.leafNode().buffer().getAmountAsInt() == 800, "Buffer must keep its flux while switched off");
            helper.setBlock(signalPos, Blocks.AIR);
        });

        helper.succeedWhen(() -> {
            var cap = helper.getBlockEntity(batteryB, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(cap.getBankStoredFlux() > 0, "Flux must flow after the redstone signal is removed");
        });
    }

    public static void colourSeparation(GameTestHelper helper) {
        BlockPos connectorA = new BlockPos(4, 2, 2);
        BlockPos support = new BlockPos(3, 2, 2);
        BlockPos connectorB = new BlockPos(4, 2, 4);
        BlockPos batteryB = new BlockPos(5, 2, 4);
        helper.setBlock(support, Blocks.STONE);
        helper.setBlock(connectorA, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(connectorB, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(batteryB, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, connectorA, connectorB);
            helper.getBlockEntity(connectorA, LogisticsMercuryFluxConnectorBlockEntity.class).colour(DyeColor.RED);
            helper.getBlockEntity(connectorB, LogisticsMercuryFluxConnectorBlockEntity.class).colour(DyeColor.BLUE);
            var a = helper.getBlockEntity(connectorA, LogisticsMercuryFluxConnectorBlockEntity.class);
            insertFlux(a.leafNode().buffer(), 800);
        });

        helper.runAfterDelay(50, () -> {
            var cap = helper.getBlockEntity(batteryB, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(cap.getBankStoredFlux() == 0, "Different flux connector colours must not interact");
            helper.getBlockEntity(connectorB, LogisticsMercuryFluxConnectorBlockEntity.class).colour(DyeColor.RED);
        });

        helper.succeedWhen(() -> {
            var cap = helper.getBlockEntity(batteryB, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(cap.getBankStoredFlux() > 0, "Matching flux connector colours must forward flux");
        });
    }

    public static void dyeSetsResetsColourAndEmitterWireColour(GameTestHelper helper) {
        BlockPos connectorPos = new BlockPos(4, 2, 2);
        BlockPos connectorSupport = new BlockPos(3, 2, 2);
        BlockPos emitterPos = new BlockPos(2, 2, 2);
        BlockPos emitterSupport = new BlockPos(2, 1, 2);
        helper.setBlock(connectorSupport, Blocks.STONE);
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(emitterSupport, Blocks.STONE);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_EMITTER.get().defaultBlockState());

        helper.runAfterDelay(1, () -> {
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            var stack = new ItemStack(Items.LIME_DYE, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);

            helper.useBlock(connectorPos, player, centeredHitResult(helper, connectorPos));
            var connector = helper.getBlockEntity(connectorPos, LogisticsMercuryFluxConnectorBlockEntity.class);
            helper.assertTrue(connector.colour() == DyeColor.LIME, "Flux connector should be lime");
            helper.assertTrue(player.getMainHandItem().getCount() == 2, "Dye must not be consumed on flux connector");

            helper.useBlock(emitterPos, player, centeredHitResult(helper, emitterPos));
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class);
            helper.assertTrue(emitter.colour() == DyeColor.LIME, "Emitter wire colour should be lime");
            helper.assertTrue(player.getMainHandItem().getCount() == 2, "Dye must not be consumed on emitter");

            helper.useBlock(connectorPos, player, centeredHitResult(helper, connectorPos));
            helper.assertTrue(helper.getBlockEntity(connectorPos, LogisticsMercuryFluxConnectorBlockEntity.class).colour() == null,
                    "Clicking again with the same dye should reset the flux connector colour");
            helper.useBlock(emitterPos, player, centeredHitResult(helper, emitterPos));
            helper.assertTrue(helper.getBlockEntity(emitterPos, MercuryFluxEmitterBlockEntity.class).colour() == null,
                    "Clicking again with the same dye should reset the emitter wire colour");
            helper.succeed();
        });
    }

    public static void saveLoadAndOldData(GameTestHelper helper) {
        helper.setBlock(CONNECTOR_A_POS, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var connector = helper.getBlockEntity(CONNECTOR_A_POS, LogisticsMercuryFluxConnectorBlockEntity.class);
            insertFlux(connector.leafNode().buffer(), 777);
            connector.colour(DyeColor.RED);
            var registries = helper.getLevel().registryAccess();
            CompoundTag saved = connector.saveWithoutMetadata(registries);
            var detached = new LogisticsMercuryFluxConnectorBlockEntity(helper.absolutePos(CONNECTOR_A_POS), connector.getBlockState());
            detached.setLevel(helper.getLevel());
            detached.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
            helper.assertTrue(detached.leafNode().buffer().getAmountAsInt() == 777, "Save/load must preserve buffer");
            helper.assertTrue(detached.colour() == DyeColor.RED, "Save/load must preserve colour");
            helper.assertTrue(detached.isEnabled(), "Save/load must preserve enabled state");

            //Old data with only the buffer child and no leaf node fields.
            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
            ValueOutput bufferOutput = output.child("buffer");
            bufferOutput.putInt("energy", 432);
            var legacy = new LogisticsMercuryFluxConnectorBlockEntity(helper.absolutePos(CONNECTOR_A_POS), connector.getBlockState());
            legacy.setLevel(helper.getLevel());
            legacy.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, output.buildResult()));
            helper.assertTrue(legacy.leafNode().buffer().getAmountAsInt() == 432, "Old data must load buffer");
            helper.assertTrue(legacy.colour() == null && legacy.isEnabled(), "Old data must default to uncoloured and enabled");

            //Old data with integer frequency and old wand-enabled flag.
            TagValueOutput oldFrequencyOutput = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
            oldFrequencyOutput.putInt("frequency", 5);
            oldFrequencyOutput.putBoolean("enabled", false);
            var oldFrequency = new LogisticsMercuryFluxConnectorBlockEntity(helper.absolutePos(CONNECTOR_A_POS), connector.getBlockState());
            oldFrequency.setLevel(helper.getLevel());
            oldFrequency.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, oldFrequencyOutput.buildResult()));
            helper.assertTrue(oldFrequency.colour() == LogisticsColours.fromLegacyFrequency(5),
                    "Old frequency must map deterministically to a colour");
            helper.assertTrue(!oldFrequency.isEnabled() && oldFrequency.leafNode().legacyDisabled(),
                    "Old wand-disabled connector must stay switched off through the legacy latch");
            helper.succeed();
        });
    }

    // --- Helpers ---

    private static PlaceSinks placeTwoSinks(GameTestHelper helper) {
        //Connector A is attached to a plain support block; B and C are attached to Batteries (remote flux sinks).
        BlockPos connectorA = new BlockPos(4, 2, 2);
        BlockPos support = new BlockPos(3, 2, 2);
        BlockPos connectorB = new BlockPos(4, 2, 4);
        BlockPos batteryB = new BlockPos(5, 2, 4);
        BlockPos connectorC = new BlockPos(4, 2, 6);
        BlockPos batteryC = new BlockPos(5, 2, 6);
        helper.setBlock(support, Blocks.STONE);
        helper.setBlock(connectorA, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(connectorB, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(batteryB, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(connectorC, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(batteryC, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        return new PlaceSinks(connectorA, support, connectorB, batteryB, connectorC, batteryC);
    }

    private record PlaceSinks(BlockPos connectorA, BlockPos sourceBlock, BlockPos connectorB, BlockPos batteryB,
                              BlockPos connectorC, BlockPos batteryC) {
    }

    private static void insertFlux(MercuryFluxHandler handler, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            handler.insert(amount, tx);
            tx.commit();
        }
    }

    private static void insertEnergy(EnergyHandler handler, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            handler.insert(amount, tx);
            tx.commit();
        }
    }

    private static void connectWithWire(GameTestHelper helper, BlockPos from, BlockPos to) {
        useWireOn(helper, from, to);
    }

    private static void disconnectWithWire(GameTestHelper helper, BlockPos from, BlockPos to) {
        useWireOn(helper, from, to);
    }

    private static void useWireOn(GameTestHelper helper, BlockPos first, BlockPos second) {
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.COPPER_WIRE.get(), 1));
        helper.useBlock(first, player, centeredHitResult(helper, first));
        helper.useBlock(second, player, centeredHitResult(helper, second));
    }

    private static BlockHitResult centeredHitResult(GameTestHelper helper, BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(pos)), Direction.UP, helper.absolutePos(pos), false);
    }
}
