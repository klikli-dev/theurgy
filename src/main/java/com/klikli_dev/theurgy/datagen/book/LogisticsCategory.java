// SPDX-FileCopyrightText: 2022 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookCategoryModel;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.datagen.book.logistics.*;
import com.klikli_dev.theurgy.registry.ItemRegistry;

public class LogisticsCategory extends CategoryProvider {

    public static final String CATEGORY_ID = "logistics";

    public LogisticsCategory(TheurgyBookProvider parent) {
        super(parent);
    }

    @Override
    protected void generateEntries() {
        var introEntry = this.add(new IntroEntry(this).generate());
        this.layout().entry(introEntry).at(-1, -1);

        var loreEntry = this.add(new LoreEntry(this).generate());
        loreEntry.withParent(introEntry);
        this.layout().entry(loreEntry).above(introEntry, 2);

        var itemConnectorEntry = this.add(new ItemConnectorEntry(this).generate());
        itemConnectorEntry.withParent(introEntry);
        this.layout().entry(itemConnectorEntry).rightOf(introEntry, 2);

        var wireEntry = this.add(new MercurialWireEntry(this).generate());
        wireEntry.withParent(itemConnectorEntry);
        this.layout().entry(wireEntry).rightOf(itemConnectorEntry, 2);

        var networkEntry = this.add(new LogisticsNetworkEntry(this).generate());
        networkEntry.withParent(wireEntry);
        networkEntry.withParent(itemConnectorEntry);
        this.layout().entry(networkEntry).rightOf(wireEntry, 2);

        var nodeEntry = this.add(new ConnectionNodeEntry(this).generate());
        nodeEntry.withParent(networkEntry);
        this.layout().entry(nodeEntry).rightOf(networkEntry, 2);

        var listFilterEntry = this.add(new ListFilterEntry(this).generate());
        listFilterEntry.withParent(itemConnectorEntry);
        this.layout().entry(listFilterEntry).below(networkEntry, 2);

        var attributeFilterEntry = this.add(new AttributeFilterEntry(this).generate());
        attributeFilterEntry.withParent(listFilterEntry);
        this.layout().entry(attributeFilterEntry).below(listFilterEntry, 2);

        var fluidListFilterEntry = this.add(new FluidListFilterEntry(this).generate());
        fluidListFilterEntry.withParent(attributeFilterEntry);
        this.layout().entry(fluidListFilterEntry).below(attributeFilterEntry, 2);

        var coloursEntry = this.add(new ConnectorColoursEntry(this).generate());
        coloursEntry.withParent(networkEntry);
        this.layout().entry(coloursEntry).rightOf(listFilterEntry, 2);

        var redstoneEntry = this.add(new RedstoneEntry(this).generate());
        redstoneEntry.withParent(itemConnectorEntry);
        this.layout().entry(redstoneEntry).below(itemConnectorEntry, 2);

        var wandEntry = this.add(new MercurialWandEntry(this).generate());
        wandEntry.withParent(itemConnectorEntry);
        this.layout().entry(wandEntry).rightOf(redstoneEntry, 2);

        var fluidConnectorEntry = this.add(new FluidConnectorEntry(this).generate());
        fluidConnectorEntry.withParent(itemConnectorEntry);
        this.layout().entry(fluidConnectorEntry).below(wandEntry, 2);

        var mercuryFluxConnectorEntry = this.add(new MercuryFluxConnectorEntry(this).generate());
        mercuryFluxConnectorEntry.withParent(coloursEntry);
        this.layout().entry(mercuryFluxConnectorEntry).below(coloursEntry, 2);

        var nexusEntry = this.add(new LogisticsNexusEntry(this).generate());
        nexusEntry.withParent(nodeEntry);
        this.layout().entry(nexusEntry).rightOf(nodeEntry, 2);

        var capabilityProbeEntry = this.add(new CapabilityProbeEntry(this).generate());
        capabilityProbeEntry.withParent(nodeEntry);
        this.layout().entry(capabilityProbeEntry).below(nexusEntry, 2);

        var capabilityProxyEntry = this.add(new CapabilityProxyEntry(this).generate());
        capabilityProxyEntry.withParent(capabilityProbeEntry);
        this.layout().entry(capabilityProxyEntry).below(capabilityProbeEntry, 2);
    }

    @Override
    protected String categoryName() {
        return "Mercurial Logistics";
    }

    @Override
    protected BookIconModel categoryIcon() {
        return BookIconModel.create(ItemRegistry.MERCURIAL_WAND.get());
    }

    @Override
    public String categoryId() {
        return CATEGORY_ID;
    }

    @Override
    protected BookCategoryModel additionalSetup(BookCategoryModel category) {
        return super.additionalSetup(category).withBackground(Theurgy.loc("textures/gui/book/bg_nightsky4_small.png"));
    }
}
