// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.network.messages;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.logistics.WirePulseManager;
import com.klikli_dev.theurgy.logistics.WirePulsePath;
import com.klikli_dev.theurgy.network.Message;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public record MessageSyncWirePulses(List<WirePulsePath> paths) implements Message {

    public static final Type<MessageSyncWirePulses> TYPE = new Type<>(Theurgy.loc("sync_wire_pulses"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MessageSyncWirePulses> STREAM_CODEC = StreamCodec.composite(
            WirePulsePath.STREAM_CODEC.apply(ByteBufCodecs.list()),
            MessageSyncWirePulses::paths,
            MessageSyncWirePulses::new
    );

    public MessageSyncWirePulses {
        paths = List.copyOf(paths);
    }

    @Override
    public void onClientReceived(Minecraft minecraft, Player player) {
        WirePulseManager.get().accept(this.paths);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
