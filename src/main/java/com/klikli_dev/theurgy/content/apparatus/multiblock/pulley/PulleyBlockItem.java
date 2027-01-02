// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pulley;

import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoBlockItem;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusGeoModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/**
 * BlockItem for {@link PulleyBlock}. Tells the player when placement is refused because the clicked face is not a drive
 * socket.
 */
public class PulleyBlockItem extends ApparatusGeoBlockItem {

    /**
     * The axle parts only belong to a mounted pulley; the item keeps the old pulley silhouette.
     */
    private static final Set<String> HIDDEN_BONES = Set.of(
            "axle", "axle_crank", "axle_pulley", "axle_holder", "axle_holder_crank", "axle_through");

    public PulleyBlockItem(Block block, Properties properties) {
        super(block, properties, () -> ApparatusGeoModel.single("pulley"), false, false, 1.0F, HIDDEN_BONES, null);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();
        BlockPos hostPos = context.getClickedPos().relative(clickedFace.getOpposite());
        Level level = context.getLevel();
        if (level.hasChunkAt(hostPos)) {
            BlockState hostState = level.getBlockState(hostPos);
            if (hostState.getBlock() instanceof PulleyHost host && !host.allowsPulleyOn(level, hostPos, hostState, clickedFace)) {
                Player player = context.getPlayer();
                if (!level.isClientSide() && player != null) {
                    player.sendOverlayMessage(Component.translatable("theurgy.pulley.needs_socket"));
                }
                return InteractionResult.FAIL;
            }
        }
        return super.place(context);
    }
}
