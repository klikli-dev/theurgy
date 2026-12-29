// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector;

import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.extractor.LogisticsFluidExtractorBehaviour;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.inserter.LogisticsFluidInserterBehaviour;
import com.klikli_dev.theurgy.content.behaviour.filter.FilterBehaviour;
import com.klikli_dev.theurgy.content.behaviour.filter.HasFilterBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasLeafNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.LeafNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.LeafNodeMode;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsColourSetter;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorVisual;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorSideCycler;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsSideConfigurable;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.logistics.LogisticsTransferSync;
import com.klikli_dev.theurgy.logistics.Wires;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.klikli_dev.theurgy.util.NetworkTagHelper;
import com.mojang.datafixers.util.Pair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class LogisticsFluidConnectorBlockEntity extends BlockEntity implements Clearable, HasLeafNodeBehaviour<ResourceHandler<FluidResource>, @Nullable Direction>, HasFilterBehaviour, LogisticsSideConfigurable, LogisticsColourSetter, LogisticsConnectorVisual {

    protected LeafNodeBehaviour<ResourceHandler<FluidResource>, @Nullable Direction> leafNodeBehaviour;
    protected FilterBehaviour filterBehaviour;

    public LogisticsFluidConnectorBlockEntity(BlockPos pPos, BlockState pBlockState) {
        this(BlockEntityRegistry.LOGISTICS_FLUID_CONNECTOR.get(), pPos, pBlockState);
    }

    protected LogisticsFluidConnectorBlockEntity(BlockEntityType<?> pType, BlockPos pPos, BlockState pBlockState) {
        super(pType, pPos, pBlockState);
        this.filterBehaviour = new FilterBehaviour(this).withCallback(
                (filter) -> {
                    this.updateBlockStateToMatchFilter();
                    if (this.leafNodeBehaviour != null) {
                        this.leafNodeBehaviour.filter(filter);
                    }
                }
        );
        this.leafNodeBehaviour = this.createLeafNode(pBlockState.getValue(LogisticsConnectorDirection.PROPERTY));
    }

    protected LeafNodeBehaviour<ResourceHandler<FluidResource>, @Nullable Direction> createLeafNode(LogisticsConnectorDirection direction) {
        return direction.toLeafNodeMode() == LeafNodeMode.EXTRACT
                ? new LogisticsFluidExtractorBehaviour(this)
                : new LogisticsFluidInserterBehaviour(this);
    }

    @Override
    public FilterBehaviour filter() {
        return this.filterBehaviour;
    }

    @Override
    public LeafNodeBehaviour<ResourceHandler<FluidResource>, @Nullable Direction> leafNode() {
        return this.leafNodeBehaviour;
    }

    @Override
    public List<Pair<BlockPos, Integer>> getStatusHighlights() {
        if (this.level == null || this.level.isClientSide())
            return List.of();

        List<Pair<BlockPos, Integer>> result = new ArrayList<>();

        for (var target : this.leafNode().targets()) {
            result.add(Pair.of(target, 0x00FFFF));
        }

        if (this.leafNode() instanceof LogisticsFluidExtractorBehaviour extractor) {
            for (var target : extractor.insertTargets()) {
                result.add(Pair.of(target.capability().pos(), 0xFFFF00));
            }
        }

        return result;
    }

    @Override
    public void onLoad() {
        super.onLoad();

        if (this.level != null && !this.level.isClientSide()) {
            this.ensureAttachedTarget();
            this.leafNode().updateRedstonePowered(this.level.hasNeighborSignal(this.getBlockPos()));
            if (this.leafNode().clearLegacyDisabledIfPowered()) {
                this.setChanged();
            }
            this.leafNode().onLoad();
            this.updateBlockStateToMatchFilter();
            this.setActiveState(this.isEnabled() && LogisticsTransferSync.get().isConnectorActive(this.level, this.getBlockPos()));
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();

        if (this.level != null && !this.level.isClientSide()) {
            this.leafNode().onChunkUnload();
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.leafNode().loadAdditional(input);
        this.ensureAttachedTarget();
        this.filter().loadAdditional(input);
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        this.leafNode().saveAdditional(output);
        this.filter().saveAdditional(output);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider pRegistries) {
        return NetworkTagHelper.write(pRegistries, this::writeNetwork);
    }

    @Override
    public void handleUpdateTag(@NotNull ValueInput input) {
        this.readNetwork(input);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(@NotNull Connection connection, @NotNull ValueInput input) {
        this.readNetwork(input);
    }

    public void readNetwork(ValueInput input) {
        var previousColour = this.colour();
        this.leafNode().readNetwork(input);
        this.filter().readNetwork(input);
        if (!Objects.equals(previousColour, this.colour()) && this.level instanceof ClientLevel clientLevel) {
            this.markSectionDirty(clientLevel);
        }
    }

    private void markSectionDirty(ClientLevel level) {
        BlockPos pos = this.getBlockPos();
        int sectionX = SectionPos.blockToSectionCoord(pos.getX());
        int sectionY = SectionPos.blockToSectionCoord(pos.getY());
        int sectionZ = SectionPos.blockToSectionCoord(pos.getZ());
        level.setSectionRangeDirty(sectionX, sectionY, sectionZ, sectionX, sectionY, sectionZ);
    }

    public void writeNetwork(ValueOutput output) {
        this.leafNode().writeNetwork(output);
        this.filter().writeNetwork(output);
    }

    protected void sendBlockUpdated() {
        if (this.getLevel() != null && !this.getLevel().isClientSide())
            this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
    }

    public void tickServer() {
        this.leafNode().tickServer();
    }

    public void switchDirection(LogisticsConnectorDirection direction) {
        var oldLeaf = this.leafNodeBehaviour;
        var newLeaf = this.createLeafNode(direction);
        newLeaf.copyStateFrom(oldLeaf);
        oldLeaf.onChunkUnload();
        this.leafNodeBehaviour = newLeaf;
        this.ensureAttachedTarget();
        this.leafNodeBehaviour.onLoad();
        this.setChanged();
        this.sendBlockUpdated();
    }

    public boolean isEnabled() {
        return this.leafNode().enabled();
    }

    public boolean isRedstonePowered() {
        return this.getLevel() != null && this.getLevel().hasNeighborSignal(this.getBlockPos());
    }

    public void neighborChangedRedstone() {
        var level = this.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        boolean changed = this.leafNode().updateRedstonePowered(level.hasNeighborSignal(this.getBlockPos()));
        changed |= this.leafNode().clearLegacyDisabledIfPowered();
        this.leafNode().refreshEnabledState();
        this.setActiveState(this.isEnabled() && LogisticsTransferSync.get().isConnectorActive(level, this.getBlockPos()));
        if (changed) {
            this.setChanged();
            this.sendBlockUpdated();
        }
    }

    protected void setActiveState(boolean active) {
        var level = this.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        var state = this.getBlockState();
        if (state.hasProperty(LogisticsFluidConnectorBlock.ACTIVE) && state.getValue(LogisticsFluidConnectorBlock.ACTIVE) != active) {
            level.setBlock(this.getBlockPos(), state.setValue(LogisticsFluidConnectorBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public @Nullable DyeColor colour() {
        return this.leafNode().colour();
    }

    @Override
    public void colour(@Nullable DyeColor colour) {
        if (this.getLevel() != null && !this.getLevel().isClientSide()) {
            this.leafNode().colour(colour);
        } else {
            this.leafNode().restoreColour(colour);
        }
        this.setChanged();
        this.sendBlockUpdated();
    }

    protected void updateBlockStateToMatchFilter() {
        if (this.level == null) {
            return;
        }

        var hasFilter = this.filter().filter().hasFilterItem();
        if (this.getBlockState().getValue(LogisticsFluidConnectorBlock.HAS_FILTER) != hasFilter) {
            var newState = this.getBlockState().setValue(LogisticsFluidConnectorBlock.HAS_FILTER, hasFilter);
            this.level.setBlock(this.getBlockPos(), newState, Block.UPDATE_ALL);
        }
    }

    protected void ensureAttachedTarget() {
        if (!this.leafNode().targets().isEmpty()) {
            return;
        }

        var attachedPos = this.getBlockPos().relative(this.getBlockState().getValue(LogisticsFluidConnectorBlock.FACING).getOpposite());
        this.leafNode().targets().add(attachedPos);
        this.setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pPos, BlockState pState) {
        super.preRemoveSideEffects(pPos, pState);

        if (this.level != null) {
            this.filter().onRemove(pState, this.level, pPos, pState, false);

            var removedWires = Wires.get(this.level).removeWiresFor(pPos);
            Block.popResource(this.level, pPos, new ItemStack(ItemRegistry.COPPER_WIRE.get(), removedWires));

            this.leafNode().onDestroyed();
        }
    }

    @Override
    public void clearContent() {
        this.filterBehaviour.clearContent();
    }

    @Override
    public LogisticsConnectorKind kind() {
        return LogisticsConnectorKind.FLUID;
    }

    @Override
    public Direction defaultTargetSide() {
        return this.getBlockState().getValue(LogisticsFluidConnectorBlock.FACING);
    }

    @Override
    public Direction currentTargetSide() {
        var override = this.leafNode().directionOverride();
        return override != null ? override : this.defaultTargetSide();
    }

    @Override
    public @Nullable Direction directionOverride() {
        return this.leafNode().directionOverride();
    }

    @Override
    public void setTargetSide(@Nullable Direction side) {
        this.targetDirection(side);
    }

    @Override
    public List<Direction> validTargetSides() {
        if (this.getLevel() == null) {
            return List.of();
        }
        return LogisticsConnectorSideCycler.validTargetSides(this.getLevel(), this.leafNode().capabilityType(),
                this.targetPos(), this.defaultTargetSide());
    }

    public void targetDirection(@Nullable Direction direction) {
        this.leafNode().directionOverride(direction);
        this.setChanged();
        this.sendBlockUpdated();
    }

    public Direction targetDirection() {
        return this.currentTargetSide();
    }

    @Override
    public BlockPos targetPos() {
        var targets = this.leafNode().targets();
        return targets.isEmpty()
                ? this.getBlockPos().relative(this.getBlockState().getValue(LogisticsFluidConnectorBlock.FACING).getOpposite())
                : targets.getFirst();
    }
}
