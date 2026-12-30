// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.logistics;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.datagen.book.ApparatusCategory;
import com.klikli_dev.theurgy.datagen.book.apparatus.mercuryflux.MercuryFluxEmitterEntry;
import com.klikli_dev.theurgy.datagen.book.apparatus.mercuryflux.MercuryFluxRelayEntry;
import net.minecraft.world.item.Items;

public class RedstoneEntry extends EntryProvider {
    public static final String ENTRY_ID = "redstone";

    public RedstoneEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("redstone", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Redstone");
        this.pageText("""
                By default a connector is switched on. An active redstone signal switches it off: item and fluid connectors stop moving things, and a mercury flux connector stops passing flux on.
                \\
                \\
                Remove the signal to switch it back on. Redstone does not change the direction, side or colour of a connector.
                """
        );

        this.page("other_blocks", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Other Logistics Blocks");
        this.pageText("""
                A redstone signal also switches off a {0} or {1}, stopping its beam until the signal is removed. On the transmitter it also switches off its wire sink.
                """,
                this.entryLink("Mercury Flux Transmitter", ApparatusCategory.CATEGORY_ID, MercuryFluxEmitterEntry.ENTRY_ID),
                this.entryLink("Mercury Flux Relay", ApparatusCategory.CATEGORY_ID, MercuryFluxRelayEntry.ENTRY_ID)
        );

        this.page("old_worlds", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Old Worlds");
        this.pageText("""
                Connectors and transmitters that were switched off before the update stay off until they receive a redstone signal. Pulse one with redstone to switch it back on. Relays are beam-only now, so a relay that was switched off before the update works again without a pulse.
                """
        );
    }

    @Override
    protected String entryName() {
        return "Redstone";
    }

    @Override
    protected String entryDescription() {
        return "Switching connectors off with redstone";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(Items.REDSTONE);
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
