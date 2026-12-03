// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLaneOffset;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class BrassPipeGameTests {

    private static final BlockPos A = new BlockPos(1, 2, 2);
    private static final BlockPos B = new BlockPos(2, 2, 2);
    private static final BlockPos C = new BlockPos(3, 2, 2);
    private static final BlockPos D = new BlockPos(4, 2, 2);

    private static BlockState pipe(PipeLaneOffset x, PipeLaneOffset y, PipeLaneOffset z) {
        return BlockRegistry.BRASS_PIPE.get().defaultBlockState()
                .setValue(BrassPipeBlock.OFFSET_X, x)
                .setValue(BrassPipeBlock.OFFSET_Y, y)
                .setValue(BrassPipeBlock.OFFSET_Z, z);
    }

    private static BlockState centerPipe() {
        return pipe(PipeLaneOffset.CENTER, PipeLaneOffset.CENTER, PipeLaneOffset.CENTER);
    }

    private static boolean connected(GameTestHelper helper, BlockPos pos, Direction direction) {
        return BrassPipeBlock.isConnected(helper.getBlockState(pos), direction);
    }

    // --- Placement & geometry ---

    public static void placementDefaultState(GameTestHelper helper) {
        helper.setBlock(A, centerPipe());
        helper.runAfterDelay(1, () -> {
            helper.assertBlockPresent(BlockRegistry.BRASS_PIPE.get(), A);
            BlockState state = helper.getBlockState(A);
            helper.assertTrue(BrassPipeBlock.laneOf(state).equals(PipeLane.CENTER), "Pipe should default to the centre lane");
            helper.assertTrue(BrassPipeBlock.connectionMask(state) == 0, "Lone pipe should have no connections, state=" + state);
            helper.succeed();
        });
    }

    public static void armShapeReachesBlockBoundary(GameTestHelper helper) {
        BlockState state = pipe(PipeLaneOffset.CENTER, PipeLaneOffset.CENTER, PipeLaneOffset.CENTER)
                .setValue(BrassPipeBlock.CONNECTIONS.get(Direction.EAST), true);
        var shape = BrassPipeGeometry.shape(state);
        helper.assertTrue(Math.abs(shape.max(Direction.Axis.X) - 1.0) < 1e-6, "East arm should reach the east block boundary");
        helper.assertTrue(Math.abs(shape.min(Direction.Axis.X) - 6.0 / 16.0) < 1e-6, "Core should start at 6/16 for the centre lane, min=" + shape.min(Direction.Axis.X) + " max=" + shape.max(Direction.Axis.X));
        helper.succeed();
    }

    public static void snapsToThreeByThreeGrid(GameTestHelper helper) {
        helper.assertTrue(PipeLaneOffset.snap(0.1) == PipeLaneOffset.NEG, "Outer third should snap to NEG");
        helper.assertTrue(PipeLaneOffset.snap(0.5) == PipeLaneOffset.CENTER, "Middle third should snap to CENTER");
        helper.assertTrue(PipeLaneOffset.snap(0.9) == PipeLaneOffset.POS, "Outer third should snap to POS");
        helper.succeed();
    }

    public static void laneRotatesClockwise(GameTestHelper helper) {
        //west (-x) rotated clockwise becomes north (-z), matching Direction.WEST.getClockWise() == NORTH
        PipeLane rotated = new PipeLane(PipeLaneOffset.NEG, PipeLaneOffset.CENTER, PipeLaneOffset.CENTER).rotateY();
        helper.assertTrue(rotated.equals(new PipeLane(PipeLaneOffset.CENTER, PipeLaneOffset.CENTER, PipeLaneOffset.NEG)),
                "Lane should rotate clockwise around Y");
        //anchors rotate faces with Direction.getClockWise(), so both rotations must agree
        helper.assertTrue(Direction.NORTH.getClockWise() == Direction.EAST && Direction.WEST.getClockWise() == Direction.NORTH,
                "Direction.getClockWise() must match PipeLane.rotateY()");
        helper.succeed();
    }

    // --- Connection rules ---

    public static void equalLanesConnect(GameTestHelper helper) {
        helper.setBlock(A, centerPipe());
        helper.setBlock(B, centerPipe());
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(connected(helper, A, Direction.EAST), "Pipe A should connect east to pipe B");
            helper.assertTrue(connected(helper, B, Direction.WEST), "Pipe B should connect west to pipe A");
            helper.succeed();
        });
    }

    public static void mismatchedPerpendicularLaneDoesNotConnect(GameTestHelper helper) {
        helper.setBlock(A, centerPipe());
        helper.setBlock(B, pipe(PipeLaneOffset.CENTER, PipeLaneOffset.POS, PipeLaneOffset.CENTER));
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(!connected(helper, A, Direction.EAST), "Pipes in different lanes must not connect");
            helper.assertTrue(!connected(helper, B, Direction.WEST), "Pipes in different lanes must not connect");
            helper.succeed();
        });
    }

    public static void axisOffsetDoesNotPreventConnection(GameTestHelper helper) {
        helper.setBlock(A, centerPipe());
        helper.setBlock(B, pipe(PipeLaneOffset.POS, PipeLaneOffset.CENTER, PipeLaneOffset.CENTER));
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(connected(helper, A, Direction.EAST), "Offset along the connection axis must not prevent connecting");
            helper.succeed();
        });
    }

    // --- Network scanning ---

    public static void scanFollowsConnectedChain(GameTestHelper helper) {
        helper.setBlock(A, centerPipe());
        helper.setBlock(B, centerPipe());
        helper.setBlock(C, centerPipe());
        helper.runAfterDelay(1, () -> {
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(A));
            helper.assertTrue(network.isComplete(), "Network of loaded pipes should be complete");
            helper.assertTrue(network.getPipes().size() == 3, "Scan should find all three pipes, found " + network.getPipes().size());
            helper.assertTrue(network.getParts().isEmpty(), "Pipes alone have no apparatus parts");
            helper.succeed();
        });
    }

    public static void breakingPipeSplitsNetwork(GameTestHelper helper) {
        helper.setBlock(A, centerPipe());
        helper.setBlock(B, centerPipe());
        helper.setBlock(C, centerPipe());
        helper.runAfterDelay(1, () -> {
            helper.setBlock(B, Blocks.AIR);
        });
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(!connected(helper, A, Direction.EAST), "Pipe A should disconnect after its neighbour is removed");
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(A));
            helper.assertTrue(network.getPipes().size() == 1, "Only pipe A should remain reachable, found " + network.getPipes().size());
            helper.succeed();
        });
    }

    public static void scanRespectsSizeCap(GameTestHelper helper) {
        helper.setBlock(A, centerPipe());
        helper.setBlock(B, centerPipe());
        helper.setBlock(C, centerPipe());
        helper.runAfterDelay(1, () -> {
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), List.of(helper.absolutePos(A)), 2);
            helper.assertTrue(network.getStatus() == ApparatusNetwork.Status.TOO_LARGE,
                    "Scan larger than the cap should report TOO_LARGE, got " + network.getStatus());
            helper.assertTrue(!network.isComplete(), "Capped scan must not be complete");
            helper.succeed();
        });
    }
}
