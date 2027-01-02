// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.axle.AxleBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belts;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static com.klikli_dev.theurgy.gametest.MotionTestSupport.attachKilnEast;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.belt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.clearBelts;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.fillSteam;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.giveWork;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.pulley;

/**
 * Tests for the axle: motion from belt to belt along its line, relay topology through open end faces, turning and
 * refusal, dropping with its pulleys and belts, and saving.
 */
public final class AxleGameTests {

    private static final BlockPos STEAM_TANK = new BlockPos(2, 2, 8);
    private static final BlockPos STEAM_PIPE = new BlockPos(3, 2, 8);
    private static final BlockPos STEAM_ENGINE = new BlockPos(4, 2, 8);
    private static final BlockPos STEAM_PULLEY = new BlockPos(4, 2, 7);
    private static final int SETTLE_TICKS = 6;

    private AxleGameTests() {
    }

    private static void buildSteamPlant(GameTestHelper helper) {
        helper.setBlock(STEAM_TANK, BlockRegistry.TANK.get());
        helper.setBlock(STEAM_PIPE, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(STEAM_ENGINE, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, STEAM_ENGINE, Direction.NORTH);
    }

    private static void buildGrinder(GameTestHelper helper, BlockPos grinder) {
        helper.setBlock(grinder, BlockRegistry.GRINDER.get());
        pulley(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
    }

    private static BlockPos placeAxle(GameTestHelper helper, BlockPos pos, Direction surface, Direction.Axis axis) {
        helper.setBlock(pos.relative(surface), Blocks.STONE);
        BlockState state = BlockRegistry.AXLE.get().defaultBlockState()
                .setValue(AxleBlock.SURFACE, surface)
                .setValue(AxleBlock.AXIS, axis);
        helper.setBlock(pos, state);
        return pos;
    }

    private record Line(BlockPos[] axles, BlockPos sourcePulley, BlockPos consumerPulley, BlockPos grinder) {
    }

    private static Line buildLine(GameTestHelper helper, Direction.Axis axis, int count) {
        BlockPos start = switch (axis) {
            case X -> new BlockPos(8, 4, 5);
            case Z -> new BlockPos(9, 4, 3);
            case Y -> new BlockPos(10, 4, 3);
        };
        Direction surface = axis == Direction.Axis.Y ? Direction.NORTH : Direction.DOWN;
        Direction positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        Direction negative = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE);
        BlockPos[] axles = new BlockPos[count];
        for (int i = 0; i < count; i++) {
            axles[i] = placeAxle(helper, start.relative(positive, i), surface, axis);
        }
        BlockPos pulleyA = pulley(helper, axles[0], negative);
        BlockPos pulleyB = pulley(helper, axles[count - 1], positive);
        BlockPos grinder = switch (axis) {
            case X -> new BlockPos(15, 2, 8);
            case Z -> new BlockPos(15, 2, 3);
            case Y -> new BlockPos(15, 4 + count, 4);
        };
        buildGrinder(helper, grinder);
        BlockPos sourcePulley = axis == Direction.Axis.Z ? pulleyB : pulleyA;
        BlockPos consumerPulley = axis == Direction.Axis.Z ? pulleyA : pulleyB;
        return new Line(axles, sourcePulley, consumerPulley, grinder);
    }

    private static void assertLineCarries(GameTestHelper helper, Direction.Axis axis, int count) {
        buildSteamPlant(helper);
        Line line = buildLine(helper, axis, count);
        BlockPos grinderPulley = grinderPulley(line.grinder());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, line.sourcePulley());
            belt(helper, line.consumerPulley(), grinderPulley);
            giveWork(helper, line.grinder());
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                double ratio = helper.getBlockEntity(line.grinder(), GrinderBlockEntity.class).getMotionRatio();
                helper.assertTrue(ratio == 1.0, "Motion must pass belt to belt along " + count + " " + axis + " axles, got ratio " + ratio);
                for (BlockPos axle : line.axles()) {
                    AxleBlockEntity be = helper.getBlockEntity(axle, AxleBlockEntity.class);
                    helper.assertTrue(be.getLoad() > 0, "Axle at " + axle + " must turn, got load " + be.getLoad());
                }
                helper.assertTrue(MotionGroups.beltFlow(helper.getLevel(), new Belt(helper.absolutePos(STEAM_PULLEY), helper.absolutePos(line.sourcePulley()))) > 0,
                        "The source belt on the axle line must run");
                helper.assertTrue(MotionGroups.beltFlow(helper.getLevel(), new Belt(helper.absolutePos(line.consumerPulley()), helper.absolutePos(grinderPulley))) > 0,
                        "The consumer belt on the axle line must run");
                helper.succeed();
            });
        });
    }

    private static BlockPos grinderPulley(BlockPos grinder) {
        return grinder.north();
    }

    public static void beltToBeltOneAxleX(GameTestHelper helper) {
        assertLineCarries(helper, Direction.Axis.X, 1);
    }

    public static void beltToBeltOneAxleY(GameTestHelper helper) {
        assertLineCarries(helper, Direction.Axis.Y, 1);
    }

    public static void beltToBeltOneAxleZ(GameTestHelper helper) {
        assertLineCarries(helper, Direction.Axis.Z, 1);
    }

    public static void beltToBeltThreeAxlesX(GameTestHelper helper) {
        assertLineCarries(helper, Direction.Axis.X, 3);
    }

    public static void beltToBeltThreeAxlesY(GameTestHelper helper) {
        assertLineCarries(helper, Direction.Axis.Y, 3);
    }

    public static void beltToBeltThreeAxlesZ(GameTestHelper helper) {
        assertLineCarries(helper, Direction.Axis.Z, 3);
    }

    public static void removingMiddleAxleSplitsLine(GameTestHelper helper) {
        buildSteamPlant(helper);
        Line line = buildLine(helper, Direction.Axis.X, 3);
        BlockPos grinderPulley = grinderPulley(line.grinder());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, line.sourcePulley());
            belt(helper, line.consumerPulley(), grinderPulley);
            giveWork(helper, line.grinder());
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(helper.getBlockEntity(line.grinder(), GrinderBlockEntity.class).getMotionRatio() == 1.0,
                        "Three axles in a row must carry motion before the middle one is removed");
                helper.destroyBlock(line.axles()[1]);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    helper.assertTrue(helper.getBlockEntity(line.grinder(), GrinderBlockEntity.class).getMotionRatio() == 0.0,
                            "Removing the middle axle must split the line and stop the consumer");
                    helper.succeed();
                });
            });
        });
    }

    public static void rightAngleAxlesDoNotConnect(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos axleAlongZ = placeAxle(helper, new BlockPos(9, 4, 5), Direction.DOWN, Direction.Axis.Z);
        BlockPos axleAlongX = placeAxle(helper, new BlockPos(9, 4, 4), Direction.DOWN, Direction.Axis.X);
        BlockPos sourcePulley = pulley(helper, axleAlongZ, Direction.SOUTH);
        BlockPos consumerPulley = pulley(helper, axleAlongX, Direction.EAST);
        BlockPos grinder = new BlockPos(15, 2, 8);
        buildGrinder(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, sourcePulley);
            belt(helper, consumerPulley, grinderPulley(grinder));
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio() == 0.0,
                        "Axles at a right angle must not connect");
                helper.assertTrue(helper.getBlockEntity(axleAlongX, AxleBlockEntity.class).getLoad() == 0,
                        "The consumer axle at a right angle must not turn");
                helper.succeed();
            });
        });
    }

    public static void sideBySideAxlesDoNotConnect(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos sourceAxle = placeAxle(helper, new BlockPos(8, 4, 5), Direction.DOWN, Direction.Axis.Z);
        BlockPos consumerAxle = placeAxle(helper, new BlockPos(9, 4, 5), Direction.DOWN, Direction.Axis.Z);
        BlockPos sourcePulley = pulley(helper, sourceAxle, Direction.SOUTH);
        BlockPos consumerPulley = pulley(helper, consumerAxle, Direction.SOUTH);
        BlockPos grinder = new BlockPos(15, 2, 8);
        buildGrinder(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, sourcePulley);
            belt(helper, consumerPulley, grinderPulley(grinder));
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio() == 0.0,
                        "Axles side by side must not connect");
                helper.assertTrue(helper.getBlockEntity(consumerAxle, AxleBlockEntity.class).getLoad() == 0,
                        "The side-by-side axle must not turn");
                helper.succeed();
            });
        });
    }

    public static void machineAtEndWithoutPulleyDoesNotConnect(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos axle = placeAxle(helper, new BlockPos(9, 4, 5), Direction.DOWN, Direction.Axis.X);
        BlockPos sourcePulley = pulley(helper, axle, Direction.WEST);
        BlockPos grinder = new BlockPos(10, 4, 5);
        helper.setBlock(grinder, BlockRegistry.GRINDER.get());
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, sourcePulley);
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(!MotionGroups.isConnected(helper.getLevel(), helper.absolutePos(grinder)),
                        "A machine touching an axle end without a pulley must not connect");
                helper.assertTrue(helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio() == 0.0,
                        "The machine at the end of the axle must not run");
                helper.assertTrue(helper.getBlockEntity(axle, AxleBlockEntity.class).getLoad() == 0,
                        "The axle must not turn because of a machine at its end");
                helper.succeed();
            });
        });
    }

    public static void machineBehindHolderDoesNotConnect(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos supportGrinder = new BlockPos(10, 4, 2);
        helper.setBlock(supportGrinder, BlockRegistry.GRINDER.get());
        attachKilnEast(helper, supportGrinder);
        BlockPos axle = new BlockPos(10, 4, 3);
        BlockState axleState = BlockRegistry.AXLE.get().defaultBlockState()
                .setValue(AxleBlock.SURFACE, Direction.NORTH)
                .setValue(AxleBlock.AXIS, Direction.Axis.Y);
        helper.setBlock(axle, axleState);
        BlockPos sourcePulley = pulley(helper, axle, Direction.DOWN);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, sourcePulley);
            giveWork(helper, supportGrinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(helper.getBlockState(axle).getBlock() instanceof AxleBlock,
                        "An axle must stay mounted on a machine as its support");
                helper.assertTrue(!MotionGroups.isConnected(helper.getLevel(), helper.absolutePos(supportGrinder)),
                        "A machine behind the axle holder must not connect to the axle");
                helper.assertTrue(helper.getBlockEntity(supportGrinder, GrinderBlockEntity.class).getMotionRatio() == 0.0,
                        "The supporting machine must not run from the axle");
                helper.assertTrue(helper.getBlockEntity(axle, AxleBlockEntity.class).getLoad() == 0,
                        "The axle must not take motion from its supporting machine");
                helper.succeed();
            });
        });
    }

    public static void connectsThroughGearbox(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos gearbox = new BlockPos(8, 4, 5);
        helper.setBlock(gearbox, BlockRegistry.GEARBOX.get());
        BlockPos sourcePulley = pulley(helper, gearbox, Direction.WEST);
        BlockPos axle = placeAxle(helper, new BlockPos(9, 4, 5), Direction.DOWN, Direction.Axis.X);
        BlockPos consumerPulley = pulley(helper, axle, Direction.EAST);
        BlockPos grinder = new BlockPos(15, 2, 8);
        buildGrinder(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, sourcePulley);
            belt(helper, consumerPulley, grinderPulley(grinder));
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio() == 1.0,
                        "An axle touching a gearbox must pass motion");
                helper.assertTrue(helper.getBlockEntity(axle, AxleBlockEntity.class).getLoad() > 0,
                        "The axle coupled to a gearbox must turn");
                helper.succeed();
            });
        });
    }

    public static void noFlowWithoutConsumer(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos axle = placeAxle(helper, new BlockPos(9, 4, 5), Direction.DOWN, Direction.Axis.X);
        BlockPos sourcePulley = pulley(helper, axle, Direction.WEST);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, sourcePulley);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                Belt belt = new Belt(helper.absolutePos(STEAM_PULLEY), helper.absolutePos(sourcePulley));
                helper.assertTrue(helper.getBlockEntity(axle, AxleBlockEntity.class).getLoad() == 0,
                        "An axle without a consumer must stay still");
                helper.assertTrue(MotionGroups.beltFlow(helper.getLevel(), belt) == 0,
                        "The belt driving an axle without a consumer must not scroll");
                helper.succeed();
            });
        });
    }

    public static void turningTogglesAxisAndRefusesWithPulley(GameTestHelper helper) {
        BlockPos axle = placeAxle(helper, new BlockPos(9, 4, 5), Direction.DOWN, Direction.Axis.Z);
        BlockPos pulley = pulley(helper, axle, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            ServerLevel level = helper.getLevel();
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            BlockPos absoluteAxle = helper.absolutePos(axle);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absoluteAxle), Direction.UP, absoluteAxle, false);
            // First remove the pulley so the free axle can turn.
            helper.destroyBlock(pulley);
            BlockState initial = level.getBlockState(absoluteAxle);
            helper.assertTrue(initial.getValue(AxleBlock.AXIS) == Direction.Axis.Z, "A floor axle placed along Z must start on Z");
            InteractionResult first = initial.useWithoutItem(level, player, hit);
            helper.assertTrue(first.consumesAction(), "Turing an axle with an empty hand must succeed");
            BlockState turned = level.getBlockState(absoluteAxle);
            helper.assertTrue(turned.getValue(AxleBlock.AXIS) == Direction.Axis.X,
                    "Turning the axle must switch it from Z to X, got " + turned.getValue(AxleBlock.AXIS));
            helper.assertTrue(Belts.get(level).isRelay(absoluteAxle),
                    "The turned axle must stay in the saved relay topology");
            int mask = Belts.get(level).relays().get(absoluteAxle);
            helper.assertTrue((mask & (1 << Direction.WEST.get3DDataValue())) != 0
                            && (mask & (1 << Direction.EAST.get3DDataValue())) != 0,
                    "The saved open faces must follow the turned axis X");
            turned.useWithoutItem(level, player, hit);
            BlockState back = level.getBlockState(absoluteAxle);
            helper.assertTrue(back.getValue(AxleBlock.AXIS) == Direction.Axis.Z,
                    "Turning again must switch the axle back to Z");
            BlockPos attached = pulley(helper, axle, Direction.NORTH);
            InteractionResult refused = back.useWithoutItem(level, player, hit);
            helper.assertTrue(refused.consumesAction(), "Trying to turn an axle with a pulley must still consume the click");
            helper.assertTrue(level.getBlockState(absoluteAxle).getValue(AxleBlock.AXIS) == Direction.Axis.Z,
                    "An axle with an attached pulley must not turn");
            helper.assertTrue(helper.getBlockState(attached).getBlock() instanceof PulleyBlock,
                    "The pulley must stay attached when turning is refused");
            helper.succeed();
        });
    }

    public static void pulleyOnlyAtEndsAndOnePerEnd(GameTestHelper helper) {
        BlockPos axle = placeAxle(helper, new BlockPos(9, 4, 5), Direction.DOWN, Direction.Axis.Z);
        helper.runAfterDelay(2, () -> {
            InteractionResult side = placeOnFace(helper, ItemRegistry.PULLEY.get(), axle, Direction.UP);
            helper.assertTrue(!side.consumesAction(), "A pulley must not place on the side of an axle, got " + side);
            InteractionResult end = placeOnFace(helper, ItemRegistry.PULLEY.get(), axle, Direction.NORTH);
            helper.assertTrue(end.consumesAction(), "A pulley must place on the end of an axle, got " + end);
            BlockPos front = axle.north();
            helper.assertTrue(helper.getBlockState(front).getBlock() instanceof PulleyBlock,
                    "The pulley must be on the axle end");
            InteractionResult stacked = placeOnFace(helper, ItemRegistry.PULLEY.get(), front, Direction.NORTH);
            helper.assertTrue(!stacked.consumesAction(), "A second pulley must not stack behind a pulley on an axle, got " + stacked);
            helper.assertTrue(helper.getBlockState(front.north()).isAir(),
                    "No second pulley block may be placed behind the axle pulley");
            helper.succeed();
        });
    }

    public static void beltBetweenPulleysOfSameAxleRefused(GameTestHelper helper) {
        BlockPos axle = placeAxle(helper, new BlockPos(9, 4, 5), Direction.DOWN, Direction.Axis.Z);
        BlockPos north = pulley(helper, axle, Direction.NORTH);
        BlockPos south = pulley(helper, axle, Direction.SOUTH);
        helper.runAfterDelay(2, () -> {
            BeltRules.Rejection rejection = BeltRules.validate(helper.getLevel(), helper.absolutePos(north), helper.absolutePos(south));
            helper.assertTrue(rejection == BeltRules.Rejection.INVALID_TARGET,
                    "A belt between two pulleys of the same axle must be refused, got " + rejection);
            helper.assertTrue(Belts.get(helper.getLevel()).count(helper.absolutePos(north)) == 0,
                    "No belt may be added between the two pulleys of one axle");
            helper.succeed();
        });
    }

    public static void breakingSupportDropsAxlePulleysAndBeltsOnce(GameTestHelper helper) {
        BlockPos support = new BlockPos(9, 3, 5);
        BlockPos axle = placeAxle(helper, new BlockPos(9, 4, 5), Direction.DOWN, Direction.Axis.X);
        BlockPos westPulley = pulley(helper, axle, Direction.WEST);
        BlockPos eastPulley = pulley(helper, axle, Direction.EAST);
        BlockPos westGearbox = new BlockPos(4, 4, 5);
        BlockPos eastGearbox = new BlockPos(14, 4, 5);
        helper.setBlock(westGearbox, BlockRegistry.GEARBOX.get());
        helper.setBlock(eastGearbox, BlockRegistry.GEARBOX.get());
        BlockPos westPartner = pulley(helper, westGearbox, Direction.EAST);
        BlockPos eastPartner = pulley(helper, eastGearbox, Direction.WEST);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, westPartner, westPulley);
            belt(helper, eastPulley, eastPartner);
            helper.destroyBlock(support);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(helper.getBlockState(axle).isAir(), "The axle must drop when its support is gone");
                helper.assertTrue(helper.getBlockState(westPulley).isAir() && helper.getBlockState(eastPulley).isAir(),
                        "Both pulleys on the axle must drop with it");
                helper.assertTrue(droppedCount(helper, ItemRegistry.AXLE.get()) == 1,
                        "The axle must drop exactly once, got " + droppedCount(helper, ItemRegistry.AXLE.get()));
                helper.assertTrue(droppedCount(helper, ItemRegistry.PULLEY.get()) == 2,
                        "Both axle pulleys must drop exactly once, got " + droppedCount(helper, ItemRegistry.PULLEY.get()));
                helper.assertTrue(droppedCount(helper, ItemRegistry.DRIVE_BELT.get()) == 2,
                        "Both belts must drop exactly once, got " + droppedCount(helper, ItemRegistry.DRIVE_BELT.get()));
                helper.succeed();
            });
        });
    }

    public static void saveLoadKeepsRelaysAndOldGearboxSavesLoad(GameTestHelper helper) {
        BlockPos gearbox1 = new BlockPos(8, 4, 5);
        BlockPos gearbox2 = new BlockPos(8, 5, 5);
        helper.setBlock(gearbox1, BlockRegistry.GEARBOX.get());
        helper.setBlock(gearbox2, BlockRegistry.GEARBOX.get());
        BlockPos axle = placeAxle(helper, new BlockPos(9, 4, 5), Direction.DOWN, Direction.Axis.X);
        helper.runAfterDelay(2, () -> {
            Belts belts = Belts.get(helper.getLevel());
            Tag encoded = Belts.CODEC.encodeStart(NbtOps.INSTANCE, belts).getOrThrow();
            Belts loaded = Belts.CODEC.parse(NbtOps.INSTANCE, encoded).getOrThrow();
            BlockPos absGearbox1 = helper.absolutePos(gearbox1);
            BlockPos absGearbox2 = helper.absolutePos(gearbox2);
            BlockPos absAxle = helper.absolutePos(axle);
            helper.assertTrue(loaded.isGearbox(absGearbox1), "A gearbox must survive saving and loading");
            helper.assertTrue(loaded.isRelay(absAxle), "An axle must survive saving and loading");
            helper.assertTrue(loaded.gearboxRelay(absGearbox2, 256).contains(absGearbox1),
                    "A gearbox relay must survive saving and loading");

            CompoundTag oldSave = ((CompoundTag) encoded).copy();
            oldSave.remove("relays");
            Tag oldTag = oldSave;
            Belts oldLoaded = Belts.CODEC.parse(NbtOps.INSTANCE, oldTag).getOrThrow();
            helper.assertTrue(oldLoaded.isGearbox(absGearbox1) && oldLoaded.isGearbox(absGearbox2),
                    "An old save with only gearboxes must still load its gearboxes");
            helper.assertTrue(oldLoaded.gearboxRelay(absGearbox1, 256).contains(absGearbox2),
                    "An old save must still rebuild the gearbox relay");
            helper.succeed();
        });
    }

    private static InteractionResult placeOnFace(GameTestHelper helper, Item item, BlockPos host, Direction face) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos absoluteHost = helper.absolutePos(host);
        Vec3 hitVec = Vec3.atCenterOf(absoluteHost)
                .add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        BlockHitResult hit = new BlockHitResult(hitVec, face, absoluteHost, false);
        BlockState hostState = level.getBlockState(absoluteHost);
        InteractionResult blockResult = hostState.useItemOn(stack, level, player, InteractionHand.MAIN_HAND, hit);
        if (blockResult.consumesAction()) {
            return blockResult;
        }
        if (blockResult == InteractionResult.TRY_WITH_EMPTY_HAND) {
            InteractionResult emptyResult = hostState.useWithoutItem(level, player, hit);
            if (emptyResult.consumesAction()) {
                return emptyResult;
            }
        }
        return stack.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, hit));
    }

    private static int droppedCount(GameTestHelper helper, Item item) {
        AABB box = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(BlockPos.ZERO)),
                Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(24, 12, 24))));
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box,
                        entity -> entity.getItem().is(item))
                .stream()
                .mapToInt(entity -> entity.getItem().getCount())
                .sum();
    }
}
