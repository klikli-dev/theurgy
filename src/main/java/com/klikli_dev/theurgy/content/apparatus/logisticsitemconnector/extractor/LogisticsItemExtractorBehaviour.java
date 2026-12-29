// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.logisticsitemconnector.extractor;

import com.klikli_dev.theurgy.content.behaviour.filter.Filter;
import com.klikli_dev.theurgy.content.behaviour.logistics.ExtractorNodeBehaviour;
import com.klikli_dev.theurgy.content.behaviour.logistics.InsertTarget;
import com.klikli_dev.theurgy.content.behaviour.logistics.LeafNodeBehaviour;
import com.klikli_dev.theurgy.integration.occultism.OccultismIntegration;
import com.klikli_dev.theurgy.logistics.LogisticsResourceType;
import com.klikli_dev.theurgy.logistics.LogisticsTransferSync;
import com.klikli_dev.theurgy.registry.CapabilityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

public class LogisticsItemExtractorBehaviour extends ExtractorNodeBehaviour<ResourceHandler<ItemResource>, @Nullable Direction> {

    public static final int EXTRACTION_EVERY_N_TICKS = 20; // 1 second
    public static final int MAX_EXTRACTION_AMOUNT = 64; //how many items to extract per extraction tick
    private final int slowTickRandomOffset = (int) (Math.random() * 20);
    private int extractionAmount = MAX_EXTRACTION_AMOUNT;

    public LogisticsItemExtractorBehaviour(BlockEntity blockEntity) {
        super(blockEntity, CapabilityRegistry.ITEM_HANDLER);
    }

    @Override
    protected boolean isValidInsertTarget(LeafNodeBehaviour<ResourceHandler<ItemResource>, @Nullable Direction> leafNode, BlockCapabilityCache<ResourceHandler<ItemResource>, @Nullable Direction> capability) {
        //any target we get is guaranteed to exist and have an item capability, so we just return true here.
        return true;
    }

    @Override
    public @Nullable Direction getTargetContext(BlockPos targetPos) {
        return this.directionOverride != null ? this.directionOverride :
                this.blockEntity.getBlockState().getValue(BlockStateProperties.FACING);
    }

    public int extractionAmount() {
        return this.extractionAmount;
    }

    public void extractionAmount(int extractionAmount) {
        this.extractionAmount = extractionAmount;
    }

    @Override
    public void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("extractionAmount", this.extractionAmount);
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.extractionAmount = input.getIntOr("extractionAmount", this.extractionAmount);
    }

    @Override
    public void tickServer() {
        if (!this.enabled() || this.extractTargets.isEmpty())
            return;

        super.tickServer();

        if ((this.slowTickRandomOffset + this.blockEntity.getLevel().getGameTime()) % EXTRACTION_EVERY_N_TICKS != 0) //slow tick
            return;

        this.distributor.tick(); //moved from super.tickServer() here because otherwise the distributor keeps moving targets despite not moving items

        var insertTarget = this.distributor.target();
        if (insertTarget == null || !insertTarget.inserter().enabled())
            return;

        var extractTarget = this.extractTargets.getFirst(); //we only support one target
        if (extractTarget == null)
            return;

        var insertCap = insertTarget.capability().getCapability();
        if (insertCap == null)
            return;

        var extractCap = extractTarget.getCapability();
        if (extractCap == null)
            return;

        if (OccultismIntegration.get().tryPerformStorageActuatorExtraction(this.level(), extractCap, this.filter(), insertCap, insertTarget.inserter().filter(), this.extractionAmount)) {
            this.reportTransfer(insertTarget);
            return;
        }

        if (this.performExtraction(extractCap, this.filter(), insertCap, insertTarget.inserter().filter())) {
            this.reportTransfer(insertTarget);
        }
    }

    private void reportTransfer(InsertTarget<ResourceHandler<ItemResource>, @Nullable Direction> insertTarget) {
        LogisticsTransferSync.get().reportTransfer(this.level(), this.blockEntity.getBlockPos(),
                insertTarget.inserter().globalPos().pos(), LogisticsResourceType.ITEM);
    }

    protected boolean performExtraction(ResourceHandler<ItemResource> extractCap, Filter extractFilter, ResourceHandler<ItemResource> insertCap, Filter insertFilter) {
        var level = this.level();
        boolean transferred = false;

        //iterate over all slots in the extract inventory, but only extract from the first matching slot.
        for (int extractSlot = 0; extractSlot < extractCap.size(); extractSlot++) {

            //the extract slot must match the filters both on the extractor and inserter.
            var stack = ItemUtil.getStack(extractCap, extractSlot);
            if (!stack.isEmpty() && extractFilter.test(level, stack) && insertFilter.test(level, stack)) {

                try (var tx = Transaction.openRoot()) {
                    var resource = extractCap.getResource(extractSlot);
                    int insertedAmount;

                    try (var simulateTx = Transaction.open(tx)) {
                        var extractStack = resource.toStack(extractCap.extract(extractSlot, resource, this.extractionAmount, simulateTx));
                        if (extractStack.isEmpty()) //that should never be true, as we already checked emptiness above.
                            continue;

                        ItemStack remaining = ItemUtil.insertItemReturnRemaining(insertCap, extractStack, false, simulateTx);
                        insertedAmount = extractStack.getCount() - remaining.getCount();
                    }

                    if (insertedAmount == 0)
                        continue;

                    var transferredStack = resource.toStack(extractCap.extract(extractSlot, resource, insertedAmount, tx));
                    ItemStack remaining = ItemUtil.insertItemReturnRemaining(insertCap, transferredStack, false, tx);
                    if (!remaining.isEmpty())
                        continue;

                    tx.commit();
                    transferred = true;
                    break; //we transfer maximum one stack per iteration
                }
            }
        }
        return transferred;
    }
}
