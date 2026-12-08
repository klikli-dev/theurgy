// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.integration.jade;

import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.resources.Identifier;
import snownee.jade.addon.universal.FluidStorageProvider;
import snownee.jade.api.Accessor;
import snownee.jade.api.view.ClientViewGroup;
import snownee.jade.api.view.FluidView;
import snownee.jade.api.view.IClientExtensionProvider;
import snownee.jade.api.view.IServerExtensionProvider;
import snownee.jade.api.view.ViewGroup;

import java.util.List;

/**
 * Hides Jade's generic fluid rows on apparatus blocks when Theurgy's own HUD already covers them.
 */
public class HiddenApparatusFluidStorage implements IServerExtensionProvider<FluidView.Data>, IClientExtensionProvider<FluidView.Data, FluidView> {

    public static final int PRIORITY = 1000;
    public static final Identifier ID = Theurgy.loc("hidden_apparatus_fluid_storage");
    public static final HiddenApparatusFluidStorage INSTANCE = new HiddenApparatusFluidStorage();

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
        return FluidStorageProvider.Extension.INSTANCE.shouldRequestData(accessor);
    }

    @Override
    public List<ViewGroup<FluidView.Data>> getGroups(Accessor<?> accessor) {
        return FluidStorageProvider.Extension.INSTANCE.getGroups(accessor);
    }

    @Override
    public List<ClientViewGroup<FluidView>> getClientGroups(Accessor<?> accessor, List<ViewGroup<FluidView.Data>> groups) {
        if (ApparatusJadeCoverage.coversFluid(accessor)) {
            return List.of();
        }
        return FluidStorageProvider.Extension.INSTANCE.getClientGroups(accessor, groups);
    }
}
