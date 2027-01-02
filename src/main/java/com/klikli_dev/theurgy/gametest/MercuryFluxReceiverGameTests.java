// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.caloricfluxemitter.CaloricFluxEmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.MercuryCapacitorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideMode;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamTargets;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockItem;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterSelectedPoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterStatus;
import com.klikli_dev.theurgy.content.item.mercurialwand.MercurialWandItem;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryConnections;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryConnections.ConnectionType;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverAim;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverGeometry;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverHosts;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverStatus;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.MercurialHeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.incubation.FluxCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyHost;
import com.klikli_dev.theurgy.content.apparatus.reformationarray.SulfuricFluxEmitterBlockEntity;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

public class MercuryFluxReceiverGameTests {

    private static final double EPSILON = 1.0e-4;

    public static void placementAndShape(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        helper.setBlock(pos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.assertBlockPresent(BlockRegistry.MERCURY_FLUX_RECEIVER.get(), pos);
        helper.assertBlockProperty(pos, BlockStateProperties.FACING, Direction.UP);
        var receiver = helper.getBlockEntity(pos, MercuryFluxReceiverBlockEntity.class);
        helper.assertTrue(receiver != null, "Receiver block entity should exist");
        helper.assertTrue(!MercuryFluxTransporterBlockItem.class.isInstance(ItemRegistry.MERCURY_FLUX_RECEIVER.get()),
                "Receiver item must not be a transporter selection item");
        helper.assertTrue(!(BlockRegistry.MERCURY_FLUX_RECEIVER.get() instanceof HasWireEndPoint),
                "Receiver must not be a wire endpoint");

        for (Direction facing : Direction.values()) {
            VoxelShape shape = MercuryFluxReceiverGeometry.shapeFor(facing);
            helper.assertTrue(!shape.isEmpty(), "Receiver shape must not be empty for " + facing);
            Vec3 centre = new Vec3(0.5, 0.5, 0.5);
            helper.assertTrue(contains(shape, centre), "Receiver shape must cover the block centre for " + facing);
            Vec3 lens = MercuryFluxReceiverGeometry.lensLocal(facing, new Quaternionf());
            helper.assertTrue(lens.distanceTo(centre) < EPSILON,
                    "Receiver lens must be at the block centre for " + facing + ", got " + lens);
        }
        VoxelShape up = MercuryFluxReceiverGeometry.shapeFor(Direction.UP);
        helper.assertTrue(Math.abs(up.min(Direction.Axis.X) - 4.5 / 16.0) < EPSILON
                        && Math.abs(up.max(Direction.Axis.X) - 11.5 / 16.0) < EPSILON
                        && Math.abs(up.max(Direction.Axis.Y) - 10.2 / 16.0) < EPSILON,
                "UP receiver shape must match the model bounds (4.5,0,4.5)-(11.5,10.2,11.5) px, got " + up);
        helper.succeed();
    }

    public static void linkRulesAndSelection(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 2);
        BlockPos batteryPos = new BlockPos(6, 1, 2);
        BlockPos receiverPos = new BlockPos(5, 1, 2);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, receiverState(Direction.WEST));
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack wand = new ItemStack(ItemRegistry.MERCURIAL_WAND.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, wand);

