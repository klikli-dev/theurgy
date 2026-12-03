// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.tank;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusPartBlockEntity;
import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.storage.MonitoredFluidTank;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.NotNull;

/**
 * Tank part of an apparatus. Holds {@link #CAPACITY} mB of any fluid. Synced to clients for rendering the fluid.
 */
public class TankBlockEntity extends ApparatusPartBlockEntity {

    public static final int CAPACITY = 8000;

    public final Tank tank;

    public TankBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.TANK.get(), pos, state);
        this.tank = new Tank(CAPACITY);
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.TANK;
    }

    public void sendBlockUpdated() {
        Level level = this.getLevel();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(this.getBlockPos(), this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull ValueOutput output) {
        super.saveAdditional(output);
        ValueOutput tankOutput = output.child("tank");
        this.tank.serialize(tankOutput);
        if (tankOutput.isEmpty()) {
            output.discard("tank");
        }
    }

    @Override
    public void loadAdditional(@NotNull ValueInput input) {
        super.loadAdditional(input);
        input.child("tank").ifPresent(this.tank::deserialize);
    }

    public class Tank extends MonitoredFluidTank {

        public Tank(int capacity) {
            super(capacity);
        }

        @Override
        protected void onContentsChanged() {
            TankBlockEntity.this.setChanged();
            TankBlockEntity.this.sendBlockUpdated();
        }
    }
}
