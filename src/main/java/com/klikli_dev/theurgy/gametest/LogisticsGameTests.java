// SPDX-FileCopyrightText: 2022 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.logistics.legacy.LegacyLogisticsConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logistics.legacy.LegacyLogisticsConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logistics.legacy.LegacyLogisticsRegistry;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsconnectionnode.LogisticsConnectionNodeBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.extractor.LogisticsFluidExtractorBehaviour;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.extractor.LogisticsItemExtractorBehaviour;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.logisticsnexus.LogisticsNexusBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.behaviour.filter.Filter;
import com.klikli_dev.theurgy.content.behaviour.logistics.LeafNodeMode;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.logistics.Logistics;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import com.klikli_dev.theurgy.logistics.Wires;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;
import java.util.UUID;

public class LogisticsGameTests {

    private static final BlockPos NODE_POS = new BlockPos(2, 2, 2);
    private static final BlockPos INSERTER_POS = new BlockPos(3, 2, 2);
    private static final BlockPos EXTRACTOR_POS = new BlockPos(4, 2, 2);
    private static final BlockPos FLUID_SOURCE_POS = new BlockPos(1, 2, 2);
    private static final BlockPos FLUID_EXTRACTOR_POS = new BlockPos(2, 2, 2);
    private static final BlockPos FLUID_INSERTER_POS = new BlockPos(4, 2, 2);
    private static final BlockPos FLUID_TANK_POS = new BlockPos(5, 2, 2);
    private static final BlockPos ITEM_INSERTER_TARGET_POS = new BlockPos(2, 2, 2);
    private static final BlockPos ITEM_INSERTER_POS = new BlockPos(3, 2, 2);
    private static final BlockPos ITEM_EXTRACTOR_POS = new BlockPos(5, 2, 2);
    private static final BlockPos ITEM_EXTRACTOR_TARGET_POS = new BlockPos(6, 2, 2);
    private static final BlockPos NEXUS_A_POS = new BlockPos(2, 2, 2);
    private static final BlockPos NEXUS_B_POS = new BlockPos(6, 2, 2);
    private static final BlockPos ATTACHED_NODE_POS = new BlockPos(2, 2, 1);
    private static final BlockPos DETACHED_NODE_POS = new BlockPos(1, 2, 2);

    // --- Connection Node ---

    public static void connectionNodePlacement(GameTestHelper helper) {
        helper.setBlock(NODE_POS, BlockRegistry.LOGISTICS_CONNECTION_NODE.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));

