// SPDX-FileCopyrightText: 2024 klikli-dev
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
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class MercurialWireEntry extends EntryProvider {
    public static final String ENTRY_ID = "mercurial_wire";

    public MercurialWireEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("wire", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.COPPER_WIRE.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                Mercurial Wires connect different parts of your Mercurial Logistics network. Items, fluids and mercury flux move between any blocks connected by wires.
                \\
                \\
                When items, fluids or mercury flux move between connectors, glowing pulses travel along the wires on the actual path from source to destination. This wire pulse effect can be switched off in the client config.
                """
        );

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/copper_wire")));

        this.page("usage", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Usage");
        this.pageText("""
                Right-click one mercurial logistics block, then right-click another to connect them with the wire. The maximum range is 32 blocks.
                \\
                \\
                While you aim after choosing the start point, a preview line shows whether the link will connect. Only mercurial logistics blocks, such as connectors or connection nodes, can be connected with wires. Sneak-right-click to cancel a chosen start point.
                """
        );

        this.page("removal", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Removing Wires");
        this.pageText("""
                To remove a wire, break one of the blocks the wire is connected to. The wire is returned as an item.
                \\
                \\
                Alternatively, click both blocks connected by the wire with the wire item once more to remove just that wire. The wire item is returned.
                """
        );
    }

    @Override
    protected String entryName() {
        return "Mercurial Wire";
    }

    @Override
    protected String entryDescription() {
        return "Connecting Logistics Blocks";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.COPPER_WIRE.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
