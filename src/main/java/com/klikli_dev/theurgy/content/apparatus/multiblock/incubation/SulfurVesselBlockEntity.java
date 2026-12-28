// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SulfurAspect;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Block entity for the incubation multiblock's sulfur vessel.
 */
public class SulfurVesselBlockEntity extends PrincipleStorageBlockEntity<SulfurAspect> {

    public SulfurVesselBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.SULFUR_VESSEL.get(), pos, state, "sulfur_vessel");
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.SULFUR_VESSEL;
    }

    @Override
    protected Optional<SulfurAspect> principleOf(ItemStack stack) {
        return PrincipleLookup.sulfurOf(stack);
    }

    @Override
    protected Optional<SulfurAspect> principleOf(ItemResource resource) {
        return PrincipleLookup.sulfurOf(resource);
    }

    @Override
    protected @Nullable SulfurAspect parsePrinciple(String name) {
        for (SulfurAspect aspect : SulfurAspect.values()) {
            if (aspect.getSerializedName().equals(name)) {
                return aspect;
            }
        }
        return null;
    }

    @Override
    protected int colorOf(SulfurAspect principle) {
        return principle.color();
    }

    @Override
    protected Component displayNameOf(SulfurAspect principle) {
        return Component.translatable(principle.translationKey());
    }

    @Override
    public Component getHudLabel() {
        SulfurAspect locked = this.getLocked();
        if (locked == null) {
            return Component.translatable("theurgy.apparatus.incubation.hud.unset");
        }
        return Component.translatable("theurgy.apparatus.incubation.hud.vessel",
                this.displayNameOf(locked), this.getStoredCount());
    }
}
