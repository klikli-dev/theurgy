// SPDX-FileCopyrightText: 2024 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.datagen.book.logistics;

import com.klikli_dev.modonomicon.api.datagen.CategoryProvider;
import com.klikli_dev.modonomicon.api.datagen.EntryBackground;
import com.klikli_dev.modonomicon.api.datagen.EntryProvider;
import com.klikli_dev.modonomicon.api.datagen.book.BookIconModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookCraftingRecipePageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookImagePageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookSpotlightPageModel;
import com.klikli_dev.modonomicon.api.datagen.book.page.BookTextPageModel;
import com.klikli_dev.modonomicon.client.gui.book.theme.GuiSprite;
import com.klikli_dev.theurgy.Theurgy;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class ConnectionNodeEntry extends EntryProvider {
    public static final String ENTRY_ID = "connection_node";

    public ConnectionNodeEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("node", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.LOGISTICS_CONNECTION_NODE.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                The connection node joins wires together without attaching to a block's inventory or tank. Use it to branch a network or connect wires over long distances without placing a connector. Unlike a transmitter or relay it never carries a flux beam; it only joins wires.
                """
        );

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/logistics_connector_node")));

        this.page("usage", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Usage");
        this.pageText("""
                1. Right-click any block to attach the node to it.
                2. Then connect the node to other blocks using wires.
                3. Any block connected directly or indirectly will be part of the same network.
                \\
                \\
                Looking at a node shows how many wires and connectors are in its network.
                """
        );

        this.page("image", () -> BookImagePageModel.create()
                .withTitle(this.context().pageTitle())
                .withImages(Theurgy.loc("textures/gui/book/connection_node_example.png")));
        this.pageTitle("Demonstration");

        this.page("large_networks", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Complex Networks");
        this.pageText("""
                In networks with multiple connectors the default behaviour is round-robin. That means each takes-out connector will attempt to split items or fluids evenly between all connected puts-in connectors.
                \\
                \\
                This behaviour can be modified with filters. Further, you can create sub-networks by colouring connectors with dyes. See the further entries in this category for more information on these features.
                """
        );
    }

    @Override
    protected String entryName() {
        return "Mercurial Connection Node";
    }

    @Override
    protected String entryDescription() {
        return "Extend the Range of Logistics Networks";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.LOGISTICS_CONNECTION_NODE.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
