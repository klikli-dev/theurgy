// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.network.messages;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox.GearboxBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltClientCache;
import com.klikli_dev.theurgy.content.apparatus.multiblock.pulley.AbstractBeltEndpointBlockEntity;
import com.klikli_dev.theurgy.network.Message;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Batched transient flow update for drive belts and gearboxes. Sent only when a belt or gearbox's quantized load
 * changes, or when a player begins watching a chunk containing active belts or gearboxes.
 */
public record MessageSyncMotionFlow(List<BeltFlow> belts, List<GearboxFlow> gearboxes) implements Message {

    public record BeltFlow(Belt belt, byte load) {
        public static final StreamCodec<RegistryFriendlyByteBuf, BeltFlow> STREAM_CODEC = StreamCodec.composite(
                Belt.STREAM_CODEC,
                BeltFlow::belt,
                ByteBufCodecs.BYTE,
                BeltFlow::load,
                BeltFlow::new
        );
    }

    public record GearboxFlow(BlockPos pos, byte load) {
        public static final StreamCodec<RegistryFriendlyByteBuf, GearboxFlow> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC,
                GearboxFlow::pos,
                ByteBufCodecs.BYTE,
                GearboxFlow::load,
                GearboxFlow::new
        );
    }

    public static final Type<MessageSyncMotionFlow> TYPE = new Type<>(Theurgy.loc("sync_motion_flow"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MessageSyncMotionFlow> STREAM_CODEC = StreamCodec.composite(
            BeltFlow.STREAM_CODEC.apply(ByteBufCodecs.list()),
            MessageSyncMotionFlow::belts,
            GearboxFlow.STREAM_CODEC.apply(ByteBufCodecs.list()),
            MessageSyncMotionFlow::gearboxes,
            MessageSyncMotionFlow::new
    );

    public MessageSyncMotionFlow {
        belts = List.copyOf(belts);
        gearboxes = List.copyOf(gearboxes);
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void onClientReceived(Minecraft minecraft, Player player) {
        Level level = minecraft.level;
        for (BeltFlow entry : this.belts) {
            int load = Byte.toUnsignedInt(entry.load());
            BeltClientCache.setFlow(entry.belt(), load);
            if (level != null) {
                setEndpointClientLoad(level, entry.belt().first(), load);
                setEndpointClientLoad(level, entry.belt().second(), load);
            }
        }
        if (level != null) {
            for (GearboxFlow entry : this.gearboxes) {
                if (level.hasChunkAt(entry.pos()) && level.getBlockEntity(entry.pos()) instanceof GearboxBlockEntity gearbox) {
                    gearbox.setClientLoad(Byte.toUnsignedInt(entry.load()));
                }
            }
        }
    }

    private static void setEndpointClientLoad(Level level, BlockPos pos, int load) {
        if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof AbstractBeltEndpointBlockEntity endpoint) {
            endpoint.setClientLoad(load);
        }
    }
}
