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
import com.klikli_dev.theurgy.datagen.book.ApparatusCategory;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class MercuryFluxRelayEntry extends EntryProvider {

    public static final String ENTRY_ID = "mercury_flux_relay";

    public MercuryFluxRelayEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.MERCURY_FLUX_RELAY.get()))
                .withText(this.context().pageText()));
        this.pageText(
                """
                        The {0} passes a mercury flux beam on like a transmitter, but its crystal head turns to look at its target and a receiver lens swings out toward the transmitter or relay currently feeding it.
                        \\
                        The transmitter starts a beam; the relay passes it on. Beams only target receivers, relays and transmitters, so a machine needs a {1}. It transfers about **40 flux per tick** within **16** blocks, needs line of sight and keeps its separate NeoForge Energy / FE channel. A relay is beam-only: it is not a wire endpoint and has no colour.
                        """,
                this.itemLink(ItemRegistry.MERCURY_FLUX_RELAY.get()),
                this.entryLink("Mercury Flux Receiver", ApparatusCategory.CATEGORY_ID, MercuryFluxReceiverEntry.ENTRY_ID)
        );

        this.page("when", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Transmitter or Relay?");
        this.pageText(
                """
                        Use a {0} at a mercury source or wherever you want the fixed, upright crystal look; the transmitter starts the beam and is also the only one that can join the wire network. Its target is still shown in the HUD and beam.
                        \\
                        Use a {1} to pass the beam on for chains, corners and long routes: the head visibly points at its target even when idle or switched off, and the receiver shows which sender feeds it. Transmitters and relays can target each other in any mix.
                        """,
                this.itemLink(ItemRegistry.MERCURY_FLUX_TRANSMITTER.get()),
                this.itemLink(ItemRegistry.MERCURY_FLUX_RELAY.get())
        );

        this.page("receiving", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Receiving");
        this.pageText(
                """
                        Several transmitters or relays may feed the same relay. The receiver keeps pointing at the current sender while it remains active, then switches to another active sender.
                        \\
                        It expires when the sender stops transferring, is retargeted away, is removed or its chunk unloads. The receiver is hidden when nothing feeds the relay.
                        """
        );

        this.page("usage", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Usage");
        this.pageText(
                """
                        Place the relay, then link or retarget it with a {0} by right-clicking the relay and its target (a receiver, relay or transmitter) in either order. Sneak-click to cancel a pending link.
                        \\
                        Loops are refused for mixed transmitter and relay chains, and an active redstone signal switches the relay off.
                        """,
                this.itemLink(ItemRegistry.MERCURIAL_WAND.get())
        );

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/mercury_flux_relay")));
    }

    @Override
    protected String entryName() {
        return "Mercury Flux Relay";
    }

    @Override
    protected String entryDescription() {
        return "Aiming relay for mercury flux beams";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.MERCURY_FLUX_RELAY.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
