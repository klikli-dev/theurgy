// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.multiblock.tank.TankBlockEntity;
import com.klikli_dev.theurgy.content.storage.FluidStorageHelper;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;

/**
 * Gametests for liquefying Crystallized Water and Crystallized Lava in the Tank, by hand and with automation.
 */
public class TankGameTests {

    private static final BlockPos TANK_POS = new BlockPos(2, 1, 2);

    private static TankBlockEntity placeTank(GameTestHelper helper) {
        helper.setBlock(TANK_POS, BlockRegistry.TANK.get());
        return helper.getBlockEntity(TANK_POS, TankBlockEntity.class);
    }

    private static BlockHitResult tankHit(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(TANK_POS);
        return new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
    }

    private static void useOnTank(GameTestHelper helper, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.getBlockState(TANK_POS).useItemOn(player.getMainHandItem(), helper.getLevel(), player,
                InteractionHand.MAIN_HAND, tankHit(helper));
    }

    private static void assertTankFluid(GameTestHelper helper, TankBlockEntity tank, Fluid fluid, int amount, String message) {
        FluidStack stack = tank.tank.getFluid();
        helper.assertTrue(stack.is(fluid) && stack.getAmount() == amount,
                message + " (expected " + amount + " mB of " + fluid + ", got " + stack + ")");
    }

    private static String messageKey(Component component) {
        return component.getContents() instanceof TranslatableContents tc ? tc.getKey() : component.getString();
    }

    public static void byHandLiquefiesWaterAndLava(GameTestHelper helper) {
        TankBlockEntity tank = placeTank(helper);
        Player waterPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        useOnTank(helper, waterPlayer, new ItemStack(ItemRegistry.CRYSTALLIZED_WATER.get(), 2));
        assertTankFluid(helper, tank, Fluids.WATER, 1000, "Right-click with Crystallized Water must add 1000 mB water");
        helper.assertTrue(waterPlayer.getMainHandItem().is(ItemRegistry.CRYSTALLIZED_WATER.get())
                        && waterPlayer.getMainHandItem().getCount() == 1,
                "Right-click must consume exactly one crystal");
        useOnTank(helper, waterPlayer, waterPlayer.getMainHandItem());
        assertTankFluid(helper, tank, Fluids.WATER, 2000, "Second right-click must add another 1000 mB water");
        helper.assertTrue(waterPlayer.getMainHandItem().isEmpty(), "Last crystal must be consumed");

        tank.tank.setFluid(FluidStack.EMPTY);
        Player lavaPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        useOnTank(helper, lavaPlayer, new ItemStack(ItemRegistry.CRYSTALLIZED_LAVA.get(), 1));
        assertTankFluid(helper, tank, Fluids.LAVA, 1000, "Right-click with Crystallized Lava must add 1000 mB lava");
        helper.assertTrue(lavaPlayer.getMainHandItem().isEmpty(), "Consumed Crystallized Lava must leave the hand");
        helper.succeed();
    }

