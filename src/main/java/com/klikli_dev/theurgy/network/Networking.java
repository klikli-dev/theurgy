// SPDX-FileCopyrightText: 2023 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.network;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.network.messages.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public class Networking {

    @SuppressWarnings({"deprecation", "removal"})
    public static void register(final RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(Theurgy.MODID);

        //to server
        registrar.playToServer(MessageSetDivinationResult.TYPE, MessageSetDivinationResult.STREAM_CODEC, MessageHandler::handle);
        registrar.playToServer(MessageCaloricFluxEmitterSelection.TYPE, MessageCaloricFluxEmitterSelection.STREAM_CODEC, MessageHandler::handle);
        registrar.playToServer(MessageSulfuricFluxEmitterSelection.TYPE, MessageSulfuricFluxEmitterSelection.STREAM_CODEC, MessageHandler::handle);
        registrar.playToServer(MessageMercuryFluxTransmitterSelection.TYPE, MessageMercuryFluxTransmitterSelection.STREAM_CODEC, MessageHandler::handle);
        registrar.playToServer(MessageMercuryFluxEmitterSelection.TYPE, MessageMercuryFluxEmitterSelection.STREAM_CODEC, MessageHandler::handle);

        registrar.playToServer(MessageRequestInWorldHUD.TYPE, MessageRequestInWorldHUD.STREAM_CODEC, MessageHandler::handle);
        registrar.playToServer(MessageRequestApparatusHud.TYPE, MessageRequestApparatusHud.STREAM_CODEC, MessageHandler::handle);
        registrar.playToServer(MessageRequestHeldStackFit.TYPE, MessageRequestHeldStackFit.STREAM_CODEC, MessageHandler::handle);

        //to client
        registrar.playToClient(MessageRequestCaloricFluxEmitterSelection.TYPE, MessageRequestCaloricFluxEmitterSelection.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageRequestSulfuricFluxEmitterSelection.TYPE, MessageRequestSulfuricFluxEmitterSelection.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageRequestMercuryFluxTransmitterSelection.TYPE, MessageRequestMercuryFluxTransmitterSelection.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageRequestMercuryFluxEmitterSelection.TYPE, MessageRequestMercuryFluxEmitterSelection.STREAM_CODEC, MessageHandler::handle);

        registrar.playToClient(MessageShowCaloricFlux.TYPE, MessageShowCaloricFlux.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageShowSulfuricFluxEmitterStatus.TYPE, MessageShowSulfuricFluxEmitterStatus.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageShowCaloricFluxEmitterStatus.TYPE, MessageShowCaloricFluxEmitterStatus.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageShowLogisticsNodeStatus.TYPE, MessageShowLogisticsNodeStatus.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageShowMercuryFlux.TYPE, MessageShowMercuryFlux.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageAddWires.TYPE, MessageAddWires.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageRemoveWires.TYPE, MessageRemoveWires.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageSyncWirePulses.TYPE, MessageSyncWirePulses.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageSyncLogisticsTransfers.TYPE, MessageSyncLogisticsTransfers.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageAddBelts.TYPE, MessageAddBelts.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageRemoveBelts.TYPE, MessageRemoveBelts.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageSyncInWorldHUD.TYPE, MessageSyncInWorldHUD.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageSyncApparatusHud.TYPE, MessageSyncApparatusHud.STREAM_CODEC, MessageHandler::handle);
        registrar.playToClient(MessageSyncHeldStackFit.TYPE, MessageSyncHeldStackFit.STREAM_CODEC, MessageHandler::handle);
    }


    public static <T extends Message> void sendTo(ServerPlayer player, T message) {
        PacketDistributor.sendToPlayer(player, message);
    }

    public static <T extends Message> void sendToTracking(ServerLevel level, ChunkPos chunkPos, T message) {
        PacketDistributor.sendToPlayersTrackingChunk(level, chunkPos, message);
    }

    public static <T extends Message> void sendToServer(T message) {
        ClientPacketDistributor.sendToServer(message);
    }
}
