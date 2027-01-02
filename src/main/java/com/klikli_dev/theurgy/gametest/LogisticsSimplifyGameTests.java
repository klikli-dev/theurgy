// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.MercuryCapacitorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideMode;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.behaviour.filter.Filter;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorSideCycler;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorStatus;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorStatus.IdleReason;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsNetworkStats;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsSideConfigurable;
import com.klikli_dev.theurgy.content.item.wire.WireItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHud;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusInfoRow;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDBuilder;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDRegistry;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDSnapshot;
import com.klikli_dev.theurgy.TheurgyConstants;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import com.klikli_dev.theurgy.logistics.LogisticsResourceType;
import com.klikli_dev.theurgy.logistics.LogisticsTransferSync;
import com.klikli_dev.theurgy.logistics.MercuryFluxWirePulseSync;
import com.klikli_dev.theurgy.logistics.WireEndPoint;
import com.klikli_dev.theurgy.logistics.WireLinkState;
import com.klikli_dev.theurgy.logistics.WirePulsePath;
import com.klikli_dev.theurgy.logistics.WireSlackHelper;
import com.klikli_dev.theurgy.logistics.Wires;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

public class LogisticsSimplifyGameTests {

    // --- Wand side cycling ---

    public static void wandCyclesConnectorSidesOnlyValidDefaultFirst(GameTestHelper helper) {
        BlockPos targetPos = new BlockPos(2, 2, 2);
        BlockPos connectorPos = new BlockPos(3, 2, 2);
        helper.setBlock(targetPos, BlockRegistry.MERCURY_CATALYST.get());
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));

        helper.runAfterDelay(1, () -> {
            var connector = helper.getBlockEntity(connectorPos, LogisticsItemConnectorBlockEntity.class);
            var valid = connector.validTargetSides();
            helper.assertTrue(valid.size() == 6, "All six sides of the catalyst provide an item handler, got " + valid);
            helper.assertTrue(valid.getFirst() == Direction.EAST, "Valid side order must start with the attached default side");
            helper.assertTrue(connector.currentTargetSide() == Direction.EAST, "Default accessed side is the attached side");
            helper.assertTrue(connector.directionOverride() == null, "No override before any wand click");

            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.MERCURIAL_WAND.get()));

            Direction[] expected = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
            for (int i = 0; i < expected.length; i++) {
                useWandOn(helper, player, connectorPos, Direction.UP);
                var refreshed = helper.getBlockEntity(connectorPos, LogisticsItemConnectorBlockEntity.class);
                helper.assertTrue(refreshed.currentTargetSide() == expected[i],
                        "Click " + (i + 1) + " should select " + expected[i] + ", got " + refreshed.currentTargetSide());
                if (expected[i] == Direction.EAST) {
                    helper.assertTrue(refreshed.directionOverride() == null, "Returning to the default side clears the override");
                } else {
                    helper.assertTrue(refreshed.directionOverride() == expected[i], "Override should be stored for non-default side");
                }
            }
            helper.succeed();
        });
    }

    public static void wandCyclesOnlyValidFluxSidesAndReportsOneSide(GameTestHelper helper) {
        // The emitter only exposes its flux capability on the side opposite its FACING, so a plain query of all six
        // sides yields exactly one valid side (the attached side).
        BlockPos emitterPos = new BlockPos(2, 2, 2);
        BlockPos emitterSupport = new BlockPos(1, 2, 2);
        BlockPos stoneTarget = new BlockPos(4, 2, 2);
        BlockPos noCapabilityConnector = new BlockPos(3, 2, 2);
        helper.setBlock(emitterSupport, Blocks.STONE);
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(stoneTarget, Blocks.STONE);
        helper.setBlock(noCapabilityConnector, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));

        helper.runAfterDelay(1, () -> {
            var validFluxSides = LogisticsConnectorSideCycler.validTargetSides(helper.getLevel(),
                    CapabilityRegistry.MERCURY_FLUX_HANDLER,
                    helper.absolutePos(emitterPos), Direction.WEST);
            helper.assertTrue(validFluxSides.equals(List.of(Direction.WEST)),
                    "Emitter should only offer its attached side, got " + validFluxSides);
            var noCap = helper.getBlockEntity(noCapabilityConnector, LogisticsItemConnectorBlockEntity.class);
            helper.assertTrue(noCap.validTargetSides().isEmpty(), "Stone provides no item handler side");

            // Default single side: only the attached side works and cycling keeps the default without an override.
            StubSideTarget defaultStub = new StubSideTarget(Direction.WEST, Direction.WEST, List.of(Direction.WEST));
            var defaultResult = LogisticsConnectorSideCycler.cycle(defaultStub);
            helper.assertTrue(defaultResult.only() && defaultResult.current() == Direction.WEST,
                    "One valid side should be reported as the only side");
            helper.assertTrue(defaultStub.current == Direction.WEST && defaultStub.override == null,
                    "Single valid default side keeps the default without an override");

            // Non-default single side: selecting it stores the override and clicking again keeps it.
            StubSideTarget otherStub = new StubSideTarget(Direction.NORTH, Direction.NORTH, List.of(Direction.WEST));
            var otherResult = LogisticsConnectorSideCycler.cycle(otherStub);
            helper.assertTrue(otherResult.only() && otherStub.current == Direction.WEST,
                    "Single valid non-default side is selected");
            helper.assertTrue(otherStub.override == Direction.WEST, "Non-default side stored as override");
            LogisticsConnectorSideCycler.cycle(otherStub);
            helper.assertTrue(otherStub.current == Direction.WEST && otherStub.override == Direction.WEST,
                    "Clicking again with one valid side keeps it selected");
            var summary = LogisticsConnectorSideCycler.summaryMessage(otherStub);
            helper.assertTrue(summary.getString().contains("Only"), "One-side summary should clearly say only one side works");
            helper.succeed();
        });
    }

    private static final class StubSideTarget implements LogisticsSideConfigurable {
        private final Direction defaultSide;
        private Direction current;
        private final List<Direction> valid;
        private Direction override;

        private StubSideTarget(Direction defaultSide, Direction current, List<Direction> valid) {
            this.defaultSide = defaultSide;
            this.current = current;
            this.valid = valid;
        }

        @Override
        public LogisticsConnectorKind kind() {
            return LogisticsConnectorKind.ITEM;
        }

        @Override
        public Direction defaultTargetSide() {
            return this.defaultSide;
        }

        @Override
        public Direction currentTargetSide() {
            return this.current;
        }

        @Override
        public Direction directionOverride() {
            return this.override;
        }

        @Override
        public void setTargetSide(Direction side) {
            this.override = side;
            this.current = side == null ? this.defaultSide : side;
        }

        @Override
        public BlockPos targetPos() {
            return BlockPos.ZERO;
        }

        @Override
        public List<Direction> validTargetSides() {
            return this.valid;
        }
    }

    public static void wandCyclesCapacitorAndLeavesOtherBlocksAlone(GameTestHelper helper) {
        BlockPos capacitorPos = new BlockPos(2, 2, 2);
        BlockPos batteryPos = new BlockPos(5, 2, 2);
        BlockPos stonePos = new BlockPos(4, 2, 2);
        helper.setBlock(capacitorPos, BlockRegistry.MERCURY_CAPACITOR.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(stonePos, Blocks.STONE);

        helper.runAfterDelay(1, () -> {
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.MERCURIAL_WAND.get()));
            var hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(capacitorPos)), Direction.UP,
                    helper.absolutePos(capacitorPos), false);

            useWandOn(helper, player, capacitorPos, Direction.UP);
            var capacitor = helper.getBlockEntity(capacitorPos, MercuryCapacitorBlockEntity.class);
            helper.assertTrue(capacitor.getSideMode(Direction.UP) == SideMode.BOTH, "Capacitor UP should cycle OUTPUT to BOTH");
            useWandOn(helper, player, capacitorPos, Direction.UP);
            helper.assertTrue(capacitor.getSideMode(Direction.UP) == SideMode.NONE, "Capacitor UP should cycle BOTH to NONE");
            useWandOn(helper, player, capacitorPos, Direction.UP);
            helper.assertTrue(capacitor.getSideMode(Direction.UP) == SideMode.INPUT, "Capacitor UP should cycle NONE to INPUT");
            useWandOn(helper, player, capacitorPos, Direction.UP);
            helper.assertTrue(capacitor.getSideMode(Direction.UP) == SideMode.OUTPUT, "Capacitor UP should cycle INPUT to OUTPUT");

            useWandOn(helper, player, batteryPos, Direction.UP);
            var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(battery.getSideMode(Direction.UP) == SideMode.NONE, "Battery UP should cycle BOTH to NONE");
            useWandOn(helper, player, batteryPos, Direction.UP);
            helper.assertTrue(battery.getSideMode(Direction.UP) == SideMode.INPUT, "Battery UP should cycle NONE to INPUT");
            useWandOn(helper, player, batteryPos, Direction.UP);
            helper.assertTrue(battery.getSideMode(Direction.UP) == SideMode.OUTPUT, "Battery UP should cycle INPUT to OUTPUT");
            useWandOn(helper, player, batteryPos, Direction.UP);
            helper.assertTrue(battery.getSideMode(Direction.UP) == SideMode.BOTH, "Battery UP should cycle OUTPUT to BOTH");

            var stack = player.getMainHandItem();
            var stoneHit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(stonePos)), Direction.UP,
                    helper.absolutePos(stonePos), false);
            var result = stack.getItem().onItemUseFirst(stack, new UseOnContext(player, InteractionHand.MAIN_HAND, stoneHit));
            helper.assertTrue(result == InteractionResult.PASS, "Wand must not swallow clicks on unrelated blocks");
            helper.assertBlockPresent(Blocks.STONE, stonePos);
            helper.succeed();
        });
    }

    public static void oldWandStacksWithLegacyComponentsLoad(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);

        ItemStack oldWand = new ItemStack(ItemRegistry.MERCURIAL_WAND.get(), 1);
        oldWand.set(DataComponentRegistry.MERCURIAL_WAND_ITEM_MODE.get(), "cycle_direction");
        oldWand.set(DataComponentRegistry.SELECTED_FREQUENCY.get(), 7);
        CompoundTag encoded = (CompoundTag) ItemStack.CODEC.encodeStart(ops, oldWand).getOrThrow();
        helper.assertTrue(encoded.toString().contains("mercurial_wand_item_mode"), "Old mode component must be encoded by its old id");
        helper.assertTrue(encoded.toString().contains("selected_frequency"), "Old frequency component must be encoded by its old id");

        ItemStack decoded = ItemStack.CODEC.parse(ops, encoded).getOrThrow();
        helper.assertTrue(decoded.is(ItemRegistry.MERCURIAL_WAND.get()), "Old wand stack must load as the Mercurial Wand");
        helper.assertTrue("cycle_direction".equals(decoded.get(DataComponentRegistry.MERCURIAL_WAND_ITEM_MODE.get())),
                "Old mode value must load without error");
        helper.assertTrue(Integer.valueOf(7).equals(decoded.get(DataComponentRegistry.SELECTED_FREQUENCY.get())),
                "Old frequency value must load without error");

        ItemStack second = new ItemStack(ItemRegistry.MERCURIAL_WAND.get(), 1);
        second.set(DataComponentRegistry.MERCURIAL_WAND_ITEM_MODE.get(), "cycle_capacitor_side");
        ItemStack decodedSecond = ItemStack.CODEC.parse(ops, ItemStack.CODEC.encodeStart(ops, second).getOrThrow()).getOrThrow();
        helper.assertTrue("cycle_capacitor_side".equals(decodedSecond.get(DataComponentRegistry.MERCURIAL_WAND_ITEM_MODE.get())),
                "Second old mode value must load without error");
        helper.assertTrue(new ItemStack(ItemRegistry.MERCURIAL_WAND.get()).get(DataComponentRegistry.MERCURIAL_WAND_ITEM_MODE.get()) == null,
                "New wand stacks carry no mode component");
        helper.succeed();
    }

    // --- Connector status reasons ---

    public static void connectorStatusRedstoneAndLegacyDisabled(GameTestHelper helper) {
        BlockPos supportPos = new BlockPos(2, 2, 2);
        BlockPos connectorPos = new BlockPos(3, 2, 2);
        BlockPos signalPos = new BlockPos(3, 2, 1);
        helper.setBlock(supportPos, Blocks.CHEST);
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.TAKES_OUT));

        helper.runAfterDelay(1, () -> {
            helper.setBlock(signalPos, Blocks.REDSTONE_BLOCK);
            helper.runAfterDelay(1, () -> {
                var connector = helper.getBlockEntity(connectorPos, LogisticsItemConnectorBlockEntity.class);
                helper.assertTrue(LogisticsConnectorStatus.evaluate(connector).idleReason() == IdleReason.REDSTONE_DISABLED,
                        "Redstone signal should report switched off by redstone");
                helper.setBlock(signalPos, Blocks.AIR);
                connector.leafNode().legacyDisabled(true);
                helper.assertTrue(LogisticsConnectorStatus.evaluate(connector).idleReason() == IdleReason.LEGACY_DISABLED,
                        "Legacy disabled latch should report the legacy hint reason");
                helper.succeed();
            });
        });
    }

    public static void connectorStatusNoWireNoTargetAndNoMatching(GameTestHelper helper) {
        BlockPos loneSupport = new BlockPos(2, 2, 2);
        BlockPos loneConnector = new BlockPos(3, 2, 2);
        helper.setBlock(loneSupport, Blocks.CHEST);
        helper.setBlock(loneConnector, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.TAKES_OUT));

        BlockPos sourceStone = new BlockPos(1, 2, 4);
        BlockPos sourceConnector = new BlockPos(2, 2, 4);
        BlockPos targetConnector = new BlockPos(3, 2, 4);
        BlockPos targetChest = new BlockPos(4, 2, 4);
        helper.setBlock(sourceStone, Blocks.STONE);
        helper.setBlock(sourceConnector, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(targetConnector, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(targetChest, Blocks.CHEST);

        helper.runAfterDelay(1, () -> {
            var lone = helper.getBlockEntity(loneConnector, LogisticsItemConnectorBlockEntity.class);
            helper.assertTrue(LogisticsConnectorStatus.evaluate(lone).idleReason() == IdleReason.NO_WIRE,
                    "Connector without a wire should report no wire");

            connectWithWire(helper, sourceConnector, targetConnector);
            helper.runAfterDelay(1, () -> {
                var source = helper.getBlockEntity(sourceConnector, LogisticsItemConnectorBlockEntity.class);
                helper.assertTrue(LogisticsConnectorStatus.evaluate(source).idleReason() == IdleReason.NO_TARGET_CAPABILITY,
                        "Connector attached to stone should report target has no inventory");

                helper.setBlock(sourceStone, Blocks.CHEST);
                helper.runAfterDelay(1, () -> {
                    helper.assertTrue(LogisticsConnectorStatus.evaluate(source).idleReason() != IdleReason.NO_TARGET_CAPABILITY,
                            "Chest target should have an inventory capability");
                    source.colour(DyeColor.RED);
                    helper.getBlockEntity(targetConnector, LogisticsItemConnectorBlockEntity.class).colour(DyeColor.BLUE);
                    helper.assertTrue(LogisticsConnectorStatus.evaluate(source).idleReason() == IdleReason.NO_MATCHING_CONNECTOR,
                            "Different connector colours should report no matching connector of this colour");
                    helper.succeed();
                });
            });
        });
    }

    public static void connectorStatusNothingToMoveFilterBlockedAndFull(GameTestHelper helper) {
        BlockPos sourceChestPos = new BlockPos(1, 2, 2);
        BlockPos sourceConnectorPos = new BlockPos(2, 2, 2);
        BlockPos targetConnectorPos = new BlockPos(3, 2, 2);
        BlockPos targetChestPos = new BlockPos(4, 2, 2);
        helper.setBlock(sourceChestPos, Blocks.CHEST);
        helper.setBlock(sourceConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(targetConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(targetChestPos, Blocks.CHEST);

        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, sourceConnectorPos, targetConnectorPos);
            helper.runAfterDelay(1, () -> {
                var extractor = helper.getBlockEntity(sourceConnectorPos, LogisticsItemConnectorBlockEntity.class);
                helper.assertTrue(LogisticsConnectorStatus.evaluate(extractor).idleReason() == IdleReason.NOTHING_TO_MOVE,
                        "Empty source chest should report nothing to move");

                helper.getBlockEntity(sourceChestPos, ChestBlockEntity.class)
                        .setItem(0, new ItemStack(ItemRegistry.PURIFIED_GOLD.get(), 1));
                extractor.filter().filter(Filter.of(helper.getLevel().registryAccess(), new ItemStack(ItemRegistry.LIST_FILTER.get())));
                helper.assertTrue(LogisticsConnectorStatus.evaluate(extractor).idleReason() == IdleReason.FILTER_BLOCKED,
                        "Empty allow-list filter should report filter lets nothing through");

                extractor.filter().filter(Filter.empty());
                var targetChest = helper.getBlockEntity(targetChestPos, ChestBlockEntity.class);
                for (int slot = 0; slot < targetChest.getContainerSize(); slot++) {
                    targetChest.setItem(slot, new ItemStack(Items.STONE, 64));
                }
                helper.assertTrue(LogisticsConnectorStatus.evaluate(extractor).idleReason() == IdleReason.DESTINATIONS_FULL,
                        "Full target chest should report destinations full");
                helper.succeed();
            });
        });
    }

    public static void fluidConnectorStatusReasons(GameTestHelper helper) {
        BlockPos sourceTankPos = new BlockPos(1, 2, 2);
        BlockPos sourceConnectorPos = new BlockPos(2, 2, 2);
        BlockPos targetConnectorPos = new BlockPos(3, 2, 2);
        BlockPos targetTankPos = new BlockPos(4, 2, 2);
        helper.setBlock(sourceTankPos, BlockRegistry.TANK.get());
        helper.setBlock(sourceConnectorPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(targetConnectorPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(targetTankPos, BlockRegistry.TANK.get());

        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, sourceConnectorPos, targetConnectorPos);
            helper.runAfterDelay(1, () -> {
                var extractor = helper.getBlockEntity(sourceConnectorPos, LogisticsFluidConnectorBlockEntity.class);
                helper.assertTrue(LogisticsConnectorStatus.evaluate(extractor).idleReason() == IdleReason.NOTHING_TO_MOVE,
                        "Empty source tank should report nothing to move");
                helper.getBlockEntity(sourceTankPos, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
                extractor.filter().filter(Filter.of(helper.getLevel().registryAccess(), new ItemStack(ItemRegistry.LIST_FILTER.get())));
                helper.assertTrue(LogisticsConnectorStatus.evaluate(extractor).idleReason() == IdleReason.FILTER_BLOCKED,
                        "Empty fluid filter should report filter lets nothing through");
                helper.succeed();
            });
        });
    }

    // --- Connector target position without synced targets ---

    public static void connectorTargetPosFallsBackToFacingWithoutSyncedTargets(GameTestHelper helper) {
        BlockPos pos = new BlockPos(5, 3, 7);
        for (Direction facing : Direction.values()) {
            BlockPos expected = pos.relative(facing.getOpposite());
            var item = new LogisticsItemConnectorBlockEntity(pos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                    .setValue(BlockStateProperties.FACING, facing));
            helper.assertTrue(item.leafNode().targets().isEmpty(), "Item connector should start without synced targets");
            helper.assertTrue(item.targetPos().equals(expected),
                    "Item connector facing " + facing + " should target " + expected + ", got " + item.targetPos());

            var fluid = new LogisticsFluidConnectorBlockEntity(pos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                    .setValue(BlockStateProperties.FACING, facing));
            helper.assertTrue(fluid.leafNode().targets().isEmpty(), "Fluid connector should start without synced targets");
            helper.assertTrue(fluid.targetPos().equals(expected),
                    "Fluid connector facing " + facing + " should target " + expected + ", got " + fluid.targetPos());

            var flux = new LogisticsMercuryFluxConnectorBlockEntity(pos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get().defaultBlockState()
                    .setValue(BlockStateProperties.FACING, facing));
            helper.assertTrue(flux.leafNode().targets().isEmpty(), "Flux connector should start without synced targets");
            helper.assertTrue(flux.targetPos().equals(expected),
                    "Flux connector facing " + facing + " should target " + expected + ", got " + flux.targetPos());
        }
        helper.succeed();
    }

    // --- Connection node statistics ---

    public static void connectionNodeCountsWiresAndConnectors(GameTestHelper helper) {
        BlockPos nodeA = new BlockPos(1, 2, 2);
        BlockPos itemConnector = new BlockPos(2, 2, 2);
        BlockPos itemSupport = new BlockPos(2, 2, 1);
        BlockPos fluidConnector = new BlockPos(3, 2, 2);
        BlockPos fluidSupport = new BlockPos(3, 2, 1);
        BlockPos nodeB = new BlockPos(4, 2, 2);
        BlockPos fluxConnector = new BlockPos(2, 2, 4);
        BlockPos fluxSupport = new BlockPos(1, 2, 4);

        helper.setBlock(nodeA, BlockRegistry.LOGISTICS_CONNECTION_NODE.get());
        helper.setBlock(nodeB, BlockRegistry.LOGISTICS_CONNECTION_NODE.get());
        helper.setBlock(itemSupport, Blocks.CHEST);
        helper.setBlock(itemConnector, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        helper.setBlock(fluidSupport, BlockRegistry.TANK.get());
        helper.setBlock(fluidConnector, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.SOUTH));
        helper.setBlock(fluxSupport, Blocks.STONE);
        helper.setBlock(fluxConnector, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));

        helper.runAfterDelay(1, () -> {
            connectWithWire(helper, nodeA, itemConnector);
            connectWithWire(helper, itemConnector, fluidConnector);
            connectWithWire(helper, fluidConnector, nodeB);
            connectWithWire(helper, nodeA, fluxConnector);
            helper.runAfterDelay(1, () -> {
                var stats = LogisticsNetworkStats.forNode(helper.getLevel(), helper.absolutePos(nodeA));
                helper.assertTrue(stats.wires() == 4, "Network should count 4 wires, got " + stats.wires());
                helper.assertTrue(stats.connectors() == 3, "Network should count 3 connectors, got " + stats.connectors());
                var isolated = LogisticsNetworkStats.forNode(helper.getLevel(), new BlockPos(0, 0, 0));
                helper.assertTrue(isolated.wires() == 0 && isolated.connectors() == 0, "Unknown node should report zero counts");

                ServerLevel level = helper.getLevel();
                BlockPos absNodeA = helper.absolutePos(nodeA);
                var nodeBlock = BlockRegistry.LOGISTICS_CONNECTION_NODE.get();
                var blockName = level.getBlockState(absNodeA).getBlock().getName();
                helper.assertTrue(level.getBlockEntity(absNodeA) instanceof LogisticsConnectionNodeBlockEntity,
                        "Connection node should have its render block entity");
                helper.assertTrue(ApparatusHud.isApparatusTarget(nodeBlock),
                        "Connection node must be a crosshair ApparatusHud target");
                ApparatusHudSnapshot snapshot = ApparatusHudSnapshot.gather(level, absNodeA);
                helper.assertTrue(!snapshot.isEmpty() && snapshot.title().getString().equals(blockName.getString()),
                        "Connection node crosshair HUD must use the block name as title, got " + snapshot.title());
                helper.assertTrue(snapshot.standalone(), "Connection node crosshair snapshot must be standalone");
                List<ApparatusInfoRow> rows = ApparatusHud.buildRows(snapshot, level, absNodeA, true);
                helper.assertTrue(!rows.isEmpty() && rows.getFirst().text().getString().equals(blockName.getString()),
                        "Connection node crosshair row list must start with the block name");
                String expectedWires = Component.translatable(
                        TheurgyConstants.I18n.Message.LOGISTICS_NODE_WIRES, stats.wires()).getString();
                String expectedConnectors = Component.translatable(
                        TheurgyConstants.I18n.Message.LOGISTICS_NODE_CONNECTORS, stats.connectors()).getString();
                helper.assertTrue(rows.stream().anyMatch(row -> row.text().getString().equals(expectedWires)),
                        "Connection node crosshair HUD must show the wire count, got " + rows);
                helper.assertTrue(rows.stream().anyMatch(row -> row.text().getString().equals(expectedConnectors)),
                        "Connection node crosshair HUD must show the connector count, got " + rows);

                //Network codec round trip without a block entity.
                var raw = Unpooled.buffer();
                var buf = new RegistryFriendlyByteBuf(raw, level.registryAccess());
                ApparatusHudSnapshot.STREAM_CODEC.encode(buf, snapshot);
                ApparatusHudSnapshot decoded = ApparatusHudSnapshot.STREAM_CODEC.decode(buf);
                helper.assertTrue(decoded.equals(snapshot),
                        "Connection node crosshair snapshot must survive the network codec, got " + decoded);
                raw.release();

                //Fallback top-centre HUD still works when the crosshair HUD is disabled.
                helper.assertTrue(InWorldHUDRegistry.hasProviders(level, absNodeA),
                        "Connection node must have an applicable fallback Theurgy HUD");
                InWorldHUDBuilder hudBuilder = new InWorldHUDBuilder();
                hudBuilder.append(InWorldHUDRegistry.gatherClientSnapshot(level, absNodeA));
                hudBuilder.append(InWorldHUDRegistry.gatherServerSnapshot(null, level, absNodeA));
                InWorldHUDSnapshot hud = hudBuilder.build();
                helper.assertTrue(hud.title().map(title -> title.getString().equals(blockName.getString())).orElse(false),
                        "Connection node fallback HUD must use the block name as title, got " + hud.title());
                helper.assertTrue(hud.lines().stream().anyMatch(line -> line.getString().equals(expectedWires)),
                        "Connection node fallback HUD must show the wire count, got " + hud.lines());
                helper.assertTrue(hud.lines().stream().anyMatch(line -> line.getString().equals(expectedConnectors)),
                        "Connection node fallback HUD must show the connector count, got " + hud.lines());
                helper.succeed();
            });
        });
    }

    // --- Wire linking ---

    public static void wireLinkingConnectsRemovesAndRefunds(GameTestHelper helper) {
        BlockPos supportA = new BlockPos(1, 2, 2);
        BlockPos connectorA = new BlockPos(2, 2, 2);
        BlockPos connectorB = new BlockPos(4, 2, 2);
        BlockPos supportB = new BlockPos(5, 2, 2);
        helper.setBlock(supportA, Blocks.STONE);
        helper.setBlock(supportB, Blocks.STONE);
        helper.setBlock(connectorA, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(connectorB, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));

        helper.runAfterDelay(1, () -> {
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            var stack = new ItemStack(ItemRegistry.COPPER_WIRE.get(), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);

            helper.useBlock(connectorA, player, centeredHitResult(helper, connectorA));
            var start = WireEndPoint.load(player.getMainHandItem());
            helper.assertTrue(start != null && start.pos().equals(helper.absolutePos(connectorA)),
                    "First click should choose the start point");
            helper.assertTrue(player.getMainHandItem().getCount() == 2, "Choosing a start point must not consume the wire");

            helper.useBlock(connectorB, player, centeredHitResult(helper, connectorB));
            helper.assertTrue(Wires.get(helper.getLevel()).getWire(helper.absolutePos(connectorA), helper.absolutePos(connectorB)) != null,
                    "Second click should connect the wire");
            helper.assertTrue(WireEndPoint.load(player.getMainHandItem()) == null, "Connecting clears the start point");
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "Connecting consumes one wire");

            helper.useBlock(connectorA, player, centeredHitResult(helper, connectorA));
            helper.useBlock(connectorB, player, centeredHitResult(helper, connectorB));
            helper.assertTrue(Wires.get(helper.getLevel()).getWire(helper.absolutePos(connectorA), helper.absolutePos(connectorB)) == null,
                    "Clicking an existing wire removes it");
            helper.assertTrue(WireEndPoint.load(player.getMainHandItem()) == null, "Removing clears the start point");
            helper.assertTrue(player.getMainHandItem().getCount() == 2, "Removing refunds the wire item");
            helper.succeed();
        });
    }

    public static void wireLinkingTooFarSameBlockWrongDimensionAndCancel(GameTestHelper helper) {
        BlockPos supportA = new BlockPos(1, 2, 2);
        BlockPos connectorA = new BlockPos(2, 2, 2);
        BlockPos connectorB = new BlockPos(4, 2, 2);
        BlockPos supportB = new BlockPos(5, 2, 2);
        helper.setBlock(supportA, Blocks.STONE);
        helper.setBlock(supportB, Blocks.STONE);
        helper.setBlock(connectorA, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(connectorB, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));

        helper.runAfterDelay(1, () -> {
            var level = helper.getLevel();
            var absA = helper.absolutePos(connectorA);
            var absB = helper.absolutePos(connectorB);

            var wrongDim = ResourceKey.create(Registries.DIMENSION, Identifier.parse("minecraft:the_nether"));
            helper.assertTrue(WireLinkState.forEndpoint(wrongDim, level.dimension(), absA, absB, null, 32) == WireLinkState.WRONG_DIMENSION,
                    "Different dimensions must be impossible");
            helper.assertTrue(WireLinkState.forEndpoint(level.dimension(), level.dimension(), absA, absA, null, 32) == WireLinkState.SAME_BLOCK,
                    "Same block must be impossible");
            helper.assertTrue(WireLinkState.forEndpoint(level.dimension(), level.dimension(), absA, absA.offset(33, 0, 0), null, 32) == WireLinkState.OUT_OF_RANGE,
                    "More than 32 blocks must be out of range");

            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            var stack = new ItemStack(ItemRegistry.COPPER_WIRE.get(), 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);

            // Too far: store a start point 40 blocks away without needing a real block there.
            new WireEndPoint(absA.offset(40, 0, 0), level.dimension()).save(player.getMainHandItem());
            helper.useBlock(connectorB, player, centeredHitResult(helper, connectorB));
            helper.assertTrue(Wires.get(level).getWire(absA.offset(40, 0, 0), absB) == null, "Too far must not create a wire");
            helper.assertTrue(WireEndPoint.load(player.getMainHandItem()) != null, "Too far keeps the start point for another try");

            // Same block: click one connector twice.
            WireEndPoint.removeFrom(player.getMainHandItem());
            helper.useBlock(connectorA, player, centeredHitResult(helper, connectorA));
            helper.useBlock(connectorA, player, centeredHitResult(helper, connectorA));
            helper.assertTrue(Wires.get(level).getWires(absA).isEmpty(), "Clicking the same block twice must not create a wire");

            // Wrong dimension.
            new WireEndPoint(absA, wrongDim).save(player.getMainHandItem());
            helper.useBlock(connectorB, player, centeredHitResult(helper, connectorB));
            helper.assertTrue(Wires.get(level).getWires(absB).isEmpty(), "Wrong dimension must not create a wire");
            helper.assertTrue(WireEndPoint.load(player.getMainHandItem()) != null, "Wrong dimension keeps the start point");

            // Sneak-click cancels the start point even on a connector.
            new WireEndPoint(absA, level.dimension()).save(player.getMainHandItem());
            player.setShiftKeyDown(true);
            helper.useBlock(connectorB, player, centeredHitResult(helper, connectorB));
            player.setShiftKeyDown(false);
            helper.assertTrue(WireEndPoint.load(player.getMainHandItem()) == null, "Sneak-click should cancel the start point");
            helper.assertTrue(Wires.get(level).getWire(absA, absB) == null, "Cancelling must not create a wire");
            helper.succeed();
        });
    }

    // --- Wire curve ---

    public static void wireCurveSharedByWiresAndPulsesInBothDirections(GameTestHelper helper) {
        //Different heights, both endpoint orders, and vertical wires.
        assertPulseFollowsWireCurve(helper, new Vec3(1, 2, 3), new Vec3(4, 7, 6));
        assertPulseFollowsWireCurve(helper, new Vec3(4, 7, 6), new Vec3(1, 2, 3));
        assertPulseFollowsWireCurve(helper, new Vec3(2, 1.5, 2), new Vec3(2, 6.5, 2));
        assertPulseFollowsWireCurve(helper, new Vec3(2, 6.5, 2), new Vec3(2, 1.5, 2));
        assertPulseFollowsWireCurve(helper, new Vec3(0, 4, 0), new Vec3(5, 4, 2));
        helper.succeed();
    }

    private static void assertPulseFollowsWireCurve(GameTestHelper helper, Vec3 from, Vec3 to) {
        Vec3[] wire = WireSlackHelper.getInterpolatedPoints(from, to);
        Vec3[] wireOtherOrder = WireSlackHelper.getInterpolatedPoints(to, from);
        helper.assertTrue(wire.length == wireOtherOrder.length, "Wire curve length must not depend on endpoint order");
        boolean sameHeight = from.y() == to.y();
        for (int i = 0; i < wire.length; i++) {
            Vec3 other = sameHeight ? wireOtherOrder[wireOtherOrder.length - 1 - i] : wireOtherOrder[i];
            helper.assertTrue(wire[i].distanceTo(other) < 1.0e-9,
                    "Wire curve must be identical whichever way round the endpoints are given at point " + i);
        }
        Vec3 lower = from.y() <= to.y() ? from : to;
        Vec3 higher = from.y() <= to.y() ? to : from;
        helper.assertTrue(wire[0].distanceTo(lower) < 1.0e-9 && wire[wire.length - 1].distanceTo(higher) < 1.0e-9,
                "Wire curve canonical endpoints should be the lower and higher ends");

        Vec3[] pulse = WireSlackHelper.getDirectedInterpolatedPoints(from, to);
        helper.assertTrue(pulse.length == wire.length, "Pulse curve must have the same sample count as the wire curve");
        helper.assertTrue(pulse[0].distanceTo(from) < 1.0e-9, "Pulse curve must start at the source endpoint");
        helper.assertTrue(pulse[pulse.length - 1].distanceTo(to) < 1.0e-9, "Pulse curve must end at the destination endpoint");
        boolean reversed = from.y() > to.y();
        for (int i = 0; i < pulse.length; i++) {
            Vec3 expected = reversed ? wire[wire.length - 1 - i] : wire[i];
            helper.assertTrue(pulse[i].distanceTo(expected) < 1.0e-9,
                    "Pulse sample " + i + " must lie on the wire curve");
        }

        List<Vec3> wirePolyline = List.of(wire);
        List<Vec3> pulsePolyline = List.of(pulse);
        double wireLength = WireSlackHelper.polylineLength(wirePolyline);
        double pulseLength = WireSlackHelper.polylineLength(pulsePolyline);
        helper.assertTrue(Math.abs(wireLength - pulseLength) < 1.0e-9, "Pulse and wire polyline lengths must match");
        for (double progress : new double[]{0.0, 0.25, 0.5, 0.75, 1.0}) {
            Vec3 pulsePoint = WireSlackHelper.pointAlong(pulsePolyline, pulseLength, progress * pulseLength);
            double wireProgress = reversed ? 1.0 - progress : progress;
            Vec3 wirePoint = WireSlackHelper.pointAlong(wirePolyline, wireLength, wireProgress * wireLength);
            helper.assertTrue(pulsePoint.distanceTo(wirePoint) < 1.0e-5,
                    "Pulse at progress " + progress + " must lie on the wire curve for source " + from + " and destination " + to);
        }
    }

    // --- Wire pulses ---

    public static void itemTransferReportsPulsePathInDirection(GameTestHelper helper) {
        BlockPos sourceChestPos = new BlockPos(1, 2, 2);
        BlockPos sourceConnectorPos = new BlockPos(2, 2, 2);
        BlockPos nodePos = new BlockPos(3, 2, 2);
        BlockPos targetConnectorPos = new BlockPos(4, 2, 2);
        BlockPos targetChestPos = new BlockPos(5, 2, 2);
        helper.setBlock(sourceChestPos, Blocks.CHEST);
        helper.setBlock(sourceConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(nodePos, BlockRegistry.LOGISTICS_CONNECTION_NODE.get());
        helper.setBlock(targetConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(targetChestPos, Blocks.CHEST);

        helper.runAfterDelay(1, () -> {
            helper.getBlockEntity(sourceChestPos, ChestBlockEntity.class)
                    .setItem(0, new ItemStack(ItemRegistry.PURIFIED_GOLD.get(), 1));
            connectWithWire(helper, sourceConnectorPos, nodePos);
            connectWithWire(helper, nodePos, targetConnectorPos);
        });

        var expected = List.of(helper.absolutePos(sourceConnectorPos), helper.absolutePos(nodePos), helper.absolutePos(targetConnectorPos));
        helper.succeedWhen(() -> {
            var pulses = MercuryFluxWirePulseSync.get().activePulsePaths();
            WirePulsePath itemPulse = pulses.stream()
                    .filter(path -> path.resource() == LogisticsResourceType.ITEM)
                    .filter(path -> path.nodes().equals(expected))
                    .findFirst().orElse(null);
            helper.assertTrue(itemPulse != null, "Item transfer should report an ITEM pulse on the source->node->destination path, got " + pulses);
        });
    }

    public static void fluidTransferReportsPulsePathInDirection(GameTestHelper helper) {
        BlockPos sourceTankPos = new BlockPos(1, 2, 2);
        BlockPos sourceConnectorPos = new BlockPos(2, 2, 2);
        BlockPos nodePos = new BlockPos(3, 2, 2);
        BlockPos targetConnectorPos = new BlockPos(4, 2, 2);
        BlockPos targetTankPos = new BlockPos(5, 2, 2);
        helper.setBlock(sourceTankPos, BlockRegistry.TANK.get());
        helper.setBlock(sourceConnectorPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(nodePos, BlockRegistry.LOGISTICS_CONNECTION_NODE.get());
        helper.setBlock(targetConnectorPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY,
                        LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(targetTankPos, BlockRegistry.TANK.get());

        helper.runAfterDelay(1, () -> {
            helper.getBlockEntity(sourceTankPos, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            connectWithWire(helper, sourceConnectorPos, nodePos);
            connectWithWire(helper, nodePos, targetConnectorPos);
        });

        var expected = List.of(helper.absolutePos(sourceConnectorPos), helper.absolutePos(nodePos), helper.absolutePos(targetConnectorPos));
        helper.succeedWhen(() -> {
            var pulses = MercuryFluxWirePulseSync.get().activePulsePaths();
            WirePulsePath fluidPulse = pulses.stream()
                    .filter(path -> path.resource() == LogisticsResourceType.FLUID)
                    .filter(path -> path.nodes().equals(expected))
                    .findFirst().orElse(null);
            helper.assertTrue(fluidPulse != null, "Fluid transfer should report a FLUID pulse on the source->node->destination path, got " + pulses);
        });
    }

    // --- Helpers ---

    private static void useWandOn(GameTestHelper helper, Player player, BlockPos pos, Direction face) {
        var stack = player.getMainHandItem();
        var hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(pos)), face, helper.absolutePos(pos), false);
        stack.getItem().onItemUseFirst(stack, new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    private static void connectWithWire(GameTestHelper helper, BlockPos first, BlockPos second) {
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