    public static void creativeDoesNotConsumeItem(GameTestHelper helper) {
        TankBlockEntity tank = placeTank(helper);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        useOnTank(helper, player, new ItemStack(ItemRegistry.CRYSTALLIZED_WATER.get(), 1));
        assertTankFluid(helper, tank, Fluids.WATER, 1000, "Creative right-click must add 1000 mB water");
        helper.assertTrue(player.getMainHandItem().is(ItemRegistry.CRYSTALLIZED_WATER.get())
                        && player.getMainHandItem().getCount() == 1,
                "Creative right-click must not consume the crystal");
        useOnTank(helper, player, player.getMainHandItem());
        assertTankFluid(helper, tank, Fluids.WATER, 2000, "Creative right-click must work repeatedly");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "Creative crystal must still not be consumed");
        helper.succeed();
    }

    public static void rejectsWhenNotEnoughRoom(GameTestHelper helper) {
        TankBlockEntity tank = placeTank(helper);
        tank.tank.setFluid(new FluidStack(Fluids.WATER, 7500));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack crystal = new ItemStack(ItemRegistry.CRYSTALLIZED_WATER.get(), 1);
        useOnTank(helper, player, crystal);
        assertTankFluid(helper, tank, Fluids.WATER, 7500, "Not enough room must leave the tank unchanged");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "Not enough room must not consume the crystal");
        Component rejection = tank.describeRejection(crystal);
        helper.assertTrue(rejection != null && messageKey(rejection).equals("theurgy.apparatus.tank.rejected.no_room"),
                "Not enough room must report no_room");

        var itemCap = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER,
                helper.absolutePos(TANK_POS), helper.getBlockState(TANK_POS), tank, null);
        helper.assertTrue(itemCap != null, "Tank must expose an item handler");
        try (var tx = Transaction.openRoot()) {
            int inserted = itemCap.insert(0, ItemResource.of(crystal), 1, tx);
            helper.assertTrue(inserted == 0, "Automation must not insert when the whole fluid amount does not fit");
            tx.commit();
        }
        assertTankFluid(helper, tank, Fluids.WATER, 7500, "Rejected automation insert must leave the tank unchanged");
        helper.succeed();
    }

    public static void rejectsOtherFluidAndAcceptsSameFluid(GameTestHelper helper) {
        TankBlockEntity tank = placeTank(helper);
        tank.tank.setFluid(new FluidStack(Fluids.LAVA, 1000));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack waterCrystal = new ItemStack(ItemRegistry.CRYSTALLIZED_WATER.get(), 1);
        useOnTank(helper, player, waterCrystal);
        assertTankFluid(helper, tank, Fluids.LAVA, 1000, "Other fluid must leave the tank unchanged");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "Other fluid must not consume the crystal");
        Component rejection = tank.describeRejection(waterCrystal);
        helper.assertTrue(rejection != null && messageKey(rejection).equals("theurgy.apparatus.tank.rejected.wrong_fluid"),
                "Other fluid must report wrong_fluid");

        var itemCap = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER,
                helper.absolutePos(TANK_POS), helper.getBlockState(TANK_POS), tank, null);
        helper.assertTrue(itemCap != null, "Tank must expose an item handler");
        try (var tx = Transaction.openRoot()) {
            helper.assertTrue(itemCap.insert(0, ItemResource.of(waterCrystal), 1, tx) == 0,
                    "Automation must reject a different fluid");
        }
        assertTankFluid(helper, tank, Fluids.LAVA, 1000, "Rejected automation insert must leave lava unchanged");

        Player lavaPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
        useOnTank(helper, lavaPlayer, new ItemStack(ItemRegistry.CRYSTALLIZED_LAVA.get(), 1));
        assertTankFluid(helper, tank, Fluids.LAVA, 2000, "Same fluid must be accepted on top of existing lava");
        helper.assertTrue(lavaPlayer.getMainHandItem().isEmpty(), "Accepted lava crystal must be consumed");
        helper.succeed();
    }

    public static void hopperInsertionAndAnySide(GameTestHelper helper) {
        TankBlockEntity tank = placeTank(helper);
        BlockPos hopperPos = TANK_POS.above();
        helper.setBlock(hopperPos, Blocks.HOPPER.defaultBlockState());
        helper.runAfterDelay(1, () -> {
            HopperBlockEntity hopper = helper.getBlockEntity(hopperPos, HopperBlockEntity.class);
            hopper.setItem(0, new ItemStack(ItemRegistry.CRYSTALLIZED_WATER.get(), 2));
        });
        helper.runAfterDelay(30, () -> {
            assertTankFluid(helper, tank, Fluids.WATER, 2000, "Hopper must liquefy 2 crystals into 2000 mB water");
            HopperBlockEntity hopper = helper.getBlockEntity(hopperPos, HopperBlockEntity.class);
            helper.assertTrue(hopper.isEmpty(), "Hopper must be empty after inserting both crystals");

            var level = helper.getLevel();
            BlockPos abs = helper.absolutePos(TANK_POS);
            var state = helper.getBlockState(TANK_POS);
            for (Direction side : Direction.values()) {
                var sideCap = level.getCapability(CapabilityRegistry.ITEM_HANDLER, abs, state, tank, side);
                helper.assertTrue(sideCap != null, "Tank item handler must be available from side " + side);
            }
            var northCap = level.getCapability(CapabilityRegistry.ITEM_HANDLER, abs, state, tank, Direction.NORTH);
            try (var tx = Transaction.openRoot()) {
                int inserted = northCap.insert(0, ItemResource.of(new ItemStack(ItemRegistry.CRYSTALLIZED_WATER.get())), 6, tx);
                helper.assertTrue(inserted == 6, "Side automation must liquefy every item in a stack, got " + inserted);
                tx.commit();
            }
            assertTankFluid(helper, tank, Fluids.WATER, 8000, "Tank must be full after 6 more crystals");
            try (var tx = Transaction.openRoot()) {
                helper.assertTrue(northCap.insert(0, ItemResource.of(new ItemStack(ItemRegistry.CRYSTALLIZED_WATER.get())), 1, tx) == 0,
                        "Full tank must reject further crystals");
            }
            helper.succeed();
        });
    }

    public static void simulatedAndAbortedInsertsChangeNothing(GameTestHelper helper) {
        TankBlockEntity tank = placeTank(helper);
        var itemCap = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER,
                helper.absolutePos(TANK_POS), helper.getBlockState(TANK_POS), tank, null);
        helper.assertTrue(itemCap != null, "Tank must expose an item handler");
        ItemStack crystal = new ItemStack(ItemRegistry.CRYSTALLIZED_WATER.get(), 1);

        ItemStack simulatedRemainder = ItemUtil.insertItemReturnRemaining(itemCap, crystal, true, null);
        helper.assertTrue(simulatedRemainder.isEmpty(), "Simulation must report that the crystal can be inserted");
        helper.assertTrue(tank.tank.isEmpty(), "Simulated insert must not change the tank");
        helper.assertTrue(itemCap.getResource(0).isEmpty() && itemCap.getAmountAsLong(0) == 0,
                "Tank item handler must never store items");

        try (var tx = Transaction.openRoot()) {
            helper.assertTrue(itemCap.insert(0, ItemResource.of(crystal), 1, tx) == 1, "Insert must succeed in its transaction");
            // No commit: closing the root transaction aborts it.
        }
        helper.assertTrue(tank.tank.isEmpty(), "Aborted insert must not change the tank");

        try (var outer = Transaction.openRoot()) {
            try (var inner = Transaction.open(outer)) {
                helper.assertTrue(itemCap.insert(0, ItemResource.of(crystal), 1, inner) == 1,
                        "Insert must succeed in a nested transaction");
                inner.commit();
            }
            // No outer commit: the whole transaction still aborts.
        }
        helper.assertTrue(tank.tank.isEmpty(), "Aborted outer transaction must roll back nested fluid changes");

        try (var tx = Transaction.openRoot()) {
            helper.assertTrue(itemCap.insert(0, ItemResource.of(crystal), 1, tx) == 1, "Committed insert must succeed");
            tx.commit();
        }
        assertTankFluid(helper, tank, Fluids.WATER, 1000, "Committed insert must add 1000 mB water");
        helper.assertTrue(itemCap.getResource(0).isEmpty() && itemCap.getAmountAsLong(0) == 0,
                "Tank item handler must still store no items after a committed insert");
        helper.succeed();
    }

    public static void fluidCapabilityExtractionAndNoItemExtraction(GameTestHelper helper) {
        TankBlockEntity tank = placeTank(helper);
        var itemCap = helper.getLevel().getCapability(CapabilityRegistry.ITEM_HANDLER,
                helper.absolutePos(TANK_POS), helper.getBlockState(TANK_POS), tank, null);
        helper.assertTrue(itemCap != null, "Tank must expose an item handler");
        ItemStack crystal = new ItemStack(ItemRegistry.CRYSTALLIZED_WATER.get(), 1);
        try (var tx = Transaction.openRoot()) {
            helper.assertTrue(itemCap.insert(0, ItemResource.of(crystal), 1, tx) == 1, "Crystal insert must succeed");
            tx.commit();
        }
        assertTankFluid(helper, tank, Fluids.WATER, 1000, "Tank must contain 1000 mB water before extraction");

        helper.assertTrue(itemCap.getResource(0).isEmpty() && itemCap.getAmountAsLong(0) == 0,
                "Tank item handler must show nothing stored");
        try (var tx = Transaction.openRoot()) {
            helper.assertTrue(itemCap.extract(0, ItemResource.of(crystal), 1, tx) == 0,
                    "Tank item handler must not extract the inserted crystal");
        }
        helper.assertTrue(ResourceHandlerUtil.extractFirst(itemCap, resource -> true, 64, null) == null,
                "Tank item handler must not expose anything extractable");

        var fluidCap = helper.getLevel().getCapability(CapabilityRegistry.FLUID_HANDLER,
                helper.absolutePos(TANK_POS), helper.getBlockState(TANK_POS), tank, null);
        helper.assertTrue(fluidCap != null, "Tank must expose its existing fluid handler");
        FluidStack simulated = FluidStorageHelper.drain(fluidCap, new FluidStack(Fluids.WATER, 1000), true);
        helper.assertTrue(simulated.is(Fluids.WATER) && simulated.getAmount() == 1000,
                "Simulated fluid drain must report 1000 mB water");
        assertTankFluid(helper, tank, Fluids.WATER, 1000, "Simulated fluid drain must leave the tank unchanged");
        FluidStack extracted = FluidStorageHelper.drain(fluidCap, new FluidStack(Fluids.WATER, 1000), false);
        helper.assertTrue(extracted.is(Fluids.WATER) && extracted.getAmount() == 1000,
                "Fluid capability must extract exactly 1000 mB water, got " + extracted);
        helper.assertTrue(tank.tank.isEmpty(), "Tank must be empty after fluid extraction");
        helper.succeed();
    }

    public static void roundTripBucketToCrystalToBucket(GameTestHelper helper) {
        TankBlockEntity tank = placeTank(helper);
        roundTrip(helper, tank, Fluids.WATER, Items.WATER_BUCKET, ItemRegistry.CRYSTALLIZED_WATER.get());
        tank.tank.setFluid(FluidStack.EMPTY);
        roundTrip(helper, tank, Fluids.LAVA, Items.LAVA_BUCKET, ItemRegistry.CRYSTALLIZED_LAVA.get());
        helper.succeed();
    }

    private static void roundTrip(GameTestHelper helper, TankBlockEntity tank, Fluid fluid, Item bucketItem, Item crystalItem) {
        var level = helper.getLevel();
        CraftingInput craftingInput = CraftingInput.of(2, 1, List.of(
                new ItemStack(ItemRegistry.STRATA_SALT.get()),
                new ItemStack(bucketItem)
        ));
        var recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, craftingInput, level);
        helper.assertTrue(recipe.isPresent(), "Crafting recipe for " + crystalItem + " must exist");
        ItemStack crystal = recipe.get().value().assemble(craftingInput);
        helper.assertTrue(crystal.is(crystalItem) && crystal.getCount() == 1,
                "One bucket + salt must craft exactly one crystal, got " + crystal);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        useOnTank(helper, player, crystal.copy());
        assertTankFluid(helper, tank, fluid, 1000, "One crystal must yield exactly one bucket of fluid");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "Round-trip crystal must be consumed");

        var fluidCap = level.getCapability(CapabilityRegistry.FLUID_HANDLER,
                helper.absolutePos(TANK_POS), helper.getBlockState(TANK_POS), tank, null);
        helper.assertTrue(fluidCap != null, "Tank must expose its existing fluid handler");
        FluidStack drained = FluidStorageHelper.drain(fluidCap, new FluidStack(fluid, 1000), false);
        helper.assertTrue(drained.is(fluid) && drained.getAmount() == 1000,
                "Fluid capability must drain exactly one bucket of the round-trip fluid, got " + drained);
        helper.assertTrue(tank.tank.isEmpty(), "Tank must be empty after the round trip");
    }
}
