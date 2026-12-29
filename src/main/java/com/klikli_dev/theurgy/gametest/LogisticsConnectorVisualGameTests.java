// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorEffectGeometry;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorEffectGeometry.EffectKind;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorEffectGeometry.Mesh;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorGeometry;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlock;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.logistics.LogisticsResourceType;
import com.klikli_dev.theurgy.logistics.LogisticsTransferFlow;
import com.klikli_dev.theurgy.logistics.LogisticsTransferManager;
import com.klikli_dev.theurgy.logistics.LogisticsTransferSync;
import com.klikli_dev.theurgy.logistics.Wire;
import com.klikli_dev.theurgy.logistics.WireAttachments;
import com.klikli_dev.theurgy.logistics.WireIndex;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class LogisticsConnectorVisualGameTests {

    private static final BlockPos POS_A = new BlockPos(2, 2, 2);
    private static final BlockPos POS_B = new BlockPos(4, 2, 2);

    // --- attachment points ---

    public static void attachmentPointsPerFacingAndDirection(GameTestHelper helper) {
        for (Direction facing : Direction.values()) {
            Vec3 axis = new Vec3(facing.getStepX(), facing.getStepY(), facing.getStepZ());
            for (LogisticsConnectorDirection direction : LogisticsConnectorDirection.values()) {
                double itemY = direction == LogisticsConnectorDirection.TAKES_OUT ? 10.2 : 13.6;
                Vec3 itemExpected = new Vec3(0.5, 0.5, 0.5).add(axis.scale((itemY - 8.0) / 16.0));
                Vec3 fluidExpected = new Vec3(0.5, 0.5, 0.5).add(axis.scale((13.6 - 8.0) / 16.0));
                BlockState itemState = BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                        .setValue(BlockStateProperties.FACING, facing)
                        .setValue(LogisticsConnectorDirection.PROPERTY, direction);
                assertVec(helper, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().getWireAttachment(itemState), itemExpected,
                        "item " + facing + " " + direction);
                BlockState fluidState = BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().defaultBlockState()
                        .setValue(BlockStateProperties.FACING, facing)
                        .setValue(LogisticsConnectorDirection.PROPERTY, direction);
                assertVec(helper, BlockRegistry.LOGISTICS_FLUID_CONNECTOR.get().getWireAttachment(fluidState), fluidExpected,
                        "fluid " + facing + " " + direction);
                assertVec(helper, WireAttachments.resolve(helper.getLevel(), POS_A, fluidState),
                        Vec3.atLowerCornerOf(POS_A).add(fluidExpected), "resolved fluid " + facing + " " + direction);
            }
            Vec3 fluxExpected = new Vec3(0.5, 0.5, 0.5).add(axis.scale((13.6 - 8.0) / 16.0));
            BlockState fluxState = BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get().defaultBlockState()
                    .setValue(BlockStateProperties.FACING, facing);
            assertVec(helper, BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get().getWireAttachment(fluxState), fluxExpected,
                    "flux " + facing);
            BlockState nodeState = BlockRegistry.LOGISTICS_CONNECTION_NODE.get().defaultBlockState()
                    .setValue(BlockStateProperties.FACING, facing);
            assertVec(helper, BlockRegistry.LOGISTICS_CONNECTION_NODE.get().getWireAttachment(nodeState),
                    new Vec3(0.5, 0.5, 0.5), "node " + facing);
        }
        // Default up/puts-in point is 0.35 blocks above the block centre.
        Vec3 up = LogisticsConnectorGeometry.terminalCenterLocal(Direction.UP, LogisticsConnectorKind.ITEM, LogisticsConnectorDirection.PUTS_IN);
        helper.assertTrue(Math.abs(up.y - 0.85) < 1e-6, "puts-in up terminal centre should be at y 13.6 px, got " + up);
        Vec3 upOut = LogisticsConnectorGeometry.terminalCenterLocal(Direction.UP, LogisticsConnectorKind.ITEM, LogisticsConnectorDirection.TAKES_OUT);
        helper.assertTrue(Math.abs(upOut.y - (0.5 + 2.2 / 16.0)) < 1e-6, "takes-out up terminal centre should be at y 10.2 px, got " + upOut);
        helper.succeed();
    }

    public static void flipMovesWireAttachmentImmediately(GameTestHelper helper) {
        BlockPos support = new BlockPos(1, 2, 2);
        BlockPos connector = new BlockPos(2, 2, 2);
        helper.setBlock(support, Blocks.STONE);
        helper.setBlock(connector, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.PUTS_IN));
        Vec3 before = WireAttachments.resolve(helper.getLevel(), helper.absolutePos(connector));
        Vec3 expectedBefore = Vec3.atLowerCornerOf(helper.absolutePos(connector))
                .add(new Vec3(0.5 + 5.6 / 16.0, 0.5, 0.5));
        assertVec(helper, before, expectedBefore, "initial wire attachment");

        helper.setBlock(connector, helper.getBlockState(connector)
                .setValue(LogisticsConnectorDirection.PROPERTY, LogisticsConnectorDirection.TAKES_OUT));
        Vec3 after = WireAttachments.resolve(helper.getLevel(), helper.absolutePos(connector));
        Vec3 expectedAfter = Vec3.atLowerCornerOf(helper.absolutePos(connector))
                .add(new Vec3(0.5 + 2.2 / 16.0, 0.5, 0.5));
        assertVec(helper, after, expectedAfter, "flipped wire attachment");
        helper.assertTrue(before.distanceTo(after) > 0.1, "flipping the item connector must move its wire end point");
        helper.succeed();
    }

    // --- effect geometry ---

    public static void effectGeometryFollowsSpec(GameTestHelper helper) {
        Mesh mesh = new Mesh();
        Vec3 cameraUp = new Vec3(-0.3, 1.4, 0.8);
        for (Direction facing : Direction.values()) {
            for (EffectKind kind : EffectKind.values()) {
                // Off draws nothing.
                LogisticsConnectorEffectGeometry.build(mesh, kind, facing, 3.0F, 1.0F, 0.0F, 0, cameraUp);
                helper.assertTrue(mesh.totalQuads() == 0, kind + " off must draw no geometry");
                // Idle and transferring both draw.
                LogisticsConnectorEffectGeometry.build(mesh, kind, facing, 3.0F, 0.0F, 1.0F, 0, cameraUp);
                int idleQuads = mesh.totalQuads();
                helper.assertTrue(idleQuads > 0, kind + " idle must draw geometry");
                assertMeshInsideBlock(helper, mesh, kind + " " + facing + " idle");
                float idleAlpha = maxAlpha(mesh);
                LogisticsConnectorEffectGeometry.build(mesh, kind, facing, 3.0F, 1.0F, 1.0F, 0, cameraUp);
                int transferQuads = mesh.totalQuads();
                helper.assertTrue(transferQuads >= idleQuads, kind + " transferring should not have fewer quads than idle");
                assertMeshInsideBlock(helper, mesh, kind + " " + facing + " transfer");
                float transferAlpha = maxAlpha(mesh);
                helper.assertTrue(transferAlpha > idleAlpha + 0.05F,
                        kind + " transferring must be brighter than idle (" + transferAlpha + " vs " + idleAlpha + ")");
            }
        }

        // Per-kind layers.
        LogisticsConnectorEffectGeometry.build(mesh, EffectKind.ITEM_IN, Direction.UP, 3.0F, 1.0F, 1.0F, 0, cameraUp);
        helper.assertTrue(mesh.quadCount(LogisticsConnectorEffectGeometry.LAYER_STREAK) > 0, "item effect uses streak arcs");
        helper.assertTrue(mesh.quadCount(LogisticsConnectorEffectGeometry.LAYER_GLOW) > 0, "item effect has sparks/glows");
        helper.assertTrue(mesh.quadCount(LogisticsConnectorEffectGeometry.LAYER_STRAND) == 0, "item effect has no fluid strand");
        int itemInQuads = mesh.quadCount(LogisticsConnectorEffectGeometry.LAYER_STREAK);

        LogisticsConnectorEffectGeometry.build(mesh, EffectKind.FLUID_IN, Direction.UP, 3.0F, 1.0F, 1.0F, 0, cameraUp);
        helper.assertTrue(mesh.quadCount(LogisticsConnectorEffectGeometry.LAYER_STRAND) > 0, "fluid effect uses strand ribbon");
        helper.assertTrue(mesh.quadCount(LogisticsConnectorEffectGeometry.LAYER_DROPLET) > 0, "fluid effect has droplets");
        helper.assertTrue(mesh.quadCount(LogisticsConnectorEffectGeometry.LAYER_STREAK) > 0, "fluid effect has streak core");

        LogisticsConnectorEffectGeometry.build(mesh, EffectKind.FLUX, Direction.UP, 3.0F, 1.0F, 1.0F, 0, cameraUp);
        helper.assertTrue(mesh.quadCount(LogisticsConnectorEffectGeometry.LAYER_STREAK) > 0, "flux effect uses streak layers");
        float fluxGreen = 0;
        float fluxBlue = 0;
        for (int layer = 0; layer < LogisticsConnectorEffectGeometry.LAYER_COUNT; layer++) {
            float[] data = mesh.vertices(layer);
            for (int i = 0; i < mesh.vertexCount(layer); i++) {
                int offset = i * LogisticsConnectorEffectGeometry.FLOATS_PER_VERTEX;
                fluxGreen = Math.max(fluxGreen, data[offset + 6]);
                fluxBlue = Math.max(fluxBlue, data[offset + 7]);
            }
        }
        helper.assertTrue(fluxBlue > 0.9F && fluxGreen > 0.8F, "flux effect must be cyan/violet tinted");

        LogisticsConnectorEffectGeometry.build(mesh, EffectKind.FLUID_IN, Direction.UP, 3.0F, 1.0F, 1.0F, 0, cameraUp);
        float fluidRed = 1;
        float fluidGreen = 0;
        for (int i = 0; i < mesh.vertexCount(LogisticsConnectorEffectGeometry.LAYER_STRAND); i++) {
            int offset = i * LogisticsConnectorEffectGeometry.FLOATS_PER_VERTEX;
            float[] data = mesh.vertices(LogisticsConnectorEffectGeometry.LAYER_STRAND);
            fluidRed = Math.min(fluidRed, data[offset + 5]);
            fluidGreen = Math.max(fluidGreen, data[offset + 6]);
        }
        helper.assertTrue(fluidGreen > fluidRed, "fluid strand must be sea green");
        int fluidIdleDrops;
        LogisticsConnectorEffectGeometry.build(mesh, EffectKind.FLUID_IN, Direction.UP, 3.0F, 0.0F, 1.0F, 0, cameraUp);
        fluidIdleDrops = mesh.quadCount(LogisticsConnectorEffectGeometry.LAYER_DROPLET);
        LogisticsConnectorEffectGeometry.build(mesh, EffectKind.FLUID_IN, Direction.UP, 3.0F, 1.0F, 1.0F, 0, cameraUp);
        helper.assertTrue(mesh.quadCount(LogisticsConnectorEffectGeometry.LAYER_DROPLET) > fluidIdleDrops,
                "transferring fluid effect has an extra droplet");

        // Item in/out and flux mapping.
        helper.assertTrue(LogisticsConnectorEffectGeometry.effectKind(LogisticsConnectorKind.ITEM, LogisticsConnectorDirection.PUTS_IN) == EffectKind.ITEM_IN, "item puts-in mapping");
        helper.assertTrue(LogisticsConnectorEffectGeometry.effectKind(LogisticsConnectorKind.ITEM, LogisticsConnectorDirection.TAKES_OUT) == EffectKind.ITEM_OUT, "item takes-out mapping");
        helper.assertTrue(LogisticsConnectorEffectGeometry.effectKind(LogisticsConnectorKind.FLUID, LogisticsConnectorDirection.PUTS_IN) == EffectKind.FLUID_IN, "fluid puts-in mapping");
        helper.assertTrue(LogisticsConnectorEffectGeometry.effectKind(LogisticsConnectorKind.FLUID, LogisticsConnectorDirection.TAKES_OUT) == EffectKind.FLUID_OUT, "fluid takes-out mapping");
        helper.assertTrue(LogisticsConnectorEffectGeometry.effectKind(LogisticsConnectorKind.FLUX, LogisticsConnectorDirection.PUTS_IN) == EffectKind.FLUX, "flux neutral mapping");
        helper.assertTrue(LogisticsConnectorEffectGeometry.effectKind(LogisticsConnectorKind.FLUX, LogisticsConnectorDirection.TAKES_OUT) == EffectKind.FLUX, "flux neutral mapping");
        LogisticsConnectorEffectGeometry.build(mesh, EffectKind.ITEM_OUT, Direction.UP, 3.0F, 1.0F, 1.0F, 0, cameraUp);
        helper.assertTrue(mesh.quadCount(LogisticsConnectorEffectGeometry.LAYER_STREAK) > 0, "item takes-out draws arcs");
        helper.assertTrue(itemInQuads > 0, "item puts-in draws arcs");

        // Fade multiplies alpha and determinism holds.
        LogisticsConnectorEffectGeometry.build(mesh, EffectKind.FLUX, Direction.NORTH, 5.0F, 1.0F, 1.0F, 7, cameraUp);
        float fullAlpha = mesh.alpha(LogisticsConnectorEffectGeometry.LAYER_STREAK, 0);
        int fullCount = mesh.vertexCount(LogisticsConnectorEffectGeometry.LAYER_STREAK);
        float firstX = mesh.x(LogisticsConnectorEffectGeometry.LAYER_STREAK, 0);
        LogisticsConnectorEffectGeometry.build(mesh, EffectKind.FLUX, Direction.NORTH, 5.0F, 1.0F, 1.0F, 7, cameraUp);
        helper.assertTrue(mesh.vertexCount(LogisticsConnectorEffectGeometry.LAYER_STREAK) == fullCount, "effect geometry is deterministic");
        helper.assertTrue(Math.abs(mesh.x(LogisticsConnectorEffectGeometry.LAYER_STREAK, 0) - firstX) < 1e-6, "effect geometry is deterministic");
        LogisticsConnectorEffectGeometry.build(mesh, EffectKind.FLUX, Direction.NORTH, 5.0F, 1.0F, 0.5F, 7, cameraUp);
        helper.assertTrue(Math.abs(mesh.alpha(LogisticsConnectorEffectGeometry.LAYER_STREAK, 0) - fullAlpha * 0.5F) < 1e-4F,
                "fade must scale vertex alpha");

        // Terminal speed and phase helpers follow the spec tables.
        helper.assertTrue(Math.abs(LogisticsConnectorEffectGeometry.terminalRotationDegreesPerTick(0.0F) - 2.25F) < 1e-5F, "idle terminal rotation is 2.25 deg/tick");
        helper.assertTrue(Math.abs(LogisticsConnectorEffectGeometry.terminalRotationDegreesPerTick(1.0F) - 4.5F) < 1e-5F, "transfer terminal rotation is 4.5 deg/tick");
        helper.succeed();
    }

    private static void assertMeshInsideBlock(GameTestHelper helper, Mesh mesh, String label) {
        for (int layer = 0; layer < LogisticsConnectorEffectGeometry.LAYER_COUNT; layer++) {
            float[] data = mesh.vertices(layer);
            int count = mesh.vertexCount(layer);
            for (int i = 0; i < count; i++) {
                int offset = i * LogisticsConnectorEffectGeometry.FLOATS_PER_VERTEX;
                float x = data[offset];
                float y = data[offset + 1];
                float z = data[offset + 2];
                helper.assertTrue(Float.isFinite(x) && Float.isFinite(y) && Float.isFinite(z), label + " vertices must be finite");
                helper.assertTrue(x >= -0.02F && x <= 1.02F && y >= -0.02F && y <= 1.02F && z >= -0.02F && z <= 1.02F,
                        label + " vertex outside block: " + x + "," + y + "," + z);
                helper.assertTrue(data[offset + 8] > 0.0F, label + " must have visible alpha");
            }
        }
    }

    private static float maxAlpha(Mesh mesh) {
        float max = 0;
        for (int layer = 0; layer < LogisticsConnectorEffectGeometry.LAYER_COUNT; layer++) {
            int count = mesh.vertexCount(layer);
            for (int i = 0; i < count; i++) {
                max = Math.max(max, mesh.alpha(layer, i));
            }
        }
        return max;
    }

    // --- transfer signal ---

    public static void transferSignalClientManagerBothEnds(GameTestHelper helper) {
        var manager = LogisticsTransferManager.get();
        manager.clear();
        BlockPos source = new BlockPos(10, 2, 2);
        BlockPos destination = new BlockPos(12, 2, 2);
        LogisticsTransferFlow flow = new LogisticsTransferFlow(source, destination, LogisticsResourceType.ITEM);
        manager.apply(List.of(flow), List.of());
        helper.assertTrue(manager.isTransferring(source), "source must be transferring after add");
        helper.assertTrue(manager.isTransferring(destination), "destination must be transferring after add");
        helper.assertTrue(manager.activeFlows().contains(flow), "active flow must expose source, destination and resource type");
        // Duplicate add is idempotent and does not leak counts.
        manager.apply(List.of(flow), List.of());
        manager.apply(List.of(), List.of(flow));
        helper.assertTrue(!manager.isTransferring(source), "source must stop transferring after remove");
        helper.assertTrue(!manager.isTransferring(destination), "destination must stop transferring after remove");
        helper.assertTrue(manager.activeFlows().isEmpty(), "no active flows must remain after remove");
        manager.apply(List.of(), List.of(flow));
        helper.assertTrue(!manager.isTransferring(source), "duplicate remove is harmless");
        // Two flows on one connector keep it active until both end.
        LogisticsTransferFlow fluid = new LogisticsTransferFlow(new BlockPos(20, 2, 2), new BlockPos(22, 2, 2), LogisticsResourceType.FLUID);
        LogisticsTransferFlow item = new LogisticsTransferFlow(new BlockPos(20, 2, 2), new BlockPos(24, 2, 2), LogisticsResourceType.ITEM);
        manager.apply(List.of(fluid, item), List.of());
        manager.apply(List.of(), List.of(fluid));
        helper.assertTrue(manager.isTransferring(new BlockPos(20, 2, 2)), "connector shared by two flows stays active");
        manager.apply(List.of(), List.of(item));
        helper.assertTrue(!manager.isTransferring(new BlockPos(20, 2, 2)), "connector becomes idle when last flow ends");
        manager.clear();
        helper.succeed();
    }

    public static void transferSignalServerSetHeldExpiresBothEnds(GameTestHelper helper) {
        var sync = LogisticsTransferSync.get();
        helper.setBlock(new BlockPos(1, 2, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(3, 2, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(5, 2, 2), Blocks.STONE);
        helper.setBlock(POS_A, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));
        helper.setBlock(POS_B, BlockRegistry.LOGISTICS_ITEM_CONNECTOR.get().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.WEST));
        BlockPos absA = helper.absolutePos(POS_A);
        BlockPos absB = helper.absolutePos(POS_B);
        sync.reportTransfer(helper.getLevel(), absA, absB, LogisticsResourceType.ITEM);
        helper.assertTrue(sync.isConnectorActive(helper.getLevel(), absA), "source active immediately after report");
        helper.assertTrue(sync.isConnectorActive(helper.getLevel(), absB), "destination active immediately after report");
        helper.assertBlockProperty(POS_A, LogisticsItemConnectorBlock.ACTIVE, true);
        helper.assertBlockProperty(POS_B, LogisticsItemConnectorBlock.ACTIVE, true);

        helper.runAfterDelay(10, () -> {
            helper.assertTrue(sync.isConnectorActive(helper.getLevel(), absA), "flow must be held within grace period");
            helper.assertTrue(sync.isConnectorActive(helper.getLevel(), absB), "destination flow must be held within grace period");
            // Reporting again while active extends the grace without creating a second flow.
            sync.reportTransfer(helper.getLevel(), absA, absB, LogisticsResourceType.ITEM);
            helper.runAfterDelay(LogisticsTransferSync.GRACE_TICKS + 2, () -> {
                sync.tick(helper.getLevel());
                helper.assertTrue(!sync.isConnectorActive(helper.getLevel(), absA), "source must expire after grace period");
                helper.assertTrue(!sync.isConnectorActive(helper.getLevel(), absB), "destination must expire after grace period");
                helper.assertBlockProperty(POS_A, LogisticsItemConnectorBlock.ACTIVE, false);
                helper.assertBlockProperty(POS_B, LogisticsItemConnectorBlock.ACTIVE, false);
                helper.succeed();
            });
        });
    }

    public static void itemExtractorReportsTransferBothEnds(GameTestHelper helper) {
        var sync = LogisticsTransferSync.get();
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
            helper.getBlockEntity(sourceChestPos, ChestBlockEntity.class)
                    .setItem(0, new ItemStack(ItemRegistry.PURIFIED_GOLD.get(), 1));
            connectWithWire(helper, sourceConnectorPos, targetConnectorPos);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(sync.isConnectorActive(helper.getLevel(), helper.absolutePos(sourceConnectorPos)),
                    "item extractor should report active source");
            helper.assertTrue(sync.isConnectorActive(helper.getLevel(), helper.absolutePos(targetConnectorPos)),
                    "item inserter should be reported active too");
            helper.assertBlockProperty(sourceConnectorPos, LogisticsItemConnectorBlock.ACTIVE, true);
            helper.assertBlockProperty(targetConnectorPos, LogisticsItemConnectorBlock.ACTIVE, true);
        });
    }

    // --- wire state ---

    public static void wireIndexAndState(GameTestHelper helper) {
        WireIndex index = new WireIndex();
        BlockPos a = new BlockPos(2, 2, 2);
        BlockPos b = new BlockPos(5, 3, 2);
        Wire wire = new Wire(a, b);
        helper.assertTrue(!index.hasWireAt(a), "empty index has no wires");
        index.add(wire);
        helper.assertTrue(index.hasWireAt(a) && index.hasWireAt(b), "both wire ends are indexed");
        helper.assertTrue(index.findWire(a, b) == wire && index.findWire(b, a) == wire, "wire lookup is symmetric");
        helper.assertTrue(index.wiresAt(a).size() == 1, "wire is listed at its end point");
        index.add(wire);
        helper.assertTrue(index.wiresAt(a).size() == 1, "duplicate add does not duplicate wire");
        index.remove(wire);
        helper.assertTrue(!index.hasWireAt(a) && !index.hasWireAt(b), "removed wire disappears from both ends");
        index.clear();
        helper.succeed();
    }

    // --- helpers ---

    private static void assertVec(GameTestHelper helper, Vec3 actual, Vec3 expected, String label) {
        helper.assertTrue(actual.distanceTo(expected) < 1e-5, label + ": expected " + expected + ", got " + actual);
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
