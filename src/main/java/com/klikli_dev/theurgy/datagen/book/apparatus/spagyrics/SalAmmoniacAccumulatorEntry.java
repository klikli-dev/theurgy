// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.apparatus.spagyrics;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.*;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.datagen.book.LogisticsCategory;
import com.klikli_dev.theurgy.datagen.book.logistics.FluidConnectorEntry;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class SalAmmoniacAccumulatorEntry extends EntryProvider {
    public static final String ENTRY_ID = "sal_ammoniac_accumulator";

    public SalAmmoniacAccumulatorEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.SAL_AMMONIAC_ACCUMULATOR.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                        The controller and 4-ampoule output bank of the Sal Ammoniac apparatus.
                        \\
                        \\
                        **Needs** a {0} placed directly on top.
                        """,
                this.itemLink(ItemRegistry.SAL_AMMONIAC_CONDENSER.get())
        );

        this.page("multiblock", () -> BookMultiblockPageModel.create()
                .withVisualizeButton(false)
                .withMultiblockId(Theurgy.loc("placement/sal_ammoniac_accumulator")));

        //TODO: link to spagyrics solvent entry, mention that the recipes and all is there

        this.page("usage", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Usage");
        this.pageText(
                """
                        Place the {0} directly on top of the {1}, and connect Brass Pipes to a side-by-side Pelican, a 3-block Centrifuge (powered by an Engine), and a Tank holding water.
                        \\
                        \\
                        Crystallized Water and Crystallized Lava can also be inserted into the Pelican and will turn into their fluid forms in the Accumulator. That fluid can then be automated with a {3} set to takes out.
                        \\
                        \\
                        Optionally insert a {2} into the Pelican Vessel to increase yield tenfold.
                        \\
                        \\
                        The Engine is a power plant of its own: it turns the Centrifuge through a {4} that runs from a {5} on the Pedestal below the Engine to a {5} on the Centrifuge Motor. The Pedestal needs no Brass Pipe connection.
                        """,
                this.itemLink(ItemRegistry.SAL_AMMONIAC_CONDENSER.get()),
                this.itemLink(ItemRegistry.SAL_AMMONIAC_ACCUMULATOR.get()),
                this.itemLink(ItemRegistry.SAL_AMMONIAC_CRYSTAL.get()),
                this.entryLink("Mercurial Fluid Connector", LogisticsCategory.CATEGORY_ID, FluidConnectorEntry.ENTRY_ID),
                this.itemLink(ItemRegistry.DRIVE_BELT.get()),
                this.itemLink(ItemRegistry.PULLEY.get())
        );

        this.page("recipe1", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/sal_ammoniac_accumulator")));

        this.page("working", () -> BookImagePageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText())
                .withImages(this.modLoc("textures/gui/book/sal_ammoniac_accumulator_working.png")));
        this.pageTitle("Working Correctly");
        this.pageText("""
                If working properly, it will show blue or yellow (if using Sal Ammoniac Crystals) bubbles.
                """);
    }

    @Override
    protected String entryName() {
        return "Sal Ammoniac Accumulator";
    }

    @Override
    protected String entryDescription() {
        return "Creating liquid Sal Ammoniac";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.SAL_AMMONIAC_ACCUMULATOR.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
