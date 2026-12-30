// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/**
 * Guards the shared break properties of all functional Theurgy blocks.
 */
public final class BlockBreakPropertiesGameTests {

    /**
     * Ores, metal storage blocks and the sal ammoniac fluid keep their vanilla-like properties.
     */
    private static final Set<Block> EXCEPTIONS = Set.of(
            BlockRegistry.SAL_AMMONIAC_FLUID.get(),
            BlockRegistry.SAL_AMMONIAC_ORE.get(),
            BlockRegistry.DEEPSLATE_SAL_AMMONIAC_ORE.get(),
            BlockRegistry.ZINC_ORE.get(),
            BlockRegistry.DEEPSLATE_ZINC_ORE.get(),
            BlockRegistry.ZINC_BLOCK.get(),
            BlockRegistry.RAW_ZINC_BLOCK.get(),
            BlockRegistry.BRASS_BLOCK.get()
    );

    private BlockBreakPropertiesGameTests() {
    }

    public static void functionalBlocksUseSharedBreakProperties(GameTestHelper helper) {
        int checked = 0;
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (!Theurgy.MODID.equals(id.getNamespace()) || EXCEPTIONS.contains(block)) {
                continue;
            }

            checked++;
            String name = id.toString();
            BlockState state = block.defaultBlockState();

            helper.assertTrue(block.defaultDestroyTime() == BlockRegistry.FUNCTIONAL_BLOCK_DESTROY_TIME,
                    name + " destroy time should be " + BlockRegistry.FUNCTIONAL_BLOCK_DESTROY_TIME + " but was " + block.defaultDestroyTime());
            helper.assertTrue(block.getExplosionResistance() == BlockRegistry.FUNCTIONAL_BLOCK_EXPLOSION_RESISTANCE,
                    name + " explosion resistance should be " + BlockRegistry.FUNCTIONAL_BLOCK_EXPLOSION_RESISTANCE + " but was " + block.getExplosionResistance());
            helper.assertTrue(!state.requiresCorrectToolForDrops(),
                    name + " must not require a correct tool for drops");
            helper.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE),
                    name + " must be mineable with a pickaxe");
            helper.assertTrue(!state.is(BlockTags.NEEDS_STONE_TOOL),
                    name + " must not be in needs_stone_tool");
            helper.assertTrue(!state.is(BlockTags.NEEDS_IRON_TOOL),
                    name + " must not be in needs_iron_tool");
            helper.assertTrue(!state.is(BlockTags.NEEDS_DIAMOND_TOOL),
                    name + " must not be in needs_diamond_tool");
        }

        helper.assertTrue(checked > 0, "Expected to check at least one Theurgy block");
        helper.succeed();
    }
}
