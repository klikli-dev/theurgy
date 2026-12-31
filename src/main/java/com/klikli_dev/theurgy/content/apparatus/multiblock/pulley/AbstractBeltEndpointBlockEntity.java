// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.pulley;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;

/**
 * Base of the pulley block entity. A pulley is a belt endpoint: its wheel turns with the flow of
 * motion through them, which the motion groups set every tick. The load is synced to clients in steps.
 */
public abstract class AbstractBeltEndpointBlockEntity extends BlockEntity implements GeoBlockEntity {

    /**
     * Flow through the endpoint in percent, synced to clients for the wheel animation.
     */
    private int load = 0;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected AbstractBeltEndpointBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        //the wheel is turned by a bone updater in the renderer, see PulleyRenderer, so there are no animations to control
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    public int getLoad() {
        return this.load;
    }

    /**
     * Sets the transient flow through this endpoint, as a fraction in [0, 1].
     * Synced to clients via {@link com.klikli_dev.theurgy.network.messages.MessageSyncMotionFlow} without marking the
     * chunk dirty.
     */
    public void setFlow(double fraction) {
        this.load = MotionConstants.quantizeLoad(fraction);
    }

    /**
     * Applies a server-synced flow percentage directly on the client.
     */
    public void setClientLoad(int load) {
        this.load = Math.max(0, Math.min(100, load));
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.load = input.getIntOr("load", 0);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = this.saveWithoutMetadata(registries);
        tag.putInt("load", this.load);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
