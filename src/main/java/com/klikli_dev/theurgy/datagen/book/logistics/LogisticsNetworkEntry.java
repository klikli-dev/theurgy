// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.logistics;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookImagePageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.datagen.book.LogisticsCategory;

public class LogisticsNetworkEntry extends EntryProvider {
    public static final String ENTRY_ID = "logistics_network";

    public LogisticsNetworkEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("network", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Network Formation");
        this.pageText("""
                The most basic Mercurial Logistics network consists of one takes-out connector and one puts-in connector, connected by a wire.
                \\
                \\
                You can test this with a setup that moves the contents of one chest into another.
                """
        );

        this.page("setup", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Place the Blocks");
        this.pageText("""
                1. Place a chest with some items and an empty chest nearby.
                2. Place an item connector on any face of the first chest.
                3. Click the connector with an empty hand so it switches to takes out.
                4. Place an item connector on any face of the empty chest. Leave it on puts in.
                5. Connect the two connectors with a copper wire.
                """
        );

        this.page("extending", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Extending the Setup");
        this.pageText("""
                To automate a furnace, place a takes-out connector on the bottom of the furnace and a puts-in connector on a second chest, then connect them with a wire. The furnace will now automatically deposit smelted items into the chest.
                \\
                \\
                If the connector is not on the bottom face, use the {0} to change which face of the furnace it uses.
                """, this.entryLink("Mercurial Wand", LogisticsCategory.CATEGORY_ID, MercurialWandEntry.ENTRY_ID)
        );

        this.page("extending2", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Extending the Setup");
        this.pageText("""
                You could add a third chest with fuel and connect a puts-in connector on the side of the furnace to a takes-out connector on the fuel chest to automatically refuel it.
                """
        );

        this.page("image", () -> BookImagePageModel.create()
                .withTitle(this.context().pageTitle())
                .withImages(Theurgy.loc("textures/gui/book/furnace_automation.png")));
        this.pageTitle("Demonstration");

        this.page("advanced", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Advanced Networks");
        this.pageText("""
                More complex network behaviours can be achieved with filters, colours and redstone. See the further entries in this category for more information.
                \\
                \\
                The Mercurial Flux Connector uses the same network structure to forward raw Mercury Flux or NeoForge Energy / FE between connected blocks, while keeping those two energy systems separate from one another.
                """
        );
    }

    @Override
    protected String entryName() {
        return "Network Formation";
    }

    @Override
    protected String entryDescription() {
        return "Putting it all together.";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(
                Theurgy.loc("textures/gui/book/logistics_network.png")
        );
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
