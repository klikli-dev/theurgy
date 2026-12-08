// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.network.messages;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHud;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.network.Message;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

public record MessageSyncApparatusHud(BlockPos pos, ApparatusHudSnapshot snapshot) implements Message {

    public static final Type<MessageSyncApparatusHud> TYPE = new Type<>(Theurgy.loc("sync_apparatus_hud"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MessageSyncApparatusHud> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            MessageSyncApparatusHud::pos,
            ApparatusHudSnapshot.STREAM_CODEC,
            MessageSyncApparatusHud::snapshot,
            MessageSyncApparatusHud::new
    );

    @Override
    public void onClientReceived(Minecraft minecraft, Player player) {
        ApparatusHud.get().acceptServerSnapshot(this.pos, this.snapshot);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
