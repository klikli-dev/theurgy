// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.BrassPipeGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLaneOffset;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;

public class BrassPipeGameTests {

    private static final BlockPos A = new BlockPos(1, 2, 2);
    private static final BlockPos B = new BlockPos(2, 2, 2);
    private static final BlockPos C = new BlockPos(3, 2, 2);

    private static BlockState centerPipe() {
        return BlockRegistry.BRASS_PIPE.get().defaultBlockState();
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
            helper.assertTrue(BrassPipeBlock.connectionMask(state) == 0, "Lone pipe should have no connections, state=" + state);
            helper.succeed();
        });
    }

    public static void armShapeReachesBlockBoundary(GameTestHelper helper) {
        helper.setBlock(A, centerPipe());
        helper.setBlock(B, centerPipe());
        helper.runAfterDelay(1, () -> {
            BlockState state = helper.getBlockState(A);
            var shape = BrassPipeGeometry.shape(helper.getLevel(), helper.absolutePos(A), state);
            helper.assertTrue(Math.abs(shape.max(Direction.Axis.X) - 1.0) < 1e-6, "East arm should reach the east block boundary");
            helper.assertTrue(Math.abs(shape.min(Direction.Axis.X) - 6.0 / 16.0) < 1e-6,
                    "Core should start at 6/16 for the centre hub, min=" + shape.min(Direction.Axis.X) + " max=" + shape.max(Direction.Axis.X));
            helper.succeed();
        });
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

    public static void lowerPortPipeConnectsToCenterPortPipe(GameTestHelper helper) {
        BlockPos tankPos = new BlockPos(1, 2, 2);
        BlockPos pipeTankPos = new BlockPos(2, 2, 2);
        BlockPos pipeHeaterPos = new BlockPos(3, 2, 2);
        BlockPos heaterPos = new BlockPos(4, 2, 2);

        helper.setBlock(tankPos, BlockRegistry.TANK.get());
        helper.setBlock(pipeTankPos, centerPipe());
        helper.setBlock(pipeHeaterPos, centerPipe());
        helper.setBlock(heaterPos, BlockRegistry.MERCURIAL_HEATER.get());

        helper.runAfterDelay(1, () -> {
            helper.assertTrue(connected(helper, pipeTankPos, Direction.WEST), "Pipe should connect west to tank's lower port");
            helper.assertTrue(connected(helper, pipeTankPos, Direction.EAST), "Tank-adjacent pipe should connect east to next pipe");
            helper.assertTrue(connected(helper, pipeHeaterPos, Direction.WEST), "Heater-adjacent pipe should connect west to previous pipe");
            helper.assertTrue(connected(helper, pipeHeaterPos, Direction.EAST), "Pipe should connect east to the Mercurial Heater's centered port");

            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(tankPos));
            helper.assertTrue(network.isComplete(), "Network bridging lower and centered ports should be complete");
            helper.assertTrue(network.getPipes().size() == 2, "Expected 2 pipes in network, got " + network.getPipes().size());
            helper.assertTrue(!network.getPartsWithRole(ApparatusRole.HEATER).isEmpty(),
                    "Mercurial Heater should be reachable from tank across centered pipes");
            helper.succeed();
        });
    }

    public static void offCenterPortGeneratesRoutedJogShape(GameTestHelper helper) {
        BlockPos tankPos = new BlockPos(1, 2, 2);
        BlockPos pipePos = new BlockPos(2, 2, 2);
        helper.setBlock(tankPos, BlockRegistry.TANK.get());
        helper.setBlock(pipePos, centerPipe());

        helper.runAfterDelay(1, () -> {
            BlockState state = helper.getBlockState(pipePos);
            helper.assertTrue(BrassPipeBlock.isConnected(state, Direction.WEST), "Pipe should connect west to tank");
            var shape = BrassPipeGeometry.shape(helper.getLevel(), helper.absolutePos(pipePos), state);
            helper.assertTrue(Math.abs(shape.min(Direction.Axis.X) - 0.0) < 1e-6,
                    "Routed arm should reach west face at x=0, got " + shape.min(Direction.Axis.X));
            helper.assertTrue(Math.abs(shape.min(Direction.Axis.Y) - 2.0 / 16.0) < 1e-6,
                    "Routed arm to lower port (y=4) should drop to min y=2/16, got " + shape.min(Direction.Axis.Y));
            helper.assertTrue(Math.abs(shape.max(Direction.Axis.Y) - 10.0 / 16.0) < 1e-6,
                    "Center hub should remain at max y=10/16, got " + shape.max(Direction.Axis.Y));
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

    public static void placementConnectsToAllApparatusPorts(GameTestHelper helper) {
        // Lower (-4px) ports
        assertPortConnection(helper, BlockRegistry.TANK.get(), Direction.NORTH, Direction.EAST, true);
        assertPortConnection(helper, BlockRegistry.BOILER.get(), Direction.NORTH, Direction.SOUTH, true);
        assertPortConnection(helper, BlockRegistry.CRYSTALLIZER.get(), Direction.NORTH, Direction.WEST, true);
        //the pedestal takes no brass pipes: flux comes through its capability, the engine joins the network directly above it
        assertPortConnection(helper, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get(), Direction.NORTH, Direction.SOUTH, false);

        // Centered ports (the Mercurial Heater keeps its flanges; the normal Heater has no pipe ports)
        assertPortConnection(helper, BlockRegistry.MERCURIAL_HEATER.get(), Direction.NORTH, Direction.EAST, true);
        assertPortConnection(helper, BlockRegistry.MERCURIAL_HEATER.get(), Direction.NORTH, Direction.WEST, true);
        assertPortConnection(helper, BlockRegistry.MERCURIAL_HEATER.get(), Direction.NORTH, Direction.SOUTH, true);
        assertPortConnection(helper, BlockRegistry.MERCURIAL_HEATER.get(), Direction.NORTH, Direction.NORTH, false);
        for (Direction side : Direction.values()) {
            assertPortConnection(helper, BlockRegistry.HEATER.get(), Direction.NORTH, side, false);
        }
        assertPortConnection(helper, BlockRegistry.STEAM_ENGINE.get(), Direction.NORTH, Direction.WEST, true);
        assertPortConnection(helper, BlockRegistry.DISTILLATION_CHAMBER.get(), Direction.NORTH, Direction.EAST, true);
        assertPortConnection(helper, BlockRegistry.DISTILLATION_CHAMBER.get(), Direction.NORTH, Direction.WEST, true);
        assertPortConnection(helper, BlockRegistry.DISTILLATION_CHAMBER.get(), Direction.NORTH, Direction.SOUTH, true);
        assertPortConnection(helper, BlockRegistry.MACERATION_VESSEL.get(), Direction.NORTH, Direction.EAST, true);
        assertPortConnection(helper, BlockRegistry.MACERATION_VESSEL.get(), Direction.NORTH, Direction.WEST, true);
        assertPortConnection(helper, BlockRegistry.MACERATION_VESSEL.get(), Direction.NORTH, Direction.SOUTH, true);
        assertPortConnection(helper, BlockRegistry.CENTRIFUGE_MOTOR.get(), Direction.NORTH, Direction.EAST, true);
        assertPortConnection(helper, BlockRegistry.CENTRIFUGE_MOTOR.get(), Direction.NORTH, Direction.WEST, true);
        assertPortConnection(helper, BlockRegistry.CENTRIFUGE_MOTOR.get(), Direction.NORTH, Direction.SOUTH, true);
        assertPortConnection(helper, BlockRegistry.PELICAN_VESSEL.get(), Direction.NORTH, Direction.WEST, true);
        assertPortConnection(helper, BlockRegistry.PELICAN_VESSEL.get(), Direction.NORTH, Direction.SOUTH, true);
        assertPortConnection(helper, BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get(), Direction.NORTH, Direction.EAST, true);
        assertPortConnection(helper, BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get(), Direction.NORTH, Direction.WEST, true);
        assertPortConnection(helper, BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get(), Direction.NORTH, Direction.SOUTH, true);
        assertPortConnection(helper, BlockRegistry.DIVINATION_CRADLE.get(), Direction.NORTH, Direction.EAST, true);
        assertPortConnection(helper, BlockRegistry.DIVINATION_CRADLE.get(), Direction.NORTH, Direction.WEST, true);
        assertPortConnection(helper, BlockRegistry.DIVINATION_CRADLE.get(), Direction.NORTH, Direction.SOUTH, true);

        // Anchorless blocks must not connect on any face
        for (Direction facing : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            for (Direction side : Direction.values()) {
                assertPortConnection(helper, BlockRegistry.HAND_CRANK.get(), facing, side, false);
            }
        }

        // Anchorless faces must not connect
        assertPortConnection(helper, BlockRegistry.BELLOWS.get(), Direction.NORTH, Direction.EAST, false);
        assertPortConnection(helper, BlockRegistry.DISTILLATION_CHAMBER.get(), Direction.NORTH, Direction.NORTH, false);
        assertPortConnection(helper, BlockRegistry.MACERATION_VESSEL.get(), Direction.NORTH, Direction.NORTH, false);
        assertPortConnection(helper, BlockRegistry.CENTRIFUGE_MOTOR.get(), Direction.NORTH, Direction.NORTH, false);
        assertPortConnection(helper, BlockRegistry.CENTRIFUGE_CHAMBER.get(), Direction.NORTH, Direction.NORTH, false);
        assertPortConnection(helper, BlockRegistry.CENTRIFUGE_CHAMBER.get(), Direction.NORTH, Direction.EAST, false);
        assertPortConnection(helper, BlockRegistry.CENTRIFUGE_CAP.get(), Direction.NORTH, Direction.NORTH, false);
        assertPortConnection(helper, BlockRegistry.CENTRIFUGE_CAP.get(), Direction.NORTH, Direction.EAST, false);
        assertPortConnection(helper, BlockRegistry.PELICAN_VESSEL.get(), Direction.NORTH, Direction.NORTH, false);
        assertPortConnection(helper, BlockRegistry.PELICAN_VESSEL.get(), Direction.NORTH, Direction.EAST, false);
        assertPortConnection(helper, BlockRegistry.PELICAN_SIPHON.get(), Direction.NORTH, Direction.NORTH, false);
        assertPortConnection(helper, BlockRegistry.PELICAN_SIPHON.get(), Direction.NORTH, Direction.EAST, false);
        assertPortConnection(helper, BlockRegistry.SAL_AMMONIAC_ACCUMULATOR.get(), Direction.NORTH, Direction.NORTH, false);
        assertPortConnection(helper, BlockRegistry.SAL_AMMONIAC_CONDENSER.get(), Direction.NORTH, Direction.NORTH, false);
        assertPortConnection(helper, BlockRegistry.SAL_AMMONIAC_CONDENSER.get(), Direction.NORTH, Direction.EAST, false);
        assertPortConnection(helper, BlockRegistry.DIVINATION_CRADLE.get(), Direction.NORTH, Direction.NORTH, false);
        assertPortConnection(helper, BlockRegistry.DIVINATION_CRADLE.get(), Direction.NORTH, Direction.UP, false);
        assertPortConnection(helper, BlockRegistry.DIVINATION_CRADLE.get(), Direction.NORTH, Direction.DOWN, false);

        helper.succeed();
    }

    public static void flowingWaterDoesNotBreakPipe(GameTestHelper helper) {
        helper.setBlock(B, centerPipe());
        helper.setBlock(A, Blocks.WATER);
        helper.setBlock(B.above(), Blocks.WATER);

        helper.runAfterDelay(20, () -> {
            helper.assertBlockPresent(BlockRegistry.BRASS_PIPE.get(), B);
            helper.succeed();
        });
    }

    public static void heaterHasNoPipeConnections(GameTestHelper helper) {
        BlockPos heaterPos = new BlockPos(2, 2, 2);
        BlockPos westPipe = heaterPos.west();
        BlockPos eastPipe = heaterPos.east();
        helper.setBlock(heaterPos, BlockRegistry.HEATER.get());
        helper.setBlock(westPipe, centerPipe());
        helper.setBlock(eastPipe, centerPipe());
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(!connected(helper, westPipe, Direction.EAST), "Pipe west of the Heater must not connect to it");
            helper.assertTrue(!connected(helper, eastPipe, Direction.WEST), "Pipe east of the Heater must not connect to it");
            BlockState heaterState = BlockRegistry.HEATER.get().defaultBlockState();
            for (Direction face : Direction.values()) {
                helper.assertTrue(BlockRegistry.HEATER.get().getPipeAnchors(heaterState, face).isEmpty(),
                        "Heater must declare no pipe anchors on " + face);
            }
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(westPipe));
            helper.assertTrue(network.getPartsWithRole(ApparatusRole.HEATER).isEmpty(),
                    "Heater must not be part of a pipe network");
            helper.assertTrue(network.getPipes().size() == 1,
                    "Pipes around a Heater must not connect through it, found " + network.getPipes().size());
            helper.succeed();
        });
    }

    public static void oldPipeConnectionToHeaterDrops(GameTestHelper helper) {
        BlockPos heaterPos = new BlockPos(3, 2, 2);
        BlockPos pipePos = new BlockPos(2, 2, 2);
        helper.setBlock(heaterPos, BlockRegistry.HEATER.get());
        helper.setBlock(pipePos, centerPipe());
        helper.runAfterDelay(1, () -> {
            // Simulate an old save: the pipe still has the east connection bit towards the Heater.
            BlockState stale = helper.getBlockState(pipePos).setValue(BlockStateProperties.EAST, true);
            helper.getLevel().setBlock(helper.absolutePos(pipePos), stale, Block.UPDATE_CLIENTS);
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(pipePos));
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.HEATER).isEmpty(),
                    "A stale pipe bit to a Heater without anchors must not pull the Heater into the network");
            if (helper.getLevel().getBlockEntity(helper.absolutePos(pipePos)) instanceof BrassPipeBlockEntity pipe) {
                pipe.onLoad();
            }
        });
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(!connected(helper, pipePos, Direction.EAST),
                    "Old pipe connection to a Heater must drop after load/neighbour update, state=" + helper.getBlockState(pipePos));
            ApparatusNetwork scan = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(pipePos));
            helper.assertTrue(scan.getPartsWithRole(ApparatusRole.HEATER).isEmpty(),
                    "Heater must stay outside the pipe network after the stale connection drops");
            helper.succeed();
        });
    }

    private static void assertPortConnection(GameTestHelper helper, Block block, Direction facing,
                                             Direction pipeSide, boolean expectConnected) {
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        }
        boolean actual = BrassPipeBlock.canConnect(pipeSide.getOpposite(), state);
        helper.assertTrue(actual == expectConnected,
                "Expected canConnect=" + expectConnected + " for " + block + " facing " + facing + " on side " + pipeSide + ", got " + actual);
    }
}
