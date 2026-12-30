// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.network.messages;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.TheurgyConstants;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxBeamTargets;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockItem;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterRange;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterSelectedPoint;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterStatus;
import com.klikli_dev.theurgy.network.Message;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class MessageMercuryFluxTransmitterSelection implements Message {
    public static final Type<MessageMercuryFluxTransmitterSelection> TYPE = new Type<>(Theurgy.loc("mercury_flux_transmitter_selection"));

    public static final StreamCodec<RegistryFriendlyByteBuf, MessageMercuryFluxTransmitterSelection> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC,
                    (m) -> m.blockPos,
                    MercuryFluxTransporterSelectedPoint.STREAM_CODEC.apply(ByteBufCodecs.list()),
                    (m) -> m.selectedPoints,
                    MessageMercuryFluxTransmitterSelection::new
            );

    private final List<MercuryFluxTransporterSelectedPoint> selectedPoints;
    private final BlockPos blockPos;

    public MessageMercuryFluxTransmitterSelection(BlockPos blockPos, List<MercuryFluxTransporterSelectedPoint> selectedPoints) {
        this.blockPos = blockPos;
        this.selectedPoints = new ArrayList<>(selectedPoints);
    }

    @Override
    public void onServerReceived(MinecraftServer minecraftServer, ServerPlayer player) {
        Level level = player.level();

        if (level == null || !level.isLoaded(this.blockPos))
            return;
        if (player.distanceToSqr(Vec3.atCenterOf(this.blockPos)) > 64.0)
            return;

        BlockEntity blockEntity = level.getBlockEntity(this.blockPos);
        if (!(blockEntity instanceof MercuryFluxTransporterBlockEntity transporter))
            return;

        if (this.selectedPoints.size() > 16)
            return;
        boolean holdingTransporter = player.getMainHandItem().getItem() instanceof MercuryFluxTransporterBlockItem
                || player.getOffhandItem().getItem() instanceof MercuryFluxTransporterBlockItem;
        boolean pendingPlacement = transporter.consumePendingSelection(player);
        if (!holdingTransporter && !pendingPlacement)
            return;

        List<MercuryFluxTransporterSelectedPoint> validPoints = new ArrayList<>();
        boolean needsReceiverHint = false;
        for (MercuryFluxTransporterSelectedPoint point : this.selectedPoints) {
            BlockPos targetPos = point.getBlockPos();
            if (targetPos.equals(this.blockPos)
                    || !MercuryFluxTransporterRange.isInRange(this.blockPos, targetPos)
                    || !level.hasChunkAt(targetPos)) {
                continue;
            }
            BlockState targetState = level.getBlockState(targetPos);
            if (targetState.isAir()) {
                continue;
            }
            if (!MercuryFluxBeamTargets.isValidTarget(targetState)) {
                needsReceiverHint |= MercuryFluxBeamTargets.needsReceiver(level, targetPos, targetState);
                continue;
            }
            point.setLevel(level);
            validPoints.add(point);
            break;
        }

        transporter.setSelectedPoints(validPoints);
        if (transporter.getSelectedPoints().isEmpty()) {
            if (needsReceiverHint) {
                player.sendOverlayMessage(MercuryFluxTransporterStatus.NEEDS_RECEIVER.displayName());
            } else {
                String key = transporter.getBlockState().getBlock() instanceof MercuryFluxTransporterBlock block
                        ? block.selectionSummaryNoSelectionKey()
                        : TheurgyConstants.I18n.Behaviour.SELECTION_SUMMARY_MERCURY_FLUX_TRANSMITTER_NO_SELECTION;
                player.sendOverlayMessage(Component.translatable(key));
            }
        } else {
            var status = transporter.validateConfiguration();
            if (!status.isActive()) {
                player.sendOverlayMessage(status.displayName());
            }
        }
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
