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
import com.klikli_dev.theurgy.content.apparatus.multiblock.digestionvessel.DigestionConstants;
import com.klikli_dev.theurgy.registry.ItemRegistry;
import net.minecraft.world.item.crafting.Ingredient;

public class DigestionApparatusEntry extends EntryProvider {

    public static final String ENTRY_ID = "digestion_apparatus";

    public DigestionApparatusEntry(CategoryProvider parent) {
        super(parent);
    }

    @Override
    protected void generatePages() {
        this.page("intro", () -> BookSpotlightPageModel.create()
                .withItem(Ingredient.of(ItemRegistry.DIGESTION_VESSEL.get()))
                .withText(this.context().pageText()));
        this.pageText("""
                        The **Digestion Apparatus** converts Salt domains one hop at a time over a gentle water bath (*balneum Mariae*).\\
                        \\
                        It is the primary way to exalt lower salts upward all the way to **Aetheric Salt**.
                        """);

        this.page("build", () -> BookMultiblockPageModel.create()
                .withVisualizeButton(true)
                .withMultiblockId(Theurgy.loc("placement/digestion_apparatus")));

        this.page("ratios", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Conversion Ratios");
        this.pageText("Every conversion moves exactly one hop across the six salt domains:\n"
                        + "- **Up one tier**: **" + DigestionConstants.UP_INPUT_COUNT + ":" + DigestionConstants.UP_OUTPUT_COUNT + "** ("
                        + (DigestionConstants.UP_TIME_TICKS / 20) + "s base)\n"
                        + "- **Lateral (same tier)**: **" + DigestionConstants.LATERAL_INPUT_COUNT + ":" + DigestionConstants.LATERAL_OUTPUT_COUNT + "** ("
                        + (DigestionConstants.LATERAL_TIME_TICKS / 20) + "s base)\n"
                        + "- **Down one tier**: **" + DigestionConstants.DOWN_INPUT_COUNT + ":" + DigestionConstants.DOWN_OUTPUT_COUNT + "** ("
                        + (DigestionConstants.DOWN_TIME_TICKS / 20) + "s base)\n\n"
                        + "Tiers: **1** (Vegetal, Animus), **2** (Strata), **3** (Metallic, Crystalline), **4** (Aetheric).\n"
        );

        this.page("controls", () -> BookTextPageModel.create()
                .withTitle(this.context().pageTitle())
                .withText(this.context().pageText()));
        this.pageTitle("Water Bath & Selector");
        this.pageText("""
                        Place each {0} directly on a {1}, which sits on a heater. Boilers beneath digestion vessels act as gentle water baths rather than steam generators.

                        - Right-click the **front face** with an empty hand to cycle the target domain.
                        - Sneak + right-click the **front face** with an empty hand to clear the target.
                        - Right-click any face (or use pipes) with a Salt to insert input Salts.
                        - Conversions involving Tier 3–4 salts require a {2}.
                        """,
                this.itemLink(ItemRegistry.DIGESTION_VESSEL.get()),
                this.itemLink(ItemRegistry.BOILER.get()),
                this.itemLink(ItemRegistry.CRYSTALLIZER.get())
        );
    }

    @Override
    protected String entryName() {
        return "Digestion Apparatus";
    }

    @Override
    protected String entryDescription() {
        return "Convert salt domains over a water bath";
    }

    @Override
    protected BookIconModel entryIcon() {
        return BookIconModel.create(ItemRegistry.DIGESTION_VESSEL.get());
    }

    @Override
    protected String entryId() {
        return ENTRY_ID;
    }

    @Override
    protected GuiSprite entryBackground() {
        return EntryBackground.DEFAULT;
    }
}