        helper.assertTrue(MercuryFluxBeamTargets.isValidTarget(helper.getBlockState(receiverPos)),
                "Receiver must be a valid beam target");
        helper.assertTrue(MercuryFluxBeamTargets.isValidTarget(helper.getBlockState(emitterPos)),
                "Emitter must stay a valid beam target");
        helper.assertTrue(MercuryFluxBeamTargets.isValidTarget(BlockRegistry.MERCURY_FLUX_RELAY.get().defaultBlockState()),
                "Relay must stay a valid beam target");
        helper.assertTrue(!MercuryFluxBeamTargets.isValidTarget(helper.getBlockState(batteryPos)),
                "Battery must not be a valid beam target");
        helper.assertTrue(!MercurialWandItem.isBeamTarget(helper.getBlockState(batteryPos)),
                "Wand must refuse a direct machine target");
        helper.assertTrue(MercurialWandItem.isBeamTarget(helper.getBlockState(receiverPos)),
                "Wand must accept a receiver");
        helper.assertTrue(MercuryFluxBeamTargets.needsReceiver(level, helper.absolutePos(batteryPos), helper.getBlockState(batteryPos)),
                "Battery must report that it needs a receiver");

        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            BlockPos absEmitter = helper.absolutePos(emitterPos);
            BlockPos absBattery = helper.absolutePos(batteryPos);
            BlockPos absReceiver = helper.absolutePos(receiverPos);
            wand.getItem().onItemUseFirst(wand, new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(absEmitter), Direction.UP, absEmitter, false)));
            wand.getItem().onItemUseFirst(wand, new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(absBattery), Direction.UP, absBattery, false)));
            helper.assertTrue(emitter.getBeamTargetPos() == null,
                    "Linking emitter to a battery with the wand must not set a target");
            wand.getItem().onItemUseFirst(wand, new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(absReceiver), Direction.UP, absReceiver, false)));
            helper.assertTrue(emitter.getSelectedPoints().size() == 1, "Emitter must link to a receiver via the wand");
            helper.assertTrue(emitter.validateConfiguration() == MercuryFluxTransporterStatus.ACTIVE,
                    "Receiver link must be a valid configuration, got " + emitter.validateConfiguration());

            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(batteryPos))));
            emitter.mercuryFluxHandler.set(1000);
            helper.assertTrue(emitter.getSelectedPoints().size() == 1,
                    "A saved direct machine link must stay saved");
            helper.runAfterDelay(12, () -> {
                helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.NEEDS_RECEIVER,
                        "Direct machine link must report NEEDS_RECEIVER, got " + emitter.getStatus());
                helper.assertTrue(emitter.validateConfiguration() == MercuryFluxTransporterStatus.NEEDS_RECEIVER,
                        "validateConfiguration must report NEEDS_RECEIVER");
                var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(battery.getBankStoredFlux() == 0, "A direct machine link must not transfer flux");
                helper.assertTrue(emitter.mercuryFluxHandler.getAmountAsInt() == 1000,
                        "A direct machine link must keep the emitter buffer");
                helper.assertTrue(!emitter.isBeaming(), "A direct machine link must not beam");
                helper.succeed();
            });
        });
    }

    public static void transferFromBeamIntoBattery(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 2);
        BlockPos batteryPos = new BlockPos(10, 1, 2);
        BlockPos receiverPos = new BlockPos(9, 1, 2);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, receiverState(Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            emitter.mercuryFluxHandler.set(1000);
        });
        helper.succeedWhen(() -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
            var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
            long total = battery.getBankStoredFlux() + receiver.fluxHandler.getAmountAsInt()
                    + emitter.mercuryFluxHandler.getAmountAsInt();
            helper.assertTrue(battery.getBankStoredFlux() == 1000,
                    "Battery must receive all 1000 flux through the receiver, got " + battery.getBankStoredFlux());
            helper.assertTrue(total == 1000, "Beam through receiver must conserve flux exactly, total=" + total);
        });
    }

    public static void transferIntoEachMachineType(GameTestHelper helper) {
        BlockPos batteryPos = new BlockPos(2, 1, 1);
        BlockPos capacitorPos = new BlockPos(5, 1, 1);
        BlockPos heaterPos = new BlockPos(8, 1, 1);
        BlockPos coilPos = new BlockPos(11, 1, 1);
        BlockPos pedestalPos = new BlockPos(14, 1, 1);
        BlockPos caloricPos = new BlockPos(17, 1, 1);
        BlockPos sulfuricPos = new BlockPos(2, 1, 5);
        BlockPos connectorPos = new BlockPos(5, 1, 5);

        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(capacitorPos, BlockRegistry.MERCURY_CAPACITOR.get());
        helper.setBlock(heaterPos, BlockRegistry.MERCURIAL_HEATER.get()
                .defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        helper.setBlock(coilPos, BlockRegistry.FLUX_COIL.get()
                .defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        helper.setBlock(pedestalPos, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get());
        helper.setBlock(caloricPos.below(), Blocks.STONE);
        helper.setBlock(caloricPos, BlockRegistry.CALORIC_FLUX_EMITTER.get());
        helper.setBlock(sulfuricPos.below(), Blocks.STONE);
        helper.setBlock(sulfuricPos, BlockRegistry.SULFURIC_FLUX_EMITTER.get());
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));

        List<BlockPos> machines = List.of(batteryPos, capacitorPos, heaterPos, coilPos,
                pedestalPos, caloricPos, sulfuricPos, connectorPos);
        List<BlockPos> receivers = new ArrayList<>();
        for (BlockPos machine : machines) {
            BlockPos receiverPos = machine.west();
            helper.setBlock(receiverPos, receiverState(Direction.WEST));
            receivers.add(receiverPos);
        }
        helper.runAfterDelay(1, () -> {
            for (BlockPos receiverPos : receivers) {
                helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class).fluxHandler.set(80);
            }
            helper.runAfterDelay(8, () -> {
                helper.assertTrue(helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class)
                        .getBankStoredFlux() == 80, "Battery must receive flux from a receiver on its west input face");
                helper.assertTrue(helper.getBlockEntity(capacitorPos, MercuryCapacitorBlockEntity.class)
                        .mercuryFluxHandler.getAmountAsInt() == 80, "Capacitor must receive flux from a receiver");
                helper.assertTrue(helper.getBlockEntity(heaterPos, MercurialHeaterBlockEntity.class)
                        .mercuryFlux.getAmountAsInt() == 80, "Mercurial heater must receive flux on its west flange");
                helper.assertTrue(helper.getBlockEntity(coilPos, FluxCoilBlockEntity.class)
                        .mercuryFlux.getAmountAsInt() == 80, "Flux coil must receive flux on its west flange");
                helper.assertTrue(helper.getBlockEntity(pedestalPos, MercurialEnginePedestalBlockEntity.class)
                        .mercuryFlux.getAmountAsInt() == 80, "Engine pedestal must receive flux on its horizontal side");
                helper.assertTrue(helper.getBlockEntity(caloricPos, CaloricFluxEmitterBlockEntity.class)
                        .mercuryFluxHandler.getAmountAsInt() == 80, "Caloric flux emitter must receive flux from a receiver");
                helper.assertTrue(helper.getBlockEntity(sulfuricPos, SulfuricFluxEmitterBlockEntity.class)
                        .mercuryFluxHandler.getAmountAsInt() == 80, "Sulfuric flux emitter must receive flux from a receiver");
                helper.assertTrue(helper.getBlockEntity(connectorPos, LogisticsMercuryFluxConnectorBlockEntity.class)
                        .leafNode().buffer().getAmountAsInt() == 80, "Flux connector must receive flux from a receiver");
                for (BlockPos receiverPos : receivers) {
                    var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
                    helper.assertTrue(receiver.fluxHandler.getAmountAsInt() == 0,
                            "Receiver must push its buffer into the machine at " + receiverPos);
                    helper.assertTrue(receiver.isConnected(),
                            "Receiver must be connected to the machine at " + receiverPos);
                }
                helper.succeed();
            });
        });
    }

    public static void fullMachineBackPressureAndConservation(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 4);
        BlockPos batteryPos = new BlockPos(10, 1, 4);
        BlockPos receiverPos = new BlockPos(9, 1, 4);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, receiverState(Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
            battery.setStoredFlux(MercuryFluxBatteryBlockEntity.CAPACITY);
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            emitter.mercuryFluxHandler.set(1000);
            helper.runAfterDelay(30, () -> {
                var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
                long total = battery.getBankStoredFlux() + receiver.fluxHandler.getAmountAsInt()
                        + emitter.mercuryFluxHandler.getAmountAsInt();
                helper.assertTrue(battery.getBankStoredFlux() == MercuryFluxBatteryBlockEntity.CAPACITY,
                        "Full battery must stay exactly full");
                helper.assertTrue(receiver.fluxHandler.getAmountAsInt() == MercuryFluxReceiverBlockEntity.FLUX_CAPACITY,
                        "Receiver must back up to its small buffer when the machine is full, got "
                                + receiver.fluxHandler.getAmountAsInt());
                helper.assertTrue(emitter.mercuryFluxHandler.getAmountAsInt() == 800,
                        "Emitter must hold the excess flux while the receiver is full, got "
                                + emitter.mercuryFluxHandler.getAmountAsInt());
                helper.assertTrue(receiver.getStatus() == MercuryFluxReceiverStatus.TARGET_FULL,
                        "Receiver must report TARGET_FULL, got " + receiver.getStatus());
                helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.TARGET_FULL,
                        "Emitter must report TARGET_FULL when the receiver buffer is full, got " + emitter.getStatus());
                helper.assertTrue(total == (long) MercuryFluxBatteryBlockEntity.CAPACITY + 1000,
                        "Back-pressure must conserve flux exactly, total=" + total);
                helper.succeed();
            });
        });
    }

    public static void unsuitableSide(GameTestHelper helper) {
        BlockPos batteryPos = new BlockPos(2, 1, 2);
        BlockPos batteryReceiverPos = new BlockPos(2, 2, 2);
        BlockPos heaterPos = new BlockPos(8, 1, 2);
        BlockPos heaterReceiverPos = new BlockPos(8, 1, 1);
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(batteryReceiverPos, receiverState(Direction.UP));
        helper.setBlock(heaterPos, BlockRegistry.MERCURIAL_HEATER.get()
                .defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        helper.setBlock(heaterReceiverPos, receiverState(Direction.NORTH));
        helper.runAfterDelay(1, () -> {
            var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
            var batteryReceiver = helper.getBlockEntity(batteryReceiverPos, MercuryFluxReceiverBlockEntity.class);
            var heaterReceiver = helper.getBlockEntity(heaterReceiverPos, MercuryFluxReceiverBlockEntity.class);
            helper.assertTrue(batteryReceiver.isConnected(),
                    "Receiver on battery UP face must connect by default");
            battery.setSideMode(Direction.UP, SideMode.OUTPUT);
            batteryReceiver.fluxHandler.set(80);
            heaterReceiver.fluxHandler.set(80);
            helper.runAfterDelay(6, () -> {
                helper.assertTrue(batteryReceiver.getStatus() == MercuryFluxReceiverStatus.UNSUITABLE_SIDE,
                        "Receiver on battery UP output face must be unsuitable, got " + batteryReceiver.getStatus());
                helper.assertTrue(!batteryReceiver.isConnected(), "Receiver on unsuitable battery face must not connect");
                helper.assertTrue(helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class)
                        .getBankStoredFlux() == 0, "Unsuitable battery side must not receive flux");
                helper.assertTrue(batteryReceiver.fluxHandler.getAmountAsInt() == 80,
                        "Unsuitable side must keep buffered flux");
                helper.assertTrue(heaterReceiver.getStatus() == MercuryFluxReceiverStatus.UNSUITABLE_SIDE,
                        "Receiver on heater front must be unsuitable, got " + heaterReceiver.getStatus());
                helper.assertTrue(helper.getBlockEntity(heaterPos, MercurialHeaterBlockEntity.class)
                        .mercuryFlux.getAmountAsInt() == 0, "Heater front must not receive flux");
                helper.assertTrue(heaterReceiver.fluxHandler.getAmountAsInt() == 80,
                        "Unsuitable heater side must keep buffered flux");
                helper.succeed();
            });
        });
    }

    public static void normalHeaterRejectsReceiver(GameTestHelper helper) {
        BlockPos heaterPos = new BlockPos(8, 1, 2);
        BlockPos receiverPos = heaterPos.west();
        BlockState heaterState = BlockRegistry.HEATER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH);
        helper.setBlock(heaterPos, heaterState);
        helper.setBlock(receiverPos, receiverState(Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
            helper.assertTrue(!MercuryFluxReceiverHosts.accepts(helper.getLevel(), helper.absolutePos(heaterPos),
                            heaterState, Direction.WEST),
                    "Normal Heater must not accept a flux receiver on its former flange side");
            helper.assertTrue(receiver.getStatus() == MercuryFluxReceiverStatus.UNSUITABLE_SIDE,
                    "Receiver on a normal Heater must be unsuitable, got " + receiver.getStatus());
            helper.assertTrue(!receiver.isConnected(),
                    "Receiver on a normal Heater must not connect");
            receiver.fluxHandler.set(80);
        });
        helper.runAfterDelay(8, () -> {
            var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
            helper.assertTrue(receiver.fluxHandler.getAmountAsInt() == 80,
                    "Receiver on a normal Heater must keep its buffered flux");
            helper.succeed();
        });
    }

    public static void sideModes(GameTestHelper helper) {
        BlockPos batteryPos = new BlockPos(2, 1, 2);
        BlockPos batteryReceiverPos = new BlockPos(1, 1, 2);
        BlockPos capacitorPos = new BlockPos(8, 1, 2);
        BlockPos capacitorReceiverPos = new BlockPos(7, 1, 2);
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(batteryReceiverPos, receiverState(Direction.WEST));
        helper.setBlock(capacitorPos, BlockRegistry.MERCURY_CAPACITOR.get());
        helper.setBlock(capacitorReceiverPos, receiverState(Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
            var batteryReceiver = helper.getBlockEntity(batteryReceiverPos, MercuryFluxReceiverBlockEntity.class);
            var capacitor = helper.getBlockEntity(capacitorPos, MercuryCapacitorBlockEntity.class);
            var capacitorReceiver = helper.getBlockEntity(capacitorReceiverPos, MercuryFluxReceiverBlockEntity.class);

            batteryReceiver.fluxHandler.set(80);
            capacitorReceiver.fluxHandler.set(80);
            helper.runAfterDelay(6, () -> {
                helper.assertTrue(battery.getBankStoredFlux() == 80, "Battery INPUT side must accept receiver flux");
                helper.assertTrue(capacitor.mercuryFluxHandler.getAmountAsInt() == 80,
                        "Capacitor INPUT side must accept receiver flux");

                battery.setSideMode(Direction.WEST, SideMode.OUTPUT);
                capacitor.setSideMode(Direction.WEST, SideMode.OUTPUT);
                batteryReceiver.fluxHandler.set(80);
                capacitorReceiver.fluxHandler.set(80);
                helper.runAfterDelay(6, () -> {
                    helper.assertTrue(batteryReceiver.getStatus() == MercuryFluxReceiverStatus.UNSUITABLE_SIDE,
                            "Battery OUTPUT side must be unsuitable for a receiver");
                    helper.assertTrue(capacitorReceiver.getStatus() == MercuryFluxReceiverStatus.UNSUITABLE_SIDE,
                            "Capacitor OUTPUT side must be unsuitable for a receiver");
                    helper.assertTrue(battery.getBankStoredFlux() == 80, "Battery OUTPUT side must not receive receiver flux");
                    helper.assertTrue(capacitor.mercuryFluxHandler.getAmountAsInt() == 80,
                            "Capacitor OUTPUT side must not receive receiver flux");

                    battery.setSideMode(Direction.WEST, SideMode.BOTH);
                    capacitor.setSideMode(Direction.WEST, SideMode.BOTH);
                    helper.runAfterDelay(6, () -> {
                        helper.assertTrue(battery.getBankStoredFlux() == 160, "Battery BOTH side must accept receiver flux");
                        helper.assertTrue(capacitor.mercuryFluxHandler.getAmountAsInt() == 160,
                                "Capacitor BOTH side must accept receiver flux");
                        helper.succeed();
                    });
                });
            });
        });
    }

    public static void noBackflowFromBattery(GameTestHelper helper) {
        BlockPos batteryPos = new BlockPos(2, 1, 2);
        BlockPos receiverPos = new BlockPos(2, 2, 2);
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, receiverState(Direction.UP));
        helper.runAfterDelay(1, () -> {
            var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
            battery.setStoredFlux(1000);
            var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
            //Battery UP is OUTPUT by default: its push pass must not insert into the receiver on its attached side.
            helper.runAfterDelay(25, () -> {
                helper.assertTrue(receiver.fluxHandler.getAmountAsInt() == 0,
                        "Battery must not push flux into a receiver attached to it, got "
                                + receiver.fluxHandler.getAmountAsInt());
                helper.assertTrue(battery.getBankStoredFlux() == 1000,
                        "Battery must keep its flux without backflow, got " + battery.getBankStoredFlux());
                //Even on BOTH the receiver capability on the attached side must reject the battery's push.
                battery.setSideMode(Direction.UP, SideMode.BOTH);
                receiver.fluxHandler.set(0);
                helper.runAfterDelay(25, () -> {
                    helper.assertTrue(receiver.fluxHandler.getAmountAsInt() == 0,
                            "Battery BOTH side must not push flux into an attached receiver");
                    helper.assertTrue(battery.getBankStoredFlux() == 1000,
                            "Battery must not lose flux to an attached receiver");
                    helper.succeed();
                });
            });
        });
    }

    public static void redstoneDisablesAndResumes(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 2);
        BlockPos batteryPos = new BlockPos(9, 1, 2);
        BlockPos receiverPos = new BlockPos(8, 1, 2);
        BlockPos redstonePos = new BlockPos(8, 1, 3);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, receiverState(Direction.WEST));
        helper.setBlock(redstonePos, Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            emitter.mercuryFluxHandler.set(1000);
            helper.runAfterDelay(12, () -> {
                var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
                var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(receiver.getStatus() == MercuryFluxReceiverStatus.DISABLED,
                        "Receiver status must be DISABLED, got " + receiver.getStatus());
                helper.assertTrue(battery.getBankStoredFlux() == 0, "Redstone signal must stop receiver transfer");
                helper.assertTrue(receiver.fluxHandler.getAmountAsInt() == 0,
                        "Disabled receiver must not accept beam flux");
                helper.destroyBlock(redstonePos);
                helper.succeedWhen(() -> helper.assertTrue(battery.getBankStoredFlux() > 0,
                        "Removing redstone must resume receiver transfer"));
            });
        });
    }

    public static void activeStateDecays(GameTestHelper helper) {
        BlockPos batteryPos = new BlockPos(2, 1, 2);
        BlockPos receiverPos = new BlockPos(1, 1, 2);
        BlockPos senderPos = new BlockPos(6, 2, 2);
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, receiverState(Direction.WEST));
        helper.setBlock(senderPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(senderPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
            receiver.onFluxReceivedFrom(helper.absolutePos(senderPos), helper.getLevel().getGameTime());
            helper.runAfterDelay(1, () -> {
                helper.assertTrue(receiver.isActive(), "Receiver must become active after receiving flux");
                helper.assertBlockProperty(receiverPos, MercuryFluxReceiverBlock.ENABLED, true);
                helper.runAfterDelay(MercuryFluxReceiverBlockEntity.ACTIVE_GRACE_TICKS + 3, () -> {
                    helper.assertTrue(!receiver.isActive(),
                            "Receiver active state must decay after the relay grace period of "
                                    + MercuryFluxReceiverBlockEntity.ACTIVE_GRACE_TICKS + " ticks");
                    helper.assertBlockProperty(receiverPos, MercuryFluxReceiverBlock.ENABLED, false);
                    helper.succeed();
                });
            });
        });
    }

    public static void feChannel(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 2);
        BlockPos connectorPos = new BlockPos(6, 1, 2);
        BlockPos receiverPos = new BlockPos(5, 1, 2);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        helper.setBlock(receiverPos, receiverState(Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            emitter.energyStorage.set(1000);
            helper.runAfterDelay(MercuryFluxReceiverBlockEntity.ENERGY_PUSH_INTERVAL * 4 + 20, () -> {
                var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
                var connector = helper.getBlockEntity(connectorPos, LogisticsMercuryFluxConnectorBlockEntity.class);
                int total = emitter.energyStorage.getAmountAsInt() + receiver.energyStorage.getAmountAsInt()
                        + connector.energyLeafNode().buffer().getAmountAsInt();
                helper.assertTrue(emitter.energyStorage.getAmountAsInt() < 1000,
                        "FE channel must transfer energy from the emitter to the receiver");
                helper.assertTrue(connector.energyLeafNode().buffer().getAmountAsInt() > 0,
                        "Receiver must push FE into the attached machine's energy capability");
                helper.assertTrue(total == 1000, "FE channel must conserve energy exactly, total=" + total);
                helper.succeed();
            });
        });
    }

    public static void saveLoadAndComponents(GameTestHelper helper) {
        BlockPos batteryPos = new BlockPos(2, 1, 2);
        BlockPos receiverPos = new BlockPos(2, 2, 2);
        BlockPos senderPos = new BlockPos(6, 2, 2);
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, receiverState(Direction.UP));
        helper.setBlock(senderPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.runAfterDelay(1, () -> {
            var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
            var emitter = helper.getBlockEntity(senderPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
            receiver.fluxHandler.set(123);
            receiver.energyStorage.set(45);
            receiver.onFluxReceivedFrom(helper.absolutePos(senderPos), helper.getLevel().getGameTime());
            receiver.updateActive(helper.getLevel().getGameTime(), true);
            var registries = helper.getLevel().registryAccess();
            CompoundTag saved = receiver.saveWithoutMetadata(registries);
            var detached = new MercuryFluxReceiverBlockEntity(helper.absolutePos(receiverPos), receiver.getBlockState());
            detached.setLevel(helper.getLevel());
            detached.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
            helper.assertTrue(detached.fluxHandler.getAmountAsInt() == 123, "Save/load must preserve the flux buffer");
            helper.assertTrue(detached.energyStorage.getAmountAsInt() == 45, "Save/load must preserve the energy buffer");
            helper.assertTrue(detached.getReceivingSenderPos() != null
                            && detached.getReceivingSenderPos().equals(helper.absolutePos(senderPos)),
                    "Save/load must preserve the receiving sender");
            helper.assertTrue(detached.isActive(), "Save/load must preserve the active state");
            helper.succeed();
        });
    }

    public static void oldSavedLinkToMachineIsInert(GameTestHelper helper) {
        BlockPos emitterPos = new BlockPos(2, 2, 6);
        BlockPos batteryPos = new BlockPos(10, 1, 6);
        BlockPos receiverPos = new BlockPos(9, 1, 6);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.runAfterDelay(1, () -> {
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(batteryPos))));
            emitter.mercuryFluxHandler.set(1000);
            helper.runAfterDelay(12, () -> {
                var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(emitter.getSelectedPoints().size() == 1
                                && emitter.getSelectedPoints().getFirst().getBlockPos().equals(helper.absolutePos(batteryPos)),
                        "Old direct machine link must stay saved");
                helper.assertTrue(emitter.getStatus() == MercuryFluxTransporterStatus.NEEDS_RECEIVER,
                        "Old direct machine link must report NEEDS_RECEIVER");
                helper.assertTrue(battery.getBankStoredFlux() == 0, "Old direct machine link must be inert");
                helper.setBlock(receiverPos, receiverState(Direction.WEST));
                emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
                helper.succeedWhen(() -> {
                    var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
                    long total = battery.getBankStoredFlux() + receiver.fluxHandler.getAmountAsInt()
                            + emitter.mercuryFluxHandler.getAmountAsInt();
                    helper.assertTrue(battery.getBankStoredFlux() > 0,
                            "Retargeting to a receiver placed on the machine must feed it");
                    helper.assertTrue(total == 1000, "Retargeted beam must conserve flux, total=" + total);
                });
            });
        });
    }

    public static void dropsWithComponents(GameTestHelper helper) {
        BlockPos supportPos = new BlockPos(4, 1, 4);
        BlockPos receiverPos = new BlockPos(4, 2, 4);
        helper.setBlock(supportPos, Blocks.STONE);
        helper.setBlock(receiverPos, receiverState(Direction.UP));
        var receiver = helper.getBlockEntity(receiverPos, MercuryFluxReceiverBlockEntity.class);
        receiver.fluxHandler.set(321);
        helper.getLevel().destroyBlock(helper.absolutePos(receiverPos), true, null);
        helper.succeedWhen(() -> {
            boolean found = false;
            for (ItemEntity entity : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(helper.absolutePos(receiverPos)).inflate(2.0))) {
                ItemStack stack = entity.getItem();
                if (stack.is(ItemRegistry.MERCURY_FLUX_RECEIVER.get())) {
                    int stored = stack.getOrDefault(DataComponentRegistry.MERCURY_FLUX_STORAGE.get(), -1);
                    helper.assertTrue(stored == 321, "Dropped receiver should keep its flux component, got " + stored);
                    found = true;
                }
            }
            helper.assertTrue(found, "Breaking the receiver must drop a receiver item");
        });
    }

    public static void recipeCraftableAndCheaper(GameTestHelper helper) {
        var receiverRecipe = helper.getLevel().getServer().getRecipeManager().getRecipeFor(
                RecipeType.CRAFTING, receiverRecipeInput(), helper.getLevel());
        helper.assertTrue(receiverRecipe.isPresent(), "Expected a crafting recipe for the Mercury Flux Receiver");
        var output = receiverRecipe.get().value().assemble(receiverRecipeInput());
        helper.assertTrue(output.is(ItemRegistry.MERCURY_FLUX_RECEIVER.get()) && output.getCount() == 1,
                "Receiver recipe must produce one Mercury Flux Receiver, got " + output);

        var emitterRecipe = helper.getLevel().getServer().getRecipeManager().getRecipeFor(
                RecipeType.CRAFTING, emitterRecipeInput(), helper.getLevel());
        helper.assertTrue(emitterRecipe.isPresent(), "Expected the emitter recipe for comparison");
        long receiverIngredients = ((ShapedRecipe) receiverRecipe.get().value()).getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty()).count();
        long emitterIngredients = ((ShapedRecipe) emitterRecipe.get().value()).getIngredients().stream()
                .filter(ingredient -> !ingredient.isEmpty()).count();
        helper.assertTrue(receiverIngredients < emitterIngredients,
                "Receiver recipe must be cheaper than the emitter, receiver=" + receiverIngredients
                        + " emitter=" + emitterIngredients);
        helper.succeed();
    }

    public static void batteryPortShown(GameTestHelper helper) {
        BlockPos batteryPos = new BlockPos(4, 2, 8);
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        BlockPos absolute = helper.absolutePos(batteryPos);
        var level = helper.getLevel();
        for (Direction face : Direction.values()) {
            BlockPos receiverPos = batteryPos.relative(face);
            helper.setBlock(receiverPos, receiverState(face));
            BlockState batteryState = helper.getBlockState(batteryPos);
            ConnectionType type = MercuryFluxBatteryConnections.connectionType(level, absolute, batteryState, face);
            helper.assertTrue(type == ConnectionType.PIPE,
                    "A receiver on the " + face + " face of a battery must show the pipe port, got " + type);
            helper.setBlock(receiverPos, Blocks.AIR);
        }
        helper.setBlock(batteryPos.relative(Direction.EAST), receiverState(Direction.NORTH));
        helper.assertTrue(MercuryFluxBatteryConnections.connectionType(level, absolute,
                        helper.getBlockState(batteryPos), Direction.EAST) != ConnectionType.PIPE,
                "A receiver that is not attached to the battery face must not show its pipe port");
        helper.setBlock(batteryPos.relative(Direction.EAST), Blocks.AIR);
        helper.succeed();
    }

    public static void pedestalConnectorChoice(GameTestHelper helper) {
        BlockPos pedestalPos = new BlockPos(8, 1, 10);
        var level = helper.getLevel();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos[] receivers = {
                    pedestalPos.relative(Direction.NORTH), pedestalPos.relative(Direction.EAST),
                    pedestalPos.relative(Direction.SOUTH), pedestalPos.relative(Direction.WEST)
            };
            for (BlockPos receiver : receivers) {
                helper.setBlock(receiver, Blocks.AIR);
            }
            helper.setBlock(pedestalPos, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get()
                    .defaultBlockState().setValue(MercurialEnginePedestalBlock.FACING, facing));
            BlockState state = helper.getBlockState(pedestalPos);
            BlockPos absolute = helper.absolutePos(pedestalPos);
            var pedestal = (MercurialEnginePedestalBlock) state.getBlock();

            helper.assertTrue(pedestal.showsFluxPort(level, absolute, state, Direction.NORTH)
                            && pedestal.showsFluxPort(level, absolute, state, Direction.SOUTH),
                    "Pedestal north and south flux ports must always be visible for facing " + facing);
            for (Direction localSide : List.of(Direction.EAST, Direction.WEST)) {
                Direction worldSide = PulleyHost.worldFace(state, localSide);
                helper.assertTrue(!pedestal.showsFluxPort(level, absolute, state, localSide),
                        "Pedestal flux port " + localSide + " must be hidden without a receiver for facing " + facing);
                helper.assertTrue(pedestal.showsDriveSocket(level, absolute, state, localSide),
                        "Pedestal drive socket " + localSide + " must be visible without a receiver for facing " + facing);
                helper.assertTrue(pedestal.allowsPulleyOn(level, absolute, state, worldSide),
                        "Pedestal side " + worldSide + " must allow a pulley without a receiver for facing " + facing);

                BlockPos receiverPos = absolute.relative(worldSide);
                level.setBlockAndUpdate(receiverPos, receiverState(worldSide));
                BlockState withReceiver = level.getBlockState(absolute);
                helper.assertTrue(pedestal.showsFluxPort(level, absolute, withReceiver, localSide),
                        "Pedestal flux port " + localSide + " must show with a receiver on world side " + worldSide
                                + " for facing " + facing);
                helper.assertTrue(!pedestal.showsDriveSocket(level, absolute, withReceiver, localSide),
                        "Pedestal drive socket " + localSide + " must hide when its receiver shows for facing " + facing);
                helper.assertTrue(!pedestal.allowsPulleyOn(level, absolute, withReceiver, worldSide),
                        "Pedestal side " + worldSide + " must refuse a pulley while a receiver sits there");

                level.setBlockAndUpdate(receiverPos, Blocks.AIR.defaultBlockState());
                BlockState afterRemoval = level.getBlockState(absolute);
                helper.assertTrue(!pedestal.showsFluxPort(level, absolute, afterRemoval, localSide),
                        "Pedestal flux port " + localSide + " must hide again after receiver removal for facing " + facing);
                helper.assertTrue(pedestal.showsDriveSocket(level, absolute, afterRemoval, localSide),
                        "Pedestal drive socket " + localSide + " must return after receiver removal for facing " + facing);
                helper.assertTrue(pedestal.allowsPulleyOn(level, absolute, afterRemoval, worldSide),
                        "Pedestal side " + worldSide + " must allow a pulley again after receiver removal");
            }
        }
        helper.succeed();
    }

    public static void aimingLensAndClamp(GameTestHelper helper) {
        Vec3 centre = new Vec3(0.5, 0.5, 0.5);
        List<Vec3> directions = new ArrayList<>();
        directions.add(new Vec3(0, 1, 0));
        directions.add(new Vec3(0, -1, 0));
        directions.add(new Vec3(1, 0, 0));
        directions.add(new Vec3(-1, 0, 0));
        directions.add(new Vec3(0, 0, 1));
        directions.add(new Vec3(0, 0, -1));
        directions.add(new Vec3(0.3, 0.4, -0.5));
        directions.add(new Vec3(-0.8, 1.0, 0.2));
        for (Direction facing : Direction.values()) {
            Vec3 facingAxis = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
            for (Vec3 senderDirection : directions) {
                Quaternionf orientation = MercuryFluxReceiverAim.headOrientation(facing, senderDirection);
                double tilt = MercuryFluxReceiverAim.tiltRadians(orientation);
                helper.assertTrue(tilt <= Math.toRadians(MercuryFluxReceiverAim.MAX_TILT_DEGREES) + 1.0e-4,
                        "Receiver head tilt must stay within 60 degrees for facing " + facing
                                + " sender " + senderDirection + ", got " + Math.toDegrees(tilt));
                Vec3 lens = MercuryFluxReceiverGeometry.lensLocal(facing, orientation);
                helper.assertTrue(lens.distanceTo(centre) < EPSILON,
                        "Receiver lens must stay at the block centre while aiming for facing " + facing);
                Vec3 clamped = MercuryFluxReceiverAim.clampSenderDirection(facing, senderDirection);
                helper.assertTrue(clamped.dot(facingAxis) >= Math.cos(Math.toRadians(60.0)) - 1.0e-4,
                        "Clamped receiver aim must stay within 60 degrees of FACING for " + facing);
                //tipLocal is centred on the block centre (0.5,0.5,0.5) at distance 0; at distance 1px it points
                //along the rotated head axis in block space.
                Vec3 origin = new Vec3(0.5, 0.5, 0.5);
                Vec3 actualHeadDirection = MercuryFluxAim.tipLocal(facing, orientation, 1.0).subtract(origin).normalize();
                helper.assertTrue(actualHeadDirection.dot(clamped) > 0.999,
                        "Receiver head must point at the clamped sender direction for facing " + facing
                                + ", head=" + actualHeadDirection + " clamped=" + clamped);
            }
        }
        BlockPos pos = new BlockPos(4, 2, 4);
        var detached = new MercuryFluxReceiverBlockEntity(helper.absolutePos(pos), receiverState(Direction.EAST));
        detached.setLevel(helper.getLevel());
        Vec3 point = detached.getClientBeamTargetPoint(0.0);
        helper.assertTrue(point != null && point.distanceTo(Vec3.atCenterOf(helper.absolutePos(pos))) < EPSILON,
                "Incoming beam must end at the receiver lens / block centre, got " + point);
        helper.assertTrue(detached.getReceiverTipDistancePx() == MercuryFluxReceiverGeometry.LENS_DISTANCE_PX,
                "Receiver beam end distance must match the lens geometry");
        helper.succeed();
    }

    private static CraftingInput receiverRecipeInput() {
        List<ItemStack> ingredients = new ArrayList<>();
        ingredients.add(ItemStack.EMPTY);
        ingredients.add(new ItemStack(ItemRegistry.CRUDE_MERCURY.get()));
        ingredients.add(ItemStack.EMPTY);
        ingredients.add(new ItemStack(Items.GOLD_INGOT));
        ingredients.add(ItemStack.EMPTY);
        ingredients.add(new ItemStack(Items.GOLD_INGOT));
        ingredients.add(new ItemStack(Items.STONE));
        ingredients.add(new ItemStack(Items.STONE));
        ingredients.add(new ItemStack(Items.STONE));
        return CraftingInput.of(3, 3, ingredients);
    }

    private static CraftingInput emitterRecipeInput() {
        List<ItemStack> ingredients = new ArrayList<>();
        ingredients.add(ItemStack.EMPTY);
        ingredients.add(new ItemStack(ItemRegistry.CRUDE_MERCURY.get()));
        ingredients.add(ItemStack.EMPTY);
        ingredients.add(new ItemStack(Items.GOLD_INGOT));
        ingredients.add(new ItemStack(ItemRegistry.CRUDE_MERCURY.get()));
        ingredients.add(new ItemStack(Items.GOLD_INGOT));
        ingredients.add(new ItemStack(Items.STONE));
        ingredients.add(new ItemStack(Items.STONE));
        ingredients.add(new ItemStack(Items.STONE));
        return CraftingInput.of(3, 3, ingredients);
    }

    private static BlockState receiverState(Direction facing) {
        return BlockRegistry.MERCURY_FLUX_RECEIVER.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, facing);
    }

    private static boolean contains(VoxelShape shape, Vec3 point) {
        AABB bounds = shape.bounds();
        return point.x >= bounds.minX - EPSILON && point.x <= bounds.maxX + EPSILON
                && point.y >= bounds.minY - EPSILON && point.y <= bounds.maxY + EPSILON
                && point.z >= bounds.minZ - EPSILON && point.z <= bounds.maxZ + EPSILON;
    }
}
