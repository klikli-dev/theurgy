// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.MercuryCapacitorBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercurycapacitor.SideMode;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterSelectedPoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBank;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryConnections;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxbattery.MercuryFluxBatteryConnections.ConnectionType;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxtransmitter.MercuryFluxTransmitterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.ExcitationCoilBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.ApparatusPipe;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pipe.PipeLane;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import com.klikli_dev.theurgy.registry.DataComponentRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;

/**
 * Game tests for the Mercury Flux Battery: bank storage behaviour, separation from the legacy capacitor, generator
 * output, side modes, redstone, drops, save/load, renderer client data and recipe.
 */
@SuppressWarnings({"deprecation", "removal"})
public final class MercuryFluxBatteryGameTests {

    private static final BlockPos BATTERY_POS = new BlockPos(2, 1, 2);

    public static void placementDefaultStateAndShape(GameTestHelper helper) {
        helper.setBlock(BATTERY_POS, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.assertBlockPresent(BlockRegistry.MERCURY_FLUX_BATTERY.get(), BATTERY_POS);
        helper.assertBlockProperty(BATTERY_POS, BlockStateProperties.ENABLED, true);
        helper.assertBlockProperty(BATTERY_POS, MercuryFluxBatteryBlock.LIGHT_LEVEL, 0);
        for (Direction direction : Direction.values()) {
            helper.assertBlockProperty(BATTERY_POS, MercuryFluxBatteryBlock.PROPERTY_BY_DIRECTION.get(direction), false);
        }
        helper.assertTrue(helper.getBlockState(BATTERY_POS).getRenderShape() == RenderShape.MODEL,
                "Battery must use MODEL render shape so the multipart blockstate is baked into the chunk mesh");

        var bank = bankAt(helper, BATTERY_POS);
        helper.assertTrue(MercuryFluxBatteryBlockEntity.CAPACITY == 500_000,
                "Battery capacity constant must be its own 500,000 constant");
        helper.assertTrue(bank.getCapacityAsLong() == MercuryFluxBatteryBlockEntity.CAPACITY,
                "Single battery capacity should be " + MercuryFluxBatteryBlockEntity.CAPACITY + ", got " + bank.getCapacityAsLong());
        helper.assertTrue(bank.getBlockCount() == 1 && bank.getAmountAsLong() == 0,
                "Single battery should start empty and count one block");

        var state = helper.getBlockState(BATTERY_POS);
        VoxelShape collision = state.getCollisionShape(helper.getLevel(), helper.absolutePos(BATTERY_POS));
        VoxelShape outline = state.getShape(helper.getLevel(), helper.absolutePos(BATTERY_POS));
        assertBatteryShape(helper, collision, "collision");
        assertBatteryShape(helper, outline, "outline");
        for (Direction direction : Direction.values()) {
            helper.assertTrue(state.isFaceSturdy(helper.getLevel(), helper.absolutePos(BATTERY_POS), direction),
                    "Battery must support attachments on face " + direction
                            + " so emitters, relays and connectors can be placed on it");
        }
        helper.succeed();
    }

    private static void assertBatteryShape(GameTestHelper helper, VoxelShape shape, String name) {
        AABB bounds = shape.bounds();
        helper.assertTrue(Math.abs(bounds.minX - 1.0 / 16.0) < 1.0E-4 && Math.abs(bounds.maxX - 15.0 / 16.0) < 1.0E-4
                        && Math.abs(bounds.minZ - 1.0 / 16.0) < 1.0E-4 && Math.abs(bounds.maxZ - 15.0 / 16.0) < 1.0E-4,
                "Battery " + name + " should be 14 px wide, got " + bounds);
        helper.assertTrue(Math.abs(bounds.minY) < 1.0E-4 && Math.abs(bounds.maxY - 1.0) < 1.0E-4,
                "Battery " + name + " should be full height, got " + bounds);
    }

    public static void connectionPropertiesPlaceRemoveAndRotate(GameTestHelper helper) {
        BlockPos a = new BlockPos(2, 1, 2);
        BlockPos east = new BlockPos(3, 1, 2);
        BlockPos above = new BlockPos(2, 2, 2);
        BlockPos capacitor = new BlockPos(2, 1, 3);
        helper.setBlock(a, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(east, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(above, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(capacitor, BlockRegistry.MERCURY_CAPACITOR.get());

        // Placement sets both sides of every shared battery face; a capacitor neighbour does not connect.
        helper.assertBlockProperty(a, MercuryFluxBatteryBlock.EAST, true);
        helper.assertBlockProperty(east, MercuryFluxBatteryBlock.WEST, true);
        helper.assertBlockProperty(a, MercuryFluxBatteryBlock.UP, true);
        helper.assertBlockProperty(above, MercuryFluxBatteryBlock.DOWN, true);
        helper.assertBlockProperty(a, MercuryFluxBatteryBlock.SOUTH, false);
        helper.assertBlockProperty(a, MercuryFluxBatteryBlock.NORTH, false);
        helper.assertBlockProperty(a, MercuryFluxBatteryBlock.WEST, false);
        helper.assertBlockProperty(a, MercuryFluxBatteryBlock.DOWN, false);
        helper.assertBlockProperty(east, MercuryFluxBatteryBlock.EAST, false);

        // Both sides of a shared face agree, both for placement and for later shape updates.
        helper.assertTrue(helper.getBlockState(a).getValue(MercuryFluxBatteryBlock.EAST)
                        == helper.getBlockState(east).getValue(MercuryFluxBatteryBlock.WEST),
                "East and west neighbours must agree on their shared face");
        helper.assertTrue(helper.getBlockState(a).getValue(MercuryFluxBatteryBlock.UP)
                        == helper.getBlockState(above).getValue(MercuryFluxBatteryBlock.DOWN),
                "Up and down neighbours must agree on their shared face");
        helper.setBlock(east, Blocks.AIR);
        helper.setBlock(above, Blocks.AIR);
        helper.runAfterDelay(1, () -> {
            helper.assertBlockProperty(a, MercuryFluxBatteryBlock.EAST, false);
            helper.assertBlockProperty(a, MercuryFluxBatteryBlock.UP, false);
            helper.assertBlockProperty(a, MercuryFluxBatteryBlock.SOUTH, false);

            var battery = BlockRegistry.MERCURY_FLUX_BATTERY.get().defaultBlockState()
                    .setValue(MercuryFluxBatteryBlock.UP, true)
                    .setValue(MercuryFluxBatteryBlock.DOWN, false)
                    .setValue(MercuryFluxBatteryBlock.NORTH, true)
                    .setValue(MercuryFluxBatteryBlock.EAST, true)
                    .setValue(MercuryFluxBatteryBlock.SOUTH, false)
                    .setValue(MercuryFluxBatteryBlock.WEST, false);

            BlockState cw = battery.rotate(Rotation.CLOCKWISE_90);
            helper.assertTrue(cw.getValue(MercuryFluxBatteryBlock.UP) && !cw.getValue(MercuryFluxBatteryBlock.DOWN),
                    "90 degree rotation must keep vertical face connections");
            helper.assertTrue(!cw.getValue(MercuryFluxBatteryBlock.NORTH)
                            && cw.getValue(MercuryFluxBatteryBlock.EAST)
                            && cw.getValue(MercuryFluxBatteryBlock.SOUTH)
                            && !cw.getValue(MercuryFluxBatteryBlock.WEST),
                    "CLOCKWISE_90 must rotate north->east and east->south");
            BlockState cw180 = battery.rotate(Rotation.CLOCKWISE_180);
            helper.assertTrue(cw180.getValue(MercuryFluxBatteryBlock.SOUTH)
                            && !cw180.getValue(MercuryFluxBatteryBlock.NORTH)
                            && cw180.getValue(MercuryFluxBatteryBlock.WEST)
                            && !cw180.getValue(MercuryFluxBatteryBlock.EAST),
                    "CLOCKWISE_180 must rotate north->south and east->west");
            BlockState ccw = battery.rotate(Rotation.COUNTERCLOCKWISE_90);
            helper.assertTrue(ccw.getValue(MercuryFluxBatteryBlock.WEST)
                            && ccw.getValue(MercuryFluxBatteryBlock.NORTH)
                            && !ccw.getValue(MercuryFluxBatteryBlock.SOUTH)
                            && !ccw.getValue(MercuryFluxBatteryBlock.EAST),
                    "COUNTERCLOCKWISE_90 must rotate north->west and east->north");
            helper.assertTrue(cw.rotate(Rotation.COUNTERCLOCKWISE_90).equals(battery),
                    "Rotating back must restore the connection state");

            BlockState leftRight = battery.mirror(Mirror.LEFT_RIGHT);
            helper.assertTrue(leftRight.getValue(MercuryFluxBatteryBlock.SOUTH)
                            && !leftRight.getValue(MercuryFluxBatteryBlock.NORTH)
                            && leftRight.getValue(MercuryFluxBatteryBlock.EAST)
                            && !leftRight.getValue(MercuryFluxBatteryBlock.WEST)
                            && leftRight.getValue(MercuryFluxBatteryBlock.UP)
                            && !leftRight.getValue(MercuryFluxBatteryBlock.DOWN),
                    "LEFT_RIGHT mirror must swap north/south and keep east/west");
            BlockState frontBack = battery.mirror(Mirror.FRONT_BACK);
            helper.assertTrue(frontBack.getValue(MercuryFluxBatteryBlock.NORTH)
                            && !frontBack.getValue(MercuryFluxBatteryBlock.SOUTH)
                            && !frontBack.getValue(MercuryFluxBatteryBlock.EAST)
                            && frontBack.getValue(MercuryFluxBatteryBlock.WEST)
                            && frontBack.getValue(MercuryFluxBatteryBlock.UP),
                    "FRONT_BACK mirror must swap east/west and keep north/south");
            helper.succeed();
        });
    }

    public static void bankMergeSplitAndConservation(GameTestHelper helper) {
        BlockPos a = new BlockPos(1, 1, 2);
        BlockPos b = new BlockPos(2, 1, 2);
        BlockPos c = new BlockPos(3, 1, 2);
        helper.setBlock(a, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(b, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(c, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        var bank = bankAt(helper, b);
        helper.assertTrue(bank.getBlockCount() == 3, "Three in a row should merge into a 3-block battery bank");
        helper.assertTrue(bank.getCapacityAsLong() == 3L * MercuryFluxBatteryBlockEntity.CAPACITY,
                "Three merged batteries should have 3x capacity");
        helper.assertTrue(insert(bank, 3000) == 3000, "3-block battery bank should accept 3000 flux");
        helper.assertTrue(extract(bank, 900) == 900, "3-block battery bank should extract 900 flux");
        helper.assertTrue(bank.getAmountAsLong() == 2100, "Bank should keep 2100 flux after extract");
        for (BlockPos pos : List.of(a, b, c)) {
            helper.assertTrue(helper.getBlockEntity(pos, MercuryFluxBatteryBlockEntity.class).getStoredFlux() == 700,
                    "Each of 3 battery shares should hold 700 flux after balanced extract");
        }

        helper.getLevel().destroyBlock(helper.absolutePos(b), true, null);
        helper.runAfterDelay(1, () -> {
            var leftBank = bankAt(helper, a);
            var rightBank = bankAt(helper, c);
            helper.assertTrue(leftBank.getBlockCount() == 1 && rightBank.getBlockCount() == 1,
                    "Breaking the middle battery should split the bank");
            helper.assertTrue(leftBank.getAmountAsLong() == 700 && rightBank.getAmountAsLong() == 700,
                    "Split battery banks should keep their own 700 shares");

            List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(helper.absolutePos(b)).inflate(2.0));
            int droppedShare = -1;
            for (ItemEntity item : items) {
                ItemStack stack = item.getItem();
                if (stack.is(ItemRegistry.MERCURY_FLUX_BATTERY.get())) {
                    droppedShare = stack.getOrDefault(DataComponentRegistry.MERCURY_FLUX_STORAGE.get(), -1);
                }
            }
            helper.assertTrue(droppedShare == 700,
                    "Broken battery item should keep the block's 700 flux share, got " + droppedShare);
            helper.assertTrue(leftBank.getAmountAsLong() + rightBank.getAmountAsLong() + droppedShare == 2100,
                    "Breaking must conserve all flux");
            helper.succeed();
        });
    }

    public static void doesNotMergeWithCapacitorsAndNoPingPong(GameTestHelper helper) {
        BlockPos batteryPos = new BlockPos(1, 1, 2);
        BlockPos capacitorPos = new BlockPos(2, 1, 2);
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(capacitorPos, BlockRegistry.MERCURY_CAPACITOR.get());

        var batteryBank = bankAt(helper, batteryPos);
        var capacitorBE = helper.getBlockEntity(capacitorPos, MercuryCapacitorBlockEntity.class);
        helper.assertTrue(batteryBank.getBlockCount() == 1,
                "Battery next to the legacy capacitor must stay a single-block battery bank");
        helper.assertTrue(batteryBank.getCapacityAsLong() == MercuryFluxBatteryBlockEntity.CAPACITY
                        && capacitorBE.mercuryFluxHandler.getCapacityAsInt() == MercuryCapacitorBlockEntity.CAPACITY,
                "Battery and legacy capacitor must each keep their own capacity");
        helper.assertTrue(MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(capacitorPos)) == null,
                "Battery bank lookup must not return the legacy capacitor");
        helper.assertTrue(!BlockRegistry.MERCURY_FLUX_BATTERY.get().connectsDirectlyTo(
                        helper.getBlockState(batteryPos), Direction.EAST, helper.getBlockState(capacitorPos)),
                "Battery and legacy capacitor must not link directly");

        helper.assertTrue(insert(batteryBank, 1000) == 1000, "Battery bank should accept 1000 flux");
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = capacitorBE.mercuryFluxHandler.insert(2000, tx);
            tx.commit();
            helper.assertTrue(inserted == 2000, "Legacy capacitor should accept 2000 flux");
        }
        helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class)
                .setSideMode(Direction.EAST, SideMode.BOTH);
        capacitorBE.setSideMode(Direction.WEST, SideMode.BOTH);

        // Also check flux does not move through any other capability access on the touching faces.
        MercuryFluxHandler batteryEast = helper.getLevel().getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER,
                helper.absolutePos(batteryPos), Direction.EAST);
        MercuryFluxHandler capacitorWest = helper.getLevel().getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER,
                helper.absolutePos(capacitorPos), Direction.WEST);
        helper.assertTrue(batteryEast != null && capacitorWest != null, "Touching storage faces still expose handlers");
        helper.assertTrue(doInsert(batteryEast, 50) == 0 && doExtract(batteryEast, 50) == 0,
                "Battery face touching the legacy capacitor must be inert");

        helper.runAfterDelay(60, () -> {
            helper.assertTrue(bankAt(helper, batteryPos).getAmountAsLong() == 1000,
                    "Battery must keep its 1000 flux and never push into the legacy capacitor");
            helper.assertTrue(capacitorBE.mercuryFluxHandler.getAmountAsInt() == 2000,
                    "Legacy capacitor must keep its 2000 flux and never push into the battery");
            helper.succeed();
        });
    }

    public static void sideModesAndRedstone(GameTestHelper helper) {
        BlockPos a = new BlockPos(2, 1, 2);
        BlockPos b = new BlockPos(3, 1, 2);
        helper.setBlock(a, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(b, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        var beA = helper.getBlockEntity(a, MercuryFluxBatteryBlockEntity.class);
        var beB = helper.getBlockEntity(b, MercuryFluxBatteryBlockEntity.class);

        helper.assertTrue(beA.getSideMode(Direction.UP) == SideMode.OUTPUT
                        && beA.getSideMode(Direction.DOWN) == SideMode.OUTPUT
                        && beA.getSideMode(Direction.NORTH) == SideMode.INPUT
                        && beA.getSideMode(Direction.SOUTH) == SideMode.INPUT
                        && beA.getSideMode(Direction.EAST) == SideMode.INPUT
                        && beA.getSideMode(Direction.WEST) == SideMode.INPUT,
                "Battery default side modes must be UP/DOWN output and sides input");

        MercuryFluxHandler north = helper.getLevel().getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER,
                helper.absolutePos(a), Direction.NORTH);
        helper.assertTrue(north != null, "Battery should expose capability on outer north face");
        helper.assertTrue(doInsert(north, 100) == 100 && doExtract(north, 10) == 0,
                "INPUT face should accept inserts and reject extracts");
        beA.setSideMode(Direction.NORTH, SideMode.OUTPUT);
        helper.assertTrue(doInsert(north, 50) == 0 && doExtract(north, 30) == 30,
                "OUTPUT face should reject inserts and extract from bank");
        helper.assertTrue(beA.getBankStoredFlux() == 70, "Battery bank should be at 70 after extract");

        beA.setSideMode(Direction.EAST, SideMode.BOTH);
        beB.setSideMode(Direction.WEST, SideMode.BOTH);
        MercuryFluxHandler internalA = helper.getLevel().getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER,
                helper.absolutePos(a), Direction.EAST);
        MercuryFluxHandler internalB = helper.getLevel().getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER,
                helper.absolutePos(b), Direction.WEST);
        helper.assertTrue(internalA != null && internalB != null, "Internal faces still expose handlers");
        helper.assertTrue(doInsert(internalA, 100) == 0 && doInsert(internalB, 100) == 0
                        && doExtract(internalA, 100) == 0 && doExtract(internalB, 100) == 0,
                "Internal faces between battery bank members must not transfer");

        BlockPos redstonePos = new BlockPos(2, 2, 2);
        helper.setBlock(redstonePos, Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(a, BlockStateProperties.ENABLED, false);
        helper.assertTrue(!beA.isEnabled(), "Redstone signal must disable the battery block");
        MercuryFluxHandler disabledNorth = helper.getLevel().getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER,
                helper.absolutePos(a), Direction.NORTH);
        helper.assertTrue(doInsert(disabledNorth, 10) == 0 && doExtract(disabledNorth, 10) == 0,
                "Disabled battery block must reject inserts and extracts on its own faces");
        MercuryFluxHandler enabledNorth = helper.getLevel().getCapability(CapabilityRegistry.MERCURY_FLUX_HANDLER,
                helper.absolutePos(b), Direction.NORTH);
        helper.assertTrue(doInsert(enabledNorth, 10) == 10,
                "Enabled member of the same battery bank must keep working");
        helper.setBlock(redstonePos, Blocks.AIR);
        helper.runAfterDelay(1, () -> {
            helper.assertBlockProperty(a, BlockStateProperties.ENABLED, true);
            helper.succeed();
        });
    }

