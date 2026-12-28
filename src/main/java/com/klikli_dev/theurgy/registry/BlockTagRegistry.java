// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.registry;

import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public class BlockTagRegistry {

    public static final TagKey<Block> DIVINATION_ROD_T1_ALLOWED_BLOCKS = tag("divination_rod_t1_allowed_blocks");
    public static final TagKey<Block> DIVINATION_ROD_T2_ALLOWED_BLOCKS = tag("divination_rod_t2_allowed_blocks");
    public static final TagKey<Block> DIVINATION_ROD_T3_ALLOWED_BLOCKS = tag("divination_rod_t3_allowed_blocks");
    public static final TagKey<Block> DIVINATION_ROD_T4_ALLOWED_BLOCKS = tag("divination_rod_t4_allowed_blocks");

    public static final TagKey<Block> DIVINATION_ROD_T1_DISALLOWED_BLOCKS = tag("divination_rod_t1_disallowed_blocks");
    public static final TagKey<Block> DIVINATION_ROD_T2_DISALLOWED_BLOCKS = tag("divination_rod_t2_disallowed_blocks");
    public static final TagKey<Block> DIVINATION_ROD_T3_DISALLOWED_BLOCKS = tag("divination_rod_t3_disallowed_blocks");
    public static final TagKey<Block> DIVINATION_ROD_T4_DISALLOWED_BLOCKS = tag("divination_rod_t4_disallowed_blocks");


    public static final TagKey<Block> INCUBATOR_VESSELS = tag("incubator_vessels");

    public static final TagKey<Block> REFORMATION_SOURCE_PEDESTALS = tag("reformation_source_pedestals");
    public static final TagKey<Block> REFORMATION_TARGET_PEDESTALS = tag("reformation_target_pedestals");
    public static final TagKey<Block> REFORMATION_RESULT_PEDESTALS = tag("reformation_result_pedestals");
    public static final TagKey<Block> REFORMATION_PEDESTALS = tag("reformation_pedestals");

    public static final TagKey<Block> SAL_AMMONIAC_ORES = cTag("ores/sal_ammoniac");

    public static final TagKey<Block> ZINC_ORES = cTag("ores/zinc");
    public static final TagKey<Block> STORAGE_BLOCKS_ZINC = cTag("storage_blocks/zinc");
    public static final TagKey<Block> STORAGE_BLOCKS_RAW_ZINC = cTag("storage_blocks/raw_zinc");
    public static final TagKey<Block> STORAGE_BLOCKS_BRASS = cTag("storage_blocks/brass");


    public static TagKey<Block> tag(String id) {
        return BlockTags.create(Theurgy.loc(id));
    }

    public static TagKey<Block> tag(Identifier id) {
        return BlockTags.create(id);
    }

    private static TagKey<Block> cTag(String name) {
        return BlockTags.create(Identifier.fromNamespaceAndPath("c", name));
    }

}
