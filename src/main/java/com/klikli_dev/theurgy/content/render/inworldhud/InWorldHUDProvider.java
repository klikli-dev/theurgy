// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render.inworldhud;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public interface InWorldHUDProvider {

    boolean applies(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity);

    default boolean activatesHUD() {
        return true;
    }

    /**
     * Context-aware activation check, used by providers whose activation depends on the looked-at block instead of
     * being a fixed property of the provider.
     */
    default boolean activatesHUD(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return this.activatesHUD();
    }

    default void appendClientData(InWorldHUDBuilder builder, Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
    }

    default void appendServerData(InWorldHUDBuilder builder, @Nullable ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
    }
}
