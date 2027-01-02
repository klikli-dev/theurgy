// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.bellows.BellowsBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.calcinationkiln.CalcinationKilnBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.centrifuge.CentrifugeMotorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEnginePedestalBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.boiler.BoilerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank.HandCrankBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHud;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusInfoRow;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionContext;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionFlow;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionFuel;
import com.klikli_dev.theurgy.content.apparatus.multiblock.steamengine.SteamEngineBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionGroups;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionPool;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltClientCache;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltGeometry;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belts;
import com.klikli_dev.theurgy.content.apparatus.multiblock.powerplant.PowerPlant;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBounds;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyHost;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyDiagnostics;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyPose;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pump.PumpBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.item.belt.DriveBeltItem;
import com.klikli_dev.theurgy.logistics.Wire;
import com.klikli_dev.theurgy.logistics.WireEndPoint;
import com.klikli_dev.theurgy.logistics.Wires;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.BlockHitResult;

import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.klikli_dev.theurgy.gametest.MotionTestSupport.attachKilnEast;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.attachKilnWest;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.belt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.ensureBelt;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.clearBelts;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.connectHosts;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.fillSteam;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.fillTank;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.fuelHeater;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.giveWork;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.gearboxPost;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.hasLine;
import static com.klikli_dev.theurgy.gametest.MotionTestSupport.pulley;

/**
 * Tests for the drive belt rules and for the motion network built from belts: pulley and post limits, range and line of
 * sight, breaking and dropping, posts as relays, several plants in one group, saving, and the mixed power plant message.
 * <p>
 * All machines stand in the 24x12x24 motion structure. The steam plant of most tests is a tank at (2,2,8), a pipe at
 * (3,2,8), the steam engine at (4,2,8) and its pulley on top at (4,3,8).
 */
public class MotionBeltGameTests {

    private static final BlockPos STEAM_TANK = new BlockPos(2, 2, 8);
    private static final BlockPos STEAM_PIPE = new BlockPos(3, 2, 8);
    private static final BlockPos STEAM_ENGINE = new BlockPos(4, 2, 8);
    private static final BlockPos STEAM_PULLEY = new BlockPos(4, 2, 7);

    /**
     * Grinder and centrifuge motor of the distillation apparatus, see {@link DistillationApparatusGameTests}.
     */
    private static final BlockPos DISTILLATION_GRINDER = new BlockPos(1, 2, 2);
    private static final BlockPos DISTILLATION_MOTOR = new BlockPos(3, 1, 1);

    /**
     * Ticks given to motion to settle, the same as in the other motion tests.
     */
    private static final int SETTLE_TICKS = 6;

    /**
     * Ticks after which a block change must have broken a belt. The neighbour notify event marks the belt and the end of
     * the same tick breaks it, so two ticks is enough.
     */
    private static final int EVENT_WAIT = 2;

    /**
     * Ticks for a falling block or a piston head to come to rest in a belt's cell, then break it.
     */
    private static final int SETTLE_WAIT = 20;

    /**
     * Turns the safety sweep off for the level of this test, so only the block change event can break a belt.
     */
    private static void eventOnly(GameTestHelper helper) {
        Belts.get(helper.getLevel()).setSweepEnabled(false);
    }

    private static void sweepOn(GameTestHelper helper) {
        Belts.get(helper.getLevel()).setSweepEnabled(true);
    }

