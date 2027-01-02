// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsmercuryfluxconnector;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.util.GeckoLibUtil;
import com.klikli_dev.theurgy.content.apparatus.logistics.LogisticsConnectorKind;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.multiblock.render.ApparatusAnimationHelper;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasLeafNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.LeafNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorSideCycler;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorVisual;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsSideConfigurable;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsColourSetter;
import net.minecraft.world.item.DyeColor;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class LogisticsMercuryFluxConnectorBlockEntity extends BlockEntity implements HasLeafNodeBehaviour<MercuryFluxHandler, @Nullable Direction>, LogisticsSideConfigurable, LogisticsColourSetter, LogisticsConnectorVisual, GeoBlockEntity {

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final ApparatusAnimationHelper.StateDriver<LogisticsMercuryFluxConnectorBlockEntity> animationDriver =
            new ApparatusAnimationHelper.StateDriver<>("logistics_mercury_flux_connector", true);

    protected LogisticsMercuryFluxConnectorBehaviour leafNodeBehaviour;
    protected LogisticsMercuryFluxConnectorEnergyBehaviour energyLeafNodeBehaviour;

    public LogisticsMercuryFluxConnectorBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(BlockEntityRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get(), pPos, pBlockState);
        this.leafNodeBehaviour = new LogisticsMercuryFluxConnectorBehaviour(this);
        this.energyLeafNodeBehaviour = new LogisticsMercuryFluxConnectorEnergyBehaviour(this);
    }

    @Override
    public LogisticsMercuryFluxConnectorBehaviour leafNode() {
        return this.leafNodeBehaviour;
    }

    public LogisticsMercuryFluxConnectorEnergyBehaviour energyLeafNode() {
        return this.energyLeafNodeBehaviour;
    }

    @Override
    public List<? extends LeafNodeBehaviour<?, ?>> leafNodes() {
        return List.of(this.leafNode(), this.energyLeafNode());
    }

    @Override
    public List<Pair<BlockPos, Integer>> getStatusHighlights() {
        if (this.getLevel() == null || this.getLevel().isClientSide())
            return List.of();

        List<Pair<BlockPos, Integer>> result = new ArrayList<>();

        var targets = this.leafNode().targets();
        for (var target : targets) {
            result.add(Pair.of(target, 0x00FFFF));
        }

        return result;
    }

    @Override
    public void onLoad() {
        super.onLoad();

        if (this.getLevel() != null && !this.getLevel().isClientSide()) {
            this.ensureAttachedTarget();
            boolean powered = this.getLevel().hasNeighborSignal(this.getBlockPos());
            boolean changed = false;
            for (var leaf : this.leafNodes()) {
                leaf.updateRedstonePowered(powered);
                changed |= leaf.clearLegacyDisabledIfPowered();
                leaf.onLoad();
            }
            if (changed) {
                this.setChanged();
            }
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();

        if (this.getLevel() != null && !this.getLevel().isClientSide()) {
            this.leafNodes().forEach(LeafNodeBehaviour::onChunkUnload);
        }
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.leafNode().loadAdditional(input);
        input.child("energyLeafNode").ifPresent(this.energyLeafNode()::loadAdditional);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.leafNode().saveAdditional(output);
        ValueOutput energyLeafOutput = output.child("energyLeafNode");
        this.energyLeafNode().saveAdditional(energyLeafOutput);
        if (energyLeafOutput.isEmpty()) {
            output.discard("energyLeafNode");
        }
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
        this.energyLeafNode().readNetwork(input);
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
        this.energyLeafNode().writeNetwork(output);
    }

    protected void ensureAttachedTarget() {
        var attachedPos = this.getBlockPos().relative(this.getBlockState().getValue(LogisticsItemConnectorBlock.FACING).getOpposite());
        if (this.leafNode().targets().isEmpty()) {
            this.leafNode().targets().add(attachedPos);
        }
        if (this.energyLeafNode().targets().isEmpty()) {
            this.energyLeafNode().targets().add(attachedPos);
        }
    }

    protected void sendBlockUpdated() {
        if (this.getLevel() != null && !this.getLevel().isClientSide())
            this.getLevel().sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pPos, BlockState pState) {
        super.preRemoveSideEffects(pPos, pState);

        var level = this.getLevel();
        if (level != null) {
            var removedWires = Wires.get(level).removeWiresFor(pPos);
            Block.popResource(level, pPos, new ItemStack(ItemRegistry.COPPER_WIRE.get(), removedWires));

            this.leafNodes().forEach(LeafNodeBehaviour::onDestroyed);
        }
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
        boolean changed = false;
        boolean powered = level.hasNeighborSignal(this.getBlockPos());
        for (var leaf : this.leafNodes()) {
            changed |= leaf.updateRedstonePowered(powered);
            changed |= leaf.clearLegacyDisabledIfPowered();
            leaf.refreshEnabledState();
        }
        this.updateActiveState();
        if (changed) {
            this.setChanged();
            this.sendBlockUpdated();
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
            this.energyLeafNode().colour(colour);
        } else {
            this.leafNode().restoreColour(colour);
            this.energyLeafNode().restoreColour(colour);
        }
        this.setChanged();
        this.sendBlockUpdated();
    }

    @Override
    public LogisticsConnectorKind kind() {
        return LogisticsConnectorKind.FLUX;
    }

    @Override
    public Direction defaultTargetSide() {
        return this.getBlockState().getValue(LogisticsItemConnectorBlock.FACING);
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
        this.energyLeafNode().directionOverride(direction);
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
                ? this.getBlockPos().relative(this.getBlockState().getValue(LogisticsItemConnectorBlock.FACING).getOpposite())
                : targets.getFirst();
    }

    public void tickServer() {
        this.leafNode().tickServer();
        this.energyLeafNode().tickServer();
        this.updateActiveState();
    }

    public int getFlowRatePerTick() {
        return this.leafNode().getFlowRatePerTick();
    }

    public int getCachedSinkCount() {
        return this.leafNode().cachedSinkCount();
    }

    public boolean isActive() {
        var state = this.getBlockState();
        return state.hasProperty(LogisticsMercuryFluxConnectorBlock.ACTIVE) && state.getValue(LogisticsMercuryFluxConnectorBlock.ACTIVE);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllerRegistrar) {
        controllerRegistrar.add(new AnimationController<LogisticsMercuryFluxConnectorBlockEntity>("controller", 2,
                event -> this.animationDriver.handle(event, this.isActive())));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }

    private void updateActiveState() {
        boolean shouldBeActive = this.isEnabled() && this.leafNode().isRecentlyFlowing();
        if (this.isActive() == shouldBeActive) {
            return;
        }
        var level = this.getLevel();
        if (level == null) {
            return;
        }
        var state = this.getBlockState();
        if (state.hasProperty(LogisticsMercuryFluxConnectorBlock.ACTIVE) && state.getValue(LogisticsMercuryFluxConnectorBlock.ACTIVE) != shouldBeActive) {
            level.setBlock(this.getBlockPos(), state.setValue(LogisticsMercuryFluxConnectorBlock.ACTIVE, shouldBeActive), Block.UPDATE_CLIENTS);
        }
    }
}
