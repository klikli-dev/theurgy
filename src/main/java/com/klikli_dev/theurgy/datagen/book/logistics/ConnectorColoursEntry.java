// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.logistics;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import net.minecraft.world.item.Items;

public class ConnectorColoursEntry extends EntryProvider {
    /**
     * Kept from the old frequency entry so existing book progress and research stay valid.
     */
    public static final String ENTRY_ID = "frequency";

    public ConnectorColoursEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Connector Colours");
        this.pageText("""
                Connectors in the same network are uncoloured by default and all work together. Every takes-out connector tries to move its items or fluids to every puts-in connector of the same type and colour.
                \\
                \\
                Sometimes you want multiple logical sub-networks without having to split the wires. This is where colours come in.
                """
        );

        this.page("subnetworks", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Sub-Networks");
        this.pageText("""
                A coloured connector only works with connectors of the same type and colour. Uncoloured connectors only work with other uncoloured connectors.
                \\
                \\
                For example, a red item connector only moves items for other red item connectors. It does not pair with a red fluid connector.
                \\
                \\
                This means you could connect all the blocks in your base into a single network, then use colours to decide which blocks actually interact.
                """
        );

        this.page("select", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Set a Colour");
        this.pageText("""
                Right-click a connector with a dye to set its colour. The dye is not consumed. Right-click it again with the same dye to reset it to uncoloured. Repeat for all connectors that should share a sub-network.
                """
        );
    }

    @Override
    protected String entryName() {
        return "Connector Colours";
    }

    @Override
    protected String entryDescription() {
        return "Creating sub-networks by colouring connectors";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(Items.RED_DYE);
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
