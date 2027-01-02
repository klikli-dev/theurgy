// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.content.apparatus.multiblock.incubation;

import com.klikli_dev.theurgy.content.apparatus.multiblock.ApparatusRole;
import com.klikli_dev.theurgy.content.principle.MercuryTier;
import com.klikli_dev.theurgy.content.principle.PrincipleLookup;
import com.klikli_dev.theurgy.registry.BlockEntityRegistry;
import com.klikli_dev.theurgy.registry.ItemTagRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Block entity for the incubation multiblock's mercury selector. Offers all principle mercuries from the mercury item
 * tag in tier order; the selected mercury is shown on its icon panel.
 */
public class MercurySelectorBlockEntity extends RegulatorBlockEntity<MercuryTier> {

    public MercurySelectorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.MERCURY_SELECTOR.get(), pos, state, "selector");
    }

    @Override
    public ApparatusRole getApparatusRole() {
        return ApparatusRole.MERCURY_SELECTOR;
    }

    @Override
    protected TagKey<Item> typeTag() {
        return ItemTagRegistry.PRINCIPLE_MERCURIES;
    }

    @Override
    protected @Nullable MercuryTier typeFor(Item item) {
        return PrincipleLookup.mercuryOf(item).orElse(null);
    }

    @Override
    protected @Nullable MercuryTier parseType(String name) {
        for (MercuryTier tier : MercuryTier.values()) {
            if (tier.getSerializedName().equals(name)) {
                return tier;
            }
        }
        return null;
    }

    @Override
    protected @Nullable Item itemFor(MercuryTier type) {
        return PrincipleLookup.itemFor(type);
    }

    public @Nullable MercuryTier getTier() {
        return this.getPrinciple();
    }

    public void setTier(@Nullable MercuryTier tier) {
        this.setType(tier);
    }

    @Override
    public Component getHudLabel() {
        MercuryTier tier = this.getPrinciple();
        if (tier == null) {
            return Component.translatable("theurgy.apparatus.incubation.hud.mercury_selector_unset");
        }
        return Component.translatable("theurgy.apparatus.incubation.hud.mercury_selector",
                Component.translatable(tier.translationKey()));
    }
}
