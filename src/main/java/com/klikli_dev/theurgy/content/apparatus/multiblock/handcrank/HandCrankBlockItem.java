// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.handcrank;

import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.PulleyHost;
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

/**
 * BlockItem for {@link HandCrankBlock}. Informs the player when placement is refused because the clicked face is not a
 * horizontal drive socket.
 */
public class HandCrankBlockItem extends ApparatusGeoBlockItem {

    public HandCrankBlockItem(Block block, Properties properties) {
        super(block, properties, () -> ApparatusGeoModel.staticModel("hand_crank"), false, false);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();
        BlockPos hostPos = context.getClickedPos().relative(clickedFace.getOpposite());
        Level level = context.getLevel();
        if (level.hasChunkAt(hostPos)) {
            BlockState hostState = level.getBlockState(hostPos);
            boolean valid = clickedFace.getAxis().isHorizontal()
                    && hostState.getBlock() instanceof PulleyHost host
                    && host.allowsPulleyOn(level, hostPos, hostState, clickedFace);
            if (!valid) {
                Player player = context.getPlayer();
                if (!level.isClientSide() && player != null) {
                    player.sendOverlayMessage(Component.translatable("theurgy.hand_crank.needs_socket"));
                }
                return InteractionResult.FAIL;
            }
        }
        return super.place(context);
    }
}
