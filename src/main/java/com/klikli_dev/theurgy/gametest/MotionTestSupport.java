// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.heater.HeaterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltRules;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belts;
import com.klikli_dev.theurgy.content.apparatus.multiblock.mercurialengine.MercurialEngineBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyHost;
import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.grinder.GrinderBlockEntity;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.FluidRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Shared helpers for the motion tests: pulleys, gearboxes and drive belts in the test structure, plus the fuel setup.
 * <p>
 * A belt is linked with {@link #belt}, which links exactly the two pulleys it names and fails the test with the rejection
 * from {@link BeltRules#validate} otherwise. A test that is not about linking can use {@link #connectHosts} instead: it
 * chooses the pulleys on the two hosts. No helper turns an empty position into a gearbox: a gearbox is placed by name,
 * with {@link #gearboxPost}.
 * <p>
 * All positions are relative to the structure origin, like the rest of the game tests.
 */
public final class MotionTestSupport {

    /**
     * 24x12x24 empty structure, large enough for belts of the full 16 block range.
     */
    public static final Identifier MOTION_STRUCTURE = Theurgy.loc("motion_belt_test");

    private MotionTestSupport() {
    }

    /**
     * Places a pulley on {@code side} of {@code host}, facing the host. A mercurial engine takes no pulleys itself: its
     * sockets are on the pedestal below it, so {@code host} naming a mercurial engine places the pulley on the pedestal
     * below it instead, on the same side, with {@link Direction#UP} becoming {@link Direction#EAST} (the pedestal has no
     * up socket).
     */
    public static BlockPos pulley(GameTestHelper helper, BlockPos host, Direction side) {
        if (helper.getBlockState(host).getBlock() instanceof MercurialEngineBlock) {
            return pulley(helper, host.below(), side == Direction.UP ? Direction.EAST : side);
        }
        BlockPos pos = host.relative(side);
        helper.setBlock(pos, BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, side.getOpposite()));
        return pos;
    }

    /**
     * Places a gearbox at {@code gearbox} with one pulley on its {@code side}, and returns the pulley. The pulley is the
     * belt endpoint the test links.
     */
    public static BlockPos gearboxPost(GameTestHelper helper, BlockPos gearbox, Direction side) {
        helper.setBlock(gearbox, BlockRegistry.GEARBOX.get());
        return pulley(helper, gearbox, side);
    }

    /**
     * Links the pulleys {@code a} and {@code b} with a belt, exactly these two. Both positions must hold pulleys, and the
     * link must pass {@link BeltRules#validate}, the same check the drive belt item uses. Fails the test otherwise.
     */
    public static void belt(GameTestHelper helper, BlockPos a, BlockPos b) {
        ServerLevel level = helper.getLevel();
        BlockPos absA = helper.absolutePos(a);
        BlockPos absB = helper.absolutePos(b);
        if (!BeltRules.isEndpoint(level, absA) || !BeltRules.isEndpoint(level, absB)) {
            helper.fail("Belt " + a + " -> " + b + " needs a pulley at both ends");
        }
        BeltRules.Rejection rejection = BeltRules.validate(level, absA, absB);
        if (rejection != null) {
            helper.fail("Belt " + a + " -> " + b + " should link, rejected as " + rejection);
        }
        if (!Belts.get(level).add(level, new Belt(absA, absB))) {
            helper.fail("Belt " + a + " -> " + b + " was not added");
        }
    }

    /**
     * Links two hosts (an engine, a machine or a gearbox) with a belt between some pulley of each. The helper places a pulley
     * on a free side of each host, or uses an existing one, and keeps the first combination that passes
     * {@link BeltRules#validate}. For tests that are not about linking: a test about linking names its pulleys and uses
     * {@link #belt}. Never places a gearbox.
     */
    public static void connectHosts(GameTestHelper helper, BlockPos hostA, BlockPos hostB) {
        ServerLevel level = helper.getLevel();
        List<String> rejections = new ArrayList<>();
        for (Mount ma : mountsFor(helper, hostA, hostB)) {
            apply(helper, ma);
            for (Mount mb : mountsFor(helper, hostB, hostA)) {
                if (ma.pulley().equals(mb.pulley())) {
                    continue;
                }
                apply(helper, mb);
                BeltRules.Rejection rejection = BeltRules.validate(level, helper.absolutePos(ma.pulley()), helper.absolutePos(mb.pulley()));
                if (rejection == null && !cutsExistingBelt(helper)) {
                    Belts.get(level).add(level, new Belt(helper.absolutePos(ma.pulley()), helper.absolutePos(mb.pulley())));
                    return;
                }
                rejections.add((rejection != null ? rejection.toString() : "CUTS_EXISTING_BELT") + " at " + ma.pulley() + "/" + mb.pulley());
                revert(helper, mb);
            }
            revert(helper, ma);
        }
        helper.fail("No pulleys link " + hostA + " and " + hostB + ", rejected as " + rejections);
    }

    /**
     * True if a block placed for a new belt now stands on the line of a belt that already exists. Such a placement would cut
     * that belt in the sweep, so the search does not use it.
     */
    private static boolean cutsExistingBelt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Belts belts = Belts.get(level);
        for (Belt existing : belts.all()) {
            if (!inStructure(helper, existing.first())) {
                continue;
            }
            if (BeltRules.blockedBy(level, existing, belts.axisOf(existing), belts.hostOf(existing.first()), belts.hostOf(existing.second())) != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * For tests that are not about linking: makes sure the hosts of the two pulleys are connected by a belt, see
     * {@link #connectHosts}. Does nothing if a belt already links those hosts. The pulleys only name the hosts, so the belt
     * may use other pulleys of them. A test about linking uses {@link #belt} with the pulleys it names.
     */
    public static void ensureBelt(GameTestHelper helper, BlockPos a, BlockPos b) {
        ServerLevel level = helper.getLevel();
        BlockPos hostA = hostOfPulley(helper, a);
        BlockPos hostB = hostOfPulley(helper, b);
        BlockPos absHostA = helper.absolutePos(hostA);
        BlockPos absHostB = helper.absolutePos(hostB);
        Belts belts = Belts.get(level);
        for (Belt belt : belts.all()) {
            BlockPos first = belts.hostOf(belt.first());
            BlockPos second = belts.hostOf(belt.second());
            if (absHostA.equals(first) && absHostB.equals(second) || absHostA.equals(second) && absHostB.equals(first)) {
                return;
            }
        }
        connectHosts(helper, hostA, hostB);
    }

    /**
     * The host of a pulley, in structure coordinates. Fails the test if the position holds no pulley.
     */
    private static BlockPos hostOfPulley(GameTestHelper helper, BlockPos pulley) {
        BlockState state = helper.getBlockState(pulley);
        if (!(state.getBlock() instanceof PulleyBlock)) {
            helper.fail("Expected a pulley at " + pulley + ", found " + state);
        }
        return pulley.relative(state.getValue(PulleyBlock.FACING));
    }

    /**
     * One way to give a host a pulley: a pulley at {@code pulley}, attached to {@code host} on the side {@code normal}
     * (the pulley's free half points along {@code normal}). {@code placesPulley} says whether the mount has to place the
     * pulley first; a mount on an existing pulley places nothing.
     */
    private record Mount(BlockPos pulley, BlockPos host, Direction normal, boolean placesPulley) {
    }

    /**
     * The mounts that can carry a belt from the host {@code pos} towards {@code partner}, best facing first. The host gets a
     * pulley on any free side, or uses one that already exists. An existing pulley is offered together with the other sides
     * of its host, so a full pulley can be replaced.
     */
    private static List<Mount> mountsFor(GameTestHelper helper, BlockPos pos, BlockPos partner) {
        List<Mount> mounts = new ArrayList<>();
        Vec3i toward = partner.subtract(pos);
        BlockState state = helper.getBlockState(pos);
        if (state.isAir()) {
            helper.fail("No host at " + pos + " to mount a pulley on");
        }
        BlockPos host = pos;
        if (state.getBlock() instanceof PulleyBlock) {
            Direction normal = state.getValue(PulleyBlock.FACING).getOpposite();
            host = pos.relative(normal.getOpposite());
        }
        //a mercurial engine's pulleys are on the pedestal below it, not on the engine
        if (helper.getBlockState(host).getBlock() instanceof MercurialEngineBlock) {
            host = host.below();
        }
        BlockState hostState = helper.getBlockState(host);
        if (!(hostState.getBlock() instanceof PulleyHost pulleyHost)) {
            return mounts;
        }
        for (Direction side : Direction.values()) {
            if (!pulleyHost.allowsPulleyOn(helper.getLevel(), host, hostState, side)) {
                continue;
            }
            BlockPos candidate = host.relative(side);
            BlockState candidateState = helper.getBlockState(candidate);
            if (candidateState.getBlock() instanceof PulleyBlock && candidateState.getValue(PulleyBlock.FACING) == side.getOpposite()) {
                mounts.add(new Mount(candidate, host, side, false));
            } else if (candidateState.isAir() && inBounds(candidate)) {
                mounts.add(new Mount(candidate, host, side, true));
            }
        }
        //existing pulleys first, so a test only places a new pulley where it has no pulley to use; then the best facing one
        mounts.sort(Comparator.comparingInt((Mount mount) -> mount.placesPulley() ? 1 : 0)
                .thenComparing(Comparator.comparingInt((Mount mount) -> dot(mount.normal(), toward)).reversed()));
        return mounts;
    }

    private static int dot(Direction normal, Vec3i toward) {
        Vec3i unit = normal.getUnitVec3i();
        return unit.getX() * toward.getX() + unit.getY() * toward.getY() + unit.getZ() * toward.getZ();
    }

    private static void apply(GameTestHelper helper, Mount mount) {
        if (mount.placesPulley()) {
            helper.setBlock(mount.pulley(), BlockRegistry.PULLEY.get().defaultBlockState().setValue(PulleyBlock.FACING, mount.normal().getOpposite()));
        }
    }

    private static void revert(GameTestHelper helper, Mount mount) {
        if (mount.placesPulley()) {
            helper.setBlock(mount.pulley(), Blocks.AIR);
        }
    }

    /**
     * The structure is 24x12x24 and positions are relative to its origin.
     */
    private static boolean inBounds(BlockPos pos) {
        return pos.getX() >= 0 && pos.getX() < 24 && pos.getY() >= 0 && pos.getY() < 12 && pos.getZ() >= 0 && pos.getZ() < 24;
    }

    /**
     * Removes all belts that touch the structure, so tests do not see belts from earlier runs.
     */
    public static void clearBelts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Belts belts = Belts.get(level);
        for (Belt belt : List.copyOf(belts.all())) {
            if (inStructure(helper, belt.first()) || inStructure(helper, belt.second())) {
                belts.remove(level, belt);
            }
        }
    }

    private static boolean inStructure(GameTestHelper helper, BlockPos absolute) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        int dx = absolute.getX() - origin.getX();
        int dy = absolute.getY() - origin.getY();
        int dz = absolute.getZ() - origin.getZ();
        return dx >= -1 && dx < 25 && dy >= -1 && dy < 13 && dz >= -1 && dz < 25;
    }

    public static void fuelHeater(GameTestHelper helper, BlockPos pos, int coal) {
        HeaterBlockEntity heater = helper.getBlockEntity(pos, HeaterBlockEntity.class);
        heater.fuel.set(0, ItemResource.of(new ItemStack(Items.COAL, coal)), coal);
    }

    public static void fillTank(GameTestHelper helper, BlockPos pos, FluidStack stack) {
        helper.getBlockEntity(pos, TankBlockEntity.class).tank.setFluid(stack);
    }

    public static void fillSteam(GameTestHelper helper, BlockPos tankPos, int amount) {
        fillTank(helper, tankPos, new FluidStack(FluidRegistry.STEAM.get(), amount));
    }

    /**
     * Attaches a minimal valid calcination kiln to a grinder's east pipe port so the grinder belongs to a real machine and
     * demands motion when given work. Laid out as a single-block-wide strip east of the grinder:
     * pipe, kiln (heater below), pipe (tank above), collector, pipe, crystallizer.
     */
    public static void attachKilnEast(GameTestHelper helper, BlockPos grinder) {
        helper.setBlock(grinder.east(1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(grinder.east(2), BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(grinder.east(2).below(), BlockRegistry.HEATER.get());
        helper.setBlock(grinder.east(3), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(grinder.east(3).above(), BlockRegistry.TANK.get());
        helper.setBlock(grinder.east(4), BlockRegistry.COLLECTOR.get());
        helper.setBlock(grinder.east(5), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(grinder.east(6), BlockRegistry.CRYSTALLIZER.get());
    }

    /**
     * Same as {@link #attachKilnEast(GameTestHelper, BlockPos)}, laid out west of the grinder.
     */
    public static void attachKilnWest(GameTestHelper helper, BlockPos grinder) {
        helper.setBlock(grinder.west(1), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(grinder.west(2), BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(grinder.west(2).below(), BlockRegistry.HEATER.get());
        helper.setBlock(grinder.west(3), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(grinder.west(3).above(), BlockRegistry.TANK.get());
        helper.setBlock(grinder.west(4), BlockRegistry.COLLECTOR.get());
        helper.setBlock(grinder.west(5), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(grinder.west(6), BlockRegistry.CRYSTALLIZER.get());
    }

    /**
     * Attaches a minimal valid calcination kiln to a grinder's east port via a southbound pipe jog, then lays the kiln out
     * east-to-west so every part uses its EAST/WEST pipe ports without colliding with neighboring grinders.
     */
    public static void attachKilnEastThenSouth(GameTestHelper helper, BlockPos grinder, int southOffset) {
        BlockPos start = grinder.east(1);
        for (int dz = 0; dz <= southOffset; dz++) {
            helper.setBlock(start.south(dz), BlockRegistry.BRASS_PIPE.get());
        }
        BlockPos elbow = start.south(southOffset);
        helper.setBlock(elbow.east(1), BlockRegistry.CALCINATION_KILN.get());
        helper.setBlock(elbow.east(1).below(), BlockRegistry.HEATER.get());
        helper.setBlock(elbow.east(2), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(elbow.east(2).above(), BlockRegistry.TANK.get());
        helper.setBlock(elbow.east(3), BlockRegistry.COLLECTOR.get());
        helper.setBlock(elbow.east(4), BlockRegistry.BRASS_PIPE.get());
        helper.setBlock(elbow.east(5), BlockRegistry.CRYSTALLIZER.get());
    }

    /**
     * Gives the grinder an item to grind, so it has work and demands motion.
     */
    public static void giveWork(GameTestHelper helper, BlockPos grinderPos) {
        GrinderBlockEntity grinder = helper.getBlockEntity(grinderPos, GrinderBlockEntity.class);
        grinder.input.set(0, ItemResource.of(new ItemStack(Items.COBBLESTONE, 1)), 1);
    }

    public static boolean hasLine(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> line.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key));
    }
}
