// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jade;

import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import snownee.jade.addon.universal.ItemStorageProvider;
import snownee.jade.api.Accessor;
import snownee.jade.api.view.ClientViewGroup;
import snownee.jade.api.view.IClientExtensionProvider;
import snownee.jade.api.view.IServerExtensionProvider;
import snownee.jade.api.view.ItemView;
import snownee.jade.api.view.ViewGroup;

import java.util.List;

/**
 * Hides Jade's generic item rows on apparatus blocks when Theurgy's own HUD already covers them.
 */
public class HiddenApparatusItemStorage implements IServerExtensionProvider<ItemStack>, IClientExtensionProvider<ItemStack, ItemView> {

    public static final int PRIORITY = 1000;
    public static final Identifier ID = Theurgy.loc("hidden_apparatus_item_storage");
    public static final HiddenApparatusItemStorage INSTANCE = new HiddenApparatusItemStorage();

    @Override
    public Identifier getUid() {
        return ID;
    }

    @Override
    public int getDefaultPriority() {
        return PRIORITY;
    }

    @Override
    public boolean shouldRequestData(Accessor<?> accessor) {
        return ItemStorageProvider.Extension.INSTANCE.shouldRequestData(accessor);
    }

    @Override
    public List<ViewGroup<ItemStack>> getGroups(Accessor<?> accessor) {
        return ItemStorageProvider.Extension.INSTANCE.getGroups(accessor);
    }

    @Override
    public List<ClientViewGroup<ItemView>> getClientGroups(Accessor<?> accessor, List<ViewGroup<ItemStack>> groups) {
        if (ApparatusJadeCoverage.coversItems(accessor)) {
            return List.of();
        }
        return ItemStorageProvider.Extension.INSTANCE.getClientGroups(accessor, groups);
    }
}
