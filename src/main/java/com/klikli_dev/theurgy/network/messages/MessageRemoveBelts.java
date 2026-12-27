// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.network.messages;

import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.Belt;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.belt.BeltClientCache;
import com.klikli_dev.theurgy.network.Message;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

public record MessageRemoveBelts(Set<Belt> belts) implements Message {

    public static final Type<MessageRemoveBelts> TYPE = new Type<>(Theurgy.loc("remove_belts"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MessageRemoveBelts> STREAM_CODEC =
            StreamCodec.composite(
                    Belt.STREAM_CODEC.apply(ByteBufCodecs.collection(ObjectOpenHashSet::new)),
                    (m) -> m.belts,
                    MessageRemoveBelts::new
            );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    @Override
    public void onClientReceived(Minecraft minecraft, Player player) {
        BeltClientCache.remove(this.belts);
    }
}
