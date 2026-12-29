// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render.inworldhud.provider;

import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsNetworkStats;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDBuilder;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDProvider;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class LogisticsNodeInWorldHUDProvider implements InWorldHUDProvider {

    @Override
    public boolean applies(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return state.is(BlockRegistry.LOGISTICS_CONNECTION_NODE.get());
    }

    @Override
    public void appendServerData(InWorldHUDBuilder builder, ServerPlayer player, ServerLevel level, BlockPos pos,
                                 BlockState state, @Nullable BlockEntity blockEntity) {
        var stats = LogisticsNetworkStats.forNode(level, pos);
        builder.addLine(Component.translatable(TheurgyConstants.I18n.Message.LOGISTICS_NODE_WIRES, stats.wires())
                .withStyle(ChatFormatting.GRAY));
        builder.addLine(Component.translatable(TheurgyConstants.I18n.Message.LOGISTICS_NODE_CONNECTORS, stats.connectors())
                .withStyle(ChatFormatting.GRAY));
    }
}