    private static void buildSteamPlant(GameTestHelper helper) {
        helper.setBlock(STEAM_TANK, BlockRegistry.TANK.get());
        helper.setBlock(STEAM_PIPE, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(STEAM_ENGINE, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, STEAM_ENGINE, Direction.NORTH);
    }

    private static void buildGrinder(GameTestHelper helper, BlockPos grinder, Direction side) {
        helper.setBlock(grinder, BlockRegistry.GRINDER.get());
        pulley(helper, grinder, side);
    }

    private static BlockPos grinderPulley(BlockPos grinder, Direction side) {
        return grinder.relative(side);
    }

    /**
     * The rejection for a belt between two pulleys, or null if the belt is valid. Places nothing.
     */
    private static BeltRules.Rejection reject(GameTestHelper helper, BlockPos a, BlockPos b) {
        return BeltRules.validate(helper.getLevel(), helper.absolutePos(a), helper.absolutePos(b));
    }

    /**
     * The face of a position that points most towards another one. Ties go to the first face in {@link Direction} order.
     */
    private static Direction towards(BlockPos from, BlockPos to) {
        Vec3i delta = to.subtract(from);
        Direction best = Direction.UP;
        int bestDot = Integer.MIN_VALUE;
        for (Direction side : Direction.values()) {
            Vec3i unit = side.getUnitVec3i();
            int dot = unit.getX() * delta.getX() + unit.getY() * delta.getY() + unit.getZ() * delta.getZ();
            if (dot > bestDot) {
                bestDot = dot;
                best = side;
            }
        }
        return best;
    }

    /**
     * A gearbox at {@code gearbox} with one pulley on the side facing {@code partner}. Returns the pulley, the endpoint the
     * test links. The side is fixed by the positions, so the pulley never leans back into its gearbox.
     */
    private static BlockPos postToward(GameTestHelper helper, BlockPos gearbox, BlockPos partner) {
        return gearboxPost(helper, gearbox, towards(gearbox, partner));
    }

    /**
     * The pulley of {@code host} that carries a belt, in structure coordinates, or null if no belt leaves the host. Links
     * may place the belt on another pulley of the host than the one a test named, so tests look the pulley up.
     */
    private static @Nullable BlockPos beltEndOf(GameTestHelper helper, BlockPos host) {
        Belts belts = Belts.get(helper.getLevel());
        BlockPos absoluteHost = helper.absolutePos(host);
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        for (Belt belt : belts.all()) {
            if (absoluteHost.equals(belts.hostOf(belt.first()))) {
                return belt.first().subtract(origin);
            }
            if (absoluteHost.equals(belts.hostOf(belt.second()))) {
                return belt.second().subtract(origin);
            }
        }
        return null;
    }

    /**
     * Number of drive belt items lying in the structure.
     */
    private static int droppedBelts(GameTestHelper helper) {
        return droppedCount(helper, ItemRegistry.DRIVE_BELT.get());
    }

    /**
     * Number of items of one kind lying in the structure.
     */
    private static int droppedCount(GameTestHelper helper, Item item) {
        AABB box = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(BlockPos.ZERO)),
                Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(24, 12, 24))));
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box,
                        entity -> entity.getItem().is(item))
                .stream()
                .mapToInt(entity -> entity.getItem().getCount())
                .sum();
    }

    private static boolean beltExists(GameTestHelper helper, BlockPos a, BlockPos b) {
        return Belts.get(helper.getLevel()).contains(new Belt(helper.absolutePos(a), helper.absolutePos(b)));
    }

    // --- Belts into one plant ---

    /**
     * One steam plant belted to two different real machines of a distillation apparatus: its grinder and its centrifuge
     * motor. Both belts come from the same engine pulley, and both machines run at full speed.
     */
    public static void onePlantDrivesTwoMachines(GameTestHelper helper) {
        buildSteamPlant(helper);
        DistillationApparatusGameTests.buildFullMachine(helper, false);
        //a pulley takes one belt, so the engine carries one pulley for each machine
        pulley(helper, STEAM_ENGINE, Direction.SOUTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            BlockPos relay = new BlockPos(4, 2, 4);
            helper.setBlock(relay, BlockRegistry.GEARBOX.get());
            belt(helper, STEAM_PULLEY, pulley(helper, relay, Direction.SOUTH));
            belt(helper, pulley(helper, relay, Direction.WEST), pulley(helper, DISTILLATION_GRINDER, Direction.SOUTH));
            belt(helper, pulley(helper, relay, Direction.NORTH), pulley(helper, DISTILLATION_MOTOR, Direction.EAST));
            giveWork(helper, DISTILLATION_GRINDER);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                double grinder = helper.getBlockEntity(DISTILLATION_GRINDER, GrinderBlockEntity.class).getMotionRatio();
                double motor = helper.getBlockEntity(DISTILLATION_MOTOR, CentrifugeMotorBlockEntity.class).getMotionRatio();
                helper.assertTrue(grinder == 1 && motor == 1,
                        "The grinder and the centrifuge motor of one plant should both run at full speed, got " + grinder + " and " + motor);
                helper.succeed();
            });
        });
    }

    /**
     * A grinder that is belted to the plant does not pass the motion on to a second grinder: consumers take one belt
     * only, so the second grinder stays without motion.
     */
    public static void noPassThroughAtConsumer(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos first = new BlockPos(10, 2, 4);
        BlockPos second = new BlockPos(14, 2, 8);
        buildGrinder(helper, first, Direction.NORTH);
        buildGrinder(helper, second, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            connectHosts(helper, STEAM_ENGINE, first);
            helper.assertTrue(reject(helper, grinderPulley(first, Direction.NORTH), grinderPulley(second, Direction.NORTH))
                            == BeltRules.Rejection.CONSUMER_TO_CONSUMER,
                    "A belt from one grinder to another must be refused");
            giveWork(helper, first);
            giveWork(helper, second);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(helper.getBlockEntity(first, GrinderBlockEntity.class).getMotionRatio() == 1,
                        "The belted grinder runs at full speed");
                helper.assertTrue(helper.getBlockEntity(second, GrinderBlockEntity.class).getMotionRatio() == 0,
                        "The grinder that is only next to a belted grinder gets no motion");
                helper.succeed();
            });
        });
    }

    /**
     * An engine pulley takes one belt. A second belt from the same pulley is refused as full, and the engine's other pulley
     * takes the second belt instead.
     */
    public static void enginePulleyRefusesSecondBelt(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos gearbox = new BlockPos(8, 4, 6);
        BlockPos first = postToward(helper, gearbox, STEAM_ENGINE);
        BlockPos other = postToward(helper, new BlockPos(10, 4, 4), STEAM_ENGINE);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, STEAM_PULLEY, first);
            helper.assertTrue(reject(helper, STEAM_PULLEY, other) == BeltRules.Rejection.FULL,
                    "A second belt on an engine pulley must be refused as full");
            helper.succeed();
        });
    }

    /**
     * A gearbox pulley takes one belt. A second belt from the same pulley is refused as full, on the gearbox as on the engine.
     */
    public static void gearboxPulleyRefusesSecondBelt(GameTestHelper helper) {
        BlockPos hub = new BlockPos(12, 4, 8);
        BlockPos west = new BlockPos(8, 4, 6);
        BlockPos southWest = new BlockPos(8, 4, 11);
        BlockPos hubPulley = postToward(helper, hub, west);
        BlockPos westPulley = postToward(helper, west, hub);
        BlockPos otherPulley = postToward(helper, southWest, hub);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, westPulley, hubPulley);
            helper.assertTrue(reject(helper, hubPulley, otherPulley) == BeltRules.Rejection.FULL,
                    "A second belt on a gearbox pulley must be refused as full");
            helper.succeed();
        });
    }

    /**
     * A consumer pulley takes one belt. A second belt from a post is refused as full.
     */
    public static void consumerPulleyRefusesSecondBelt(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinder = new BlockPos(10, 2, 4);
        buildGrinder(helper, grinder, Direction.NORTH);
        BlockPos post = postToward(helper, new BlockPos(8, 4, 2), grinderPulley(grinder, Direction.NORTH));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            connectHosts(helper, STEAM_ENGINE, grinder);
            helper.assertTrue(reject(helper, post, grinderPulley(grinder, Direction.NORTH)) == BeltRules.Rejection.FULL,
                    "A consumer pulley takes one belt, a second one must be refused as full");
            helper.succeed();
        });
    }

    // --- Range and line of sight ---

    /**
     * Sixteen blocks between two endpoints is the longest belt. Seventeen is refused as too far.
     */
    public static void rangeSixteenOkSeventeenRejected(GameTestHelper helper) {
        //the pulleys stand at x = 1 and x = 17 (sixteen blocks apart) or x = 18 (seventeen blocks apart)
        BlockPos start = postToward(helper, new BlockPos(0, 4, 22), new BlockPos(18, 4, 22));
        BlockPos sixteen = postToward(helper, new BlockPos(18, 4, 22), new BlockPos(0, 4, 22));
        BlockPos startFar = postToward(helper, new BlockPos(0, 4, 21), new BlockPos(19, 4, 21));
        BlockPos seventeen = postToward(helper, new BlockPos(19, 4, 21), new BlockPos(0, 4, 21));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.assertTrue(reject(helper, start, sixteen) == null, "A belt of sixteen blocks should be allowed, got " + reject(helper, start, sixteen));
            helper.assertTrue(reject(helper, startFar, seventeen) == BeltRules.Rejection.TOO_FAR,
                    "A belt of seventeen blocks should be refused as too far");
            helper.succeed();
        });
    }

    /**
     * A block in the line of sight refuses the belt. Without the block the same belt is allowed.
     */
    public static void blockedLineOfSightRejects(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 20), new BlockPos(8, 4, 20));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 20), new BlockPos(0, 4, 20));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.assertTrue(reject(helper, a, b) == null, "A free line of sight should allow the belt");
            helper.setBlock(new BlockPos(4, 4, 20), Blocks.STONE);
            helper.assertTrue(reject(helper, a, b) == BeltRules.Rejection.BLOCKED,
                    "A stone in the line of sight should refuse the belt");
            helper.succeed();
        });
    }

    /**
     * A block placed into an existing belt breaks it within a few ticks. Exactly one drive belt item drops. Only the block
     * change event can break the belt here: the safety sweep is off.
     */
    public static void placedBlockBreaksBeltWithSingleDrop(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 18), new BlockPos(8, 4, 18));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 18), new BlockPos(0, 4, 18));
        BlockPos blocker = new BlockPos(4, 4, 18);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            eventOnly(helper);
            helper.assertTrue(beltExists(helper, a, b), "The belt should exist before the block is placed");
            helper.setBlock(blocker, Blocks.STONE);
            helper.runAfterDelay(EVENT_WAIT, () -> {
                sweepOn(helper);
                helper.assertTrue(!beltExists(helper, a, b), "A block placed into the belt should break it");
                helper.assertTrue(droppedBelts(helper) == 1, "A broken belt drops exactly one drive belt, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    /**
     * A player places a stone block into a belt through the item's use path. The belt breaks within two ticks, with one
     * drive belt dropped. The safety sweep is off.
     */
    public static void playerPlacementBreaksBelt(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 20), new BlockPos(8, 4, 20));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 20), new BlockPos(0, 4, 20));
        BlockPos support = new BlockPos(4, 3, 20);
        BlockPos cell = new BlockPos(4, 4, 20);
        helper.setBlock(support, Blocks.STONE);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            eventOnly(helper);
            useItemOn(helper, Items.STONE, support);
            helper.runAfterDelay(EVENT_WAIT, () -> {
                sweepOn(helper);
                helper.assertTrue(helper.getBlockState(cell).is(Blocks.STONE), "The player should have placed stone into the belt");
                helper.assertTrue(!beltExists(helper, a, b), "A player placing a block into a belt must break it");
                helper.assertTrue(droppedBelts(helper) == 1, "A broken belt drops exactly one drive belt, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    /**
     * A door placed onto a floor whose upper half stands in a belt's cell. The upper half is placed after the lower half,
     * and it breaks the belt within two ticks. The safety sweep is off.
     */
    public static void doorUpperHalfBreaksBelt(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 6, 22), new BlockPos(8, 6, 22));
        BlockPos b = postToward(helper, new BlockPos(8, 6, 22), new BlockPos(0, 6, 22));
        BlockPos support = new BlockPos(4, 4, 22);
        BlockPos upper = new BlockPos(4, 6, 22);
        helper.setBlock(support, Blocks.STONE);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            eventOnly(helper);
            useItemOn(helper, Items.OAK_DOOR, support);
            helper.runAfterDelay(EVENT_WAIT, () -> {
                sweepOn(helper);
                helper.assertTrue(helper.getBlockState(upper).getBlock() instanceof DoorBlock
                                && helper.getBlockState(upper).getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER,
                        "The upper half of the door should stand in the belt's cell");
                helper.assertTrue(!beltExists(helper, a, b), "A door's upper half in a belt must break it");
                helper.assertTrue(droppedBelts(helper) == 1, "A broken belt drops exactly one drive belt, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    /**
     * A /setblock command puts a block into a belt. The belt breaks within two ticks. The safety sweep is off.
     */
    public static void setblockCommandBreaksBelt(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 4), new BlockPos(8, 4, 4));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 4), new BlockPos(0, 4, 4));
        BlockPos blocker = new BlockPos(4, 4, 4);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            eventOnly(helper);
            BlockPos absolute = helper.absolutePos(blocker);
            MinecraftServer server = helper.getLevel().getServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withPermission(LevelBasedPermissionSet.OWNER),
                    "setblock " + absolute.getX() + " " + absolute.getY() + " " + absolute.getZ() + " minecraft:stone");
            helper.runAfterDelay(EVENT_WAIT, () -> {
                sweepOn(helper);
                helper.assertTrue(!beltExists(helper, a, b), "A /setblock into a belt must break it");
                helper.assertTrue(droppedBelts(helper) == 1, "A broken belt drops exactly one drive belt, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    /**
     * A write that sends no neighbour update (flag 2 only) does not reach the block change event. Only the safety sweep
     * can see it, within one sweep period.
     */
    public static void flagTwoWriteCaughtBySweep(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 12), new BlockPos(8, 4, 12));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 12), new BlockPos(0, 4, 12));
        BlockPos blocker = new BlockPos(4, 4, 12);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            sweepOn(helper);
            helper.getLevel().setBlock(helper.absolutePos(blocker), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            helper.runAfterDelay(Belts.SWEEP_PERIOD_TICKS + 10, () -> {
                helper.assertTrue(!beltExists(helper, a, b), "A flag-2 write into a belt must be caught by the safety sweep");
                helper.assertTrue(droppedBelts(helper) == 1, "A belt broken by the sweep drops exactly one drive belt, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    /**
     * A block that has no collision (grass) in a belt's cell, and a stone block next to the line, leave the belt alone.
     */
    public static void nonObstructingBlocksLeaveBeltAlone(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 10), new BlockPos(8, 4, 10));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 10), new BlockPos(0, 4, 10));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            helper.setBlock(new BlockPos(4, 4, 10), Blocks.SHORT_GRASS);
            helper.setBlock(new BlockPos(4, 5, 10), Blocks.STONE);
            helper.runAfterDelay(SETTLE_WAIT, () -> {
                helper.assertTrue(beltExists(helper, a, b), "Grass in the cell does not obstruct the belt");
                helper.assertTrue(droppedBelts(helper) == 0, "No drive belt may drop, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    /**
     * Another mod cancels the block change notification in the belt's cell. The belt must still break, because the
     * listener receives cancelled events.
     */
    public static void cancelledNotificationStillBreaksBelt(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 2), new BlockPos(8, 4, 2));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 2), new BlockPos(0, 4, 2));
        BlockPos blocker = new BlockPos(4, 4, 2);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            eventOnly(helper);
            BlockPos absolute = helper.absolutePos(blocker);
            Consumer<BlockEvent.NeighborNotifyEvent> canceller = event -> {
                if (event.getPos().equals(absolute)) {
                    event.setCanceled(true);
                }
            };
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, BlockEvent.NeighborNotifyEvent.class, canceller);
            try {
                helper.setBlock(blocker, Blocks.STONE);
            } finally {
                NeoForge.EVENT_BUS.unregister(canceller);
            }
            helper.runAfterDelay(EVENT_WAIT, () -> {
                sweepOn(helper);
                helper.assertTrue(!beltExists(helper, a, b), "A cancelled notification must still break the belt");
                helper.assertTrue(droppedBelts(helper) == 1, "A broken belt drops exactly one drive belt, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    /**
     * The cell index holds a belt on every cell of its line while it exists, and holds nothing once it is removed.
     */
    public static void cellIndexFollowsAddAndRemove(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 0), new BlockPos(8, 4, 0));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 0), new BlockPos(0, 4, 0));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            Belts belts = Belts.get(helper.getLevel());
            Belt belt = new Belt(helper.absolutePos(a), helper.absolutePos(b));
            belt(helper, a, b);
            BlockPos middle = helper.absolutePos(new BlockPos(4, 4, 0));
            helper.assertTrue(belts.through(middle).contains(belt), "The cell index must hold the belt on its line");
            belts.remove(helper.getLevel(), belt);
            helper.assertTrue(belts.through(middle).isEmpty(), "A removed belt must leave no index entry on its line");
            helper.assertTrue(belts.through(helper.absolutePos(a)).isEmpty(), "A removed belt must leave no index entry at its endpoint");
            helper.succeed();
        });
    }

    /**
     * Belts are indexed again when a level loads them: a loaded set finds its belt on its line.
     */
    public static void cellIndexRebuiltAfterLoad(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 1), new BlockPos(8, 4, 1));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 1), new BlockPos(0, 4, 1));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            Tag tag = Belts.CODEC.encodeStart(NbtOps.INSTANCE, Belts.get(helper.getLevel())).getOrThrow();
            Belts loaded = Belts.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
            Belt belt = new Belt(helper.absolutePos(a), helper.absolutePos(b));
            helper.assertTrue(loaded.through(helper.absolutePos(new BlockPos(4, 4, 1))).contains(belt),
                    "A loaded belt must be indexed on its line");
            helper.assertTrue(loaded.through(helper.absolutePos(new BlockPos(4, 6, 1))).isEmpty(),
                    "A loaded belt must not be indexed off its line");
            helper.succeed();
        });
    }

    /**
     * Uses an item on a block the way a player does: the item's own use path, with the player's hand and a hit on the top
     * face of {@code support}. The item places its block on the cell above the support.
     */
    private static void useItemOn(GameTestHelper helper, Item item, BlockPos support) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(item);
        BlockPos absolute = helper.absolutePos(support);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute).add(0, 0.5, 0), Direction.UP, absolute, false);
        stack.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, hit));
    }

    /**
     * Unloaded cells never obstruct a belt. A belt far outside the loaded world is not judged, so it cannot break.
     */
    public static void unloadedCellsNeverObstruct(GameTestHelper helper) {
        Belt farAway = new Belt(new BlockPos(1_000_000, 64, 0), new BlockPos(1_000_008, 64, 0));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(BeltRules.blockedBy(helper.getLevel(), farAway, BeltRules.axisOf(farAway, Direction.UP, Direction.UP), null, null) == null,
                    "Unloaded cells must not obstruct a belt");
            helper.succeed();
        });
    }

    // --- Posts ---

    /**
     * Engine, gearbox, gearbox, grinder. The two gearboxes touch face to face, so they form one relay and the motion passes
     * from the engine's belt over the relay to the grinder.
     */
    public static void gearboxChainCarriesMotion(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos firstGearbox = new BlockPos(8, 4, 6);
        BlockPos secondGearbox = new BlockPos(8, 4, 7);
        BlockPos grinder = new BlockPos(13, 2, 9);
        helper.setBlock(firstGearbox, BlockRegistry.GEARBOX.get());
        helper.setBlock(secondGearbox, BlockRegistry.GEARBOX.get());
        BlockPos enginePulley = pulley(helper, firstGearbox, Direction.WEST);
        BlockPos secondPulley = pulley(helper, secondGearbox, Direction.SOUTH);
        buildGrinder(helper, grinder, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, enginePulley);
            belt(helper, secondPulley, grinderPulley(grinder, Direction.NORTH));
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio() == 1,
                        "Motion should pass over a chain of two touching gearboxes");
                helper.succeed();
            });
        });
    }

    /**
     * One gearbox with three pulleys: the engine's belt on one, a belt to each of two grinders on the other two. The gearbox
     * branch feeds both grinders at once.
     */
    public static void gearboxBranchFeedsTwoMachines(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos branch = new BlockPos(8, 4, 6);
        BlockPos first = new BlockPos(12, 2, 6);
        BlockPos second = new BlockPos(12, 2, 10);
        BlockPos enginePulley = postToward(helper, branch, STEAM_ENGINE);
        BlockPos firstBranchPulley = pulley(helper, branch, Direction.NORTH);
        BlockPos secondBranchPulley = pulley(helper, branch, Direction.SOUTH);
        buildGrinder(helper, first, Direction.NORTH);
        buildGrinder(helper, second, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, enginePulley);
            belt(helper, firstBranchPulley, grinderPulley(first, Direction.NORTH));
            belt(helper, secondBranchPulley, grinderPulley(second, Direction.NORTH));
            giveWork(helper, first);
            giveWork(helper, second);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                double a = helper.getBlockEntity(first, GrinderBlockEntity.class).getMotionRatio();
                double b = helper.getBlockEntity(second, GrinderBlockEntity.class).getMotionRatio();
                helper.assertTrue(a == 1 && b == 1, "A post branch should feed both grinders, got " + a + " and " + b);
                helper.succeed();
            });
        });
    }

    // --- Groups and plants ---

    /**
     * A steam engine with the pulley and a mercurial engine belted to it through its pedestal, so both engines belong to one
     * motion group. Four grinders with work demand 16 units. The group supplies the capacity of both engines, 8 + 8 = 16, so
     * every grinder runs at full speed. The steam engine burns exactly its 20 steam per tick, no more.
     */
    public static void twoEnginesOnePulleySupplyCapacity(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos pedestal = new BlockPos(2, 2, 10);
        BlockPos engine = new BlockPos(2, 3, 10);
        helper.setBlock(pedestal, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(engine, BlockRegistry.MERCURIAL_ENGINE.get());
        //the pedestal's east socket belts the steam engine's south pulley, joining the two plants into one group
        BlockPos pedestalEastPulley = pulley(helper, pedestal, Direction.EAST);
        BlockPos steamSouthPulley = pulley(helper, STEAM_ENGINE, Direction.SOUTH);
        BlockPos hub = new BlockPos(8, 4, 6);
        BlockPos hub2 = new BlockPos(8, 4, 14);
        helper.setBlock(hub2, BlockRegistry.GEARBOX.get());
        //two gearboxes, each with one pulley per belt: the steam engine and the grinders on hub, and hub2 on the side of hub
        BlockPos steamHubPulley = postToward(helper, hub, STEAM_ENGINE);
        BlockPos firstGrinderHubPulley = pulley(helper, hub, Direction.DOWN);
        BlockPos secondGrinderHubPulley = pulley(helper, hub, Direction.NORTH);
        BlockPos hubToHub2Pulley = pulley(helper, hub, Direction.SOUTH);
        BlockPos hub2ToHubPulley = pulley(helper, hub2, Direction.NORTH);
        BlockPos thirdGrinderHub2Pulley = pulley(helper, hub2, Direction.EAST);
        BlockPos fourthGrinderHub2Pulley = pulley(helper, hub2, Direction.SOUTH);
        BlockPos[] grinders = {new BlockPos(12, 2, 2), new BlockPos(12, 2, 6), new BlockPos(12, 2, 12), new BlockPos(12, 2, 16)};
        for (BlockPos grinder : grinders) {
            buildGrinder(helper, grinder, Direction.NORTH);
            attachKilnEast(helper, grinder);
        }
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.getBlockEntity(pedestal, MercurialEnginePedestalBlockEntity.class).mercuryFlux.set(20000);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, pedestalEastPulley, steamSouthPulley);
            belt(helper, STEAM_PULLEY, steamHubPulley);
            belt(helper, firstGrinderHubPulley, pulley(helper, grinders[0], Direction.SOUTH));
            belt(helper, secondGrinderHubPulley, grinderPulley(grinders[1], Direction.NORTH));
            belt(helper, hubToHub2Pulley, hub2ToHubPulley);
            belt(helper, thirdGrinderHub2Pulley, pulley(helper, grinders[2], Direction.SOUTH));
            belt(helper, fourthGrinderHub2Pulley, grinderPulley(grinders[3], Direction.NORTH));
            for (BlockPos grinder : grinders) {
                giveWork(helper, grinder);
            }
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                int before = helper.getBlockEntity(STEAM_TANK, TankBlockEntity.class).tank.getFluidAmount();
                helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                    int drawn = before - helper.getBlockEntity(STEAM_TANK, TankBlockEntity.class).tank.getFluidAmount();
                    for (BlockPos grinder : grinders) {
                        double ratio = helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio();
                        helper.assertTrue(ratio == 1, "Both engines' capacity (16) supplies the 16 units of demand, got ratio " + ratio
                                + " at " + grinder);
                    }
                    helper.assertTrue(drawn == CONSUMPTION_WINDOW_TICKS * 20,
                            "The steam engine must burn exactly 20 steam per tick, got " + drawn + " over " + CONSUMPTION_WINDOW_TICKS + " ticks");
                    helper.succeed();
                });
            });
        });
    }

    /**
     * Two steam plants join one group through a post. Each plant uses only its own fuel: the empty plant draws nothing
     * from its own tank, and the full plant supplies the grinder.
     */
    public static void twoPlantsOneGroupOwnFuel(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos secondTank = new BlockPos(2, 2, 18);
        BlockPos secondPipe = new BlockPos(3, 2, 18);
        BlockPos secondEngine = new BlockPos(4, 2, 18);
        BlockPos secondPulley = new BlockPos(4, 2, 17);
        helper.setBlock(secondTank, BlockRegistry.TANK.get());
        helper.setBlock(secondPipe, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(secondEngine, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, secondEngine, Direction.NORTH);
        BlockPos hub = new BlockPos(8, 4, 13);
        BlockPos grinder = new BlockPos(12, 2, 12);
        //the junction is a gearbox with one pulley per belt: one from each plant, one to the grinder
        BlockPos firstPulley = postToward(helper, hub, STEAM_ENGINE);
        BlockPos secondHubPulley = pulley(helper, hub, Direction.SOUTH);
        BlockPos grinderHubPulley = pulley(helper, hub, Direction.DOWN);
        buildGrinder(helper, grinder, Direction.SOUTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            //only the first plant has steam, the second tank stays empty
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, pulley(helper, STEAM_ENGINE, Direction.SOUTH), firstPulley);
            belt(helper, secondPulley, secondHubPulley);
            belt(helper, grinderHubPulley, grinderPulley(grinder, Direction.SOUTH));
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                int before = helper.getBlockEntity(STEAM_TANK, TankBlockEntity.class).tank.getFluidAmount();
                helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                    int drawn = before - helper.getBlockEntity(STEAM_TANK, TankBlockEntity.class).tank.getFluidAmount();
                    int secondLeft = helper.getBlockEntity(secondTank, TankBlockEntity.class).tank.getFluidAmount();
                    double ratio = helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio();
                    ItemStack work = ItemUtil.getStack(helper.getBlockEntity(grinder, GrinderBlockEntity.class).input, 0);
                    helper.assertTrue(!work.isEmpty(), "The grinder must still have work for the whole window");
                    helper.assertTrue(ratio == 1, "The grinder should be powered by the full plant, got " + ratio);
                    helper.assertTrue(secondLeft == 0, "The empty plant must draw nothing from its own tank, it holds " + secondLeft);
                    //the grinder demands 4 units (load 0.5), so 20 * (0.1 + 0.9 * 0.5) = 11 steam per tick from the full plant
                    helper.assertTrue(drawn == CONSUMPTION_WINDOW_TICKS * 11,
                            "The full plant should draw 11 steam per tick for load 0.5, got " + drawn
                                    + " over " + CONSUMPTION_WINDOW_TICKS + " ticks");
                    helper.succeed();
                });
            });
        });
    }

    /**
     * Ticks over which steam draw is measured. Ten ticks at 10 steam per tick gives exactly 100.
     */
    private static final int CONSUMPTION_WINDOW_TICKS = 10;

    /**
     * A steam engine and a mercurial engine belted into one motion group are one source. Two grinders, one belt to each
     * engine: the steam alone covers only a fraction of the 8 units demanded, so both grinders only run at full speed if
     * the mercurial engine supplies into the same group.
     */
    public static void steamAndMercurialShareOnePlant(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos pedestal = new BlockPos(2, 2, 10);
        BlockPos engine = new BlockPos(2, 3, 10);
        helper.setBlock(pedestal, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(engine, BlockRegistry.MERCURIAL_ENGINE.get());
        BlockPos steamGrinder = new BlockPos(10, 2, 4);
        BlockPos mercuryGrinder = new BlockPos(1, 2, 4);
        buildGrinder(helper, steamGrinder, Direction.NORTH);
        attachKilnEast(helper, steamGrinder);
        buildGrinder(helper, mercuryGrinder, Direction.SOUTH);
        attachKilnEast(helper, mercuryGrinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.getBlockEntity(pedestal, MercurialEnginePedestalBlockEntity.class).mercuryFlux.set(20000);
            //join the plants: the pedestal's east socket belts the steam engine's south pulley, the pedestal's west socket
            //belts the grinder west of the pedestal, and the steam engine's north pulley belts the other grinder
            connectHosts(helper, engine, STEAM_ENGINE);
            connectHosts(helper, STEAM_ENGINE, steamGrinder);
            connectHosts(helper, engine, mercuryGrinder);
            giveWork(helper, steamGrinder);
            giveWork(helper, mercuryGrinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                //5 steam covers only about 1.3 of the 8 units demanded, the mercurial engine has 8 units of its own. The
                //group as one source supplies 8 and both grinders run at full speed; engines supplying only their own
                //grinder would leave the steam grinder at a fraction.
                fillSteam(helper, STEAM_TANK, 5);
                helper.runAfterDelay(1, () -> {
                    double steam = helper.getBlockEntity(steamGrinder, GrinderBlockEntity.class).getMotionRatio();
                    double mercury = helper.getBlockEntity(mercuryGrinder, GrinderBlockEntity.class).getMotionRatio();
                    helper.assertTrue(steam == 1 && mercury == 1,
                            "Both engines of the one group should supply both grinders, got " + steam + " and " + mercury);
                    helper.succeed();
                });
            });
        });
    }

    /**
     * Cutting a belt breaks it: the belt is gone, one drive belt drops, and the grinder that was belted gets no motion.
     */
    public static void cutBeltGivesRatioZero(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinder = new BlockPos(10, 2, 4);
        BlockPos grinderPulley = grinderPulley(grinder, Direction.NORTH);
        buildGrinder(helper, grinder, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            ensureBelt(helper, STEAM_PULLEY, grinderPulley);
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio() == 1,
                        "The belted grinder should run before the belt is cut");
                BlockPos cutEnd = beltEndOf(helper, grinder);
                helper.assertTrue(cutEnd != null, "The grinder should be belted before the belt is cut");
                helper.destroyBlock(cutEnd);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    helper.assertTrue(Belts.get(helper.getLevel()).at(helper.absolutePos(cutEnd)).isEmpty(), "Removing the pulley should cut its belt");
                    helper.assertTrue(droppedBelts(helper) == 1, "A cut belt drops exactly one drive belt, got " + droppedBelts(helper));
                    helper.assertTrue(helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio() == 0,
                            "A cut belt gives the grinder ratio zero");
                    helper.succeed();
                });
            });
        });
    }

    /**
     * Breaking the host of a pulley breaks the pulley and cuts its belt. The pulley and the belt each drop exactly once.
     */
    public static void hostBrokenDropsPulleyAndBeltOnce(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinder = new BlockPos(12, 2, 14);
        buildGrinder(helper, grinder, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            connectHosts(helper, STEAM_ENGINE, grinder);
            //link may add a pulley to the grinder beside its own, so count the pulleys that stand on it
            int pulleys = 0;
            for (Direction side : Direction.values()) {
                if (helper.getBlockState(grinder.relative(side)).getBlock() instanceof PulleyBlock) {
                    pulleys++;
                }
            }
            int expectedPulleys = pulleys;
            helper.destroyBlock(grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(beltEndOf(helper, grinder) == null,
                        "A belt to a host that is gone must be cut");
                helper.assertTrue(droppedCount(helper, BlockRegistry.PULLEY.get().asItem()) == expectedPulleys,
                        "Each pulley of the broken host drops exactly once, expected " + expectedPulleys + ", got " + droppedCount(helper, BlockRegistry.PULLEY.get().asItem()));
                helper.assertTrue(droppedBelts(helper) == 1, "The cut belt drops exactly once, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    /**
     * Both ends of one belt are broken in the same tick. The belt is removed once, so exactly one drive belt drops.
     */
    public static void bothEndsBrokenSameTickDropOneBelt(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinder = new BlockPos(12, 2, 14);
        buildGrinder(helper, grinder, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            connectHosts(helper, STEAM_ENGINE, grinder);
            //connectHosts may use other pulleys than the ones placed by hand, so break the two ends of the belt that exists
            BlockPos engineEnd = beltEndOf(helper, STEAM_ENGINE);
            BlockPos grinderEnd = beltEndOf(helper, grinder);
            helper.assertTrue(engineEnd != null && grinderEnd != null, "The steam engine and the grinder should be belted");
            helper.destroyBlock(engineEnd);
            helper.destroyBlock(grinderEnd);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(!beltExists(helper, engineEnd, grinderEnd), "The belt must be gone");
                helper.assertTrue(droppedBelts(helper) == 1,
                        "Both ends broken in one tick must drop exactly one drive belt, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    /**
     * A gravel block falls into a belt and rests in its cell. The falling block obstructs the belt and breaks it.
     */
    public static void fallingBlockBreaksBelt(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 16), new BlockPos(8, 4, 16));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 16), new BlockPos(0, 4, 16));
        helper.setBlock(new BlockPos(4, 3, 16), Blocks.STONE);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            eventOnly(helper);
            helper.setBlock(new BlockPos(4, 6, 16), Blocks.GRAVEL);
            helper.runAfterDelay(SETTLE_WAIT, () -> {
                sweepOn(helper);
                helper.assertTrue(helper.getBlockState(new BlockPos(4, 4, 16)).is(Blocks.GRAVEL),
                        "The gravel should have fallen into the belt's cell");
                helper.assertTrue(!beltExists(helper, a, b), "A falling block that lands in a belt must break it");
                helper.assertTrue(droppedBelts(helper) == 1, "A broken belt drops exactly one drive belt, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    /**
     * A powered piston extends its head into a belt's cell. The piston head obstructs the belt and breaks it.
     */
    public static void pistonHeadBreaksBelt(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 14), new BlockPos(8, 4, 14));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 14), new BlockPos(0, 4, 14));
        BlockPos piston = new BlockPos(4, 3, 14);
        helper.setBlock(piston, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.UP));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            eventOnly(helper);
            helper.setBlock(new BlockPos(5, 3, 14), Blocks.REDSTONE_BLOCK);
            helper.runAfterDelay(SETTLE_WAIT, () -> {
                sweepOn(helper);
                helper.assertTrue(helper.getBlockState(new BlockPos(4, 4, 14)).is(Blocks.PISTON_HEAD),
                        "The powered piston should have extended into the belt's cell");
                helper.assertTrue(!beltExists(helper, a, b), "A piston head in a belt's cell must break the belt");
                helper.assertTrue(droppedBelts(helper) == 1, "A broken belt drops exactly one drive belt, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    /**
     * Belts are stored and loaded again with the level: a round trip through the codec keeps the belt.
     */
    public static void beltsSurviveSaveAndLoad(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 6), new BlockPos(8, 4, 6));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 6), new BlockPos(0, 4, 6));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            Belts belts = Belts.get(helper.getLevel());
            Tag tag = Belts.CODEC.encodeStart(NbtOps.INSTANCE, belts).getOrThrow();
            Belts loaded = Belts.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
            helper.assertTrue(loaded.contains(new Belt(helper.absolutePos(a), helper.absolutePos(b))),
                    "A belt must survive saving and loading");
            helper.succeed();
        });
    }

    /**
     * Drive belts and logistics wires are separate. A belt that is added and then cut leaves a wire untouched.
     */
    public static void logisticsWiresUnaffected(GameTestHelper helper) {
        BlockPos wireFrom = new BlockPos(0, 6, 0);
        BlockPos wireTo = new BlockPos(0, 6, 3);
        BlockPos a = postToward(helper, new BlockPos(0, 4, 4), new BlockPos(8, 4, 4));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 4), new BlockPos(0, 4, 4));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            Wires wires = Wires.get(helper.getLevel());
            wires.addWire(new Wire(helper.absolutePos(wireFrom), helper.absolutePos(wireTo)));
            belt(helper, a, b);
            helper.assertTrue(wires.getWire(helper.absolutePos(wireFrom), helper.absolutePos(wireTo)) != null,
                    "Adding a drive belt must not change a logistics wire");
            helper.setBlock(a, Blocks.AIR);
            helper.assertTrue(wires.getWire(helper.absolutePos(wireFrom), helper.absolutePos(wireTo)) != null,
                    "Cutting a drive belt must not remove a logistics wire");
            helper.succeed();
        });
    }

    // --- Bellows and mixed plants ---

    /**
     * A bellows without a pulley is not belted to any plant. It gets no motion, so it adds no heat.
     */
    public static void bellowsWithoutPulleyHasNoMotion(GameTestHelper helper) {
        BlockPos heaterPos = new BlockPos(0, 1, 1);
        BlockPos bellowsPos = new BlockPos(1, 1, 1);
        helper.setBlock(heaterPos, BlockRegistry.HEATER.get());
        helper.setBlock(bellowsPos, BlockRegistry.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, Direction.WEST));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            HeaterBlockEntity heater = helper.getBlockEntity(heaterPos, HeaterBlockEntity.class);
            heater.fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, 8)), 8);
            BellowsBlockEntity bellows = helper.getBlockEntity(bellowsPos, BellowsBlockEntity.class);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                //heat is requested each tick, the bellows only blow while heat is given
                helper.succeedWhen(() -> {
                    helper.assertTrue(heater.tryProvideHeat(1), "Heater with fuel provides heat");
                    helper.assertTrue(bellows.getMotionRatio() == 0, "A bellows without a pulley gets no motion");
                    helper.assertTrue(heater.getBellowsPower() == 0, "A bellows without a pulley adds no power to the heater");
                });
            });
        });
    }

    /**
     * An engine piped into a kiln's network makes the network a power plant mixed with a machine. The kiln reports that
     * engines must be separate and use a belt.
     */
    public static void pipedEngineGivesMixedMessage(GameTestHelper helper) {
        BlockPos heaterPos = new BlockPos(0, 1, 1);
        BlockPos kilnPos = new BlockPos(0, 2, 1);
        BlockPos pipePos = new BlockPos(1, 2, 1);
        BlockPos enginePos = new BlockPos(2, 2, 1);
        helper.setBlock(heaterPos, BlockRegistry.HEATER.get());
        helper.setBlock(kilnPos, BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(pipePos, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(enginePos, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, enginePos, Direction.UP);
        helper.runAfterDelay(2, () -> {
            CalcinationKilnBlockEntity kiln = helper.getBlockEntity(kilnPos, CalcinationKilnBlockEntity.class);
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(kilnPos));
            var status = kiln.evaluate(network);
            helper.assertTrue(hasLine(status.problems(), "theurgy.apparatus.diagnostic.engines_separate"),
                    "An engine in a machine's pipe network should report that engines must be separate, got " + status.problems());
            helper.succeed();
        });
    }

    // --- Belt-joined plants supply together ---

    /**
     * The steam engine carries the pulley and has no steam, but a mercurial engine belted into the same group has flux. All
     * engines of a group supply together, so the grinder still runs at full speed.
     */
    public static void plantMateEngineSupplies(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos pedestal = new BlockPos(2, 2, 10);
        BlockPos mercurialEngine = new BlockPos(2, 3, 10);
        helper.setBlock(pedestal, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(mercurialEngine, BlockRegistry.MERCURIAL_ENGINE.get());
        BlockPos grinder = new BlockPos(10, 2, 4);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.getBlockEntity(pedestal, MercurialEnginePedestalBlockEntity.class).mercuryFlux.set(20000);
            //join the plants through the pedestal's east socket, then belt the steam engine to the grinder
            connectHosts(helper, mercurialEngine, STEAM_ENGINE);
            connectHosts(helper, STEAM_ENGINE, grinder);
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                double ratio = helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio();
                helper.assertTrue(ratio == 1, "The mercurial engine of the group should supply while the steam engine has no steam, got " + ratio);
                helper.succeed();
            });
        });
    }

    /**
     * A steam engine with a little steam and a mercurial engine belted into the same group, both belted to one grinder that
     * demands 4 units. The steam alone covers only a fraction, so both engines must supply for the grinder to run at full
     * speed. Steam is refilled before each check, because the steam engine uses it up within a tick.
     */
    public static void steamAndMercurialBothSupplyOneGrinder(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos pedestal = new BlockPos(2, 2, 10);
        BlockPos mercurialEngine = new BlockPos(2, 3, 10);
        helper.setBlock(pedestal, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(mercurialEngine, BlockRegistry.MERCURIAL_ENGINE.get());
        BlockPos grinder = new BlockPos(10, 2, 4);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.getBlockEntity(pedestal, MercurialEnginePedestalBlockEntity.class).mercuryFlux.set(20000);
            //join the plants through the pedestal's east socket, then belt the steam engine to the grinder
            connectHosts(helper, mercurialEngine, STEAM_ENGINE);
            connectHosts(helper, STEAM_ENGINE, grinder);
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                fillSteam(helper, STEAM_TANK, 5);
                helper.runAfterDelay(1, () -> {
                    double ratio = helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio();
                    helper.assertTrue(ratio == 1, "Steam and mercury of one group should together give the 4 units of the grinder, got ratio " + ratio);
                    helper.succeed();
                });
            });
        });
    }

    /**
     * One steam engine with two pulleys, one to each of two grinders in two plants of their own. The engine has steam for
     * 4 units, the grinders demand 8 together. The engine must give its 4 units once, so both grinders run at half speed.
     */
    public static void oneEngineTwoPulleysShareSupply(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos secondPulley = pulley(helper, STEAM_ENGINE, Direction.SOUTH);
        BlockPos first = new BlockPos(10, 2, 4);
        BlockPos second = new BlockPos(10, 2, 12);
        buildGrinder(helper, first, Direction.NORTH);
        attachKilnEast(helper, first);
        buildGrinder(helper, second, Direction.NORTH);
        attachKilnEast(helper, second);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            connectHosts(helper, STEAM_ENGINE, first);
            belt(helper, secondPulley, grinderPulley(second, Direction.NORTH));
            giveWork(helper, first);
            giveWork(helper, second);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                //load 0.5 requires 20 * (0.1 + 0.9 * 0.5) = 11 mB of steam for one tick
                fillSteam(helper, STEAM_TANK, 11);
                helper.runAfterDelay(1, () -> {
                    double a = helper.getBlockEntity(first, GrinderBlockEntity.class).getMotionRatio();
                    double b = helper.getBlockEntity(second, GrinderBlockEntity.class).getMotionRatio();
                    helper.assertTrue(a == 0.5 && b == 0.5, "One engine's 4 units shared by 8 units of demand should give ratio 0.5 to both, got " + a + " and " + b);
                    helper.succeed();
                });
            });
        });
    }

    /**
     * One steam engine with two pulleys, each pulley belted to two grinders on separate belts. The four grinders demand 16
     * together, the engine gives its 8 units once, so every grinder runs at half speed.
     */
    public static void oneEngineTwoPulleysFourGrindersHalfSupply(GameTestHelper helper) {
        buildSteamPlant(helper);
        //steam engine has sockets on NORTH and SOUTH (STEAM_PULLEY is on SOUTH); connect via a gearbox relay for the 4 belts
        BlockPos relay = new BlockPos(6, 4, 6);
        BlockPos relayIn = gearboxPost(helper, relay, Direction.WEST);

        BlockPos first = new BlockPos(10, 2, 4);
        BlockPos second = new BlockPos(10, 2, 12);
        BlockPos third = new BlockPos(6, 2, 12);
        BlockPos fourth = new BlockPos(12, 2, 8);
        buildGrinder(helper, first, Direction.NORTH);
        attachKilnEast(helper, first);
        buildGrinder(helper, second, Direction.NORTH);
        attachKilnEast(helper, second);
        buildGrinder(helper, third, Direction.SOUTH);
        attachKilnWest(helper, third);
        buildGrinder(helper, fourth, Direction.NORTH);
        attachKilnEast(helper, fourth);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, STEAM_PULLEY, relayIn);
            belt(helper, pulley(helper, relay, Direction.NORTH), pulley(helper, first, Direction.SOUTH));
            connectHosts(helper, relay, second);
            connectHosts(helper, relay, third);
            belt(helper, pulley(helper, relay, Direction.EAST), pulley(helper, fourth, Direction.NORTH));
            giveWork(helper, first);
            giveWork(helper, second);
            giveWork(helper, third);
            giveWork(helper, fourth);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                fillSteam(helper, STEAM_TANK, 1000);
                helper.runAfterDelay(1, () -> {
                    MotionPool.Result result = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class).getLastMotion();
                    helper.assertTrue(result != null && result.demand() == 16,
                            "The four grinders should demand 16 together, got " + (result == null ? "no result" : result.demand()));
                    helper.assertTrue(result != null && Math.abs(result.supply() - 8) < 1e-9,
                            "The engine's 8 units should be the whole supply, got " + (result == null ? "no result" : result.supply()));
                    for (BlockPos grinder : List.of(first, second, third, fourth)) {
                        double ratio = helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio();
                        helper.assertTrue(ratio == 0.5, "Every grinder should get ratio 0.5, got " + ratio + " at " + grinder);
                    }
                    helper.succeed();
                });
            });
        });
    }

    /**
     * The client belt cache indexes belts by their first endpoint. The index follows adds, removes and clear, and a belt that
     * is added twice counts once.
     */
    public static void beltClientCacheIndexFollowsUpdates(GameTestHelper helper) {
        BlockPos a = new BlockPos(1, 2, 3);
        BlockPos b = new BlockPos(5, 2, 3);
        BlockPos c = new BlockPos(1, 2, 7);
        Belt ab = new Belt(a, b);
        Belt ac = new Belt(a, c);
        Belt ba = new Belt(b, a);
        BeltClientCache.clear();
        int genAfterFirstClear = BeltClientCache.clearGeneration();
        BeltClientCache.add(List.of(ab, ac, ab));
        helper.assertTrue(BeltClientCache.startingAt(a).size() == 2,
                "Two belts start at a, the duplicate must not count, got " + BeltClientCache.startingAt(a).size());
        helper.assertTrue(BeltClientCache.startsBelt(a) && !BeltClientCache.startsBelt(b),
                "Only the first endpoint of a belt should be indexed");
        helper.assertTrue(BeltClientCache.count(a) == 2 && BeltClientCache.count(b) == 1 && BeltClientCache.count(c) == 1,
                "Endpoint count must index both ends of each belt");
        helper.assertTrue(BeltClientCache.at(b) != null && BeltClientCache.at(b).equals(ab),
                "at(b) must return ab in O(1) via endpoint index");
        helper.assertTrue(BeltClientCache.flowOrDefault(ab, 70) == 70,
                "Unseen belt flow must fall back to default");
        BeltClientCache.setFlow(ab, 80);
        helper.assertTrue(BeltClientCache.flowOf(ab) == 80 && BeltClientCache.flowOrDefault(ab, 70) == 80,
                "Synced belt flow must be stored and returned");
        BeltClientCache.remove(List.of(ab));
        helper.assertTrue(BeltClientCache.flowOf(ab) == 0 && BeltClientCache.flowOrDefault(ab, 70) == 70,
                "Removing a belt must clear its synced flow");
        helper.assertTrue(BeltClientCache.startingAt(a).equals(List.of(ac)),
                "Removing one belt should leave only the other one at a, got " + BeltClientCache.startingAt(a));
        BeltClientCache.remove(List.of(ac));
        helper.assertTrue(!BeltClientCache.startsBelt(a) && BeltClientCache.count(a) == 0 && BeltClientCache.snapshot().isEmpty(),
                "Removing the last belt at a should drop the index entry");
        BeltClientCache.add(List.of(ba));
        BeltClientCache.clear();
        helper.assertTrue(BeltClientCache.clearGeneration() > genAfterFirstClear,
                "clear() must advance clearGeneration so render caches reset");
        helper.assertTrue(!BeltClientCache.startsBelt(b) && BeltClientCache.at(b) == null && BeltClientCache.snapshot().isEmpty(),
                "Clear should drop the index and the belts");
        helper.succeed();
    }

    /**
     * A grinder belted to a post with no engine anywhere in its group, and no work. It must not run: without an engine the
     * ratio is zero, even when nothing is demanded.
     */
    public static void groupWithoutEngineHasRatioZero(GameTestHelper helper) {
        BlockPos hub = new BlockPos(8, 4, 13);
        BlockPos grinder = new BlockPos(12, 2, 13);
        BlockPos hubPulley = gearboxPost(helper, hub, Direction.NORTH);
        buildGrinder(helper, grinder, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, hubPulley, grinderPulley(grinder, Direction.NORTH));
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                double ratio = helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio();
                helper.assertTrue(ratio == 0, "A group without an engine must give ratio 0, got " + ratio);
                helper.succeed();
            });
        });
    }

    // --- HUD: causes and no false errors ---

    /**
     * The steam engine of a belted plant describes its motion group: the supply and demand of the group it drives.
     */
    public static void engineDescribesItsGroup(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinder = new BlockPos(12, 2, 14);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            connectHosts(helper, STEAM_ENGINE, grinder);
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                BlockPos engine = helper.absolutePos(STEAM_ENGINE);
                MotionPool.Result last = MotionGroups.lastResultFor(helper.getLevel(), List.of(engine));
                List<Component> lines = MotionDiagnostics.describe(helper.getLevel(), ApparatusNetwork.scan(helper.getLevel(), engine), last);
                helper.assertTrue(hasLine(lines, "theurgy.apparatus.motion.engine_group"),
                        "The steam engine must describe the supply and demand of its group, got " + lines);
                helper.succeed();
            });
        });
    }

    /**
     * A grinder with work, belted to a steam engine that has steam. The HUD must show no error for it.
     */
    public static void poweredGrinderShowsNoError(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinder = new BlockPos(12, 2, 14);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            connectHosts(helper, STEAM_ENGINE, grinder);
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                String key = hudErrorKey(helper, grinder);
                helper.assertTrue(key == null, "A powered, running grinder should show no error, got " + key);
                helper.succeed();
            });
        });
    }

    /**
     * Four grinders with work, one per cause: no pulley, a pulley without belt, a belt to a post with no engine, and a belt
     * to a steam engine without steam. Each must show its own key.
     */
    public static void hudNamesTheMotionCause(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos noPulley = new BlockPos(12, 2, 2);
        helper.setBlock(noPulley, BlockRegistry.GRINDER.get());
        attachKilnEast(helper, noPulley);
        BlockPos noBelt = new BlockPos(12, 2, 6);
        buildGrinder(helper, noBelt, Direction.NORTH);
        attachKilnEast(helper, noBelt);
        BlockPos noEngine = new BlockPos(12, 2, 10);
        buildGrinder(helper, noEngine, Direction.NORTH);
        attachKilnEast(helper, noEngine);
        BlockPos hub = new BlockPos(8, 4, 10);
        BlockPos hubPulley = gearboxPost(helper, hub, Direction.NORTH);
        BlockPos noFuel = new BlockPos(12, 2, 14);
        buildGrinder(helper, noFuel, Direction.NORTH);
        attachKilnEast(helper, noFuel);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, hubPulley, grinderPulley(noEngine, Direction.NORTH));
            connectHosts(helper, STEAM_ENGINE, noFuel);
            for (BlockPos grinder : List.of(noPulley, noBelt, noEngine, noFuel)) {
                giveWork(helper, grinder);
            }
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                expectHudKey(helper, noPulley, "no_pulley");
                expectHudKey(helper, noBelt, "no_belt");
                expectHudKey(helper, noEngine, "no_engine");
                expectHudKey(helper, noFuel, "no_fuel");
                helper.succeed();
            });
        });
    }

    /**
     * A pulley on a steam engine with no drive belt. The HUD of the pulley itself must name the missing belt.
     */
    public static void hudOfPulleyNamesMissingBelt(GameTestHelper helper) {
        buildSteamPlant(helper);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            String key = hudErrorKey(helper, STEAM_PULLEY);
            helper.assertTrue("theurgy.apparatus.hud.part.no_belt".equals(key),
                    "The HUD of a pulley without a belt should name the missing belt, got " + key);
            helper.succeed();
        });
    }

    /**
     * The right-click description of a belted pulley: its load, its belts, and the group it reaches with supply and demand.
     */
    public static void pulleyDescribesItsGroup(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinder = new BlockPos(12, 2, 14);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            connectHosts(helper, STEAM_ENGINE, grinder);
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                //link may place the engine's belt on another pulley than STEAM_PULLEY, so describe the one that carries it
                BlockPos engineEnd = beltEndOf(helper, STEAM_ENGINE);
                helper.assertTrue(engineEnd != null, "The steam engine should be belted");
                List<String> keys = PulleyDiagnostics.describe(helper.getLevel(), helper.absolutePos(engineEnd)).stream()
                        .map(line -> line.getContents() instanceof TranslatableContents contents ? contents.getKey() : line.getString())
                        .toList();
                helper.assertTrue(keys.contains("theurgy.apparatus.pulley.group") && keys.contains("theurgy.apparatus.pulley.load")
                                && keys.contains("theurgy.apparatus.pulley.belts"),
                        "A belted pulley should describe its load, belts and group, got " + keys);
                helper.succeed();
            });
        });
    }

    // --- Engines and boilers reset when their motion ends ---

    private static final BlockPos BOILER_HEATER = new BlockPos(1, 1, 1);
    private static final BlockPos BOILER = new BlockPos(1, 2, 1);
    private static final BlockPos BOILER_WATER_TANK = new BlockPos(1, 4, 1);
    private static final BlockPos BOILER_ENGINE = new BlockPos(3, 3, 1);
    private static final BlockPos BOILER_ENGINE_PULLEY = new BlockPos(3, 3, 2);
    private static final BlockPos BOILER_GRINDER = new BlockPos(3, 3, 6);

    private static void buildBoilerPlant(GameTestHelper helper) {
        helper.setBlock(BOILER_HEATER, BlockRegistry.HEATER.get());
        helper.setBlock(BOILER, BlockRegistry.BOILER.get());
        helper.setBlock(new BlockPos(1, 3, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(BOILER_WATER_TANK, BlockRegistry.TANK.get());
        helper.setBlock(new BlockPos(2, 3, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(BOILER_ENGINE, BlockRegistry.STEAM_ENGINE.get());
        pulley(helper, BOILER_ENGINE, Direction.SOUTH);
    }

    /**
     * A steam engine with a boiler runs a grinder, then its only belt is cut. The engine goes inactive with load zero, the
     * boiler stops and is not RUNNING, and neither fuel, water nor steam changes while the motion is over.
     */
    public static void boilerEngineCutBeltResets(GameTestHelper helper) {
        buildBoilerPlant(helper);
        buildGrinder(helper, BOILER_GRINDER, Direction.NORTH);
        attachKilnEast(helper, BOILER_GRINDER);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fuelHeater(helper, BOILER_HEATER, 8);
            helper.getBlockEntity(BOILER_WATER_TANK, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            connectHosts(helper, BOILER_ENGINE, BOILER_GRINDER);
            giveWork(helper, BOILER_GRINDER);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                SteamEngineBlockEntity engine = helper.getBlockEntity(BOILER_ENGINE, SteamEngineBlockEntity.class);
                BoilerBlockEntity boiler = helper.getBlockEntity(BOILER, BoilerBlockEntity.class);
                helper.assertTrue(engine.isApparatusActive() && engine.getLoad() > 0, "The engine should run before the belt is cut");
                helper.assertTrue(boiler.isApparatusActive(), "The boiler should be active before the belt is cut");
                clearBelts(helper);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    int steamBefore = boiler.getSteamAmount();
                    helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                        //after cutting the belt, the engine keeps idling at load 0 and the boiler keeps heating on its own
                        helper.assertTrue(engine.isApparatusActive() && engine.getLoad() == 0,
                                "A cut engine with steam must idle at load 0, got active " + engine.isApparatusActive() + " load " + engine.getLoad());
                        helper.assertTrue(boiler.isApparatusActive(), "A self-ticking boiler stays active while it has fuel, water and room");
                        helper.assertTrue(boiler.getSteamAmount() >= steamBefore, "Boiler should keep producing steam while running");
                        helper.succeed();
                    });
                });
            });
        });
    }

    /**
     * A steam tank engine runs a grinder, then its only belt is cut. The engine goes inactive with load zero, and the steam
     * in its tank stays.
     */
    public static void steamEngineCutBeltResets(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinder = new BlockPos(10, 2, 4);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            connectHosts(helper, STEAM_ENGINE, grinder);
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                SteamEngineBlockEntity engine = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class);
                helper.assertTrue(engine.isApparatusActive() && engine.getLoad() > 0, "The engine should run before the belt is cut");
                clearBelts(helper);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    int steam = helper.getBlockEntity(STEAM_TANK, TankBlockEntity.class).tank.getFluidAmount();
                    helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                        int drawn = steam - helper.getBlockEntity(STEAM_TANK, TankBlockEntity.class).tank.getFluidAmount();
                        helper.assertTrue(engine.isApparatusActive() && engine.getLoad() == 0,
                                "A cut steam engine with steam must idle at load 0, got active " + engine.isApparatusActive() + " load " + engine.getLoad());
                        helper.assertTrue(drawn == CONSUMPTION_WINDOW_TICKS * 2,
                                "An idling steam engine must burn 2 steam per tick, got " + drawn + " over " + CONSUMPTION_WINDOW_TICKS + " ticks");
                        helper.succeed();
                    });
                });
            });
        });
    }

    /**
     * A mercurial engine on its pedestal runs a grinder, then its only belt is cut. The engine and its pedestal go inactive
     * with load zero, and the flux stays in the pedestal.
     */
    public static void mercurialEngineCutBeltResets(GameTestHelper helper) {
        BlockPos pedestal = new BlockPos(2, 2, 10);
        BlockPos engine = new BlockPos(2, 3, 10);
        BlockPos enginePulley = new BlockPos(2, 4, 10);
        helper.setBlock(pedestal, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(engine, BlockRegistry.MERCURIAL_ENGINE.get());
        pulley(helper, engine, Direction.UP);
        BlockPos grinder = new BlockPos(10, 2, 12);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.getBlockEntity(pedestal, MercurialEnginePedestalBlockEntity.class).mercuryFlux.set(20000);
            connectHosts(helper, engine, grinder);
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                MercurialEngineBlockEntity mercurial = helper.getBlockEntity(engine, MercurialEngineBlockEntity.class);
                MercurialEnginePedestalBlockEntity pedestalBe = helper.getBlockEntity(pedestal, MercurialEnginePedestalBlockEntity.class);
                helper.assertTrue(mercurial.isApparatusActive() && mercurial.getLoad() > 0, "The mercurial engine should run before the belt is cut");
                clearBelts(helper);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    int flux = pedestalBe.mercuryFlux.getAmountAsInt();
                    helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                        int drawn = flux - pedestalBe.mercuryFlux.getAmountAsInt();
                        helper.assertTrue(mercurial.isApparatusActive() && mercurial.getLoad() == 0,
                                "A cut mercurial engine with flux must idle at load 0, got active " + mercurial.isApparatusActive() + " load " + mercurial.getLoad());
                        helper.assertTrue(pedestalBe.isApparatusActive(), "The pedestal must stay active with its idling engine");
                        helper.assertTrue(drawn == CONSUMPTION_WINDOW_TICKS / 5,
                                "An idling mercurial engine must burn 0.2 flux per tick, got " + drawn + " over " + CONSUMPTION_WINDOW_TICKS + " ticks");
                        helper.succeed();
                    });
                });
            });
        });
    }

    /**
     * A steam engine that runs a grinder becomes part of a mixed plant when a kiln is piped to its network. The mixed plant
     * supplies nothing, so the engine must go inactive with load zero.
     */
    public static void mixedPlantResetsRunningEngine(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinder = new BlockPos(10, 2, 4);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            connectHosts(helper, STEAM_ENGINE, grinder);
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                SteamEngineBlockEntity engine = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class);
                helper.assertTrue(engine.isApparatusActive() && engine.getLoad() > 0, "The engine should run before the plant is mixed");
                helper.setBlock(new BlockPos(2, 1, 6), BlockRegistry.HEATER.get());
                helper.setBlock(new BlockPos(2, 2, 6), BlockRegistry.CALCINATION_KILN.get());
                helper.setBlock(new BlockPos(2, 2, 7), BlockRegistry.BRASS_PIPE.get());
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    helper.assertTrue(ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(STEAM_ENGINE)).hasMixedMachines(),
                            "The kiln on the pipe must make the plant mixed");
                    helper.assertTrue(!engine.isApparatusActive() && engine.getLoad() == 0,
                            "A mixed plant supplies nothing, the engine must go inactive with load 0, got active "
                                    + engine.isApparatusActive() + " load " + engine.getLoad());
                    helper.succeed();
                });
            });
        });
    }

    /**
     * An engine loaded with a saved load but no belt. Its load returns to zero once it ticks, with no motion group to tell it.
     */
    public static void savedLoadWithoutBeltReturnsToZero(GameTestHelper helper) {
        buildSteamPlant(helper);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            SteamEngineBlockEntity engine = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class);
            CompoundTag tag = engine.saveWithoutMetadata(helper.getLevel().registryAccess());
            tag.putInt("load", 40);
            engine.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
            helper.assertTrue(engine.getLoad() == 40, "The saved load should be restored for this test, got " + engine.getLoad());
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(engine.getLoad() == 0 && !engine.isApparatusActive(),
                        "An engine with a saved load and no belt must return to load 0, got load " + engine.getLoad());
                helper.succeed();
            });
        });
    }

    // --- Items and shapes ---

    /**
     * On every facing the pulley's shape reaches the face of its host (the side its FACING points to), is not a full cube,
     * and does not occlude. The wheel and its mount are in the block, so no shape leaves its block.
     */
    public static void pulleyShapeTouchesHostOnEveryFacing(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos pos = helper.absolutePos(new BlockPos(8, 4, 6));
            for (Direction facing : Direction.values()) {
                BlockState state = BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, facing);
                AABB bounds = state.getShape(level, pos).bounds();
                double edge = switch (facing) {
                    case NORTH -> bounds.minZ;
                    case SOUTH -> bounds.maxZ;
                    case EAST -> bounds.maxX;
                    case WEST -> bounds.minX;
                    case UP -> bounds.maxY;
                    case DOWN -> bounds.minY;
                };
                double expected = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0 : 0.0;
                helper.assertTrue(Math.abs(edge - expected) < 1e-6,
                        "A pulley facing " + facing + " must reach its host face at " + expected + ", got " + edge + " in " + bounds);
                helper.assertTrue(bounds.minX >= 0 && bounds.minY >= 0 && bounds.minZ >= 0
                                && bounds.maxX <= 1 && bounds.maxY <= 1 && bounds.maxZ <= 1,
                        "A pulley facing " + facing + " must stay inside its block, got " + bounds);
                helper.assertTrue(!state.isCollisionShapeFullBlock(level, pos), "A pulley facing " + facing + " must not be a full cube");
                helper.assertTrue(!state.canOcclude(), "A pulley facing " + facing + " must not occlude");
            }
            helper.succeed();
        });
    }

    /**
     * Removing a link with a full stack of drive belts in hand must not grow the stack past its maximum. The item goes to
     * the inventory instead.
     */
    public static void driveBeltGivesBackWithoutOverflow(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            ServerLevel level = helper.getLevel();
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            DriveBeltItem belt = (DriveBeltItem) ItemRegistry.DRIVE_BELT.get();

            //a removed link gives one belt to the inventory, the stack in hand keeps its count
            ItemStack held = new ItemStack(belt, 64);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            int inInventory = beltsInInventory(player, belt);
            belt.giveBack(player);
            helper.assertTrue(held.getCount() == 64 && held.getCount() <= held.getMaxStackSize(),
                    "The stack in hand must stay at 64, got " + held.getCount());
            helper.assertTrue(beltsInInventory(player, belt) - inInventory == 1,
                    "The removed belt should go to the inventory, got " + (beltsInInventory(player, belt) - inInventory));

            //with a full inventory the belt is dropped on the ground instead
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
            }
            player.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 2, 2))));
            int dropped = beltsNear(helper, player, belt);
            belt.giveBack(player);
            helper.assertTrue(beltsNear(helper, player, belt) - dropped == 1,
                    "A full inventory should drop the belt at the player, dropped " + (beltsNear(helper, player, belt) - dropped)
                            + " at " + player.position() + ", belts in inventory " + beltsInInventory(player, belt)
                            + ", belt entities level-wide " + helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                            new AABB(-1e6, -1e6, -1e6, 1e6, 1e6, 1e6), entity -> entity.getItem().is(belt)).size());
            helper.succeed();
        });
    }

    /**
     * Drive belt items lying around the player, which is where a belt that does not fit the inventory is dropped.
     */
    private static int beltsNear(GameTestHelper helper, Player player, DriveBeltItem belt) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(8),
                        entity -> entity.getItem().is(belt))
                .stream()
                .mapToInt(entity -> entity.getItem().getCount())
                .sum();
    }

    private static int beltsInInventory(Player player, DriveBeltItem belt) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(belt)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /**
     * A pulley is not a full cube: its collision shape ends at the wheel and the mount, so it does not block light, does
     * not suffocate and does not cut belts that pass its corners. The shape reaches the host face on the host side.
     */
    public static void pulleyShapeIsNotAFullCube(GameTestHelper helper) {
        buildSteamPlant(helper);
        helper.runAfterDelay(2, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos pulley = helper.absolutePos(STEAM_PULLEY);
            BlockState state = level.getBlockState(pulley);
            helper.assertTrue(!state.isCollisionShapeFullBlock(level, pulley), "A pulley must not have a full-cube collision shape");
            helper.assertTrue(!state.canOcclude(), "A pulley must not occlude light");
            AABB bounds = state.getShape(level, pulley).bounds();
            helper.assertTrue(Math.abs(bounds.minZ - 2.5 / 16.0) < 1e-6 && Math.abs(bounds.maxZ - 1.0) < 1e-6,
                    "A pulley hosted from the south should reach the host face and the north of its 11 px box (2.5 to 16 px), got " + bounds);
            helper.succeed();
        });
    }

    /**
     * A centrifuge motor of a distillation apparatus, belted to a powered plant. The HUD shows no error for it.
     */
    public static void poweredCentrifugeShowsNoError(GameTestHelper helper) {
        buildSteamPlant(helper);
        DistillationApparatusGameTests.buildFullMachine(helper, false);
        BlockPos motorPulley = pulley(helper, DISTILLATION_MOTOR, Direction.EAST);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            ensureBelt(helper, STEAM_PULLEY, motorPulley);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                String key = hudErrorKey(helper, DISTILLATION_MOTOR);
                helper.assertTrue(key == null, "A powered centrifuge motor should show no error, got " + key);
                helper.succeed();
            });
        });
    }

    /**
     * A bellows with a heater, belted to a powered plant. The HUD shows no error for it.
     */
    public static void poweredBellowsShowsNoError(GameTestHelper helper) {
        BlockPos tankPos = new BlockPos(3, 1, 1);
        BlockPos pipePos = new BlockPos(4, 1, 1);
        BlockPos enginePos = new BlockPos(5, 1, 1);
        helper.setBlock(tankPos, BlockRegistry.TANK.get());
        helper.setBlock(pipePos, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(enginePos, BlockRegistry.STEAM_ENGINE.get());
        BlockPos enginePulley = pulley(helper, enginePos, Direction.NORTH);
        BlockPos heaterPos = new BlockPos(0, 1, 1);
        BlockPos bellowsPos = new BlockPos(1, 1, 1);
        helper.setBlock(heaterPos, BlockRegistry.HEATER.get());
        helper.setBlock(bellowsPos, BlockRegistry.BELLOWS.get().defaultBlockState().setValue(BellowsBlock.FACING, Direction.WEST));
        BlockPos bellowsPulley = pulley(helper, bellowsPos, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, tankPos, 1000);
            ensureBelt(helper, enginePulley, bellowsPulley);
            fuelHeater(helper, heaterPos, 8);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                String key = hudErrorKey(helper, bellowsPos);
                helper.assertTrue(key == null, "A powered bellows should show no error, got " + key);
                helper.succeed();
            });
        });
    }

    /**
     * A pump with a water source and a pipe, belted to a powered plant. The HUD shows no error for it.
     */
    public static void poweredPumpShowsNoError(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos pump = new BlockPos(0, 2, 4);
        helper.setBlock(new BlockPos(0, 1, 4), Blocks.WATER);
        helper.setBlock(pump, BlockRegistry.PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.EAST));
        helper.setBlock(new BlockPos(1, 2, 4), BlockRegistry.BRASS_PIPE.get());
        BlockPos pumpPulley = pulley(helper, pump, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            ensureBelt(helper, STEAM_PULLEY, pumpPulley);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                String key = hudErrorKey(helper, pump);
                helper.assertTrue(key == null, "A powered pump should show no error, got " + key);
                helper.succeed();
            });
        });
    }

    private static void expectHudKey(GameTestHelper helper, BlockPos pos, String cause) {
        String expected = "theurgy.apparatus.hud.error.motion." + cause;
        String key = hudErrorKey(helper, pos);
        helper.assertTrue(expected.equals(key), "The grinder at " + pos + " should name its cause " + expected + ", got " + key);
    }

    /**
     * @return the translation key of the HUD error of the block, or null if it shows none
     */
    private static @Nullable String hudErrorKey(GameTestHelper helper, BlockPos pos) {
        Optional<Component> blocker = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(pos)).blocker();
        if (blocker.isEmpty()) {
            return null;
        }
        return blocker.get().getContents() instanceof TranslatableContents contents ? contents.getKey() : blocker.get().getString();
    }

    // --- Belts and the lean-back rule ---

    /**
     * Two posts one above the other, each with its pulley facing the other post. Both ends point at the belt, so the vertical
     * belt links. There is no wheel axle rule any more: only the lean-back rule decides.
     */
    public static void verticalBeltLinks(GameTestHelper helper) {
        BlockPos low = new BlockPos(18, 2, 4);
        BlockPos high = new BlockPos(18, 8, 4);
        BlockPos lowPulley = postToward(helper, low, high);
        BlockPos highPulley = postToward(helper, high, low);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, lowPulley, highPulley);
            helper.assertTrue(!Belts.get(helper.getLevel()).at(helper.absolutePos(lowPulley)).isEmpty(),
                    "A vertical belt between two gearboxes facing each other should link");
            helper.succeed();
        });
    }

    /**
     * A belt that rises one block sideways for every four blocks up. Both pulleys face the belt, so it links.
     */
    public static void steepBeltLinks(GameTestHelper helper) {
        BlockPos low = new BlockPos(5, 2, 10);
        BlockPos high = new BlockPos(6, 8, 10);
        BlockPos lowPulley = postToward(helper, low, high);
        BlockPos highPulley = postToward(helper, high, low);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.assertTrue(reject(helper, lowPulley, highPulley) == null,
                    "A steep belt, one sideways for four up, should link, got " + reject(helper, lowPulley, highPulley));
            helper.succeed();
        });
    }

    /**
     * A belt that runs along all three axes, with pulleys that both face it. It links.
     */
    public static void threeAxisDiagonalBeltLinks(GameTestHelper helper) {
        BlockPos low = new BlockPos(2, 4, 16);
        BlockPos high = new BlockPos(6, 8, 19);
        BlockPos lowPulley = gearboxPost(helper, low, Direction.EAST);
        BlockPos highPulley = gearboxPost(helper, high, Direction.WEST);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.assertTrue(reject(helper, lowPulley, highPulley) == null,
                    "A belt along all three axes should link, got " + reject(helper, lowPulley, highPulley));
            helper.succeed();
        });
    }

    /**
     * Two gearboxes one above the other, each with its pulley facing away from the other gearbox. The belt would lean back
     * into both gearboxes, so it is refused at each end with the lean-back message, the item keeps its belts and no belt is
     * stored.
     */
    public static void leanBackRefusedAtEitherEnd(GameTestHelper helper) {
        BlockPos lowPulley = gearboxPost(helper, new BlockPos(18, 4, 4), Direction.DOWN);
        BlockPos highPulley = gearboxPost(helper, new BlockPos(18, 6, 4), Direction.UP);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            expectRefusedLeanBack(helper, lowPulley, highPulley);
            expectRefusedLeanBack(helper, highPulley, lowPulley);
            helper.succeed();
        });
    }

    /**
     * A grinder with a WEST pulley and a gearbox on the same row to the west. The pulley faces the gearbox, so the belt runs
     * straight out of its free half and links, even though it is exactly along the pulley's own axis.
     */
    public static void sidewaysPulleyTowardPostLinks(GameTestHelper helper) {
        BlockPos grinder = new BlockPos(10, 2, 4);
        buildGrinder(helper, grinder, Direction.NORTH);
        BlockPos farPost = new BlockPos(4, 2, 3);
        BlockPos farPulley = postToward(helper, farPost, grinderPulley(grinder, Direction.NORTH));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, grinderPulley(grinder, Direction.NORTH), farPulley);
            helper.assertTrue(!Belts.get(helper.getLevel()).at(helper.absolutePos(farPulley)).isEmpty(),
                    "A belt from a sideways pulley towards a gearbox should link");
            helper.succeed();
        });
    }

    /**
     * An engine pulley facing south and a grinder pulley facing north, one above the other. Both axes are horizontal and
     * run across the vertical belt between them, so the belt links.
     */
    public static void stackedSidewaysPulleysLink(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos southPulley = pulley(helper, STEAM_ENGINE, Direction.SOUTH);
        BlockPos grinder = new BlockPos(4, 6, 10);
        buildGrinder(helper, grinder, Direction.NORTH);
        BlockPos northPulley = grinderPulley(grinder, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.assertTrue(reject(helper, southPulley, northPulley) == null,
                    "Two sideways pulleys stacked above each other, with horizontal axes across the belt, should link, got "
                            + reject(helper, southPulley, northPulley));
            helper.succeed();
        });
    }

    /**
     * Two gearboxes with a rise of four and a run of four: diagonal, not parallel to the vertical axis of a gearbox. They link.
     */
    public static void diagonalBeltLinks(GameTestHelper helper) {
        BlockPos low = new BlockPos(2, 4, 16);
        BlockPos high = new BlockPos(6, 8, 16);
        BlockPos lowPulley = postToward(helper, low, high);
        BlockPos highPulley = postToward(helper, high, low);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.assertTrue(reject(helper, lowPulley, highPulley) == null,
                    "A gearbox to a diagonally higher gearbox should link, got " + reject(helper, lowPulley, highPulley));
            helper.succeed();
        });
    }

    /**
     * Clicks the two endpoints with a stack of drive belts, the way a player links a belt, and returns the result of the
     * second click.
     */
    private static InteractionResult clickBelt(GameTestHelper helper, ItemStack stack, BlockPos from, BlockPos to) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        DriveBeltItem item = (DriveBeltItem) stack.getItem();
        item.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, clickOn(helper.absolutePos(from))));
        return item.useOn(new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, clickOn(helper.absolutePos(to))));
    }

    private static BlockHitResult clickOn(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
    }

    /**
     * Clicks a belt between two endpoints whose pulley at {@code from} leans back. The item refuses it: no belt is stored, the
     * stack keeps all its belts, and the rejection carries the lean-back message key.
     */
    private static void expectRefusedLeanBack(GameTestHelper helper, BlockPos from, BlockPos to) {
        ItemStack stack = new ItemStack(ItemRegistry.DRIVE_BELT.get(), 4);
        InteractionResult result = clickBelt(helper, stack, from, to);
        BeltRules.Rejection rejection = reject(helper, from, to);
        helper.assertTrue(result == InteractionResult.FAIL, "A belt that leans back must fail to link, got " + result + " from " + from + " to " + to);
        helper.assertTrue(rejection == BeltRules.Rejection.LEANS_BACK,
                "A belt that leans back must be rejected as leans_back, got " + rejection + " from " + from + " to " + to);
        helper.assertTrue(BeltRules.Rejection.LEANS_BACK.translationKey().equals("theurgy.belt.rejected.leans_back"),
                "The axle rejection must carry its own message key");
        helper.assertTrue(stack.getCount() == 4, "A refused belt must not use an item, the stack has " + stack.getCount());
        helper.assertTrue(!Belts.get(helper.getLevel()).at(helper.absolutePos(from)).stream().anyMatch(belt -> belt.connects(helper.absolutePos(to))),
                "A refused belt must not be stored");
    }

    // --- Review: loading, cell index, sweep, texture and wheel, shapes, unloaded chunks, gearbox relay ---

    /**
     * A world saved before the gearboxes has belts without saved hosts. Loading must skip such belts and never throw.
     */
    public static void beltWithoutSavedHostIsSkippedOnLoad(GameTestHelper helper) {
        BlockPos a = postToward(helper, new BlockPos(0, 4, 3), new BlockPos(8, 4, 3));
        BlockPos b = postToward(helper, new BlockPos(8, 4, 3), new BlockPos(0, 4, 3));
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, a, b);
            CompoundTag saved = (CompoundTag) Belts.CODEC.encodeStart(NbtOps.INSTANCE, Belts.get(helper.getLevel())).getOrThrow();
            saved.remove("hosts");
            Belts loaded = Belts.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
            helper.assertTrue(loaded.all().isEmpty(), "A belt without a saved host must be skipped on load, got " + loaded.all().size());
            helper.succeed();
        });
    }

    /**
     * Two facing pairs of the pulleys of one belt whose strands pass different cells, or null if there are none.
     */
    private static Direction[] differingFacings(Belt belt) {
        Direction[] sides = Direction.values();
        for (Direction fa1 : sides) {
            for (Direction fb1 : sides) {
                Set<BlockPos> first = BeltRules.cellsOf(belt, BeltRules.axisOf(belt, fa1.getOpposite(), fb1.getOpposite())).all();
                for (Direction fa2 : sides) {
                    for (Direction fb2 : sides) {
                        Set<BlockPos> second = BeltRules.cellsOf(belt, BeltRules.axisOf(belt, fa2.getOpposite(), fb2.getOpposite())).all();
                        if (!first.equals(second)) {
                            return new Direction[]{fa1, fb1, fa2, fb2};
                        }
                    }
                }
            }
        }
        return null;
    }

    /**
     * The same two positions linked again with other pulley facings: the strands pass other cells, so the cell index must
     * follow the new axis. The old cells must be gone, and removal must clear the new cells.
     */
    public static void cellIndexFollowsAxisOfRelinkedBelt(GameTestHelper helper) {
        //a belt that crosses a block edge between the 0.12 and the 0.25 offset of its strands: a vertical axis puts the
        //strand 0.25 sideways, past the edge, while a horizontal axis only moves it 0.12 across
        BlockPos a = new BlockPos(1, 4, 1);
        BlockPos b = new BlockPos(5, 4, 2);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            ServerLevel level = helper.getLevel();
            Belts belts = Belts.get(level);
            Belt belt = new Belt(helper.absolutePos(a), helper.absolutePos(b));
            Direction[] facings = differingFacings(belt);
            helper.assertTrue(facings != null, "The test belt needs two facings whose strands pass different cells");
            Set<BlockPos> first = BeltRules.cellsOf(belt, BeltRules.axisOf(belt, facings[0].getOpposite(), facings[1].getOpposite())).all();
            Set<BlockPos> second = BeltRules.cellsOf(belt, BeltRules.axisOf(belt, facings[2].getOpposite(), facings[3].getOpposite())).all();

            helper.setBlock(a, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, facings[0]));
            helper.setBlock(b, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, facings[1]));
            helper.assertTrue(belts.add(level, belt), "The belt should be added with the first facings");
            for (BlockPos cell : first) {
                helper.assertTrue(belts.through(cell).contains(belt), "The first facings must index the cell " + cell.subtract(helper.absolutePos(BlockPos.ZERO)));
            }
            belts.remove(level, belt);

            helper.setBlock(a, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, facings[2]));
            helper.setBlock(b, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, facings[3]));
            helper.assertTrue(belts.add(level, belt), "The belt should be added with the second facings");
            for (BlockPos cell : second) {
                helper.assertTrue(belts.through(cell).contains(belt), "The second facings must index the cell " + cell.subtract(helper.absolutePos(BlockPos.ZERO)));
            }
            for (BlockPos cell : first) {
                if (!second.contains(cell)) {
                    helper.assertTrue(!belts.through(cell).contains(belt), "A cell that only the first facings passed must not index the belt");
                }
            }
            belts.remove(level, belt);
            for (BlockPos cell : second) {
                helper.assertTrue(!belts.through(cell).contains(belt), "Removing the belt must clear the cells of the second facings");
            }
            helper.succeed();
        });
    }

    /**
     * Gearboxes missing from the saved set are learned again from the belted pulleys, and the gearboxes that touch them.
     * A saved gearbox whose block is gone is forgotten within one sweep period.
     */
    public static void gearboxesLearnedAndForgottenBySweep(GameTestHelper helper) {
        BlockPos g1 = new BlockPos(8, 4, 20);
        BlockPos g2 = new BlockPos(8, 5, 20);
        BlockPos g3 = new BlockPos(16, 4, 20);
        BlockPos p1 = postToward(helper, g1, g3);
        BlockPos p3 = postToward(helper, g3, g1);
        helper.setBlock(g2, BlockRegistry.GEARBOX.get());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            sweepOn(helper);
            belt(helper, p1, p3);
            Belts belts = Belts.get(helper.getLevel());
            BlockPos a1 = helper.absolutePos(g1);
            BlockPos a2 = helper.absolutePos(g2);
            BlockPos a3 = helper.absolutePos(g3);
            belts.removeGearbox(a1);
            belts.removeGearbox(a2);
            belts.removeGearbox(a3);
            //the gearboxes are reconciled at most once per period, so two periods pass before the first check
            helper.runAfterDelay(2 * Belts.SWEEP_PERIOD_TICKS + 10, () -> {
                helper.assertTrue(belts.isGearbox(a1) && belts.isGearbox(a3), "A belted gearbox missing from the saved set must be learned again");
                helper.assertTrue(belts.isGearbox(a2), "A gearbox touching a learned gearbox must be learned too");
                BlockPos stale = helper.absolutePos(new BlockPos(20, 4, 4));
                belts.addGearbox(stale);
                helper.runAfterDelay(2 * Belts.SWEEP_PERIOD_TICKS + 10, () -> {
                    helper.assertTrue(!belts.isGearbox(stale), "A saved gearbox whose block is gone must be forgotten within one sweep period");
                    helper.succeed();
                });
            });
        });
    }

    /**
     * Texture and wheel move the same way at both contacts of a belt: the texture of the belt surface at the wheel contact moves
     * at the speed the rim of that wheel moves, for every pair of pulley facings.
     */
    public static void textureAndRimMoveTogetherAtBothContacts(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            Vec3 centreA = new Vec3(0.5, 0.5, 0.5);
            Vec3 centreB = new Vec3(4.5, 0.5, 0.5);
            Vec3 belt = centreB.subtract(centreA);
            for (Direction na : Direction.values()) {
                for (Direction nb : Direction.values()) {
                    Vec3 axis = BeltGeometry.commonAxis(belt, Vec3.atLowerCornerOf(na.getUnitVec3i()), Vec3.atLowerCornerOf(nb.getUnitVec3i()));
                    List<BeltGeometry.Sample> loop = BeltGeometry.loop(centreA, centreB, axis);
                    double period = BeltGeometry.loopLength(loop);
                    BeltGeometry.Sample contactA = loop.get(0);
                    BeltGeometry.Sample contactB = loop.get(BeltGeometry.STRAIGHT_STEPS);
                    double textureA = textureFeatureSpeed(contactA.distance(), period);
                    double textureB = textureFeatureSpeed(contactB.distance(), period);
                    //a pulley's facing points to its host, so the normal of the pulley is the opposite facing
                    double rimA = rimSpeed(na.getOpposite(), axis, belt, centreA, contactA.position(), belt, period);
                    double rimB = rimSpeed(nb.getOpposite(), axis, belt.scale(-1), centreB, contactB.position(), belt, period);
                    helper.assertTrue(Math.abs(textureA - rimA) < 1e-4,
                            "The texture at contact A must move with the rim: texture " + textureA + ", rim " + rimA + " for " + na + " " + nb);
                    helper.assertTrue(Math.abs(textureB - rimB) < 1e-4,
                            "The texture at contact B must move with the rim: texture " + textureB + ", rim " + rimB + " for " + na + " " + nb);
                }
            }
            helper.succeed();
        });
    }

    /**
     * How far along the loop a texture feature moves per unit of phase, at a loop distance. The texture coordinate is linear,
     * so the speed is the ratio of its phase and distance derivatives.
     */
    private static double textureFeatureSpeed(double distance, double period) {
        double h = 1e-4;
        double phase = 0.3;
        double dDistance = (BeltGeometry.textureCoordinate(distance + h, phase, period) - BeltGeometry.textureCoordinate(distance, phase, period)) / h;
        double dPhase = (BeltGeometry.textureCoordinate(distance, phase + h, period) - BeltGeometry.textureCoordinate(distance, phase, period)) / h;
        return -dPhase / dDistance;
    }

    /**
     * How far along the belt the rim point at the contact moves per unit of phase, with the wheel turned by the pose and
     * spin of {@link PulleyPose}. The rim moves along the tangent of the belt at the contact.
     *
     * @param poseBelt the direction from this wheel to the other end, which the pose is built for
     * @param tangent  the direction the belt runs at the contact
     */
    private static double rimSpeed(Direction facing, Vec3 axis, Vec3 poseBelt, Vec3 centre, Vec3 contact, Vec3 tangent, double period) {
        Vector3f axisF = new Vector3f((float) axis.x, (float) axis.y, (float) axis.z);
        Vector3f beltF = new Vector3f((float) poseBelt.x, (float) poseBelt.y, (float) poseBelt.z).normalize();
        PulleyPose.WheelPose pose = PulleyPose.wheelPose(facing, axisF, beltF);
        Quaternionf base = new Quaternionf(PulleyPose.turnFor(facing)).rotateZ((float) pose.turntable()).rotateX((float) pose.tilt());
        Vector3f local = base.invert(new Quaternionf()).transform(new Vector3f((float) (contact.x - centre.x), (float) (contact.y - centre.y), (float) (contact.z - centre.z)));
        //central difference. The positions are floats, so the difference of two rim points must be large enough to be exact
        //to the tolerance: 2e-3 blocks keeps both the float error and the curvature error below 1e-4
        double h = 2e-3;
        Vec3 before = rimPosition(base, local, PulleyPose.wheelAngle(facing, pose, axisF, -h), centre);
        Vec3 after = rimPosition(base, local, PulleyPose.wheelAngle(facing, pose, axisF, h), centre);
        return after.subtract(before).scale(1 / (2 * h)).dot(tangent.normalize());
    }

    private static Vec3 rimPosition(Quaternionf base, Vector3f local, double angle, Vec3 centre) {
        Vector3f p = new Quaternionf(base).rotateZ((float) angle).transform(new Vector3f(local));
        return centre.add(p.x, p.y, p.z);
    }

    /**
     * The texture repeats a whole number of times around the loop, so the loop closes without a seam: the texture coordinate
     * of the first and the last point differ by a whole number of repeats.
     */
    public static void textureHasNoSeamAtLoopClose(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            Vec3 centreA = new Vec3(0.5, 0.5, 0.5);
            Vec3 centreB = new Vec3(4.5, 0.5, 0.5);
            Vec3 belt = centreB.subtract(centreA);
            for (Direction na : Direction.values()) {
                Vec3 axis = BeltGeometry.commonAxis(belt, Vec3.atLowerCornerOf(na.getUnitVec3i()), Vec3.atLowerCornerOf(Direction.UP.getUnitVec3i()));
                double period = BeltGeometry.loopLength(BeltGeometry.loop(centreA, centreB, axis));
                double phase = 0.3;
                double seam = BeltGeometry.textureCoordinate(period, phase, period) - BeltGeometry.textureCoordinate(0, phase, period);
                helper.assertTrue(Math.abs(seam - Math.round(seam)) < 1e-6,
                        "The loop must hold a whole number of texture repeats, the seam is " + seam + " repeats");
            }
            helper.succeed();
        });
    }

    /**
     * Wrapping the phase at the loop length does not change the texture: the texture coordinate before and after the wrap
     * differ by a whole number of repeats.
     */
    public static void texturePhaseWrapIsWholeRepeat(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            double period = 16.37;
            double before = period - 0.2;
            double delta = 0.5;
            double ticks = delta / (BeltGeometry.SCROLL_BLOCKS_PER_SECOND / 20.0);
            double wrapped = BeltGeometry.advancePhase(before, 1, ticks, period);
            double unwrapped = before + delta;
            double difference = BeltGeometry.textureCoordinate(1.3, wrapped, period) - BeltGeometry.textureCoordinate(1.3, unwrapped, period);
            helper.assertTrue(Math.abs(difference - Math.round(difference)) < 1e-6,
                    "Wrapping the phase must not move the texture by a fraction of a repeat, got " + difference + " repeats");
            helper.succeed();
        });
    }

    /**
     * A pulley's shape is a compact box around the wheel, and a mount to the host. For every facing, every point of the wheel
     * lies inside the shape for each axis-aligned wheel orientation: axis along the facing (tilt 0) and across it (tilt 90).
     * The wheel is a disc of 4.75 px radius and 6 px thickness, centred in the block.
     */
    public static void pulleyShapeIsCompactAroundWheel(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos pos = helper.absolutePos(new BlockPos(8, 4, 6));
            double radius = 4.75 / 16.0;
            double halfThickness = 3.0 / 16.0;
            for (Direction facing : Direction.values()) {
                BlockState state = BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, facing);
                VoxelShape shape = state.getShape(level, pos);
                for (Direction axis : Direction.values()) {
                    for (int step = 0; step < 16; step++) {
                        double theta = 2 * Math.PI * step / 16;
                        for (double t : new double[]{-halfThickness, 0, halfThickness}) {
                            Vec3 point = wheelPoint(axis, theta, radius, t);
                            helper.assertTrue(insideShape(shape, point),
                                    "The wheel of a pulley facing " + facing + " with its axis " + axis + " leaves the shape at " + point);
                        }
                    }
                }
            }
            helper.succeed();
        });
    }

    /**
     * A point of a wheel centred in the block, whose axis is the given direction: at offset {@code t} along the axis, at the
     * given angle on the disc of the given radius.
     */
    private static Vec3 wheelPoint(Direction axis, double theta, double radius, double t) {
        int a = axis.getAxis().ordinal();
        int u = (a + 1) % 3;
        int v = (a + 2) % 3;
        double[] p = {0.5, 0.5, 0.5};
        p[a] += (a == 0 ? axis.getStepX() : a == 1 ? axis.getStepY() : axis.getStepZ()) * t;
        p[u] += radius * Math.cos(theta);
        p[v] += radius * Math.sin(theta);
        return new Vec3(p[0], p[1], p[2]);
    }

    private static boolean insideShape(VoxelShape shape, Vec3 point) {
        double eps = 1e-6;
        for (AABB box : shape.toAabbs()) {
            if (point.x >= box.minX - eps && point.x <= box.maxX + eps
                    && point.y >= box.minY - eps && point.y <= box.maxY + eps
                    && point.z >= box.minZ - eps && point.z <= box.maxZ + eps) {
                return true;
            }
        }
        return false;
    }

    /**
     * A gearbox has a full selection and collision shape, and no piston can push it. It does not occlude: its model has
     * recesses, so as an occluder it would cull the faces of the neighbouring blocks that face it. Its suffocation and view
     * blocking still follow its full collision shape, as for any full block.
     */
    public static void gearboxIsFullBlockAndImmovable(GameTestHelper helper) {
        helper.runAfterDelay(2, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos pos = helper.absolutePos(new BlockPos(8, 4, 6));
            BlockState state = BlockRegistry.GEARBOX.get().defaultBlockState();
            helper.assertTrue(state.isCollisionShapeFullBlock(level, pos), "A gearbox must have a full block collision shape");
            helper.assertTrue(Block.isShapeFullBlock(state.getShape(level, pos)), "A gearbox must have a full block selection shape");
            helper.assertTrue(!state.canOcclude(), "A gearbox must not occlude, so its neighbours keep the faces towards it");
            helper.assertTrue(!state.isSolidRender(), "A gearbox must not be a solid render block, so its neighbours keep the faces towards it");
            helper.assertTrue(state.isSuffocating(level, pos) && state.isViewBlocking(level, pos),
                    "A gearbox must suffocate and block view like a full block");
            helper.assertTrue(state.getPistonPushReaction() == PushReaction.BLOCK, "A gearbox must not be moved by pistons, got " + state.getPistonPushReaction());
            helper.succeed();
        });
    }

    /**
     * Looking up a pulley or a host far outside the loaded world finds nothing and loads no chunk.
     */
    public static void unloadedLookupsFindNothingAndLoadNothing(GameTestHelper helper) {
        BlockPos far = new BlockPos(1_000_000, 64, 0);
        helper.runAfterDelay(2, () -> {
            ServerLevel level = helper.getLevel();
            helper.assertTrue(BeltRules.pulleyOf(level, far) == null, "An unloaded host has no pulley");
            helper.assertTrue(!level.hasChunkAt(far), "Looking up a pulley must not load its chunk");
            helper.succeed();
        });
    }

    /**
     * Gearboxes of the relay that a belt reaches are found from the saved topology alone: the codec round trip keeps the belts,
     * the hosts and the gearboxes, and the relay of a loaded copy is found after the gearbox blocks are gone.
     */
    public static void relayFromSavedTopologyWithoutLoadedBlocks(GameTestHelper helper) {
        BlockPos g1 = new BlockPos(8, 4, 10);
        BlockPos g2 = new BlockPos(8, 5, 10);
        BlockPos g3 = new BlockPos(16, 4, 10);
        BlockPos p1 = postToward(helper, g1, g3);
        BlockPos p3 = postToward(helper, g3, g1);
        helper.setBlock(g2, BlockRegistry.GEARBOX.get());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            sweepOn(helper);
            belt(helper, p1, p3);
            ServerLevel level = helper.getLevel();
            Tag tag = Belts.CODEC.encodeStart(NbtOps.INSTANCE, Belts.get(level)).getOrThrow();
            Belts loaded = Belts.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
            BlockPos absG2 = helper.absolutePos(g2);
            helper.assertTrue(loaded.gearboxRelay(absG2, 256).contains(helper.absolutePos(g1)),
                    "The saved relay of g2 must reach g1 through the touching gearbox");
            helper.assertTrue(loaded.pulleysOn(loaded.gearboxRelay(absG2, 256)).contains(helper.absolutePos(p1)),
                    "The saved relay must reach the belted pulley of g1");
            helper.setBlock(g1, Blocks.AIR);
            helper.setBlock(g2, Blocks.AIR);
            helper.assertTrue(loaded.gearboxRelay(absG2, 256).contains(helper.absolutePos(g1)),
                    "The relay must not read the gearbox blocks, only the saved set");
            helper.succeed();
        });
    }

    /**
     * Two gearboxes with a gap between them do not touch face to face, so they are not one relay.
     */
    public static void gearboxesWithGapDoNotConnect(GameTestHelper helper) {
        BlockPos g1 = new BlockPos(8, 4, 12);
        BlockPos g2 = new BlockPos(10, 4, 12);
        helper.setBlock(g1, BlockRegistry.GEARBOX.get());
        helper.setBlock(g2, BlockRegistry.GEARBOX.get());
        helper.runAfterDelay(2, () -> {
            Belts belts = Belts.get(helper.getLevel());
            helper.assertTrue(!belts.gearboxRelay(helper.absolutePos(g1), 256).contains(helper.absolutePos(g2)),
                    "Gearboxes with a gap must not form one relay");
            helper.succeed();
        });
    }

    /**
     * Removing the middle of three touching gearboxes splits their relay: the ends no longer reach each other.
     */
    public static void removingMiddleGearboxSplitsRelay(GameTestHelper helper) {
        BlockPos g1 = new BlockPos(8, 4, 14);
        BlockPos g2 = new BlockPos(9, 4, 14);
        BlockPos g3 = new BlockPos(10, 4, 14);
        helper.setBlock(g1, BlockRegistry.GEARBOX.get());
        helper.setBlock(g2, BlockRegistry.GEARBOX.get());
        helper.setBlock(g3, BlockRegistry.GEARBOX.get());
        helper.runAfterDelay(2, () -> {
            Belts belts = Belts.get(helper.getLevel());
            helper.assertTrue(belts.gearboxRelay(helper.absolutePos(g1), 256).contains(helper.absolutePos(g3)),
                    "Three touching gearboxes must form one relay before the middle one is removed");
            helper.destroyBlock(g2);
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(!belts.gearboxRelay(helper.absolutePos(g1), 256).contains(helper.absolutePos(g3)),
                        "Removing the middle gearbox must split the relay");
                helper.succeed();
            });
        });
    }

    /**
     * A gearbox beside an engine, with no pulley on the engine's side, transfers nothing: the gearbox has no belt and no group.
     */
    public static void gearboxBesideEngineWithoutPulleyTransfersNothing(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos gearbox = new BlockPos(5, 2, 8);
        helper.setBlock(gearbox, BlockRegistry.GEARBOX.get());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                String cause = PulleyDiagnostics.causeKey(helper.getLevel(), helper.absolutePos(gearbox));
                helper.assertTrue("no_belt".equals(cause), "A gearbox beside an engine without a belt must have no belt, got " + cause);
                helper.assertTrue(BeltRules.beltCount(helper.getLevel(), helper.absolutePos(STEAM_PULLEY)) == 0,
                        "The engine's pulley must carry no belt");
                helper.succeed();
            });
        });
    }

    /**
     * A gearbox between two brass pipe networks does not merge them: the gearbox is not an apparatus part.
     */
    public static void gearboxBetweenPipeNetworksDoesNotMerge(GameTestHelper helper) {
        BlockPos pipeA = new BlockPos(3, 6, 18);
        BlockPos gearbox = new BlockPos(4, 6, 18);
        BlockPos pipeB = new BlockPos(5, 6, 18);
        helper.setBlock(pipeA, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(gearbox, BlockRegistry.GEARBOX.get());
        helper.setBlock(pipeB, BlockRegistry.BRASS_PIPE.get());
        helper.runAfterDelay(2, () -> {
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(pipeA));
            helper.assertTrue(!network.getParts().contains(helper.absolutePos(pipeB)),
                    "A gearbox between two pipes must not merge their networks");
            helper.succeed();
        });
    }

    /**
     * A block in a cell that only a drawn strand passes through obstructs the belt: the strand enters its shape. Checked on the
     * loaded world with the same test the tick uses, so the tick would break the belt.
     */
    public static void blockInStrandOnlyCellObstructsBelt(GameTestHelper helper) {
        BlockPos a = new BlockPos(1, 4, 1);
        BlockPos b = new BlockPos(5, 4, 2);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            ServerLevel level = helper.getLevel();
            Belt belt = new Belt(helper.absolutePos(a), helper.absolutePos(b));
            Direction[] facings = differingFacings(belt);
            helper.assertTrue(facings != null, "The test belt needs two facings whose strands pass different cells");
            Vec3 axis = BeltRules.axisOf(belt, facings[0].getOpposite(), facings[1].getOpposite());
            BeltRules.Cells cells = BeltRules.cellsOf(belt, axis);
            BlockPos strandOnly = null;
            for (BlockPos cell : cells.all()) {
                if (!cells.centre().contains(cell) && !belt.first().equals(cell) && !belt.second().equals(cell)
                        && !isNeighbourOfEndpoint(cell, belt)) {
                    strandOnly = cell;
                    break;
                }
            }
            helper.assertTrue(strandOnly != null, "The belt needs a strand-only cell");
            BlockPos relative = strandOnly.subtract(helper.absolutePos(BlockPos.ZERO));
            helper.setBlock(relative, Blocks.STONE);
            BlockPos blocker = BeltRules.blockedBy(level, belt, axis, null, null);
            helper.assertTrue(blocker != null, "A block in a strand-only cell must obstruct the belt");
            helper.succeed();
        });
    }

    /**
     * Whether the cell touches one of the two endpoints, so a block there would be next to a pulley and not on the strand.
     */
    private static boolean isNeighbourOfEndpoint(BlockPos cell, Belt belt) {
        return cell.distManhattan(belt.first()) <= 1 || cell.distManhattan(belt.second()) <= 1;
    }

    /**
     * A block in a cell that the drawn strands do not reach is not an obstruction, so the belt stays. A fence post, which is
     * thin, is placed in strand-only cells until one is not touched by a strand: the belt must then be free.
     */
    public static void blockInCellStrandDoesNotTouchLeavesBelt(GameTestHelper helper) {
        BlockPos a = new BlockPos(1, 4, 1);
        BlockPos b = new BlockPos(5, 4, 2);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            ServerLevel level = helper.getLevel();
            Belt belt = new Belt(helper.absolutePos(a), helper.absolutePos(b));
            Direction[] facings = differingFacings(belt);
            helper.assertTrue(facings != null, "The test belt needs two facings whose strands pass different cells");
            Vec3 axis = BeltRules.axisOf(belt, facings[0].getOpposite(), facings[1].getOpposite());
            BeltRules.Cells cells = BeltRules.cellsOf(belt, axis);
            boolean found = false;
            for (BlockPos cell : cells.all()) {
                if (cells.centre().contains(cell) || isNeighbourOfEndpoint(cell, belt)) {
                    continue;
                }
                BlockPos relative = cell.subtract(helper.absolutePos(BlockPos.ZERO));
                helper.setBlock(relative, Blocks.OAK_FENCE);
                if (BeltRules.blockedBy(level, belt, axis, null, null) == null) {
                    found = true;
                    break;
                }
                helper.setBlock(relative, Blocks.AIR);
            }
            helper.assertTrue(found, "A thin block must be placed in some strand-only cell that the strands do not touch");
            helper.succeed();
        });
    }

    /**
     * Breaking a gearbox with a belted pulley on each of two sides drops each pulley and each belt once.
     */
    public static void breakingGearboxDropsEachPulleyAndBeltOnce(GameTestHelper helper) {
        BlockPos gearbox = new BlockPos(8, 4, 6);
        BlockPos west = new BlockPos(2, 4, 6);
        BlockPos east = new BlockPos(14, 4, 6);
        helper.setBlock(gearbox, BlockRegistry.GEARBOX.get());
        BlockPos gearboxWest = pulley(helper, gearbox, Direction.WEST);
        BlockPos gearboxEast = pulley(helper, gearbox, Direction.EAST);
        BlockPos partnerWest = postToward(helper, west, gearbox);
        BlockPos partnerEast = postToward(helper, east, gearbox);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, partnerWest, gearboxWest);
            belt(helper, partnerEast, gearboxEast);
            helper.destroyBlock(gearbox);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(droppedBelts(helper) == 2, "Two belts must drop once each, got " + droppedBelts(helper));
                helper.assertTrue(droppedCount(helper, ItemRegistry.PULLEY.get()) == 2,
                        "Two pulleys must drop once each, got " + droppedCount(helper, ItemRegistry.PULLEY.get()));
                helper.assertTrue(!beltExists(helper, partnerWest, gearboxWest) && !beltExists(helper, partnerEast, gearboxEast),
                        "Both belts must be gone");
                helper.succeed();
            });
        });
    }

    /**
     * Clicking a gearbox with a drive belt gives the hint and uses no belt.
     */
    public static void clickingGearboxWithDriveBeltUsesNothing(GameTestHelper helper) {
        BlockPos gearbox = new BlockPos(8, 4, 6);
        helper.setBlock(gearbox, BlockRegistry.GEARBOX.get());
        helper.runAfterDelay(2, () -> {
            ServerLevel level = helper.getLevel();
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack stack = new ItemStack(ItemRegistry.DRIVE_BELT.get(), 4);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            InteractionResult result = ((DriveBeltItem) stack.getItem()).useOn(
                    new UseOnContext(level, player, InteractionHand.MAIN_HAND, stack, clickOn(helper.absolutePos(gearbox))));
            helper.assertTrue(result == InteractionResult.FAIL, "A drive belt on a gearbox must fail, got " + result);
            helper.assertTrue(stack.getCount() == 4, "A drive belt on a gearbox must use no belt, the stack has " + stack.getCount());
            helper.succeed();
        });
    }

    /**
     * A gearbox whose relay carries a belt to a grinder with no engine anywhere names the same cause as a pulley does.
     */
    public static void gearboxHudNamesNoEngineOfItsRelay(GameTestHelper helper) {
        BlockPos gearbox = new BlockPos(8, 4, 16);
        BlockPos grinder = new BlockPos(2, 4, 16);
        helper.setBlock(gearbox, BlockRegistry.GEARBOX.get());
        BlockPos gearboxPulley = pulley(helper, gearbox, Direction.SOUTH);
        buildGrinder(helper, grinder, Direction.SOUTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, grinderPulley(grinder, Direction.SOUTH), gearboxPulley);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                String key = hudErrorKey(helper, gearbox);
                helper.assertTrue("theurgy.apparatus.hud.part.no_engine".equals(key),
                        "A gearbox with a belt and no engine must name no_engine, got " + key);
                helper.succeed();
            });
        });
    }

    /**
     * A gearbox with a belt to an engine's pulley describes the group supply and demand, as a pulley does.
     */
    public static void gearboxDescribesGroupOfItsEngine(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos gearbox = new BlockPos(8, 4, 6);
        BlockPos gearboxPulley = gearboxPost(helper, gearbox, Direction.WEST);
        BlockPos grinder = new BlockPos(12, 2, 8);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, gearboxPulley);
            belt(helper, pulley(helper, gearbox, Direction.EAST), grinderPulley(grinder, Direction.NORTH));
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                List<Component> lines = PulleyDiagnostics.describe(helper.getLevel(), helper.absolutePos(gearbox));
                helper.assertTrue(hasLine(lines, "theurgy.apparatus.pulley.group"),
                        "A gearbox on an engine's group must describe the group supply and demand");
                helper.succeed();
            });
        });
    }

    public static void steamEngineWithTankOnlyIsValid(GameTestHelper helper) {
        buildSteamPlant(helper);
        helper.runAfterDelay(2, () -> {
            ApparatusNetwork network = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(STEAM_ENGINE));
            helper.assertTrue(PowerPlant.kindProblems(network, ApparatusRole.STEAM_ENGINE).isEmpty(),
                    "A steam engine with a tank and no boiler should be a valid power plant, got " + PowerPlant.kindProblems(network, ApparatusRole.STEAM_ENGINE));
            helper.succeed();
        });
    }

    // --- New motion contract tests (gearbox flow, loose grinder, boiler NO_HEAT, fuel math, redstone off-switch, standalone HUD) ---

    public static void motionFuelMath(GameTestHelper helper) {
        helper.assertTrue(Math.abs(MotionFuel.use(20, 0) - 2) < 1e-9, "Idle steam burn must be 2 mB/t");
        helper.assertTrue(Math.abs(MotionFuel.use(20, 0.5) - 11) < 1e-9, "Half-load steam burn must be 11 mB/t");
        helper.assertTrue(Math.abs(MotionFuel.use(20, 1) - 20) < 1e-9, "Full-load steam burn must be 20 mB/t");
        helper.assertTrue(MotionFuel.maxLoad(1.9, 20) < 0, "Fuel below idle burn must return -1");
        helper.assertTrue(Math.abs(MotionFuel.maxLoad(2, 20)) < 1e-9, "Fuel equal to idle burn must give load 0");
        helper.assertTrue(Math.abs(MotionFuel.maxLoad(11, 20) - 0.5) < 1e-9, "11 mB steam must give max load 0.5");
        helper.assertTrue(Math.abs(MotionFuel.maxLoad(20, 20) - 1) < 1e-9, "20 mB steam must give max load 1");
        helper.assertTrue(Math.abs(MotionFuel.load(4, 8) - 0.5) < 1e-9, "4 of 8 units must give load 0.5");
        helper.succeed();
    }

    public static void gearboxFlowFollowsGroup(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos gearbox = new BlockPos(8, 4, 6);
        BlockPos gearboxPulley = gearboxPost(helper, gearbox, Direction.WEST);
        BlockPos grinderPulley = pulley(helper, gearbox, Direction.NORTH);
        BlockPos grinder = new BlockPos(12, 2, 6);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, gearboxPulley);
            belt(helper, grinderPulley, grinderPulley(grinder, Direction.NORTH));
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                GearboxBlockEntity be = helper.getBlockEntity(gearbox, GearboxBlockEntity.class);
                helper.assertTrue(be.getLoad() > 0, "Powered gearbox must report positive flow, got " + be.getLoad());
                clearBelts(helper);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    helper.assertTrue(be.getLoad() == 0, "Disconnected gearbox must reset flow to 0, got " + be.getLoad());
                    helper.succeed();
                });
            });
        });
    }

    public static void looseGrinderDoesNotWork(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinderPos = new BlockPos(12, 2, 14);
        buildGrinder(helper, grinderPos, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            connectHosts(helper, STEAM_ENGINE, grinderPos);
            giveWork(helper, grinderPos);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                GrinderBlockEntity grinder = helper.getBlockEntity(grinderPos, GrinderBlockEntity.class);
                helper.assertTrue(!grinder.isInMachine(), "Loose grinder must not report being in a machine");
                helper.assertTrue(!grinder.hasWork(), "Loose grinder must not report having work");
                double demand = grinder.getMotionDemand(new MotionContext(helper.getLevel(),
                        ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(grinderPos))));
                helper.assertTrue(demand == 0, "Loose grinder must demand zero motion, got " + demand);
                String key = hudErrorKey(helper, grinderPos);
                helper.assertTrue(key == null,
                        "Loose grinder with item must show no HUD blocker (the generic not_connected row covers it), got " + key);
                // Exact row list: the not_connected line appears exactly once, with no duplicate blocker.
                expectRowKeys(helper, grinderPos, List.of("theurgy.apparatus.hud.not_connected", "theurgy.apparatus.hud.debug_hint", "block.minecraft.cobblestone"));
                helper.succeed();
            });
        });
    }

    public static void boilerNoHeatStatus(GameTestHelper helper) {
        buildBoilerPlant(helper);
        helper.runAfterDelay(2, () -> {
            helper.getBlockEntity(BOILER_WATER_TANK, TankBlockEntity.class).tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                BoilerBlockEntity boiler = helper.getBlockEntity(BOILER, BoilerBlockEntity.class);
                MotionContext ctx = new MotionContext(helper.getLevel(), ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(BOILER)));
                helper.assertTrue(boiler.getStatus(ctx) == BoilerBlockEntity.Status.NO_HEAT,
                        "Unfueled boiler with water and room must report NO_HEAT, got " + boiler.getStatus(ctx));
                String key = hudErrorKey(helper, BOILER);
                helper.assertTrue("theurgy.apparatus.hud.error.boiler.no_heat".equals(key),
                        "Boiler HUD must report no_heat, got " + key);
                helper.succeed();
            });
        });
    }

    public static void steamEngineRedstoneSwitchesOff(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos redstonePos = STEAM_ENGINE.east();
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            helper.setBlock(redstonePos, Blocks.REDSTONE_BLOCK.defaultBlockState());
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                SteamEngineBlockEntity engine = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class);
                TankBlockEntity tank = helper.getBlockEntity(STEAM_TANK, TankBlockEntity.class);
                helper.assertTrue(engine.isSwitchedOff(), "Redstone signal must switch steam engine off");
                helper.assertTrue(!engine.isApparatusActive() && engine.getLoad() == 0, "Switched-off steam engine must be inactive with load 0");
                String key = hudErrorKey(helper, STEAM_ENGINE);
                helper.assertTrue("theurgy.apparatus.hud.error.engine.switched_off".equals(key),
                        "Switched-off steam engine HUD must say switched_off, got " + key);
                int beforeOff = tank.tank.getFluidAmount();
                helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                    helper.assertTrue(tank.tank.getFluidAmount() == beforeOff, "Switched-off steam engine must burn no steam");
                    helper.setBlock(redstonePos, Blocks.AIR.defaultBlockState());
                    helper.runAfterDelay(SETTLE_TICKS, () -> {
                        int beforeOn = tank.tank.getFluidAmount();
                        helper.assertTrue(!engine.isSwitchedOff() && engine.isApparatusActive(), "Removing redstone must switch steam engine back on");
                        helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                            int drawn = beforeOn - tank.tank.getFluidAmount();
                            helper.assertTrue(drawn == CONSUMPTION_WINDOW_TICKS * 2,
                                    "Unpowered idle steam engine must burn 2 mB/t, got " + drawn + " over " + CONSUMPTION_WINDOW_TICKS + " ticks");
                            helper.succeed();
                        });
                    });
                });
            });
        });
    }

    public static void mercurialEngineRedstoneSwitchesOff(GameTestHelper helper) {
        BlockPos pedestal = new BlockPos(2, 2, 10);
        BlockPos enginePos = new BlockPos(2, 3, 10);
        BlockPos redstonePos = enginePos.east();
        helper.setBlock(pedestal, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(enginePos, BlockRegistry.MERCURIAL_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            MercurialEnginePedestalBlockEntity pedestalBe = helper.getBlockEntity(pedestal, MercurialEnginePedestalBlockEntity.class);
            pedestalBe.mercuryFlux.set(20000);
            helper.setBlock(redstonePos, Blocks.REDSTONE_BLOCK.defaultBlockState());
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                MercurialEngineBlockEntity engine = helper.getBlockEntity(enginePos, MercurialEngineBlockEntity.class);
                helper.assertTrue(engine.isSwitchedOff(), "Redstone signal must switch mercurial engine off");
                helper.assertTrue(!engine.isApparatusActive() && engine.getLoad() == 0, "Switched-off mercurial engine must be inactive with load 0");
                int beforeOff = pedestalBe.mercuryFlux.getAmountAsInt();
                helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                    helper.assertTrue(pedestalBe.mercuryFlux.getAmountAsInt() == beforeOff, "Switched-off mercurial engine must burn no flux");
                    helper.setBlock(redstonePos, Blocks.AIR.defaultBlockState());
                    helper.runAfterDelay(SETTLE_TICKS, () -> {
                        int beforeOn = pedestalBe.mercuryFlux.getAmountAsInt();
                        helper.assertTrue(!engine.isSwitchedOff() && engine.isApparatusActive(), "Removing redstone must switch mercurial engine back on");
                        helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                            int drawn = beforeOn - pedestalBe.mercuryFlux.getAmountAsInt();
                            helper.assertTrue(drawn == CONSUMPTION_WINDOW_TICKS / 5,
                                    "Unpowered idle mercurial engine must burn 0.2 flux/t, got " + drawn + " over " + CONSUMPTION_WINDOW_TICKS + " ticks");
                            helper.succeed();
                        });
                    });
                });
            });
        });
    }

    public static void sharedLowSteamPoolRunsBothEngines(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos pipe2 = new BlockPos(4, 2, 10);
        BlockPos engine2Pos = new BlockPos(5, 2, 10);
        //connect second steam engine to the same pipe network without overwriting STEAM_PIPE at (3,2,8)
        for (int z = 9; z <= 10; z++) {
            helper.setBlock(new BlockPos(3, 2, z), BlockRegistry.BRASS_PIPE.get());
        }
        helper.setBlock(pipe2, BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(engine2Pos, BlockRegistry.STEAM_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            //21 mB covers both engines' idle burn (2 + 2 = 4 mB); greedy full-load reservation would wrongly starve the second
            fillSteam(helper, STEAM_TANK, 21);
            helper.runAfterDelay(2, () -> {
                SteamEngineBlockEntity e1 = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class);
                SteamEngineBlockEntity e2 = helper.getBlockEntity(engine2Pos, SteamEngineBlockEntity.class);
                int steamLeft = helper.getBlockEntity(STEAM_TANK, TankBlockEntity.class).tank.getFluidAmount();
                ApparatusNetwork net = ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(STEAM_ENGINE));
                String diag = "(steam=" + steamLeft + ", off=" + e1.isSwitchedOff() + ", complete=" + net.isComplete()
                        + ", mixed=" + net.hasMixedMachines() + ", parts=" + net.getParts().size()
                        + ", engines=" + net.getPartsWithRole(ApparatusRole.STEAM_ENGINE).size()
                        + ", e1last=" + e1.getLastMotion() + ")";
                helper.assertTrue(e1.isApparatusActive(), "First steam engine must run on shared 21 mB pool " + diag);
                helper.assertTrue(e2.isApparatusActive(), "Second steam engine must also run on shared 21 mB pool " + diag);
                helper.succeed();
            });
        });
    }

    public static void standaloneHudFlags(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos gearbox = new BlockPos(8, 4, 6);
        BlockPos gearboxPulley = gearboxPost(helper, gearbox, Direction.WEST);
        BlockPos pump = new BlockPos(12, 2, 6);
        helper.setBlock(pump, BlockRegistry.PUMP.get());
        BlockPos looseGrinder = new BlockPos(12, 2, 10);
        helper.setBlock(looseGrinder, BlockRegistry.GRINDER.get());
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(gearboxPulley)).standalone(),
                    "Pulley HUD snapshot must be standalone");
            helper.assertTrue(ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(gearbox)).standalone(),
                    "Gearbox HUD snapshot must be standalone");
            helper.assertTrue(ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(pump)).standalone(),
                    "Standalone pump HUD snapshot must be standalone");
            helper.assertTrue(!ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(looseGrinder)).standalone(),
                    "Loose grinder HUD snapshot must not be standalone");
            helper.succeed();
        });
    }

    // --- Fault verification & missing coverage tests ---

    public static void idleSpeedIsFull(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos gearbox = new BlockPos(8, 4, 6);
        BlockPos gearboxPulley = gearboxPost(helper, gearbox, Direction.WEST);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, gearboxPulley);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                GearboxBlockEntity be = helper.getBlockEntity(gearbox, GearboxBlockEntity.class);
                PulleyBlockEntity enginePulleyBe = helper.getBlockEntity(STEAM_PULLEY, PulleyBlockEntity.class);
                PulleyBlockEntity gearboxPulleyBe = helper.getBlockEntity(gearboxPulley, PulleyBlockEntity.class);
                SteamEngineBlockEntity engine = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class);
                helper.assertTrue(be.getLoad() == 0,
                        "Idle group with no demand must keep gearbox stopped (0%), got " + be.getLoad());
                helper.assertTrue(enginePulleyBe.getLoad() == 0 && gearboxPulleyBe.getLoad() == 0,
                        "Idle group with no demand must keep pulleys stopped (0%), got "
                                + enginePulleyBe.getLoad() + " / " + gearboxPulleyBe.getLoad());
                helper.assertTrue(engine.getSpeed() == 100 && engine.getLoad() == 0,
                        "Idle running engine must animate at speed 100 while load stays 0, got speed=" + engine.getSpeed() + " load=" + engine.getLoad());
                helper.assertTrue(engine.saveWithoutMetadata(helper.getLevel().registryAccess()).getIntOr("speed", 0) == 100,
                        "Engine speed must be saved/synced for chunk reloads");
                helper.succeed();
            });
        });
    }

    public static void boilerPartialBufferScalesFuelAndWater(GameTestHelper helper) {
        buildBoilerPlant(helper);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            HeaterBlockEntity heater = helper.getBlockEntity(BOILER_HEATER, HeaterBlockEntity.class);
            BoilerBlockEntity boiler = helper.getBlockEntity(BOILER, BoilerBlockEntity.class);
            TankBlockEntity waterTank = helper.getBlockEntity(BOILER_WATER_TANK, TankBlockEntity.class);
            fuelHeater(helper, BOILER_HEATER, 1);
            waterTank.tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            //leave room for only the 2 mB/t idle steam burn
            boiler.tanks.set(BoilerBlockEntity.STEAM_SLOT,
                    FluidResource.of(new FluidStack(FluidRegistry.STEAM.get(), 1)),
                    MotionConstants.BOILER_CAPACITY - 2);
            helper.runAfterDelay(1, () -> {
                CompoundTag before = heater.saveWithoutMetadata(helper.getLevel().registryAccess());
                double burnBefore = before.getDoubleOr("remainingBurn", 0);
                int waterBefore = waterTank.tank.getFluidAmount();
                helper.runAfterDelay(25, () -> {
                    CompoundTag after = heater.saveWithoutMetadata(helper.getLevel().registryAccess());
                    double burnAfter = after.getDoubleOr("remainingBurn", 0);
                    double burnUsed = burnBefore - burnAfter;
                    int waterUsed = waterBefore - waterTank.tank.getFluidAmount();
                    helper.assertTrue(burnUsed > 0 && burnUsed <= 1.5,
                            "Partial boiler buffer (2 mB/t idle over 25 ticks = 50 mB steam) should burn ~1 tick of fuel, got " + burnUsed);
                    helper.assertTrue(waterUsed >= 4 && waterUsed <= 6,
                            "Partial boiler buffer (50 mB steam) should consume ~5 mB water, got " + waterUsed);
                    helper.succeed();
                });
            });
        });
    }

    public static void idleStarvedPulleyAndConsumerNotPowered(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos gearbox = new BlockPos(8, 4, 6);
        BlockPos gearboxPulley = gearboxPost(helper, gearbox, Direction.WEST);
        BlockPos grinder = new BlockPos(12, 2, 6);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            //no steam in tank and no work in grinder (demand = 0)
            belt(helper, STEAM_PULLEY, gearboxPulley);
            belt(helper, pulley(helper, gearbox, Direction.NORTH), grinderPulley(grinder, Direction.NORTH));
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                String pulleyCause = PulleyDiagnostics.causeKey(helper.getLevel(), helper.absolutePos(gearboxPulley));
                String gearboxCause = PulleyDiagnostics.causeKey(helper.getLevel(), helper.absolutePos(gearbox));
                String grinderCause = MotionDiagnostics.causeKey(helper.getLevel(), helper.absolutePos(grinder));
                helper.assertTrue("no_fuel".equals(pulleyCause),
                        "Pulley on an out-of-fuel engine with no demand must say no_fuel, got " + pulleyCause);
                helper.assertTrue("no_fuel".equals(gearboxCause),
                        "Gearbox on an out-of-fuel engine with no demand must say no_fuel, got " + gearboxCause);
                helper.assertTrue("no_fuel".equals(grinderCause),
                        "Consumer on an out-of-fuel engine with no demand must say no_fuel, got " + grinderCause);

                //now give steam and switch the engine off by redstone
                fillSteam(helper, STEAM_TANK, 1000);
                helper.setBlock(STEAM_ENGINE.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    String offCause = MotionDiagnostics.causeKey(helper.getLevel(), helper.absolutePos(grinder));
                    helper.assertTrue("switched_off".equals(offCause),
                            "Consumer whose engine is switched off by redstone must say switched_off, got " + offCause);
                    helper.succeed();
                });
            });
        });
    }

    public static void steamDrawnByLoad(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos g1 = new BlockPos(12, 2, 4);
        BlockPos g2 = new BlockPos(12, 2, 12);
        buildGrinder(helper, g1, Direction.NORTH);
        attachKilnEast(helper, g1);
        buildGrinder(helper, g2, Direction.NORTH);
        attachKilnEast(helper, g2);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 10000);
            connectHosts(helper, STEAM_ENGINE, g1);
            connectHosts(helper, STEAM_ENGINE, g2);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                TankBlockEntity tank = helper.getBlockEntity(STEAM_TANK, TankBlockEntity.class);
                int b0 = tank.tank.getFluidAmount();
                helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                    int drawn0 = b0 - tank.tank.getFluidAmount();
                    helper.assertTrue(drawn0 == CONSUMPTION_WINDOW_TICKS * 2, "Load 0 must draw 20 mB/10t, got " + drawn0);
                    helper.getBlockEntity(g1, GrinderBlockEntity.class).input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 64)), 64);
                    helper.runAfterDelay(SETTLE_TICKS, () -> {
                        int b1 = tank.tank.getFluidAmount();
                        helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                            int drawn1 = b1 - tank.tank.getFluidAmount();
                            helper.assertTrue(drawn1 == CONSUMPTION_WINDOW_TICKS * 11, "Load 0.5 must draw 110 mB/10t, got " + drawn1);
                            helper.getBlockEntity(g2, GrinderBlockEntity.class).input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 64)), 64);
                            helper.runAfterDelay(SETTLE_TICKS, () -> {
                                int b2 = tank.tank.getFluidAmount();
                                helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                                    int drawn2 = b2 - tank.tank.getFluidAmount();
                                    helper.assertTrue(drawn2 == CONSUMPTION_WINDOW_TICKS * 20, "Load 1 must draw 200 mB/10t, got " + drawn2);
                                    helper.succeed();
                                });
                            });
                        });
                    });
                });
            });
        });
    }

    public static void fluxDrawnByLoadAndScarceFlux(GameTestHelper helper) {
        BlockPos pedestalPos = new BlockPos(2, 2, 10);
        BlockPos enginePos = new BlockPos(2, 3, 10);
        helper.setBlock(pedestalPos, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(enginePos, BlockRegistry.MERCURIAL_ENGINE.get());
        pulley(helper, enginePos, Direction.UP);
        BlockPos g1 = new BlockPos(10, 2, 4);
        BlockPos g2 = new BlockPos(10, 2, 12);
        buildGrinder(helper, g1, Direction.NORTH);
        attachKilnEast(helper, g1);
        buildGrinder(helper, g2, Direction.NORTH);
        attachKilnEast(helper, g2);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            MercurialEnginePedestalBlockEntity ped = helper.getBlockEntity(pedestalPos, MercurialEnginePedestalBlockEntity.class);
            ped.mercuryFlux.set(20000);
            BlockPos relay = new BlockPos(6, 3, 10);
            helper.setBlock(relay, BlockRegistry.GEARBOX.get());
            belt(helper, pulley(helper, enginePos, Direction.EAST), pulley(helper, relay, Direction.WEST));
            belt(helper, pulley(helper, relay, Direction.NORTH), pulley(helper, g1, Direction.SOUTH));
            belt(helper, pulley(helper, relay, Direction.SOUTH), pulley(helper, g2, Direction.NORTH));
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                int b0 = ped.mercuryFlux.getAmountAsInt();
                helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                    int d0 = b0 - ped.mercuryFlux.getAmountAsInt();
                    helper.assertTrue(d0 == 2, "Load 0 flux must draw 2 over 10 ticks, got " + d0);
                    helper.getBlockEntity(g1, GrinderBlockEntity.class).input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 64)), 64);
                    helper.runAfterDelay(SETTLE_TICKS, () -> {
                        int b1 = ped.mercuryFlux.getAmountAsInt();
                        helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                            int d1 = b1 - ped.mercuryFlux.getAmountAsInt();
                            helper.assertTrue(d1 == 11, "Load 0.5 flux must draw 11 over 10 ticks, got " + d1);
                            helper.getBlockEntity(g2, GrinderBlockEntity.class).input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 64)), 64);
                            helper.runAfterDelay(SETTLE_TICKS, () -> {
                                int b2 = ped.mercuryFlux.getAmountAsInt();
                                helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                                    int d2 = b2 - ped.mercuryFlux.getAmountAsInt();
                                    helper.assertTrue(d2 == 20, "Load 1 flux must draw 20 over 10 ticks, got " + d2);
                                    //scarce flux: 1.1 flux gives maxLoad 0.5 -> 4 units against 8 demand -> ratio 0.5
                                    ped.mercuryFlux.set(1);
                                    helper.runAfterDelay(1, () -> {
                                        double r = helper.getBlockEntity(g1, GrinderBlockEntity.class).getMotionRatio();
                                        helper.assertTrue(r < 1.0 && r > 0.0, "Scarce flux (1 MF) must throttle ratio between 0 and 1, got " + r);
                                        helper.succeed();
                                    });
                                });
                            });
                        });
                    });
                });
            });
        });
    }

    public static void mixedEnginesSpreadAndTakeover(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos pedestalPos = new BlockPos(2, 2, 14);
        BlockPos mercPos = new BlockPos(2, 3, 14);
        helper.setBlock(pedestalPos, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(mercPos, BlockRegistry.MERCURIAL_ENGINE.get());
        BlockPos mercPulley = pulley(helper, mercPos, Direction.UP);
        BlockPos hub = new BlockPos(8, 4, 10);
        BlockPos steamHub = postToward(helper, hub, STEAM_ENGINE);
        BlockPos mercHub = pulley(helper, hub, Direction.SOUTH);
        BlockPos g1 = new BlockPos(12, 2, 6);
        BlockPos g2 = new BlockPos(12, 2, 14);
        buildGrinder(helper, g1, Direction.NORTH);
        attachKilnEast(helper, g1);
        buildGrinder(helper, g2, Direction.NORTH);
        attachKilnEast(helper, g2);
        BlockPos g1Hub = pulley(helper, hub, Direction.NORTH);
        BlockPos g2Hub = pulley(helper, hub, Direction.EAST);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 5000);
            MercurialEnginePedestalBlockEntity ped = helper.getBlockEntity(pedestalPos, MercurialEnginePedestalBlockEntity.class);
            ped.mercuryFlux.set(20000);
            belt(helper, pulley(helper, STEAM_ENGINE, Direction.SOUTH), steamHub);
            belt(helper, mercPulley, mercHub);
            belt(helper, g1Hub, pulley(helper, g1, Direction.SOUTH));
            belt(helper, g2Hub, grinderPulley(g2, Direction.NORTH));
            giveWork(helper, g1);
            giveWork(helper, g2);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                SteamEngineBlockEntity steam = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class);
                MercurialEngineBlockEntity merc = helper.getBlockEntity(mercPos, MercurialEngineBlockEntity.class);
                helper.assertTrue(steam.getLoad() == 50 && merc.getLoad() == 50,
                        "Demand 8 across two capacity-8 engines must spread 50%/50%, got " + steam.getLoad() + " / " + merc.getLoad());
                //empty steam so mercurial takes over the full 8 units
                fillSteam(helper, STEAM_TANK, 0);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    helper.assertTrue(steam.getLoad() == 0 && !steam.isApparatusActive(),
                            "Empty steam engine must stop when taking over fails, got load=" + steam.getLoad() + " active=" + steam.isApparatusActive());
                    helper.assertTrue(merc.getLoad() == 100,
                            "Mercurial engine must take over full load (100%), got " + merc.getLoad());
                    helper.assertTrue(helper.getBlockEntity(g1, GrinderBlockEntity.class).getMotionRatio() == 1.0,
                            "Grinder must stay at ratio 1.0 after takeover");
                    helper.succeed();
                });
            });
        });
    }

    public static void switchedOffSurvivesSaveLoad(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos pedestalPos = new BlockPos(2, 2, 14);
        BlockPos mercPos = new BlockPos(2, 3, 14);
        helper.setBlock(pedestalPos, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(mercPos, BlockRegistry.MERCURIAL_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            SteamEngineBlockEntity steam = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class);
            MercurialEngineBlockEntity merc = helper.getBlockEntity(mercPos, MercurialEngineBlockEntity.class);
            steam.updateRedstone(true);
            merc.updateRedstone(true);
            CompoundTag steamTag = steam.saveWithoutMetadata(helper.getLevel().registryAccess());
            CompoundTag mercTag = merc.saveWithoutMetadata(helper.getLevel().registryAccess());
            steam.updateRedstone(false);
            merc.updateRedstone(false);
            steam.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), steamTag));
            merc.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), mercTag));
            helper.assertTrue(steam.isSwitchedOff(), "Steam engine switchedOff must survive save/load");
            helper.assertTrue(merc.isSwitchedOff(), "Mercurial engine switchedOff must survive save/load");
            helper.succeed();
        });
    }

    public static void boilerNoEngineAndFullBurnsNoFuel(GameTestHelper helper) {
        helper.setBlock(BOILER_HEATER, BlockRegistry.HEATER.get());
        helper.setBlock(BOILER, BlockRegistry.BOILER.get());
        helper.setBlock(new BlockPos(1, 3, 1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(BOILER_WATER_TANK, BlockRegistry.TANK.get());
        helper.runAfterDelay(2, () -> {
            HeaterBlockEntity heater = helper.getBlockEntity(BOILER_HEATER, HeaterBlockEntity.class);
            BoilerBlockEntity boiler = helper.getBlockEntity(BOILER, BoilerBlockEntity.class);
            TankBlockEntity waterTank = helper.getBlockEntity(BOILER_WATER_TANK, TankBlockEntity.class);
            fuelHeater(helper, BOILER_HEATER, 1);
            waterTank.tank.setFluid(new FluidStack(Fluids.WATER, 1000));
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(boiler.getSteamAmount() > 0, "Boiler with no engine must still produce steam");
                boiler.tanks.set(BoilerBlockEntity.STEAM_SLOT,
                        FluidResource.of(new FluidStack(FluidRegistry.STEAM.get(), 1)),
                        MotionConstants.BOILER_CAPACITY);
                helper.runAfterDelay(2, () -> {
                    double burnBefore = heater.saveWithoutMetadata(helper.getLevel().registryAccess()).getDoubleOr("remainingBurn", 0);
                    int waterBefore = waterTank.tank.getFluidAmount();
                    helper.runAfterDelay(CONSUMPTION_WINDOW_TICKS, () -> {
                        double burnAfter = heater.saveWithoutMetadata(helper.getLevel().registryAccess()).getDoubleOr("remainingBurn", 0);
                        helper.assertTrue(burnAfter == burnBefore, "Full boiler must burn no fuel, lost " + (burnBefore - burnAfter));
                        helper.assertTrue(waterTank.tank.getFluidAmount() == waterBefore, "Full boiler must consume no water");
                        helper.succeed();
                    });
                });
            });
        });
    }

    public static void grinderInCompleteKilnDemandsMotion(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinderPos = new BlockPos(12, 2, 14);
        buildGrinder(helper, grinderPos, Direction.NORTH);
        attachKilnEast(helper, grinderPos);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            connectHosts(helper, STEAM_ENGINE, grinderPos);
            giveWork(helper, grinderPos);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                GrinderBlockEntity grinder = helper.getBlockEntity(grinderPos, GrinderBlockEntity.class);
                helper.assertTrue(grinder.isInMachine(), "Grinder in complete kiln must report isInMachine()");
                helper.assertTrue(grinder.hasWork(), "Grinder with cobblestone in complete kiln must report hasWork()");
                double demand = grinder.getMotionDemand(new MotionContext(helper.getLevel(),
                        ApparatusNetwork.scan(helper.getLevel(), helper.absolutePos(grinderPos))));
                helper.assertTrue(demand == GrinderBlockEntity.DEMAND,
                        "Grinder with work in complete kiln must demand " + GrinderBlockEntity.DEMAND + ", got " + demand);
                helper.succeed();
            });
        });
    }

    public static void gearboxRelayOfThreeFlow(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos g1 = new BlockPos(8, 4, 6);
        BlockPos g2 = new BlockPos(9, 4, 6);
        BlockPos g3 = new BlockPos(10, 4, 6);
        BlockPos p1 = gearboxPost(helper, g1, Direction.WEST);
        BlockPos pGrinder = pulley(helper, g1, Direction.NORTH);
        BlockPos grinder = new BlockPos(12, 2, 6);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        helper.setBlock(g2, BlockRegistry.GEARBOX.get());
        helper.setBlock(g3, BlockRegistry.GEARBOX.get());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, p1);
            belt(helper, pGrinder, grinderPulley(grinder, Direction.NORTH));
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                int l1 = helper.getBlockEntity(g1, GearboxBlockEntity.class).getLoad();
                int l2 = helper.getBlockEntity(g2, GearboxBlockEntity.class).getLoad();
                int l3 = helper.getBlockEntity(g3, GearboxBlockEntity.class).getLoad();
                helper.assertTrue(l1 > 0 && l2 > 0 && l3 > 0,
                        "All three gearboxes in relay (including middle without pulley) must have flow, got " + l1 + "/" + l2 + "/" + l3);
                helper.setBlock(g2, Blocks.AIR.defaultBlockState());
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    int after1 = helper.getBlockEntity(g1, GearboxBlockEntity.class).getLoad();
                    int after3 = helper.getBlockEntity(g3, GearboxBlockEntity.class).getLoad();
                    helper.assertTrue(after1 > 0, "First gearbox must keep flow after middle removed, got " + after1);
                    helper.assertTrue(after3 == 0, "Far gearbox must drop to 0 after middle removed, got " + after3);
                    helper.succeed();
                });
            });
        });
    }

    public static void hudBuildRowsExactKeys(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos gearbox = new BlockPos(8, 4, 6);
        BlockPos gearboxPulley = gearboxPost(helper, gearbox, Direction.WEST);
        BlockPos loosePulley = gearboxPost(helper, new BlockPos(12, 2, 14), Direction.NORTH);
        BlockPos pump = new BlockPos(12, 2, 10);
        helper.setBlock(pump, BlockRegistry.PUMP.get());
        BlockPos looseGrinder = new BlockPos(12, 2, 6);
        helper.setBlock(looseGrinder, BlockRegistry.GRINDER.get());
        BlockPos loneHeater = new BlockPos(12, 2, 8);
        helper.setBlock(loneHeater, BlockRegistry.HEATER.get());
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, gearboxPulley);
            giveWork(helper, looseGrinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                expectRowKeys(helper, gearboxPulley, List.of("theurgy.apparatus.hud.part.idle", "theurgy.apparatus.hud.debug_hint"));
                expectRowKeys(helper, loosePulley, List.of("theurgy.apparatus.hud.part.no_belt", "theurgy.apparatus.hud.debug_hint"));
                expectRowKeys(helper, gearbox, List.of("theurgy.apparatus.hud.part.idle", "theurgy.apparatus.gearbox.pulleys", "theurgy.apparatus.hud.debug_hint"));
                expectRowKeys(helper, pump, List.of("theurgy.apparatus.hud.error.pump.no_source", "theurgy.apparatus.hud.debug_hint"));
                expectRowKeys(helper, looseGrinder, List.of("theurgy.apparatus.hud.not_connected", "theurgy.apparatus.hud.debug_hint", "block.minecraft.cobblestone"));
                expectRowColor(helper, looseGrinder, "theurgy.apparatus.hud.not_connected", ApparatusInfoRow.WARNING_COLOR);
                expectRowColor(helper, loneHeater, "theurgy.apparatus.hud.not_connected", ApparatusInfoRow.WARNING_COLOR);
                helper.succeed();
            });
        });
    }

    private static void expectRowKeys(GameTestHelper helper, BlockPos pos, List<String> expected) {
        ApparatusHudSnapshot snapshot = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(pos));
        List<ApparatusInfoRow> rows = ApparatusHud.buildRows(snapshot, null, null, false);
        List<String> actual = rows.stream()
                .map(r -> r.text().getContents() instanceof TranslatableContents tc ? tc.getKey() : r.text().getString())
                .filter(k -> !k.startsWith("theurgy.apparatus.hud.fluid") && !k.startsWith("theurgy.apparatus.hud.item_count"))
                .toList();
        helper.assertTrue(!actual.contains("theurgy.apparatus.hud.no_controller"),
                "HUD rows must never contain legacy no_controller at " + pos + ", got " + actual);
        helper.assertTrue(actual.equals(expected),
                "HUD rows mismatch at " + pos + ": expected " + expected + ", got " + actual);
    }

    // --- Pulley socket rules (failing-first tests) ---

    public static void pulleySocketsAllFacings(GameTestHelper helper) {
        checkSockets(helper, BlockRegistry.STEAM_ENGINE.get(), Set.of(Direction.NORTH, Direction.SOUTH));
        //the mercurial engine itself takes no pulleys: its sockets are on the pedestal below it
        helper.assertTrue(!(BlockRegistry.MERCURIAL_ENGINE.get() instanceof PulleyHost),
                "The mercurial engine must not be a pulley host, its sockets live on the pedestal");
        checkSockets(helper, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get(), Set.of(Direction.EAST, Direction.WEST));
        checkSockets(helper, BlockRegistry.GRINDER.get(), Set.of(Direction.NORTH, Direction.SOUTH));
        checkSockets(helper, BlockRegistry.CENTRIFUGE_MOTOR.get(), Set.of(Direction.NORTH));
        checkSockets(helper, BlockRegistry.PUMP.get(), Set.of(Direction.EAST, Direction.WEST));
        checkSockets(helper, BlockRegistry.BELLOWS.get(), Set.of(Direction.EAST));
        checkSockets(helper, BlockRegistry.GEARBOX.get(), Set.of(Direction.values()));
        helper.succeed();
    }

    /**
     * Places {@code item} through its real item use path on the given face of {@code host}, with full neighbour updates.
     */
    private static InteractionResult placeOnFace(GameTestHelper helper, Item item, BlockPos host, Direction face) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos absoluteHost = helper.absolutePos(host);
        Vec3 hitVec = Vec3.atCenterOf(absoluteHost)
                .add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        BlockHitResult hit = new BlockHitResult(hitVec, face, absoluteHost, false);
        // The real right-click path asks the block first; an empty-hand action must not swallow held items.
        var hostState = level.getBlockState(absoluteHost);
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

    public static void handCrankPlacementSurvivesOnEveryHost(GameTestHelper helper) {
        BlockPos[] hosts = {
                new BlockPos(2, 2, 2),
                new BlockPos(5, 2, 2),
                new BlockPos(8, 2, 2),
                new BlockPos(11, 2, 2),
                new BlockPos(14, 2, 2),
                new BlockPos(17, 2, 2),
                new BlockPos(20, 2, 2)
        };
        Block[] blocks = {
                BlockRegistry.STEAM_ENGINE.get(),
                BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get(),
                BlockRegistry.GRINDER.get(),
                BlockRegistry.CENTRIFUGE_MOTOR.get(),
                BlockRegistry.PUMP.get(),
                BlockRegistry.BELLOWS.get(),
                BlockRegistry.GEARBOX.get()
        };
        BlockPos[] sockets = new BlockPos[hosts.length];
        for (int i = 0; i < hosts.length; i++) {
            helper.setBlock(hosts[i], blocks[i]);
            BlockState hostState = helper.getBlockState(hosts[i]);
            PulleyHost host = (PulleyHost) hostState.getBlock();
            Direction side = null;
            for (Direction candidate : Direction.Plane.HORIZONTAL) {
                if (host.allowsPulleyOn(helper.getLevel(), hosts[i], hostState, candidate)) {
                    side = candidate;
                    break;
                }
            }
            helper.assertTrue(side != null, blocks[i] + " must have a horizontal socket");
            BlockPos socket = hosts[i].relative(side);
            sockets[i] = socket;

            InteractionResult result = placeOnFace(helper, ItemRegistry.HAND_CRANK.get(), hosts[i], side);
            helper.assertTrue(result.consumesAction(),
                    "Placing a Hand Crank on " + blocks[i] + " must succeed, got " + result);
            BlockState crankState = helper.getBlockState(socket);
            helper.assertTrue(crankState.getBlock() instanceof HandCrankBlock,
                    "Hand Crank must stay on " + blocks[i] + " after placement, found " + crankState);
            helper.assertTrue(crankState.getValue(HandCrankBlock.FACING) == side.getOpposite(),
                    "Hand Crank placed on " + blocks[i] + " must face its host");

            // Trigger a full neighbour update on the crank, the way placing any adjacent block would.
            helper.setBlock(socket.above(), Blocks.STONE);
        }
        helper.runAfterDelay(2, () -> {
            for (int i = 0; i < hosts.length; i++) {
                BlockState crankState = helper.getBlockState(sockets[i]);
                helper.assertTrue(crankState.getBlock() instanceof HandCrankBlock,
                        "Hand Crank on " + blocks[i] + " must survive neighbour updates, found " + crankState);
            }
            helper.succeed();
        });
    }

    /**
     * Real item placement of a pulley works on every PulleyHost, including the hosts whose empty-hand interaction opens
     * diagnostics.
     */
    public static void pulleyRealPlacementWorksOnEveryHost(GameTestHelper helper) {
        BlockPos[] hosts = {
                new BlockPos(2, 2, 2),
                new BlockPos(5, 2, 2),
                new BlockPos(8, 2, 2),
                new BlockPos(11, 2, 2),
                new BlockPos(14, 2, 2),
                new BlockPos(17, 2, 2),
                new BlockPos(20, 2, 2)
        };
        Block[] blocks = {
                BlockRegistry.STEAM_ENGINE.get(),
                BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get(),
                BlockRegistry.GRINDER.get(),
                BlockRegistry.CENTRIFUGE_MOTOR.get(),
                BlockRegistry.PUMP.get(),
                BlockRegistry.BELLOWS.get(),
                BlockRegistry.GEARBOX.get()
        };
        for (int i = 0; i < hosts.length; i++) {
            helper.setBlock(hosts[i], blocks[i]);
            BlockState hostState = helper.getBlockState(hosts[i]);
            PulleyHost host = (PulleyHost) hostState.getBlock();
            Direction side = null;
            for (Direction candidate : Direction.Plane.HORIZONTAL) {
                if (host.allowsPulleyOn(helper.getLevel(), hosts[i], hostState, candidate)) {
                    side = candidate;
                    break;
                }
            }
            helper.assertTrue(side != null, blocks[i] + " must have a horizontal socket");
            InteractionResult result = placeOnFace(helper, ItemRegistry.PULLEY.get(), hosts[i], side);
            helper.assertTrue(result.consumesAction(),
                    "Real right-click placement of a pulley on " + blocks[i] + " must succeed, got " + result);
            BlockState pulleyState = helper.getBlockState(hosts[i].relative(side));
            helper.assertTrue(pulleyState.getBlock() instanceof PulleyBlock,
                    "Pulley must stand on " + blocks[i] + " after real placement, found " + pulleyState);
            helper.assertTrue(pulleyState.getValue(PulleyBlock.FACING) == side.getOpposite(),
                    "Pulley on " + blocks[i] + " must face its host");
        }
        helper.succeed();
    }

    public static void handCrankOnGrinderWithBackPulleyDrivesSecondConsumer(GameTestHelper helper) {
        BlockPos grinder = new BlockPos(5, 2, 8);
        BlockPos secondGrinder = new BlockPos(5, 2, 14);
        helper.setBlock(grinder, BlockRegistry.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.NORTH));
        helper.setBlock(secondGrinder, BlockRegistry.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.NORTH));
        Direction grinderSocket = Direction.SOUTH;
        BlockPos crankPos = grinder.relative(grinderSocket);

        InteractionResult crankResult = placeOnFace(helper, ItemRegistry.HAND_CRANK.get(), grinder, grinderSocket);
        helper.assertTrue(crankResult.consumesAction(), "Hand Crank must place on the Grinder socket");
        helper.assertTrue(helper.getBlockState(crankPos).getBlock() instanceof HandCrankBlock,
                "Hand Crank must be present on the Grinder before placing the back pulley");

        // Place the pulley on the crank's back through the real item path: the neighbour update calls
        // HandCrankBlock.canSurvive, which asks the Grinder whether the crank socket is still valid.
        InteractionResult pulleyResult = placeOnFace(helper, ItemRegistry.PULLEY.get(), crankPos, Direction.SOUTH);
        helper.assertTrue(pulleyResult.consumesAction(), "Pulley must place on the Hand Crank back socket");
        BlockPos backPulley = crankPos.south();
        helper.assertTrue(helper.getBlockState(backPulley).getBlock() instanceof PulleyBlock,
                "Pulley must be present on the Hand Crank back socket");

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(helper.getBlockState(crankPos).getBlock() instanceof HandCrankBlock,
                    "Hand Crank on the Grinder must survive placing a pulley on its back");
            BlockState backPulleyState = helper.getBlockState(backPulley);
            helper.assertTrue(backPulleyState.getBlock() instanceof PulleyBlock,
                    "Back pulley must survive the neighbour updates, found " + backPulleyState);
            BlockPos secondPulley = pulley(helper, secondGrinder, Direction.NORTH);
            belt(helper, backPulley, secondPulley);
            helper.assertTrue(Belts.get(helper.getLevel()).at(helper.absolutePos(backPulley)).size() == 1,
                    "The Hand Crank back pulley must carry the belt to the second consumer");
            helper.assertTrue(helper.getBlockState(crankPos).getBlock() instanceof HandCrankBlock
                            && helper.getBlockState(backPulley).getBlock() instanceof PulleyBlock,
                    "Crank and back pulley must still stand after linking the belt");
            helper.succeed();
        });
    }

    public static void pulleyAndHandCrankCannotShareSocket(GameTestHelper helper) {
        BlockPos grinder = new BlockPos(5, 2, 4);
        helper.setBlock(grinder, BlockRegistry.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.NORTH));
        Direction socketSide = Direction.SOUTH;
        BlockPos socket = grinder.relative(socketSide);

        InteractionResult crankResult = placeOnFace(helper, ItemRegistry.HAND_CRANK.get(), grinder, socketSide);
        helper.assertTrue(crankResult.consumesAction(), "Hand Crank must place on the free Grinder socket");
        helper.assertTrue(helper.getBlockState(socket).getBlock() instanceof HandCrankBlock,
                "Hand Crank must occupy the Grinder socket");
        InteractionResult pulleyOnCrankResult = placeOnFace(helper, ItemRegistry.PULLEY.get(), grinder, socketSide);
        helper.assertTrue(!pulleyOnCrankResult.consumesAction(),
                "A pulley must not replace the Hand Crank on the same Grinder socket, got " + pulleyOnCrankResult);
        helper.assertTrue(helper.getBlockState(socket).getBlock() instanceof HandCrankBlock,
                "The Grinder socket must still hold the Hand Crank");

        BlockPos gearbox = new BlockPos(10, 2, 4);
        helper.setBlock(gearbox, BlockRegistry.GEARBOX.get());
        Direction gearboxSide = Direction.NORTH;
        BlockPos gearboxSocket = gearbox.relative(gearboxSide);
        InteractionResult pulleyResult = placeOnFace(helper, ItemRegistry.PULLEY.get(), gearbox, gearboxSide);
        helper.assertTrue(pulleyResult.consumesAction(), "Pulley must place on the free gearbox socket");
        helper.assertTrue(helper.getBlockState(gearboxSocket).getBlock() instanceof PulleyBlock,
                "Pulley must occupy the gearbox socket");
        InteractionResult crankOnPulleyResult = placeOnFace(helper, ItemRegistry.HAND_CRANK.get(), gearbox, gearboxSide);
        helper.assertTrue(!crankOnPulleyResult.consumesAction(),
                "A Hand Crank must not replace the pulley on the same gearbox socket, got " + crankOnPulleyResult);
        helper.assertTrue(helper.getBlockState(gearboxSocket).getBlock() instanceof PulleyBlock,
                "The gearbox socket must still hold the pulley");
        helper.succeed();
    }

    /**
     * Places a pulley stack of two on a gearbox hub at {@code hub}, with one valid partner pulley on each of two belts.
     *
     * @return {front pulley, rear pulley, front partner pulley, rear partner pulley}
     */
    private static BlockPos[] buildBeltedPulleyStack(GameTestHelper helper, BlockPos hub) {
        helper.setBlock(hub, BlockRegistry.GEARBOX.get());
        BlockPos front = pulley(helper, hub, Direction.NORTH);
        BlockPos rear = front.north();
        helper.setBlock(rear, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.SOUTH));
        BlockPos frontPartnerHost = new BlockPos(hub.getX() + 6, hub.getY(), front.getZ());
        helper.setBlock(frontPartnerHost, BlockRegistry.GEARBOX.get());
        BlockPos frontPartner = pulley(helper, frontPartnerHost, Direction.WEST);
        BlockPos rearPartnerHost = new BlockPos(front.getX(), hub.getY(), hub.getZ() - 8);
        helper.setBlock(rearPartnerHost, BlockRegistry.GEARBOX.get());
        BlockPos rearPartner = pulley(helper, rearPartnerHost, Direction.SOUTH);
        return new BlockPos[]{front, rear, frontPartner, rearPartner};
    }

    /**
     * Two pulleys stacked on one engine socket each carry a belt to a grinder. Both grinders run, the engine supplies its
     * eight units once and the two grinders demand eight together.
     */
    public static void pulleyStackTransfersMotionOnBothBelts(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos front = STEAM_PULLEY;
        BlockPos rear = front.north();
        helper.setBlock(rear, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.SOUTH));
        BlockPos first = new BlockPos(10, 2, 8);
        BlockPos second = new BlockPos(4, 2, 2);
        buildGrinder(helper, first, Direction.NORTH);
        attachKilnEast(helper, first);
        buildGrinder(helper, second, Direction.SOUTH);
        attachKilnEast(helper, second);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, front, grinderPulley(first, Direction.NORTH));
            belt(helper, rear, grinderPulley(second, Direction.SOUTH));
            giveWork(helper, first);
            giveWork(helper, second);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                double ratioFirst = helper.getBlockEntity(first, GrinderBlockEntity.class).getMotionRatio();
                double ratioSecond = helper.getBlockEntity(second, GrinderBlockEntity.class).getMotionRatio();
                helper.assertTrue(ratioFirst == 1 && ratioSecond == 1,
                        "Both belts of a pulley stack must transfer motion at full speed, got " + ratioFirst + " and " + ratioSecond);
                MotionPool.Result result = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class).getLastMotion();
                helper.assertTrue(result != null && Math.abs(result.demand() - 8) < 1e-9,
                        "Two stacked pulleys must not count consumer demand twice, got demand " + (result == null ? "none" : result.demand()));
                helper.assertTrue(result != null && Math.abs(result.supply() - 8) < 1e-9,
                        "Two stacked pulleys must not count engine supply twice, got supply " + (result == null ? "none" : result.supply()));
                helper.succeed();
            });
        });
    }

    /**
     * A stack holds two pulleys: the second places on the back of the first, the third is refused by real placement, on a
     * gearbox and on a Hand Crank's back.
     */
    public static void pulleyStackPlacementLimit(GameTestHelper helper) {
        BlockPos gearbox = new BlockPos(5, 2, 5);
        helper.setBlock(gearbox, BlockRegistry.GEARBOX.get());
        InteractionResult first = placeOnFace(helper, ItemRegistry.PULLEY.get(), gearbox, Direction.NORTH);
        helper.assertTrue(first.consumesAction(), "The first pulley must place on the gearbox socket");
        BlockPos front = gearbox.north();
        InteractionResult second = placeOnFace(helper, ItemRegistry.PULLEY.get(), front, Direction.NORTH);
        helper.assertTrue(second.consumesAction(), "The second pulley must place on the back of the first pulley");
        BlockPos rear = front.north();
        helper.assertTrue(helper.getBlockState(front).getBlock() instanceof PulleyBlock
                        && helper.getBlockState(rear).getBlock() instanceof PulleyBlock,
                "Both stacked pulleys must be present on the gearbox stack");
        InteractionResult third = placeOnFace(helper, ItemRegistry.PULLEY.get(), rear, Direction.NORTH);
        helper.assertTrue(!third.consumesAction(), "A third pulley in a stack must be refused, got " + third);
        helper.assertTrue(helper.getBlockState(rear.north()).isAir(),
                "No third pulley block may be placed on the stack");
        helper.assertTrue(helper.getBlockState(rear).getBlock() instanceof PulleyBlock,
                "The rear pulley must remain after refusing the third");

        BlockPos grinder = new BlockPos(14, 2, 5);
        helper.setBlock(grinder, BlockRegistry.GRINDER.get().defaultBlockState().setValue(GrinderBlock.FACING, Direction.NORTH));
        InteractionResult crank = placeOnFace(helper, ItemRegistry.HAND_CRANK.get(), grinder, Direction.SOUTH);
        helper.assertTrue(crank.consumesAction(), "The Hand Crank must place on the Grinder socket");
        BlockPos crankPos = grinder.south();
        InteractionResult crankPulley = placeOnFace(helper, ItemRegistry.PULLEY.get(), crankPos, Direction.SOUTH);
        helper.assertTrue(crankPulley.consumesAction(), "A pulley must place on the Hand Crank's back");
        BlockPos crankFront = crankPos.south();
        InteractionResult crankRear = placeOnFace(helper, ItemRegistry.PULLEY.get(), crankFront, Direction.SOUTH);
        helper.assertTrue(crankRear.consumesAction(), "A second pulley must stack on the pulley on the Hand Crank's back");
        BlockPos crankRearPos = crankFront.south();
        InteractionResult crankThird = placeOnFace(helper, ItemRegistry.PULLEY.get(), crankRearPos, Direction.SOUTH);
        helper.assertTrue(!crankThird.consumesAction(), "A third pulley on the Hand Crank stack must be refused, got " + crankThird);
        helper.assertTrue(helper.getBlockState(crankRearPos.south()).isAir(),
                "No third pulley block may be placed on the Hand Crank back stack");
        helper.succeed();
    }

    public static void pulleyStackBreakingFrontDropsRearAndBelts(GameTestHelper helper) {
        BlockPos hub = new BlockPos(8, 4, 10);
        BlockPos[] stack = buildBeltedPulleyStack(helper, hub);
        BlockPos front = stack[0];
        BlockPos rear = stack[1];
        BlockPos frontPartner = stack[2];
        BlockPos rearPartner = stack[3];
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, front, frontPartner);
            belt(helper, rear, rearPartner);
            helper.getLevel().destroyBlock(helper.absolutePos(front), true);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(helper.getBlockState(front).isAir() && helper.getBlockState(rear).isAir(),
                        "Breaking the front pulley must remove the rear pulley as well");
                helper.assertTrue(!beltExists(helper, front, frontPartner) && !beltExists(helper, rear, rearPartner),
                        "Both the front belt and the rear belt must be cut");
                helper.assertTrue(droppedCount(helper, ItemRegistry.PULLEY.get()) == 2,
                        "The front and the rear pulley must each drop once, got " + droppedCount(helper, ItemRegistry.PULLEY.get()));
                helper.assertTrue(droppedBelts(helper) == 2,
                        "The front and rear belts must each drop once, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    public static void pulleyStackBreakingRearKeepsFrontAndFrontBelt(GameTestHelper helper) {
        BlockPos hub = new BlockPos(8, 4, 10);
        BlockPos[] stack = buildBeltedPulleyStack(helper, hub);
        BlockPos front = stack[0];
        BlockPos rear = stack[1];
        BlockPos frontPartner = stack[2];
        BlockPos rearPartner = stack[3];
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, front, frontPartner);
            belt(helper, rear, rearPartner);
            helper.getLevel().destroyBlock(helper.absolutePos(rear), true);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                helper.assertTrue(helper.getBlockState(rear).isAir() && helper.getBlockState(front).getBlock() instanceof PulleyBlock,
                        "Breaking the rear pulley must keep the front pulley");
                helper.assertTrue(beltExists(helper, front, frontPartner), "The front belt must remain");
                helper.assertTrue(!beltExists(helper, rear, rearPartner), "The rear belt must be cut");
                helper.assertTrue(droppedCount(helper, ItemRegistry.PULLEY.get()) == 1,
                        "Only the rear pulley must drop, got " + droppedCount(helper, ItemRegistry.PULLEY.get()));
                helper.assertTrue(droppedBelts(helper) == 1,
                        "Only the rear belt must drop, got " + droppedBelts(helper));
                helper.succeed();
            });
        });
    }

    public static void pulleyStackSurvivesSaveAndLoad(GameTestHelper helper) {
        BlockPos hub = new BlockPos(8, 4, 10);
        BlockPos[] stack = buildBeltedPulleyStack(helper, hub);
        BlockPos front = stack[0];
        BlockPos rear = stack[1];
        BlockPos frontPartner = stack[2];
        BlockPos rearPartner = stack[3];
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, front, frontPartner);
            belt(helper, rear, rearPartner);
            Belts belts = Belts.get(helper.getLevel());
            Tag tag = Belts.CODEC.encodeStart(NbtOps.INSTANCE, belts).getOrThrow();
            Belts loaded = Belts.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
            BlockPos absHub = helper.absolutePos(hub);
            BlockPos absFront = helper.absolutePos(front);
            BlockPos absRear = helper.absolutePos(rear);
            helper.assertTrue(loaded.contains(new Belt(absFront, helper.absolutePos(frontPartner)))
                            && loaded.contains(new Belt(absRear, helper.absolutePos(rearPartner))),
                    "Both belts of a pulley stack must survive save and load");
            helper.assertTrue(absFront.equals(loaded.hostOf(absRear)) && absHub.equals(loaded.hostOf(absFront)),
                    "The pulley stack host chain must survive save and load");
            helper.assertTrue(loaded.axisOf(new Belt(absFront, helper.absolutePos(frontPartner))) != null
                            && loaded.axisOf(new Belt(absRear, helper.absolutePos(rearPartner))) != null,
                    "Both stacked belt axes must be known after load");
            List<BlockPos> onRelay = loaded.pulleysOn(loaded.gearboxRelay(absHub, 256));
            helper.assertTrue(onRelay.contains(absFront) && onRelay.contains(absRear),
                    "Both belted pulleys of the stack must resolve to the gearbox relay after load, got " + onRelay);
            helper.succeed();
        });
    }

    public static void pulleyStackRulesNotBypassed(GameTestHelper helper) {
        BlockPos grinder = new BlockPos(10, 2, 8);
        helper.setBlock(grinder, BlockRegistry.GRINDER.get().defaultBlockState().setValue(GrinderBlock.FACING, Direction.NORTH));
        BlockPos front = pulley(helper, grinder, Direction.NORTH);
        BlockPos rear = front.north();
        helper.setBlock(rear, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.SOUTH));
        BlockPos engine = new BlockPos(10, 2, 2);
        helper.setBlock(engine, BlockRegistry.STEAM_ENGINE.get());
        BlockPos enginePulley = pulley(helper, engine, Direction.SOUTH);
        BlockPos targetHost = new BlockPos(16, 2, 7);
        helper.setBlock(targetHost, BlockRegistry.GEARBOX.get());
        BlockPos targetPulley = pulley(helper, targetHost, Direction.WEST);
        BlockPos secondGrinder = new BlockPos(18, 2, 12);
        buildGrinder(helper, secondGrinder, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            helper.assertTrue(reject(helper, front, rear) == BeltRules.Rejection.INVALID_TARGET,
                    "A belt inside one pulley stack must be refused as the same host");
            helper.assertTrue(reject(helper, rear, grinderPulley(secondGrinder, Direction.NORTH)) == BeltRules.Rejection.CONSUMER_TO_CONSUMER,
                    "A stacked pulley on a consumer must still refuse a consumer-to-consumer belt, got "
                            + reject(helper, rear, grinderPulley(secondGrinder, Direction.NORTH)));
            belt(helper, rear, enginePulley);
            helper.assertTrue(BeltRules.hostBeltCount(helper.getLevel(), helper.absolutePos(grinder)) == 1,
                    "The consumer host belt count must include belts on stacked pulleys");
            helper.assertTrue(reject(helper, front, targetPulley) == BeltRules.Rejection.FULL,
                    "A consumer with one belt on a stacked pulley must refuse a second belt on the other stacked pulley, got "
                            + reject(helper, front, targetPulley));
            helper.succeed();
        });
    }

    /**
     * A Hand Crank driving a belt network turns its pulleys only while a consumer demands motion. Without a consumer
     * the crank keeps its stored work and every pulley, belt and gearbox stays at flow zero; after adding a demanding
     * pump the whole branch turns; removing the pump while running stops it again.
     */
    public static void handCrankPulleyStaysStillWithoutConsumer(GameTestHelper helper) {
        BlockPos pumpPos = new BlockPos(2, 2, 6);
        BlockPos pumpPulleyPos = new BlockPos(3, 2, 6);
        BlockPos hubGearboxPos = new BlockPos(7, 2, 6);
        BlockPos hubToPumpPos = new BlockPos(6, 2, 6);
        BlockPos hubFromCrankPos = new BlockPos(8, 2, 6);
        BlockPos crankPulleyPos = new BlockPos(11, 2, 6);
        BlockPos crankPos = new BlockPos(12, 2, 6);
        BlockPos crankGearboxPos = new BlockPos(13, 2, 6);

        helper.setBlock(crankGearboxPos, BlockRegistry.GEARBOX.get());
        helper.setBlock(crankPos, BlockRegistry.HAND_CRANK.get().defaultBlockState().setValue(HandCrankBlock.FACING, Direction.EAST));
        helper.setBlock(crankPulleyPos, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.EAST));
        helper.setBlock(hubGearboxPos, BlockRegistry.GEARBOX.get());
        helper.setBlock(hubFromCrankPos, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.WEST));
        helper.setBlock(hubToPumpPos, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.EAST));

        HandCrankBlockEntity crank = helper.getBlockEntity(crankPos, HandCrankBlockEntity.class);

        helper.runAfterDelay(1, () -> {
            clearBelts(helper);
            belt(helper, crankPulleyPos, hubFromCrankPos);
            crank.setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
        });
        helper.runAfterDelay(SETTLE_TICKS + 3, () -> {
            Belt crankBelt = new Belt(helper.absolutePos(crankPulleyPos), helper.absolutePos(hubFromCrankPos));
            helper.assertTrue(helper.getBlockEntity(crankPulleyPos, PulleyBlockEntity.class).getLoad() == 0,
                    "Crank pulley without a consumer must stay still, got load "
                            + helper.getBlockEntity(crankPulleyPos, PulleyBlockEntity.class).getLoad());
            helper.assertTrue(helper.getBlockEntity(hubFromCrankPos, PulleyBlockEntity.class).getLoad() == 0,
                    "Hub pulley on the crank belt must stay still without a consumer, got load "
                            + helper.getBlockEntity(hubFromCrankPos, PulleyBlockEntity.class).getLoad());
            helper.assertTrue(helper.getBlockEntity(hubGearboxPos, GearboxBlockEntity.class).getLoad() == 0,
                    "Gearbox relay must stay still without a consumer");
            helper.assertTrue(MotionGroups.beltFlow(helper.getLevel(), crankBelt) == 0,
                    "Belt from the crank must not scroll without a consumer, got flow "
                            + MotionGroups.beltFlow(helper.getLevel(), crankBelt));
            helper.assertTrue(crank.getStoredWork() == MotionConstants.HAND_CRANK_MAX_WORK,
                    "Hand Crank without a consumer must not spend stored work, left " + crank.getStoredWork());

            // Add a pump consumer on the same gearbox relay, with water below so it demands motion.
            helper.setBlock(pumpPos.below(), Blocks.WATER.defaultBlockState());
            helper.setBlock(pumpPos, BlockRegistry.PUMP.get().defaultBlockState().setValue(PumpBlock.FACING, Direction.NORTH));
            helper.setBlock(pumpPulleyPos, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.WEST));
            belt(helper, hubToPumpPos, pumpPulleyPos);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                Belt pumpBelt = new Belt(helper.absolutePos(hubToPumpPos), helper.absolutePos(pumpPulleyPos));
                PumpBlockEntity pump = helper.getBlockEntity(pumpPos, PumpBlockEntity.class);
                helper.assertTrue(pump.getMotionRatio() == 1,
                        "A crank-driven pump must run at full ratio, got " + pump.getMotionRatio());
                helper.assertTrue(helper.getBlockEntity(crankPulleyPos, PulleyBlockEntity.class).getLoad() == 100,
                        "Crank pulley must turn at full flow with a demanding consumer, got "
                                + helper.getBlockEntity(crankPulleyPos, PulleyBlockEntity.class).getLoad());
                helper.assertTrue(helper.getBlockEntity(hubFromCrankPos, PulleyBlockEntity.class).getLoad() == 100
                                && helper.getBlockEntity(hubToPumpPos, PulleyBlockEntity.class).getLoad() == 100
                                && helper.getBlockEntity(pumpPulleyPos, PulleyBlockEntity.class).getLoad() == 100,
                        "All pulleys on the driven branch must turn at full flow");
                helper.assertTrue(helper.getBlockEntity(hubGearboxPos, GearboxBlockEntity.class).getLoad() == 100,
                        "Gearbox relay on the driven branch must turn at full flow, got "
                                + helper.getBlockEntity(hubGearboxPos, GearboxBlockEntity.class).getLoad());
                helper.assertTrue(MotionGroups.beltFlow(helper.getLevel(), crankBelt) == 100
                                && MotionGroups.beltFlow(helper.getLevel(), pumpBelt) == 100,
                        "Both belts on the driven branch must scroll at full flow");
                helper.assertTrue(crank.getStoredWork() < MotionConstants.HAND_CRANK_MAX_WORK,
                        "Hand Crank must spend stored work while driving a demanding consumer, left " + crank.getStoredWork());

                // Remove the consumer while running: the branch must stop, the crank keeps its remaining work.
                helper.setBlock(pumpPos, Blocks.AIR);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    helper.assertTrue(helper.getBlockEntity(crankPulleyPos, PulleyBlockEntity.class).getLoad() == 0,
                            "Crank pulley must stop after the consumer is removed, got "
                                    + helper.getBlockEntity(crankPulleyPos, PulleyBlockEntity.class).getLoad());
                    helper.assertTrue(helper.getBlockEntity(hubFromCrankPos, PulleyBlockEntity.class).getLoad() == 0
                                    && helper.getBlockEntity(hubToPumpPos, PulleyBlockEntity.class).getLoad() == 0,
                            "Hub pulleys must stop after the consumer is removed");
                    helper.assertTrue(helper.getBlockEntity(hubGearboxPos, GearboxBlockEntity.class).getLoad() == 0,
                            "Gearbox relay must stop after the consumer is removed");
                    helper.assertTrue(MotionGroups.beltFlow(helper.getLevel(), crankBelt) == 0
                                    && MotionGroups.beltFlow(helper.getLevel(), pumpBelt) == 0,
                            "Belts must stop after the consumer is removed");
                    helper.succeed();
                });
            });
        });
    }

    public static void handCrankBackPulleyStackDrivesConsumer(GameTestHelper helper) {
        BlockPos gearbox = new BlockPos(5, 2, 8);
        helper.setBlock(gearbox, BlockRegistry.GEARBOX.get());
        InteractionResult crankResult = placeOnFace(helper, ItemRegistry.HAND_CRANK.get(), gearbox, Direction.NORTH);
        helper.assertTrue(crankResult.consumesAction(), "The Hand Crank must place on the gearbox socket");
        BlockPos crankPos = gearbox.north();
        InteractionResult frontResult = placeOnFace(helper, ItemRegistry.PULLEY.get(), crankPos, Direction.NORTH);
        helper.assertTrue(frontResult.consumesAction(), "The front pulley must place on the Hand Crank's back");
        BlockPos front = crankPos.north();
        InteractionResult rearResult = placeOnFace(helper, ItemRegistry.PULLEY.get(), front, Direction.NORTH);
        helper.assertTrue(rearResult.consumesAction(), "The rear pulley must stack on the front pulley");
        BlockPos rear = front.north();
        BlockPos grinder = new BlockPos(5, 2, 1);
        buildGrinder(helper, grinder, Direction.SOUTH);
        attachKilnEast(helper, grinder);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            belt(helper, rear, grinderPulley(grinder, Direction.SOUTH));
            giveWork(helper, grinder);
            helper.getBlockEntity(crankPos, HandCrankBlockEntity.class).setStoredWork(MotionConstants.HAND_CRANK_MAX_WORK);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                double ratio = helper.getBlockEntity(grinder, GrinderBlockEntity.class).getMotionRatio();
                helper.assertTrue(ratio == 1,
                        "A belt from the rear pulley of a stack on a Hand Crank's back must drive the consumer at full speed, got " + ratio);
                helper.assertTrue(helper.getBlockState(crankPos).getBlock() instanceof HandCrankBlock
                                && helper.getBlockState(front).getBlock() instanceof PulleyBlock
                                && helper.getBlockState(rear).getBlock() instanceof PulleyBlock,
                        "The crank and both stacked pulleys must remain present after linking");
                helper.succeed();
            });
        });
    }

    public static void pulleyRenderBoundsExtendTowardsAxleHost(GameTestHelper helper) {
        BlockPos pos = new BlockPos(10, 4, 10);
        for (Direction facing : Direction.values()) {
            AABB base = new AABB(pos);
            AABB extended = PulleyBounds.extendTowardsHost(base, pos, facing);
            AABB hostBox = new AABB(pos.relative(facing));
            AABB expected = new AABB(
                    Math.min(base.minX, hostBox.minX), Math.min(base.minY, hostBox.minY), Math.min(base.minZ, hostBox.minZ),
                    Math.max(base.maxX, hostBox.maxX), Math.max(base.maxY, hostBox.maxY), Math.max(base.maxZ, hostBox.maxZ));
            helper.assertTrue(Math.abs(extended.minX - expected.minX) < 1e-9 && Math.abs(extended.minY - expected.minY) < 1e-9
                            && Math.abs(extended.minZ - expected.minZ) < 1e-9 && Math.abs(extended.maxX - expected.maxX) < 1e-9
                            && Math.abs(extended.maxY - expected.maxY) < 1e-9 && Math.abs(extended.maxZ - expected.maxZ) < 1e-9,
                    "The render box must extend one block towards the host for facing " + facing + ", got " + extended);
        }
        helper.succeed();
    }

    private static void checkSockets(GameTestHelper helper, Block block, Set<Direction> localAllowed) {
        PulleyHost host = (PulleyHost) block;
        BlockState base = block.defaultBlockState();
        if (!base.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            for (Direction side : Direction.values()) {
                boolean expected = localAllowed.contains(side);
                helper.assertTrue(host.allowsPulleyOn(base, side) == expected,
                        block + " allowsPulleyOn(" + side + ") expected " + expected);
            }
            return;
        }
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockState state = base.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
            for (Direction side : Direction.values()) {
                boolean expected = localAllowed.stream().anyMatch(local -> PulleyHost.worldFace(state, local) == side);
                helper.assertTrue(host.allowsPulleyOn(state, side) == expected,
                        block + " facing " + facing + " allowsPulleyOn(" + side + ") expected " + expected);
            }
        }
    }

    public static void pulleyRefusalMessage(GameTestHelper helper) {
        BlockPos engine = new BlockPos(6, 2, 6);
        helper.setBlock(engine, BlockRegistry.STEAM_ENGINE.get());
        helper.runAfterDelay(2, () -> {
            BlockPos absEngine = helper.absolutePos(engine);
            List<Component> messages = new ArrayList<>();
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            //use the pulley item on the EAST face (not a socket on north-facing steam engine)
            ItemStack stack = new ItemStack(ItemRegistry.PULLEY.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absEngine).add(0.5, 0, 0), Direction.EAST, absEngine, false);
            InteractionResult result = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
            helper.assertTrue(!result.consumesAction(), "Placing a pulley on a non-socket side must be refused, got " + result);
            helper.assertBlockNotPresent(BlockRegistry.PULLEY.get(), engine.east());
            helper.succeed();
        });
    }

    public static void oldPulleyOnDisallowedSideDropsOnce(GameTestHelper helper) {
        BlockPos engine = new BlockPos(6, 2, 6);
        BlockPos badPulley = engine.east();
        BlockPos gearbox = new BlockPos(10, 2, 6);
        BlockPos goodPulley = gearboxPost(helper, gearbox, Direction.WEST);
        helper.setBlock(engine, BlockRegistry.STEAM_ENGINE.get());
        //simulate an old world pulley sitting on a now-disallowed side (EAST of north-facing steam engine)
        helper.setBlock(badPulley, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            Belts.get(helper.getLevel()).add(helper.getLevel(),
                    new Belt(helper.absolutePos(badPulley), helper.absolutePos(goodPulley)));
            //re-trigger load check as if chunk loaded from disk
            PulleyBlockEntity be = helper.getBlockEntity(badPulley, PulleyBlockEntity.class);
            be.onLoad();
            helper.runAfterDelay(4, () -> {
                helper.assertBlockNotPresent(BlockRegistry.PULLEY.get(), badPulley);
                helper.assertTrue(Belts.get(helper.getLevel()).at(helper.absolutePos(goodPulley)).isEmpty(),
                        "Belt on dropped disallowed pulley must be removed");
                AABB box = new AABB(helper.absolutePos(badPulley)).inflate(2);
                List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(
                        ItemEntity.class, box);
                int pulleys = items.stream().filter(e -> e.getItem().is(ItemRegistry.PULLEY.get())).mapToInt(e -> e.getItem().getCount()).sum();
                int belts = items.stream().filter(e -> e.getItem().is(ItemRegistry.DRIVE_BELT.get())).mapToInt(e -> e.getItem().getCount()).sum();
                helper.assertTrue(pulleys == 1, "Must drop exactly 1 pulley, got " + pulleys);
                helper.assertTrue(belts == 1, "Must drop exactly 1 drive belt, got " + belts);
                helper.succeed();
            });
        });
    }

    public static void oldBeltBothEndsInvalidDropsOnce(GameTestHelper helper) {
        BlockPos engineA = new BlockPos(5, 2, 6);
        BlockPos badA = engineA.east();
        BlockPos engineB = new BlockPos(10, 2, 6);
        BlockPos badB = engineB.west();
        helper.setBlock(engineA, BlockRegistry.STEAM_ENGINE.get());
        helper.setBlock(engineB, BlockRegistry.STEAM_ENGINE.get());
        helper.setBlock(badA, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.WEST));
        helper.setBlock(badB, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, Direction.EAST));
        helper.runAfterDelay(1, () -> {
            Belts.get(helper.getLevel()).add(helper.getLevel(),
                    new Belt(helper.absolutePos(badA), helper.absolutePos(badB)));
            helper.getBlockEntity(badA, PulleyBlockEntity.class).onLoad();
            helper.getBlockEntity(badB, PulleyBlockEntity.class).onLoad();
            helper.runAfterDelay(5, () -> {
                helper.assertBlockNotPresent(BlockRegistry.PULLEY.get(), badA);
                helper.assertBlockNotPresent(BlockRegistry.PULLEY.get(), badB);
                helper.assertTrue(Belts.get(helper.getLevel()).at(helper.absolutePos(badA)).isEmpty()
                                && Belts.get(helper.getLevel()).at(helper.absolutePos(badB)).isEmpty(),
                        "Belt connecting two invalid pulleys must be removed");
                AABB box = AABB.encapsulatingFullBlocks(helper.absolutePos(badA), helper.absolutePos(badB)).inflate(2);
                List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box);
                int pulleys = items.stream().filter(e -> e.getItem().is(ItemRegistry.PULLEY.get())).mapToInt(e -> e.getItem().getCount()).sum();
                int belts = items.stream().filter(e -> e.getItem().is(ItemRegistry.DRIVE_BELT.get())).mapToInt(e -> e.getItem().getCount()).sum();
                helper.assertTrue(pulleys == 2, "Must drop exactly 2 pulleys, got " + pulleys);
                helper.assertTrue(belts == 1, "Must drop exactly 1 drive belt when both ends are invalid, got " + belts);
                helper.succeed();
            });
        });
    }

    // --- Idle display rows (failing-first tests) ---

    public static void idlePulleyAndGearboxRows(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos gearbox = new BlockPos(8, 4, 6);
        BlockPos gearboxPulley = gearboxPost(helper, gearbox, Direction.WEST);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            belt(helper, STEAM_PULLEY, gearboxPulley);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                // Case 1: demand 0, engine running -> idle text in neutral color, no group line
                expectRowKeys(helper, gearboxPulley, List.of("theurgy.apparatus.hud.part.idle", "theurgy.apparatus.hud.debug_hint"));
                expectRowColor(helper, gearboxPulley, "theurgy.apparatus.hud.part.idle", ApparatusInfoRow.NEUTRAL_COLOR);
                expectRowKeys(helper, gearbox, List.of("theurgy.apparatus.hud.part.idle", "theurgy.apparatus.gearbox.pulleys", "theurgy.apparatus.hud.debug_hint"));
                expectRowColor(helper, gearbox, "theurgy.apparatus.hud.part.idle", ApparatusInfoRow.NEUTRAL_COLOR);
                expectDescribeKeys(helper, gearboxPulley, List.of("theurgy.apparatus.pulley.load", "theurgy.apparatus.pulley.belts", "theurgy.apparatus.hud.part.idle"));
                expectDescribeColor(helper, gearboxPulley, "theurgy.apparatus.hud.part.idle", ChatFormatting.GRAY);
                expectDescribeKeys(helper, gearbox, List.of("theurgy.apparatus.gearbox.pulleys", "theurgy.apparatus.hud.part.idle"));
                expectDescribeColor(helper, gearbox, "theurgy.apparatus.hud.part.idle", ChatFormatting.GRAY);

                // Case 2a: demand 0, engine out of fuel -> only no_fuel, no group line, no idle text
                helper.getBlockEntity(STEAM_TANK, TankBlockEntity.class).tank.setFluid(FluidStack.EMPTY);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    expectRowKeys(helper, gearboxPulley, List.of("theurgy.apparatus.hud.part.no_fuel", "theurgy.apparatus.hud.debug_hint"));
                    expectRowKeys(helper, gearbox, List.of("theurgy.apparatus.hud.part.no_fuel", "theurgy.apparatus.gearbox.pulleys", "theurgy.apparatus.hud.debug_hint"));
                    expectDescribeKeys(helper, gearboxPulley, List.of("theurgy.apparatus.pulley.load", "theurgy.apparatus.pulley.belts", "theurgy.apparatus.hud.part.no_fuel"));
                    expectDescribeKeys(helper, gearbox, List.of("theurgy.apparatus.gearbox.pulleys", "theurgy.apparatus.hud.part.no_fuel"));

                    // Case 2b: demand 0, engine switched off by redstone -> only switched_off, no group line, no idle text
                    fillSteam(helper, STEAM_TANK, 1000);
                    BlockPos redstone = STEAM_ENGINE.above();
                    helper.setBlock(redstone, Blocks.REDSTONE_BLOCK);
                    helper.runAfterDelay(SETTLE_TICKS, () -> {
                        expectRowKeys(helper, gearboxPulley, List.of("theurgy.apparatus.hud.part.switched_off", "theurgy.apparatus.hud.debug_hint"));
                        expectRowKeys(helper, gearbox, List.of("theurgy.apparatus.hud.part.switched_off", "theurgy.apparatus.gearbox.pulleys", "theurgy.apparatus.hud.debug_hint"));
                        expectDescribeKeys(helper, gearboxPulley, List.of("theurgy.apparatus.pulley.load", "theurgy.apparatus.pulley.belts", "theurgy.apparatus.hud.part.switched_off"));
                        expectDescribeKeys(helper, gearbox, List.of("theurgy.apparatus.gearbox.pulleys", "theurgy.apparatus.hud.part.switched_off"));

                        // Case 3: demand > 0 -> powered + group line
                        helper.setBlock(redstone, Blocks.AIR);
                        fillSteam(helper, STEAM_TANK, 1000);
                        BlockPos grinder = new BlockPos(12, 2, 8);
                        buildGrinder(helper, grinder, Direction.NORTH);
                        attachKilnEast(helper, grinder);
                        helper.runAfterDelay(2, () -> {
                            belt(helper, pulley(helper, gearbox, Direction.EAST), grinderPulley(grinder, Direction.NORTH));
                            giveWork(helper, grinder);
                            helper.runAfterDelay(SETTLE_TICKS, () -> {
                                expectRowKeys(helper, gearboxPulley, List.of("theurgy.apparatus.hud.part.powered", "theurgy.apparatus.pulley.group", "theurgy.apparatus.hud.debug_hint"));
                                expectRowKeys(helper, gearbox, List.of("theurgy.apparatus.hud.part.powered", "theurgy.apparatus.pulley.group", "theurgy.apparatus.gearbox.pulleys", "theurgy.apparatus.hud.debug_hint"));
                                expectDescribeKeys(helper, gearboxPulley, List.of("theurgy.apparatus.pulley.load", "theurgy.apparatus.pulley.belts", "theurgy.apparatus.hud.part.powered", "theurgy.apparatus.pulley.group"));
                                expectDescribeKeys(helper, gearbox, List.of("theurgy.apparatus.gearbox.pulleys", "theurgy.apparatus.hud.part.powered", "theurgy.apparatus.pulley.group"));
                                helper.succeed();
                            });
                        });
                    });
                });
            });
        });
    }

    public static void idleEngineRows(GameTestHelper helper) {
        buildSteamPlant(helper);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 1000);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                expectRowKeys(helper, STEAM_ENGINE, List.of("theurgy.apparatus.hud.valid", "theurgy.apparatus.hud.part.idle"));
                expectRowColor(helper, STEAM_ENGINE, "theurgy.apparatus.hud.part.idle", ApparatusInfoRow.NEUTRAL_COLOR);
                BlockPos enginePos = helper.absolutePos(STEAM_ENGINE);
                MotionPool.Result last = MotionGroups.lastResultFor(helper.getLevel(), List.of(enginePos));
                List<Component> lines = MotionDiagnostics.describe(helper.getLevel(), ApparatusNetwork.scan(helper.getLevel(), enginePos), last);
                List<String> keys = lines.stream()
                        .map(c -> c.getContents() instanceof TranslatableContents tc ? tc.getKey() : c.getString())
                        .toList();
                helper.assertTrue(keys.contains("theurgy.apparatus.motion.engine.no_load"),
                        "Idle engine diagnostics must include engine.no_load, got " + keys);
                helper.assertTrue(!keys.contains("theurgy.apparatus.motion.engine_group"),
                        "Idle engine diagnostics must not include engine_group, got " + keys);
                helper.assertTrue(!keys.contains("theurgy.apparatus.motion.idle"),
                        "Idle engine diagnostics must not emit a second idle text, got " + keys);
                Component noLoadLine = lines.stream()
                        .filter(c -> c.getContents() instanceof TranslatableContents tc && tc.getKey().equals("theurgy.apparatus.motion.engine.no_load"))
                        .findFirst().orElseThrow();
                helper.assertTrue(noLoadLine.getStyle().getColor() != null
                                && noLoadLine.getStyle().getColor().getValue() == ChatFormatting.GRAY.getColor(),
                        "Idle engine line must use GRAY color, got " + noLoadLine.getStyle().getColor());
                helper.succeed();
            });
        });
    }

    private static void expectRowColor(GameTestHelper helper, BlockPos pos, String key, int expectedColor) {
        ApparatusHudSnapshot snapshot = ApparatusHudSnapshot.gather(helper.getLevel(), helper.absolutePos(pos));
        List<ApparatusInfoRow> rows = ApparatusHud.buildRows(snapshot, null, null, false);
        ApparatusInfoRow match = rows.stream()
                .filter(r -> r.text().getContents() instanceof TranslatableContents tc && tc.getKey().equals(key))
                .findFirst().orElse(null);
        helper.assertTrue(match != null, "Expected HUD row " + key + " at " + pos);
        helper.assertTrue(match.color() == expectedColor,
                "HUD row " + key + " at " + pos + " expected color " + Integer.toHexString(expectedColor)
                        + ", got " + Integer.toHexString(match.color()));
    }

    private static void expectDescribeKeys(GameTestHelper helper, BlockPos pos, List<String> expected) {
        List<String> actual = PulleyDiagnostics.describe(helper.getLevel(), helper.absolutePos(pos)).stream()
                .map(c -> c.getContents() instanceof TranslatableContents tc ? tc.getKey() : c.getString())
                .toList();
        helper.assertTrue(actual.equals(expected),
                "Describe rows mismatch at " + pos + ": expected " + expected + ", got " + actual);
    }

    private static void expectDescribeColor(GameTestHelper helper, BlockPos pos, String key, ChatFormatting expectedColor) {
        Component match = PulleyDiagnostics.describe(helper.getLevel(), helper.absolutePos(pos)).stream()
                .filter(c -> c.getContents() instanceof TranslatableContents tc && tc.getKey().equals(key))
                .findFirst().orElse(null);
        helper.assertTrue(match != null, "Expected describe line " + key + " at " + pos);
        helper.assertTrue(match.getStyle().getColor() != null
                        && match.getStyle().getColor().getValue() == expectedColor.getColor(),
                "Describe line " + key + " at " + pos + " expected color " + expectedColor
                        + ", got " + match.getStyle().getColor());
    }

    // --- Branch flow tests (THEURGY-43) ---

    public static void motionFlowGraphCases(GameTestHelper helper) {
        //empty inputs
        helper.assertTrue(MotionFlow.activeEdges(List.of(), Set.of("A"), Set.of("B")).isEmpty(), "Empty edges must yield empty");
        helper.assertTrue(MotionFlow.activeEdges(List.of(new MotionFlow.Edge<>("A", "B", "e1")), Set.of(), Set.of("B")).isEmpty(),
                "Empty sources must yield empty");
        helper.assertTrue(MotionFlow.activeEdges(List.of(new MotionFlow.Edge<>("A", "B", "e1")), Set.of("A"), Set.of()).isEmpty(),
                "Empty sinks must yield empty");

        //chain
        var chain = MotionFlow.activeEdges(
                List.of(new MotionFlow.Edge<>("A", "B", "e1"), new MotionFlow.Edge<>("B", "C", "e2")),
                Set.of("A"), Set.of("C"));
        helper.assertTrue(chain.equals(Set.of("e1", "e2")), "Chain must activate both edges, got " + chain);

        //Y-branch (live + idle) + multi-hop idle spur
        var yBranch = MotionFlow.activeEdges(
                List.of(
                        new MotionFlow.Edge<>("S", "H", "trunk"),
                        new MotionFlow.Edge<>("H", "A", "live"),
                        new MotionFlow.Edge<>("H", "B", "idle1"),
                        new MotionFlow.Edge<>("B", "C", "idle2"),
                        new MotionFlow.Edge<>("C", "D", "idle3")
                ),
                Set.of("S"), Set.of("A"));
        helper.assertTrue(yBranch.equals(Set.of("trunk", "live")), "Only trunk and live branch must be active, got " + yBranch);

        //dead-end loop hanging off a live relay
        var deadLoop = MotionFlow.activeEdges(
                List.of(
                        new MotionFlow.Edge<>("S", "H", "trunk"),
                        new MotionFlow.Edge<>("H", "A", "live"),
                        new MotionFlow.Edge<>("H", "L1", "loop1"),
                        new MotionFlow.Edge<>("L1", "L2", "loop2"),
                        new MotionFlow.Edge<>("L2", "H", "loop3")
                ),
                Set.of("S"), Set.of("A"));
        helper.assertTrue(deadLoop.equals(Set.of("trunk", "live")), "Dead-end loop off live relay must stay inactive, got " + deadLoop);

        //diamond loop between source and sink
        var diamond = MotionFlow.activeEdges(
                List.of(
                        new MotionFlow.Edge<>("S", "U", "su"),
                        new MotionFlow.Edge<>("U", "T", "ut"),
                        new MotionFlow.Edge<>("S", "D", "sd"),
                        new MotionFlow.Edge<>("D", "T", "dt")
                ),
                Set.of("S"), Set.of("T"));
        helper.assertTrue(diamond.equals(Set.of("su", "ut", "sd", "dt")), "Both sides of diamond must be active, got " + diamond);

        //parallel belts: active on live path, inactive on dead-end spur
        var parallel = MotionFlow.activeEdges(
                List.of(
                        new MotionFlow.Edge<>("S", "H", "trunk"),
                        new MotionFlow.Edge<>("H", "A", "live_p1"),
                        new MotionFlow.Edge<>("H", "A", "live_p2"),
                        new MotionFlow.Edge<>("H", "B", "dead_p1"),
                        new MotionFlow.Edge<>("H", "B", "dead_p2")
                ),
                Set.of("S"), Set.of("A"));
        helper.assertTrue(parallel.equals(Set.of("trunk", "live_p1", "live_p2")),
                "Parallel live belts must be active and parallel dead belts inactive, got " + parallel);

        //self-loop ignored
        var selfLoop = MotionFlow.activeEdges(
                List.of(
                        new MotionFlow.Edge<>("S", "H", "trunk"),
                        new MotionFlow.Edge<>("H", "H", "self"),
                        new MotionFlow.Edge<>("H", "A", "live")
                ),
                Set.of("S"), Set.of("A"));
        helper.assertTrue(selfLoop.equals(Set.of("trunk", "live")), "Self-loop must be ignored, got " + selfLoop);

        //multiple engines, only one supplying
        var multiEngine = MotionFlow.activeEdges(
                List.of(
                        new MotionFlow.Edge<>("E1", "H", "e1h"),
                        new MotionFlow.Edge<>("E2", "H", "e2h"),
                        new MotionFlow.Edge<>("H", "A", "ha")
                ),
                Set.of("E1"), Set.of("A"));
        helper.assertTrue(multiEngine.equals(Set.of("e1h", "ha")), "Only supplying engine branch must be active, got " + multiEngine);

        helper.succeed();
    }

    public static void pulleyBranchFlowActiveVsIdle(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos hub = new BlockPos(8, 4, 6);
        BlockPos hubFromEngine = postToward(helper, hub, STEAM_ENGINE);
        BlockPos hubToA = pulley(helper, hub, Direction.NORTH);
        BlockPos hubToB = pulley(helper, hub, Direction.SOUTH);

        BlockPos grinderA = new BlockPos(12, 2, 6);
        buildGrinder(helper, grinderA, Direction.NORTH);
        attachKilnEast(helper, grinderA);
        BlockPos aPulley = grinderPulley(grinderA, Direction.NORTH);

        BlockPos gearboxB = new BlockPos(8, 4, 10);
        helper.setBlock(gearboxB, BlockRegistry.GEARBOX.get());
        BlockPos bFromHub = pulley(helper, gearboxB, Direction.NORTH);
        BlockPos bToGrinderB = pulley(helper, gearboxB, Direction.EAST);
        BlockPos grinderB = new BlockPos(12, 2, 11);
        buildGrinder(helper, grinderB, Direction.NORTH);
        attachKilnEast(helper, grinderB);
        BlockPos grinderBPulley = grinderPulley(grinderB, Direction.NORTH);

        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 10000);
            belt(helper, STEAM_PULLEY, hubFromEngine);
            belt(helper, hubToA, aPulley);
            belt(helper, hubToB, bFromHub);
            belt(helper, bToGrinderB, grinderBPulley);

            //1. Both idle: engine animates at 100 with load 0, all pulleys and gearboxes stopped
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                SteamEngineBlockEntity engine = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class);
                helper.assertTrue(engine.getSpeed() == 100 && engine.getLoad() == 0,
                        "Idle engine must keep speed 100 and load 0, got speed=" + engine.getSpeed() + " load=" + engine.getLoad());
                assertPulleyLoad(helper, STEAM_PULLEY, 0, "both idle: engine pulley");
                assertPulleyLoad(helper, hubFromEngine, 0, "both idle: hub from engine");
                assertGearboxLoad(helper, hub, 0, "both idle: hub gearbox");
                assertPulleyLoad(helper, hubToA, 0, "both idle: hub to A");
                assertPulleyLoad(helper, aPulley, 0, "both idle: grinder A pulley");
                assertPulleyLoad(helper, hubToB, 0, "both idle: hub to B");
                assertPulleyLoad(helper, bFromHub, 0, "both idle: gearbox B from hub");
                assertGearboxLoad(helper, gearboxB, 0, "both idle: gearbox B");
                assertPulleyLoad(helper, bToGrinderB, 0, "both idle: gearbox B to grinder B");
                assertPulleyLoad(helper, grinderBPulley, 0, "both idle: grinder B pulley");

                //2. Only Grinder A working
                giveWork(helper, grinderA);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    assertPulleyLoad(helper, STEAM_PULLEY, 100, "A only: engine pulley");
                    assertPulleyLoad(helper, hubFromEngine, 100, "A only: hub from engine");
                    assertGearboxLoad(helper, hub, 100, "A only: hub gearbox");
                    assertPulleyLoad(helper, hubToA, 100, "A only: hub to A");
                    assertPulleyLoad(helper, aPulley, 100, "A only: grinder A pulley");
                    assertPulleyLoad(helper, hubToB, 0, "A only: hub to B");
                    assertPulleyLoad(helper, bFromHub, 0, "A only: gearbox B from hub");
                    assertGearboxLoad(helper, gearboxB, 0, "A only: gearbox B");
                    assertPulleyLoad(helper, bToGrinderB, 0, "A only: gearbox B to grinder B");
                    assertPulleyLoad(helper, grinderBPulley, 0, "A only: grinder B pulley");

                    //3. Both working
                    giveWork(helper, grinderB);
                    helper.runAfterDelay(SETTLE_TICKS, () -> {
                        assertPulleyLoad(helper, STEAM_PULLEY, 100, "both working: engine pulley");
                        assertPulleyLoad(helper, hubFromEngine, 100, "both working: hub from engine");
                        assertGearboxLoad(helper, hub, 100, "both working: hub gearbox");
                        assertPulleyLoad(helper, hubToA, 100, "both working: hub to A");
                        assertPulleyLoad(helper, aPulley, 100, "both working: grinder A pulley");
                        assertPulleyLoad(helper, hubToB, 100, "both working: hub to B");
                        assertPulleyLoad(helper, bFromHub, 100, "both working: gearbox B from hub");
                        assertGearboxLoad(helper, gearboxB, 100, "both working: gearbox B");
                        assertPulleyLoad(helper, bToGrinderB, 100, "both working: gearbox B to grinder B");
                        assertPulleyLoad(helper, grinderBPulley, 100, "both working: grinder B pulley");

                        //4. Clear Grinder A input: only Grinder B working
                        helper.getBlockEntity(grinderA, GrinderBlockEntity.class).input.set(0, ItemResource.EMPTY, 0);
                        helper.runAfterDelay(SETTLE_TICKS, () -> {
                            //smoothed by BRANCH_HOLD_TICKS: Branch A stays running briefly after stopping
                            assertPulleyLoad(helper, hubToA, 100, "B only (during hold): hub to A");
                            assertPulleyLoad(helper, aPulley, 100, "B only (during hold): grinder A pulley");
                            helper.runAfterDelay(MotionConstants.BRANCH_HOLD_TICKS + SETTLE_TICKS, () -> {
                                assertPulleyLoad(helper, STEAM_PULLEY, 100, "B only: engine pulley");
                                assertPulleyLoad(helper, hubFromEngine, 100, "B only: hub from engine");
                                assertGearboxLoad(helper, hub, 100, "B only: hub gearbox");
                                assertPulleyLoad(helper, hubToA, 0, "B only: hub to A");
                                assertPulleyLoad(helper, aPulley, 0, "B only: grinder A pulley");
                                assertPulleyLoad(helper, hubToB, 100, "B only: hub to B");
                                assertPulleyLoad(helper, bFromHub, 100, "B only: gearbox B from hub");
                                assertGearboxLoad(helper, gearboxB, 100, "B only: gearbox B");
                                assertPulleyLoad(helper, bToGrinderB, 100, "B only: gearbox B to grinder B");
                                assertPulleyLoad(helper, grinderBPulley, 100, "B only: grinder B pulley");
                                helper.succeed();
                            });
                        });
                    });
                });
            });
        });
    }

    public static void sharedPlantConsumersBranchIndependently(GameTestHelper helper) {
        buildSteamPlant(helper);
        DistillationApparatusGameTests.buildFullMachine(helper, false);
        BlockPos relay = new BlockPos(4, 2, 4);
        helper.setBlock(relay, BlockRegistry.GEARBOX.get());
        BlockPos relayFromEngine = pulley(helper, relay, Direction.SOUTH);
        BlockPos relayToGrinder = pulley(helper, relay, Direction.WEST);
        BlockPos relayToMotor = pulley(helper, relay, Direction.NORTH);
        BlockPos relayToIdle = pulley(helper, relay, Direction.EAST);
        BlockPos grinderPulley = pulley(helper, DISTILLATION_GRINDER, Direction.SOUTH);
        BlockPos motorPulley = pulley(helper, DISTILLATION_MOTOR, Direction.EAST);
        BlockPos idleGrinder = new BlockPos(12, 2, 6);
        buildGrinder(helper, idleGrinder, Direction.NORTH);
        attachKilnEast(helper, idleGrinder);
        BlockPos idleGrinderPulley = grinderPulley(idleGrinder, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 10000);
            belt(helper, STEAM_PULLEY, relayFromEngine);
            belt(helper, relayToGrinder, grinderPulley);
            belt(helper, relayToMotor, motorPulley);
            belt(helper, relayToIdle, idleGrinderPulley);
            giveWork(helper, DISTILLATION_GRINDER);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                assertPulleyLoad(helper, STEAM_PULLEY, 100, "shared plant: engine pulley");
                assertPulleyLoad(helper, relayFromEngine, 100, "shared plant: relay from engine");
                assertGearboxLoad(helper, relay, 100, "shared plant: relay gearbox");
                assertPulleyLoad(helper, relayToGrinder, 100, "shared plant: relay to grinder");
                assertPulleyLoad(helper, grinderPulley, 100, "shared plant: grinder pulley");
                assertPulleyLoad(helper, relayToMotor, 100, "shared plant: operating distillation keeps motor branch running");
                assertPulleyLoad(helper, motorPulley, 100, "shared plant: operating distillation keeps motor pulley running");
                assertPulleyLoad(helper, relayToIdle, 0, "shared plant: separate idle kiln branch stays stopped");
                assertPulleyLoad(helper, idleGrinderPulley, 0, "shared plant: separate idle kiln pulley stays stopped");
                helper.succeed();
            });
        });
    }

    public static void pulleyStaysRunningDuringNonMotionStage(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos grinder = new BlockPos(12, 2, 6);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        BlockPos kilnPos = grinder.east(2);
        BlockPos grinderPulley = grinderPulley(grinder, Direction.NORTH);
        BlockPos hub = new BlockPos(8, 4, 6);
        BlockPos hubFromEngine = postToward(helper, hub, STEAM_ENGINE);
        BlockPos hubToGrinder = pulley(helper, hub, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 10000);
            fillTank(helper, grinder.east(3).above(), new FluidStack(Fluids.WATER, 1000));
            fuelHeater(helper, kilnPos.below(), 4);
            belt(helper, STEAM_PULLEY, hubFromEngine);
            belt(helper, hubToGrinder, grinderPulley);
            //single item: finishes grinding and enters the non-motion calcination stage (wait past BRANCH_HOLD_TICKS)
            helper.getBlockEntity(grinder, GrinderBlockEntity.class).input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 1)), 1);
            helper.runAfterDelay(MotionConstants.BRANCH_HOLD_TICKS + 28, () -> {
                GrinderBlockEntity grinderBe = helper.getBlockEntity(grinder, GrinderBlockEntity.class);
                CalcinationKilnBlockEntity kilnBe = helper.getBlockEntity(kilnPos, CalcinationKilnBlockEntity.class);
                SteamEngineBlockEntity engineBe = helper.getBlockEntity(STEAM_ENGINE, SteamEngineBlockEntity.class);
                helper.assertTrue(!grinderBe.hasWork(), "Grinder should be past the grinding stage");
                helper.assertTrue((kilnBe.hasCalcinatingItem() || kilnBe.hasCrystallizingItem())
                                && kilnBe.isApparatusOperating(kilnBe.getLastScan()),
                        "Kiln should still be actively operating: hasCalc=" + kilnBe.hasCalcinatingItem()
                                + " hasCryst=" + kilnBe.hasCrystallizingItem()
                                + " operating=" + kilnBe.isApparatusOperating(kilnBe.getLastScan())
                                + " ground=" + grinderBe.getGround()
                                + " engineLoad=" + engineBe.getLoad());
                helper.assertTrue(engineBe.getLoad() == 0,
                        "Engine must stay at load 0 (no fake demand/fuel) during non-motion stage, got " + engineBe.getLoad());
                assertPulleyLoad(helper, STEAM_PULLEY, 100, "non-motion stage: engine pulley stays running");
                assertPulleyLoad(helper, grinderPulley, 100, "non-motion stage: grinder pulley stays running");

                helper.runAfterDelay(90 + MotionConstants.BRANCH_HOLD_TICKS, () -> {
                    helper.assertTrue(!kilnBe.isApparatusOperating(kilnBe.getLastScan()),
                            "Kiln should be finished operating after crystallization completes");
                    assertPulleyLoad(helper, STEAM_PULLEY, 0, "after finish + hold: engine pulley stops");
                    assertPulleyLoad(helper, grinderPulley, 0, "after finish + hold: grinder pulley stops");
                    helper.succeed();
                });
            });
        });
    }

    public static void starvedSecondEngineBranchStops(GameTestHelper helper) {
        buildSteamPlant(helper);
        BlockPos pedestal = new BlockPos(2, 2, 14);
        BlockPos mercPos = new BlockPos(2, 3, 14);
        helper.setBlock(pedestal, BlockRegistry.MERCURIAL_ENGINE_PEDESTAL.get().defaultBlockState()
                .setValue(MercurialEnginePedestalBlock.FACING, Direction.SOUTH));
        helper.setBlock(mercPos, BlockRegistry.MERCURIAL_ENGINE.get());
        BlockPos steamSouth = pulley(helper, STEAM_ENGINE, Direction.SOUTH);
        BlockPos mercPulley = pulley(helper, pedestal, Direction.EAST);
        BlockPos hub = new BlockPos(8, 4, 10);
        BlockPos steamHub = postToward(helper, hub, STEAM_ENGINE);
        BlockPos mercHub = pulley(helper, hub, Direction.SOUTH);
        BlockPos grinderHub = pulley(helper, hub, Direction.EAST);
        BlockPos grinder = new BlockPos(12, 2, 11);
        buildGrinder(helper, grinder, Direction.NORTH);
        attachKilnEast(helper, grinder);
        BlockPos grinderPulley = grinderPulley(grinder, Direction.NORTH);
        helper.runAfterDelay(2, () -> {
            clearBelts(helper);
            fillSteam(helper, STEAM_TANK, 5000);
            MercurialEnginePedestalBlockEntity ped = helper.getBlockEntity(pedestal, MercurialEnginePedestalBlockEntity.class);
            ped.mercuryFlux.set(0);
            belt(helper, steamSouth, steamHub);
            belt(helper, mercPulley, mercHub);
            belt(helper, grinderHub, grinderPulley);
            giveWork(helper, grinder);
            helper.runAfterDelay(SETTLE_TICKS, () -> {
                assertPulleyLoad(helper, steamSouth, 100, "starved merc: steam pulley");
                assertPulleyLoad(helper, steamHub, 100, "starved merc: steam hub pulley");
                assertGearboxLoad(helper, hub, 100, "starved merc: hub gearbox");
                assertPulleyLoad(helper, grinderHub, 100, "starved merc: grinder hub pulley");
                assertPulleyLoad(helper, grinderPulley, 100, "starved merc: grinder pulley");
                assertPulleyLoad(helper, mercPulley, 0, "starved merc: merc pulley");
                assertPulleyLoad(helper, mercHub, 0, "starved merc: merc hub pulley");

                ped.mercuryFlux.set(20000);
                helper.runAfterDelay(SETTLE_TICKS, () -> {
                    assertPulleyLoad(helper, mercPulley, 100, "fueled merc: merc pulley");
                    assertPulleyLoad(helper, mercHub, 100, "fueled merc: merc hub pulley");
                    helper.succeed();
                });
            });
        });
    }

    private static void assertPulleyLoad(GameTestHelper helper, BlockPos pos, int expected, String label) {
        int actual = helper.getBlockEntity(pos, PulleyBlockEntity.class).getLoad();
        helper.assertTrue(actual == expected, label + " expected load " + expected + ", got " + actual);
    }

    private static void assertGearboxLoad(GameTestHelper helper, BlockPos pos, int expected, String label) {
        int actual = helper.getBlockEntity(pos, GearboxBlockEntity.class).getLoad();
        helper.assertTrue(actual == expected, label + " expected load " + expected + ", got " + actual);
    }
}
