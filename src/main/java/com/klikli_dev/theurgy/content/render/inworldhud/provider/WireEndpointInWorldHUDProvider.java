// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.render.inworldhud.provider;

import com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector.LogisticsMercuryFluxConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryfluxreceiver.MercuryFluxReceiverBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasWireEndPoint;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDBuilder;
import com.klikli_dev.theurgy.content.render.inworldhud.InWorldHUDProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Fallback top-centre HUD for logistics wire endpoints and mercury flux infrastructure. Normally the crosshair
 * {@code ApparatusHud} (or Jade when apparatus Jade info is enabled) shows these rows; this provider only contributes
 * when both are unavailable, or when the crosshair HUD is disabled.
 */
public class WireEndpointInWorldHUDProvider implements InWorldHUDProvider {

    @Override
    public boolean applies(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return state.getBlock() instanceof HasWireEndPoint
                || state.getBlock() instanceof MercuryFluxTransporterBlock
                || state.getBlock() instanceof MercuryFluxReceiverBlock;
    }

    @Override
    public void appendServerData(InWorldHUDBuilder builder, @Nullable ServerPlayer player, ServerLevel level, BlockPos pos,
                                 BlockState state, @Nullable BlockEntity blockEntity) {
        ApparatusHudSnapshot snapshot = ApparatusHudSnapshot.gather(level, pos);
        if (snapshot.isEmpty()) {
            return;
        }
        builder.setTitleIfAbsent(snapshot.title());
        if (snapshot.standalone()) {
            for (ApparatusHudSnapshot.PartStatus.Row row : snapshot.standaloneRows()) {
                builder.addLine(row.text().copy().withColor(row.color() & 0xFFFFFF));
            }
        }
        if (state.getBlock() instanceof MercuryFluxTransporterBlock
                || state.getBlock() instanceof MercuryFluxReceiverBlock
                || state.getBlock() instanceof LogisticsMercuryFluxConnectorBlock) {
            snapshot.contents().mercuryFlux().ifPresent(flux ->
                    builder.addLine(Component.translatable("theurgy.apparatus.hud.mercury_flux",
                            flux.amount(), flux.capacity()).withStyle(ChatFormatting.GRAY)));
        }
    }
}
