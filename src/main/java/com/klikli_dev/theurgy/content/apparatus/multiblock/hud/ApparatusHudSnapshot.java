// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.hud;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusControllerBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.LevelReader;

import java.util.List;
import java.util.Optional;

/**
 * Server-computed summary shown in the apparatus crosshair HUD.
 */
public record ApparatusHudSnapshot(
        Component title,
        boolean hasController,
        boolean valid,
        float progress,
        Optional<Component> blocker
) {

    public static final ApparatusHudSnapshot EMPTY = new ApparatusHudSnapshot(
            Component.empty(), false, false, -1.0F, Optional.empty()
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ApparatusHudSnapshot> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, ApparatusHudSnapshot::title,
            ByteBufCodecs.BOOL, ApparatusHudSnapshot::hasController,
            ByteBufCodecs.BOOL, ApparatusHudSnapshot::valid,
            ByteBufCodecs.FLOAT, ApparatusHudSnapshot::progress,
            ByteBufCodecs.optional(ComponentSerialization.STREAM_CODEC), ApparatusHudSnapshot::blocker,
            ApparatusHudSnapshot::new
    );

    public boolean isEmpty() {
        return this.title.getString().isEmpty();
    }

    public static ApparatusHudSnapshot gather(LevelReader level, BlockPos pos) {
        Component blockName = level.getBlockState(pos).getBlock().getName();
        ApparatusNetwork network = ApparatusNetwork.scan(level, pos);

        BlockPos bestPos = null;
        for (List<BlockPos> positions : network.getControllers().values()) {
            for (BlockPos candidate : positions) {
                if (bestPos == null || candidate.compareTo(bestPos) < 0) {
                    bestPos = candidate;
                }
            }
        }

        if (bestPos == null || !(level.getBlockEntity(bestPos) instanceof ApparatusControllerBlockEntity controller)) {
            return new ApparatusHudSnapshot(blockName, false, false, -1.0F, Optional.empty());
        }

        var status = controller.evaluate(network);
        Component title = controller.getMachineType().displayName();
        if (!status.valid()) {
            return new ApparatusHudSnapshot(title, true, false, -1.0F, Optional.empty());
        }

        float progress = controller.getOverallCraftingProgress(network);
        Optional<Component> blocker = controller.getHudBlocker(network);
        return new ApparatusHudSnapshot(title, true, true, progress, blocker);
    }
}
