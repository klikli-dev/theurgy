// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Block entity for the incubation multiblock's salt vessel.
 */
public class SaltVesselBlockEntity extends PrincipleStorageBlockEntity<SaltDomain> {

    public SaltVesselBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.SALT_VESSEL.get(), pos, state, "salt_vessel");
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.SALT_VESSEL;
    }

    @Override
    protected Optional<SaltDomain> principleOf(ItemStack stack) {
        return PrincipleLookup.saltOf(stack);
    }

    @Override
    protected Optional<SaltDomain> principleOf(ItemResource resource) {
        return PrincipleLookup.saltOf(resource);
    }

    @Override
    protected @Nullable SaltDomain parsePrinciple(String name) {
        for (SaltDomain domain : SaltDomain.values()) {
            if (domain.getSerializedName().equals(name)) {
                return domain;
            }
        }
        return null;
    }

    @Override
    protected int colorOf(SaltDomain principle) {
        return principle.color();
    }

    @Override
    protected Component displayNameOf(SaltDomain principle) {
        return Component.translatable(principle.translationKey());
    }

    @Override
    public Component getHudLabel() {
        SaltDomain locked = this.getLocked();
        if (locked == null) {
            return Component.translatable("theurgy.apparatus.incubation.hud.unset");
        }
        return Component.translatable("theurgy.apparatus.incubation.hud.vessel",
                this.displayNameOf(locked), this.getStoredCount());
    }
}
