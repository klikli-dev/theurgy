// SPDX-FileCopyrightText: 2026 klikli-dev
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

public class MercuryFluxBatteryEntry extends EntryProvider {

    public static final String ENTRY_ID = "mercury_flux_battery";

    public MercuryFluxBatteryEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.MERCURY_FLUX_BATTERY.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                        The {0} is a tall mercury flux storage tank and the bank-forming mercury flux store. It stores 500,000 mercury flux per block and is the required output store of an excitation coil.
                        """,
                this.itemLink(ItemRegistry.MERCURY_FLUX_BATTERY.get())
        );

        this.page("bank", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Battery Banks");
        this.pageText("""
                        Face-adjacent {0} blocks merge into their own bank of any shape, sharing storage and 500,000 capacity per block (up to 256 blocks).
                        
                        The legacy single-block capacitor does not bank. Touch a battery and a capacitor and their touching faces stay inert, so they never duplicate flux or pass it back and forth. To move flux between them, route it through a transmitter, relay or Mercurial Flux Connector.
                        
                        Each block keeps its own share of the stored flux. Breaking a battery drops its share in the item, while the rest stays in the remaining bank.
                        """,
                this.itemLink(ItemRegistry.MERCURY_FLUX_BATTERY.get())
        );

        this.page("usage", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Usage");
        this.pageText("""
                        Each outer face of the {0} can be configured to control how it interacts with adjacent blocks:
                        
                        - [#](00ff00)OUTPUT[#]() - Pushes mercury flux out of this face
                        - [#](00ffff)INPUT[#]() - Receives mercury flux from this face
                        - [#](ad03fc)BOTH[#]() - Both receives and pushes
                        - [#](808080)NONE[#]() - No interaction
                        
                        By default UP/DOWN are BOTH (allowing both receivers and transmitters) and NORTH/SOUTH/EAST/WEST are INPUT. A redstone signal disables the faces of that block; other unpowered blocks in the same bank keep working.
                        
                        Brass pipes, Mercury Flux Receivers, mounted transmitters, relays and Mercurial Flux Connectors, and excitation coils beside or above the battery show the standard pipe port on that face. An excitation coil directly below a battery shows the plain base instead. The legacy Mercury Flux Emitter and the Caloric and Sulfuric Flux Emitters have their own base and get no special battery face. Right-click a battery face with the Mercurial Wand to change the faces.
                        """,
                this.itemLink(ItemRegistry.MERCURY_FLUX_BATTERY.get()),
                this.entryLink("Mercury Flux Receiver", ApparatusCategory.CATEGORY_ID, MercuryFluxReceiverEntry.ENTRY_ID)
        );

        this.page("recipe", () -> BookCraftingRecipePageModel.create()
                .withRecipeId1(Theurgy.loc("crafting/shaped/mercury_flux_battery"))
        );
    }

    @Override
    protected String entryName() {
        return "Mercury Flux Battery";
    }

    @Override
    protected String entryDescription() {
        return "A Tall Flux Storage Tank";
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.MERCURY_FLUX_BATTERY.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }
}
