// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.apparatus.mercuryflux;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.datagen.book.ApparatusCategory;
import com.klikli_dev.theurgy.registry.ItemRegistry;

public class MercuryFluxEntry extends EntryProvider {
    public static final String ENTRY_ID = "mercury_flux";

    public MercuryFluxEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Mercury Flux");
        this.pageText("""
                        **Mercury** represents the Energy contained in all matter. The Spagyrics processes for Mercury extraction yield {0}. In this Form it is not immediately useful as an energy source, so it must first be transformed - catalyzed - into [#]($PURPLE)Mercury Flux[#](), which is Mercury in its natural Form.
                        \\
                        Catalysation is performed in the {1}.
                        """,
                this.itemLink(ItemRegistry.MERCURY_SHARD.get()),
                this.entryLink("Mercury Catalyst", ApparatusCategory.CATEGORY_ID, CatalysationApparatusEntry.ENTRY_ID)
        );
    }

    @Override
    protected String entryName() {
        return "Mercury Flux";
    }

    @Override
    protected String entryDescription() {
        return "Raw Energy Manipulation";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.CIRCLE_GRAY;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.MERCURY_SHARD.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
