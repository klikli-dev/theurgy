// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.gearbox;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.MotionConstants;
import com.klikli_dev.theurgy.content.apparatus.multiblock.motion.relay.MotionRelayBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import org.jetbrains.annotations.NotNull;

/**
 * Block entity of a gearbox. It carries the flow of motion through its relay, which the motion groups set every tick: the
 * same speed as the pulleys of the relay, so the axles of the gearbox can turn with it.
 * <p>
 * The flow is not saved. A gearbox loads with zero flow, and the next motion tick sets the flow of its relay again. It is
 * synced to clients only when it changes, in steps of {@link MotionConstants#LOAD_SYNC_STEP_PERCENT}.
 */
public class GearboxBlockEntity extends BlockEntity implements GeoBlockEntity, MotionRelayBlockEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.LoadDriver<GearboxBlockEntity> animDriver =
            new ApparatusAnimationHelper.LoadDriver<>("gearbox_axles", false);

    /**
     * Flow through the relay in percent, synced to clients.
     */
    private int load = 0;

    public GearboxBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.GEARBOX.get(), pos, state);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GearboxBlockEntity>("controller", 6,
                event -> this.animDriver.handle(event, this.load)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    /**
     * @return the flow through the relay of this gearbox in percent, as last synced
     */
    public int getLoad() {
        return this.load;
    }

    /**
     * Sets the transient flow through the relay, as a fraction in [0, 1].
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

    /**
     * Reads the flow from an update tag. The flow is not saved to the world, so a reloaded gearbox starts at zero.
     */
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
