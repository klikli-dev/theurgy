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

public class ItemConnectorEntry extends EntryProvider {
    public static final String ENTRY_ID = "item_connector";

    public ItemConnectorEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("connector", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                The Mercurial Item Connector attaches to a block and moves items between it and the Mercurial Logistics System. It starts set to puts in: it inserts items from the network into the block. Click it with an empty hand to switch it to takes out, which pulls items from the block into the network.
                \\
                \\
                The shape shows the direction: when it puts in, the claw curls toward the block; when it takes out, the claw opens outwards.
                """
        );

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/logistics_item_connector")));

        this.page("usage", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Usage");
        this.pageText("""
                Right-click a block that has an inventory to attach the connector to it.
                \\
                \\
                By default it uses the face it is attached to. For example, a puts-in connector on the top of a furnace fills the input, on the side it fills the fuel slot, and a takes-out connector on the bottom pulls the output.
                """
        );

        this.page("direction", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Changing Side");
        this.pageText("""
                The connector uses the face it is attached to by default. Right-click it with the {0} to use a different face of the same block. Only faces with an inventory are offered.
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
                While items move, glowing pulses travel along the wires from source to destination.
                """
        );

        this.page("troubleshooting", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Why isn't it working?");
        this.pageText("""
                Look at the connector: its status tells you what is wrong.
                \\
                \\
                - Switched off by redstone: remove the redstone signal.
                - No wire connected: connect it to the network with a wire.
                - Target has no inventory: check the block and the side chosen with the wand.
                - No matching connector of this colour: place an opposite connector of the same type and colour in the same network.
                - Nothing to move: the source block is empty.
                - Filter lets nothing through: adjust or remove the filter.
                - Destinations full: the target has no room.
                \\
                \\
                Fluid connectors show "Target has no tank" instead of "Target has no inventory". Mercury Flux Connectors show when there is no flux in their buffer, no flux targets in their colour network, or their targets cannot accept flux right now.
                \\
                \\
                "Waiting to transfer" just means the connector is ready and will try again on its next tick.
                """
        );
    }

    @Override
    protected String entryName() {
        return "Mercurial Item Connector";
    }

    @Override
    protected String entryDescription() {
        return "Moving items between blocks and the Mercurial Logistics System.";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.LOGISTICS_ITEM_CONNECTOR.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
