// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.network.messages;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHud;
import com.klikli_dev.theurgy.content.apparatus.multiblock.hud.ApparatusHudSnapshot;
import com.klikli_dev.theurgy.network.Message;
import com.klikli_dev.theurgy.network.Networking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;

public record MessageRequestApparatusHud(BlockPos pos) implements Message {

    public static final Type<MessageRequestApparatusHud> TYPE = new Type<>(Theurgy.loc("request_apparatus_hud"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MessageRequestApparatusHud> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC,
            MessageRequestApparatusHud::pos,
            MessageRequestApparatusHud::new
    );

    @Override
    public void onServerReceived(MinecraftServer minecraftServer, ServerPlayer player) {
        ServerLevel level = player.level();
        ApparatusHudSnapshot snapshot = ApparatusHudSnapshot.EMPTY;

        if (level.isLoaded(this.pos)
                && ApparatusHud.isApparatusTarget(level.getBlockState(this.pos).getBlock())
                && this.isActuallyLookingAt(player, level)) {
            snapshot = ApparatusHudSnapshot.gather(level, this.pos);
        }

        Networking.sendTo(player, new MessageSyncApparatusHud(this.pos, snapshot));
    }

    private boolean isActuallyLookingAt(ServerPlayer player, ServerLevel level) {
        var eyePosition = player.getEyePosition();
        var lookTarget = eyePosition.add(player.calculateViewVector(player.getXRot(), player.getYRot()).scale(player.blockInteractionRange()));
        BlockHitResult hitResult = level.clip(new ClipContext(eyePosition, lookTarget, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return hitResult.getType() == HitResult.Type.BLOCK && this.pos.equals(hitResult.getBlockPos());
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
