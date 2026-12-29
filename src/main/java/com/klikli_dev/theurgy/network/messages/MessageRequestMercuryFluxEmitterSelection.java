// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.network.messages;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterSelectionBehaviour;
import com.klikli_dev.theurgy.network.Message;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;


public class MessageRequestMercuryFluxEmitterSelection implements Message {
    public static final Type<MessageRequestMercuryFluxEmitterSelection> TYPE = new Type<>(Theurgy.loc("request_mercury_flux_emitter_selection"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MessageRequestMercuryFluxEmitterSelection> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC,
                    (m) -> m.blockPos,
                    MessageRequestMercuryFluxEmitterSelection::new
            );

    private final BlockPos blockPos;

    public MessageRequestMercuryFluxEmitterSelection(BlockPos blockPos) {
        this.blockPos = blockPos;
    }

    @Override
    public void onClientReceived(Minecraft minecraft, Player player) {
        MercuryFluxTransporterSelectionBehaviour.get().onPlace(this.blockPos, player);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
