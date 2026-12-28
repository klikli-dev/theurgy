// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Block entity for the incubation multiblock's mercury vessel.
 */
public class MercuryVesselBlockEntity extends PrincipleStorageBlockEntity<MercuryTier> {

    public MercuryVesselBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.MERCURY_VESSEL.get(), pos, state, "mercury_vessel");
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.MERCURY_VESSEL;
    }

    @Override
    protected Optional<MercuryTier> principleOf(ItemStack stack) {
        return PrincipleLookup.mercuryOf(stack);
    }

    @Override
    protected Optional<MercuryTier> principleOf(ItemResource resource) {
        return PrincipleLookup.mercuryOf(resource);
    }

    @Override
    protected @Nullable MercuryTier parsePrinciple(String name) {
        for (MercuryTier tier : MercuryTier.values()) {
            if (tier.getSerializedName().equals(name)) {
                return tier;
            }
        }
        return null;
    }

    @Override
    protected int colorOf(MercuryTier principle) {
        return principle.color();
    }

    @Override
    protected Component displayNameOf(MercuryTier principle) {
        return Component.translatable(principle.translationKey());
    }

    @Override
    public Component getHudLabel() {
        MercuryTier locked = this.getLocked();
        if (locked == null) {
            return Component.translatable("theurgy.apparatus.incubation.hud.unset");
        }
        return Component.translatable("theurgy.apparatus.incubation.hud.vessel",
                this.displayNameOf(locked), this.getStoredCount());
    }
}
