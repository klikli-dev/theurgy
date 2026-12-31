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

public class MercurialWandEntry extends EntryProvider {

    public static final String ENTRY_ID = "mercurial_wand";

    public MercurialWandEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("conversion", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.MERCURIAL_WAND.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                Mercurial Logistics apparatus can be controlled and configured using the Mercurial Wand.
                """
        );

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/mercurial_wand")));

        this.page("usage", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Usage");
        this.pageText("""
                The wand always acts on the block you are pointing at. It has no modes to switch between.
                \\
                \\
                Right-click a logistics connector to cycle the side of the target block it uses.
                \\
                \\
                Right-click a mercury capacitor or battery face to cycle its input/output mode.
                \\
                \\
                Right-click a mercury flux transmitter, relay, excitation coil, or receiver, then right-click its partner to link them directly in the world. Sneak-click to cancel.
                """
        );

        this.page("rotate", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Cycle Target Side");
        this.pageText("""
                Right-clicking a connector cycles which side of its target block it inserts into or extracts from.
                \\
                \\
                Only sides that provide the matching inventory, tank or flux capability are offered.
                \\
                \\
                The default is the face the connector is attached to.
                """
        );

        this.page("rotate_visuals", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Cycle Target Side");
        this.pageText("""
                When looking at a connector with the wand, its target block highlights the currently used side.
                \\
                \\
                Yellow is the current side, green is the side that will be set if you right-click. If only one side works, the wand tells you so.
                """
        );

    }

    @Override
    protected String entryName() {
        return "Mercurial Wand";
    }

    @Override
    protected String entryDescription() {
        return "Controlling Mercurial Logistics";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.MERCURIAL_WAND.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