        helper.assertBlockPresent(BlockRegistry.LOGISTICS_CONNECTION_NODE.get(), NODE_POS);
        helper.assertBlockProperty(NODE_POS, BlockStateProperties.FACING, Direction.NORTH);
        helper.succeed();
    }

    public static void connectionNodeLightLevelAndOrbCenter(GameTestHelper helper) {
        BlockPos absolutePos = helper.absolutePos(NODE_POS);
        Vec3 expectedCenter = new Vec3(0.5, 0.5, 0.5);
        for (Direction facing : Direction.values()) {
            var inactiveState = BlockRegistry.LOGISTICS_CONNECTION_NODE.get()
                    .defaultBlockState()
                    .setValue(BlockStateProperties.FACING, facing);
            helper.assertTrue(!inactiveState.getValue(LogisticsConnectionNodeBlock.ACTIVE),
                    "Connection node should default to ACTIVE=false for facing " + facing);
            helper.setBlock(NODE_POS, inactiveState);

            int inactiveLight = inactiveState.getLightEmission(helper.getLevel(), absolutePos);
            if (inactiveLight != 0) {
                helper.fail("Expected unconnected connection node light emission 0 for facing " + facing + ", got " + inactiveLight);
            }

            var activeState = inactiveState.setValue(LogisticsConnectionNodeBlock.ACTIVE, true);
            helper.setBlock(NODE_POS, activeState);

            int activeLight = activeState.getLightEmission(helper.getLevel(), absolutePos);
            if (activeLight != 3) {
                helper.fail("Expected connected connection node light emission 3 for facing " + facing + ", got " + activeLight);
            }

            Vec3 orbCenter = LogisticsConnectionNodeBlock.orbCenterLocal(facing);
            if (orbCenter.distanceTo(expectedCenter) > 1.0e-6) {
                helper.fail("Expected orb center " + expectedCenter + " for facing " + facing + ", got " + orbCenter);
            }
        }
        helper.succeed();
    }

    public static void connectionNodeWireConnectAndDisconnect(GameTestHelper helper) {
        BlockPos nodeA = new BlockPos(2, 2, 2);
        BlockPos nodeB = new BlockPos(4, 2, 2);
        helper.setBlock(nodeA, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());
        helper.setBlock(nodeB, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());

        helper.assertBlockProperty(nodeA, LogisticsConnectionNodeBlock.ACTIVE, false);
        helper.assertBlockProperty(nodeB, LogisticsConnectionNodeBlock.ACTIVE, false);

        connectWithWire(helper, nodeA, nodeB);
        helper.assertBlockProperty(nodeA, LogisticsConnectionNodeBlock.ACTIVE, true);
        helper.assertBlockProperty(nodeB, LogisticsConnectionNodeBlock.ACTIVE, true);

        var level = helper.getLevel();
        var wire = Wires.get(level).getWire(helper.absolutePos(nodeA), helper.absolutePos(nodeB));
        helper.assertTrue(wire != null, "Expected wire between nodeA and nodeB");

        Wires.get(level).removeWire(wire);
        helper.assertBlockProperty(nodeA, LogisticsConnectionNodeBlock.ACTIVE, false);
        helper.assertBlockProperty(nodeB, LogisticsConnectionNodeBlock.ACTIVE, false);
        helper.succeed();
    }

    public static void connectionNodeBreakOneEndDarkensOther(GameTestHelper helper) {
        BlockPos nodeA = new BlockPos(2, 2, 2);
        BlockPos nodeB = new BlockPos(4, 2, 2);
        helper.setBlock(nodeA, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());
        helper.setBlock(nodeB, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());

        connectWithWire(helper, nodeA, nodeB);
        helper.assertBlockProperty(nodeA, LogisticsConnectionNodeBlock.ACTIVE, true);
        helper.assertBlockProperty(nodeB, LogisticsConnectionNodeBlock.ACTIVE, true);

        helper.setBlock(nodeA, Blocks.AIR);
        helper.assertBlockProperty(nodeB, LogisticsConnectionNodeBlock.ACTIVE, false);
        helper.succeed();
    }

    public static void connectionNodeTwoWiresStaysLitWhenOneRemoved(GameTestHelper helper) {
        BlockPos nodeA = new BlockPos(2, 2, 2);
        BlockPos nodeB = new BlockPos(4, 2, 2);
        BlockPos nodeC = new BlockPos(6, 2, 2);
        helper.setBlock(nodeA, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());
        helper.setBlock(nodeB, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());
        helper.setBlock(nodeC, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());

        connectWithWire(helper, nodeA, nodeB);
        connectWithWire(helper, nodeB, nodeC);
        helper.assertBlockProperty(nodeA, LogisticsConnectionNodeBlock.ACTIVE, true);
        helper.assertBlockProperty(nodeB, LogisticsConnectionNodeBlock.ACTIVE, true);
        helper.assertBlockProperty(nodeC, LogisticsConnectionNodeBlock.ACTIVE, true);

        var level = helper.getLevel();
        var wireAB = Wires.get(level).getWire(helper.absolutePos(nodeA), helper.absolutePos(nodeB));
        helper.assertTrue(wireAB != null, "Expected wire between nodeA and nodeB");
        Wires.get(level).removeWire(wireAB);

        helper.assertBlockProperty(nodeA, LogisticsConnectionNodeBlock.ACTIVE, false);
        helper.assertBlockProperty(nodeB, LogisticsConnectionNodeBlock.ACTIVE, true);
        helper.assertBlockProperty(nodeC, LogisticsConnectionNodeBlock.ACTIVE, true);
        helper.succeed();
    }

    public static void connectionNodeNexusAttachAndRemove(GameTestHelper helper) {
        BlockPos nexusPos = new BlockPos(3, 2, 3);
        BlockPos attachedBefore = new BlockPos(3, 2, 2);
        BlockPos attachedAfter = new BlockPos(4, 2, 3);

        // Node placed before nexus -> nexus refreshNetworkState connects and lights it.
        helper.setBlock(attachedBefore, BlockRegistry.LOGISTICS_CONNECTION_NODE.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        helper.assertBlockProperty(attachedBefore, LogisticsConnectionNodeBlock.ACTIVE, false);

        helper.setBlock(nexusPos, BlockRegistry.LOGISTICS_NEXUS.get());
        helper.assertBlockProperty(attachedBefore, LogisticsConnectionNodeBlock.ACTIVE, true);

        // Node placed after nexus -> node onPlace connects and lights it.
        helper.setBlock(attachedAfter, BlockRegistry.LOGISTICS_CONNECTION_NODE.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.assertBlockProperty(attachedAfter, LogisticsConnectionNodeBlock.ACTIVE, true);

        // Replacing nexus with stone (non-air so nodes survive canSurvive) removes the nexus edge and darkens both nodes.
        helper.setBlock(nexusPos, Blocks.STONE);
        helper.assertBlockProperty(attachedBefore, LogisticsConnectionNodeBlock.ACTIVE, false);
        helper.assertBlockProperty(attachedAfter, LogisticsConnectionNodeBlock.ACTIVE, false);
        helper.succeed();
    }

    public static void connectionNodeReconcileUpdatesStaleStates(GameTestHelper helper) {
        BlockPos nexusPos = new BlockPos(3, 2, 3);
        BlockPos nexusNode = new BlockPos(3, 2, 2);
        BlockPos wireA = new BlockPos(1, 2, 2);
        BlockPos wireB = new BlockPos(1, 2, 4);
        BlockPos loneNode = new BlockPos(5, 2, 2);

        helper.setBlock(nexusPos, BlockRegistry.LOGISTICS_NEXUS.get());
        helper.setBlock(nexusNode, BlockRegistry.LOGISTICS_CONNECTION_NODE.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        helper.setBlock(wireA, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());
        helper.setBlock(wireB, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());
        connectWithWire(helper, wireA, wireB);
        helper.setBlock(loneNode, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());

        // Force stale states directly (simulating pre-property or out-of-sync saved chunks).
        var level = helper.getLevel();
        level.setBlock(helper.absolutePos(nexusNode), helper.getBlockState(nexusNode).setValue(LogisticsConnectionNodeBlock.ACTIVE, false), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(helper.absolutePos(wireA), helper.getBlockState(wireA).setValue(LogisticsConnectionNodeBlock.ACTIVE, false), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(helper.absolutePos(loneNode), helper.getBlockState(loneNode).setValue(LogisticsConnectionNodeBlock.ACTIVE, true), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);

        LevelChunk chunk = level.getChunkAt(helper.absolutePos(nexusNode));
        LogisticsConnectionNodeBlock.reconcileNodesInChunk(level, chunk);

        helper.assertBlockProperty(nexusNode, LogisticsConnectionNodeBlock.ACTIVE, true);
        helper.assertBlockProperty(wireA, LogisticsConnectionNodeBlock.ACTIVE, true);
        helper.assertBlockProperty(wireB, LogisticsConnectionNodeBlock.ACTIVE, true);
        helper.assertBlockProperty(loneNode, LogisticsConnectionNodeBlock.ACTIVE, false);
        helper.succeed();
    }

    public static void connectionNodeStateChangePreservesWiresAndNetwork(GameTestHelper helper) {
        BlockPos nodeA = new BlockPos(2, 2, 2);
        BlockPos nodeB = new BlockPos(4, 2, 2);
        helper.setBlock(nodeA, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());
        helper.setBlock(nodeB, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());

        connectWithWire(helper, nodeA, nodeB);
        var level = helper.getLevel();
        var absA = helper.absolutePos(nodeA);
        var absB = helper.absolutePos(nodeB);
        var globalA = GlobalPos.of(level.dimension(), absA);
        var globalB = GlobalPos.of(level.dimension(), absB);

        helper.assertTrue(Wires.get(level).getWire(absA, absB) != null, "Wire should exist after connect");
        var netBefore = Logistics.get().getNetwork(globalA);
        helper.assertTrue(netBefore != null && netBefore.nodes().contains(globalB), "Network should link both nodes");

        // Flip ACTIVE false -> true via updateActiveState and verify wires and network remain intact.
        level.setBlock(absA, helper.getBlockState(nodeA).setValue(LogisticsConnectionNodeBlock.ACTIVE, false), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        LogisticsConnectionNodeBlock.updateActiveState(level, absA);

        helper.assertBlockProperty(nodeA, LogisticsConnectionNodeBlock.ACTIVE, true);
        helper.assertTrue(Wires.get(level).getWire(absA, absB) != null, "Wire should remain after ACTIVE state change");
        var netAfter = Logistics.get().getNetwork(globalA);
        helper.assertTrue(netAfter != null && netAfter.nodes().contains(globalB), "Network registration should remain intact after ACTIVE state change");
        helper.assertTrue(Logistics.get().hasConnection(globalA, globalB), "Graph edge should remain intact after ACTIVE state change");
        helper.succeed();
    }

    public static void connectionNodeHasBlockEntityAfterPlacement(GameTestHelper helper) {
        BlockPos nodePos = new BlockPos(2, 2, 2);
        helper.setBlock(nodePos, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());

        var blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(nodePos));
        helper.assertTrue(blockEntity instanceof LogisticsConnectionNodeBlockEntity,
                "Expected LogisticsConnectionNodeBlockEntity after placement, got " + blockEntity);
        helper.succeed();
    }

    public static void connectionNodeReconcileCreatesMissingBlockEntity(GameTestHelper helper) {
        BlockPos nodeA = new BlockPos(2, 2, 2);
        BlockPos nodeB = new BlockPos(4, 2, 2);
        helper.setBlock(nodeA, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());
        helper.setBlock(nodeB, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState());
        connectWithWire(helper, nodeA, nodeB);

        var level = helper.getLevel();
        var absA = helper.absolutePos(nodeA);
        var absB = helper.absolutePos(nodeB);
        var globalA = GlobalPos.of(level.dimension(), absA);
        var globalB = GlobalPos.of(level.dimension(), absB);

        // Simulate a chunk saved before nodes had a block entity by removing the block entity directly.
        LevelChunk chunk = level.getChunkAt(absA);
        chunk.removeBlockEntity(absA);
        helper.assertTrue(chunk.getBlockEntity(absA) == null, "Expected block entity to be missing before reconcile");

        LogisticsConnectionNodeBlock.reconcileNodesInChunk(level, chunk);

        var restored = chunk.getBlockEntity(absA);
        helper.assertTrue(restored instanceof LogisticsConnectionNodeBlockEntity,
                "Reconcile should create a missing LogisticsConnectionNodeBlockEntity, got " + restored);
        helper.assertBlockProperty(nodeA, LogisticsConnectionNodeBlock.ACTIVE, true);
        helper.assertTrue(Wires.get(level).getWire(absA, absB) != null, "Wire should remain intact after reconcile");
        var netAfter = Logistics.get().getNetwork(globalA);
        helper.assertTrue(netAfter != null && netAfter.nodes().contains(globalB),
                "Network should remain intact after reconcile");
        helper.assertTrue(Logistics.get().hasConnection(globalA, globalB),
                "Graph edge should remain intact after reconcile");
        helper.succeed();
    }

    // --- Item Connector ---

    public static void itemConnectorPlacement(GameTestHelper helper) {
        helper.setBlock(INSERTER_POS, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));

        helper.assertBlockPresent(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get(), INSERTER_POS);
        helper.assertBlockProperty(INSERTER_POS, BlockStateProperties.FACING, Direction.NORTH);
        helper.assertBlockProperty(INSERTER_POS, LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN);
        helper.succeed();
    }

    public static void itemConnectorPlacementTakesOut(GameTestHelper helper) {
        helper.setBlock(EXTRACTOR_POS, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get()
                .defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT));

        helper.assertBlockPresent(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get(), EXTRACTOR_POS);
        helper.assertBlockProperty(EXTRACTOR_POS, BlockStateProperties.FACING, Direction.NORTH);
        helper.assertBlockProperty(EXTRACTOR_POS, LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT);
        helper.succeed();
    }

    public static void itemConnectorRestoresAttachedTargetOnLoad(GameTestHelper helper) {
        helper.setBlock(INSERTER_POS, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));

        helper.runAfterDelay(1, () -> {
            var connector = helper.getBlockEntity(INSERTER_POS, LogisticsItemConnectorBlockEntity.class);
            connector.leafNode().targets().clear();
            connector.onLoad();

            helper.assertTrue(connector.leafNode().targets().size() == 1, "Item connector should restore its attached target on load");
            helper.assertTrue(connector.leafNode().targets().getFirst().equals(helper.absolutePos(INSERTER_POS).west()), "Item connector should target the attached block");
            helper.succeed();
        });
    }

    public static void fluidConnectorRestoresAttachedTargetOnLoad(GameTestHelper helper) {
        helper.setBlock(FLUID_INSERTER_POS, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));

        helper.runAfterDelay(1, () -> {
            var connector = helper.getBlockEntity(FLUID_INSERTER_POS, LogisticsFluidConnectorBlockEntity.class);
            connector.leafNode().targets().clear();
            connector.onLoad();

            helper.assertTrue(connector.leafNode().targets().size() == 1, "Fluid connector should restore its attached target on load");
            helper.assertTrue(connector.leafNode().targets().getFirst().equals(helper.absolutePos(FLUID_INSERTER_POS).east()), "Fluid connector should target the attached block");
            helper.succeed();
        });
    }

    public static void logisticsNexusPairsAcrossPlacement(GameTestHelper helper) {
        var nexusId = UUID.randomUUID();

        helper.setBlock(NEXUS_A_POS, BlockRegistry.LOGISTICS_NEXUS.get());
        helper.setBlock(NEXUS_B_POS, BlockRegistry.LOGISTICS_NEXUS.get());

        helper.runAfterDelay(1, () -> {
            var nexusA = helper.getBlockEntity(NEXUS_A_POS, LogisticsNexusBlockEntity.class);
            var nexusB = helper.getBlockEntity(NEXUS_B_POS, LogisticsNexusBlockEntity.class);
            nexusA.setNexusId(nexusId);
            nexusB.setNexusId(nexusId);
        });

        helper.succeedWhen(() -> {
            var level = helper.getLevel();
            var network = Logistics.get().getNetwork(GlobalPos.of(level.dimension(), helper.absolutePos(NEXUS_A_POS)));
            helper.assertTrue(network != null, "First nexus should have a network after pairing");
            helper.assertTrue(network.nodes().contains(GlobalPos.of(level.dimension(), helper.absolutePos(NEXUS_B_POS))), "Second nexus should join the first nexus network");
        });
    }

    public static void logisticsConnectionNodeOnlyConnectsWhenAttachedToNexus(GameTestHelper helper) {
        helper.setBlock(NEXUS_A_POS, BlockRegistry.LOGISTICS_NEXUS.get());
        helper.setBlock(ATTACHED_NODE_POS, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.NORTH));
        helper.setBlock(DETACHED_NODE_POS, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));

        helper.succeedWhen(() -> {
            var level = helper.getLevel();
            var attachedNetwork = Logistics.get().getNetwork(GlobalPos.of(level.dimension(), helper.absolutePos(ATTACHED_NODE_POS)));
            var detachedNetwork = Logistics.get().getNetwork(GlobalPos.of(level.dimension(), helper.absolutePos(DETACHED_NODE_POS)));
            helper.assertTrue(attachedNetwork != null && attachedNetwork.nodes().contains(GlobalPos.of(level.dimension(), helper.absolutePos(NEXUS_A_POS))), "Attached node should join the nexus network");
            helper.assertTrue(detachedNetwork == null || !detachedNetwork.nodes().contains(GlobalPos.of(level.dimension(), helper.absolutePos(NEXUS_A_POS))), "Detached node should not join the nexus network");
        });
    }

    public static void logisticsNexusBlockEntityAcceptsItemUuid(GameTestHelper helper) {
        var uuid = UUID.randomUUID();
        helper.setBlock(NEXUS_A_POS, BlockRegistry.LOGISTICS_NEXUS.get());

        helper.runAfterDelay(1, () -> {
            var nexus = helper.getBlockEntity(NEXUS_A_POS, LogisticsNexusBlockEntity.class);
            var stack = new ItemStack(ItemRegistry.LOGISTICS_NEXUS.get());
            stack.set(DataComponentRegistry.LOGISTICS_NEXUS_ID.get(), uuid);
            nexus.applyComponentsFromItemStack(stack);
        });

        helper.succeedWhen(() -> {
            var nexus = helper.getBlockEntity(NEXUS_A_POS, LogisticsNexusBlockEntity.class);
            helper.assertTrue(uuid.equals(nexus.nexusId()), "Nexus should keep the exact item-provided uuid");
        });
    }

    public static void itemExtractorFindsInserterTargetRegardlessOfRegistrationOrder(GameTestHelper helper) {
        assertItemExtractorFindsInserterTarget(helper, true);
    }

    public static void itemExtractorFindsInserterTargetRegardlessOfRegistrationOrderReversed(GameTestHelper helper) {
        assertItemExtractorFindsInserterTarget(helper, false);
    }

    public static void itemConnectorFlipsDirectionAndMovesItemsBothWays(GameTestHelper helper) {
        BlockPos sourceChestPos = new BlockPos(1, 2, 2);
        BlockPos sourceConnectorPos = new BlockPos(2, 2, 2);
        BlockPos targetConnectorPos = new BlockPos(3, 2, 2);
        BlockPos targetChestPos = new BlockPos(4, 2, 2);

        helper.setBlock(sourceChestPos, Blocks.CHEST);
        helper.setBlock(sourceConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(targetConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(targetChestPos, Blocks.CHEST);

        helper.runAfterDelay(1, () -> {
            helper.getBlockEntity(sourceChestPos, ChestBlockEntity.class).setItem(0, new ItemStack(ItemRegistry.PURIFIED_GOLD.get(), 1));
            connectWithWire(helper, sourceConnectorPos, targetConnectorPos);
        });

        helper.runAfterDelay(60, () -> {
            var sourceChest = helper.getBlockEntity(sourceChestPos, ChestBlockEntity.class);
            var targetChest = helper.getBlockEntity(targetChestPos, ChestBlockEntity.class);
            helper.assertTrue(sourceChest.getItem(0).isEmpty(), "Source chest item should have been extracted");
            helper.assertTrue(!targetChest.getItem(0).isEmpty(), "Target chest should have received the item");

            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            clickEmptyHand(helper, player, sourceConnectorPos);
            clickEmptyHand(helper, player, targetConnectorPos);

            helper.assertBlockProperty(sourceConnectorPos, LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN);
            helper.assertBlockProperty(targetConnectorPos, LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT);

            helper.succeedWhen(() -> {
                var sourceAfter = helper.getBlockEntity(sourceChestPos, ChestBlockEntity.class);
                var targetAfter = helper.getBlockEntity(targetChestPos, ChestBlockEntity.class);
                helper.assertTrue(!sourceAfter.getItem(0).isEmpty(), "Flipped connectors should move the item back to the source chest");
                helper.assertTrue(targetAfter.getItem(0).isEmpty(), "Flipped target connector should have emptied the old target chest");
            });
        });
    }

    public static void fluidConnectorFlipsDirectionAndMovesFluidsBothWays(GameTestHelper helper) {
        BlockPos tankAPos = new BlockPos(2, 2, 2);
        BlockPos connectorAPos = new BlockPos(3, 2, 2);
        BlockPos connectorBPos = new BlockPos(4, 2, 2);
        BlockPos tankBPos = new BlockPos(5, 2, 2);

        helper.setBlock(tankAPos, BlockRegistry.TANK.get());
        helper.setBlock(connectorAPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(connectorBPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(tankBPos, BlockRegistry.TANK.get());

        helper.runAfterDelay(1, () -> {
            helper.getBlockEntity(tankAPos, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            connectWithWire(helper, connectorAPos, connectorBPos);
        });

        helper.runAfterDelay(80, () -> {
            var tankA = helper.getBlockEntity(tankAPos, TankBlockEntity.class);
            var tankB = helper.getBlockEntity(tankBPos, TankBlockEntity.class);
            helper.assertTrue(tankA.tank.getFluidAmount() < 1000, "Fluid should have been extracted from the first tank");
            helper.assertTrue(tankB.tank.getFluidAmount() > 0, "Fluid should have been inserted into the second tank");

            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            clickEmptyHand(helper, player, connectorAPos);
            clickEmptyHand(helper, player, connectorBPos);

            helper.succeedWhen(() -> {
                var source = helper.getBlockEntity(tankAPos, TankBlockEntity.class);
                var target = helper.getBlockEntity(tankBPos, TankBlockEntity.class);
                helper.assertTrue(source.tank.getFluidAmount() == 1000, "Flipped fluid connectors should return the fluid to the first tank");
                helper.assertTrue(target.tank.getFluidAmount() == 0, "Second tank should be emptied after flipping");
            });
        });
    }

    public static void connectorFlipKeepsFilterColourTargetsAndWires(GameTestHelper helper) {
        BlockPos supportPos = new BlockPos(1, 2, 2);
        BlockPos connectorPos = new BlockPos(2, 2, 2);
        BlockPos otherConnectorPos = new BlockPos(3, 2, 2);
        helper.setBlock(supportPos, Blocks.STONE);
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(otherConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN));

        helper.runAfterDelay(1, () -> {
            var connector = helper.getBlockEntity(connectorPos, LogisticsItemConnectorBlockEntity.class);
            connector.filter().filter(Filter.of(helper.getLevel().registryAccess(), new ItemStack(ItemRegistry.LIST_FILTER.get())));
            connector.colour(DyeColor.RED);
            connector.targetDirection(Direction.UP);
            connectWithWire(helper, connectorPos, otherConnectorPos);
            var targetsBefore = List.copyOf(connector.leafNode().targets());
            var wireBefore = Wires.get(helper.getLevel()).getWire(helper.absolutePos(connectorPos), helper.absolutePos(otherConnectorPos));
            helper.assertTrue(wireBefore != null, "Wire should exist before flipping");

            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            clickEmptyHand(helper, player, connectorPos);

            helper.assertBlockProperty(connectorPos, LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN);
            var flipped = helper.getBlockEntity(connectorPos, LogisticsItemConnectorBlockEntity.class);
            helper.assertTrue(flipped.leafNode().mode() == LeafNodeMode.INSERT, "Flipped connector should use insert behaviour");
            helper.assertTrue(flipped.filter().filter().item().is(ItemRegistry.LIST_FILTER.get()), "Flipping should keep the filter");
            helper.assertTrue(flipped.colour() == DyeColor.RED, "Flipping should keep the colour");
            helper.assertTrue(flipped.targetDirection() == Direction.UP, "Flipping should keep the direction override");
            helper.assertTrue(flipped.leafNode().targets().equals(targetsBefore), "Flipping should keep the attached targets");
            helper.assertTrue(Wires.get(helper.getLevel()).getWire(helper.absolutePos(connectorPos), helper.absolutePos(otherConnectorPos)) != null,
                    "Flipping should keep the wires");
            helper.assertTrue(Logistics.get().getNetwork(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(connectorPos))) != null,
                    "Flipped connector should remain in the logistics network");
            helper.succeed();
        });
    }

    public static void itemConnectorEmptyListFilterAttachRemoveDropAndSave(GameTestHelper helper) {
        BlockPos supportPos = new BlockPos(1, 2, 2);
        BlockPos connectorPos = new BlockPos(2, 2, 2);
        helper.setBlock(supportPos, Blocks.STONE);
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));

        helper.runAfterDelay(1, () -> {
            var level = helper.getLevel();
            var registries = level.registryAccess();

            var emptyAllow = Filter.of(registries, new ItemStack(ItemRegistry.LIST_FILTER.get()));
            helper.assertTrue(emptyAllow.hasFilterItem(), "An empty allow-list filter item counts as attached");
            helper.assertTrue(emptyAllow.restricts(), "An empty allow-list filter still restricts (rejects every item)");
            helper.assertTrue(!emptyAllow.test(level, new ItemStack(Items.STONE)), "Empty allow-list keeps rejecting items");

            var emptyAttribute = Filter.of(registries, new ItemStack(ItemRegistry.ATTRIBUTE_FILTER.get()));
            helper.assertTrue(emptyAttribute.hasFilterItem(), "An attribute filter item counts as attached");
            helper.assertTrue(!emptyAttribute.restricts(), "An unconfigured attribute filter does not restrict anything");
            helper.assertTrue(emptyAttribute.test(level, new ItemStack(Items.STONE)), "An unconfigured attribute filter keeps accepting items");

            var noFilter = Filter.empty();
            helper.assertTrue(!noFilter.hasFilterItem() && !noFilter.restricts(), "No filter is neither attached nor restrictive");

            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.LIST_FILTER.get()));
            helper.useBlock(connectorPos, player, centeredHitResult(helper, connectorPos));

            helper.assertBlockProperty(connectorPos, LogisticsItemConnectorBlock.HAS_FILTER, true);
            var connector = helper.getBlockEntity(connectorPos, LogisticsItemConnectorBlockEntity.class);
            helper.assertTrue(connector.filter().filter().hasFilterItem(), "Empty list filter item should be attached");
            helper.assertTrue(connector.filter().filter().item().is(ItemRegistry.LIST_FILTER.get()), "Attached filter should be the list filter");
            helper.assertTrue(connector.leafNode().filter().hasFilterItem(), "Leaf node should receive the attached filter");
            helper.assertTrue(player.getMainHandItem().isEmpty(), "Attaching the filter should consume one item");

            // Save/load and client sync round-trips.
            CompoundTag saved = connector.saveWithoutMetadata(registries);
            var loaded = new LogisticsItemConnectorBlockEntity(helper.absolutePos(connectorPos), connector.getBlockState());
            loaded.setLevel(level);
            loaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
            helper.assertTrue(loaded.filter().filter().hasFilterItem(), "Saved empty list filter should load as attached");
            helper.assertTrue(loaded.filter().filter().item().is(ItemRegistry.LIST_FILTER.get()), "Saved empty list filter item should survive loading");
            helper.assertTrue(loaded.leafNode().filter().hasFilterItem(), "Loaded leaf node should receive the saved filter");

            var clientConnector = new LogisticsItemConnectorBlockEntity(helper.absolutePos(connectorPos), connector.getBlockState());
            clientConnector.handleUpdateTag(TagValueInput.create(ProblemReporter.DISCARDING, registries, connector.getUpdateTag(registries)));
            helper.assertTrue(clientConnector.filter().filter().hasFilterItem(), "Client update tag should keep the empty list filter attached");

            // Flipping direction keeps the filter.
            player.setShiftKeyDown(false);
            clickEmptyHand(helper, player, connectorPos);
            helper.assertBlockProperty(connectorPos, LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT);
            helper.assertBlockProperty(connectorPos, LogisticsItemConnectorBlock.HAS_FILTER, true);
            var flipped = helper.getBlockEntity(connectorPos, LogisticsItemConnectorBlockEntity.class);
            helper.assertTrue(flipped.filter().filter().hasFilterItem(), "Flipping should keep the empty list filter attached");
            helper.assertTrue(flipped.leafNode().filter().hasFilterItem(), "Flipping should keep the empty list filter on the leaf node");

            // Sneak + empty hand removes the filter and returns it to the player.
            player.setShiftKeyDown(true);
            clickEmptyHand(helper, player, connectorPos);
            player.setShiftKeyDown(false);
            helper.assertBlockProperty(connectorPos, LogisticsItemConnectorBlock.HAS_FILTER, false);
            var removed = helper.getBlockEntity(connectorPos, LogisticsItemConnectorBlockEntity.class);
            helper.assertTrue(!removed.filter().filter().hasFilterItem(), "Removing should detach the empty list filter");
            helper.assertTrue(!removed.leafNode().filter().hasFilterItem(), "Removing should clear the leaf node filter");
            boolean returned = false;
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                if (player.getInventory().getItem(slot).is(ItemRegistry.LIST_FILTER.get())) {
                    returned = true;
                    break;
                }
            }
            helper.assertTrue(returned, "Removed empty list filter should be returned to the player");

            // Breaking the block drops the filter.
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.LIST_FILTER.get()));
            helper.useBlock(connectorPos, player, centeredHitResult(helper, connectorPos));
            helper.assertBlockProperty(connectorPos, LogisticsItemConnectorBlock.HAS_FILTER, true);
            helper.destroyBlock(connectorPos);
            boolean dropped = helper.getEntities(EntityType.ITEM, connectorPos, 2.0).stream()
                    .anyMatch(entity -> entity.getItem().is(ItemRegistry.LIST_FILTER.get()));
            helper.assertTrue(dropped, "Breaking the connector should drop the attached empty list filter");
            helper.succeed();
        });
    }

    public static void fluidConnectorEmptyListFilterAttachRemoveDropAndSave(GameTestHelper helper) {
        BlockPos supportPos = new BlockPos(1, 2, 4);
        BlockPos connectorPos = new BlockPos(2, 2, 4);
        helper.setBlock(supportPos, Blocks.STONE);
        helper.setBlock(connectorPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));

        helper.runAfterDelay(1, () -> {
            var level = helper.getLevel();
            var registries = level.registryAccess();
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.LIST_FILTER.get()));
            helper.useBlock(connectorPos, player, centeredHitResult(helper, connectorPos));

            helper.assertBlockProperty(connectorPos, LogisticsFluidConnectorBlock.HAS_FILTER, true);
            var connector = helper.getBlockEntity(connectorPos, LogisticsFluidConnectorBlockEntity.class);
            helper.assertTrue(connector.filter().filter().hasFilterItem(), "Fluid connector should attach an empty list filter");
            helper.assertTrue(connector.leafNode().filter().hasFilterItem(), "Fluid leaf node should receive the attached filter");

            CompoundTag saved = connector.saveWithoutMetadata(registries);
            var loaded = new LogisticsFluidConnectorBlockEntity(helper.absolutePos(connectorPos), connector.getBlockState());
            loaded.setLevel(level);
            loaded.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
            helper.assertTrue(loaded.filter().filter().hasFilterItem(), "Fluid connector should load the empty list filter as attached");

            player.setShiftKeyDown(true);
            clickEmptyHand(helper, player, connectorPos);
            player.setShiftKeyDown(false);
            helper.assertBlockProperty(connectorPos, LogisticsFluidConnectorBlock.HAS_FILTER, false);
            var removed = helper.getBlockEntity(connectorPos, LogisticsFluidConnectorBlockEntity.class);
            helper.assertTrue(!removed.filter().filter().hasFilterItem(), "Fluid connector should remove the empty list filter");

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.LIST_FILTER.get()));
            helper.useBlock(connectorPos, player, centeredHitResult(helper, connectorPos));
            helper.assertBlockProperty(connectorPos, LogisticsFluidConnectorBlock.HAS_FILTER, true);
            helper.destroyBlock(connectorPos);
            boolean dropped = helper.getEntities(EntityType.ITEM, connectorPos, 2.0).stream()
                    .anyMatch(entity -> entity.getItem().is(ItemRegistry.LIST_FILTER.get()));
            helper.assertTrue(dropped, "Breaking the fluid connector should drop the attached empty list filter");
            helper.succeed();
        });
    }

    public static void connectorDyeSetResetAndNotConsumed(GameTestHelper helper) {
        BlockPos itemPos = new BlockPos(2, 2, 2);
        BlockPos fluidPos = new BlockPos(4, 2, 2);
        BlockPos fluxPos = new BlockPos(6, 2, 2);
        helper.setBlock(new BlockPos(1, 2, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(3, 2, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(5, 2, 2), Blocks.STONE);
        helper.setBlock(itemPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(fluidPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(fluxPos, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));

        helper.runAfterDelay(1, () -> {
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            var dyeStack = new ItemStack(Items.WHITE_DYE, 2);
            player.setItemInHand(InteractionHand.MAIN_HAND, dyeStack);

            clickWithItem(helper, player, itemPos);
            var itemConnector = helper.getBlockEntity(itemPos, LogisticsItemConnectorBlockEntity.class);
            helper.assertTrue(itemConnector.colour() == DyeColor.WHITE, "Item connector should be white");
            helper.assertTrue(player.getMainHandItem().getCount() == 2, "Dye must not be consumed when setting colour");

            var registries = helper.getLevel().registryAccess();
            var clientConnector = new LogisticsItemConnectorBlockEntity(helper.absolutePos(itemPos), itemConnector.getBlockState());
            clientConnector.handleUpdateTag(TagValueInput.create(ProblemReporter.DISCARDING, registries, itemConnector.getUpdateTag(registries)));
            helper.assertTrue(clientConnector.colour() == DyeColor.WHITE, "Colour must be present in the client sync update tag");

            clickWithItem(helper, player, itemPos);
            helper.assertTrue(helper.getBlockEntity(itemPos, LogisticsItemConnectorBlockEntity.class).colour() == null, "Clicking again with the same dye should reset to uncoloured");
            helper.assertTrue(player.getMainHandItem().getCount() == 2, "Dye must not be consumed when resetting colour");

            clickWithItem(helper, player, fluidPos);
            helper.assertTrue(helper.getBlockEntity(fluidPos, LogisticsFluidConnectorBlockEntity.class).colour() == DyeColor.WHITE, "Fluid connector should be white");

            clickWithItem(helper, player, fluxPos);
            helper.assertTrue(helper.getBlockEntity(fluxPos, LogisticsMercuryFluxConnectorBlockEntity.class).colour() == DyeColor.WHITE, "Flux connector should be white");
            helper.assertTrue(player.getMainHandItem().getCount() == 2, "Dye must not be consumed on flux connector");
            helper.succeed();
        });
    }

    public static void itemConnectorColourSeparation(GameTestHelper helper) {
        BlockPos sourceChestPos = new BlockPos(1, 2, 2);
        BlockPos sourceConnectorPos = new BlockPos(2, 2, 2);
        BlockPos targetConnectorPos = new BlockPos(3, 2, 2);
        BlockPos targetChestPos = new BlockPos(4, 2, 2);
        helper.setBlock(sourceChestPos, Blocks.CHEST);
        helper.setBlock(sourceConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(targetConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(targetChestPos, Blocks.CHEST);

        helper.runAfterDelay(1, () -> {
            helper.getBlockEntity(sourceChestPos, ChestBlockEntity.class).setItem(0, new ItemStack(ItemRegistry.PURIFIED_GOLD.get(), 1));
            helper.getBlockEntity(sourceConnectorPos, LogisticsItemConnectorBlockEntity.class).colour(DyeColor.RED);
            helper.getBlockEntity(targetConnectorPos, LogisticsItemConnectorBlockEntity.class).colour(DyeColor.BLUE);
            connectWithWire(helper, sourceConnectorPos, targetConnectorPos);
        });

        helper.runAfterDelay(50, () -> {
            var sourceChest = helper.getBlockEntity(sourceChestPos, ChestBlockEntity.class);
            var targetChest = helper.getBlockEntity(targetChestPos, ChestBlockEntity.class);
            helper.assertTrue(!sourceChest.getItem(0).isEmpty(), "Different colours must not transfer items");
            helper.assertTrue(targetChest.getItem(0).isEmpty(), "Target chest must stay empty for a different colour");

            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RED_DYE, 1));
            clickWithItem(helper, player, targetConnectorPos);
            helper.assertTrue(helper.getBlockEntity(targetConnectorPos, LogisticsItemConnectorBlockEntity.class).colour() == DyeColor.RED,
                    "Target connector should now be red");

            helper.succeedWhen(() -> {
                var targetAfter = helper.getBlockEntity(targetChestPos, ChestBlockEntity.class);
                helper.assertTrue(!targetAfter.getItem(0).isEmpty(), "Matching colours must transfer items");
            });
        });
    }

    public static void fluidConnectorColourSeparation(GameTestHelper helper) {
        BlockPos tankAPos = new BlockPos(2, 2, 2);
        BlockPos connectorAPos = new BlockPos(3, 2, 2);
        BlockPos connectorBPos = new BlockPos(4, 2, 2);
        BlockPos tankBPos = new BlockPos(5, 2, 2);
        helper.setBlock(tankAPos, BlockRegistry.TANK.get());
        helper.setBlock(connectorAPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(connectorBPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(tankBPos, BlockRegistry.TANK.get());

        helper.runAfterDelay(1, () -> {
            helper.getBlockEntity(tankAPos, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            helper.getBlockEntity(connectorAPos, LogisticsFluidConnectorBlockEntity.class).colour(DyeColor.RED);
            helper.getBlockEntity(connectorBPos, LogisticsFluidConnectorBlockEntity.class).colour(DyeColor.BLUE);
            connectWithWire(helper, connectorAPos, connectorBPos);
        });

        helper.runAfterDelay(60, () -> {
            var tankB = helper.getBlockEntity(tankBPos, TankBlockEntity.class);
            helper.assertTrue(tankB.tank.getFluidAmount() == 0, "Different colours must not transfer fluids");

            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.RED_DYE, 1));
            clickWithItem(helper, player, connectorBPos);
            helper.assertTrue(helper.getBlockEntity(connectorBPos, LogisticsFluidConnectorBlockEntity.class).colour() == DyeColor.RED,
                    "Fluid connector should now be red");

            helper.succeedWhen(() -> {
                var target = helper.getBlockEntity(tankBPos, TankBlockEntity.class);
                helper.assertTrue(target.tank.getFluidAmount() > 0, "Matching colours must transfer fluids");
            });
        });
    }

    public static void itemConnectorRedstoneOffBothDirections(GameTestHelper helper) {
        BlockPos sourceChestPos = new BlockPos(1, 2, 2);
        BlockPos sourceConnectorPos = new BlockPos(2, 2, 2);
        BlockPos targetConnectorPos = new BlockPos(3, 2, 2);
        BlockPos targetChestPos = new BlockPos(4, 2, 2);
        BlockPos putInSignalPos = new BlockPos(3, 2, 3);
        BlockPos takeOutSignalPos = new BlockPos(2, 2, 3);
        helper.setBlock(sourceChestPos, Blocks.CHEST);
        helper.setBlock(sourceConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(targetConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(targetChestPos, Blocks.CHEST);

        helper.runAfterDelay(1, () -> {
            helper.getBlockEntity(sourceChestPos, ChestBlockEntity.class).setItem(0, new ItemStack(ItemRegistry.PURIFIED_GOLD.get(), 1));
            connectWithWire(helper, sourceConnectorPos, targetConnectorPos);
            helper.setBlock(putInSignalPos, Blocks.REDSTONE_BLOCK);
        });

        helper.runAfterDelay(50, () -> {
            var sourceChest = helper.getBlockEntity(sourceChestPos, ChestBlockEntity.class);
            var targetChest = helper.getBlockEntity(targetChestPos, ChestBlockEntity.class);
            var sourceConnector = helper.getBlockEntity(sourceConnectorPos, LogisticsItemConnectorBlockEntity.class);
            var targetConnector = helper.getBlockEntity(targetConnectorPos, LogisticsItemConnectorBlockEntity.class);
            helper.assertTrue(!targetConnector.isEnabled(), "Redstone signal should switch off the puts-in connector");
            helper.assertTrue(!sourceChest.getItem(0).isEmpty(), "Disabled puts-in connector must not receive items");
            helper.assertTrue(targetChest.getItem(0).isEmpty(), "Target chest must stay empty while puts-in connector is off");
            helper.assertTrue(sourceConnector.leafNode().asExtractor().insertTargets().stream()
                            .noneMatch(target -> target.inserter().globalPos().equals(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(targetConnectorPos)))),
                    "Extractor must skip switched-off inserters");

            helper.setBlock(putInSignalPos, Blocks.AIR);
        });

        helper.runAfterDelay(110, () -> {
            var sourceChest = helper.getBlockEntity(sourceChestPos, ChestBlockEntity.class);
            var targetChest = helper.getBlockEntity(targetChestPos, ChestBlockEntity.class);
            helper.assertTrue(sourceChest.getItem(0).isEmpty(), "Item should transfer after the puts-in connector is switched back on");
            helper.assertTrue(!targetChest.getItem(0).isEmpty(), "Target chest should receive the item after the signal is removed");

            //Now switch off the takes-out side as well.
            sourceChest.setItem(0, new ItemStack(ItemRegistry.PURIFIED_GOLD.get(), 1));
            helper.setBlock(takeOutSignalPos, Blocks.REDSTONE_BLOCK);
            helper.runAfterDelay(50, () -> {
                var sourceConnector = helper.getBlockEntity(sourceConnectorPos, LogisticsItemConnectorBlockEntity.class);
                helper.assertTrue(!sourceConnector.isEnabled(), "Redstone signal should switch off the takes-out connector");
                helper.assertTrue(!sourceChest.getItem(0).isEmpty(), "Disabled takes-out connector must not extract items");
                helper.succeed();
            });
        });
    }

    public static void fluidConnectorRedstoneOffBothDirections(GameTestHelper helper) {
        BlockPos tankAPos = new BlockPos(2, 2, 2);
        BlockPos connectorAPos = new BlockPos(3, 2, 2);
        BlockPos connectorBPos = new BlockPos(4, 2, 2);
        BlockPos tankBPos = new BlockPos(5, 2, 2);
        BlockPos putInSignalPos = new BlockPos(4, 2, 3);
        BlockPos takeOutSignalPos = new BlockPos(3, 2, 3);
        helper.setBlock(tankAPos, BlockRegistry.TANK.get());
        helper.setBlock(connectorAPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(connectorBPos, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(tankBPos, BlockRegistry.TANK.get());

        helper.runAfterDelay(1, () -> {
            helper.getBlockEntity(tankAPos, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            connectWithWire(helper, connectorAPos, connectorBPos);
            helper.setBlock(putInSignalPos, Blocks.REDSTONE_BLOCK);
        });

        helper.runAfterDelay(60, () -> {
            var tankB = helper.getBlockEntity(tankBPos, TankBlockEntity.class);
            helper.assertTrue(!helper.getBlockEntity(connectorBPos, LogisticsFluidConnectorBlockEntity.class).isEnabled(),
                    "Redstone signal should switch off the fluid puts-in connector");
            helper.assertTrue(tankB.tank.getFluidAmount() == 0, "Disabled fluid puts-in connector must not receive fluid");
            helper.setBlock(putInSignalPos, Blocks.AIR);
        });

        helper.runAfterDelay(130, () -> {
            var tankA = helper.getBlockEntity(tankAPos, TankBlockEntity.class);
            var tankB = helper.getBlockEntity(tankBPos, TankBlockEntity.class);
            helper.assertTrue(tankB.tank.getFluidAmount() > 0, "Fluid should transfer after the puts-in connector is switched back on");

            tankA.tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            var amountBefore = tankB.tank.getFluidAmount();
            helper.setBlock(takeOutSignalPos, Blocks.REDSTONE_BLOCK);
            helper.runAfterDelay(60, () -> {
                helper.assertTrue(!helper.getBlockEntity(connectorAPos, LogisticsFluidConnectorBlockEntity.class).isEnabled(),
                        "Redstone signal should switch off the fluid takes-out connector");
                helper.assertTrue(tankA.tank.getFluidAmount() == 1000, "Disabled fluid takes-out connector must not extract fluid");
                helper.assertTrue(tankB.tank.getFluidAmount() == amountBefore, "Target tank must not change while takes-out connector is off");
                helper.succeed();
            });
        });
    }

    public static void fluidExtractorPullsFromWorldSource(GameTestHelper helper) {
        helper.setBlock(FLUID_SOURCE_POS.west(), Blocks.STONE);
        helper.setBlock(FLUID_SOURCE_POS.north(), Blocks.STONE);
        helper.setBlock(FLUID_SOURCE_POS.south(), Blocks.STONE);
        helper.setBlock(FLUID_SOURCE_POS.above(), Blocks.STONE);
        helper.setBlock(FLUID_SOURCE_POS.below(), Blocks.STONE);
        helper.setBlock(FLUID_SOURCE_POS, Blocks.WATER);
        helper.setBlock(FLUID_INSERTER_POS, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.setBlock(FLUID_TANK_POS, BlockRegistry.TANK.get());

        helper.runAfterDelay(1, () -> {
            var level = helper.getLevel();
            var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemRegistry.LOGISTICS_FLUID_CONNECTOR.get()));
            helper.useBlock(
                    FLUID_SOURCE_POS,
                    player,
                    new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(FLUID_SOURCE_POS)), Direction.EAST, helper.absolutePos(FLUID_SOURCE_POS), false)
            );

            helper.assertBlockPresent(BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get(), FLUID_EXTRACTOR_POS);
            helper.assertTrue(level.getBlockState(helper.absolutePos(FLUID_SOURCE_POS)).is(Blocks.WATER), "Connector placement should not replace the world water source");

            //The default state puts in; flip it to takes out with an empty hand.
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            clickEmptyHand(helper, player, FLUID_EXTRACTOR_POS);
            helper.assertBlockProperty(FLUID_EXTRACTOR_POS, LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT);

            var extractor = helper.getBlockEntity(FLUID_EXTRACTOR_POS, LogisticsFluidConnectorBlockEntity.class);
            var inserter = helper.getBlockEntity(FLUID_INSERTER_POS, LogisticsFluidConnectorBlockEntity.class);
            var tank = helper.getBlockEntity(FLUID_TANK_POS, TankBlockEntity.class);

            helper.assertTrue(extractor.leafNode().targets().getFirst().equals(helper.absolutePos(FLUID_SOURCE_POS)), "Extractor should target the adjacent source block");
            helper.assertTrue(inserter.leafNode().targets().getFirst().equals(helper.absolutePos(FLUID_TANK_POS)), "Inserter should target the adjacent tank");

            connectWithWire(helper, FLUID_EXTRACTOR_POS, FLUID_INSERTER_POS);

            helper.assertTrue(level.getBlockState(helper.absolutePos(FLUID_SOURCE_POS)).is(Blocks.WATER), "Source block should still be water before transfer");
            helper.assertTrue(level.getFluidState(helper.absolutePos(FLUID_SOURCE_POS)).isSource(), "Source fluid should be a source block before transfer");
            helper.assertTrue(tank.tank.getFluidAmount() == 0, "Tank should start empty");
        });

        helper.succeedWhen(() -> {
            var level = helper.getLevel();
            var sourcePos = helper.absolutePos(FLUID_SOURCE_POS);
            var tank = helper.getBlockEntity(FLUID_TANK_POS, TankBlockEntity.class);

            helper.assertTrue(tank.tank.getFluidAmount() > 0, "Tank should receive water from the world source");
            helper.assertTrue(tank.tank.getFluid().getFluid() == Blocks.WATER.defaultBlockState().getFluidState().getType(), "Tank should contain water");
            helper.assertTrue(level.getBlockState(sourcePos).is(Blocks.WATER), "Water source block should remain after extraction");
            helper.assertTrue(level.getFluidState(sourcePos).isSource(), "Water source should remain a source after extraction");
        });
    }

    public static void legacyConnectorsConvertOnLoad(GameTestHelper helper) {
        //Old item extractor with frequency 5, filter, target, side override and disabled by the old wand toggle.
        BlockPos itemSupportPos = new BlockPos(1, 2, 2);
        BlockPos itemExtractorPos = new BlockPos(2, 2, 2);
        helper.setBlock(itemSupportPos, Blocks.STONE);
        helper.setBlock(itemExtractorPos, LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_EXTRACTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LegacyLogisticsConnectorBlock.HAS_FILTER, true));
        var legacyExtractor = helper.getBlockEntity(itemExtractorPos, LegacyLogisticsConnectorBlockEntity.class);
        var registries = helper.getLevel().registryAccess();
        TagValueOutput extractorOutput = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        extractorOutput.putInt("frequency", 5);
        extractorOutput.store("targets", Codec.LONG.listOf(), List.of(helper.absolutePos(itemSupportPos).asLong()));
        extractorOutput.store("filter", ItemStack.OPTIONAL_CODEC, new ItemStack(ItemRegistry.LIST_FILTER.get()));
        extractorOutput.putInt("directionOverride", Direction.UP.get3DDataValue());
        extractorOutput.putBoolean("enabled", false);
        extractorOutput.putInt("extractionAmount", 32);
        legacyExtractor.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, extractorOutput.buildResult()));
        legacyExtractor.onLoad();

        helper.assertBlockPresent(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get(), itemExtractorPos);
        helper.assertBlockProperty(itemExtractorPos, BlockStateProperties.FACING, Direction.EAST);
        helper.assertBlockProperty(itemExtractorPos, LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT);
        var convertedExtractor = helper.getBlockEntity(itemExtractorPos, LogisticsItemConnectorBlockEntity.class);
        helper.assertTrue(convertedExtractor.colour() == LogisticsColours.fromLegacyFrequency(5), "Frequency 5 should map deterministically to its dye colour");
        helper.assertTrue(convertedExtractor.filter().filter().item().is(ItemRegistry.LIST_FILTER.get()), "Legacy filter should be preserved");
        helper.assertTrue(convertedExtractor.filter().filter().hasFilterItem(), "Legacy empty list filter should count as attached");
        helper.assertBlockProperty(itemExtractorPos, LogisticsItemConnectorBlock.HAS_FILTER, true);
        helper.assertTrue(convertedExtractor.leafNode().targets().equals(List.of(helper.absolutePos(itemSupportPos))), "Legacy targets should be preserved");
        helper.assertTrue(convertedExtractor.targetDirection() == Direction.UP, "Legacy side override should be preserved");
        helper.assertTrue(!convertedExtractor.isEnabled(), "Legacy disabled connector must stay switched off");
        helper.assertTrue(convertedExtractor.leafNode().legacyDisabled(), "Legacy disabled latch should be set");
        helper.assertTrue(convertedExtractor.leafNode() instanceof LogisticsItemExtractorBehaviour, "Extractor should keep extract behaviour");
        helper.assertTrue(((LogisticsItemExtractorBehaviour) convertedExtractor.leafNode()).extractionAmount() == 32, "Extraction amount should be preserved");

        //Old fluid inserter with frequency 0 (uncoloured) and waterlogged.
        BlockPos fluidSupportPos = new BlockPos(1, 2, 3);
        BlockPos fluidInserterPos = new BlockPos(2, 2, 3);
        helper.setBlock(fluidSupportPos, Blocks.STONE);
        helper.setBlock(fluidInserterPos, LegacyLogisticsRegistry.LEGACY_LOGISTICS_FLUID_INSERTER.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LegacyLogisticsConnectorBlock.WATERLOGGED, true));
        var legacyFluid = helper.getBlockEntity(fluidInserterPos, LegacyLogisticsConnectorBlockEntity.class);
        TagValueOutput fluidOutput = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        fluidOutput.putInt("frequency", 0);
        fluidOutput.putBoolean("enabled", true);
        legacyFluid.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, fluidOutput.buildResult()));
        legacyFluid.onLoad();

        helper.assertBlockPresent(BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get(), fluidInserterPos);
        helper.assertBlockProperty(fluidInserterPos, LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN);
        helper.assertBlockProperty(fluidInserterPos, LogisticsFluidConnectorBlock.WATERLOGGED, true);
        var convertedFluid = helper.getBlockEntity(fluidInserterPos, LogisticsFluidConnectorBlockEntity.class);
        helper.assertTrue(convertedFluid.colour() == null, "Frequency 0 should become uncoloured");
        helper.assertTrue(convertedFluid.isEnabled(), "Legacy enabled connector should stay enabled");
        helper.assertBlockProperty(fluidInserterPos, BlockStateProperties.FACING, Direction.EAST);

        //Old fluid extractor with frequency 17 collides deterministically with frequency 1.
        BlockPos fluidExtractorPos = new BlockPos(4, 2, 3);
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.STONE);
        helper.setBlock(fluidExtractorPos, LegacyLogisticsRegistry.LEGACY_LOGISTICS_FLUID_EXTRACTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LegacyLogisticsConnectorBlock.WATERLOGGED, true));
        var legacyFluidExtractor = helper.getBlockEntity(fluidExtractorPos, LegacyLogisticsConnectorBlockEntity.class);
        TagValueOutput fluidExtractorOutput = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        fluidExtractorOutput.putInt("frequency", 17);
        fluidExtractorOutput.putBoolean("enabled", true);
        legacyFluidExtractor.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, fluidExtractorOutput.buildResult()));
        legacyFluidExtractor.onLoad();

        helper.assertBlockProperty(fluidExtractorPos, LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT);
        helper.assertBlockProperty(fluidExtractorPos, LogisticsFluidConnectorBlock.WATERLOGGED, true);
        var convertedFluidExtractor = helper.getBlockEntity(fluidExtractorPos, LogisticsFluidConnectorBlockEntity.class);
        helper.assertTrue(convertedFluidExtractor.colour() == DyeColor.WHITE, "Frequency 17 should deterministically map to white");
        helper.assertTrue(LogisticsColours.fromLegacyFrequency(1) == LogisticsColours.fromLegacyFrequency(17),
                "Equal legacy frequencies beyond 16 map to the same colour");
        helper.assertTrue(convertedFluidExtractor.leafNode() instanceof LogisticsFluidExtractorBehaviour,
                "Fluid extractor should keep extract behaviour");

        //Old disabled connector stays off until a redstone signal is applied and removed.
        helper.runAfterDelay(2, () -> {
            helper.assertBlockProperty(itemExtractorPos, LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT);
            helper.setBlock(new BlockPos(2, 2, 1), Blocks.REDSTONE_BLOCK);
            helper.runAfterDelay(2, () -> {
                var connector = helper.getBlockEntity(itemExtractorPos, LogisticsItemConnectorBlockEntity.class);
                helper.assertTrue(!connector.leafNode().legacyDisabled(), "Redstone signal should clear the legacy disabled latch");
                helper.assertTrue(!connector.isEnabled(), "Connector stays off while the redstone signal is present");
                helper.setBlock(new BlockPos(2, 2, 1), Blocks.AIR);
                helper.runAfterDelay(2, () -> {
                    var rearmed = helper.getBlockEntity(itemExtractorPos, LogisticsItemConnectorBlockEntity.class);
                    helper.assertTrue(rearmed.isEnabled(), "Removing redstone should re-enable the converted connector");
                    helper.succeed();
                });
            });
        });
    }

    public static void legacyItemsAndWiresSurviveConversion(GameTestHelper helper) {
        for (String oldPath : List.of("logistics_item_inserter", "logistics_item_extractor")) {
            Item resolved = BuiltInRegistries.ITEM.getValue(Theurgy.loc(oldPath));
            helper.assertTrue(resolved == ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get(),
                    "Legacy item id " + oldPath + " must alias to the item connector");
            helper.assertTrue(!new ItemStack(resolved).isEmpty(), "Resolved legacy item stack " + oldPath + " must be valid");
        }
        for (String oldPath : List.of("logistics_fluid_inserter", "logistics_fluid_extractor")) {
            Item resolved = BuiltInRegistries.ITEM.getValue(Theurgy.loc(oldPath));
            helper.assertTrue(resolved == ItemRegistry.LOGISTICS_FLUID_CONNECTOR.get(),
                    "Legacy item id " + oldPath + " must alias to the fluid connector");
            helper.assertTrue(!new ItemStack(resolved).isEmpty(), "Resolved legacy item stack " + oldPath + " must be valid");
        }
        helper.assertTrue(LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_EXTRACTOR.get().asItem() == ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get(),
                "Legacy item connector block asItem should resolve to the new connector item");
        helper.assertTrue(LegacyLogisticsRegistry.LEGACY_LOGISTICS_FLUID_INSERTER.get().asItem() == ItemRegistry.LOGISTICS_FLUID_CONNECTOR.get(),
                "Legacy fluid connector block asItem should resolve to the new fluid connector item");

        //Two old blocks with a wire between them keep the wire and join the graph after conversion.
        BlockPos firstPos = new BlockPos(1, 2, 4);
        BlockPos secondPos = new BlockPos(3, 2, 4);
        helper.setBlock(new BlockPos(0, 2, 4), Blocks.STONE);
        helper.setBlock(new BlockPos(4, 2, 4), Blocks.STONE);
        helper.setBlock(firstPos, LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_INSERTER.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(secondPos, LegacyLogisticsRegistry.LEGACY_LOGISTICS_ITEM_EXTRACTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
        connectWithWire(helper, firstPos, secondPos);
        helper.assertTrue(Wires.get(helper.getLevel()).getWire(helper.absolutePos(firstPos), helper.absolutePos(secondPos)) != null,
                "Wire should be connectable to legacy blocks before conversion");

        helper.runAfterDelay(3, () -> {
            helper.assertBlockPresent(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get(), firstPos);
            helper.assertBlockPresent(BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get(), secondPos);
            helper.assertTrue(Wires.get(helper.getLevel()).getWire(helper.absolutePos(firstPos), helper.absolutePos(secondPos)) != null,
                    "Wire must survive legacy block conversion");
            var level = helper.getLevel();
            var network = Logistics.get().getNetwork(GlobalPos.of(level.dimension(), helper.absolutePos(firstPos)));
            helper.assertTrue(network != null
                            && network.nodes().contains(GlobalPos.of(level.dimension(), helper.absolutePos(secondPos))),
                    "Converted legacy blocks must join the saved logistics graph");
            helper.succeed();
        });
    }

    public static void legacyItemStacksConvertOnLoadFromContainers(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        String oldItemId = "theurgy:logistics_item_extractor";
        String newItemId = BuiltInRegistries.ITEM.getKey(ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get()).toString();

        ItemStack newStack = new ItemStack(ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get(), 5);
        newStack.set(DataComponents.CUSTOM_NAME, Component.literal("Converted Connector"));

        //A single old stack.
        CompoundTag oldStackTag = encodeStack(ops, newStack);
        oldStackTag.putString("id", oldItemId);
        ItemStack converted = decodeStack(ops, oldStackTag);
        assertConvertedStack(helper, converted, newStack);
        CompoundTag reencoded = encodeStack(ops, converted);
        helper.assertTrue(newItemId.equals(reencoded.getStringOr("id", "")), "Re-encoded stack must use the new item id");

        //An old stack inside a chest container.
        BlockPos chestPos = new BlockPos(5, 2, 5);
        helper.setBlock(chestPos, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(chestPos, ChestBlockEntity.class);
        chest.setItem(0, newStack);
        CompoundTag chestTag = chest.saveWithoutMetadata(registries);
        replaceString(chestTag, newItemId, oldItemId);
        helper.assertTrue(chestTag.toString().contains(oldItemId), "Test setup must contain the old item id in the chest");
        ChestBlockEntity loadedChest = new ChestBlockEntity(helper.absolutePos(chestPos), Blocks.CHEST.defaultBlockState());
        loadedChest.setLevel(helper.getLevel());
        loadedChest.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, chestTag));
        assertConvertedStack(helper, loadedChest.getItem(0), newStack);
        CompoundTag resavedChest = loadedChest.saveWithoutMetadata(registries);
        helper.assertTrue(!resavedChest.toString().contains(oldItemId) && resavedChest.toString().contains(newItemId),
                "Re-saved chest must use the new item id");

        //An old stack inside container contents (used by filter items and shulker boxes).
        ItemContainerContents containerContents = ItemContainerContents.fromItems(List.of(newStack));
        Tag containerTag = ItemContainerContents.CODEC.encodeStart(ops, containerContents).getOrThrow();
        replaceString(containerTag, newItemId, oldItemId);
        helper.assertTrue(containerTag.toString().contains(oldItemId), "Test setup must contain the old item id in the container");
        ItemContainerContents decodedContents = ItemContainerContents.CODEC.parse(ops, containerTag).getOrThrow();
        ItemStack fromContainer = decodedContents.allItemsCopyStream().filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
        assertConvertedStack(helper, fromContainer, newStack);
        Tag containerReencoded = ItemContainerContents.CODEC.encodeStart(ops, decodedContents).getOrThrow();
        helper.assertTrue(!containerReencoded.toString().contains(oldItemId) && containerReencoded.toString().contains(newItemId),
                "Re-encoded container contents must use the new item id");

        //An old stack inside a nested container (shulker box inside a shulker box).
        ItemStack innerShulker = new ItemStack(Items.SHULKER_BOX);
        innerShulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(newStack)));
        ItemStack outerShulker = new ItemStack(Items.SHULKER_BOX);
        outerShulker.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(innerShulker)));
        CompoundTag outerTag = encodeStack(ops, outerShulker);
        replaceString(outerTag, newItemId, oldItemId);
        ItemStack decodedOuter = decodeStack(ops, outerTag);
        ItemContainerContents outerContents = decodedOuter.get(DataComponents.CONTAINER);
        helper.assertTrue(outerContents != null, "Outer container contents should decode");
        ItemStack decodedInner = outerContents.allItemsCopyStream().filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
        helper.assertTrue(decodedInner.is(Items.SHULKER_BOX), "Outer container should still hold the inner shulker box");
        ItemContainerContents innerContents = decodedInner.get(DataComponents.CONTAINER);
        helper.assertTrue(innerContents != null, "Inner container contents should decode");
        ItemStack nestedStack = innerContents.allItemsCopyStream().filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
        assertConvertedStack(helper, nestedStack, newStack);
        CompoundTag outerReencoded = encodeStack(ops, decodedOuter);
        helper.assertTrue(!outerReencoded.toString().contains(oldItemId) && outerReencoded.toString().contains(newItemId),
                "Re-encoded nested container must use the new item id");

        //An old stack inside filter item data components.
        ItemStack filterStack = new ItemStack(ItemRegistry.LIST_FILTER.get());
        filterStack.set(DataComponentRegistry.FILTER_ITEMS.get(), ItemContainerContents.fromItems(List.of(newStack)));
        CompoundTag filterTag = encodeStack(ops, filterStack);
        replaceString(filterTag, newItemId, oldItemId);
        ItemStack decodedFilter = decodeStack(ops, filterTag);
        ItemContainerContents decodedFilterItems = decodedFilter.get(DataComponentRegistry.FILTER_ITEMS.get());
        helper.assertTrue(decodedFilterItems != null, "Filter item contents should decode");
        ItemStack filteredStack = decodedFilterItems.allItemsCopyStream().filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
        assertConvertedStack(helper, filteredStack, newStack);
        CompoundTag filterReencoded = encodeStack(ops, decodedFilter);
        helper.assertTrue(!filterReencoded.toString().contains(oldItemId) && filterReencoded.toString().contains(newItemId),
                "Re-encoded filter item must use the new item id");

        //Converted old stacks stack with new connector stacks.
        ItemStack convertedTwo = converted.copyWithCount(2);
        ItemStack freshThree = newStack.copyWithCount(3);
        helper.assertTrue(ItemStack.isSameItemSameComponents(convertedTwo, freshThree),
                "Converted old stack must match a new connector stack");
        helper.assertTrue(convertedTwo.isStackable(), "Converted old stack must stack with new connectors");
        SimpleContainer simpleContainer = new SimpleContainer(2);
        simpleContainer.addItem(convertedTwo);
        ItemStack leftover = simpleContainer.addItem(freshThree);
        helper.assertTrue(leftover.isEmpty() && simpleContainer.getItem(0).getCount() == 5 && simpleContainer.getItem(1).isEmpty(),
                "Converted old stack and new connector stack must merge into one slot");
        helper.succeed();
    }

    private static void assertConvertedStack(GameTestHelper helper, ItemStack actual, ItemStack expected) {
        helper.assertTrue(actual.is(ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get()), "Old item id must load as the new item connector");
        helper.assertTrue(actual.getCount() == expected.getCount(), "Converted stack must keep its count");
        helper.assertTrue(ItemStack.isSameItemSameComponents(actual, expected), "Converted stack must keep its components");
    }

    private static CompoundTag encodeStack(DynamicOps<Tag> ops, ItemStack stack) {
        return (CompoundTag) ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
    }

    private static ItemStack decodeStack(DynamicOps<Tag> ops, Tag tag) {
        return ItemStack.CODEC.parse(ops, tag).getOrThrow();
    }

    private static void replaceString(Tag tag, String from, String to) {
        if (tag instanceof CompoundTag compoundTag) {
            for (String key : List.copyOf(compoundTag.keySet())) {
                Tag child = compoundTag.get(key);
                if (child instanceof StringTag stringTag) {
                    if (stringTag.value().equals(from)) {
                        compoundTag.putString(key, to);
                    }
                } else if (child != null) {
                    replaceString(child, from, to);
                }
            }
        } else if (tag instanceof ListTag listTag) {
            for (int i = 0; i < listTag.size(); i++) {
                Tag child = listTag.get(i);
                if (child instanceof StringTag stringTag) {
                    if (stringTag.value().equals(from)) {
                        listTag.set(i, StringTag.valueOf(to));
                    }
                } else {
                    replaceString(child, from, to);
                }
            }
        }
    }

    private static void assertItemExtractorFindsInserterTarget(GameTestHelper helper, boolean extractorFirst) {
        BlockPos targetChestPos = new BlockPos(1, 2, 2);
        BlockPos putsInConnectorPos = new BlockPos(2, 2, 2);
        BlockPos takesOutConnectorPos = new BlockPos(3, 2, 2);
        BlockPos sourceChestPos = new BlockPos(4, 2, 2);
        helper.setBlock(targetChestPos, Blocks.CHEST);
        helper.setBlock(putsInConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN));
        helper.setBlock(takesOutConnectorPos, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT));
        helper.setBlock(sourceChestPos, Blocks.CHEST);

        helper.runAfterDelay(1, () -> {
            var level = helper.getLevel();
            var putsIn = helper.getBlockEntity(putsInConnectorPos, LogisticsItemConnectorBlockEntity.class);
            var takesOut = helper.getBlockEntity(takesOutConnectorPos, LogisticsItemConnectorBlockEntity.class);
            Logistics.get().remove(putsIn.leafNode(), false);
            Logistics.get().remove(takesOut.leafNode(), false);
            Logistics.get().add(GlobalPos.of(level.dimension(), helper.absolutePos(putsInConnectorPos)),
                    GlobalPos.of(level.dimension(), helper.absolutePos(takesOutConnectorPos)));
            if (extractorFirst) {
                Logistics.get().add(takesOut.leafNode());
                Logistics.get().add(putsIn.leafNode());
            } else {
                Logistics.get().add(putsIn.leafNode());
                Logistics.get().add(takesOut.leafNode());
            }
        });

        helper.succeedWhen(() -> {
            var level = helper.getLevel();
            var takesOut = helper.getBlockEntity(takesOutConnectorPos, LogisticsItemConnectorBlockEntity.class);
            helper.assertTrue(takesOut.leafNode() instanceof LogisticsItemExtractorBehaviour extractor, "Takes-out connector must use extract behaviour");
            helper.assertTrue(
                    ((LogisticsItemExtractorBehaviour) takesOut.leafNode()).insertTargets().stream().anyMatch(target ->
                            target.inserter().globalPos().equals(GlobalPos.of(level.dimension(), helper.absolutePos(putsInConnectorPos)))
                                    && target.capability().pos().equals(helper.absolutePos(targetChestPos))),
                    "Takes-out connector should discover the puts-in target regardless of registration order"
            );
        });
    }

    private static void clickEmptyHand(GameTestHelper helper, Player player, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(pos, player, centeredHitResult(helper, pos));
    }

    private static void clickWithItem(GameTestHelper helper, Player player, BlockPos pos) {
        helper.useBlock(pos, player, centeredHitResult(helper, pos));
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
