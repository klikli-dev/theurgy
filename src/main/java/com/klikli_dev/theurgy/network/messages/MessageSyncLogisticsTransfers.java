// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.network.messages;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.logistics.LogisticsTransferFlow;
import com.klikli_dev.theurgy.logistics.LogisticsTransferManager;
import com.klikli_dev.theurgy.network.Message;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Delta update of the active logistics transfer flows: flows that started transferring and flows that stopped.
 * Steady flows are not re-sent; their grace period is extended on the server. On chunk watch the server sends the
 * currently active flows touching that chunk as an add delta.
 */
public record MessageSyncLogisticsTransfers(List<LogisticsTransferFlow> added, List<LogisticsTransferFlow> removed) implements Message {

    public static final Type<MessageSyncLogisticsTransfers> TYPE = new Type<>(Theurgy.loc("sync_logistics_transfers"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MessageSyncLogisticsTransfers> STREAM_CODEC = StreamCodec.composite(
            LogisticsTransferFlow.STREAM_CODEC.apply(ByteBufCodecs.list()),
            MessageSyncLogisticsTransfers::added,
            LogisticsTransferFlow.STREAM_CODEC.apply(ByteBufCodecs.list()),
            MessageSyncLogisticsTransfers::removed,
            MessageSyncLogisticsTransfers::new
    );

    public MessageSyncLogisticsTransfers {
        added = List.copyOf(added);
        removed = List.copyOf(removed);
    }

    @Override
    public void onClientReceived(Minecraft minecraft, Player player) {
        LogisticsTransferManager.get().apply(this.added, this.removed);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
