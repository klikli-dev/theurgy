// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.logistics;

import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsColourSetter;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Tint sources for the colour band of logistics connectors. The band uses tint index 0 and is tinted by the
 * connector's colour in the world; uncoloured connectors and all connector items use the uncoloured brass tint.
 */
public final class LogisticsConnectorTintSources {

    private LogisticsConnectorTintSources() {
    }

    public static class ItemTint implements ItemTintSource {
        public static final ItemTint INSTANCE = new ItemTint();
        public static final MapCodec<ItemTint> MAP_CODEC = MapCodec.unit(INSTANCE);

        @Override
        public int calculate(ItemStack itemStack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            return LogisticsColours.tintColor(null);
        }

        @Override
        public MapCodec<? extends ItemTintSource> type() {
            return MAP_CODEC;
        }
    }

    public static class BlockTint implements BlockTintSource {
        @Override
        public int color(BlockState state) {
            return LogisticsColours.tintColor(null);
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            if (level.getBlockEntity(pos) instanceof LogisticsColourSetter setter) {
                return LogisticsColours.tintColor(setter.colour());
            }
            return LogisticsColours.tintColor(null);
        }
    }
}
