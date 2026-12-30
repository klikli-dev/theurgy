// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.mercuryfluxemitter;

import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlock;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.mercuryflux.MercuryFluxTransporterGeometry;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasLeafNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsColourSetter;
import com.klikli_dev.theurgy.content.capability.MercuryFluxHandler;
import com.klikli_dev.theurgy.logistics.Wires;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.BlockRegistry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class MercuryFluxEmitterBlockEntity extends MercuryFluxTransporterBlockEntity
        implements HasLeafNodeBehaviour<MercuryFluxHandler, @Nullable Direction>, LogisticsColourSetter {

    protected final MercuryFluxEmitterLeafNodeBehaviour leafNodeBehaviour;

    public MercuryFluxEmitterBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(BlockEntityRegistry.MERCURY_FLUX_EMITTER.get(), pPos, pBlockState, "mercury_flux_emitter");
        this.leafNodeBehaviour = new MercuryFluxEmitterLeafNodeBehaviour(this);
    }

    @Override
    protected MercuryFluxTransporterBlock transporterBlock() {
        return BlockRegistry.MERCURY_FLUX_EMITTER.get();
    }

    @Override
    protected String animationName() {
        return "mercury_flux_emitter";
    }

    @Override
    public Vec3 getLineOfSightStartWorld() {
        //Server-side line of sight uses the fixed block pivot, never the animated crystal tip.
        return MercuryFluxTransporterGeometry.pivotWorld(this.getBlockPos());
    }

    @Override
    public double getHeadTipDistancePx() {
        return MercuryFluxEmitterGeometry.AIMED_TIP_DISTANCE_PX;
    }

    // ---------------------------------------------------------------------
    // Wire endpoint, leaf node and wand colour support
    // ---------------------------------------------------------------------

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) {
            this.leafNodeBehaviour.updateRedstonePowered(this.level.hasNeighborSignal(this.getBlockPos()));
            if (this.leafNodeBehaviour.clearLegacyDisabledIfPowered()) {
                this.setChanged();
            }
            this.leafNodeBehaviour.onLoad();
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (this.level != null && !this.level.isClientSide()) {
            this.leafNodeBehaviour.onChunkUnload();
        }
    }

    @Override
    public MercuryFluxEmitterLeafNodeBehaviour leafNode() {
        return this.leafNodeBehaviour;
    }

    @Override
    public List<Pair<BlockPos, Integer>> getStatusHighlights() {
        if (this.level == null || this.level.isClientSide()) {
            return List.of();
        }
        List<Pair<BlockPos, Integer>> result = new ArrayList<>();
        for (var point : this.selectedPoints) {
            result.add(Pair.of(point.getBlockPos(), 0x00FFFF));
        }
        return result;
    }

    public boolean isWireEnabled() {
        return this.leafNodeBehaviour.enabled();
    }

    /**
     * @return true if the wire side may accept flux from connectors right now.
     */
    public boolean isWireSideActive() {
        return this.leafNodeBehaviour.enabled() && this.isEnabledByRedstone()
                && this.level != null && !this.isRemoved();
    }

    public void neighborChangedRedstone() {
        var level = this.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        boolean changed = this.leafNodeBehaviour.updateRedstonePowered(level.hasNeighborSignal(this.getBlockPos()));
        changed |= this.leafNodeBehaviour.clearLegacyDisabledIfPowered();
        this.leafNodeBehaviour.refreshEnabledState();
        if (changed) {
            this.setChanged();
            this.sendBlockUpdated();
        }
    }

    @Override
    public @Nullable DyeColor colour() {
        return this.leafNodeBehaviour.colour();
    }

    @Override
    public void colour(@Nullable DyeColor colour) {
        if (this.getLevel() != null && !this.getLevel().isClientSide()) {
            this.leafNodeBehaviour.colour(colour);
        } else {
            this.leafNodeBehaviour.restoreColour(colour);
        }
        this.setChanged();
        this.sendBlockUpdated();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pPos, BlockState pState) {
        super.preRemoveSideEffects(pPos, pState);
        var level = this.level;
        if (level != null && !level.isClientSide()) {
            var removedWires = Wires.get(level).removeWiresFor(pPos);
            if (removedWires > 0) {
                Block.popResource(level, pPos, new ItemStack(ItemRegistry.COPPER_WIRE.get(), removedWires));
            }
            this.leafNodeBehaviour.onDestroyed();
        }
    }

    // ---------------------------------------------------------------------
    // Persistence and networking
    // ---------------------------------------------------------------------

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        this.leafNodeBehaviour.saveAdditional(output);
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        //Older saves have no leaf node fields; defaults keep them working (uncoloured, enabled, no targets).
        this.leafNodeBehaviour.loadAdditional(input);
    }

    @Override
    public void readNetwork(ValueInput input) {
        super.readNetwork(input);
        this.leafNodeBehaviour.readNetwork(input);
    }

    @Override
    public void writeNetwork(ValueOutput output) {
        super.writeNetwork(output);
        this.leafNodeBehaviour.writeNetwork(output);
    }
}
