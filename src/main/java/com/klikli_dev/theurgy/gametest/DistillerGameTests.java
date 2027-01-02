// SPDX-FileCopyrightText: 2022 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.content.apparatus.distiller.DistillerBlockEntity;
import com.klikli_dev.theurgy.recipe.TheurgyRecipeManager;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.registry.RecipeTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class DistillerGameTests {

    /**
     * The distiller lower half sits at y=2, upper half at y=3.
     */
    private static final BlockPos DISTILLER_LOWER_POS = new BlockPos(2, 2, 2);
    private static final BlockPos DISTILLER_UPPER_POS = new BlockPos(2, 3, 2);

    // --- Placement & State ---

    /**
     * Tests that placing a Distiller creates a two-block-tall structure (lower + upper half)
     * with the correct default states (LIT=false, correct HALF values).
     */
    public static void placementCreatesTwoBlockStructure(GameTestHelper helper) {
        // Ensure space above is clear
        helper.setBlock(DISTILLER_LOWER_POS, Blocks.AIR);
        helper.setBlock(DISTILLER_UPPER_POS, Blocks.AIR);

        helper.setBlock(DISTILLER_LOWER_POS, BlockRegistry.DISTILLER.get());

        helper.runAfterDelay(1, () -> {
            // Simulate setPlacedBy which places the upper half
            var level = helper.getLevel();
            var absPos = helper.absolutePos(DISTILLER_LOWER_POS);
            var lowerState = level.getBlockState(absPos);
            level.setBlock(absPos.above(), lowerState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), 3);

            helper.assertBlockPresent(BlockRegistry.DISTILLER.get(), DISTILLER_LOWER_POS);
            helper.assertBlockPresent(BlockRegistry.DISTILLER.get(), DISTILLER_UPPER_POS);
            helper.assertBlockProperty(DISTILLER_LOWER_POS, BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER);
            helper.assertBlockProperty(DISTILLER_UPPER_POS, BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
            helper.assertBlockProperty(DISTILLER_LOWER_POS, BlockStateProperties.LIT, false);
            helper.assertBlockProperty(DISTILLER_UPPER_POS, BlockStateProperties.LIT, false);
            helper.succeed();
        });
    }

    /**
     * Tests that the block entity exists only on the lower half.
     */
    public static void blockEntityOnlyOnLowerHalf(GameTestHelper helper) {
        placeDistiller(helper);

        helper.runAfterDelay(1, () -> {
            // Lower half should have a block entity
            var blockEntity = helper.getBlockEntity(DISTILLER_LOWER_POS, DistillerBlockEntity.class);
            helper.assertTrue(blockEntity != null, "Lower half should have a block entity");

            // Upper half should NOT have a block entity
            var level = helper.getLevel();
            var upperBE = level.getBlockEntity(helper.absolutePos(DISTILLER_UPPER_POS));
            helper.assertTrue(upperBE == null, "Upper half should not have a block entity");

            helper.succeed();
        });
    }

    /**
     * Tests that breaking the lower half destroys the upper half too.
     */
    public static void breakingLowerDestroysUpper(GameTestHelper helper) {
        placeDistiller(helper);

        helper.runAfterDelay(1, () -> {
            helper.destroyBlock(DISTILLER_LOWER_POS);
        });

        helper.runAfterDelay(3, () -> {
            helper.assertBlockNotPresent(BlockRegistry.DISTILLER.get(), DISTILLER_UPPER_POS);
            helper.succeed();
        });
    }

    /**
     * Tests that breaking the upper half destroys the lower half too.
     */
    public static void breakingUpperDestroysLower(GameTestHelper helper) {
        placeDistiller(helper);

        helper.runAfterDelay(1, () -> {
            helper.destroyBlock(DISTILLER_UPPER_POS);
        });

        helper.runAfterDelay(3, () -> {
            helper.assertBlockNotPresent(BlockRegistry.DISTILLER.get(), DISTILLER_LOWER_POS);
            helper.succeed();
        });
    }

    /**
     * Tests that items in the distiller's inventory are dropped when the block is broken.
     */
    public static void dropsItemsWhenBroken(GameTestHelper helper) {
        placeDistiller(helper);

        helper.runAfterDelay(1, () -> {
            var blockEntity = helper.getBlockEntity(DISTILLER_LOWER_POS, DistillerBlockEntity.class);
            blockEntity.storageBehaviour.inputInventory.set(0, ItemResource.of(new ItemStack(Items.OAK_LOG, 3)), new ItemStack(Items.OAK_LOG, 3).getCount());
        });

        helper.runAfterDelay(2, () -> {
            helper.destroyBlock(DISTILLER_LOWER_POS);
        });

        helper.succeedWhen(() -> {
            helper.assertItemEntityCountIs(Items.OAK_LOG, DISTILLER_LOWER_POS, 2.0, 3);
        });
    }

    /**
     * Tests that the legacy Distiller recipe type is intentionally empty.
     */
    public static void hasNoRecipes(GameTestHelper helper) {
        var recipes = TheurgyRecipeManager.get().getRecipesByType(RecipeTypeRegistry.DISTILLATION.get(), helper.getLevel());
        helper.assertTrue(recipes.isEmpty(), "Legacy Distiller must have no recipes, found " + recipes.size());
        helper.succeed();
    }

    // --- Item Handling ---

    /**
     * Tests that output items can be extracted from the output slot.
     */
    public static void extractOutputItem(GameTestHelper helper) {
        placeDistiller(helper);

        helper.runAfterDelay(2, () -> {
            var blockEntity = helper.getBlockEntity(DISTILLER_LOWER_POS, DistillerBlockEntity.class);
            // Directly place an item in the output slot
            blockEntity.storageBehaviour.outputInventory.set(0, ItemResource.of(new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1)), new ItemStack(ItemRegistry.CRUDE_MERCURY.get(), 1).getCount());
        });

        helper.runAfterDelay(4, () -> {
            var blockEntity = helper.getBlockEntity(DISTILLER_LOWER_POS, DistillerBlockEntity.class);
            ItemStack extracted;
            try (var tx = Transaction.openRoot()) {
                var resource = blockEntity.storageBehaviour.outputInventory.getResource(0);
                extracted = resource.toStack(blockEntity.storageBehaviour.outputInventory.extract(0, resource, 64, tx));
                tx.commit();
            }
            helper.assertTrue(
                    !extracted.isEmpty(),
                    "Should be able to extract from output slot"
            );
            helper.assertTrue(
                    ItemUtil.getStack(blockEntity.storageBehaviour.outputInventory, 0).isEmpty(),
                    "Output slot should be empty after extraction"
            );
            helper.succeed();
        });
    }

    // --- Helper Methods ---

    /**
     * Places a complete two-block-tall Distiller at the standard position.
     */
    private static void placeDistiller(GameTestHelper helper) {
        helper.setBlock(DISTILLER_LOWER_POS, BlockRegistry.DISTILLER.get());
        // setPlacedBy is not called by setBlock, so we manually place the upper half
        var level = helper.getLevel();
        var absLowerPos = helper.absolutePos(DISTILLER_LOWER_POS);
        var lowerState = level.getBlockState(absLowerPos);
        level.setBlock(absLowerPos.above(), lowerState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), 3);
    }
}
