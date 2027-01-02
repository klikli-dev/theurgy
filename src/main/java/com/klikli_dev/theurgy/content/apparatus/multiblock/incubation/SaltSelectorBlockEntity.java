// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.content.principle.SaltDomain;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.ItemTagRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity for the incubation multiblock's salt selector. Offers all principle salts from the salt item tag in
 * salt domain order; the selected salt is shown on its icon panel.
 */
public class SaltSelectorBlockEntity extends RegulatorBlockEntity<SaltDomain> {

    public SaltSelectorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.SALT_SELECTOR.get(), pos, state, "selector");
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.SALT_SELECTOR;
    }

    @Override
    protected TagKey<Item> typeTag() {
        return ItemTagRegistry.PRINCIPLE_SALTS;
    }

    @Override
    protected @Nullable SaltDomain typeFor(Item item) {
        return PrincipleLookup.saltOf(item).orElse(null);
    }

    @Override
    protected @Nullable SaltDomain parseType(String name) {
        for (SaltDomain domain : SaltDomain.values()) {
            if (domain.getSerializedName().equals(name)) {
                return domain;
            }
        }
        return null;
    }

    @Override
    protected @Nullable Item itemFor(SaltDomain type) {
        return PrincipleLookup.itemFor(type);
    }

    public @Nullable SaltDomain getDomain() {
        return this.getPrinciple();
    }

    public void setDomain(@Nullable SaltDomain domain) {
        this.setType(domain);
    }

    @Override
    public Component getHudLabel() {
        SaltDomain domain = this.getPrinciple();
        if (domain == null) {
            return Component.translatable("theurgy.apparatus.incubation.hud.salt_selector_unset");
        }
        return Component.translatable("theurgy.apparatus.incubation.hud.salt_selector",
                Component.translatable(domain.translationKey()));
    }
}
