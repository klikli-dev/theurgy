// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.logistics;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookCraftingRecipePageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookSpotlightPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.datagen.book.LogisticsCategory;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class FluidConnectorEntry extends EntryProvider {
    public static final String ENTRY_ID = "fluid_connector";

    public FluidConnectorEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("connector", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.LOGISTICS_FLUID_CONNECTOR.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                The Mercurial Fluid Connector attaches to a block with a tank and moves fluids between it and the Mercurial Logistics System. It starts set to puts in: it inserts fluids from the network into the block. Click it with an empty hand to switch it to takes out, which pulls fluids from the block into the network.
                \\
                \\
                The shape shows the direction: when it puts in, the nozzle points toward the block; when it takes out, it opens into a wide horn outwards.
                """
        );

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/logistics_fluid_connector")));

        this.page("usage", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Usage");
        this.pageText("""
                Right-click a block that has a tank to attach the connector to it.
                \\
                \\
                A takes-out connector can also be placed against a fluid source block in the world, such as water or lava, to pump that source into the network without consuming it.
                \\
                \\
                By default it uses the face it is attached to. This only matters if the block has multiple tanks accessible from different faces.
                """
        );

        this.page("direction", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Changing Side");
        this.pageText("""
                The connector uses the face it is attached to by default. Right-click it with the {0} to use a different face of the same block. Only faces with a tank are offered.
                """, this.entryLink("Mercurial Wand", LogisticsCategory.CATEGORY_ID, MercurialWandEntry.ENTRY_ID)
        );

        this.page("state", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Checking a Connector");
        this.pageText("""
                Look at a connector to see its direction, target, filter, colour and status.
                \\
                \\
                The floating bead and effect show its state: none when it is switched off or has no wire, faint while it is idle, and bright while it is transferring.
                \\
                \\
                While fluids move, glowing pulses travel along the wires from source to destination. {0} lists the common idle reasons.
                """, this.entryLink("Mercurial Item Connector", LogisticsCategory.CATEGORY_ID, ItemConnectorEntry.ENTRY_ID)
        );
    }

    @Override
    protected String entryName() {
        return "Mercurial Fluid Connector";
    }

    @Override
    protected String entryDescription() {
        return "Moving fluids between blocks and the Mercurial Logistics System.";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.LOGISTICS_FLUID_CONNECTOR.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
