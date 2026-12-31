// SPDX-FileCopyrightText: 2024 klikli-dev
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

public class MercuryFluxTransmitterEntry extends EntryProvider {

    public static final String ENTRY_ID = "mercury_flux_transmitter";

    public MercuryFluxTransmitterEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.MERCURY_FLUX_TRANSMITTER.get()))
                .withText(this.context().pageText()));
        this.pageText(
                """
                        The {0} projects a crystal beam that transfers [#]($PURPLE)Mercury Flux[#]() from the block it is attached to, or from the Mercurial Logistics network, into a linked {1}.
                        \\
                        Beams only target flux receivers, relays and transmitters; a machine is fed by placing a receiver on a suitable face and targeting the receiver. It moves about **40 flux per tick** with a smooth beam. It can also transfer NeoForge Energy / FE on a separate channel, but never converts between the two.
                        """,
                this.itemLink(ItemRegistry.MERCURY_FLUX_TRANSMITTER.get()),
                this.entryLink("Mercury Flux Receiver", ApparatusCategory.CATEGORY_ID, MercuryFluxReceiverEntry.ENTRY_ID)
        );

        this.page("usage", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Usage");
        this.pageText(
                """
                        Place the {0} onto a Mercury Flux source, such as a {1}. Then use a {2} to right-click the transmitter and a target (a receiver, relay or transmitter) to link them.
                        \\
                        Machines are fed through a receiver placed on a suitable face; an old link directly to a machine stays saved but does nothing until you place a receiver there and retarget. The maximum range is **16** blocks and the beam needs an unobstructed line of sight. A blocked beam pauses and resumes when the path is clear again.
                        """,
                this.itemLink(ItemRegistry.MERCURY_FLUX_TRANSMITTER.get()),
                this.itemLink(ItemRegistry.MERCURY_CATALYST.get()),
                this.itemLink(ItemRegistry.MERCURIAL_WAND.get())
        );

        this.page("relays", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Relays and Loops");
        this.pageText(
                """
                        A Transmitter starts a beam and can target another Transmitter, a {0} or a receiver. The relay passes the received beam on with its own beam, so relays can turn corners and cover long distances.
                        \\
                        Use the {0} for chains and corners: its head aims at its target and its receiver points at the blocking sender, while the Transmitter keeps its fixed crystal look. Both can be mixed freely.
                        \\
                        Loops are refused: a transporter will not transfer into a chain that leads back to itself, whether it is a direct A <-> B bounce or a longer mixed loop.
                        """,
                this.entryLink("Mercury Flux Relay", ApparatusCategory.CATEGORY_ID, MercuryFluxRelayEntry.ENTRY_ID)
        );

        this.page("wires", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Cabled Transmitters");
        this.pageText(
                """
                        The Transmitter is also a wire endpoint. Connect it to a {0} with Mercurial Wires and it becomes a flux sink on that colour network: a connector can send flux over the wires into the transmitter, which then beams it to its target.
                        \\
                        Click with a dye to set or reset the wire colour of the transmitter. A redstone signal switches the transmitter off. Item and fluid traffic does not pass through a transmitter.
                        """,
                this.itemLink(ItemRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get())
        );

        this.page("retarget", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Retargeting");
        this.pageText(
                """
                        To retarget an already placed transmitter, right-click the transmitter and the new target (in either order) with a {0}. Sneak-click to cancel a pending link.
                        \\
                        The HUD, Jade and in-world info show the current flux flow, buffer, target and the reason whenever the beam is idle (no target, out of range, blocked, loop or a machine waiting for a receiver).
                        """,
                this.itemLink(ItemRegistry.MERCURIAL_WAND.get())
        );

        this.page("redstone", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Redstone");
        this.pageText(
                """
                        By default the transmitter is active. An active redstone signal switches it off, stopping its mercury flux beam, its wire sink and its NeoForge Energy / FE channel until the signal is removed.
                        """
        );

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/mercury_flux_transmitter")));
    }

    @Override
    protected String entryName() {
        return "Mercury Flux Transmitter";
    }

    @Override
    protected String entryDescription() {
        return "Transporting raw mercury flux with crystal beams";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.MERCURY_FLUX_TRANSMITTER.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
