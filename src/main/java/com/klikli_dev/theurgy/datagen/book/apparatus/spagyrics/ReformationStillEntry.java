// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.apparatus.spagyrics;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookMultiblockPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookSpotlightPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.content.apparatus.multiblock.reformation.ReformationConstants;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class ReformationStillEntry extends EntryProvider {

    public static final String ENTRY_ID = "reformation_still";

    public ReformationStillEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.REFORMATION_STILL.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                        The **Reformation Still** shifts one sulfur aspect into another along the six-aspect wheel:
                        **Fermentative, Caloric, Solar, Fixative, Vitreous, Umbral**.\\ \\
                        It turns **1 sulfur** into **1 sulfur** of the chosen target aspect, taking the shorter way around the wheel. It never creates or multiplies sulfur.
                        """);

        this.page("sulfur_source", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Where Sulfurs Come From");
        this.pageText("""
                        Sulfurs are extracted in the Liquefaction Apparatus: place a {0} in a {1} setup and dissolve items in Sal Ammoniac.\\ \\
                        Check JEI for the sulfur extraction recipes, and for every reformation recipe: the Sulfur Reformation page lists the source, target, steps, time and flux of all conversions.
                        """,
                this.itemLink(ItemRegistry.MACERATION_VESSEL.get()),
                this.itemLink(ItemRegistry.LIQUEFACTION_CAULDRON.get()));

        this.page("minimal_build", () -> BookMultiblockPageModel.create()
                .withVisualizeButton(true)
                .withMultiblockId(Theurgy.loc("placement/reformation_still_minimal")));

        this.page("target", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Choosing the Target Aspect");
        this.pageText("""
                        The {0} stands for the seed crystal and holds the target aspect:
                        - **Right-click its front** with an empty hand to cycle through the six aspects.
                        - **Sneak + right-click its front** with an empty hand to clear the target.
                        - **Right-click it with a sulfur** to set that aspect without consuming it.

                        The sign on its front shows the choice; no target sulfur is needed. It is shared by all stills and crystallizers in the network and saved with the machine. Changing it only affects the next job; a running job keeps the target it started with.
                        """,
                this.itemLink(ItemRegistry.CRYSTALLIZER.get()));

        this.page("operation", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Flux, Time & Output");
        this.pageText("""
                        Place each {0} directly on a {1}; its facing does not matter. Connect the still, the crystallizer and a {2} with brass pipes.
                        - Each step around the wheel takes **{3} ticks** and **{4} flux per step**, drawn as **{5} flux per working tick**.
                        - One step is 1.5 seconds and {6} flux, three steps are 4.5 seconds and {7} flux.
                        - A sulfur that already has the target aspect is not taken in.
                        - Right-click the still with sulfur (or use hoppers) to insert it; right-click the still front with an empty hand to take waiting sulfur out.
                        - Finished sulfur goes to the collector; a full collector stalls without loss. Missing flux pauses the job without loss.
                        - Extra stills on their own flux coils in the same network run batches in parallel.
                        """,
                this.itemLink(ItemRegistry.REFORMATION_STILL.get()),
                this.itemLink(ItemRegistry.FLUX_COIL.get()),
                this.itemLink(ItemRegistry.COLLECTOR.get()),
                ReformationConstants.TICKS_PER_STEP,
                ReformationConstants.FLUX_PER_STEP,
                ReformationConstants.FLUX_PER_TICK,
                ReformationConstants.fluxForSteps(1),
                ReformationConstants.fluxForSteps(3));
    }

    @Override
    protected String entryName() {
        return "Reformation Still";
    }

    @Override
    protected String entryDescription() {
        return "Shift sulfur aspects along the wheel";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.REFORMATION_STILL.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