    public static void saveLoadPreservesSharesAndSideModes(GameTestHelper helper) {
        BlockPos a = new BlockPos(2, 1, 2);
        BlockPos b = new BlockPos(3, 1, 2);
        helper.setBlock(a, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(b, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        var bank = bankAt(helper, a);
        helper.assertTrue(insert(bank, 1000) == 1000, "Setup insert should commit 1000 flux");
        var beA = helper.getBlockEntity(a, MercuryFluxBatteryBlockEntity.class);
        beA.setSideMode(Direction.EAST, SideMode.BOTH);

        var registries = helper.getLevel().registryAccess();
        CompoundTag savedA = beA.saveWithoutMetadata(registries);
        CompoundTag savedB = helper.getBlockEntity(b, MercuryFluxBatteryBlockEntity.class).saveWithoutMetadata(registries);

        var detached = new MercuryFluxBatteryBlockEntity(helper.absolutePos(a), beA.getBlockState());
        detached.setLevel(helper.getLevel());
        detached.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, savedA));
        helper.assertTrue(detached.getStoredFlux() == 500, "Detached battery load should restore its 500 share");
        helper.assertTrue(detached.getSideMode(Direction.EAST) == SideMode.BOTH,
                "Detached battery load should restore side modes");

        helper.assertTrue(extract(bank, 400) == 400, "Mutating extract should commit");
        beA.loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, savedA));
        helper.getBlockEntity(b, MercuryFluxBatteryBlockEntity.class)
                .loadAdditional(TagValueInput.create(ProblemReporter.DISCARDING, registries, savedB));
        var reloaded = bankAt(helper, a);
        helper.assertTrue(reloaded.getAmountAsLong() == 1000, "Reloaded battery bank should restore saved 1000 total");
        helper.assertTrue(reloaded.getBlockCount() == 2, "Reloaded battery bank should contain both blocks");
        helper.assertTrue(reloaded.getCapacityAsLong() == 2L * MercuryFluxBatteryBlockEntity.CAPACITY,
                "Reloaded battery bank should restore 2x capacity");
        helper.succeed();
    }

    public static void columnIndexAndConnectionsAreCachedAndInvalidated(GameTestHelper helper) {
        BlockPos bottom = new BlockPos(2, 1, 4);
        BlockPos middle = new BlockPos(2, 2, 4);
        BlockPos top = new BlockPos(2, 3, 4);
        helper.setBlock(bottom, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(middle, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(top, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        var bottomBe = helper.getBlockEntity(bottom, MercuryFluxBatteryBlockEntity.class);
        var middleBe = helper.getBlockEntity(middle, MercuryFluxBatteryBlockEntity.class);
        var topBe = helper.getBlockEntity(top, MercuryFluxBatteryBlockEntity.class);
        helper.assertTrue(bottomBe.getColumnIndex() == 0 && bottomBe.getColumnHeight() == 3,
                "Bottom of a 3-high battery column must be index 0 of height 3");
        helper.assertTrue(middleBe.getColumnIndex() == 1 && middleBe.getColumnHeight() == 3,
                "Middle of a 3-high battery column must be index 1 of height 3");
        helper.assertTrue(topBe.getColumnIndex() == 2 && topBe.getColumnHeight() == 3,
                "Top of a 3-high battery column must be index 2 of height 3");
        helper.assertTrue(middleBe.isConnected(Direction.UP) && middleBe.isConnected(Direction.DOWN)
                        && !middleBe.isConnected(Direction.EAST) && !middleBe.isConnected(Direction.NORTH),
                "Middle battery must connect only along the vertical column before neighbours are added");
        int verticalMask = 1 << Direction.UP.get3DDataValue() | 1 << Direction.DOWN.get3DDataValue();
        helper.assertTrue(middleBe.getConnectionMask() == verticalMask,
                "Connection mask must contain UP and DOWN only, got " + middleBe.getConnectionMask());
        helper.assertBlockProperty(middle, MercuryFluxBatteryBlock.UP, true);
        helper.assertBlockProperty(middle, MercuryFluxBatteryBlock.DOWN, true);
        helper.assertBlockProperty(middle, MercuryFluxBatteryBlock.EAST, false);

        // A touching capacitor must neither count as column nor as face connection.
        helper.setBlock(new BlockPos(1, 2, 4), BlockRegistry.MERCURY_CAPACITOR.get());
        helper.assertTrue(!middleBe.isConnected(Direction.WEST) && middleBe.getColumnHeight() == 3,
                "Touching capacitor must not count as a battery connection or column member");
        helper.assertBlockProperty(middle, MercuryFluxBatteryBlock.WEST, false);

        // Add a horizontal battery neighbour: cache must be invalidated by the neighbour change.
        BlockPos extra = new BlockPos(3, 2, 4);
        helper.setBlock(extra, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.assertTrue(middleBe.isConnected(Direction.EAST) && middleBe.hasFaceNeighbor(Direction.EAST),
                "Middle battery must connect EAST after a battery is placed there");
        helper.assertBlockProperty(middle, MercuryFluxBatteryBlock.EAST, true);
        helper.assertBlockProperty(extra, MercuryFluxBatteryBlock.WEST, true);
        helper.assertTrue(middleBe.getConnectionMask() == (verticalMask | 1 << Direction.EAST.get3DDataValue()),
                "Connection mask must include the new EAST battery");
        var extraBe = helper.getBlockEntity(extra, MercuryFluxBatteryBlockEntity.class);
        helper.assertTrue(extraBe.getColumnIndex() == 0 && extraBe.getColumnHeight() == 1,
                "Side battery has its own single-block column");
        helper.assertTrue(extraBe.isConnected(Direction.WEST) && !extraBe.isConnected(Direction.UP),
                "Side battery must connect WEST only to the middle battery");

        helper.setBlock(extra, Blocks.AIR);
        helper.setBlock(top, Blocks.AIR);
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(!middleBe.isConnected(Direction.EAST),
                    "Connection mask cache must invalidate when the battery neighbour is removed");
            helper.assertBlockProperty(middle, MercuryFluxBatteryBlock.EAST, false);
            helper.assertTrue(middleBe.getColumnIndex() == 1 && middleBe.getColumnHeight() == 2,
                    "Column cache must invalidate when the battery above is removed");
            helper.assertBlockProperty(middle, MercuryFluxBatteryBlock.UP, false);
            helper.assertTrue(bottomBe.getColumnHeight() == 2 && bottomBe.getColumnIndex() == 0,
                    "Bottom column bounds must update after removal too");
            helper.succeed();
        });
    }

    public static void syncedFillFractionAndLight(GameTestHelper helper) {
        BlockPos a = new BlockPos(2, 1, 2);
        BlockPos b = new BlockPos(3, 1, 2);
        helper.setBlock(a, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(b, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        var bank = bankAt(helper, a);
        helper.assertTrue(insert(bank, 500_000) == 500_000, "Setup insert should commit 500,000 flux");
        helper.runAfterDelay(10, () -> {
            var beA = helper.getBlockEntity(a, MercuryFluxBatteryBlockEntity.class);
            var beB = helper.getBlockEntity(b, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(beA.getSyncedBankAmount() == 500_000 && beB.getSyncedBankAmount() == 500_000,
                    "Synced bank amount must reach every battery member");
            helper.assertTrue(Math.abs(beA.getSyncedFillFraction() - 0.5F) < 0.001F
                            && Math.abs(beB.getSyncedFillFraction() - 0.5F) < 0.001F,
                    "Synced fill fraction should be 0.5 on all members, got "
                            + beA.getSyncedFillFraction() + " / " + beB.getSyncedFillFraction());
            helper.assertTrue(beA.getSyncedBankCapacity() == 2L * MercuryFluxBatteryBlockEntity.CAPACITY,
                    "Synced bank capacity should cover both battery blocks");
            helper.assertBlockProperty(a, MercuryFluxBatteryBlock.LIGHT_LEVEL, 2);
            // Light updates must not touch the connection properties (chunk rebuilds only at light steps).
            helper.assertBlockProperty(a, MercuryFluxBatteryBlock.EAST, true);
            helper.assertBlockProperty(b, MercuryFluxBatteryBlock.WEST, true);
            helper.succeed();
        });
    }

    public static void apparatusRolePipesAndDirectLinks(GameTestHelper helper) {
        BlockPos pipePos = new BlockPos(1, 1, 2);
        BlockPos batteryPos = new BlockPos(2, 1, 2);
        BlockPos batteryB = new BlockPos(3, 1, 2);
        BlockPos coilPos = new BlockPos(2, 2, 2);
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(batteryB, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(coilPos, BlockRegistry.EXCITATION_COIL.get());
        helper.setBlock(pipePos, BlockRegistry.BRASS_PIPE.get());

        var be = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
        helper.assertTrue(be.getApparatusRole().equals(ApparatusRole.MERCURY_FLUX_BATTERY),
                "Battery must report the mercury_flux_battery apparatus role");
        helper.assertTrue(BlockRegistry.MERCURY_FLUX_BATTERY.get().connectsDirectlyTo(
                        helper.getBlockState(batteryPos), Direction.EAST, helper.getBlockState(batteryB)),
                "Batteries must link directly to each other");
        helper.assertTrue(BlockRegistry.MERCURY_FLUX_BATTERY.get().connectsDirectlyTo(
                        helper.getBlockState(batteryPos), Direction.UP, helper.getBlockState(coilPos)),
                "Battery must link directly to an excitation coil");
        helper.assertTrue(!BlockRegistry.MERCURY_FLUX_BATTERY.get().requiresPipeConnection(),
                "Battery must not require a pipe connection");
        helper.assertTrue(!ApparatusControllerBlockEntity.class.isAssignableFrom(MercuryFluxBatteryBlockEntity.class),
                "Battery must not be a machine controller");
        helper.assertTrue(BlockRegistry.MERCURY_FLUX_BATTERY.get().getPipeAnchors(
                        helper.getBlockState(batteryPos), Direction.WEST).contains(PipeLane.CENTER),
                "Battery must expose the centre pipe anchor");
        helper.assertTrue(ApparatusPipe.isConnected(helper.getBlockState(pipePos), Direction.EAST),
                "Brass pipe west of the battery must connect eastwards to it");
        helper.succeed();
    }

    public static void generatorFillsBatteryBank(GameTestHelper helper) {
        BlockPos coilPos = new BlockPos(2, 1, 2);
        BlockPos batteryPos = new BlockPos(3, 1, 2);
        helper.setBlock(coilPos, BlockRegistry.EXCITATION_COIL.get().defaultBlockState()
                .setValue(ExcitationCoilBlock.FACING, Direction.NORTH));
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        ExcitationCoilBlockEntity coil = helper.getBlockEntity(coilPos, ExcitationCoilBlockEntity.class);
        coil.rescan();
        helper.assertTrue(coil.evaluate(coil.getLastScan()).valid(),
                "Coil with a battery bank must form a valid machine: " + coil.evaluate(coil.getLastScan()).problems());
        master(coil).input.set(0, ItemResource.of(new ItemStack(ItemRegistry.MERCURY_SHARD.get(), 1)), 1);
        coil.tickServer();
        MercuryFluxBatteryBank batteryBank = MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(batteryPos));
        helper.assertTrue(batteryBank != null, "Battery bank must be discoverable");
        helper.assertTrue(batteryBank.getAmountAsLong() == 40,
                "One generator tick must emit 40 flux into the battery bank, got " + batteryBank.getAmountAsLong());
        for (int i = 0; i < 19; i++) {
            coil.tickServer();
        }
        helper.assertTrue(batteryBank.getAmountAsLong() == 800,
                "One shard must fill the battery bank with 800 flux, got " + batteryBank.getAmountAsLong());

        // The legacy capacitor is not a valid generator store; only the battery is the required output store.
        BlockPos coilPos2 = new BlockPos(2, 1, 6);
        BlockPos capacitorPos2 = new BlockPos(3, 1, 6);
        helper.setBlock(coilPos2, BlockRegistry.EXCITATION_COIL.get().defaultBlockState()
                .setValue(ExcitationCoilBlock.FACING, Direction.NORTH));
        helper.setBlock(capacitorPos2, BlockRegistry.MERCURY_CAPACITOR.get());
        ExcitationCoilBlockEntity coil2 = helper.getBlockEntity(coilPos2, ExcitationCoilBlockEntity.class);
        coil2.rescan();
        helper.assertTrue(!coil2.evaluate(coil2.getLastScan()).valid(),
                "Coil with only the legacy capacitor must not form a Mercury Catalyst machine");
        helper.succeed();
    }

    private static ExcitationCoilBlockEntity master(ExcitationCoilBlockEntity coil) {
        ExcitationCoilBlockEntity master = coil.getMasterCoil();
        return master != null ? master : coil;
    }

    public static void bankSizeLimitAndLongTotals(GameTestHelper helper) {
        for (int x = 1; x <= 16; x++) {
            for (int z = 0; z <= 15; z++) {
                helper.setBlock(new BlockPos(x, 1, z), BlockRegistry.MERCURY_FLUX_BATTERY.get());
            }
        }
        var bank = bankAt(helper, new BlockPos(1, 1, 0));
        helper.assertTrue(bank.getBlockCount() == 256, "256 connected batteries should form a bank");
        helper.assertTrue(bank.getCapacityAsLong() == 256L * MercuryFluxBatteryBlockEntity.CAPACITY,
                "256-block battery bank capacity should be 128,000,000");
        helper.assertTrue(insert(bank, 256_000) == 256_000, "256-block battery bank should accept flux");
        helper.assertTrue(bankAt(helper, new BlockPos(16, 1, 15)).getAmountAsLong() == 256_000,
                "Every block in the 256-block battery bank should see the shared total");

        BlockPos extra = new BlockPos(17, 1, 0);
        helper.setBlock(extra, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        var extraBank = bankAt(helper, extra);
        helper.assertTrue(extraBank.getBlockCount() == 1
                        && extraBank.getCapacityAsLong() == MercuryFluxBatteryBlockEntity.CAPACITY,
                "257-block battery component should fall back to single-block banks");
        // Visual links follow direct same-kind adjacency, independent of the bank size limit.
        BlockPos neighbour = new BlockPos(16, 1, 0);
        helper.assertBlockProperty(extra, MercuryFluxBatteryBlock.WEST, true);
        helper.assertBlockProperty(neighbour, MercuryFluxBatteryBlock.EAST, true);
        helper.assertTrue(helper.getBlockEntity(extra, MercuryFluxBatteryBlockEntity.class).isConnected(Direction.WEST)
                        && helper.getBlockEntity(neighbour, MercuryFluxBatteryBlockEntity.class).isConnected(Direction.EAST),
                "Renderer connections must also show visual links in oversized components");

        // Removing the 257th battery lets the component merge back into one 256-block bank with its flux intact.
        helper.getLevel().destroyBlock(helper.absolutePos(extra), false, null);
        var mergedAgain = bankAt(helper, new BlockPos(1, 1, 0));
        helper.assertTrue(mergedAgain.getBlockCount() == 256
                        && mergedAgain.getCapacityAsLong() == 256L * MercuryFluxBatteryBlockEntity.CAPACITY,
                "Removing the 257th battery should merge the remaining 256 blocks into one bank again");
        helper.assertTrue(mergedAgain.getAmountAsLong() == 256_000,
                "Merging back across the 256 limit must keep all flux, got " + mergedAgain.getAmountAsLong());
        helper.succeed();
    }

    public static void nestedTransactionsConserveShares(GameTestHelper helper) {
        BlockPos a = new BlockPos(2, 1, 2);
        BlockPos b = new BlockPos(3, 1, 2);
        helper.setBlock(a, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(b, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        var bank = bankAt(helper, a);

        try (Transaction root = Transaction.openRoot()) {
            helper.assertTrue(bank.insert(600, root) == 600, "Root insert should store 600 flux");
            try (Transaction nested = Transaction.open(root)) {
                helper.assertTrue(bank.extract(400, nested) == 400, "Nested extract should take 400 flux");
                // Let the nested transaction close without commit: it must roll back.
            }
            root.commit();
        }
        helper.assertTrue(bank.getAmountAsLong() == 600, "Rolled back nested extract must leave 600 flux in the bank, got " + bank.getAmountAsLong());
        var beA = helper.getBlockEntity(a, MercuryFluxBatteryBlockEntity.class);
        var beB = helper.getBlockEntity(b, MercuryFluxBatteryBlockEntity.class);
        helper.assertTrue(beA.getStoredFlux() == 300 && beB.getStoredFlux() == 300,
                "Both shares must be 300 after the nested rollback, got " + beA.getStoredFlux() + "/" + beB.getStoredFlux());

        try (Transaction root = Transaction.openRoot()) {
            helper.assertTrue(bank.insert(100, root) == 100, "Root insert should store 100 flux");
            try (Transaction nested = Transaction.open(root)) {
                helper.assertTrue(bank.extract(200, nested) == 200, "Nested extract should take 200 flux");
                nested.commit();
            }
            // Root closes without commit: the nested commit must roll back with it.
        }
        helper.assertTrue(bank.getAmountAsLong() == 600, "Rolling back the root must also roll back a committed nested transaction, got " + bank.getAmountAsLong());
        helper.assertTrue(beA.getStoredFlux() == 300 && beB.getStoredFlux() == 300,
                "Root rollback must restore both shares to 300, got " + beA.getStoredFlux() + "/" + beB.getStoredFlux());
        helper.succeed();
    }

    public static void itemComponentsAndCreativePick(GameTestHelper helper) {
        BlockPos pos = new BlockPos(5, 1, 5);
        helper.setBlock(pos, Blocks.AIR);
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        var stack = new ItemStack(ItemRegistry.MERCURY_FLUX_BATTERY.get());
        stack.set(DataComponentRegistry.MERCURY_FLUX_STORAGE.get(), 12345);
        var hit = new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(pos)), Direction.UP, helper.absolutePos(pos), false);
        InteractionResult result = stack.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, stack, hit));
        helper.assertTrue(result.consumesAction() && helper.getBlockState(pos).is(BlockRegistry.MERCURY_FLUX_BATTERY.get()),
                "Placing a battery item with a storage component must place the battery, got " + result);
        var be = helper.getBlockEntity(pos, MercuryFluxBatteryBlockEntity.class);
        helper.assertTrue(be.getStoredFlux() == 12345, "Placed battery must load its item's flux share, got " + be.getStoredFlux());
        helper.assertTrue(be.getSyncedBankAmount() == 12345 && be.getSyncedBankCapacity() == MercuryFluxBatteryBlockEntity.CAPACITY
                        && be.getSyncedBankBlocks() == 1,
                "Placed battery must expose the loaded fill to renderers right away");

        // Creative pick with data copies the block entity's implicit components onto the picked item.
        ItemStack picked = new ItemStack(ItemRegistry.MERCURY_FLUX_BATTERY.get());
        picked.applyComponents(be.collectComponents());
        helper.assertTrue(picked.getOrDefault(DataComponentRegistry.MERCURY_FLUX_STORAGE.get(), -1) == 12345,
                "Creative-picked battery must keep its flux component");
        helper.succeed();
    }

    public static void placingIntoPoweredBankKeepsDisabled(GameTestHelper helper) {
        BlockPos existing = new BlockPos(2, 2, 2);
        BlockPos placed = new BlockPos(3, 2, 2);
        helper.setBlock(existing, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(new BlockPos(3, 3, 2), Blocks.REDSTONE_BLOCK);
        helper.setBlock(placed, BlockRegistry.MERCURY_FLUX_BATTERY.get());

        helper.assertBlockProperty(placed, BlockStateProperties.ENABLED, false);
        helper.assertBlockProperty(placed, MercuryFluxBatteryBlock.WEST, true);
        helper.assertBlockProperty(existing, MercuryFluxBatteryBlock.EAST, true);
        helper.succeed();
    }

    public static void lightChangeDoesNotUpdateNeighbours(GameTestHelper helper) {
        BlockPos battery = new BlockPos(2, 2, 2);
        BlockPos observer = new BlockPos(3, 2, 2);
        helper.setBlock(battery, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(observer, Blocks.OBSERVER.defaultBlockState().setValue(ObserverBlock.FACING, Direction.WEST));
        helper.runAfterDelay(6, () -> {
            helper.assertBlockProperty(observer, ObserverBlock.POWERED, false);
            var bank = bankAt(helper, battery);
            helper.assertTrue(insert(bank, 150_000) == 150_000, "Setup insert should commit 150,000 flux");
            boolean[] sawPulse = {false};
            for (int i = 1; i <= 8; i++) {
                helper.runAfterDelay(i, () -> {
                    if (helper.getBlockState(observer).getValue(ObserverBlock.POWERED)) {
                        sawPulse[0] = true;
                    }
                });
            }
            helper.runAfterDelay(9, () -> {
                helper.assertBlockProperty(battery, MercuryFluxBatteryBlock.LIGHT_LEVEL, 1);
                helper.assertTrue(!sawPulse[0], "Changing only the light level must not send shape updates to neighbours");
                helper.succeed();
            });
        });
    }

    public static void pistonCannotMoveOrLoseFlux(GameTestHelper helper) {
        BlockPos battery = new BlockPos(2, 2, 2);
        BlockPos piston = new BlockPos(1, 2, 2);
        helper.setBlock(battery, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        var bank = bankAt(helper, battery);
        helper.assertTrue(insert(bank, 1000) == 1000, "Setup insert should commit 1000 flux");
        helper.setBlock(piston, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
        helper.setBlock(new BlockPos(1, 3, 2), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(5, () -> {
            helper.assertBlockPresent(BlockRegistry.MERCURY_FLUX_BATTERY.get(), battery);
            helper.assertBlockProperty(piston, PistonBaseBlock.EXTENDED, false);
            helper.assertTrue(bankAt(helper, battery).getAmountAsLong() == 1000,
                    "A piston must neither move the battery nor lose its flux");
            helper.succeed();
        });
    }

    public static void leaderLossKeepsRemainingBankSynced(GameTestHelper helper) {
        BlockPos leader = new BlockPos(2, 1, 2);
        BlockPos member = new BlockPos(3, 1, 2);
        helper.setBlock(leader, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(member, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        var bank = bankAt(helper, leader);
        helper.assertTrue(insert(bank, 1000) == 1000, "Setup insert should commit 1000 flux");
        helper.runAfterDelay(5, () -> {
            var leaderBe = helper.getBlockEntity(leader, MercuryFluxBatteryBlockEntity.class);
            var memberBe = helper.getBlockEntity(member, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(leaderBe.isSyncedBankLeader() && !memberBe.isSyncedBankLeader(),
                    "The lowest position must be the synced bank leader");
            helper.assertTrue(leaderBe.getSyncedBankAmount() == 1000 && memberBe.getSyncedBankAmount() == 1000,
                    "All members must receive the bank fill before the leader is removed");
            helper.getLevel().destroyBlock(helper.absolutePos(leader), true, null);
            helper.runAfterDelay(5, () -> {
                var remaining = helper.getBlockEntity(member, MercuryFluxBatteryBlockEntity.class);
                helper.assertTrue(remaining.isSyncedBankLeader(), "The remaining member must become the synced bank leader");
                helper.assertTrue(remaining.getSyncedBankAmount() == 500
                                && remaining.getSyncedBankCapacity() == MercuryFluxBatteryBlockEntity.CAPACITY
                                && remaining.getSyncedBankBlocks() == 1,
                        "After the split the remaining member must sync its own 500 share as a single-block bank, got "
                                + remaining.getSyncedBankAmount() + "/" + remaining.getSyncedBankCapacity() + " in " + remaining.getSyncedBankBlocks());
                helper.succeed();
            });
        });
    }

    public static void indirectRouteBetweenCapacitorAndBattery(GameTestHelper helper) {
        BlockPos capacitorPos = new BlockPos(2, 1, 2);
        BlockPos emitterPos = new BlockPos(2, 2, 2);
        BlockPos batteryPos = new BlockPos(5, 1, 2);
        BlockPos receiverPos = new BlockPos(4, 1, 2);
        helper.setBlock(capacitorPos, BlockRegistry.MERCURY_CAPACITOR.get());
        helper.setBlock(emitterPos, BlockRegistry.MERCURY_FLUX_TRANSMITTER.get());
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        helper.setBlock(receiverPos, BlockRegistry.MERCURY_FLUX_RECEIVER.get()
                .defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        helper.runAfterDelay(1, () -> {
            var capacitor = helper.getBlockEntity(capacitorPos, MercuryCapacitorBlockEntity.class);
            capacitor.mercuryFluxHandler.set(1000);
            var emitter = helper.getBlockEntity(emitterPos, MercuryFluxTransmitterBlockEntity.class);
            emitter.setSelectedPoints(List.of(new MercuryFluxTransporterSelectedPoint(helper.absolutePos(receiverPos))));
        });
        helper.succeedWhen(() -> {
            var battery = helper.getBlockEntity(batteryPos, MercuryFluxBatteryBlockEntity.class);
            helper.assertTrue(battery.getBankStoredFlux() > 0,
                    "An emitter must be able to pass flux from a legacy capacitor into a battery");
        });
    }

    public static void recipeUsesGlassCopperBrassWithoutFluxOrLegacy(GameTestHelper helper) {
        var recipes = helper.getLevel().getServer().getRecipeManager().recipeMap().byType(RecipeType.CRAFTING);
        ShapedRecipe batteryRecipe = null;
        for (var holder : recipes) {
            if (!(holder.value() instanceof ShapedRecipe shaped)) {
                continue;
            }
            ItemStack result = shaped.assemble(CraftingInput.EMPTY);
            if (result.is(ItemRegistry.MERCURY_FLUX_BATTERY.get())) {
                batteryRecipe = shaped;
                break;
            }
        }
        helper.assertTrue(batteryRecipe != null, "Expected a crafting recipe for the Mercury Flux Battery");

        boolean hasGlass = false;
        boolean hasCopper = false;
        boolean hasBrassIngot = false;
        boolean hasBrassBlock = false;
        for (var optionalIngredient : batteryRecipe.getIngredients()) {
            if (optionalIngredient.isEmpty()) {
                continue;
            }
            var ingredient = optionalIngredient.get();
            hasGlass |= ingredient.test(new ItemStack(Items.GLASS));
            hasCopper |= ingredient.test(new ItemStack(Items.COPPER_INGOT));
            hasBrassIngot |= ingredient.test(new ItemStack(ItemRegistry.BRASS_INGOT.get()));
            hasBrassBlock |= ingredient.test(new ItemStack(ItemRegistry.BRASS_BLOCK.get()));
            for (ItemStack forbidden : List.of(
                    new ItemStack(ItemRegistry.MERCURY_SHARD.get()),
                    new ItemStack(ItemRegistry.MERCURY_CRYSTAL.get()),
                    new ItemStack(ItemRegistry.MERCURY_CATALYST.get()),
                    new ItemStack(BlockRegistry.MERCURY_CATALYST.get().asItem()),
                    new ItemStack(ItemRegistry.MERCURY_CAPACITOR.get()),
                    new ItemStack(ItemRegistry.EXCITATION_COIL.get())
            )) {
                helper.assertTrue(!ingredient.test(forbidden),
                        "Battery recipe must not require flux or legacy blocks, but accepts " + forbidden);
            }
        }
        helper.assertTrue(hasGlass && hasCopper && hasBrassIngot && hasBrassBlock,
                "Battery recipe must use glass, copper and brass (found glass=" + hasGlass + ", copper=" + hasCopper
                        + ", brassIngot=" + hasBrassIngot + ", brassBlock=" + hasBrassBlock + ")");
        helper.succeed();
    }

    /**
     * The model picks the pipe port or winding per face from the neighbours; this checks the shared connection type
     * function for every face: mounted transmitters, relays and flux connectors use the pipe port on all faces in the
     * mounted orientation, legacy/caloric/sulfuric emitters leave the face free, excitation coils use the pipe port
     * everywhere except directly below the battery, brass pipes connect only when their arm connects, and battery
     * links win over everything.
     */
    public static void connectionTypesPerFace(GameTestHelper helper) {
        BlockPos batteryPos = BATTERY_POS;
        var level = helper.getLevel();
        for (Direction face : Direction.values()) {
            helper.setBlock(batteryPos.relative(face), Blocks.AIR);
        }
        helper.setBlock(batteryPos, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        BlockPos absolute = helper.absolutePos(batteryPos);
        BlockState batteryState = helper.getBlockState(batteryPos);

        for (Direction face : Direction.values()) {
            assertConnectionType(helper, level, absolute, batteryState, face, ConnectionType.NONE);
        }

        // Mounted transmitters, relays and flux connectors use the standard pipe port on every battery face.
        for (var portApparatus : List.of(
                BlockRegistry.MERCURY_FLUX_TRANSMITTER.get(),
                BlockRegistry.MERCURY_FLUX_RELAY.get(),
                BlockRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get())) {
            for (Direction face : Direction.values()) {
                BlockPos neighbour = batteryPos.relative(face);
                BlockState mounted = portApparatus.defaultBlockState().setValue(DirectionalBlock.FACING, face);
                helper.setBlock(neighbour, mounted);
                batteryState = helper.getBlockState(batteryPos);
                assertConnectionType(helper, level, absolute, batteryState, face, ConnectionType.PIPE);
                for (Direction other : Direction.values()) {
                    if (other != face) {
                        helper.assertTrue(MercuryFluxBatteryConnections.connectionType(level, absolute, batteryState, other) == ConnectionType.NONE,
                                "Only the " + face + " face should show the pipe port for " + portApparatus.getName().getString()
                                        + ", but " + other + " does too");
                    }
                }
                // The port only appears when the apparatus is actually mounted, i.e. faces away from the battery.
                BlockState wrongFacing = portApparatus.defaultBlockState()
                        .setValue(DirectionalBlock.FACING, face.getOpposite());
                helper.assertTrue(MercuryFluxBatteryConnections.connectionType(batteryState, face, wrongFacing) == ConnectionType.NONE,
                        "A " + portApparatus.getName().getString() + " not mounted on the " + face
                                + " face must leave it free");
                helper.setBlock(neighbour, Blocks.AIR);
                batteryState = helper.getBlockState(batteryPos);
                assertConnectionType(helper, level, absolute, batteryState, face, ConnectionType.NONE);
            }
        }

        // The deprecated emitter, caloric emitter and sulfuric emitter bring their own base: the battery face stays free.
        for (var freeBlock : List.of(
                BlockRegistry.MERCURY_FLUX_EMITTER.get(),
                BlockRegistry.CALORIC_FLUX_EMITTER.get(),
                BlockRegistry.SULFURIC_FLUX_EMITTER.get())) {
            for (Direction face : Direction.values()) {
                BlockPos neighbour = batteryPos.relative(face);
                helper.setBlock(neighbour, freeBlock.defaultBlockState().setValue(DirectionalBlock.FACING, face));
                batteryState = helper.getBlockState(batteryPos);
                assertConnectionType(helper, level, absolute, batteryState, face, ConnectionType.NONE);
                helper.setBlock(neighbour, Blocks.AIR);
                batteryState = helper.getBlockState(batteryPos);
            }
        }

        // A transmitter hanging from a block above the battery is merely adjacent, not mounted on the battery.
        BlockPos topNeighbour = batteryPos.relative(Direction.UP);
        BlockPos topSupport = topNeighbour.relative(Direction.UP);
        helper.setBlock(topSupport, Blocks.STONE);
        BlockState transmitterOnTop = BlockRegistry.MERCURY_FLUX_TRANSMITTER.get().defaultBlockState()
                .setValue(DirectionalBlock.FACING, Direction.DOWN);
        helper.setBlock(topNeighbour, transmitterOnTop);
        batteryState = helper.getBlockState(batteryPos);
        assertConnectionType(helper, level, absolute, batteryState, Direction.UP, ConnectionType.NONE);
        helper.assertTrue(MercuryFluxBatteryConnections.connectionType(batteryState, Direction.UP, transmitterOnTop) == ConnectionType.NONE,
                "Directional lookup must not treat a transmitter mounted elsewhere as a pipe port on the battery");
        helper.setBlock(topNeighbour, Blocks.AIR);
        helper.setBlock(topSupport, Blocks.AIR);

        // The excitation coil couples directly from any face except directly below the battery, where the pipe_down
        // ring would stick out around the crystal tip; that face stays plain base.
        for (Direction coilFace : Direction.values()) {
            BlockPos coilNeighbour = batteryPos.relative(coilFace);
            ConnectionType expected = coilFace == Direction.DOWN ? ConnectionType.NONE : ConnectionType.PIPE;
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                helper.setBlock(coilNeighbour, BlockRegistry.EXCITATION_COIL.get().defaultBlockState()
                        .setValue(ExcitationCoilBlock.FACING, facing));
                batteryState = helper.getBlockState(batteryPos);
                assertConnectionType(helper, level, absolute, batteryState, coilFace, expected);
                for (Direction other : Direction.values()) {
                    if (other != coilFace) {
                        helper.assertTrue(MercuryFluxBatteryConnections.connectionType(level, absolute, batteryState, other) == ConnectionType.NONE,
                                "Only the " + coilFace + " face should show the coil connection, but " + other + " does too");
                    }
                }
            }
            helper.setBlock(coilNeighbour, Blocks.AIR);
            assertConnectionType(helper, level, absolute, helper.getBlockState(batteryPos), coilFace, ConnectionType.NONE);
        }

        // Pipes connect only when their arm actually connects on the face towards the battery.
        for (Direction face : Direction.values()) {
            BlockPos neighbour = batteryPos.relative(face);
            helper.setBlock(neighbour, BlockRegistry.BRASS_PIPE.get());
            batteryState = helper.getBlockState(batteryPos);
            BlockState pipeState = helper.getBlockState(neighbour);
            helper.assertTrue(ApparatusPipe.isConnected(pipeState, face.getOpposite()),
                    "Pipe at " + face + " should connect towards the battery");
            assertConnectionType(helper, level, absolute, batteryState, face, ConnectionType.PIPE);
            for (Direction other : Direction.values()) {
                if (other != face) {
                    helper.assertTrue(MercuryFluxBatteryConnections.connectionType(level, absolute, batteryState, other) == ConnectionType.NONE,
                            "Only the " + face + " face should show the pipe port, but " + other + " does too");
                }
            }
            // A pipe piece next to the battery with its face connection turned off shows no port.
            BlockState disconnectedPipe = ApparatusPipe.withNoConnections(pipeState);
            if (disconnectedPipe.hasProperty(ApparatusPipe.CONNECTIONS.get(face.getOpposite()))) {
                disconnectedPipe = disconnectedPipe.setValue(ApparatusPipe.CONNECTIONS.get(face.getOpposite()), false);
            }
            helper.setBlock(neighbour, disconnectedPipe);
            assertConnectionType(helper, level, absolute, helper.getBlockState(batteryPos), face, ConnectionType.NONE);
            // Connected on a different face only is still not connected to the battery.
            BlockState sidePipe = pipeState.setValue(ApparatusPipe.CONNECTIONS.get(face.getOpposite()), false);
            Direction otherPipeFace = face.getAxis().isHorizontal() ? Direction.UP : Direction.EAST;
            sidePipe = sidePipe.setValue(ApparatusPipe.CONNECTIONS.get(otherPipeFace), true);
            helper.setBlock(neighbour, sidePipe);
            assertConnectionType(helper, level, absolute, helper.getBlockState(batteryPos), face, ConnectionType.NONE);
            helper.setBlock(neighbour, Blocks.AIR);
            assertConnectionType(helper, level, absolute, helper.getBlockState(batteryPos), face, ConnectionType.NONE);
        }

        // A battery link always wins over a port on the same face.
        Direction linkFace = Direction.EAST;
        BlockPos linkedNeighbour = batteryPos.relative(linkFace);
        helper.setBlock(linkedNeighbour, BlockRegistry.MERCURY_FLUX_BATTERY.get());
        batteryState = helper.getBlockState(batteryPos);
        assertConnectionType(helper, level, absolute, batteryState, linkFace, ConnectionType.BATTERY);
        BlockState transmitterState = BlockRegistry.MERCURY_FLUX_TRANSMITTER.get().defaultBlockState()
                .setValue(DirectionalBlock.FACING, linkFace);
        BlockState linkedState = batteryState.setValue(MercuryFluxBatteryBlock.PROPERTY_BY_DIRECTION.get(linkFace), true);
        helper.assertTrue(MercuryFluxBatteryConnections.connectionType(linkedState, linkFace, transmitterState) == ConnectionType.BATTERY,
                "A linked battery face must stay a battery link even if a transmitter state is passed");
        BlockState unlinkedState = batteryState.setValue(MercuryFluxBatteryBlock.PROPERTY_BY_DIRECTION.get(linkFace), false);
        helper.assertTrue(MercuryFluxBatteryConnections.connectionType(unlinkedState, linkFace, BlockRegistry.MERCURY_FLUX_BATTERY.get().defaultBlockState()) == ConnectionType.BATTERY,
                "A neighbour battery must always show the battery link");
        helper.setBlock(linkedNeighbour, Blocks.AIR);
        assertConnectionType(helper, level, absolute, helper.getBlockState(batteryPos), linkFace, ConnectionType.NONE);

        helper.succeed();
    }

    private static void assertConnectionType(GameTestHelper helper, ServerLevel level,
                                             BlockPos absolute, BlockState batteryState, Direction face, ConnectionType expected) {
        ConnectionType actual = MercuryFluxBatteryConnections.connectionType(level, absolute, batteryState, face);
        helper.assertTrue(actual == expected,
                "Face " + face + " should be " + expected + " but was " + actual);
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private static MercuryFluxBatteryBank bankAt(GameTestHelper helper, BlockPos pos) {
        MercuryFluxBatteryBank bank = MercuryFluxBatteryBank.find(helper.getLevel(), helper.absolutePos(pos));
        helper.assertTrue(bank != null, "Expected a mercury flux battery bank at " + pos);
        return bank;
    }

    private static int insert(MercuryFluxHandler handler, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = handler.insert(amount, tx);
            tx.commit();
            return inserted;
        }
    }

    private static int extract(MercuryFluxHandler handler, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = handler.extract(amount, tx);
            tx.commit();
            return extracted;
        }
    }

    private static int doInsert(MercuryFluxHandler handler, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            int inserted = handler.insert(amount, tx);
            tx.commit();
            return inserted;
        }
    }

    private static int doExtract(MercuryFluxHandler handler, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            int extracted = handler.extract(amount, tx);
            tx.commit();
            return extracted;
        }
    }
}
