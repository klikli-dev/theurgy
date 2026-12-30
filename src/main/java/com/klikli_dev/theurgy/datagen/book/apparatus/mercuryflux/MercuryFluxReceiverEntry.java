// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.apparatus.mercuryflux;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookCraftingRecipePageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookSpotlightPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class MercuryFluxReceiverEntry extends EntryProvider {

    public static final String ENTRY_ID = "mercury_flux_receiver";

    public MercuryFluxReceiverEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.MERCURY_FLUX_RECEIVER.get()))
                .withText(this.context().pageText()));
        this.pageText(
                """
                        The {0} is a small receiver that sits on a machine face and accepts the mercury flux beam. Transmitters and relays no longer feed machines directly: target a receiver placed on the machine instead.
                        \\
                        It buffers 200 flux and pushes up to 80 flux every 2 ticks (40 per tick) into the block it is attached to, using that machine's face rules. It keeps the separate NeoForge Energy / FE channel working as well.
                        """,
                this.itemLink(ItemRegistry.MERCURY_FLUX_RECEIVER.get())
        );

        this.page("usage", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Usage");
        this.pageText(
                """
                        Place the receiver against the machine face that should accept the flux, then right-click the receiver with a transmitter or relay to make it the beam target.
                        \\
                        If the machine is full the receiver applies back-pressure: its small buffer fills and the transmitter reports that the target cannot accept flux right now. It never accepts flux from the machine it feeds, so batteries pushing out of output faces cannot loop back into it. A redstone signal switches it off like a transmitter.
                        """,
                this.itemLink(ItemRegistry.MERCURY_FLUX_RECEIVER.get())
        );

        this.page("machines", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Suitable Sides");
        this.pageText(
                """
                        - {0} and {1}: the flanged sides (local east, west and south), not the front, top or bottom.
                        - {2}: all four horizontal sides. A side with a receiver replaces its drive socket with a flux port and cannot take a pulley.
                        - {3}: any face not linked to another battery whose side mode accepts input; the face shows a standard pipe port, even up and down.
                        - Other flux machines such as the capacitor, flux emitters, transmitters or connectors: any side whose capability accepts flux.
                        \\
                        A receiver on an unsuitable side may still be placed, but it does not connect and the HUD says so.
                        """,
                this.itemLink(ItemRegistry.MERCURIAL_HEATER.get()),
                this.itemLink(ItemRegistry.FLUX_COIL.get()),
                this.itemLink(ItemRegistry.MERCURIAL_ENGINE_PEDESTAL.get()),
                this.itemLink(ItemRegistry.MERCURY_FLUX_BATTERY.get())
        );

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/mercury_flux_receiver")));
    }

    @Override
    protected String entryName() {
        return "Mercury Flux Receiver";
    }

    @Override
    protected String entryDescription() {
        return "Feeds machines from a mercury flux beam";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.MERCURY_FLUX_RECEIVER.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
