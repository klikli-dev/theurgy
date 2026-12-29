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

public class MercuryFluxEmitterEntry extends EntryProvider {

    public static final String ENTRY_ID = "mercury_flux_emitter";

    public MercuryFluxEmitterEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.MERCURY_FLUX_EMITTER.get()))
                .withText(this.context().pageText()));
        this.pageText(
                """
                        The {0} projects a crystal beam that transfers [#]($PURPLE)Mercury Flux[#]() from the block it is attached to, or from the Mercurial Logistics network, into a linked target block.
                        \\
                        It moves about **40 flux per tick** with a smooth beam. It can also transfer NeoForge Energy / FE on a separate channel, but never converts between the two.
                        """,
                this.itemLink(ItemRegistry.MERCURY_FLUX_EMITTER.get())
        );

        this.page("usage", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Usage");
        this.pageText(
                """
                        Right-click the target block with the {0} until it is highlighted. Then place the Emitter onto a Mercury Flux source (**Sneak-Right-Click**!), such as a {1}.
                        \\
                        The maximum range is **16** blocks and the beam needs an unobstructed line of sight. A blocked beam pauses and resumes when the path is clear again.
                        """,
                this.itemLink(ItemRegistry.MERCURY_FLUX_EMITTER.get()),
                this.itemLink(ItemRegistry.MERCURY_CATALYST.get())
        );

        this.page("relays", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Relays and Loops");
        this.pageText(
                """
                        An Emitter starts a beam and can target another Emitter or a {0}. The relay passes the received beam on with its own beam, so relays can turn corners and cover long distances.
                        \\
                        Use the {0} for chains and corners: its head aims at its target and its receiver points at the blocking sender, while the Emitter keeps its fixed crystal look. Both can be mixed freely.
                        \\
                        Loops are refused: a transporter will not transfer into a chain that leads back to itself, whether it is a direct A <-> B bounce or a longer mixed loop.
                        """,
                this.entryLink("Mercury Flux Relay", ApparatusCategory.CATEGORY_ID, MercuryFluxRelayEntry.ENTRY_ID)
        );

        this.page("wires", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Cabled Emitters");
        this.pageText(
                """
                        The Emitter is also a wire endpoint. Connect it to a {0} with Mercurial Wires and it becomes a flux sink on that colour network: a connector can send flux over the wires into the emitter, which then beams it to its target.
                        \\
                        Click with a dye to set or reset the emitter's wire colour. A redstone signal switches the emitter off. Item and fluid traffic does not pass through an emitter.
                        """,
                this.itemLink(ItemRegistry.LOGISTICS_MERCURY_FLUX_CONNECTOR.get())
        );

        this.page("retarget", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Retargeting");
        this.pageText(
                """
                        To retarget an already placed emitter, select the new target with the emitter item in hand and then right-click the placed emitter.
                        \\
                        The HUD, Jade and in-world info show the current flux flow, buffer, target and the reason whenever the beam is idle (no target, out of range, blocked or loop).
                        """
        );

        this.page("redstone", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Redstone");
        this.pageText(
                """
                        By default the emitter is active. An active redstone signal switches it off, stopping its mercury flux beam, its wire sink and its NeoForge Energy / FE channel until the signal is removed.
                        """
        );

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/mercury_flux_emitter")));
    }

    @Override
    protected String entryName() {
        return "Mercury Flux Emitter";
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
        return BookIconModel.create(ItemRegistry.MERCURY_FLUX_EMITTER.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
