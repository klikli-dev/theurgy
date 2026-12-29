// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logistics.legacy;

import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.LogisticsFluidConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsfluidconnector.extractor.LogisticsFluidExtractorBehaviour;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.LogisticsItemConnectorBlock;
import com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.extractor.LogisticsItemExtractorBehaviour;
import com.klikli_dev.theurgy.content.behaviour.filter.Filter;
import com.klikli_dev.theurgy.content.behaviour.filter.HasFilterBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.HasLeafNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.LeafNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.LogisticsConnectorDirection;
import com.klikli_dev.theurgy.logistics.LogisticsColours;
import com.klikli_dev.theurgy.logistics.Wires;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Hidden block entity of the old inserters/extractors. On load it copies its persisted state into the new
 * unified connector and replaces the block at the same position, preserving facing, waterlogging, filter,
 * targets, side override and colour (mapped from the old integer frequency). It never registers itself in
 * the logistics graph.
 */
@Deprecated(forRemoval = true)
// TODO remove in the next Minecraft version once legacy worlds no longer exist.
public class LegacyLogisticsConnectorBlockEntity extends BlockEntity {

    private int legacyFrequency;
    private List<BlockPos> targets = new ArrayList<>();
    private ItemStack filterStack = ItemStack.EMPTY;
    private Direction directionOverride;
    private boolean enabled = true;
    private int extractionAmount = 64;
    private boolean converting;

    public LegacyLogisticsConnectorBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(LegacyLogisticsRegistry.blockEntityType(((LegacyLogisticsConnectorBlock) pBlockState.getBlock()).kind()), pPos, pBlockState);
        this.extractionAmount = ((LegacyLogisticsConnectorBlock) pBlockState.getBlock()).kind().defaultExtractionAmount();
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        this.legacyFrequency = input.getIntOr("frequency", 0);
        this.targets = new ArrayList<>();
        for (long target : input.read("targets", Codec.LONG.listOf()).orElse(List.of())) {
            this.targets.add(BlockPos.of(target));
        }
        this.filterStack = input.read("filter", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.directionOverride = input.getInt("directionOverride")
                .map(Direction::from3DDataValue)
                .orElse(null);
        this.enabled = input.getBooleanOr("enabled", true);
        this.extractionAmount = input.getIntOr("extractionAmount", this.extractionAmount);
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("frequency", this.legacyFrequency);
        output.store("targets", Codec.LONG.listOf(), this.targets.stream().map(BlockPos::asLong).toList());
        output.store("filter", ItemStack.OPTIONAL_CODEC, this.filterStack);
        if (this.directionOverride != null) {
            output.putInt("directionOverride", this.directionOverride.get3DDataValue());
        }
        output.putBoolean("enabled", this.enabled);
        output.putInt("extractionAmount", this.extractionAmount);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level != null && !this.level.isClientSide()) {
            this.convert();
        }
    }

    public void convert() {
        if (this.converting || this.level == null || this.level.isClientSide()) {
            return;
        }
        var legacyBlock = (LegacyLogisticsConnectorBlock) this.getBlockState().getBlock();
        var kind = legacyBlock.kind();
        var oldState = this.getBlockState();
        var newState = this.createConvertedState(legacyBlock, oldState, !this.filterStack.isEmpty());
        if (newState == null) {
            return;
        }

        // Capture old data before setBlock removes this block entity.
        var colour = LogisticsColours.fromLegacyFrequency(this.legacyFrequency);
        var copiedTargets = new ArrayList<>(this.targets);
        var copiedFilterStack = this.filterStack.copy();
        var copiedDirectionOverride = this.directionOverride;
        var copiedEnabled = this.enabled;
        var copiedExtractionAmount = this.extractionAmount;

        this.converting = true;
        this.level.setBlock(this.getBlockPos(), newState, Block.UPDATE_ALL);

        var newBlockEntity = this.level.getBlockEntity(this.getBlockPos());
        if (newBlockEntity instanceof HasLeafNodeBehaviour<?, ?> hasLeaf && newBlockEntity instanceof HasFilterBehaviour hasFilter) {
            this.applyToNewBlockEntity(hasLeaf, hasFilter, colour, copiedDirectionOverride, copiedEnabled, copiedExtractionAmount, copiedTargets, copiedFilterStack);
        }
    }

    private BlockState createConvertedState(LegacyLogisticsConnectorBlock legacyBlock, BlockState oldState, boolean hasFilterItem) {
        var newBlock = LegacyLogisticsRegistry.newConnectorBlock(legacyBlock.kind());
        var newState = newBlock.defaultBlockState()
                .setValue(LogisticsItemConnectorBlock.FACING, oldState.getValue(LegacyLogisticsConnectorBlock.FACING))
                .setValue(LogisticsItemConnectorBlock.HAS_FILTER, hasFilterItem)
                .setValue(LogisticsConnectorDirection.PROPERTY, legacyBlock.kind().direction());
        if (newBlock instanceof LogisticsFluidConnectorBlock && oldState.hasProperty(LegacyLogisticsConnectorBlock.WATERLOGGED)) {
            newState = newState.setValue(LogisticsFluidConnectorBlock.WATERLOGGED,
                    oldState.getValue(LegacyLogisticsConnectorBlock.WATERLOGGED));
        }
        return newState;
    }

    private void applyToNewBlockEntity(HasLeafNodeBehaviour<?, ?> hasLeaf, HasFilterBehaviour hasFilter,
                                       DyeColor colour, Direction directionOverride,
                                       boolean enabled, int extractionAmount, List<BlockPos> targets, ItemStack filterStack) {
        var level = this.level;
        if (level == null) {
            return;
        }
        LeafNodeBehaviour<?, ?> leaf = hasLeaf.leafNode();
        Filter filter = Filter.of(level.registryAccess(), filterStack);
        hasFilter.filter().filter(filter, false);
        leaf.restoreState(colour, directionOverride, !enabled, targets, filter);
        if (leaf instanceof LogisticsItemExtractorBehaviour itemExtractor) {
            itemExtractor.extractionAmount(extractionAmount);
        } else if (leaf instanceof LogisticsFluidExtractorBehaviour fluidExtractor) {
            fluidExtractor.extractionAmount(extractionAmount);
        }
        if (hasLeaf instanceof BlockEntity blockEntity) {
            blockEntity.setChanged();
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pPos, BlockState pState) {
        super.preRemoveSideEffects(pPos, pState);
        if (this.converting || this.level == null || this.level.isClientSide()) {
            return;
        }
        if (!this.filterStack.isEmpty()) {
            Block.popResource(this.level, pPos, this.filterStack.copy());
        }
        var removedWires = Wires.get(this.level).removeWiresFor(pPos);
        if (removedWires > 0) {
            Block.popResource(this.level, pPos, new ItemStack(ItemRegistry.COPPER_WIRE.get(), removedWires));
        }
    }
}
