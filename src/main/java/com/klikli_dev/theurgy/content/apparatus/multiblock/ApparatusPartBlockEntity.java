// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Base class for block entities of apparatus parts. Handles the controller link and the client-synced active flag.
 */
public abstract class ApparatusPartBlockEntity extends BlockEntity implements ApparatusPart {

    @Nullable
    private BlockPos controllerPos;
    private boolean active;

    public ApparatusPartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public @Nullable BlockPos getControllerPos() {
        return this.controllerPos;
    }

    @Override
    public void setControllerPos(@Nullable BlockPos controllerPos) {
        this.controllerPos = controllerPos;
    }

    /**
     * @return the linked controller if it is still loaded and really a controller, otherwise null.
     */
    public @Nullable ApparatusControllerBlockEntity getController() {
        if (this.controllerPos == null || this.level == null || !this.level.hasChunkAt(this.controllerPos)) {
            return null;
        }
        return this.level.getBlockEntity(this.controllerPos) instanceof ApparatusControllerBlockEntity controller ? controller : null;
    }

    /**
     * Notifies the linked controller (through its general hook) that this part's configuration or contents changed.
     * Controllers may ignore or forward this to their master.
     */
    protected void notifyControllerPartChanged() {
        BlockPos controllerPos = this.getControllerPos();
        if (this.level != null && !this.level.isClientSide() && controllerPos != null && this.level.hasChunkAt(controllerPos)
                && this.level.getBlockEntity(controllerPos) instanceof ApparatusControllerBlockEntity controller) {
            controller.onApparatusPartChanged();
        }
    }

    @Override
    public boolean isApparatusActive() {
        return this.active;
    }

    @Override
    public void setApparatusActive(boolean active) {
        if (this.active == active) {
            return;
        }
        this.active = active;
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("apparatusActive", this.active);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.active = input.getBooleanOr("apparatusActive", false);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
