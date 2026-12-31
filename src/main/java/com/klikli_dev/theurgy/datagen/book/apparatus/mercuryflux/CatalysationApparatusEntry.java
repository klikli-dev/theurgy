// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.apparatus.mercuryflux;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookCraftingRecipePageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookMultiblockPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookSpotlightPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.catalysation.CatalysationConstants;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class CatalysationApparatusEntry extends EntryProvider {

    public static final String ENTRY_ID = "catalysation_apparatus";

    public CatalysationApparatusEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.EXCITATION_COIL.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                        The **Mercury Catalyst** turns mercury into **Mercury Flux** faster than the legacy single-block {0}.
                        \\
                        Place an {1} and link it with a {2} to a {3} (for example mounted on a {4}). Right-click the coil with a mercury shard to start; it converts **800 flux** from a shard and **3200 flux** from a crystal at **40 flux per tick per coil**, twice the legacy rate, beaming the flux straight to its linked receiver.
                        """,
                this.itemLink(ItemRegistry.MERCURY_CATALYST.get()),
                this.itemLink(ItemRegistry.EXCITATION_COIL.get()),
                this.itemLink(ItemRegistry.MERCURIAL_WAND.get()),
                this.itemLink(ItemRegistry.MERCURY_FLUX_RECEIVER.get()),
                this.itemLink(ItemRegistry.MERCURY_FLUX_BATTERY.get()));

        this.page("minimal_build", () -> BookMultiblockPageModel.create()
                .withVisualizeButton(true)
                .withMultiblockId(Theurgy.loc("placement/catalysation_minimal")));

        this.page("scaling", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Parallel Coils & Grinders");
        this.pageText("""
                        An {0} works on its own, or you can pipe multiple coils together with an optional {1} powered by a drive belt to form a larger catalyst:
                        - Every coil in the piped network works in parallel with its own job and beams flux to its own linked receiver.
                        - Ground items convert 50% faster and yield **+{2}% more flux** (800 -> 1000 per shard).
                        - Extra connected grinders speed the grinding stage with diminishing returns ({3}).
                        - An absent or unpowered grinder never blocks the machine; raw input still converts at the normal rate.
                        """,
                this.itemLink(ItemRegistry.EXCITATION_COIL.get()),
                this.itemLink(ItemRegistry.GRINDER.get()),
                CatalysationConstants.GROUND_YIELD_BONUS_PERCENT,
                "1, 1.6x, 1.96x, ...");

        this.page("banks", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Receivers, Redstone & Pausing");
        this.pageText("""
                        - If the linked receiver or the battery behind it is full, generation pauses without losing waiting input or job progress, and resumes automatically when space is free.
                        - Each coil beams independently to its linked receiver, relay, or transmitter within 16 blocks with clear line of sight.
                        - A redstone signal pauses an excitation coil. Breaking a coil returns its waiting input items; the source item of a running job is returned only while no flux has been delivered yet. Once conversion has stored flux, breaking the coil does not return the item and the undelivered remainder is lost.
                        """);

        this.page("full_build", () -> BookMultiblockPageModel.create()
                .withVisualizeButton(true)
                .withMultiblockId(Theurgy.loc("placement/catalysation_full")));

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/excitation_coil")));
    }

    @Override
    protected String entryName() {
        return "Mercury Catalyst";
    }

    @Override
    protected String entryDescription() {
        return "Multiblock Catalysation with Excitation Coils";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.EXCITATION_COIL.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
