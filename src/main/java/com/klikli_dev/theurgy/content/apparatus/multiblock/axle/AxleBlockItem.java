// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.axle;

import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.world.level.block.Block;

import java.util.Set;

/**
 * BlockItem for {@link AxleBlock}. The end couplings and links only belong to a mounted axle; the item shows the plain
 * capped shaft between its two wooden supports.
 */
public class AxleBlockItem extends ApparatusGeoBlockItem {

    private static final Set<String> HIDDEN_BONES = Set.of(
            "coupling_a", "coupling_b", "link_a", "link_b");

    public AxleBlockItem(Block block, Properties properties) {
        super(block, properties, () -> ApparatusGeoModel.single("axle"), false, false, 1.0F, HIDDEN_BONES, null);
    }
}
